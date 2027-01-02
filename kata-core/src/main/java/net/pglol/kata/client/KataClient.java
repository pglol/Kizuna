package net.pglol.kata.client;

import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.command.v2.ClientCommandManager;
import net.fabricmc.fabric.api.client.command.v2.ClientCommandRegistrationCallback;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keybinding.v1.KeyBindingHelper;
import net.fabricmc.fabric.api.client.rendering.v1.HudRenderCallback;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.option.KeyBinding;
import net.minecraft.client.option.Perspective;
import net.minecraft.client.util.InputUtil;
import org.lwjgl.glfw.GLFW;

public final class KataClient implements ClientModInitializer {
    private static KeyBinding editorKey;
    public static KeyBinding lockKey, deckKey, dodgeKey, shoulderKey;
    private static long lastFrame;
    private static boolean openEditor;

    @Override
    public void onInitializeClient() {
        Fx.init();
        net.pglol.kata.KataNet.CLIENT_SLIDING = p -> Parkour.view(p).mode() == Parkour.Mode.SLIDE;
        net.pglol.kata.KataNet.CLIENT_ON_EDGE = p -> {
            Parkour.Mode m = Parkour.view(p).mode();
            return m == Parkour.Mode.HOP || m == Parkour.Mode.HANG || m == Parkour.Mode.PULL || m == Parkour.Mode.MANTLE;
        };
        net.pglol.kata.KataNet.CLIENT_HOLDING = p -> Rigging.of(p) != Rigging.Mode.NONE;
        for (var c : net.fabricmc.loader.api.FabricLoader.getInstance().getEntrypointContainers(net.pglol.kata.api.KataApi.CLIENT_ENTRYPOINT, net.pglol.kata.api.client.KataClientAddon.class)) {
            try {
                c.getEntrypoint().initClient();
            } catch (Throwable t) {
                net.pglol.kata.KataCore.LOG.error("Kata addon {} failed to start on the client", c.getProvider().getMetadata().getId(), t);
            }
        }
        editorKey = KeyBindingHelper.registerKeyBinding(new KeyBinding("key.kata_core.pose_editor", InputUtil.Type.KEYSYM, GLFW.GLFW_KEY_O, "category.kata_core"));
        ClientCommandRegistrationCallback.EVENT.register((d, reg) -> d.register(ClientCommandManager.literal("kdebug").executes(c -> {
            Fight.debug = !Fight.debug;
            Fight.send(net.pglol.kata.KataNet.DEBUG, Fight.debug ? 1 : 0, 0);
            c.getSource().sendFeedback(net.minecraft.text.Text.literal("Kata strike debug " + (Fight.debug ? "on: every body's limb hitboxes are drawn (yellow), your striking limb red (green when it touches); every strike is reported here and in kata_hits.log in your game folder" : "off")));
            return 1;
        })));
        ClientTickEvents.END_CLIENT_TICK.register(Telemetry::tick);
        // Live tracking of every body's animation, every frame (see Telemetry).
        // To try the looks of a blow on: /kfx line glow|ink|flash|smear, /kfx frames none|ink|negative|lines|duo|manga|star|void.
        net.pglol.kata.api.client.KataClientApi.unseen(Replays::unseen);
        ClientCommandRegistrationCallback.EVENT.register((d, reg) -> d.register(ClientCommandManager.literal("kfx")
            .then(ClientCommandManager.literal("line").then(ClientCommandManager.argument("look", com.mojang.brigadier.arguments.StringArgumentType.word())
                .suggests((c, b) -> net.minecraft.command.CommandSource.suggestMatching(Edge.LINES, b))
                .executes(c -> pick(c.getSource(), "Line", Edge.LINES, com.mojang.brigadier.arguments.StringArgumentType.getString(c, "look"), i -> Edge.line = i))))
            .then(ClientCommandManager.literal("frames").then(ClientCommandManager.argument("look", com.mojang.brigadier.arguments.StringArgumentType.word())
                .suggests((c, b) -> net.minecraft.command.CommandSource.suggestMatching(Frames.LOOKS, b))
                .executes(c -> pick(c.getSource(), "Frames", Frames.LOOKS, com.mojang.brigadier.arguments.StringArgumentType.getString(c, "look"), Look::frames))))
            .then(ClientCommandManager.literal("sounds").then(ClientCommandManager.argument("look", com.mojang.brigadier.arguments.StringArgumentType.word())
                .suggests((c, b) -> net.minecraft.command.CommandSource.suggestMatching(Sounds.SETS, b))
                .executes(c -> pick(c.getSource(), "Fight sounds", Sounds.SETS, com.mojang.brigadier.arguments.StringArgumentType.getString(c, "look"), Sounds::choose))))
            // How often a running leap off an edge is a flip.
            .then(ClientCommandManager.literal("flips").then(ClientCommandManager.argument("look", com.mojang.brigadier.arguments.StringArgumentType.word())
                .suggests((c, b) -> net.minecraft.command.CommandSource.suggestMatching(Parkour.FLIPS, b))
                .executes(c -> pick(c.getSource(), "Flips", Parkour.FLIPS, com.mojang.brigadier.arguments.StringArgumentType.getString(c, "look"), i -> Parkour.flips = i))))));
        ClientCommandRegistrationCallback.EVENT.register((d, reg) -> d.register(ClientCommandManager.literal("ktrace")
            .executes(c -> {
                c.getSource().sendFeedback(net.minecraft.text.Text.literal(Telemetry.on ? Telemetry.stop() : Telemetry.start(false)));
                return 1;
            })
            .then(ClientCommandManager.literal("me").executes(c -> {
                c.getSource().sendFeedback(net.minecraft.text.Text.literal(Telemetry.start(true)));
                return 1;
            }))
            .then(ClientCommandManager.literal("mark").then(ClientCommandManager.argument("what", com.mojang.brigadier.arguments.StringArgumentType.greedyString()).executes(c -> {
                Telemetry.mark(com.mojang.brigadier.arguments.StringArgumentType.getString(c, "what"));
                c.getSource().sendFeedback(net.minecraft.text.Text.literal(Telemetry.on ? "Marked." : "Not tracing (/ktrace to start)."));
                return 1;
            })))));
        ClientCommandRegistrationCallback.EVENT.register((d, reg) -> d.register(ClientCommandManager.literal("kclimb").executes(c -> {
            Rigging.trace = !Rigging.trace;
            c.getSource().sendFeedback(net.minecraft.text.Text.literal(Rigging.trace
                ? "Climb trace on: every frame on a chain or bars goes to kata-climb-trace.csv in your game folder (markers: green where the hands should be, red where they're drawn). /kclimb again to stop."
                : "Climb trace off (saved to kata-climb-trace.csv)."));
            if (!Rigging.trace) Rigging.flushTrace();
            return 1;
        })));
        ClientCommandRegistrationCallback.EVENT.register((d, reg) -> d.register(ClientCommandManager.literal("kpose").executes(c -> {
            openEditor = true;
            return 1;
        })));
        deckKey = KeyBindingHelper.registerKeyBinding(new KeyBinding("key.kata_core.deck", InputUtil.Type.KEYSYM, GLFW.GLFW_KEY_K, "category.kata_core"));
        lockKey = KeyBindingHelper.registerKeyBinding(new KeyBinding("key.kata_core.lock_on", InputUtil.Type.KEYSYM, GLFW.GLFW_KEY_R, "category.kata_core"));
        shoulderKey = KeyBindingHelper.registerKeyBinding(new KeyBinding("key.kata_core.shoulder", InputUtil.Type.KEYSYM, GLFW.GLFW_KEY_CAPS_LOCK, "category.kata_core"));
        // A Camera button at the top left of the pause menu.
        net.fabricmc.fabric.api.client.screen.v1.ScreenEvents.AFTER_INIT.register((client, screen, w, h) -> {
            if (screen instanceof net.minecraft.client.gui.screen.GameMenuScreen)
                net.fabricmc.fabric.api.client.screen.v1.Screens.getButtons(screen).add(net.minecraft.client.gui.widget.ButtonWidget.builder(
                    net.minecraft.text.Text.literal("Camera"), b -> client.setScreen(new KataCamScreen(screen))).dimensions(6, 6, 60, 20).build());
        });
        dodgeKey = KeyBindingHelper.registerKeyBinding(new KeyBinding("key.kata_core.dodge", InputUtil.Type.KEYSYM, GLFW.GLFW_KEY_LEFT_ALT, "category.kata_core"));
        net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking.registerGlobalReceiver(net.pglol.kata.KataNet.RagOf.ID,
            (payload, ctx) -> Ragdoll.heard(payload.entity(), payload.points()));
        // What you did yourself: only news when it's a recording of you that's being watched.
        net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking.registerGlobalReceiver(net.pglol.kata.KataNet.Echo.ID, (payload, ctx) -> {
            if (Clock.replaying()) heard(payload.of());
        });
        net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking.registerGlobalReceiver(net.pglol.kata.KataNet.Corpse.ID,
            (payload, ctx) -> heard(payload));
        net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking.registerGlobalReceiver(net.pglol.kata.KataNet.FightOf.ID,
            (payload, ctx) -> Fight.remote(payload.entity(), payload.kind(), payload.a()));
        net.fabricmc.fabric.api.client.rendering.v1.WorldRenderEvents.START.register(ctx -> {
            Clock.frame();
            long now = Clock.now();
            float dt = lastFrame == 0 ? 0 : Math.min(0.1f, (now - lastFrame) / 1e9f);
            lastFrame = now;
            Animator.newFrame();
            Fight.guideFrame(); // the view turned where it's being guided, smoothly, a little each frame
            Fight.frame(MinecraftClient.getInstance(), ctx.tickCounter().getTickDelta(false), dt);
            Finish.frame(MinecraftClient.getInstance(), ctx.tickCounter().getTickDelta(false));
            Sounds.frame(MinecraftClient.getInstance(), ctx.tickCounter().getTickDelta(false));
            Pummels.frame(MinecraftClient.getInstance());
            Duels.frame(MinecraftClient.getInstance());
            Grip.frame(MinecraftClient.getInstance(), ctx.tickCounter().getTickDelta(false));
        });
        SolidFeel.init();
        net.fabricmc.fabric.api.client.rendering.v1.WorldRenderEvents.AFTER_ENTITIES.register(Stance::render);
        net.fabricmc.fabric.api.client.rendering.v1.EntityRendererRegistry.register(net.pglol.kata.KataEntities.DUMMY, DummyRenderer::new);
        net.fabricmc.fabric.api.client.rendering.v1.EntityRendererRegistry.register(net.pglol.kata.KataEntities.BAG, net.minecraft.client.render.entity.EmptyEntityRenderer::new); // (drawn by whatever hangs it)
        ClientTickEvents.START_CLIENT_TICK.register(KataClient::early);
        ClientTickEvents.END_CLIENT_TICK.register(KataClient::tick);
        net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking.registerGlobalReceiver(net.pglol.kata.KataNet.ActOf.ID,
            (payload, ctx) -> heard(payload));
        net.fabricmc.fabric.api.client.rendering.v1.WorldRenderEvents.AFTER_ENTITIES.register(Marker::render);
        HudRenderCallback.EVENT.register((c, tick) -> { if (!Clock.replaying()) Hud.render(c, tick.getTickDelta(false)); });
        HudRenderCallback.EVENT.register((c, tick) -> { if (!Clock.replaying()) ImpactFrames.render(c, tick); });
        HudRenderCallback.EVENT.register((c, tick) -> { if (!Clock.replaying()) SpeedFx.render(c, tick); });
        ClientTickEvents.END_CLIENT_TICK.register(SpeedFx::tick);
        ClientTickEvents.END_CLIENT_TICK.register(Steps::tick);
        ClientTickEvents.END_CLIENT_TICK.register(Swing::tick);
        ClientTickEvents.END_CLIENT_TICK.register(Span::tick);
        net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking.registerGlobalReceiver(net.pglol.kata.KataNet.SwingOf.ID, (payload, ctx) -> Swing.heard(payload));
        ClientTickEvents.END_CLIENT_TICK.register(Corpses::tick);
        ClientTickEvents.END_CLIENT_TICK.register(DummyAnim::tick);
        ClientTickEvents.END_CLIENT_TICK.register(Dissolve::tick);
        ClientTickEvents.END_CLIENT_TICK.register(LastStand::tick);
        HudRenderCallback.EVENT.register((c, tick) -> { if (!Clock.replaying() && net.pglol.kata.api.client.KataClientApi.mayHud("bars")) LastStand.hud(c); });
        ClientTickEvents.END_CLIENT_TICK.register(FlightFx::tick);
        HudRenderCallback.EVENT.register((c, tick) -> { if (!Clock.replaying() && net.pglol.kata.api.client.KataClientApi.mayHud("kit")) SkillsClient.hud(c, tick.getTickDelta(false)); });
        SkillsClient.register();
        // The striking limb's glow, on every player.
        net.fabricmc.fabric.api.client.rendering.v1.LivingEntityFeatureRendererRegistrationCallback.EVENT.register((type, renderer, helper, ctx) -> {
            if (renderer instanceof net.minecraft.client.render.entity.PlayerEntityRenderer pr) {
                helper.register(new Dressed<>(pr));
                helper.register(new StrikeGlow<>(pr));
                helper.register(new Worn<>(pr));
            }
        });
        HudRenderCallback.EVENT.register((c, tick) -> { if (!Clock.replaying() && net.pglol.kata.api.client.KataClientApi.mayHud("marks")) AwarenessFx.hud(c); });
        HudRenderCallback.EVENT.register((c, tick) -> { if (!Clock.replaying() && net.pglol.kata.api.client.KataClientApi.mayHud("kit")) KitClient.hud(c); });
        HudRenderCallback.EVENT.register((c, tick) -> { if (!Clock.replaying() && net.pglol.kata.api.client.KataClientApi.mayHud("kit")) Wheel.hud(c); });
        HudRenderCallback.EVENT.register((c, tick) -> { if (!Clock.replaying() && net.pglol.kata.api.client.KataClientApi.mayHud("hold")) Duels.hud(c); });
        // (the loose halves of things on chains: models of their own, no item's)
        net.fabricmc.fabric.api.client.model.loading.v1.ModelLoadingPlugin.register(c -> c.addModels(net.pglol.kata.api.Arms.tails()));
        Pilot.init();
        KitClient.init();
        Grip.init();
        Bow.init();
        Focus.init();
        net.fabricmc.fabric.api.client.rendering.v1.WorldRenderEvents.LAST.register(ctx -> { if (Clock.replaying()) Replays.frame(MinecraftClient.getInstance()); });
        net.fabricmc.fabric.api.client.rendering.v1.WorldRenderEvents.LAST.register(ctx -> Focus.depth(ctx.positionMatrix(), ctx.projectionMatrix()));
        HudRenderCallback.EVENT.register((c, tick) -> { if (!Clock.replaying() && net.pglol.kata.api.client.KataClientApi.mayHud("marks")) Focus.hud(c); });
        net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking.registerGlobalReceiver(net.pglol.kata.KataNet.Sensed.ID, (p, ctx) -> Focus.sensed(p.marks()));
        Frames.init();
        HudRenderCallback.EVENT.register((c, tick) -> { if (!Clock.replaying() && net.pglol.kata.api.client.KataClientApi.mayHud("hold")) Grip.hud(c); });
        HudRenderCallback.EVENT.register((c, tick) -> { if (!Clock.replaying() && net.pglol.kata.api.client.KataClientApi.mayHud("kit")) Bow.hud(c); });
        net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking.registerGlobalReceiver(net.pglol.kata.KataNet.PummelOf.ID, (payload, ctx) -> Pummels.heard(payload));
        net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking.registerGlobalReceiver(net.pglol.kata.KataNet.DuelOf.ID, (payload, ctx) -> Duels.heard(payload));
        net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking.registerGlobalReceiver(net.pglol.kata.KataNet.FinishOf.ID, (payload, ctx) -> Finish.heard(payload));
        net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking.registerGlobalReceiver(net.pglol.kata.KataNet.Shatter.ID, (g, ctx) -> Shards.heard(g));
        net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking.registerGlobalReceiver(net.pglol.kata.KataNet.Dent.ID,
            (d, ctx) -> Dents.add(d.x(), d.y(), d.z(), d.face(), d.size(), d.seed(), d.hole()));
        ClientTickEvents.END_CLIENT_TICK.register(SlamCam::tick);
        HudRenderCallback.EVENT.register((c, tick) -> { if (!Clock.replaying() && net.pglol.kata.api.client.KataClientApi.mayHud("marks")) Sense.hud(c); });
        net.fabricmc.fabric.api.client.networking.v1.ClientPlayConnectionEvents.JOIN.register((h, s, mc) -> mc.execute(() -> {
            Deck.sendStyle();
            ArmsForm.check();
            Look.send();
        }));
        net.fabricmc.fabric.api.client.rendering.v1.WorldRenderEvents.AFTER_ENTITIES.register(ctx -> {
            if (ctx.consumers() != null) {
                Frames.eye(ctx.positionMatrix(), ctx.projectionMatrix());
                Dents.render(ctx.matrixStack(), ctx.consumers(), ctx.camera().getPos());
                Shards.render(ctx.matrixStack(), ctx.consumers(), ctx.camera().getPos());
                Afterimages.render(ctx.matrixStack(), ctx.consumers(), ctx.camera().getPos());
                Spirit.it.render(ctx.matrixStack(), ctx.consumers(), ctx.camera().getPos(), ctx.tickCounter().getTickDelta(false));
                Trails.render(ctx.matrixStack(), ctx.consumers(), ctx.camera().getPos());
                Swing.render(ctx.matrixStack(), ctx.consumers(), ctx.camera().getPos(), ctx.tickCounter().getTickDelta(false));
                Span.render(ctx.matrixStack(), ctx.consumers(), ctx.camera().getPos(), ctx.tickCounter().getTickDelta(false));
                Bow.render(ctx.matrixStack(), ctx.consumers(), ctx.camera().getPos(), ctx.tickCounter().getTickDelta(false));
                Wind.render(ctx.matrixStack(), ctx.consumers(), ctx.camera().getPos(), ctx.tickCounter().getTickDelta(true));
                Fx.render(ctx.matrixStack(), ctx.consumers(), ctx.camera().getPos());
                HitFx.render(ctx.matrixStack(), ctx.consumers(), ctx.camera().getPos());
                Dissolve.render(ctx.matrixStack(), ctx.consumers(), ctx.camera().getPos());
                HitDebug.render(ctx.matrixStack(), ctx.consumers(), ctx.camera().getPos(), ctx.tickCounter().getTickDelta(false));
                Nametags.render(ctx.matrixStack(), ctx.consumers(), ctx.camera());
                AwarenessFx.render(ctx.matrixStack(), ctx.consumers(), ctx.camera());
            }
        });
    }

    public static void frames() {
        Frames.render(MinecraftClient.getInstance());
    }

    private static int pick(net.fabricmc.fabric.api.client.command.v2.FabricClientCommandSource s, String what, String[] of, String name, java.util.function.IntConsumer set) {
        for (int i = 0; i < of.length; i++) if (of[i].equals(name)) {
            set.accept(i);
            s.sendFeedback(net.minecraft.text.Text.literal(what + ": " + name));
            return 1;
        }
        s.sendError(net.minecraft.text.Text.literal("One of: " + String.join(", ", of)));
        return 0;
    }

    /** The number keys don't pick hotbar slots any more (no hotbar; they're for moves later). */
    private static void early(MinecraftClient mc) {
        Clock.frame();
        if (Clock.replaying()) return; // (nobody here to do anything)
        Charge.tick(mc);
        if (mc.player == null) return;
        if (net.pglol.kata.api.client.KataClientApi.numbers != null && mc.currentScreen == null)
            for (int i = 0; i < 9; i++) while (mc.options.hotbarKeys[i].wasPressed()) if (net.pglol.kata.api.client.KataClientApi.numbers != null) net.pglol.kata.api.client.KataClientApi.numbers.accept(i + 1);
        if (!KitClient.early(mc) && mc.player.isCreative()) return; // creative builds with Minecraft's own hotbar
        for (KeyBinding k : mc.options.hotbarKeys) while (k.wasPressed()) { }
    }

    /** What somebody else did. */
    private static void heard(net.minecraft.network.packet.CustomPayload of) {
        switch (of) {
            case net.pglol.kata.KataNet.FightOf f -> Fight.remote(f.entity(), f.kind(), f.a());
            case net.pglol.kata.KataNet.ActOf a -> {
                if (a.mode() == net.pglol.kata.KataNet.COIL || a.mode() == net.pglol.kata.KataNet.SPRING) Charge.remote(a.entity(), a.mode(), a.side());
                else Parkour.remote(a.entity(), a.mode(), a.side());
            }
            case net.pglol.kata.KataNet.RagOf r -> Ragdoll.heard(r.entity(), r.points());
            case net.pglol.kata.KataNet.SwingOf w -> Swing.heard(w);
            case net.pglol.kata.KataNet.Corpse c -> {
                if (c.points().length > Ragdoll.N * 3 + 1) DummyAnim.told(c);
                else Corpses.heard(c.dead(), new net.minecraft.util.math.Vec3d(c.ax(), c.ay(), c.az()), c.points());
            }
            default -> { }
        }
    }

    private static void tick(MinecraftClient mc) {
        KataBrand.icon(mc);
        KataBrand.icon(mc);
        Move.tick(mc);
        Parkour.tick(mc);
        Fight.tick(mc);
        KitClient.tick(mc);
        Grip.tick(mc);
        Finish.tick(mc);
        Pummels.tick(mc);
        Duels.tick(mc);
        Bow.tick(mc);
        Spirit.it.tick(mc);
        Focus.tick(mc);
        Meditate.tick(mc);
        SkillsClient.tick(mc);
        KataCam.tick(mc);
        if (mc.player != null) Ragdoll.syncOut(mc.player);
        // Kata is played in third person, always (the body is the point). Spectating there's no body, only a head in the middle of the view: first.
        if (mc.player != null && !Clock.replaying()) {
            Perspective view = mc.player.isSpectator() ? Perspective.FIRST_PERSON : Perspective.THIRD_PERSON_BACK;
            if (mc.options.getPerspective() != view) mc.options.setPerspective(view);
        }
        while (editorKey.wasPressed()) if (mc.currentScreen == null) openEditor = true;
        while (deckKey.wasPressed()) if (mc.currentScreen == null && mc.player != null) mc.setScreen(new MeditationScreen(MeditationScreen.DECK)); // the deck lives in the menu (one place for it)
        if (openEditor && mc.player != null) {
            openEditor = false;
            mc.setScreen(new PoseEditorScreen());
        }
    }
}
