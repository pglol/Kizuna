package net.pglol.katamod.mixin;

import net.minecraft.server.command.FillCommand;
import net.pglol.katamod.TownEdits;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Blocks laid by /fill are changes made by hand as well (see TownEdits). */
@Mixin(FillCommand.class)
public abstract class ByFillMixin {
    @Inject(method = "execute", at = @At("HEAD"))
    private static void kata$laying(CallbackInfoReturnable<Integer> cir) {
        TownEdits.byHand = true;
    }

    @Inject(method = "execute", at = @At("RETURN"))
    private static void kata$laid(CallbackInfoReturnable<Integer> cir) {
        TownEdits.byHand = false;
    }
}
