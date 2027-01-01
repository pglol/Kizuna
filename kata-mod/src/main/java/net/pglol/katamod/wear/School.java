package net.pglol.katamod.wear;

import net.pglol.katamod.wear.Paint.Area;

import static net.pglol.katamod.wear.Paint.*;
import static net.pglol.katamod.wear.Rail.in;

final class School {
    private School() {}

    static void hang() {
        Rail.add("gakuran", "Gakuran", Slot.TOP, 0, "school starter boys", School::gakuran, in("Black", 0x23252E, 0xC9A45A), in("Navy", 0x28324C, 0xB9BDC6));
        Rail.add("school_trousers", "School trousers", Slot.BOTTOM, 0, "school starter", School::trousers, in("Black", 0x23252E), in("Navy", 0x28324C), in("Grey", 0x5B5F69));
        Rail.add("pleated_skirt", "Pleated skirt", Slot.BOTTOM, 0, "school starter girls", School::skirt, in("Navy", 0x2C3652, 0x4A5A80), in("Grey check", 0x5D626E, 0x8B5560));
        Rail.add("loafers", "Loafers", Slot.SHOES, 0, "school starter formal", School::loafers, in("Brown", 0x4A2E22), in("Black", 0x202126));
    }

    /** Long sleeves and a body of solid cloth, with the flat colours under it. */
    private static void coat(Paint p, int rgb, int sleeve) {
        p.wrap(Area.BODY, UNDER, 0, 23, rgb);
        p.sleeves(UNDER, 19, sleeve);
        p.shell(Limb.CHEST, 0.5, -0.1, 8.1).cloth(rgb, 0.6);
        p.shell(Limb.HIPS, 0.62, 7.9, 12.5).cloth(rgb, 0.5);
        for (Limb l : new Limb[] {Limb.ARM_R, Limb.ARM_L}) p.shell(l, 0.32, -2.3, 4.2).cloth(sleeve, 0.9);
        for (Limb l : new Limb[] {Limb.FOREARM_R, Limb.FOREARM_L}) p.shell(l, 0.36, 3.6, 8).cloth(sleeve, 0.9);
    }

    /** The stand-up collar, brass buttons that stand off it, a piped front, turned cuffs, pocket flaps. */
    private static void gakuran(Paint p, int[] c) {
        coat(p, c[0], c[0]);
        int lit = mul(c[0], 1.3f), low = mul(c[0], 0.6f);
        // the front laps over, its edge piped
        p.box(Limb.CHEST, -0.2, 0, -2.95, 4.5, 8.1, 0.5).cloth(c[0], 0.5).rect(FRONT, 0, 0, 0, 15, low).rect(FRONT, 1, 0, 1, 15, lit);
        p.box(Limb.HIPS, -0.2, 7.9, -3.05, 4.5, 4.6, 0.5).cloth(c[0], 0.4).rect(FRONT, 0, 0, 0, 8, low).rect(FRONT, 1, 0, 1, 8, lit);
        for (int i = 0; i < 5; i++) {
            boolean hip = i > 3;
            p.box(hip ? Limb.HIPS : Limb.CHEST, 0.65, 0.9 + i * 2, hip ? -3.4 : -3.3, 1, 1, 0.5).fill(c[1]).px(FRONT, 0, 0, mul(c[1], 1.45f)).px(FRONT, 1, 1, mul(c[1], 0.65f)).small();
        }
        // the collar: two sides that don't quite meet, a white edge inside, a pin on one
        for (int s = -1; s <= 1; s += 2) {
            Box b = p.box(Limb.CHEST, s < 0 ? -3.6 : 0.25, -1.35, -2.95, 3.35, 1.75, 0.6).cloth(lit, 0).rect(FRONT, 0, 0, 6, 0, 0xECE8E0);
            b.px(FRONT, s < 0 ? 4 : 2, 2, c[1]);
            p.box(Limb.CHEST, s < 0 ? -3.75 : 3.15, -1.35, -2.7, 0.6, 1.75, 5.4).cloth(lit, 0);
        }
        p.box(Limb.CHEST, -3.6, -1.35, 2.35, 7.2, 1.75, 0.6).cloth(lit, 0);
        // shoulders, cuffs with their two buttons, pockets
        for (Limb l : new Limb[] {Limb.FOREARM_R, Limb.FOREARM_L}) {
            p.shell(l, 0.6, 7.1, 8.5).cloth(mul(c[0], 1.12f), 0).band(0, low);
            for (int i = 0; i < 2; i++) p.box(l, l == Limb.FOREARM_R ? -2.9 : 2.3, 7.5, -0.4 + i * 1.1, 0.6, 0.6, 0.6).fill(c[1]).small();
        }
        p.box(Limb.CHEST, 1.9, 2.9, -3.2, 2, 0.8, 0.4).cloth(lit, 0).small();
        for (int s = -1; s <= 1; s += 2) p.box(Limb.HIPS, s < 0 ? -4 : 1.9, 9.3, -3.35, 2.1, 1, 0.5).cloth(mul(c[0], 1.15f), 0).small();
        p.box(Limb.HIPS, -0.25, 8.6, 2.4, 0.5, 3.9, 0.35).fill(low).small();
    }

    /** Straight, creased down the front, a belt through its loops, breaking in folds over the shoe. */
    private static void trousers(Paint p, int[] c) {
        p.trousers(20, c[0]);
        p.shell(Limb.HIPS, 0.3, 9.4, 12.2).cloth(c[0], 0.3);
        p.shell(Limb.HIPS, 0.45, 9.1, 10.1).cloth(0x2A2220, 0);
        p.box(Limb.HIPS, -0.8, 9, -2.75, 1.6, 1.2, 0.5).fill(0xB0A488).rect(FRONT, 1, 1, 1, 1, 0x3A332A);
        for (Limb l : new Limb[] {Limb.THIGH_R, Limb.THIGH_L}) {
            Box b = p.shell(l, 0.22, -0.2, 6.2).cloth(c[0], 0.8);
            for (int j = 0; j < b.down(FRONT); j++) b.px(FRONT, 4, j, mul(c[0], 1.22f));
        }
        for (Limb l : new Limb[] {Limb.SHIN_R, Limb.SHIN_L}) {
            Box b = p.shell(l, 0.26, 5.6, 10.7).cloth(c[0], 0.8).taper(1.06f, 1.06f);
            for (int j = 0; j < b.down(FRONT); j++) b.px(FRONT, 4, j, mul(c[0], 1.22f));
            p.shell(l, 0.5, 9.9, 11).cloth(mul(c[0], 1.06f), 0.5);
        }
    }

    /** Box pleats, each its own fold of cloth, two lines of trim near the hem, a waistband with a clasp. */
    private static void skirt(Paint p, int[] c) {
        p.wrap(Area.BODY, UNDER, 18, 23, c[0]);
        for (Area a : LEGS) p.wrap(a, UNDER, 0, 7, mul(c[0], 0.5f));
        p.shell(Limb.HIPS, 0.42, 8.9, 11).cloth(c[0], 0.2).band(1, mul(c[0], 0.7f));
        p.box(Limb.HIPS, 2.3, 9.2, -2.8, 0.9, 0.9, 0.5).fill(0xC9B27A).small();
        for (int side = 0; side < 2; side++) for (int layer = 0; layer < 2; layer++) for (int i = 0; i < 5 - layer; i++) {
            double x = -4.6 + (i + layer * 0.5) * 1.84;
            Box b = p.box(side == 0 ? Limb.SKIRT_FRONT : Limb.SKIRT_BACK, x, 10.4, side == 0 ? -2.95 + layer * 0.45 : 2.25 - layer * 0.45, 1.84, 6.6, 0.6).fade(mul(c[0], layer == 0 ? 1.12f : 0.72f), mul(c[0], layer == 0 ? 0.95f : 0.6f));
            b.turn(side == 0 ? -11 : 11, 0, (float) (-(x + 0.92) * 2.2)).taper(1.18f, 1);
            int f = side == 0 ? FRONT : BACK;
            for (int j = 0; j < 13; j++) b.px(f, 0, j, mul(c[0], layer == 0 ? 1.3f : 0.7f)).px(f, 3, j, mul(c[0], 0.72f));
            b.rect(f, 0, 9, 3, 9, c[1]).rect(f, 0, 11, 3, 11, c[1]);
        }
        for (int s = -1; s <= 1; s += 2) for (int i = 0; i < 3; i++) {
            Box b = p.box(Limb.SKIRT_SIDE, s < 0 ? -4.9 : 4.3, 10.4, -2.7 + i * 1.8, 0.6, 6.5, 1.8).fade(mul(c[0], 1.08f), mul(c[0], 0.9f));
            b.turn(0, 0, s * -11).taper(1, 1.15f);
            int f = s < 0 ? RIGHT : LEFT;
            for (int j = 0; j < 13; j++) b.px(f, 0, j, mul(c[0], 1.3f)).px(f, 3, j, mul(c[0], 0.72f));
            b.rect(f, 0, 9, 3, 9, c[1]).rect(f, 0, 11, 3, 11, c[1]);
        }
    }

    /** A shaped toe, a strap across with its slot, a stacked heel, a pale line where the sole's sewn. */
    private static void loafers(Paint p, int[] c) {
        for (Area a : LEGS) p.wrap(a, UNDER, 20, 23, c[0]);
        for (Limb l : new Limb[] {Limb.SHIN_R, Limb.SHIN_L}) {
            p.box(l, -2.2, 10.3, -1.6, 4.4, 1.3, 3.9).cloth(c[0], 0.3);
            p.box(l, -2.1, 10.7, -3.3, 4.2, 0.95, 1.9).cloth(mul(c[0], 1.12f), 0).rect(TOP, 2, 1, 5, 1, mul(c[0], 1.6f));
            p.box(l, -2.25, 10.45, -2.1, 4.5, 0.6, 0.9).cloth(mul(c[0], 0.85f), 0).rect(TOP, 4, 0, 4, 0, 0x120C0A).small();
            p.box(l, -2.35, 11.55, -3.45, 4.7, 0.5, 5.9).fill(mul(c[0], 0.45f)).band(0, mul(c[0], 1.5f));
            p.box(l, -2.35, 11.55, 1, 4.7, 0.52, 1.5).fill(mul(c[0], 0.35f));
        }
    }
}
