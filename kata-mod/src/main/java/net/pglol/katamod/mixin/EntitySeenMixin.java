package net.pglol.katamod.mixin;

import net.minecraft.entity.Entity;
import net.minecraft.server.network.ServerPlayerEntity;
import net.pglol.katamod.Cast;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Who's in somebody's own scene isn't there for anyone else (see Cast). */
@Mixin(Entity.class)
public abstract class EntitySeenMixin {
    @Inject(method = "canBeSpectated", at = @At("HEAD"), cancellable = true)
    private void kata$only(ServerPlayerEntity by, CallbackInfoReturnable<Boolean> ci) {
        if (!Cast.sees((Entity) (Object) this, by)) ci.setReturnValue(false);
    }
}
