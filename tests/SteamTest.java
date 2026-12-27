package io.github.p3pandroid.steam;

import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.FileInputStream;
import java.io.IOException;
import java.io.InputStreamReader;
import java.io.Reader;
import java.io.StringReader;
import java.nio.ByteBuffer;
import java.nio.ByteOrder;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.zip.GZIPOutputStream;

/** Steam on the desktop JVM, without Steam: the wire format, the WebSocket framing and the session's decisions. */
public class SteamTest {
    static void check(boolean ok, String what) { if (!ok) throw new AssertionError(what); }

    static byte[] hex(String s) {
        byte[] b = new byte[s.length() / 2];
        for (int k = 0; k < b.length; k++) b[k] = (byte) Integer.parseInt(s.substring(2 * k, 2 * k + 2), 16);
        return b;
    }

    static void fails(byte[] b, String what) {
        try {
            Proto.Message.parse(b);
        } catch (IOException e) {
            return;
        }
        throw new AssertionError(what);
    }

    static void proto() throws Exception {
        // The examples of protobuf's own encoding guide.
        check(Arrays.equals(new Proto.Writer().varint(1, 150).toByteArray(), hex("089601")), "varint 150");
        check(Arrays.equals(new Proto.Writer().string(2, "testing").toByteArray(), hex("120774657374696e67")), "string");
        check(Arrays.equals(new Proto.Writer().message(3, new Proto.Writer().varint(1, 150)).toByteArray(), hex("1a03089601")), "message");
        check(Arrays.equals(new Proto.Writer().varint(1, -2).toByteArray(), hex("08feffffffffffffffff01")), "int32 -2");
        check(Arrays.equals(new Proto.Writer().uint32(1, -500).toByteArray(), hex("088cfcffff0f")), "uint32 of a negative int");
        check(Arrays.equals(new Proto.Writer().fixed32(1, 0x01020304).toByteArray(), hex("0d04030201")), "fixed32");
        check(Arrays.equals(new Proto.Writer().fixed64(2, 1809700).toByteArray(), hex("11249d1b0000000000")), "fixed64");
        Proto.Message m = Proto.Message.parse(new Proto.Writer().fixed64(1, 0x0110000100000001L).varint(2, -7)
                .string(300, "ñ").bool(4, true).fixed32(5, Float.floatToIntBits(2.5f)).varint(2, -8)
                .message(6, new Proto.Writer().varint(1, 3)).message(6, new Proto.Writer().varint(1, 4)).toByteArray());
        check(m.number(1, 0) == 0x0110000100000001L && m.integer(2, 0) == -8, "numbers, the last one wins");
        check(m.string(300).equals("ñ") && m.bool(4) && m.real(5, 0) == 2.5f, "string, bool, float");
        check(m.messages(6).size() == 2 && m.messages(6).get(1).number(1, 0) == 4, "repeated messages");
        check(m.number(99, 42) == 42 && m.string(99).isEmpty() && !m.has(99) && m.has(300), "absent fields");
        fails(hex("0896"), "cut varint");
        fails(hex("1207746573"), "cut string");
        fails(hex("0d0403"), "cut fixed32");
        fails(hex("12ffffffff0f"), "length past the end");
        fails(hex("08ffffffffffffffffffffff01"), "endless varint");
    }

    static byte[] frame(int first, byte[] data) {
        ByteArrayOutputStream b = new ByteArrayOutputStream();
        b.write(first);
        if (data.length < 126) b.write(data.length);
        else {
            b.write(126);
            b.write(data.length >> 8);
            b.write(data.length);
        }
        b.write(data, 0, data.length);
        return b.toByteArray();
    }

    static byte[] join(byte[]... parts) {
        ByteArrayOutputStream b = new ByteArrayOutputStream();
        for (byte[] p : parts) b.write(p, 0, p.length);
        return b.toByteArray();
    }

    static void webSocket() throws Exception {
        check(WebSocket.accept("dGhlIHNhbXBsZSBub25jZQ==").equals("s3pPLMBiTxaQ9kYGzzhZRbK+xOo="), "RFC 6455's accept key");
        byte[] big = new byte[300];
        Arrays.fill(big, (byte) 7);
        ByteArrayOutputStream sent = new ByteArrayOutputStream();
        WebSocket ws = new WebSocket(null, new ByteArrayInputStream(join(frame(0x82, big), frame(0x02, new byte[] {1, 2}),
                frame(0x89, new byte[] {9}), frame(0x80, new byte[] {3}), frame(0x88, new byte[0]))), sent);
        check(Arrays.equals(ws.receive(), big), "16-bit length");
        check(Arrays.equals(ws.receive(), new byte[] {1, 2, 3}), "fragments with a ping between");
        byte[] pong = sent.toByteArray();
        check(pong.length == 7 && (pong[0] & 0xFF) == 0x8A && (pong[1] & 0xFF) == 0x81 && (pong[6] ^ pong[2]) == 9, "masked pong");
        check(ws.receive() == null, "close");
        for (int n : new int[] {0, 125, 126, 65535, 65536}) {
            ByteArrayOutputStream out = new ByteArrayOutputStream();
            new WebSocket(null, new ByteArrayInputStream(new byte[0]), out).send(new byte[n]);
            check(out.size() == n + 6 + (n < 126 ? 0 : n < 65536 ? 2 : 8), "frame of " + n);
        }
        for (byte[] bad : new byte[][] {frame(0x81, new byte[1]), frame(0x80, new byte[1]), hex("827f7fffffffffffffff"), hex("8205aa")}) {
            try {
                new WebSocket(null, new ByteArrayInputStream(bad), new ByteArrayOutputStream()).receive();
                throw new AssertionError("a bad frame was taken");
            } catch (IOException expected) {
            }
        }
    }

    static byte[] sized(byte[] m) {
        return ByteBuffer.allocate(4 + m.length).order(ByteOrder.LITTLE_ENDIAN).putInt(m.length).put(m).array();
    }

    static void packets() throws Exception {
        byte[] none = new byte[0];
        byte[] one = SteamConnection.pack(751, new Proto.Writer().varint(2, 5).toByteArray(), new Proto.Writer().varint(1, 1).toByteArray());
        check((one[3] & 0x80) != 0 && SteamConnection.unpack(one).get(0).emsg == 751, "protobuf flag");
        byte[] both = join(sized(one), sized(SteamConnection.pack(9600, none, none)));
        ByteArrayOutputStream zip = new ByteArrayOutputStream();
        try (GZIPOutputStream g = new GZIPOutputStream(zip)) { g.write(both); }
        for (Proto.Writer body : new Proto.Writer[] {new Proto.Writer().bytes(2, both),
                new Proto.Writer().varint(1, both.length).bytes(2, zip.toByteArray())}) {
            List<SteamConnection.Packet> l = SteamConnection.unpack(SteamConnection.pack(1, none, body.toByteArray()));
            check(l.size() == 2 && l.get(0).header.integer(2, 0) == 5 && l.get(0).body().integer(1, 0) == 1 && l.get(1).emsg == 9600, "Multi");
        }
        check(SteamConnection.parseServers("{\"serverlist\":[{\"endpoint\":\"cmp1-fra1.steamserver.net:27020\",\"legacy_endpoint\":\"x:1\"}]}")
                .equals(Arrays.asList("cmp1-fra1.steamserver.net:27020")), "server list");
    }

    // ---- achievements ----

    /** Binary KeyValues: "key", value pairs; an Object[] is an object, an Integer an int32. */
    static byte[] kv(Object... pairs) throws IOException {
        ByteArrayOutputStream b = new ByteArrayOutputStream();
        for (int k = 0; k < pairs.length; k += 2) {
            Object v = pairs[k + 1];
            b.write(v instanceof Object[] ? 0 : v instanceof Integer ? 2 : 1);
            b.write((pairs[k] + "\0").getBytes("UTF-8"));
            if (v instanceof Object[]) b.write(kv((Object[]) v));
            else if (v instanceof Integer) b.write(ByteBuffer.allocate(4).order(ByteOrder.LITTLE_ENDIAN).putInt((Integer) v).array());
            else b.write((v + "\0").getBytes("UTF-8"));
        }
        b.write(8);
        return b.toByteArray();
    }

    static Object[] o(Object... pairs) { return pairs; }

    static Object[] entry(Object bit, String api, String name) {
        return o("bit", bit, "name", api, "display", o("name", o("english", name, "french", name + " (fr)"), "desc", o("english", "Do it"), "hidden", "0"));
    }

    static byte[] schema() throws IOException {
        Object[] locked = o("bit", 2, "name", "C", "permission", "1", "display", o("name", o("english", "Three"), "hidden", "1"));
        byte[] inner = kv("1809700", o("gamename", "x", "stats", o(
                "1", o("type", "4", "Bits", o("0", entry(0, "A", "One"), "31", entry("31", "B", "Two"), "2", locked)),
                "2", o("type", "1", "name", "a_counter", "min", 0),
                "7", o("type", "4", "bits", o("5", entry(5, "D", "Four"))))));
        return Arrays.copyOf(inner, inner.length - 1);  // the root has no end of its own
    }

    /** Steam's side of the stats, as far as the client sees it. */
    static final class Server {
        final Map<Integer, Integer> values = new HashMap<>();
        final List<String> stored = new CopyOnWriteArrayList<>();
        int crc = 100, refuse = 1, outOfDate, late;
        Runnable meanwhile;  // another device, between a read and a write
        private Map<Integer, Integer> shown;

        synchronized SteamConnection.Packet request(int emsg, Proto.Writer body) throws IOException {
            Proto.Message m = Proto.Message.parse(body.toByteArray());
            check(m.number(1, 0) == 1809700, "the game's id");
            Proto.Writer w = new Proto.Writer().fixed64(1, 1809700);
            if (emsg == Stats.GET) {
                Map<Integer, Integer> now = shown != null && late-- > 0 ? shown : values;
                w.varint(2, 1).uint32(3, crc).bytes(4, schema());
                for (Map.Entry<Integer, Integer> e : now.entrySet()) {
                    w.message(5, new Proto.Writer().uint32(1, e.getKey()).uint32(2, e.getValue()));
                    Proto.Writer times = new Proto.Writer().uint32(1, e.getKey());
                    for (int k = 0; k < 32; k++) times.fixed32(2, (e.getValue() >>> k & 1) != 0 ? 1700000000 + k : 0);
                    w.message(6, times);
                }
            } else {
                check(emsg == Stats.STORE && !m.has(5), "never explicit_reset");
                if (meanwhile != null) {
                    meanwhile.run();
                    meanwhile = null;
                    crc++;
                }
                if (m.integer(4, 0) != crc) {
                    outOfDate++;
                    return new SteamConnection.Packet(821, Proto.Message.parse(new byte[0]), w.varint(2, 1).bool(5, true).toByteArray());
                }
                w.varint(2, refuse);
                if (refuse == 1) {
                    shown = new HashMap<>(values);
                    for (Proto.Message s : m.messages(6)) {
                        stored.add(s.integer(1, -1) + "=" + Integer.toHexString(s.integer(2, 0)));
                        values.put(s.integer(1, -1), s.integer(2, 0));
                    }
                    crc++;
                }
            }
            return new SteamConnection.Packet(emsg + 1, Proto.Message.parse(new byte[0]), w.toByteArray());
        }
    }

    static Stats stats(final Server server) {
        return new Stats(1809700, 42, new Stats.Link() {
            @Override
            public SteamConnection.Packet request(int emsg, Proto.Writer body) throws IOException { return server.request(emsg, body); }
        });
    }

    static int refused(Stats s, String api, boolean unlock, boolean forever) throws IOException {
        try {
            s.set(api, unlock);
        } catch (Stats.Refused e) {
            check(e.forever == forever, api + " forever");
            return e.result;
        }
        throw new AssertionError(api + " was not refused");
    }

    static void achievements() throws Exception {
        Proto.Message m = Proto.Message.parse(hex("1501000000" + "1200" + "120802000000" + "03000000" + "1504000000"));
        check(Arrays.equals(m.fixed32s(2), new int[] {1, 2, 3, 4}), "repeated fixed32, packed and not");
        for (int cut = 1; cut < schema().length - 1; cut += 7) {
            try {
                Stats.keyValues(Arrays.copyOf(schema(), cut));
                throw new AssertionError("a schema cut at " + cut + " was taken");
            } catch (IOException expected) {
            }
        }
        // One bit moves, the others stay: the top one (the sign) too.
        check(Stats.with(0x80000001, 5, true) == 0x80000021 && Stats.with(0x80000021, 5, false) == 0x80000001
                && Stats.with(0, 31, true) == 0x80000000 && Stats.with(-1, 31, false) == 0x7FFFFFFF && Stats.with(4, 2, true) == 4, "with");

        Server server = new Server();
        server.values.put(1, 0x40000001);  // A, and a bit the schema does not know
        server.values.put(2, 77);
        Stats s = stats(server);
        s.load();
        check(s.achievements().size() == 4, "the schema's achievements");
        Stats.Achievement a = s.find("A"), c = s.find("C");
        check(a.unlocked && a.time == 1700000000L && a.name("french").equals("One (fr)") && a.name("german").equals("One")
                && a.description("french").equals("Do it") && !a.restricted && !a.hidden, "A");
        check(c.hidden && c.restricted && !c.unlocked && c.bit == 2 && s.find("B").bit == 31 && s.find("D").stat == 7, "B, C, D");
        check(!s.set("A", true) && server.stored.isEmpty(), "unlocked already: nothing is sent");
        check(s.set("B", true) && server.values.get(1) == 0xC0000001 && s.find("B").unlocked, "the bits that were there stay");
        check(s.set("D", true) && server.values.get(7) == 0x20, "a stat without a value yet");
        check(s.set("A", false) && server.values.get(1) == 0xC0000000 && !s.find("A").unlocked && s.find("B").unlocked, "only A goes");
        check(server.values.get(2) == 77 && server.stored.equals(Arrays.asList("1=c0000001", "7=20", "1=c0000000")), "nothing else is written");
        check(refused(s, "C", true, true) == 15 && refused(s, "NOPE", true, true) == 2 && server.stored.size() == 3, "restricted and unknown");

        // Another device unlocks something between the read and the write: neither is lost.
        final Server busy = new Server();
        busy.meanwhile = new Runnable() {
            @Override
            public void run() { busy.values.put(1, 0x80000000); }
        };
        check(stats(busy).set("A", true) && busy.outOfDate == 1 && busy.values.get(1) == 0x80000001, "out of date");
        busy.refuse = 8;
        check(refused(stats(busy), "D", true, false) == 8, "refused");
        Server slow = new Server();
        slow.late = 1;
        slow.values.put(1, 0);
        check(stats(slow).set("A", true) && slow.stored.size() == 1, "shown late: waited for, not sent again");
    }

    static final class Earned implements SteamSession.Unlocked {
        final List<String> names = new CopyOnWriteArrayList<>();

        @Override
        public void unlocked(Stats.Achievement a) { names.add(a.name("english")); }
    }

    // Earned with no connection: kept, sent after the log on, and told once Steam has it.
    static void queue() throws Exception {
        Steam steam = new Steam();
        Earned told = new Earned();
        steam.server.values.put(1, 0x80000000);
        SteamSession s = new SteamSession(1809700, steam, told, steam);
        for (String api : new String[] {"A", "B", "C", "NOPE"}) s.unlock(api);
        for (int k = 0; k < 100 && steam.queue.size() < 4; k++) Thread.sleep(20);
        check(steam.queue.size() == 4 && steam.server.stored.isEmpty(), "written down");
        s.foreground(true);
        steam.waits("open", "5514");
        steam.server.refuse = 2;
        steam.says(751, result(1));
        for (int k = 0; k < 100 && steam.queue.size() > 1; k++) Thread.sleep(20);
        Thread.sleep(100);
        check(steam.queue.equals(Arrays.asList("A")) && told.names.isEmpty(), "a refused one is kept, the impossible ones are not");
        steam.server.refuse = 1;
        s.unlock("D");
        for (int k = 0; k < 100 && told.names.size() < 2; k++) Thread.sleep(20);
        check(steam.queue.isEmpty() && told.names.equals(Arrays.asList("One", "Four")), "told: " + told.names);
        check(steam.server.values.get(1) == 0x80000001, "added to what was there");
        check(steam.did.equals(Arrays.asList("open", "5514")), "the connection stayed");
    }

    // Every other one unlocked: the last one follows by itself, but only when one is earned.
    static void completion() throws Exception {
        for (final boolean last : new boolean[] {true, false}) {
            Steam steam = new Steam();
            Earned told = new Earned();
            steam.server.values.put(1, last ? 0x80000004 : 4);  // B and C, or only C; D is missing
            SteamSession s = new SteamSession(1809700, steam, told, steam);
            s.completion("A");
            s.foreground(true);
            steam.waits("open", "5514");
            steam.says(751, result(1));
            Thread.sleep(100);
            check(steam.server.stored.isEmpty(), "nothing earned, nothing sent");
            s.unlock("D");
            for (int k = 0; k < 100 && told.names.size() < (last ? 2 : 1); k++) Thread.sleep(20);
            Thread.sleep(100);
            check(told.names.equals(last ? Arrays.asList("Four", "One") : Arrays.asList("Four")), "completion: " + told.names);
        }
    }

    static void rules() throws Exception {
        try (Reader in = new InputStreamReader(new FileInputStream("games/p3p/achievements.txt"), "UTF-8")) {
            Rules r = Rules.read(in);
            for (int k = 1; k <= 35; k++) check(r.trophy(k).api.equals(String.format("ACHIEVEMENT_%03d", k)), "the rule of trophy " + k);
            check(r.trophy(0) == null && r.trophy(36) == null && r.trophy(15).title.equals("Flawless"), "rules");
        }
        Rules r = Rules.read(new StringReader("# x\n\nX = all | verified | All: y\nY = trophy 3 | unverified | a | b\n"));
        check(r.completion().equals("X") && !r.trophy(3).verified && r.trophy(3).api.equals("Y"), "states");
        check(Rules.read(new StringReader("X = all | unverified | All")).completion() == null, "an unverified completion");
        for (String bad : new String[] {"X", "X = trophy 1", "X = trophy 1 | yes | a", "X = 1 | verified | a", "= all | verified | a",
                "X = trophy 1 | verified | a\nY = trophy 1 | verified | b"}) {
            try {
                Rules.read(new StringReader(bad));
            } catch (IOException expected) {
                continue;
            }
            throw new AssertionError("a bad rule was taken: " + bad);
        }
    }

    /** The launcher's own connection: it answers the log on at once. */
    static void manager() throws Exception {
        final int[] answer = {1}, opened = {0};
        final Steam steam = new Steam();
        SteamSession.Opener opener = new SteamSession.Opener() {
            @Override
            public SteamSession.Wire open(final SteamConnection.Listener l) throws IOException {
                opened[0]++;
                final SteamSession.Wire w = steam.open(l);
                return new SteamSession.Wire() {
                    @Override
                    public void send(int emsg, Proto.Writer body) throws IOException {
                        if (emsg == SteamConnection.LOG_ON) {
                            check(Proto.Message.parse(body.toByteArray()).integer(2, 0) != steam.loginId(), "not the game's log on id");
                            l.onMessage(null, new SteamConnection.Packet(751, Proto.Message.parse(new byte[0]), result(answer[0]).toByteArray()));
                        }
                        w.send(emsg, body);
                    }

                    @Override
                    public SteamConnection.Packet request(int emsg, Proto.Writer body) throws IOException {
                        if (steam.offline) throw new IOException("gone");
                        return w.request(emsg, body);
                    }

                    @Override public void session(long steamId, int sessionId) {}
                    @Override public void close() { w.close(); steam.offline = false; }
                    @Override public boolean is(SteamConnection c) { return true; }
                };
            }
        };
        SteamStats m = new SteamStats(1809700, steam, opener);
        check(m.load().size() == 4 && m.set("A", true).get(0).unlocked && !m.set("A", false).get(0).unlocked, "load, unlock, remove");
        check(opened[0] == 1 && !steam.did.contains("play 1809700"), "one connection, nothing shown as played");
        steam.offline = true;  // it died unnoticed
        check(m.load().size() == 4 && opened[0] == 2, "opened again");
        m.close();
        check(steam.did.get(steam.did.size() - 2).equals("706"), "logged off");
        answer[0] = 15;
        try {
            m.load();
            throw new AssertionError("a refused log on was taken");
        } catch (SteamLogin.Refused e) {
            check(e.result == 15 && steam.rejected, "the token is marked as refused");
        }
    }

    // ---- the session, with a pretend Steam ----

    static final class Steam implements SteamSession.Opener, SteamSession.Store {
        final List<String> did = new CopyOnWriteArrayList<>();
        volatile SteamConnection.Listener listener;
        volatile boolean offline, rejected;
        final Server server = new Server();
        final List<String> queue = new CopyOnWriteArrayList<>();

        @Override
        public SteamSession.Wire open(SteamConnection.Listener l) throws IOException {
            if (offline) throw new IOException("no network");
            listener = l;
            did.add("open");
            return new SteamSession.Wire() {
                @Override
                public void send(int emsg, Proto.Writer body) throws IOException {
                    if (emsg != SteamConnection.GAMES_PLAYED) {
                        did.add("" + emsg);
                        return;
                    }
                    List<Proto.Message> games = Proto.Message.parse(body.toByteArray()).messages(1);
                    did.add("play " + (games.isEmpty() ? 0 : games.get(0).number(2, 0)));
                }

                @Override
                public SteamConnection.Packet request(int emsg, Proto.Writer body) throws IOException { return server.request(emsg, body); }

                @Override
                public void session(long steamId, int sessionId) {}

                @Override
                public void close() { did.add("close"); }

                @Override
                public boolean is(SteamConnection c) { return true; }
            };
        }

        void says(int emsg, Proto.Writer body) throws Exception {
            listener.onMessage(null, new SteamConnection.Packet(emsg, Proto.Message.parse(new byte[0]), body.toByteArray()));
        }

        void waits(String... expected) throws Exception {
            List<String> want = Arrays.asList(expected);
            for (int k = 0; k < 100 && !did.equals(want); k++) Thread.sleep(20);
            check(did.equals(want), "expected " + want + ", got " + did);
        }

        @Override public String token() { return "token"; }
        @Override public String account() { return "someone"; }
        @Override public int loginId() { return 7; }
        @Override public byte[] machineId() { return new byte[0]; }
        @Override public void rejected() { rejected = true; }
        @Override public List<String> queued() { return new ArrayList<>(queue); }
        @Override public void queue(String api) { if (!queue.contains(api)) queue.add(api); }
        @Override public void unqueue(String api) { queue.remove(api); }
        @Override public void log(String line) { check(!line.contains("token"), "the token in the log"); }
    }

    static Proto.Writer result(int r) { return new Proto.Writer().varint(1, r); }

    static Proto.Writer blocked(boolean b) { return new Proto.Writer().bool(2, b).varint(3, b ? 570 : 0); }

    static void session() throws Exception {
        Steam steam = new Steam();
        SteamSession s = new SteamSession(1809700, steam, null, steam);
        s.foreground(true);
        steam.waits("open", "5514");
        steam.says(751, result(1));
        steam.says(9600, blocked(false));
        steam.waits("open", "5514", "716", "play 1809700");
        steam.says(9600, blocked(false));  // told again, not sent again
        s.foreground(false);
        steam.waits("open", "5514", "716", "play 1809700", "play 0");
        s.foreground(true);
        steam.waits("open", "5514", "716", "play 1809700", "play 0", "716", "play 1809700");

        // Playing elsewhere: nothing is announced, and no message that would stop the other device, until it ends.
        steam = new Steam();
        s = new SteamSession(1809700, steam, null, steam);
        s.foreground(true);
        steam.waits("open", "5514");
        steam.says(751, result(1));
        steam.says(9600, blocked(true));
        s.foreground(false);
        s.foreground(true);
        Thread.sleep(300);
        steam.waits("open", "5514");
        steam.says(9600, blocked(false));
        steam.waits("open", "5514", "716", "play 1809700");

        // The other device starts later: Steam logs this session off, and it does not fight for it.
        steam.says(757, result(6));
        Thread.sleep(300);
        steam.waits("open", "5514", "716", "play 1809700", "close");

        // A refused token is not tried again.
        steam = new Steam();
        s = new SteamSession(1809700, steam, null, steam);
        s.foreground(true);
        steam.waits("open", "5514");
        steam.says(751, result(15));
        steam.waits("open", "5514", "close");
        check(steam.rejected, "rejected");
        s.foreground(false);
        s.foreground(true);
        Thread.sleep(200);
        steam.waits("open", "5514", "close");
    }

    // No network at first, a silent Steam, then a lost connection: about 16 s of real waiting.
    static void recovery() throws Exception {
        Steam steam = new Steam();
        steam.offline = true;
        SteamSession s = new SteamSession(1809700, steam, null, steam);
        s.foreground(true);
        Thread.sleep(500);
        check(steam.did.isEmpty(), "offline");
        steam.offline = false;
        Thread.sleep(SteamSession.FIRST_RETRY_MS);
        steam.waits("open", "5514");
        steam.says(751, result(1));
        Thread.sleep(SteamSession.STATE_WAIT_MS);
        steam.waits("open", "5514", "716", "play 1809700");
        steam.listener.onClosed(null);
        steam.waits("open", "5514", "716", "play 1809700", "close");
        Thread.sleep(SteamSession.FIRST_RETRY_MS);
        steam.waits("open", "5514", "716", "play 1809700", "close", "open", "5514");
    }

    public static void main(String[] args) throws Exception {
        // "recovery" waits for real time: on its own, so that it can run next to the others.
        if (args.length > 0 && args[0].equals("recovery")) {
            recovery();
        } else {
            proto();
            webSocket();
            packets();
            achievements();
            queue();
            completion();
            rules();
            manager();
            session();
        }
        System.out.println("steam checks passed");
    }
}
