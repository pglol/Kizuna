package net.pglol.katamod.mixin;

import net.minecraft.client.option.KeyBinding;
import net.minecraft.client.util.InputUtil;
import net.pglol.katamod.client.story.DreamView;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** The dream's tips: while one's up, only the keys it's about do anything. */
@Mixin(KeyBinding.class)
public abstract class DreamKeysMixin {
    @Inject(method = "onKeyPressed", at = @At("HEAD"), cancellable = true)
    private static void kata$press(InputUtil.Key key, CallbackInfo ci) {
        if (DreamView.stops(key, true)) ci.cancel();
    }

    @Inject(method = "setKeyPressed", at = @At("HEAD"), cancellable = true)
    private static void kata$hold(InputUtil.Key key, boolean pressed, CallbackInfo ci) {
        if (pressed && DreamView.stops(key, false)) ci.cancel();
    }
}
