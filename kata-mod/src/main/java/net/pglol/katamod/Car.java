package net.pglol.katamod;

import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityType;
import net.minecraft.entity.data.DataTracker;
import net.minecraft.nbt.NbtCompound;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.World;

/** A car, parked or driven. What's here is what the traffic counts on: the names and what they mean stay as they are; the car's own maker fills them in. */
public class Car extends Entity {
    /** What `put` takes. Any colour goes on any model. The show car only ever stands parked: it isn't for the traffic. */
    public static final java.util.List<String> MODELS = java.util.List.of("kei", "sedan", "van", "taxi", "truck", "show");
    public static final java.util.List<String> COLOURS = java.util.List.of("cream", "white", "silver", "grey", "navy", "teal", "olive", "maroon", "mustard", "orange");
    /** Blocks a tick, each tick: the most drive() gains, the most it eases off by, and what brake() takes off (at once, forwards or backwards). */
    public static final double GAIN = .01, EASE = .02, BRAKE = .025;

    public Car(EntityType<?> type, World world) { super(type, world); }

    /** Sets one down, wheels on the ground at `at`; null if there's no such model. `driver`: someone's at the wheel. */
    public static Car put(ServerWorld w, String model, String colour, Vec3d at, float yaw, boolean driver) { return null; }

    /** Called every tick by whoever drives it: the speed wanted (blocks a tick) and the point it steers for. It speeds up, brakes and turns like a car; the wheels follow. A speed below 0 backs it up, towards a point behind it. Not called, it rolls to a stop. */
    public void drive(double speed, Vec3d towards) {}
    /** Stops as hard as it can: nose down, tyres heard, brake lights. */
    public void brake() {}
    /** Blocks a tick, forwards (below 0: backing up). */
    public double speed() { return 0; }
    /** Half its length, and half its width. */
    public double halfLength() { return 2; }
    public double halfWidth() { return .9; }
    /** -1 left, 0 off, 1 right. */
    public void indicate(int side) {}
    /** All four blinkers, for so many ticks. */
    public void hazards(int ticks) {}
    public void horn(boolean angry) {}
    /** Too knocked about to go on: the traffic leaves it where it stands, blinkers going. */
    public boolean wrecked() { return false; }

    @Override protected void initDataTracker(DataTracker.Builder b) {}
    @Override protected void readCustomDataFromNbt(NbtCompound n) {}
    @Override protected void writeCustomDataToNbt(NbtCompound n) {}
}
