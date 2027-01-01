package net.pglol.kata.client.mixin;

import net.minecraft.client.render.entity.EntityRenderer;
import net.minecraft.entity.Entity;
import net.minecraft.entity.ItemEntity;
import net.pglol.kata.api.Arms;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** A weapon leant on a wall or hung in a rack isn't drawn where the item is: no round shadow on the floor in front of it. */
@Mixin(EntityRenderer.class)
public abstract class LeftShadowMixin {
    @Inject(method = "getShadowRadius(Lnet/minecraft/entity/Entity;)F", at = @At("HEAD"), cancellable = true, require = 0)
    private void kata$left(Entity e, CallbackInfoReturnable<Float> cir) {
        if (e instanceof ItemEntity i && Arms.Left.of(i) != null) cir.setReturnValue(0f);
    }
}
