package net.pglol.kata.client.mixin;

import net.minecraft.client.render.GameRenderer;
import net.minecraft.client.render.RenderTickCounter;
import net.pglol.kata.client.Focus;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Focus goes over the finished world and under the screen's own things. */
@Mixin(GameRenderer.class)
public class FocusMixin {
    @Inject(method = "render", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/render/GameRenderer;renderWorld(Lnet/minecraft/client/render/RenderTickCounter;)V", shift = At.Shift.AFTER))
    private void kata$focus(RenderTickCounter tick, boolean world, CallbackInfo ci) {
        Focus.render(tick.getTickDelta(false));
    }
}
