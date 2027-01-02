package net.pglol.kata.client;

import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.screen.GameMenuScreen;

/**
 * Replay Mod, from our own menus. It puts its buttons on Minecraft's title screen and pause menu,
 * which our menus replace, so these open what it needs: its replay viewer (from the title screen) and
 * Minecraft's pause menu with its recording buttons on it (start, pause, stop).
 */
public final class Replays {
    private Replays() {}

    public static boolean present() {
        return FabricLoader.getInstance().isModLoaded("replaymod");
    }

    /** Replay Mod's viewer: saved replays, to watch, edit and render. */
    public static void openViewer() {
        try {
            Class<?> rr = Class.forName("com.replaymod.replay.ReplayModReplay");
            Object mod = rr.getField("instance").get(null);
            Class<?> viewer = Class.forName("com.replaymod.replay.gui.screen.GuiReplayViewer");
            Object screen = viewer.getConstructor(rr).newInstance(mod);
            viewer.getMethod("display").invoke(screen);
        } catch (Throwable t) {
            net.pglol.kata.KataCore.LOG.warn("Couldn't open Replay Mod's viewer", t);
        }
    }

    /** In game: Minecraft's own pause menu, where Replay Mod has its recording buttons. */
    public static void recordingMenu() {
        // (A subclass: nothing that replaces the pause menu with our own catches it.)
        MinecraftClient.getInstance().setScreen(new GameMenuScreen(true) { });
    }

    /**
     * Directed from outside the game (kata_trace/command, `replay ...`): `open <file>` a replay, `at <ms>` go to there in it,
     * `speed <x>`, `cam <x> <y> <z> <yaw> <pitch>`, `who` (the players in sight, and where), `close`, or `shoot <file>`: a
     * shot, filmed to pictures. The file: `out <folder>`, `size <w> <h> <fps>`, then a line a key: `time <ms in the shot> <ms in
     * the replay>` and `cam <ms in the shot> <x> <y> <z> <yaw> <pitch> <roll>`.
     */
    static String order(String o) {
        String[] a = o.trim().split(" ", 2);
        MinecraftClient mc = MinecraftClient.getInstance();
        try {
            Class<?> rr = Class.forName("com.replaymod.replay.ReplayModReplay");
            Object mod = rr.getField("instance").get(null);
            if (a[0].equals("open")) {
                var f = new java.io.File(a[1]);
                mc.send(() -> {
                    try {
                        rr.getMethod("startReplay", java.io.File.class).invoke(mod, f);
                    } catch (Throwable t) {
                        net.pglol.kata.KataCore.LOG.warn("That replay won't open", t);
                    }
                });
                return "opening";
            }
            Object h = rr.getMethod("getReplayHandler").invoke(mod);
            if (h == null) return "no replay's open";
            Class<?> hc = h.getClass(), sc = Class.forName("com.replaymod.replay.ReplaySender");
            Object s = hc.getMethod("getReplaySender").invoke(h);
            switch (a[0]) {
                case "at" -> mc.send(() -> { // (not from inside a tick: it runs the game on by itself)
                    try {
                        hc.getMethod("doJump", int.class, boolean.class).invoke(h, Integer.parseInt(a[1]), true);
                    } catch (Throwable t) {
                        net.pglol.kata.KataCore.LOG.warn("The replay won't go there", t);
                    }
                });
                case "speed" -> sc.getMethod("setReplaySpeed", double.class).invoke(s, Double.parseDouble(a[1]));
                case "close" -> mc.send(() -> {
                    try {
                        hc.getMethod("endReplay").invoke(h);
                    } catch (Throwable t) {
                        net.pglol.kata.KataCore.LOG.warn("The replay won't close", t);
                    }
                });
                case "cam" -> {
                    String[] v = a[1].split(" ");
                    Object c = hc.getMethod("getCameraEntity").invoke(h);
                    c.getClass().getMethod("setCameraPosition", double.class, double.class, double.class).invoke(c, Double.parseDouble(v[0]), Double.parseDouble(v[1]), Double.parseDouble(v[2]));
                    c.getClass().getMethod("setCameraRotation", float.class, float.class, float.class).invoke(c, Float.parseFloat(v[3]), Float.parseFloat(v[4]), 0f);
                }
                case "who" -> {
                    return sc.getMethod("currentTimeStamp").invoke(s) + who();
                }
                case "shoot" -> {
                    var lines = java.nio.file.Files.readAllLines(java.nio.file.Path.of(a[1]));
                    mc.send(() -> shoot(h, lines));
                }
                default -> {
                    return "no such order";
                }
            }
            return "done";
        } catch (Throwable t) {
            net.pglol.kata.KataCore.LOG.warn("Replay order failed: " + o, t);
            return "failed: " + t;
        }
    }

    /** Everybody in sight, a line each: where they are, where their body's drawn, what they're at. */
    private static String who() {
        MinecraftClient mc = MinecraftClient.getInstance();
        StringBuilder b = new StringBuilder();
        if (mc.world != null) for (var p : mc.world.getEntities()) if (p != mc.player && p instanceof net.minecraft.entity.LivingEntity l) {
            Ragdoll r = Ragdoll.of(l);
            var at = p.getLerpedPos(mc.getRenderTickCounter().getTickDelta(false));
            var limp = r == null || r.finished() ? at : r.pelvis();
            b.append(String.format(java.util.Locale.ROOT, "\n%d %s %.3f %.3f %.3f %.0f %s %s %.3f %.3f %.3f", p.getId(), p.getName().getString().replace(' ', '_'), at.x, at.y, at.z, p.getYaw(),
                l instanceof net.minecraft.entity.player.PlayerEntity pe ? Parkour.view(pe).mode() + "/" + Rigging.of(pe) + "/" + (Fight.strikeOf(pe) == null ? "-" : "strike") : "npc",
                r == null || r.finished() ? "up" : "limp", limp.x, limp.y, limp.z));
        }
        return b.toString();
    }

    private static java.io.PrintWriter log;
    private static boolean filming;
    /** Whose eyes the shot's out of (not drawn), and whose every part is written down with the log; -1: nobody. */
    private static int hidden = -1, near = -1;

    /** Not drawn in the shot being filmed: it's out of their eyes. */
    static boolean unseen(net.minecraft.entity.LivingEntity e) {
        return filming && e.getId() == hidden;
    }

    /** While a shot's being filmed: no names over anybody. */
    public static boolean filming() {
        return filming;
    }

    /** Every frame in a replay (orders are read here: paused, there are no ticks). */
    static void frame(MinecraftClient mc) {
        Telemetry.tick(mc);
        if (log != null) {
            log.println("frame " + Clock.now() / 1_000_000 + who());
            for (int j = 1; near >= 0 && j < 9; j++) { // (the parts of whoever the shot's seen from under: see tools/lab/trailer/eyes.py)
                var q = Contact.joint(near, j);
                if (q != null) log.println(String.format(java.util.Locale.ROOT, "joint %d %.4f %.4f %.4f", j, q.x, q.y, q.z));
            }
        }
    }

    private static void shoot(Object handler, java.util.List<String> lines) {
        var lens = MinecraftClient.getInstance().options.getFov();
        int was = lens.getValue(), fov = was;
        String smooth = "NONE";
        try {
            Class<?> tc = Class.forName("com.replaymod.simplepathing.SPTimeline"), rs = Class.forName("com.replaymod.render.RenderSettings");
            Object tl = tc.getConstructor().newInstance();
            Class<?> it = Class.forName("com.replaymod.simplepathing.InterpolatorType");
            for (Object e : it.getEnumConstants()) if (((Enum<?>) e).name().equals("CATMULL_ROM")) tc.getMethod("setDefaultInterpolatorType", it).invoke(tl, e);
            java.io.File out = null;
            int w = 1920, h = 1080, fps = 60;
            for (String l : lines) {
                String[] v = l.trim().split(" ");
                switch (v[0]) {
                    case "out" -> out = new java.io.File(l.trim().substring(4));
                    case "fov" -> fov = Integer.parseInt(v[1]); // (the lens: 30 is a long one, for faces)
                    case "smooth" -> smooth = v[1]; // (X2, X4: edges without steps, and slower)
                    case "hide" -> hidden = Integer.parseInt(v[1]);
                    case "near" -> near = Integer.parseInt(v[1]);
                    case "log" -> log = new java.io.PrintWriter(l.trim().substring(4), java.nio.charset.StandardCharsets.UTF_8);
                    case "size" -> {
                        w = Integer.parseInt(v[1]);
                        h = Integer.parseInt(v[2]);
                        fps = Integer.parseInt(v[3]);
                    }
                    case "time" -> tc.getMethod("addTimeKeyframe", long.class, int.class).invoke(tl, Long.parseLong(v[1]), Integer.parseInt(v[2]));
                    case "cam" -> tc.getMethod("addPositionKeyframe", long.class, double.class, double.class, double.class, float.class, float.class, float.class, int.class)
                        .invoke(tl, Long.parseLong(v[1]), Double.parseDouble(v[2]), Double.parseDouble(v[3]), Double.parseDouble(v[4]), Float.parseFloat(v[5]), Float.parseFloat(v[6]), Float.parseFloat(v[7]), -1);
                    default -> { }
                }
            }
            if (out == null) return;
            var make = java.util.Arrays.stream(rs.getConstructors()).max(java.util.Comparator.comparingInt(java.lang.reflect.Constructor::getParameterCount)).orElseThrow();
            Class<?>[] t = make.getParameterTypes();
            Object[] v = new Object[t.length];
            int[] ints = {w, h, fps, 20 << 20, 360, 180};
            int n = 0;
            for (int i = 0; i < t.length; i++) {
                if (t[i] == int.class) v[i] = ints[Math.min(n++, ints.length - 1)];
                else if (t[i] == boolean.class) v[i] = false;
                else if (t[i] == java.io.File.class) v[i] = out;
                else if (t[i] == String.class) v[i] = "";
                else if (t[i].isEnum()) {
                    String want = t[i].getSimpleName().equals("EncodingPreset") ? "PNG" : t[i].getSimpleName().equals("RenderMethod") ? "DEFAULT" : smooth;
                    for (Object e : t[i].getEnumConstants()) if (((Enum<?>) e).name().equals(want)) v[i] = e;
                }
            }
            Object set = make.newInstance(v), line = tc.getMethod("getTimeline").invoke(tl);
            var vr = Class.forName("com.replaymod.render.rendering.VideoRenderer").getConstructors()[0].newInstance(set, handler, line);
            net.pglol.kata.KataCore.LOG.info("Filming to {}", out);
            filming = true;
            lens.setValue(fov);
            Object ok = vr.getClass().getMethod("renderVideo").invoke(vr);
            net.pglol.kata.KataCore.LOG.info("Filmed: {} ({})", out, ok);
        } catch (Throwable t) {
            net.pglol.kata.KataCore.LOG.warn("That shot couldn't be filmed", t);
        } finally {
            filming = false;
            hidden = near = -1;
            if (fov != was) lens.setValue(was);
            if (log != null) log.close();
            log = null;
        }
    }
}
