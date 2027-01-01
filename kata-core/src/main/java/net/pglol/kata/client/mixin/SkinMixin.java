package net.pglol.kata.client.mixin;

import net.minecraft.client.network.AbstractClientPlayerEntity;
import net.minecraft.client.util.SkinTextures;
import net.pglol.kata.api.client.Dress;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Somebody dressed by an addon (see Dress): that's their skin, everywhere it's asked for. */
@Mixin(AbstractClientPlayerEntity.class)
public abstract class SkinMixin {
    @Inject(method = "getSkinTextures", at = @At("RETURN"), cancellable = true)
    private void kata$dressed(CallbackInfoReturnable<SkinTextures> cir) {
        Dress d = Dress.of((AbstractClientPlayerEntity) (Object) this);
        if (d == null) return;
        SkinTextures s = cir.getReturnValue();
        cir.setReturnValue(new SkinTextures(d.skin(), null, s.capeTexture(), s.elytraTexture(), SkinTextures.Model.SLIM, s.secure()));
    }

    /** In a mirror even a spectator's all there. */
    @Inject(method = "isSpectator", at = @At("HEAD"), cancellable = true)
    private void kata$mirrored(CallbackInfoReturnable<Boolean> cir) {
        if (net.pglol.kata.api.client.KataClientApi.mirror) cir.setReturnValue(false);
    }
}
