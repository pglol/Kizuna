package net.pglol.kata;

import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
import net.fabricmc.fabric.api.networking.v1.PlayerLookup;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.network.RegistryByteBuf;
import net.minecraft.network.codec.PacketCodec;
import net.minecraft.network.packet.CustomPayload;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.util.Identifier;

/**
 * What a player's body is doing beyond walking (vaulting, hanging, climbing), so everyone sees it.
 * The player's own game decides (movement is worked out there); the server passes it to whoever can
 * see them.
 */
public final class KataNet {
    private KataNet() {}

    /** Client -> server: my parkour move changed. mode: see Parkour.Mode; side: -1, 0, 1 (shuffling). */
    public record Act(int mode, int side) implements CustomPayload {
        public static final Id<Act> ID = new Id<>(Identifier.of(KataCore.ID, "act"));
        public static final PacketCodec<RegistryByteBuf, Act> CODEC = PacketCodec.of((v, b) -> {
            b.writeVarInt(v.mode);
            b.writeByte(v.side);
        }, b -> new Act(b.readVarInt(), b.readByte()));
        @Override public Id<? extends CustomPayload> getId() { return ID; }
    }

    /** Client -> server: swinging on the chain whose top block this is, held so far down it. */
    public record Swing(net.minecraft.util.math.BlockPos top, float held) implements CustomPayload {
        public static final Id<Swing> ID = new Id<>(Identifier.of(KataCore.ID, "swing"));
        public static final PacketCodec<RegistryByteBuf, Swing> CODEC = PacketCodec.of((v, b) -> {
            b.writeBlockPos(v.top);
            b.writeFloat(v.held);
        }, b -> new Swing(b.readBlockPos(), b.readFloat()));
        @Override public Id<? extends CustomPayload> getId() { return ID; }
    }

    /** Server -> client: that player is. */
    public record SwingOf(int entity, net.minecraft.util.math.BlockPos top, float held) implements CustomPayload {
        public static final Id<SwingOf> ID = new Id<>(Identifier.of(KataCore.ID, "swing_of"));
        public static final PacketCodec<RegistryByteBuf, SwingOf> CODEC = PacketCodec.of((v, b) -> {
            b.writeVarInt(v.entity);
            b.writeBlockPos(v.top);
            b.writeFloat(v.held);
        }, b -> new SwingOf(b.readVarInt(), b.readBlockPos(), b.readFloat()));
        @Override public Id<? extends CustomPayload> getId() { return ID; }
    }

    /**
     * Server -> the one who did it: what everyone round them was just told of them. Their own game takes no notice (it
     * did it first); it's for a recording of what they saw, which holds only what the server sends, and would
     * otherwise have everyone in it but them. Played back in a replay, it's as if one of the others had heard it.
     */
    public record Echo(CustomPayload of) implements CustomPayload {
        public static final Id<Echo> ID = new Id<>(Identifier.of(KataCore.ID, "echo"));
        public static final PacketCodec<RegistryByteBuf, Echo> CODEC = PacketCodec.of((v, b) -> {
            switch (v.of) {
                case FightOf f -> { b.writeByte(0); FightOf.CODEC.encode(b, f); }
                case ActOf a -> { b.writeByte(1); ActOf.CODEC.encode(b, a); }
                case RagOf r -> { b.writeByte(2); RagOf.CODEC.encode(b, r); }
                case SwingOf s -> { b.writeByte(3); SwingOf.CODEC.encode(b, s); }
                case Corpse c -> { b.writeByte(4); Corpse.CODEC.encode(b, c); }
                default -> throw new IllegalArgumentException("Nothing that's echoed: " + v.of);
            }
        }, b -> new Echo(switch (b.readByte()) {
            case 0 -> FightOf.CODEC.decode(b);
            case 1 -> ActOf.CODEC.decode(b);
            case 2 -> RagOf.CODEC.decode(b);
            case 3 -> SwingOf.CODEC.decode(b);
            default -> Corpse.CODEC.decode(b);
        }));
        @Override public Id<? extends CustomPayload> getId() { return ID; }
    }

    /** See Echo. */
    static void echo(ServerPlayerEntity p, CustomPayload of) {
        if (ServerPlayNetworking.canSend(p, Echo.ID)) ServerPlayNetworking.send(p, new Echo(of));
    }

    /** Server -> client: that player's parkour move changed. */
    public record ActOf(int entity, int mode, int side) implements CustomPayload {
        public static final Id<ActOf> ID = new Id<>(Identifier.of(KataCore.ID, "act_of"));
        public static final PacketCodec<RegistryByteBuf, ActOf> CODEC = PacketCodec.of((v, b) -> {
            b.writeVarInt(v.entity);
            b.writeVarInt(v.mode);
            b.writeByte(v.side);
        }, b -> new ActOf(b.readVarInt(), b.readVarInt(), b.readByte()));
        @Override public Id<? extends CustomPayload> getId() { return ID; }
    }

    /**
     * Client -> server: my limp body's points, relative to my position (x, y, z each in 1/256 blocks,
     * as shorts), so everyone sees it lying exactly as it does for me.
     */
    public record Rag(short[] points) implements CustomPayload {
        public static final Id<Rag> ID = new Id<>(Identifier.of(KataCore.ID, "rag"));
        public static final PacketCodec<RegistryByteBuf, Rag> CODEC = PacketCodec.of((v, b) -> {
            b.writeVarInt(v.points.length);
            for (short s : v.points) b.writeShort(s);
        }, b -> {
            int n = Math.min(64, b.readVarInt());
            short[] s = new short[n];
            for (int i = 0; i < n; i++) s[i] = b.readShort();
            return new Rag(s);
        });
        @Override public Id<? extends CustomPayload> getId() { return ID; }
    }

    /** Client -> server -> everyone near: a dead body's points (the one game that owns it: the one who died, or
     *  who killed a fighter), about an anchor, so every screen has the body lie in the same place the same way. */
    public record Corpse(int dead, double ax, double ay, double az, short[] points) implements CustomPayload {
        public static final Id<Corpse> ID = new Id<>(Identifier.of(KataCore.ID, "corpse"));
        public static final PacketCodec<RegistryByteBuf, Corpse> CODEC = PacketCodec.of((v, b) -> {
            b.writeVarInt(v.dead);
            b.writeDouble(v.ax);
            b.writeDouble(v.ay);
            b.writeDouble(v.az);
            b.writeVarInt(v.points.length);
            for (short s : v.points) b.writeShort(s);
        }, b -> {
            int e = b.readVarInt();
            double x = b.readDouble(), y = b.readDouble(), z = b.readDouble();
            int n = Math.min(64, b.readVarInt());
            short[] s = new short[n];
            for (int i = 0; i < n; i++) s[i] = b.readShort();
            return new Corpse(e, x, y, z, s);
        });
        @Override public Id<? extends CustomPayload> getId() { return ID; }
    }

    /** Server -> client: that player's limp body's points (see Rag). */
    public record RagOf(int entity, short[] points) implements CustomPayload {
        public static final Id<RagOf> ID = new Id<>(Identifier.of(KataCore.ID, "rag_of"));
        public static final PacketCodec<RegistryByteBuf, RagOf> CODEC = PacketCodec.of((v, b) -> {
            b.writeVarInt(v.entity);
            b.writeVarInt(v.points.length);
            for (short s : v.points) b.writeShort(s);
        }, b -> {
            int e = b.readVarInt();
            int n = Math.min(64, b.readVarInt());
            short[] s = new short[n];
            for (int i = 0; i < n; i++) s[i] = b.readShort();
            return new RagOf(e, s);
        });
        @Override public Id<? extends CustomPayload> getId() { return ID; }
    }

    /** Client -> server: a fighting action. kind GUARD (a: 1 on, 0 off), STRIKE (a: move, b: target entity or -1), STANCE (a: stance). */
    /** A player's own Kata gear slots (shoulder, elbow, gloves, belt, weapon I, weapon II). */
    /** ...and the pack, the crafting grid and what it makes, and flags (1: crafting is on, 2: building in creative with Minecraft's controls). */
    public record GearOf(java.util.List<net.minecraft.item.ItemStack> items, java.util.List<net.minecraft.item.ItemStack> pack, int packSize,
                         java.util.List<net.minecraft.item.ItemStack> grid, net.minecraft.item.ItemStack result, int flags) implements CustomPayload {
        public static final Id<GearOf> ID = new Id<>(Identifier.of(KataCore.ID, "gear_of"));
        public static final PacketCodec<RegistryByteBuf, GearOf> CODEC = PacketCodec.tuple(
            net.minecraft.item.ItemStack.OPTIONAL_PACKET_CODEC.collect(net.minecraft.network.codec.PacketCodecs.toList()), GearOf::items,
            net.minecraft.item.ItemStack.OPTIONAL_PACKET_CODEC.collect(net.minecraft.network.codec.PacketCodecs.toList()), GearOf::pack,
            net.minecraft.network.codec.PacketCodecs.VAR_INT, GearOf::packSize,
            net.minecraft.item.ItemStack.OPTIONAL_PACKET_CODEC.collect(net.minecraft.network.codec.PacketCodecs.toList()), GearOf::grid,
            net.minecraft.item.ItemStack.OPTIONAL_PACKET_CODEC, GearOf::result,
            net.minecraft.network.codec.PacketCodecs.VAR_INT, GearOf::flags, GearOf::new);

        @Override
        public Id<? extends CustomPayload> getId() {
            return ID;
        }
    }

    /** What somebody carries ready to hand (healing, weapon, extra, tool: Kit.CARRY), and which of them's in it (-1: none). */
    public record ArmsOf(int entity, java.util.List<net.minecraft.item.ItemStack> four, int out) implements CustomPayload {
        public static final Id<ArmsOf> ID = new Id<>(Identifier.of(KataCore.ID, "arms_of"));
        public static final PacketCodec<RegistryByteBuf, ArmsOf> CODEC = PacketCodec.tuple(
            net.minecraft.network.codec.PacketCodecs.VAR_INT, ArmsOf::entity,
            net.minecraft.item.ItemStack.OPTIONAL_PACKET_CODEC.collect(net.minecraft.network.codec.PacketCodecs.toList()), ArmsOf::four,
            net.minecraft.network.codec.PacketCodecs.VAR_INT, ArmsOf::out, ArmsOf::new);

        @Override
        public Id<? extends CustomPayload> getId() {
            return ID;
        }
    }

    /** Client -> server: an item out of Creative+ (the stack, its count from the slider) to an address, or -1 for storage. */
    public record Give(net.minecraft.item.ItemStack stack, int to) implements CustomPayload {
        public static final Id<Give> ID = new Id<>(Identifier.of(KataCore.ID, "give"));
        public static final PacketCodec<RegistryByteBuf, Give> CODEC = PacketCodec.tuple(
            net.minecraft.item.ItemStack.OPTIONAL_PACKET_CODEC, Give::stack,
            net.minecraft.network.codec.PacketCodecs.VAR_INT, Give::to, Give::new);

        @Override
        public Id<? extends CustomPayload> getId() {
            return ID;
        }
    }

    public record Fight(int kind, int a, int b) implements CustomPayload {
        public static final Id<Fight> ID = new Id<>(Identifier.of(KataCore.ID, "fight"));
        public static final PacketCodec<RegistryByteBuf, Fight> CODEC = PacketCodec.of((v, buf) -> {
            buf.writeVarInt(v.kind);
            buf.writeVarInt(v.a);
            buf.writeVarInt(v.b);
        }, buf -> new Fight(buf.readVarInt(), buf.readVarInt(), buf.readVarInt()));
        @Override public Id<? extends CustomPayload> getId() { return ID; }
    }

    /** Server -> client: that player's fighting action (to show it), or GUARD_HIT to the guard (a: side, 1 right, -1 left). */
    public record FightOf(int entity, int kind, int a) implements CustomPayload {
        public static final Id<FightOf> ID = new Id<>(Identifier.of(KataCore.ID, "fight_of"));
        public static final PacketCodec<RegistryByteBuf, FightOf> CODEC = PacketCodec.of((v, buf) -> {
            buf.writeVarInt(v.entity);
            buf.writeVarInt(v.kind);
            buf.writeVarInt(v.a);
        }, buf -> new FightOf(buf.readVarInt(), buf.readVarInt(), buf.readVarInt()));
        @Override public Id<? extends CustomPayload> getId() { return ID; }
    }

    /** Server -> everyone near: glass gone (or only chipped): which blocks, what they were, where it was hit and which way (blocks a second). */
    public record Shatter(java.util.List<net.minecraft.util.math.BlockPos> at, int[] was, net.minecraft.util.math.Vec3d hit, net.minecraft.util.math.Vec3d way, boolean chip) implements CustomPayload {
        public static final Id<Shatter> ID = new Id<>(Identifier.of(KataCore.ID, "shatter"));
        public static final PacketCodec<RegistryByteBuf, Shatter> CODEC = PacketCodec.of((v, b) -> {
            b.writeVarInt(v.at.size());
            for (int i = 0; i < v.was.length; i++) {
                b.writeBlockPos(v.at.get(i));
                b.writeVarInt(v.was[i]);
            }
            b.writeVec3d(v.hit);
            b.writeVec3d(v.way);
            b.writeBoolean(v.chip);
        }, b -> {
            int n = Math.min(256, b.readVarInt());
            java.util.List<net.minecraft.util.math.BlockPos> at = new java.util.ArrayList<>(n);
            int[] was = new int[n];
            for (int i = 0; i < n; i++) {
                at.add(b.readBlockPos());
                was[i] = b.readVarInt();
            }
            return new Shatter(at, was, b.readVec3d(), b.readVec3d(), b.readBoolean());
        });
        @Override public Id<? extends CustomPayload> getId() { return ID; }
    }

    /** Client -> server: a body whose fall is worked out there has gone through the glass here, going so (blocks a second). */
    public record Through(int body, net.minecraft.util.math.BlockPos pos, net.minecraft.util.math.Vec3d way) implements CustomPayload {
        public static final Id<Through> ID = new Id<>(Identifier.of(KataCore.ID, "through"));
        public static final PacketCodec<RegistryByteBuf, Through> CODEC = PacketCodec.of((v, b) -> {
            b.writeVarInt(v.body);
            b.writeBlockPos(v.pos);
            b.writeVec3d(v.way);
        }, b -> new Through(b.readVarInt(), b.readBlockPos(), b.readVec3d()));
        @Override public Id<? extends CustomPayload> getId() { return ID; }
    }

    /** Server -> everyone near: a surface struck hard enough to mark (see Dents): where, which face, how big, and whether a block came out of it. */
    public record Dent(double x, double y, double z, int face, float size, int seed, boolean hole) implements CustomPayload {
        public static final Id<Dent> ID = new Id<>(Identifier.of(KataCore.ID, "dent"));
        public static final PacketCodec<RegistryByteBuf, Dent> CODEC = PacketCodec.of((v, b) -> {
            b.writeDouble(v.x);
            b.writeDouble(v.y);
            b.writeDouble(v.z);
            b.writeByte(v.face);
            b.writeFloat(v.size);
            b.writeVarInt(v.seed);
            b.writeBoolean(v.hole);
        }, b -> new Dent(b.readDouble(), b.readDouble(), b.readDouble(), b.readByte(), b.readFloat(), b.readVarInt(), b.readBoolean()));
        @Override public Id<? extends CustomPayload> getId() { return ID; }
    }

    /** Server -> everyone near: a ground pummel begins (see Pummel): who, on whom, which (-1: cut short), kneeling where and facing which way. */
    public record PummelOf(int by, int on, int which, double x, double y, double z, float yaw) implements CustomPayload {
        public static final Id<PummelOf> ID = new Id<>(Identifier.of(KataCore.ID, "pummel_of"));
        public static final PacketCodec<RegistryByteBuf, PummelOf> CODEC = PacketCodec.of((v, b) -> {
            b.writeVarInt(v.by);
            b.writeVarInt(v.on);
            b.writeVarInt(v.which);
            b.writeDouble(v.x);
            b.writeDouble(v.y);
            b.writeDouble(v.z);
            b.writeFloat(v.yaw);
        }, b -> new PummelOf(b.readVarInt(), b.readVarInt(), b.readVarInt(), b.readDouble(), b.readDouble(), b.readDouble(), b.readFloat()));
        @Override public Id<? extends CustomPayload> getId() { return ID; }
    }

    /** Server -> everyone near: a clash battle (see Duel): who's throwing, who's getting out of the way, what it's about (a round, a blow, won, off), and where. */
    public record DuelOf(int by, int on, int kind, int round, int what, double x, double y, double z, float yaw) implements CustomPayload {
        public static final Id<DuelOf> ID = new Id<>(Identifier.of(KataCore.ID, "duel_of"));
        public static final PacketCodec<RegistryByteBuf, DuelOf> CODEC = PacketCodec.of((v, b) -> {
            b.writeVarInt(v.by);
            b.writeVarInt(v.on);
            b.writeByte(v.kind);
            b.writeByte(v.round);
            b.writeVarInt(v.what);
            b.writeDouble(v.x);
            b.writeDouble(v.y);
            b.writeDouble(v.z);
            b.writeFloat(v.yaw);
        }, b -> new DuelOf(b.readVarInt(), b.readVarInt(), b.readByte(), b.readByte(), b.readVarInt(), b.readDouble(), b.readDouble(), b.readDouble(), b.readFloat()));
        @Override public Id<? extends CustomPayload> getId() { return ID; }
    }

    /** Server -> everyone near: a finisher begins (see Finisher): who, on whom, which, from where and which way. */
    public record FinishOf(int by, int on, int which, double x, double y, double z, float yaw) implements CustomPayload {
        public static final Id<FinishOf> ID = new Id<>(Identifier.of(KataCore.ID, "finish_of"));
        public static final PacketCodec<RegistryByteBuf, FinishOf> CODEC = PacketCodec.of((v, b) -> {
            b.writeVarInt(v.by);
            b.writeVarInt(v.on);
            b.writeVarInt(v.which);
            b.writeDouble(v.x);
            b.writeDouble(v.y);
            b.writeDouble(v.z);
            b.writeFloat(v.yaw);
        }, b -> new FinishOf(b.readVarInt(), b.readVarInt(), b.readVarInt(), b.readDouble(), b.readDouble(), b.readDouble(), b.readFloat()));
        @Override public Id<? extends CustomPayload> getId() { return ID; }
    }

    public static final int GUARD = 0, STRIKE = 1, STANCE = 2, GUARD_HIT = 3, GUARD_BROKEN = 4, WINDUP = 5, STAGGER = 6, PARRY = 7, KNOCKDOWN = 8, DUMMY_REST = 9, DUMMY_AT = 10, HIT = 11, BLOCKED = 12, DODGE = 13, POISE = 14, FLINCH = 15, PARRIED = 16, EVADED = 17, CHARGE = 18, AIR_HIT = 19, CONCUSS = 20, DEBUG = 21, TETHER = 22, WHIFFED = 23, SMASH_LAND = 24, INJURY = 25, AWARE = 26, DUMMY_SPLAT = 27, EMBED = 28, REDIRECT = 29;
    /** The meditation menu (MEDITATE: 0 off, 1 settling, 2 untouchable), F pickups, kit actions (see Kit), a grab shown. */
    public static final int MEDITATE = 40, PICKUP = 41, KIT = 42, GRAB = 43, STYLE = 44;
    /** Grappling (see Grapple): CLINCH asks to grab (and, holding, to drag or let go); CLINCH_HIT a strike to the side or leg,
     *  or in a drag a slam; CLINCH_THROW a throw; STRUGGLE the held one fighting it. Back out: HOLD (who holds whom: a = the
     *  held one's id, or -1; with the phase in the top bits) and GRIP (grip %, drag left %). */
    public static final int CLINCH = 45, CLINCH_HIT = 46, CLINCH_THROW = 47, STRUGGLE = 48, HOLD = 49, GRIP = 50, CLINCH_TRY = 51, THROW_AIM = 52;
    /** A bow (C2S asks to; back out to everyone around, for the pose), and an event asking for one (a = 1 on, 0 off). */
    public static final int BOW = 53, BOW_ASK = 54;
    /** Flying (creative) on or off (a = 1/0): back out to everyone around, so they see the flight as it is. */
    public static final int FLY = 55;
    /** How a player is going (C2S and back out): a = Move.Mode ordinal (walk, fast walk, run) | crouch run << 2. */
    public static final int GAIT = 56;
    /** A player's own breath (C2S and back out): a = stamina % (0..100) | winded << 7. Their game keeps the real one. */
    public static final int BREATH = 57;
    /** S2C: who that player's strike is thrown at (a = entity id, or -1), sent just before its WINDUP / STRIKE. */
    public static final int AIM_AT = 58;
    /** In cover against a wall (C2S and back out): a = 1 | low << 1 | peek << 2 | wall side << 4, 0 out of it. */
    public static final int COVER = 59;
    /** DODGE a: an air move (cling, wall run, needle) ended early: drop it from that body now. */
    public static final int AIR_END = 127;
    /** With STANCE: that way round, but out of the fight now (no longer squared up). */
    public static final int AT_EASE = 4;

    /** Act mode meaning "crouched to catch a landing" (for the server's fall damage; not shown). */
    public static final int BRACE = 31;
    /** Limp (client Parkour.Mode.RAGDOLL) and landing (LAND), as an Act's mode. */
    static final int LAND_ACT = 8, RAGDOLL_ACT = 10;
    /** Act mode meaning "slammed into a wall"; side carries the speed (twentieths of a block a tick). */
    public static final int IMPACT = 32;
    /** Act modes meaning "coiling for a jump" (side: 1, or 0 for thought better of it) and "gone" (side: how much was in it, of 60); shown, nothing else. */
    public static final int COIL = 33, SPRING = 34;
    /** The parkour mode a body stuck stunned against a wall it was knocked into is in (as its number is sent). */
    public static final int SPLATTED = 11;
    /** The parkour mode a run slide is in (as its number is sent). */
    public static final int SLIDING = 12;
    /** Sliding, as this side sees it (set by the client for bodies in its own world). */
    public static java.util.function.Predicate<net.minecraft.entity.player.PlayerEntity> CLIENT_SLIDING = p -> false;

    /** Holding a chain, bars or a rope, as this side sees it (set by the client for bodies in its own world). */
    public static java.util.function.Predicate<net.minecraft.entity.player.PlayerEntity> CLIENT_HOLDING = p -> false;

    public static boolean holding(net.minecraft.entity.player.PlayerEntity p) {
        if (p.getWorld().isClient) return CLIENT_HOLDING.test(p);
        int[] m = MODES.get(p.getUuid());
        return m != null && m[0] >= 16 && m[0] <= 20;
    }

    /** In a move with the hands on an edge (sliding, leaping for it, hanging, pulling up), as this side sees it. */
    public static java.util.function.Predicate<net.minecraft.entity.player.PlayerEntity> CLIENT_ON_EDGE = p -> false;

    /** Crouch held through a slide, a leap for an edge or a hang isn't a sneak stopping you at the edge. */
    public static boolean offEdge(net.minecraft.entity.player.PlayerEntity p) {
        if (p.getWorld().isClient) return CLIENT_SLIDING.test(p) || CLIENT_ON_EDGE.test(p);
        int[] m = MODES.get(p.getUuid());
        return m != null && (m[0] == SLIDING || m[0] == 2 || m[0] == 4 || m[0] == 5 || m[0] == 6);
    }

    public static boolean sliding(net.minecraft.entity.player.PlayerEntity p) {
        if (p.getWorld().isClient) return CLIENT_SLIDING.test(p);
        int[] m = MODES.get(p.getUuid());
        return m != null && m[0] == SLIDING;
    }
    /** Server -> client (FightOf): an animation on that body (a: its number, see KataApi; -1 stop). */
    public static final int ANIM = 60;
    /** Server -> the striker (FightOf): their strike caught someone mid wind-up (a counter hit). */
    public static final int COUNTER = 70;
    /** Server -> the striker (FightOf, a: hits): how many have gone into this string. */
    public static final int COMBO = 71;
    /** Client -> server (Fight, a: the attacker): a counter, read off their wind-up at you. */
    public static final int COUNTER_REQ = 72;
    /** Server -> everyone (FightOf, a: strength in percent): a heavy met on the guard drove them back. */
    public static final int BLOCK_PUSH = 73;
    /** Server -> the striker and the struck (FightOf, a: who went down): the finishing blow (a death or a knockout). */
    public static final int FINISH = 74;
    /** Server -> everyone seeing it (FightOf on the one whose strike met; a: the other): two strikes met each other mid-air. */
    public static final int CLASH = 75;
    /** Server -> everyone seeing it (FightOf, a: ticks | 256 if it's a big one): this body held still a beat (a freeze frame); a big one
     *  catches time for anyone close by. */
    public static final int FREEZE = 76;
    /** Flow, fighting several at once (see Flow). Server -> everyone seeing them (FightOf): how much they have (a), the turn, the breaker (a: who it hit). */
    /** Server -> everyone seeing them (FightOf, a: 1 or 0): one blow from the end, open to a finisher. */
    public static final int OPEN = 81;
    /** Client -> server (Fight, a: who): down onto them, to pummel them where they lie (see Pummel). */
    public static final int PUMMEL = 82;
    /** S2C: caught off balance, their feet are going out from under them (the knockdown that follows turns them right over). */
    public static final int SWEPT = 83;
    /** Client -> server: I've sent out a pulse (see Focus): tell me what there is to find. Nobody else is told: it's theirs alone. */
    public static final int FOCUS = 85;
    /** Thrown back off a guard (or out of a clash), onto their heels (a: by whom). */
    public static final int SHOVED = 86;
    /** Swung at somebody who'd gone from there, and gone after it themselves: wide open (a: for how many ticks | the side they went to << 6). */
    public static final int OPENED = 87;
    /** Seeing to a hurt, eating, drinking: 0 let go, 1 | kind << 2 | (part + 1) << 4 started, 2 | the same done (see Kit.WRAP). */
    public static final int WRAP = 88;
    /** A weapon out of their hand (0: on to the ground, else whose hand it's in now); or, less than nothing, they've got it off that one (-id). */
    public static final int DISARM = 89;
    /** A way pressed in a clash battle (a: the round << 2 | which blow, b: the way; see Duel). */
    public static final int CLASH_KEY = 90;
    /** Just before a CLASH, of each of the two: what they were throwing (a: the move | its right limb << 8 | ticks they're pressed together << 9). */
    public static final int CLASH_WITH = 91;
    /** This one's only just come (joined, respawned, from another world, set down): they're to be seen forming. Sent before they are. */
    public static final int ARRIVED = 92;

    /** Tell them what there is for them to find, as it stands. */
    public static void sense(net.minecraft.server.network.ServerPlayerEntity p) {
        var found = net.pglol.kata.api.KataApi.focus(p);
        if (ServerPlayNetworking.canSend(p, Sensed.ID)) ServerPlayNetworking.send(p, new Sensed(found));
    }

    /** Server -> client: what this server has for them to find (see KataApi.onFocus). */
    public record Sensed(java.util.List<net.pglol.kata.api.KataApi.Mark> marks) implements CustomPayload {
        public static final Id<Sensed> ID = new Id<>(Identifier.of(KataCore.ID, "sensed"));
        public static final PacketCodec<RegistryByteBuf, Sensed> CODEC = PacketCodec.of((v, b) -> b.writeCollection(v.marks, (o, m) -> {
            o.writeByte(m.kind());
            o.writeDouble(m.at().x);
            o.writeDouble(m.at().y);
            o.writeDouble(m.at().z);
            o.writeInt(m.rgb());
            o.writeString(m.label());
            o.writeString(m.sort());
        }), b -> new Sensed(b.readList(i -> new net.pglol.kata.api.KataApi.Mark(i.readByte(), new net.minecraft.util.math.Vec3d(i.readDouble(), i.readDouble(), i.readDouble()), i.readInt(), i.readString(), i.readString()))));
        @Override public Id<? extends CustomPayload> getId() { return ID; }
    }
    public static final int FLOW = 78, TURN = 79, BREAK = 80;
    /** How a player looks fighting, as they picked it (C2S and back out): a = three bits a part (see client Look). */
    public static final int LOOK = 77;
    /** Powers and skills (see net.pglol.kata.api.Skills). Server -> the player: SKILL_RANK (a: ability << 8 | rank),
     * SKILL_POINTS, SKILL_LEVEL, SKILL_SLOT (a: slot << 16 | ability + 1), SKILL_COOL (a: slot << 16 | ticks), SKILL_RESET,
     * STYLE_TEACH (a: style). Client -> server (Fight): SKILL_LEARN (a: ability), SKILL_USE (a: slot), SKILL_SLOT (a: slot, b: ability + 1). */
    public static final int SKILL_RANK = 61, SKILL_POINTS = 62, SKILL_LEARN = 63, SKILL_USE = 64, STYLE_TEACH = 65, SKILL_SLOT = 66, SKILL_COOL = 67, SKILL_LEVEL = 68, SKILL_RESET = 69;

    /** Each player's current movement mode (as their game last said), for anyone who starts watching them. */
    public static final java.util.Map<java.util.UUID, int[]> MODES = new java.util.HashMap<>();

    static void register() {
        PayloadTypeRegistry.playC2S().register(Act.ID, Act.CODEC);
        PayloadTypeRegistry.playS2C().register(ActOf.ID, ActOf.CODEC);
        PayloadTypeRegistry.playC2S().register(Fight.ID, Fight.CODEC);
        PayloadTypeRegistry.playS2C().register(FightOf.ID, FightOf.CODEC);
        PayloadTypeRegistry.playS2C().register(Echo.ID, Echo.CODEC);
        PayloadTypeRegistry.playC2S().register(Swing.ID, Swing.CODEC);
        PayloadTypeRegistry.playS2C().register(SwingOf.ID, SwingOf.CODEC);
        ServerPlayNetworking.registerGlobalReceiver(Swing.ID, (payload, ctx) -> {
            ServerPlayerEntity p = ctx.player();
            if (!Float.isFinite(payload.held()) || payload.held() < 0 || payload.held() > 64 || payload.top().getSquaredDistance(p.getPos()) > 64 * 64) return;
            for (ServerPlayerEntity other : PlayerLookup.tracking(p))
                if (other != p && ServerPlayNetworking.canSend(other, SwingOf.ID)) ServerPlayNetworking.send(other, new SwingOf(p.getId(), payload.top(), payload.held()));
            echo(p, new SwingOf(p.getId(), payload.top(), payload.held()));
        });
        PayloadTypeRegistry.playS2C().register(FinishOf.ID, FinishOf.CODEC);
        PayloadTypeRegistry.playS2C().register(PummelOf.ID, PummelOf.CODEC);
        PayloadTypeRegistry.playS2C().register(DuelOf.ID, DuelOf.CODEC);
        PayloadTypeRegistry.playS2C().register(Dent.ID, Dent.CODEC);
        PayloadTypeRegistry.playS2C().register(Shatter.ID, Shatter.CODEC);
        PayloadTypeRegistry.playC2S().register(Through.ID, Through.CODEC);
        ServerPlayNetworking.registerGlobalReceiver(Through.ID, (payload, ctx) -> Glass.through(ctx.player(), payload));
        PayloadTypeRegistry.playS2C().register(Sensed.ID, Sensed.CODEC);
        PayloadTypeRegistry.playC2S().register(Rag.ID, Rag.CODEC);
        PayloadTypeRegistry.playS2C().register(RagOf.ID, RagOf.CODEC);
        PayloadTypeRegistry.playC2S().register(Corpse.ID, Corpse.CODEC);
        PayloadTypeRegistry.playS2C().register(Corpse.ID, Corpse.CODEC);
        ServerPlayNetworking.registerGlobalReceiver(Corpse.ID, (payload, ctx) -> {
            ServerPlayerEntity p = ctx.player();
            // Only your own body, or a fighter's close by (the one you killed).
            if (payload.dead() != p.getId()) {
                net.minecraft.entity.Entity d = p.getWorld().getEntityById(payload.dead());
                if (d != null && (!(d instanceof Dummy f) || d.squaredDistanceTo(p) > 48 * 48 || !f.fallWith(p))) return;
            }
            // A fighter who's down goes where its body is, and gets up where that has come to rest.
            if (p.getWorld().getEntityById(payload.dead()) instanceof Dummy down && down.isAlive() && payload.points().length > 46 && !Grapple.busy(down))
                {
                Fighting.lies(down, new net.minecraft.util.math.Vec3d(payload.ax(), payload.ay(), payload.az()), payload.points());
                down.settleAt(new net.minecraft.util.math.Vec3d(payload.ax(), payload.ay(), payload.az()), payload.points()[45], payload.points()[46]);
            }
            if (Math.abs(payload.ax() - p.getX()) > 96 || Math.abs(payload.az() - p.getZ()) > 96) return;
            Room.fell(p.getWorld(), payload.dead(), payload.ax(), payload.ay(), payload.az(), payload.points());
            echo(p, payload);
            for (ServerPlayerEntity other : p.getServerWorld().getPlayers()) {
                if (other != p && other.squaredDistanceTo(p) < 96 * 96 && ServerPlayNetworking.canSend(other, Corpse.ID)) ServerPlayNetworking.send(other, payload);
            }
        });
        PayloadTypeRegistry.playS2C().register(GearOf.ID, GearOf.CODEC);
        PayloadTypeRegistry.playS2C().register(ArmsOf.ID, ArmsOf.CODEC);
        PayloadTypeRegistry.playC2S().register(Give.ID, Give.CODEC);
        ServerPlayNetworking.registerGlobalReceiver(Give.ID, (payload, ctx) -> Kit.give(ctx.player(), payload.stack(), payload.to()));
        ServerPlayNetworking.registerGlobalReceiver(Rag.ID, (payload, ctx) -> {
            ServerPlayerEntity p = ctx.player();
            // Lying there limp (not already getting up): grabbable by the collar.
            short[] pts = payload.points();
            if (pts.length < 46 || pts[45] < 0 || pts[45] % 2000 < 150) Fighting.ragged(p);
            Fighting.lies(p, p.getPos(), pts);
            Room.fell(p.getWorld(), p.getId(), p.getX(), p.getY(), p.getZ(), pts);
            echo(p, new RagOf(p.getId(), pts));
            for (ServerPlayerEntity other : PlayerLookup.tracking(p)) {
                if (other != p && ServerPlayNetworking.canSend(other, RagOf.ID)) ServerPlayNetworking.send(other, new RagOf(p.getId(), payload.points()));
            }
        });
        ServerPlayNetworking.registerGlobalReceiver(Fight.ID, (payload, ctx) -> {
            ServerPlayerEntity p = ctx.player();
            if (net.pglol.kata.api.Seated.on(p)) switch (payload.kind()) { // sat down: nothing of a fight
                case DODGE, FLOW, COUNTER_REQ, CHARGE, SMASH_LAND, STRIKE, WINDUP, CLINCH, PUMMEL, CLINCH_HIT, CLINCH_THROW, CLINCH_TRY, SKILL_USE -> { return; }
                case GUARD -> { if (payload.a() != 0) return; }
                default -> { }
            }
            switch (payload.kind()) {
                case GUARD -> Fighting.guard(p, payload.a());
                case DODGE -> Fighting.dodge(p, payload.a());
                case FLOW -> Flow.carry(p); // going across to the next of them
                case COUNTER_REQ -> Fighting.counterReady(p, payload.a());
                case CHARGE -> Fighting.charge(p, payload.a());
                case SMASH_LAND -> Fighting.smashLand(p);
                case DEBUG -> Fighting.debug(p, payload.a() != 0);
                case STRIKE -> Fighting.strike(p, payload.a(), payload.b());
                case STANCE -> Fighting.stance(p, payload.a());
                case WINDUP -> Fighting.windup(p, payload.a(), payload.b());
                case DUMMY_SPLAT -> {
                    if (p.getWorld().getEntityById(payload.a()) instanceof Dummy d && d.squaredDistanceTo(p) < 48 * 48 && d.fallWith(p))
                        d.splat(net.minecraft.util.math.Direction.fromHorizontal(payload.b() & 3), ((payload.b() >> 2) & 0xFF) / 20.0);
                }
                case MEDITATE -> Meditation.request(p, payload.a() != 0);
                case STYLE -> Fighting.styleChosen(p, payload.a());
                case LOOK -> Fighting.lookChosen(p, payload.a());
                case FOCUS -> sense(p);
                case CLINCH -> Grapple.clinch(p, payload.a());
                case PUMMEL -> Pummel.ask(p, payload.a());
                case CLASH_KEY -> Duel.press(p, payload.a(), payload.b());
                case CLINCH_HIT -> Grapple.hit(p, payload.a());
                case CLINCH_THROW -> Grapple.throwThem(p, payload.a(), payload.b());
                case STRUGGLE -> Grapple.struggle(p, payload.a());
                case CLINCH_TRY -> { if (Grapple.reach(p)) Fighting.relay(p, CLINCH_TRY, 0); } // the reach for a grab, for everyone to see
                case BOW -> Courtesy.bow(p);
                case FLY -> Fighting.remember(p, FLY, payload.a() != 0 && p.getAbilities().allowFlying ? 1 : 0); // (allowed to: the flying flag itself may land a moment after)
                case GAIT -> Fighting.remember(p, GAIT, payload.a() & 7);
                case COVER -> Fighting.remember(p, COVER, payload.a() & 0x3F);
                case BREATH -> Fighting.remember(p, BREATH, Math.max(0, Math.min(255, payload.a())));
                case THROW_AIM -> { if (Grapple.busy(p)) Fighting.relay(p, THROW_AIM, payload.a()); } // winding up a throw (1) or not (0)
                case PICKUP -> Kit.pickup(p, payload.a());
                case KIT -> Kit.handle(p, payload.a(), payload.b());
                case SKILL_LEARN -> net.pglol.kata.api.Skills.learn(p, payload.a());
                case SKILL_USE -> net.pglol.kata.api.Skills.use(p, payload.a());
                case SKILL_SLOT -> net.pglol.kata.api.Skills.slot(p, payload.a(), payload.b() - 1);
                default -> { }
            }
        });
        ServerPlayNetworking.registerGlobalReceiver(Act.ID, (payload, ctx) -> {
            ServerPlayerEntity p = ctx.player();
            if (payload.mode() == BRACE) {
                KataCore.brace(p);
                return;
            }
            if (payload.mode() == IMPACT) {
                KataCore.impact(p, payload.side() / 20.0);
                return;
            }
            if (payload.mode() == COIL || payload.mode() == SPRING) {
                ActOf of = new ActOf(p.getId(), payload.mode(), Math.max(0, Math.min(60, payload.side())));
                for (ServerPlayerEntity other : PlayerLookup.tracking(p)) if (other != p && ServerPlayNetworking.canSend(other, ActOf.ID)) ServerPlayNetworking.send(other, of);
                echo(p, of);
                return;
            }
            int mode = Math.max(0, Math.min(23, payload.mode())), side = Math.max(-1, Math.min(63, payload.side())); // (a landing: kind | way << 2 | held 16 | burst 32; a climb over a wall is 5)
            MODES.put(p.getUuid(), new int[] {mode, side});
            Trail.act(p, mode, side);
            if (mode != RAGDOLL_ACT) {
                if (mode == LAND_ACT && (side & 3) == 1) Fighting.rolledOut(p);
                Fighting.upAgain(p);
                Pummel.escaped(p); // rolled out from under it
            }
            if (MODES.size() > 1024) MODES.clear();
            for (ServerPlayerEntity other : PlayerLookup.tracking(p)) {
                if (other != p && ServerPlayNetworking.canSend(other, ActOf.ID)) ServerPlayNetworking.send(other, new ActOf(p.getId(), mode, side));
            }
            echo(p, new ActOf(p.getId(), mode, side));
        });
    }
}
