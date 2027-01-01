package net.pglol.katamod;

import net.pglol.kata.KataCore;

import it.unimi.dsi.fastutil.longs.LongArrayList;
import net.fabricmc.fabric.api.command.v2.CommandRegistrationCallback;
import net.fabricmc.fabric.api.entity.event.v1.ServerPlayerEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerEntityEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.fabricmc.fabric.api.networking.v1.ServerPlayConnectionEvents;
import net.minecraft.block.Block;
import net.minecraft.block.BlockState;
import net.minecraft.block.Blocks;
import net.minecraft.block.DoorBlock;
import net.minecraft.block.FenceBlock;
import net.minecraft.block.LanternBlock;
import net.minecraft.block.LeavesBlock;
import net.minecraft.block.PaneBlock;
import net.minecraft.block.PillarBlock;
import net.minecraft.block.SlabBlock;
import net.minecraft.block.StairsBlock;
import net.minecraft.block.TrapdoorBlock;
import net.minecraft.block.WallBlock;
import net.minecraft.block.entity.SignBlockEntity;
import net.minecraft.block.entity.SignText;
import net.minecraft.block.enums.BlockHalf;
import net.minecraft.block.enums.DoubleBlockHalf;
import net.minecraft.block.enums.SlabType;
import net.minecraft.entity.mob.HostileEntity;
import net.minecraft.registry.RegistryKey;
import net.minecraft.registry.RegistryKeys;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.command.CommandManager;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ChunkTicketType;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.state.property.Properties;
import net.minecraft.text.Text;
import net.minecraft.util.DyeColor;
import net.minecraft.util.Formatting;
import net.minecraft.util.Identifier;
import net.minecraft.util.WorldSavePath;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.ChunkPos;
import net.minecraft.util.math.Direction;
import net.minecraft.world.GameMode;
import net.minecraft.world.World;
import net.minecraft.world.chunk.Chunk;
import net.minecraft.world.chunk.ChunkSection;

import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayDeque;
import java.util.ArrayList;

/**
 * Kizuna: the server's play world, a flat dimension (kata_core:town) the mod lays out itself the first time the
 * server starts, and again whenever {@link #VERSION} goes up. What stands in it is drawn in tools/city and laid piece by
 * piece from city/town.map (see CityPlan); this is what clears the ground for it, keeps the server on its feet meanwhile, and
 * takes people there.
 *
 * It runs a little every tick, so the server stays responsive while it goes; players who join meanwhile are told, and
 * taken to the school when it's done.
 */
public final class Town {
    private Town() {}

    public static final RegistryKey<World> WORLD = RegistryKey.of(RegistryKeys.WORLD, Identifier.of(KataCore.ID, "town"));
    /** The first air above the flat ground (its grass is at G - 1), and level with every street that doesn't climb. */
    static final int G = 64;
    /** Where the city plan's own 0 0 0 stands. */
    public static final BlockPos AT = new BlockPos(-200, G - 1, -250);
    /** How far from the middle anything the mod ever built here reaches: all of it is cleared for a new town. */
    private static final int FAR = 448;
    /** Bump to rebuild the town on every server that has an older one. (10: the city drawn by hand.) */
    public static final int VERSION = 21;
    /** On whoever's been in this one. */
    private static final String SEEN = "kata_town_" + VERSION;

    /** A place in the city, by the plan's own blocks. */
    static BlockPos in(int x, int y, int z) {
        return AT.add(x, y, z);
    }

    private static MinecraftServer server;
    static ServerWorld w;
    private static boolean ready, building;
    private static Path file;
    /** Where everyone arrives: the school yard, looking at the school. */
    static final BlockPos spawn = in(150, 5, 285);
    private static int jobsTotal, jobsDone;
    private static long lastNote;

    public static void register() {
        TownLand.register();
        ServerLifecycleEvents.SERVER_STARTING.register(s -> { // (before anything has the world open)
            Path at = s.getSavePath(WorldSavePath.ROOT);
            try {
                Path v = at.resolve("kata_core").resolve("town.txt");
                if (Files.exists(v) && !Files.readString(v, StandardCharsets.UTF_8).trim().equals(String.valueOf(VERSION))) TownLand.forget(at.resolve("dimensions").resolve("kata_core").resolve("town"));
            } catch (Exception e) {
                KataCore.LOG.warn("Could not read town.txt", e);
            }
        });
        ServerLifecycleEvents.SERVER_STARTED.register(Town::open);
        ServerLifecycleEvents.SERVER_STOPPING.register(s -> {
            TownEdits.save();
            JOBS.clear();
            building = false;
            ready = false;
            letGo();
            w = null;
            server = null;
        });
        ServerTickEvents.END_SERVER_TICK.register(Town::tick);
        ServerPlayConnectionEvents.JOIN.register((h, sender, srv) -> srv.execute(() -> arrive(h.getPlayer())));
        ServerPlayerEvents.AFTER_RESPAWN.register((o, n, alive) -> {
            if (ready && n.getWorld().getRegistryKey() != WORLD) bring(n);
        });
        // No monsters in town (only fighters).
        // And it's a city: no animals either, those already wandering about in it included. One that's named, tamed or
        // tagged "kata_keep" was put there on purpose (a farm, if there's ever one) and stays.
        ServerEntityEvents.ENTITY_LOAD.register((e, world) -> {
            if (world.getRegistryKey() != WORLD) return;
            boolean wild = e instanceof net.minecraft.entity.passive.AnimalEntity || e instanceof net.minecraft.entity.mob.WaterCreatureEntity || e instanceof net.minecraft.entity.mob.AmbientEntity;
            boolean kept = e.hasCustomName() || e.getCommandTags().contains("kata_keep") || e instanceof net.minecraft.entity.passive.TameableEntity t && t.isTamed()
                || e instanceof net.minecraft.entity.passive.AbstractHorseEntity h && h.isTame();
            if (e instanceof HostileEntity || wild && !kept) e.discard();
        });
        CommandRegistrationCallback.EVENT.register((d, reg, env) -> d.register(CommandManager.literal("kata")
            .requires(s -> s.hasPermissionLevel(2))
            .then(CommandManager.literal("town").executes(c -> {
                ServerPlayerEntity p = c.getSource().getPlayerOrThrow();
                if (ready) bring(p);
                else c.getSource().sendFeedback(() -> Text.literal(building ? "The town is still being built (" + percent() + "%)." : "The town world isn't loaded."), false);
                return 1;
            }).then(CommandManager.literal("export").executes(c -> {
                if (w == null) return 0;
                int n = TownEdits.export(w);
                c.getSource().sendFeedback(() -> Text.literal(n < 0 ? "Couldn't write the edits file (see the server log)."
                    : "Saved " + n + " hand-built blocks to town_edits.txt in the server folder. Send that file over to have them folded into the town."), false);
                return 1;
            })).then(CommandManager.literal("edits").executes(c -> {
                c.getSource().sendFeedback(() -> Text.literal(TownEdits.count() + " blocks changed by hand since the town was built. /kata town export saves them."), false);
                return 1;
            })).then(CommandManager.literal("rebuild").executes(c -> {
                if (w == null) return 0;
                start(true);
                c.getSource().sendFeedback(() -> Text.literal("Rebuilding the town (" + jobsTotal + " steps)."), true);
                return 1;
            })))));
    }

    private static void open(MinecraftServer s) {
        server = s;
        w = s.getWorld(WORLD);
        if (w == null) {
            KataCore.LOG.error("The town dimension (kata_core:town) isn't loaded; no town this time");
            return;
        }
        file = s.getSavePath(WorldSavePath.ROOT).resolve("kata_core").resolve("town.txt");
        TownEdits.open(s);
        TownFocus.open(s);
        int v = 0;
        try {
            if (Files.exists(file)) v = Integer.parseInt(Files.readString(file, StandardCharsets.UTF_8).trim());
        } catch (Exception e) {
            KataCore.LOG.warn("Could not read town.txt", e);
        }
        TownEdits.was = v > 0 ? v : VERSION;
        if (v == VERSION && intact()) {
            ready = true;
            keepWhole();
            KataCore.LOG.info("Town ready");
        } else {
            boolean old = v > 0 || !intactGround();
            if (old && v < VERSION && !putBy(v)) return; // (not cleared without a copy of it: it's tried again next time)
            start(old);
        }
    }

    /** It really is in this world: down on the list, and something other than the bare ground under the spawn. */
    private static boolean intact() {
        CityPlan.Placed p = CityPlan.PLACED.get("town_ground");
        return p != null && p.world().equals(WORLD.getValue().toString()) && p.x() == AT.getX() && p.y() == AT.getY() && p.z() == AT.getZ() && !w.getBlockState(spawn.down()).isAir();
    }

    /** Nothing has ever been built here: plain grass where the first town had its own spawn. */
    private static boolean intactGround() {
        return w.getBlockState(new BlockPos(-55, G - 1, -60)).isOf(Blocks.GRASS_BLOCK);
    }

    /** The world as it was, put by before it's cleared: the region files the old town's in, whole. */
    private static boolean putBy(int was) {
        Path from = server.getSavePath(WorldSavePath.ROOT).resolve("dimensions").resolve("kata_core").resolve("town"), to = file.resolveSibling("town_before_" + VERSION);
        if (!Files.isDirectory(from) || Files.exists(to)) return true;
        Path half = to.resolveSibling(to.getFileName() + ".part");
        try (var all = Files.walk(from)) {
            for (Path p : (Iterable<Path>) all::iterator) {
                Path q = half.resolve(from.relativize(p).toString());
                if (Files.isDirectory(p)) Files.createDirectories(q);
                else if (!p.toString().endsWith(".mca") || p.getFileName().toString().matches("r\\.(-1|0)\\.(-1|0)\\.mca")) Files.copy(p, q, java.nio.file.StandardCopyOption.REPLACE_EXISTING);
            }
            Files.move(half, to);
            KataCore.LOG.info("The old town (version {}) is kept in {}", was, to);
            return true;
        } catch (Exception e) {
            KataCore.LOG.error("The old town could not be put by in " + to + ", so it has been left as it is", e);
            return false;
        }
    }

    private static void start(boolean clear) {
        JOBS.clear();
        POS.clear();
        STATES.clear();
        JOIN.clear();
        AFTER.clear();
        head = joinHead = 0;
        ready = false;
        // Whatever's been built by hand is saved first and laid back on top at the end.
        // (Not from an older town with no end of it: looking at every one takes minutes, and that town's put by whole.)
        if (clear && TownEdits.count() > 0 && (TownEdits.was >= VERSION || TownEdits.count() < 60_000)) TownEdits.export(w);
        hold();
        if (clear) for (int cx = Math.floorDiv(-FAR, 16); cx <= Math.floorDiv(FAR, 16); cx++) for (int cz = Math.floorDiv(-FAR, 16); cz <= Math.floorDiv(FAR, 16); cz++) {
            int a = cx, b = cz;
            JOBS.add(() -> clearChunk(a, b));
        }
        JOBS.add(() -> CityPlan.lay(server.getCommandSource().withWorld(w).withSilent(), AT));
        MinecraftServer srv = server;
        ServerWorld tw = w;
        JOBS.add(() -> TownEdits.applyAll(srv, tw));
        jobsTotal = JOBS.size();
        jobsDone = 0;
        building = true;
        KataCore.LOG.info("Building the town: {} steps{}", jobsTotal, clear ? " (clearing the old one first)" : "");
    }

    /** Nothing that burns or tramples of itself: what a fight breaks is put back (Walls), and nothing else breaks. */
    private static void keepWhole() {
        server.getGameRules().get(net.minecraft.world.GameRules.DO_FIRE_TICK).set(false, server);
        server.getGameRules().get(net.minecraft.world.GameRules.DO_MOB_GRIEFING).set(false, server);
    }

    /** Built, and open. */
    static boolean ready() {
        return ready;
    }

    private static int percent() {
        // (the clearing's the quick half of it)
        return jobsTotal == 0 ? 0 : CityPlan.laying() ? 50 + CityPlan.percent() / 2 : jobsDone * 50 / jobsTotal;
    }

    private static void finish() {
        building = false;
        ready = true;
        keepWhole();
        letGo();
        try {
            Files.createDirectories(file.getParent());
            Files.writeString(file, String.valueOf(VERSION), StandardCharsets.UTF_8);
        } catch (Exception e) {
            KataCore.LOG.error("Could not save town.txt", e);
        }
        KataCore.LOG.info("Town built");
        for (ServerPlayerEntity p : new ArrayList<>(server.getPlayerManager().getPlayerList())) {
            p.sendMessage(Text.literal("The town is ready.").formatted(Formatting.GOLD), true);
            if (!Tutorial.in(p)) bring(p); // (whoever was stood in the old one, too: nothing's where it was)
        }
    }

    private static void arrive(ServerPlayerEntity p) {
        if (Tutorial.in(p)) return; // training: left where they are
        if (ready) {
            // (Last seen in the town before this one: there's something else there now.)
            if (p.getWorld().getRegistryKey() != WORLD || !p.getCommandTags().contains(SEEN)) bring(p);
            else adventure(p);
        } else if (building) {
            p.sendMessage(Text.literal("The town is being built (" + percent() + "%). You'll be taken there when it's done.").formatted(Formatting.GRAY), false);
        }
    }

    /** Into town: to the school yard, and that's where they come back to. */
    static void bring(ServerPlayerEntity p) {
        ServerWorld tw = server.getWorld(WORLD);
        if (tw == null) return;
        p.addCommandTag(SEEN);
        p.teleport(tw, spawn.getX() + 0.5, spawn.getY(), spawn.getZ() + 0.5, 0f, 0f);
        p.setSpawnPoint(WORLD, spawn, 0f, true, false);
        adventure(p);
    }

    /** Players don't dig the town up: survival players get adventure mode (operators keep theirs). */
    static void adventure(ServerPlayerEntity p) {
        if (p.interactionManager.getGameMode() == GameMode.SURVIVAL && !server.getPlayerManager().isOperator(p.getGameProfile()))
            p.changeGameMode(GameMode.ADVENTURE);
    }

    // ------------------------------------------------------------------ the build queue

    /** Each job writes its blocks into the buffer; the buffer is written out under a time budget. */
    static final ArrayDeque<Runnable> JOBS = new ArrayDeque<>();
    private static final LongArrayList POS = new LongArrayList();
    private static final ArrayList<BlockState> STATES = new ArrayList<>();
    /** Panes, bars, fences and walls: joined up to their neighbours once the job's blocks are in. */
    private static final LongArrayList JOIN = new LongArrayList();
    /** Things to do once the job's blocks are in (sign text). */
    private static final ArrayList<Runnable> AFTER = new ArrayList<>();
    private static int head, joinHead;
    private static final int FLAGS = Block.NOTIFY_LISTENERS | Block.FORCE_STATE | Block.SKIP_DROPS;

    private static void tick(MinecraftServer s) {
        TownEdits.tick();
        if (!building || w == null) return;
        TownEdits.ours = true;
        try {
            build(s);
        } finally {
            TownEdits.ours = false;
        }
    }

    // The whole town's chunks are kept loaded while it's built, asked for up front and never waited on: writing into one
    // that isn't there makes the server stand still until it is, and with a chunk mod (C2ME) that could be for good.
    // Only as loaded (not ticking), so nothing flows, falls or grows in them meanwhile.
    private static final ChunkTicketType<ChunkPos> HOLD = ChunkTicketType.create("kata_town_build", java.util.Comparator.comparingLong(ChunkPos::toLong));
    private static final int HOLD_LEVEL = 0;
    /** The chunks still to be asked for, those asked for and not in yet, and all that are held. */
    private static final ArrayDeque<ChunkPos> ASK = new ArrayDeque<>(), COMING = new ArrayDeque<>();
    private static final ArrayList<ChunkPos> HELD = new ArrayList<>();
    private static long cameAt, tickedAt;

    private static void hold() {
        letGo();
        int c0 = Math.floorDiv(-FAR, 16) - 1, c1 = Math.floorDiv(FAR, 16) + 1;
        for (int cx = c0; cx <= c1; cx++) for (int cz = c0; cz <= c1; cz++) ASK.add(new ChunkPos(cx, cz));
        cameAt = System.nanoTime();
    }

    private static void letGo() {
        if (w != null) for (ChunkPos c : HELD) w.getChunkManager().removeTicket(HOLD, c, HOLD_LEVEL, c);
        HELD.clear();
        ASK.clear();
        COMING.clear();
    }

    /** Every chunk of it is in: asks for a few more each tick, and looks (without waiting) at what's come. */
    private static boolean held() {
        if (ASK.isEmpty() && COMING.isEmpty()) return true;
        var cm = w.getChunkManager();
        long now = System.nanoTime();
        for (int n = COMING.size(); n > 0; n--) {
            ChunkPos c = COMING.poll();
            if (cm.getWorldChunk(c.x, c.z) != null) cameAt = now;
            else COMING.add(c);
        }
        while (!ASK.isEmpty() && COMING.size() < 256) {
            ChunkPos c = ASK.poll();
            cm.addTicket(HOLD, c, HOLD_LEVEL, c);
            HELD.add(c);
            COMING.add(c);
        }
        if (now - cameAt > 20_000_000_000L && !COMING.isEmpty()) {
            // Nothing's come for a good while: asked for again.
            KataCore.LOG.warn("{} chunks of the town are slow to load; asking again", COMING.size());
            for (ChunkPos c : COMING) {
                cm.removeTicket(HOLD, c, HOLD_LEVEL, c);
                HELD.remove(c);
                ASK.add(c);
            }
            COMING.clear();
            cameAt = now;
        }
        return ASK.isEmpty() && COMING.isEmpty();
    }

    private static void build(MinecraftServer s) {
        long begin = System.nanoTime(), took = begin - tickedAt;
        tickedAt = begin;
        if (!held()) {
            note(s, HELD.size() - COMING.size(), ASK.size() + HELD.size());
            return;
        }
        if (CityPlan.laying()) { // (it lays itself, a piece every few ticks)
            note(s, 0, 0);
            return;
        }
        // A server that's already behind gets the smaller share taken out of it.
        long end = begin + (took > 75_000_000L ? 6_000_000L : s.getCurrentPlayerCount() == 0 ? 40_000_000L : 18_000_000L);
        BlockPos.Mutable m = new BlockPos.Mutable();
        while (System.nanoTime() < end) {
            if (head < POS.size()) {
                int stop = Math.min(POS.size(), head + 256);
                for (; head < stop; head++) {
                    long l = POS.getLong(head);
                    m.set(BlockPos.unpackLongX(l), BlockPos.unpackLongY(l), BlockPos.unpackLongZ(l));
                    w.setBlockState(m, STATES.get(head), FLAGS);
                }
                continue;
            }
            if (joinHead < JOIN.size()) {
                int stop = Math.min(JOIN.size(), joinHead + 256);
                for (; joinHead < stop; joinHead++) {
                    long l = JOIN.getLong(joinHead);
                    m.set(BlockPos.unpackLongX(l), BlockPos.unpackLongY(l), BlockPos.unpackLongZ(l));
                    BlockState st = w.getBlockState(m);
                    BlockState joined = Block.postProcessState(st, w, m);
                    if (joined != st) w.setBlockState(m, joined, FLAGS);
                }
                continue;
            }
            if (!AFTER.isEmpty()) {
                for (Runnable r : AFTER) r.run();
                AFTER.clear();
            }
            POS.clear();
            STATES.clear();
            JOIN.clear();
            head = joinHead = 0;
            Runnable job = JOBS.poll();
            if (job == null) {
                finish();
                return;
            }
            try {
                job.run();
            } catch (Exception e) {
                KataCore.LOG.error("A town building step failed", e);
            }
            jobsDone++;
            if (CityPlan.laying()) return;
        }
        note(s, 0, 0);
    }

    /** How it's going, to whoever's on (loading: how many of its chunks are in). */
    private static void note(MinecraftServer s, int in, int of) {
        long now = System.currentTimeMillis();
        if (now - lastNote <= 3000) return;
        lastNote = now;
        Text t = Text.literal(of > 0 ? "Loading the town... " + in * 100 / of + "%" : "Building the town... " + percent() + "%").formatted(Formatting.GRAY);
        for (ServerPlayerEntity p : s.getPlayerManager().getPlayerList()) p.sendMessage(t, true);
    }

    /** Wipe one chunk back to bare ground (a rebuild): only sections with anything in them are looked at. */
    static void clearChunk(int cx, int cz) {
        Chunk c = w.getChunk(cx, cz);
        ChunkSection[] secs = c.getSectionArray();
        for (int i = 0; i < secs.length; i++) {
            if (secs[i] == null || secs[i].isEmpty()) continue;
            int sy = c.sectionIndexToCoord(i) << 4;
            for (int dy = 0; dy < 16; dy++) {
                int y = sy + dy;
                if (y < G - 5) continue;
                for (int x = 0; x < 16; x++) for (int z = 0; z < 16; z++) {
                    BlockState want = TownLand.bare(cx * 16 + x, y, cz * 16 + z);
                    if (y == G - 5 && want.isOf(Blocks.DIRT)) want = Blocks.STONE.getDefaultState(); // (the plain's own stone starts there)
                    if (secs[i].getBlockState(x, dy, z) != want) set(cx * 16 + x, y, cz * 16 + z, want);
                }
            }
        }
    }

    // ------------------------------------------------------------------ primitives

    static void set(int x, int y, int z, BlockState s) {
        if (y < 1 || y > 318) return;
        POS.add(BlockPos.asLong(x, y, z));
        STATES.add(s);
        Block b = s.getBlock();
        if (b instanceof PaneBlock || b instanceof FenceBlock || b instanceof WallBlock) JOIN.add(BlockPos.asLong(x, y, z));
    }

    /** A block exactly as given (no joining up to neighbours): hand-built edits. */
    static void setExact(int x, int y, int z, BlockState s) {
        if (y < 1 || y > 318) return;
        POS.add(BlockPos.asLong(x, y, z));
        STATES.add(s);
    }

    static void after(Runnable r) {
        AFTER.add(r);
    }
}
