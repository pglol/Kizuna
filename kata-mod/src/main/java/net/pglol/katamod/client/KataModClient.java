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
        // Distant Horizons keeps pictures of a server's land from the last time it was seen: a new town isn't in them, so the old ones go.
        try {
            var run = net.fabricmc.loader.api.FabricLoader.getInstance().getGameDir();
            var note = run.resolve("config").resolve("kata_town_seen.txt");
            String now = String.valueOf(net.pglol.katamod.Town.VERSION);
            if (!java.nio.file.Files.exists(note) || !java.nio.file.Files.readString(note).trim().equals(now)) {
                var kept = run.resolve("Distant_Horizons_server_data");
                if (java.nio.file.Files.isDirectory(kept)) try (var all = java.nio.file.Files.walk(kept, 2)) {
                    all.filter(q -> q.getFileName().toString().contains("kata_core@@town")).toList().forEach(net.pglol.katamod.TownLand::forget);
                }
                java.nio.file.Files.createDirectories(note.getParent());
                java.nio.file.Files.writeString(note, now);
            }
        } catch (Exception e) {
            net.pglol.kata.KataCore.LOG.warn("Couldn't look for old pictures of the town", e);
        }
        net.pglol.kata.client.KataBrand.scene = (c, k) -> { BusRide.reached(k * .6f); BusRide.draw(c, 1); };
        net.pglol.kata.client.KataBrand.full = true; // the whole game: Kata, in its own colours
        lockerKey = KeyBindingHelper.registerKeyBinding(new KeyBinding("key.kata.locker", InputUtil.Type.KEYSYM, GLFW.GLFW_KEY_M, "category.kata"));
        net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking.registerGlobalReceiver(net.pglol.katamod.BoutNet.Bout.ID, (payload, ctx) -> BoutHud.heard(payload));
        net.fabricmc.fabric.api.client.rendering.v1.HudRenderCallback.EVENT.register((c, tick) -> { if (!net.pglol.kata.client.Clock.replaying()) BoutHud.render(c); });
        net.fabricmc.fabric.api.client.rendering.v1.HudRenderCallback.EVENT.register((c, tick) -> { if (!net.pglol.kata.client.Clock.replaying()) KataBoot.fadeIn(c); });
        // The first one on the mat: the bout's setup card (and it taken back).
        net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking.registerGlobalReceiver(net.pglol.katamod.BoutNet.Setup.ID, (payload, ctx) -> {
            var mc = ctx.client();
            if (net.pglol.kata.client.Clock.replaying()) return;
            if (payload.open()) {
                if (mc.currentScreen == null) mc.setScreen(new BoutSetupScreen(payload.botsOnly()));
            } else if (mc.currentScreen instanceof BoutSetupScreen s) s.dropped();
        });
        // Someone's talking to you.
        net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking.registerGlobalReceiver(net.pglol.katamod.Talk.Say.ID, (payload, ctx) -> { if (!net.pglol.kata.client.Clock.replaying()) TalkScreen.heard(payload); });
        // Transitions (between rounds, teleports): the curtain over the screen.
        net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking.registerGlobalReceiver(net.pglol.katamod.BoutNet.Curtain.ID, (payload, ctx) -> { if (!net.pglol.kata.client.Clock.replaying()) Curtain.play(payload.kind(), payload.ticks()); });
        net.fabricmc.fabric.api.client.rendering.v1.HudRenderCallback.EVENT.register((c, tick) -> { if (!net.pglol.kata.client.Clock.replaying()) Curtain.hud(c); });
        // The bout says who you're facing: locked on to them (or let go).
        net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking.registerGlobalReceiver(net.pglol.katamod.BoutNet.Focus.ID, (payload, ctx) -> net.pglol.kata.client.Fight.lockOn(payload.entity()));
        net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking.registerGlobalReceiver(net.pglol.katamod.Party.State.ID, (payload, ctx) -> { if (!net.pglol.kata.client.Clock.replaying()) SocialPanel.heard(payload); });
        net.fabricmc.fabric.api.client.networking.v1.ClientPlayConnectionEvents.DISCONNECT.register((h, mc) -> mc.execute(SocialPanel::left));
        // And who's with you, and whether it's begun: nobody you can lock on to till then, nor them at all.
        net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking.registerGlobalReceiver(net.pglol.katamod.BoutNet.Sides.ID, (payload, ctx) -> net.pglol.kata.client.Fight.sides(new java.util.HashSet<>(payload.mates()), payload.notYet(), payload.blue() ? 0x5E9BFF : 0xFF5648));
        net.fabricmc.fabric.api.client.networking.v1.ClientPlayConnectionEvents.DISCONNECT.register((h, mc) -> net.pglol.kata.client.Fight.sides(java.util.Set.of(), false, 0));
        net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking.registerGlobalReceiver(net.pglol.katamod.BoutNet.Lobby.ID, (payload, ctx) -> { if (!net.pglol.kata.client.Clock.replaying()) LobbyScreen.heard(payload); });
        for (var b : net.pglol.katamod.CityKit.HOLED) net.fabricmc.fabric.api.blockrenderlayer.v1.BlockRenderLayerMap.INSTANCE.putBlock(b, net.minecraft.client.render.RenderLayer.getCutout());
        for (var b : net.pglol.katamod.CityKit.CLEAR) net.fabricmc.fabric.api.blockrenderlayer.v1.BlockRenderLayerMap.INSTANCE.putBlock(b, net.minecraft.client.render.RenderLayer.getTranslucent());
        CityDoorView.init();
        HungView.init();
        RampView.init();
        SlopeView.init();
        Aura.init();
        CarView.init();
        ThiefMark.init();
        PartyView.init();
        WeatherView.init();
        WearView.init();
        CharacterScreens.init();
        net.pglol.katamod.client.story.DreamView.init();
        net.pglol.katamod.client.story.WakingView.init();
        net.pglol.katamod.client.story.WalkView.init();
        // (a window left open: in over the sill. See tools/city/windows.py)
        net.pglol.kata.client.Parkour.open = (w, b) -> net.minecraft.registry.Registries.BLOCK.getId(w.getBlockState(b).getBlock()).getPath().matches("win_[a-z]+_open");
        net.fabricmc.fabric.api.client.rendering.v1.HudRenderCallback.EVENT.register((c, tick) -> { if (!net.pglol.kata.client.Clock.replaying() && net.pglol.kata.api.client.KataClientApi.mayHud("kit")) Aura.hud(c); });
        // The shop seal in the meditation menu (this server's; Kata Core alone has none).
        MeditationScreen.addTab(new ShopTab());
        // Friends and party beside the System tab's buttons (the launcher's, mirrored).
        MeditationScreen.systemSide = new SocialPanel();
        net.fabricmc.fabric.api.client.rendering.v1.HudRenderCallback.EVENT.register((c, tick) -> { if (!net.pglol.kata.client.Clock.replaying() && net.pglol.kata.api.client.KataClientApi.mayHud("kit")) SocialPanel.hud(c); });
        MeditationScreen.corner = Purse::draw;
        Prompts.init();
        QuestLog.register();
        Subtitles.init();
        SoftTalk.init();
        net.fabricmc.fabric.api.client.rendering.v1.HudRenderCallback.EVENT.register((c, tick) -> {
            SoftTalk.hud(c);
            Subtitles.hud(c, tick.getTickDelta(false));
        }); // (in a replay too: it's what was said)
        net.fabricmc.fabric.api.client.rendering.v1.HudRenderCallback.EVENT.register((c, tick) -> { if (!net.pglol.kata.client.Clock.replaying() && net.pglol.kata.api.client.KataClientApi.mayHud("kit")) Prompts.hud(c); });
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
