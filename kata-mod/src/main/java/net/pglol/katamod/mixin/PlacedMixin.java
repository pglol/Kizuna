package net.pglol.katamod.mixin;

import net.minecraft.item.BlockItem;
import net.minecraft.item.ItemPlacementContext;
import net.minecraft.util.ActionResult;
import net.pglol.katamod.TownEdits;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** A block put down by a player is a change made by hand (see TownEdits). */
@Mixin(BlockItem.class)
public abstract class PlacedMixin {
    @Inject(method = "place(Lnet/minecraft/item/ItemPlacementContext;)Lnet/minecraft/util/ActionResult;", at = @At("HEAD"))
    private void kata$placing(ItemPlacementContext c, CallbackInfoReturnable<ActionResult> cir) {
        if (!c.getWorld().isClient && c.getPlayer() != null) TownEdits.byHand = true;
    }

    @Inject(method = "place(Lnet/minecraft/item/ItemPlacementContext;)Lnet/minecraft/util/ActionResult;", at = @At("RETURN"))
    private void kata$placed(ItemPlacementContext c, CallbackInfoReturnable<ActionResult> cir) {
        if (!c.getWorld().isClient) TownEdits.byHand = false;
    }
}
