package net.pglol.kata.client.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import net.minecraft.client.MinecraftClient;
import net.minecraft.entity.LivingEntity;
import net.pglol.kata.client.Heading;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/** A jump out of a run carries on the way it was going, not the way you're looking. */
@Mixin(LivingEntity.class)
public abstract class HeadingJumpMixin {
    @WrapOperation(method = "jump", at = @At(value = "INVOKE", target = "Lnet/minecraft/entity/LivingEntity;getYaw()F"), require = 0)
    private float kata$way(LivingEntity e, Operation<Float> was) {
        return Heading.on() && e == MinecraftClient.getInstance().player ? Heading.yaw() : was.call(e);
    }
}
