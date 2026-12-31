package net.pglol.kata.client.mixin;

import net.minecraft.entity.Entity;
import net.minecraft.util.math.Box;
import net.minecraft.util.shape.VoxelShape;
import net.minecraft.world.World;
import net.minecraft.world.WorldAccess;
import net.pglol.kata.Solids;
import net.pglol.kata.api.Solid;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;

import java.util.List;
import java.util.concurrent.CopyOnWriteArrayList;

/** A world keeps the solids in it, and counts them when it's asked whether there's room somewhere (see Solids). */
@Mixin(World.class)
public abstract class SolidWorldMixin implements WorldAccess, Solids.Here {
    @Unique private final List<Solid> kata$solids = new CopyOnWriteArrayList<>();
    @Unique private boolean kata$moving;

    @Override
    public List<Solid> kata$solids() {
        return kata$solids;
    }

    @Override
    public void kata$moving(boolean on) {
        kata$moving = on;
    }

    @Override
    public List<VoxelShape> getEntityCollisions(Entity who, Box b) {
        List<VoxelShape> was = WorldAccess.super.getEntityCollisions(who, b);
        return kata$moving || kata$solids.isEmpty() ? was : Solids.shapes((World) (Object) this, who, b, was);
    }
}
