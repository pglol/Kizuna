package net.pglol.kata.client.mixin;

import net.minecraft.client.sound.AbstractSoundInstance;
import net.minecraft.client.sound.Sound;
import net.minecraft.client.sound.SoundManager;
import net.minecraft.client.sound.WeightedSoundSet;
import net.minecraft.util.Identifier;
import net.minecraft.util.math.random.Random;
import net.pglol.kata.client.Sounds;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.ModifyArg;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** The fights' sounds come out of the set the player has chosen, and never the same take twice running. */
@Mixin(AbstractSoundInstance.class)
public abstract class SoundTakeMixin {
    @Shadow protected Sound sound;
    @Shadow @Final protected Identifier id;
    @Shadow protected Random random;

    @ModifyArg(method = "getSoundSet", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/sound/SoundManager;get(Lnet/minecraft/util/Identifier;)Lnet/minecraft/client/sound/WeightedSoundSet;"))
    private Identifier kata$set(Identifier was) {
        return Sounds.inSet(was);
    }

    @Inject(method = "getSoundSet", at = @At("RETURN"))
    private void kata$another(SoundManager manager, CallbackInfoReturnable<WeightedSoundSet> cir) {
        WeightedSoundSet set = cir.getReturnValue();
        if (set == null || sound == null || !id.getNamespace().equals(net.pglol.kata.KataCore.ID)) return;
        for (int i = 0; i < 6 && Sounds.again(id, sound.getIdentifier()); i++) sound = set.getSound(random);
        if (Sounds.TRACE) System.out.println("SFX play " + id.getPath() + " " + sound.getIdentifier().getPath());
    }
}
