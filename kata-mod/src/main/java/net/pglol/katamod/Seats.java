package net.pglol.katamod;

import net.fabricmc.fabric.api.event.player.UseBlockCallback;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityType;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.SpawnGroup;
import net.minecraft.entity.data.DataTracker;
import net.minecraft.nbt.NbtCompound;
import net.minecraft.registry.Registries;
import net.minecraft.registry.Registry;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.state.property.Properties;
import net.minecraft.util.ActionResult;
import net.minecraft.util.Hand;
import net.minecraft.util.Identifier;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Box;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.World;
import net.pglol.kata.Dummy;
import net.pglol.kata.api.Seated;

import java.util.Map;

/** Anything made to be sat on can be: use it, and you're sat facing the way it does. Sneak to get up. */
public final class Seats {
    private Seats() {}

    public static EntityType<Seat> SEAT;
    /** What's sat on, and how high up. */
    private static final Map<String, Double> HIGH = new java.util.HashMap<>();

    /** Holds whoever's sat, and is gone when they are. */
    public static final class Seat extends Entity implements Seated {
        private Vec3d back;

        public Seat(EntityType<?> type, World world) {
            super(type, world);
            noClip = true;
            setNoGravity(true);
        }

        @Override
        protected void initDataTracker(DataTracker.Builder b) { }

        @Override
        protected void readCustomDataFromNbt(NbtCompound n) { }

        @Override
        protected void writeCustomDataToNbt(NbtCompound n) { }

        @Override
        public void tick() {
            if (!getWorld().isClient && (!hasPassengers() || height(getWorld(), getBlockPos()) == null)) discard();
            // Hit while sat: on their feet, whatever comes of it.
            if (!getWorld().isClient && getFirstPassenger() instanceof LivingEntity p && p.hurtTime > 0) p.stopRiding();
        }

        @Override
        protected void updatePassengerPosition(Entity p, PositionUpdater to) {
            super.updatePassengerPosition(p, to);
            turn(p);
        }

        @Override
        public void onPassengerLookAround(Entity p) {
            turn(p);
        }

        private void turn(Entity p) {
            p.setBodyYaw(getYaw());
            float off = MathHelper.wrapDegrees(p.getYaw() - getYaw()), in = MathHelper.clamp(off, -110, 110);
            p.prevYaw += in - off;
            p.setYaw(p.getYaw() + in - off);
            p.setHeadYaw(p.getYaw());
        }

        @Override
        public Vec3d updatePassengerForDismount(LivingEntity p) {
            return back != null ? back : super.updatePassengerForDismount(p);
        }
    }

    /** Things nobody walks over: what's sat on, and what's eaten or worked at. */
    static boolean furniture(net.minecraft.block.BlockState s) {
        Identifier id = Registries.BLOCK.getId(s.getBlock());
        if (!id.getNamespace().equals(KataMod.ID)) return false;
        Double h = HIGH.get(id.getPath());
        return h != null ? h > .3 : id.getPath().matches(".*(table|desk|counter|kotatsu|bench|bartop|stool|chair|sofa|crate|shelf|planter|parasol).*");
    }

    /** How it's sat on. */
    private static int kind(World w, BlockPos p) {
        Identifier id = Registries.BLOCK.getId(w.getBlockState(p).getBlock());
        if (!id.getNamespace().equals(KataMod.ID)) return CHAIR_;
        String n = id.getPath().replaceAll("_m[0-9a-f]{5}$", "");
        double h = HIGH.getOrDefault(n, .5);
        if (n.matches("bath_rider|home_panda")) return Seated.RIDER;
        if (n.matches("toilet")) return Seated.TOILET;
        if (n.matches("cushion|old_zabuton|schoolgrounds_plank")) return Seated.FLOOR;
        if (n.matches("futon|neon_pod|office_nap|home_bed|home_bunk|schoolwing_bed|forestarena_cot")) return Seated.BED;
        if (n.matches("neon_racer_seat|harbour_cab_seat|building_seat")) return Seated.WHEEL;
        if (n.matches("bath_dryer|bath_massage|old_rickshaw|office_chair_boss|schoolwing_armchair")) return Seated.ARMS;
        if (n.matches(".*sofa|office_lounge|schoolwing_readchair")) return Seated.SOFA;
        if (n.matches("office_chair.*|room_chair|schoolwing_pcchair|schoolmain_swivel|schoolwing_pianostool")) return Seated.DESK;
        if (h > .6) return Seated.STOOL;
        if (n.matches("bath_stool.*|old_pail|borders_yaen|borders_stump")) return Seated.LOW;
        return n.matches(".*(bench|endai|busseat|bus_seat|station_._seat.*|festival_seat|rattan).*") ? Seated.BENCH : CHAIR_;
    }

    private static final int CHAIR_ = Seated.CHAIR;

    private static Double height(World w, BlockPos p) {
        Identifier id = Registries.BLOCK.getId(w.getBlockState(p).getBlock());
        return id.getNamespace().equals(KataMod.ID) ? HIGH.get(id.getPath()) : null;
    }

    static void register() {
        try (var in = Seats.class.getResourceAsStream("/kata_seats.txt")) { // (kit.py writes it: name, height)
            for (String l : new String(in.readAllBytes(), java.nio.charset.StandardCharsets.UTF_8).trim().split("\n")) HIGH.put(l.split(" ")[0], Double.parseDouble(l.trim().split(" ")[1]));
        } catch (java.io.IOException e) {
            throw new IllegalStateException("What can be sat on (kata_seats.txt) can't be read", e);
        }
        Seated.KINDS[0] = Seats::kind;
        SEAT = Registry.register(Registries.ENTITY_TYPE, Identifier.of(KataMod.ID, "seat"),
            EntityType.Builder.<Seat>create(Seat::new, SpawnGroup.MISC).dimensions(.1f, .1f).passengerAttachments(0f).disableSaving().disableSummon().maxTrackingRange(6).build("seat"));
        net.pglol.kata.api.KataApi.onLook((st, w, at, p) -> p.hasVehicle() || height(w, at) == null ? null : "Sit");
        UseBlockCallback.EVENT.register((p, w, hand, hit) -> {
            BlockPos at = hit.getBlockPos();
            Double h = hand == Hand.MAIN_HAND && !(p.isSneaking() && !p.getMainHandStack().isEmpty()) && !p.isSpectator() && !p.hasVehicle() ? height(w, at) : null;
            if (h == null) return ActionResult.PASS;
            if (w.isClient) return ActionResult.SUCCESS;
            return p instanceof ServerPlayerEntity sp && sit(sp, at, h) ? ActionResult.SUCCESS : ActionResult.FAIL;
        });
    }

    static boolean sit(ServerPlayerEntity p, BlockPos at, double h) {
        World w = p.getWorld();
        if (!w.getEntitiesByClass(Entity.class, new Box(at).expand(0, .6, 0), e -> e instanceof Seat || e instanceof Dummy d && d.seated()).isEmpty()) return false; // (taken)
        if (!w.getBlockState(at.up()).getCollisionShape(w, at.up()).isEmpty()) return false;
        Seat s = new Seat(SEAT, w);
        float yaw = w.getBlockState(at).get(Properties.HORIZONTAL_FACING).asRotation();
        s.back = p.getPos();
        p.setSneaking(false); // (out of a crouch first)
        p.setPose(net.minecraft.entity.EntityPose.STANDING);
        s.refreshPositionAndAngles(at.getX() + .5, at.getY() + h + .02, at.getZ() + .5, yaw, 0);
        w.spawnEntity(s);
        p.networkHandler.requestTeleport(at.getX() + .5, at.getY() + h, at.getZ() + .5, yaw, 0);
        return p.startRiding(s, true);
    }
}
