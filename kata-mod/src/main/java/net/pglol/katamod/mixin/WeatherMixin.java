package net.pglol.katamod.mixin;

import net.minecraft.client.render.LightmapTextureManager;
import net.minecraft.client.render.WorldRenderer;
import net.minecraft.client.world.ClientWorld;
import net.minecraft.particle.ParticleEffect;
import net.pglol.katamod.client.WeatherView;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.Redirect;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** In the town the rain's our own (WeatherView): not the game's sheets of it, nor its splashes. How it sounds is still the game's. */
@Mixin(WorldRenderer.class)
public abstract class WeatherMixin {
    @Inject(method = "renderWeather", at = @At("HEAD"), cancellable = true, require = 0)
    private void kata$weather(LightmapTextureManager light, float delta, double x, double y, double z, CallbackInfo ci) {
        if (WeatherView.ours()) ci.cancel();
    }

    @Redirect(method = "tickRainSplashing", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/world/ClientWorld;addParticle(Lnet/minecraft/particle/ParticleEffect;DDDDDD)V"), require = 0)
    private void kata$splash(ClientWorld w, ParticleEffect p, double x, double y, double z, double a, double b, double c) {
        if (!WeatherView.ours()) w.addParticle(p, x, y, z, a, b, c);
    }
}
