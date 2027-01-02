package net.pglol.kata.client;

import net.minecraft.client.MinecraftClient;
import net.minecraft.client.sound.SoundInstance;
import net.minecraft.entity.Entity;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.sound.SoundCategory;
import net.minecraft.util.Identifier;
import net.minecraft.util.math.Vec3d;
import net.pglol.kata.Dummy;
import net.pglol.kata.Fighting;
import net.pglol.kata.KataCore;
import net.pglol.kata.Sfx;

import java.util.HashMap;
import java.util.Map;

/** The fights, heard: blows the moment they meet, limbs through the air just before, and never the same blow twice. */
public final class Sounds {
    private Sounds() { }

    /** The sets there are (/kfx sounds); the first is the game's own. */
    static final String[] SETS = {"deep", "picks", "bone", "soft"};

    static void choose(int i) {
        KataCam.load();
        KataCam.cfg.sounds = SETS[i];
        KataCam.save();
    }

    /** The name it's looked up by: in the set this player has chosen. */
    public static Identifier inSet(Identifier id) {
        if (!id.getNamespace().equals(KataCore.ID) || id.getPath().indexOf('.') >= 0) return id;
        KataCam.load();
        String s = KataCam.cfg.sounds;
        for (int i = 1; i < SETS.length; i++) if (SETS[i].equals(s)) return Identifier.of(KataCore.ID, s + "." + id.getPath());
        return id;
    }

    /** The take last heard of each, so that it's another one next time. */
    private static final Map<String, Identifier> LAST = new HashMap<>();

    /** Is it the take this one had last time? (If not, it's the last now.) */
    public static boolean again(Identifier id, Identifier take) {
        if (take.equals(LAST.get(id.getPath()))) return true;
        LAST.put(id.getPath(), take);
        return false;
    }

    private record Blow(double x, double y, double z, long at, int rank) { }
    private static final Blow[] BLOWS = new Blow[24];
    private static int next;
    private static boolean here;

    /** For the lab: every fight sound written down as it's played (-Dkata.sounds=true). */
    public static final boolean TRACE = Boolean.getBoolean("kata.sounds");

    private static int rank(String n) {
        return switch (n) {
            case "hit_light", "kick_light", "guard" -> 1;
            case "hit", "kick", "guard_heavy", "body_fall" -> 2;
            case "hit_heavy", "kick_heavy" -> 3;
            case "hit_last", "guard_break", "perfect", "body_slam", "wall_slam" -> 4;
            case "finisher" -> 5;
            default -> 0;
        };
    }

    /**
     * Is it to be heard? One blow is one sound: what the server says of a blow this screen has already sounded (it's a
     * moment behind) isn't played over it, unless it says it was more than that (a guard broken, a finisher).
     */
    public static boolean heard(SoundInstance s) {
        if (!s.getId().getNamespace().equals(KataCore.ID)) return true;
        int r = rank(s.getId().getPath());
        if (r == 0) return true;
        long now = System.nanoTime(), since = here ? 45_000_000L : 280_000_000L;
        for (Blow b : BLOWS) {
            if (b == null || now - b.at > since || b.rank < r) continue;
            double dx = b.x - s.getX(), dy = b.y - s.getY(), dz = b.z - s.getZ();
            if (dx * dx + dy * dy + dz * dz < 9) {
                if (TRACE) System.out.println("SFX once " + s.getId().getPath());
                return false;
            }
        }
        BLOWS[next++ % BLOWS.length] = new Blow(s.getX(), s.getY(), s.getZ(), now, r);
        return true;
    }

    static void play(Vec3d at, String name, float volume) {
        var w = MinecraftClient.getInstance().world;
        if (w == null) return;
        here = true;
        try {
            w.playSound(at.x, at.y, at.z, Sfx.of(name), SoundCategory.PLAYERS, volume, 1, false);
        } finally {
            here = false;
        }
    }

    /** A blow met a body. */
    static void landed(Vec3d at, Fighting.Path path, boolean heavy, float power, boolean floor) {
        play(at, floor ? "body_slam" : Sfx.blow(path, heavy), heavy ? 0.8f + 0.2f * power : 1);
    }

    /** How far into its strike each body was last frame (seconds). */
    private static final Map<Integer, Float> WAS = new HashMap<>();

    /** Each limb's rush through the air, just before it arrives: a light a breath before, a heavy's longer. */
    static void frame(MinecraftClient mc, float td) {
        if (mc.world == null || mc.player == null) {
            WAS.clear();
            return;
        }
        for (Entity e : mc.world.getEntities()) {
            if (!(e instanceof PlayerEntity) && !(e instanceof Dummy) || e.squaredDistanceTo(mc.player) > 18 * 18) continue;
            Fighting.Move m;
            float t;
            if (e instanceof Dummy d) {
                m = d.move() >= 0 && d.move() < Fighting.MOVES.length ? Fighting.MOVES[d.move()] : null;
                t = (d.moveAge() + td) / 20;
            } else {
                m = Fight.strikeOf((PlayerEntity) e);
                t = Fight.strikeTime((LivingEntity) e);
            }
            if (m == null || t < 0) {
                WAS.remove(e.getId());
                continue;
            }
            Float had = WAS.put(e.getId(), t);
            float was = had == null || had > t + 0.02f ? -1 : had; // (none before, or a new one begun)
            for (int i = 0; i < Math.max(1, m.hits()); i++) {
                float when = Math.max(0, m.contactOf(i) - (m.heavy() ? 0.16f : 0.1f));
                if (was < when && t >= when && t < m.contactOf(i) + 0.05f) {
                    play(e.getPos().add(0, e.getHeight() * (m.leg() ? 0.5 : 0.75), 0), m.heavy() ? "swing_heavy" : i > 0 || m.role() == Fighting.Role.OPENER ? "swing_light" : "swing", 1);
                    break;
                }
            }
        }
        if (WAS.size() > 200) WAS.clear();
    }
}
