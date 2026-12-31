package net.pglol.katamod.mixin;

import net.minecraft.server.network.ServerPlayerInteractionManager;
import net.minecraft.util.math.BlockPos;
import net.pglol.katamod.TownEdits;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** A block broken by a player is a change made by hand (see TownEdits). */
@Mixin(ServerPlayerInteractionManager.class)
public abstract class ByHandMixin {
    @Inject(method = "tryBreakBlock", at = @At("HEAD"))
    private void kata$breaking(BlockPos pos, CallbackInfoReturnable<Boolean> cir) {
        TownEdits.byHand = true;
    }

    @Inject(method = "tryBreakBlock", at = @At("RETURN"))
    private void kata$broken(BlockPos pos, CallbackInfoReturnable<Boolean> cir) {
        TownEdits.byHand = false;
    }
}
