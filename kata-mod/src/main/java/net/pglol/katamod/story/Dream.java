package net.pglol.katamod.story;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.mojang.serialization.JsonOps;
import net.fabricmc.fabric.api.entity.event.v1.ServerLivingEntityEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
import net.fabricmc.fabric.api.networking.v1.ServerPlayConnectionEvents;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.entity.Entity;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.attribute.EntityAttributes;
import net.minecraft.item.ItemStack;
import net.minecraft.network.RegistryByteBuf;
import net.minecraft.network.codec.PacketCodec;
import net.minecraft.network.packet.CustomPayload;
import net.minecraft.registry.RegistryKey;
import net.minecraft.registry.RegistryKeys;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.sound.SoundCategory;
import net.minecraft.sound.SoundEvents;
import net.minecraft.text.Text;
import net.minecraft.util.Identifier;
import net.minecraft.util.WorldSavePath;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Box;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.Vec3d;
import net.minecraft.util.math.random.Random;
import net.minecraft.world.GameMode;
import net.pglol.kata.Dummy;
import net.pglol.kata.Fighting;
import net.pglol.kata.Finisher;
import net.pglol.kata.Grapple;
import net.pglol.kata.KataCore;
import net.pglol.kata.KataEntities;
import net.pglol.kata.Kit;
import net.pglol.kata.Looks;
import net.pglol.kata.Pummel;
import net.pglol.kata.api.KataApi;
import net.pglol.katamod.BoutNet;
import net.pglol.katamod.KataMod;
import net.pglol.katamod.Tutorial;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/**
 * The dream the game opens with: three on three in the school yard, and how to fight learnt in it.
 *
 * Each one dreaming has a yard of their own, out in the training world a long way from anybody else's. It goes: dark (getting there,
 * the yard put down), a hazy moment, a few words from the boy who started it (see Rival) while the two he's brought get ready, an
 * upperclassman running in with a punch; time all but stops for the dodge, and then for each
 * of the other things a fight needs, one at a time; then the fight, won or lost; and the last one down is slammed into the ground,
 * mounted, and it's dark again. What's done on the player's own screen (the haze, the slowing, the keys, the camera) is DreamView.
 *
 * Time: both sides run it at the same rate on the same curve. Here the fighters get that share of their ticks (see held).
 */
public final class Dream {
    private Dream() {}

    // ---- said between here and the player's screen ----

    /** What's going on, for the screen: see the constants; a and b: who's on top and who's under; at, yaw: where the one on top kneels, facing where; angry: the one under is. */
    public record Scene(int what, int a, int b, Vec3d at, float yaw, boolean angry) implements CustomPayload {
        public static final Id<Scene> ID = new Id<>(Identifier.of(KataMod.ID, "dream_scene"));
        public static final PacketCodec<RegistryByteBuf, Scene> CODEC = PacketCodec.of((v, b) -> {
            b.writeVarInt(v.what);
            b.writeVarInt(v.a);
            b.writeVarInt(v.b);
            b.writeVec3d(v.at);
            b.writeFloat(v.yaw);
            b.writeBoolean(v.angry);
        }, b -> new Scene(b.readVarInt(), b.readVarInt(), b.readVarInt(), b.readVec3d(), b.readFloat(), b.readBoolean()));

        Scene(int what, int a, int b) {
            this(what, a, b, Vec3d.ZERO, 0, false);
        }

        @Override
        public Id<? extends CustomPayload> getId() {
            return ID;
        }
    }

    /** Over (and light again), over (still dark: the next thing lifts it), dark and getting there, hazy, face to face, somebody's running in, yours to fight, decided, slammed, on top of them, dark at once. */
    public static final int OFF = 0, GONE = 1, FALLING = 2, HAZY = 3, FACING = 4, COMING = 5, YOURS = 6, OVER = 7, SLAMMED = 8, MOUNTED = 9, BLACK = 10;
    /** (Not one of those, only said in the middle of one: a blow's landed on whoever's under.) */
    public static final int STRUCK = 11;

    /** Somebody says something, for so many ticks. Nothing to answer. */
    public record Line(int who, String name, String text, int ticks) implements CustomPayload {
        public static final Id<Line> ID = new Id<>(Identifier.of(KataMod.ID, "dream_line"));
        public static final PacketCodec<RegistryByteBuf, Line> CODEC = PacketCodec.of((v, b) -> {
            b.writeVarInt(v.who);
            b.writeString(v.name);
            b.writeString(v.text);
            b.writeVarInt(v.ticks);
        }, b -> new Line(b.readVarInt(), b.readString(), b.readString(), b.readVarInt()));

        @Override
        public Id<? extends CustomPayload> getId() {
            return ID;
        }
    }

    /** A tip: which, and how long the slowing down to it takes (ms). */
    public record Tip(int which, int ms) implements CustomPayload {
        public static final Id<Tip> ID = new Id<>(Identifier.of(KataMod.ID, "dream_tip"));
        public static final PacketCodec<RegistryByteBuf, Tip> CODEC = PacketCodec.of((v, b) -> {
            b.writeVarInt(v.which);
            b.writeVarInt(v.ms);
        }, b -> new Tip(b.readVarInt(), b.readVarInt()));

        @Override
        public Id<? extends CustomPayload> getId() {
            return ID;
        }
    }

    /** In the order they come. HOLDING isn't one that stops the world: what there is to do with somebody you've hold of. */
    public static final int DODGE = 0, LIGHT = 1, HEAVY = 2, LOCK = 3, GUARD = 4, GRAB = 5, TIPS = 6, HOLDING = 6;
    /** A tip's coming: what they're at now is seen through, and nothing new started. */
    public static final int HUSH = 7;

    /** From the screen: with this tip, back to waiting (0), at it (1), done (2). Tip -1: it's there and can see; -2: free to do something (1) or in the middle of something (0). */
    public record Did(int tip, int how) implements CustomPayload {
        public static final Id<Did> ID = new Id<>(Identifier.of(KataMod.ID, "dream_did"));
        public static final PacketCodec<RegistryByteBuf, Did> CODEC = PacketCodec.of((v, b) -> {
            b.writeVarInt(v.tip);
            b.writeVarInt(v.how);
        }, b -> new Did(b.readVarInt(), b.readVarInt()));

        @Override
        public Id<? extends CustomPayload> getId() {
            return ID;
        }
    }

    // ---- time (the same curve both sides) ----

    /** At it, time's this fast; let go again, it jumps to this and runs up to 1 over so long. */
    public static final float BUSY = 0.6f, JUMP = 0.35f;
    public static final int AGAIN = 300;

    /** Part way (0..1) from one rate to another. */
    public static float ease(float from, float to, float k) {
        k = MathHelper.clamp(k, 0, 1);
        return from + (to - from) * k * k * (3 - 2 * k);
    }

    // ---- one of them going on ----

    private enum Stage { FALLING, THERE, HAZE, FACEOFF, RUSH, TIPS, FIGHT, ENDING, SLAM, TOP, DARK }

    /** Somebody going for somebody, to put them down and out. */
    private static final class Blow {
        Dummy by, on;
        Vec3d spot;
        int since;
        boolean thrown;
    }

    private static final class Run {
        UUID who;
        int slot, since;
        Stage stage = Stage.FALLING;
        ServerWorld w;
        boolean ready;
        /** The upperclassmen, the younger one, and the two friends. */
        Dummy big, second, kid, left, right;
        final List<Dummy> all = new ArrayList<>();

        float rate = 1, from = 1, to = 1;
        int rampAt, rampFor;
        double owed;
        boolean still;

        /** The tip that's up (-1 none), the next to come, when it's been looked for since, and when that may start. */
        int tip = -1, next, tipAt, lookAt;
        Dummy striker;
        boolean struck, held;
        /** The player's not in the middle of anything; told to start nothing new since. */
        boolean free = true;
        int hushed, freeAt;

        /** Who puts whom out, and when. */
        final ArrayDeque<Dummy[]> plan = new ArrayDeque<>();
        int planAt, helped;
        /** How long they've been at it (ticks, slower while it's all held for a tip); and the one on the right's gone through the friend in his way. */
        float fought;
        boolean barged;
        int bargeAt = -1;
        /** To look at: it's them that's knocked out. */
        boolean lose;

        /** Clean hits of the player's on each of them; the friends are out and those left feel it; the last one's run at them; caught at it. */
        final Map<Dummy, Integer> hits = new HashMap<>();
        boolean alone, caught;
        /** How far into the fight they were on their own against the last one (-1 not yet). */
        int lastAt = -1;
        Dummy rush;
        int rushAt;

        /** Straight to just before this (see skip). */
        Stage skip;
        Blow blow;

        /** Beaten, in the middle of a finisher: out once that's been seen through. */
        final Map<Dummy, Entity> later = new HashMap<>();

        /** The boy: gone in till then, on whom; when he may again; when he's next to call out; and his arms are folded till then. */
        int inTill, inNext, goadAt, foldTill;
        LivingEntity inOn;

        /** Since when each friend who's out has been on the way to where he sits it out. */
        final Map<Dummy, Integer> walking = new HashMap<>();

        /** The last of theirs to be put down. */
        Dummy fell;
        LivingEntity winner, loser;
        /** When each blow of the end of it lands, from its start. */
        int[] blows;
        int landed = -1, mounted = -1;
        /** Where whoever's on top kneels, and facing where. */
        Vec3d spot, way;

        Vec3d at(double x, double z) {
            return new Vec3d(slot * 1000 + FAR + x, DreamYard.G, z);
        }

        boolean enemy(Entity e) {
            return e == big || e == second || e == kid;
        }

        List<Dummy> up(boolean enemies) {
            List<Dummy> l = new ArrayList<>();
            for (Dummy d : all) if (enemy(d) == enemies && !d.out() && !later.containsKey(d) && d.isAlive() && !d.isRemoved()) l.add(d);
            return l;
        }
    }

    private static final int FAR = 20000;
    private static final Map<UUID, Run> RUNS = new HashMap<>();
    /** Yards put down since the server started. */
    private static final java.util.Set<Integer> BUILT = new java.util.HashSet<>();

    /** Dreaming now. */
    public static boolean in(ServerPlayerEntity p) {
        return RUNS.containsKey(p.getUuid());
    }

    private static Run of(Entity e) {
        if (RUNS.isEmpty()) return null;
        if (e instanceof ServerPlayerEntity p) return RUNS.get(p.getUuid());
        if (e instanceof Dummy) for (Run r : RUNS.values()) if (r.all.contains(e)) return r;
        return null;
    }

    /** Time's slowed for them, and this tick isn't one of theirs (see DreamTimeMixin). */
    public static boolean held(Entity e) {
        if (RUNS.isEmpty() || !(e instanceof Dummy)) return false;
        Run r = of(e);
        return r != null && r.still;
    }

    static void register() {
        PayloadTypeRegistry.playS2C().register(Scene.ID, Scene.CODEC);
        PayloadTypeRegistry.playS2C().register(Tip.ID, Tip.CODEC);
        PayloadTypeRegistry.playS2C().register(Line.ID, Line.CODEC);
        PayloadTypeRegistry.playC2S().register(Did.ID, Did.CODEC);
        ServerPlayNetworking.registerGlobalReceiver(Did.ID, (m, ctx) -> did(ctx.player(), m.tip(), m.how()));
        ServerTickEvents.START_SERVER_TICK.register(s -> {
            for (Run r : RUNS.values()) time(r, s.getTicks());
        });
        ServerTickEvents.END_SERVER_TICK.register(Dream::tick);
        ServerLifecycleEvents.SERVER_STOPPED.register(s -> {
            RUNS.clear();
            BUILT.clear();
            AGAINS.clear();
        });
        // Left, or the server went down, in the middle of one: back where they were with everything they had, and then from the start again.
        ServerPlayConnectionEvents.JOIN.register((h, sender, server) -> server.execute(() -> {
            ServerPlayerEntity p = h.player;
            if (p.isRemoved()) return;
            if (Files.exists(file(p))) {
                putBack(p);
                log(p, "put back after leaving in the middle");
            }
            int tries = Story.at(p, TRIES);
            if (Story.at(p, Story.OPENING) == Story.DREAM && tries < 4) {
                Story.set(p, TRIES, tries + 1); // (never round and round, if it's the dream that goes wrong)
                AGAINS.put(p.getUuid(), server.getTicks() + 60);
            } else if (Story.at(p, Story.OPENING) == Story.DREAM) { // (it won't go through for them: on to waking up, rather than nothing ever again)
                log(p, "left in the middle too often: waking up instead");
                Story.set(p, Story.OPENING, Story.WAKING);
            }
        }));
        // Nobody dies in a dream.
        ServerLivingEntityEvents.ALLOW_DEATH.register((e, src, amount) -> {
            Run r = of(e);
            if (r == null) return true;
            beaten(r, e, src.getAttacker());
            return false;
        });
        var spare = Fighting.spare;
        Fighting.spare = e -> of(e) != null || spare.test(e);
        var soft = Fighting.softness;
        Fighting.softness = e -> {
            Run r = of(e);
            return r == null ? soft.applyAsDouble(e) : softness(r, e);
        };
        Fighting.LANDED.add((by, t, m, part, power, downs) -> {
            if (!(by instanceof ServerPlayerEntity) || !(t instanceof Dummy d)) return;
            Run r = of(by);
            if (r != null && r.stage == Stage.FIGHT && r.enemy(d) && !d.out()) r.hits.merge(d, 1, Integer::sum);
        });
        var sent = Fighting.sent;
        Fighting.sent = (e, v) -> {
            Run r = of(e);
            return r == null ? sent.apply(e, v) : turned(r, e, v);
        };
        var may = Finisher.may;
        Finisher.may = (by, t) -> {
            Run r = of(t);
            if (r == null) return may.test(by, t);
            return r.stage == Stage.FIGHT && by instanceof ServerPlayerEntity && r.enemy(t) && r.up(true).size() > 1 && r.blow == null;
        };
    }

    private static final String TRIES = "dream_tries";
    private static final Map<UUID, Integer> AGAINS = new HashMap<>();

    private static void log(ServerPlayerEntity p, String what) {
        KataCore.LOG.info("Dream ({}): {}", p.getName().getString(), what);
    }

    private static void send(ServerPlayerEntity p, CustomPayload m) {
        if (ServerPlayNetworking.canSend(p, m.getId())) ServerPlayNetworking.send(p, m);
    }

    private static void scene(ServerPlayerEntity p, int what) {
        send(p, new Scene(what, -1, -1));
    }

    /** Only the screen gone dark (whatever's next lifts it). */
    static void dark(ServerPlayerEntity p) {
        scene(p, GONE);
    }

    private static void stage(ServerPlayerEntity p, Run r, Stage to) {
        r.stage = to;
        r.since = p.getServer().getTicks();
        log(p, "stage " + to);
    }

    // ---- getting there and back ----

    /** From anywhere. Goes on to Waking.begin once the screen's black. */
    public static void begin(ServerPlayerEntity p) {
        if (in(p)) return;
        AGAINS.remove(p.getUuid());
        ServerWorld w = p.getServer().getWorld(Tutorial.WORLD);
        if (w == null || !p.isAlive()) {
            log(p, "nowhere to dream: straight on to waking up");
            scene(p, GONE);
            Waking.begin(p);
            return;
        }
        if (Files.exists(file(p))) putBack(p);
        if (!keep(p)) { // (never in with nothing written of what they had)
            scene(p, GONE);
            Waking.begin(p);
            return;
        }
        Run r = new Run();
        r.who = p.getUuid();
        r.w = w;
        while (slotTaken(r.slot)) r.slot++;
        Story.set(p, Story.OPENING, Story.DREAM);
        RUNS.put(r.who, r);
        stage(p, r, Stage.FALLING);
        scene(p, FALLING);
    }

    /** From the start of it, but only to look at the fight again (or, ending: the end of it): there a couple of seconds before. */
    static void skip(ServerPlayerEntity p, boolean ending) {
        stop(p);
        begin(p);
        Run r = RUNS.get(p.getUuid());
        if (r != null) r.skip = ending ? Stage.ENDING : Stage.FIGHT;
    }

    /** The end of it the other way about: the boy's the one on top. */
    static void lose(ServerPlayerEntity p) {
        skip(p, true);
        Run r = RUNS.get(p.getUuid());
        if (r != null) r.lose = true;
    }

    static void allDown(ServerPlayerEntity p) {
        Run r = RUNS.get(p.getUuid());
        if (r != null && r.stage == Stage.FIGHT) for (Dummy d : r.up(true)) down(r, p, d, p);
    }

    private static boolean slotTaken(int n) {
        for (Run r : RUNS.values()) if (r.slot == n) return true;
        return false;
    }

    /** Out of it, back where they were. False if they weren't in one. */
    public static boolean stop(ServerPlayerEntity p) {
        Run r = RUNS.remove(p.getUuid());
        AGAINS.remove(p.getUuid());
        if (r == null && !Files.exists(file(p))) return false;
        if (r != null) clear(r);
        sides(p, null);
        putBack(p);
        scene(p, OFF);
        log(p, "stopped");
        return true;
    }

    /** Everybody in it gone, and nothing left going on between them. */
    private static void clear(Run r) {
        for (Dummy d : r.all) {
            Grapple.letGo(d);
            d.discard();
        }
        r.all.clear();
    }

    private static Path file(ServerPlayerEntity p) {
        return p.getServer().getSavePath(WorldSavePath.ROOT).resolve("kata_dreams").resolve(p.getUuid() + ".json");
    }

    /** What they have and where they are, written down; then whatever they carry put aside. */
    private static boolean keep(ServerPlayerEntity p) {
        try {
            p.stopRiding();
            Kit.stow(p);
            JsonObject o = new JsonObject();
            o.addProperty("world", p.getWorld().getRegistryKey().getValue().toString());
            o.addProperty("x", p.getX());
            o.addProperty("y", p.getY());
            o.addProperty("z", p.getZ());
            o.addProperty("yaw", p.getYaw());
            o.addProperty("pitch", p.getPitch());
            o.addProperty("health", p.getHealth());
            o.addProperty("food", p.getHungerManager().getFoodLevel());
            o.addProperty("mode", p.interactionManager.getGameMode().getName());
            JsonArray carried = new JsonArray();
            var ops = p.getRegistryManager().getOps(JsonOps.INSTANCE);
            for (int d : Kit.CARRY) {
                JsonObject c = new JsonObject();
                c.addProperty("slot", d);
                c.add("item", ItemStack.OPTIONAL_CODEC.encodeStart(ops, Kit.doll(p, d)).getOrThrow());
                carried.add(c);
            }
            o.add("carried", carried);
            Files.createDirectories(file(p).getParent());
            Files.writeString(file(p), o.toString());
        } catch (Exception e) {
            KataCore.LOG.error("Dream: couldn't write down what {} has, so there's no dream", p.getName().getString(), e);
            return false;
        }
        for (int d : Kit.CARRY) Kit.carry(p, d, ItemStack.EMPTY);
        return true;
    }

    /** As they were before it, and where (if they're still out there). Each thing goes back in its own place, so nothing's ever there twice. */
    private static void putBack(ServerPlayerEntity p) {
        Path f = file(p);
        if (!Files.exists(f)) return;
        try {
            JsonObject o = JsonParser.parseString(Files.readString(f)).getAsJsonObject();
            var ops = p.getRegistryManager().getOps(JsonOps.INSTANCE);
            for (JsonElement e : o.getAsJsonArray("carried")) {
                JsonObject c = e.getAsJsonObject();
                Kit.carry(p, c.get("slot").getAsInt(), ItemStack.OPTIONAL_CODEC.parse(ops, c.get("item")).getOrThrow());
            }
            p.changeGameMode(GameMode.byName(o.get("mode").getAsString(), GameMode.SURVIVAL));
            p.setHealth(Math.max(1, Math.min(p.getMaxHealth(), o.get("health").getAsFloat())));
            p.getHungerManager().setFoodLevel(o.get("food").getAsInt());
            Fighting.settle(p);
            p.fallDistance = 0;
            if (Tutorial.in(p)) {
                ServerWorld w = p.getServer().getWorld(RegistryKey.of(RegistryKeys.WORLD, Identifier.of(o.get("world").getAsString())));
                if (w == null) w = p.getServer().getOverworld();
                p.teleport(w, o.get("x").getAsDouble(), o.get("y").getAsDouble(), o.get("z").getAsDouble(), o.get("yaw").getAsFloat(), o.get("pitch").getAsFloat());
            }
            p.getServer().getPlayerManager().saveAllPlayerData(); // (kept with it all back on them, before what was written is gone)
            Files.deleteIfExists(f);
        } catch (Exception e) {
            KataCore.LOG.error("Dream: couldn't give {} back what they had (it's in {})", p.getName().getString(), f, e);
            try {
                Files.move(f, f.resolveSibling(f.getFileName() + ".broken"), java.nio.file.StandardCopyOption.REPLACE_EXISTING);
            } catch (Exception ignored) {
            }
        }
    }

    // ---- who's in it ----

    private static Dummy fighter(Run r, String name, int look, float size, float health, double x, double z, boolean enemy) {
        Vec3d at = r.at(x, z);
        float yaw = enemy ? 0 : 180;
        Dummy d = new Dummy(KataEntities.DUMMY, r.w);
        d.refreshPositionAndAngles(at.x, at.y, at.z, yaw, 0);
        d.setBodyYaw(yaw);
        d.setHeadYaw(yaw);
        d.setCustomName(Text.literal(name));
        d.setLook(look);
        d.setSize(size);
        d.skill = 0;
        d.respawn = false;
        d.side = (enemy ? "dream_them_" : "dream_us_") + r.slot;
        d.together = 3;
        d.setHome(BlockPos.ofFloored(at));
        d.ring = new Box(r.at(-DreamYard.W + 1, -DreamYard.D + 2).add(0, -2, 0), r.at(DreamYard.W - 1, DreamYard.D - 1).add(0, 8, 0));
        var hp = d.getAttributeInstance(EntityAttributes.GENERIC_MAX_HEALTH);
        if (hp != null) hp.setBaseValue(health);
        d.setHealth(health);
        d.life = new Life(r);
        d.direct(true); // (stood there, till it starts)
        r.w.spawnEntity(d);
        r.all.add(d);
        return d;
    }

    private static void people(Run r, ServerPlayerEntity p) {
        r.big = fighter(r, "Morioka Goro", Rival.BIG, 1.18f, 36, 1.35, LINE, true);
        r.second = fighter(r, "Sugawara Takeo", Rival.SECOND, 1.14f, 30, -1.35, LINE - 0.2, true);
        r.kid = fighter(r, Rival.NAME, Rival.LOOK, Rival.SIZE, 20, 0, LINE + 1.3, true);
        r.left = fighter(r, "Arai Haruki", Looks.of(0, Looks.SPIKY, 4, 0, Looks.BLAZER, Looks.BLUE), 1.0f, 24, -2.6, 5.4, false);
        r.right = fighter(r, "Mizuno Kazu", Looks.of(1, Looks.SHORT, 1, 3, Looks.GAKURAN, Looks.GOLD), 1.02f, 24, 2.6, 5.4, false);
        r.left.befriend(p);
        r.right.befriend(p);
    }

    /** How far down the yard the two big ones stand. */
    private static final double LINE = -2.6;

    /** With nobody to fight: stood waiting; or, out of it, sat where they ended up, watching the rest of it and feeling the back of their head. */
    private record Life(Run r) implements Dummy.Life {
        @Override
        public void tick(Dummy d) {
            LivingEntity at = d.out() && d.age / 70 % 3 == 2 ? null : r.big; // (and away from it now and then, at nothing)
            if (at != null) d.getLookControl().lookAt(at, 8, 30);
            d.stand();
        }

        @Override
        public boolean provoked(Dummy d, LivingEntity by) {
            return !d.out();
        }
    }

    /** Whose side the screen has everybody on; r null: nobody's. */
    private static void sides(ServerPlayerEntity p, Run r) {
        send(p, new BoutNet.Sides(false, r == null || r.left == null ? List.of() : List.of(r.left.getId(), r.right.getId()), true));
        if (r == null) send(p, new BoutNet.Focus(-1));
    }

    // ---- time ----

    private static void time(Run r, int now) {
        r.rate = r.rampFor <= 0 ? r.to : ease(r.from, r.to, (now - r.rampAt) / (float) r.rampFor);
        if (r.rate >= 1) {
            r.still = false;
            r.owed = 0;
            return;
        }
        r.owed += r.rate;
        r.still = r.owed < 1;
        if (!r.still) r.owed -= 1;
    }

    private static void pace(Run r, int now, float from, float to, int ms) {
        r.from = from;
        r.to = to;
        r.rampAt = now;
        r.rampFor = ms / 50;
    }

    // ---- tick by tick ----

    private static void tick(MinecraftServer s) {
        int now = s.getTicks();
        if (!AGAINS.isEmpty()) for (var e : new ArrayList<>(AGAINS.entrySet())) if (now >= e.getValue()) {
            AGAINS.remove(e.getKey());
            ServerPlayerEntity p = s.getPlayerManager().getPlayer(e.getKey());
            if (p != null) begin(p);
        }
        for (Run r : new ArrayList<>(RUNS.values())) {
            ServerPlayerEntity p = s.getPlayerManager().getPlayer(r.who);
            if (p == null) { // (left: they're put back when they're here again)
                RUNS.remove(r.who);
                clear(r);
                continue;
            }
            if (!p.isAlive()) continue;
            if (r.stage != Stage.FALLING && !Tutorial.in(p)) { // (taken off somewhere else in the middle of it)
                stop(p);
                continue;
            }
            try {
                run(p, r, now);
            } catch (Exception e) {
                KataCore.LOG.error("Dream ({}): went wrong at {}", p.getName().getString(), r.stage, e);
                finish(p, r);
            }
        }
    }

    private static void run(ServerPlayerEntity p, Run r, int now) {
        int t = now - r.since;
        p.getHungerManager().setFoodLevel(20);
        switch (r.stage) {
            case FALLING -> {
                if (t < 14) return; // (the screen's going dark)
                Vec3d at = r.at(0, 5);
                p.changeGameMode(GameMode.ADVENTURE);
                p.teleport(r.w, at.x, at.y, at.z, 180, 0);
                p.setHealth(p.getMaxHealth());
                stage(p, r, Stage.THERE);
            }
            case THERE -> {
                if (r.big == null) {
                    if (t < 20 || !DreamYard.loaded(r.w, FAR + r.slot * 1000) && t < 400) return;
                    if (!DreamYard.loaded(r.w, FAR + r.slot * 1000)) throw new IllegalStateException("the yard never loaded");
                    if (BUILT.add(r.slot)) {
                        DreamYard.build(r.w, FAR + r.slot * 1000);
                        log(p, "yard " + r.slot + " put down");
                    }
                    for (Dummy d : r.w.getEntitiesByClass(Dummy.class, new Box(r.at(-30, -25), r.at(30, 25).add(0, 30, 0)), d -> true)) d.discard();
                    people(r, p);
                    sides(p, r);
                    r.ready = false;
                    r.since = now;
                    return;
                }
                if (t < 15 || !r.ready && t < 240) return;
                Vec3d at = r.at(0, 5);
                p.networkHandler.requestTeleport(at.x, at.y, at.z, 180, 0);
                stage(p, r, Stage.HAZE);
                scene(p, HAZY);
            }
            case HAZE -> {
                for (Dummy d : r.all) look(d, r.enemy(d) ? p : r.kid);
                if (r.skip != null && t >= 15) {
                    scene(p, YOURS);
                    if (r.skip == Stage.FIGHT) {
                        stage(p, r, Stage.TIPS);
                        r.next = TIPS;
                        r.lookAt = now + 50;
                    } else {
                        // (only the boy left, and about to come running)
                        fight(p, r, now);
                        for (Dummy d : new Dummy[] {r.second, r.left, r.right, r.big}) {
                            Vec3d at = r.enemy(d) ? r.at(d == r.big ? 9 : -9, -7) : seat(r, d);
                            d.refreshPositionAndAngles(at.x, at.y, at.z, d.getYaw(), 0);
                            down(r, p, d, d == r.second ? r.left : null);
                        }
                        r.since = now - RUSHES + 40;
                    }
                    return;
                }
                if (t < 44) return;
                stage(p, r, Stage.FACEOFF);
                scene(p, FACING);
            }
            case FACEOFF -> {
                faceoff(p, r, t);
                if (t < GO) return;
                stage(p, r, Stage.RUSH);
                scene(p, COMING);
                send(p, new BoutNet.Focus(r.big.getId()));
                r.striker = r.big;
                r.lookAt = now;
                r.foldTill = now + 96;
                r.inNext = now + 400;
                scrap(r);
            }
            case RUSH, TIPS -> {
                r.fought += r.rate;
                sit(r);
                blows(p, r, (int) r.fought);
                // (off at slightly different moments, each of them out of what he was doing)
                if (r.stage == Stage.RUSH) {
                    if (t == LEFT_GOES) off(r.left, r.second);
                    if (t == SECOND_GOES) off(r.second, r.left);
                    if (t == RIGHT_GOES) {
                        off(r.right, r.big);
                        log(p, "the others are at it");
                    }
                }
                if (r.stage == Stage.TIPS || t > RIGHT_GOES) pairs(r, p, now);
                hang(r, p, now);
                tips(p, r, now);
            }
            case FIGHT -> {
                pairs(r, p, now);
                hang(r, p, now);
                sit(r);
                if (!r.later.isEmpty()) for (var e : new ArrayList<>(r.later.entrySet())) if (!Finisher.busy(e.getKey())) {
                    r.later.remove(e.getKey());
                    down(r, p, e.getKey(), e.getValue());
                }
                if (p.getHealth() < p.getMaxHealth() * LEAST) p.setHealth(p.getMaxHealth() * LEAST);
                inwards(r);
                if (won(p, r, t, now)) return;
                r.fought += r.rate;
                blows(p, r, (int) r.fought);
                if (Grapple.phaseOf(p) == 0) r.held = false;
            }
            case ENDING -> ending(p, r, t);
            case SLAM -> slam(p, r, t);
            case TOP -> top(p, r, t, now);
            case DARK -> {
                if (t >= 26) finish(p, r);
            }
        }
    }

    // ---- face to face ----

    /** Getting ready for it: the clip, how long it is and how long it takes going over into the run (seconds, as in its file), and when something cracks. */
    private record Ready(String clip, float length, float out, float... cracks) {
        /** Ticks from its start to where they're off out of it. */
        int ticks() {
            return Math.round((length - out) * 20);
        }
    }

    private static final Ready KNUCKLES = new Ready("kata:knuckles", 3.6f, 0.35f, 0.95f, 1.75f), STRETCH = new Ready("kata:stretch", 5.8f, 0.35f, 1.5f), ONE_TWO = new Ready("kata:one_two", 4.6f, 0.35f);
    private static final Ready SET = new Ready("kata:set", 3.6f, 0.35f), READY = new Ready("kata:ready", 3.4f, 0.35f);

    /** What the biggest does while the boy talks, and the other one: any of KNUCKLES, STRETCH, ONE_TWO. */
    private static final Ready BIG_DOES = KNUCKLES, SECOND_DOES = STRETCH;

    /** When it starts (ticks into it): the biggest first, and the others so long after him. */
    private static final int GO = 165, LEFT_GOES = 3, SECOND_GOES = 5, RIGHT_GOES = 9;
    /** When each thing's said, and when the boy's back between the other two. (The camera goes by the same times: see DreamView's RAIL. The biggest's hands meet as he answers.) */
    private static final int WHY = 12, HURT = 59, OURS = 102, THUMB = 70, BACK = 104, FOLD = 142;

    private static void faceoff(ServerPlayerEntity p, Run r, int t) {
        if (t == WHY) say(p, r.kid, Rival.WHY, HURT - WHY - 2);
        if (t == WHY - 2) KataApi.play(r.kid, "kata:point");
        if (t == HURT) say(p, r.kid, Rival.HURT, OURS - HURT - 2);
        if (t == THUMB) KataApi.play(r.kid, "kata:thumb");
        if (t == OURS) say(p, r.big, Rival.OURS, GO - OURS - 8);
        if (t == FOLD) KataApi.play(r.kid, "kata:fold");
        ready(r.big, BIG_DOES, t, GO);
        ready(r.second, SECOND_DOES, t, GO + SECOND_GOES);
        ready(r.left, SET, t, GO + LEFT_GOES);
        ready(r.right, READY, t, GO + RIGHT_GOES);
        // Backwards, in between them, his eyes on the player all the way.
        if (t >= BACK && t < GO) {
            double left = r.kid.getZ() - r.at(0, LINE - 0.9).z;
            r.kid.setVelocity(0, r.kid.getVelocity().y, left > 0.05 ? -2 * Math.min(0.085, left * 0.2) * MathHelper.clamp((t - BACK) / 5.0, 0.3, 1) : 0);
        }
        // Who looks at whom: at whoever's speaking, mostly; the two at the one they're here for; and one of yours over at you, and back.
        boolean boy = t < OURS;
        look(r.kid, t > THUMB + 8 && t < THUMB + 26 ? r.big : p);
        look(r.big, boy && t > HURT && t < HURT + 22 ? r.kid : p);
        look(r.second, t > WHY + 8 && t < WHY + 30 ? r.kid : t > OURS + 8 ? r.left : p);
        look(r.left, boy ? r.kid : t < OURS + 18 ? r.big : r.second);
        look(r.right, t >= HURT - 4 && t < HURT + 20 ? p : boy ? r.kid : r.big);
    }

    /** Started so that it's just going over into the run as they're off. */
    private static void ready(Dummy d, Ready what, int t, int goes) {
        int at = t - (goes - what.ticks());
        if (at == 0) KataApi.play(d, what.clip);
        for (float c : what.cracks) {
            int k = at - Math.round(c * 20);
            // (a knuckle, and one or two more just after it; a neck, lower and only the once)
            if (k == 0) crack(d, what == STRETCH ? 0.8f : 1.5f, 0.55f);
            if (what != STRETCH && (k == 2 || k == 3)) crack(d, 1.62f + 0.12f * k, 0.4f);
        }
    }

    private static void crack(Dummy d, float pitch, float loud) {
        Vec3d at = d.getPos().add(0, 1.2, 0);
        d.getWorld().playSound(null, at.x, at.y, at.z, SoundEvents.BLOCK_BONE_BLOCK_BREAK, SoundCategory.PLAYERS, loud, pitch);
        d.getWorld().playSound(null, at.x, at.y, at.z, SoundEvents.BLOCK_BAMBOO_WOOD_BUTTON_CLICK_ON, SoundCategory.PLAYERS, loud * 0.7f, Math.min(2, pitch * 1.15f));
    }

    private static void say(ServerPlayerEntity p, Dummy who, String text, int ticks) {
        send(p, new Line(who.getId(), who.getName().getString(), text, ticks));
        log(p, who.getName().getString() + ": " + text);
    }

    private static void look(Dummy d, LivingEntity at) {
        d.getLookControl().lookAt(at, 9, 30);
    }

    private static void off(Dummy d, LivingEntity at) {
        d.direct(false);
        d.engage(at, 200);
    }

    // ---- the boy, in the fight ----

    /**
     * He keeps out of it, a few steps behind the others, and calls out; goes in for a moment when somebody already has their hands full,
     * and comes away again. Gone for, or with nobody left in front of him, he fights.
     */
    private static void hang(Run r, ServerPlayerEntity p, int now) {
        Dummy k = r.kid;
        if (k.out() || r.later.containsKey(k) || r.blow != null && (r.blow.by == k || r.blow.on == k) || r.stage != Stage.FIGHT && k == r.striker || k == r.rush || !free(k)) return;
        LivingEntity near = p;
        for (Dummy d : r.up(false)) if (k.squaredDistanceTo(d) < k.squaredDistanceTo(near)) near = d;
        double far = k.distanceTo(near);
        if (r.up(true).size() == 1 || far < 2.4 || k.hurtTime > 0) {
            r.inTill = Math.max(r.inTill, now + 60);
            r.inOn = near;
        }
        Random n = p.getRandom();
        if (now >= r.inTill && now >= r.inNext && r.stage == Stage.FIGHT) {
            List<LivingEntity> busy = new ArrayList<>(r.up(false));
            busy.add(p);
            busy.removeIf(e -> Grapple.busy(e) || r.up(true).stream().noneMatch(d -> d != k && d.foe() == e && d.distanceTo(e) < 3));
            r.inNext = now + 40;
            if (!busy.isEmpty()) {
                r.inOn = busy.get(n.nextInt(busy.size()));
                r.inTill = now + 60 + n.nextInt(40);
                r.inNext = r.inTill + 90 + n.nextInt(90);
                log(p, k.getName().getString() + " goes in on " + r.inOn.getName().getString() + ", who's busy");
            }
        }
        if (now < r.inTill) {
            if (k.acting()) {
                KataApi.stop(k);
                k.direct(false);
                k.engage(r.inOn, 200);
            } else if (now % 8 == 0 && !(r.inOn instanceof Dummy o && o.out())) k.engage(r.inOn, 200);
            return;
        }
        if (!k.acting()) {
            k.calm();
            k.direct(true);
            r.goadAt = Math.max(r.goadAt, now + 30);
        }
        look(k, near);
        if (now < r.foldTill) return;
        if (far < 4.2 || far > 8) {
            Vec3d off = k.getPos().subtract(near.getPos()).multiply(1, 0, 1).normalize(), to = near.getPos().add(off.multiply(6));
            Vec3d mid = r.at(0, 0);
            double x = MathHelper.clamp(to.x - mid.x, -DreamYard.W + 4, DreamYard.W - 4), z = MathHelper.clamp(to.z, -DreamYard.D + 4, DreamYard.D - 4);
            // (no more room behind him: round the side of them)
            if (far < 4.2 && Math.abs(x + mid.x - to.x) + Math.abs(z - to.z) > 2) {
                Vec3d side = new Vec3d(-off.z, 0, off.x), in = mid.subtract(near.getPos());
                if (side.dotProduct(in) < 0) side = side.negate();
                x = near.getX() - mid.x + side.x * 6;
                z = near.getZ() + side.z * 6;
            }
            k.actGo(r.at(x, z), far < 3.3 ? 0.24 : 0.14);
            return;
        }
        Vec3d to = near.getPos().subtract(k.getPos());
        k.actGo(k.getPos(), 0.1);
        k.setYaw(MathHelper.stepUnwrappedAngleTowards(k.getYaw(), (float) Math.toDegrees(Math.atan2(-to.x, to.z)), 12));
        k.setBodyYaw(k.getYaw());
        if (r.stage != Stage.FIGHT || now < r.goadAt) return;
        r.goadAt = now + 170 + n.nextInt(130);
        KataApi.play(k, "kata:taunt");
        say(p, k, Rival.GOADS[n.nextInt(Rival.GOADS.length)], 52);
    }

    /** Who's fighting whom, looked at again now and then. (The boy sees to himself: see hang.) */
    private static void pairs(Run r, ServerPlayerEntity p, int now) {
        if (now % 8 != 0) return;
        for (Dummy d : r.all) {
            if (d.out() || d.acting() || d == r.kid || d == r.right && !r.barged && r.stage != Stage.FIGHT) continue;
            LivingEntity on;
            if (r.enemy(d)) {
                Dummy own = d != r.second ? null : !r.left.out() ? r.left : r.right;
                on = own == null || own.out() ? p : own;
            } else on = now < r.inTill && r.inOn == d && !r.kid.out() ? r.kid : !r.second.out() ? r.second : !r.big.out() ? r.big : r.kid;
            if (on instanceof Dummy o && o.out()) continue;
            d.engage(on, 200);
        }
    }

    // ---- the tips ----

    private static void tips(ServerPlayerEntity p, Run r, int now) {
        if (r.tip >= 0) {
            if (now - r.tipAt > 20 * 90) { // (gone from the keyboard, or the key's on nothing)
                log(p, "tip " + r.tip + " let go by itself");
                did(p, r.tip, 2);
                scene(p, YOURS);
            }
            return;
        }
        if (r.next >= TIPS) {
            if (Grapple.phaseOf(p) != 0 && !r.held) {
                r.held = true;
                send(p, new Tip(HOLDING, 0));
            }
            if (now < r.lookAt) return;
            fight(p, r, now);
            return;
        }
        if (now < r.lookAt) return;
        int looked = now - r.lookAt;
        boolean down = Fighting.limp(p, 1000) || Finisher.busy(p) || Grapple.busy(p) || p.age < 20;
        if (down && looked < 160) return;
        if (r.striker == null || r.striker.out()) r.striker = nearest(r, p);
        if (r.striker == null || looked > 400) { // (it just won't come off: on without it)
            log(p, "tip " + r.next + " never came up: passed over");
            r.tip = r.next;
            did(p, r.tip, 2);
            scene(p, YOURS);
            return;
        }
        if (r.blow != null && r.striker == r.blow.by && !r.big.out()) r.striker = r.big; // (he's seeing to a friend)
        if (!r.barged && barge(r, now, looked)) return;
        Dummy d = r.striker;
        double far = Math.sqrt(d.squaredDistanceTo(p));
        switch (r.next) {
            case DODGE, GUARD -> {
                int in = d.strikeIn();
                if (r.struck && in >= 0) {
                    // Slowing takes up some of the ticks that are left: so it's stood still with the fist two or three from them.
                    if (in > 7) return;
                    if (ready(p, r, now)) show(p, r, now, r.next, 100 * Math.max(1, in - 2));
                    else { // (they couldn't do anything about it: he thinks better of it, and comes again)
                        KataApi.stop(d);
                        r.struck = false;
                        hush(p, r, now);
                    }
                    return;
                }
                if (r.struck) r.struck = false; // (knocked out of it, or it's gone by: again)
                if (d.down() > 0 || d.staggered() > 0) {
                    if (looked > 60) r.striker = other(r, p, d);
                    return;
                }
                if (!d.acting()) d.direct(true);
                if (far > 2.7) d.actGo(p.getPos(), r.next == DODGE ? 0.33 : 0.26);
                else if (!ready(p, r, now)) {
                    d.actGo(d.getPos(), 0.1);
                    if (!r.free) hush(p, r, now);
                } else {
                    hush(p, r, now);
                    d.actStrike(p, move(r.next == DODGE ? "overhand" : "straight"), 1);
                    r.struck = true;
                    if (r.next == DODGE) log(p, "the punch is on its way");
                }
            }
            case LIGHT, HEAVY -> {
                if (d.down() > 0) {
                    if (looked > 50) r.striker = other(r, p, d);
                    return;
                }
                bring(d, p, 1.7);
                if (far < 2.3 && looked > 4 || looked > 80) {
                    if (!clear(p, r, now)) return;
                    d.opened(40);
                    send(p, new BoutNet.Focus(d.getId()));
                    show(p, r, now, r.next, 250);
                }
            }
            case LOCK -> {
                if (!clear(p, r, now)) return;
                if (d.acting()) d.direct(false);
                show(p, r, now, LOCK, 250);
            }
            case GRAB -> {
                if (d.down() > 0) {
                    if (looked > 50) r.striker = other(r, p, d);
                    return;
                }
                bring(d, p, 1.35);
                if (far < 1.7 && looked > 4 || looked > 90) {
                    if (!clear(p, r, now)) return;
                    d.opened(60);
                    send(p, new BoutNet.Focus(d.getId()));
                    show(p, r, now, GRAB, 250);
                }
            }
        }
    }

    /** The one on the right, on his way to the player, has their friend on that side run at him: not round him, straight through him. True: still at it. */
    private static boolean barge(Run r, int now, int looked) {
        Dummy b = r.big, f = r.right;
        if (r.striker != b || f.out() || looked > 50) {
            r.barged = true;
            return false;
        }
        if (!b.acting()) b.direct(true);
        if (r.bargeAt < 0) {
            if (b.distanceTo(f) > 2.3) b.actGo(f.getPos(), 0.33);
            else {
                b.actStrike(f, move("hook"), 1);
                r.bargeAt = now;
            }
            return true;
        }
        if (b.strikeIn() >= 0 && now - r.bargeAt < 16) return true;
        // (off to his own side of it, out of the way)
        double out = f.getX() < r.at(0, 0).x ? -1 : 1;
        Fighting.settle(f);
        Fighting.knockdown(f, new Vec3d(0.42 * out, 0.2, 0.12));
        f.getWorld().playSound(null, f.getX(), f.getY(), f.getZ(), SoundEvents.ENTITY_PLAYER_ATTACK_KNOCKBACK, SoundCategory.PLAYERS, 1, 0.8f);
        r.barged = true;
        return false;
    }

    /** The two friends are no fighters, only there for them: one after the other they're beaten, both of them inside eight seconds. */
    private static void scrap(Run r) {
        plan(r, r.second, r.left);
        plan(r, r.second, r.right);
        r.planAt = 62;
    }

    /** Time only slows for a tip once they could do it there and then: not in the middle of some other move. */
    private static boolean clear(ServerPlayerEntity p, Run r, int now) {
        if (!r.free) hush(p, r, now);
        return ready(p, r, now);
    }

    /** Nothing going on with them, nor just done to them. */
    private static boolean ready(ServerPlayerEntity p, Run r, int now) {
        return r.free && now - r.freeAt > 3 && p.hurtTime == 0 && p.isOnGround() && !Fighting.limp(p, 1000) && !Finisher.busy(p) && !Grapple.busy(p);
    }

    private static void hush(ServerPlayerEntity p, Run r, int now) {
        if (now - r.hushed < 10) return;
        r.hushed = now;
        send(p, new Tip(HUSH, 0));
    }

    private static Fighting.Move move(String id) {
        Fighting.Move m = Fighting.byId(id);
        return m == null ? Fighting.byId("straight") : m;
    }

    /** Up to them, open, doing nothing else. */
    private static void bring(Dummy d, ServerPlayerEntity p, double near) {
        if (!d.acting()) d.direct(true);
        Vec3d off = d.getPos().subtract(p.getPos()).multiply(1, 0, 1);
        if (off.length() > near + 0.3) d.actGo(p.getPos().add(off.normalize().multiply(near)), off.length() > 4 ? 0.3 : 0.17);
    }

    private static Dummy nearest(Run r, LivingEntity to) {
        Dummy best = null;
        for (Dummy d : r.up(true)) if (best == null || d.squaredDistanceTo(to) < best.squaredDistanceTo(to)) best = d;
        return best;
    }

    /** Somebody else for it (or them still, if there's nobody on their feet). */
    private static Dummy other(Run r, LivingEntity to, Dummy not) {
        Dummy best = null;
        for (Dummy d : r.up(true)) if (d != not && d.down() <= 0 && (r.blow == null || d != r.blow.by) && (best == null || d.squaredDistanceTo(to) < best.squaredDistanceTo(to))) best = d;
        if (best == null) return not;
        not.direct(false);
        return best;
    }

    private static void show(ServerPlayerEntity p, Run r, int now, int tip, int ms) {
        r.tip = tip;
        r.tipAt = now;
        pace(r, now, r.rate, 0, ms);
        send(p, new Tip(tip, ms));
        log(p, "tip " + tip + " up");
    }

    private static void did(ServerPlayerEntity p, int tip, int how) {
        Run r = RUNS.get(p.getUuid());
        if (r == null) return;
        if (tip == -2) {
            if (how == 1 && !r.free) r.freeAt = p.getServer().getTicks();
            r.free = how == 1;
            return;
        }
        if (tip < 0) {
            r.ready = true;
            return;
        }
        if (tip != r.tip) return;
        int now = p.getServer().getTicks();
        if (how == 0) pace(r, now, r.rate, 0, 200);
        else if (how == 1) pace(r, now, BUSY, BUSY, 0);
        else {
            log(p, "tip " + tip + " done");
            pace(r, now, Math.max(r.rate, JUMP), 1, AGAIN);
            r.tip = -1;
            r.next = tip + 1;
            r.struck = false;
            r.lookAt = now + (tip == DODGE ? 14 : tip == GUARD ? 44 : tip == GRAB ? 130 : 32);
            if (tip == DODGE) stage(p, r, Stage.TIPS);
            // (the one they've been shown it on is back in the fight, unless he's wanted again straight away)
            if (tip >= LOCK && tip != GRAB && r.striker != null) r.striker.direct(false);
            if (tip == GUARD) r.striker = null;
        }
    }

    // ---- the fight ----

    private static double softness(Run r, LivingEntity e) {
        if (r.stage == Stage.TIPS || r.stage == Stage.RUSH) return e instanceof ServerPlayerEntity ? 0.25 : 0.3;
        if (r.stage != Stage.FIGHT) return 0.01;
        if (e instanceof ServerPlayerEntity p) return p.getHealth() <= p.getMaxHealth() * LEAST + 0.1f ? 0.01 : 0.6;
        return r.enemy(e) ? 1 : 0.4;
    }

    /** So many clean hits of the player's and they're down; the health (of 1) nobody takes the player under. */
    private static final int ENOUGH = 4, ENOUGH_BIG = 5;
    private static final float LEAST = 0.25f;
    /** Ticks into the fight: the friends are hurried out of it; whoever's hit next is the last; whoever's nearest comes running, and is caught. */
    private static final int HURRY = 560, READY_BY = 700, RUSHES = 880, LINGERS = 200;
    /** The player can be beaten in it. (Off: it's their first. On, it ends out of their own eyes instead.) */
    private static final boolean CAN_LOSE = false;
    /** However it's gone, it's over by now (ticks of fighting). */
    private static final int TOO_LONG = 1400;

    /** The last of them to go down, or the nearest of those lying there. */
    private static Dummy fell(Run r, LivingEntity p) {
        if (r.fell != null && r.fell.isAlive() && !r.fell.isRemoved()) return r.fell;
        Dummy best = null;
        for (Dummy d : r.all) if (r.enemy(d) && d.isAlive() && !d.isRemoved() && (best == null || d.squaredDistanceTo(p) < best.squaredDistanceTo(p))) best = d;
        return best;
    }

    /** A blow that would take somebody fighting into a wall takes them along it instead, towards the middle. */
    private static Vec3d turned(Run r, Entity e, Vec3d v) {
        if (r.stage != Stage.FIGHT && r.stage != Stage.TIPS || e instanceof Dummy d && (d.out() || !r.enemy(d))) return v;
        Vec3d at = e.getPos().subtract(r.at(0, 0));
        double x = v.x, z = v.z;
        if (Math.abs(at.x) > DreamYard.W - NEAR_WALL && x * at.x > 0) {
            z -= Math.signum(at.z) * Math.abs(x) * 0.8;
            x = -0.25 * x;
        }
        if (Math.abs(at.z) > DreamYard.D - NEAR_WALL && z * at.z > 0) {
            x -= Math.signum(at.x) * Math.abs(z) * 0.8;
            z = -0.25 * z;
        }
        return new Vec3d(x, v.y, z);
    }

    private static final double NEAR_WALL = 4;

    /** And nobody left on their feet backs off any further into one. */
    private static void inwards(Run r) {
        for (Dummy d : r.up(true)) {
            if (d.acting() || d.down() > 0 || Grapple.busy(d)) continue;
            Vec3d at = d.getPos().subtract(r.at(0, 0)), v = d.getVelocity();
            boolean x = Math.abs(at.x) > DreamYard.W - NEAR_WALL && v.x * at.x > 0, z = Math.abs(at.z) > DreamYard.D - NEAR_WALL && v.z * at.z > 0;
            if (x || z) d.setVelocity(x ? -0.06 * Math.signum(at.x) : v.x, v.y, z ? -0.06 * Math.signum(at.z) : v.z);
        }
    }

    /** Nobody's to be put down yet: that would leave only the one, with the friends having had none of them. */
    private static boolean early(Run r) {
        return false;
    }

    /**
     * It gets won, whoever's playing: a few clean hits put anybody down; with the friends out, those left are nearly done for and come one
     * at a time; after a while the next hit or hold is the end of it; and for somebody who does nothing at all, the one that's nearest
     * comes running at them and has his fist caught. True: it's over.
     */
    private static boolean won(ServerPlayerEntity p, Run r, int t, int now) {
        List<Dummy> up = r.up(true);
        if (r.lose && t > 20) {
            end(p, r, r.kid, p);
            return true;
        }
        if (up.isEmpty() || t > TOO_LONG) {
            if (!r.later.isEmpty() && t <= TOO_LONG) return false; // (the last of them still in a finisher: a moment yet)
            // All of them down at once, or it's just gone on: whoever fell nearest is the one it's finished with.
            Dummy d = up.isEmpty() ? fell(r, p) : nearest(r, p);
            if (d == null) throw new IllegalStateException("nobody left to finish it with");
            log(p, (up.isEmpty() ? "all down: " : "gone on too long: ") + d.getName().getString() + " is the last");
            r.later.clear();
            d.out(false, false);
            d.through(false);
            r.caught = false;
            end(p, r, p, d);
            return true;
        }
        if (!r.alone && r.up(false).isEmpty()) {
            r.alone = true;
            for (Dummy d : up) {
                d.setHealth(Math.min(d.getHealth(), d.getMaxHealth() / 3));
                d.together = 1;
                d.skill = 1;
            }
            log(p, "on their own now, " + up.size() + " left, nearly done for");
        }
        boolean last = r.alone && up.size() == 1 && r.later.isEmpty(), any = t >= READY_BY;
        if (t == READY_BY) {
            r.hits.clear();
            log(p, "the next hit's the last");
        }
        if ((last || any) && !Finisher.busy(p)) {
            if (Grapple.phaseOf(p) != 0) for (Dummy d : up) if (Grapple.busy(d) && Grapple.phaseOf(d) == 0 && d.distanceTo(p) < 3) {
                log(p, "got hold of " + d.getName().getString());
                end(p, r, p, d);
                return true;
            }
            for (Dummy d : up) if (r.hits.getOrDefault(d, 0) >= (any ? 1 : d == r.big ? ENOUGH_BIG : ENOUGH)) {
                end(p, r, p, d);
                return true;
            }
        } else if (!last && up.size() > 1) for (Dummy d : up) { // (the only one up, with another still being finished, is the last: see to him when that is)
            if (r.hits.getOrDefault(d, 0) < (d == r.big ? ENOUGH_BIG : ENOUGH)) continue;
            if (r.blow != null && r.blow.by == d) over(r, now, p);
            if (Finisher.busy(d)) r.later.put(d, p);
            else down(r, p, d, p);
            break;
        }
        if (last && r.lastAt < 0) r.lastAt = t;
        if (t < RUSHES && (r.lastAt < 0 || t < r.lastAt + LINGERS)) return false; // (the last one doesn't hang about)
        if (r.rush == null || r.rush.out()) {
            if (r.blow != null) over(r, now, p);
            r.rush = nearest(r, p);
            if (r.rush == null) return false;
            r.rushAt = now;
            for (Dummy d : r.up(true)) if (d != r.rush) {
                d.calm();
                d.direct(true);
            }
            r.rush.direct(true);
            log(p, r.rush.getName().getString() + " comes running");
        }
        Dummy d = r.rush;
        int in = d.strikeIn();
        if (in >= 0 && in <= 2 && d.distanceTo(p) < 3 || now - r.rushAt > 90) {
            r.caught = true;
            log(p, "caught it");
            Fighting.stagger(d, 20);
            r.w.playSound(null, p.getX(), p.getY(), p.getZ(), SoundEvents.ENTITY_PLAYER_ATTACK_STRONG, SoundCategory.PLAYERS, 1, 0.65f);
            end(p, r, p, d);
            return true;
        }
        if (in >= 0 || d.down() > 0 || d.staggered() > 0 || Fighting.limp(p, 1000)) return false;
        if (d.distanceTo(p) > 2.6) d.actGo(p.getPos(), 0.33);
        else d.actStrike(p, move("overhand"), 1);
        return false;
    }

    private static void fight(ServerPlayerEntity p, Run r, int now) {
        for (Dummy d : r.up(true)) if (d.acting()) d.direct(false);
        stage(p, r, Stage.FIGHT);
        r.big.skill = r.second.skill = 2;
        r.kid.skill = 1;
        r.left.skill = r.right.skill = 0;
        for (Dummy d : r.up(true)) d.ring = new Box(r.at(-DreamYard.W + 3, -DreamYard.D + 3).add(0, -2, 0), r.at(DreamYard.W - 3, DreamYard.D - 3).add(0, 8, 0));
        if (r.fought == 0) scrap(r);
        r.inNext = now + 60;
        r.goadAt = now + 50;
    }

    private static void plan(Run r, Dummy by, Dummy on) {
        r.plan.add(new Dummy[] {by, on});
    }

    /** One of the two friends, or one of the three, put down for good by another: seen to, one after another. */
    private static void blows(ServerPlayerEntity p, Run r, int now) {
        List<Dummy> friends = r.up(false), enemies = r.up(true);
        boolean late = enemies.size() == 1 && !friends.isEmpty(); // (only the last one left, and somebody of yours still up: now, then)
        if (r.rush != null) return;
        if (r.blow == null) {
            if (now < r.planAt && !(late && now > r.planAt - 200 && now % 20 == 0)) return;
            Dummy by = null, on = null;
            while (on == null && !r.plan.isEmpty()) {
                Dummy[] q = r.plan.poll();
                if (q[1].out() || r.enemy(q[1]) && (q[0].out() || enemies.size() < 2)) continue;
                by = q[0];
                on = q[1];
            }
            if (on == null) {
                if (friends.isEmpty()) return;
                on = friends.get(0);
            }
            if (by == null || by.out()) by = nearest(r, on);
            if (by == null) return;
            if (!free(by) || !free(on)) { // (not out of the middle of something: a moment, and the same again)
                r.plan.addFirst(new Dummy[] {by, on});
                r.planAt = now + 6;
                return;
            }
            Blow b = r.blow = new Blow();
            b.by = by;
            b.on = on;
            b.since = now;
            // Off to the side: whichever they're on; a friend, over towards where he'll sit.
            double x = r.enemy(on) ? on.getX() - r.at(0, 0).x : on == r.left ? -1 : 1;
            b.spot = r.at(x < 0 ? -DreamYard.W + 5.5 : DreamYard.W - 5.5, r.enemy(on) ? MathHelper.clamp(on.getZ(), -5, 6) : 6.5);
            by.direct(true);
            on.direct(true);
            log(p, by.getName().getString() + " goes for " + on.getName().getString());
            return;
        }
        Blow b = r.blow;
        int t = now - b.since;
        if (b.by.out() || b.on.out()) { // (one of them's been put out meanwhile)
            over(r, now, p);
            return;
        }
        if (t > (r.enemy(b.on) ? 70 : 42)) { // (never got there: it's whoever's nearest that did it)
            down(r, p, b.on, b.by);
            over(r, now, p);
            return;
        }
        if (b.thrown) {
            if (b.by.strikeIn() >= 0) return;
            if (b.by.distanceTo(b.on) < 3.2) {
                down(r, p, b.on, b.by);
                over(r, now, p);
            } else b.thrown = false;
            return;
        }
        if (b.by.down() > 0 || b.by.staggered() > 0 || b.on.down() > 0) return;
        double far = b.by.distanceTo(b.on);
        boolean placed = t > 60 || !r.enemy(b.on) || b.on.getPos().subtract(b.spot).horizontalLength() < 2;
        if (!placed) b.on.actGo(b.spot, 0.15); // (backed off that way)
        else b.on.actGo(b.on.getPos(), 0.1);
        if (far > 2.3 || !placed) {
            Vec3d to = b.on.getPos().subtract(b.by.getPos()).multiply(1, 0, 1);
            if (far > 1.9) b.by.actGo(b.on.getPos().subtract(to.normalize().multiply(1.5)), far > 4 ? 0.3 : 0.19);
        } else {
            b.by.actStrike(b.on, move("overhand"), 1);
            b.thrown = true;
        }
    }

    private static boolean free(Dummy d) {
        return !Grapple.busy(d) && !Finisher.busy(d) && !Pummel.under(d) && !Pummel.giving(d) && d.down() <= 0;
    }

    private static void over(Run r, int now, ServerPlayerEntity p) {
        for (Dummy d : new Dummy[] {r.blow.by, r.blow.on}) if (!d.out()) d.direct(false);
        r.blow = null;
        r.planAt = now + 22;
    }

    /** Put down for good: a friend to sit it out, one of the others to lie there. */
    private static void down(Run r, ServerPlayerEntity p, Dummy d, Entity by) {
        if (d.out()) return;
        Vec3d mid = r.at(0, 0), way = by == null ? d.getPos().subtract(mid) : d.getPos().subtract(by.getPos());
        way = way.multiply(1, 0, 1);
        way = way.lengthSquared() < 1e-3 ? new Vec3d(1, 0, 0) : way.normalize();
        // (more to the side than wherever the blow would have had them: out of everybody's way)
        way = way.multiply(0.5).add(d.getX() < mid.x ? -0.5 : 0.5, 0, 0).normalize();
        Grapple.letGo(d);
        d.direct(false);
        Fighting.settle(d);
        Fighting.knockdown(d, way.multiply(0.5).add(0, 0.24, 0));
        d.setHealth(Math.max(1, d.getHealth()));
        d.befriend(null);
        d.out(true, r.enemy(d));
        if (r.enemy(d)) r.fell = d;
        d.through(true);
        if (!r.enemy(d)) d.getWorld().playSound(null, d.getX(), d.getY(), d.getZ(), SoundEvents.ENTITY_PLAYER_ATTACK_KNOCKBACK, SoundCategory.PLAYERS, 0.9f, 0.8f);
        else if (by == r.left || by == r.right) r.helped++;
        sides(p, r);
        log(p, d.getName().getString() + (r.enemy(d) ? " is out cold, " : " is sitting it out, ") + r.up(true).size() + " of them and " + r.up(false).size() + " friends still up");
    }

    /** Where a friend who's out sits: by his own side's wall, each in his own corner, clear of wherever it's finished (see ending). */
    private static Vec3d seat(Run r, Dummy d) {
        return r.at(d == r.left ? -9.5 : 9.5, 10);
    }

    /** The beaten: the friends over to the side on their own feet, and sat down there; the others kept where they lie. */
    private static void sit(Run r) {
        for (Dummy d : r.all) {
            if (!d.out()) continue;
            if (r.enemy(d)) {
                d.keepDown(40);
                continue;
            }
            if (d.seated() || d.down() > 0) continue;
            Vec3d at = seat(r, d), to = r.at(0, 0).subtract(at);
            int now = r.w.getServer().getTicks(), since = r.walking.computeIfAbsent(d, x -> now);
            if (d.getPos().subtract(at).horizontalLength() > 0.6 && now - since < 20 * 14) {
                if (!d.acting()) d.direct(true);
                d.actGo(at, 0.125);
                continue;
            }
            d.direct(false);
            d.settle(Dummy.DAZED, at, (float) Math.toDegrees(Math.atan2(-to.x, to.z)));
        }
    }

    /** Would have died of it. */
    private static void beaten(Run r, LivingEntity e, Entity by) {
        ServerPlayerEntity p = r.w.getServer().getPlayerManager().getPlayer(r.who);
        if (p == null || r.stage != Stage.FIGHT) {
            e.setHealth(r.stage.ordinal() < Stage.ENDING.ordinal() ? Math.max(6, e.getMaxHealth() * 0.4f) : 1);
            return;
        }
        if (e == p) {
            if (!CAN_LOSE) {
                p.setHealth(p.getMaxHealth() * LEAST);
                return;
            }
            p.setHealth(1);
            Dummy w = by instanceof Dummy d && r.enemy(d) && !d.out() ? d : nearest(r, p);
            if (w != null) end(p, r, w, p);
            return;
        }
        Dummy d = (Dummy) e;
        d.setHealth(1);
        if (d.out() || r.later.containsKey(d)) return;
        boolean last = r.enemy(d) && r.up(true).size() == 1;
        if (!r.enemy(d)) { // (a friend: not before they've had one of the others)
            if (r.helped == 0) d.setHealth(6);
            else down(r, p, d, by);
        } else if (!last && early(r) && by != r.left && by != r.right) { // (beaten; he goes down in a moment: see won)
            d.setHealth(2);
            r.hits.put(d, 9);
        }
        else if (!last) {
            // (the friends don't do it all, and never the biggest or the boy)
            if (by != p && (r.helped >= 2 || d == r.big || d == r.kid)) d.setHealth(4);
            else if (Finisher.busy(d)) r.later.put(d, by);
            else down(r, p, d, by);
        } else if (by == p && r.up(false).isEmpty() && r.later.isEmpty()) end(p, r, p, d);
        else d.setHealth(by == p ? 2 : 4); // (not till it's only the two of them, and only by you)
    }

    // ---- the end of it ----

    private static void end(ServerPlayerEntity p, Run r, LivingEntity winner, LivingEntity loser) {
        r.winner = winner;
        r.loser = loser;
        r.blow = null;
        log(p, winner == p ? "won" : "lost to " + winner.getName().getString());
        KataApi.stop(r.kid);
        Grapple.letGo(p);
        Grapple.letGo(winner == p ? loser : winner);
        stage(p, r, Stage.ENDING);
        scene(p, OVER);
    }

    /** The blow that did it seen out; everybody else leaves off; whoever's had it up on their feet, just, and come to hand. */
    private static void ending(ServerPlayerEntity p, Run r, int t) {
        sit(r);
        for (Dummy d : r.all) if (d != r.loser && !d.out()) {
            d.calm();
            if (!d.acting()) d.direct(true);
        }
        if (r.winner instanceof Dummy d && (d.down() > 0 || d.out()) && nearest(r, p) instanceof Dummy o) r.winner = o;
        if (r.loser instanceof Dummy d) {
            d.calm();
            d.setHealth(Math.max(1, d.getHealth()));
            if (!d.acting()) d.direct(true);
            if (t == 8 && d.down() > 26) d.settled(); // (up off the ground: there's no more in him than that)
            double far = d.distanceTo(r.winner);
            if (d.down() <= 0 && d.staggered() <= 0 && far > 1.5 && t % 5 == 0) d.actGo(r.winner.getPos(), far > 4 ? 0.24 : 0.11);
        } else if (r.winner instanceof Dummy d && d.down() <= 0 && d.distanceTo(p) > 1.4) { // (and come for the player, if it's them)
            if (!d.acting()) d.direct(true);
            d.actGo(p.getPos(), d.distanceTo(p) > 4 ? 0.3 : 0.16);
        }
        boolean busy = Finisher.busy(r.winner) || Finisher.busy(r.loser) || Fighting.limp(r.winner, 1000) || r.loser == p && Fighting.limp(p, 1000) || r.winner instanceof Dummy d && (d.down() > 0 || d.staggered() > 0),
            there = r.loser.distanceTo(r.winner) < 1.9 && !(r.loser instanceof Dummy d && d.down() > 0);
        if (t < (r.caught ? 6 : 9) || (busy || !there) && t < 80) return;
        // Out from the walls and what stands along them, and not over where the friends sit: there's room all round for what's coming.
        Vec3d mid = r.at(0, 0), at = r.winner.getPos(), way = r.loser.getPos().subtract(at).multiply(1, 0, 1);
        way = way.lengthSquared() < 1e-3 ? Vec3d.fromPolar(0, r.winner.getYaw()) : way.normalize();
        Vec3d in = new Vec3d(MathHelper.clamp(at.x, mid.x - 8.5, mid.x + 8.5), at.y, MathHelper.clamp(at.z, -6.5, 4));
        if (in.squaredDistanceTo(at) > 0.01) at = in;
        else if (Math.abs(at.x + way.x * 3 - mid.x) > 9.5 || at.z + way.z * 3 < -7.5 || at.z + way.z * 3 > 6) way = mid.subtract(at).multiply(1, 0, 1).normalize();
        float yaw = (float) Math.toDegrees(Math.atan2(-way.x, way.z));
        if (r.winner != p) {
            r.winner.refreshPositionAndAngles(at.x, DreamYard.G, at.z, yaw, 0);
            r.winner.setBodyYaw(yaw);
            r.winner.setHeadYaw(yaw);
        } else if (at == in) p.networkHandler.requestTeleport(at.x, Math.max(at.y, p.getY()), at.z, yaw, 0);
        if (r.loser != p && (r.loser.distanceTo(r.winner) > 2.4 || at == in)) r.loser.refreshPositionAndAngles(at.x + way.x * 1.3, DreamYard.G, at.z + way.z * 1.3, yaw + 180, 0);
        if (r.loser instanceof Dummy d) {
            d.direct(true);
            d.setVelocity(Vec3d.ZERO);
        }
        p.setHealth(Math.max(1, p.getHealth()));
        r.blows = Finisher.stage(r.winner, r.loser, "all_the_way_down", way);
        r.way = way;
        r.spot = new Vec3d(at.x + way.x * 1.42, DreamYard.G, at.z + way.z * 1.42);
        stage(p, r, Stage.SLAM);
        send(p, new Scene(SLAMMED, r.winner.getId(), r.loser.getId(), new Vec3d(at.x, DreamYard.G, at.z), yaw, false));
    }

    /** All one move, from the hand on the face to both fists (see Finisher's arranged one): a moment to see where the slam's left them, and then it's out of their own eyes. */
    private static void slam(ServerPlayerEntity p, Run r, int t) {
        sit(r);
        if (t < r.blows[1] + 11) return;
        stage(p, r, Stage.TOP);
        send(p, new Scene(MOUNTED, r.winner.getId(), r.loser.getId(), r.spot, (float) Math.toDegrees(Math.atan2(-r.way.x, r.way.z)), r.loser == r.kid));
    }

    /** A right, a left, and both hands: the third's the one that wakes them. */
    private static void top(ServerPlayerEntity p, Run r, int t, int now) {
        sit(r);
        int at = t + r.blows[1] + 11;
        if (at == r.blows[2] || at == r.blows[3]) {
            scene(p, STRUCK);
            if (r.loser == r.kid) r.w.playSound(null, r.spot.x, r.spot.y, r.spot.z, SoundEvents.ITEM_ARMOR_EQUIP_LEATHER.value(), SoundCategory.PLAYERS, 1, Rival.VOICE); // (he's fighting it all the way)
        }
        if (at < r.blows[4]) return;
        scene(p, BLACK);
        stage(p, r, Stage.DARK);
    }

    private static void finish(ServerPlayerEntity p, Run r) {
        RUNS.remove(r.who);
        Grapple.letGo(p);
        clear(r);
        sides(p, null);
        putBack(p);
        scene(p, GONE);
        Story.set(p, Story.OPENING, Story.WAKING);
        log(p, "over: waking up");
        Waking.when(p);
    }
}
