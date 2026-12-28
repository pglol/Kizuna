package net.pglol.kata.client.mixin;

import net.minecraft.client.particle.Particle;
import net.minecraft.client.particle.ParticleManager;
import net.minecraft.particle.ParticleEffect;
import net.minecraft.particle.ParticleTypes;
import net.pglol.kata.client.Fx;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.ModifyVariable;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** What Minecraft throws up itself round a blow, a fall or a death (stars, hearts, a sweep, white puffs) is drawn as Kata's own; the little pieces of block aren't drawn at all. */
@Mixin(ParticleManager.class)
public abstract class OwnParticlesMixin {
    @ModifyVariable(method = "addParticle(Lnet/minecraft/particle/ParticleEffect;DDDDDD)Lnet/minecraft/client/particle/Particle;", at = @At("HEAD"), argsOnly = true)
    private ParticleEffect kata$own(ParticleEffect was) {
        return Fx.ours(was);
    }

    @Inject(method = "addParticle(Lnet/minecraft/particle/ParticleEffect;DDDDDD)Lnet/minecraft/client/particle/Particle;", at = @At("HEAD"), cancellable = true)
    private void kata$noPieces(ParticleEffect was, double x, double y, double z, double vx, double vy, double vz, CallbackInfoReturnable<Particle> ci) {
        if (was.getType() == ParticleTypes.BLOCK) ci.setReturnValue(null);
    }
}
