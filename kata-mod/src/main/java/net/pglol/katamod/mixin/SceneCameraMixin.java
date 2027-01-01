package net.pglol.katamod.mixin;

import net.minecraft.client.render.Camera;
import net.minecraft.entity.Entity;
import net.minecraft.world.BlockView;
import net.pglol.katamod.client.story.WakingView;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** A scene's own camera, over whatever Kata Core's has made of it (so after that one: the priority). */
@Mixin(value = Camera.class, priority = 1500)
public abstract class SceneCameraMixin {
    @Shadow private boolean thirdPerson;

    @Shadow protected abstract void setPos(double x, double y, double z);

    @Shadow protected abstract void setRotation(float yaw, float pitch);

    @Inject(method = "update", at = @At("TAIL"))
    private void kata$scene(BlockView area, Entity focusedEntity, boolean thirdPerson, boolean inverseView, float tickDelta, CallbackInfo ci) {
        Camera self = (Camera) (Object) this;
        WakingView.Shot s = WakingView.shot(self, tickDelta);
        if (s == null) return;
        this.thirdPerson = s.outside();
        setRotation(s.yaw(), s.pitch());
        setPos(s.at().x, s.at().y, s.at().z);
        if (s.roll() != 0) self.getRotation().rotateZ((float) Math.toRadians(s.roll()));
    }
}
