package net.pglol.kata.client.mixin;

import net.minecraft.client.particle.ParticleManager;
import net.minecraft.particle.ParticleEffect;
import net.pglol.kata.client.Fx;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyVariable;

/** What Minecraft throws up itself round a blow, a fall or a death (stars, hearts, a sweep, white puffs, dust) is drawn as Kata's own. */
@Mixin(ParticleManager.class)
public abstract class OwnParticlesMixin {
    @ModifyVariable(method = "addParticle(Lnet/minecraft/particle/ParticleEffect;DDDDDD)Lnet/minecraft/client/particle/Particle;", at = @At("HEAD"), argsOnly = true)
    private ParticleEffect kata$own(ParticleEffect was) {
        return Fx.ours(was);
    }
}
