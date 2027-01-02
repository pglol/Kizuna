package net.pglol.kata.client.mixin;

import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.damage.DamageSource;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.sound.SoundEvent;
import net.pglol.kata.Dummy;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Struck by someone, a fighter doesn't give Minecraft's yelp: the blow is what's heard. (Drowning, fire and the rest still are.) */
@Mixin({LivingEntity.class, PlayerEntity.class})
public abstract class YelpMixin {
    @Inject(method = "getHurtSound", at = @At("HEAD"), cancellable = true)
    private void kata$noYelp(DamageSource source, CallbackInfoReturnable<SoundEvent> cir) {
        if (((Object) this instanceof PlayerEntity || (Object) this instanceof Dummy) && source.getAttacker() instanceof LivingEntity) cir.setReturnValue(null);
    }
}
