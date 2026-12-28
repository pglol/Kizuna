package net.pglol.kata.client;

import java.util.HashMap;
import java.util.Map;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.entity.Entity;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.util.math.MathHelper;
import net.pglol.kata.Dummy;
import org.joml.Quaternionf;

/**
 * Minecraft's own creatures taking a blow. They have no fighter's skeleton to fold, so the whole body answers: snapped
 * away from the strike and back on a light, laid out flat in the air when they're sent flying, down where they land
 * for a beat, then up. (Without it they flew across the ground standing to attention.)
 */
public final class MobHits {
    private MobHits() {
    }

    private static final class Tip {
        float angle, speed, high, ago = 1e6f, down;
        double x, z = 1;
        long at;
    }

    private static final Map<Integer, Tip> TIPS = new HashMap<>();
    /** How far over a body sent flying goes (degrees), and how long it lies there once it's landed (seconds). */
    private static final float FLAT = 80, LIES = 0.35f;

    /** Called with the body already turned the way it faces (its forward is -z, y up). */
    public static void pose(LivingEntity e, MatrixStack ms, float bodyYaw) {
        if (e instanceof PlayerEntity || e instanceof Dummy) return;
        float ago = Fight.struckAgo(e.getId());
        Tip t = TIPS.get(e.getId());
        if (t == null) {
            if (ago > 1) return;
            if (TIPS.size() > 256) TIPS.clear();
            TIPS.put(e.getId(), t = new Tip());
        }
        long now = System.nanoTime();
        float dt = t.at == 0 ? 0 : Math.min(0.1f, (now - t.at) / 1e9f);
        t.at = now;
        boolean heavy = Fight.struckHeavy(e.getId()), air = !e.isOnGround() && ago < 2.5f;
        double mx = e.getX() - e.prevX, mz = e.getZ() - e.prevZ, m = Math.hypot(mx, mz);
        if (ago < t.ago) { // a new blow: away from whoever threw it
            Entity by = e.getWorld().getClosestPlayer(e, 6);
            double dx = by == null ? mx : e.getX() - by.getX(), dz = by == null ? mz : e.getZ() - by.getZ(), d = Math.hypot(dx, dz);
            if (d > 1e-3) {
                t.x = dx / d;
                t.z = dz / d;
            }
            t.speed += heavy ? 700 : 420;
        } else if (air && m > 0.08) {
            t.x = mx / m;
            t.z = mz / m;
        }
        t.ago = ago;
        if (air && ago > 0.15f) t.down = heavy ? LIES : 0;
        else if (e.isOnGround()) t.down = Math.max(0, t.down - dt);
        boolean laid = air && ago > 0.15f || t.down > 0;
        float want = laid ? heavy ? FLAT : 38 : 0;
        float[] xv = Fluid.spring(t.angle - want, t.speed, laid ? 11 : 9, dt);
        t.angle = want + xv[0];
        t.speed = xv[1];
        // Turning about the middle in the air, about the feet on the ground (so it lies on it, not in it).
        t.high = MathHelper.lerp(1 - (float) Math.exp(-dt * 12), t.high, air ? 0.5f : 0);
        if (Math.abs(t.angle) < 0.2f && Math.abs(t.speed) < 1 && ago > 1) {
            TIPS.remove(e.getId());
            return;
        }
        // That way in the body's own frame, and the axis that tips the head over towards it.
        double a = Math.toRadians(bodyYaw), sin = Math.sin(a), cos = Math.cos(a);
        float lx = (float) -(t.x * cos + t.z * sin), lz = (float) (t.x * sin - t.z * cos);
        float h = e.getHeight() * t.high;
        ms.translate(0, h, 0);
        ms.multiply(new Quaternionf().rotationAxis((float) Math.toRadians(t.angle), lz, 0, -lx));
        ms.translate(0, -h, 0);
    }
}
