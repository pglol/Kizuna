package net.pglol.katamod.wear;

import java.util.ArrayList;
import java.util.List;
import java.util.Set;

/**
 * Shoes and trousers made to go together, whoever made them. Trousers go down into boots and high-tops, and stop where a low shoe
 * starts, so that the shoe's there to be seen. Wide ones and smart ones hang over it, and what's inside them isn't there to come through.
 */
final class Fit {
    private Fit() {}

    private static final Limb[] SHINS = {Limb.SHIN_R, Limb.SHIN_L};
    /** Worn with the sock they're drawn with: that goes up inside a trouser leg, like any sock. */
    private static final Set<String> SOCKED = Set.of("ex_mary_janes", "ex_slides", "ex_zori", "ex_geta", "work_zori", "work_geta");

    /** A piece, and how far it goes each way as it's really shaped. */
    private record Bit(Box b, float x0, float y0, float z0, float x1, float y1, float z1) {
        static Bit of(Box b) {
            float[] lo = {99, 99, 99}, hi = {-99, -99, -99};
            for (float[] c : b.corners()) for (int a = 0; a < 3; a++) {
                lo[a] = Math.min(lo[a], c[a]);
                hi[a] = Math.max(hi[a], c[a]);
            }
            return new Bit(b, lo[0], lo[1], lo[2], hi[0], hi[1], hi[2]);
        }

        float wide() {
            return x1 - x0;
        }

        float deep() {
            return z1 - z0;
        }

        /** All the way round the leg. */
        boolean round() {
            return wide() >= 3.9f && deep() >= 3.9f && y1 - y0 >= 0.4f;
        }
    }

    static void shoes(Paint p, Garment legs, List<Box> bottom, Garment shoe, List<Box> put) {
        for (Limb l : SHINS) leg(p, legs, there(p, l, bottom), shoe, there(p, l, put));
    }

    private static List<Bit> there(Paint p, Limb l, List<Box> of) {
        List<Bit> out = new ArrayList<>();
        for (Box b : of) if (b.limb == l) for (Box q : p.boxes) if (q == b) out.add(Bit.of(b));
        return out;
    }

    private static void leg(Paint p, Garment legs, List<Bit> cloth, Garment shoe, List<Bit> put) {
        float hem = -1, wide = 0, most = 0, opens = 99, shaft = 0;
        for (Bit b : cloth) if (b.round()) most = Math.max(most, b.wide());
        // (what's let in at the ankle under a turn-up: the shoe's there instead)
        for (Bit b : List.copyOf(cloth)) if (b.round() && b.y0 > 9.8f && b.wide() < 4.35f && b.wide() < most - 0.25f) {
            swap(p, b.b, null);
            cloth.remove(b);
        }
        for (Bit b : cloth) if (b.round()) {
            hem = Math.max(hem, b.y1);
            if (b.y1 - b.y0 >= 2) wide = Math.max(wide, b.wide());
        }
        boolean socked = SOCKED.contains(shoe.id());
        for (Bit b : put) if (b.wide() >= 3.9f && b.deep() >= 2 && (!socked || b.y0 >= 9.9f)) {
            opens = Math.min(opens, b.y0);
            if (b.y0 < 9.2f) shaft = Math.max(shaft, b.wide());
        }
        if (hem < 7 || opens > 50) return;
        // (not over a boot that's wider than they are)
        boolean over = (wide > 5.05f || legs.tags().contains("formal")) && shaft < most + 0.3f, boot = opens < 9.2f;
        if (!over && boot && hem > opens) { // down into them
            for (Bit b : cloth) cut(p, b, -99, opens + 0.05f);
            return;
        }
        float to = over || boot ? hem : Math.min(hem, Math.max(opens + 0.35f, 9.6f)), by = hem - to;
        List<Bit> round = new ArrayList<>();
        for (Bit b : cloth) {
            // (taken up: the turn-up or the cuff comes up with the end of the leg)
            Bit n = by < 0.05f ? b : b.y0 >= 8.8f ? move(p, b, -by) : b.y1 > to - 0.05f ? cut(p, b, -99, b.y1 - by) : b;
            if (n != null && n.round()) round.add(n);
        }
        for (Bit b : put) if (b.y0 < to) for (Bit c : round) if (b.y0 < c.y1 && within(b, c, to)) {
            cut(p, b, to, 99);
            break;
        }
    }

    /** Inside that leg, or so close to it that it'd come through. A toe out in front of it isn't, nor a sole, that it stands on; laces up the shin are. */
    private static boolean within(Bit b, Bit c, float hem) {
        if (b.deep() > c.deep() + 0.5f) return false;
        float x = Math.abs(b.x0 + b.x1 - c.x0 - c.x1) / 2 - c.wide() / 2, z = Math.abs(b.z0 + b.z1 - c.z0 - c.z1) / 2 - c.deep() / 2;
        return x < 0.3f && z < (b.y0 < hem - 0.95f ? 1.2f : 0.3f);
    }

    private static Bit move(Paint p, Bit q, float by) {
        Box b = q.b, n = new Box(b.limb, b.x, b.y + by, b.z, b.w, b.h, b.d, 1);
        for (int f = 0; f < 6; f++) System.arraycopy(b.faces[f], 0, n.faces[f], 0, b.faces[f].length);
        if (b.free != null) {
            n.free = new float[8][];
            for (int i = 0; i < 8; i++) n.free[i] = new float[] {b.free[i][0], b.free[i][1] + by, b.free[i][2]};
        }
        return swap(p, b, like(n, b, by));
    }

    /** Only what there is of it between these heights (null: nothing). Its last row, a hem or a seam, stays its last. */
    private static Bit cut(Paint p, Bit q, float from, float to) {
        Box b = q.b;
        float y0 = Math.max(q.y0, from), y1 = Math.min(q.y1, to);
        if (y0 <= q.y0 && y1 >= q.y1) return q;
        boolean turned = b.free == null && (b.rx != 0 || b.ry != 0 || b.rz != 0);
        if (y1 - y0 < 0.15f || turned && (q.y0 + q.y1) / 2 > to) return swap(p, b, null);
        if (turned) return (q.y0 + q.y1) / 2 < from ? swap(p, b, null) : q;
        Box n = new Box(b.limb, b.x, y0, b.z, b.w, y1 - y0, b.d, 1);
        int off = Math.round((y0 - q.y0) * 2);
        for (int f = 0; f < 6; f++) for (int j = 0; j < n.down(f); j++) {
            int of = f >= Paint.TOP ? Math.min(j, b.pd - 1) : j == n.ph - 1 ? b.ph - 1 : Math.min(b.ph - 1, j + off);
            System.arraycopy(b.faces[f], of * b.across(f), n.faces[f], j * n.across(f), n.across(f));
        }
        float[][] c = b.corners();
        n.free = new float[8][];
        for (int i = 0; i < 8; i++) {
            float[] top = c[i & ~2], low = c[i | 2];
            float y = Math.max(y0, Math.min(y1, c[i][1])), k = Math.abs(low[1] - top[1]) < 1e-4f ? 0 : (y - top[1]) / (low[1] - top[1]);
            n.free[i] = new float[] {top[0] + (low[0] - top[0]) * k, y, top[2] + (low[2] - top[2]) * k};
        }
        return swap(p, b, like(n, b, 0));
    }

    private static Box like(Box n, Box b, float by) {
        n.about(b.px, b.py + by, b.pz).turn(b.rx, b.ry, b.rz).taper(b.taper, b.taperDeep).hang(b.hang);
        n.small = b.small;
        n.when = b.when;
        return n;
    }

    private static Bit swap(Paint p, Box b, Box n) {
        for (int i = 0; i < p.boxes.size(); i++) if (p.boxes.get(i) == b) {
            if (n == null) p.boxes.remove(i);
            else p.boxes.set(i, n);
            break;
        }
        return n == null ? null : Bit.of(n);
    }
}
