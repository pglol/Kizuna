package net.pglol.kata.client.mixin;

import net.minecraft.client.render.VertexConsumerProvider;
import net.minecraft.client.render.entity.EntityRenderDispatcher;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.entity.Entity;
import net.minecraft.world.WorldView;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Nobody drawn there (dead, their body lies elsewhere): no shadow left where they stood. */
@Mixin(EntityRenderDispatcher.class)
public abstract class ShadowMixin {
    @Inject(method = "renderShadow", at = @At("HEAD"), cancellable = true)
    private static void kata$gone(MatrixStack ms, VertexConsumerProvider vcp, Entity e, float opacity, float tickDelta, WorldView w, float radius, CallbackInfo ci) {
        if (net.pglol.kata.client.Corpses.hidden(e.getId())) ci.cancel();
    }
}
