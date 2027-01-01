package net.pglol.katamod.client.story;

import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.GameMenuScreen;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.util.InputUtil;
import net.minecraft.text.Text;
import org.lwjgl.glfw.GLFW;

/** Nothing but the scene: it keeps the keys to itself while it goes on, and what's over the view (eyelids, what's said) is drawn on it. */
final class WakingScreen extends Screen {
    WakingScreen() {
        super(Text.empty());
    }

    @Override
    protected void init() {
        InputUtil.setCursorParameters(client.getWindow().getHandle(), GLFW.GLFW_CURSOR_HIDDEN, width / 2.0, height / 2.0);
    }

    @Override
    public void render(DrawContext c, int mx, int my, float d) {
        WakingView.over(c, width, height, d);
    }

    @Override
    public void renderBackground(DrawContext c, int mx, int my, float d) { }

    @Override
    public boolean keyPressed(int key, int scan, int mods) {
        if (key == GLFW.GLFW_KEY_ESCAPE) client.setScreen(new GameMenuScreen(true));
        return true;
    }

    @Override
    public void removed() {
        InputUtil.setCursorParameters(client.getWindow().getHandle(), GLFW.GLFW_CURSOR_NORMAL, width / 2.0, height / 2.0);
    }

    @Override
    public boolean shouldPause() {
        return false;
    }

    @Override
    public boolean shouldCloseOnEsc() {
        return false;
    }
}
