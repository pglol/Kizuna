package net.pglol.kata.client.mixin;

import net.minecraft.client.sound.SoundInstance;
import net.minecraft.client.sound.SoundSystem;
import net.pglol.kata.client.Sounds;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** One blow is one sound (see Sounds.heard). */
@Mixin(SoundSystem.class)
public abstract class SoundOnceMixin {
    @Inject(method = "play(Lnet/minecraft/client/sound/SoundInstance;)V", at = @At("HEAD"), cancellable = true)
    private void kata$once(SoundInstance s, CallbackInfo ci) {
        if (s != null && !Sounds.heard(s)) ci.cancel();
    }
}
