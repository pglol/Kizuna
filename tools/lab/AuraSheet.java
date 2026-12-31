package net.pglol.katamod.client;

import net.minecraft.util.math.Vec3d;
import net.pglol.kata.Fighting.Part;
import net.pglol.kata.client.Hitbox;
import net.pglol.kata.client.Pixels;
import net.pglol.kata.client.SoulSheet;
import net.pglol.kata.client.Spirit;

import java.awt.image.BufferedImage;
import java.util.List;

/** The rarer auras on a body: stood, stood a moment on, running, hitting, coming out, bursting. See soulsheet.py. */
final class AuraSheet {
    static Hitbox.Box box(Part p, double x, double y, double z, double wide, double tall, double deep) {
        return new Hitbox.Box(p, new Vec3d(x, y, z), new Vec3d(1, 0, 0), new Vec3d(0, 1, 0), new Vec3d(0, 0, 1), wide, tall, deep);
    }

    public static void main(String[] a) throws Exception {
        List<Hitbox.Box> body = List.of(box(Part.HEAD, 0, 1.65, 0, .23, .23, .23), box(Part.TORSO, 0, 1.08, 0, .24, .35, .12), box(Part.ARM, -.36, 1.08, 0, .12, .35, .12), box(Part.ARM, .36, 1.08, 0, .12, .35, .12), box(Part.LEG, -.12, .37, 0, .12, .37, .12), box(Part.LEG, .12, .37, 0, .12, .37, .12));
        List<Hitbox.Box> hits = new java.util.ArrayList<>(body);
        hits.set(3, new Hitbox.Box(Part.ARM, new Vec3d(.36, 1.3, .35), new Vec3d(1, 0, 0), new Vec3d(0, 0, 1), new Vec3d(0, 1, 0), .12, .35, .12));
        int[] colour = {5, 7, 3, 5, 8, 1, 2};
        int w = 330, h = 330;
        BufferedImage im = new BufferedImage(w * 7, h * 7, BufferedImage.TYPE_INT_RGB);
        for (int y = 0; y < im.getHeight(); y++) for (int x = 0; x < im.getWidth(); x++) im.setRGB(x, y, 0x7F93A8);
        for (int st = 5; st < 12; st++) for (int k = 0; k < 7; k++) {
            int c = colour[st - 5];
            Aura.Lit l = new Aura.Lit();
            l.on = true;
            l.wound = 20 + k;
            l.born = 0;
            l.coil = 1;
            double t = 5 + k * 0.31;
            List<Hitbox.Box> b = body;
            if (k == 3) { l.run = 1; l.heading = new Vec3d(1, 0, 0); l.across = new Vec3d(0, 0, 1); }
            if (k == 4) { b = hits; l.hit = 1; l.limb = new Vec3d[] {new Vec3d(.36, 1.3, 0), new Vec3d(.36, 1.3, .35), new Vec3d(.36, 1.3, .7)}; l.fight.way = new Vec3d(0, 0, 1); }
            if (k == 6) l.burst = 1;
            Vec3d heart = new Vec3d(0, 1.25, 0);
            Pixels px = new Pixels(Pixels.FINE), man = new Pixels(Pixels.FINE);
            for (Hitbox.Box o : b) for (double x = -1; x <= 1; x += .08) for (double y = -1; y <= 1; y += .06) for (double z = -1; z <= 1; z += .12) {
                Vec3d p = o.c().add(o.ax().multiply(x * o.hx())).add(o.ay().multiply(y * o.hy())).add(o.az().multiply(z * o.hz()));
                man.put(p.x, p.y, p.z, o.part() == Part.HEAD ? 0xC79A7C : o.part() == Part.LEG ? 0x2C3444 : 0x4A5468);
            }
            long from = System.nanoTime();
            if (k != 5) switch (st) {
                case Spirit.VOID -> AuraSkin.sink(px, l, b, Vec3d.ZERO, c, t, 1, 1);
                case Spirit.INFINITY -> AuraSkin.slowed(px, l, b, Vec3d.ZERO, c, t, 1, 1);
                case Spirit.DRAGON -> AuraForms.coil(px, l, Vec3d.ZERO, heart, c, t, 1, 1, 7);
                case Spirit.BLOOM -> AuraSkin.swelling(px, l, b, Vec3d.ZERO, c, t, 1, 1);
                case Spirit.KOTODAMA -> AuraSkin.sound(px, l, b, Vec3d.ZERO, heart, c, t, 1, 1);
                case Spirit.MURMUR -> AuraKin.murmur(px, l, b, Vec3d.ZERO, heart, c, t, 1, 1, 7);
                default -> AuraSkin.strain(px, l, b, Vec3d.ZERO, heart, c, t, 1, 1);
            }
            if (k == 5) { if (st > Spirit.BLOOM) AuraKin.arrive(px, st, heart, c, .25, 1, 7); else AuraForms.arrive(px, st, heart, c, .25, 1, 7); }
            if (k == 6) { if (st > Spirit.BLOOM) AuraKin.expel(px, l, st, 7, heart, c, .9, 1, 1, true); else AuraForms.expel(px, st, 7, heart, c, .9, 1, 1, true); }
            if (k == 1) System.out.printf("%s %.1f ms%n", Spirit.FORMS[st], (System.nanoTime() - from) / 1e6);
            Pixels all = new Pixels(px.g);
            man.each(all::put);
            px.each((x, y, z, rgb) -> { for (Hitbox.Box o : body) if (Math.abs(x - o.c().x) < o.hx() && Math.abs(y - o.c().y) < o.hy() && Math.abs(z - o.c().z) < o.hz()) return; all.put(x, y, z, rgb); });
            SoulSheet.shoot(all, im, k * w + w / 2, (st - 5) * h + h - 50, k > 4 ? 62 : 120, k == 4 ? 1.1 : k == 1 ? 2.6 : .5, .25, 1);
        }
        javax.imageio.ImageIO.write(im, "png", new java.io.File(a[0]));
    }
}
