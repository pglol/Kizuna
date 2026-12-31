package net.pglol.kata.api;

import net.minecraft.block.BlockState;

/** A line whose own block isn't drawn while it hangs free (something else draws it, moving): what one link of it looks like held still. */
public interface Hanging {
    BlockState still(BlockState s);
}
