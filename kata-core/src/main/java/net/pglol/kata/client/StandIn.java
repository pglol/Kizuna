package net.pglol.kata.client;

import com.mojang.authlib.GameProfile;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.network.OtherClientPlayerEntity;
import net.minecraft.client.world.ClientWorld;
import net.minecraft.entity.Entity;
import net.minecraft.entity.attribute.EntityAttributes;
import net.minecraft.entity.player.PlayerEntity;
import net.pglol.kata.Dummy;
import net.pglol.kata.rig.Pose;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

/**
 * A friend going the way a player went (see Trail) moves just as a player does. So while they're at it they're posed as one: by a
 * player nobody sees, always where they are and doing what they do, with their number.
 */
final class StandIn {
    private StandIn() {}

    private static final Map<Integer, OtherClientPlayerEntity> ALL = new HashMap<>();

    /** Whoever has this number, as a player (null: nobody a player's moves are for). */
    static PlayerEntity of(int id) {
        ClientWorld w = MinecraftClient.getInstance().world;
        Entity e = w == null ? null : w.getEntityById(id);
        return e instanceof PlayerEntity p ? p : e instanceof Dummy d ? of(d) : null;
    }

    private static OtherClientPlayerEntity of(Dummy d) {
        OtherClientPlayerEntity p = ALL.get(d.getId());
        if (p == null || p.getWorld() != d.getWorld()) {
            if (ALL.size() > 32) ALL.clear();
            p = new OtherClientPlayerEntity((ClientWorld) d.getWorld(), new GameProfile(UUID.randomUUID(), "friend"));
            p.setId(d.getId());
            ALL.put(d.getId(), p);
        }
        var size = p.getAttributeInstance(EntityAttributes.GENERIC_SCALE);
        if (size != null && size.getBaseValue() != d.getScale()) {
            size.setBaseValue(d.getScale());
            p.calculateDimensions();
        }
        if (p.age != d.age) {
            p.age = d.age;
            p.limbAnimator.updateLimbs(d.limbAnimator.getSpeed(), 1);
        }
        p.setPose(d.getPose());
        p.setPosition(d.getPos());
        p.prevX = d.prevX;
        p.prevY = d.prevY;
        p.prevZ = d.prevZ;
        p.lastRenderX = d.lastRenderX;
        p.lastRenderY = d.lastRenderY;
        p.lastRenderZ = d.lastRenderZ;
        p.setVelocity(d.getX() - d.prevX, d.getY() - d.prevY, d.getZ() - d.prevZ);
        p.setYaw(d.getYaw());
        p.prevYaw = d.prevYaw;
        p.bodyYaw = d.bodyYaw;
        p.prevBodyYaw = d.prevBodyYaw;
        p.headYaw = d.headYaw;
        p.prevHeadYaw = d.prevHeadYaw;
        p.setPitch(d.getPitch());
        p.prevPitch = d.prevPitch;
        p.setOnGround(d.isOnGround());
        p.setSprinting(d.isSprinting());
        return p;
    }

    static Pose pose(Dummy d, float td) {
        return Animator.pose(of(d), td);
    }
}
