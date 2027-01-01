package net.pglol.katamod.mixin;

import net.minecraft.client.MinecraftClient;
import net.pglol.katamod.client.story.DreamView;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Time slowed in the dream: the game's ticks come as far apart as it's slowed (so everything moves as smoothly as ever), or stop. */
@Mixin(MinecraftClient.class)
public abstract class DreamPaceMixin {
    @Inject(method = "getTargetMillisPerTick", at = @At("RETURN"), cancellable = true)
    private void kata$dream(float millis, CallbackInfoReturnable<Float> cir) {
        float r = DreamView.rate();
        if (r < 1) cir.setReturnValue(cir.getReturnValue() / Math.max(r, 1e-6f));
    }
}
