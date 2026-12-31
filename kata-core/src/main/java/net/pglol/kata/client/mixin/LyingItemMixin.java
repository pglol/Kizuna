package net.pglol.kata.client.mixin;

import net.minecraft.client.render.VertexConsumerProvider;
import net.minecraft.client.render.entity.ItemEntityRenderer;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.entity.ItemEntity;
import net.pglol.kata.client.Worn;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** A weapon on the ground lies there: no hovering, no spinning. */
@Mixin(ItemEntityRenderer.class)
public abstract class LyingItemMixin {
    @Inject(method = "render(Lnet/minecraft/entity/ItemEntity;FFLnet/minecraft/client/util/math/MatrixStack;Lnet/minecraft/client/render/VertexConsumerProvider;I)V", at = @At("HEAD"), cancellable = true)
    private void kata$lying(ItemEntity e, float yaw, float td, MatrixStack ms, VertexConsumerProvider vcp, int light, CallbackInfo ci) {
        if (Worn.lying(e, td, ms, vcp, light)) ci.cancel();
    }
}
