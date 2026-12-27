package io.github.p3pandroid.steam;

import java.io.ByteArrayInputStream;
import java.io.Closeable;
import java.io.IOException;
import java.io.InputStream;
import java.net.URL;
import java.nio.ByteBuffer;
import java.nio.ByteOrder;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.zip.GZIPInputStream;

import javax.net.ssl.HttpsURLConnection;

/**
 * A connection to one of Steam's connection managers (CM): Steam's messages over a WebSocket. A message is its number
 * (EMsg, with the top bit set: protobuf), the length of its header, the header and the body. Written from the protocol as
 * JavaSteam and SteamKit document it (THIRD_PARTY_NOTICES.md).
 */
public final class SteamConnection implements Closeable {
    // EMsg
    static final int MULTI = 1, SERVICE_RESPONSE = 147, SERVICE_CALL = 151, HEARTBEAT = 703, LOG_OFF = 706,
            CHANGE_STATUS = 716, GAMES_PLAYED = 742, LOG_ON_RESPONSE = 751, LOGGED_OFF = 757, LOG_ON = 5514,
            PLAYING_SESSION_STATE = 9600, SERVICE_CALL_NON_AUTHED = 9804, HELLO = 9805;
    // EResult
    static final int OK = 1, FAIL = 2;
    static final int PROTOCOL = 65581;
    private static final int PROTO_FLAG = 0x80000000, CONNECT_MS = 10000, SILENCE_MS = 90000, CALL_MS = 20000;

    /** Told about messages and the end of the connection, on the connection's own thread. */
    public interface Listener {
        void onMessage(SteamConnection from, Packet p);

        void onClosed(SteamConnection from);
    }

    public static final class Packet {
        public final int emsg;
        public final Proto.Message header;
        private final byte[] raw;

        Packet(int emsg, Proto.Message header, byte[] raw) {
            this.emsg = emsg;
            this.header = header;
            this.raw = raw;
        }

        /** Parsed when asked for: most of what Steam sends (friends, licenses...) is of no use here. */
        public Proto.Message body() throws IOException { return Proto.Message.parse(raw); }

        int result() { return header.integer(13, FAIL); }
    }

    private final WebSocket socket;
    private final Listener listener;
    private final Map<Long, Packet[]> calls = new HashMap<>();
    private long nextJob = 1;
    private boolean closed;
    private volatile long steamId;
    private volatile int sessionId;

    /** Connects to the least loaded server that answers and says hello. */
    public static SteamConnection open(Listener listener) throws IOException {
        IOException last = null;
        int tries = 0;
        for (String server : servers()) {
            if (tries++ == 3) break;
            int colon = server.lastIndexOf(':');
            try {
                return new SteamConnection(WebSocket.connect(server.substring(0, colon),
                        Integer.parseInt(server.substring(colon + 1)), "/cmsocket/", CONNECT_MS, SILENCE_MS), listener);
            } catch (IOException e) {
                last = e;
            }
        }
        throw last != null ? last : new IOException("no Steam servers");
    }

    static List<String> servers() throws IOException {
        HttpsURLConnection c = (HttpsURLConnection) new URL(
                "https://api.steampowered.com/ISteamDirectory/GetCMListForConnect/v1/?cellid=0&cmtype=websockets&maxcount=20")
                .openConnection();
        c.setConnectTimeout(CONNECT_MS);
        c.setReadTimeout(CONNECT_MS);
        try (InputStream in = c.getInputStream()) {
            return parseServers(new String(readAll(in, 1 << 20), StandardCharsets.UTF_8));
        } finally {
            c.disconnect();
        }
    }

    // The list comes ordered by load.
    static List<String> parseServers(String json) {
        List<String> out = new ArrayList<>();
        Matcher m = Pattern.compile("\"endpoint\"\\s*:\\s*\"([A-Za-z0-9.-]+:\\d{1,5})\"").matcher(json);
        while (m.find()) out.add(m.group(1));
        return out;
    }

    private SteamConnection(WebSocket socket, Listener listener) throws IOException {
        this.socket = socket;
        this.listener = listener;
        try {
            send(HELLO, new Proto.Writer().uint32(1, PROTOCOL));
        } catch (IOException e) {
            socket.close();
            throw e;
        }
        Thread t = new Thread(new Runnable() {
            @Override
            public void run() { read(); }
        }, "steam-read");
        t.setDaemon(true);
        t.start();
    }

    /** What Steam answered to the log on: every later message carries them. */
    void session(long steamId, int sessionId) {
        this.steamId = steamId;
        this.sessionId = sessionId;
    }

    private Proto.Writer header() { return new Proto.Writer().fixed64(1, steamId).varint(2, sessionId); }

    static byte[] pack(int emsg, byte[] header, byte[] body) {
        return ByteBuffer.allocate(8 + header.length + body.length).order(ByteOrder.LITTLE_ENDIAN)
                .putInt(emsg | PROTO_FLAG).putInt(header.length).put(header).put(body).array();
    }

    void send(int emsg, Proto.Writer body) throws IOException {
        socket.send(pack(emsg, header().toByteArray(), body.toByteArray()));
    }

    /** Calls a service method ("Authentication.X#1") and waits for its answer; its EResult is in result(). */
    Packet call(String method, Proto.Writer body) throws IOException {
        return ask(steamId == 0 ? SERVICE_CALL_NON_AUTHED : SERVICE_CALL, method, body);
    }

    /** Sends a message that Steam answers with another one, and waits for that. */
    Packet request(int emsg, Proto.Writer body) throws IOException { return ask(emsg, null, body); }

    private Packet ask(int emsg, String method, Proto.Writer body) throws IOException {
        Packet[] slot = new Packet[1];
        long job;
        synchronized (calls) {
            job = nextJob++;
            calls.put(job, slot);
        }
        try {
            Proto.Writer header = header().fixed64(10, job);
            if (method != null) header.string(12, method);
            socket.send(pack(emsg, header.toByteArray(), body.toByteArray()));
            long end = System.nanoTime() + CALL_MS * 1000000L;
            synchronized (calls) {
                while (slot[0] == null) {
                    long left = (end - System.nanoTime()) / 1000000L;
                    if (closed) throw new IOException("the connection to Steam was closed");
                    if (left <= 0) throw new IOException("Steam did not answer");
                    calls.wait(left);
                }
            }
            return slot[0];
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            throw new IOException("interrupted");
        } finally {
            synchronized (calls) {
                calls.remove(job);
            }
        }
    }

    private void read() {
        try {
            for (byte[] m; (m = socket.receive()) != null; )
                for (Packet p : unpack(m)) deliver(p);
        } catch (Throwable ignored) {  // the network went away, or Steam sent nonsense: closed, and never the game's problem
        } finally {
            close();
            listener.onClosed(this);
        }
    }

    private void deliver(Packet p) {
        synchronized (calls) {
            Packet[] slot = calls.get(p.header.number(11, -1));
            if (slot != null) {
                slot[0] = p;
                calls.notifyAll();
                return;
            }
        }
        if (p.emsg == SERVICE_RESPONSE) return;  // nobody waits for it any more
        listener.onMessage(this, p);
    }

    /** The messages in one WebSocket message: itself, or those a Multi carries (gzipped or not). */
    static List<Packet> unpack(byte[] data) throws IOException {
        if (data.length < 8) return Collections.emptyList();
        ByteBuffer b = ByteBuffer.wrap(data).order(ByteOrder.LITTLE_ENDIAN);
        int emsg = b.getInt(), headerLength = b.getInt();
        if ((emsg & PROTO_FLAG) == 0) return Collections.emptyList();  // the old binary messages: none is used here
        if (headerLength < 0 || headerLength > data.length - 8) throw new IOException("steam: bad header length");
        Packet p = new Packet(emsg & ~PROTO_FLAG, Proto.Message.parse(data, 8, headerLength),
                Arrays.copyOfRange(data, 8 + headerLength, data.length));
        if (p.emsg != MULTI) return Collections.singletonList(p);
        Proto.Message multi = p.body();
        byte[] inner = multi.bytes(2);
        if (multi.number(1, 0) > 0)
            try (InputStream in = new GZIPInputStream(new ByteArrayInputStream(inner))) {
                inner = readAll(in, WebSocket.MAX_MESSAGE);
            }
        List<Packet> out = new ArrayList<>();
        ByteBuffer parts = ByteBuffer.wrap(inner).order(ByteOrder.LITTLE_ENDIAN);
        while (parts.remaining() >= 4) {
            int n = parts.getInt();
            if (n < 0 || n > parts.remaining()) throw new IOException("steam: bad message length in a Multi");
            byte[] one = new byte[n];
            parts.get(one);
            out.addAll(unpack(one));
        }
        return out;
    }

    private static byte[] readAll(InputStream in, int limit) throws IOException {
        java.io.ByteArrayOutputStream out = new java.io.ByteArrayOutputStream();
        byte[] buf = new byte[8192];
        for (int n; (n = in.read(buf)) > 0; ) {
            if (out.size() + n > limit) throw new IOException("steam: answer too long");
            out.write(buf, 0, n);
        }
        return out.toByteArray();
    }

    @Override
    public void close() {
        synchronized (calls) {
            closed = true;
            calls.notifyAll();
        }
        socket.close();
    }
}
