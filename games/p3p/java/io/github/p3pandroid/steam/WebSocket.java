package io.github.p3pandroid.steam;

import java.io.BufferedInputStream;
import java.io.ByteArrayOutputStream;
import java.io.Closeable;
import java.io.DataInputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.net.InetSocketAddress;
import java.net.Socket;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.SecureRandom;
import java.util.Base64;
import java.util.Locale;

import javax.net.ssl.SSLParameters;
import javax.net.ssl.SSLSocket;
import javax.net.ssl.SSLSocketFactory;

/** A WebSocket client (RFC 6455) over TLS for binary messages: Android has none in its public API. */
public final class WebSocket implements Closeable {
    static final int MAX_MESSAGE = 16 << 20;
    private static final int CONTINUATION = 0, TEXT = 1, BINARY = 2, CLOSE = 8, PING = 9, PONG = 10;

    private final Socket socket;  // null in the tests
    private final DataInputStream in;
    private final OutputStream out;
    private final SecureRandom random = new SecureRandom();

    WebSocket(Socket socket, InputStream in, OutputStream out) {
        this.socket = socket;
        this.in = new DataInputStream(new BufferedInputStream(in));
        this.out = out;
    }

    /** Connects and upgrades. `silence`: a read that waits longer than this many ms fails (a dead connection). */
    public static WebSocket connect(String host, int port, String path, int timeout, int silence) throws IOException {
        Socket plain = new Socket();
        try {
            plain.connect(new InetSocketAddress(host, port), timeout);
            plain.setSoTimeout(timeout);
            plain.setTcpNoDelay(true);
            SSLSocket tls = (SSLSocket) ((SSLSocketFactory) SSLSocketFactory.getDefault()).createSocket(plain, host, port, true);
            // A bare SSLSocket checks the certificate's chain but not that it is this host's: ask for that too.
            SSLParameters p = tls.getSSLParameters();
            p.setEndpointIdentificationAlgorithm("HTTPS");
            tls.setSSLParameters(p);
            tls.startHandshake();
            WebSocket ws = new WebSocket(tls, tls.getInputStream(), tls.getOutputStream());
            ws.upgrade(host + ":" + port, path);
            tls.setSoTimeout(silence);
            return ws;
        } catch (IOException | RuntimeException e) {
            plain.close();
            throw e;
        }
    }

    static String accept(String key) throws IOException {
        try {
            byte[] sha = MessageDigest.getInstance("SHA-1")
                    .digest((key + "258EAFA5-E914-47DA-95CA-C5AB0DC85B11").getBytes(StandardCharsets.US_ASCII));
            return Base64.getEncoder().encodeToString(sha);
        } catch (java.security.GeneralSecurityException e) {
            throw new IOException(e);
        }
    }

    private void upgrade(String host, String path) throws IOException {
        byte[] nonce = new byte[16];
        random.nextBytes(nonce);
        String key = Base64.getEncoder().encodeToString(nonce);
        out.write(("GET " + path + " HTTP/1.1\r\nHost: " + host + "\r\nUpgrade: websocket\r\nConnection: Upgrade\r\n"
                + "Sec-WebSocket-Key: " + key + "\r\nSec-WebSocket-Version: 13\r\n\r\n").getBytes(StandardCharsets.US_ASCII));
        out.flush();
        String status = line();
        String accepted = null;
        for (String l; !(l = line()).isEmpty(); ) {
            int colon = l.indexOf(':');
            if (colon > 0 && l.substring(0, colon).trim().toLowerCase(Locale.ROOT).equals("sec-websocket-accept"))
                accepted = l.substring(colon + 1).trim();
        }
        if (!status.startsWith("HTTP/1.1 101")) throw new IOException("websocket refused: " + status);
        if (!accept(key).equals(accepted)) throw new IOException("websocket: wrong accept key");
    }

    private String line() throws IOException {
        StringBuilder b = new StringBuilder();
        for (int c; (c = in.readUnsignedByte()) != '\n'; ) {
            if (b.length() > 8192) throw new IOException("websocket: header too long");
            if (c != '\r') b.append((char) c);
        }
        return b.toString();
    }

    public void send(byte[] message) throws IOException { frame(BINARY, message); }

    // One write per frame, whole: frames of several threads must not mix.
    private synchronized void frame(int opcode, byte[] data) throws IOException {
        byte[] mask = new byte[4];
        random.nextBytes(mask);
        ByteArrayOutputStream b = new ByteArrayOutputStream(data.length + 14);
        b.write(0x80 | opcode);
        if (data.length < 126) {
            b.write(0x80 | data.length);
        } else if (data.length < 65536) {
            b.write(0x80 | 126);
            b.write(data.length >>> 8);
            b.write(data.length);
        } else {
            b.write(0x80 | 127);
            for (int k = 7; k >= 0; k--) b.write((int) ((long) data.length >>> (8 * k)));
        }
        b.write(mask, 0, 4);
        for (int k = 0; k < data.length; k++) b.write(data[k] ^ mask[k & 3]);
        b.writeTo(out);
        out.flush();
    }

    /** The next binary message (pings are answered on the way); null when the server closed the connection. */
    public byte[] receive() throws IOException {
        ByteArrayOutputStream whole = null;
        for (;;) {
            int first = in.readUnsignedByte(), second = in.readUnsignedByte();
            int opcode = first & 0x0F;
            boolean fin = (first & 0x80) != 0;
            if ((first & 0x70) != 0 || (second & 0x80) != 0) throw new IOException("websocket: bad frame");
            long length = second & 0x7F;
            if (length == 126) length = in.readUnsignedShort();
            else if (length == 127) length = in.readLong();
            if (length < 0 || length + (whole == null ? 0 : whole.size()) > MAX_MESSAGE)
                throw new IOException("websocket: message too long");
            if (opcode >= CLOSE && (length > 125 || !fin)) throw new IOException("websocket: bad control frame");
            byte[] data = new byte[(int) length];
            in.readFully(data);
            if (opcode == PING) {
                frame(PONG, data);
            } else if (opcode == CLOSE) {
                try {
                    frame(CLOSE, data);
                } catch (IOException ignored) {  // it is going away anyway
                }
                return null;
            } else if (opcode == BINARY || opcode == CONTINUATION) {
                if ((opcode == CONTINUATION) != (whole != null)) throw new IOException("websocket: fragments out of order");
                if (fin && whole == null) return data;
                if (whole == null) whole = new ByteArrayOutputStream();
                whole.write(data, 0, data.length);
                if (fin) return whole.toByteArray();
            } else if (opcode == TEXT) {
                throw new IOException("websocket: text message");
            } else if (opcode != PONG) {
                throw new IOException("websocket: unknown opcode " + opcode);
            }
        }
    }

    @Override
    public void close() {
        try {
            if (socket != null) socket.close();
        } catch (IOException ignored) {
        }
    }
}
