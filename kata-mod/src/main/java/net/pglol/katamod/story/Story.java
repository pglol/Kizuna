package net.pglol.katamod.story;

import net.minecraft.server.network.ServerPlayerEntity;
import net.pglol.katamod.Characters;

/** How far a character's own story has got (kept with the character, see Characters.Sheet.story), and what comes next in it. */
public final class Story {
    private Story() {}

    /** The opening, by step: 0 not begun, 1 the dream, 2 waking up in the car, 3 inside with the box. */
    public static final String OPENING = "opening";
    public static final int DREAM = 1, WAKING = 2, HOME = 3;

    public static int at(ServerPlayerEntity p, String what) {
        Characters.Sheet s = Characters.of(p);
        return s == null ? 0 : s.story(what);
    }

    public static void set(ServerPlayerEntity p, String what, int step) {
        Characters.Sheet s = Characters.of(p);
        if (s == null) return;
        s.story.put(what, step);
        Characters.kept(p);
    }

    public static void register() {
        Dream.register();
        Waking.register();
        Characters.MADE.add(Dream::begin);
    }
}
