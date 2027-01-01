package net.pglol.katamod.story;

import net.minecraft.server.network.ServerPlayerEntity;

/** The dream the game opens with: three on three, and how to fight learnt in it. */
public final class Dream {
    private Dream() {}

    static void register() {
    }

    /** From anywhere. Goes on to Waking.begin once the screen's black. */
    public static void begin(ServerPlayerEntity p) {
        Waking.begin(p);
    }
}
