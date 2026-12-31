package net.pglol.katamod;

import java.util.ArrayList;
import java.util.List;
import java.util.Random;

/**
 * Puts what a driver decides (TrafficMind) through made-up streets, the same ones every time: people strolling, stepping out without looking, running,
 * dodging, thrown, shoved and dropping off roofs; bends, hills, a car in front, a car that answers late or brakes badly, a server that stutters.
 * Run by tools/lab/traffic.py. How it's judged:
 *  - a touch: a body's circle in the car's box while the car's moving at all.
 *  - room to stop: from the moment that body last changed what it was doing, a driver who takes four ticks to see it and then stops as hard as
 *    this car can on this hill would have stood still before the touch.
 *  - a needless stop: stood still, with nobody having been in the car's way, at a crossing or in a fight by the road for three seconds before or after.
 */
final class TrafficProof {
    static final double CAR_L = 2, CAR_W = .9;
    static final String[] KINDS = {"calm pavement", "steps out, not looking", "crosses when it's clear", "a fight by the road", "a player runs out", "thrown, or off a roof", "shoved or panicking", "right in front of it", "a crowd of all sorts"};

    static final class Person {
        double s0, on, x, z, h, vx, vz, vy, dx, dz;
        int who, mode, until, onset;
        boolean air, looks, pushed, waited;
        double pace, keep = 1;
    }

    static final class Lane {
        final double[] x = new double[700], z = new double[700], y = new double[700], t = new double[700];

        Lane(Random r) {
            double bend = r.nextInt(3) == 0 ? (r.nextBoolean() ? 1 : -1) / (5 + r.nextDouble() * 8) : 0, from = 25 + r.nextDouble() * 30, turn = 0, hill = r.nextInt(3) == 0 ? (r.nextDouble() - .5) * .4 : 0;
            for (int i = 1; i < x.length; i++) {
                double s = i * .25;
                if (s > from && Math.abs(turn) < Math.PI / 2) turn += bend * .25;
                t[i] = turn;
                x[i] = x[i - 1] + Math.cos(turn) * .25;
                z[i] = z[i - 1] + Math.sin(turn) * .25;
                y[i] = y[i - 1] + hill * .25;
            }
        }

        double at(double[] a, double s) {
            double q = Math.max(0, Math.min(a.length - 1.001, s * 4));
            int i = (int) q;
            return a[i] + (a[i + 1] - a[i]) * (q - i);
        }

        void path(TrafficMind.Path p, double s) {
            p.zero = 3;
            p.n = 36;
            for (int i = 0; i < p.n; i++) {
                double q = s + i - 3;
                p.x[i] = at(x, q) + Math.min(0, q);
                p.y[i] = at(y, q);
                p.z[i] = at(z, q);
            }
        }

        double bend(double s) {
            double v = TrafficMind.TOP;
            for (double q = 0; q < 14; q++) {
                double k = Math.abs(at(t, s + q + 1) - at(t, s + q));
                if (k > .01) v = Math.min(v, Math.sqrt(.005 / k + 2 * TrafficMind.EASY * Math.max(0, q - 1)));
            }
            return v;
        }
    }

    static final class Wheel {
        double s, v, a, late;
        boolean lateHard;
        double grip;
        TrafficMind.State mind = TrafficMind.State.NEW;
        final TrafficMind.Path p = new TrafficMind.Path();
        TrafficMind.Act act;
        int stoodAt = -1;
    }

    static int civilians, unfair, fair, fairHard, stops, needless, cases, bumps, waited;
    static double fairSpeed, worstJerk, sumJerk2, metres, seconds;
    static long jerks, lookTicks;
    static final int[][] BY = new int[KINDS.length][5];
    static final double[][] PACE = new double[KINDS.length][2];
    static String first;

    public static void main(String[] args) {
        int n = args.length > 0 ? Integer.parseInt(args[0]) : 20000;
        long seed = args.length > 1 ? Long.parseLong(args[1]) : 20261230L, began = System.nanoTime();
        for (int i = 0; i < n; i++) run(seed * 1000003L + i, i % KINDS.length, i);
        double took = (System.nanoTime() - began) / 1e9;
        System.out.printf("%d streets, %.0f minutes at the wheel, %.1f km driven, seed %d%n", cases, seconds / 60, metres / 1000, seed);
        System.out.printf("civilians touched:                          %d%n", civilians);
        System.out.printf("fighters and players touched with room:     %d%n", unfair);
        System.out.printf("fighters and players touched, no room:      %d (braking its hardest in %d; %.1f km/h left on average)%n", fair, fairHard, fair == 0 ? 0 : fairSpeed / fair * 72);
        System.out.printf("cars run into cars:                         %d%n", bumps);
        System.out.printf("stops:                                      %d, needless %d (%.1f%%)%n", stops, needless, stops == 0 ? 0 : 100. * needless / stops);
        System.out.printf("jerk on calm streets:                       %.2f m/s3 on average (rms), %.2f at worst%n", Math.sqrt(sumJerk2 / Math.max(1, jerks)) * 8000, worstJerk * 8000);
        System.out.printf("people who waited for a car to go by:       %d%n", waited);
        System.out.printf("a street's tick takes %.1f microseconds a car, looking and all%n", took * 1e6 / lookTicks / 2);
        System.out.printf("%-26s %8s %9s %8s %6s %9s %6s%n", "", "civilian", "with room", "no room", "stops", "needless", "km/h");
        for (int k = 0; k < KINDS.length; k++) System.out.printf("%-26s %8d %9d %8d %6d %9d %6.1f%n", KINDS[k], BY[k][0], BY[k][1], BY[k][2], BY[k][3], BY[k][4], PACE[k][0] / Math.max(1, PACE[k][1]) * 72);
        if (first != null) System.out.println("the first that's wrong: " + first);
        System.exit(civilians + unfair + bumps == 0 ? 0 : 1);
    }

    static void place(Lane l, Person p, double s, double d, double h) {
        double t = l.at(l.t, s);
        p.s0 = p.on = s;
        p.x = l.at(l.x, s) - Math.sin(t) * d;
        p.z = l.at(l.z, s) + Math.cos(t) * d;
        p.h = h;
    }

    /** Off along the lane (a) and across it (c), at so much a tick. */
    static void go(Lane l, Person p, double a, double c, double pace, int now) {
        double t = l.at(l.t, p.s0), m = Math.max(1e-9, Math.hypot(a, c));
        p.vx = (Math.cos(t) * a - Math.sin(t) * c) / m * pace;
        p.vz = (Math.sin(t) * a + Math.cos(t) * c) / m * pace;
        p.onset = now;
        p.keep = 1;
    }

    static double side(Random r) {
        return r.nextBoolean() ? 1 : -1;
    }

    static Person person(Lane l, Random r, int kind, List<Person> all) {
        Person p = new Person();
        double sd = side(r), s = 20 + r.nextDouble() * 50, d = sd * (3.6 + r.nextDouble() * 5);
        p.mode = kind;
        p.until = r.nextInt(200);
        p.pace = .1 + r.nextDouble() * .03;
        switch (kind) {
            case 0 -> {
                p.who = r.nextInt(3) == 0 ? TrafficMind.PLAYER : TrafficMind.CIVILIAN;
                if (p.who == TrafficMind.PLAYER) p.pace = r.nextBoolean() ? .216 : .475;
                place(l, p, s, d, 0);
                go(l, p, side(r), 0, p.pace, 0);
            }
            case 2 -> {
                p.looks = true;
                place(l, p, s, d, 0);
            }
            case 3 -> {
                p.who = TrafficMind.FIGHTER;
                place(l, p, s, sd * (1.5 + r.nextDouble() * 7), 0);
            }
            case 4 -> {
                p.who = TrafficMind.PLAYER;
                p.pace = .2 + r.nextDouble() * .4;
                place(l, p, s, d, 0);
            }
            case 5 -> {
                p.who = r.nextInt(4) == 0 ? TrafficMind.CIVILIAN : TrafficMind.FIGHTER;
                place(l, p, s, d, p.who == TrafficMind.FIGHTER && r.nextInt(3) == 0 ? 4 + r.nextInt(3) * 4 : 0);
                Person by = new Person(); // (whoever's doing it)
                by.who = TrafficMind.FIGHTER;
                by.mode = -1;
                place(l, by, s + 1, d + sd * .5, p.h);
                all.add(by);
            }
            case 6 -> {
                place(l, p, s, d, 0);
                Person by = new Person();
                p.pushed = r.nextBoolean();
                by.who = p.pushed ? TrafficMind.PLAYER : TrafficMind.FIGHTER;
                by.mode = -1;
                place(l, by, s + r.nextDouble() - .5, d + sd * (p.pushed ? 1.5 : 2 + r.nextDouble() * 6), 0);
                all.add(by);
            }
            case 7 -> {
                p.who = TrafficMind.PLAYER;
                place(l, p, 60, 60, 0);
            }
            default -> place(l, p, s, d, 0);
        }
        return p;
    }

    /** What they do next, each in their own way. */
    static void mind(Lane l, Person p, Random r, int now, Wheel car) {
        if (p.mode == 7) {
            if (now == p.until + 100) { // lands on the road just in front of it
                place(l, p, car.s + CAR_L + .6 + r.nextDouble() * 5, (r.nextDouble() - .5) * 1.6, 0);
                go(l, p, side(r), side(r), r.nextDouble() * .2, now);
            }
            return;
        }
        if (now < p.until || p.mode < 0) return;
        double t = l.at(l.t, p.s0), d = -(p.x - l.at(l.x, p.s0)) * Math.sin(t) + (p.z - l.at(l.z, p.s0)) * Math.cos(t), in = -Math.signum(d);
        switch (p.mode) {
            case 0 -> {
                go(l, p, side(r), 0, r.nextInt(4) == 0 ? 0 : p.pace, now);
                p.until = now + 60 + r.nextInt(200);
            }
            case 1, 2 -> {
                go(l, p, r.nextDouble() * .6 - .3, in, r.nextInt(6) == 0 ? 0 : p.pace, now); // (some stop in the middle of the road)
                p.until = now + (p.mode == 2 ? 130 : 50 + r.nextInt(100));
            }
            case 3 -> {
                double fast = switch (r.nextInt(5)) { case 0 -> 0; case 1, 2 -> .11; case 3 -> .27; default -> .38 + r.nextDouble() * .12; };
                go(l, p, r.nextDouble() * 2 - 1, r.nextDouble() * 2 - 1 + in * .15, fast, now);
                p.until = now + 5 + r.nextInt(25);
            }
            case 4 -> {
                go(l, p, r.nextDouble() * 2 - 1, r.nextInt(3) == 0 ? 0 : in, p.pace, now);
                p.until = now + 8 + r.nextInt(50);
            }
            case 5 -> { // through the air, slowing as they go
                go(l, p, r.nextDouble() * 1.4 - .7, in, .2 + r.nextDouble() * (p.who == TrafficMind.CIVILIAN ? .35 : .6), now);
                p.vy = p.h > 0 ? .1 : .3;
                p.air = true;
                p.keep = .96;
                p.until = now + 150;
            }
            case 6 -> {
                if (p.pushed) { // a blow out of nowhere: most of the way at once, three blocks at the most
                    go(l, p, r.nextDouble() * .8 - .4, in, (1 + r.nextDouble() * 2) * .2, now);
                    p.keep = .8;
                    p.until = 9999;
                } else {
                    go(l, p, r.nextDouble() * 1.4 - .7, in, .475, now);
                    p.until = now + 20 + r.nextInt(60);
                }
            }
            default -> { }
        }
    }

    static void run(long seed, int kind, int id) {
        Random r = new Random(seed);
        Lane l = new Lane(r);
        cases++;
        List<Person> all = new ArrayList<>();
        int many = kind == 8 ? 12 + r.nextInt(18) : kind == 0 ? 4 + r.nextInt(8) : 1 + r.nextInt(3);
        for (int i = 0; i < many; i++) all.add(person(l, r, kind == 8 ? r.nextInt(8) : kind, all));
        List<Wheel> cars = new ArrayList<>();
        for (int i = 0, k = 1 + r.nextInt(2); i < k; i++) {
            Wheel w = new Wheel();
            w.s = 14 - i * 8;
            w.grip = .8 + r.nextDouble() * .3;
            path(l, w);
            cars.add(w);
        }
        TrafficMind.Cross cross = kind == 2 && l.at(l.t, 45) == 0 ? new TrafficMind.Cross(40, -3.5, 44, 9.5, l.at(l.y, 42)) : null;
        int stutter = r.nextInt(4) == 0 ? 60 + r.nextInt(200) : 9999, by = 2 + r.nextInt(2);
        List<Integer> stood = new ArrayList<>(), need = new ArrayList<>();
        for (int now = 0; now < 420; now++) {
            for (Person p : all) {
                mind(l, p, r, now, cars.get(0));
                double k = now >= stutter && now < stutter + 40 && p.who == TrafficMind.PLAYER ? by : 1; // (their own game runs on)
                double mx = p.vx * k, mz = p.vz * k;
                if (p.looks) for (Wheel w : cars) if (TrafficMind.waits(path(l, w), me(w), p.x, p.z, p.vx, p.vz, .115)) {
                    mx = mz = 0;
                    p.waited = true;
                    break;
                }
                p.x += mx;
                p.z += mz;
                p.dx = mx;
                for (double q = 0, best = 1e9; q < 174; q += .5) { // (the ground's as high as it is beside the road)
                    double far = Math.hypot(p.x - l.at(l.x, q), p.z - l.at(l.z, q));
                    if (far < best) {
                        best = far;
                        p.on = q;
                    }
                }
                p.dz = mz;
                p.vx *= p.keep;
                p.vz *= p.keep;
                if (p.air) {
                    p.h += p.vy;
                    p.vy -= .08;
                    if (p.h <= 0) {
                        p.h = 0;
                        p.air = false;
                        p.keep = .85;
                    }
                }
            }
            for (Wheel w : cars) {
                if (now % TrafficMind.LOOK == 0) {
                    path(l, w);
                    lookTicks++;
                    List<TrafficMind.Body> seen = new ArrayList<>();
                    for (Person p : all) {
                        int threat = 0;
                        if (p.who == TrafficMind.CIVILIAN) for (Person o : all) {
                            double far = Math.hypot(o.x - p.x, o.z - p.z);
                            if (o.who == TrafficMind.FIGHTER && far < 10) threat = 2;
                            else if (o.who == TrafficMind.PLAYER && far < 3 && threat == 0) threat = 1;
                        }
                        seen.add(new TrafficMind.Body(p.x, l.at(l.y, p.on) + p.h, p.z, p.dx, p.vy, p.dz, .42, p.who, threat, p.air, p.looks && p.waited && p.dx == 0 && p.dz == 0));
                    }
                    List<TrafficMind.Other> others = new ArrayList<>();
                    for (Wheel o : cars) if (o != w) others.add(new TrafficMind.Other(l.at(l.x, o.s), l.at(l.y, o.s), l.at(l.z, o.s), Math.cos(l.at(l.t, o.s)), Math.sin(l.at(l.t, o.s)), o.v, CAR_L, CAR_W, false));
                    w.act = TrafficMind.look(w.p, me(w), w.mind, seen, others, new TrafficMind.Road(l.bend(w.s), 99, cross == null ? List.of() : List.of(cross)));
                    w.mind = w.act.next();
                }
                // The car answers a tick late, and no better than its brakes and the hill let it.
                double most = stops(l, w), a = w.lateHard ? -most : Math.max(-most, w.late), was = w.a;
                w.late = w.act.a();
                w.lateHard = w.act.hard();
                double v = Math.max(0, w.v + a);
                w.a = v - w.v;
                w.v = v;
                w.s += v;
                metres += v;
                seconds += .05;
                PACE[kind][0] += v;
                PACE[kind][1]++;
                if (kind == 0 && now > 2 && v > 0) {
                    double j = Math.abs(w.a - was);
                    sumJerk2 += j * j;
                    jerks++;
                    worstJerk = Math.max(worstJerk, j);
                }
                if (v < .003 && w.stoodAt < 0 && now > 30) {
                    w.stoodAt = now;
                    if (w == cars.get(0)) stood.add(now);
                }
                if (v > .03) w.stoodAt = -1;
                // Touched?
                double cx = l.at(l.x, w.s), cz = l.at(l.z, w.s), t = l.at(l.t, w.s);
                for (Person p : all) {
                    if (p.mode == -9) continue; // (once each)
                    double fx = (p.x - cx) * Math.cos(t) + (p.z - cz) * Math.sin(t), fz = -(p.x - cx) * Math.sin(t) + (p.z - cz) * Math.cos(t);
                    if (w == cars.get(0)) {
                        double off = TrafficMind.near(path(l, w), p.x, p.z, -3, 25);
                        if (p.h < 6 && off < (p.who == TrafficMind.FIGHTER ? 7.5 : 2.6) || cross != null && cross.far(p.x, p.z) < 3) need.add(now);
                    }
                    if (v < .005 || p.h > 1.5 || Math.hypot(Math.max(0, Math.abs(fx) - CAR_L), Math.max(0, Math.abs(fz) - CAR_W)) > .35) continue;
                    int col = p.who == TrafficMind.CIVILIAN ? 0 : room(l, w, p, now) ? 1 : 2;
                    BY[kind][col]++;
                    if (col == 0) civilians++;
                    else if (col == 1) unfair++;
                    else {
                        fair++;
                        fairSpeed += v;
                        if (w.act.hard()) fairHard++;
                    }
                    if (col < 2 && first == null) first = String.format("street %d (%s), tick %d: a %s (%.1f off its height) %.2f on, %.2f across, going %.2f, since tick %d; the car going %.3f, %s", id, KINDS[kind], now, new String[] {"civilian", "player", "fighter"}[p.who], l.at(l.y, p.on) + p.h - l.at(l.y, w.s), fx, fz, Math.hypot(p.dx, p.dz), p.onset, v, w.act);
                    p.mode = -9;
                    p.vx = p.vz = 0;
                    place(l, p, 60, 80, 0);
                }
            }
            if (cars.size() > 1 && cars.get(0).s - cars.get(1).s < CAR_L * 2) {
                bumps++;
                if (first == null) first = "street " + id + ": one car into the other at tick " + now;
                cars.remove(1);
            }
        }
        for (Person p : all) if (p.waited) waited++;
        for (int at : stood) {
            stops++;
            BY[kind][3]++;
            if (need.stream().noneMatch(q -> Math.abs(q - at) < 60)) {
                needless++;
                BY[kind][4]++;
            }
        }
    }

    /** How hard this one can really stop here. */
    static double stops(Lane l, Wheel w) {
        return TrafficMind.HARD * w.grip + (l.at(l.y, w.s + 1) - l.at(l.y, w.s)) * .0245;
    }

    /** Would it have been possible: from when this one last changed what they were doing, at the fastest the car could have been going then? */
    static boolean room(Lane l, Wheel w, Person p, int now) {
        double hard = stops(l, w);
        int since = now - p.onset;
        return since > 4 + Math.min(TrafficMind.TOP, w.v + hard * Math.max(0, since - 1)) / hard;
    }

    static TrafficMind.Path path(Lane l, Wheel w) {
        l.path(w.p, w.s);
        return w.p;
    }

    /** As Traffic has it: what its brakes have been seen to do, and the hill. */
    static TrafficMind.Me me(Wheel w) {
        return new TrafficMind.Me(w.v, CAR_L, CAR_W, TrafficMind.grip(w.p, TrafficMind.HARD * Math.min(1, w.grip)));
    }
}
