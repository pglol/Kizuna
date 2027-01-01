package net.pglol.kata.client;

import net.fabricmc.loader.api.FabricLoader;

/**
 * The time everything drawn here keeps to. In a game: the computer's own. In one of Replay Mod's replays: the
 * replay's, so a strike, a swing or a fall there stands still when it's paused, runs slow when it's slowed, and
 * in a render moves on by exactly a frame a frame, however long that frame took to make.
 */
public final class Clock {
    private Clock() {}

    /** Skipped to somewhere else in the replay: everything still going on from before is long over. */
    private static final long ELSEWHERE = 60_000_000_000L;

    private static final boolean HAS = FabricLoader.getInstance().isModLoaded("replaymod");
    private static java.lang.reflect.Method handler, sender, stamp, speed, async;
    private static Object mod;
    private static boolean broken;

    private static boolean replaying;
    /** The replay's time as told here (ns, only ever forward), where in the replay (ms) that is, and when it was last looked at. */
    private static long time;
    private static double at;
    private static long looked;

    /** Nanoseconds, only to be compared with one another. */
    public static long now() {
        return replaying ? time : paced(System.nanoTime());
    }

    /**
     * Seconds since something stamped with now(). Not Fight.secs: the fight's own clock (Fight.clock) falls further behind this one with every
     * slow motion, for good, so a time taken with the one and measured with the other is seconds out before long.
     */
    static float since(long at) {
        return (now() - at) / 1e9f;
    }

    private static double pace = 1;
    private static long paceAt, paceFrom;
    private static boolean slowed;

    private static long paced(long real) {
        return slowed ? paceFrom + (long) ((real - paceAt) * pace) : real;
    }

    /** From now on time here runs at this rate (1 as it is, 0 stood still). It never jumps: what it's fallen behind by it stays behind. */
    public static void pace(double to) {
        if (to == pace) return;
        long real = System.nanoTime();
        paceFrom = paced(real);
        paceAt = real;
        pace = to;
        slowed = true;
    }

    /** Milliseconds, the same way. */
    public static long millis() {
        return replaying ? time / 1_000_000L : System.currentTimeMillis() - (slowed ? (System.nanoTime() - paced(System.nanoTime())) / 1_000_000L : 0);
    }

    /** Watching a replay, not playing. */
    public static boolean replaying() {
        return replaying;
    }

    private static long cutAt;

    /** Just come to this place in the replay from another: whoever's here was here all along. */
    static boolean cut() {
        return replaying && time - cutAt < 1_000_000_000L;
    }

    /** Somewhere else in the replay: nobody's as they were left. */
    private static void elsewhere() {
        time += ELSEWHERE;
        cutAt = time;
        Ragdoll.forget();
        Animator.forget();
        DummyAnim.forget();
        Corpses.forget();
        Dissolve.forget();
        Shards.forget();
    }

    /** At the start of every tick and every frame. */
    static void frame() {
        if (!HAS || broken) return;
        try {
            if (mod == null) {
                Class<?> c = Class.forName("com.replaymod.replay.ReplayModReplay"), s = Class.forName("com.replaymod.replay.ReplaySender");
                mod = c.getField("instance").get(null);
                if (mod == null) return;
                handler = c.getMethod("getReplayHandler");
                sender = Class.forName("com.replaymod.replay.ReplayHandler").getMethod("getReplaySender");
                stamp = s.getMethod("currentTimeStamp");
                speed = s.getMethod("getReplaySpeed");
                async = s.getMethod("isAsyncMode");
            }
            Object h = handler.invoke(mod);
            Object s = h == null ? null : sender.invoke(h);
            if (s == null) {
                replaying = false;
                return;
            }
            long real = System.nanoTime();
            double there = (int) stamp.invoke(s);
            if (!replaying) {
                replaying = true;
                time = real;
                elsewhere();
                at = there;
                looked = real;
                return;
            }
            double on;
            if ((boolean) async.invoke(s)) {
                // Playing by itself: on by the clock on the wall at the speed it's set to, kept level with the packets
                // (which come in steps, and would have everything move in steps).
                double sp = (double) speed.invoke(s);
                on = Math.min(250, (real - looked) / 1e6) * sp;
                if (sp > 0) on = Math.max(0, on + Math.max(-on * 0.5, Math.min(on * 0.5, (there - at - on) * 0.05)));
            } else on = there - at; // (a render, or a path played: exactly to there)
            looked = real;
            if (on < 0 || Math.abs(there - at) > 2000) {
                elsewhere();
                at = there;
            } else {
                time += Math.round(on * 1e6);
                at += on;
            }
        } catch (Throwable t) {
            broken = true;
            replaying = false;
            net.pglol.kata.KataCore.LOG.warn("Replay Mod's clock can't be read: replays run on the computer's", t);
        }
    }
}
