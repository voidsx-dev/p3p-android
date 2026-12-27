package io.github.p3pandroid.steam;

import java.io.Closeable;
import java.io.IOException;
import java.util.List;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ScheduledThreadPoolExecutor;
import java.util.concurrent.TimeUnit;

/**
 * The player's achievements for the launcher's screen: a connection of its own, next to the game's if it is running. It
 * shows nothing being played. The calls block: one at a time, never on the UI thread.
 */
public final class SteamStats implements Closeable {
    private static final int LOG_ON_MS = 20000;

    private final int app;
    private final SteamSession.Store store;
    private final SteamSession.Opener opener;
    private Link link;

    public SteamStats(int app, SteamSession.Store store) { this(app, store, SteamSession.REAL); }

    SteamStats(int app, SteamSession.Store store, SteamSession.Opener opener) {
        this.app = app;
        this.store = store;
        this.opener = opener;
    }

    public List<Stats.Achievement> load() throws IOException {
        return run(new Work() {
            @Override
            public void on(Stats stats) throws IOException { stats.load(); }
        });
    }

    /** Unlocks or removes one achievement and returns them all as Steam has them afterwards. */
    public List<Stats.Achievement> set(final String api, final boolean unlock) throws IOException {
        return run(new Work() {
            @Override
            public void on(Stats stats) throws IOException {
                stats.set(api, unlock);
                store.log("steam: " + api + (unlock ? " unlocked" : " removed") + " by hand");
            }
        });
    }

    @Override
    public synchronized void close() {
        if (link == null) return;
        try {
            link.wire.send(SteamConnection.LOG_OFF, new Proto.Writer());
        } catch (IOException ignored) {
        }
        drop();
    }

    private interface Work {
        void on(Stats stats) throws IOException;
    }

    // A connection left open for a while may be dead without anyone knowing: then once more, on a new one.
    private synchronized List<Stats.Achievement> run(Work work) throws IOException {
        for (boolean fresh = link == null; ; fresh = true) {
            if (link == null) link = new Link();
            try {
                work.on(link.stats);
                return link.stats.achievements();
            } catch (Stats.Refused e) {
                throw e;
            } catch (IOException e) {
                drop();
                if (fresh) throw e;
            }
        }
    }

    private void drop() {
        link.beat.shutdownNow();
        link.wire.close();
        link = null;
    }

    private final class Link implements SteamConnection.Listener {
        final SteamSession.Wire wire;
        final Stats stats;
        final ScheduledThreadPoolExecutor beat = new ScheduledThreadPoolExecutor(1);
        private final CountDownLatch answered = new CountDownLatch(1);
        private volatile SteamConnection.Packet logOn;

        Link() throws IOException {
            String token = store.token();
            if (token == null) throw new SteamLogin.Refused(SteamLogin.EXPIRED);
            wire = opener.open(this);
            boolean done = false;
            try {
                // Not the game's log on id: Steam would end the game's session.
                SteamSession.logOn(wire, store, token, store.loginId() ^ 0x40000000);
                if (!answered.await(LOG_ON_MS, TimeUnit.MILLISECONDS) || logOn == null) throw new IOException("no answer to the log on");
                Proto.Message m = logOn.body();
                int result = m.integer(1, SteamConnection.FAIL);
                if (result != SteamConnection.OK) {
                    if (SteamSession.tokenRefused(result)) store.rejected();
                    throw new SteamLogin.Refused(result);
                }
                long steamId = logOn.header.number(1, 0);
                wire.session(steamId, logOn.header.integer(2, 0));
                stats = new Stats(app, steamId, wire);
                long every = SteamSession.heartbeat(m);
                beat.scheduleWithFixedDelay(new Runnable() {
                    @Override
                    public void run() {
                        try {
                            wire.send(SteamConnection.HEARTBEAT, new Proto.Writer().bool(1, true));
                        } catch (IOException ignored) {  // the next call finds out
                        }
                    }
                }, every, every, TimeUnit.MILLISECONDS);
                done = true;
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
                throw new IOException("interrupted");
            } finally {
                if (!done) {
                    beat.shutdownNow();
                    wire.close();
                }
            }
        }

        @Override
        public void onMessage(SteamConnection from, SteamConnection.Packet p) {
            if (p.emsg != SteamConnection.LOG_ON_RESPONSE) return;
            logOn = p;
            answered.countDown();
        }

        @Override
        public void onClosed(SteamConnection from) { answered.countDown(); }
    }
}
