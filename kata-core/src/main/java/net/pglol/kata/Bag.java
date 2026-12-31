package net.pglol.kata;

import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityType;
import net.minecraft.entity.EquipmentSlot;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.attribute.DefaultAttributeContainer;
import net.minecraft.entity.attribute.EntityAttributes;
import net.minecraft.entity.damage.DamageSource;
import net.minecraft.entity.data.DataTracker;
import net.minecraft.entity.data.TrackedData;
import net.minecraft.entity.data.TrackedDataHandlerRegistry;
import net.minecraft.item.ItemStack;
import net.minecraft.sound.SoundCategory;
import net.minecraft.sound.SoundEvents;
import net.minecraft.util.Arm;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.World;

import java.util.List;
import java.util.function.Predicate;

/**
 * A punching bag, as something to fight: it can be locked on to and struck like anybody, takes every blow and never goes down.
 * It has no look of its own: whoever hangs one draws it (and says when it's still there), and hears each blow it takes
 * ({@link #STRUCK}) to swing it.
 */
public class Bag extends LivingEntity {
    private static final TrackedData<Integer> BLOWS = DataTracker.registerData(Bag.class, TrackedDataHandlerRegistry.INTEGER);

    public interface Struck {
        /** On every screen: which way it was hit, and how hard (0..1). */
        void at(Bag bag, Vec3d way, float power);
    }

    public static Struck STRUCK = (b, w, p) -> { };
    /** Is what this one stands for still hanging there? */
    public static Predicate<Bag> THERE = b -> true;

    public Bag(EntityType<? extends Bag> type, World world) {
        super(type, world);
        setNoGravity(true);
        setSilent(true);
    }

    static DefaultAttributeContainer.Builder attributes() {
        return createLivingAttributes().add(EntityAttributes.GENERIC_MAX_HEALTH, 20).add(EntityAttributes.GENERIC_KNOCKBACK_RESISTANCE, 1);
    }

    @Override
    protected void initDataTracker(DataTracker.Builder b) {
        super.initDataTracker(b);
        b.add(BLOWS, 0);
    }

    /** A blow landed: this way, this hard. */
    public void struck(Vec3d way, float power, boolean heavy) {
        if (getWorld().isClient) return;
        int yaw = MathHelper.floorMod(Math.round((float) Math.toDegrees(Math.atan2(-way.x, way.z)) / 360f * 256), 256), hard = MathHelper.clamp(Math.round(power * 255), 1, 255);
        dataTracker.set(BLOWS, (dataTracker.get(BLOWS) + (1 << 16) & 0x7fff0000) | yaw << 8 | hard);
        getWorld().playSound(null, getX(), getBodyY(0.6), getZ(), heavy ? SoundEvents.ENTITY_PLAYER_ATTACK_KNOCKBACK : SoundEvents.ENTITY_PLAYER_ATTACK_STRONG, SoundCategory.PLAYERS, 0.7f, 0.62f + random.nextFloat() * 0.12f);
        getWorld().playSound(null, getX(), getBodyY(1), getZ(), SoundEvents.BLOCK_CHAIN_STEP, SoundCategory.PLAYERS, 0.35f + power * 0.4f, 0.8f + random.nextFloat() * 0.2f);
    }

    @Override
    public void onTrackedDataSet(TrackedData<?> d) {
        super.onTrackedDataSet(d);
        if (!BLOWS.equals(d) || !getWorld().isClient || age < 1) return;
        int v = dataTracker.get(BLOWS);
        STRUCK.at(this, Vec3d.fromPolar(0, (v >> 8 & 255) * 360f / 256), (v & 255) / 255f);
    }

    @Override
    public void tick() {
        if (getWorld().isClient) {
            baseTick();
            return;
        }
        age++;
        if (age % 20 == 0 && !THERE.test(this)) discard();
    }

    /** Anything else that hits it (a thrown thing, a blade) sets it going too. */
    @Override
    public boolean damage(DamageSource source, float amount) {
        if (getWorld().isClient) return false;
        Entity by = source.getSource();
        if (by != null) struck(getPos().subtract(by.getPos()).multiply(1, 0, 1), Math.min(1, amount / 12), false);
        return false;
    }

    @Override public boolean isCollidable() { return true; }
    @Override public boolean isPushable() { return false; }
    @Override public void pushAwayFrom(Entity e) { }
    @Override protected void pushAway(Entity e) { }
    @Override public void takeKnockback(double s, double x, double z) { }
    @Override public void setVelocity(Vec3d v) { }
    @Override public void addVelocity(double x, double y, double z) { }
    @Override public boolean shouldRenderName() { return false; }
    public boolean isAffectedByPotions() { return false; }
    @Override public Iterable<ItemStack> getArmorItems() { return List.of(); }
    @Override public ItemStack getEquippedStack(EquipmentSlot s) { return ItemStack.EMPTY; }
    @Override public void equipStack(EquipmentSlot s, ItemStack i) { }
    @Override public Arm getMainArm() { return Arm.RIGHT; }
}
