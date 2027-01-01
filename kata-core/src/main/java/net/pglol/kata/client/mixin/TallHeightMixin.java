package net.pglol.kata.client.mixin;

import net.minecraft.entity.Entity;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.player.PlayerEntity;
import net.pglol.kata.Dummy;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** How tall somebody tall really is, whatever they fit under (see TallMixin). */
@Mixin(Entity.class)
public abstract class TallHeightMixin {
    @Inject(method = "getHeight", at = @At("RETURN"), cancellable = true)
    private void kata$tall(CallbackInfoReturnable<Float> ci) {
        Entity self = (Entity) (Object) this;
        if (!(self instanceof PlayerEntity || self instanceof Dummy)) return;
        float k = ((LivingEntity) self).getScale();
        if (k > 1) ci.setReturnValue(ci.getReturnValueF() * k);
    }
}
