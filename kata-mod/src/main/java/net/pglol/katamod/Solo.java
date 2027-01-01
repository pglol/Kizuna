package net.pglol.katamod;

import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.minecraft.entity.LivingEntity;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.util.math.Vec3d;
import net.pglol.kata.Dummy;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/**
 * "Watch this." A lot of them have come at somebody, and the strongest of them (one with an aura he can't keep in) now and then wants it
 * for himself. The rest stand off in a ring and watch. Beat him and they lose their nerve and run, though sometimes one stays and has a
 * go himself. Keep hitting the ones watching, and they're all in it.
 */
final class Solo {
    private Solo() {}

    /** How often, when there's one of them who could. */
    private static final float OFTEN = 0.5f, STAYS = 0.35f;
    private static final double RING = 5.6;
    private static final int LONGEST = 20 * 180, RUN_FOR = 20 * 14;

    private static final class Bout {
        final Dummy one;
        final ServerPlayerEntity p;
        final List<Watcher> round = new ArrayList<>();
        final int since;
        int struck, off;

        Bout(Dummy one, ServerPlayerEntity p, int since) {
            this.one = one;
            this.p = p;
            this.since = since;
        }
    }

    private static final List<Bout> ON = new ArrayList<>();
    /** Who a lot of them have already made their mind up about, and till when it stands. */
    private static final Map<String, Integer> ASKED = new HashMap<>();
    /** Set for whoever's asking to see one (the next lot that could, will). */
    private static final java.util.Set<UUID> SURE = new java.util.HashSet<>();

    static void register() {
        ServerTickEvents.END_SERVER_TICK.register(s -> {
            if (net.pglol.kata.Stage.closed) return;
            int now = s.getTicks();
            if (now % 5 != 0) return;
            for (Iterator<Bout> it = ON.iterator(); it.hasNext(); ) if (over(it.next(), now)) it.remove();
            if (now % 10 != 0) return;
            for (ServerPlayerEntity p : s.getPlayerManager().getPlayerList()) if (p.isAlive() && !p.isSpectator()) ask(p, now);
            if (now % 1200 == 0) ASKED.values().removeIf(t -> t < now);
        });
        ServerLifecycleEvents.SERVER_STOPPING.register(s -> {
            ON.clear();
            ASKED.clear();
            SURE.clear();
        });
    }

    static void sure(ServerPlayerEntity p) {
        SURE.add(p.getUuid());
    }

    /** The one having it out by himself (he sees it through: he doesn't rob them or run). */
    static boolean one(Dummy d) {
        for (Bout b : ON) if (b.one == d) return true;
        return false;
    }

    /** Strong enough to want them for himself. */
    private static boolean strong(Dummy d) {
        return d.skill >= 3 && Auras.leaking(d);
    }

    /** Several of a side after them, just now: does the best of them want it alone? Asked once a fight. */
    private static void ask(ServerPlayerEntity p, int now) {
        for (Bout b : ON) if (b.p == p) return;
        Map<String, List<Dummy>> sides = new HashMap<>();
        for (Dummy d : p.getWorld().getEntitiesByClass(Dummy.class, p.getBoundingBox().expand(18), d -> d.isAlive() && d.foe() == p && d.over == null && !d.side.isEmpty())) sides.computeIfAbsent(d.side, k -> new ArrayList<>()).add(d);
        for (var e : sides.entrySet()) {
            String k = p.getUuid() + e.getKey();
            boolean asked = ASKED.getOrDefault(k, 0) > now;
            ASKED.put(k, now + 20 * 20); // (as long as it's going on)
            List<Dummy> all = e.getValue();
            if (asked || all.size() < 2) {
                if (!asked) ASKED.remove(k); // (the rest of them aren't in it yet)
                continue;
            }
            Dummy best = all.stream().filter(Solo::strong).max(Comparator.comparingDouble(d -> d.skill + d.might)).orElse(null);
            if (best == null || best.getHealth() < best.getMaxHealth() * 0.7f) continue;
            if (!SURE.remove(p.getUuid()) && p.getRandom().nextFloat() > OFTEN) continue;
            begin(best, all, p, now);
            return;
        }
    }

    private static void begin(Dummy best, List<Dummy> all, ServerPlayerEntity p, int now) {
        Bout b = new Bout(best, p, now);
        all.remove(best);
        for (int i = 0; i < all.size(); i++) {
            Dummy d = all.get(i);
            Watcher w = new Watcher(b, d, i, all.size());
            b.round.add(w);
            d.over = w;
            d.calm();
        }
        ON.add(b);
        Muggers.say(p, best, one(p, "Nobody touch them. Watch this.", "Back up, all of you. This one's mine.", "I've got this. Just watch.", "Give us some room. I want to see what they've got."));
    }

    private static String one(LivingEntity by, String... of) {
        return of[by.getRandom().nextInt(of.length)];
    }

    private static boolean over(Bout b, int now) {
        b.round.removeIf(w -> !w.d.isAlive() || w.d.isRemoved() || w.d.over != w);
        boolean gone = b.p.isRemoved() || !b.p.isAlive() || b.p.isSpectator() || b.p.isCreative();
        if (!b.one.isAlive()) {
            if (gone) letGo(b, null);
            else lost(b);
            return true;
        }
        if (gone) {
            letGo(b, b.p.isAlive() ? null : one(b.one, "That's it? That's all you had?", "Told you. Watch and learn.", "Stay down."));
            return true;
        }
        for (Watcher w : b.round) {
            if (w.d.getHealth() < w.health - 0.5f) b.struck++;
            w.health = w.d.getHealth();
        }
        if (b.struck > 1) { // (once could be by accident)
            List<Watcher> all = List.copyOf(b.round);
            if (!all.isEmpty()) Muggers.say(b.p, all.get(0).d, one(b.p, "Right, that's it. Get them!", "You want all of us? Fine."));
            letGo(b, null);
            for (Watcher w : all) w.d.engage(b.p, 20 * 90);
            return true;
        }
        b.off = b.one.foe() == b.p ? 0 : b.off + 5;
        if (b.off > 60 || now - b.since > LONGEST || b.round.isEmpty()) {
            letGo(b, null);
            return true;
        }
        return false;
    }

    /** It's done with, one way or the other: back to whatever each of them does. */
    private static void letGo(Bout b, String says) {
        if (says != null && b.one.getServer() != null) b.p.sendMessage(net.minecraft.text.Text.literal(b.one.getName().getString() + "  ").formatted(net.minecraft.util.Formatting.GRAY).append(net.minecraft.text.Text.literal(says).withColor(0xF2ECE0)), false);
        for (Watcher w : b.round) w.d.over = null;
    }

    /** He's been beaten, in front of all of them. */
    private static void lost(Bout b) {
        List<Watcher> all = new ArrayList<>(b.round);
        all.sort(Comparator.comparingDouble(w -> -(w.d.skill + w.d.might)));
        boolean stays = !all.isEmpty() && b.p.getRandom().nextFloat() < STAYS;
        if (stays) {
            Dummy d = all.remove(0).d;
            d.over = null;
            Muggers.say(b.p, d, one(b.p, "I'm not running. Come on, then.", "Go on, run, the lot of you. I'm staying.", "You're tired. I'm not."));
            d.engage(b.p, 20 * 90);
        }
        if (!all.isEmpty()) Muggers.say(b.p, all.get(0).d, one(b.p, "No way. He's down. Go, go!", "Did you see that? Run!", "I'm not fighting that. I'm out."));
        for (Watcher w : all) w.d.over = new Runner(w.d, b.p);
    }

    /** Stood round it, out of the way, turned to it; they move with it, and get out of the way when it comes at them. */
    private static final class Watcher implements Dummy.Life {
        final Bout b;
        final Dummy d;
        final int n, of, pose;
        float health;
        private double round = Double.NaN;
        private Vec3d to;

        Watcher(Bout b, Dummy d, int n, int of) {
            this.b = b;
            this.d = d;
            this.n = n;
            this.of = of;
            health = d.getHealth();
            pose = new int[] {Dummy.POCKETS, 0, Dummy.PHONE, 0}[Math.floorMod(d.getId(), 4)]; // (there's always one filming it)
        }

        @Override
        public boolean provoked(Dummy d, LivingEntity by) {
            return by != b.p; // (told to keep out of it; anybody else is another matter)
        }

        @Override
        public void tick(Dummy d) {
            Vec3d mid = b.one.getPos().add(b.p.getPos()).multiply(0.5);
            Vec3d off = d.getPos().subtract(mid).multiply(1, 0, 1);
            double far = off.length(), a = Math.atan2(off.z, off.x);
            if (Double.isNaN(round)) round = of < 2 ? a : spread(mid);
            double near = Math.min(d.distanceTo(b.p), d.distanceTo(b.one));
            if ((d.age + d.getId()) % 8 == 0) {
                if (near < 3.2) { // it's come to them: back out of it
                    LivingEntity from = d.squaredDistanceTo(b.p) < d.squaredDistanceTo(b.one) ? b.p : b.one;
                    Vec3d away = d.getPos().subtract(from.getPos()).multiply(1, 0, 1);
                    away = away.lengthSquared() < 1e-3 ? new Vec3d(1, 0, 0) : away.normalize();
                    to = d.getPos().add(away.multiply(3));
                    round = Math.atan2(to.z - mid.z, to.x - mid.x);
                } else if (far > RING + 2.5 || far < RING - 1.8) to = mid.add(Math.cos(round) * RING, 0, Math.sin(round) * RING);
                if (to != null) d.walkTo(to, near < 3.2 || far > RING + 5);
            }
            if (to != null) {
                d.busyWith(0);
                if (d.getPos().subtract(to).horizontalLengthSquared() < 0.8 || !d.walking()) to = null;
                else return;
            }
            d.stand();
            d.busyWith(pose);
            Townsfolk.Folk.face(d, near == d.distanceTo(b.p) ? b.p : b.one);
        }

        /** Shared out on the side they're on, so they aren't stood in each other. */
        private double spread(Vec3d mid) {
            Vec3d back = b.one.getPos().subtract(mid).multiply(1, 0, 1);
            return Math.atan2(back.z, back.x) + (n - (of - 1) / 2.0) * Math.min(1.1, 4.2 / of);
        }
    }

    /** Scared: away by the streets, a look back at the end of it, and then home (see each of their own lives). */
    private static final class Runner implements Dummy.Life {
        private final LivingEntity from;
        private final int till, go;
        private final Walks.Way way = new Walks.Way();
        private net.minecraft.util.math.BlockPos to;

        Runner(Dummy d, LivingEntity from) {
            this.from = from;
            go = d.age + 3 + d.getRandom().nextInt(14); // (it takes a moment to sink in)
            till = d.age + RUN_FOR + d.getRandom().nextInt(80);
            if (d.life instanceof Muggers.Mugger m) m.scared();
        }

        @Override
        public boolean provoked(Dummy d, LivingEntity by) {
            return false;
        }

        @Override
        public void tick(Dummy d) {
            d.busyWith(0);
            if (d.age < go) {
                d.stand();
                Townsfolk.Folk.face(d, from);
                return;
            }
            if (d.age > till) {
                d.over = null;
                return;
            }
            ServerWorld w = (ServerWorld) d.getWorld();
            Vec3d away = d.getPos().subtract(from.getPos()).multiply(1, 0, 1);
            if (to == null && d.age % 5 == 0) {
                var s = Walks.on(w, d.getPos(), away, 16, 44);
                if (s != null) to = s.stand();
            }
            if (to != null) {
                int how = way.after(d, to, 0.34);
                if (how == 0 || how == 2) return;
                to = null;
                way.drop();
            }
            if (d.age % 8 == 0) { // (nowhere known from here: just away)
                away = away.lengthSquared() < 1e-3 ? new Vec3d(1, 0, 0) : away.normalize();
                for (float turn : new float[] {0, 0.7f, -0.7f, 1.4f, -1.4f}) {
                    d.walkTo(d.getPos().add(away.rotateY(turn).multiply(10)), true);
                    if (d.walking()) break;
                }
            }
        }
    }
}
