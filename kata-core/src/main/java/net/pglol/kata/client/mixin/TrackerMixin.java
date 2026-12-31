package net.pglol.kata.client.mixin;

import net.minecraft.entity.data.DataTracker;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** A replay from before something was changed still opens: what no longer fits is left as it is, not the end of it. */
@Mixin(DataTracker.class)
public abstract class TrackerMixin {
    @Inject(method = "copyToFrom", at = @At("HEAD"), cancellable = true)
    private void kata$old(DataTracker.Entry<?> to, DataTracker.SerializedEntry<?> from, CallbackInfo ci) {
        if (net.pglol.kata.client.Clock.replaying() && from.handler() != to.getData().dataType()) ci.cancel();
    }
}
