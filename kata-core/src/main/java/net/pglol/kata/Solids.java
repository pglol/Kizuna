package net.pglol.kata;

import net.fabricmc.fabric.api.event.lifecycle.v1.ServerEntityEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.entity.Entity;
import net.minecraft.entity.ItemEntity;
import net.minecraft.entity.LivingEntity;
import net.minecraft.network.RegistryByteBuf;
import net.minecraft.network.codec.PacketCodec;
import net.minecraft.network.packet.CustomPayload;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.util.Identifier;
import net.minecraft.util.math.Box;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.Vec3d;
import net.minecraft.util.shape.VoxelShape;
import net.minecraft.util.shape.VoxelShapes;
import net.minecraft.world.World;
import net.pglol.kata.api.Solid;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Consumer;

/**
 * What makes a Solid solid. Minecraft only knows boxes square to the world, so everything that asks whether there's something
 * in the way (walking, falling, "is there room there", a limp body, a strike, a foot looking for the ground) asks here too.
 * A world with none in it costs a glance at an empty list.
 */
public final class Solids {
    private Solids() {}

    /** Every world keeps its own (see SolidWorldMixin): gone with it, and never seen by the other side's thread. */
    public interface Here {
        List<Solid> kata$solids();

        /** Someone's being moved in it: the solids have their own turn after the blocks (see move). */
        void kata$moving(boolean on);
    }

    /** Every entity remembers what it stands on (see SolidMoveMixin). */
    public interface Rider {
        Solid kata$on();

        void kata$on(Solid s);

        /** The way out of what it just slid along (null: nothing in the way). */
        void kata$out(Vec3d n);
    }

    /** Told on the player's own screen when their body, or one whose fall they're working out, meets one (see client SolidFeel). */
    public static Consumer<Met> tell = m -> {};

    static void register() {
        PayloadTypeRegistry.playC2S().register(Met.ID, Met.CODEC);
        ServerPlayNetworking.registerGlobalReceiver(Met.ID, (m, ctx) -> heard(ctx.player(), m));
        ServerEntityEvents.ENTITY_LOAD.register((e, w) -> { if (e instanceof Solid s) add(w, s); });
        ServerEntityEvents.ENTITY_UNLOAD.register((e, w) -> { if (e instanceof Solid s) drop(w, s); });
        // Whoever stands on one that's moving goes with it (players do it on their own screens).
        ServerTickEvents.END_WORLD_TICK.register(w -> {
            for (Solid s : in(w)) {
                Vec3d mid = s.bounds().getCenter();
                if (s.carry(mid).squaredDistanceTo(mid) < 1e-9) continue;
                for (LivingEntity e : w.getEntitiesByClass(LivingEntity.class, s.bounds().expand(0.2, 0.6, 0.2), x -> !(x instanceof ServerPlayerEntity))) if (((Rider) e).kata$on() == s) ride(e);
            }
        });
    }

    public static List<Solid> in(World w) {
        return ((Here) w).kata$solids();
    }

    public static void add(World w, Solid s) {
        if (!in(w).contains(s)) in(w).add(s);
    }

    public static void drop(World w, Solid s) {
        in(w).remove(s);
    }

    private static boolean gone(Solid s) {
        return s instanceof Entity e && e.isRemoved();
    }

    /** Is any of one in that box? */
    public static boolean any(World w, Entity who, Box b) {
        for (Solid s : in(w)) if (s != who && !gone(s) && s.bounds().intersects(b)) for (Solid.Piece p : s.pieces()) if (p.meets(b)) return true;
        return false;
    }

    /** For Minecraft's own question (is there room for `who` there?): what's in that box, if it's asked for somebody. */
    public static List<VoxelShape> shapes(World w, Entity who, Box b, List<VoxelShape> was) {
        // (A question with nobody behind it is about walls: hangs, cover, being splatted. A solid is none of those: bodies bounce off it.
        // And a player's own game has already said where they can go: the server's idea of where it is runs a moment ahead.)
        if (who == null || who instanceof Solid || who.noClip || !w.isClient && KataCore.moveCheck && who instanceof ServerPlayerEntity || !any(w, who, b)) return was;
        List<VoxelShape> all = new ArrayList<>(was);
        all.add(VoxelShapes.cuboid(b));
        return all;
    }

    /** The top of what there is to stand on there, between the two heights (NaN: nothing). */
    public static double top(World w, double x, double z, double top, double bottom) {
        double best = Double.NaN;
        for (Solid s : in(w)) {
            Box b = s.bounds();
            if (x < b.minX || x > b.maxX || z < b.minZ || z > b.maxZ || bottom > b.maxY || top < b.minY) continue;
            for (Solid.Piece p : s.pieces()) {
                if (Math.abs(p.left(x, z)) > p.hx + 0.06 || Math.abs(p.ahead(x, z)) > p.hz + 0.06) continue;
                double t = p.top(p.ahead(x, z));
                if (t <= top + 1e-3 && t >= bottom && !(t <= best)) best = t;
            }
        }
        return best;
    }

    /** Where a line first meets one, and which way that face of it looks. */
    public record Seen(Solid solid, Vec3d at, Vec3d out, double far) { }

    public static Seen ray(World w, Vec3d from, Vec3d to) {
        Seen best = null;
        Box line = null;
        Vec3d d = to.subtract(from);
        double len = d.length();
        for (Solid s : in(w)) {
            if (line == null) line = new Box(from, to);
            if (gone(s) || !s.bounds().intersects(line)) continue;
            for (Solid.Piece p : s.pieces()) {
                double l = p.left(from.x, from.z), f = p.ahead(from.x, from.z), dl = d.x * p.cos + d.z * p.sin, df = d.z * p.cos - d.x * p.sin, sl = p.slope(), mid = (p.front + p.back) / 2;
                // Inside while under every one of its six faces: {how far over it at the start, how that changes along the line}.
                double[][] over = {{l - p.hx, dl}, {-l - p.hx, -dl}, {f - p.hz, df}, {-f - p.hz, -df}, {p.low - from.y, -d.y}, {from.y - mid - sl * f, d.y - sl * df}};
                double in = -1, out = 1;
                int face = -1;
                for (int k = 0; k < 6 && in <= out; k++) {
                    double a = over[k][0], b = over[k][1];
                    if (Math.abs(b) < 1e-12) {
                        if (a > 0) in = 2;
                    } else if (b < 0) {
                        if (-a / b > in) { in = -a / b; face = k; }
                    } else out = Math.min(out, -a / b);
                }
                if (face < 0 || in < 0 || in > out || best != null && in * len >= best.far) continue;
                double sq = Math.sqrt(1 + sl * sl);
                Vec3d n = switch (face) {
                    case 0 -> new Vec3d(p.cos, 0, p.sin);
                    case 1 -> new Vec3d(-p.cos, 0, -p.sin);
                    case 2 -> new Vec3d(-p.sin, 0, p.cos);
                    case 3 -> new Vec3d(p.sin, 0, -p.cos);
                    case 4 -> new Vec3d(0, -1, 0);
                    default -> new Vec3d(p.sin * sl / sq, 1 / sq, -p.cos * sl / sq);
                };
                best = new Seen(s, from.add(d.multiply(in)), n, in * len);
            }
        }
        return best;
    }

    // ---- moving into them, over them, on them ----

    private record Near(Solid solid, Solid.Piece p) { }

    /**
     * Someone on the move: `asked` is what they meant to do, `went` what the blocks leave of it; returned, what the solids leave of
     * that. Along a side they slide, whichever way it stands; what's no higher than a step they step up; a slope they walk up.
     */
    public static Vec3d move(Entity e, Vec3d asked, Vec3d went) {
        World w = e.getWorld();
        Rider rider = (Rider) e;
        Solid was = rider.kata$on();
        if (in(w).isEmpty() || e instanceof Solid || e.noClip || !(e instanceof LivingEntity || e instanceof ItemEntity) || e instanceof ServerPlayerEntity || e.hasVehicle()) {
            if (was != null) rider.kata$on(null);
            return went;
        }
        Box b = e.getBoundingBox(), reach = b.stretch(went).expand(0.3, 0.7, 0.3);
        List<Near> near = null;
        for (Solid s : in(w)) {
            if (gone(s) || !s.bounds().intersects(reach)) continue;
            if (near == null) near = new ArrayList<>();
            for (Solid.Piece p : s.pieces()) if (p.meets(reach)) near.add(new Near(s, p));
        }
        if (near == null || near.isEmpty()) {
            if (was != null) rider.kata$on(null);
            return went;
        }
        double hw = b.getLengthX() / 2, tall = b.getLengthY(), x0 = b.minX + hw, y0 = b.minY, z0 = b.minZ + hw, x = x0, y = y0 + went.y, z = z0;
        boolean standing = e.isOnGround() || was != null;
        double step = standing ? e.getStepHeight() : 0.1;
        Solid on = null;
        for (Near n : near) {
            if (n.p.into(x, z, hw, hw, null) <= 1e-6) continue;
            double t = n.p.top(x, z, hw, hw);
            // (Stood on it, its top may have come up through the feet since: they come up with it.)
            if (went.y <= 0 && y < t && y0 >= t - (was == n.solid ? 0.35 : 0.03)) {
                y = t;
                on = n.solid;
            } else if (went.y > 0 && y0 + tall <= n.p.low + 1e-3 && y + tall > n.p.low) y = n.p.low - tall;
        }
        int steps = MathHelper.clamp((int) Math.ceil(went.horizontalLength() / 0.12), 1, 40);
        double[] out = new double[2];
        double nx = 0, nz = 0;
        boolean side = false;
        for (int k = 0; k < steps; k++) {
            x += went.x / steps;
            z += went.z / steps;
            for (int it = 0; it < 3; it++) {
                boolean moved = false;
                for (Near n : near) {
                    double deep = n.p.into(x, z, hw, hw, out);
                    if (deep <= 1e-6 || y + tall <= n.p.low + 1e-4) continue;
                    double t = n.p.top(x, z, hw, hw);
                    if (y >= t - 1e-4) continue;
                    if (t - y <= step) {
                        y = t;
                        on = n.solid;
                        continue;
                    }
                    x += out[0] * deep;
                    z += out[1] * deep;
                    nx = out[0];
                    nz = out[1];
                    side = moved = true;
                }
                if (!moved) break;
            }
        }
        // Walking down a slope of it (a windscreen) the feet stay on it, they don't hop down it.
        if (on == null && was != null && standing && asked.y <= 0) {
            double t = Double.NEGATIVE_INFINITY;
            for (Near n : near) if (n.p.into(x, z, hw, hw, null) > 1e-6) t = Math.max(t, n.p.top(x, z, hw, hw));
            if (y > t && y - t < 0.3) {
                y = t;
                on = was;
            }
        }
        rider.kata$on(on);
        rider.kata$out(side ? new Vec3d(nx, 0, nz) : null);
        if (on != null && !standing && asked.y < -0.3) landed(e, on, -asked.y);
        if (!side && on == null && y == y0 + went.y) return went;
        Vec3d r = new Vec3d(side ? MathHelper.clamp(x - x0, -1.5 - Math.abs(went.x), 1.5 + Math.abs(went.x)) : went.x, y == y0 + went.y ? went.y : y - y0, side ? MathHelper.clamp(z - z0, -1.5 - Math.abs(went.z), 1.5 + Math.abs(went.z)) : went.z);
        // (Pushed aside or lifted: never into a wall for it.)
        return Entity.adjustMovementForCollisions(e, r, b, w, List.of());
    }

    /** Taken along by what it stands on. */
    public static void ride(Entity e) {
        Solid s = ((Rider) e).kata$on();
        if (s == null) return;
        if (gone(s)) {
            ((Rider) e).kata$on(null);
            return;
        }
        Vec3d d = s.carry(e.getPos()).subtract(e.getPos());
        if (d.lengthSquared() < 1e-10) return;
        d = Entity.adjustMovementForCollisions(e, d, e.getBoundingBox(), e.getWorld(), List.of());
        e.setPosition(e.getPos().add(d));
    }

    // ---- being hit ----

    /** Come down on it feet first at that speed (blocks a tick). */
    private static void landed(Entity e, Solid on, double speed) {
        if (!(e instanceof LivingEntity) || !(on instanceof Entity s)) return;
        if (!e.getWorld().isClient) on.struck(new Solid.Hit(e, e.getPos(), new Vec3d(0, -1, 0), feet(speed), Solid.How.FEET));
        else tell.accept(new Met(e.getId(), s.getId(), e.getPos(), new Vec3d(0, -1, 0), (float) speed, true));
    }

    private static float feet(double speed) {
        return (float) MathHelper.clamp((speed - 0.45) * 1.1, 0.02, 1.2);
    }

    /** As walls take it (see Walls.slam). */
    private static float body(double speed) {
        return (float) MathHelper.clamp((speed - 0.15) * 3.2, 0.1, 1.8);
    }

    /** Client -> server: this body (the player's own, or a fighter's whose fall they're working out) met that solid there, going that way that fast (blocks a tick). */
    public record Met(int body, int solid, Vec3d at, Vec3d way, float speed, boolean feet) implements CustomPayload {
        public static final Id<Met> ID = new Id<>(Identifier.of(KataCore.ID, "solid_met"));
        public static final PacketCodec<RegistryByteBuf, Met> CODEC = PacketCodec.of((v, b) -> {
            b.writeVarInt(v.body);
            b.writeVarInt(v.solid);
            b.writeVec3d(v.at);
            b.writeVec3d(v.way);
            b.writeFloat(v.speed);
            b.writeBoolean(v.feet);
        }, b -> new Met(b.readVarInt(), b.readVarInt(), b.readVec3d(), b.readVec3d(), b.readFloat(), b.readBoolean()));
        @Override public Id<? extends CustomPayload> getId() { return ID; }
    }

    private static void heard(ServerPlayerEntity p, Met m) {
        World w = p.getWorld();
        if (!(w.getEntityById(m.solid) instanceof Solid s) || !Float.isFinite(m.speed) || m.speed <= 0) return;
        // (A client's word: only for its own body or one it's been given, only close by, and only so hard.)
        if (!(m.at.squaredDistanceTo(p.getPos()) < 48 * 48) || !s.bounds().expand(1.5).contains(m.at) || !(m.way.lengthSquared() < 2)) return;
        Entity who = m.body == p.getId() ? p : w.getEntityById(m.body);
        if (who != p && !(who instanceof Dummy d && d.fallWith(p))) return;
        if (who.squaredDistanceTo(m.at) > 6 * 6 || who instanceof LivingEntity l && !l.isAlive() || p.isSpectator()) return;
        double speed = Math.min(m.speed, 2.2);
        // It hurts as a wall would, and as seldom.
        if (!m.feet && who instanceof ServerPlayerEntity sp && !KataCore.hurtBy(sp, speed)) return;
        if (!m.feet && who instanceof Dummy d && !d.hurtBy(speed)) return;
        s.struck(new Solid.Hit(who, m.at, m.way, m.feet ? feet(speed) : body(speed), m.feet ? Solid.How.FEET : Solid.How.BODY));
    }

    /** A strike that touched nobody: did it meet one of these (before any wall)? Then it's hit that hard. */
    static boolean strike(ServerPlayerEntity p, Vec3d from, Vec3d to, double wall, float amount) {
        Seen s = ray(p.getWorld(), from, to);
        if (s == null || s.far > wall) return false;
        s.solid.struck(new Solid.Hit(p, s.at, to.subtract(from).normalize(), amount, Solid.How.BLOW));
        return true;
    }
}
