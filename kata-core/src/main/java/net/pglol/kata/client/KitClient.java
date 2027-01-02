package net.pglol.kata.client;

import net.fabricmc.fabric.api.client.keybinding.v1.KeyBindingHelper;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.minecraft.block.*;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.network.ClientPlayerEntity;
import net.minecraft.client.option.KeyBinding;
import net.minecraft.client.util.InputUtil;
import net.minecraft.entity.Entity;
import net.minecraft.entity.ItemEntity;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.mob.HostileEntity;
import net.minecraft.entity.passive.MerchantEntity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.ItemStack;
import net.minecraft.state.property.Properties;
import net.minecraft.util.Hand;
import net.minecraft.util.hit.BlockHitResult;
import net.minecraft.util.hit.EntityHitResult;
import net.minecraft.util.hit.HitResult;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.Vec3d;
import net.pglol.kata.Kit;
import net.pglol.kata.KataNet;
import net.pglol.kata.rig.Bone;
import net.pglol.kata.rig.Pose;
import org.lwjgl.glfw.GLFW;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * The fighter's kit on this side (survival and adventure; creative keeps Minecraft's own controls):
 *  - F does every world action: open a door or chest, use a lever, read a sign, rest in a bed, talk to
 *    someone, and pick up an item you're looking at (nothing is vacuumed up by walking over it). A
 *    single prompt by the crosshair says what F will do.
 *  - E opens the meditation menu, not the inventory.
 *  - The hands stay empty (slot 8) till one of the four things carried is got out (see Wheel, Worn): X brings out the one chosen, and
 *    puts away whatever's in them; X held brings out what heals, and left click held uses it.
 */
public final class KitClient {
    private KitClient() {}

    public static KeyBinding interactKey, drawKey, workKey, wheelKey;
    /** At work (mining), as the server has it; and whether mining is allowed for us here at all. */
    static boolean working, miningOn = true;
    private static int toolWait;

    /** At work: left click breaks blocks (the right tool coming out for each), not a punch. */
    public static boolean working() {
        var p = MinecraftClient.getInstance().player;
        return working && kata(p);
    }
    /** Kata's own gear slots (shoulder, elbow, gloves, belt, then the four carried), as the server last said. */
    static List<ItemStack> gear = new ArrayList<>();
    /** The pack (storage past the inventory) and how many slots of it they have. */
    static List<ItemStack> pack = new ArrayList<>();
    static int packSize = Kit.PACK_START;
    /** The crafting grid and what it makes, whether crafting is on here, and whether the server has us building. */
    static List<ItemStack> grid = new ArrayList<>();
    static ItemStack result = ItemStack.EMPTY;
    static boolean craftingOn = true;

    /** Creative: build with Minecraft's own controls (hotbar, its inventory) instead of the kit. Kept between games. */
    static boolean builder = loadBuilder();
    private static boolean prefSent;

    private static java.nio.file.Path prefFile() {
        return net.fabricmc.loader.api.FabricLoader.getInstance().getConfigDir().resolve("kata_core_kit.properties");
    }

    private static boolean loadBuilder() {
        try {
            var f = prefFile();
            if (!java.nio.file.Files.exists(f)) return false;
            var props = new java.util.Properties();
            try (var in = java.nio.file.Files.newInputStream(f)) {
                props.load(in);
            }
            return Boolean.parseBoolean(props.getProperty("creativeBuilder", "false"));
        } catch (Exception e) {
            return false;
        }
    }

    /** Switch creative between the kit and building with Minecraft's own controls. */
    static void setBuilder(boolean on) {
        builder = on;
        try {
            var props = new java.util.Properties();
            props.setProperty("creativeBuilder", String.valueOf(on));
            try (var out = java.nio.file.Files.newOutputStream(prefFile())) {
                props.store(out, "Kata Core: the kit");
            }
        } catch (Exception ignored) { }
        send(Kit.PREF, on ? 1 : 0, 0);
    }

    static void init() {
        interactKey = KeyBindingHelper.registerKeyBinding(new KeyBinding("key.kata_core.interact", InputUtil.Type.KEYSYM, GLFW.GLFW_KEY_F, "category.kata_core"));
        drawKey = KeyBindingHelper.registerKeyBinding(new KeyBinding("key.kata_core.draw", InputUtil.Type.KEYSYM, GLFW.GLFW_KEY_X, "category.kata_core"));
        workKey = KeyBindingHelper.registerKeyBinding(new KeyBinding("key.kata_core.work", InputUtil.Type.KEYSYM, GLFW.GLFW_KEY_J, "category.kata_core"));
        wheelKey = KeyBindingHelper.registerKeyBinding(new KeyBinding("key.kata_core.wheel", InputUtil.Type.KEYSYM, GLFW.GLFW_KEY_TAB, "category.kata_core"));
        ClientPlayNetworking.registerGlobalReceiver(KataNet.ArmsOf.ID, (payload, ctx) -> Worn.heard(payload));
        ClientPlayNetworking.registerGlobalReceiver(KataNet.GearOf.ID, (payload, ctx) -> {
            gear = new ArrayList<>(payload.items());
            pack = new ArrayList<>(payload.pack());
            packSize = payload.packSize();
            grid = new ArrayList<>(payload.grid());
            result = payload.result();
            craftingOn = (payload.flags() & 1) != 0;
            working = (payload.flags() & 4) != 0;
            miningOn = (payload.flags() & 8) != 0;
        });
    }

    public static boolean kata(PlayerEntity p) {
        return p != null && !p.isSpectator() && (!p.isCreative() || !builder);
    }

    static ItemStack doll(PlayerEntity p, int d) {
        return switch (d) {
            case Kit.MASK -> p.getEquippedStack(net.minecraft.entity.EquipmentSlot.HEAD);
            case Kit.CHEST -> p.getEquippedStack(net.minecraft.entity.EquipmentSlot.CHEST);
            case Kit.TROUSERS -> p.getEquippedStack(net.minecraft.entity.EquipmentSlot.LEGS);
            case Kit.SHOES -> p.getEquippedStack(net.minecraft.entity.EquipmentSlot.FEET);
            default -> {
                Worn.Has h = Worn.of(p.getId());
                if (h != null && h.out >= 0 && Kit.CARRY[h.out] == d) yield p.getInventory().getStack(Kit.HAND); // (out: it's in the hand)
                int i = switch (d) { case Kit.SHOULDER -> 0; case Kit.ELBOW -> 1; case Kit.GLOVES -> 2; case Kit.BELT -> 3; case Kit.WEAPON -> 4; case Kit.HEAL -> 5; case Kit.TOOL_SLOT -> 6; default -> 7; };
                yield i < gear.size() ? gear.get(i) : ItemStack.EMPTY;
            }
        };
    }

    /** A slot in the kit's numbering (0-35 the inventory, 100+ the pack), as this side knows it. */
    static ItemStack get(PlayerEntity p, int slot) {
        if (slot >= Kit.DOLL_BASE && slot < Kit.DOLL_BASE + Kit.DOLL) return doll(p, slot - Kit.DOLL_BASE);
        if (slot >= Kit.BOX_BASE && slot < Kit.BOX_BASE + 200) {
            var b = box(p);
            int i = slot - Kit.BOX_BASE;
            return i < b.size() ? b.get(i).getStack() : ItemStack.EMPTY;
        }
        if (slot >= Kit.CRAFT_BASE && slot < Kit.CRAFT_BASE + 9) {
            int i = slot - Kit.CRAFT_BASE;
            return i < grid.size() ? grid.get(i) : ItemStack.EMPTY;
        }
        if (slot == Kit.RESULT) return result;
        if (slot >= 0 && slot < 36) return p.getInventory().getStack(slot);
        int i = slot - Kit.PACK_BASE;
        return i >= 0 && i < pack.size() ? pack.get(i) : ItemStack.EMPTY;
    }

    /** The open container's own slots (as the server numbers them: Kit.BOX_BASE + i). */
    static List<net.minecraft.screen.slot.Slot> box(PlayerEntity p) {
        List<net.minecraft.screen.slot.Slot> l = new ArrayList<>();
        var h = p.currentScreenHandler;
        if (h == null || h == p.playerScreenHandler) return l;
        for (var s : h.slots) if (!(s.inventory instanceof net.minecraft.entity.player.PlayerInventory)) l.add(s);
        return l;
    }

    static void send(int op, int arg, int slot) {
        Fight.send(KataNet.KIT, op | arg << 8, slot);
    }

    // ---- start of tick: keys Minecraft would otherwise act on ----

    /** Before Minecraft reads its keys: E, F (swap hands) and the number keys are Kata's. Returns true if it took them. */
    static boolean early(MinecraftClient mc) {
        ClientPlayerEntity p = mc.player;
        if (!kata(p)) return false;
        while (mc.options.inventoryKey.wasPressed()) if (mc.currentScreen == null) mc.setScreen(new MeditationScreen());
        // Q (Minecraft's drop: nothing's dropped from empty hands): against the wall, or off it.
        while (mc.options.dropKey.wasPressed()) if (mc.currentScreen == null) Cover.toggle(p);
        // F is Minecraft's swap-hands key too, and a key only reaches one binding: if they share it, the
        // swap's presses are F's.
        boolean shared = mc.options.swapHandsKey.getBoundKeyTranslationKey().equals(interactKey.getBoundKeyTranslationKey());
        while (mc.options.swapHandsKey.wasPressed()) if (shared) fPresses++;
        Wheel.tick(mc);
        return true;
    }

    // ---- the four carried ----

    private static int drawHeld;
    private static boolean healed, using, spent, asked;
    private static long askedAt;
    private static int again;
    /** Pressed: it goes on by itself till it's done (put away, knocked about or swum off with, it stops). */
    private static boolean through;
    private static int shaken;

    /** Get one of the four out (Kit.CARRY), or put it back if it's the one that's out. */
    static void draw(int i) {
        var p = MinecraftClient.getInstance().player;
        if (p == null || Parkour.view(p).mode() == Parkour.Mode.RAGDOLL || net.pglol.kata.api.Seated.on(p) || !Worn.handsFree(p) || Duels.on(p.getId())) return;
        Worn.Has h = Worn.of(p.getId());
        if ((h == null || h.out != i) && doll(p, Kit.CARRY[i]).isEmpty()) {
            Hud.pop(new String[] {"NOTHING TO HEAL WITH", "NO WEAPON", "NOTHING EXTRA", "NO TOOL"}[i], 0xFFA79F8E);
            return;
        }
        boolean away = h != null && h.out == i;
        send(Kit.DRAW, i, away ? 2 : 1);
        Worn.guess(p.getId(), away ? -1 : i); // (starts at once: the server's word only confirms it)
    }

    /** What's in this one's hands is one of the four, or was a moment ago: it's Worn that shows it. */
    public static boolean drawsHands(PlayerEntity p) {
        return Worn.draws(p.getId());
    }

    /** Something to use up is in the hand: either button held is that, not a punch or a guard. */
    public static boolean seeing() {
        var p = MinecraftClient.getInstance().player;
        if (p == null || !kata(p)) return false;
        Worn.Has h = Worn.of(p.getId());
        return h != null && h.out >= 0 && Kit.useKind(p.getInventory().getStack(Kit.HAND)) >= 0;
    }

    /** What'll be seen to first (Injuries.FIRST), of what's hurt; -1 nothing. */
    private static int worst(int hurt) {
        for (int i : net.pglol.kata.Injuries.FIRST) if ((hurt >> i & 1) != 0) return i;
        return -1;
    }

    /** The wheel's up: the mouse is its. */
    public static boolean wheel(double dx, double dy) {
        if (!Wheel.open()) return Wheel.early(dx, dy);
        Wheel.steer(dx, dy);
        return true;
    }

    public static void scroll(double by) {
        Wheel.scroll(by);
    }

    /** How many answers are still to come about ones let go of already (the server answers every begin and every stop, once). */
    private static int old;
    private static long oldAt;

    /** An answer about one that's over: nothing to do with what's going on now. */
    static boolean late(int how) {
        if (old > 0 && Clock.since(oldAt) > 4) old = 0;
        if (old == 0 || how == 2) return false;
        old--;
        return true;
    }

    /** The server's word on it: 0 let go, 1 started, 2 done. */
    static void wrapped(int how) {
        if (how == 2 || how == 0 && (using || asked)) spent = true; // (one at a time: let go before the next)
        using = how == 1;
        if (how != 1) through = false;
        asked = false;
        again = 4;
    }

    /** The draw key's gone down. */
    private static void draws(MinecraftClient mc, ClientPlayerEntity p, Worn.Has h) {
        if (Duels.on(p.getId())) { } // (locked together: what's out stays out)
        else if (Grip.holding()) send(Kit.WRENCH, 0, 0); // got hold of somebody: at what's in their hand
        else if (h != null && h.out >= 0) draw(h.out); // put it away
        else if (!p.getInventory().getStack(Kit.HAND).isEmpty()) send(Kit.STOW, 0, 0);
        else draw(!doll(p, Kit.CARRY[Wheel.chosen]).isEmpty() || doll(p, Kit.WEAPON).isEmpty() ? Wheel.chosen : 1); // (nothing there: the weapon)
    }

    private static void carried(MinecraftClient mc, ClientPlayerEntity p) {
        if (p.getInventory().selectedSlot != Kit.HAND) p.getInventory().selectedSlot = Kit.HAND;
        Worn.Has h = Worn.of(p.getId());
        boolean tapped = false;
        while (drawKey.wasPressed()) tapped = true;
        boolean down = drawKey.isPressed() && mc.currentScreen == null;
        if (down) {
            if (drawHeld++ == 0) draws(mc, p, h); // (the moment it's pressed, not once it's let go of)
            if (drawHeld == 9 && !healed) { // held: what heals
                healed = true;
                h = Worn.of(p.getId());
                if (h == null || h.out != 0) draw(0);
            }
        } else {
            if (drawHeld == 0 && tapped && mc.currentScreen == null) draws(mc, p, h); // (down and up again between two ticks)
            drawHeld = 0;
            healed = false;
        }
        if (again > 0) again--;
        boolean held = mc.options.attackKey.isPressed() || mc.options.useKey.isPressed();
        if (!held) spent = false;
        boolean free = seeing() && Worn.handsFree(p);
        if (held && !spent && free && mc.currentScreen == null && !Wheel.open()) through = true;
        shaken = free ? 0 : shaken + 1;
        if (spent || !seeing() || shaken > 4) through = false; // (a stumble on the way isn't the end of it)
        boolean want = through;
        if (want && !using && again == 0 && !asked) {
            send(Kit.WRAP, 1, 0);
            asked = true;
            askedAt = Clock.now();
            int kind = Kit.useKind(p.getInventory().getStack(Kit.HAND));
            Worn.wrapGuess(p.getId(), kind, kind == 0 ? worst(Fight.injuries(p.getId())) : -1); // (seen at once: the server only says what of, and when it's done)
        } else if (!want && (using || asked)) {
            send(Kit.WRAP, 0, 0);
            Worn.wrapOff(p.getId());
            old += asked ? 2 : 1;
            oldAt = Clock.now();
            using = asked = false;
            again = 2;
        } else if (asked && Clock.since(askedAt) > 4) { // (it never heard, or it wouldn't)
            Worn.wrapOff(p.getId());
            asked = false;
            spent = true;
        }
    }

    // ---- end of tick ----

    private static Target target;
    private static boolean rightWas;
    private static int fPresses;

    record Target(String label, Entity entity, BlockHitResult block) { }

    static void tick(MinecraftClient mc) {
        ClientPlayerEntity p = mc.player;
        if (p == null) {
            prefSent = false;
            Worn.forget();
            using = asked = through = false;
            old = 0;
            return;
        }
        // Joined: tell the server how creative should play for us.
        if (!prefSent && ClientPlayNetworking.canSend(KataNet.Fight.ID)) {
            prefSent = true;
            send(Kit.PREF, builder ? 1 : 0, 0);
        }
        if (!kata(p)) {
            target = null;
            while (interactKey.wasPressed()) { }
            return;
        }
        carried(mc, p);
        work(mc, p);
        target = mc.currentScreen == null ? find(mc, p) : null;
        while (interactKey.wasPressed()) fPresses++;
        // A right click on somebody there's talking to be done with says hello as well (the guard's for a fight).
        boolean right = mc.options.useKey.isPressed();
        if (right && !rightWas && !Fight.locked() && target != null && target.entity instanceof net.pglol.kata.Dummy) fPresses++;
        rightWas = right;
        for (; fPresses > 0; fPresses--) {
            if (mc.currentScreen != null || target == null) continue;
            act(mc, p, target);
        }
    }

    /**
     * Work (mining): J in and out of it. At work, left click on a block breaks it, and the best tool in
     * storage for that block comes into the hands as you start (bare hands if there's none); a punch at
     * someone, locking on or being hit ends it (you're fighting again).
     */
    private static void work(MinecraftClient mc, ClientPlayerEntity p) {
        while (workKey.wasPressed()) {
            if (mc.currentScreen != null) continue;
            if (!working && !miningOn) {
                Hud.pop("MINING IS OFF HERE", 0xFFA79F8E);
                continue;
            }
            send(Kit.WORK, working ? 0 : 1, 0);
            working = !working; // (shown at once; the server's word follows)
            Hud.pop(working ? "AT WORK" : "BACK TO THE STANCE", 0xFFE0A64A);
        }
        if (!working) return;
        if (Fight.locked() || p.hurtTime == p.maxHurtTime - 1 && p.getRecentDamageSource() != null && p.getRecentDamageSource().getAttacker() != null) {
            send(Kit.WORK, 0, 0);
            working = false;
            return;
        }
        if (toolWait > 0) toolWait--;
        if (toolWait > 0 || !mc.options.attackKey.isPressed() || !(mc.crosshairTarget instanceof BlockHitResult bh) || bh.getType() != HitResult.Type.BLOCK) return;
        BlockState st = mc.world.getBlockState(bh.getBlockPos());
        float have = p.getInventory().getStack(Kit.HAND).getMiningSpeedMultiplier(st);
        int best = -1;
        float bestSpeed = Math.max(1, have);
        List<Integer> all = new ArrayList<>();
        for (int i = 0; i < 36; i++) if (i != Kit.HAND) all.add(i);
        for (int i = 0; i < packSize; i++) all.add(Kit.PACK_BASE + i);
        for (int a : all) {
            ItemStack s = get(p, a);
            if (s.isEmpty()) continue;
            float sp = s.getMiningSpeedMultiplier(st);
            if (sp > bestSpeed + 0.01f) {
                bestSpeed = sp;
                best = a;
            }
        }
        if (best >= 0) {
            send(Kit.TOOL, 0, best);
            toolWait = 6;
        }
    }

    private static void act(MinecraftClient mc, ClientPlayerEntity p, Target t) {
        if (t.entity instanceof ItemEntity it) {
            Fight.send(KataNet.PICKUP, it.getId(), 0);
            grabbed(p.getId(), it.getPos().add(0, 0.12, 0));
        } else if (t.entity != null) {
            mc.interactionManager.interactEntity(p, t.entity, Hand.MAIN_HAND);
        } else if (t.block != null) {
            mc.interactionManager.interactBlock(p, Hand.MAIN_HAND, t.block);
            grabbed(p.getId(), t.block.getPos());
        }
    }

    /** What F would do now: an item close in front, else whatever's under the crosshair, if it does anything. */
    private static Target find(MinecraftClient mc, ClientPlayerEntity p) {
        Vec3d eye = p.getCameraPosVec(1), look = p.getRotationVec(1);
        ItemEntity bestItem = null;
        double best = 1e9;
        for (ItemEntity e : p.getWorld().getEntitiesByClass(ItemEntity.class, p.getBoundingBox().expand(5), e -> e.isAlive())) {
            Vec3d to = e.getPos().add(0, 0.2, 0).subtract(eye);
            double d = to.length();
            if (d > 4.5 || d < 1e-3) continue;
            double cos = to.dotProduct(look) / d;
            if (cos < 0.93) continue;
            // (Not through a wall: what's on the far side of one isn't there to be had.)
            var hit = p.getWorld().raycast(new net.minecraft.world.RaycastContext(eye, e.getPos().add(0, 0.25, 0), net.minecraft.world.RaycastContext.ShapeType.COLLIDER, net.minecraft.world.RaycastContext.FluidHandling.NONE, p));
            if (hit.getType() != HitResult.Type.MISS && hit.getPos().squaredDistanceTo(e.getPos().add(0, 0.25, 0)) > 0.3) continue;
            double score = (1 - cos) * 12 + d * 0.15;
            if (score < best) {
                best = score;
                bestItem = e;
            }
        }
        if (bestItem != null) {
            ItemStack s = bestItem.getStack();
            return new Target("Pick up " + s.getName().getString() + (s.getCount() > 1 ? " x" + s.getCount() : ""), bestItem, null);
        }
        HitResult h = mc.crosshairTarget;
        if (h instanceof EntityHitResult eh) {
            Entity e = eh.getEntity();
            if (e instanceof net.pglol.kata.Dummy d && d.talks() && !d.inFight() && d.down() <= 0 && net.pglol.kata.api.client.KataClientApi.talks.getAsBoolean()) return new Target("Talk to " + d.getName().getString(), e, null);
            if (e instanceof MerchantEntity || (e instanceof LivingEntity && !(e instanceof PlayerEntity) && !(e instanceof HostileEntity)
                && !(e instanceof net.pglol.kata.Dummy) && e.hasCustomName())) return new Target("Talk", e, null);
            if (!(e instanceof net.pglol.kata.Dummy)) return null;
        }
        if (h instanceof BlockHitResult bh && h.getType() == HitResult.Type.BLOCK) {
            String l = label(mc, bh);
            if (l != null) return new Target(l, null, bh);
        }
        // Someone you're near and roughly facing: no need to be dead on them to say hello.
        if (!net.pglol.kata.api.client.KataClientApi.talks.getAsBoolean()) return null;
        Entity near = null;
        double bestTalk = 1e9;
        for (Entity e : mc.world.getOtherEntities(mc.player, mc.player.getBoundingBox().expand(3))) {
            if (!(e instanceof net.pglol.kata.Dummy d) || !d.talks() || d.inFight() || d.down() > 0) continue;
            var to = e.getPos().subtract(mc.player.getPos()).multiply(1, 0, 1);
            double far = to.length(), dot = far < 1e-3 ? 1 : to.dotProduct(net.minecraft.util.math.Vec3d.fromPolar(0, mc.player.getYaw())) / far;
            if (far > 3 || dot < 0.75 || far * (2 - dot) > bestTalk || !mc.player.canSee(e)) continue;
            bestTalk = far * (2 - dot);
            near = e;
        }
        return near == null ? null : new Target("Talk to " + near.getName().getString(), near, null);
    }

    private static String label(MinecraftClient mc, BlockHitResult bh) {
        BlockState st = mc.world.getBlockState(bh.getBlockPos());
        Block b = st.getBlock();
        String theirs = net.pglol.kata.api.KataApi.usable(st, mc.world, bh.getBlockPos(), mc.player);
        if (theirs != null) return theirs;
        String name = b.getName().getString();
        // Iron doors and trapdoors only open with redstone: nothing to offer.
        if (b == Blocks.IRON_DOOR || b == Blocks.IRON_TRAPDOOR) return null;
        if (b instanceof DoorBlock || b instanceof TrapdoorBlock || b instanceof FenceGateBlock)
            return st.contains(Properties.OPEN) && st.get(Properties.OPEN) ? "Close" : "Open";
        if (b instanceof ButtonBlock || b instanceof LeverBlock) return "Use";
        if (b instanceof AbstractSignBlock) return "Edit sign";
        if (b instanceof BedBlock) return "Rest";
        if (b instanceof CraftingTableBlock || b instanceof AnvilBlock || b instanceof GrindstoneBlock || b instanceof StonecutterBlock
            || b instanceof LoomBlock || b instanceof CartographyTableBlock || b instanceof SmithingTableBlock || b instanceof EnchantingTableBlock) return "Use " + name;
        if (st.createScreenHandlerFactory(mc.world, bh.getBlockPos()) != null) return "Open " + name;
        if (b instanceof BellBlock || b instanceof NoteBlock || b instanceof RepeaterBlock || b instanceof ComparatorBlock || b instanceof JukeboxBlock
            || b instanceof LecternBlock || b instanceof CakeBlock || b instanceof DaylightDetectorBlock) return "Use";
        return null;
    }

    /** The prompt by the crosshair: [F] and what it does; under it, using something that takes time (a bandage), how far along. */
    static void hud(DrawContext c) {
        MinecraftClient mc = MinecraftClient.getInstance();
        if (mc.player != null && !mc.options.hudHidden && mc.currentScreen == null) {
            ItemStack s = mc.player.getInventory().getStack(Kit.HAND);
            float k = Worn.wrapping(mc.player.getId());
            if (k >= 0 && !s.isEmpty()) {
                int w = c.getScaledWindowWidth(), h = c.getScaledWindowHeight(), bw = 44, x = w / 2 - bw / 2, y = h / 2 + 34;
                c.fill(x - 1, y - 1, x + bw + 1, y + 4, 0x9A0E0F11);
                c.fill(x, y, x + (int) (bw * k), y + 3, 0xFFE0A64A);
                String n = s.getName().getString();
                Ui.text(c, mc.textRenderer, n, w / 2f - Ui.width(mc.textRenderer, n, 0.6f) / 2, y + 6, 0.6f, 0xFFE8E2D6);
            }
        }
        // At work: a small mark at the top, and how to stop.
        if (working() && !mc.options.hudHidden && mc.currentScreen == null) {
            var tr1 = mc.textRenderer;
            String k = workKey.getBoundKeyLocalizedText().getString().toUpperCase(java.util.Locale.ROOT);
            String l = "AT WORK";
            int w = c.getScaledWindowWidth(), kw = tr1.getWidth(k) + 8, lw = tr1.getWidth(l), total = kw + 6 + lw, x = w / 2 - total / 2, y = 10;
            c.fill(x - 4, y - 3, x + total + 4, y + 12, 0x9A0E0F11);
            c.fill(x, y - 1, x + kw, y + 10, 0xFFE0A64A);
            c.drawText(tr1, k, x + 4, y + 1, 0xFF111111, false);
            c.drawText(tr1, l, x + kw + 6, y + 1, 0xFFE8E2D6, false);
        }
        // Against a wall in cover: how to leave it (small, at the bottom, like the others).
        if (Cover.active() && !mc.options.hudHidden && mc.currentScreen == null) {
            var tr2 = mc.textRenderer;
            String k = mc.options.dropKey.getBoundKeyLocalizedText().getString().toUpperCase(java.util.Locale.ROOT);
            String l = "Leave the wall";
            int w = c.getScaledWindowWidth(), hh = c.getScaledWindowHeight();
            int kw = tr2.getWidth(k) + 8, lw = tr2.getWidth(l), total = kw + 6 + lw, x = w / 2 - total / 2, y = hh - 74;
            c.fill(x - 4, y - 3, x + total + 4, y + 12, 0x9A0E0F11);
            c.fill(x, y - 1, x + kw, y + 10, 0xFFE0A64A);
            c.drawText(tr2, k, x + 4, y + 1, 0xFF111111, false);
            c.drawText(tr2, l, x + kw + 6, y + 1, 0xFFE8E2D6, false);
        }
        // A block readied to place: how to put it away. (Anything carried shows in the cross.)
        if (mc.player != null && kata(mc.player) && !drawsHands(mc.player) && !mc.options.hudHidden && mc.currentScreen == null && !mc.player.getInventory().getStack(Kit.HAND).isEmpty()) {
            var tr0 = mc.textRenderer;
            String k = drawKey.getBoundKeyLocalizedText().getString().toUpperCase(java.util.Locale.ROOT);
            ItemStack h = mc.player.getInventory().getStack(Kit.HAND);
            String l = "Put away " + h.getName().getString();
            int w = c.getScaledWindowWidth(), hh = c.getScaledWindowHeight();
            int kw = tr0.getWidth(k) + 8, lw = tr0.getWidth(l), total = kw + 6 + lw, x = w / 2 - total / 2, y = hh - 58;
            c.fill(x - 4, y - 3, x + total + 4, y + 12, 0x9A0E0F11);
            c.fill(x, y - 1, x + kw, y + 10, 0xFFE0A64A);
            c.drawText(tr0, k, x + 4, y + 1, 0xFF111111, false);
            c.drawText(tr0, l, x + kw + 6, y + 1, 0xFFE8E2D6, false);
        }
        if (target == null || mc.options.hudHidden || mc.currentScreen != null || Focus.deep()) return;
        var tr = mc.textRenderer;
        String key = interactKey.getBoundKeyLocalizedText().getString().toUpperCase(java.util.Locale.ROOT);
        String label = target.label;
        int w = c.getScaledWindowWidth(), h = c.getScaledWindowHeight();
        int kw = tr.getWidth(key) + 8, lw = tr.getWidth(label);
        // Off to the right of the crosshair, out of the way of what you're looking at.
        int total = kw + 6 + lw, x = w / 2 + 26, y = h / 2 + 8;
        c.fill(x - 4, y - 3, x + total + 4, y + 12, 0x9A0E0F11);
        c.fill(x, y - 1, x + kw, y + 10, 0xFFE0A64A);
        c.drawText(tr, key, x + 4, y + 1, 0xFF111111, false);
        c.drawText(tr, label, x + kw + 6, y + 1, 0xFFE8E2D6, false);
    }

    // ---- the grab: the right hand goes to the thing itself ----

    private static final Map<Integer, Long> GRABS = new HashMap<>();
    private static final Map<Integer, Vec3d> GRAB_AT = new HashMap<>();

    static void grabbed(int entity) {
        grabbed(entity, null);
    }

    static void grabbed(int entity, Vec3d at) {
        GRABS.put(entity, Clock.now());
        if (at != null) GRAB_AT.put(entity, at);
        else GRAB_AT.remove(entity);
        if (GRABS.size() > 128) {
            GRABS.clear();
            GRAB_AT.clear();
        }
    }

    /**
     * Reaching for what's picked up or used: the hand goes to where it really is, and the body goes
     * down to it as far as it needs to (a bend at the waist for a lever, down into the knees for
     * something on the ground), then back up.
     */
    static void grabPose(PlayerEntity p, Pose out) {
        Long at = GRABS.get(p.getId());
        if (at == null) return;
        float u = (Clock.now() - at) / 1e9f / 0.5f;
        if (u >= 1) {
            GRABS.remove(p.getId());
            GRAB_AT.remove(p.getId());
            return;
        }
        Vec3d pos = p.getPos();
        Vec3d to = GRAB_AT.get(p.getId());
        if (to == null) {
            // Someone else's (only that they grabbed is heard): the nearest thing on the ground before
            // them, or just out in front.
            double bd = 6.25;
            for (ItemEntity it : p.getWorld().getEntitiesByClass(ItemEntity.class, p.getBoundingBox().expand(2.5), e -> e.isAlive())) {
                double d = it.squaredDistanceTo(p);
                if (d < bd) {
                    bd = d;
                    to = it.getPos().add(0, 0.12, 0);
                }
            }
            if (to == null) to = pos.add(Vec3d.fromPolar(0, p.bodyYaw).multiply(0.6)).add(0, 1.0, 0);
            GRAB_AT.put(p.getId(), to);
        }
        // Quick out to it, a beat there, eased back.
        float k = u < 0.4f ? smooth(u / 0.4f) : u < 0.55f ? 1 : 1 - smooth((u - 0.55f) / 0.45f);
        float low = (float) MathHelper.clamp((pos.y + 0.9 - to.y) / 0.9, 0, 1); // 0 at the hips, 1 on the ground
        out.set(Bone.CHEST, Pose.PITCH, out.get(Bone.CHEST, Pose.PITCH) + (14 + 34 * low) * k);
        out.set(Bone.HEAD, Pose.PITCH, out.get(Bone.HEAD, Pose.PITCH) + (8 + 10 * low) * k);
        out.set(Bone.RIGHT_LEG, Pose.PITCH, out.get(Bone.RIGHT_LEG, Pose.PITCH) - 42 * low * k);
        out.set(Bone.LEFT_LEG, Pose.PITCH, out.get(Bone.LEFT_LEG, Pose.PITCH) - 22 * low * k);
        out.set(Bone.RIGHT_SHIN, Pose.PITCH, out.get(Bone.RIGHT_SHIN, Pose.PITCH) + 70 * low * k);
        out.set(Bone.LEFT_SHIN, Pose.PITCH, out.get(Bone.LEFT_SHIN, Pose.PITCH) + 52 * low * k);
        out.offset[1] += 4.2f * low * k;
        out.offset[2] += 1.2f * low * k; // the hips sit back as the chest goes down
        Animator.reach(out, Bone.RIGHT_ARM, Bone.RIGHT_FOREARM, new org.joml.Vector3f(-5, 2, 0),
            Animator.toModel(to, pos, p.bodyYaw), Animator.armFrame(out).invert(), k);
    }

    private static float smooth(float x) {
        x = MathHelper.clamp(x, 0, 1);
        return x * x * (3 - 2 * x);
    }
}
