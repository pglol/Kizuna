package net.pglol.katamod.mixin;

import net.minecraft.entity.Entity;
import net.minecraft.server.world.ServerWorld;
import net.pglol.katamod.story.Dream;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Time slowed in somebody's dream: the fighters in it get fewer ticks, or none. */
@Mixin(ServerWorld.class)
public abstract class DreamTimeMixin {
    @Inject(method = "tickEntity", at = @At("HEAD"), cancellable = true)
    private void kata$dream(Entity e, CallbackInfo ci) {
        if (Dream.held(e)) ci.cancel();
    }
}
