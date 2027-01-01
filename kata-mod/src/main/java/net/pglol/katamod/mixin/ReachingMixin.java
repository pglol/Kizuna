package net.pglol.katamod.mixin;

import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.gui.screen.multiplayer.ConnectScreen;
import net.minecraft.client.gui.widget.ButtonWidget;
import net.minecraft.text.Text;
import net.pglol.katamod.client.KataBoot;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Reaching the server: the dojo's scene carries on instead of Minecraft's grey screen. */
@Mixin(ConnectScreen.class)
public abstract class ReachingMixin extends Screen {
    protected ReachingMixin(Text title) {
        super(title);
    }

    /** Esc calls it off (its own button for that isn't to be seen, and isn't to be hit by accident either). */
    @Override
    public boolean keyPressed(int key, int scan, int mods) {
        if (key == 256) for (var e : children()) if (e instanceof ButtonWidget b) {
            b.onPress();
            return true;
        }
        return false;
    }

    @Override
    public boolean mouseClicked(double x, double y, int button) {
        return true;
    }

    @Inject(method = "render", at = @At("HEAD"), cancellable = true, require = 0)
    private void kata$render(DrawContext c, int mx, int my, float d, CallbackInfo ci) {
        KataBoot.reaching(c, false);
        ci.cancel();
    }
}
