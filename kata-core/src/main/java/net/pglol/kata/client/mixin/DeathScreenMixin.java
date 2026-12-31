package net.pglol.kata.client.mixin;

import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.DeathScreen;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.text.Text;
import net.pglol.kata.client.Down;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Minecraft's death screen, with nothing of it left to see: no red, no title, no score (see Down). */
@Mixin(DeathScreen.class)
public abstract class DeathScreenMixin extends Screen {
    @Shadow @Final private Text message;

    private DeathScreenMixin(Text t) {
        super(t);
    }

    @Inject(method = "init", at = @At("TAIL"))
    private void kata$ours(CallbackInfo ci) {
        clearChildren();
        for (var b : Down.buttons(width, height)) addDrawableChild(b);
    }

    @Inject(method = "render", at = @At("HEAD"), cancellable = true)
    private void kata$draw(DrawContext c, int mx, int my, float delta, CallbackInfo ci) {
        Down.draw(c, width, height, message);
        for (var e : children()) if (e instanceof net.minecraft.client.gui.Drawable d) d.render(c, mx, my, delta);
        ci.cancel();
    }

    @Inject(method = "renderBackground", at = @At("HEAD"), cancellable = true)
    private void kata$noRed(DrawContext c, int mx, int my, float delta, CallbackInfo ci) {
        ci.cancel();
    }
}
