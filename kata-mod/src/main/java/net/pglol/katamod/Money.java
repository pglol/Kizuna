package net.pglol.katamod;

import com.mojang.brigadier.arguments.IntegerArgumentType;
import net.fabricmc.fabric.api.command.v2.CommandRegistrationCallback;
import net.fabricmc.fabric.api.entity.event.v1.ServerLivingEntityEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerEntityEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.minecraft.command.argument.EntityArgumentType;
import net.minecraft.component.DataComponentTypes;
import net.minecraft.component.type.NbtComponent;
import net.minecraft.entity.ItemEntity;
import net.minecraft.entity.LivingEntity;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NbtCompound;
import net.minecraft.registry.Registries;
import net.minecraft.registry.Registry;
import net.minecraft.server.command.CommandManager;
import net.minecraft.server.command.ServerCommandSource;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.sound.SoundCategory;
import net.minecraft.sound.SoundEvents;
import net.minecraft.text.Text;
import net.minecraft.util.Identifier;
import net.minecraft.util.math.Vec3d;
import net.pglol.kata.Dummy;
import net.pglol.kata.Injuries;
import net.pglol.kata.Kit;

import java.util.ArrayList;
import java.util.List;

/**
 * Money: what's in your pocket in town (not credits, which are the shop's). A number, never a thing in a slot: notes only exist lying on the ground. Everyone who fights in the street carries some.
 * Put them down and it's on the ground: walk over it and it's yours. It can be taken off you as well (see Muggers).
 */
public final class Money {
    private Money() {}

    /** What a street fighter has on them (see each one's Life). */
    interface Purse {
        int purse();

        /** All of it's gone from them. */
        void emptied();
    }

    static final Item CASH = new Item(new Item.Settings().maxCount(1));
    private static final List<ItemEntity> LYING = new ArrayList<>();
    private static final int COLOUR = 0xE0A64A;

    static void register() {
        Registry.register(Registries.ITEM, Identifier.of(KataMod.ID, "cash"), CASH);
        ServerEntityEvents.ENTITY_LOAD.register((e, w) -> {
            if (e instanceof ItemEntity i && i.getStack().isOf(CASH)) {
                i.setPickupDelayInfinite(); // (into a pocket, not a slot: see tick)
                LYING.add(i);
            }
        });
        ServerLifecycleEvents.SERVER_STOPPED.register(s -> LYING.clear());
        ServerTickEvents.END_SERVER_TICK.register(s -> {
            if (!LYING.isEmpty() && s.getTicks() % 2 == 0) tick();
            if (s.getTicks() % 40 == 0) for (ServerPlayerEntity p : s.getPlayerManager().getPlayerList()) empty(p);
        });
        net.pglol.kata.api.KataApi.onPickup((p, i) -> {
            if (!i.getStack().isOf(CASH)) return false;
            pocket(p, i);
            return true;
        });
        ServerLivingEntityEvents.AFTER_DEATH.register((e, source) -> {
            if (!(e instanceof Dummy d) || !(d.life instanceof Purse p) || !(d.getWorld() instanceof ServerWorld w)) return;
            int n = p.purse();
            p.emptied();
            // Beaten by another of the town's own: it's in that one's pocket now.
            if (source.getAttacker() instanceof Dummy by && by.life instanceof Rovers.Rover r) r.purse += n;
            else {
                drop(w, d.getPos().add(0, 0.6, 0), n);
                if (d.getRandom().nextInt(4) == 0) d.dropStack(new ItemStack(Injuries.BANDAGE));
            }
        });
        CommandRegistrationCallback.EVENT.register((d, reg, env) -> d.register(CommandManager.literal("cash").executes(c -> {
            ServerPlayerEntity p = c.getSource().getPlayerOrThrow();
            c.getSource().sendFeedback(() -> Text.literal(yen(of(p)) + " in your pocket"), false);
            return 1;
        })
            // /cash get 5000: into your own pocket. /cash give NAME 5000: into theirs.
            .then(CommandManager.literal("get").requires(s -> s.hasPermissionLevel(2)).then(CommandManager.argument("amount", IntegerArgumentType.integer(1)).executes(c ->
                give(c.getSource(), List.of(c.getSource().getPlayerOrThrow()), IntegerArgumentType.getInteger(c, "amount")))))
            .then(CommandManager.literal("give").requires(s -> s.hasPermissionLevel(2)).then(CommandManager.argument("players", EntityArgumentType.players()).then(CommandManager.argument("amount", IntegerArgumentType.integer(1)).executes(c ->
                give(c.getSource(), EntityArgumentType.getPlayers(c, "players"), IntegerArgumentType.getInteger(c, "amount"))))))));
    }

    private static int give(ServerCommandSource by, java.util.Collection<ServerPlayerEntity> to, int n) {
        for (ServerPlayerEntity p : to) {
            add(p, n);
            p.sendMessage(Text.literal("+" + yen(n)).withColor(COLOUR).append(Text.literal("   " + yen(of(p))).withColor(0x8E887C)), true);
            by.sendFeedback(() -> Text.literal("Gave " + p.getName().getString() + " " + yen(n) + ": " + yen(of(p)) + " now"), true);
        }
        return to.size();
    }

    private static int worth(ItemStack s) {
        NbtCompound n = s.getOrDefault(DataComponentTypes.CUSTOM_DATA, NbtComponent.DEFAULT).copyNbt();
        return n.contains("yen") ? n.getInt("yen") : 50;
    }

    /** Notes that are in a slot all the same (from before, or given as a thing): into the pocket, where they belong. */
    private static void empty(ServerPlayerEntity p) {
        int got = 0;
        for (int i = 0; i < p.getInventory().size() + Kit.packSize(p); i++) {
            int slot = i < p.getInventory().size() ? i : Kit.PACK_BASE + i - p.getInventory().size();
            ItemStack s = slot < Kit.PACK_BASE ? p.getInventory().getStack(slot) : Kit.get(p, slot);
            if (!s.isOf(CASH)) continue;
            got += worth(s) * s.getCount();
            if (slot < Kit.PACK_BASE) p.getInventory().setStack(slot, ItemStack.EMPTY);
            else Kit.set(p, slot, ItemStack.EMPTY);
        }
        if (got == 0) return;
        add(p, got);
        p.sendMessage(Text.literal("+" + yen(got)).withColor(COLOUR).append(Text.literal("   " + yen(of(p))).withColor(0x8E887C)), true);
    }

    static String yen(long n) {
        return "¥" + String.format(java.util.Locale.ROOT, "%,d", n);
    }

    public static long of(ServerPlayerEntity p) {
        return Shop.of(p.getUuid()).cash;
    }

    public static void add(ServerPlayerEntity p, long n) {
        Shop.Profile f = Shop.of(p.getUuid());
        f.cash = Math.max(0, f.cash + n);
        Shop.save();
        Shop.send(p);
    }

    /** Taken off someone: how much there was to take. */
    static int take(ServerPlayerEntity p, int n) {
        int got = (int) Math.min(n, of(p));
        if (got <= 0) return 0;
        add(p, -got);
        p.sendMessage(Text.literal("-" + yen(got)).withColor(0xE2564A).append(Text.literal("   " + yen(of(p)) + " left").withColor(0x8E887C)), true);
        return got;
    }

    /** Handed over: as much of it as there is. */
    public static int pay(ServerPlayerEntity p, int n) {
        return take(p, n);
    }

    /** On the ground, in a few notes. */
    static void drop(ServerWorld w, Vec3d at, int n) {
        int notes = n <= 0 ? 0 : n < 100 ? 1 : n < 300 ? 2 : 3;
        for (int i = 0; i < notes; i++) {
            int part = n / (notes - i);
            n -= part;
            ItemStack s = new ItemStack(CASH);
            NbtCompound nbt = new NbtCompound();
            nbt.putInt("yen", part);
            s.set(DataComponentTypes.CUSTOM_DATA, NbtComponent.of(nbt));
            double a = w.random.nextDouble() * Math.PI * 2;
            w.spawnEntity(new ItemEntity(w, at.x, at.y, at.z, s, Math.cos(a) * 0.11, 0.2, Math.sin(a) * 0.11));
        }
    }

    private static void tick() {
        LYING.removeIf(i -> {
            if (i.isRemoved()) return true;
            if (i.getItemAge() < 14 || !(i.getWorld() instanceof ServerWorld w)) return false;
            for (ServerPlayerEntity p : w.getPlayers()) {
                if (p.isSpectator() || !p.isAlive() || p.squaredDistanceTo(i) > 1.6 * 1.6) continue;
                pocket(p, i);
                return true;
            }
            return false;
        });
    }

    /** Off the ground and into the pocket. */
    private static void pocket(ServerPlayerEntity p, ItemEntity i) {
        int n = worth(i.getStack());
        add(p, n);
        p.sendPickup(i, 1);
        p.getWorld().playSound(null, p.getBlockPos(), SoundEvents.ENTITY_ITEM_PICKUP, SoundCategory.PLAYERS, 0.35f, 1.5f);
        p.sendMessage(Text.literal("+" + yen(n)).withColor(COLOUR).append(Text.literal("   " + yen(of(p))).withColor(0x8E887C)), true);
        i.discard();
    }
}
