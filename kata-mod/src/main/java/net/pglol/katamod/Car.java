package net.pglol.katamod;

import com.mojang.brigadier.arguments.StringArgumentType;
import net.fabricmc.fabric.api.command.v2.CommandRegistrationCallback;
import net.minecraft.block.BlockState;
import net.minecraft.command.CommandSource;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityType;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.SpawnGroup;
import net.minecraft.entity.data.DataTracker;
import net.minecraft.entity.data.TrackedData;
import net.minecraft.entity.data.TrackedDataHandlerRegistry;
import net.minecraft.nbt.NbtCompound;
import net.minecraft.registry.Registries;
import net.minecraft.registry.Registry;
import net.minecraft.server.command.ServerCommandSource;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.sound.SoundCategory;
import net.minecraft.sound.SoundEvent;
import net.minecraft.sound.SoundEvents;
import net.minecraft.text.Text;
import net.minecraft.util.Identifier;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Box;
import net.minecraft.util.math.Direction;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.World;
import net.pglol.kata.Fighting;
import net.pglol.kata.api.Solid;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

import static net.minecraft.server.command.CommandManager.argument;
import static net.minecraft.server.command.CommandManager.literal;

/** A car, parked or driven. What's here is what the traffic counts on: the names and what they mean stay as they are; the car's own maker fills them in. */
public class Car extends Entity implements Solid {
    /** What `put` takes. Any colour goes on any model. The show car only ever stands parked: it isn't for the traffic. */
    public static final List<String> MODELS = List.of("kei", "sedan", "van", "taxi", "truck", "show");
    public static final List<String> COLOURS = List.of("cream", "white", "silver", "grey", "navy", "teal", "olive", "maroon", "mustard", "orange");
    public static final int[] PAINTS = {0xE6DCC4, 0xECEBE6, 0xB9BFC4, 0x7B828B, 0x41506E, 0x5F8F8E, 0x7F8560, 0x8C4A4C, 0xCFA14E, 0xD9783F};
    /** Blocks a tick, each tick: the most drive() gains, the most it eases off by, and what brake() takes off (at once, forwards or backwards). */
    public static final double GAIN = .01, EASE = .02, BRAKE = .025;

    public static final EntityType<Car> TYPE = EntityType.Builder.<Car>create(Car::new, SpawnGroup.MISC).dimensions(1.7f, 1.5f).maxTrackingRange(8).trackingTickInterval(1).build("car");

    private static final TrackedData<Integer> LOOK = DataTracker.registerData(Car.class, TrackedDataHandlerRegistry.INTEGER), FLAGS = DataTracker.registerData(Car.class, TrackedDataHandlerRegistry.INTEGER);
    private static final TrackedData<Float> YAW = DataTracker.registerData(Car.class, TrackedDataHandlerRegistry.FLOAT), SPEED = DataTracker.registerData(Car.class, TrackedDataHandlerRegistry.FLOAT), STEER = DataTracker.registerData(Car.class, TrackedDataHandlerRegistry.FLOAT);
    private static final TrackedData<Long> HAZARDS = DataTracker.registerData(Car.class, TrackedDataHandlerRegistry.LONG);
    private static final TrackedData<NbtCompound> HURT = DataTracker.registerData(Car.class, TrackedDataHandlerRegistry.NBT_COMPOUND);
    private static final int DRIVER = 1, BRAKING = 2, LEFT = 4, RIGHT = 8, WRECKED = 16, BOOT = 32;
    /** What's broken: two bits to a pane (1 crazed, 2 gone: windscreen, rear, left, right, the doors'), then the lamps (front left, right, rear left, right), the mirrors, the bonnet up, the doors open. */
    public static final int LAMPS = 12, MIRRORS = 16, BONNET = 18, DOORS = 19;
    private static final int DENTS = 10, DENT = 8;

    public Car(EntityType<?> type, World world) {
        super(type, world);
        noClip = true;
    }

    static void register() {
        Registry.register(Registries.ENTITY_TYPE, Identifier.of("kata", "car"), TYPE);
        CommandRegistrationCallback.EVENT.register((d, access, env) -> d.register(literal("kata").then(literal("car").requires(s -> s.hasPermissionLevel(2))
                .then(literal("put").then(argument("model", StringArgumentType.word()).suggests((c, b) -> CommandSource.suggestMatching(MODELS, b))
                        .then(argument("colour", StringArgumentType.word()).suggests((c, b) -> CommandSource.suggestMatching(COLOURS, b))
                                .executes(c -> order(c.getSource(), StringArgumentType.getString(c, "model"), StringArgumentType.getString(c, "colour"), false))
                                .then(literal("driver").executes(c -> order(c.getSource(), StringArgumentType.getString(c, "model"), StringArgumentType.getString(c, "colour"), true))))))
                .then(literal("clear").executes(c -> {
                    List<? extends Car> all = c.getSource().getWorld().getEntitiesByType(TYPE, x -> true);
                    all.forEach(Entity::discard);
                    c.getSource().sendFeedback(() -> Text.literal(all.size() + " cars gone"), false);
                    return all.size();
                })))));
    }

    private static int order(ServerCommandSource s, String model, String colour, boolean driver) {
        float yaw = s.getRotation().y;
        Vec3d at = s.getPosition().add(Vec3d.fromPolar(0, yaw).multiply(4));
        if (put(s.getWorld(), model, colour, at, yaw + 90, driver) != null) return 1;
        s.sendError(Text.literal("No such car or colour"));
        return 0;
    }

    /** Sets one down, wheels on the ground at `at`; null if there's no such model. `driver`: someone's at the wheel. */
    public static Car put(ServerWorld w, String model, String colour, Vec3d at, float yaw, boolean driver) {
        int m = MODELS.indexOf(model), c = COLOURS.indexOf(colour);
        if (m < 0 || c < 0) return null;
        Car car = new Car(TYPE, w);
        car.dataTracker.set(LOOK, m * 100 + c);
        car.flag(DRIVER, driver);
        car.turn(MathHelper.wrapDegrees(yaw));
        car.setPosition(at);
        car.settle();
        car.resetPosition();
        return w.spawnEntity(car) ? car : null;
    }

    // ---- driving (server) ----

    private double speed, want, steer;
    private Vec3d towards;
    private boolean told, braking;
    private int holdBrakes, touchedAt = -99, alarm, lastHit;

    /** Called every tick by whoever drives it: the speed wanted (blocks a tick) and the point it steers for. It speeds up, brakes and turns like a car; the wheels follow. A speed below 0 backs it up, towards a point behind it. Not called, it rolls to a stop. */
    public void drive(double speed, Vec3d towards) {
        want = MathHelper.clamp(speed, -.4, 1);
        this.towards = towards;
        told = true;
    }

    /** Stops as hard as it can: nose down, tyres heard, brake lights. */
    public void brake() {
        braking = true;
    }

    /** Blocks a tick, forwards (below 0: backing up). */
    public double speed() { return getWorld().isClient ? dataTracker.get(SPEED) : speed; }
    /** Half its length, and half its width. */
    public double halfLength() { return shape().l; }
    public double halfWidth() { return shape().w; }

    /** -1 left, 0 off, 1 right. */
    public void indicate(int side) {
        flag(LEFT, side < 0);
        flag(RIGHT, side > 0);
    }

    /** All four blinkers, for so many ticks. */
    public void hazards(int ticks) {
        dataTracker.set(HAZARDS, Math.max(dataTracker.get(HAZARDS), getWorld().getTime() + ticks));
    }

    public void horn(boolean angry) {
        sound(SoundEvents.BLOCK_NOTE_BLOCK_DIDGERIDOO.value(), angry ? .9f : .5f, 1.5f);
        if (angry) sound(SoundEvents.BLOCK_NOTE_BLOCK_BIT.value(), .4f, .63f);
    }

    /** Too knocked about to go on: the traffic leaves it where it stands, blinkers going. */
    public boolean wrecked() { return is(WRECKED); }

    /** The boot, up or shut (only the van's opens). */
    public void boot(boolean open) {
        if (open != is(BOOT)) sound(open ? SoundEvents.BLOCK_BARREL_OPEN : SoundEvents.BLOCK_BARREL_CLOSE, .5f, .8f);
        flag(BOOT, open);
    }

    public boolean bootOpen() { return is(BOOT); }

    private void sound(SoundEvent s, float volume, float pitch) {
        getWorld().playSound(null, getX(), getY() + .6, getZ(), s, SoundCategory.NEUTRAL, volume, pitch);
    }

    @Override
    public void tick() {
        super.tick();
        if (getWorld().isClient) follow();
        else {
            go();
            if (alarm > 0 && alarm-- % 10 == 0) sound(SoundEvents.BLOCK_NOTE_BLOCK_BIT.value(), .35f, alarm % 20 == 0 ? 1.1f : 1.4f);
            if (wrecked() && age % 100 == 0) hazards(120);
            // It mends when nobody's there to see it.
            if (age % 200 == 0 && age - lastHit > 3600 && !dataTracker.get(HURT).isEmpty() && getWorld().getClosestPlayer(this, 48) == null) {
                dataTracker.set(HURT, new NbtCompound());
                flag(WRECKED, false);
            }
        }
    }

    private void go() {
        if (holdBrakes > 0) { holdBrakes--; braking = true; }
        double was = speed;
        if (wrecked()) braking = true;
        if (braking) speed = toward(speed, 0, BRAKE);
        else if (told) speed = toward(speed, want, speed * want >= 0 && Math.abs(want) > Math.abs(speed) ? GAIN : EASE);
        else speed = toward(speed, 0, .006);
        if (braking && was > .22 && age % 5 == 0) sound(SoundEvents.BLOCK_NETHERITE_BLOCK_STEP, .4f, 1.9f);
        flag(BRAKING, braking || is(DRIVER) && speed == 0 || told && Math.abs(want) < Math.abs(was) - .015);
        CarShape s = shape();
        if (speed != 0) {
            double yaw = Math.toRadians(getYaw()), sn = Math.sin(yaw), c = Math.cos(yaw), rx = getX() - sn * s.rear, rz = getZ() + c * s.rear, base = s.front - s.rear;
            if (told && towards != null) { // the arc from the rear axle through that point
                double dx = towards.x - rx, dz = towards.z - rz, d = dx * dx + dz * dz;
                if (d > .25) steer = toward(steer, MathHelper.clamp(Math.atan(2 * (dx * c + dz * sn) / d * base), -.62, .62), .07);
            }
            yaw -= Math.tan(steer) / base * speed;
            rx -= Math.sin(yaw) * speed;
            rz += Math.cos(yaw) * speed;
            turn((float) Math.toDegrees(yaw));
            setPosition(rx + Math.sin(yaw) * s.rear, getY(), rz - Math.cos(yaw) * s.rear);
            settle();
            if (Math.abs(speed) > .03) touch();
        } else if (age % 20 == 0) settle();
        if (dataTracker.get(SPEED) != (float) speed) dataTracker.set(SPEED, (float) speed);
        if (Math.abs(dataTracker.get(STEER) - steer) > .01) dataTracker.set(STEER, (float) steer);
        told = braking = false;
    }

    private static double toward(double a, double b, double by) {
        return a < b ? Math.min(b, a + by) : Math.max(b, a - by);
    }

    private void turn(float yaw) {
        setYaw(yaw);
        dataTracker.set(YAW, yaw);
    }

    /** Down onto its wheels. */
    private void settle() {
        CarShape s = shape();
        double f = axle(0), r = axle(2);
        if (Double.isNaN(f) && Double.isNaN(r)) setPosition(getX(), getY() - .4, getZ());
        else if (Double.isNaN(f) || Double.isNaN(r)) setPosition(getX(), Double.isNaN(f) ? r : f, getZ());
        else setPosition(getX(), r + (f - r) * -s.rear / (s.front - s.rear), getZ()); // (its middle, on the line from axle to axle)
        if (getY() < getWorld().getBottomY() - 20) discard();
    }

    /** The ground under an axle: its two wheels' (the first one's number), or the one that has any. */
    private double axle(int first) {
        double a = under(first), b = under(first + 1);
        return Double.isNaN(a) ? b : Double.isNaN(b) ? a : (a + b) / 2;
    }

    private static final java.util.Map<net.minecraft.block.Block, Integer> CLIMB = new java.util.concurrent.ConcurrentHashMap<>();

    /** How high a block's top is just there: a street uphill (a "..._uN" block) is one smooth slope, as it's drawn, not a step to a block. */
    private double top(BlockPos b, net.minecraft.block.BlockState st, double flat, double x, double z) {
        int n = CLIMB.computeIfAbsent(st.getBlock(), k -> {
            var id = net.minecraft.registry.Registries.BLOCK.getId(k);
            var m = java.util.regex.Pattern.compile(".*_u(\\d+)").matcher(id.getPath());
            return id.getNamespace().equals("kata") && m.matches() ? Integer.parseInt(m.group(1)) : -1;
        });
        if (n < 0 || !st.contains(net.minecraft.state.property.Properties.HORIZONTAL_FACING)) return flat;
        double u = x - b.getX(), v = z - b.getZ();
        return (n + switch (st.get(net.minecraft.state.property.Properties.HORIZONTAL_FACING)) { case EAST -> u; case WEST -> 1 - u; case SOUTH -> v; default -> 1 - v; }) / 16;
    }

    /** The ground under a wheel (front left, right, rear left, right), near enough to be driven onto. */
    private double under(int wheel) {
        CarShape s = shape();
        Vec3d p = at((wheel % 2 == 0 ? 1 : -1) * s.track, 0, wheel < 2 ? s.front : s.rear);
        for (int y = MathHelper.floor(getY() + .6); y >= MathHelper.floor(getY() - 1); y--) {
            BlockPos b = BlockPos.ofFloored(p.x, y, p.z);
            var st = getWorld().getBlockState(b);
            var shape = st.getCollisionShape(getWorld(), b);
            if (!shape.isEmpty() && y + shape.getMax(Direction.Axis.Y) <= getY() + .7) return y + top(b, st, shape.getMax(Direction.Axis.Y), p.x, p.z);
        }
        return Double.NaN;
    }

    /** Its brakes failed someone: a shove, or over the bonnet. Never the death of them. */
    private void touch() {
        if (age - touchedAt < 30) return;
        for (LivingEntity e : getWorld().getEntitiesByClass(LivingEntity.class, bounds().expand(.15), x -> x.isAlive() && !x.isSpectator())) {
            Vec3d p = local(e.getPos());
            if (p.y > .5 || p.z * speed <= 0 || Math.abs(p.z) < shape().l - .6 || Math.abs(p.x) > shape().w + e.getWidth() / 2 || Math.abs(p.z) > shape().l + .15 + e.getWidth() / 2) continue;
            touchedAt = age;
            Vec3d way = turned(0, 0, Math.signum(speed));
            double v = Math.abs(speed);
            if (v < .14) {
                e.setVelocity(e.getVelocity().add(way.multiply(.15 + v)).add(0, .08, 0));
                e.velocityModified = true;
            } else {
                e.damage(getDamageSources().flyIntoWall(), (float) Math.min(v * 5, Math.max(0, e.getHealth() - 1)));
                if (e.isAlive()) Fighting.knockdown(e, new Vec3d(way.x, .5, way.z), Math.min(.55, v), .3 + Math.min(.25, v * .5));
            }
            holdBrakes = 40;
            hazards(100);
            horn(false);
            return;
        }
    }

    // ---- what it looks like it's doing (client) ----

    /** Kept from tick to tick for the drawing: how far the wheels have turned, pitch, roll, and how fast it's rocking. */
    public float roll, prevRoll, lean, prevLean, pitch, prevPitch;
    /** How the road lies under it: all of it, wheels too, goes by this; pitch and lean are only its springs. */
    public float climb, prevClimb, bank, prevBank;
    private float leanV, pitchV, lastSpeed;
    /** Heaved up off one side's wheels by something thrown at it (above 0: its left ones), and coming down again. */
    public float tip, prevTip;
    private float tipV;
    private boolean laid;
    private double tx, ty, tz;
    private int lerp;

    @Override
    public void updateTrackedPositionAndAngles(double x, double y, double z, float yaw, float pitch, int steps) {
        tx = x; ty = y; tz = z;
        lerp = 3;
    }

    private void follow() {
        if (lerp > 0) {
            setPosition(getX() + (tx - getX()) / lerp, getY() + (ty - getY()) / lerp, getZ() + (tz - getZ()) / lerp);
            lerp--;
        }
        float to = MathHelper.wrapDegrees(dataTracker.get(YAW) - getYaw());
        setYaw(age < 2 ? dataTracker.get(YAW) : getYaw() + to / 3);
        if (age < 2) prevYaw = getYaw();
        prevRoll = roll; prevLean = lean; prevPitch = pitch; prevClimb = climb; prevBank = bank; prevTip = tip;
        float v = dataTracker.get(SPEED), gain = v - lastSpeed;
        lastSpeed = v;
        roll += v / (float) shape().r;
        boolean still = laid && v == 0 && lerp == 0 && climb == prevClimb && bank == prevBank && tip == 0 && tipV == 0 && Math.abs(leanV) + Math.abs(pitchV) < 1e-4 && age % 20 != 0;
        if (still || getWorld().getClosestPlayer(getX(), getY(), getZ(), 128, e -> true) == null) return;
        if (tip != 0 || tipV != 0) {
            float way = Math.signum(tip == 0 ? tipV : tip);
            tipV -= way * .0135f;
            tip += tipV;
            if (tip * way <= 0) { // back on its wheels: the springs take it, and it may hop once more
                float hard = Math.abs(tipV);
                tip = 0;
                leanV -= way * hard * .55f;
                tipV = hard > .035f ? way * hard * .3f : 0;
                if (hard > .035f) getWorld().playSound(getX(), getY(), getZ(), SoundEvents.ENTITY_IRON_GOLEM_STEP, getSoundCategory(), Math.min(1, hard * 9), .7f, false);
            }
        }
        double[] g = new double[4];
        for (int i = 0; i < 4; i++) { g[i] = under(i); if (Double.isNaN(g[i])) g[i] = getY(); }
        CarShape s = shape();
        float up = (float) Math.atan((g[0] + g[1] - g[2] - g[3]) / 2 / (s.front - s.rear)), side = (float) Math.atan((g[0] + g[2] - g[1] - g[3]) / 4 / s.track);
        climb = laid && Math.abs(up - climb) > 2e-4 ? climb + (up - climb) * .6f : up;
        bank = laid && Math.abs(side - bank) > 2e-4 ? bank + (side - bank) * .6f : side;
        if (!laid) { prevClimb = climb; prevBank = bank; laid = true; }
        // The body on its springs, by how it's braking and how hard it's cornering.
        float p = (float) MathHelper.clamp(gain * 2.2, -.06, .035);
        float l = (float) (MathHelper.clamp(v * v * dataTracker.get(STEER) * 1.6, -.07, .07));
        pitchV = (pitchV + (p - pitch) * .22f) * .78f;
        leanV = (leanV + (l - lean) * .22f) * .78f;
        pitch += pitchV;
        lean += leanV;
    }

    public String model() { return MODELS.get(MathHelper.clamp(dataTracker.get(LOOK) / 100, 0, MODELS.size() - 1)); }
    public CarShape shape() { return CarShape.of(model()); }
    public int paint() { return PAINTS[MathHelper.clamp(dataTracker.get(LOOK) % 100, 0, PAINTS.length - 1)]; }
    public boolean driven() { return is(DRIVER); }
    public boolean braked() { return is(BRAKING); }
    public float steering() { return dataTracker.get(STEER); }
    /** Lit just now, on that side? By the world's clock, so they're in step on every screen. */
    public boolean blinks(boolean left) {
        long t = getWorld().getTime();
        return t % 16 < 8 && (t < dataTracker.get(HAZARDS) || is(left ? LEFT : RIGHT));
    }
    public int broken() { return dataTracker.get(HURT).getInt("b"); }
    /** Changes when its dents do. */
    public NbtCompound hurt() { return dataTracker.get(HURT); }

    public List<double[]> dents() {
        byte[] d = hurt().getByteArray("d");
        List<double[]> all = new ArrayList<>();
        for (int i = 0; i + DENT <= d.length; i += DENT) all.add(new double[] {d[i] / 48.0, d[i + 1] / 48.0, d[i + 2] / 48.0, d[i + 3] / 127.0, d[i + 4] / 127.0, d[i + 5] / 127.0, d[i + 6] / 400.0, d[i + 7] / 100.0});
        return all;
    }

    @Override
    public void onTrackedDataSet(TrackedData<?> data) {
        super.onTrackedDataSet(data);
        if (!HURT.equals(data) || !getWorld().isClient || age < 5) return;
        NbtCompound n = hurt(); // it rocks from where it was hit
        pitchV -= n.getFloat("rz");
        leanV += n.getFloat("rx");
        float over = n.getFloat("over");
        if (Math.abs(over) > .02f && Math.abs(tip) < .12f) tipV += over;
    }

    // ---- being solid ----

    private List<Piece> pieces = List.of();
    private Box bounds;
    private double px = Double.NaN, py, pz;
    private float pyaw;
    private int plook;

    @Override
    public List<Piece> pieces() {
        if (px == getX() && py == getY() && pz == getZ() && pyaw == getYaw() && plook == dataTracker.get(LOOK)) return pieces;
        px = getX(); py = getY(); pz = getZ(); pyaw = getYaw(); plook = dataTracker.get(LOOK);
        List<Piece> all = new ArrayList<>();
        Box b = null;
        for (double[] p : shape().pieces) {
            Vec3d m = at(p[0], 0, p[1]);
            Piece q = new Piece(m.x, m.z, p[2], p[3], py + p[4], py + p[5], py + p[6], pyaw);
            all.add(q);
            double ax = p[2] * Math.abs(q.cos) + p[3] * Math.abs(q.sin), az = p[2] * Math.abs(q.sin) + p[3] * Math.abs(q.cos);
            Box k = new Box(q.x - ax, q.low, q.z - az, q.x + ax, Math.max(q.front, q.back), q.z + az);
            b = b == null ? k : b.union(k);
        }
        bounds = b;
        return pieces = all;
    }

    @Override
    public Box bounds() {
        pieces();
        return bounds;
    }

    @Override public Box getVisibilityBoundingBox() { return bounds().expand(.6); }
    @Override public boolean shouldSave() { return !driven() && super.shouldSave(); }

    @Override
    public Vec3d carry(Vec3d p) {
        if (prevX == getX() && prevY == getY() && prevZ == getZ() && prevYaw == getYaw()) return p;
        double t = Math.toRadians(MathHelper.wrapDegrees(getYaw() - prevYaw)), c = Math.cos(t), s = Math.sin(t), dx = p.x - prevX, dz = p.z - prevZ;
        return new Vec3d(getX() + dx * c - dz * s, p.y + getY() - prevY, getZ() + dx * s + dz * c);
    }

    @Override public Vec3d going(Vec3d p) { return carry(p).subtract(p); }

    private Vec3d turned(double x, double y, double z) {
        double a = Math.toRadians(getYaw()), c = Math.cos(a), s = Math.sin(a);
        return new Vec3d(x * c - z * s, y, x * s + z * c);
    }

    private Vec3d at(double x, double y, double z) { return turned(x, y, z).add(getPos()); }
    private Vec3d local(Vec3d p) { return own(p.subtract(getPos())); }

    private Vec3d own(Vec3d d) {
        double a = Math.toRadians(getYaw()), c = Math.cos(a), s = Math.sin(a);
        return new Vec3d(d.x * c + d.z * s, d.y, d.z * c - d.x * s);
    }

    // ---- being hit (server) ----

    @Override
    public void struck(Hit h) {
        float a = h.amount();
        if (h.how() == How.FEET && a < .15) return;
        Vec3d p = local(h.at()), way = own(h.way().normalize());
        sound(a > .6 ? SoundEvents.ENTITY_ZOMBIE_ATTACK_IRON_DOOR : SoundEvents.BLOCK_COPPER_HIT, Math.min(1, .3f + a * .5f), a > .6 ? .8f : .7f);
        NbtCompound n = new NbtCompound();
        byte[] d = hurt().getByteArray("d");
        int b = broken();
        if (a >= .2) {
            b = breaks(b, p, a);
            d = dent(d, p, way, a);
            lastHit = age;
            hazards(200);
            if (!driven()) alarm = 160;
        }
        n.putByteArray("d", d);
        n.putInt("b", b);
        // How it rocks: pushed over from the side, or down at the end that was landed on.
        n.putFloat("rx", (float) MathHelper.clamp((-way.x * p.y + way.y * p.x) * a * .07, -.11, .11));
        n.putFloat("rz", (float) MathHelper.clamp((-way.z * p.y * .5 - way.y * p.z * .5) * a * .06, -.08, .08));
        // Thrown at its side: the harder, the higher that side's wheels come up; up to all but going over.
        n.putFloat("over", (float) (-Math.signum(way.x) * .1 * MathHelper.clamp((a * Math.abs(way.x) * (.75 + .3 * p.y) - .3) / 1.45, 0, 1)));
        n.putInt("t", age); // (each knock's its own, the same again or not)
        dataTracker.set(HURT, n);
        double all = 0;
        for (double[] q : dents()) all += q[6];
        if (all > .8 || a > 1.7) flag(WRECKED, true);
    }

    private byte[] dent(byte[] d, Vec3d p, Vec3d way, float a) {
        int into = -1;
        double best = d.length >= DENTS * DENT ? 1e9 : .3 * .3;
        for (int i = 0; i < d.length; i += DENT) {
            double q = p.squaredDistanceTo(d[i] / 48.0, d[i + 1] / 48.0, d[i + 2] / 48.0);
            if (q < best) { best = q; into = i; }
        }
        double deep = Math.min(.2, .02 + a * .1);
        if (into >= 0) { // the same place again: deeper
            d = d.clone();
            d[into + 6] = (byte) Math.min(100, d[into + 6] + deep * 240);
            return d;
        }
        d = Arrays.copyOf(d, d.length + DENT);
        double[] v = {p.x * 48, p.y * 48, p.z * 48, way.x * 127, way.y * 127, way.z * 127, deep * 400, 100 * Math.min(.65, .32 + a * .2)};
        for (int i = 0; i < DENT; i++) d[d.length - DENT + i] = (byte) MathHelper.clamp(v[i], -127, 127);
        return d;
    }

    private int breaks(int b, Vec3d p, float a) {
        CarShape s = shape();
        boolean left = p.x > 0, side = Math.abs(p.x) > s.w - .3;
        if (p.y > s.deck(p.z) + .03 && p.y < s.roof - .02 && p.z < s.wsBase + .3 && p.z > s.rwBase - .3) {
            int pane = p.z > s.wsTop && Math.abs(p.x) < s.foot - .1 ? 0 : p.z < s.rwTop + .05 && Math.abs(p.x) < s.foot - .1 ? 1 : (p.z > s.doors[1] ? 4 : 2) + (left ? 0 : 1);
            int was = b >> pane * 2 & 3, now = a > .7 || was > 0 ? 2 : 1;
            if (now > was) {
                b = b & ~(3 << pane * 2) | now << pane * 2;
                sound(SoundEvents.BLOCK_GLASS_BREAK, now == 2 ? .8f : .3f, now == 2 ? .9f : 1.5f);
            }
        }
        if (Math.abs(p.z) > s.l - .35 && Math.abs(p.x) > .3 && p.y < s.deck(p.z) + .1) b |= 1 << LAMPS + (p.z > 0 ? 0 : 2) + (left ? 0 : 1);
        if (side && a > .3 && Math.abs(p.z - s.doors[0]) < .4 && p.y > .6) b |= 1 << MIRRORS + (left ? 0 : 1);
        if (a > 1 && p.z > s.wsBase + .1) b |= 1 << BONNET;
        if (a > 1 && side && p.z < s.doors[0] + .2 && p.z > s.doors[1] - .2) b |= 1 << DOORS + (left ? 0 : 1);
        return b;
    }

    // ---- kept ----

    private boolean is(int f) { return (dataTracker.get(FLAGS) & f) != 0; }

    private void flag(int f, boolean on) {
        int was = dataTracker.get(FLAGS), now = on ? was | f : was & ~f;
        if (now != was) dataTracker.set(FLAGS, now);
    }

    @Override
    protected void initDataTracker(DataTracker.Builder b) {
        b.add(LOOK, 0).add(FLAGS, 0).add(YAW, 0f).add(SPEED, 0f).add(STEER, 0f).add(HAZARDS, 0L).add(HURT, new NbtCompound());
    }

    @Override
    protected void readCustomDataFromNbt(NbtCompound n) {
        dataTracker.set(LOOK, Math.max(0, MODELS.indexOf(n.getString("model"))) * 100 + Math.max(0, COLOURS.indexOf(n.getString("colour"))));
        dataTracker.set(HURT, n.getCompound("hurt").copy());
        flag(WRECKED, n.getBoolean("wrecked"));
        dataTracker.set(YAW, getYaw());
    }

    @Override
    protected void writeCustomDataToNbt(NbtCompound n) {
        n.putString("model", model());
        n.putString("colour", COLOURS.get(dataTracker.get(LOOK) % 100));
        n.put("hurt", hurt().copy());
        n.putBoolean("wrecked", wrecked());
    }

    @Override public BlockState made() { return net.minecraft.block.Blocks.IRON_BLOCK.getDefaultState(); }
}
