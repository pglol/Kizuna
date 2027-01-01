package net.pglol.katamod;

import net.fabricmc.fabric.api.event.player.UseBlockCallback;
import net.fabricmc.fabric.api.networking.v1.ServerPlayConnectionEvents;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.registry.Registries;
import net.minecraft.registry.RegistryKey;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.sound.SoundCategory;
import net.minecraft.sound.SoundEvents;
import net.minecraft.text.Text;
import net.minecraft.util.ActionResult;
import net.minecraft.util.Hand;
import net.minecraft.util.Identifier;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Direction;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.World;
import net.pglol.katamod.wear.Garment;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

/**
 * Where clothes are bought and changed: any clothes rack (or the till by one: Sora Threads, in Hinata Mall) is the shop, and any wardrobe
 * is yours. What a screen may ask for is only what it was opened for, and only near where it was opened.
 */
final class Wardrobe {
    private Wardrobe() {}

    /** How far from it they can have wandered off (or been knocked), in blocks; and how far a till may be from the racks it's for. */
    private static final double NEAR = 8;
    private static final int TILL = 4;

    private record Visit(String what, RegistryKey<World> world, Vec3d at) { }

    private static final Map<UUID, Visit> IN = new HashMap<>();

    /** One of the screens is being opened for them, here. */
    static void opened(ServerPlayerEntity p, String what) {
        IN.put(p.getUuid(), new Visit(what, p.getWorld().getRegistryKey(), p.getPos()));
    }

    /** Whether that screen is what they have open; and clothes only where they opened it. */
    static boolean in(ServerPlayerEntity p, String what) {
        Visit v = IN.get(p.getUuid());
        if (v == null || !v.what.equals(what)) return false;
        if (what.equals("creator") || what.equals("edit")) return true; // (wherever they've been carried to since: it's a while's work)
        return p.isAlive() && v.world == p.getWorld().getRegistryKey() && p.getPos().squaredDistanceTo(v.at) < NEAR * NEAR;
    }

    static void left(ServerPlayerEntity p) {
        IN.remove(p.getUuid());
    }

    /** One of the city's blocks by its plain name (a mended one's the same thing), or "". */
    private static String name(World w, BlockPos at) {
        Identifier id = Registries.BLOCK.getId(w.getBlockState(at).getBlock());
        return id.getNamespace().equals(KataMod.ID) ? id.getPath().replaceAll("_m[0-9a-f]{5}$", "") : "";
    }

    /** Which screen this block opens, or null. */
    private static String opens(World w, BlockPos at) {
        switch (name(w, at)) {
            case "wardrobe" -> {
                return "wardrobe";
            }
            case "clothes_rack" -> {
                return "shop";
            }
            case "counter" -> {
                for (BlockPos q : BlockPos.iterate(at.add(-TILL, 0, -TILL), at.add(TILL, 0, TILL))) if (name(w, q).equals("clothes_rack")) return "shop";
                return null;
            }
            default -> {
                return null;
            }
        }
    }

    /** The same, through the top half of a wardrobe: it stands two high and only the lower half's there to be touched, so what's looked at is the wall behind. */
    private static String opens(World w, BlockPos at, Direction side) {
        String s = opens(w, at);
        if (s != null || side.getAxis().isVertical()) return s;
        BlockPos front = at.offset(side);
        return w.getBlockState(front).isAir() && name(w, front.down()).equals("wardrobe") ? "wardrobe" : null;
    }

    static void register() {
        ServerPlayConnectionEvents.DISCONNECT.register((h, server) -> IN.remove(h.player.getUuid()));
        net.pglol.kata.api.KataApi.onLook((st, w, at, p) -> {
            String s = p.hasVehicle() ? null : opens(w, at, p.getHorizontalFacing().getOpposite());
            return s == null ? null : s.equals("shop") ? "Look at the clothes" : "Get changed";
        });
        UseBlockCallback.EVENT.register((p, w, hand, hit) -> {
            if (hand != Hand.MAIN_HAND || p.isSpectator() || p.hasVehicle() || building(p)) return ActionResult.PASS;
            String s = opens(w, hit.getBlockPos(), hit.getSide());
            if (s == null) return ActionResult.PASS;
            if (p instanceof ServerPlayerEntity sp) {
                if (s.equals("wardrobe") && Characters.of(sp) != null) w.playSound(null, hit.getBlockPos(), SoundEvents.BLOCK_BAMBOO_WOOD_DOOR_OPEN, SoundCategory.BLOCKS, 0.5f, 0.9f);
                Characters.open(sp, s);
            }
            return ActionResult.SUCCESS;
        });
    }

    /** Putting a block down against it, not using it. */
    private static boolean building(PlayerEntity p) {
        return !p.getMainHandStack().isEmpty() && (p.isSneaking() || p.isCreative());
    }

    /** "id:colour", paid for out of what they carry, and theirs. */
    static void buy(ServerPlayerEntity p, Characters.Sheet s, String v) {
        if (s == null || !in(p, "shop")) return;
        Garment g = Characters.garment(v);
        if (g != null && g.price() > 0 && Characters.colour(v) >= 0 && !s.owned.contains(v)) {
            if (Money.of(p) < g.price()) p.sendMessage(Text.literal("That's " + Money.yen(g.price()) + ": you haven't got it"), true);
            else {
                Money.take(p, g.price());
                s.owned.add(v);
                Characters.kept(p);
            }
        }
        Characters.open(p, "till");
    }
}
