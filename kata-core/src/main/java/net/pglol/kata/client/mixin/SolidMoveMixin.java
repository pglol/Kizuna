package net.pglol.kata.client.mixin;

import net.minecraft.entity.Entity;
import net.minecraft.entity.MovementType;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.World;
import net.pglol.kata.Solids;
import net.pglol.kata.api.Solid;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Whatever moves is stopped by solids as well as blocks, and slides along them however they stand (see Solids.move). */
@Mixin(Entity.class)
public abstract class SolidMoveMixin implements Solids.Rider {
    @Shadow public abstract World getWorld();
    @Shadow public abstract Vec3d getVelocity();
    @Shadow public abstract void setVelocity(double x, double y, double z);

    @Unique private Solid kata$on;
    @Unique private Vec3d kata$out, kata$had;
    @Unique private boolean kata$wallX, kata$wallZ;

    @Override public Solid kata$on() { return kata$on; }
    @Override public void kata$on(Solid s) { kata$on = s; }
    @Override public void kata$out(Vec3d n) { kata$out = n; }

    @Inject(method = "adjustMovementForCollisions(Lnet/minecraft/util/math/Vec3d;)Lnet/minecraft/util/math/Vec3d;", at = @At("HEAD"))
    private void kata$blocksFirst(Vec3d asked, CallbackInfoReturnable<Vec3d> cir) {
        ((Solids.Here) getWorld()).kata$moving(true);
    }

    @Inject(method = "adjustMovementForCollisions(Lnet/minecraft/util/math/Vec3d;)Lnet/minecraft/util/math/Vec3d;", at = @At("RETURN"), cancellable = true)
    private void kata$thenSolids(Vec3d asked, CallbackInfoReturnable<Vec3d> cir) {
        ((Solids.Here) getWorld()).kata$moving(false);
        Vec3d went = cir.getReturnValue(), left = Solids.move((Entity) (Object) this, asked, went);
        kata$wallX = Math.abs(went.x - asked.x) > 1e-5;
        kata$wallZ = Math.abs(went.z - asked.z) > 1e-5;
        if (left != went) cir.setReturnValue(left);
    }

    @Inject(method = "move", at = @At("HEAD"))
    private void kata$before(MovementType type, Vec3d by, CallbackInfo ci) {
        kata$out = null;
        kata$had = getVelocity();
    }

    /** Minecraft stops dead whatever's stopped at all; along something turned, only what went into it is lost. */
    @Inject(method = "move", at = @At("TAIL"))
    private void kata$slide(MovementType type, Vec3d by, CallbackInfo ci) {
        if (kata$out == null || kata$had == null) return;
        double in = Math.min(0, kata$had.x * kata$out.x + kata$had.z * kata$out.z);
        setVelocity(kata$wallX ? 0 : kata$had.x - kata$out.x * in, getVelocity().y, kata$wallZ ? 0 : kata$had.z - kata$out.z * in);
        kata$out = null;
    }
}
