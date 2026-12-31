package net.pglol.kata.client;

import net.minecraft.entity.player.PlayerEntity;

/** For whoever draws a line hanging free: is somebody's weight on it? */
public final class OnRope {
    private OnRope() {}

    public static boolean is(PlayerEntity p) {
        Rigging.Mode m = Rigging.of(p);
        return m != null && m != Rigging.Mode.NONE;
    }
}
