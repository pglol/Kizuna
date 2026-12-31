package net.pglol.kata.client.mixin;

import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.damage.DamageSource;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Hurt in a hold: no legs striding on the spot (Minecraft sets anyone's going when they're hurt; the hold shows its own blows, see Grip). */
@Mixin(LivingEntity.class)
public abstract class HeldStillMixin {
    @Inject(method = "onDamaged", at = @At("TAIL"))
    private void kata$still(DamageSource by, CallbackInfo ci) {
        LivingEntity e = (LivingEntity) (Object) this;
        if (e.getWorld().isClient && net.pglol.kata.client.Grip.choke(e.getId())) e.limbAnimator.setSpeed((float) Math.min(1, Math.hypot(e.getX() - e.prevX, e.getZ() - e.prevZ) * 4));
    }
}
