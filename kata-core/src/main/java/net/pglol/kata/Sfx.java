package net.pglol.kata;

import net.minecraft.entity.Entity;
import net.minecraft.sound.SoundCategory;
import net.minecraft.sound.SoundEvent;
import net.minecraft.util.Identifier;

import java.util.HashMap;
import java.util.Map;

/**
 * The fights' own sounds, by name (made by tools/sound/sets.py from real recordings; each name has several takes, see
 * assets/kata_core/sounds.json). Not registered: they go over the network by name, so a game without them stays silent
 * instead of being turned away. Which set is heard is each player's own choice (client Sounds).
 */
public final class Sfx {
    private Sfx() { }

    /** How far each carries (blocks), the same as in sounds.json (sets.py, FAR); anything else 24. */
    private static final Map<String, Integer> FAR = Map.ofEntries(Map.entry("finisher", 40), Map.entry("hit_heavy", 32), Map.entry("kick_heavy", 32), Map.entry("hit_last", 32),
        Map.entry("body_slam", 32), Map.entry("wall_slam", 32), Map.entry("guard_break", 32), Map.entry("swing", 14), Map.entry("swing_light", 12), Map.entry("swing_heavy", 16),
        Map.entry("dodge", 12), Map.entry("cloth", 10), Map.entry("step", 12), Map.entry("land", 14));
    private static final Map<String, SoundEvent> MADE = new HashMap<>();

    public static synchronized SoundEvent of(String name) {
        return MADE.computeIfAbsent(name, n -> SoundEvent.of(Identifier.of(KataCore.ID, n), FAR.getOrDefault(n, 24)));
    }

    /** From the server, for everyone near. */
    public static void play(Entity at, String name) {
        at.getWorld().playSound(null, at.getX(), at.getBodyY(0.6), at.getZ(), of(name), SoundCategory.PLAYERS, 1, 1);
    }

    /** What a blow sounds like, by what threw it: hand or foot, light or heavy. */
    public static String blow(Fighting.Path path, boolean heavy) {
        boolean quick = path == Fighting.Path.STRAIGHT || path == Fighting.Path.BACKFIST || path == Fighting.Path.PALM || path == Fighting.Path.LOW_KICK || path == Fighting.Path.FRONT_KICK;
        return (path.leg() ? "kick" : "hit") + (heavy ? "_heavy" : quick ? "_light" : "");
    }
}
