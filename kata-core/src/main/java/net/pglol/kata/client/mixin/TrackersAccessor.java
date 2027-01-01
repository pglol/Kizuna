package net.pglol.kata.client.mixin;

import it.unimi.dsi.fastutil.ints.Int2ObjectMap;
import net.minecraft.server.world.ServerChunkLoadingManager;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

/** Who's told about whom (see net.pglol.kata.Around). */
@Mixin(ServerChunkLoadingManager.class)
public interface TrackersAccessor {
    @Accessor("entityTrackers")
    Int2ObjectMap<?> kata$trackers();
}
