package net.pglol.kata.client.mixin;

import net.minecraft.client.gui.hud.InGameHud;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** No vanilla hotbar, hearts, armour, hunger, air or XP: Kata draws its own bars (see Hud). */
@Mixin(InGameHud.class)
public abstract class HudMixin {
    /** The impact frames redraw the picture before anything of the HUD is on it. */
    @Inject(method = "render", at = @At("HEAD"))
    private void kata$frames(net.minecraft.client.gui.DrawContext c, net.minecraft.client.render.RenderTickCounter t, CallbackInfo ci) {
        if (!net.pglol.kata.client.Clock.replaying()) net.pglol.kata.client.KataClient.frames();
    }

    /** (none in a scene) */
    @Inject(method = "renderCrosshair", at = @At("HEAD"), cancellable = true)
    private void kata$aim(CallbackInfo ci) {
        if (!net.pglol.kata.api.client.KataClientApi.mayHud("aim")) ci.cancel();
    }

    @Inject(method = "renderHotbar", at = @At("HEAD"), cancellable = true)
    private void kata$hotbar(CallbackInfo ci) {
        // (Building in creative with Minecraft's controls: its hotbar is back.)
        if (net.pglol.kata.client.KitClient.kata(net.minecraft.client.MinecraftClient.getInstance().player)) ci.cancel();
    }

    /** (The name of what's just come to hand: the cross shows that.) */
    @Inject(method = "renderHeldItemTooltip", at = @At("HEAD"), cancellable = true)
    private void kata$name(CallbackInfo ci) {
        if (net.pglol.kata.client.KitClient.kata(net.minecraft.client.MinecraftClient.getInstance().player)) ci.cancel();
    }

    @Inject(method = "renderStatusBars", at = @At("HEAD"), cancellable = true)
    private void kata$bars(CallbackInfo ci) {
        ci.cancel();
    }

    @Inject(method = "renderExperienceBar", at = @At("HEAD"), cancellable = true)
    private void kata$xp(CallbackInfo ci) {
        ci.cancel();
    }

    @Inject(method = "renderExperienceLevel", at = @At("HEAD"), cancellable = true)
    private void kata$level(CallbackInfo ci) {
        ci.cancel();
    }

    @Inject(method = "renderMountHealth", at = @At("HEAD"), cancellable = true, require = 0)
    private void kata$mount(CallbackInfo ci) {
        ci.cancel();
    }
}
