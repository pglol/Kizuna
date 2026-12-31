package net.pglol.kata.client;

import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.minecraft.block.BlockState;
import net.minecraft.block.Blocks;
import net.pglol.kata.api.Upright;
import net.minecraft.block.ChainBlock;
import net.minecraft.block.FenceBlock;
import net.minecraft.block.RodBlock;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.network.ClientPlayerEntity;
import net.minecraft.entity.MovementType;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.state.property.Properties;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Direction;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.World;
import net.pglol.kata.KataNet;
import net.pglol.kata.rig.Bone;
import net.pglol.kata.rig.Pose;
import org.joml.Vector3f;

import java.util.HashMap;
import java.util.Map;

/**
 * Thin things to hold on to: chains, iron bars, fences, rods. Not walls (nothing to put your back to),
 * but everything for the hands.
 *
 *  - Columns (an upright chain, a stack of bars or fences, a standing rod): caught in the air, or jumped
 *    at from the ground, you climb them. Forward/back up and down, sideways round a chain or along a
 *    lattice, crouch to slide, jump to leap off. At the top, forward pulls you over.
 *  - Lines overhead (a chain strung across, a rod sticking out): caught as you go past, you hang and
 *    swing from it like a bar. The speed you came in with becomes the swing; forward pumps it, sideways
 *    goes hand over hand along it, jump lets go with the swing's speed (at the front of the swing, up and
 *    away). Sprinting into it, you're flung through and off at the top on your own: a quick swing.
 *  - Lines underfoot: falling near one, you're drawn onto it and land on it, and walk it like a rope,
 *    arms out. Crouch drops you to hang under it; jump hops off.
 *
 * The body is posed to it (hands on it), for everyone watching too (the server is told which, and works
 * fall damage out with it: a catch is not a landing).
 */
public final class Rigging {
    private Rigging() {}

    public enum Mode { NONE, CLIMB, HANG, ROPE, MOUNT, OVER, SWING }

    /** Sent as parkour acts (after Parkour's own modes): climbing, hanging, on a rope. */
    public static final int ACT_BASE = 16;

    private static Mode mode = Mode.NONE;
    /** The column (climbing) or line (hanging, on it). */
    private static BlockPos at;
    private static Direction.Axis axis = Direction.Axis.Y;
    private static boolean lattice;
    // Climbing: which side of it you're on (flat, from the column out to you).
    private static Vec3d side = new Vec3d(0, 0, 1);
    // Hanging: the swing (radians, radians a tick) and the slide along it (blocks, blocks a tick); the
    // line's height; on a rope, its top.
    private static double theta, omega, along, alongV, lineY, goodTheta;
    // On a rope: how far off its middle you still are (eased in, never snapped), and how far you've
    // walked (a footfall sounds every ROPE_STEP, the same spacing the feet are drawn at).
    private static double ropeLat, ropeWalk;
    static final double ROPE_STEP = 0.8;
    /** How much of what a chain gives hanging from it, it gives walked on. */
    private static final double TREAD = 0.4;

    /** How far a foot travels in a step on a rope at this pace (blocks a second): bounds when running. */
    static double ropeStride(double bps) {
        return ROPE_STEP + MathHelper.clamp((bps - 4) / 2.6, 0, 1) * 0.55;
    }
    private static boolean quick, lastJump = true, lastSneak = true;
    private static int cooldown, ticks, beat;
    private static BlockPos lastLine;

    private static final double HANG_R = 2.0, COM_R = 1.25, G = 0.08;
    /** Swinging under a cable that gives: how hard it's drawn back under it, and the pace (radians a tick) past which the hands and the give of it soak the rest up. */
    private static final double SPAN_G = 0.062, EASY = 0.115;
    /** The strung chain you hang from (null: a rod, a stiff one), and how far it's given under you. */
    private static Span.Line span;
    private static double sag, sagV;

    /** Walking on a chain that gives: how far it's down under your feet, and how fast that's changing. */
    private static double tread, treadV;

    /** The line someone's standing on, or null (theirs: the one by their feet; it gives, so they may be a little under its top or up off it in a stride). */
    static BlockPos under(PlayerEntity p) {
        if (p == MinecraftClient.getInstance().player) return mode == Mode.ROPE ? at : null;
        World w = p.getWorld();
        Vec3d pos = p.getPos();
        BlockPos best = null;
        double bd = 0.9;
        for (int dy = -1; dy <= 1; dy++) {
            BlockPos m = BlockPos.ofFloored(pos.x, pos.y + dy, pos.z);
            BlockState s = Span.state(w, m);
            if (!grip(s) || axisOf(s) == Direction.Axis.Y) continue;
            double d = Math.abs(pos.y - top(w, m));
            if (d < bd) {
                bd = d;
                best = m;
            }
        }
        return best;
    }

    /** The line someone hangs from, or null. */
    static BlockPos lineOf(PlayerEntity p) {
        if (p == MinecraftClient.getInstance().player) return mode == Mode.HANG ? at : null;
        // Theirs: the one they were on a moment ago, for as long as they're hanging (out at the end of a swing
        // there's nothing by the body to tell it by), else whichever their hands would be on.
        World w = p.getWorld();
        Vec3d pos = p.getPos();
        BlockPos was = THEIRS.get(p.getId());
        if (was != null) {
            Direction.Axis a = axisOf(Span.state(w, was));
            if (grip(Span.state(w, was)) && a != Direction.Axis.Y) {
                BlockPos now = a == Direction.Axis.X ? new BlockPos(MathHelper.floor(pos.x), was.getY(), was.getZ()) : new BlockPos(was.getX(), was.getY(), MathHelper.floor(pos.z));
                if (!line(w, now, a)) now = was;
                if (Vec3d.ofCenter(now).distanceTo(pos) < HANG_R + 2.2) {
                    THEIRS.put(p.getId(), now);
                    return now;
                }
            }
        }
        BlockPos best = null;
        double bd = 1.6;
        for (BlockPos m : BlockPos.iterate(BlockPos.ofFloored(pos.x - 3, pos.y, pos.z - 3), BlockPos.ofFloored(pos.x + 3, pos.y + 4, pos.z + 3))) {
            BlockState s = Span.state(w, m);
            if (!grip(s) || axisOf(s) == Direction.Axis.Y || Math.abs(coord(pos, axisOf(s)) - coord(Vec3d.ofCenter(m), axisOf(s))) > 0.51) continue;
            Vec3d c = Vec3d.ofCenter(m);
            double across = axisOf(s) == Direction.Axis.X ? c.z - pos.z : c.x - pos.x, d = Math.abs(Math.hypot(across, c.y - pos.y) - HANG_R - 0.2) + Math.abs(across) * 0.15;
            if (d < bd) {
                bd = d;
                best = m.toImmutable();
            }
        }
        if (best != null) THEIRS.put(p.getId(), best);
        return best;
    }

    /** The line each other player hangs from (forgotten when they let go). */
    private static final Map<Integer, BlockPos> THEIRS = new HashMap<>();

    /** How fast you're going on it (blocks a tick). */
    static double swinging() {
        return mode == Mode.HANG ? Math.abs(omega) * (HANG_R + sag) : 0;
    }

    /** The line just let go of (any part of it, not only the piece held)? */
    private static boolean same(World w, BlockPos b, Direction.Axis a) {
        if (lastLine == null || b.getY() != lastLine.getY() || (a == Direction.Axis.X ? b.getZ() != lastLine.getZ() : b.getX() != lastLine.getX())) return b.equals(lastLine);
        return a == lastAxis;
    }

    private static Direction.Axis lastAxis = Direction.Axis.Y;

    public static boolean active() {
        return mode != Mode.NONE;
    }

    public static Mode mode() {
        return mode;
    }

    // ---- what's what ----

    /** Something to hold: a chain, iron bars, a fence, a rod. */
    static boolean grip(BlockState s) {
        return s.getBlock() instanceof ChainBlock || s.isOf(Blocks.IRON_BARS) || s.getBlock() instanceof FenceBlock || s.getBlock() instanceof RodBlock || s.getBlock() instanceof Upright;
    }

    /** One thing to go round (a chain, a rod, a pipe), not a wall of bars to go across. */
    private static boolean single(BlockState s) {
        return s.getBlock() instanceof ChainBlock || s.getBlock() instanceof RodBlock || s.getBlock() instanceof Upright;
    }

    /** Where in its block it's held: the middle, but for a pipe or a post, where its shape is. */
    private static double cx(World w, BlockPos b) {
        return b.getX() + middle(w, b, Direction.Axis.X);
    }

    private static double cz(World w, BlockPos b) {
        return b.getZ() + middle(w, b, Direction.Axis.Z);
    }

    private static double middle(World w, BlockPos b, Direction.Axis a) {
        BlockState s = Span.state(w, b);
        if (!(s.getBlock() instanceof Upright)) return 0.5;
        var shape = s.getOutlineShape(w, b);
        return shape.isEmpty() ? 0.5 : (shape.getMin(a) + shape.getMax(a)) / 2;
    }

    /** How far the body's held off it: half its own width and half the thickness of what it climbs, and a hair. */
    private static double off(World w, BlockPos b) {
        BlockState s = Span.state(w, b);
        if (!(s.getBlock() instanceof Upright)) return CHAIN_R;
        var shape = s.getOutlineShape(w, b);
        if (shape.isEmpty()) return CHAIN_R;
        double thick = Math.min(shape.getMax(Direction.Axis.X) - shape.getMin(Direction.Axis.X), shape.getMax(Direction.Axis.Z) - shape.getMin(Direction.Axis.Z));
        return Math.max(CHAIN_R, 0.32 + thick / 2);
    }

    /** Going for it: facing it, and pressing on. */
    private static boolean wanted(PlayerEntity p, World w, BlockPos b) {
        return facing(p, cx(w, b), cz(w, b)) && (!(p instanceof ClientPlayerEntity me) || me.input.movementForward > 0.1f);
    }

    /** Which way it runs: an upright one is Y. */
    private static Direction.Axis axisOf(BlockState s) {
        if (s.getBlock() instanceof ChainBlock) return s.get(Properties.AXIS);
        if (s.getBlock() instanceof RodBlock) return s.get(Properties.FACING).getAxis();
        return Direction.Axis.Y;
    }

    private static boolean column(World w, BlockPos b) {
        BlockState s = Span.state(w, b);
        return grip(s) && axisOf(s) == Direction.Axis.Y;
    }

    private static boolean line(World w, BlockPos b, Direction.Axis a) {
        BlockState s = Span.state(w, b);
        return grip(s) && axisOf(s) == a && a != Direction.Axis.Y;
    }

    private static Vec3d unit(Direction.Axis a) {
        return a == Direction.Axis.X ? new Vec3d(1, 0, 0) : new Vec3d(0, 0, 1);
    }

    private static Vec3d perp(Direction.Axis a) {
        return a == Direction.Axis.X ? new Vec3d(0, 0, 1) : new Vec3d(1, 0, 0);
    }

    private static double coord(Vec3d v, Direction.Axis a) {
        return a == Direction.Axis.X ? v.x : v.z;
    }

    /** The top of a line (what a foot stands on). */
    static double top(World w, BlockPos b) {
        var shape = Span.state(w, b).getCollisionShape(w, b);
        return b.getY() + (shape.isEmpty() ? 0.6 : shape.getMax(Direction.Axis.Y));
    }

    /** Near something to hold (for the wall cling to leave it alone). */
    public static boolean near(PlayerEntity p) {
        World w = p.getWorld();
        BlockPos.Mutable m = new BlockPos.Mutable();
        for (int dx = -1; dx <= 1; dx++)
            for (int dz = -1; dz <= 1; dz++)
                for (int dy = 0; dy <= 2; dy++) {
                    m.set(p.getX() + dx * 0.6, p.getY() + dy, p.getZ() + dz * 0.6);
                    BlockState s = Span.state(w, m);
                    if (grip(s) && (!(s.getBlock() instanceof Upright) || wanted(p, w, m))) return true;
                }
        return false;
    }

    // ---- moving: in Minecraft's own movement step (true = this moved you) ----

    public static boolean travel(ClientPlayerEntity p) {
        MinecraftClient mc = MinecraftClient.getInstance();
        boolean jump = mc.options.jumpKey.isPressed() && mc.currentScreen == null;
        boolean sneak = mc.options.sneakKey.isPressed() && mc.currentScreen == null;
        boolean jumpEdge = jump && !lastJump, sneakEdge = sneak && !lastSneak;
        lastJump = jump;
        lastSneak = sneak;
        if (cooldown > 0) cooldown--;
        boolean free = p.getAbilities().flying || p.isSpectator() || p.hasVehicle() || p.isTouchingWater() || p.isFallFlying() || p.isDead()
            || Parkour.view(p).mode() == Parkour.Mode.RAGDOLL || Parkour.splatted() || Grip.involved()
            || (mode == Mode.NONE && !Parkour.leapingOut() && Parkour.view(p).mode() != Parkour.Mode.NONE && Parkour.view(p).mode() != Parkour.Mode.LAND) || Meditate.local;
        if (free) {
            if (mode != Mode.NONE) leave(p, Vec3d.ZERO);
            return false;
        }
        // Taken somewhere else (a teleport): not still holding what's back there.
        if (mode != Mode.NONE && heldAt != null && heldAt.squaredDistanceTo(p.getPos()) > 9) {
            if (mode == Mode.SWING) Swing.letGo(p, false);
            leave(p, Vec3d.ZERO);
            needChoice = false;
            lastLine = null;
            heldAt = null;
            return false;
        }
        boolean caughtNow = false;
        if (mode == Mode.NONE) {
            caughtNow = true;
            carry(p);
            // Let go of something: nothing takes you back on its own until you're down (or you choose to,
            // pressing jump at it in the air: a few ticks to reach it).
            if (p.isOnGround()) needChoice = false;
            if (needChoice && jumpEdge) choiceT = 8;
            // (The one you let go of is yours to take again once you're down, or asking for it.)
            if (p.isOnGround() || choiceT > 0) lastLine = null;
            if (choiceT > 0) choiceT--;
            // (One hanging free that you're flying at is taken without asking, unless you're crouched: only the one just let go of isn't.)
            onlyFree = needChoice && choiceT <= 0;
            if (cooldown == 0 && !(onlyFree && sneak)) catchOne(p, jumpEdge);
            if (mode == Mode.NONE) return false;
        }
        // The press that caught it (a jump at a chain from beside it) isn't also the jump off it.
        if (caughtNow) jumpEdge = false;
        ticks++;
        p.fallDistance = 0;
        boolean done = switch (mode) {
            case CLIMB -> climb(p, mc, jumpEdge, sneak);
            case HANG -> hang(p, mc, jumpEdge, sneakEdge);
            case ROPE -> rope(p, mc, jumpEdge, sneakEdge);
            case MOUNT -> mount(p);
            case OVER -> over(p);
            case SWING -> swing(p, jumpEdge, sneak);
            default -> false;
        };
        heldAt = mode == Mode.NONE ? null : p.getPos();
        sync();
        return done;
    }

    private static Vec3d heldAt;

    /** Jumping is ours while holding on. */
    public static boolean preJump(ClientPlayerEntity p) {
        return mode != Mode.NONE;
    }

    private static boolean onlyFree;

    /** Looking for something to catch: a line to land on below, a line to hang from above, a column. */
    private static void catchOne(ClientPlayerEntity p, boolean jumpEdge) {
        World w = p.getWorld();
        Vec3d pos = p.getPos(), v = p.getVelocity();
        boolean ground = p.isOnGround();
        double speed = v.horizontalLength();
        // Drawn further the faster you're going.
        double reach = 1.0 + Math.min(1.0, speed * 2.5) + (aimTicks > 0 ? 0.5 : 0);
        if (aimTicks > 0) aimTicks--;
        BlockPos best = null;
        Mode bestMode = Mode.NONE;
        double bestD = 99;
        BlockPos.Mutable m = new BlockPos.Mutable();
        int r = (int) Math.ceil(reach) + 1;
        for (int dx = -r; dx <= r; dx++)
            for (int dz = -r; dz <= r; dz++)
                for (int dy = -2; dy <= 3; dy++) {
                    m.set(MathHelper.floor(pos.x) + dx, MathHelper.floor(pos.y) + dy, MathHelper.floor(pos.z) + dz);
                    BlockState s = Span.state(w, m);
                    if (!grip(s)) continue;
                    Direction.Axis a = axisOf(s);
                    double cx = cx(w, m), cz = cz(w, m);
                    if (onlyFree && (a != Direction.Axis.Y || speed < 0.12 || (cx - pos.x) * v.x + (cz - pos.z) * v.z <= 0 || Swing.at(w, m.toImmutable()) == null)) continue;
                    if (a == Direction.Axis.Y) {
                        if (s.getBlock() instanceof Upright && !wanted(p, w, m)) continue;
                        // A column: within arm's reach of your chest (or a jump at it from the ground).
                        double hy = m.getY() + 0.5 - pos.y;
                        double d = Math.hypot(cx - pos.x, cz - pos.z);
                        // (One that hangs free comes to the hand from further out, the faster you're going at it.)
                        double free = !ground && hy > 0.6 && hy < 2.3 && d < 2.4 && Swing.at(w, m.toImmutable()) != null ? Math.min(1.2, 0.25 + speed) : 0;
                        boolean airCatch = !ground && hy > 0.6 && hy < 2.3 && d < (v.y < 0 ? 1.0 : 0.85) + free;
                        boolean groundCatch = ground && jumpEdge && hy > 1.0 && hy < 2.2 && d < 0.85 && facing(p, cx, cz);
                        if ((airCatch || groundCatch) && d < bestD && (lastLine == null || lastAxis != Direction.Axis.Y ? !m.equals(lastLine) : m.getX() != lastLine.getX() || m.getZ() != lastLine.getZ())) {
                            bestD = d;
                            best = m.toImmutable();
                            bestMode = Mode.CLIMB;
                        }
                        continue;
                    }
                    if (ground) {
                        // Walking (or running) out onto it: straight onto the rope, the pace kept.
                        double offG = Math.abs(coord(pos, a == Direction.Axis.X ? Direction.Axis.Z : Direction.Axis.X) - (a == Direction.Axis.X ? cz : cx));
                        double aboveG = pos.y - top(w, m);
                        if (Math.abs(coord(pos, a) - (a == Direction.Axis.X ? cx : cz)) <= 0.65 && aboveG > -0.1 && aboveG < 0.12 && offG < 0.35 && offG < bestD) {
                            bestD = offG;
                            best = m.toImmutable();
                            bestMode = Mode.ROPE;
                        }
                        continue;
                    }
                    double off = Math.abs(coord(pos, a == Direction.Axis.X ? Direction.Axis.Z : Direction.Axis.X) - (a == Direction.Axis.X ? cz : cx));
                    // Along it: only the piece you're actually by (not one further down the line).
                    if (Math.abs(coord(pos, a) - (a == Direction.Axis.X ? cx : cz)) > 0.65) continue;
                    // Underfoot, coming down onto it: the rope.
                    double above = pos.y - top(w, m);
                    if (aimTicks == 0 && v.y < 0.05 && above > -0.15 && above < 1.8 && off < reach) {
                        if (off < bestD) {
                            bestD = off;
                            best = m.toImmutable();
                            bestMode = Mode.ROPE;
                        }
                        continue;
                    }
                    // Overhead, at the hands: the bar.
                    double hands = pos.y + HANG_R - (m.getY() + 0.5);
                    // (A chain that gives comes down to the hands that take it: from a block under it, or flying at it.)
                    boolean gives = (hands <= -0.7 || off >= 1.3) && Span.at(w, m.toImmutable()) != null;
                    if (hands > (gives ? -1.25 : -0.7) && hands < 0.6 && off < Math.min(gives ? 1.7 : 1.3, reach) && off + 0.3 < bestD && !same(w, m, a)) {
                        bestD = off + 0.3;
                        best = m.toImmutable();
                        bestMode = Mode.HANG;
                    }
                }
        if (best == null) return;
        if (bestMode == Mode.ROPE) {
            // Drawn in: the fall bends towards it, and you land on it once it's under your feet.
            Direction.Axis a = axisOf(Span.state(w, best));
            Vec3d n = perp(a);
            double off = coord(pos, a == Direction.Axis.X ? Direction.Axis.Z : Direction.Axis.X) - coord(Vec3d.ofCenter(best), a == Direction.Axis.X ? Direction.Axis.Z : Direction.Axis.X);
            double above = pos.y - top(w, best);
            if (above < 0.25 + Math.max(0, -v.y) && Math.abs(off) < 0.45) {
                Vec3d onTop = new Vec3d(pos.x, top(w, best), pos.z);
                if (!clear(w, p, onTop)) {
                    cooldown = 4;
                    return;
                }
                start(p, Mode.ROPE, best, a);
                lineY = top(w, best);
                tread = 0;
                treadV = MathHelper.clamp(-v.y * 0.3, 0, 0.16); // (come down onto it: it takes the landing)
                along = coord(pos, a);
                alongV = MathHelper.clamp(v.dotProduct(unit(a)), -0.3, 0.3);
                // Eased onto the middle of it over the next few steps rather than put there.
                ropeLat = off;
                ropeWalk = 0;
                p.setVelocity(Vec3d.ZERO);
                return;
            }
            Vec3d pull = n.multiply(-off * 0.28);
            p.setVelocity(v.add(pull.x, 0, pull.z));
            return;
        }
        if (bestMode == Mode.HANG) {
            Direction.Axis a = axisOf(Span.state(w, best));
            double ly0 = best.getY() + 0.5;
            Vec3d piv0 = new Vec3d(cx(w, best), ly0, cz(w, best));
            piv0 = piv0.add(unit(a).multiply(coord(pos, a) - coord(piv0, a)));
            Vec3d d0 = pos.subtract(piv0), n0 = perp(a);
            double th0 = MathHelper.clamp(Math.atan2(d0.dotProduct(n0), Math.max(0.3, -d0.y)), -0.45, 0.45), far0 = HANG_R;
            if (Span.at(w, best) != null) {
                th0 = MathHelper.clamp(Math.atan2(d0.dotProduct(n0), Math.max(0.3, -d0.y)), -0.95, 0.95);
                far0 = MathHelper.clamp(Math.hypot(d0.dotProduct(n0), d0.y), HANG_R, HANG_R + 1.2);
            }
            // Only if there's room to hang there (a post under the end of it, a wall beside it: no catch,
            // never shoved into it).
            Vec3d hangFeet = piv0.add(n0.multiply(Math.sin(th0) * far0)).add(0, -Math.cos(th0) * far0, 0);
            if (!clear(w, p, hangFeet) || !clear(w, p, piv0.add(0, -HANG_R, 0))) {
                cooldown = 4;
                return;
            }
            start(p, Mode.HANG, best, a);
            lineY = ly0;
            Vec3d piv = new Vec3d(cx(w, best), lineY, cz(w, best));
            Vec3d d = pos.subtract(piv), n = perp(a);
            // Caught: drawn in under it (however far out the hands found it), the speed going into a swing
            // that's lively but not wild.
            theta = MathHelper.clamp(Math.atan2(d.dotProduct(n), Math.max(0.3, -d.y)), -0.45, 0.45);
            omega = MathHelper.clamp((v.dotProduct(n) * Math.cos(theta) + v.y * Math.sin(theta)) / COM_R, -0.16, 0.16);
            span = Span.at(w, best);
            sag = sagV = 0;
            if (span != null) {
                // Right where the hands took it, the chain brought down to them (never the body jumped up to it).
                theta = th0;
                sag = far0 - HANG_R;
                // A chain gives: all the speed there was goes on into it (a fall as well, down and through).
                // (Come at it as fast as you like, what's left is a swing you'd keep hold of.)
                double across = v.dotProduct(n), sp = Math.abs(across) * 0.8 + Math.max(0, -v.y) * 0.2;
                omega = Math.abs(across) < 0.05 ? across / COM_R : MathHelper.clamp(Math.signum(across) * sp / (HANG_R + sag), -0.2, 0.2);
                sagV = MathHelper.clamp(-v.y * 0.35, -0.12, 0.3);
            }
            goodTheta = 0;
            along = coord(pos, a);
            alongV = v.dotProduct(unit(a)) * 0.6;
            quick = span == null && MinecraftClient.getInstance().player.isSprinting() && Math.abs(omega) > 0.08;
            p.setVelocity(Vec3d.ZERO);
            return;
        }
        // A chain hanging free: swung on with all the speed there is.
        Swing.Chain hung = Swing.at(w, best);
        if (hung != null && Swing.take(p, hung, ground ? Vec3d.fromPolar(0, p.getYaw()).multiply(Math.max(0.3, speed)) : v)) {
            start(p, Mode.SWING, best, Direction.Axis.Y);
            p.getWorld().playSound(p.getX(), p.getY() + 1.8, p.getZ(), net.minecraft.sound.SoundEvents.BLOCK_CHAIN_HIT, net.minecraft.sound.SoundCategory.PLAYERS, 0.7f, 0.9f, false);
            p.setVelocity(Vec3d.ZERO);
            return;
        }
        // A column.
        start(p, Mode.CLIMB, best, Direction.Axis.Y);
        BlockState s = Span.state(w, best);
        lattice = !single(s);
        Vec3d out = new Vec3d(pos.x - (cx(w, best)), 0, pos.z - (cz(w, best)));
        if (out.lengthSquared() < 1e-4) out = Vec3d.fromPolar(0, p.getYaw()).multiply(-1);
        out = out.normalize();
        if (lattice) {
            // Bars and fences: flat on to the face of the wall they make, whichever way you came at it
            // (the way it runs is told by its neighbours: along it is side to side).
            boolean runX = false, runZ = false;
            for (int dy = -1; dy <= 1; dy++) {
                BlockPos b = best.up(dy);
                runX |= grip(Span.state(w, b.east())) || grip(Span.state(w, b.west()));
                runZ |= grip(Span.state(w, b.north())) || grip(Span.state(w, b.south()));
            }
            Direction d;
            if (runX && !runZ) d = out.z >= 0 ? Direction.SOUTH : Direction.NORTH;
            else if (runZ && !runX) d = out.x >= 0 ? Direction.EAST : Direction.WEST;
            else d = Direction.getFacing(out.x, 0, out.z);
            out = new Vec3d(d.getOffsetX(), 0, d.getOffsetZ());
        }
        // A pipe against a wall, come at from along the wall: there's room for the body only out in front of it.
        if (s.getBlock() instanceof Upright && s.contains(Properties.HORIZONTAL_FACING) && !clear(w, p, new Vec3d(cx(w, best), pos.y, cz(w, best)).add(out.multiply(off(w, best)))))
            out = Vec3d.of(s.get(Properties.HORIZONTAL_FACING).getVector());
        side = out;
        prevSide = out;
        // Caught at speed (a chain, not a wall of bars): one hand takes it and the body swings on round it
        // with the speed it came in with (to let go at the far side of the swing, on to the next).
        double hs0 = Math.hypot(v.x, v.z);
        orbitW = 0;
        if (!lattice && hs0 > 0.22) {
            double turnSign = Math.signum(out.x * v.z - out.z * v.x);
            if (turnSign == 0) turnSign = 1;
            orbitW = turnSign * Math.min(0.42, hs0 / 0.36);
            orbitSpeed = Math.min(0.9, hs0);
            p.getWorld().playSound(p.getX(), p.getY() + 1.6, p.getZ(), net.minecraft.sound.SoundEvents.BLOCK_CHAIN_HIT, net.minecraft.sound.SoundCategory.PLAYERS, 0.6f, 1.1f, false);
        }
        p.setVelocity(Vec3d.ZERO);
        hopT = -1;
        gripR = pos.y + 1.95;
        gripL = pos.y + 1.5;
    }

    private static boolean facing(PlayerEntity p, double x, double z) {
        Vec3d to = new Vec3d(x - p.getX(), 0, z - p.getZ());
        return to.lengthSquared() < 1e-4 || to.normalize().dotProduct(Vec3d.fromPolar(0, p.getYaw())) > 0.3;
    }

    private static Vec3d snap(Vec3d pos, BlockPos b, Direction.Axis a) {
        return a == Direction.Axis.X ? new Vec3d(pos.x, pos.y, b.getZ() + 0.5) : new Vec3d(b.getX() + 0.5, pos.y, pos.z);
    }

    /** Forward let go of since catching on (held on from running in, it isn't "go up"). */
    private static boolean wFresh;

    private static void start(ClientPlayerEntity p, Mode m, BlockPos b, Direction.Axis a) {
        wFresh = false;
        mode = m;
        at = b;
        axis = a;
        ticks = 0;
        quick = false;
        aimTicks = 0;
        lungeT = 0;
        Fight.letGo(); // off any wall run, cling or dash
        p.setSprinting(m == Mode.ROPE && p.isSprinting());
        p.fallDistance = 0;
        p.getWorld().playSound(p.getX(), p.getY() + 1.6, p.getZ(), net.minecraft.sound.SoundEvents.BLOCK_CHAIN_STEP, net.minecraft.sound.SoundCategory.PLAYERS, 0.7f, 0.9f, false);
    }

    /** Let go of something, not yet back on the ground: catching again only when chosen (jump). */
    private static boolean needChoice;
    private static int choiceT;

    /**
     * The chain walked on is down under the feet; the thing itself (all the server knows of it) isn't. Coming off
     * it, it springs back and takes you up with it: never left standing in it, to be held there or fall through.
     */
    private static void sprung(ClientPlayerEntity p) {
        if (mode != Mode.ROPE || tread <= 0) return;
        tread = treadV = 0;
        double down = lineY - p.getY();
        if (down > 0 && down < 0.75 && Vec3d.ofCenter(at).squaredDistanceTo(p.getPos()) < 4) p.setPosition(p.getX(), lineY, p.getZ());
    }

    private static void leave(ClientPlayerEntity p, Vec3d v) {
        sprung(p);
        lastLine = mode == Mode.HANG || mode == Mode.CLIMB ? at : null;
        lastAxis = axis;
        mode = Mode.NONE;
        needChoice = !p.isOnGround();
        choiceT = 0;
        cooldown = 8;
        // Let go of with the feet a little into something: put on top of it, not dropped through it.
        for (double up = 0; up <= 0.6; up += 0.05) {
            if (!clear(p.getWorld(), p, p.getPos().add(0, up, 0))) continue;
            if (up > 0) p.setPosition(p.getX(), p.getY() + up, p.getZ());
            break;
        }
        p.setVelocity(v);
        double hs = Math.hypot(v.x, v.z);
        if (hs > 0.2) {
            // Let go with speed: it's yours (no tumble for it), through the air and on into the run.
            Fight.launched(2.5f);
            carryDir = new Vec3d(v.x / hs, 0, v.z / hs);
            carrySpeed = hs;
            carryT = 80;
        }
        sync();
    }

    // ---- the speed you let go with, carried on ----

    private static Vec3d carryDir = Vec3d.ZERO;
    private static double carrySpeed;
    private static int carryT;

    /**
     * Off a swing (or a hop off the rope) fast: the speed carries through the air as it is, and on landing
     * it carries on into the run for as long as you keep running the way you were going, bleeding off
     * to an ordinary sprint (let go of forward, or turn away, and it's gone).
     */
    static boolean carrying() {
        return carryT > 0;
    }

    private static void carry(ClientPlayerEntity p) {
        if (carryT <= 0) return;
        carryT--;
        Vec3d v = p.getVelocity();
        double hs = Math.hypot(v.x, v.z);
        if (!p.isOnGround()) {
            // In the air: whatever's left of it is what lands.
            if (hs > 0.05) {
                carryDir = new Vec3d(v.x / hs, 0, v.z / hs);
                carrySpeed = hs;
            }
            return;
        }
        Vec3d look = Vec3d.fromPolar(0, p.getYaw());
        if (p.input.movementForward < 0.1f || look.dotProduct(carryDir) < 0.3 || p.horizontalCollision) {
            carryT = 0;
            return;
        }
        // Steered by where you look, a little at a time; it bleeds off running.
        carryDir = carryDir.lerp(look, 0.12).normalize();
        carrySpeed *= 0.975;
        if (carrySpeed < 0.3) {
            carryT = 0;
            return;
        }
        double sp = Math.max(hs, carrySpeed);
        p.setVelocity(carryDir.x * sp, v.y, carryDir.z * sp);
        p.setSprinting(true);
    }

    // ---- leaping to the next one ----

    private static int aimTicks;

    private static boolean keyed(ClientPlayerEntity p) {
        return Math.abs(p.input.movementForward) + Math.abs(p.input.movementSideways) > 0.1f;
    }

    /** Thrown off what you hold, the way dir goes. From under a line: out from beneath it first (straight up, the head only meets it). */
    private static void spring(ClientPlayerEntity p, Vec3d dir, double across, double up) {
        if (mode == Mode.HANG) {
            Vec3d n = perp(axis);
            double s = dir.dotProduct(n);
            Vec3d out = p.getPos().add(n.multiply(Math.signum(s == 0 ? 1 : s) * 0.42));
            if (clear(p.getWorld(), p, out)) p.setPosition(out);
        }
        p.getWorld().playSound(p.getX(), p.getY(), p.getZ(), net.minecraft.sound.SoundEvents.ENTITY_PLAYER_ATTACK_SWEEP, net.minecraft.sound.SoundCategory.PLAYERS, 0.25f, 1.5f, false);
        leave(p, dir.multiply(across).add(0, up, 0));
    }

    /** A throw of the body along the line from under it, hand to a far hold: ticks left of it, which way. */
    private static int lungeT;
    private static double lungeDir;
    private static final int LUNGE = 8;

    /** Where you mean to go: the way you look, turned by the keys you hold (left, right, back). */
    private static Vec3d wantDir(ClientPlayerEntity p) {
        Vec3d f = Vec3d.fromPolar(0, p.getYaw()), left = new Vec3d(f.z, 0, -f.x);
        float fw = p.input.movementForward, sw = p.input.movementSideways;
        if (Math.abs(fw) + Math.abs(sw) < 0.1f) return f;
        Vec3d d = f.multiply(fw).add(left.multiply(sw));
        return d.lengthSquared() < 1e-4 ? f : d.normalize();
    }

    /** Something to hold within a few blocks (for the air not to throw you down before you reach it). */
    static boolean reachable(PlayerEntity p) {
        World w = p.getWorld();
        BlockPos.Mutable m = new BlockPos.Mutable();
        for (int dx = -3; dx <= 3; dx++)
            for (int dz = -3; dz <= 3; dz++)
                for (int dy = -2; dy <= 3; dy++) {
                    m.set(MathHelper.floor(p.getX()) + dx, MathHelper.floor(p.getY()) + dy, MathHelper.floor(p.getZ()) + dz);
                    BlockState s = Span.state(w, m);
                    if (grip(s) && (!(s.getBlock() instanceof Upright) || wanted(p, w, m))) return true;
                }
        return false;
    }

    /**
     * A leap at the next thing to hold the way you mean to go (higher up, round the side, across a gap): if
     * there is one in reach, an arc that brings your hands to it, and you catch it when you get there.
     * From climbing, hanging, a rope or a wall. True if leapt.
     */
    public static boolean leap(ClientPlayerEntity p) {
        return leap(p, null, 0);
    }

    /** A leap the way of 'want' (null: where you mean to go) keeping at least about minAcross of speed. */
    static boolean leap(ClientPlayerEntity p, Vec3d want, double minAcross) {
        World w = p.getWorld();
        Vec3d dir = want != null ? want : wantDir(p), hands = p.getPos().add(0, HANG_R, 0);
        BlockPos.Mutable m = new BlockPos.Mutable();
        Vec3d best = null;
        double bestScore = 99, bestFeet = 0;
        Vec3d mine = mode == Mode.NONE || at == null ? null : Vec3d.ofCenter(at);
        for (int dx = -5; dx <= 5; dx++)
            for (int dz = -5; dz <= 5; dz++)
                for (int dy = -3; dy <= 5; dy++) {
                    m.set(MathHelper.floor(p.getX()) + dx, MathHelper.floor(p.getY()) + dy, MathHelper.floor(p.getZ()) + dz);
                    BlockState s = Span.state(w, m);
                    if (!grip(s)) continue;
                    Direction.Axis a = axisOf(s);
                    Vec3d c = Vec3d.ofCenter(m);
                    Vec3d h;
                    double feet;
                    if (a == Direction.Axis.Y) {
                        h = c;
                        feet = c.y - 1.5;
                    } else {
                        // The nearest point of this piece of line.
                        Vec3d u = unit(a);
                        h = c.add(u.multiply(MathHelper.clamp(coord(hands, a) - coord(c, a), -0.5, 0.5)));
                        feet = h.y - HANG_R + 0.1;
                    }
                    // Not the thing you're on (or the rest of it right by you).
                    if (mine != null && (h.squaredDistanceTo(mine) < 2.3 * 2.3 && (a == axis || mode == Mode.CLIMB))) continue;
                    // (Nor any of the chain you're walking: a jump along it is a bound, not a dive under it.)
                    if (mode == Mode.ROPE && a == axis && m.getY() == at.getY() && (a == Direction.Axis.X ? m.getZ() == at.getZ() : m.getX() == at.getX())) continue;
                    Vec3d to = h.subtract(hands);
                    double horiz = Math.hypot(to.x, to.z);
                    if (horiz < 0.7 || horiz > 5) continue;
                    double ang = Math.acos(MathHelper.clamp(new Vec3d(to.x, 0, to.z).normalize().dotProduct(dir), -1, 1));
                    double dy2 = feet - p.getY();
                    if (ang > Math.toRadians(60) || dy2 > 2.8 || dy2 < -4.5) continue;
                    double score = ang * 2 + horiz * 0.25 + Math.abs(dy2) * 0.1;
                    if (score < bestScore) {
                        bestScore = score;
                        best = h;
                        bestFeet = feet;
                    }
                }
        if (best == null) return false;
        Vec3d to = best.subtract(hands);
        double horiz = Math.hypot(to.x, to.z), dy = bestFeet - p.getY();
        for (int T = 6; T <= 18; T++) {
            // Air drag (0.91 a tick across, 0.98 down) over T ticks, then gravity (0.08 a tick).
            double across = horiz * 0.09 / (1 - Math.pow(0.91, T));
            double vy = (dy + 0.04 * T * T) / T * 1.05;
            if (vy > 0.8 || across > (minAcross > 0 ? 0.95 : 0.7)) continue;
            if (across < minAcross * 0.8 && T > 6) continue; // carrying the swing's speed: the flatter, faster arc
            Vec3d flat = new Vec3d(to.x, 0, to.z).normalize().multiply(across);
            if (mode != Mode.NONE) leave(p, Vec3d.ZERO);
            p.setVelocity(flat.x, vy, flat.z);
            p.setSprinting(true);
            // Meant: a flight with its speed, no tumble for it, and the speed carried on into a catch or a run.
            Fight.launched(2.0f);
            if (across > 0.2) {
                carryDir = new Vec3d(flat.x, 0, flat.z).normalize();
                carrySpeed = across;
                carryT = 60;
            }
            cooldown = 3;
            lastLine = null;
            aimTicks = T + 8;
            p.getWorld().playSound(p.getX(), p.getY(), p.getZ(), net.minecraft.sound.SoundEvents.ENTITY_PLAYER_ATTACK_SWEEP, net.minecraft.sound.SoundCategory.PLAYERS, 0.25f, 1.6f, false);
            return true;
        }
        return false;
    }

    // ---- swinging on a chain that hangs free (see Swing) ----

    private static boolean swing(ClientPlayerEntity p, boolean jumpEdge, boolean sneak) {
        World w = p.getWorld();
        if (Swing.on == null) {
            leave(p, Vec3d.ZERO);
            return false;
        }
        boolean keys = keyed(p);
        Vec3d wish = keys ? wantDir(p) : Vec3d.ZERO, going = Swing.velocity();
        double hs = Math.hypot(going.x, going.z);
        if (jumpEdge) {
            // Let go: on to the next one ahead if this swing will carry you there, else thrown the way it's going.
            Vec3d dir = hs > 0.12 ? new Vec3d(going.x / hs, 0, going.z / hs) : wantDir(p);
            Vec3d aim = keys && dir.dotProduct(wish) > 0 ? dir.add(wish).normalize() : dir;
            Vec3d next = Swing.next(p, aim, hs, at), off = next != null ? next : hs > 0.12 ? Swing.thrown() : dir.multiply(0.42).add(0, 0.42, 0);
            Swing.letGo(p, false);
            leave(p, off);
            needChoice = false; // (the next one's yours the moment it's in reach)
            cooldown = 3;
            aimTicks = next != null ? 30 : 0;
            w.playSound(p.getX(), p.getY(), p.getZ(), net.minecraft.sound.SoundEvents.ENTITY_PLAYER_ATTACK_SWEEP, net.minecraft.sound.SoundCategory.PLAYERS, 0.3f, 1.3f, false);
            return true;
        }
        boolean up = p.getPitch() < -20 && p.input.movementForward > 0.1f;
        switch (Swing.step(p, wish, up, sneak, f -> clear(w, p, f))) {
            case CLIMB -> {
                Swing.letGo(p, true);
                mode = Mode.NONE;
                BlockPos b = BlockPos.ofFloored(cx(w, at), p.getY() + 1.5, cz(w, at));
                if (!column(w, b)) {
                    leave(p, Vec3d.ZERO);
                    return true;
                }
                start(p, Mode.CLIMB, b, Direction.Axis.Y);
                lattice = false;
                orbitW = 0;
                cornerTo = null;
                hopT = -1;
                side = prevSide = Vec3d.fromPolar(0, p.getYaw()).multiply(-1);
                gripR = p.getY() + 1.95;
                gripL = p.getY() + 1.5;
            }
            case LET_GO -> {
                Vec3d v = Swing.letGo(p, false);
                leave(p, v);
                return true;
            }
            case DOWN -> {
                Vec3d v = Swing.letGo(p, false);
                leave(p, new Vec3d(v.x, 0.12, v.z));
                return true;
            }
            default -> {
                if (hs > 0.2) p.setBodyYaw(MathHelper.lerpAngleDegrees(0.25f, p.bodyYaw, p.getYaw()));
            }
        }
        p.setVelocity(Vec3d.ZERO);
        return true;
    }

    /** The body on it: hung along the chain from both hands, the legs thrown on ahead as it goes through and tucked under as it comes back. */
    private static void swingPose(PlayerEntity p, float td, Pose out, Vec3d pos, float bodyYaw) {
        Vec3d top = Swing.pivotOf(p);
        if (top == null) return;
        int id = p.getId();
        long now = Clock.now();
        Long last = LAST_N.put(id, now);
        float dt = last == null ? 0 : MathHelper.clamp((now - last) / 1e9f, 0, 0.1f);
        float look = MathHelper.lerpAngleDegrees(td, p.prevHeadYaw, p.headYaw), face = FACE_YAW.getOrDefault(id, bodyYaw);
        face += MathHelper.wrapDegrees(look - face) * Math.min(1, dt * 7);
        FACE_YAW.put(id, face);
        FACE.put(id, 1.0);
        Vec3d facing = Vec3d.fromPolar(0, face), rope = top.subtract(pos).normalize(), d = pos.subtract(top);
        double thNow = Math.atan2(d.dotProduct(facing), Math.max(0.2, -d.y)), th = TH.getOrDefault(id, thNow), was = th;
        th += (thNow - th) * Math.min(1, dt * 16);
        TH.put(id, th);
        double sw = SWV.getOrDefault(id, 0.0);
        sw += ((dt > 0 ? (th - was) / dt : 0) - sw) * Math.min(1, dt * 7);
        SWV.put(id, sw);
        float k = (float) MathHelper.clamp(sw * 0.85, -1, 1), fwd = Math.max(0, k), back = Math.max(0, -k), still = 1 - Math.abs(k);
        Vector3f upM = Animator.toModel(pos.add(rope), pos, bodyYaw).sub(Animator.toModel(pos, pos, bodyYaw)).normalize();
        float turn = MathHelper.wrapDegrees(face - bodyYaw);
        org.joml.Quaternionf q = new org.joml.Quaternionf().rotationTo(new Vector3f(0, -1, 0), upM).mul(new org.joml.Quaternionf().rotationY((float) Math.toRadians(turn)));
        float lean = -(float) Math.toDegrees(th);
        out.set(Bone.ROOT, lean, turn, 0);
        Fluid.write(out, Bone.ROOT, q, lean, turn, 0);
        // Through the bottom: the chest back, the legs driven on out ahead, one a little higher. Coming back: folded, the heels behind.
        out.set(Bone.CHEST, -12 * fwd + 14 * back, 0, 0);
        out.set(Bone.RIGHT_LEG, -68 * fwd + 24 * back - 6 * still, 0, 3).set(Bone.RIGHT_SHIN, 10 * fwd + 62 * back + 14 * still, 0, 0);
        out.set(Bone.LEFT_LEG, -46 * fwd + 10 * back - 14 * still, 0, -3).set(Bone.LEFT_SHIN, 24 * fwd + 44 * back + 26 * still, 0, 0);
        out.set(Bone.RIGHT_ARM, -172, 0, 6).set(Bone.LEFT_ARM, -172, 0, -6);
        Vec3d hold = pos.add(rope.multiply(Swing.REACH)), right = new Vec3d(-facing.z, 0, facing.x);
        Vec3d rh = hold.add(rope.multiply(0.1)).add(right.multiply(0.05)), lh = hold.subtract(rope.multiply(0.14)).subtract(right.multiply(0.05));
        handTo(out, true, Animator.toModel(rh, pos, bodyYaw), new Vector3f(-1, 0, 0.3f));
        handTo(out, false, Animator.toModel(lh, pos, bodyYaw), new Vector3f(1, 0, 0.3f));
        PINS.put(id, new Vec3d[] {rh, lh});
        out.gait = false;
    }

    // ---- climbing ----

    private static boolean climb(ClientPlayerEntity p, MinecraftClient mc, boolean jumpEdge, boolean sneak) {
        World w = p.getWorld();
        float fwd = p.input.movementForward, sw = p.input.movementSideways;
        if (orbitW != 0) {
            // Swinging round it on one hand: jump lets go along the swing with its speed (for the next chain
            // ahead if there is one, Tarzan-like); otherwise the swing dies and the other hand comes on.
            Vec3d tangent = new Vec3d(-side.z, 0, side.x).multiply(Math.signum(orbitW));
            if (jumpEdge) {
                double sp = Math.max(orbitSpeed, Math.abs(orbitW) * 0.36 * 2.2);
                orbitW = 0;
                if (leap(p, tangent, sp)) return true;
                leave(p, tangent.multiply(Math.max(0.42, sp)).add(0, 0.42, 0));
                return true;
            }
            double turn = orbitW;
            Vec3d next = new Vec3d(side.x * Math.cos(turn) - side.z * Math.sin(turn), 0, side.x * Math.sin(turn) + side.z * Math.cos(turn)).normalize();
            Vec3d spot = new Vec3d(cx(w, at), p.getY(), cz(w, at)).add(next.multiply(off(w, at)));
            if (clear(w, p, spot)) {
                prevSide = side;
                side = next;
                p.setPosition(spot);
            } else orbitW = 0;
            orbitW *= 0.9;
            orbitSpeed *= 0.94;
            if (Math.abs(orbitW) < 0.06) orbitW = 0;
            p.setVelocity(Vec3d.ZERO);
            p.fallDistance = 0;
            p.setBodyYaw((float) Math.toDegrees(Math.atan2(side.x, -side.z)));
            return true;
        }
        // On one that hangs free: up it looking up; looking ahead, the keys swing it.
        if (!lattice && hopT < 0 && !jumpEdge && !sneak && keyed(p) && p.getPitch() > -20 && Fight.strikeOf(p) == null) {
            Swing.Chain hung = Swing.at(w, at);
            if (hung != null && Swing.take(p, hung, wantDir(p).multiply(0.14))) {
                start(p, Mode.SWING, at, Direction.Axis.Y);
                p.setVelocity(Vec3d.ZERO);
                return true;
            }
        }
        if (jumpEdge && leap(p)) return true;
        if (jumpEdge && ledgeJump(p)) return true; // a ledge in a jump of it (above, behind, across): for it
        if (jumpEdge) {
            // Up it (forward held, facing it): a spring up the chain to a far hold. Any other way: off it, the way
            // you press (a little out from it as well, clear of it); no key, straight back off it.
            Vec3d dir = wantDir(p);
            boolean into = dir.dotProduct(side) < -0.5;
            if (into && fwd > 0.1 && column(w, BlockPos.ofFloored(cx(w, at), p.getY() + 2.0 + LEAP_UP, cz(w, at)))) {
                startHop(p, 1, true);
                hopDist = LEAP_UP;
                reachTo = Math.max(gripR, gripL) + LEAP_UP;
                hopTime = 0.36f;
                if (!p.isCreative()) Move.spend(0.04f);
                w.playSound(p.getX(), p.getY(), p.getZ(), net.minecraft.sound.SoundEvents.ENTITY_PLAYER_ATTACK_SWEEP, net.minecraft.sound.SoundCategory.PLAYERS, 0.2f, 1.7f, false);
                return true;
            }
            if (into) dir = side;
            else dir = dir.add(side.multiply(0.35)).normalize();
            spring(p, dir, 0.46, 0.5);
            return true;
        }
        // Hand over hand, in hops: up, a hand reaches for the next hold with the body still, then the
        // arms pull and the feet push and the body surges up to it; down, the body lets itself drop a
        // hold and the hands follow. Crouch slides.
        double feet = p.getY();
        boolean quickHop = Move.sprintHeld(mc) && !Move.winded();
        boolean above = column(w, BlockPos.ofFloored(cx(w, at), feet + 2.0 + HOP, cz(w, at)));
        boolean held = column(w, BlockPos.ofFloored(cx(w, at), feet + 1.4, cz(w, at))) || column(w, BlockPos.ofFloored(cx(w, at), feet + 0.6, cz(w, at)));
        double dy = 0;
        if (hopT < 0) {
            if (sneak) {
                dy = -0.32;
                gripR = feet + dy + 1.9;
                gripL = feet + dy + 1.5;
            } else if (fwd > 0.1) {
                // At the top with the next balcony's bars above: on up for them (looking down at this
                // one's floor: over the rail onto it instead).
                Double next = above ? null : barsAbove(w, feet);
                boolean intoIt = p.getPitch() > 25;
                if (above) startHop(p, 1, quickHop);
                else if ((next != null && !intoIt) || !topOut(p, w, feet)) {
                    // Bars further up past a gap (the next balcony): a spring up for them, hands just
                    // catching the next.
                    if (next != null) {
                        startHop(p, 1, true);
                        hopDist = next + 0.4 - Math.max(gripR, gripL);
                        reachTo = Math.max(gripR, gripL) + hopDist;
                        hopTime = 0.34f + (float) hopDist * 0.1f;
                    } else if (ledgeJump(p)) return true; // the top of it: on up to the ledge above (a trapdoor, a roof)
                }
                if (mode == Mode.OVER) return true;
            } else if (fwd < -0.1) startHop(p, -1, quickHop);
        }
        prevSide = side;
        if (hopT < 0) {
            gripR = MathHelper.clamp(gripR, feet + 1.2, feet + 2.05);
            gripL = MathHelper.clamp(gripL, feet + 1.2, feet + 2.05);
        }
        if (hopT >= 0) {
            float was = hopT;
            hopT += 1f / (hopTime * 20);
            float u = Math.min(1, hopT);
            double target = hopY0 + hopDist * hopDir * surge(u, hopDir);
            dy = target - feet;
            BlockState gs = Span.state(w, at);
            var sg = gs.getSoundGroup();
            // The hand closing on the next hold, the feet driving off.
            float grabAt = hopDir > 0 ? REACH : 1.0f, pushAt = hopDir > 0 ? REACH + 0.02f : 0.05f;
            if (was < grabAt && u >= grabAt) w.playSound(p.getX(), Math.max(gripR, gripL) + (hopDir > 0 ? HOP : 0), p.getZ(), sg.getHitSound(), net.minecraft.sound.SoundCategory.PLAYERS, 0.45f, sg.getPitch() * 1.15f, false);
            if (was < pushAt && u >= pushAt) w.playSound(p.getX(), feet + 0.3, p.getZ(), sg.getStepSound(), net.minecraft.sound.SoundCategory.PLAYERS, 0.35f, sg.getPitch() * 0.9f, false);
            if (hopT >= 1) {
                // The moving hand has its new hold.
                if (hopRight) gripR = reachTo;
                else gripL = reachTo;
                hops++;
                hopT = -1;
                hopDist = HOP;
                if (quickHop && hopDir > 0 && !p.isCreative()) Move.spend(0.015f);
            }
        }
        if (!held && dy <= 0 && hopT < 0) {
            leave(p, new Vec3d(0, -0.1, 0));
            return true;
        }
        // Round the corner of a wall of bars (a balcony's): the body goes round the corner post on its
        // hands, the view with it, onto the next face.
        boolean turning = cornerTo != null;
        if (turning) {
            double ang = Math.atan2(side.x * cornerTo.z - side.z * cornerTo.x, side.dotProduct(cornerTo));
            double turn = MathHelper.clamp(ang, -0.2, 0.2);
            Vec3d next = Math.abs(ang) < 0.02 ? cornerTo : new Vec3d(side.x * Math.cos(turn) - side.z * Math.sin(turn), 0, side.x * Math.sin(turn) + side.z * Math.cos(turn)).normalize();
            float was = (float) Math.toDegrees(Math.atan2(side.x, -side.z));
            side = next;
            float now = (float) Math.toDegrees(Math.atan2(side.x, -side.z));
            Fight.guide(MathHelper.wrapDegrees(now - was));
            if (next == cornerTo) cornerTo = null;
        }
        // Striking off it: swung round beside it, on the hand that isn't striking, so that it's out of the way and the
        // blow has its whole reach (the view stays where it is).
        boolean striking = !lattice && !turning && Fight.strikeOf(p) != null;
        if (striking) {
            Vec3d look = Vec3d.fromPolar(0, p.getYaw()), rightV = new Vec3d(-look.z, 0, look.x);
            int hand = Fight.strikeHand(p);
            double sd = hand != 0 ? hand : side.dotProduct(rightV) >= 0 ? 1 : -1;
            Vec3d back = rightV.multiply(sd).add(look.multiply(0.35)).normalize();
            double ang = Math.atan2(side.x * back.z - side.z * back.x, side.dotProduct(back)), turn = MathHelper.clamp(ang, -0.6, 0.6);
            Vec3d next = new Vec3d(side.x * Math.cos(turn) - side.z * Math.sin(turn), 0, side.x * Math.sin(turn) + side.z * Math.cos(turn)).normalize();
            if (clear(w, p, new Vec3d(cx(w, at), feet, cz(w, at)).add(next.multiply(off(w, at))))) side = next;
        }
        // Up a pipe on a wall, the body's out in front of it: leaned right over to one side, a shoulder's in the brick and
        // every sill and band on the wall stops it. Going up or down brings it back round; only the keys hold it out there.
        Vec3d front = turning || lattice ? null : front(w);
        if (front != null && !striking) {
            double ang = Math.atan2(side.x * front.z - side.z * front.x, side.dotProduct(front)), most = Math.abs(sw) > 0.1f ? 0.95 : Math.abs(fwd) > 0.1f || hopT >= 0 ? 0.12 : 0.6;
            if (Math.abs(ang) > most) {
                double turn = Math.signum(ang) * Math.min(0.24, Math.abs(ang) - most);
                Vec3d next = new Vec3d(side.x * Math.cos(turn) - side.z * Math.sin(turn), 0, side.x * Math.sin(turn) + side.z * Math.cos(turn)).normalize();
                float was = (float) Math.toDegrees(Math.atan2(side.x, -side.z));
                side = next;
                Fight.guide(MathHelper.wrapDegrees((float) Math.toDegrees(Math.atan2(side.x, -side.z)) - was));
                if (Math.abs(ang) > 0.8) dy = Math.min(dy, 0); // (round first, then up: the hop waits for it)
            }
        }
        // Round a chain, along a lattice.
        int step = turning ? 0 : sw > 0.1f ? 1 : sw < -0.1f ? -1 : 0;
        if (step != 0) {
            Vec3d right = new Vec3d(side.z, 0, -side.x); // to your right, facing it
            if (lattice) {
                BlockPos next = at.offset(Direction.getFacing(-right.x * step, 0, -right.z * step));
                Vec3d mine = new Vec3d(p.getX() - (cx(w, at)), 0, p.getZ() - (cz(w, at)));
                double lateral = mine.dotProduct(right.multiply(-step));
                // Across the face: moving freely over it, on to the next post or bar as you pass it.
                boolean more = column(w, next.withY(MathHelper.floor(feet + 1.4))) || column(w, next.withY(MathHelper.floor(feet + 0.6)));
                if (lateral > 0.5 && more) at = next.withY(at.getY());
                if (lateral < 0.45 || more) p.move(MovementType.SELF, right.multiply(-step * (quickHop ? 0.16 : 0.11)));
                else {
                    // The end of this face: if the bars turn the corner away from you (round the outside of
                    // a balcony), round it.
                    Vec3d moveDir = right.multiply(-step);
                    BlockPos inward = at.offset(Direction.getFacing(-side.x, 0, -side.z));
                    boolean turns = column(w, inward.withY(MathHelper.floor(feet + 1.4))) || column(w, inward.withY(MathHelper.floor(feet + 0.6)));
                    Vec3d spot = new Vec3d(cx(w, at), feet, cz(w, at)).add(moveDir.multiply(0.45));
                    if (turns && clear(w, p, spot)) cornerTo = moveDir;
                }
            } else {
                // Round it to the side you press (your right is right), only if there's room for you there;
                // the view goes round with you, so you keep facing it (no neck twisted off behind you).
                double turn = step * 0.12;
                Vec3d next = new Vec3d(side.x * Math.cos(turn) - side.z * Math.sin(turn), 0, side.x * Math.sin(turn) + side.z * Math.cos(turn)).normalize();
                Vec3d spot = new Vec3d(cx(w, at), feet, cz(w, at)).add(next.multiply(off(w, at)));
                if (clear(w, p, spot) && (front == null || next.dotProduct(front) > 0.56)) {
                    float was = (float) Math.toDegrees(Math.atan2(side.x, -side.z));
                    side = next;
                    float now = (float) Math.toDegrees(Math.atan2(side.x, -side.z));
                    Fight.guide(MathHelper.wrapDegrees(now - was)); // the view eased round with you, every frame
                }
            }
        }
        // Held at the column's side (lattice: slide sideways freely across it).
        Vec3d c = new Vec3d(cx(w, at), 0, cz(w, at));
        Vec3d want = c.add(side.multiply(lattice ? 0.45 : off(w, at)));
        Vec3d now = p.getPos();
        double mx = want.x - now.x, mz = want.z - now.z;
        if (lattice && !turning) {
            // Only the distance out from the face is held; across it the hands go where you move them.
            double out = mx * side.x + mz * side.z;
            mx = side.x * out;
            mz = side.z * out;
        }
        if (!lattice) {
            // Round a chain: the body stays on its circle round it (eased along the circle, never cutting
            // across through the chain).
            double y0 = p.getY();
            p.move(MovementType.SELF, new Vec3d(0, dy, 0));
            if (dy > 0.02 && p.getY() - y0 < dy * 0.4 && cornerTo == null) {
                // Something overhead on this side (a wall top, a ledge): the hands don't go on up without
                // the body; it works round the chain to the side that's clear above, and climbs on from there.
                hopT = -1;
                double feetNow = p.getY();
                gripR = Math.min(gripR, feetNow + 1.95);
                gripL = Math.min(gripL, feetNow + 1.95);
                Vec3d cc = new Vec3d(cx(w, at), 0, cz(w, at));
                if (front != null) { // (on a wall: out a little from under whatever it is and past it, if that's all it is)
                    for (double o = 0.1; o <= 0.45; o += 0.1) {
                        Vec3d sp = cc.add(front.multiply(off(w, at) + o)).add(0, feetNow + 0.12, 0);
                        if (clear(w, p, sp) && clear(w, p, sp.add(0, 0.5, 0))) {
                            p.setPosition(sp.x, feetNow + 0.12, sp.z);
                            p.setVelocity(Vec3d.ZERO);
                            return true;
                        }
                    }
                } else for (double a = 0.5; a <= Math.PI + 0.01 && cornerTo == null; a += 0.5)
                    for (int sg = -1; sg <= 1 && cornerTo == null; sg += 2) {
                        double t = a * sg;
                        Vec3d d2 = new Vec3d(side.x * Math.cos(t) - side.z * Math.sin(t), 0, side.x * Math.sin(t) + side.z * Math.cos(t)).normalize();
                        Vec3d sp = cc.add(d2.multiply(off(w, at))).add(0, feetNow + 0.5, 0);
                        if (clear(w, p, sp) && clear(w, p, sp.add(0, -0.45, 0))) cornerTo = d2;
                    }
            }
            Vec3d onCircle = new Vec3d(want.x, p.getY(), want.z);
            if (clear(w, p, onCircle)) p.setPosition(onCircle);
            else p.move(MovementType.SELF, new Vec3d(mx * 0.5, 0, mz * 0.5));
        } else p.move(MovementType.SELF, new Vec3d(mx * 0.5, dy, mz * 0.5));
        p.setVelocity(Vec3d.ZERO);
        if (p.isOnGround() && dy < 0) leave(p, Vec3d.ZERO);
        // Face it.
        float face = (float) Math.toDegrees(Math.atan2(side.x, -side.z));
        p.setBodyYaw(striking ? p.getYaw() : face);
        if (sneak && hopT < 0 && ticks % 4 == 0) {
            var sg = Span.state(w, at).getSoundGroup();
            w.playSound(p.getX(), p.getY() + 1.6, p.getZ(), sg.getStepSound(), net.minecraft.sound.SoundCategory.PLAYERS, 0.25f, sg.getPitch() * 1.3f, false);
        }
        return true;
    }

    /** Out from the wall, for a pipe or a post with one right behind it; null for anything stood clear. */
    private static Vec3d front(World w) {
        BlockState s = Span.state(w, at);
        if (!(s.getBlock() instanceof Upright)) return null;
        double ox = middle(w, at, Direction.Axis.X) - 0.5, oz = middle(w, at, Direction.Axis.Z) - 0.5;
        if (Math.max(Math.abs(ox), Math.abs(oz)) < 0.2) return null; // (it stands in the middle of its block)
        Direction back = Math.abs(ox) > Math.abs(oz) ? ox > 0 ? Direction.EAST : Direction.WEST : oz > 0 ? Direction.SOUTH : Direction.NORTH;
        for (int dy = 0; dy <= 1; dy++) {
            BlockPos b = at.up(dy).offset(back);
            if (!w.getBlockState(b).getCollisionShape(w, b).isEmpty()) return Vec3d.of(back.getOpposite().getVector());
        }
        return null;
    }

    /** Bars further up past a gap (up to a couple of blocks over the top of these): the height of their bottom. */
    private static Double barsAbove(World w, double feet) {
        double top = topOf(w, feet);
        for (double y = top + 0.5; y <= feet + 4.2; y += 0.5) {
            if (column(w, BlockPos.ofFloored(cx(w, at), y, cz(w, at)))) {
                // Room for the body to get up there, hugging the face of them.
                Vec3d c = new Vec3d(cx(w, at), 0, cz(w, at)).add(side.multiply(0.45));
                for (double b = feet; b < Math.floor(y); b += 0.5)
                    if (!clear(w, MinecraftClient.getInstance().player, new Vec3d(c.x, b, c.z))) return null;
                return Math.floor(y);
            }
        }
        return null;
    }

    /** The top of the bars held here (world height). */
    private static double topOf(World w, double feet) {
        BlockPos b = BlockPos.ofFloored(cx(w, at), feet + 1.4, cz(w, at));
        while (column(w, b.up())) b = b.up();
        return b.getY() + 1;
    }

    /**
     * At the top of bars (a balcony rail, a fence): over them, hands on the top and the legs swung over to
     * land on the floor behind; or, with no floor there, up onto the top of them. False if neither.
     */
    private static boolean topOut(ClientPlayerEntity p, World w, double feet) {
        double top = topOf(w, feet);
        if (top > feet + 2.3) return false; // not at the top yet
        Vec3d c = new Vec3d(cx(w, at), 0, cz(w, at));
        Vec3d to = null;
        Vec3d behind = c.subtract(side.multiply(0.8));
        for (double y = top + 0.05; y >= top - 1.6; y -= 1 / 16.0) {
            Vec3d spot = new Vec3d(behind.x, y, behind.z);
            if (clear(w, p, spot) && !clear(w, p, spot.add(0, -0.08, 0))) {
                to = spot;
                break;
            }
        }
        if (to == null && clear(w, p, new Vec3d(c.x, top, c.z))) to = new Vec3d(c.x, top, c.z);
        if (to == null) return false;
        // The legs have to clear the top on the way: room above it all the way over.
        Vec3d mid = c.add(0, top + 0.05, 0);
        if (!clear(w, p, mid)) return false;
        overFrom = p.getPos();
        overTo = to;
        overTop = top;
        overT = 0;
        overSide = side;
        overRight = (hops & 1) == 0;
        mode = Mode.OVER;
        w.playSound(p.getX(), top, p.getZ(), Span.state(w, at).getSoundGroup().getHitSound(), net.minecraft.sound.SoundCategory.PLAYERS, 0.5f, 1.1f, false);
        return true;
    }

    static final int OVER_TICKS = 11;
    private static Vec3d overFrom = Vec3d.ZERO, overTo = Vec3d.ZERO, overSide = new Vec3d(0, 0, 1);
    private static double overTop;
    private static int overT;
    private static boolean overRight;

    /** Over the top: up onto the hands, the legs swung over to the side, and down onto the feet behind. */
    private static boolean over(ClientPlayerEntity p) {
        overT++;
        float u = Math.min(1, overT / (float) OVER_TICKS);
        double k = smooth01(u);
        // Up first (the feet have to clear the top), then over, then down.
        // The hips go over at about the height of the top on the hand (the legs swing over it to the side),
        // not lifted clear above it.
        double clearY = overTop - 0.3;
        double y = u < 0.5 ? MathHelper.lerp(smooth01(u / 0.5f), overFrom.y, Math.max(clearY, overTo.y))
            : MathHelper.lerp(smooth01((u - 0.5f) / 0.5f), Math.max(clearY, overTo.y), overTo.y);
        double hk = smooth01((u - 0.2f) / 0.65f);
        Vec3d at_ = new Vec3d(MathHelper.lerp(hk, overFrom.x, overTo.x), y, MathHelper.lerp(hk, overFrom.z, overTo.z));
        p.setPosition(at_);
        p.setVelocity(Vec3d.ZERO);
        p.fallDistance = 0;
        if (u >= 1) {
            mode = Mode.NONE;
            cooldown = 6;
            p.setPosition(overTo);
            p.setOnGround(true);
            p.getWorld().playSound(p.getX(), p.getY(), p.getZ(), net.minecraft.sound.SoundEvents.ENTITY_PLAYER_SMALL_FALL, net.minecraft.sound.SoundCategory.PLAYERS, 0.4f, 1.2f, false);
            sync();
        }
        return true;
    }

    // Climbing in hops: how far each one goes, how much of it is the hand reaching (the body still).
    static final double HOP = 0.5;
    /** A spring up it (jump with forward held). */
    private static final double LEAP_UP = 1.4;
    static final float REACH = 0.42f;
    private static float hopT = -1, hopTime;
    private static int hopDir, hops;
    /** How far this hop takes the body (a spring up past a gap goes further than a hand over hand). */
    private static double hopDist = HOP;
    private static double hopY0, gripR, gripL, reachFrom, reachTo;
    private static boolean hopRight;
    // Last tick's side of the column (the body is drawn between the two, so going round it is smooth).
    private static Vec3d prevSide = new Vec3d(0, 0, 1);
    /** How far the body is held off a chain it climbs: its half width and the chain's, and a hair. */
    private static final double CHAIN_R = 0.41;

    /** Swinging round a chain on one hand after catching it at speed: turn a tick (signed), and the speed. */
    private static double orbitW, orbitSpeed;

    /** Swinging round on one hand: which hand has let go (1 right, -1 left, 0 both on). */
    static int orbitFree() {
        if (orbitW == 0 || mode != Mode.CLIMB) return 0;
        return orbitW > 0 ? 1 : -1;
    }

    /** Going round the corner of a wall of bars: the face being turned to (null when not). */
    private static Vec3d cornerTo;

    /**
     * A hand or foot on a wall of bars: where there's really bar under it (its own block's shape, not just
     * its block), slid in towards the body along the face (to = where it slides towards) if it's off the
     * end of it or at a gap.
     */
    private static Vec3d onBars(World w, Vec3d h, Vec3d out, Vec3d to) {
        Vec3d along = new Vec3d(to.x - h.x, 0, to.z - h.z);
        double len = along.length();
        Vec3d u = len < 1e-4 ? Vec3d.ZERO : along.multiply(1 / len);
        for (double k = 0; k <= len + 1e-6; k += 0.03) {
            Vec3d q = h.add(u.multiply(k));
            Vec3d in = q.subtract(out.multiply(0.08));
            if (!w.isSpaceEmpty(new net.minecraft.util.math.Box(in.x - 0.07, q.y - 0.05, in.z - 0.07, in.x + 0.07, q.y + 0.05, in.z + 0.07))) return q;
        }
        return h;
    }

    private static void startHop(ClientPlayerEntity p, int dir, boolean quick) {
        hopT = 0;
        hopDist = HOP;
        hopDir = dir;
        hopY0 = p.getY();
        hopTime = dir > 0 ? (quick ? 0.2f : 0.28f) : 0.22f;
        // Up: the lower hand goes over the other. Down: the upper one comes down past it.
        hopRight = dir > 0 ? gripR <= gripL : gripR >= gripL;
        reachFrom = hopRight ? gripR : gripL;
        reachTo = dir > 0 ? Math.max(gripR, gripL) + HOP : Math.min(gripR, gripL) - HOP;
    }

    /** How far through its rise (or drop) the body is, u through the hop. */
    static float surge(float u, int dir) {
        if (dir > 0) {
            float k = MathHelper.clamp((u - REACH) / (1 - REACH), 0, 1);
            return 1 - (1 - k) * (1 - k) * (1 - k); // a pull: fast, then easing in
        }
        float k = MathHelper.clamp(u / 0.55f, 0, 1);
        return k * k * (3 - 2 * k);
    }

    // ---- hanging and swinging ----

    private static Vec3d pivot() {
        Vec3d u = unit(axis);
        Vec3d base = new Vec3d(at.getX() + 0.5, lineY, at.getZ() + 0.5);
        return base.add(u.multiply(along - coord(base, axis)));
    }

    private static boolean hang(ClientPlayerEntity p, MinecraftClient mc, boolean jumpEdge, boolean sneakEdge) {
        World w = p.getWorld();
        Vec3d n = perp(axis), u = unit(axis), up = new Vec3d(0, 1, 0);
        // Which way you face across it.
        double faceSign = Math.signum(Vec3d.fromPolar(0, p.getYaw()).dotProduct(n));
        if (faceSign == 0) faceSign = 1;
        // (Come to it any other way, dropped from standing on it: the chain's looked for once.)
        if (ticks == 1 || dropT > 0) span = Span.at(w, at);
        double com = COM_R + sag, len = HANG_R + sag;
        Vec3d swingV = n.multiply(Math.cos(theta)).add(up.multiply(Math.sin(theta))).multiply(omega * (span != null ? len : COM_R * 1.35));
        // A quick swing: through, and off at the front of it, flung up and out.
        boolean fling = quick && omega * Math.signum(omega) > 0.02 && theta * Math.signum(omega) > 0.75;
        if (boostT > 0) boostT--;
        if (jumpEdge && boostT > 0) {
            // Just dropped from standing on it: the jump throws you on the way you look, fast.
            Vec3d look = Vec3d.fromPolar(0, p.getYaw());
            boostT = 0;
            w.playSound(p.getX(), lineY, p.getZ(), net.minecraft.sound.SoundEvents.BLOCK_CHAIN_HIT, net.minecraft.sound.SoundCategory.PLAYERS, 0.5f, 1.2f, false);
            leave(p, look.multiply(0.62).add(0, 0.46, 0));
            return true;
        }
        // (All the swing there is in it, wherever in it you are: at the very top of it as much as going up.)
        double all = len * Math.sqrt(omega * omega + (span != null ? 2 * SPAN_G : 0.2) / com * (1 - Math.cos(theta)));
        boolean going = Math.abs(theta) < 0.3 || theta * omega > 0 || Math.abs(omega) < 0.05;
        if (jumpEdge && span != null && all > 0.14 && going) {
            // Off a chain with the swing in it: on to the next hold ahead if it'll carry you there, else thrown.
            Vec3d wish0 = keyed(p) ? wantDir(p) : Vec3d.ZERO;
            // (The jump's most of it: the swing's an easy one, the legs throw you off the front of it.)
            double hs = Math.min(0.8, 0.22 + 1.3 * Math.max(Math.hypot(swingV.x, swingV.z), all * 0.8));
            Vec3d dir = n.multiply(Math.abs(theta) < 0.3 ? Math.signum(omega) : Math.signum(theta));
            if (dir.dotProduct(wish0) > -0.2) {
                Vec3d aim = dir.add(wish0).normalize(), off = Swing.next(p, aim, hs, at);
                boolean on = off != null;
                if (!on) off = dir.multiply(MathHelper.clamp(hs * 1.05, 0.45, 0.85)).add(0, MathHelper.clamp(swingV.y * 0.3 + 0.36 + hs * 0.15, 0.36, 0.56), 0); // (a good long throw: a roof's width past the next gap, no more)
                w.playSound(p.getX(), lineY, p.getZ(), net.minecraft.sound.SoundEvents.BLOCK_CHAIN_HIT, net.minecraft.sound.SoundCategory.PLAYERS, 0.5f, 1.25f, false);
                w.playSound(p.getX(), p.getY(), p.getZ(), net.minecraft.sound.SoundEvents.ENTITY_PLAYER_ATTACK_SWEEP, net.minecraft.sound.SoundCategory.PLAYERS, 0.3f, 1.3f, false);
                leave(p, off);
                needChoice = false;
                cooldown = 3;
                aimTicks = on ? 30 : 0;
                return true;
            }
        }
        if (jumpEdge && (Math.abs(omega) < 0.08 || Math.abs(p.input.movementSideways) > 0.1f) && leap(p)) return true;
        if (jumpEdge && Math.abs(omega) < 0.08 && ledgeJump(p)) return true;
        if (jumpEdge && !fling) {
            // The way you press (or, hanging still, the way you look), unless that's the swing you're already on:
            // along the line, a throw on to a far hold; across it, off and away.
            Vec3d dir = wantDir(p);
            double onSwing = swingV.dotProduct(dir);
            if (Math.abs(omega) < 0.08 || keyed(p) && onSwing < swingV.length() * 0.3) {
                double al = dir.dotProduct(u);
                if (keyed(p) && Math.abs(al) > 0.8) {
                    if (line(w, BlockPos.ofFloored(pivot().add(u.multiply(Math.signum(al) * 1.2))), axis)) {
                        lungeT = LUNGE;
                        lungeDir = Math.signum(al);
                        w.playSound(p.getX(), lineY, p.getZ(), net.minecraft.sound.SoundEvents.BLOCK_CHAIN_HIT, net.minecraft.sound.SoundCategory.PLAYERS, 0.45f, 1.15f, false);
                        jumpEdge = false;
                    } else {
                        leave(p, dir.multiply(0.5).add(0, 0.1, 0)); // (off the end of it)
                        return true;
                    }
                } else {
                    spring(p, dir, 0.5 + Math.max(0, onSwing) * 0.5, 0.44);
                    return true;
                }
            }
        }
        if (jumpEdge || fling) {
            boolean front = theta * Math.signum(omega) > 0.2;
            Vec3d v = swingV.multiply(front ? 1.6 : 1.15).add(u.multiply(alongV)).add(0, front ? 0.2 : 0.1, 0);
            if (Math.abs(omega) < 0.03) v = v.add(n.multiply(faceSign * 0.25)).add(0, 0.25, 0); // from still: a hop off the way you face
            leave(p, v);
            return true;
        }
        if (sneakEdge) {
            leave(p, swingV.add(u.multiply(alongV)));
            return true;
        }
        float fwd = p.input.movementForward, sw = p.input.movementSideways;
        // The keys go the way you look: W where you look, S back, A and D to either side of that. Along
        // the line that's hand over hand; across it, it's the swing.
        Vec3d lf = Vec3d.fromPolar(0, p.getYaw()), ll = new Vec3d(lf.z, 0, -lf.x);
        Vec3d wish = lf.multiply(fwd).add(ll.multiply(sw));
        double wa = wish.dotProduct(u), wc = wish.dotProduct(n);
        // Up onto it: only looking up at it with W held.
        Vec3d topAt = new Vec3d(pivot().x, top(w, at), pivot().z);
        boolean lookUp = p.getPitch() < -20;
        if (fwd <= 0.1 || ticks > 8) wFresh = true; // let go of forward since catching it, or held on: it means up
        boolean canMount = lookUp && fwd > 0.1 && wFresh && Math.abs(theta) < 0.95 && clear(w, p, topAt);
        if (canMount) wa = wc = 0;
        if (canMount) {
            // Forward: the swing's taken in (the body gathers itself under its hands), then up.
            omega *= 0.4;
            theta *= 0.68;
            holdW++;
            if (holdW >= 2 && Math.abs(theta) < 0.25 && sag < 0.12) {
                mode = Mode.MOUNT;
                mountT = 0;
                mountFrom = p.getPos();
                mountTo = topAt;
                mountBar = new Vec3d(pivot().x, lineY, pivot().z);
                mountFace = faceSign;
                mountApex = clear(w, p, topAt.add(0, 0.5, 0)) ? 0.5 : clear(w, p, topAt.add(0, 0.25, 0)) ? 0.25 : 0;
                w.playSound(p.getX(), lineY, p.getZ(), net.minecraft.sound.SoundEvents.BLOCK_CHAIN_HIT, net.minecraft.sound.SoundCategory.PLAYERS, 0.5f, 1.0f, false);
                return true;
            }
        } else holdW = 0;
        // The pendulum, and the legs pumping it.
        if (span != null) {
            // It gives under the weight, more the harder the swing pulls on it, with a little bounce.
            double pull = Math.cos(theta) + omega * omega * len / G * 0.5;
            double want = holdW > 0 ? 0 : span.give(span.along(pivot())) * MathHelper.clamp(pull, 0.3, 1.35);
            sagV = (sagV + (want - sag) * 0.16) * 0.72;
            sag = Math.max(0, sag + sagV);
        } else sag = 0;
        omega += -((span != null ? SPAN_G : G) / com) * Math.sin(theta);
        boolean pumping = Math.abs(wc) > 0.3;
        if (pumping && Math.cos(theta) > 0.5) {
            // Pumping it: the legs drive it on, harder the way you want to go (from still: that way).
            double dirC = Math.signum(wc);
            if (Math.abs(omega) < 0.004) omega += 0.004 * dirC;
            else omega += (Math.signum(omega) == dirC ? 0.0058 * dirC : 0.0022 * Math.signum(omega)) * (span != null ? 0.8 : 1);
        }
        // A swing dies away and the body comes to rest under its hands (kept going by pumping it).
        if (span != null && Math.abs(omega) > EASY) omega -= (omega - Math.signum(omega) * EASY) * 0.22;
        omega *= pumping ? span != null ? 0.972 : 0.988 : span != null ? 0.95 : 0.965;
        theta += omega;
        double most = span != null ? 0.9 : 1.05;
        if (Math.abs(theta) > most) {
            theta = Math.signum(theta) * most;
            omega = 0;
        }
        // Dropping in from standing on it: held swung out to the side it was stepped off (the head kept clear
        // of the chain all the way down), to swing in under it once the hands have it.
        if (dropT > 0) {
            theta = dropSide * 0.38;
            omega = 0;
        }
        // Hand over hand along it, like monkey bars: each reach a surge of pace that eases as the
        // next hand takes hold (the cadence the arms are drawn with).
        if (lungeT > 0) {
            alongV = lungeDir * (0.16 + 0.3 * lungeT / LUNGE);
            lungeT--;
        } else if (Math.abs(wa) > 0.3) {
            double base = Move.sprintHeld(mc) ? 0.12 : 0.085;
            double surge = 0.45 + 1.1 * Math.pow(Math.sin(brachPh), 2);
            alongV += (Math.signum(wa) * base * surge - alongV) * 0.3;
        } else alongV *= 0.8;
        brachPh += Math.min(Math.abs(alongV) / 0.5 * Math.PI, Math.PI / LUNGE * 1.4);
        double next = along + alongV;
        Vec3d nb = new Vec3d(cx(w, at), lineY, cz(w, at)).add(u.multiply(next - coord(new Vec3d(cx(w, at), 0, cz(w, at)), axis)));
        BlockPos cb = BlockPos.ofFloored(nb.x, lineY, nb.z);
        if (line(w, cb, axis)) {
            // Only as far as the body can go: a post or a wall under the line stops you at it (still hanging
            // and moving as ever), never carried on through it.
            double was = along;
            BlockPos wasAt = at;
            along = next;
            at = cb;
            Vec3d test = pivot().add(n.multiply(Math.sin(theta) * (HANG_R + sag))).add(0, -Math.cos(theta) * (HANG_R + sag), 0);
            if (dropT <= 0 && !clear(w, p, test)) {
                along = was;
                at = wasAt;
                alongV = 0;
            }
        } else alongV = 0;
        // Where the body is on the swing.
        Vec3d feet = pivot().add(n.multiply(Math.sin(theta) * (HANG_R + sag))).add(0, -Math.cos(theta) * (HANG_R + sag), 0);
        if (dropT > 0) {
            // Dropping down onto it from standing on it: falling the last of the way into the hang.
            // Stepped off to the side of it (not down through it), the hands taking it as the body goes, and
            // swung in under it.
            float k = 1 - (dropT - 1) / (float) DROP_TICKS;
            double e = smooth01(k);
            feet = dropFrom.lerp(feet, e).add(n.multiply(dropSide * 0.35 * Math.sin(Math.PI * e)));
            dropT--;
        }
        // Swung into something (a wall, not the chain you hold): it stops you there and you swing back.
        if (clear(w, p, feet)) {
            p.setPosition(feet);
            goodTheta = theta;
        } else {
            // Swung into something: it stops dead at the last clear spot (and gravity brings it back
            // under the line from there) rather than bouncing against it every tick.
            theta = goodTheta;
            omega = 0;
            // (Or it was the give of the chain that put the feet to the ground: no lower than there's room.)
            if (sag > 0) {
                sag = Math.max(0, sag - 0.12);
                sagV = 0;
            }
        }
        p.setVelocity(Vec3d.ZERO);
        if (dropT <= 0 && ticks > 2 && p.isOnGround() && Math.abs(theta) < 0.4 && omega * omega < 0.001) leave(p, Vec3d.ZERO);
        if (!line(w, at, axis)) leave(p, swingV);
        return true;
    }

    // ---- up from hanging onto the top of it ----

    private static int holdW, mountT;
    private static Vec3d mountFrom = Vec3d.ZERO, mountTo = Vec3d.ZERO;
    private static double mountFace = 1, mountApex = 0.5, brachPh;
    private static Vec3d mountBar = Vec3d.ZERO;
    static final int MOUNT_TICKS = 19;
    /** Dropping from standing on it to hanging under it (ticks), and the jump's window after (ticks). */
    private static final int DROP_TICKS = 10;
    /** Which side of it the body steps off to when dropping under it (across it, the way you face). */
    private static double dropSide = 1;
    private static int dropT, boostT;
    private static Vec3d dropFrom = Vec3d.ZERO;

    /**
     * Up onto it without ever letting go: a muscle-up. Pulled up until the chest is at it; the chest goes
     * over it (the elbows coming round on top of the hands); pressed up onto straight arms, the chain at
     * the hips; a knee brought up and the foot planted on it by the hands; stood up on that foot, and only
     * then do the hands come off it. The phases (fractions of the whole):
     */
    static final float PULL_END = 0.3f, OVER_END = 0.45f, PRESS_END = 0.6f, SQUAT_END = 0.82f;

    /** (Kept for the trace: how far the body has turned over; a muscle-up never turns over.) */
    static float mountTurn(float u) {
        return 0;
    }

    /** Where the hips are part way (u) through it. */
    private static Vec3d mountHips(double u) {
        Vec3d f = perp(axis).multiply(mountFace);
        Vec3d bar = mountBar;
        Vec3d chestAt = new Vec3d(bar.x, bar.y - 0.7, bar.z).subtract(f.multiply(0.6)); // chest to the chain, just behind it (never through it)
        Vec3d over = bar.add(0, -0.35, 0).subtract(f.multiply(0.5)); // leaning over it
        Vec3d support = bar.add(0, -0.05, 0).subtract(f.multiply(0.4)); // straight arms, the chain at the hips
        // Both feet tucked up onto it behind the hands: the hips only a little above it, so the hands still
        // reach it.
        Vec3d crouch = bar.add(0, 0.2, 0).subtract(f.multiply(0.26));
        Vec3d stand = mountTo.add(0, HIPS, 0);
        if (u < PULL_END) {
            double k = smooth01((float) (u / PULL_END));
            return mountFrom.add(0, HIPS, 0).lerp(chestAt, k);
        }
        if (u < OVER_END) return chestAt.lerp(over, smooth01((float) ((u - PULL_END) / (OVER_END - PULL_END))));
        if (u < PRESS_END) return over.lerp(support, smooth01((float) ((u - OVER_END) / (PRESS_END - OVER_END))));
        if (u < SQUAT_END) return support.lerp(crouch, smooth01((float) ((u - PRESS_END) / (SQUAT_END - PRESS_END))));
        return crouch.lerp(stand, smooth01((float) ((u - SQUAT_END) / (1 - SQUAT_END))));
    }

    /** The hips above the feet (blocks), what the body turns about in a flip. */
    static final double HIPS = 0.7;

    /** Up and over: pulled up until the chest is at it, then pressed over it and a foot brought up onto it. */
    private static boolean mount(ClientPlayerEntity p) {
        World w = p.getWorld();
        mountT++;
        float u = Math.min(1, mountT / (float) MOUNT_TICKS);
        // Flipped up and over: the hips go round the arc, the feet under them.
        Vec3d at_ = mountHips(u).subtract(0, HIPS, 0);
        if (!clear(w, p, at_)) {
            // Something in the way: back to hanging.
            Vec3d under = new Vec3d(pivot().x, lineY - HANG_R, pivot().z);
            if (!clear(w, p, under)) {
                leave(p, Vec3d.ZERO); // no room under it either: let go where you are
                return false;
            }
            mode = Mode.HANG;
            theta = omega = 0;
            p.setPosition(under);
            return true;
        }
        p.setPosition(at_);
        p.setVelocity(Vec3d.ZERO);
        p.fallDistance = 0;
        if (mountT == (int) (MOUNT_TICKS * PULL_END) || mountT == (int) (MOUNT_TICKS * OVER_END))
            w.playSound(p.getX(), p.getY(), p.getZ(), net.minecraft.sound.SoundEvents.BLOCK_CHAIN_HIT, net.minecraft.sound.SoundCategory.PLAYERS, 0.4f, 0.9f, false);
        if (mountT == (int) (MOUNT_TICKS * SQUAT_END))
            w.playSound(p.getX(), p.getY(), p.getZ(), net.minecraft.sound.SoundEvents.BLOCK_CHAIN_STEP, net.minecraft.sound.SoundCategory.PLAYERS, 0.45f, 1.0f, false);
        if (u >= 1) {
            // Up: standing on it.
            mode = Mode.ROPE;
            lineY = mountTo.y;
            tread = treadV = 0;
            along = coord(mountTo, axis);
            alongV = 0;
            ropeLat = 0;
            ropeWalk = 0;
            p.setPosition(mountTo);
            p.setOnGround(true);
        }
        return true;
    }

    /**
     * Off what you're holding for a ledge within a jump (see Parkour.reachLedge): the way you look and the
     * keys you hold say which, if there's more than one.
     */
    private static boolean ledgeJump(ClientPlayerEntity p) {
        Vec3d look = Vec3d.fromPolar(0, p.getYaw());
        Vec3d want = look.multiply(p.input.movementForward).add(new Vec3d(look.z, 0, -look.x).multiply(p.input.movementSideways));
        if (want.lengthSquared() < 0.01) want = look;
        if (!Parkour.reachLedge(p, want.normalize())) return false;
        mode = Mode.NONE;
        needChoice = false;
        cooldown = 14;
        p.setVelocity(Vec3d.ZERO);
        p.getWorld().playSound(p.getX(), p.getY(), p.getZ(), net.minecraft.sound.SoundEvents.BLOCK_CHAIN_STEP, net.minecraft.sound.SoundCategory.PLAYERS, 0.5f, 0.9f, false);
        sync();
        return true;
    }

    /** Room for the body at feet (whatever you're holding doesn't count). */
    private static boolean clear(World w, PlayerEntity p, Vec3d feet) {
        net.minecraft.util.math.Box box = p.getDimensions(p.getPose()).getBoxAt(feet).contract(0.02).withMinY(feet.y + 1.0e-4); // (never the feet a hair into a floor: the game lets a body that's in one fall through it)
        BlockPos.Mutable m = new BlockPos.Mutable();
        for (int x = MathHelper.floor(box.minX); x <= MathHelper.floor(box.maxX); x++)
            for (int y = MathHelper.floor(box.minY); y <= MathHelper.floor(box.maxY); y++)
                for (int z = MathHelper.floor(box.minZ); z <= MathHelper.floor(box.maxZ); z++) {
                    m.set(x, y, z);
                    BlockState s = Span.state(w, m);
                    if (s.isAir()) continue;
                    // A chain or rod is what you hold (passed by); a fence, bars or a post under a line you're
                    // hanging from or standing on is in the way (only a wall of bars you climb is held).
                    if (s.getBlock() instanceof ChainBlock || s.getBlock() instanceof RodBlock || (grip(s) && mode == Mode.CLIMB)) continue;
                    var shape = s.getCollisionShape(w, m);
                    for (net.minecraft.util.math.Box b : shape.getBoundingBoxes()) if (b.offset(x, y, z).intersects(box)) return false;
                }
        return true;
    }

    // ---- on a rope ----

    private static boolean rope(ClientPlayerEntity p, MinecraftClient mc, boolean jumpEdge, boolean sneakEdge) {
        World w = p.getWorld();
        Vec3d u = unit(axis);
        if (jumpEdge) sprung(p);
        if (jumpEdge && leap(p)) return true;
        if (jumpEdge) {
            // A bound off it: the way you press (none: the way you look), carrying the pace you had.
            Vec3d look = wantDir(p);
            w.playSound(p.getX(), p.getY(), p.getZ(), net.minecraft.sound.SoundEvents.BLOCK_CHAIN_STEP, net.minecraft.sound.SoundCategory.PLAYERS, 0.5f, 0.9f, false);
            leave(p, look.multiply(Math.max(0.46, 0.3 + Math.abs(alongV) * 0.9)).add(0, 0.5, 0));
            // Off to the side (or back) it's let go: you don't land back on it unless you choose to
            // (jump at it again: on top, or under it to hang). Bounding on along it lands back on it.
            needChoice = Math.abs(look.dotProduct(u)) < 0.8 || look.dotProduct(u) * alongV < 0;
            return true;
        }

        if (sneakEdge) {
            // Crouch: a hop back off it and down to catch it, hanging under it, with a moment to spring
            // away forward (jump).
            Vec3d look = Vec3d.fromPolar(0, p.getYaw());
            double back = -Math.signum(look.dotProduct(u));
            if (back == 0) back = -1;
            dropFrom = p.getPos();
            double nextAlong = along + back * 0.45;
            Vec3d nb = new Vec3d(cx(w, at), 0, cz(w, at)).add(u.multiply(nextAlong - coord(new Vec3d(cx(w, at), 0, cz(w, at)), axis)));
            BlockPos cb = BlockPos.ofFloored(nb.x, at.getY() + 0.5, nb.z);
            if (line(w, cb, axis)) {
                along = nextAlong;
                at = cb;
            }
            mode = Mode.HANG;
            lineY = at.getY() + 0.5;
            theta = 0;
            omega = 0;
            alongV = back * 0.04;
            dropT = DROP_TICKS;
            dropSide = -Math.signum(look.dotProduct(perp(axis))); // behind it, as you look (never into your own view)
            if (dropSide == 0) dropSide = 1;
            boostT = DROP_TICKS + 8;
            ticks = 0;
            wFresh = false;
            p.setOnGround(false);
            w.playSound(p.getX(), lineY, p.getZ(), net.minecraft.sound.SoundEvents.BLOCK_CHAIN_HIT, net.minecraft.sound.SoundCategory.PLAYERS, 0.45f, 1.05f, false);
            return true;
        }
        float fwd = p.input.movementForward;
        Vec3d look = Vec3d.fromPolar(0, p.getYaw());
        double dirAlong = Math.signum(look.dotProduct(u));
        boolean running = p.isSprinting() || Move.sprintHeld(mc);
        double speed = running ? 0.33 : 0.2;
        // Running it: bounds. Each push off the line is a burst of speed and a little air, eased back down
        // onto the next foot (cadence you can feel).
        double strideK = ropeWalk - Math.floor(ropeWalk);
        double pulse = running && fwd > 0.1 ? 1 + 0.55 * Math.pow(Math.sin(Math.PI * Math.min(1, strideK * 1.6)), 2) - 0.2 : 1;
        double target = fwd > 0.1 ? speed * pulse * dirAlong : fwd < -0.1 ? -0.06 * dirAlong : 0;
        // Coming on fast (off a run), the pace bleeds off over a moment instead of stopping dead.
        alongV += (target - alongV) * (Math.abs(alongV) > speed + 0.01 ? 0.12 : 0.3);
        double next = along + alongV;
        Vec3d base = new Vec3d(cx(w, at), 0, cz(w, at));
        Vec3d nb = base.add(u.multiply(next - coord(base, axis)));
        BlockPos under = BlockPos.ofFloored(nb.x, at.getY() + 0.5, nb.z);
        if (!line(w, under, axis)) {
            // Off the end: carried on, falling.
            leave(p, u.multiply(alongV).add(0, 0, 0));
            return false;
        }
        at = under;
        along = next;
        // Drawn to the middle of it (eased, from wherever you came on).
        ropeLat *= 0.72;
        if (Math.abs(ropeLat) < 0.005) ropeLat = 0;
        // Up off it between footfalls when moving (more running): real air, landing back on it each step.
        double air = Math.abs(alongV) > 0.05 ? Math.sin(Math.PI * strideK) * (running ? 0.24 : 0.06) : 0;
        // A strung chain gives a little under the feet as well: most in the middle, a touch more as each foot comes
        // down, and springing back up by its ends.
        Span.Line gives = Span.at(w, at);
        double down = gives == null ? 0 : TREAD * gives.give(gives.along(nb)) * (Math.abs(alongV) > 0.05 ? 0.92 + 0.2 * Math.cos(Math.PI * strideK) * Math.cos(Math.PI * strideK) : 1);
        treadV = (treadV + (down - tread) * 0.22) * 0.74;
        tread = MathHelper.clamp(tread + treadV, 0, gives == null ? 0 : 0.6);
        Vec3d feet = new Vec3d(nb.x, lineY - tread + air, nb.z).add(perp(axis).multiply(ropeLat));
        p.move(MovementType.SELF, feet.subtract(p.getPos()));
        p.setVelocity(Vec3d.ZERO);
        p.setOnGround(true);
        // A footfall each time a foot comes down (the same spacing the feet are drawn with).
        double was = ropeWalk;
        ropeWalk += Math.abs(alongV) / ropeStride(Math.abs(alongV) * 20);
        if (Math.floor(ropeWalk) != Math.floor(was))
            w.playSound(p.getX(), p.getY(), p.getZ(), net.minecraft.sound.SoundEvents.BLOCK_CHAIN_STEP, net.minecraft.sound.SoundCategory.PLAYERS, 0.3f, 1.1f + w.random.nextFloat() * 0.15f, false);
        return true;
    }

    // ---- telling the server and everyone (as a parkour act) ----

    private static Mode sent = Mode.NONE;

    private static void sync() {
        boolean again = mode != Mode.NONE && ++beat >= 20;
        if (mode == sent && !again) return;
        beat = 0;
        sent = mode;
        if (ClientPlayNetworking.canSend(KataNet.Act.ID))
            ClientPlayNetworking.send(new KataNet.Act(mode == Mode.NONE ? 0 : ACT_BASE + mode.ordinal() - 1, 0));
        // (Parkour and holding share the one act everyone hears: let go into a parkour move, that move is said again after.)
        if (mode == Mode.NONE) Parkour.resend();
    }

    private static final Map<Integer, Mode> REMOTE = new HashMap<>();
    private static final Map<Integer, Long> HEARD = new HashMap<>();

    /** Someone else's act: theirs if it's one of these, else they've let go. */
    static void remote(int entity, int act) {
        int k = act - ACT_BASE + 1;
        if (k >= 1 && k <= 6) {
            REMOTE.put(entity, Mode.values()[k]);
            HEARD.put(entity, Clock.now());
        } else REMOTE.remove(entity);
        if (REMOTE.size() > 256) REMOTE.clear();
    }

    static Mode of(PlayerEntity p) {
        MinecraftClient mc = MinecraftClient.getInstance();
        if (mc.player != null && p.getId() == mc.player.getId()) return mode;
        Mode m = REMOTE.get(p.getId());
        if (m == null) return Mode.NONE;
        Long h = HEARD.get(p.getId());
        return h != null && Clock.now() - h < 4_000_000_000L ? m : Mode.NONE;
    }

    // ---- the body ----

    private static final Map<Integer, Double> FACE = new HashMap<>(), TH = new HashMap<>(), SWV = new HashMap<>();
    private static final Map<Integer, Float> STILL = new HashMap<>(), MOVE_W = new HashMap<>(), ONE = new HashMap<>(), FACE_YAW = new HashMap<>();
    private static final Map<Integer, Double> DIST = new HashMap<>(), MOVE_DIR = new HashMap<>(), ALONG_V = new HashMap<>(), ROPE_SP = new HashMap<>(), PHASE = new HashMap<>();
    private static final Map<Integer, Vec3d> LAST_P = new HashMap<>();
    private static final Map<Integer, Long> MOUNT_N = new HashMap<>(), CLIMB_N = new HashMap<>();
    private static final Map<Integer, Float> CLIMB_FACE = new HashMap<>(), ROPE_TURN = new HashMap<>(), LAT_W = new HashMap<>();
    private static final Map<Integer, Vec3d> LAT_P = new HashMap<>();
    private static final Map<Integer, Double> LAT_D = new HashMap<>(), LAT_DIR = new HashMap<>();
    private static final Map<Integer, Long> LAST_N = new HashMap<>();

    private static float smooth01(float x) {
        x = MathHelper.clamp(x, 0, 1);
        return x * x * (3 - 2 * x);
    }

    private static final Vector3f R_SHOULDER = new Vector3f(-5, 2, 0), L_SHOULDER = new Vector3f(5, 2, 0);

    private static void handTo(Pose out, boolean right, Vector3f target, Vector3f pole) {
        org.joml.Matrix4f inv = Animator.armFrame(out).invert();
        if (right) Animator.reach(out, Bone.RIGHT_ARM, Bone.RIGHT_FOREARM, R_SHOULDER, target, inv, 1, pole);
        else Animator.reach(out, Bone.LEFT_ARM, Bone.LEFT_FOREARM, L_SHOULDER, target, inv, 1, pole);
    }

    /** Climbing, hanging or on a rope: the body to it, eased from last frame's (never a snap). */
    static void pose(PlayerEntity p, float td, Pose out) {
        Mode m0 = of(p);
        int id = p.getId();
        if (m0 == Mode.NONE) {
            SHOWN.remove(id);
            SHOWN_N.remove(id);
            ENTER_FROM.remove(id);
            ENTER_MODE.remove(id);
            poseIn(p, td, out);
            return;
        }
        // On it, the body is ours from a still start: nothing of the run, the jump, the landing or a cling
        // underneath carries on (no limbs twitching through from them), eased in from how it came on.
        long nowE = Clock.now();
        if (ENTER_MODE.get(id) != m0 || !ENTER_FROM.containsKey(id)) {
            // From one hold to the next (hanging into the flip up, the flip onto standing on it): from the
            // body as it was last drawn, not from whatever's underneath.
            Pose drawn = SHOWN.get(id);
            ENTER_FROM.put(id, ENTER_MODE.get(id) != null && ENTER_MODE.get(id) != Mode.NONE && drawn != null ? drawn.copy() : out.copy());
            ENTER_N.put(id, nowE);
            ENTER_FROM_FLIP.put(id, ENTER_MODE.get(id) == Mode.MOUNT);
            ENTER_MODE.put(id, m0);
        }
        for (Bone b : Bone.values()) out.set(b, 0, 0, 0);
        out.offset[0] = out.offset[1] = out.offset[2] = 0;
        poseIn(p, td, out);
        // The head goes with the body on it (where you look turns the camera, not the neck): no snapping
        // round as you turn. Minecraft's own look is taken back out of it.
        float lookP = MathHelper.lerp(td, p.prevPitch, p.getPitch());
        float lookY = MathHelper.wrapDegrees(MathHelper.lerpAngleDegrees(td, p.prevHeadYaw, p.headYaw) - MathHelper.lerpAngleDegrees(td, p.prevBodyYaw, p.bodyYaw));
        float wantP = m0 == Mode.CLIMB ? -22 : m0 == Mode.HANG ? -10 : m0 == Mode.MOUNT ? 4 : m0 == Mode.SWING ? -6 : 14;
        out.set(Bone.HEAD, wantP - lookP, out.get(Bone.ROOT, Pose.YAW) + out.get(Bone.CHEST, Pose.YAW) - lookY, 0);
        // The limbs' solve can land on another way of reaching the same spot from one frame to the next
        // (a flip of the elbow or the knee): every limb eases there from where it was shown, the short
        // way round, so nothing ever jumps.
        long now = Clock.now();
        Long lastN = SHOWN_N.put(id, now);
        Pose prev = SHOWN.get(id);
        // (Just out of the flip: its last frames are written as a turned-over body, which eased angle by
        // angle would swing round the long way; the getting-on blend below takes it instead.)
        boolean fromFlip = ENTER_FROM_FLIP.getOrDefault(id, false) && (nowE - ENTER_N.getOrDefault(id, 0L)) / 1e9f < 0.55f;
        if (prev != null && lastN != null && m0 != Mode.MOUNT && !fromFlip) {
            float dt = MathHelper.clamp((now - lastN) / 1e9f, 0, 0.1f);
            float f = 1 - (float) Math.exp(-dt * 16);
            for (Bone b : SMOOTHED) for (int ax = 0; ax < 3; ax++) {
                // (Not the body's turn: that's relative to Minecraft's own, which moves on its own; eased,
                // it wobbled side to side.)
                if (b == Bone.ROOT && ax == Pose.YAW) continue;
                if (m0 == Mode.ROPE && (b == Bone.RIGHT_LEG || b == Bone.LEFT_LEG || b == Bone.RIGHT_SHIN || b == Bone.LEFT_SHIN)) continue;
                float was = prev.get(b, ax);
                out.set(b, ax, was + MathHelper.wrapDegrees(out.get(b, ax) - was) * f);
            }
            for (int a = 0; a < 3; a++) out.offset[a] = prev.offset[a] + (out.offset[a] - prev.offset[a]) * Math.min(1, f * 1.5f);
        }
        SHOWN.put(id, out.copy());
        if (SHOWN.size() > 128) SHOWN.clear();
        // Getting on (or from hanging to standing on it): from the body as it came, over a moment.
        float age = (nowE - ENTER_N.getOrDefault(id, 0L)) / 1e9f;
        Pose from = ENTER_FROM.get(id);
        // (Up off the climb onto it: a slower settle into the rope's stance, the arms going out for balance.)
        float enterFor = ENTER_FROM_FLIP.getOrDefault(id, false) ? 0.5f : 0.3f;
        if (from != null && age < enterFor) {
            float k = smooth01(age / enterFor);
            // Each bone as one rotation (a body coming in out of a flip or a twist blends round the short
            // way, not angle by angle through some other pose).
            for (Bone b : Bone.values()) {
                if (b == Bone.ROOT && !ENTER_FROM_FLIP.getOrDefault(id, false)) {
                    for (int ax = 0; ax < 3; ax++) {
                        float a0 = from.get(b, ax);
                        out.set(b, ax, a0 + MathHelper.wrapDegrees(out.get(b, ax) - a0) * k);
                    }
                    continue;
                }
                // (Out of a flip the body's turn can be written either of two ways: as one rotation.)
                float tp = out.get(b, Pose.PITCH), ty = out.get(b, Pose.YAW), tr = out.get(b, Pose.ROLL);
                out.set(b, from.get(b, Pose.PITCH), from.get(b, Pose.YAW), from.get(b, Pose.ROLL));
                Fluid.toward(out, b, k, tp, ty, tr);
            }
            for (int a = 0; a < 3; a++) out.offset[a] = MathHelper.lerp(k, from.offset[a], out.offset[a]);
        }
    }

    // ---- ladders (Minecraft's own climbing, drawn properly) ----

    /** The ladder a body is on (its block), or null. */
    static BlockPos ladderAt(PlayerEntity p) {
        World w = p.getWorld();
        BlockPos b = p.getBlockPos();
        for (int dy = 0; dy <= 1; dy++) if (Span.state(w, b.up(dy)).getBlock() instanceof net.minecraft.block.LadderBlock) return b.up(dy);
        return null;
    }

    /**
     * On a ladder: facing it, hands on the rails and feet on the rungs, each hand and the opposite foot
     * moving up together, one side then the other. Sliding down it (back held): hands loose round the
     * rails, feet out on them, dropping fast.
     */
    static void ladder(PlayerEntity p, float td, Pose out) {
        if (of(p) != Mode.NONE || !p.isClimbing() || p.isOnGround()) return;
        BlockPos lb = ladderAt(p);
        if (lb == null) return;
        BlockState st = p.getWorld().getBlockState(lb);
        Direction fd = st.get(net.minecraft.block.LadderBlock.FACING);
        Vec3d n = new Vec3d(fd.getOffsetX(), 0, fd.getOffsetZ()); // out from the wall
        Vec3d pos = p.getLerpedPos(td);
        float bodyYaw = MathHelper.lerpAngleDegrees(td, p.prevBodyYaw, p.bodyYaw);
        float face = (float) Math.toDegrees(Math.atan2(n.x, -n.z)); // facing into the wall
        Vec3d facing = Vec3d.fromPolar(0, face), right = new Vec3d(-facing.z, 0, facing.x);
        Vec3d c = new Vec3d(lb.getX() + 0.5, 0, lb.getZ() + 0.5).subtract(n.multiply(0.36));
        double vy = p.getY() - p.prevY;
        boolean sliding = vy < -0.2;
        out.set(Bone.ROOT, 2, MathHelper.wrapDegrees(face - bodyYaw), 0);
        out.set(Bone.CHEST, sliding ? 4 : 10, 0, 0);
        out.set(Bone.RIGHT_ARM, -150, 0, 10).set(Bone.LEFT_ARM, -150, 0, -10).set(Bone.RIGHT_FOREARM, 40, 0, 0).set(Bone.LEFT_FOREARM, 40, 0, 0);
        out.set(Bone.RIGHT_LEG, -35, 0, 6).set(Bone.LEFT_LEG, -35, 0, -6).set(Bone.RIGHT_SHIN, 60, 0, 0).set(Bone.LEFT_SHIN, 60, 0, 0);
        // The top of the ladder (and of the wall it's on): the hands hold the edge there, never the air above.
        BlockPos tb = lb;
        while (p.getWorld().getBlockState(tb.up()).getBlock() instanceof net.minecraft.block.LadderBlock) tb = tb.up();
        double topY = tb.getY() + 1;
        Vec3d rh, lh, rf, lf;
        if (!sliding) {
            double ph = pos.y / 0.5 * Math.PI;
            double sr = Math.sin(ph);
            rh = c.add(right.multiply(0.26)).add(0, pos.y + 1.72 + 0.13 * sr, 0);
            lh = c.add(right.multiply(-0.26)).add(0, pos.y + 1.72 - 0.13 * sr, 0);
            rf = c.add(n.multiply(0.06)).add(right.multiply(0.13)).add(0, pos.y + 0.28 - 0.13 * sr, 0);
            lf = c.add(n.multiply(0.06)).add(right.multiply(-0.13)).add(0, pos.y + 0.28 + 0.13 * sr, 0);
        } else {
            rh = c.add(right.multiply(0.31)).add(0, pos.y + 1.55, 0);
            lh = c.add(right.multiply(-0.31)).add(0, pos.y + 1.55, 0);
            rf = c.add(n.multiply(0.1)).add(right.multiply(0.31)).add(0, pos.y + 0.12, 0);
            lf = c.add(n.multiply(0.1)).add(right.multiply(-0.31)).add(0, pos.y + 0.12, 0);
        }
        Vec3d edge = c.subtract(n.multiply(0.2));
        if (rh.y > topY - 0.02) rh = new Vec3d(edge.x, topY + 0.02, edge.z).add(right.multiply(0.24));
        if (lh.y > topY - 0.02) lh = new Vec3d(edge.x, topY + 0.02, edge.z).add(right.multiply(-0.24));
        handTo(out, true, Animator.toModel(rh, pos, bodyYaw), new Vector3f(-1, 0.6f, 0.4f));
        handTo(out, false, Animator.toModel(lh, pos, bodyYaw), new Vector3f(1, 0.6f, 0.4f));
        org.joml.Matrix4f invRoot = Ragdoll.rootFrame(out).invert();
        Animator.stride(out, Bone.RIGHT_LEG, Bone.RIGHT_SHIN, new Vector3f(-1.9f, 12, 0), Animator.toModel(rf, pos, bodyYaw), invRoot);
        Animator.stride(out, Bone.LEFT_LEG, Bone.LEFT_SHIN, new Vector3f(1.9f, 12, 0), Animator.toModel(lf, pos, bodyYaw), invRoot);
        out.gait = false;
    }

    /** Where the hands hold (world), climbing or hanging, for anything posed after (a kick) to keep them there. */
    private static final Map<Integer, Vec3d[]> PINS = new HashMap<>();

    /**
     * Fighting while holding on: a strike drawn over the body moves the hips and the chest; the hands go
     * back onto the chain where they hold it (the swing kick hangs from them).
     */
    // ---- the climb trace (/kclimb): what the climb asked for against what was drawn, every frame ----

    static boolean trace;
    private static final StringBuilder TRACE = new StringBuilder();
    private static long traceStart, traceTick;
    private static double worstErr;
    private static String worstAt = "";

    static void traceFrame(PlayerEntity p, float td, Pose out) {
        MinecraftClient mc = MinecraftClient.getInstance();
        if (p != mc.player) return;
        Mode m = of(p);
        if (m == Mode.NONE) {
            if (worstErr > 0) {
                mc.player.sendMessage(net.minecraft.text.Text.literal(String.format("Climb trace: worst hand miss %.2f blocks (%s)", worstErr, worstAt)), false);
                worstErr = 0;
                flushTrace();
            }
            return;
        }
        long now = Clock.now();
        if (traceStart == 0) traceStart = now;
        if (TRACE.length() == 0)
            TRACE.append("t,mode,u,dropT,theta,feetX,feetY,feetZ,barX,barY,barZ,wantRX,wantRY,wantRZ,drawnRX,drawnRY,drawnRZ,wantLX,wantLY,wantLZ,drawnLX,drawnLY,drawnLZ,errR,errL,rootP,rootY,rootR,chestP,rArmP,rArmY,rArmR,rFore,lArmP,lArmY,lArmR,lFore,offX,offY,offZ,bodyYaw\n");
        Vec3d pos = p.getLerpedPos(td);
        Vec3d[] want = PINS.get(p.getId());
        Vec3d dr = Contact.joint(p.getId(), Ragdoll.RH), dl = Contact.joint(p.getId(), Ragdoll.LH);
        Vec3d wr = want != null ? want[0] : null, wl = want != null ? want[1] : null;
        double er = wr != null && dr != null ? wr.distanceTo(dr) : -1, el = wl != null && dl != null ? wl.distanceTo(dl) : -1;
        float u = m == Mode.MOUNT ? Math.min(1, (mountT + td) / MOUNT_TICKS) : m == Mode.OVER ? Math.min(1, (overT + td) / OVER_TICKS) : 0;
        Vec3d bar = m == Mode.MOUNT ? mountBar : pivot();
        String row = String.format(java.util.Locale.ROOT,
            "%.3f,%s,%.3f,%d,%.3f,%.3f,%.3f,%.3f,%.3f,%.3f,%.3f,%s,%s,%s,%s,%.3f,%.3f,%.1f,%.1f,%.1f,%.1f,%.1f,%.1f,%.1f,%.1f,%.1f,%.1f,%.1f,%.1f,%.2f,%.2f,%.2f,%.1f\n",
            (now - traceStart) / 1e9, m, u, dropT, theta, pos.x, pos.y, pos.z, bar.x, bar.y, bar.z,
            v3(wr), v3(dr), v3(wl), v3(dl), er, el,
            out.get(Bone.ROOT, Pose.PITCH), out.get(Bone.ROOT, Pose.YAW), out.get(Bone.ROOT, Pose.ROLL), out.get(Bone.CHEST, Pose.PITCH),
            out.get(Bone.RIGHT_ARM, Pose.PITCH), out.get(Bone.RIGHT_ARM, Pose.YAW), out.get(Bone.RIGHT_ARM, Pose.ROLL), out.get(Bone.RIGHT_FOREARM, Pose.PITCH),
            out.get(Bone.LEFT_ARM, Pose.PITCH), out.get(Bone.LEFT_ARM, Pose.YAW), out.get(Bone.LEFT_ARM, Pose.ROLL), out.get(Bone.LEFT_FOREARM, Pose.PITCH),
            out.offset[0], out.offset[1], out.offset[2], MathHelper.lerpAngleDegrees(td, p.prevBodyYaw, p.bodyYaw));
        TRACE.append(row);
        double worst = Math.max(er, el);
        if (worst > worstErr) {
            worstErr = worst;
            worstAt = String.format(java.util.Locale.ROOT, "%s at %.0f%% through", m, u * 100);
        }
        if (TRACE.length() > 2_000_000) flushTrace();
        // Markers, a few a second: green where the hands should be, red where they're drawn.
        if (p.age != traceTick && p.age % 2 == 0) {
            traceTick = p.age;
            var green = new net.minecraft.particle.DustParticleEffect(new org.joml.Vector3f(0.2f, 1f, 0.3f), 0.6f);
            var red = new net.minecraft.particle.DustParticleEffect(new org.joml.Vector3f(1f, 0.2f, 0.2f), 0.6f);
            for (Vec3d w : new Vec3d[] {wr, wl}) if (w != null) p.getWorld().addParticle(green, w.x, w.y, w.z, 0, 0, 0);
            for (Vec3d d : new Vec3d[] {dr, dl}) if (d != null) p.getWorld().addParticle(red, d.x, d.y, d.z, 0, 0, 0);
        }
    }

    private static String v3(Vec3d v) {
        return v == null ? ",," : String.format(java.util.Locale.ROOT, "%.3f,%.3f,%.3f", v.x, v.y, v.z);
    }

    static void flushTrace() {
        if (TRACE.length() == 0) return;
        try {
            java.nio.file.Path f = MinecraftClient.getInstance().runDirectory.toPath().resolve("kata-climb-trace.csv");
            boolean fresh = !java.nio.file.Files.exists(f);
            String text = TRACE.toString();
            if (!fresh && text.startsWith("t,mode")) text = text.substring(text.indexOf('\n') + 1);
            java.nio.file.Files.writeString(f, text, java.nio.charset.StandardCharsets.UTF_8,
                java.nio.file.StandardOpenOption.CREATE, java.nio.file.StandardOpenOption.APPEND);
        } catch (Exception ignored) {
        }
        TRACE.setLength(0);
    }

    /** The way each elbow points while pinned (right, left), for the last pass. */
    private static final Map<Integer, Vector3f[]> PIN_POLES = new HashMap<>();

    /**
     * Last of all (after the body's weight and the smoothing of joins have had their say): hands that hold
     * a chain are put exactly back on it, so nothing drawn over the climb ever lifts them off it.
     */
    static void pinHands(PlayerEntity p, float td, Pose out) {
        Mode m = of(p);
        if (m != Mode.HANG && m != Mode.MOUNT && m != Mode.SWING) return;
        Vec3d[] h = PINS.get(p.getId());
        if (h == null) return;
        Vector3f[] poles = PIN_POLES.getOrDefault(p.getId(), new Vector3f[] {new Vector3f(-1, 0, 0.3f), new Vector3f(1, 0, 0.3f)});
        Vec3d pos = p.getLerpedPos(td);
        float bodyYaw = MathHelper.lerpAngleDegrees(td, p.prevBodyYaw, p.bodyYaw);
        if (h[0] != null) handTo(out, true, Animator.toModel(h[0], pos, bodyYaw), poles[0]);
        if (h[1] != null) handTo(out, false, Animator.toModel(h[1], pos, bodyYaw), poles[1]);
    }

    /** How far down each one walking a line is put to stand on it (model pixels, eased), and when last. */
    private static final Map<Integer, float[]> STOOD = new HashMap<>();
    private static final Map<Integer, Long> STOOD_N = new HashMap<>();

    /**
     * On a line, whatever's drawn over the walk (squared up, a strike): stood on it by the lower foot, not a
     * little over it. (Not in a kick, nor in the bounds of a run, which leave it.)
     */
    static void pinFeet(PlayerEntity p, float td, Pose out) {
        int id = p.getId();
        BlockPos on = of(p) == Mode.ROPE ? under(p) : null;
        if (on == null) {
            STOOD.remove(id);
            return;
        }
        float[] s = STOOD.computeIfAbsent(id, k -> new float[1]);
        long now = Clock.now();
        Long was = STOOD_N.put(id, now);
        float dt = was == null ? 0 : MathHelper.clamp((now - was) / 1e9f, 0, 0.1f), want = 0;
        if (!Fight.kicking(p) && ROPE_SP.getOrDefault(id, 0.0) < 4.6) {
            Vector3f[] j = Ragdoll.joints(out);
            Vec3d pos = p.getLerpedPos(td);
            double low = Math.min(Ragdoll.toWorld(j[Ragdoll.RF], pos, 0).y, Ragdoll.toWorld(j[Ragdoll.LF], pos, 0).y);
            want = (float) MathHelper.clamp((low - top(p.getWorld(), on) + Span.dip(p, td)) * 17, 0, 6);
        }
        s[0] += (want - s[0]) * (1 - (float) Math.exp(-dt * 18));
        out.offset[1] += s[0];
    }

    static void repin(PlayerEntity p, float td, Pose out) {
        Mode m = of(p);
        if (m != Mode.HANG && m != Mode.CLIMB && m != Mode.MOUNT && m != Mode.SWING) {
            PINS.remove(p.getId());
            PIN_POLES.remove(p.getId());
            return;
        }
        Vec3d[] h = PINS.get(p.getId());
        if (h == null || Fight.strikeOf(p) == null) return;
        Vec3d pos = p.getLerpedPos(td);
        float bodyYaw = MathHelper.lerpAngleDegrees(td, p.prevBodyYaw, p.bodyYaw);
        // (On an upright one, the hand that strikes is off it: the other holds you there.)
        int hit = m == Mode.CLIMB ? Fight.strikeHand(p) : 0;
        if (h[0] != null && hit != 1) handTo(out, true, Animator.toModel(h[0], pos, bodyYaw), new Vector3f(-1, 0, 0.3f));
        if (h[1] != null && hit != -1) handTo(out, false, Animator.toModel(h[1], pos, bodyYaw), new Vector3f(1, 0, 0.3f));
    }

    /**
     * What a strike becomes on something held. On a rope: anything that would leave it (a hop, a flip, an
     * air move) is thrown from where you stand instead. Hanging: a swing kick, both feet. Climbing:
     * one hand holds, the other (or a leg) strikes. Getting up: nothing (the hands are busy).
     */
    static net.pglol.kata.Fighting.Move adapt(net.pglol.kata.Fighting.Move m) {
        if (m == null || mode == Mode.NONE) return m;
        if (mode == Mode.MOUNT || mode == Mode.OVER) return null;
        if (mode == Mode.HANG || mode == Mode.SWING) {
            net.pglol.kata.Fighting.Move best = null;
            for (var x : net.pglol.kata.Fighting.MOVES) {
                if (x.path() == net.pglol.kata.Fighting.Path.DROPKICK && (best == null || (x.heavy() == m.heavy() && best.heavy() != m.heavy()))) best = x;
            }
            if (best == null) for (var x : net.pglol.kata.Fighting.MOVES) if (x.path() == net.pglol.kata.Fighting.Path.FRONT_KICK) { best = x; break; }
            return best;
        }
        boolean leaves = net.pglol.kata.Fighting.hop(m) > 0 || net.pglol.kata.Fighting.flip(m) != 0 || m.from() == net.pglol.kata.Fighting.From.AIR || m.turns();
        if (!leaves) return m;
        for (var x : net.pglol.kata.Fighting.MOVES)
            if (x.heavy() == m.heavy() && x.leg() == m.leg() && x.from() != net.pglol.kata.Fighting.From.AIR && net.pglol.kata.Fighting.hop(x) <= 0 && net.pglol.kata.Fighting.flip(x) == 0 && !x.turns())
                return x;
        return null;
    }

    private static final Map<Integer, Pose> ENTER_FROM = new HashMap<>();
    private static final Map<Integer, Long> ENTER_N = new HashMap<>();
    private static final Map<Integer, Mode> ENTER_MODE = new HashMap<>();
    private static final Map<Integer, Boolean> ENTER_FROM_FLIP = new HashMap<>();

    private static final Map<Integer, Pose> SHOWN = new HashMap<>();
    private static final Map<Integer, Long> SHOWN_N = new HashMap<>();
    private static final Bone[] SMOOTHED = {Bone.ROOT, Bone.CHEST, Bone.RIGHT_LEG, Bone.LEFT_LEG, Bone.RIGHT_SHIN, Bone.LEFT_SHIN};

    /** Bone b part way (f) from prev to out, as one rotation (not angle by angle), written back as angles. */
    private static void ease(Pose out, Pose prev, Bone b, float f) {
        org.joml.Quaternionf qa = new org.joml.Quaternionf().rotationZYX(prev.rad(b, Pose.ROLL), prev.rad(b, Pose.YAW), prev.rad(b, Pose.PITCH));
        org.joml.Quaternionf qb = new org.joml.Quaternionf().rotationZYX(out.rad(b, Pose.ROLL), out.rad(b, Pose.YAW), out.rad(b, Pose.PITCH));
        if (qa.dot(qb) < 0) qb.mul(-1);
        Vector3f e = net.pglol.kata.rig.Turns.angles(new org.joml.Matrix3f().set(qa.slerp(qb, f)));
        out.set(b, (float) Math.toDegrees(e.x), (float) Math.toDegrees(e.y), (float) Math.toDegrees(e.z));
    }

    private static void poseIn(PlayerEntity p, float td, Pose out) {
        Mode m = of(p);
        if (m == Mode.NONE && LAST_N.remove(p.getId()) != null) {
            LAST_P.remove(p.getId());
            MOVE_W.remove(p.getId());
            ROPE_SP.remove(p.getId());
            PHASE.remove(p.getId());
        }
        if (m != Mode.MOUNT && m != Mode.OVER) MOUNT_N.remove(p.getId());
        if (m != Mode.HANG) THEIRS.remove(p.getId());
        if (m != Mode.CLIMB) {
            CLIMB_FACE.remove(p.getId());
            CLIMB_N.remove(p.getId());
        }
        if (m != Mode.HANG && m != Mode.ROPE && m != Mode.MOUNT && m != Mode.SWING && FACE.remove(p.getId()) != null) {
            ONE.remove(p.getId());
            FACE_YAW.remove(p.getId());
            TH.remove(p.getId());
            SWV.remove(p.getId());
            STILL.remove(p.getId());
            LAST_P.remove(p.getId());
        }
        if (m == Mode.NONE) return;
        World w = p.getWorld();
        Vec3d pos = p.getLerpedPos(td);
        float bodyYaw = MathHelper.lerpAngleDegrees(td, p.prevBodyYaw, p.bodyYaw);
        float t = (Clock.now() % 62_831_853_000L) / 1e9f;
        boolean local = p == MinecraftClient.getInstance().player;
        switch (m) {
            case CLIMB -> {
                // Find what they're on (the nearest column at the hands).
                BlockPos col = local ? at : nearest(w, pos, true);
                if (col == null) return;
                Vec3d c = new Vec3d(cx(w, col), 0, cz(w, col));
                Vec3d out_ = local ? prevSide.lerp(side, td) : new Vec3d(pos.x - c.x, 0, pos.z - c.z);
                if (out_.lengthSquared() < 1e-4) return;
                out_ = out_.normalize();
                // Turned to face it from however the body came at it (eased, never snapped round).
                boolean hitting = Fight.strikeOf(p) != null;
                float faceWant = hitting ? MathHelper.lerpAngleDegrees(td, p.prevHeadYaw, p.headYaw) : (float) Math.toDegrees(Math.atan2(out_.x, -out_.z));
                long nowC = Clock.now();
                Long lastC = CLIMB_N.put(p.getId(), nowC);
                float dtC = lastC == null ? 0 : MathHelper.clamp((nowC - lastC) / 1e9f, 0, 0.1f);
                float face = CLIMB_FACE.getOrDefault(p.getId(), bodyYaw);
                face += MathHelper.wrapDegrees(faceWant - face) * Math.min(1, dtC * (hitting ? 26 : local ? 40 : 12));
                CLIMB_FACE.put(p.getId(), face);
                out.set(Bone.ROOT, -4, MathHelper.wrapDegrees(face - bodyYaw), 0);
                out.set(Bone.CHEST, 10, 0, 0).set(Bone.HEAD, -20, 0, 0);
                Vec3d right = new Vec3d(out_.z, 0, -out_.x); // your right, facing it
                BlockState cs = Span.state(w, col);
                boolean lat = !single(cs);
                // Across a wall of bars or fence: the hands and feet go where the body is along it (not
                // back on the post it last passed).
                if (lat) c = c.add(right.multiply((pos.x - c.x) * right.x + (pos.z - c.z) * right.z));
                double spread = lat ? 0.24 : 0.05, hx = lat ? 0.06 : 0.09, fx = lat ? 0.08 : 0.13, fs = lat ? 0.18 : 0.08;
                // Where the hands hold and the feet press (world heights).
                double yr, yl, yf;
                boolean bulgeR = false, bulgeL = false;
                double bulge = 0;
                if (local) {
                    yr = gripR;
                    yl = gripL;
                    yf = pos.y + 0.3;
                    if (hopT >= 0) {
                        float u = Math.min(1, hopT);
                        // The moving hand: up, it reaches during the first part; down, it follows at the end.
                        float hk = hopDir > 0 ? MathHelper.clamp(u / REACH, 0, 1) : MathHelper.clamp((u - 0.55f) / 0.45f, 0, 1);
                        hk = hk * hk * (3 - 2 * hk);
                        double hy = MathHelper.lerp(hk, reachFrom, reachTo);
                        bulge = Math.sin(hk * Math.PI) * 0.1;
                        if (hopRight) {
                            yr = hy;
                            bulgeR = true;
                        } else {
                            yl = hy;
                            bulgeL = true;
                        }
                        // The feet: up, they come up under you while you reach and stay planted as you rise
                        // (the legs driving straight); down, they stay as you drop and follow after.
                        if (hopDir > 0) yf = u < REACH ? hopY0 + 0.3 + hopDist * (u / REACH) * 0.9 : hopY0 + 0.3 + hopDist * 0.9;
                        else yf = u < 0.55f ? hopY0 + 0.3 : MathHelper.lerp((u - 0.55f) / 0.45f, hopY0 + 0.3, hopY0 + 0.3 - HOP);
                    }
                } else {
                    // Someone else: holds on a ladder of heights, hand over hand as they go.
                    double hi = Math.floor((pos.y + 1.95) / HOP) * HOP;
                    boolean even = Math.floorMod((int) Math.round(hi / HOP), 2) == 0;
                    // (The hand that's next goes up past the other over the first of each hold, not all at once.)
                    float hk = smooth01((float) ((pos.y + 1.95 - hi) / HOP) / 0.6f);
                    double up = MathHelper.lerp(hk, hi - 2 * HOP, hi);
                    yr = even ? up : hi - HOP;
                    yl = even ? hi - HOP : up;
                    if (even) bulgeR = true;
                    else bulgeL = true;
                    bulge = Math.sin(hk * Math.PI) * 0.1;
                    yf = pos.y + 0.3;
                }
                // Across a wall of bars: hand over hand and foot over foot the way you go, the leading hand
                // reaching out and over to the next hold as the trailing one comes in after it.
                double shR = 0, shL = 0, upR = 0, upL = 0;
                if (lat) {
                    int idc = p.getId();
                    Vec3d lp = LAT_P.get(idc);
                    LAT_P.put(idc, pos);
                    double movedA = lp == null ? 0 : (pos.x - lp.x) * right.x + (pos.z - lp.z) * right.z;
                    if (Math.abs(movedA) > 0.5) movedA = 0;
                    double acrossD = LAT_D.getOrDefault(idc, 0.0) + Math.abs(movedA);
                    LAT_D.put(idc, acrossD);
                    float lw = LAT_W.getOrDefault(idc, 0f);
                    lw += ((Math.abs(movedA) > 0.002 ? 1 : 0) - lw) * Math.min(1, dtC * 8);
                    LAT_W.put(idc, lw);
                    if (Math.abs(movedA) > 0.002) LAT_DIR.put(idc, Math.signum(movedA));
                    double dirA = LAT_DIR.getOrDefault(idc, 1.0);
                    double phA = acrossD / 0.36 * Math.PI;
                    shR = dirA * 0.13 * Math.sin(phA) * lw;
                    shL = dirA * 0.13 * Math.sin(phA + Math.PI) * lw;
                    upR = 0.09 * Math.max(0, Math.cos(phA)) * lw;
                    upL = 0.09 * Math.max(0, -Math.cos(phA)) * lw;
                }
                Vec3d rh = c.add(out_.multiply(hx + (bulgeR ? bulge : 0))).add(right.multiply(spread + shR)).add(0, yr + upR, 0);
                Vec3d lh = c.add(out_.multiply(hx + (bulgeL ? bulge : 0))).add(right.multiply(-spread + shL)).add(0, yl + upL, 0);
                if (local && orbitFree() != 0) {
                    // One hand on, swinging round it: the other arm flung out to the side for balance.
                    if (orbitFree() > 0) rh = c.add(out_.multiply(0.3)).add(right.multiply(0.62)).add(0, yr - 0.55, 0);
                    else lh = c.add(out_.multiply(0.3)).add(right.multiply(-0.62)).add(0, yl - 0.55, 0);
                }
                if (lat) {
                    // Only on bar that's there: at the end of a run, a gap or a corner, a hand comes in.
                    Vec3d mid = c.add(out_.multiply(hx));
                    rh = onBars(w, rh, out_, mid.add(0, rh.y, 0));
                    lh = onBars(w, lh, out_, mid.add(0, lh.y, 0));
                }
                out.set(Bone.RIGHT_ARM, -160, 0, 8).set(Bone.LEFT_ARM, -160, 0, -8).set(Bone.RIGHT_FOREARM, 30, 0, 0).set(Bone.LEFT_FOREARM, 30, 0, 0);
                handTo(out, true, Animator.toModel(rh, pos, bodyYaw), new Vector3f(-1, 0.5f, 0.5f));
                handTo(out, false, Animator.toModel(lh, pos, bodyYaw), new Vector3f(1, 0.5f, 0.5f));
                PINS.put(p.getId(), new Vec3d[] {rh, lh});
                // The feet pressed to it, the knees out to the sides.
                out.set(Bone.RIGHT_LEG, -40, 0, 8).set(Bone.LEFT_LEG, -40, 0, -8).set(Bone.RIGHT_SHIN, 60, 0, 0).set(Bone.LEFT_SHIN, 60, 0, 0);
                org.joml.Matrix4f invRoot = Ragdoll.rootFrame(out).invert();
                Vec3d rf = c.add(out_.multiply(fx)).add(right.multiply(fs + shL)).add(0, yf + upL, 0), lf = c.add(out_.multiply(fx)).add(right.multiply(-fs + shR)).add(0, yf + (lat ? 0.25 : 0.12) + upR, 0);
                if (lat) {
                    Vec3d mid = c.add(out_.multiply(fx));
                    rf = onBars(w, rf, out_, mid.add(0, rf.y, 0));
                    lf = onBars(w, lf, out_, mid.add(0, lf.y, 0));
                }
                Animator.stride(out, Bone.RIGHT_LEG, Bone.RIGHT_SHIN, new Vector3f(-1.9f, 12, 0), Animator.toModel(rf, pos, bodyYaw), invRoot);
                Animator.stride(out, Bone.LEFT_LEG, Bone.LEFT_SHIN, new Vector3f(1.9f, 12, 0), Animator.toModel(lf, pos, bodyYaw), invRoot);
                out.gait = false;
            }
            case SWING -> swingPose(p, td, out, pos, bodyYaw);
            case HANG -> {
                BlockPos ln = lineOf(p);
                if (ln == null) return;
                Direction.Axis a = local ? axis : axisOf(Span.state(w, ln));
                if (a == Direction.Axis.Y) return;
                Vec3d n = perp(a), u = unit(a);
                double ly = ln.getY() + 0.5;
                Vec3d onLine = new Vec3d(ln.getX() + 0.5, ly, ln.getZ() + 0.5);
                onLine = onLine.add(u.multiply(coord(pos, a) - coord(onLine, a)));
                int id = p.getId();
                long nowN = Clock.now();
                Long lastN = LAST_N.get(id);
                float dt = lastN == null ? 0 : MathHelper.clamp((nowN - lastN) / 1e9f, 0, 0.1f);
                LAST_N.put(id, nowN);
                // Facing wherever they look (across it, or along it, or round the other way): the body turns
                // on its hands, never a snap.
                float lookYaw = MathHelper.lerpAngleDegrees(td, p.prevHeadYaw, p.headYaw);
                double look = Vec3d.fromPolar(0, lookYaw).dotProduct(n);
                FACE.put(id, look >= 0 ? 1.0 : -1.0);
                float targetFace = lookYaw;
                // From the way the body was facing as it came on (never snapped round to it).
                float face = FACE_YAW.getOrDefault(id, bodyYaw);
                face += MathHelper.wrapDegrees(targetFace - face) * Math.min(1, dt * 7);
                FACE_YAW.put(id, face);
                Vec3d facing = Vec3d.fromPolar(0, face), rightV = new Vec3d(-facing.z, 0, facing.x);
                // On a chain that gives, the hands are down where it's bent to.
                if (Span.at(w, ln) != null) {
                    Vec3d hung = pos.subtract(onLine);
                    double far = hung.length();
                    if (far > HANG_R) onLine = onLine.add(hung.multiply((far - HANG_R) / far));
                }
                // The swing's angle from where they are under it (forward is the way they face), smoothed.
                Vec3d d = pos.subtract(onLine);
                double thNow = Math.atan2(d.dotProduct(facing), Math.max(0.2, -d.y));
                double th = TH.getOrDefault(id, thNow);
                th += (thNow - th) * Math.min(1, dt * 16);
                double thV = dt > 0 ? (th - TH.getOrDefault(id, th)) / dt : 0;
                TH.put(id, th);
                double swV = SWV.getOrDefault(id, 0.0);
                swV += (thV - swV) * Math.min(1, dt * 6);
                SWV.put(id, swV);
                // Hanging still a while: one hand lets go, the body turning a little on the other arm.
                Vec3d lastP = LAST_P.get(id);
                float still = STILL.getOrDefault(id, 0f);
                still = lastP != null && lastP.squaredDistanceTo(pos) < 0.00004 ? still + dt : 0;
                STILL.put(id, still);
                LAST_P.put(id, pos);
                // One-handed after a while still; the free hand comes back up to the line as smoothly when they move.
                // (Your own: any key pressed and the hand's already on its way back up.)
                boolean keys = local && MinecraftClient.getInstance().player != null
                    && (Math.abs(MinecraftClient.getInstance().player.input.movementSideways) > 0.1f || Math.abs(MinecraftClient.getInstance().player.input.movementForward) > 0.1f);
                if (keys) still = 0;
                float oneWant = still > 2.5f ? 1 : 0, oneWas = ONE.getOrDefault(id, 0f);
                float one = oneWas + (oneWant - oneWas) * Math.min(1, dt * (oneWant > oneWas ? 1.8f : 14f));
                ONE.put(id, one);
                one = smooth01(one);
                // The whole body hangs along the swing from the hands (leaned with it about the feet, the
                // hands kept on the line), the legs trailing a beat behind it.
                float thDeg = (float) Math.toDegrees(th);
                // One-handed, the body hangs off the side of the hand still on it (tipped towards it, turned
                // a little), and comes back square as the other hand takes hold again.
                // The body hangs on the line from its hands: its length from the feet up to the line,
                // whichever way it faces.
                Vector3f upM = Animator.toModel(onLine, pos, bodyYaw).sub(Animator.toModel(pos, pos, bodyYaw));
                if (upM.lengthSquared() < 1e-4f) upM.set(0, -1, 0);
                // Never hung upside down: with the chain at or below the shoulders (coming down onto it from
                // standing on it, its hands going for it at the feet) the body stays the right way up.
                upM.normalize();
                float upright = MathHelper.clamp((upM.y + 0.35f) / 0.65f, 0, 1);
                if (upright > 0) upM.lerp(new Vector3f(0, -1, 0), upright);
                org.joml.Quaternionf hangQ = new org.joml.Quaternionf().rotationTo(new Vector3f(0, -1, 0), upM.normalize())
                    // Facing along it: turned a little off it so the leading shoulder is under the leading hand.
                    .mul(new org.joml.Quaternionf().rotationY((float) Math.toRadians(MathHelper.wrapDegrees(face - bodyYaw) + 14 * one
                        - 28 * (float) (Vec3d.fromPolar(0, face).dotProduct(u) * Vec3d.fromPolar(0, face).dotProduct(u)))))
                    .mul(new org.joml.Quaternionf().rotationZ((float) Math.toRadians(10 * one)));
                out.set(Bone.ROOT, -thDeg, MathHelper.wrapDegrees(face - bodyYaw) + 14 * one, 10 * one);
                Fluid.write(out, Bone.ROOT, hangQ, -thDeg, MathHelper.wrapDegrees(face - bodyYaw) + 14 * one, 10 * one);
                out.set(Bone.CHEST, 0, 0, 0).set(Bone.HEAD, -14 + 6 * one, 0, 0);
                // The legs hang together, straight, a beat behind the swing.
                float trail = (float) MathHelper.clamp(swV * 9, -22, 22);
                float idle = MathHelper.sin(t * 1.4f) * 2 * one;
                out.set(Bone.RIGHT_LEG, trail + 2 + idle, 0, 1).set(Bone.RIGHT_SHIN, 6 + Math.abs(trail) * 0.3f, 0, 0);
                out.set(Bone.LEFT_LEG, trail + 1 + idle, 0, -1).set(Bone.LEFT_SHIN, 7 + Math.abs(trail) * 0.3f, 0, 0);
                // Going at it: the legs driven on out ahead through the bottom, folded up behind coming back.
                float kS = (float) MathHelper.clamp(swV * 0.6, -1, 1) * (1 - MOVE_W.getOrDefault(id, 0f)), go = Math.max(0, kS - 0.15f) / 0.85f, ret = Math.max(0, -kS - 0.15f) / 0.85f;
                if (go > 0 || ret > 0) {
                    float g2 = Math.max(go, ret);
                    out.set(Bone.CHEST, -12 * go + 14 * ret, 0, 0);
                    out.set(Bone.RIGHT_LEG, MathHelper.lerp(g2, out.get(Bone.RIGHT_LEG, Pose.PITCH), go > 0 ? -70 : 26), 0, 3).set(Bone.RIGHT_SHIN, MathHelper.lerp(g2, out.get(Bone.RIGHT_SHIN, Pose.PITCH), go > 0 ? 12 : 66), 0, 0);
                    out.set(Bone.LEFT_LEG, MathHelper.lerp(g2, out.get(Bone.LEFT_LEG, Pose.PITCH), go > 0 ? -46 : 10), 0, -3).set(Bone.LEFT_SHIN, MathHelper.lerp(g2, out.get(Bone.LEFT_SHIN, Pose.PITCH), go > 0 ? 26 : 46), 0, 0);
                }
                out.set(Bone.RIGHT_ARM, -175, 0, 6).set(Bone.LEFT_ARM, -175, 0, -6);
                // Hand over hand along it: each hand in turn lifts off and reaches on ahead, the other
                // catching up past it, the body rocking under whichever hand is holding.
                // Shuffling along it, judged from its speed along the line smoothed over a moment (for
                // someone else, their position comes in steps: a step isn't a shuffle).
                double moved = lastP == null ? 0 : (pos.x - lastP.x) * u.x + (pos.z - lastP.z) * u.z;
                double spd = ALONG_V.getOrDefault(id, 0.0);
                if (dt > 0) spd += (moved / dt - spd) * Math.min(1, dt * 5);
                ALONG_V.put(id, spd);
                boolean shuffling = Math.abs(spd) > 0.6;
                double dist = DIST.getOrDefault(id, 0.0) + (shuffling ? Math.abs(moved) / (1 + MathHelper.clamp((Math.abs(spd) - 2.8) / 2.5, 0, 1.8)) : 0); // (thrown along it: long reaches, not quick ones)
                DIST.put(id, dist);
                float mw = MOVE_W.getOrDefault(id, 0f);
                mw += ((shuffling ? 1 : 0) - mw) * Math.min(1, dt * 6);
                MOVE_W.put(id, mw);
                if (shuffling) MOVE_DIR.put(id, Math.signum(spd));
                double dirU = MOVE_DIR.getOrDefault(id, 1.0);
                double ph = dist / 0.5 * Math.PI;
                double sR = Math.sin(ph), sL = Math.sin(ph + Math.PI);
                double across = rightV.dotProduct(u); // which way along the line your right hand is (passing 0 mid-turn)
                // Facing along it: one hand ahead of the other (the right leading), as on monkey bars.
                double fa = facing.dotProduct(u);
                Vec3d rh = onLine.add(u.multiply(0.33 * across * (1 - 0.15f * one) + 0.17 * fa)).add(u.multiply(dirU * 0.28 * sR * mw)).add(0, 0.15 * Math.max(0, Math.cos(ph)) * mw, 0);
                Vec3d lh = onLine.add(u.multiply(-0.33 * across - 0.17 * fa)).add(u.multiply(dirU * 0.28 * sL * mw)).add(0, 0.15 * Math.max(0, -Math.cos(ph)) * mw, 0);
                // Swinging from hand to hand: the body rocks under whichever hand holds, twisting into the
                // reach, and the legs swing along under it a beat behind (out on the reach, back as it lands).
                out.set(Bone.ROOT, Pose.ROLL, out.get(Bone.ROOT, Pose.ROLL) + (float) (sR * 10 * mw));
                out.set(Bone.ROOT, Pose.YAW, out.get(Bone.ROOT, Pose.YAW) + (float) (Math.cos(ph) * 9 * mw));
                out.set(Bone.CHEST, Pose.YAW, (float) (-Math.cos(ph) * 7 * mw));
                double legSw = Math.sin(ph - 0.9) * mw;
                float lp = (float) (legSw * 22 * fa * dirU), lr = (float) (legSw * 16 * across * dirU);
                out.set(Bone.RIGHT_LEG, out.get(Bone.RIGHT_LEG, Pose.PITCH) - lp, 0, out.get(Bone.RIGHT_LEG, Pose.ROLL) + lr);
                out.set(Bone.LEFT_LEG, out.get(Bone.LEFT_LEG, Pose.PITCH) - lp * 0.85f, 0, out.get(Bone.LEFT_LEG, Pose.ROLL) + lr);
                out.set(Bone.RIGHT_SHIN, Pose.PITCH, out.get(Bone.RIGHT_SHIN, Pose.PITCH) + (float) (Math.max(0, Math.sin(ph)) * 24 * mw));
                out.set(Bone.LEFT_SHIN, Pose.PITCH, out.get(Bone.LEFT_SHIN, Pose.PITCH) + (float) (Math.max(0, -Math.sin(ph)) * 24 * mw));
                handTo(out, true, Animator.toModel(rh, pos, bodyYaw), new Vector3f(-1, 0, 0.3f));
                handTo(out, false, Animator.toModel(lh, pos, bodyYaw), new Vector3f(1, 0, 0.3f));
                PINS.put(p.getId(), new Vec3d[] {one > 0.5f ? null : rh, one > 0.5f ? null : lh});
                if (one > 0) {
                    // The free arm hangs loose at the side.
                    out.set(Bone.LEFT_ARM, MathHelper.lerp(one, out.get(Bone.LEFT_ARM, Pose.PITCH), 6 + idle), MathHelper.lerp(one, out.get(Bone.LEFT_ARM, Pose.YAW), 0), MathHelper.lerp(one, out.get(Bone.LEFT_ARM, Pose.ROLL), -12));
                    out.set(Bone.LEFT_FOREARM, Pose.PITCH, MathHelper.lerp(one, out.get(Bone.LEFT_FOREARM, Pose.PITCH), 14));
                }
                out.gait = false;
            }
            case MOUNT -> {
                // Up from hanging onto the top: hands on it, pulled up until the chest is at it, then
                // the chest pressed over it, the arms straightening down onto it and a knee brought up
                // to put the foot on it.
                int id = p.getId();
                long nowN = Clock.now();
                Long st = MOUNT_N.get(id);
                if (st == null) MOUNT_N.put(id, st = nowN);
                float u = local ? Math.min(1, (mountT + td) / MOUNT_TICKS) : MathHelper.clamp((nowN - st) / 1e9f / (MOUNT_TICKS / 20f), 0, 1);
                BlockPos ln = local ? at : null;
                Direction.Axis a = local ? axis : null;
                if (!local) {
                    // Theirs: the line they're going up onto, under their chest or at their hands.
                    double bd = 99;
                    BlockPos.Mutable mm = new BlockPos.Mutable();
                    for (int dx = -1; dx <= 1; dx++) for (int dz = -1; dz <= 1; dz++) for (int dy = -1; dy <= 2; dy++) {
                        mm.set(MathHelper.floor(pos.x) + dx, MathHelper.floor(pos.y) + dy, MathHelper.floor(pos.z) + dz);
                        BlockState bs = Span.state(w, mm);
                        if (!grip(bs) || axisOf(bs) == Direction.Axis.Y) continue;
                        Direction.Axis ax = axisOf(bs);
                        double d = Math.abs(ax == Direction.Axis.X ? mm.getZ() + 0.5 - pos.z : mm.getX() + 0.5 - pos.x) + Math.abs(dx) * 0.01 + Math.abs(dz) * 0.01;
                        if (d < bd) { bd = d; ln = mm.toImmutable(); a = ax; }
                    }
                }
                if (ln == null || a == null) return;
                Vec3d n = perp(a), uu = unit(a);
                double ly = ln.getY() + 0.5;
                Vec3d onLine = new Vec3d(ln.getX() + 0.5, ly, ln.getZ() + 0.5);
                onLine = onLine.add(uu.multiply(coord(pos, a) - coord(onLine, a)));
                double fs = local ? mountFace : FACE.getOrDefault(id, Vec3d.fromPolar(0, p.getYaw()).dotProduct(n) >= 0 ? 1.0 : -1.0);
                FACE.put(id, fs);
                float face = (float) Math.toDegrees(Math.atan2(-n.x * fs, n.z * fs));
                FACE_YAW.put(id, face);
                Vec3d facing = Vec3d.fromPolar(0, face), rightV = new Vec3d(-facing.z, 0, facing.x);
                // The muscle-up, hands on it all the way (see mountHips).
                float pa = smooth01(u / PULL_END), pb = smooth01((u - PULL_END) / (OVER_END - PULL_END));
                float pc = smooth01((u - OVER_END) / (PRESS_END - OVER_END)), pd = smooth01((u - PRESS_END) / (SQUAT_END - PRESS_END));
                float standK = smooth01((u - SQUAT_END) / (1 - SQUAT_END));
                float turn = 0;
                float yawRel = MathHelper.wrapDegrees(face - bodyYaw);
                // Each phase from the last: (legs, chest, hips' tilt, head).
                float rl = MathHelper.lerp(pa, -8, -22), rs = MathHelper.lerp(pa, 10, 32), ll = rl, ls = rs;
                float chest = MathHelper.lerp(pa, 0, 10), rootP = 0, head = MathHelper.lerp(pa, -10, -16);
                // Over it: the legs kick back a little (the kip that gets the chest over), leaning in over it.
                rl = MathHelper.lerp(pb, rl, 18); rs = MathHelper.lerp(pb, rs, 30); ll = MathHelper.lerp(pb, ll, 14); ls = MathHelper.lerp(pb, ls, 26);
                chest = MathHelper.lerp(pb, chest, 26); rootP = MathHelper.lerp(pb, rootP, 8); head = MathHelper.lerp(pb, head, 6);
                // Pressed up: straight arms, the body upright over the hands, legs hanging.
                rl = MathHelper.lerp(pc, rl, 4); rs = MathHelper.lerp(pc, rs, 6); ll = MathHelper.lerp(pc, ll, 2); ls = MathHelper.lerp(pc, ls, 8);
                chest = MathHelper.lerp(pc, chest, 18); rootP = MathHelper.lerp(pc, rootP, 6); head = MathHelper.lerp(pc, head, 0);
                // Both knees tucked up together and the feet set on it behind the hands (one move, no
                // stepping), leaning over them.
                rl = MathHelper.lerp(pd, rl, -112); rs = MathHelper.lerp(pd, rs, 128); ll = MathHelper.lerp(pd, ll, -106); ls = MathHelper.lerp(pd, ls, 124);
                chest = MathHelper.lerp(pd, chest, 40); rootP = MathHelper.lerp(pd, rootP, 22); head = MathHelper.lerp(pd, head, -6);
                out.set(Bone.ROOT, rootP, yawRel, 0);
                out.set(Bone.CHEST, chest, 0, 0);
                out.set(Bone.HEAD, head, 0, 0);
                out.set(Bone.RIGHT_LEG, rl, 0, 4).set(Bone.LEFT_LEG, ll, 0, -4);
                out.set(Bone.RIGHT_SHIN, rs, 0, 0).set(Bone.LEFT_SHIN, ls, 0, 0);
                // Rising onto that foot: the other leg comes up and plants beside it, both knees still bent,
                // the body coming upright over them. (Not the rope stance yet: that's the rope's own, once
                // the climb is over.)
                if (standK > 0) {
                    out.set(Bone.ROOT, Pose.PITCH, MathHelper.lerp(standK, rootP, 6));
                    out.set(Bone.RIGHT_LEG, MathHelper.lerp(standK, rl, -32), 0, 3);
                    out.set(Bone.RIGHT_SHIN, MathHelper.lerp(standK, rs, 52), 0, 0);
                    out.set(Bone.LEFT_LEG, MathHelper.lerp(standK, ll, -30), 0, -3);
                    out.set(Bone.LEFT_SHIN, MathHelper.lerp(standK, ls, 50), 0, 0);
                    out.set(Bone.CHEST, Pose.PITCH, MathHelper.lerp(standK, chest, 16));
                    out.set(Bone.HEAD, Pose.PITCH, MathHelper.lerp(standK, head, 4));
                    out.offset[1] += 2.2f * standK; // still low on bent knees
                }
                // The hands never leave it until the feet are under you on it: they stay exactly where they
                // hold, and the whole body goes round them.
                double across = rightV.dotProduct(uu);
                Vec3d rh = onLine.add(uu.multiply(0.3 * across)), lh = onLine.add(uu.multiply(-0.3 * across));
                // (Let go only once both feet are on it and the body's coming up: the last of the rise.)
                float grip = 1 - smooth01((u - (SQUAT_END + 0.01f)) / 0.07f);
                // (Elbows out behind on the pull, turning round over the top of the hands for the support:
                // eased round, never flipped.)
                // (Elbows out to the sides hanging, down under the hands on the pull, back behind on top of it.)
                Vector3f poleR = new Vector3f(-1, 0, 0.3f).lerp(new Vector3f(-0.4f, 1, 0.4f), pa).lerp(new Vector3f(-0.25f, 0.3f, 1), pb);
                Vector3f poleL = new Vector3f(1, 0, 0.3f).lerp(new Vector3f(0.4f, 1, 0.4f), pa).lerp(new Vector3f(0.25f, 0.3f, 1), pb);
                if (grip > 0) {
                    handTo(out, true, Animator.toModel(rh, pos, bodyYaw), poleR);
                    handTo(out, false, Animator.toModel(lh, pos, bodyYaw), poleL);
                }
                PINS.put(id, grip > 0.5f ? new Vec3d[] {rh, lh} : new Vec3d[] {null, null});
                PIN_POLES.put(id, new Vector3f[] {poleR, poleL});
                // Let go as you come up: the hands come off it in close to the body (the arms go out for
                // balance only once you're standing on it, in the rope's own pose).
                float off = 1 - grip;
                if (off > 0) {
                    Fluid.toward(out, Bone.RIGHT_ARM, off, -24, 0, 16);
                    Fluid.toward(out, Bone.LEFT_ARM, off, -24, 0, -16);
                    Fluid.toward(out, Bone.RIGHT_FOREARM, off, 30, 0, 0);
                    Fluid.toward(out, Bone.LEFT_FOREARM, off, 30, 0, 0);
                }
                out.gait = false;
            }
            case OVER -> {
                // Over the top of bars: both hands onto the top, the body pressed up over them, the legs
                // swung through to one side, and down onto the feet on the far side.
                int id = p.getId();
                long nowN = Clock.now();
                Long st = MOUNT_N.get(id);
                if (st == null) MOUNT_N.put(id, st = nowN);
                float u = local ? Math.min(1, (overT + td) / OVER_TICKS) : MathHelper.clamp((nowN - st) / 1e9f / (OVER_TICKS / 20f), 0, 1);
                Vec3d sd = local ? overSide : Vec3d.fromPolar(0, bodyYaw).multiply(-1);
                float face = (float) Math.toDegrees(Math.atan2(sd.x, -sd.z));
                float yawRel = MathHelper.wrapDegrees(face - bodyYaw);
                Pose shape = Presets.VAULT.copy();
                if (local && !overRight) shape = Animator.mirror(shape);
                Pose open = new Pose();
                open.set(Bone.RIGHT_LEG, -24, 0, 2).set(Bone.LEFT_LEG, -10, 0, -2).set(Bone.RIGHT_SHIN, 30, 0, 0).set(Bone.LEFT_SHIN, 20, 0, 0);
                open.set(Bone.RIGHT_ARM, -30, 0, 20).set(Bone.LEFT_ARM, -20, 0, -20).set(Bone.CHEST, 10, 0, 0);
                Pose w0 = u < 0.3f ? Pose.lerp(Presets.climb(0), shape, smooth01(u / 0.3f))
                    : u < 0.7f ? shape : Pose.lerp(shape, open, smooth01((u - 0.7f) / 0.3f));
                for (Bone b : Bone.values()) for (int ax = 0; ax < 3; ax++) out.set(b, ax, w0.get(b, ax));
                out.set(Bone.ROOT, Pose.YAW, out.get(Bone.ROOT, Pose.YAW) + yawRel);
                // Hands on the top of the bars until the body is over.
                if (local && u < 0.62f) {
                    Vec3d c = new Vec3d(cx(w, at), overTop, cz(w, at));
                    Vec3d r = new Vec3d(-sd.z, 0, sd.x);
                    handTo(out, true, Animator.toModel(c.add(r.multiply(-0.22)), pos, bodyYaw), new Vector3f(-1, 0, 0.3f));
                    handTo(out, false, Animator.toModel(c.add(r.multiply(0.22)), pos, bodyYaw), new Vector3f(1, 0, 0.3f));
                }
                out.gait = false;
            }
            case ROPE -> {
                // Walking a line: one foot in front of the other on it, arms out, the body tipping one way
                // and the other and caught each time (more near the end of it, and standing still less).
                int id = p.getId();
                long nowN = Clock.now();
                Long lastN = LAST_N.get(id);
                float dt = lastN == null ? 0 : MathHelper.clamp((nowN - lastN) / 1e9f, 0, 0.1f);
                LAST_N.put(id, nowN);
                Vec3d lastP = LAST_P.get(id);
                LAST_P.put(id, pos);
                double step = lastP == null ? 0 : Math.hypot(pos.x - lastP.x, pos.z - lastP.z);
                if (step > 1.0) step = 0; // a teleport, not a step
                double dist = DIST.getOrDefault(id, 0.0) + step;
                DIST.put(id, dist);
                // Walking or standing, from the pace over the last moment (frames where someone else's
                // position didn't happen to move aren't a stop, so the feet don't flicker between).
                double sp = ROPE_SP.getOrDefault(id, 0.0);
                if (dt > 0) sp += (step / dt - sp) * Math.min(1, dt * 5);
                ROPE_SP.put(id, sp);
                float mw = MOVE_W.getOrDefault(id, 0f);
                mw += ((float) MathHelper.clamp((sp - 0.15) / 0.6, 0, 1) - mw) * Math.min(1, dt * 6);
                MOVE_W.put(id, mw);
                Vec3d ropeDir = null;
                // The end of the line near: more of a struggle.
                BlockPos under = under(p);
                if (under == null) under = BlockPos.ofFloored(pos.x, pos.y - 0.25, pos.z);
                BlockState us = Span.state(w, under);
                float edge = 0;
                if (grip(us) && axisOf(us) != Direction.Axis.Y) {
                    Direction.Axis a = axisOf(us);
                    BlockPos fore = a == Direction.Axis.X ? under.east() : under.south(), aft = a == Direction.Axis.X ? under.west() : under.north();
                    double inside = coord(pos, a) - Math.floor(coord(pos, a));
                    if (!line(w, fore, a) && inside > 0.4) edge = 1;
                    if (!line(w, aft, a) && inside < 0.6) edge = 1;
                    // Facing along it (the way you look along it), turning round smoothly.
                    Vec3d u = unit(a);
                    double lookU = Vec3d.fromPolar(0, MathHelper.lerpAngleDegrees(td, p.prevHeadYaw, p.headYaw)).dotProduct(u);
                    double fs = FACE.getOrDefault(id, lookU >= 0 ? 1.0 : -1.0);
                    if (lookU * fs < -0.3) fs = -fs;
                    FACE.put(id, fs);
                    float target = (float) Math.toDegrees(Math.atan2(-u.x * fs, u.z * fs));
                    float face = FACE_YAW.getOrDefault(id, bodyYaw);
                    face += MathHelper.wrapDegrees(target - face) * Math.min(1, dt * 6);
                    FACE_YAW.put(id, face);
                    // The body turns with where you look (to the side, over a shoulder), up to a little
                    // short of square across it; the feet stay along the line under it.
                    float lookYawR = MathHelper.lerpAngleDegrees(td, p.prevHeadYaw, p.headYaw);
                    float turnWant = MathHelper.clamp(MathHelper.wrapDegrees(lookYawR - face), -80, 80);
                    float turnWas = ROPE_TURN.getOrDefault(id, 0f);
                    float turnNow = turnWas + (turnWant - turnWas) * Math.min(1, dt * 7);
                    ROPE_TURN.put(id, turnNow);
                    out.set(Bone.ROOT, Pose.YAW, MathHelper.wrapDegrees(face + turnNow - bodyYaw));
                    ropeDir = Vec3d.fromPolar(0, face);
                }
                double lineTopY = grip(us) ? top(w, under) - Span.dip(p, td) : pos.y;
                float fast = (float) MathHelper.clamp((sp - 4) / 2.6, 0, 1) * mw;
                out.set(Bone.ROOT, Pose.PITCH, 9 * fast);
                if (ropeDir != null) {
                    // The feet on the line itself, one in front of the other (crossing over it as they
                    // go), each planted while the body passes over it, then lifted and swung through to
                    // the next spot; knees soft, the body a little low over them.
                    final double S = ropeStride(sp); // how far a foot travels in a step (relative to the body)
                    // Where in the step cycle they are, carried on by the distance walked (so a longer
                    // stride at a run is fewer, longer steps rather than the feet going faster).
                    double phase = PHASE.getOrDefault(id, 0.0) + step / (2 * S);
                    PHASE.put(id, phase);
                    // Quick, light steps that become bounds at a run: each foot down for less of the cycle,
                    // the body rising off it between (both feet up for a moment), dropping onto the next.
                    float run = (float) MathHelper.clamp((sp - 4) / 2.6, 0, 1);
                    double plant = 0.5 - 0.14 * run;
                    float bound = (float) Math.abs(Math.sin(2 * Math.PI * phase));
                    out.offset[1] = 1.4f + (1.6f - (1.0f + 1.6f * run) * bound) * mw; // low on the landing, up off it between (the body itself hops too)
                    out.set(Bone.CHEST, Pose.PITCH, 6 + 18 * run * mw);
                    for (int f = 0; f < 2; f++) {
                        boolean rightFoot = f == 0;
                        double k = (phase + (rightFoot ? 0 : 0.5)) % 1.0;
                        double rel, lift;
                        if (k < plant) {
                            // Planted: the body goes over it.
                            rel = S / 2 - S * (k / plant);
                            lift = 0;
                        } else {
                            double kk = (k - plant) / (1 - plant);
                            rel = -S / 2 + S * (kk * kk * (3 - 2 * kk));
                            lift = Math.sin(Math.PI * kk) * (0.18 + 0.22 * run);
                        }
                        // Standing still: one foot a little in front of the other.
                        double restRel = rightFoot ? 0.1 : -0.1;
                        rel = MathHelper.lerp(mw, restRel, rel);
                        lift *= mw;
                        // Across the line: each foot crosses onto it, just to its own side of the middle.
                        Vec3d side = new Vec3d(-ropeDir.z, 0, ropeDir.x).multiply(rightFoot ? 0.03 : -0.03);
                        Vec3d foot = new Vec3d(pos.x, lineTopY, pos.z).add(ropeDir.multiply(rel)).add(side).add(0, lift, 0);
                        Bone leg = rightFoot ? Bone.RIGHT_LEG : Bone.LEFT_LEG, shin = rightFoot ? Bone.RIGHT_SHIN : Bone.LEFT_SHIN;
                        out.set(leg, -10, 0, 0).set(shin, 20, 0, 0);
                        Animator.stride(out, leg, shin, new Vector3f(rightFoot ? -1.9f : 1.9f, 12, 0), Animator.toModel(foot, pos, bodyYaw), Ragdoll.rootFrame(out).invert());
                    }
                } else {
                    float ph = (float) (dist / 0.55 * Math.PI);
                    float sn = MathHelper.sin(ph), cs = MathHelper.cos(ph);
                    out.set(Bone.RIGHT_LEG, -24 * sn * mw, 0, -4).set(Bone.RIGHT_SHIN, 6 + 30 * Math.max(0, cs) * mw, 0, 0);
                    out.set(Bone.LEFT_LEG, 24 * sn * mw, 0, 4).set(Bone.LEFT_SHIN, 6 + 30 * Math.max(0, -cs) * mw, 0, 0);
                }
                // The tip is slow (a lean caught, not a shiver), and taken in the body above the hips so
                // the feet stay set on the line under it.
                float wob = 1 + 0.4f * mw + 1.2f * edge;
                float tip = (MathHelper.sin(t * 0.9f) * 4.0f + MathHelper.sin(t * 1.7f + 1.1f) * 1.6f) * wob;
                out.set(Bone.ROOT, Pose.ROLL, out.get(Bone.ROOT, Pose.ROLL) + tip * 0.25f);
                out.set(Bone.CHEST, Math.max(6, out.get(Bone.CHEST, Pose.PITCH)), 0, tip * 0.75f);
                out.set(Bone.HEAD, Pose.ROLL, -tip * 0.4f);
                // The arms see-saw against the tip to catch it.
                // (At a run they're swept back and out behind, like wings.)
                float ap = MathHelper.lerp(fast, -10, 58), ar = MathHelper.lerp(fast, 78, 30), at2 = tip * (2.6f - 1.4f * fast);
                out.set(Bone.RIGHT_ARM, ap, 0, ar + at2).set(Bone.RIGHT_FOREARM, 12 + Math.abs(tip), 0, 0);
                out.set(Bone.LEFT_ARM, ap, 0, -ar + at2).set(Bone.LEFT_FOREARM, 12 + Math.abs(tip), 0, 0);
                out.gait = false;
            }
            default -> { }
        }
    }

    /** The nearest thing to hold near a body (a column when climbing, else a line overhead). */
    private static BlockPos nearest(World w, Vec3d pos, boolean col) {
        BlockPos best = null;
        double bd = 99;
        BlockPos.Mutable m = new BlockPos.Mutable();
        for (int dx = -1; dx <= 1; dx++)
            for (int dz = -1; dz <= 1; dz++)
                for (int dy = 0; dy <= 3; dy++) {
                    m.set(MathHelper.floor(pos.x) + dx, MathHelper.floor(pos.y) + dy, MathHelper.floor(pos.z) + dz);
                    BlockState s = Span.state(w, m);
                    if (!grip(s) || (axisOf(s) == Direction.Axis.Y) != col) continue;
                    double d = col ? Math.hypot(cx(w, m) - pos.x, cz(w, m) - pos.z) + Math.abs(m.getY() + 0.5 - (pos.y + 1.4)) * 0.3
                        : Math.abs(m.getY() + 0.5 - (pos.y + HANG_R)) + (axisOf(s) == Direction.Axis.X ? Math.abs(cz(w, m) - pos.z) : Math.abs(cx(w, m) - pos.x));
                    if (d < bd) {
                        bd = d;
                        best = m.toImmutable();
                    }
                }
        return best;
    }
}
