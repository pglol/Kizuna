package net.pglol.katamod.mixin;

import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import net.minecraft.client.sound.SoundSystem;
import net.minecraft.sound.SoundCategory;
import net.pglol.katamod.client.story.WalkView;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/** With headphones on and something playing in them, the world's further off. */
@Mixin(SoundSystem.class)
public abstract class HeadphonesMixin {
    @ModifyReturnValue(method = "getAdjustedVolume(FLnet/minecraft/sound/SoundCategory;)F", at = @At("RETURN"), require = 0)
    private float kata$muffled(float v, float asked, SoundCategory c) {
        return c == SoundCategory.MUSIC || c == SoundCategory.MASTER || c == SoundCategory.VOICE ? v : v * WalkView.outside();
    }
}
