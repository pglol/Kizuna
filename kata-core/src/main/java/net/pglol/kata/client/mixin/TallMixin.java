package net.pglol.kata.client.mixin;

import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityDimensions;
import net.minecraft.entity.EntityPose;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.player.PlayerEntity;
import net.pglol.kata.Dummy;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * Somebody tall goes wherever anybody else does: through a door two blocks high, under a shelf. What's in their way is met at an
 * ordinary height; how tall they are to fight, and to look at, stays (see TallHeightMixin; and they stoop under it, see Stoop).
 */
@Mixin(LivingEntity.class)
public abstract class TallMixin {
    @Shadow protected abstract EntityDimensions getBaseDimensions(EntityPose pose);
    @Shadow public abstract float getScale();

    @Inject(method = "getDimensions", at = @At("RETURN"), cancellable = true)
    private void kata$fits(EntityPose pose, CallbackInfoReturnable<EntityDimensions> ci) {
        Entity self = (Entity) (Object) this;
        if (pose == EntityPose.SLEEPING || !(self instanceof PlayerEntity || self instanceof Dummy) || getScale() <= 1) return;
        EntityDimensions d = ci.getReturnValue();
        float most = getBaseDimensions(pose).height();
        if (d.height() > most) ci.setReturnValue(new EntityDimensions(d.width(), most, Math.min(d.eyeHeight(), most - 0.03f), d.attachments(), d.fixed()));
    }
}
