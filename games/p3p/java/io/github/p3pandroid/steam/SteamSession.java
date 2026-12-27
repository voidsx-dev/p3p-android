package io.github.p3pandroid.steam;

import java.io.IOException;
import java.util.List;
import java.util.concurrent.ScheduledFuture;
import java.util.concurrent.ScheduledThreadPoolExecutor;
import java.util.concurrent.ThreadFactory;
import java.util.concurrent.TimeUnit;

/**
 * The player's Steam session while the game runs: logs on with the refresh token, shows the game while it is in the
 * foreground, takes it away when it leaves, and comes back after the network was lost. Everything happens on a thread of
 * its own and no error leaves it: the game never waits for Steam nor notices that it failed.
 *
 * Achievements earned (unlock) are written down first and taken off the list once Steam has them, so that one earned
 * without a network is not lost. This class only ever adds them.
 *
 * Playing on another device: Steam says so (PlayingSessionState, "blocked") after the log on and whenever it changes.
 * While blocked the game is not announced; Steam's message that would stop the other session is not used anywhere.
 */
public final class SteamSession implements SteamConnection.Listener {
    /** The account as it is stored (Account.java); called on the session's thread. */
    public interface Store {
        /** Null when there is no token, or it cannot be read. */
        String token();

        String account();

        int loginId();

        byte[] machineId();

        /** Steam no longer takes the token: the player has to log in again. */
        void rejected();

        void log(String line);

        /** Achievements of this account that Steam does not have yet, by their API name. */
        List<String> queued();

        void queue(String api);

        void unqueue(String api);
    }

    /** Told, on the session's thread, once Steam has an achievement that was just earned. */
    public interface Unlocked {
        void unlocked(Stats.Achievement a);
    }

    /** Opens connections: SteamConnection.open, or a pretend Steam in the tests. */
    interface Opener {
        Wire open(SteamConnection.Listener listener) throws IOException;
    }

    /** What the session does with a connection. */
    interface Wire extends Stats.Link {
        void send(int emsg, Proto.Writer body) throws IOException;

        void session(long steamId, int sessionId);

        void close();

        boolean is(SteamConnection c);
    }

    // EResult
    private static final int INVALID_PASSWORD = 5, LOGGED_IN_ELSEWHERE = 6, ACCESS_DENIED = 15, REVOKED = 26, EXPIRED = 27,
            REPLACED = 34, RATE_LIMIT = 84, THROTTLED = 87, INVALID_SIGNATURE = 121;
    // SteamID of "some individual account, public universe, desktop": the token says which one.
    private static final long ANY_ACCOUNT = 0x0110000100000000L;
    static final long STATE_WAIT_MS = 5000, BLOCKED_WAIT_MS = 30000, LINGER_MS = 60000, FIRST_RETRY_MS = 5000, MAX_RETRY_MS = 60000,
            ELSEWHERE_RETRY_MS = 120000, LIMITED_RETRY_MS = 15 * 60000;

    private final int app;
    private final Store store;
    private final Opener opener;
    private final Unlocked listener;
    private final ScheduledThreadPoolExecutor thread;
    // All of these belong to `thread`.
    private boolean foreground, loggedOn, blocked, stateKnown, announced, gaveUp;
    private Wire wire;
    private Stats stats;  // of this connection, once logged on
    private String completion;
    private int generation;  // of the connection: late events of an older one are ignored
    private long retry = FIRST_RETRY_MS, notBefore;  // System.nanoTime() / 1000000
    private ScheduledFuture<?> reconnect, heartbeat, linger;

    static final Opener REAL = new Opener() {
        @Override
        public Wire open(SteamConnection.Listener listener) throws IOException {
            final SteamConnection c = SteamConnection.open(listener);
            return new Wire() {
                @Override
                public void send(int emsg, Proto.Writer body) throws IOException { c.send(emsg, body); }

                @Override
                public SteamConnection.Packet request(int emsg, Proto.Writer body) throws IOException { return c.request(emsg, body); }

                @Override
                public void session(long steamId, int sessionId) { c.session(steamId, sessionId); }

                @Override
                public void close() { c.close(); }

                @Override
                public boolean is(SteamConnection other) { return other == c; }
            };
        }
    };

    public SteamSession(int app, Store store, Unlocked listener) { this(app, store, listener, REAL); }

    SteamSession(int app, Store store, Unlocked listener, Opener opener) {
        this.listener = listener;
        this.app = app;
        this.store = store;
        this.opener = opener;
        thread = new ScheduledThreadPoolExecutor(1, new ThreadFactory() {
            @Override
            public Thread newThread(Runnable r) {
                Thread t = new Thread(r, "steam");
                t.setDaemon(true);
                t.setPriority(Thread.MIN_PRIORITY);
                return t;
            }
        });
        thread.setRemoveOnCancelPolicy(true);
    }

    private interface Step {
        void run() throws IOException;
    }

    // Runs `s` on the session's thread. Whatever goes wrong ends the connection, and only that.
    private ScheduledFuture<?> post(final Step s, long delay) {
        return thread.schedule(new Runnable() {
            @Override
            public void run() {
                try {
                    s.run();
                } catch (Throwable e) {
                    try {
                        store.log("steam: " + e.getClass().getSimpleName() + ": " + e.getMessage());
                        drop();
                    } catch (Throwable ignored) {
                    }
                }
            }
        }, delay, TimeUnit.MILLISECONDS);
    }

    private static void cancel(ScheduledFuture<?> f) {
        if (f != null) f.cancel(false);
    }

    /** The game came to the front, or left it. Returns at once. */
    public void foreground(final boolean on) {
        post(new Step() {
            @Override
            public void run() throws IOException {
                if (foreground == on) return;
                foreground = on;
                cancel(linger);
                if (on) {
                    if (wire == null) connect();
                    else announce();
                } else {
                    cancel(reconnect);
                    announce();
                    // A look at another app does not log off and on again.
                    linger = post(new Step() {
                        @Override
                        public void run() throws IOException { logOff(); }
                    }, LINGER_MS);
                }
            }
        }, 0);
    }

    /** An achievement was earned in the game. Returns at once; it reaches Steam now, or when there is a connection. */
    public void unlock(final String api) {
        post(new Step() {
            @Override
            public void run() throws IOException {
                store.queue(api);
                sendQueued();
            }
        }, 0);
    }

    /** The achievement for having all the others: added when one that is earned completes them. Null: none. */
    public void completion(final String api) {
        post(new Step() {
            @Override
            public void run() { completion = api; }
        }, 0);
    }

    private boolean completed() {
        if (completion == null) return false;
        for (Stats.Achievement a : stats.achievements()) if (a.unlocked == a.api.equals(completion)) return false;
        return stats.find(completion) != null;
    }

    private void sendQueued() throws IOException {
        if (wire == null || stats == null) return;
        boolean any = false;
        for (String api : store.queued()) {
            try {
                boolean changed = stats.set(api, true);
                store.unqueue(api);
                store.log("steam: " + api + (changed ? " unlocked" : " was unlocked already"));
                any |= changed;
                if (changed && listener != null) listener.unlocked(stats.find(api));
            } catch (Stats.Refused e) {  // kept for the next log on, unless it can never be
                store.log("steam: " + e.getMessage());
                if (e.forever) store.unqueue(api);
            }
        }
        if (any && completed()) {
            store.queue(completion);
            sendQueued();
        }
    }

    private void connect() throws IOException {
        if (!foreground || wire != null || gaveUp) return;
        long wait = notBefore - System.nanoTime() / 1000000L;
        if (notBefore != 0 && wait > 0) {  // leaving the game and coming back does not skip the wait
            reconnectIn(wait);
            return;
        }
        String token = store.token();
        if (token == null) return;
        wire = opener.open(this);
        final int mine = ++generation;
        loggedOn = announced = stateKnown = false;
        int id = store.loginId();
        // The log on's own id (the "private IP") tells this session from the player's others behind the same router:
        // with the same one, Steam would log the other off.
        logOn(wire, store, token, id);
        post(new Step() {
            @Override
            public void run() throws IOException {
                if (mine == generation && wire != null && !loggedOn) throw new IOException("no answer to the log on");
            }
        }, 20000);
    }

    static void logOn(Wire wire, Store store, String token, int id) throws IOException {
        wire.session(ANY_ACCOUNT, 0);
        wire.send(SteamConnection.LOG_ON, new Proto.Writer().uint32(1, SteamConnection.PROTOCOL).uint32(2, id)
                .uint32(3, 0).uint32(5, 1771).string(6, "english").uint32(7, SteamLogin.OS_ANDROID).bool(8, true)
                .message(11, new Proto.Writer().fixed32(1, id)).bytes(30, store.machineId())
                .string(50, store.account()).string(96, "P3P Android").bool(102, true).string(108, token));
    }

    /** The interval Steam asks for in its answer to the log on, in ms. */
    static long heartbeat(Proto.Message m) { return 1000L * Math.max(5, Math.min(60, m.integer(2, 9))); }

    static boolean tokenRefused(int result) {
        return result == INVALID_PASSWORD || result == ACCESS_DENIED || result == REVOKED || result == EXPIRED
                || result == INVALID_SIGNATURE;
    }

    @Override
    public void onMessage(final SteamConnection from, final SteamConnection.Packet p) {
        if (p.emsg != SteamConnection.LOG_ON_RESPONSE && p.emsg != SteamConnection.LOGGED_OFF
                && p.emsg != SteamConnection.PLAYING_SESSION_STATE) return;
        post(new Step() {
            @Override
            public void run() throws IOException {
                if (wire == null || !wire.is(from)) return;
                if (p.emsg == SteamConnection.LOG_ON_RESPONSE) onLogOn(p);
                else if (p.emsg == SteamConnection.LOGGED_OFF) onLoggedOff(p.body().integer(1, SteamConnection.FAIL));
                else onPlayingState(p.body());
            }
        }, 0);
    }

    @Override
    public void onClosed(final SteamConnection from) {
        post(new Step() {
            @Override
            public void run() throws IOException {
                if (wire != null && wire.is(from)) throw new IOException("connection closed");
            }
        }, 0);
    }

    private void onLogOn(SteamConnection.Packet p) throws IOException {
        Proto.Message m = p.body();
        int result = m.integer(1, SteamConnection.FAIL);
        if (result != SteamConnection.OK) {
            store.log("steam: log on refused, result " + result);
            refused(result);
            return;
        }
        store.log("steam: logged on");
        loggedOn = true;
        retry = FIRST_RETRY_MS;
        wire.session(p.header.number(1, 0), p.header.integer(2, 0));
        stats = new Stats(app, p.header.number(1, 0), wire);
        final int mine = generation;
        final long every = heartbeat(m);
        heartbeat = post(new Step() {
            @Override
            public void run() throws IOException {
                if (mine != generation || wire == null) return;
                wire.send(SteamConnection.HEARTBEAT, new Proto.Writer().bool(1, true));
                heartbeat = post(this, every);
            }
        }, every);
        // Steam tells right after the log on when another device is playing. Without word of it, nobody is (longer waited
        // for when it was blocked before). Being wrong is harmless: Steam logs this session off, not the other one.
        post(new Step() {
            @Override
            public void run() throws IOException {
                if (mine != generation || wire == null || stateKnown) return;
                stateKnown = true;
                blocked = false;
                announce();
            }
        }, blocked ? BLOCKED_WAIT_MS : STATE_WAIT_MS);
        sendQueued();
    }

    private void onPlayingState(Proto.Message m) throws IOException {
        boolean now = m.bool(2);
        if (now != blocked) store.log(now ? "steam: playing on another device, not announced here" : "steam: free to play here");
        blocked = now;
        stateKnown = true;
        if (blocked) announced = false;
        announce();
    }

    private void onLoggedOff(int result) {
        store.log("steam: logged off by Steam, result " + result);
        if (result == LOGGED_IN_ELSEWHERE) {  // another device started playing: it keeps the session
            blocked = true;
            retry = ELSEWHERE_RETRY_MS;
        }
        refused(result);
    }

    private void refused(int result) {
        if (tokenRefused(result)) {
            gaveUp = true;
            store.rejected();
        } else if (result == RATE_LIMIT || result == THROTTLED || result == REPLACED) {
            retry = LIMITED_RETRY_MS;
        }
        drop();
    }

    // Tells Steam what is being played, when that changed: the game in the foreground, nothing otherwise.
    private void announce() throws IOException {
        if (wire == null || !loggedOn || !stateKnown || blocked || announced == foreground) return;
        Proto.Writer games = new Proto.Writer();
        if (foreground) {
            // Online, or the friends would see "offline" and no game.
            wire.send(SteamConnection.CHANGE_STATUS, new Proto.Writer().uint32(1, 1).bool(5, true));
            games.message(1, new Proto.Writer().fixed64(2, app));
        }
        wire.send(SteamConnection.GAMES_PLAYED, games.uint32(2, SteamLogin.OS_ANDROID));
        announced = foreground;
        store.log(foreground ? "steam: game shown" : "steam: game cleared");
    }

    private void close() {
        cancel(heartbeat);
        generation++;
        loggedOn = announced = stateKnown = false;
        Wire w = wire;
        wire = null;
        stats = null;
        if (w != null) w.close();
    }

    private void logOff() throws IOException {
        if (wire == null) return;
        if (loggedOn) wire.send(SteamConnection.LOG_OFF, new Proto.Writer());
        close();
    }

    // The connection is gone: try again while the game is in front, waiting longer each time.
    private void drop() {
        close();
        notBefore = System.nanoTime() / 1000000L + retry;
        if (foreground && !gaveUp) reconnectIn(retry);
        retry = Math.max(retry, Math.min(MAX_RETRY_MS, retry * 2));
    }

    private void reconnectIn(long ms) {
        cancel(reconnect);
        reconnect = post(new Step() {
            @Override
            public void run() throws IOException { connect(); }
        }, ms);
    }
}
