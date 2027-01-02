package net.pglol.katamod;

import net.fabricmc.fabric.api.networking.v1.EntityTrackingEvents;
import net.fabricmc.fabric.api.networking.v1.ServerPlayConnectionEvents;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.block.BlockState;
import net.minecraft.block.Blocks;
import net.minecraft.entity.Entity;
import net.minecraft.entity.LivingEntity;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Box;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.Vec3d;
import net.pglol.kata.Dummy;
import net.pglol.katamod.wear.Persona;

import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

/** What a scene of the story needs of the town: people only one player sees, who go where they're told, the doors, and the family's car. */
public final class Cast {
    private Cast() {}

    /** People who are there for one player only: entity id, and whose. */
    private static final Map<Integer, Actor> ONLY = new ConcurrentHashMap<>();
    /** Whoever's been made up by a command, as what (a persona's json). */
    private static final Map<UUID, String> DRESSED = new ConcurrentHashMap<>();
    /** Players in a scene of their own: two of them don't see each other. */
    private static final Set<UUID> AWAY = ConcurrentHashMap.newKeySet();

    static void register() {
        EntityTrackingEvents.START_TRACKING.register((e, to) -> {
            Actor a = ONLY.get(e.getId());
            if (a != null && a.persona != null && ServerPlayNetworking.canSend(to, Characters.PersonaOf.ID)) ServerPlayNetworking.send(to, new Characters.PersonaOf(e.getId(), Characters.json(a.persona)));
        });
        EntityTrackingEvents.START_TRACKING.register((e, to) -> {
            String made = DRESSED.get(e.getUuid());
            if (made != null && ServerPlayNetworking.canSend(to, Characters.PersonaOf.ID)) ServerPlayNetworking.send(to, new Characters.PersonaOf(e.getId(), made));
        });
        // Somebody on a film set made up as a made character (see tools/lab/trailer/stage.py).
        net.fabricmc.fabric.api.command.v2.CommandRegistrationCallback.EVENT.register((d, access, env) -> d.register(net.minecraft.server.command.CommandManager.literal("kata")
            .then(net.minecraft.server.command.CommandManager.literal("dress").requires(s -> s.hasPermissionLevel(2))
                .then(net.minecraft.server.command.CommandManager.argument("who", net.minecraft.command.argument.EntityArgumentType.entity())
                    .then(net.minecraft.server.command.CommandManager.argument("as", com.mojang.brigadier.arguments.StringArgumentType.greedyString()).executes(c -> {
                        if (!(net.minecraft.command.argument.EntityArgumentType.getEntity(c, "who") instanceof Dummy who)) return 0;
                        String made = com.mojang.brigadier.arguments.StringArgumentType.getString(c, "as");
                        if (DRESSED.size() > 64) DRESSED.clear();
                        DRESSED.put(who.getUuid(), made);
                        for (ServerPlayerEntity to : net.fabricmc.fabric.api.networking.v1.PlayerLookup.tracking(who)) if (ServerPlayNetworking.canSend(to, Characters.PersonaOf.ID)) ServerPlayNetworking.send(to, new Characters.PersonaOf(who.getId(), made));
                        return 1;
                    }))))));
        EntityTrackingEvents.STOP_TRACKING.register((e, to) -> {
            Actor a = ONLY.get(e.getId());
            if (a != null && a.persona != null && ServerPlayNetworking.canSend(to, Characters.PersonaOf.ID)) ServerPlayNetworking.send(to, new Characters.PersonaOf(e.getId(), ""));
        });
        ServerPlayConnectionEvents.DISCONNECT.register((h, s) -> AWAY.remove(h.player.getUuid()));
    }

    /** Whether this player's told of them at all (see EntitySeenMixin). */
    public static boolean sees(Entity e, ServerPlayerEntity by) {
        if (ONLY.isEmpty() && AWAY.isEmpty()) return true;
        Actor a = ONLY.get(e.getId());
        if (a != null && a.body == e) return a.seen.test(by.getUuid());
        return !(e instanceof ServerPlayerEntity) || !AWAY.contains(e.getUuid()) || !AWAY.contains(by.getUuid());
    }

    public static void away(ServerPlayerEntity p, boolean on) {
        if (on) AWAY.add(p.getUuid());
        else AWAY.remove(p.getUuid());
    }

    // ---- the town ----

    public static boolean ready() {
        return Town.ready();
    }

    /** A place in the city, by the plan's own numbers. */
    public static Vec3d at(double x, double y, double z) {
        return new Vec3d(Town.AT.getX() + x, Town.AT.getY() + y, Town.AT.getZ() + z);
    }

    /** Into town (if they aren't there), and stood just there. */
    public static void bring(ServerPlayerEntity p, Vec3d at, float yaw, float pitch) {
        if (!p.getWorld().getRegistryKey().equals(Town.WORLD)) Town.bring(p);
        ServerWorld w = p.getServer().getWorld(Town.WORLD);
        if (w != null) p.teleport(w, at.x, at.y, at.z, yaw, pitch);
    }

    /** The ground there, and whoever's on it, has come. */
    public static boolean loaded(ServerWorld w, Vec3d at) {
        BlockPos b = BlockPos.ofFloored(at);
        return w.isChunkLoaded(b.getX() >> 4, b.getZ() >> 4) && w.isChunkLoaded(net.minecraft.util.math.ChunkPos.toLong(b));
    }

    /** The door there, open or shut; false if there's none. */
    public static boolean door(ServerWorld w, Vec3d at, boolean open) {
        BlockPos b = BlockPos.ofFloored(at);
        BlockState s = w.getBlockState(b);
        if (!(s.getBlock() instanceof CityDoor d)) return false;
        if (s.get(CityDoor.OPEN) != open) d.move(w, b, s, open);
        return true;
    }

    /** Takes down a name plate that's still up there. */
    public static void unname(ServerWorld w, Vec3d at) {
        BlockPos b = BlockPos.ofFloored(at);
        if (net.minecraft.registry.Registries.BLOCK.getId(w.getBlockState(b).getBlock()).getPath().startsWith("home_name_")) w.setBlockState(b, Blocks.AIR.getDefaultState());
    }

    /** The one car that stands there with this tag: found, or put (any others of it go). */
    public static Car car(ServerWorld w, String tag, String model, String colour, Vec3d at, float yaw) {
        Car car = null;
        for (Car c : w.getEntitiesByClass(Car.class, Box.of(at, 24, 12, 24), c -> c.getCommandTags().contains(tag))) {
            if (car == null && c.getPos().squaredDistanceTo(at) < 1) car = c;
            else c.discard();
        }
        if (car != null) return car;
        car = Car.put(w, model, colour, at, yaw, false);
        if (car != null) car.addCommandTag(tag);
        return car;
    }

    // ---- people ----

    /** Somebody in a scene, there for one player. They stand where they are, looking at whoever they're told to, till they're sent somewhere. */
    public static final class Actor implements Dummy.Life {
        /** A walk, in blocks a tick. */
        private static final double PACE = 0.118;

        public final Dummy body;
        /** Whoever's to see them. */
        public java.util.function.Predicate<UUID> seen;
        private final Persona persona;
        private final Walks.Way way = new Walks.Way(true);
        private Entity watch;
        private Vec3d to;
        private float facing;
        private int wait, fails, sentAt;
        private boolean there = true, run;
        /** Busy with something (Dummy's doings), whenever they're stood where they're to be. */
        public int busy;
        /** They'll put their hands up, if it comes to it. */
        public boolean fights;
        /** What they say to whoever comes up to talk (client TalkScreen); null: nothing. */
        private java.util.function.Function<ServerPlayerEntity, Talk.Line> talks;
        private ServerPlayerEntity with;

        private Actor(Dummy body, UUID of, Persona persona) {
            this.body = body;
            seen = of::equals;
            this.persona = persona;
            facing = body.getYaw();
        }

        public int id() {
            return body.getId();
        }

        public boolean talking() {
            return with != null;
        }

        /** Somebody to be talked to, and what they say to whoever does. */
        public void talks(java.util.function.Function<ServerPlayerEntity, Talk.Line> says) {
            talks = says;
            body.ways(says != null, true);
        }

        public void watch(Entity e) {
            watch = e;
        }

        /** Off to there in so many ticks, and facing that way once they've come. */
        public void go(Vec3d to, float yaw, int in) {
            via.clear();
            head(to, yaw, in);
        }

        /** There by these places, one after the other; the last is where they're going. */
        public void go(java.util.List<Vec3d> by, float yaw, int in) {
            go(by.get(0), yaw, in);
            via.addAll(by.subList(1, by.size()));
        }

        private final java.util.ArrayDeque<Vec3d> via = new java.util.ArrayDeque<>();

        private void head(Vec3d to, float yaw, int in) {
            this.to = to;
            facing = yaw;
            wait = in;
            fails = 0;
            sentAt = body.age;
            there = false;
            run = false;
            way.drop();
        }

        /** The same, at a run. */
        public void dash(Vec3d to, float yaw, int in) {
            go(to, yaw, in);
            run = true;
        }

        /** The way they face when there's nobody to look at. */
        public void face(float yaw) {
            facing = yaw;
        }

        public boolean there() {
            return there;
        }

        public void gone() {
            ONLY.remove(body.getId(), this);
            body.discard();
        }

        @Override
        public void tick(Dummy d) {
            if (with != null && !Talk.with(with, d)) {
                if (watch == with) watch = null;
                with = null;
            }
            if (there) {
                d.stand();
                if (d.doing() != busy) d.busyWith(busy);
                float y = facing;
                if (watch != null && watch.isAlive() && watch.squaredDistanceTo(d) < 14 * 14) {
                    d.getLookControl().lookAt(watch, 10, 30);
                    float t = (float) Math.toDegrees(Math.atan2(d.getX() - watch.getX(), watch.getZ() - d.getZ()));
                    if (Math.abs(MathHelper.wrapDegrees(t - facing)) > 50) y = t; // (round to them, once the head won't do)
                }
                y = MathHelper.stepUnwrappedAngleTowards(d.getYaw(), y, 6);
                d.setYaw(y);
                d.setBodyYaw(y);
                return;
            }
            if (wait-- > 0) return;
            if (d.doing() != 0) d.busyWith(0);
            int s = way.step(d, BlockPos.ofFloored(to), run ? 0.23 : PACE, run);
            boolean late = d.age - sentAt > 600;
            if (s == 1 || d.getPos().squaredDistanceTo(to) < .05) there = true;
            else if (s == -1 && ++fails > 2 || late) { // (no way in on foot: there, rather than stuck outside)
                net.pglol.kata.KataCore.LOG.info("[waking] {} found no way from {} to {} ({}): put there", d.getName().getString(), d.getBlockPos().toShortString(), BlockPos.ofFloored(to).toShortString(), late ? "late, " + way.how() : fails + " tries");
                d.refreshPositionAndAngles(to.x, to.y, to.z, facing, 0);
                there = true;
            }
            if (there && !via.isEmpty()) head(via.poll(), facing, 0);
        }

        @Override
        public boolean talk(Dummy d, ServerPlayerEntity by) {
            if (talks == null || !there || !seen.test(by.getUuid()) || with != null && with != by && Talk.with(with, d)) return false;
            Talk.Line l = talks.apply(by);
            if (l == null) return false;
            with = by;
            watch = by;
            Talk.open(by, d, "", l);
            return true;
        }

        @Override
        public boolean provoked(Dummy d, LivingEntity by) {
            return fights;
        }
    }

    /** Somebody only `p` sees. `look` is what they wear if there's no persona. */
    public static Actor actor(ServerPlayerEntity p, String name, Persona persona, int look, float size, Vec3d at, float yaw) {
        ServerWorld w = p.getServerWorld();
        Dummy d = People.make(w, at, yaw, new People.Person(name, look, persona == null ? size : persona.size(), 0, null));
        d.setInvulnerable(true);
        d.ways(false, true);
        Actor a = new Actor(d, p.getUuid(), persona);
        d.life = a;
        ONLY.put(d.getId(), a);
        w.spawnEntity(d);
        return a;
    }
}
