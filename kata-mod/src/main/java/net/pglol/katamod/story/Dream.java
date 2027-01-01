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
 * the yard put down), a hazy moment, an upperclassman running in with a punch; time all but stops for the dodge, and then for each
 * of the other things a fight needs, one at a time; then the fight, won or lost; and the last one down is slammed into the ground,
 * mounted, and it's dark again. What's done on the player's own screen (the haze, the slowing, the keys, the camera) is DreamView.
 *
 * Time: both sides run it at the same rate on the same curve. Here the fighters get that share of their ticks (see held).
 */
public final class Dream {
    private Dream() {}

    // ---- said between here and the player's screen ----

    /** What's going on, for the screen: see the constants; a and b: who's on top and who's under. */
    public record Scene(int what, int a, int b) implements CustomPayload {
        public static final Id<Scene> ID = new Id<>(Identifier.of(KataMod.ID, "dream_scene"));
        public static final PacketCodec<RegistryByteBuf, Scene> CODEC = PacketCodec.of((v, b) -> {
            b.writeVarInt(v.what);
            b.writeVarInt(v.a);
            b.writeVarInt(v.b);
        }, b -> new Scene(b.readVarInt(), b.readVarInt(), b.readVarInt()));

        @Override
        public Id<? extends CustomPayload> getId() {
            return ID;
        }
    }

    /** Over (and light again), over (still dark: the next thing lifts it), dark and getting there, hazy, somebody's running in, yours to fight, slammed, on top of them, dark at once. */
    public static final int OFF = 0, GONE = 1, FALLING = 2, HAZY = 3, COMING = 4, YOURS = 5, SLAMMED = 6, MOUNTED = 7, BLACK = 8;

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

    /** From the screen: with this tip, back to waiting (0), at it (1), done (2). Tip -1: it's there and can see. */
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

    private enum Stage { FALLING, THERE, HAZE, RUSH, TIPS, FIGHT, ENDING, SLAM, TOP, DARK }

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

        /** Who puts whom out, and when. */
        final ArrayDeque<Dummy[]> plan = new ArrayDeque<>();
        int planAt, helped;
        Blow blow;

        /** Beaten, in the middle of a finisher: out once that's been seen through. */
        final Map<Dummy, Entity> later = new HashMap<>();

        LivingEntity winner, loser;
        int mounted = -1;
        boolean slammed;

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
        r.big = fighter(r, "Morioka Goro", Looks.of(2, Looks.SHAVED, 0, 0, Looks.GAKURAN_OPEN, Looks.INK), 1.18f, 36, 0.4, -6.5, true);
        r.second = fighter(r, "Sugawara Takeo", Looks.of(1, Looks.SWEPT, 3, 1, Looks.GAKURAN_OPEN, Looks.EARTH), 1.14f, 30, -3.4, -7, true);
        r.kid = fighter(r, "Nishi Yuto", Looks.of(0, Looks.FRINGE, 2, 2, Looks.GAKURAN, Looks.RED), 0.9f, 18, 3.6, -6.8, true);
        r.left = fighter(r, "Arai Haruki", Looks.of(0, Looks.SPIKY, 4, 0, Looks.BLAZER, Looks.BLUE), 1.0f, 24, -2.6, 5.4, false);
        r.right = fighter(r, "Mizuno Kazu", Looks.of(1, Looks.SHORT, 1, 3, Looks.GAKURAN, Looks.GOLD), 1.02f, 24, 2.6, 5.4, false);
        r.left.befriend(p);
        r.right.befriend(p);
    }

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
                if (t < 44) return;
                stage(p, r, Stage.RUSH);
                scene(p, COMING);
                send(p, new BoutNet.Focus(r.big.getId()));
                r.striker = r.big;
                r.lookAt = now;
            }
            case RUSH, TIPS -> {
                if (r.stage == Stage.RUSH && t == 8) {
                    for (Dummy d : r.all) if (d != r.big) d.direct(false);
                    log(p, "the others are at it");
                }
                pairs(r, p, now);
                tips(p, r, now);
            }
            case FIGHT -> {
                pairs(r, p, now);
                sit(r);
                if (!r.later.isEmpty()) for (var e : new ArrayList<>(r.later.entrySet())) if (!Finisher.busy(e.getKey())) {
                    r.later.remove(e.getKey());
                    down(r, p, e.getKey(), e.getValue());
                }
                blows(p, r, now);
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

    /** Who's fighting whom, looked at again now and then. */
    private static void pairs(Run r, ServerPlayerEntity p, int now) {
        if (now % 8 != 0) return;
        for (Dummy d : r.all) {
            if (d.out() || d.acting()) continue;
            LivingEntity on;
            if (r.enemy(d)) {
                Dummy own = d == r.second ? r.left : d == r.kid ? r.right : null;
                on = own == null || own.out() ? p : own;
            } else {
                Dummy own = d == r.left ? r.second : r.kid;
                if (own.out()) own = d == r.left ? r.kid : r.second;
                on = own.out() ? r.big : own;
            }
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
        Dummy d = r.striker;
        double far = Math.sqrt(d.squaredDistanceTo(p));
        switch (r.next) {
            case DODGE, GUARD -> {
                int in = d.strikeIn();
                if (r.struck && in >= 0) {
                    // Slowing takes up some of the ticks that are left: so it's stood still with the fist two or three from them.
                    if (in <= 7) show(p, r, now, r.next, 100 * Math.max(1, in - 2));
                    return;
                }
                if (r.struck) r.struck = false; // (knocked out of it, or it's gone by: again)
                if (d.down() > 0 || d.staggered() > 0) {
                    if (looked > 60) r.striker = other(r, p, d);
                    return;
                }
                if (!d.acting()) d.direct(true);
                if (far > 2.7) d.actGo(p.getPos(), r.next == DODGE ? 0.33 : 0.26);
                else {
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
                    d.opened(40);
                    send(p, new BoutNet.Focus(d.getId()));
                    show(p, r, now, r.next, 250);
                }
            }
            case LOCK -> {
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
                    d.opened(60);
                    send(p, new BoutNet.Focus(d.getId()));
                    show(p, r, now, GRAB, 250);
                }
            }
        }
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
        for (Dummy d : r.up(true)) if (d != not && d.down() <= 0 && (best == null || d.squaredDistanceTo(to) < best.squaredDistanceTo(to))) best = d;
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
        if (e instanceof ServerPlayerEntity) return 0.6;
        return r.enemy(e) ? 1 : 0.4;
    }

    private static void fight(ServerPlayerEntity p, Run r, int now) {
        for (Dummy d : r.up(true)) if (d.acting()) d.direct(false);
        stage(p, r, Stage.FIGHT);
        r.big.skill = r.second.skill = 2;
        r.kid.skill = r.left.skill = r.right.skill = 1;
        // How it goes for the two friends: one of the three put down by them, as often as not; now and then two, now and then none; and then they're beaten.
        Random n = p.getRandom();
        int k = n.nextInt(20), helps = k < 5 ? 0 : k < 16 ? 1 : 2;
        boolean flip = n.nextBoolean();
        Dummy one = flip ? r.left : r.right, two = flip ? r.right : r.left;
        if (helps == 0) {
            plan(r, flip ? r.second : r.kid, one);
            plan(r, flip ? r.kid : r.second, two);
        } else if (helps == 1) {
            boolean small = n.nextInt(3) > 0;
            plan(r, one, small ? r.kid : r.second);
            plan(r, small ? r.second : r.kid, two);
            plan(r, r.big, one);
        } else {
            plan(r, one, r.kid);
            plan(r, r.second, two);
            plan(r, one, r.second);
            plan(r, r.big, one);
        }
        r.planAt = now + 50 + n.nextInt(60);
        log(p, "the friends put down " + helps + " of them this time");
    }

    private static void plan(Run r, Dummy by, Dummy on) {
        r.plan.add(new Dummy[] {by, on});
    }

    /** One of the two friends, or one of the three, put down for good by another: seen to, one after another. */
    private static void blows(ServerPlayerEntity p, Run r, int now) {
        List<Dummy> friends = r.up(false), enemies = r.up(true);
        boolean late = enemies.size() == 1 && !friends.isEmpty(); // (only the last one left, and somebody of yours still up: now, then)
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
                r.planAt = now + 10;
                return;
            }
            Blow b = r.blow = new Blow();
            b.by = by;
            b.on = on;
            b.since = now;
            // Off to the side: whichever they're on, and so that the two friends don't end up in one place.
            double x = r.enemy(on) ? on.getX() - r.at(0, 0).x : on == r.left ? -1 : 1;
            b.spot = r.at(x < 0 ? -DreamYard.W + 4.5 : DreamYard.W - 4.5, MathHelper.clamp(on.getZ(), -5, 6));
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
        if (t > (r.up(true).size() < 2 ? 100 : 200)) { // (never got there: it's whoever's nearest that did it)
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
        boolean placed = t > 60 || b.on.getPos().subtract(b.spot).horizontalLength() < 2;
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
        r.planAt = now + (r.up(true).size() < 2 ? 40 : 90 + p.getRandom().nextInt(80));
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
        d.through(true);
        if (!r.enemy(d)) d.getWorld().playSound(null, d.getX(), d.getY(), d.getZ(), net.minecraft.sound.SoundEvents.ENTITY_PLAYER_ATTACK_KNOCKBACK, net.minecraft.sound.SoundCategory.PLAYERS, 0.9f, 0.8f);
        else if (by == r.left || by == r.right) r.helped++;
        sides(p, r);
        log(p, d.getName().getString() + (r.enemy(d) ? " is out cold, " : " is sitting it out, ") + r.up(true).size() + " of them and " + r.up(false).size() + " friends still up");
    }

    /** The beaten: the friends up as far as sitting, the others kept where they lie. */
    private static void sit(Run r) {
        for (Dummy d : r.all) {
            if (!d.out()) continue;
            if (r.enemy(d)) {
                d.keepDown(40);
                continue;
            }
            if (d.seated() || d.down() > 15) continue;
            double x = d.getX() - r.at(0, 0).x;
            Vec3d at = r.at(MathHelper.clamp(x, -DreamYard.W + 1, DreamYard.W - 1), MathHelper.clamp(d.getZ(), -DreamYard.D + 1, DreamYard.D - 1));
            Vec3d to = r.at(0, 0).subtract(at);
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
            p.setHealth(1);
            Dummy w = by instanceof Dummy d && r.enemy(d) && !d.out() ? d : nearest(r, p);
            if (w != null) end(p, r, w, p);
            return;
        }
        Dummy d = (Dummy) e;
        d.setHealth(1);
        if (d.out() || r.later.containsKey(d)) return;
        boolean last = r.enemy(d) && r.up(true).size() == 1;
        if (!r.enemy(d)) down(r, p, d, by); // (a friend)
        else if (!last) {
            // (the friends don't do it all, and never the biggest of them)
            if (by != p && (r.helped >= 2 || d == r.big)) d.setHealth(4);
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
        stage(p, r, Stage.ENDING);
    }

    /** The blow that did it seen out; everybody else leaves off; the two of them where there's room for it. */
    private static void ending(ServerPlayerEntity p, Run r, int t) {
        sit(r);
        for (Dummy d : r.all) if (d != r.loser && !d.out()) {
            d.calm();
            if (!d.acting()) d.direct(true);
        }
        if (r.loser instanceof Dummy d) d.keepDown(30);
        if (t < 9) return;
        boolean busy = Finisher.busy(r.winner) || Finisher.busy(r.loser) || Fighting.limp(r.winner, 1000) || r.winner instanceof Dummy d && (d.down() > 0 || d.staggered() > 0);
        if (busy && t < 70) return;
        if (r.winner instanceof Dummy d && (d.down() > 0 || d.out()) && nearest(r, p) instanceof Dummy o) r.winner = o;
        Vec3d mid = r.at(0, 0), at = r.winner.getPos(), to = mid.subtract(at).multiply(1, 0, 1);
        float yaw = to.length() < 2 ? r.winner.getYaw() : (float) Math.toDegrees(Math.atan2(-to.x, to.z));
        // (the loser's brought to hand; a long way off, it's whoever's on their feet who's gone to them)
        if (r.winner != p && r.winner.distanceTo(r.loser) > 3) at = r.loser.getPos().add(Vec3d.fromPolar(0, yaw).multiply(-1));
        at = new Vec3d(at.x, DreamYard.G, at.z);
        if (r.winner == p) p.networkHandler.requestTeleport(at.x, Math.max(at.y, p.getY()), at.z, yaw, 0);
        else {
            r.winner.refreshPositionAndAngles(at.x, at.y, at.z, yaw, 0);
            r.winner.setBodyYaw(yaw);
            r.winner.setHeadYaw(yaw);
        }
        p.setHealth(Math.max(1, p.getHealth()));
        stage(p, r, Stage.SLAM);
        send(p, new Scene(SLAMMED, r.winner.getId(), r.loser.getId()));
    }

    private static void slam(ServerPlayerEntity p, Run r, int t) {
        sit(r);
        if (r.winner instanceof Dummy d) {
            Vec3d to = r.at(0, 0).subtract(d.getPos());
            d.setVelocity(Vec3d.ZERO);
            if (to.horizontalLength() >= 2) d.setBodyYaw(d.getYaw());
        }
        if (t == 2) Grapple.seize(r.winner, r.loser);
        if (t == 15) Grapple.hit(r.winner, 0);
        if (t > 15 && Grapple.phaseOf(r.winner) == 0 || t > 50) {
            Grapple.letGo(r.winner);
            stage(p, r, Stage.TOP);
            send(p, new Scene(MOUNTED, r.winner.getId(), r.loser.getId()));
        }
    }

    private static void top(ServerPlayerEntity p, Run r, int t, int now) {
        sit(r);
        if (r.loser instanceof Dummy d) d.keepDown(40);
        if (r.mounted < 0) {
            if (t >= 7 && Pummel.mount(r.winner, r.loser, 0)) {
                r.mounted = now;
                log(p, "on top of them");
            } else if (t > 60) {
                log(p, "couldn't get on top of them: dark all the same");
                r.mounted = now - 100;
            }
            return;
        }
        int[] hits = Pummel.KINDS[0].hits();
        if (now - r.mounted < hits[hits.length - 1]) return;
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
        Waking.begin(p);
    }
}
