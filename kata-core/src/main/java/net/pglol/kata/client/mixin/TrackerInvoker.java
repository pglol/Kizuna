package net.pglol.kata.client.mixin;

import net.minecraft.server.network.ServerPlayerEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Invoker;

/** One of them looked at again for somebody (see net.pglol.kata.Around). */
@Mixin(targets = "net.minecraft.server.world.ServerChunkLoadingManager$EntityTracker")
public interface TrackerInvoker {
    @Invoker("updateTrackedStatus")
    void kata$look(ServerPlayerEntity p);

    @Invoker("stopTracking")
    void kata$drop(ServerPlayerEntity p);
}
