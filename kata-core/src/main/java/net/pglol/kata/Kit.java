package net.pglol.kata;

import net.fabricmc.fabric.api.attachment.v1.AttachmentRegistry;
import net.fabricmc.fabric.api.attachment.v1.AttachmentType;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.entity.EquipmentSlot;
import net.minecraft.entity.ItemEntity;
import net.minecraft.entity.player.PlayerInventory;
import net.minecraft.item.ItemStack;
import net.minecraft.registry.RegistryKeys;
import net.minecraft.registry.tag.TagKey;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.sound.SoundCategory;
import net.minecraft.sound.SoundEvents;
import net.minecraft.util.Identifier;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/**
 * A fighter's kit, on the server: no hotbar in the hands. The hand is inventory slot 8 and stays empty
 * (bare fists) unless a block has been readied to place or something carried is out; everything else is storage.
 * The paper doll: Mask (head), Shoulder, Elbow, Chest, Gloves, Belt, Trousers (legs), Shoes (feet), and the four
 * things carried ready to hand (nothing else can be got out in the middle of it): something to heal with, a weapon
 * (see api.Arms), a tool, and one extra (anything). Head, chest, legs and feet are Minecraft's own armour slots;
 * the rest are Kata's (an attachment kept with the player), each taking items tagged kata_core:gear/<slot>.
 * Creative and spectator players are left alone (builders keep the vanilla hotbar).
 */
public final class Kit {
    private Kit() {}

    public static final int HAND = 8;
    public static final int MASK = 0, SHOULDER = 1, ELBOW = 2, CHEST = 3, GLOVES = 4, BELT = 5, TROUSERS = 6, SHOES = 7, WEAPON = 8, HEAL = 9, TOOL_SLOT = 10, EXTRA = 11, DOLL = 12;
    /** The four carried, in the order they lie round the wheel (up, right, down, left). */
    public static final int[] CARRY = {HEAL, WEAPON, EXTRA, TOOL_SLOT};
    public static final String[] DOLL_NAMES = {"Mask", "Shoulder", "Elbow", "Chest", "Gloves", "Belt", "Trousers", "Shoes", "Weapon", "Healing", "Tool", "Extra"};
    /** Kata's own gear slots, in order: shoulder, elbow, gloves, belt, then the four carried. */
    static final int[] OWN = {SHOULDER, ELBOW, GLOVES, BELT, WEAPON, HEAL, TOOL_SLOT, EXTRA};

    public static final TagKey<net.minecraft.item.Item> SHOULDER_TAG = tag("shoulder"), ELBOW_TAG = tag("elbow"), GLOVES_TAG = tag("gloves"),
        BELT_TAG = tag("belt"), WEAPON_TAG = tag("weapon"), HEAL_TAG = tag("heal"), TOOL_TAG = tag("tool");

    private static TagKey<net.minecraft.item.Item> tag(String s) {
        return TagKey.of(RegistryKeys.ITEM, Identifier.of(KataCore.ID, "gear/" + s));
    }

    public static final AttachmentType<List<ItemStack>> GEAR = AttachmentRegistry.<List<ItemStack>>builder()
        .persistent(ItemStack.OPTIONAL_CODEC.listOf())
        .copyOnDeath()
        .initializer(() -> empty())
        .buildAndRegister(Identifier.of(KataCore.ID, "gear"));

    /** Pack slots everyone starts with, the most it can grow to, and where its slots start in the numbering. */
    public static final int PACK_START = 18, PACK_MAX = 108, PACK_BASE = 100;

    /** The pack: storage past the vanilla inventory (slots 100 and up in the kit's numbering), and how big it is. */
    public static final AttachmentType<List<ItemStack>> PACK = AttachmentRegistry.<List<ItemStack>>builder()
        .persistent(ItemStack.OPTIONAL_CODEC.listOf())
        .copyOnDeath()
        .initializer(ArrayList::new)
        .buildAndRegister(Identifier.of(KataCore.ID, "pack"));
    public static final AttachmentType<Integer> PACK_SIZE = AttachmentRegistry.<Integer>builder()
        .persistent(com.mojang.serialization.Codec.INT)
        .copyOnDeath()
        .initializer(() -> PACK_START)
        .buildAndRegister(Identifier.of(KataCore.ID, "pack_size"));

    public static int packSize(ServerPlayerEntity p) {
        return Math.max(0, Math.min(PACK_MAX, p.getAttachedOrCreate(PACK_SIZE)));
    }

    /** More pack slots (bought in a game's shop): true if it grew. */
    public static boolean expand(ServerPlayerEntity p, int n) {
        int now = packSize(p);
        if (now >= PACK_MAX) return false;
        p.setAttached(PACK_SIZE, Math.min(PACK_MAX, now + n));
        sync(p);
        return true;
    }

    private static List<ItemStack> pack(ServerPlayerEntity p) {
        List<ItemStack> l = p.getAttachedOrCreate(PACK);
        int size = packSize(p);
        if (l.size() < size) {
            List<ItemStack> n = new ArrayList<>(l);
            while (n.size() < size) n.add(ItemStack.EMPTY);
            p.setAttached(PACK, n);
            return n;
        }
        return l;
    }

    /** A slot in the kit's numbering: 0-35 the inventory, 100+ the pack. */
    public static ItemStack get(ServerPlayerEntity p, int slot) {
        if (slot >= 0 && slot < 36) return p.getInventory().getStack(slot);
        int i = slot - PACK_BASE;
        List<ItemStack> l = pack(p);
        return i >= 0 && i < packSize(p) && i < l.size() ? l.get(i) : ItemStack.EMPTY;
    }

    public static void set(ServerPlayerEntity p, int slot, ItemStack s) {
        if (slot >= 0 && slot < 36) {
            p.getInventory().setStack(slot, s);
            return;
        }
        int i = slot - PACK_BASE;
        if (i < 0 || i >= packSize(p)) return;
        List<ItemStack> n = new ArrayList<>(pack(p));
        n.set(i, s);
        p.setAttached(PACK, n);
        sync(p);
    }

    private static boolean valid(ServerPlayerEntity p, int slot) {
        return (slot >= 0 && slot < 36) || (slot >= PACK_BASE && slot < PACK_BASE + packSize(p));
    }

    private static List<ItemStack> empty() {
        List<ItemStack> l = new ArrayList<>();
        for (int i = 0; i < OWN.length; i++) l.add(ItemStack.EMPTY);
        return l;
    }

    /** Ops sent with KataNet.KIT (a = op | arg << 8, b = an inventory slot). */
    public static final int READY = 1, STOW = 2, USE = 3, EQUIP = 5, UNEQUIP = 6, DROP = 7, DRAW = 8;

    /** Hands holding something on purpose: a readied block (and how many it held then), or one of the four carried (which). */
    private static final Map<UUID, Integer> PLACING = new HashMap<>();
    private static final Map<UUID, Integer> DRAWN = new HashMap<>();

    /** Crafting off (/gamerule kataCrafting false): crafting tables don't open for anyone but creative players either. */
    static void register() {
        // Going, or gone: what's in the hand is back where it's carried first.
        net.fabricmc.fabric.api.networking.v1.ServerPlayConnectionEvents.DISCONNECT.register((h, s) -> {
            if (DRAWN.containsKey(h.player.getUuid())) stow(h.player);
            SHOWN.remove(h.player.getUuid());
        });
        net.fabricmc.fabric.api.entity.event.v1.ServerLivingEntityEvents.ALLOW_DEATH.register((e, src, amount) -> {
            if (e instanceof ServerPlayerEntity p && DRAWN.containsKey(p.getUuid())) stow(p);
            return true;
        });
        net.fabricmc.fabric.api.networking.v1.ServerPlayConnectionEvents.JOIN.register((h, sender, s) -> s.execute(() -> sync(h.player)));
        net.fabricmc.fabric.api.entity.event.v1.ServerPlayerEvents.AFTER_RESPAWN.register((o, n, alive) -> {
            SHOWN.remove(n.getUuid());
            sync(n);
        });
        net.fabricmc.fabric.api.event.player.UseBlockCallback.EVENT.register((player, world, hand, hit) -> {
            if (world.isClient || !(player instanceof ServerPlayerEntity sp) || sp.isCreative()) return net.minecraft.util.ActionResult.PASS;
            if (crafting(sp) || !(world.getBlockState(hit.getBlockPos()).getBlock() instanceof net.minecraft.block.CraftingTableBlock)) return net.minecraft.util.ActionResult.PASS;
            sp.sendMessage(net.minecraft.text.Text.literal("Crafting is off on this server."), true);
            return net.minecraft.util.ActionResult.FAIL;
        });
    }

    /** Creative players who asked for Minecraft's own controls to build with (the rest play with the kit). */
    private static final java.util.Set<UUID> BUILDERS = new java.util.HashSet<>();

    static boolean kata(ServerPlayerEntity p) {
        return !p.isSpectator() && (!p.isCreative() || !BUILDERS.contains(p.getUuid()));
    }

    public static boolean builder(ServerPlayerEntity p) {
        return p.isCreative() && BUILDERS.contains(p.getUuid());
    }

    // ---- crafting (on by default; a server turns it off with /gamerule kataCrafting false) ----

    public static final net.minecraft.world.GameRules.Key<net.minecraft.world.GameRules.BooleanRule> CRAFTING =
        net.fabricmc.fabric.api.gamerule.v1.GameRuleRegistry.register("kataCrafting", net.minecraft.world.GameRules.Category.PLAYER,
            net.fabricmc.fabric.api.gamerule.v1.GameRuleFactory.createBooleanRule(true, (server, rule) -> server.getPlayerManager().getPlayerList().forEach(Kit::sync)));

    // ---- work (mining): J toggles it; each set of players can have it switched off ----

    /** /gamerule kataMiningPlayers false and /gamerule kataMiningOps false: no mining for players, or for operators. */
    public static final net.minecraft.world.GameRules.Key<net.minecraft.world.GameRules.BooleanRule> MINING_PLAYERS =
        net.fabricmc.fabric.api.gamerule.v1.GameRuleRegistry.register("kataMiningPlayers", net.minecraft.world.GameRules.Category.PLAYER,
            net.fabricmc.fabric.api.gamerule.v1.GameRuleFactory.createBooleanRule(true, (server, rule) -> server.getPlayerManager().getPlayerList().forEach(Kit::sync)));
    public static final net.minecraft.world.GameRules.Key<net.minecraft.world.GameRules.BooleanRule> MINING_OPS =
        net.fabricmc.fabric.api.gamerule.v1.GameRuleRegistry.register("kataMiningOps", net.minecraft.world.GameRules.Category.PLAYER,
            net.fabricmc.fabric.api.gamerule.v1.GameRuleFactory.createBooleanRule(true, (server, rule) -> server.getPlayerManager().getPlayerList().forEach(Kit::sync)));
    private static final java.util.Set<UUID> WORKING = new java.util.HashSet<>();

    /** May this player mine (creative always may; operators and everyone else by their own rule). */
    public static boolean miningAllowed(ServerPlayerEntity p) {
        if (p.isCreative()) return true;
        if (p.getServer() == null) return false;
        return p.getServer().getGameRules().getBoolean(p.hasPermissionLevel(2) ? MINING_OPS : MINING_PLAYERS);
    }

    /** At work: the hands on the job (left click breaks blocks, the right tool comes out for each). */
    public static boolean working(ServerPlayerEntity p) {
        return WORKING.contains(p.getUuid()) && miningAllowed(p) && kata(p);
    }

    public static boolean crafting(ServerPlayerEntity p) {
        return p.getServer() != null && p.getServer().getGameRules().getBoolean(CRAFTING);
    }

    /** The 3x3 crafting grid in the storage menu (kept with the player, so nothing put down in it is lost). */
    public static final AttachmentType<List<ItemStack>> GRID = AttachmentRegistry.<List<ItemStack>>builder()
        .persistent(ItemStack.OPTIONAL_CODEC.listOf())
        .copyOnDeath()
        .initializer(ArrayList::new)
        .buildAndRegister(Identifier.of(KataCore.ID, "craft_grid"));

    private static List<ItemStack> grid(ServerPlayerEntity p) {
        List<ItemStack> l = p.getAttachedOrCreate(GRID);
        if (l.size() < 9) {
            List<ItemStack> n = new ArrayList<>(l);
            while (n.size() < 9) n.add(ItemStack.EMPTY);
            p.setAttached(GRID, n);
            return n;
        }
        return l;
    }

    private static void setGrid(ServerPlayerEntity p, int i, ItemStack s) {
        List<ItemStack> n = new ArrayList<>(grid(p));
        n.set(i, s);
        p.setAttached(GRID, n);
    }

    /** What's laid out in the grid, cut to the box round it (recipes don't care where in the grid it sits). */
    private record Laid(net.minecraft.recipe.input.CraftingRecipeInput input, int left, int top, int w, int h) { }

    private static Laid laid(ServerPlayerEntity p) {
        List<ItemStack> g = grid(p);
        int x0 = 3, y0 = 3, x1 = -1, y1 = -1;
        for (int i = 0; i < 9; i++) {
            if (g.get(i).isEmpty()) continue;
            int x = i % 3, y = i / 3;
            x0 = Math.min(x0, x);
            y0 = Math.min(y0, y);
            x1 = Math.max(x1, x);
            y1 = Math.max(y1, y);
        }
        if (x1 < 0) return null;
        int w = x1 - x0 + 1, h = y1 - y0 + 1;
        List<ItemStack> l = new ArrayList<>();
        for (int y = 0; y < h; y++) for (int x = 0; x < w; x++) l.add(g.get((y0 + y) * 3 + x0 + x));
        return new Laid(net.minecraft.recipe.input.CraftingRecipeInput.create(w, h, l), x0, y0, w, h);
    }

    private static java.util.Optional<net.minecraft.recipe.RecipeEntry<net.minecraft.recipe.CraftingRecipe>> recipe(ServerPlayerEntity p, Laid l) {
        if (l == null || !crafting(p)) return java.util.Optional.empty();
        return p.getServerWorld().getRecipeManager().getFirstMatch(net.minecraft.recipe.RecipeType.CRAFTING, l.input(), p.getServerWorld());
    }

    /** What the grid makes right now (empty if nothing, or crafting is off). */
    public static ItemStack result(ServerPlayerEntity p) {
        Laid l = laid(p);
        return recipe(p, l).map(e -> e.value().craft(l.input(), p.getServerWorld().getRegistryManager())).orElse(ItemStack.EMPTY);
    }

    /** Make it once: the result to the address 'to' (or into storage), the ingredients used up, what's left of them (a bucket) kept. */
    private static boolean craftOnce(ServerPlayerEntity p, int to) {
        Laid l = laid(p);
        var r = recipe(p, l);
        if (r.isEmpty()) return false;
        ItemStack out = r.get().value().craft(l.input(), p.getServerWorld().getRegistryManager());
        if (out.isEmpty()) return false;
        if (to >= 0) {
            ItemStack there = at(p, to);
            if (!there.isEmpty() && !(ItemStack.areItemsAndComponentsEqual(there, out) && there.getCount() + out.getCount() <= cap(p, to, out))) return false;
            if (there.isEmpty() && cap(p, to, out) < out.getCount()) return false;
        }
        net.minecraft.util.collection.DefaultedList<ItemStack> left = r.get().value().getRemainder(l.input());
        for (int y = 0; y < l.h(); y++)
            for (int x = 0; x < l.w(); x++) {
                int gi = (l.top() + y) * 3 + l.left() + x, li = y * l.w() + x;
                ItemStack g = grid(p).get(gi).copy();
                if (!g.isEmpty()) g.decrement(1);
                ItemStack rem = li < left.size() ? left.get(li) : ItemStack.EMPTY;
                if (!rem.isEmpty()) {
                    if (g.isEmpty()) g = rem.copy();
                    else store(p, rem.copy());
                }
                setGrid(p, gi, g.isEmpty() ? ItemStack.EMPTY : g);
            }
        if (to >= 0) {
            ItemStack there = at(p, to);
            put(p, to, there.isEmpty() ? out : there.copyWithCount(there.getCount() + out.getCount()));
        } else store(p, out);
        p.getWorld().playSound(null, p.getX(), p.getY(), p.getZ(), SoundEvents.UI_LOOM_TAKE_RESULT, SoundCategory.PLAYERS, 0.4f, 1.3f);
        return true;
    }

    // ---- every slot by one number: the inventory, the pack, the body, an open container, the grid ----

    /** Addresses past the inventory (0-35) and the pack (PACK_BASE+): the paper doll, the open container's
     *  own slots, the crafting grid, and what it makes. */
    public static final int DOLL_BASE = 200, BOX_BASE = 300, CRAFT_BASE = 400, RESULT = 500;
    /** Ops for the storage menu's drag and drop (KIT: a = op | count << 8 | to << 16, b = from). */
    public static final int MOVE = 9, QUICK_MOVE = 10, CRAFT = 11, CRAFT_CLEAR = 12, TAKE_ALL = 13, STORE_ALL = 14, SORT = 15, PREF = 16, TRASH = 17;
    /** Work: WORK (arg 1 on, 0 off); TOOL (b: the address of the tool to take into the hands). */
    public static final int WORK = 18, TOOL = 19;

    /** The open container's own slots (not the player's), in order; empty when none is open. */
    private static List<net.minecraft.screen.slot.Slot> box(ServerPlayerEntity p) {
        List<net.minecraft.screen.slot.Slot> l = new ArrayList<>();
        var h = p.currentScreenHandler;
        if (h == null || h == p.playerScreenHandler) return l;
        for (var s : h.slots) if (!(s.inventory instanceof PlayerInventory)) l.add(s);
        return l;
    }

    private static net.minecraft.screen.slot.Slot boxSlot(ServerPlayerEntity p, int a) {
        List<net.minecraft.screen.slot.Slot> l = box(p);
        int i = a - BOX_BASE;
        return i >= 0 && i < l.size() ? l.get(i) : null;
    }

    private static boolean exists(ServerPlayerEntity p, int a) {
        if (a == HAND) return false;
        if (valid(p, a)) return true;
        if (a >= DOLL_BASE && a < DOLL_BASE + DOLL) return true;
        if (a >= BOX_BASE && a < BOX_BASE + 200) return boxSlot(p, a) != null;
        if (a >= CRAFT_BASE && a < CRAFT_BASE + 9) return crafting(p);
        return a == RESULT && crafting(p);
    }

    static ItemStack at(ServerPlayerEntity p, int a) {
        if (a >= DOLL_BASE && a < DOLL_BASE + DOLL) return doll(p, a - DOLL_BASE);
        if (a >= BOX_BASE && a < BOX_BASE + 200) {
            var s = boxSlot(p, a);
            return s == null ? ItemStack.EMPTY : s.getStack();
        }
        if (a >= CRAFT_BASE && a < CRAFT_BASE + 9) return grid(p).get(a - CRAFT_BASE);
        if (a == RESULT) return result(p);
        return get(p, a);
    }

    // ---- weapons: found, kept till they're killed, and got off them in a fight (see Disarm) ----

    /** /gamerule kataLoseWeapons false: whoever's killed keeps theirs. */
    public static final net.minecraft.world.GameRules.Key<net.minecraft.world.GameRules.BooleanRule> LOSE_WEAPONS =
        net.fabricmc.fabric.api.gamerule.v1.GameRuleRegistry.register("kataLoseWeapons", net.minecraft.world.GameRules.Category.PLAYER,
            net.fabricmc.fabric.api.gamerule.v1.GameRuleFactory.createBooleanRule(true));

    /** The weapon that's in their hand, or null. */
    static ItemStack weaponOut(ServerPlayerEntity p) {
        Integer out = DRAWN.get(p.getUuid());
        ItemStack s = out != null && out == WEAPON ? p.getInventory().getStack(HAND) : ItemStack.EMPTY;
        return net.pglol.kata.api.Arms.of(s) == null ? null : s;
    }

    /** Out of their hand, and gone from them. */
    static ItemStack disarm(ServerPlayerEntity p) {
        ItemStack s = p.getInventory().getStack(HAND).copy();
        setDoll(p, WEAPON, ItemStack.EMPTY);
        hand(p);
        sync(p);
        return s;
    }

    static boolean canArm(ServerPlayerEntity p) {
        return kata(p) && doll(p, WEAPON).isEmpty();
    }

    /** Straight into the hand, got off somebody. */
    static void arm(ServerPlayerEntity p, ItemStack s) {
        stow(p);
        WORKING.remove(p.getUuid());
        p.getInventory().setStack(HAND, s);
        DRAWN.put(p.getUuid(), WEAPON);
        hand(p);
        sync(p);
    }

    /** Killed: every weapon they had falls where they did, for whoever's there first (them too, if they're back before it's gone). */
    static void loseWeapons(ServerPlayerEntity p) {
        var w = p.getServerWorld();
        if (p.isCreative() || p.isSpectator() || !w.getGameRules().getBoolean(LOSE_WEAPONS)) return;
        // (what Minecraft has already thrown down out of the storage)
        for (ItemEntity i : w.getEntitiesByClass(ItemEntity.class, p.getBoundingBox().expand(3), i -> i.getItemAge() <= 1 && net.pglol.kata.api.Arms.of(i.getStack()) != null)) {
            i.setPickupDelayInfinite();
        }
        List<Integer> all = storageSlots(p);
        for (int d : CARRY) all.add(DOLL_BASE + d);
        for (int i = 0; i < 9; i++) all.add(CRAFT_BASE + i);
        for (int a : all) {
            ItemStack s = at(p, a);
            if (net.pglol.kata.api.Arms.of(s) == null) continue;
            s = s.copy();
            put(p, a, ItemStack.EMPTY);
            double r = w.random.nextDouble() * Math.PI * 2;
            Disarm.drop(w, p.getPos().add(0, 0.8, 0), new net.minecraft.util.math.Vec3d(Math.cos(r) * 0.09, 0.2, Math.sin(r) * 0.09), s);
        }
        sync(p); // (off their back on everybody's screen as well)
    }

    private static void put(ServerPlayerEntity p, int a, ItemStack s) {
        if (s.isEmpty()) s = ItemStack.EMPTY;
        if (a >= DOLL_BASE && a < DOLL_BASE + DOLL) setDoll(p, a - DOLL_BASE, s);
        else if (a >= BOX_BASE && a < BOX_BASE + 200) {
            var sl = boxSlot(p, a);
            if (sl != null) {
                sl.setStack(s);
                sl.markDirty();
            }
        } else if (a >= CRAFT_BASE && a < CRAFT_BASE + 9) setGrid(p, a - CRAFT_BASE, s);
        else if (a != RESULT) set(p, a, s);
    }

    /** How many of s this address holds (0: it doesn't take it). */
    private static int cap(ServerPlayerEntity p, int a, ItemStack s) {
        if (s.isEmpty()) return 0;
        if (a >= DOLL_BASE && a < DOLL_BASE + DOLL) {
            int d = a - DOLL_BASE;
            return !takes(p, d, s) ? 0 : d == HEAL || d == EXTRA ? s.getMaxCount() : 1;
        }
        if (a >= BOX_BASE && a < BOX_BASE + 200) {
            var sl = boxSlot(p, a);
            return sl != null && sl.canInsert(s) ? sl.getMaxItemCount(s) : 0;
        }
        if (a == RESULT || a == HAND) return 0;
        return exists(p, a) ? s.getMaxCount() : 0;
    }

    private static boolean takeable(ServerPlayerEntity p, int a) {
        if (a >= BOX_BASE && a < BOX_BASE + 200) {
            var sl = boxSlot(p, a);
            return sl != null && sl.canTakeItems(p);
        }
        return exists(p, a);
    }

    /** Storage, in the order things go into it: the inventory, then the pack. */
    private static List<Integer> storageSlots(ServerPlayerEntity p) {
        List<Integer> l = new ArrayList<>();
        for (int i = 0; i < 36; i++) if (i != HAND) l.add(i);
        for (int i = 0; i < packSize(p); i++) l.add(PACK_BASE + i);
        return l;
    }

    /** Into these addresses (topping up stacks first, then empty ones); returns what didn't fit. */
    private static ItemStack insert(ServerPlayerEntity p, ItemStack s, List<Integer> into) {
        s = s.copy();
        for (int a : into) {
            if (s.isEmpty()) break;
            ItemStack o = at(p, a);
            if (o.isEmpty() || !ItemStack.areItemsAndComponentsEqual(o, s)) continue;
            int room = cap(p, a, s) - o.getCount();
            if (room <= 0) continue;
            int k = Math.min(room, s.getCount());
            put(p, a, o.copyWithCount(o.getCount() + k));
            s.decrement(k);
        }
        for (int a : into) {
            if (s.isEmpty()) break;
            if (!at(p, a).isEmpty()) continue;
            int k = Math.min(cap(p, a, s), s.getCount());
            if (k <= 0) continue;
            put(p, a, s.copyWithCount(k));
            s.decrement(k);
        }
        return s;
    }

    /** Drag and drop: count of what's at 'from' onto 'to' (0: all of it); onto something else, they swap. */
    private static void move(ServerPlayerEntity p, int from, int to, int count) {
        if (from == to || !exists(p, from) || !exists(p, to) || !takeable(p, from)) return;
        if (from == RESULT) {
            craftOnce(p, to);
            return;
        }
        ItemStack src = at(p, from).copy();
        if (src.isEmpty()) return;
        int n = count <= 0 ? src.getCount() : Math.min(count, src.getCount());
        ItemStack dst = at(p, to).copy();
        if (dst.isEmpty() || ItemStack.areItemsAndComponentsEqual(dst, src)) {
            int room = cap(p, to, src) - dst.getCount();
            int k = Math.min(n, room);
            if (k <= 0) return;
            put(p, to, dst.isEmpty() ? src.copyWithCount(k) : dst.copyWithCount(dst.getCount() + k));
            put(p, from, src.getCount() - k > 0 ? src.copyWithCount(src.getCount() - k) : ItemStack.EMPTY);
        } else if (n == src.getCount() && takeable(p, to)) {
            // Something else there: they change places, if each fits where the other was.
            if (cap(p, to, src) < src.getCount() || cap(p, from, dst) < dst.getCount()) return;
            put(p, to, src);
            put(p, from, dst);
        }
    }

    /** Shift-click: to where it most likely belongs. */
    private static void quickMove(ServerPlayerEntity p, int from) {
        if (!exists(p, from) || !takeable(p, from)) return;
        if (from == RESULT) {
            for (int i = 0; i < 64 && craftOnce(p, -1); i++) { } // as many as it makes
            return;
        }
        ItemStack s = at(p, from).copy();
        if (s.isEmpty()) return;
        boolean mine = from < 36 || (from >= PACK_BASE && from < PACK_BASE + PACK_MAX);
        List<Integer> to = new ArrayList<>();
        List<net.minecraft.screen.slot.Slot> bx = box(p);
        if (mine && !bx.isEmpty()) {
            for (int i = 0; i < bx.size(); i++) to.add(BOX_BASE + i); // into the open container
        } else if (mine) {
            int d = fits(p, s);
            if (d >= 0) {
                ItemStack on = doll(p, d);
                if (on.isEmpty() || ItemStack.areItemsAndComponentsEqual(on, s)) to.add(DOLL_BASE + d); // wear it, or more of what's carried
            }
        } else to.addAll(storageSlots(p)); // the body, the grid, a container: into storage
        ItemStack left = insert(p, s, to);
        put(p, from, left);
    }

    private static void sortInto(ServerPlayerEntity p, List<Integer> slots) {
        List<ItemStack> all = new ArrayList<>();
        for (int a : slots) {
            ItemStack s = at(p, a);
            if (!s.isEmpty()) all.add(s.copy());
            put(p, a, ItemStack.EMPTY);
        }
        all.sort(java.util.Comparator.comparing((ItemStack s) -> net.minecraft.registry.Registries.ITEM.getId(s.getItem()).toString()).thenComparing(s -> -s.getCount()));
        for (ItemStack s : all) {
            ItemStack left = insert(p, s, slots);
            if (!left.isEmpty()) store(p, left);
        }
    }

    /** Taken out of creative (Creative+ in the storage menu): to 'to' if it's room there, else into storage. */
    public static void give(ServerPlayerEntity p, ItemStack s, int to) {
        if (!p.isCreative() || s.isEmpty()) return;
        s = s.copyWithCount(Math.max(1, Math.min(s.getCount(), s.getMaxCount())));
        if (to >= 0 && exists(p, to) && to != RESULT) {
            ItemStack there = at(p, to);
            if (there.isEmpty() || ItemStack.areItemsAndComponentsEqual(there, s)) {
                int k = Math.min(s.getCount(), cap(p, to, s) - there.getCount());
                if (k > 0) {
                    put(p, to, there.isEmpty() ? s.copyWithCount(k) : there.copyWithCount(there.getCount() + k));
                    s.decrement(k);
                }
            }
        }
        if (!s.isEmpty()) insert(p, s, storageSlots(p)); // (creative: whatever doesn't fit isn't dropped)
        after(p);
    }

    /** After the menu changed things: everyone's copy brought up to date. */
    private static void after(ServerPlayerEntity p) {
        sync(p);
        if (p.currentScreenHandler != null) p.currentScreenHandler.sendContentUpdates();
        p.playerScreenHandler.sendContentUpdates();
    }

    /** Which doll slot an item would go in, or -1. */
    public static int fits(net.minecraft.entity.LivingEntity p, ItemStack s) {
        if (s.isEmpty()) return -1;
        if (s.isIn(SHOULDER_TAG)) return SHOULDER;
        if (s.isIn(ELBOW_TAG)) return ELBOW;
        if (s.isIn(GLOVES_TAG)) return GLOVES;
        if (s.isIn(BELT_TAG)) return BELT;
        if (s.isIn(WEAPON_TAG) || net.pglol.kata.api.Arms.of(s) != null) return WEAPON;
        if (heals(s)) return HEAL;
        if (tool(s)) return TOOL_SLOT;
        if (!(s.getItem() instanceof net.minecraft.item.Equipment)) return -1;
        return switch (p.getPreferredEquipmentSlot(s)) {
            case HEAD -> MASK;
            case CHEST -> CHEST;
            case LEGS -> TROUSERS;
            case FEET -> SHOES;
            default -> -1;
        };
    }

    /** Bandages, anything to eat, a potion to drink. */
    public static boolean heals(ItemStack s) {
        return s.isIn(HEAL_TAG) || s.getItem() instanceof BandageItem || s.contains(net.minecraft.component.DataComponentTypes.FOOD)
            || s.getItem() instanceof net.minecraft.item.PotionItem && !(s.getItem() instanceof net.minecraft.item.ThrowablePotionItem);
    }

    public static boolean tool(ItemStack s) {
        return s.isIn(TOOL_TAG) || s.getItem() instanceof net.minecraft.item.MiningToolItem || s.getItem() instanceof net.minecraft.item.ShearsItem
            || s.getItem() instanceof net.minecraft.item.FishingRodItem || s.getItem() instanceof net.minecraft.item.FlintAndSteelItem || s.getItem() instanceof net.minecraft.item.BrushItem;
    }

    /** Whether a slot on the body has this (the extra has anything at all; an axe is a weapon too, if that's what it's wanted for). */
    public static boolean takes(net.minecraft.entity.LivingEntity p, int doll, ItemStack s) {
        if (s.isEmpty()) return false;
        if (doll == EXTRA) return true;
        return fits(p, s) == doll || doll == TOOL_SLOT && tool(s);
    }

    private static EquipmentSlot armour(int doll) {
        return switch (doll) {
            case MASK -> EquipmentSlot.HEAD;
            case CHEST -> EquipmentSlot.CHEST;
            case TROUSERS -> EquipmentSlot.LEGS;
            case SHOES -> EquipmentSlot.FEET;
            default -> null;
        };
    }

    private static int own(int doll) {
        for (int i = 0; i < OWN.length; i++) if (OWN[i] == doll) return i;
        return -1;
    }

    public static ItemStack doll(ServerPlayerEntity p, int doll) {
        EquipmentSlot a = armour(doll);
        if (a != null) return p.getEquippedStack(a);
        Integer out = DRAWN.get(p.getUuid());
        if (out != null && out == doll) return p.getInventory().getStack(HAND); // (it's in their hand: still what that slot has)
        int i = own(doll);
        return i < 0 ? ItemStack.EMPTY : gear(p).get(i);
    }

    private static List<ItemStack> gear(ServerPlayerEntity p) {
        List<ItemStack> g = p.getAttachedOrCreate(GEAR);
        if (g.size() < OWN.length) {
            List<ItemStack> n = new ArrayList<>(g);
            // (kept from when there were two weapon slots: the second's where healing is now)
            ItemStack second = n.size() == 6 && !n.get(5).isEmpty() && !heals(n.get(5)) ? n.set(5, ItemStack.EMPTY) : ItemStack.EMPTY;
            while (n.size() < OWN.length) n.add(ItemStack.EMPTY);
            p.setAttached(GEAR, n);
            if (!second.isEmpty()) store(p, second);
            return n;
        }
        return g;
    }

    private static void setDoll(ServerPlayerEntity p, int doll, ItemStack s) {
        EquipmentSlot a = armour(doll);
        if (a != null) {
            p.equipStack(a, s);
            return;
        }
        Integer out = DRAWN.get(p.getUuid());
        if (out != null && out == doll) {
            p.getInventory().setStack(HAND, s);
            if (s.isEmpty()) DRAWN.remove(p.getUuid());
            told(p);
            return;
        }
        int i = own(doll);
        if (i < 0) return;
        List<ItemStack> n = new ArrayList<>(gear(p));
        n.set(i, s);
        p.setAttached(GEAR, n);
        sync(p);
    }

    /** One thing for another: said once it's done, not half way (they'd see the one just vanish and the other just appear). */
    private static boolean changing;

    /** What each was last seen carrying: which of the four's out (-1: none), and the four. */
    private static final Map<UUID, KataNet.ArmsOf> SHOWN = new HashMap<>();

    private static KataNet.ArmsOf arms(ServerPlayerEntity p) {
        List<ItemStack> l = new ArrayList<>();
        Integer out = DRAWN.get(p.getUuid());
        int which = -1;
        for (int i = 0; i < CARRY.length; i++) {
            ItemStack s = kata(p) ? doll(p, CARRY[i]) : ItemStack.EMPTY;
            l.add(s.isEmpty() ? ItemStack.EMPTY : s.copyWithCount(1));
            if (out != null && out == CARRY[i]) which = i;
        }
        return new KataNet.ArmsOf(p.getId(), l, which);
    }

    /** Everyone who can see them (and they themselves) told what they carry and what's in their hand, when that's changed. */
    private static void told(ServerPlayerEntity p) {
        if (changing) return;
        KataNet.ArmsOf now = arms(p), was = SHOWN.get(p.getUuid());
        if (was != null && was.entity() == now.entity() && was.out() == now.out() && ItemStack.stacksEqual(was.four(), now.four())) return;
        SHOWN.put(p.getUuid(), now);
        for (ServerPlayerEntity o : net.fabricmc.fabric.api.networking.v1.PlayerLookup.tracking(p)) if (ServerPlayNetworking.canSend(o, KataNet.ArmsOf.ID)) ServerPlayNetworking.send(o, now);
        if (ServerPlayNetworking.canSend(p, KataNet.ArmsOf.ID)) ServerPlayNetworking.send(p, now);
    }

    /** Somebody's come into view of them. */
    static void seen(ServerPlayerEntity p, ServerPlayerEntity by) {
        if (ServerPlayNetworking.canSend(by, KataNet.ArmsOf.ID)) ServerPlayNetworking.send(by, arms(p));
    }

    /** Put in one of the slots on the body (a game's own doing: a first weapon, what somebody starts with). */
    public static void carry(ServerPlayerEntity p, int doll, ItemStack s) {
        setDoll(p, doll, s);
        sync(p);
    }

    /** Send the player their own gear slots (Kata's ones; armour syncs itself). */
    public static void sync(ServerPlayerEntity p) {
        told(p);
        if (ServerPlayNetworking.canSend(p, KataNet.GearOf.ID))
            ServerPlayNetworking.send(p, new KataNet.GearOf(new ArrayList<>(gear(p)), new ArrayList<>(pack(p)), packSize(p),
                new ArrayList<>(grid(p)), result(p), (crafting(p) ? 1 : 0) | (builder(p) ? 2 : 0) | (working(p) ? 4 : 0) | (miningAllowed(p) ? 8 : 0)));
    }

    private static boolean storage(int slot) {
        return slot >= 0 && slot < 36 && slot != HAND;
    }

    /** Into storage (filling stacks first, then empty slots); whatever doesn't fit is dropped at their feet. */
    public static void store(ServerPlayerEntity p, ItemStack s) {
        PlayerInventory inv = p.getInventory();
        for (int i = 0; i < 36 && !s.isEmpty(); i++) {
            if (!storage(i)) continue;
            ItemStack o = inv.getStack(i);
            if (!o.isEmpty() && ItemStack.areItemsAndComponentsEqual(o, s) && o.getCount() < o.getMaxCount()) {
                int n = Math.min(s.getCount(), o.getMaxCount() - o.getCount());
                o.increment(n);
                s.decrement(n);
            }
        }
        for (int i = 0; i < 36 && !s.isEmpty(); i++) {
            if (storage(i) && inv.getStack(i).isEmpty()) {
                inv.setStack(i, s.copy());
                s.setCount(0);
            }
        }
        // Then the pack.
        if (!s.isEmpty()) {
            List<ItemStack> n = new ArrayList<>(pack(p));
            int size = packSize(p);
            boolean changed = false;
            for (int i = 0; i < size && !s.isEmpty(); i++) {
                ItemStack o = n.get(i);
                if (!o.isEmpty() && ItemStack.areItemsAndComponentsEqual(o, s) && o.getCount() < o.getMaxCount()) {
                    int k = Math.min(s.getCount(), o.getMaxCount() - o.getCount());
                    o = o.copy();
                    o.increment(k);
                    n.set(i, o);
                    s.decrement(k);
                    changed = true;
                }
            }
            for (int i = 0; i < size && !s.isEmpty(); i++) {
                if (n.get(i).isEmpty()) {
                    n.set(i, s.copy());
                    s.setCount(0);
                    changed = true;
                }
            }
            if (changed) {
                p.setAttached(PACK, n);
                sync(p);
            }
        }
        if (!s.isEmpty()) p.dropItem(s.copy(), false, true);
    }

    static void handle(ServerPlayerEntity p, int a, int slot) {
        int op = a & 0xFF, arg = a >> 8;
        if (op == PREF) {
            // Creative: the kit (default) or Minecraft's own controls to build with.
            if (p.isCreative() && (arg & 1) != 0) BUILDERS.add(p.getUuid());
            else BUILDERS.remove(p.getUuid());
            if (!kata(p)) stow(p);
            sync(p);
            return;
        }
        if (!kata(p)) return;
        if (Duel.on(p) && op != WRAP) { // locked together with somebody: nothing's put away, or got out
            sync(p);
            return;
        }
        switch (op) {
            case WORK -> {
                if ((arg & 1) != 0) {
                    if (!miningAllowed(p)) {
                        p.sendMessage(net.minecraft.text.Text.literal("Mining is off for you here."), true);
                        sync(p);
                        return;
                    }
                    stow(p);
                    WORKING.add(p.getUuid());
                } else if (WORKING.remove(p.getUuid())) stow(p); // the tool goes back to storage
                sync(p);
                return;
            }
            case TOOL -> {
                // The right tool for the block being worked, out of storage into the hands (what was in them
                // goes where the tool was).
                if (!working(p) || !valid(p, slot) || slot == HAND) return;
                ItemStack t = get(p, slot);
                if (t.isEmpty()) return;
                ItemStack h = p.getInventory().getStack(HAND).copy();
                PLACING.remove(p.getUuid());
                DRAWN.remove(p.getUuid());
                set(p, slot, h);
                p.getInventory().setStack(HAND, t.copy());
                after(p);
                return;
            }
            case MOVE -> {
                move(p, slot, a >>> 16, (a >> 8) & 0xFF);
                after(p);
                return;
            }
            case QUICK_MOVE -> {
                quickMove(p, slot);
                after(p);
                return;
            }
            case CRAFT -> {
                int to = a >>> 16;
                if ((arg & 0xFF) == 2) for (int i = 0; i < 64 && craftOnce(p, -1); i++) { }
                else craftOnce(p, to == 0xFFFF ? -1 : to);
                after(p);
                return;
            }
            case CRAFT_CLEAR -> {
                for (int i = 0; i < 9; i++) {
                    ItemStack g = grid(p).get(i);
                    if (g.isEmpty()) continue;
                    setGrid(p, i, ItemStack.EMPTY);
                    store(p, g.copy());
                }
                after(p);
                return;
            }
            case TAKE_ALL -> {
                List<net.minecraft.screen.slot.Slot> bx = box(p);
                for (int i = 0; i < bx.size(); i++) {
                    int ad = BOX_BASE + i;
                    if (!takeable(p, ad) || at(p, ad).isEmpty()) continue;
                    put(p, ad, insert(p, at(p, ad), storageSlots(p)));
                }
                after(p);
                return;
            }
            case STORE_ALL -> {
                List<net.minecraft.screen.slot.Slot> bx = box(p);
                List<Integer> into = new ArrayList<>();
                for (int i = 0; i < bx.size(); i++) into.add(BOX_BASE + i);
                // (arg 1: only what the container already has some of)
                for (int ad : storageSlots(p)) {
                    ItemStack s = at(p, ad);
                    if (s.isEmpty()) continue;
                    if ((arg & 1) != 0) {
                        boolean has = false;
                        for (int b : into) if (ItemStack.areItemsAndComponentsEqual(at(p, b), s)) has = true;
                        if (!has) continue;
                    }
                    put(p, ad, insert(p, s, into));
                }
                after(p);
                return;
            }
            case SORT -> {
                if ((arg & 1) != 0) {
                    List<Integer> bs = new ArrayList<>();
                    for (int i = 0; i < box(p).size(); i++) bs.add(BOX_BASE + i);
                    sortInto(p, bs);
                } else sortInto(p, storageSlots(p));
                after(p);
                return;
            }
            case TRASH -> {
                if (p.isCreative() && exists(p, slot) && slot != RESULT) put(p, slot, ItemStack.EMPTY);
                after(p);
                return;
            }
            default -> { }
        }
        PlayerInventory inv = p.getInventory();
        boolean okSlot = valid(p, slot);
        switch (op) {
            case READY -> {
                if (!okSlot || !(get(p, slot).getItem() instanceof net.minecraft.item.BlockItem)) return;
                stow(p);
                ItemStack s = get(p, slot);
                set(p, slot, ItemStack.EMPTY);
                inv.setStack(HAND, s);
                PLACING.put(p.getUuid(), s.getCount());
            }
            case STOW -> stow(p);
            case WRENCH -> Disarm.wrench(p);
            case USE -> {
                if (okSlot && consumes(p, get(p, slot))) consume(p, slot);
            }
            case WRAP -> {
                if (arg == 1) begin(p);
                else { // (answered every time, once: a slow line can have the next one begun before it's heard about this)
                    if (since(p) > 0.94f) done(p); // (let go as the bar filled: that's done, not dropped)
                    USING.remove(p.getUuid());
                    ended(p, 0);
                }
            }
            case EQUIP -> {
                if (!okSlot) return;
                ItemStack s = get(p, slot);
                int d = fits(p, s);
                if (d < 0) return;
                move(p, slot, DOLL_BASE + d, 0); // (more of the same goes on top of it; anything else, they change places)
                after(p);
            }
            case UNEQUIP -> {
                if (arg < 0 || arg >= DOLL) return;
                ItemStack was = doll(p, arg);
                if (was.isEmpty()) return;
                setDoll(p, arg, ItemStack.EMPTY);
                store(p, was.copy());
            }
            case DROP -> {
                if (!exists(p, slot) || !takeable(p, slot) || slot == RESULT) return;
                ItemStack s = at(p, slot).copy();
                if (s.isEmpty()) return;
                int n = arg <= 0 ? s.getCount() : Math.min(arg, s.getCount());
                put(p, slot, s.getCount() > n ? s.copyWithCount(s.getCount() - n) : ItemStack.EMPTY);
                p.dropItem(s.copyWithCount(n), true, true);
                after(p);
            }
            case DRAW -> {
                // (arg: which of the four, and that one out already puts it away; whatever else is out goes back first)
                // (slot 1: that one's to be out; 2: nothing is; 0: the other way from how it is. Said outright, two in quick succession can't end up the wrong way round.)
                Integer had = DRAWN.get(p.getUuid());
                if (slot == 1 && had != null && arg >= 0 && arg < CARRY.length && had == CARRY[arg]) {
                    sync(p);
                    return;
                }
                changing = true;
                try {
                stow(p);
                int w = arg >= 0 && arg < CARRY.length ? CARRY[arg] : -1;
                if (w >= 0 && slot != 2 && (had == null || had != w) && !doll(p, w).isEmpty() && inv.getStack(HAND).isEmpty()) {
                    if (WORKING.remove(p.getUuid())) sync(p);
                    ItemStack s = doll(p, w).copy();
                    setDoll(p, w, ItemStack.EMPTY);
                    inv.setStack(HAND, s);
                    DRAWN.put(p.getUuid(), w);
                }
                } finally {
                    changing = false;
                }
                sync(p);
            }
            default -> { }
        }
    }

    // ---- healing: held down till it's done, on the move or stood still (nobody's rooted to the spot by it) ----

    /** WRAP (arg 1: started on what's in the hand, 0: let go). */
    public static final int WRAP = 20;
    /** WRENCH: holding somebody, at the weapon in their hand. */
    public static final int WRENCH = 21;
    /** How long each takes, in ticks: a bandage wound round, something eaten, something drunk. */
    public static final int[] USE_TICKS = {56, 30, 26};
    private static final Map<UUID, int[]> USING = new HashMap<>();
    /** When each began (ns): it takes as long as it takes, however the server's ticks are running. */
    private static final Map<UUID, Long> USING_SINCE = new HashMap<>();
    private static final Identifier CAREFUL = Identifier.of(KataCore.ID, "seeing_to_it");

    /** 0 a bandage, 1 food, 2 a drink; -1 nothing to be used up. */
    public static int useKind(ItemStack s) {
        return s.isEmpty() ? -1 : s.getItem() instanceof BandageItem ? 0 : s.getItem() instanceof net.minecraft.item.PotionItem ? 2 : s.contains(net.minecraft.component.DataComponentTypes.FOOD) ? 1 : -1;
    }

    private static boolean consumes(ServerPlayerEntity p, ItemStack s) {
        var food = s.get(net.minecraft.component.DataComponentTypes.FOOD);
        return switch (useKind(s)) {
            case 0 -> Injuries.worst(p) >= 0 || p.getHealth() < p.getMaxHealth();
            case 1 -> p.canConsume(food.canAlwaysEat()) || p.getHealth() < p.getMaxHealth();
            case 2 -> true;
            default -> false;
        };
    }

    private static void consume(ServerPlayerEntity p, int slot) {
        ItemStack s = at(p, slot);
        var food = s.get(net.minecraft.component.DataComponentTypes.FOOD);
        if (useKind(s) == 0) {
            if (!consumes(p, s)) {
                p.sendMessage(net.minecraft.text.Text.literal("Not hurt: bandage kept").formatted(net.minecraft.util.Formatting.GRAY), true);
                return;
            }
            Injuries.bandage(p, 1);
            p.heal(3);
            s = s.copy();
            s.decrementUnlessCreative(1, p);
            put(p, slot, s);
            return;
        }
        ItemStack mine = s.copy(), left = mine.finishUsing(p.getWorld(), p);
        if (left == mine || left.isEmpty()) put(p, slot, left);
        else {
            put(p, slot, mine);
            store(p, left.copy());
        }
        // Food doesn't fill anyone up here (no hunger): it heals instead.
        if (food != null) p.heal(Math.max(1, food.nutrition()));
    }

    private static void begin(ServerPlayerEntity p) {
        ItemStack s = p.getInventory().getStack(HAND);
        int kind = useKind(s);
        if (USING.containsKey(p.getUuid())) return;
        if (kind < 0 || !DRAWN.containsKey(p.getUuid())) {
            ended(p, 0);
            return;
        }
        if (kind != 0 && !consumes(p, s)) { // (a bandage goes on all the same: it's only not used up)
            p.sendMessage(net.minecraft.text.Text.literal("You're fine as you are").formatted(net.minecraft.util.Formatting.GRAY), true);
            ended(p, 0);
            return;
        }
        int part = kind == 0 ? Math.max(0, Injuries.worst(p) + 1) : 0;
        USING.put(p.getUuid(), new int[] {0, kind, part});
        USING_SINCE.put(p.getUuid(), System.nanoTime());
        var speed = p.getAttributeInstance(net.minecraft.entity.attribute.EntityAttributes.GENERIC_MOVEMENT_SPEED);
        if (speed != null) {
            speed.removeModifier(CAREFUL);
            speed.addTemporaryModifier(new net.minecraft.entity.attribute.EntityAttributeModifier(CAREFUL, -0.25, net.minecraft.entity.attribute.EntityAttributeModifier.Operation.ADD_MULTIPLIED_TOTAL));
        }
        Fighting.relayAround(p, KataNet.WRAP, 1 | kind << 2 | part << 4);
    }

    private static void stopUsing(ServerPlayerEntity p) {
        int[] u = USING.remove(p.getUuid());
        if (u == null) return;
        ended(p, 0);
    }

    private static void ended(ServerPlayerEntity p, int how) {
        var speed = p.getAttributeInstance(net.minecraft.entity.attribute.EntityAttributes.GENERIC_MOVEMENT_SPEED);
        if (speed != null) speed.removeModifier(CAREFUL);
        Fighting.relayAround(p, KataNet.WRAP, how);
    }

    /** How far through it they are. */
    private static float since(ServerPlayerEntity p) {
        int[] u = USING.get(p.getUuid());
        return u == null ? 0 : (System.nanoTime() - USING_SINCE.getOrDefault(p.getUuid(), 0L)) / (USE_TICKS[u[1]] * 50_000_000f);
    }

    private static void using(ServerPlayerEntity p) {
        int[] u = USING.get(p.getUuid());
        if (u == null) return;
        ItemStack s = p.getInventory().getStack(HAND);
        if (useKind(s) != u[1] || !p.isAlive()) {
            stopUsing(p);
            return;
        }
        int t = ++u[0];
        if (u[1] == 0 ? t % 11 == 3 : t % 5 == 2)
            p.getWorld().playSound(null, p.getX(), p.getY() + 1, p.getZ(), u[1] == 0 ? SoundEvents.BLOCK_WOOL_STEP : u[1] == 1 ? SoundEvents.ENTITY_GENERIC_EAT : SoundEvents.ENTITY_GENERIC_DRINK,
                SoundCategory.PLAYERS, u[1] == 0 ? 0.55f : 0.4f, 1.1f + p.getRandom().nextFloat() * 0.25f);
        if (since(p) >= 1) done(p);
    }

    private static void done(ServerPlayerEntity p) {
        int[] u = USING.remove(p.getUuid());
        if (useKind(p.getInventory().getStack(HAND)) != u[1]) {
            ended(p, 0);
            return;
        }
        consume(p, DOLL_BASE + DRAWN.getOrDefault(p.getUuid(), HEAL));
        if (u[1] == 0) p.getWorld().playSound(null, p.getX(), p.getY(), p.getZ(), SoundEvents.ITEM_ARMOR_EQUIP_LEATHER.value(), SoundCategory.PLAYERS, 0.9f, 1.15f);
        ended(p, 2 | u[1] << 2 | u[2] << 4);
        after(p);
    }

    /** Hands back to the stance: a readied block goes back to storage, whatever's drawn back to its slot. */
    public static void stow(ServerPlayerEntity p) {
        stopUsing(p);
        PlayerInventory inv = p.getInventory();
        ItemStack h = inv.getStack(HAND);
        PLACING.remove(p.getUuid());
        Integer w = DRAWN.remove(p.getUuid());
        if (h.isEmpty()) return;
        inv.setStack(HAND, ItemStack.EMPTY);
        if (w != null && doll(p, w).isEmpty()) setDoll(p, w, h);
        else store(p, h);
        hand(p);
    }

    /** What's in their hand, said outright: something in and out of it within a tick is never noticed otherwise, and they'd go on seeing it there. */
    private static void hand(ServerPlayerEntity p) {
        p.networkHandler.sendPacket(new net.minecraft.network.packet.s2c.play.ScreenHandlerSlotUpdateS2CPacket(-2, 0, HAND, p.getInventory().getStack(HAND)));
    }

    /** Picked up with F: looked at, in reach, straight into storage (never the hands). */
    static void pickup(ServerPlayerEntity p, int entity) {
        if (!(p.getWorld().getEntityById(entity) instanceof ItemEntity item) || !item.isAlive()) return;
        if (item.squaredDistanceTo(p.getEyePos()) > 5.5 * 5.5) return;
        if (net.pglol.kata.api.KataApi.pickedUp(p, item)) return;
        ItemStack s = item.getStack().copy();
        int n = s.getCount();
        if (kata(p)) {
            // A weapon, with nothing carried: that's what's carried now.
            if (net.pglol.kata.api.Arms.of(s) != null && doll(p, WEAPON).isEmpty()) {
                setDoll(p, WEAPON, s.copyWithCount(1));
                s.decrement(1);
            }
            // (more of what's carried ready goes with it; past that, into storage)
            for (int d : new int[] {HEAL, EXTRA}) {
                ItemStack on = doll(p, d);
                int room = on.isEmpty() || !ItemStack.areItemsAndComponentsEqual(on, s) ? 0 : Math.min(s.getCount(), on.getMaxCount() - on.getCount());
                if (room > 0) {
                    setDoll(p, d, on.copyWithCount(on.getCount() + room));
                    s.decrement(room);
                }
            }
            if (!s.isEmpty()) store(p, s);
        } else {
            p.getInventory().insertStack(s);
            if (!s.isEmpty()) {
                item.setStack(s);
                return;
            }
        }
        p.sendPickup(item, n);
        p.increaseStat(net.minecraft.stat.Stats.PICKED_UP.getOrCreateStat(item.getStack().getItem()), n);
        item.discard();
        Fighting.relayAround(p, KataNet.GRAB, 0);
    }

    /** Every few ticks: the hands stay empty unless something's held on purpose; a placed block clears them. */
    static void tick(MinecraftServer server) {
        for (ServerPlayerEntity p : server.getPlayerManager().getPlayerList()) {
            using(p);
            told(p);
        }
        if (server.getTicks() % 2 != 0) return;
        for (ServerPlayerEntity p : server.getPlayerManager().getPlayerList()) {
            if (!kata(p)) {
                PLACING.remove(p.getUuid());
                if (DRAWN.containsKey(p.getUuid())) stow(p);
                continue;
            }
            ItemStack h = p.getInventory().getStack(HAND);
            Integer placing = PLACING.get(p.getUuid());
            if (placing != null) {
                if (h.isEmpty() || h.getCount() < placing) stow(p); // placed one: back to the stance
                continue;
            }
            if (DRAWN.containsKey(p.getUuid())) {
                if (h.isEmpty()) {
                    DRAWN.remove(p.getUuid());
                    told(p);
                }
                continue;
            }
            // At work: the tool stays in the hands. (Mining switched off meanwhile: work's over.)
            if (WORKING.contains(p.getUuid())) {
                if (working(p)) continue;
                WORKING.remove(p.getUuid());
                sync(p);
            }
            if (!h.isEmpty()) {
                // Creative: a block picked (middle click) is in the hands ready to place, as if readied.
                if (p.isCreative() && h.getItem() instanceof net.minecraft.item.BlockItem) {
                    PLACING.put(p.getUuid(), h.getCount());
                    continue;
                }
                p.getInventory().setStack(HAND, ItemStack.EMPTY);
                store(p, h);
                hand(p);
            }
        }
    }
}
