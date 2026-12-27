package io.github.p3pandroid.steam;

import java.io.IOException;
import java.nio.ByteBuffer;
import java.nio.ByteOrder;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

/**
 * The achievements of a game and the player's state, as Steam has them. An achievement is a bit of a stat; which one, its
 * name and its texts come from the game's schema, never from here. A change always starts from the value Steam has at that
 * moment, moves one bit of it, and counts only once Steam shows it back.
 */
public final class Stats {
    /** Sends a request on a logged on connection and waits for its answer. */
    interface Link {
        SteamConnection.Packet request(int emsg, Proto.Writer body) throws IOException;
    }

    public static final class Achievement {
        /** The game's own name for it (ACHIEVEMENT_000). */
        public final String api;
        /** Steam does not tell its description until it is unlocked. */
        public final boolean hidden;
        /** Only the game's own servers may change it. */
        public final boolean restricted;
        public final boolean unlocked;
        /** When, in seconds since 1970; 0 when it is not known. */
        public final long time;
        final int stat, bit;
        private final Map<String, Object> names, descriptions;

        Achievement(int stat, int bit, Map<String, Object> entry, boolean restricted, boolean unlocked, long time) {
            Map<String, Object> display = child(entry, "display");
            this.stat = stat;
            this.bit = bit;
            this.restricted = restricted;
            this.unlocked = unlocked;
            this.time = time;
            api = text(entry, "name");
            hidden = text(display, "hidden").equals("1");
            names = child(display, "name");
            descriptions = child(display, "desc");
        }

        /** In one of Steam's languages ("english", "brazilian"...), else in English. */
        public String name(String language) {
            String s = in(names, language);
            return s.isEmpty() ? api : s;
        }

        public String description(String language) { return in(descriptions, language); }

        private static String in(Map<String, Object> texts, String language) {
            String s = text(texts, language);
            return s.isEmpty() ? text(texts, "english") : s;
        }
    }

    /** Steam did not take a change; `result` is its EResult. */
    public static final class Refused extends IOException {
        public final int result;
        /** Asking again would not help. */
        public final boolean forever;

        Refused(String why, int result, boolean forever) {
            super(why + ", result " + result);
            this.result = result;
            this.forever = forever;
        }
    }

    static final int GET = 818, STORE = 5466;
    private static final int ACCESS_DENIED = 15, TRIES = 4;

    private final int app;
    private final long steamId;
    private final Link link;
    private int crc;
    private Map<Integer, Integer> values = new HashMap<>();
    private List<Achievement> achievements = new ArrayList<>();

    Stats(int app, long steamId, Link link) {
        this.app = app;
        this.steamId = steamId;
        this.link = link;
    }

    /** As of the last load(). */
    List<Achievement> achievements() { return achievements; }

    Achievement find(String api) {
        for (Achievement a : achievements)
            if (a.api.equals(api)) return a;
        return null;
    }

    void load() throws IOException {
        Proto.Message m = link.request(GET, new Proto.Writer().fixed64(1, app).varint(3, -1).fixed64(4, steamId)).body();
        int result = m.integer(2, SteamConnection.FAIL);
        if (result != SteamConnection.OK) throw new Refused("the achievements were refused", result, false);
        Map<Integer, Integer> now = new HashMap<>();
        for (Proto.Message s : m.messages(5)) now.put(s.integer(1, -1), s.integer(2, 0));
        Map<Integer, int[]> times = new HashMap<>();
        for (Proto.Message b : m.messages(6)) times.put(b.integer(1, -1), b.fixed32s(2));
        // An unlock Steam dates but has no value for: the bit is on.
        for (Map.Entry<Integer, int[]> e : times.entrySet()) {
            if (now.containsKey(e.getKey())) continue;
            int value = 0;
            for (int k = 0; k < e.getValue().length && k < 32; k++) if (e.getValue()[k] != 0) value |= 1 << k;
            now.put(e.getKey(), value);
        }
        achievements = parse(m.bytes(4), now, times);
        values = now;
        crc = m.integer(3, 0);
    }

    /**
     * Unlocks or removes one achievement. True when this changed it, false when it was so already.
     * Never sends explicit_reset, nor any stat but the one the achievement is a bit of.
     */
    boolean set(String api, boolean unlock) throws IOException {
        boolean sent = false;
        for (int k = 0; k < TRIES; k++) {
            load();
            Achievement a = find(api);
            if (a == null) throw new Refused(api + " is not in the schema", SteamConnection.FAIL, true);
            if (a.unlocked == unlock) return sent;
            if (sent) {  // taken, but not shown yet
                pause();
                continue;
            }
            if (a.restricted) throw new Refused(api + " can only be changed by the game's servers", ACCESS_DENIED, true);
            Integer value = values.get(a.stat);
            Proto.Message m = link.request(STORE, new Proto.Writer().fixed64(1, app).fixed64(2, steamId).fixed64(3, steamId)
                    .uint32(4, crc).message(6, new Proto.Writer().uint32(1, a.stat)
                            .uint32(2, with(value == null ? 0 : value, a.bit, unlock)))).body();
            if (m.bool(5)) continue;  // changed on another device meanwhile: from the new value again
            int result = m.integer(2, SteamConnection.FAIL);
            if (result != SteamConnection.OK) throw new Refused(api + " was refused", result, false);
            if (!m.messages(4).isEmpty()) throw new Refused(api + " did not pass Steam's validation", result, false);
            sent = true;
        }
        throw new Refused(api + " was not confirmed", SteamConnection.FAIL, false);
    }

    /** `value` with one bit moved and the others as they were. */
    static int with(int value, int bit, boolean on) { return on ? value | 1 << bit : value & ~(1 << bit); }

    private static void pause() throws IOException {
        try {
            Thread.sleep(1000);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            throw new IOException("interrupted");
        }
    }

    // ---- the schema: Valve's binary KeyValues ----

    static List<Achievement> parse(byte[] schema, Map<Integer, Integer> values, Map<Integer, int[]> times) throws IOException {
        List<Achievement> out = new ArrayList<>();
        for (Object game : keyValues(schema).values()) {
            if (!(game instanceof Map)) continue;
            Map<String, Object> stats = child(cast(game), "stats");
            for (String id : stats.keySet()) {
                Map<String, Object> stat = child(stats, id), bits = child(stat, "bits");
                if (bits.isEmpty()) continue;
                int number = number(id);
                int[] when = times.get(number);
                Integer value = values.get(number);
                for (String key : bits.keySet()) {
                    Map<String, Object> entry = child(bits, key);
                    String at = text(entry, "bit");
                    int bit = number(at.isEmpty() ? key : at);
                    if (bit > 31) throw new IOException("steam: bit " + bit + " in the schema");
                    if (text(entry, "name").isEmpty()) continue;
                    out.add(new Achievement(number, bit, entry, restricted(stat) || restricted(entry),
                            value != null && (value >>> bit & 1) != 0, when == null || bit >= when.length ? 0 : when[bit] & 0xFFFFFFFFL));
                }
            }
        }
        return out;
    }

    // Who may set it: the player's client (0), or only a game server (1) or an official one (2).
    private static boolean restricted(Map<String, Object> entry) {
        String s = text(entry, "permission");
        return !s.isEmpty() && !s.equals("0");
    }

    private static int number(String s) throws IOException {
        try {
            int n = Integer.parseInt(s);
            if (n >= 0) return n;
        } catch (NumberFormatException ignored) {
        }
        throw new IOException("steam: a number was expected in the schema");
    }

    @SuppressWarnings("unchecked")
    private static Map<String, Object> cast(Object o) { return (Map<String, Object>) o; }

    static Map<String, Object> child(Map<String, Object> m, String key) {
        Object o = m.get(key);
        return o instanceof Map ? cast(o) : new HashMap<String, Object>();
    }

    static String text(Map<String, Object> m, String key) {
        Object o = m.get(key);
        return o == null || o instanceof Map ? "" : o.toString();
    }

    /** Keys in lower case: KeyValues does not tell them apart. */
    static Map<String, Object> keyValues(byte[] data) throws IOException {
        try {
            return object(ByteBuffer.wrap(data).order(ByteOrder.LITTLE_ENDIAN), 0);
        } catch (java.nio.BufferUnderflowException e) {
            throw new IOException("steam: the schema is cut");
        }
    }

    private static Map<String, Object> object(ByteBuffer b, int depth) throws IOException {
        if (depth > 32) throw new IOException("steam: the schema is too deep");
        Map<String, Object> out = new LinkedHashMap<>();
        while (depth > 0 || b.hasRemaining()) {
            int type = b.get();
            if (type == 8 || type == 11) return out;
            String key = string(b).toLowerCase(Locale.ROOT);
            if (type == 0) out.put(key, object(b, depth + 1));
            else if (type == 1) out.put(key, string(b));
            else if (type == 2 || type == 4 || type == 6) out.put(key, b.getInt());
            else if (type == 3) out.put(key, b.getFloat());
            else if (type == 7 || type == 10) out.put(key, b.getLong());
            else throw new IOException("steam: unknown type " + type + " in the schema");
        }
        return out;
    }

    private static String string(ByteBuffer b) {
        int from = b.position();
        while (b.get() != 0) { }
        return new String(b.array(), from, b.position() - 1 - from, StandardCharsets.UTF_8);
    }
}
