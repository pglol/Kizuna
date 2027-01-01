package net.pglol.katamod.mixin;

import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.gui.screen.DownloadingTerrainScreen;
import net.minecraft.text.Text;
import net.pglol.katamod.client.KataBoot;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Joining (the world loading in): still the dojo's scene, one step further. */
@Mixin(DownloadingTerrainScreen.class)
public abstract class JoiningMixin extends Screen {
    protected JoiningMixin(Text title) {
        super(title);
    }

    /** Esc calls it off here too. */
    @Override
    public boolean keyPressed(int key, int scan, int mods) {
        if (key == 256) KataBoot.callOff();
        return true;
    }

    @Inject(method = "render", at = @At("HEAD"), cancellable = true, require = 0)
    private void kata$render(DrawContext c, int mx, int my, float d, CallbackInfo ci) {
        KataBoot.reaching(c, true);
        ci.cancel();
    }

    @Inject(method = "renderBackground", at = @At("HEAD"), cancellable = true, require = 0)
    private void kata$background(DrawContext c, int mx, int my, float d, CallbackInfo ci) {
        ci.cancel();
    }
}
