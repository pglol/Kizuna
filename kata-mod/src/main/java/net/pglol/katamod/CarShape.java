package net.pglol.katamod;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * The measures of each model, in blocks: x to its left, y up off the road, z forwards from its middle. What you stand on (pieces) and what you
 * see (client CarMesh) both come from these, so they can't drift apart. Plain Java, so the pictures (tools/city/cars.py) are drawn from it too.
 */
public final class CarShape {
    public String name;
    /** Half its length and width; the height of its sill; the wheels: radius, width, how far out, the front and rear axles. */
    public double l, w, sill = .2, r = .29, tyre = .17, track, front, rear;
    /** The line along the top of the lower body, from the nose back: z, y, z, y... */
    public double[] line;
    /** The glasshouse: where the windscreen starts and ends, where the rear window does; the roof's height; half its width at the foot and at the roof. */
    public double wsBase, wsTop, rwTop, rwBase, roof, foot, top;
    /** Where the body ends at the back (a truck's cab ends before the truck does). */
    public double back;
    /** Along the side of the glasshouse, as shares of it: where the front window starts and ends, and the rear one (none: the same twice). */
    public double[] side;
    /** The corners' radius seen from above, front and rear. */
    public double cornerF = .34, cornerR = .28;
    /** Where the front door starts and ends, and the rear one (z). */
    public double[] doors;
    public boolean bed, taxi, wild;
    /** {x, z, half width, half length, underside, top at the front, top at the back}. */
    public final List<double[]> pieces = new ArrayList<>();

    private static final Map<String, CarShape> ALL = new LinkedHashMap<>();

    public static CarShape of(String model) {
        return ALL.get(model);
    }

    static {
        CarShape k = add("kei", 1.7, .74);
        k.line = new double[] {1.7, .74, 1.45, .84, 1.0, .93, .2, .95, -1.0, .96, -1.7, .95};
        k.front = 1.12; k.rear = -1.16; k.r = .275; k.tyre = .15;
        k.wsBase = 1.0; k.wsTop = .42; k.rwTop = -1.42; k.rwBase = -1.6; k.roof = 1.56; k.foot = .67; k.top = .55;
        k.side = new double[] {.1, .43, .48, .82}; k.doors = new double[] {.84, -.14, -1.0};
        CarShape s = add("sedan", 2.3, .85);
        saloon(s);
        CarShape v = add("van", 1.7, .74);
        v.line = new double[] {1.7, .86, 1.5, .98, 1.3, 1.02, 0, 1.03, -1.7, 1.03};
        v.front = 1.18; v.rear = -1.1; v.r = .275; v.tyre = .15; v.cornerF = .26; v.cornerR = .16;
        v.wsBase = 1.44; v.wsTop = 1.0; v.rwTop = -1.6; v.rwBase = -1.66; v.roof = 1.9; v.foot = .69; v.top = .62;
        v.side = new double[] {.09, .36, .41, .93}; v.doors = new double[] {1.08, .18, -.92};
        CarShape t = add("taxi", 2.3, .85);
        saloon(t);
        t.taxi = true;
        CarShape b = add("truck", 1.7, .74);
        b.line = new double[] {1.7, .88, 1.52, 1.0, 1.3, 1.03, .4, 1.04};
        b.front = 1.14; b.rear = -1.0; b.r = .275; b.tyre = .15; b.cornerF = .26; b.cornerR = .1; b.back = .36;
        b.wsBase = 1.46; b.wsTop = 1.06; b.rwTop = .5; b.rwBase = .42; b.roof = 1.8; b.foot = .69; b.top = .6;
        b.side = new double[] {.14, .86, .86, .86}; b.doors = new double[] {1.1, .5, .5}; b.bed = true;
        CarShape o = add("show", 2.4, .85);
        saloon(o);
        o.line = new double[] {2.4, .6, 2.1, .68, 1.0, .8, .2, .82, -1.3, .83, -2.4, .8};
        o.sill = .1; o.roof = 1.22; o.wsBase = .85; o.wsTop = .22; o.rwTop = -.85; o.rwBase = -1.4; o.front = 1.42; o.rear = -1.35; o.r = .27; o.tyre = .26; o.track = .84;
        o.wild = true;
        // As the family van that's parked about the homes: upright glass, flat sides, the wheels under the sill.
        square(v, 1.55, .77, 1.0, 1.84, 1.2, -1.52, .3); v.doors = new double[] {1.08, .22, -.66};
        square(k, 1.5, .74, .88, 1.6, .86, -1.46, .29); k.doors = new double[] {.74, -.2, -1.02};
        square(s, 2.05, .82, .9, 1.52, .84, -1.2, .31); s.doors = new double[] {.72, -.22, -1.08};
        square(t, 2.05, .82, .9, 1.52, .84, -1.2, .31); t.doors = s.doors;
        square(b, 1.7, .76, 1.0, 1.8, 1.38, .42, .29); b.doors = new double[] {1.24, .52, .52}; b.back = .36;
        square(o, 2.2, .86, .8, 1.42, .66, -1.2, .3); o.doors = new double[] {.52, -.46, -1.08};
        for (CarShape c : ALL.values()) c.solid();
    }

    private static CarShape add(String name, double l, double w) {
        CarShape c = new CarShape();
        c.name = name;
        c.l = l;
        c.w = w;
        c.back = -l;
        c.track = w - .1;
        ALL.put(name, c);
        return c;
    }

    private static void square(CarShape c, double l, double w, double deck, double roof, double ws, double rw, double r) {
        c.l = l; c.w = w; c.back = -l; c.r = r; c.tyre = .19; c.track = w - .05; c.sill = .36; c.roof = roof;
        c.line = new double[] {l, deck, -l, deck};
        c.front = l - .5; c.rear = -l + .52;
        c.wsBase = ws; c.wsTop = ws - .05; c.rwBase = rw; c.rwTop = rw + .04; c.foot = c.top = w - .05;
    }

    private static void saloon(CarShape s) {
        s.line = new double[] {2.3, .7, 2.0, .8, .95, .92, .2, .94, -1.3, .95, -2.05, .93, -2.3, .87};
        s.front = 1.4; s.rear = -1.3; s.r = .3; s.cornerF = .36; s.cornerR = .32;
        s.wsBase = .92; s.wsTop = .22; s.rwTop = -.9; s.rwBase = -1.45; s.roof = 1.42; s.foot = .75; s.top = .58;
        s.side = new double[] {.13, .47, .52, .84}; s.doors = new double[] {.72, -.3, -1.12};
    }

    /** The top of the lower body, that far forwards: through every point of its line, with no bumps between them. */
    public double deck(double z) {
        int n = line.length / 2;
        if (z >= line[0]) return line[1];
        for (int i = 0; i + 1 < n; i++) {
            double za = line[i * 2], zb = line[i * 2 + 2], ya = line[i * 2 + 1], yb = line[i * 2 + 3];
            if (z < zb) continue;
            double h = za - zb, t = (za - z) / h, d = (yb - ya) / h;
            double a = i == 0 ? d : even((ya - line[i * 2 - 1]) / (line[i * 2 - 2] - za), d), b = i + 2 >= n ? d : even(d, (line[i * 2 + 5] - yb) / (zb - line[i * 2 + 4]));
            double t2 = t * t, t3 = t2 * t;
            return (2 * t3 - 3 * t2 + 1) * ya + (t3 - 2 * t2 + t) * h * a + (3 * t2 - 2 * t3) * yb + (t3 - t2) * h * b;
        }
        return line[line.length - 1];
    }

    private static double even(double a, double b) {
        return a * b <= 0 ? 0 : 2 * a * b / (a + b);
    }

    private void piece(double z0, double z1, double hx, double low, double front, double back) {
        pieces.add(new double[] {0, (z0 + z1) / 2, hx, (z1 - z0) / 2, low, front, back});
    }

    private void solid() {
        double under = sill + .02, half = (foot + top) / 2 + .03;
        piece(wsBase, l - .04, w - .03, under, deck(l - .1), deck(wsBase));
        piece(bed ? back : rwBase, wsBase, w - .01, under, deck(wsBase), deck(rwBase));
        piece(wsTop, wsBase, half, .9, deck(wsBase), roof);
        piece(rwTop, wsTop, top + .06, .9, roof, roof);
        if (rwTop - rwBase > .3) piece(rwBase, rwTop, half, .9, roof, deck(rwBase));
        else piece(rwBase, rwTop, half, .9, roof, roof - .03);
        if (bed) {
            piece(-l, back, w - .01, .5, .66, .66);
            for (int s = -1; s <= 1; s += 2) pieces.add(new double[] {s * (w - .03), (back - l) / 2, .035, (back + l) / 2, .6, .94, .94});
            piece(-l, -l + .07, w, .6, .94, .94);
        } else if (rwBase + l > .2) piece(-l + .04, rwBase, w - .03, under, deck(rwBase), deck(-l + .08));
        if (taxi) pieces.add(new double[] {0, wsTop - .3, .22, .09, roof, roof + .15, roof + .15});
        if (wild) { // the shovel in front, and the wing: a thing to stand on
            piece(l - .1, l + .42, .9, .1, .16, .3);
            piece(-l - .42, -l + .1, .82, 1.5, 1.57, 1.66);
            for (int s = -1; s <= 1; s += 2) pieces.add(new double[] {s * .82, -l - .1, .03, .4, .8, 1.75, 1.9});
        }
    }
}
