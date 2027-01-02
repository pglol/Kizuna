package net.pglol.kata.client.mixin;

import net.minecraft.client.MinecraftClient;
import net.minecraft.client.input.Input;
import net.pglol.kata.client.Heading;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** A run goes on whichever way it's headed (Minecraft's own stops unless it's the way you look). */
@Mixin(Input.class)
public abstract class HeadingMixin {
    @Inject(method = "hasForwardMovement", at = @At("RETURN"), cancellable = true)
    private void kata$anyWay(CallbackInfoReturnable<Boolean> r) {
        MinecraftClient mc = MinecraftClient.getInstance();
        if (Heading.on() && mc.player != null && mc.player.input == (Object) this) r.setReturnValue(true);
    }
}
