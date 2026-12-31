package net.pglol.katamod;

import java.util.List;

/**
 * What a driver does about what they see. Numbers in, numbers out, and nothing of the world in it, so it can be put through
 * thousands of made-up streets (tools/lab/traffic.py does).
 *
 * Two things at once. The easy one: lights, crossings, the car in front, someone about to step out, a fight by the kerb, each
 * braked for early and gently. And under it the strict one (see clear): whatever speed is chosen, the car must be able to
 * stand still before anyone who might step out can have got to it. Because that holds from one look to the next, braking is always enough.
 */
final class TrafficMind {
    private TrafficMind() {}

    /** Blocks a tick: the fastest anyone drives here (some 22 km/h). */
    static final double TOP = .3;
    /** Blocks a tick, every tick: a hard stop, an easy one, pulling away; and how much of that comes on in a tick. */
    static final double HARD = .02, EASY = .0075, PICK = .0045, EASE = .0006;
    /** How many ticks from one look to the next. */
    static final int LOOK = 2;
    /** Someone passing by (never touched), a player going about, anyone in a fight. */
    static final int CIVILIAN = 0, PLAYER = 1, FIGHTER = 2;
    /** Blocks a tick someone could be off at: strolling; with somebody in arm's reach who might shove them; with a fight about, or already running. */
    private static final double STROLL = .14, SHOVED = .35, RUNS = .5;
    /** How far from the car's side a fight stops it, and how far short of it. */
    static final double BAND = 4.5, BACK = 4;
    private static final double AIR = .15, TALL = 1.8;
    /** Why it's going as it is. */
    static final int NOTHING = 0, LINE = 1, CAR = 2, PERSON = 3, CARE = 4, FIGHT = 5, CROSS = 6;

    /** Where the car's going: points a block apart, `zero` the one its middle is at. */
    static final class Path {
        final double[] x = new double[48], y = new double[48], z = new double[48];
        int n, zero;

        double height(double s) {
            return y[Math.max(0, Math.min(n - 1, zero + (int) Math.round(s)))];
        }

        double end() {
            return n - 1 - zero;
        }
    }

    /** Someone: where, how fast (a tick), how wide. `threat`: 0 none, 1 someone's in reach of them, 2 there's a fight about. `asks`: stood waiting to cross. */
    record Body(double x, double y, double z, double vx, double vy, double vz, double half, int who, int threat, boolean air, boolean asks) {
        double speed() {
            return Math.hypot(vx, vz);
        }
    }

    /** Another car: its middle, the way it points (a unit), how fast, half its length and width. `first`: it goes before this one where they meet. */
    record Other(double x, double y, double z, double tx, double tz, double v, double halfL, double halfW, boolean first) { }

    /** This car: how fast it's going, its half length and width, and how hard it can really stop (as it's been seen to). */
    record Me(double v, double halfL, double halfW, double hard) { }

    /** A crossing, squared to the world. */
    record Cross(double x0, double z0, double x1, double z1, double y) {
        double far(double x, double z) {
            return Math.hypot(Math.max(0, Math.max(x0 - x, x - x1)), Math.max(0, Math.max(z0 - z, z - z1)));
        }
    }

    /** The road ahead: the speed for here (bends counted in), how far the front is from a line it must stop at, and the crossings. */
    record Road(double limit, double line, List<Cross> crossings) { }

    /** What a driver has in mind from one look to the next: how it was speeding up, how long since a fight, how long it's stood at a crossing for someone who isn't crossing. */
    record State(double a, int held, int waved) {
        static final State NEW = new State(0, 0, 0);
    }

    /** Speed up by `a` a tick (down, if below 0) till the next look, or stop as hard as it can. `who`: which of the people it's about, or -1. */
    record Act(double a, boolean hard, int why, int who, State next) { }

    // ---- where someone is to the car's way

    /** How far a point is from the way between s = a and s = b (blocks on from the car's middle). */
    static double near(Path p, double px, double pz, double a, double b) {
        int i0 = Math.max(0, Math.min(p.n - 2, (int) Math.floor(a) + p.zero)), i1 = Math.max(0, Math.min(p.n - 2, (int) Math.ceil(b) - 1 + p.zero));
        double best = Double.MAX_VALUE;
        for (int i = i0; i <= i1; i++) {
            double dx = p.x[i + 1] - p.x[i], dz = p.z[i + 1] - p.z[i], l = Math.max(1e-9, dx * dx + dz * dz);
            double lo = Math.max(0, a + p.zero - i), hi = Math.min(1, b + p.zero - i);
            double t = Math.max(lo, Math.min(Math.max(lo, hi), ((px - p.x[i]) * dx + (pz - p.z[i]) * dz) / l));
            double ex = p.x[i] + dx * t - px, ez = p.z[i] + dz * t - pz;
            best = Math.min(best, ex * ex + ez * ez);
        }
        return Math.sqrt(best);
    }

    /** How far along the way the nearest of it to a point is. */
    static double along(Path p, double px, double pz) {
        double best = Double.MAX_VALUE, s = 0;
        for (int i = 0; i < p.n - 1; i++) {
            double dx = p.x[i + 1] - p.x[i], dz = p.z[i + 1] - p.z[i], l = Math.max(1e-9, dx * dx + dz * dz);
            double t = Math.max(0, Math.min(1, ((px - p.x[i]) * dx + (pz - p.z[i]) * dz) / l)), ex = p.x[i] + dx * t - px, ez = p.z[i] + dz * t - pz, d = ex * ex + ez * ez;
            if (d < best) {
                best = d;
                s = i + t - p.zero;
            }
        }
        return s;
    }

    /** How hard it can stop here: less going downhill. */
    static double grip(Path p, double hard) {
        return Math.max(.004, hard - .0245 * Math.max(0, (p.height(0) - p.height(6)) / 6));
    }

    private static double high(Body b, double t, double road) {
        double h = b.y - road;
        return !b.air || h < -2 ? h : Math.max(Math.min(h, 0), h + b.vy * t - .04 * t * t);
    }

    /** The fastest they could be off at, any way they like. */
    private static double could(Body b) {
        double u = b.who == FIGHTER ? RUNS : b.who == PLAYER ? .15 : b.threat == 2 ? RUNS : b.threat == 1 ? SHOVED : STROLL;
        return b.who == CIVILIAN ? Math.max(u, b.speed() * 1.05 + .02) : u;
    }

    /**
     * Speeding up by `a` till the next look and a tick over, and then stopping as hard as it can: does it stand before this one could
     * be touched? A civilian may go any way at all at the fastest they could; so may a fighter, and they're also taken to carry on as they're going;
     * a player going about is taken to carry on, give or take a turn.
     */
    static boolean clear(Path p, Me me, Body b, double a) {
        double hold = LOOK + 1, v = me.v, fast = Math.max(0, v + a * hold), gone = a < 0 && fast == 0 ? v * v / (-2 * a) : v * hold + a * hold * hold / 2;
        double stop = hold + fast / me.hard, u = could(b), side = me.halfW + b.half + AIR;
        if (v < 1e-4 && a <= 0) return true;
        if (near(p, b.x, b.z, -me.halfL, gone + fast * fast / me.hard / 2 + me.halfL) > side + (u + b.speed() + .12) * stop) return true; // (too far off to matter)
        for (int i = 0; i <= Math.ceil(stop); i++) {
            double t = Math.min(i, stop), d = t <= hold ? Math.min(gone, Math.max(0, v * t + a * t * t / 2)) : gone + fast * (t - hold) - me.hard * (t - hold) * (t - hold) / 2;
            double h = high(b, t, p.height(d));
            if (h > TALL || h < -2) continue;
            if (near(p, b.x, b.z, d - me.halfL, d + me.halfL) < side + u * t) return false;
            if (b.who != CIVILIAN && near(p, b.x + b.vx * t, b.z + b.vz * t, d - me.halfL, d + me.halfL) < side + (b.who == PLAYER ? .12 : .1) * t) return false;
        }
        return true;
    }

    // ---- the look

    private static double toStop(double v, double limit, double gap) {
        double want = .3 + v * 14 + v * v / (2 * Math.sqrt(PICK * EASY)), q = want / Math.max(.02, gap);
        return PICK * (1 - Math.pow(v / limit, 4) - q * q);
    }

    static Act look(Path p, Me me, State st, List<Body> people, List<Other> cars, Road road) {
        double v = me.v, limit = Math.max(.02, Math.min(TOP, road.limit)), front = me.halfL;
        double a = v <= limit ? PICK * (1 - Math.pow(v / limit, 4)) : Math.max(-EASY, (limit - v) * .06);
        int why = NOTHING, who = -1, held = Math.max(0, st.held - LOOK), waved = st.waved;
        if (road.line < 40) {
            double b = toStop(v, limit, road.line);
            if (b < a) {
                a = b;
                why = LINE;
            }
        }
        for (Other o : cars) {
            if (Math.abs(o.y - p.height(0)) > 3) continue;
            for (int k = -1; k <= 1; k++) {
                double x = o.x + o.tx * o.halfL * k, z = o.z + o.tz * o.halfL * k, s = along(p, x, z);
                if (s <= front * .5 || s >= p.end() - .01) continue;
                int i = Math.max(0, Math.min(p.n - 2, (int) Math.floor(s) + p.zero));
                double same = o.tx * (p.x[i + 1] - p.x[i]) + o.tz * (p.z[i + 1] - p.z[i]), off = near(p, x, z, s - 1, s + 1), wide = me.halfW + .35 + (Math.abs(same) > .7 ? o.halfW : .4);
                boolean in = off < wide;
                // One that's crossing: where it'll be in a moment, if it goes first.
                for (int t = 8; !in && o.first && Math.abs(same) < .7 && o.v > .02 && t <= 40; t += 8) in = near(p, x + o.tx * o.v * t, z + o.tz * o.v * t, s - 3, s + 3) < wide;
                if (!in) continue;
                double lead = same > .5 ? o.v * same : 0, gap = s - front - 1.3 - (Math.abs(same) > .7 ? 0 : o.halfW), dv = v - lead;
                double want = .3 + Math.max(0, v * 14 + v * dv / (2 * Math.sqrt(PICK * EASY))), q = want / Math.max(.02, gap), b = PICK * (1 - Math.pow(v / limit, 4) - q * q);
                if (b < a) {
                    a = b;
                    why = CAR;
                }
            }
        }
        boolean fight = false, crossing = false;
        for (int n = 0; n < people.size(); n++) {
            Body b = people.get(n);
            if (Math.abs(b.x - p.x[p.zero]) + Math.abs(b.z - p.z[p.zero]) > 70) continue;
            double s = along(p, b.x, b.z), off = near(p, b.x, b.z, -front, p.end()), gap = off - me.halfW - b.half, h = high(b, 0, p.height(s));
            boolean level = h < TALL && h > -2;
            // A fight by the road: well short of it, or where it is if it's broken out beside them.
            if (b.who == FIGHTER && level && s > -front - 2 && gap < (st.held > 0 ? BAND + 1 : BAND) && s < p.end() - .01) {
                fight = true;
                held = 40;
                double g = s - front - BACK, q = g > .3 ? toStop(v, limit, g) : -.012;
                if (q < a) {
                    a = q;
                    why = FIGHT;
                    who = n;
                }
            }
            // In the way, or about to be: a second or two on, going as they're going.
            for (int t = off - b.speed() * 40 > me.halfW + b.half + .3 ? 99 : 0; t <= 40; t += t == 0 && !b.air ? 4 : 2) {
                double hh = high(b, t, p.height(s));
                if (hh > TALL || hh < -2) continue;
                double x = b.x + b.vx * t, z = b.z + b.vz * t;
                if (near(p, x, z, 0, p.end()) > me.halfW + b.half + .3) continue;
                double at = along(p, x, z);
                if (at <= 0 || at >= p.end() - .01) continue;
                if (t > 12 && v > .15 && at + front + 1 < v * (t - 10) && !fight) break; // (past there and gone before they come)
                double q = toStop(v, limit, at - front - 2);
                if (q < a) {
                    a = q;
                    why = PERSON;
                    who = n;
                }
                break;
            }
            // Running into the side of it as it goes by, if both carry on: let them past.
            if (b.who != CIVILIAN && v > .02 && b.speed() > .05) for (int t = 2; t <= 26; t += 2) {
                double hh = high(b, t, p.height(v * t));
                if (hh > TALL || hh < -2 || near(p, b.x + b.vx * t, b.z + b.vz * t, v * t - front, v * t + front) > me.halfW + b.half + .3) continue;
                if (-.012 < a) {
                    a = -.012;
                    why = PERSON;
                    who = n;
                }
                break;
            }
            // Slower past anyone who might step out: down to it gently, before the strict look has to.
            if (level && s > -front) {
                double past = Math.max(.02, me.hard * ((gap - AIR) / could(b) - LOOK - 1.5)), way = Math.max(.5, s - front - 1);
                if (past < v) {
                    double q = Math.max(-EASY * 1.4, (past * past - v * v) / (2 * way));
                    if (-q > EASY * .45 && q < a) {
                        a = q;
                        why = CARE;
                        who = n;
                    }
                } else if (past < limit && way < 3) a = Math.min(a, (past - v) * .1);
            }
        }
        // A crossing: for anyone on it, coming to it or stood waiting at it. Someone who only stands there is waved over, and then left be.
        for (Cross c : road.crossings) {
            double at = Double.MAX_VALUE;
            for (int i = p.zero; i < p.n; i++) if (c.far(p.x[i], p.z[i]) < .8) {
                at = i - p.zero;
                break;
            }
            double line = at - front - 1.2;
            if (at == Double.MAX_VALUE || line < -1 || Math.abs(c.y - p.height(at)) > 2) continue;
            for (int n = 0; n < people.size(); n++) {
                Body b = people.get(n);
                if (Math.abs(b.y - c.y) > 2) continue;
                double far = c.far(b.x, b.z);
                boolean on = far < .3, comes = far < 7 && b.speed() > .03 && c.far(b.x + b.vx * 14, b.z + b.vz * 14) < Math.min(.3, far - .2), stands = far < 1.6 && (b.asks || b.who == PLAYER && b.speed() < .03);
                if (!on && !comes && (!stands || waved > 110 && !b.asks)) continue;
                crossing |= stands && !b.asks && !on && !comes;
                double q = toStop(v, limit, line);
                if (q < a) {
                    a = q;
                    why = CROSS;
                    who = n;
                }
            }
        }
        if (crossing && v < .02) waved += LOOK;
        else if (v > .1) waved = 0;
        if (!fight && held > 0 && v < .01) { // (till it's been quiet a moment)
            a = Math.min(a, 0);
            why = FIGHT;
        }
        // It comes on and goes off smoothly, quicker the more there's need.
        double ease = a < -EASY * 1.3 ? EASE * 4 : EASE;
        a = Math.max(-HARD * .9, Math.min(PICK, a));
        a = Math.max(st.a - ease, Math.min(st.a + (st.a < 0 ? EASE * 2 : EASE), a));
        if (v < .004 && a <= 0) a = -v / LOOK;
        // And then the strict look: the gentlest that's sure of everyone.
        boolean hard = false;
        for (int n = 0; n < people.size() && !hard; n++) {
            Body b = people.get(n);
            if (Math.abs(b.x - p.x[p.zero]) + Math.abs(b.z - p.z[p.zero]) > 50) continue;
            while (!clear(p, me, b, a)) {
                who = n;
                if (why == NOTHING) why = CARE;
                if (a > 0) a = 0;
                else if (a > -EASY) a = -EASY;
                else if (a > -.013) a = -.0131;
                else {
                    hard = true;
                    a = -me.hard;
                    break;
                }
            }
        }
        return new Act(a, hard, why, who, new State(v + a * LOOK <= 0 ? 0 : a, held, waved));
    }

    // ---- the other side of it: someone on foot at the kerb

    /**
     * Should someone about to walk that way wait? Not if they're already in the car's way (out of it, quick), nor if it stands, nor if they'd be over
     * with time to spare before it comes.
     */
    static boolean waits(Path p, Me me, double x, double z, double dx, double dz, double speed) {
        if (me.v < .02) return false;
        double wide = me.halfW + .8, l = Math.hypot(dx, dz);
        if (l < 1e-6 || near(p, x, z, -me.halfL, p.end()) < wide) return false;
        dx *= speed / l;
        dz *= speed / l;
        double in = -1, out = -1, s = 0;
        for (double t = 0; t * speed < 9; t += 3) {
            boolean there = near(p, x + dx * t, z + dz * t, -me.halfL - 1, p.end()) < wide;
            if (there && in < 0) {
                in = t;
                s = along(p, x + dx * t, z + dz * t);
            }
            if (!there && in >= 0) {
                out = t;
                break;
            }
        }
        if (in < 0) return false;
        if (out < 0) out = in + 30;
        return (s - me.halfL) / me.v < out + 40;
    }
}
