package net.pglol.katamod;

import net.fabricmc.fabric.api.command.v2.CommandRegistrationCallback;
import net.fabricmc.fabric.api.entity.event.v1.ServerPlayerEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.network.RegistryByteBuf;
import net.minecraft.network.codec.PacketCodec;
import net.minecraft.network.packet.CustomPayload;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.command.CommandManager;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.util.Identifier;
import net.minecraft.util.WorldSavePath;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Box;
import net.minecraft.util.math.Vec3d;
import net.pglol.kata.KataCore;

import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

/**
 * Where the story starts: a room over the ramen shop, late for school, and the roofs the quickest way
 * there. The run is also where how to move is learned, one thing a roof, in the order they come up on the
 * way: a jump, a vault, a climb, a slide, a roll, a run along a wall, a swing, two swings. Come off and
 * you're back at the last roof you reached. Someone new to the town starts here; "/story" is it again,
 * "/story skip" straight to school.
 */
public final class TownStory {
    private TownStory() {}

    /** What's on the card: who says it, what, which step of how many, seconds gone (kind 0 the card gone, 1 a step, 2 there: best is the best time). */
    public record Step(int kind, String who, String text, int at, int of, int ticks, int best) implements CustomPayload {
        public static final Id<Step> ID = new Id<>(Identifier.of(KataMod.ID, "story_step"));
        public static final PacketCodec<RegistryByteBuf, Step> CODEC = PacketCodec.of((v, b) -> {
            b.writeVarInt(v.kind);
            b.writeString(v.who);
            b.writeString(v.text);
            b.writeVarInt(v.at);
            b.writeVarInt(v.of);
            b.writeVarInt(v.ticks);
            b.writeVarInt(v.best);
        }, b -> new Step(b.readVarInt(), b.readString(), b.readString(), b.readVarInt(), b.readVarInt(), b.readVarInt(), b.readVarInt()));

        @Override
        public Id<? extends CustomPayload> getId() {
            return ID;
        }
    }

    /** One step: where it begins (reach: be in here), where you're put back to, how low is off it, and what's said. */
    private record Stage(Box reach, Vec3d back, float yaw, double low, String who, String text) { }

    private static Box area(int b, int xa, int xb, int za, int zb, int y) {
        return new Box(TownCity.x(b, xa), y - 0.6, TownCity.z(za), TownCity.x(b, xb) + 1, y + 6, TownCity.z(zb) + 1);
    }

    private static Vec3d at(int b, double off, double y, double zoff) {
        return new Vec3d(TownCity.x(b, 0) + off, y, TownCity.z(0) + zoff);
    }

    private static Stage[] stages;

    private static Stage[] stages() {
        if (stages != null) return stages;
        int a4 = TownCity.stand(1, 0, 4), a3 = TownCity.stand(1, 0, 3), a2 = TownCity.stand(1, 0, 2), a1 = TownCity.stand(1, 0, 1), b1 = TownCity.stand(1, 1, 1),
            c1 = TownCity.stand(1, 2, 1), c0 = TownCity.stand(1, 2, 0), w4 = TownCity.stand(0, 2, 4), d4 = TownCity.stand(0, 3, 4), school = Town.G + 15;
        return stages = new Stage[] {
            new Stage(null, at(1, 77.5, a4 - 4, 5.5), 20, 0, "KENTA  ·  message", "Where ARE you? First bell's in two minutes and the whole street's jammed. You live next to the roof. Use it. Stairs are out the back of your room."),
            new Stage(area(1, 73, 84, 2, 17, a4), at(1, 78.5, a4, 14.5), 90, a3 - 5, "", "Hold {sprint} and run west. Press {jump} right at the edge."),
            new Stage(area(1, 63, 67, 2, 17, a3), at(1, 66.5, a3, 9.5), 90, a3 - 5, "", "Run straight at the ducts and don't slow down. You'll go over them."),
            new Stage(area(1, 51, 55, 2, 17, a3), at(1, 54.8, a3, 9.5), 90, a3 - 5, "", "Run at the wall and {jump} into it. Keep {forward} held: up it, catch the edge, pull yourself over."),
            new Stage(area(1, 44, 49, 2, 17, a2), at(1, 48.5, a2, 9.5), 90, a2 - 5, "", "The sign's a block off the roof. Sprint, then hold {sneak} to slide under it."),
            new Stage(area(1, 37, 42, 2, 17, a2), at(1, 42.0, a2, 9.5), 90, a1 - 5, "", "Long way down. Jump, and press {sneak} just before you land to roll out of it."),
            new Stage(area(1, 19, 32, 2, 17, a1), at(1, 30.0, a1, 6.5), 0, a1 - 5, "", "Now left, over the box, and across the alley."),
            new Stage(area(1, 19, 32, 22, 37, b1), at(1, 27.5, b1, 23.5), 0, c1 - 5, "", "Too wide to jump. Run alongside the red sign, jump at it and hold {forward} to run along it."),
            new Stage(area(1, 19, 32, 48, 63, c1), at(1, 24.5, c1, 50.5), 90, c1 - 5, "", "Right, and over to the next roof."),
            new Stage(area(1, 2, 14, 48, 63, c0), at(1, 13.0, c0, 55.5), 90, c0 - 5, "", "Jump at the chain with {sprint} held and you'll take hold. Swing out, and {jump} as you come up the far side."),
            new Stage(area(0, 73, 84, 48, 63, w4), at(0, 82.5, w4, 55.5), 45, w4 - 5, "", "Left, and jump the alley. You can see the school from here."),
            new Stage(area(0, 73, 84, 68, 84, d4), at(0, 79.5, d4, 69.5), 0, d4 - 5, "", "Two chains this time. Let go of the first going up and you'll fly to the second. Same again, onto the school roof."),
            new Stage(new Box(Town.lx(1), school - 0.6, Town.lz(1) + 5, Town.lx(1) + 97, school + 6, Town.lz(1) + 20), null, 0, 0, "KENTA", "You came over the ROOFS? ...Okay. That's the best thing I've ever seen. Come here a second.")};
    }

    static final int FRESH = -1, DONE = 1000;

    /** Someone on the run: the step they're on, when it began, and the fall being put right (ticks left). */
    private static final class Run {
        int at, ticks, falling, told;
        boolean moved;
    }

    private static final Map<UUID, Run> RUNS = new HashMap<>();
    /** Everyone's place in it: best time in ticks once they've done it (0: went straight to school). */
    private static final Map<UUID, Integer> BEST = new HashMap<>();
    private static Path file;

    static void register() {
        PayloadTypeRegistry.playS2C().register(Step.ID, Step.CODEC);
        ServerTickEvents.END_SERVER_TICK.register(TownStory::tick);
        ServerPlayerEvents.AFTER_RESPAWN.register((old, p, alive) -> {
            Run r = RUNS.get(p.getUuid());
            if (r != null) p.server.execute(() -> put(p, r)); // back to the last roof, not to bed
        });
        CommandRegistrationCallback.EVENT.register((d, reg, env) -> d.register(CommandManager.literal("story")
            .executes(c -> {
                ServerPlayerEntity p = c.getSource().getPlayerOrThrow();
                if (!Town.ready()) return 0;
                start(p);
                return 1;
            })
            .then(CommandManager.literal("skip").executes(c -> {
                skip(c.getSource().getPlayerOrThrow());
                return 1;
            }))));
    }

    static void open(MinecraftServer s) {
        RUNS.clear();
        BEST.clear();
        file = s.getSavePath(WorldSavePath.ROOT).resolve("kata_core").resolve("story.txt");
        try {
            if (Files.exists(file)) for (String l : Files.readAllLines(file, StandardCharsets.UTF_8)) {
                String[] w = l.split(" ");
                if (w.length == 2) BEST.put(UUID.fromString(w[0]), Integer.parseInt(w[1]));
            }
        } catch (Exception e) {
            KataCore.LOG.warn("Could not read story.txt", e);
        }
    }

    private static void save() {
        StringBuilder b = new StringBuilder();
        BEST.forEach((id, t) -> b.append(id).append(' ').append(t).append('\n'));
        try {
            Files.createDirectories(file.getParent());
            Files.writeString(file, b, StandardCharsets.UTF_8);
        } catch (Exception e) {
            KataCore.LOG.error("Could not save story.txt", e);
        }
    }

    /** New to the town: never been home, never been to school. */
    static boolean fresh(ServerPlayerEntity p) {
        return !BEST.containsKey(p.getUuid());
    }

    /** Where the step after theirs begins, for someone on the run (null: they aren't). */
    static Vec3d next(ServerPlayerEntity p) {
        Run r = RUNS.get(p.getUuid());
        if (r == null || r.at + 1 >= stages().length) return null;
        Box b = stages()[r.at + 1].reach;
        return new Vec3d(b.getCenter().x, b.minY + 0.6, b.getCenter().z);
    }

    static void start(ServerPlayerEntity p) {
        Run r = new Run();
        RUNS.put(p.getUuid(), r);
        put(p, r);
        tell(p, r);
    }

    static void skip(ServerPlayerEntity p) {
        if (RUNS.remove(p.getUuid()) != null) send(p, new Step(0, "", "", 0, 0, 0, 0));
        if (fresh(p)) {
            BEST.put(p.getUuid(), 0);
            save();
        }
        Town.toSchool(p);
    }

    private static void send(ServerPlayerEntity p, Step s) {
        if (ServerPlayNetworking.canSend(p, Step.ID)) ServerPlayNetworking.send(p, s);
    }

    private static void tell(ServerPlayerEntity p, Run r) {
        Stage s = stages()[r.at];
        r.told = 0;
        send(p, new Step(1, s.who, s.text, r.at, stages().length - 1, r.ticks, BEST.getOrDefault(p.getUuid(), 0)));
    }

    /** At the start of the step they're on, whole, facing the way it goes. */
    private static void put(ServerPlayerEntity p, Run r) {
        ServerWorld tw = p.server.getWorld(Town.WORLD);
        if (tw == null) return;
        Stage s = stages()[r.at];
        p.setHealth(p.getMaxHealth());
        net.pglol.kata.Injuries.mend(p);
        p.fallDistance = 0;
        p.teleport(tw, s.back.x, s.back.y, s.back.z, s.yaw, 0);
        p.setVelocity(Vec3d.ZERO);
        p.velocityModified = true;
        p.setSpawnPoint(Town.WORLD, BlockPos.ofFloored(s.back), s.yaw, true, false);
        r.falling = 0;
        Town.adventure(p);
    }

    private static final int FADE = 16;

    private static void tick(MinecraftServer srv) {
        if (RUNS.isEmpty() || !Town.ready()) return;
        for (var it = RUNS.entrySet().iterator(); it.hasNext(); ) {
            var en = it.next();
            ServerPlayerEntity p = srv.getPlayerManager().getPlayer(en.getKey());
            Run r = en.getValue();
            if (p == null || p.isDead() || p.isSpectator() || p.getWorld().getRegistryKey() != Town.WORLD) continue;
            if (r.at > 0) r.ticks++; // (the clock starts on the roof)
            if (r.falling > 0) {
                if (--r.falling == FADE / 2) {
                    put(p, r);
                    tell(p, r);
                    r.falling = 0;
                }
                continue;
            }
            Stage[] all = stages();
            // The furthest step they've got to (a shortcut's a shortcut).
            int got = r.at;
            for (int n = all.length - 1; n > r.at; n--) if (all[n].reach.contains(p.getPos()) && (p.isOnGround() || n == 1)) {
                got = n;
                break;
            }
            if (got > r.at) {
                r.at = got;
                if (got == all.length - 1) {
                    it.remove();
                    int best = BEST.getOrDefault(p.getUuid(), 0);
                    if (best == 0 || r.ticks < best) BEST.put(p.getUuid(), r.ticks);
                    save();
                    send(p, new Step(2, all[got].who, all[got].text, got, got, r.ticks, best));
                    p.setSpawnPoint(Town.WORLD, Town.spawn, 180, true, false);
                    continue;
                }
                p.setSpawnPoint(Town.WORLD, BlockPos.ofFloored(all[got].back), all[got].yaw, true, false);
                tell(p, r);
            } else if (++r.told >= 40) tell(p, r); // (said again now and then: someone who's just come back)
            if (r.at > 0 && p.getY() < all[r.at].low) {
                r.falling = FADE;
                if (ServerPlayNetworking.canSend(p, BoutNet.Curtain.ID)) ServerPlayNetworking.send(p, new BoutNet.Curtain(0, FADE + 4));
            }
        }
    }
}
