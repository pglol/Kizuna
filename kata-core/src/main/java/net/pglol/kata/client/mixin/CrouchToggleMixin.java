package net.pglol.kata.client.mixin;

import net.minecraft.client.input.Input;
import net.minecraft.client.input.KeyboardInput;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** A tapped crouch stays down (Move.crouchOn) without the key held. */
@Mixin(KeyboardInput.class)
public abstract class CrouchToggleMixin {
    @org.spongepowered.asm.mixin.Unique
    private boolean kata$old;

    @Inject(method = "tick", at = @At("TAIL"), require = 0)
    private void kata$crouch(boolean slowDown, float slowDownFactor, CallbackInfo ci) {
        Input in = (Input) (Object) this;
        if (net.pglol.kata.client.Move.crouchOn) in.sneaking = true;
        // Sat down out of a crouch: that crouch is over (it would have you straight up again); getting up is a new press.
        boolean sat = net.pglol.kata.api.Seated.on(net.minecraft.client.MinecraftClient.getInstance().player);
        if (!sat) kata$old = in.sneaking;
        else if (!in.sneaking) kata$old = false;
        else if (kata$old) in.sneaking = false;
        net.pglol.kata.client.Heading.input(in);
    }
}
