package net.pglol.kata;

import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.fabricmc.fabric.api.networking.v1.ServerPlayConnectionEvents;
import net.minecraft.entity.Entity;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.util.math.Vec3d;
import net.pglol.kata.client.mixin.TrackerInvoker;
import net.pglol.kata.client.mixin.TrackersAccessor;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

/**
 * Whoever's just come (in, back up, or from far off) sees everybody there at once. Minecraft only tells them of somebody once the ground under
 * that one's been sent, and then doesn't look again till one of the two has moved a good way: people standing still weren't there for
 * them for seconds, though they were seen themselves. So it's looked at again, a few times a second, till it's all arrived.
 */
final class Around {
    private Around() {}

    private static final int EVERY = 3, FOR = 300;
    private static final double REACH = 96;

    private static final class Come {
        ServerPlayerEntity who;
        Object world;
        Vec3d at;
        int till;
    }

    private static final Map<UUID, Come> COME = new HashMap<>();

    static void register() {
        ServerPlayConnectionEvents.DISCONNECT.register((h, s) -> COME.remove(h.player.getUuid()));
        ServerTickEvents.END_SERVER_TICK.register(s -> {
            if (s.getTicks() % EVERY != 0) return;
            for (ServerPlayerEntity p : s.getPlayerManager().getPlayerList()) {
                Come c = COME.computeIfAbsent(p.getUuid(), k -> new Come());
                if (c.who != p || c.world != p.getWorld() || c.at.squaredDistanceTo(p.getPos()) > 32 * 32) c.till = s.getTicks() + FOR;
                c.who = p;
                c.world = p.getWorld();
                c.at = p.getPos();
                if (s.getTicks() > c.till) continue;
                var all = ((TrackersAccessor) p.getServerWorld().getChunkManager().chunkLoadingManager).kata$trackers();
                for (Entity e : p.getServerWorld().getOtherEntities(p, p.getBoundingBox().expand(REACH), e -> true))
                    if (all.get(e.getId()) instanceof TrackerInvoker t) t.kata$look(p);
            }
        });
    }
}
