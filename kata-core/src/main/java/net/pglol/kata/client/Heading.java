package net.pglol.kata.client;

import net.minecraft.client.MinecraftClient;
import net.minecraft.client.input.Input;
import net.minecraft.client.network.ClientPlayerEntity;
import net.minecraft.util.math.MathHelper;

/**
 * At a full run, where you're going and where you're looking are two things. The run has a heading of its own, in the world:
 *
 *  - Steering with the mouse carves it round, as ever.
 *  - A whip of the mouse to look behind you leaves it alone: you run on the way you were going, looking back over your shoulder,
 *    with the same key down or swapped for the one that now means that way (W for S as the view comes round). None of it costs any speed.
 *  - Any fresh key means its own way from where you're looking, at a full run as well: across, or round and back.
 *
 * It's only the keys that are turned (Input), so everything that reads them moves you as it always did.
 */
public final class Heading {
    private Heading() {}

    /** Turning faster than this (degrees a tick), it's a look, not steering; further round than LOOK, it's behind you. */
    private static final float WHIP = 13, LOOK = 105, CARVE = 30;
    /** Between one key and the next, or with two that cancel out, it runs on this long (ticks). */
    private static final int GRACE = 7;

    private static boolean on, held;
    private static float yaw, look;
    private static int keys, none, whip, lull;

    /** Running on a heading of its own right now. */
    public static boolean on() {
        return on;
    }

    /** The way it's going (degrees), if it is. */
    public static float yaw() {
        return yaw;
    }

    /** The keys have just been read: turned to the run's heading, if there's a run on. */
    public static void input(Input in) {
        MinecraftClient mc = MinecraftClient.getInstance();
        ClientPlayerEntity p = mc.player;
        if (p == null || p.input != in) return;
        float now = p.getYaw(), turned = MathHelper.wrapDegrees(now - look);
        look = now;
        float f = in.movementForward, s = in.movementSideways;
        boolean any = Math.abs(f) + Math.abs(s) > 0.01f;
        boolean running = Move.mode == Move.Mode.RUN && p.isSprinting();
        boolean may = Move.sprintHeld(mc) && !Move.winded() && !Fight.locked() && !Fight.guarding() && !p.isSneaking() && !in.sneaking
            && !p.getAbilities().flying && !p.isTouchingWater() && !p.hasVehicle() && !p.isClimbing() && !Rigging.active();
        // (over something, off something and down again: it's the same run)
        may &= switch (Parkour.view(p).mode()) {
            case NONE -> running || on && ++lull < 12;
            case VAULT, LAND -> on;
            default -> false;
        };
        if (running) lull = 0;
        int k = (in.pressingForward ? 1 : 0) | (in.pressingBack ? 2 : 0) | (in.pressingLeft ? 4 : 0) | (in.pressingRight ? 8 : 0);
        if (!may || (!any && (!on || ++none > GRACE))) {
            on = held = false;
            keys = k;
            none = whip = 0;
            return;
        }
        if (any) {
            none = 0;
            float wish = now - (float) Math.toDegrees(Math.atan2(s, f));
            if (!on) {
                on = true;
                held = false;
                yaw = wish;
                keys = k;
            }
            float off = MathHelper.wrapDegrees(wish - yaw);
            if (k != keys) {
                keys = k;
                held = false;
                whip = 0;
            } else if (!held && Math.abs(turned) > WHIP && Math.abs(off) > 15) {
                // (mid-whip: wait and see where it ends up)
                if (++whip < 14) off = 0;
            } else if (whip > 0) {
                whip = 0;
                held = Math.abs(off) > LOOK;
            }
            if (held && Math.abs(off) < 60) held = false;
            if (!held) yaw = MathHelper.wrapDegrees(yaw + MathHelper.clamp(off, -CARVE, CARVE));
        }
        double a = Math.toRadians(MathHelper.wrapDegrees(now - yaw));
        float much = any ? Math.min(1, (float) Math.hypot(f, s)) : 1;
        in.movementForward = (float) Math.cos(a) * much;
        in.movementSideways = (float) Math.sin(a) * much;
    }
}
