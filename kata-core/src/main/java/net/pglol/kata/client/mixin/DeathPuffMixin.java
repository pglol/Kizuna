package net.pglol.kata.client.mixin;

import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.player.PlayerEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** No puff of white smoke a second after a fighter dies: their body's lying there (see Corpses). */
@Mixin(LivingEntity.class)
public abstract class DeathPuffMixin {
    @Inject(method = "handleStatus", at = @At("HEAD"), cancellable = true)
    private void kata$noPuff(byte status, CallbackInfo ci) {
        LivingEntity e = (LivingEntity) (Object) this;
        if (status == 60 && (e instanceof PlayerEntity || e instanceof net.pglol.kata.Dummy)) ci.cancel();
    }
}
