package net.pglol.katamod.client;

import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keybinding.v1.KeyBindingHelper;
import net.minecraft.client.option.KeyBinding;
import net.pglol.kata.client.MeditationScreen;
import net.minecraft.client.util.InputUtil;
import org.lwjgl.glfw.GLFW;

/** The Kata interface: the locker (M) is the way into the game's menus. */
public final class KataModClient implements ClientModInitializer {
    private static KeyBinding lockerKey;

    @Override
    public void onInitializeClient() {
        net.pglol.kata.client.KataBrand.full = true; // the whole game: Kata, in its own colours
        lockerKey = KeyBindingHelper.registerKeyBinding(new KeyBinding("key.kata.locker", InputUtil.Type.KEYSYM, GLFW.GLFW_KEY_M, "category.kata"));
        net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking.registerGlobalReceiver(net.pglol.katamod.BoutNet.Bout.ID, (payload, ctx) -> BoutHud.heard(payload));
        net.fabricmc.fabric.api.client.rendering.v1.HudRenderCallback.EVENT.register((c, tick) -> BoutHud.render(c));
        net.fabricmc.fabric.api.client.rendering.v1.HudRenderCallback.EVENT.register((c, tick) -> KataBoot.fadeIn(c));
        // The first one on the mat: the bout's setup card (and it taken back).
        net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking.registerGlobalReceiver(net.pglol.katamod.BoutNet.Setup.ID, (payload, ctx) -> {
            var mc = ctx.client();
            if (payload.open()) {
                if (mc.currentScreen == null) mc.setScreen(new BoutSetupScreen(payload.botsOnly()));
            } else if (mc.currentScreen instanceof BoutSetupScreen s) s.dropped();
        });
        // The run to school: what this roof asks of you.
        net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking.registerGlobalReceiver(net.pglol.katamod.TownStory.Step.ID, (payload, ctx) -> StoryHud.heard(payload));
        net.fabricmc.fabric.api.client.rendering.v1.HudRenderCallback.EVENT.register((c, tick) -> StoryHud.render(c));
        // Someone's talking to you.
        net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking.registerGlobalReceiver(net.pglol.katamod.Talk.Say.ID, (payload, ctx) -> TalkScreen.heard(payload));
        // Transitions (between rounds, teleports): the curtain over the screen.
        net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking.registerGlobalReceiver(net.pglol.katamod.BoutNet.Curtain.ID, (payload, ctx) -> Curtain.play(payload.kind(), payload.ticks()));
        net.fabricmc.fabric.api.client.rendering.v1.HudRenderCallback.EVENT.register((c, tick) -> Curtain.hud(c));
        // The bout says who you're facing: locked on to them (or let go).
        net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking.registerGlobalReceiver(net.pglol.katamod.BoutNet.Focus.ID, (payload, ctx) -> net.pglol.kata.client.Fight.lockOn(payload.entity()));
        // And who's with you, and whether it's begun: nobody you can lock on to till then, nor them at all.
        net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking.registerGlobalReceiver(net.pglol.katamod.BoutNet.Sides.ID, (payload, ctx) -> net.pglol.kata.client.Fight.sides(new java.util.HashSet<>(payload.mates()), payload.notYet(), payload.blue() ? 0x5E9BFF : 0xFF5648));
        net.fabricmc.fabric.api.client.networking.v1.ClientPlayConnectionEvents.DISCONNECT.register((h, mc) -> net.pglol.kata.client.Fight.sides(java.util.Set.of(), false, 0));
        net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking.registerGlobalReceiver(net.pglol.katamod.BoutNet.Lobby.ID, (payload, ctx) -> LobbyScreen.heard(payload));
        for (var b : net.pglol.katamod.CityKit.HOLED) net.fabricmc.fabric.api.blockrenderlayer.v1.BlockRenderLayerMap.INSTANCE.putBlock(b, net.minecraft.client.render.RenderLayer.getCutout());
        for (var b : net.pglol.katamod.CityKit.CLEAR) net.fabricmc.fabric.api.blockrenderlayer.v1.BlockRenderLayerMap.INSTANCE.putBlock(b, net.minecraft.client.render.RenderLayer.getTranslucent());
        CityDoorView.init();
        RampView.init();
        Aura.init();
        CarView.init();
        net.fabricmc.fabric.api.client.rendering.v1.HudRenderCallback.EVENT.register((c, tick) -> Aura.hud(c));
        // The shop seal in the meditation menu (this server's; Kata Core alone has none).
        MeditationScreen.addTab(new ShopTab());
        // Friends and party beside the System tab's buttons (the launcher's, mirrored).
        MeditationScreen.systemSide = new SocialPanel();
        net.fabricmc.fabric.api.client.rendering.v1.HudRenderCallback.EVENT.register((c, tick) -> SocialPanel.hud(c));
        Prompts.init();
        net.fabricmc.fabric.api.client.rendering.v1.HudRenderCallback.EVENT.register((c, tick) -> Prompts.hud(c));
        ClientTickEvents.END_CLIENT_TICK.register(Prompts::tick);
        ClientTickEvents.END_CLIENT_TICK.register(mc -> {
            if (mc.player != null && mc.player.age % 20 == 0) SocialPanel.tick();
        });
        net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking.registerGlobalReceiver(net.pglol.katamod.Shop.WalletOf.ID, (payload, ctx) -> ShopTab.heard(payload));
        ClientTickEvents.END_CLIENT_TICK.register(mc -> {
            while (lockerKey.wasPressed()) if (mc.currentScreen == null && mc.player != null) mc.setScreen(new LockerScreen());
        });
    }
}
