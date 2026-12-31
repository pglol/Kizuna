package net.pglol.kata.client.mixin;

import net.minecraft.client.render.VertexConsumerProvider;
import net.minecraft.client.render.entity.feature.HeldItemFeatureRenderer;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.player.PlayerEntity;
import net.pglol.kata.client.KitClient;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Anything carried (a weapon, a bandage, a tool) is drawn coming out, held and put back by Kata (see Worn). */
@Mixin(HeldItemFeatureRenderer.class)
public abstract class HeldItemMixin {
    @Inject(method = "render(Lnet/minecraft/client/util/math/MatrixStack;Lnet/minecraft/client/render/VertexConsumerProvider;ILnet/minecraft/entity/LivingEntity;FFFFFF)V", at = @At("HEAD"), cancellable = true)
    private void kata$worn(MatrixStack ms, VertexConsumerProvider vcp, int light, LivingEntity e, float a, float b, float td, float age, float yaw, float pitch, CallbackInfo ci) {
        if (e instanceof PlayerEntity p ? KitClient.drawsHands(p) : e instanceof net.pglol.kata.Dummy && net.pglol.kata.api.Arms.of(e.getMainHandStack()) != null) ci.cancel();
    }
}
