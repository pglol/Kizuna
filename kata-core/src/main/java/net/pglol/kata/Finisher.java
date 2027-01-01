package net.pglol.kata;

import net.fabricmc.fabric.api.networking.v1.PlayerLookup;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.entity.LivingEntity;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.sound.SoundCategory;
import net.minecraft.sound.SoundEvents;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Box;
import net.minecraft.util.math.Vec3d;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.function.BiPredicate;

/**
 * Finishers. Anyone one good blow from the end is open: they sway on their feet and it shows on them. The next strike that
 * gets through (any left click, by anyone, player or NPC) isn't one more hit but the end of it: the two of them are taken
 * through a short scene of their own, out of the school the strike belongs to, and the last blow of it finishes them.
 * It has to land first: a guard, a parry or a slip still saves you. Neither can be touched while it runs.
 */
public final class Finisher {
    private Finisher() {}

    /** Where the last blow sends them: along the line of it, across it (to the striker's right), and up; into the ground, cracking it. stays: how long
     *  they're left where it put them (in the wall, on the floor) before it's over for them, in ticks;
     *  left: how far along from where they stood that is. */
    public record Kind(String id, String name, String style, boolean quick, int length, int[] hits, double gap, double passAt, double pass,
                       double along, double across, double up, boolean crater, int stays, double left) {
        Kind(String id, String name, String style, boolean quick, int length, int[] hits, double gap, double passAt, double pass, double along, double across, double up, boolean crater) {
            this(id, name, style, quick, length, hits, gap, passAt, pass, along, across, up, crater, 0, 0);
        }

        int last() {
            return hits[hits.length - 1];
        }

        /** Only ever arranged (see stage). */
        public boolean arranged() {
            return style.equals("scene");
        }

        /** Which of its blows puts them in the ground. */
        public int slam() {
            return arranged() ? 1 : hits.length - 1;
        }
    }

    /** Hits and lengths in ticks. (How each is drawn: client FinishForm, by id.) */
    private static final Kind[] OWN = {
        new Kind("skyline", "SKYLINE", "taijutsu", false, 28, new int[] {4, 9, 19}, 1.15, 0, 0, 0.16, 0, 0.95, false),
        new Kind("headcrack", "LIGHTS OUT", "taijutsu", false, 29, new int[] {7, 12, 22}, 1.05, 0, 0, 0.12, 0, -0.6, true),
        new Kind("last_word", "LAST WORD", "taijutsu", true, 14, new int[] {6}, 1.35, 0, 0, 1.05, 0, 0.34, false),
        new Kind("thousand_palms", "THOUSAND PALMS", "senpu", false, 32, new int[] {3, 5, 7, 9, 11, 13, 15, 26}, 1.35, 0, 0, 1.3, 0, 0.36, false),
        new Kind("eye_of_the_storm", "EYE OF THE STORM", "senpu", false, 38, new int[] {23, 25, 27}, 1.7, 8, 3.7, 0.1, 0, 0.42, false),
        new Kind("whirlwind", "WHIRLWIND", "senpu", true, 17, new int[] {8}, 1.35, 0, 0, 0.5, -0.8, 0.36, false),
        new Kind("moonfall", "MOONFALL", "tenkyaku", false, 34, new int[] {5, 20}, 1.25, 0, 0, 0.05, 0, -1.1, true),
        new Kind("heavens_gate", "HEAVEN'S GATE", "tenkyaku", false, 28, new int[] {4, 9, 21}, 1.3, 0, 0, 0.55, -0.85, 0.4, false),
        new Kind("flash_kick", "FLASH KICK", "tenkyaku", true, 17, new int[] {6}, 1.2, 0, 0, 0.25, 0, 0.9, false),
        // Anybody's, whatever they were taught: with what's around them.
        new Kind("wall", "HEAD FIRST", "wall", false, 54, new int[] {6, 26}, 1.0, 0, 0, -0.16, 0, 0.02, false, 50, 0.05),
        new Kind("faceplant", "GROUNDED", "any", false, 54, new int[] {6, 26}, 1.05, 0, 0, 0.04, 0, 0.16, true, 30, 0.1),
        new Kind("lariat", "CLOTHESLINE", "any", true, 34, new int[] {12}, 1.35, 9, 1.05, -0.06, 0, 0.1, false, 24, -0.85),
        // A scene's, never a fight's, and nobody's hurt by it: picked up by the face, off the ground with them, down astride them; a right, a left, and both hands.
        new Kind("all_the_way_down", "", "scene", false, 92, new int[] {6, 31, 53, 61, 77}, 1.05, 0, 0, 0, 0, 0, false, 40, 0),
    };
    /** Those, and then every weapon's (see WeaponMoves). */
    public static final Kind[] KINDS = java.util.stream.Stream.concat(java.util.Arrays.stream(OWN), WeaponMoves.finishers().stream()).toArray(Kind[]::new);
    private static final int WALL = 9;

    /** Whether this one may be finished by that one here (a server's rules: a bout not yet at its end, the same side). */
    public static BiPredicate<LivingEntity, LivingEntity> may = (by, t) -> true;

    private static final class Scene {
        final LivingEntity by, t;
        final Kind k;
        final Vec3d at, way;
        final float yaw;
        final int start;
        boolean done, landed;

        Scene(LivingEntity by, LivingEntity t, Kind k, Vec3d at, Vec3d way, float yaw, int start) {
            this.by = by;
            this.t = t;
            this.k = k;
            this.at = at;
            this.way = way;
            this.yaw = yaw;
            this.start = start;
        }
    }

    private static final List<Scene> SCENES = new ArrayList<>();
    /** Struck lately (whoever they are, by whom last), watched for being open; and those told of as open. */
    private static final Map<LivingEntity, LivingEntity> STRUCK = new HashMap<>();
    private static final Map<LivingEntity, Boolean> OPEN = new HashMap<>();
    private static final Map<Integer, Integer> LAST = new HashMap<>();
    /** The blow that ends it is being dealt right now: nothing turns it away. */
    private static boolean ending;

    /** In a scene of any sort (a clash battle's one too): nobody else's business. */
    public static boolean busy(LivingEntity e) {
        if (Duel.on(e)) return true;
        for (Scene s : SCENES) if (s.by == e && now(e) - s.start < s.k.length || s.t == e) return true;
        return false;
    }

    private static int now(LivingEntity e) {
        return e.getServer() == null ? 0 : e.getServer().getTicks();
    }

    /** Hurt by a scene that has the two of them to itself. */
    static void deal(LivingEntity by, LivingEntity t, float dmg) {
        if (dmg <= 0) return;
        var src = by instanceof ServerPlayerEntity p ? t.getDamageSources().playerAttack(p) : by instanceof Dummy d ? d.strikeSource() : t.getDamageSources().mobAttack(by);
        t.timeUntilRegen = 0;
        float was = t.getHealth();
        ending = true;
        boolean hit;
        try {
            hit = t.damage(src, dmg);
        } finally {
            ending = false;
        }
        // (The game's own PvP rules don't get a say in a fight: see Fighting.land.)
        if (!hit && t instanceof ServerPlayerEntity p && by instanceof ServerPlayerEntity && !p.isCreative() && !p.isSpectator() && p.isAlive() && p.getHealth() == was) {
            if (was > dmg) p.setHealth(was - dmg);
            else if (Fighting.spare.test(p)) p.setHealth(1);
            else {
                p.setHealth(0);
                p.onDeath(src);
            }
            p.getWorld().sendEntityDamage(p, src);
        }
    }

    static boolean ending() {
        return ending;
    }

    private static boolean body(LivingEntity e) {
        return e instanceof ServerPlayerEntity || e instanceof Dummy;
    }

    /** One good blow from the end. */
    public static boolean low(LivingEntity t) {
        return t.isAlive() && t.getHealth() <= brink(t);
    }

    private static float brink(LivingEntity t) {
        return Math.max(2.2f, t.getMaxHealth() * 0.11f);
    }

    static void struck(LivingEntity by, LivingEntity t) {
        if (body(t)) STRUCK.put(t, by);
    }

    /** Standing where a scene can take them, both of them. */
    private static boolean fit(LivingEntity by, LivingEntity t) {
        if (!body(by) || !body(t) || by == t || busy(by) || busy(t) || Grapple.busy(by) || Grapple.busy(t) || Fighting.juggled(t) || Fighting.lying(t, 12, 10)) return false;
        if (t instanceof Dummy d && (d.down() > 0 || d.splatted() > 0)) return false;
        return Math.abs(by.getY() - t.getY()) < 1.3 && by.squaredDistanceTo(t) < 4.5 * 4.5 && may.test(by, t);
    }

    /** This strike would end them, or leave them one blow from it: that's the finisher, there and then (never a knock
     *  away and a chase after them for the last click). In the air too, on someone with their feet on the floor. */
    static boolean due(LivingEntity by, LivingEntity t, Fighting.Move m, float dmg) {
        return (m.from() != Fighting.From.AIR || t.isOnGround()) && t.getHealth() - dmg <= brink(t) && fit(by, t);
    }

    /** It got through: begin. */
    static void begin(LivingEntity by, LivingEntity t, Fighting.Move m) {
        if (!(by.getWorld() instanceof ServerWorld w)) return;
        Fighting.Style of = Fighting.styleOf(m);
        String style = of == null ? "" : of.id();
        // With a weapon in the hands it's the weapon's own, always.
        WeaponMoves.Set armed = WeaponMoves.of(m);
        if (armed != null) style = armed.id();
        // A wall to one side of them, or behind: into it.
        if (forced < 0 && armed == null && LAST.getOrDefault(by.getId(), -1) != WALL && w.random.nextFloat() < 0.6f && wall(w, by, t) != null) {
            begin(by, t, WALL);
            return;
        }
        // With more of them on you there's no time for the long ones.
        boolean quick = Flow.foes(by).size() >= 2 && w.random.nextFloat() < 0.75f;
        List<Integer> can = new ArrayList<>();
        for (int pass = 0; pass < 3 && can.isEmpty(); pass++)
            for (int i = 0; i < KINDS.length; i++)
                if (i != WALL && !KINDS[i].arranged() && (pass > 1 && WeaponMoves.named(KINDS[i].style) == null || KINDS[i].style.equals(style) || armed == null && KINDS[i].style.equals("any")) && (pass > 0 || KINDS[i].quick == quick && LAST.getOrDefault(by.getId(), -1) != i)) can.add(i);
        begin(by, t, forced >= 0 ? forced : can.get(w.random.nextInt(can.size())));
    }

    /** Only ever this one (to look at them one by one: /kata finisher); -1 any. */
    public static int forced = -1;

    private static Vec3d arrangedWay;

    /** Arranged: this one, by its id, for these two where the first of them stands, along that way. Its blows, in ticks from now. */
    public static int[] stage(LivingEntity by, LivingEntity t, String id, Vec3d way) {
        for (int i = 0; i < KINDS.length; i++) if (KINDS[i].id.equals(id)) {
            arrangedWay = way;
            try {
                begin(by, t, i);
            } finally {
                arrangedWay = null;
            }
            return KINDS[i].hits.clone();
        }
        throw new IllegalArgumentException(id);
    }

    static void begin(LivingEntity by, LivingEntity t, int which) {
        if (!(by.getWorld() instanceof ServerWorld w)) return;
        Kind k = KINDS[which];
        LAST.put(by.getId(), which);
        if (LAST.size() > 512) LAST.clear();
        Vec3d to = t.getPos().subtract(by.getPos()).multiply(1, 0, 1);
        Vec3d way = arrangedWay != null ? arrangedWay : to.lengthSquared() < 1e-4 ? Vec3d.fromPolar(0, by.getYaw()) : to.normalize();
        // Going through them and out past: only with the room for it.
        if (k.pass > 0 && !room(w, by, floor(w, by, t), way, k.pass + 0.5)) {
            int or = k.stays > 0 ? WALL + 1 : 3;
            if (WeaponMoves.named(k.style) != null) for (int i = 0; i < KINDS.length; i++) if (KINDS[i].style.equals(k.style) && KINDS[i].pass == 0) or = i;
            begin(by, t, or);
            return;
        }
        Vec3d at = floor(w, by, t);
        if (which == WALL) {
            Vec3d[] in = wall(w, by, t);
            if (in == null) {
                begin(by, t, WALL + 1);
                return;
            }
            at = in[0];
            way = in[1];
        }
        float yaw = (float) Math.toDegrees(Math.atan2(-way.x, way.z));
        Scene s = new Scene(by, t, k, at, way, yaw, w.getServer().getTicks());
        SCENES.add(s);
        STRUCK.remove(t);
        open(t, false);
        for (LivingEntity e : new LivingEntity[] {by, t}) {
            Fighting.settle(e);
            Meditation.combat(e);
            if (e instanceof Dummy d) d.staged();
        }
        KataNet.FinishOf msg = new KataNet.FinishOf(by.getId(), t.getId(), which, s.at.x, s.at.y, s.at.z, yaw);
        java.util.Set<ServerPlayerEntity> all = new java.util.HashSet<>(PlayerLookup.tracking(by));
        all.addAll(PlayerLookup.tracking(t));
        if (by instanceof ServerPlayerEntity p) all.add(p);
        if (t instanceof ServerPlayerEntity p) all.add(p);
        for (ServerPlayerEntity p : all) if (ServerPlayNetworking.canSend(p, KataNet.FinishOf.ID)) ServerPlayNetworking.send(p, msg);
    }

    /** A flat, whole bit of wall within a step or two of whoever's getting it, with room to put them through it: where the striker stands for that, and which way it is. */
    private static Vec3d[] wall(ServerWorld w, LivingEntity by, LivingEntity t) {
        Vec3d from = new Vec3d(t.getX(), floor(w, by, t).y, t.getZ()), best = null, in = null;
        double near = 2.7;
        for (var d : net.minecraft.util.math.Direction.Type.HORIZONTAL) {
            Vec3d way = Vec3d.of(d.getVector()), face = null;
            for (double y : new double[] {1.05, 0.55, 1.45}) {
                Vec3d a = from.add(0, y, 0);
                var hit = w.raycast(new net.minecraft.world.RaycastContext(a, a.add(way.multiply(near)), net.minecraft.world.RaycastContext.ShapeType.COLLIDER, net.minecraft.world.RaycastContext.FluidHandling.NONE, t));
                if (hit.getType() != net.minecraft.util.hit.HitResult.Type.BLOCK || hit.getSide() != d.getOpposite() || !w.getBlockState(hit.getBlockPos()).isSideSolidFullSquare(w, hit.getBlockPos(), hit.getSide())
                    || face != null && Math.abs(hit.getPos().subtract(face).dotProduct(way)) > 0.02) {
                    face = null;
                    break;
                }
                if (face == null) face = hit.getPos();
            }
            if (face == null) continue;
            Vec3d at = new Vec3d(face.x, from.y, face.z).subtract(way.multiply(OFF_WALL + KINDS[WALL].gap));
            double far = Math.abs(face.subtract(from).dotProduct(way)) + (way.dotProduct(t.getPos().subtract(by.getPos())) < -0.3 ? 0.8 : 0); // (rather not the one behind the striker)
            Box b = by.getBoundingBox().offset(at.subtract(by.getPos())).contract(0.05);
            if (far >= near || !w.isSpaceEmpty(by, b.offset(0, 0.05, 0)) || w.isSpaceEmpty(by, b.offset(0, -0.6, 0))) continue;
            near = far;
            best = at;
            in = way;
        }
        return best == null ? null : new Vec3d[] {best, in};
    }

    /** How far from the wall they're stood, going into it. */
    private static final double OFF_WALL = 0.95;

    /** Where the striker is, down on the ground (the blow that opened it may have had them off it). */
    private static Vec3d floor(ServerWorld w, LivingEntity by, LivingEntity t) {
        Vec3d at = by.getPos();
        if (by.isOnGround()) return at;
        var hit = w.raycast(new net.minecraft.world.RaycastContext(at.add(0, 0.3, 0), at.add(0, -2.5, 0), net.minecraft.world.RaycastContext.ShapeType.COLLIDER, net.minecraft.world.RaycastContext.FluidHandling.NONE, by));
        return new Vec3d(at.x, hit.getType() == net.minecraft.util.hit.HitResult.Type.MISS ? t.getY() : hit.getPos().y, at.z);
    }

    private static boolean room(ServerWorld w, LivingEntity e, Vec3d at, Vec3d way, double far) {
        Box b = e.getBoundingBox().offset(at.subtract(e.getPos())).contract(0.05);
        for (double d = 0.5; d <= far; d += 0.5) {
            if (!w.isSpaceEmpty(e, b.offset(way.multiply(d)))) return false;
            if (w.isSpaceEmpty(e, b.offset(way.multiply(d)).offset(0, -0.6, 0))) return false; // (nothing under it)
        }
        return true;
    }

    private static void open(LivingEntity t, boolean on) {
        if (on == OPEN.getOrDefault(t, false)) return;
        if (on) OPEN.put(t, true);
        else OPEN.remove(t);
        Fighting.relayAround(t, KataNet.OPEN, on ? 1 : 0);
    }

    static void tick(MinecraftServer server) {
        int now = server.getTicks();
        if (now % 4 == 0 && !STRUCK.isEmpty()) for (var it = STRUCK.entrySet().iterator(); it.hasNext(); ) {
            var en = it.next();
            LivingEntity t = en.getKey();
            boolean on = !t.isRemoved() && low(t) && !busy(t) && may.test(en.getValue(), t);
            open(t, on);
            if (t.isRemoved() || !t.isAlive() || !on && t.getHealth() >= t.getMaxHealth()) it.remove();
        }
        for (Scene s : new ArrayList<>(SCENES)) {
            int age = now - s.start;
            // Either of them gone (left the game, a command): it's over, and the one it was for goes the way they were going.
            if (age < s.k.length && (s.by.isRemoved() || !s.by.isAlive()) || s.t.isRemoved() || !s.done && !s.t.isAlive()) {
                if (!s.done && s.t.isAlive()) end(s);
                SCENES.remove(s);
                continue;
            }
            double gone = s.k.pass <= 0 || age < s.k.passAt ? 0 : s.k.pass * Math.min(1, (age - s.k.passAt) / 2.0);
            if (age < s.k.length) keep(s.by, s.at.add(s.way.multiply(gone)), s.yaw);
            if (!s.done) keep(s.t, s.at.add(s.way.multiply(s.k.gap + (s.landed ? s.k.left : 0))), s.yaw + 180);
            for (int i = 0; i < s.k.hits.length; i++) if (age == s.k.hits[i]) {
                boolean last = i == s.k.hits.length - 1, big = last || i == s.k.slam();
                Fighting.relayAround(s.t, KataNet.HIT, Fighting.Part.HEAD.ordinal() | (big ? Fighting.Path.OVERHAND : Fighting.Path.STRAIGHT).ordinal() << 2 | (big ? 1 << 8 | 2 << 9 : 0));
                s.t.getWorld().playSound(null, s.t.getX(), s.t.getY(), s.t.getZ(), big ? SoundEvents.ENTITY_PLAYER_ATTACK_KNOCKBACK : SoundEvents.ENTITY_PLAYER_ATTACK_STRONG, SoundCategory.PLAYERS, 1f, big ? 0.55f : 0.95f + 0.05f * i);
                if (i == s.k.slam()) land(s);
                if (last && s.k.stays == 0) end(s);
            }
            if (s.landed && !s.done && age >= s.k.last() + s.k.stays) end(s);
            if (s.done && age >= s.k.length) SCENES.remove(s);
        }
    }

    /** Held where the scene has them (it's drawn from there on every screen). */
    private static void keep(LivingEntity e, Vec3d spot, float yaw) {
        if (!(e instanceof ServerPlayerEntity)) {
            e.setYaw(yaw);
            e.setBodyYaw(yaw);
            e.setHeadYaw(yaw);
            Vec3d off = spot.subtract(e.getPos());
            e.setVelocity(off.x * 0.7, e.isOnGround() ? 0 : -0.1, off.z * 0.7);
        } // (a player's own game keeps them there: see client Finish)
        e.fallDistance = 0;
    }

    /** What the last of it does to where it puts them. */
    private static void land(Scene s) {
        s.landed = true;
        if (!(s.t.getWorld() instanceof ServerWorld w)) return;
        if (KINDS[WALL] == s.k) {
            Vec3d at = s.at.add(s.way.multiply(s.k.gap + OFF_WALL)).add(0, 1.12, 0);
            Walls.crater(w, BlockPos.ofFloored(at.add(s.way.multiply(0.3))), at, 0.5f, s.by, net.minecraft.util.math.Direction.getFacing(-s.way.x, 0, -s.way.z));
            w.playSound(null, at.x, at.y, at.z, SoundEvents.ENTITY_GENERIC_EXPLODE.value(), SoundCategory.PLAYERS, 0.7f, 1.6f);
        }
        if (s.k.arranged()) { // (cracked, and nothing stood up out of it: it's looked at from down there next)
            Vec3d at = s.at.add(s.way.multiply(s.k.gap + 0.75));
            Walls.dent(w, new Vec3d(at.x, s.at.y, at.z), net.minecraft.util.math.Direction.UP, 0.9f, false);
            w.playSound(null, at.x, at.y, at.z, SoundEvents.ENTITY_GENERIC_EXPLODE.value(), SoundCategory.PLAYERS, 0.8f, 1.3f);
        }
        if (s.k.crater) {
            Vec3d at = s.at.add(s.way.multiply(s.k.gap + (s.k.stays > 0 ? 0.75 : 0.2)));
            Walls.crater(w, BlockPos.ofFloored(at.x, s.at.y - 0.3, at.z), new Vec3d(at.x, s.at.y, at.z), 0.8f, s.by);
            w.playSound(null, at.x, at.y, at.z, SoundEvents.ENTITY_GENERIC_EXPLODE.value(), SoundCategory.PLAYERS, 0.8f, 1.4f);
        }
    }

    private static void end(Scene s) {
        s.done = true;
        if (s.k.arranged()) return;
        LivingEntity by = s.by, t = s.t;
        Vec3d right = new Vec3d(-s.way.z, 0, s.way.x), v = s.way.multiply(s.k.along).add(right.multiply(s.k.across)).add(0, s.k.up, 0);
        ending = true;
        try {
            t.timeUntilRegen = 0;
            t.setInvulnerable(false);
            var src = by instanceof ServerPlayerEntity p ? by.getDamageSources().playerAttack(p) : by.getDamageSources().mobAttack(by);
            boolean hit = t.damage(src, t.getMaxHealth() * 50);
            if (!hit && t.isAlive() && t instanceof ServerPlayerEntity p && !p.isCreative() && !p.isSpectator()) { // (the game's own PvP rules don't get a say in a fight: see Fighting.land)
                if (Fighting.spare.test(p)) p.setHealth(1);
                else {
                    p.setHealth(0);
                    p.onDeath(src);
                }
            }
        } finally {
            ending = false;
        }
        Fighting.tell(by, KataNet.FINISH, t.getId());
        Fighting.tell(t, KataNet.FINISH, t.getId());
        if (t.isAlive()) Fighting.knockdown(t, new Vec3d(v.x, Math.max(v.y, 0.05), v.z), 1.2, 0.8);
        else {
            t.setVelocity(v);
            t.velocityModified = true;
        }
    }
}
