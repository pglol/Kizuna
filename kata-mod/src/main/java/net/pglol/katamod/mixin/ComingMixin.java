package net.pglol.katamod.mixin;

import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.hud.InGameHud;
import net.minecraft.client.render.RenderTickCounter;
import net.pglol.katamod.client.KataBoot;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Coming in: no health, no keys, nothing at all over the bus till it's gone. */
@Mixin(value = InGameHud.class, priority = 500)
public class ComingMixin {
    @Inject(method = "render", at = @At("HEAD"), cancellable = true)
    private void kata$coming(DrawContext c, RenderTickCounter tick, CallbackInfo ci) {
        if (!KataBoot.coming()) return;
        KataBoot.fadeIn(c);
        ci.cancel();
    }
}
