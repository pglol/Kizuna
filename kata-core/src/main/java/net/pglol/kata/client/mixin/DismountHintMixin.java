package net.pglol.kata.client.mixin;

import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.hud.InGameHud;
import net.minecraft.client.network.ClientPlayNetworkHandler;
import net.minecraft.text.Text;
import net.pglol.kata.api.Seated;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

/** Sitting down says nothing on the screen about keys. */
@Mixin(ClientPlayNetworkHandler.class)
public abstract class DismountHintMixin {
    @Redirect(method = "onEntityPassengersSet", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/gui/hud/InGameHud;setOverlayMessage(Lnet/minecraft/text/Text;Z)V"))
    private void kata$quiet(InGameHud hud, Text text, boolean tinted) {
        if (!Seated.on(MinecraftClient.getInstance().player)) hud.setOverlayMessage(text, tinted);
    }
}
