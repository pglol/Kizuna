package net.pglol.katamod;

import net.minecraft.server.MinecraftServer;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.sound.SoundCategory;
import net.minecraft.sound.SoundEvents;
import net.minecraft.text.Text;
import net.minecraft.util.WorldSavePath;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Vec3d;
import net.pglol.kata.KataCore;
import net.pglol.kata.api.KataApi;
import net.pglol.kata.api.KataApi.Mark;

import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

/**
 * What the town has for someone's focus: where the story wants them, the people in it worth finding, and eight
 * keepsakes, one of each family's, left where only someone who gets about on the roofs would come by them. Those aren't
 * there to see without it: focus near one, then go up and touch it while you still have it.
 */
final class TownFocus {
    private TownFocus() {}

    private static final int KIZUNA = 0xE0A64A, RED = 0xE2564A;

    /** A family's: what it is, where (settled onto whatever's there), and what's said of it. */
    private record Keepsake(String name, Vec3d at, String note) { }

    private static Keepsake[] keepsakes;

    private static Keepsake kept(String name, double x, int y, double z, String note) {
        // On top of whatever's there: the first place up from it with room.
        BlockPos at = BlockPos.ofFloored(x, y, z);
        for (int up = 0; up < 9; up++) {
            BlockPos b = at.up(up);
            if (!Town.w.getBlockState(b.down()).getCollisionShape(Town.w, b.down()).isEmpty() && Town.w.getBlockState(b).getCollisionShape(Town.w, b).isEmpty() && Town.w.getBlockState(b.up()).getCollisionShape(Town.w, b.up()).isEmpty()) {
                at = b;
                break;
            }
        }
        return new Keepsake(name, new Vec3d(at.getX() + 0.5, at.getY() + 0.6, at.getZ() + 0.5), note);
    }

    private static Keepsake[] keepsakes() {
        if (keepsakes == null) {
            keepsakes = new Keepsake[] {
                kept("Kurosawa seal", TownCity.x(1, 60), TownCity.stand(1, 1, 3), TownCity.z(30), "The council stamps things with this. Somebody left it on a roof."),
                kept("Hoshino abacus", TownCity.x(0, 43), TownCity.GLASS + 1, TownCity.z(43), "Kenta's grandfather's. It still counts right."),
                kept("Tachibana lens", TownCity.x(0, 60), TownCity.stand(0, 2, 3), TownCity.z(60), "Off a camera that isn't on Mio's map."),
                kept("Mori case file", TownCity.x(1, 61), Town.G + 1, TownCity.z(59), "Everyone's name is in it. Yours is the last."),
                kept("Onoda rivet", TownCity.x(1, 30), TownCity.stand(1, 0, 1), TownCity.z(15), "The first one off the line, Daiki says. He says that about all of them."),
                kept("Ishikawa manifest", TownCity.x(0, 82), TownCity.stand(0, 2, 4), TownCity.z(61), "Forty crates in. Thirty-one crates out."),
                kept("Fujimoto hairpin", Town.ox(1) + 20, Town.G + 15, Town.oz(1) + 12, "Real gold. Aya hasn't said she's lost it."),
                kept("Nakamura plumb line", TownCity.x(1, 4), TownCity.stand(1, 2, 0), TownCity.z(61), "Hangs straight even when the building doesn't.")};
            for (Keepsake k : keepsakes) KataCore.LOG.info("Keepsake {} at {}", k.name, k.at);
        }
        return keepsakes;
    }

    /** Which of them everyone has (a bit each). */
    private static final Map<UUID, Integer> HAVE = new HashMap<>();
    /** When each last focused (server ticks). */
    private static final Map<UUID, Integer> ASKED = new HashMap<>();
    /** How long after focusing you can still take hold of one. */
    private static final int HELD = 20 * 7;
    private static Path file;

    static void register() {
        KataApi.onFocus(TownFocus::sense);
        net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents.END_SERVER_TICK.register(TownFocus::tick);
    }

    static void open(MinecraftServer s) {
        HAVE.clear();
        ASKED.clear();
        keepsakes = null;
        file = s.getSavePath(WorldSavePath.ROOT).resolve("kata_core").resolve("keepsakes.txt");
        try {
            if (Files.exists(file)) for (String l : Files.readAllLines(file, StandardCharsets.UTF_8)) {
                String[] w = l.split(" ");
                if (w.length == 2) HAVE.put(UUID.fromString(w[0]), Integer.parseInt(w[1]));
            }
        } catch (Exception e) {
            KataCore.LOG.warn("Could not read keepsakes.txt", e);
        }
    }

    private static void save() {
        StringBuilder b = new StringBuilder();
        HAVE.forEach((id, n) -> b.append(id).append(' ').append(n).append('\n'));
        try {
            Files.createDirectories(file.getParent());
            Files.writeString(file, b, StandardCharsets.UTF_8);
        } catch (Exception e) {
            KataCore.LOG.error("Could not save keepsakes.txt", e);
        }
    }

    private static void sense(ServerPlayerEntity p, java.util.function.Consumer<Mark> out) {
        if (!Town.ready() || p.getWorld().getRegistryKey() != Town.WORLD) return;
        ASKED.put(p.getUuid(), p.server.getTicks());
        Vec3d next = TownStory.next(p);
        if (next != null) out.accept(new Mark(Mark.WAY, next, RED, "To school", "物語"));
        else out.accept(new Mark(Mark.WAY, new Vec3d(Town.ox(1) + 43, Town.G, Town.lz(2) - 2.5), KIZUNA, "The Budokan", "道場"));
        int have = HAVE.getOrDefault(p.getUuid(), 0);
        Keepsake[] all = keepsakes();
        for (int i = 0; i < all.length; i++)
            if ((have >> i & 1) == 0 && all[i].at.squaredDistanceTo(p.getPos()) < 42 * 42) out.accept(new Mark(Mark.HIDDEN, all[i].at, KIZUNA, all[i].name, "形見"));
        Townsfolk.known(p, out);
    }

    private static void tick(MinecraftServer s) {
        if (ASKED.isEmpty() || !Town.ready() || s.getTicks() % 2 != 0) return;
        ASKED.values().removeIf(at -> s.getTicks() - at > HELD);
        for (UUID id : ASKED.keySet()) {
            ServerPlayerEntity p = s.getPlayerManager().getPlayer(id);
            if (p == null || !p.isAlive() || p.isSpectator() || p.getWorld().getRegistryKey() != Town.WORLD) continue;
            Keepsake[] all = keepsakes();
            int have = HAVE.getOrDefault(id, 0);
            ServerPlayerEntity taken = null;
            for (int i = 0; i < all.length; i++) {
                if ((have >> i & 1) != 0 || all[i].at.squaredDistanceTo(p.getPos().add(0, 0.9, 0)) > 1.7 * 1.7) continue;
                have |= 1 << i;
                HAVE.put(id, have);
                save();
                Shop.add(p, 150);
                p.getServerWorld().playSound(null, p.getBlockPos(), SoundEvents.BLOCK_AMETHYST_CLUSTER_BREAK, SoundCategory.PLAYERS, 0.8f, 0.8f);
                int n = Integer.bitCount(have);
                taken = p;
                p.sendMessage(Text.literal(all[i].name).withColor(KIZUNA).append(Text.literal("  " + n + " of " + all.length).withColor(0x8E887C)), true);
                p.sendMessage(Text.literal("形見  ").withColor(RED).append(Text.literal(all[i].note).withColor(0xF2ECE0)), false);
            }
            // (gone from what they see, there and then)
            if (taken != null) net.pglol.kata.KataNet.sense(taken);
        }
    }
}
