package net.pglol.kata.api.client;

import net.minecraft.entity.LivingEntity;
import net.minecraft.util.Identifier;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Function;

/**
 * Somebody dressed by an addon: a skin of their own (slim arms; any multiple of 64 x 64), the build of the body under it, and solid pieces
 * (hair, a hood, a bag) that go with a limb and bend where it bends. Kata Core draws it: on players, on its people, and on
 * the bodies they leave.
 */
public record Dress(Identifier skin, Identifier sheet, Build build, List<Piece> pieces) {
    /** What a piece is fixed to. Places are Minecraft's own for that part, in model pixels (y down, the front at -z). */
    public enum Limb { HEAD, CHEST, HIPS, ARM_R, FOREARM_R, ARM_L, FOREARM_L, THIGH_R, SHIN_R, THIGH_L, SHIN_L, SKIRT_FRONT, SKIRT_BACK, SKIRT_SIDE }

    /** How wide the body is against Minecraft's (1): across at the shoulders, the waist and the hips, front to back, the arms, the legs. */
    public record Build(float shoulders, float waist, float hips, float depth, float arms, float legs) {
        public static final Build PLAIN = new Build(1, 1, 1, 1, 1, 1);

        /** Across the body at this height (0 the neck, 8 the waist, 12 the hips). */
        public float across(float y) {
            return y <= 8 ? shoulders + (waist - shoulders) * Math.max(0, y) / 8 : waist + (hips - waist) * Math.min(1, (y - 8) / 4);
        }
    }

    /**
     * Quads, 4 corners of 5 numbers each (x y z, u v), and a normal to each (3). hang: how much it hangs (long hair) instead of
     * staying as it's fixed, from (hx, hy, hz). small: only drawn from close by. when: 0 always, 1 only with the eyes half shut, 2 only with them shut.
     */
    public record Piece(Limb limb, float[] corners, float[] normals, float hang, float hx, float hy, float hz, boolean small, int when) { }

    /** Who's dressed in what (null: as they come). Set once, by the one addon that dresses people. Asked every frame: keep what it makes. */
    public static Function<LivingEntity, Dress> dresser = e -> null;

    /** What somebody's lying body has on: what they had (by the body's own id). */
    private static final Map<Integer, Dress> LAID = new LinkedHashMap<>();

    public static void lay(int body, Dress d) {
        if (d == null) return;
        if (LAID.size() > 64) LAID.remove(LAID.keySet().iterator().next());
        LAID.put(body, d);
    }

    private static final Map<Dress, Float> CROWNS = new java.util.WeakHashMap<>();

    /** How far what's on somebody's head goes up past it, hair or hat, in blocks (0: as anybody's in Minecraft). For what's put over them. */
    public static float crown(LivingEntity e) {
        Dress d = of(e);
        if (d == null) return 0;
        Float up = CROWNS.get(d);
        if (up == null) {
            float top = -8;
            for (Piece p : d.pieces) if (p.limb == Limb.HEAD && p.when == 0) for (int i = 1; i < p.corners.length; i += 5) top = Math.min(top, p.corners[i]);
            CROWNS.put(d, up = Math.min(0.8f, (-8 - top) / 16 * 0.9375f));
        }
        return up * e.getScale();
    }

    public static Dress of(LivingEntity e) {
        if (e == null) return null;
        Dress laid = e.getId() < 0 ? LAID.get(e.getId()) : null;
        return laid != null ? laid : dresser.apply(e);
    }
}
