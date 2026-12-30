package net.pglol.kata.client.mixin;

import net.minecraft.client.MinecraftClient;
import net.minecraft.client.network.ClientPlayerEntity;
import net.minecraft.client.render.GameRenderer;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.RotationAxis;
import net.pglol.kata.client.Cadence;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * The view dips as a foot comes down, once a step. (Minecraft's own dips once every 1.67 blocks, however long the
 * strides are: at a run that's more often than the feet touch the ground.) As far as Minecraft's, and off with its option.
 */
@Mixin(GameRenderer.class)
public abstract class ViewBobMixin {
    @Inject(method = "bobView", at = @At("HEAD"), cancellable = true, require = 0)
    private void kata$bob(MatrixStack m, float td, CallbackInfo ci) {
        ClientPlayerEntity p = MinecraftClient.getInstance().player;
        if (p == null || MinecraftClient.getInstance().getCameraEntity() != p) return;
        float much = MathHelper.lerp(td, p.prevStrideDistance, p.strideDistance);
        float a = Cadence.beat(p, td), up = Math.abs(MathHelper.sin(a)), side = MathHelper.cos(a);
        m.translate(side * much * 0.5f, -up * much, 0);
        m.multiply(RotationAxis.POSITIVE_Z.rotationDegrees(side * much * 3));
        m.multiply(RotationAxis.POSITIVE_X.rotationDegrees(Math.abs(MathHelper.sin(a - 0.2f)) * much * 5));
        m.translate(0, net.pglol.kata.client.Charge.coil(p) * 0.16f, 0); // (coiled for a jump: the eyes go down with it)
        ci.cancel();
    }
}
