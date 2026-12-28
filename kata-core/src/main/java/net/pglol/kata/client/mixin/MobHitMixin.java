package net.pglol.kata.client.mixin;

import net.minecraft.client.render.entity.LivingEntityRenderer;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.entity.LivingEntity;
import net.pglol.kata.client.MobHits;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Creatures struck by a fighter are thrown about by it (see MobHits). */
@Mixin(LivingEntityRenderer.class)
public abstract class MobHitMixin {
    @Inject(method = "setupTransforms", at = @At("TAIL"))
    private void kata$struck(LivingEntity entity, MatrixStack matrices, float animationProgress, float bodyYaw, float tickDelta, float scale, CallbackInfo ci) {
        MobHits.pose(entity, matrices, bodyYaw);
    }
}
