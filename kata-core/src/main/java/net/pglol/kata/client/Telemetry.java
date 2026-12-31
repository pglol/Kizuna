package net.pglol.kata.client;

import net.minecraft.client.MinecraftClient;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.Vec3d;
import net.pglol.kata.Fighting.Move;
import net.pglol.kata.rig.Bone;
import net.pglol.kata.rig.Pose;
import org.joml.Quaternionf;
import org.joml.Vector3f;

import java.io.BufferedWriter;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.EnumMap;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.TreeMap;

/**
 * Live tracking of every body's animation, every frame it's drawn (/ktrace). One JSON line per body per frame
 * to kata_trace/trace_*.jsonl in the game folder, and a readable anomalies_*.log beside it:
 *
 *  - who and where: entity, world position, body yaw, velocity, on the ground
 *  - what's driving it: the parkour mode (kind, progress), the strike (move, seconds in)
 *  - the whole pose: every bone's pitch/yaw/roll as set, its quaternion (ZYX, as the rig turns it), the
 *    quaternion dot with the last frame (shortest-path sign), the real angle turned since (deg) and the
 *    angular speed (deg/s), the root offset, the skeleton's joint points (model space, pixels)
 *  - every IK solve: the limb, its root, the target (in the limb's own frame), its pole, the distance asked
 *    vs. reachable, the bend, whether it was clamped (out of reach)
 *  - flags, each also written to the anomalies log with the frame: SPIN_SNAP (a bone turned more than
 *    90 deg in one frame), SPIKE (faster than the limit, deg/s), EULER_WRAP (an Euler angle jumped past
 *    180 deg while the real turn was small: a blend between those frames would go the long way round),
 *    HINGE (an elbow or knee bent outside 0..150), IK_CLAMP (asked to reach further than the limb is long)
 *
 * /ktrace starts (bodies within 24 blocks), /ktrace me (only yours), /ktrace mark <what you saw> drops a
 * marker line into both files at that moment, /ktrace again stops and prints a summary.
 */
public final class Telemetry {
    private Telemetry() {}

    public static boolean on;
    static boolean meOnly;
    /** Angular speed past this (deg/s) is a SPIKE. */
    static float spikeLimit = 2200;

    private static BufferedWriter trace, anomalies;
    private static Path dir;
    private static String stamp;
    private static long started, lines, bytes;
    private static final Map<String, Integer> COUNTS = new TreeMap<>();
    private static final Map<Integer, Long> LAST_FRAME = new HashMap<>();
    private static final Map<Integer, Map<Bone, Quaternionf>> LAST_Q = new HashMap<>();
    private static final Map<Integer, Map<Bone, float[]>> LAST_E = new HashMap<>();
    private static final Map<Integer, Long> LAST_T = new HashMap<>();

    /** The body being posed right now (its IK solves are filed under it). */
    private static int current = Integer.MIN_VALUE;
    private static final List<String> IK = new ArrayList<>();

    /** One trace stops by itself at this many bytes or seconds, and only this many are kept: all of it never comes to more than about 300 MB. */
    private static final long MOST = 100_000_000L, LONGEST = 600;
    private static final int KEEP = 2;
    private static boolean tidied;

    /** All but the newest `keep` traces go (each a trace_ and an anomalies_ of the same time). */
    private static void tidy(Path base, int keep) {
        if (!Files.isDirectory(base)) return;
        try (var all = Files.list(base)) {
            Map<String, List<Path>> by = new TreeMap<>(java.util.Comparator.reverseOrder());
            all.forEach(f -> {
                var m = java.util.regex.Pattern.compile("(?:trace|anomalies)_(\\d{8}_\\d{6})\\.(?:jsonl|log)").matcher(f.getFileName().toString());
                if (m.matches()) by.computeIfAbsent(m.group(1), k -> new ArrayList<>()).add(f);
            });
            int n = 0;
            for (List<Path> one : by.values()) if (n++ >= keep) for (Path f : one) try {
                Files.deleteIfExists(f);
            } catch (IOException ignored) { } // (open somewhere: next time)
        } catch (IOException ignored) { }
    }

    static String start(boolean me) {
        stop();
        meOnly = me;
        try {
            dir = MinecraftClient.getInstance().runDirectory.toPath().resolve("kata_trace");
            Files.createDirectories(dir);
            tidy(dir, KEEP);
            stamp = LocalDateTime.now().format(DateTimeFormatter.ofPattern("yyyyMMdd_HHmmss"));
            trace = Files.newBufferedWriter(dir.resolve("trace_" + stamp + ".jsonl"), StandardCharsets.UTF_8);
            anomalies = Files.newBufferedWriter(dir.resolve("anomalies_" + stamp + ".log"), StandardCharsets.UTF_8);
            anomalies.write("# Kata animation anomalies, " + stamp + " (frame, ms since start, entity, flag, detail)\n");
        } catch (IOException e) {
            return "Couldn't open the trace files: " + e.getMessage();
        }
        started = System.nanoTime();
        lines = bytes = 0;
        COUNTS.clear();
        LAST_FRAME.clear();
        LAST_Q.clear();
        LAST_E.clear();
        LAST_T.clear();
        on = true;
        return "Tracing " + (me ? "your body" : "every body within 24 blocks") + " every frame to kata_trace/trace_" + stamp + ".jsonl"
            + " (anomalies to anomalies_" + stamp + ".log). /ktrace mark <what you saw> to tag a moment; /ktrace to stop.";
    }

    static String stop() {
        if (!on) return "Tracing wasn't on.";
        on = false;
        StringBuilder s = new StringBuilder();
        s.append(String.format(Locale.ROOT, "Trace stopped: %d frames of bodies, %.1f MB, %.1f s.", lines, bytes / 1e6, (System.nanoTime() - started) / 1e9));
        if (COUNTS.isEmpty()) s.append(" No anomalies.");
        else {
            s.append(" Anomalies:");
            COUNTS.entrySet().stream().sorted((a, b) -> b.getValue() - a.getValue()).limit(8)
                .forEach(e -> s.append(' ').append(e.getKey()).append(" x").append(e.getValue()).append(';'));
        }
        s.append(" Files in kata_trace/ (").append(stamp).append(").");
        try {
            if (anomalies != null) {
                anomalies.write("# summary: " + COUNTS + "\n");
                anomalies.close();
            }
            if (trace != null) trace.close();
        } catch (IOException ignored) { }
        trace = anomalies = null;
        return s.toString();
    }

    /** Something the game itself reports (a vault taken, a stance picked): one line in the anomalies file. */
    static void note(int entity, String flag, String detail) {
        if (on) anomaly(entity, flag, detail);
    }

    /** Ticks your body has been inside a block (0: it isn't), and how high it was when it went in. */
    private static int clipTicks;
    private static double clipY;

    /** Each tick: your body overlapping a block is noted when it starts and when it ends (how far it was pushed). */
    private static void clip(MinecraftClient mc) {
        var p = mc.player;
        if (p == null || p.isSpectator()) return;
        boolean inside = !p.getWorld().isSpaceEmpty(p, p.getBoundingBox().contract(0.05));
        if (inside && clipTicks == 0) {
            clipY = p.getY();
            anomaly(p.getId(), "CLIP", String.format(Locale.ROOT, "body inside a block at y %.2f [parkour %s kind %d]", p.getY(), Parkour.view(p).mode().name(), Parkour.view(p).side()));
        }
        if (inside) clipTicks++;
        else if (clipTicks > 0) {
            anomaly(p.getId(), "CLIP_END", String.format(Locale.ROOT, "out after %d ticks, y %.2f -> %.2f [parkour %s]", clipTicks, clipY, p.getY(), Parkour.view(p).mode().name()));
            clipTicks = 0;
        }
    }

    static void mark(String what) {
        if (!on) return;
        String esc = what.replace("\\", "\\\\").replace("\"", "\\\"");
        write("{\"mark\":\"" + esc + "\",\"f\":" + Animator.frame + ",\"ms\":" + ms() + "}");
        anomaly(-1, "MARK", what);
    }

    // ---- hooks ----

    /** Animator / DummyAnim: a body is about to be posed (returns the one being posed before it). */
    static int begin(int entity) {
        int was = current;
        current = entity;
        if (on && was == Integer.MIN_VALUE) IK.clear();
        return was;
    }

    static void end(int was) {
        current = was;
    }

    /** Animator.solve: one limb's IK this frame (all in the limb's parent frame, model pixels). */
    static void ik(Bone upper, Vector3f root, Vector3f asked, Vector3f pole, float l1, float l2, float dist, float bendRad) {
        if (!on || current == Integer.MIN_VALUE) return;
        float n = asked.length();
        boolean clamped = n > l1 + l2 - 0.05f || n < Math.abs(l1 - l2) + 0.2f;
        IK.add(String.format(Locale.ROOT, "{\"of\":" + current + ",\"limb\":\"%s\",\"root\":%s,\"to\":%s,\"pole\":%s,\"asked\":%.3f,\"reach\":%.3f,\"bend\":%.1f,\"clamped\":%b}",
            upper.name(), v(root), v(asked), pole == null ? "null" : v(pole), n, dist, Math.toDegrees(bendRad), clamped));
        if (clamped && n > l1 + l2 + 0.5f) anomaly(current, "IK_CLAMP:" + upper.name(), String.format(Locale.ROOT, "asked %.2f px, limb %.2f px", n, l1 + l2));
    }

    /** A body's finished pose this frame (once per body per frame). */
    static void pose(LivingEntity e, Pose out, float td) {
        if (!on || out == null || trace == null) return;
        MinecraftClient mc = MinecraftClient.getInstance();
        if (mc.player == null) return;
        if (meOnly ? e != mc.player : e.squaredDistanceTo(mc.player) > 24 * 24) return;
        Long lf = LAST_FRAME.get(e.getId());
        if (lf != null && lf == Animator.frame) return;
        LAST_FRAME.put(e.getId(), Animator.frame);
        long now = System.nanoTime();
        Long lt = LAST_T.put(e.getId(), now);
        float dt = lt == null ? 0 : (now - lt) / 1e9f;

        StringBuilder s = new StringBuilder(1400);
        Vec3d pos = e.getLerpedPos(td), vel = e.getVelocity();
        s.append("{\"f\":").append(Animator.frame).append(",\"ms\":").append(ms())
            .append(",\"id\":").append(e.getId()).append(",\"who\":\"").append(e instanceof PlayerEntity ? (e == mc.player ? "me" : "player") : "npc").append('"')
            .append(",\"name\":\"").append(e.getName().getString().replace("\"", "")).append('"')
            .append(String.format(Locale.ROOT, ",\"dt\":%.4f,\"pos\":[%.3f,%.3f,%.3f],\"bodyYaw\":%.1f,\"vel\":[%.3f,%.3f,%.3f],\"ground\":%b",
                dt, pos.x, pos.y, pos.z, MathHelper.lerpAngleDegrees(td, e.prevBodyYaw, e.bodyYaw), vel.x, vel.y, vel.z, e.isOnGround()));
        if (e instanceof PlayerEntity p) {
            Parkour.View pv = Parkour.view(p);
            s.append(String.format(Locale.ROOT, ",\"parkour\":{\"mode\":\"%s\",\"kind\":%d,\"k\":%.3f}", pv.mode(), pv.side(), pv.progress()));
        }
        Move m = Fight.strikeOf(e);
        s.append(",\"move\":").append(m == null ? "null" : "\"" + m.id() + "\"");
        float st = Fight.strikeTime(e);
        if (st >= 0) s.append(String.format(Locale.ROOT, ",\"moveT\":%.3f", st));
        s.append(String.format(Locale.ROOT, ",\"offset\":[%.2f,%.2f,%.2f]", out.offset[0], out.offset[1], out.offset[2]));

        Map<Bone, Quaternionf> lastQ = LAST_Q.computeIfAbsent(e.getId(), k -> new EnumMap<>(Bone.class));
        Map<Bone, float[]> lastE = LAST_E.computeIfAbsent(e.getId(), k -> new EnumMap<>(Bone.class));
        s.append(",\"bones\":{");
        boolean first = true;
        for (Bone b : Bone.values()) {
            float pi = out.get(b, Pose.PITCH), ya = out.get(b, Pose.YAW), ro = out.get(b, Pose.ROLL);
            Quaternionf q = new Quaternionf().rotationZYX((float) Math.toRadians(ro), (float) Math.toRadians(ya), (float) Math.toRadians(pi));
            Quaternionf pq = lastQ.get(b);
            float dot = pq == null ? 1 : pq.dot(q);
            float turned = (float) Math.toDegrees(2 * Math.acos(Math.min(1, Math.abs(dot))));
            float speed = dt > 1e-4f ? turned / dt : 0;
            float[] pe = lastE.get(b);
            float wrap = 0;
            if (pe != null) wrap = Math.max(Math.abs(pi - pe[0]), Math.max(Math.abs(ya - pe[1]), Math.abs(ro - pe[2])));
            if (!first) s.append(',');
            first = false;
            s.append(String.format(Locale.ROOT, "\"%s\":{\"e\":[%.1f,%.1f,%.1f],\"q\":[%.4f,%.4f,%.4f,%.4f],\"dot\":%.4f,\"turn\":%.1f,\"w\":%.0f}",
                b.name(), pi, ya, ro, q.x, q.y, q.z, q.w, dot, turned, speed));
            if (pq != null) {
                if (turned > 90) anomaly(e.getId(), "SPIN_SNAP:" + b.name(), String.format(Locale.ROOT, "turned %.0f deg in one frame (dot %.3f) %s", turned, dot, ctx(e, m, st)));
                else if (speed > spikeLimit && dt > 0.004f) anomaly(e.getId(), "SPIKE:" + b.name(), String.format(Locale.ROOT, "%.0f deg/s %s", speed, ctx(e, m, st)));
                if (wrap > 180 && turned < 60) anomaly(e.getId(), "EULER_WRAP:" + b.name(), String.format(Locale.ROOT, "euler jumped %.0f deg for a %.0f deg turn %s", wrap, turned, ctx(e, m, st)));
            }
            if ((b == Bone.RIGHT_FOREARM || b == Bone.LEFT_FOREARM || b == Bone.RIGHT_SHIN || b == Bone.LEFT_SHIN) && (Math.abs(pi) > 150 || Math.abs(ya) > 25 || Math.abs(ro) > 25))
                anomaly(e.getId(), "HINGE:" + b.name(), String.format(Locale.ROOT, "pitch %.0f yaw %.0f roll %.0f %s", pi, ya, ro, ctx(e, m, st)));
            lastQ.put(b, q);
            lastE.put(b, new float[] {pi, ya, ro});
        }
        s.append('}');
        Vector3f[] j = Ragdoll.joints(out);
        String[] names = {"PELVIS", "NECK", "HEAD", "RS", "RE", "RH", "LS", "LE", "LH", "RHIP", "RK", "RF", "LHIP", "LK", "LF"};
        s.append(",\"joints\":{");
        for (int i = 0; i < j.length && i < names.length; i++) {
            if (i > 0) s.append(',');
            s.append('"').append(names[i]).append("\":").append(v(j[i]));
        }
        s.append('}');
        if (!IK.isEmpty() && current == Integer.MIN_VALUE) {
            s.append(",\"ik\":[").append(String.join(",", IK)).append(']');
            IK.clear();
        }
        s.append('}');
        write(s.toString());
        lines++;
        NOW.put(e.getId(), String.format(Locale.ROOT, "{\"id\":%d,\"who\":\"%s\",\"move\":%s,\"moveT\":%.2f,\"parkour\":\"%s\",\"pos\":[%.1f,%.1f,%.1f],\"ground\":%b}",
            e.getId(), e.getName().getString().replace("\"", ""), m == null ? "null" : "\"" + m.id() + "\"", st,
            e instanceof PlayerEntity pp ? Parkour.view(pp).mode().name() : "", pos.x, pos.y, pos.z, e.isOnGround()));
    }

    private static String ctx(LivingEntity e, Move m, float st) {
        String pk = e instanceof PlayerEntity p ? Parkour.view(p).mode().name() : "";
        return "[" + (m != null ? m.id() + String.format(Locale.ROOT, " @%.2fs", st) : "no move") + (pk.isEmpty() || pk.equals("NONE") ? "" : " parkour " + pk) + "]";
    }

    private static void anomaly(int entity, String flag, String detail) {
        COUNTS.merge(flag, 1, Integer::sum);
        String line = Animator.frame + "\t" + ms() + "ms\t" + entity + "\t" + flag + "\t" + detail;
        RECENT.addLast(line);
        while (RECENT.size() > 30) RECENT.removeFirst();
        if (anomalies == null) return;
        try {
            anomalies.write(line + "\n");
            bytes += line.length() + 1;
            anomalies.flush(); // (straight out: it can be watched as it happens)
        } catch (IOException ignored) { }
    }

    // ---- watched live from outside the game ----

    private static final java.util.ArrayDeque<String> RECENT = new java.util.ArrayDeque<>();
    /** Each tracked body's state right now, for live.json (id -> a short summary). */
    private static final Map<Integer, String> NOW = new HashMap<>();
    private static long liveAt, commandAt;

    /**
     * Every client tick: kata_trace/command (if there) is read and done (start, start me, stop, mark <text>),
     * so whoever is watching can drive the tracking without you typing; and while it's on, kata_trace/live.json is rewritten twice a second
     * with every tracked body's state and the latest anomalies (small: cheap to watch).
     */
    static void tick(MinecraftClient mc) {
        long now = System.nanoTime();
        if (now - commandAt > 500_000_000L) {
            commandAt = now;
            try {
                Path base = mc.runDirectory.toPath().resolve("kata_trace");
                Path cmd = base.resolve("command");
                if (Files.exists(cmd)) {
                    String c = Files.readString(cmd, StandardCharsets.UTF_8).trim();
                    Files.deleteIfExists(cmd);
                    String r = c.equals("stop") ? stop() : c.equals("deck") ? Deck.reread() : c.equals("start me") ? start(true) : c.equals("start") ? start(false)
                        : c.startsWith("replay ") ? Replays.order(c.substring(7))
                        : c.startsWith("mark ") ? markReply(c.substring(5)) : "unknown command: " + c;
                    Files.writeString(base.resolve("command.reply"), r, StandardCharsets.UTF_8);
                }
                if (!tidied) {
                    tidied = true;
                    Files.deleteIfExists(base.resolve("autostart")); // (it used to start one on joining, and another whenever that one was full)
                    tidy(base, KEEP);
                }
            } catch (IOException ignored) { }
        }
        if (on && (bytes > MOST || ms() > LONGEST * 1000)) {
            String r = stop();
            if (mc.player != null) mc.player.sendMessage(net.minecraft.text.Text.literal("That's as long as a trace gets. " + r), false);
        }
        if (on) clip(mc);
        if (!on || now - liveAt < 500_000_000L || dir == null) return;
        liveAt = now;
        StringBuilder s = new StringBuilder("{\"stamp\":\"" + stamp + "\",\"ms\":" + ms() + ",\"frames\":" + lines + ",\"counts\":{");
        boolean first = true;
        for (var e : COUNTS.entrySet()) {
            if (!first) s.append(',');
            first = false;
            s.append('"').append(e.getKey()).append("\":").append(e.getValue());
        }
        s.append("},\"bodies\":[").append(String.join(",", NOW.values())).append("],\"recent\":[");
        first = true;
        for (String r : RECENT) {
            if (!first) s.append(',');
            first = false;
            s.append('"').append(r.replace("\\", "\\\\").replace("\"", "\\\"").replace("\t", " | ")).append('"');
        }
        s.append("]}");
        NOW.clear();
        try {
            Path tmp = dir.resolve("live.json.tmp");
            Files.writeString(tmp, s.toString(), StandardCharsets.UTF_8);
            Files.move(tmp, dir.resolve("live.json"), java.nio.file.StandardCopyOption.REPLACE_EXISTING, java.nio.file.StandardCopyOption.ATOMIC_MOVE);
        } catch (IOException ignored) { }
    }

    private static String markReply(String what) {
        mark(what);
        return on ? "marked" : "not tracing";
    }

    private static void write(String line) {
        if (trace == null) return;
        try {
            trace.write(line);
            trace.write('\n');
            bytes += line.length() + 1;
            if (lines % 60 == 0) {
                trace.flush();
                if (anomalies != null) anomalies.flush();
            }
        } catch (IOException ignored) { }
    }

    private static long ms() {
        return (System.nanoTime() - started) / 1_000_000L;
    }

    private static String v(Vector3f a) {
        return String.format(Locale.ROOT, "[%.2f,%.2f,%.2f]", a.x, a.y, a.z);
    }
}
