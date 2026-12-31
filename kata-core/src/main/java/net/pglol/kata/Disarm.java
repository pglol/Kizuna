package net.pglol.kata;

import net.fabricmc.fabric.api.entity.event.v1.ServerLivingEntityEvents;
import net.minecraft.entity.EquipmentSlot;
import net.minecraft.entity.ItemEntity;
import net.minecraft.entity.LivingEntity;
import net.minecraft.item.ItemStack;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.sound.SoundCategory;
import net.minecraft.sound.SoundEvents;
import net.minecraft.util.math.Vec3d;
import net.pglol.kata.api.Arms;

/**
 * Weapons changing hands. One's kept till whoever has it is killed (it falls where they do, and it's not theirs to go back for), or till
 * it's got off them:
 *  - a blow with it met by a perfect block: taken out of their hand by a bare-handed fighter, knocked out of it by an armed one
 *    (a heavy blow always, a light one every other time)
 *  - a charged heavy on the arm, or being put down (two times in five)
 *  - in a hold: wrenched off them (X), once their grip's half gone; before that every pull wears it down
 * NPCs carry them in their main hand and lose them the same way.
 */
public final class Disarm {
    private Disarm() {}

    /** The weapon that's out in their hand, or null. */
    public static ItemStack armed(LivingEntity e) {
        if (e instanceof ServerPlayerEntity p) return Kit.weaponOut(p);
        ItemStack s = e instanceof Dummy ? e.getMainHandStack() : ItemStack.EMPTY;
        return Arms.of(s) == null ? null : s;
    }

    /** An NPC given one to carry (worn till it fights). */
    public static void give(Dummy d, ItemStack s) {
        d.equipStack(EquipmentSlot.MAINHAND, s);
        d.setEquipmentDropChance(EquipmentSlot.MAINHAND, 0); // (it's this that drops it, see register)
    }

    private static ItemStack strip(LivingEntity e) {
        if (e instanceof ServerPlayerEntity p) return Kit.disarm(p);
        ItemStack s = e.getMainHandStack().copy();
        e.equipStack(EquipmentSlot.MAINHAND, ItemStack.EMPTY);
        return s;
    }

    /** Out of their hand and on to the ground, off to a side. */
    public static boolean loose(LivingEntity e, LivingEntity by) {
        if (armed(e) == null || !(e.getWorld() instanceof ServerWorld w)) return false;
        Fighting.relayAround(e, KataNet.DISARM, 0);
        ItemStack s = strip(e);
        Vec3d away = by == null ? Vec3d.fromPolar(0, e.getYaw()) : e.getPos().subtract(by.getPos()).multiply(1, 0, 1);
        away = away.lengthSquared() < 1e-4 ? Vec3d.fromPolar(0, e.getYaw()) : away.normalize();
        double side = w.random.nextBoolean() ? 1 : -1;
        Vec3d v = away.multiply(0.1).add(-away.z * side * 0.19, 0.27, away.x * side * 0.19);
        drop(w, e.getPos().add(0, 1.1, 0), v, s);
        w.playSound(null, e.getX(), e.getY() + 1, e.getZ(), SoundEvents.ENTITY_ITEM_BREAK, SoundCategory.PLAYERS, 0.5f, 1.5f);
        return true;
    }

    /** On the ground, to be picked up by whoever wants it (F: never by walking over it). */
    public static ItemEntity drop(ServerWorld w, Vec3d at, Vec3d v, ItemStack s) {
        ItemEntity i = new ItemEntity(w, at.x, at.y, at.z, s, v.x, v.y, v.z);
        i.setPickupDelayInfinite();
        w.spawnEntity(i);
        return i;
    }

    /** Out of their hand and into the other's, if that one has room for it; on the ground if not. */
    static boolean take(LivingEntity by, LivingEntity from) {
        ItemStack s = armed(from);
        if (s == null) return false;
        boolean room = by instanceof ServerPlayerEntity p ? Kit.canArm(p) : by instanceof Dummy && by.getMainHandStack().isEmpty();
        if (!room) return loose(from, by);
        Fighting.relayAround(from, KataNet.DISARM, by.getId());
        Fighting.relayAround(by, KataNet.DISARM, -from.getId());
        s = strip(from);
        if (by instanceof ServerPlayerEntity p) Kit.arm(p, s);
        else give((Dummy) by, s);
        by.getWorld().playSound(null, by.getX(), by.getY() + 1, by.getZ(), SoundEvents.ITEM_ARMOR_EQUIP_CHAIN.value(), SoundCategory.PLAYERS, 0.8f, 1.35f);
        return true;
    }

    /** A blow of theirs met dead on. */
    static void parried(LivingEntity victim, LivingEntity by, Fighting.Move m, boolean right) {
        ItemStack s = armed(by);
        if (s == null || m == null || m.leg() || !right && !Arms.of(s).both() || victim instanceof Bag) return;
        float often = m.heavy() ? 1 : 0.5f;
        if (victim instanceof Dummy) often *= 0.3f;
        if (victim.getRandom().nextFloat() >= often) return;
        if (armed(victim) == null) take(victim, by);
        else loose(by, victim);
    }

    /** A blow that's landed on them. */
    static void struck(LivingEntity by, LivingEntity t, Fighting.Move m, float power, Fighting.Part part, boolean down) {
        if (armed(t) == null) return;
        if (part == Fighting.Part.ARM && m.heavy() && power >= 0.6f || down && t.getRandom().nextFloat() < 0.4f) loose(t, by);
    }

    /** X, holding somebody. */
    static void wrench(ServerPlayerEntity p) {
        Grapple.Hold h = Grapple.holding(p);
        if (h == null || armed(h.held) == null) return;
        if (Grapple.wrenched(h)) take(p, h.held);
    }

    static void register() {
        ServerLivingEntityEvents.AFTER_DEATH.register((e, src) -> {
            if (e instanceof ServerPlayerEntity p) Kit.loseWeapons(p);
            else if (e instanceof Dummy d && armed(d) != null && e.getWorld() instanceof ServerWorld w) {
                ItemStack s = strip(d);
                drop(w, d.getPos().add(0, 0.8, 0), new Vec3d(w.random.nextGaussian() * 0.06, 0.18, w.random.nextGaussian() * 0.06), s);
            }
        });
    }
}
