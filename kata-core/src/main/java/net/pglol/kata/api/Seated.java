package net.pglol.kata.api;

import net.minecraft.entity.Entity;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.World;

/** Whatever holds a sat body (an entity it rides): on one of these it sits the way the seat asks, and doesn't fight. */
public interface Seated {
    int CHAIR = 0, BENCH = 1, SOFA = 2, STOOL = 3, FLOOR = 4, RIDER = 5, DESK = 6, BED = 7, TOILET = 8, ARMS = 9, LOW = 10, WHEEL = 11;

    interface Kinds {
        int of(World w, BlockPos at);
    }

    /** What kind of seat a block is (whoever makes the seats says). */
    Kinds[] KINDS = {(w, at) -> CHAIR};

    static int kind(Entity sat) {
        Entity v = sat.getVehicle();
        BlockPos at = v instanceof Seated ? v.getBlockPos() : sat.getBlockPos();
        return KINDS[0].of(sat.getWorld(), at);
    }

    static boolean on(Entity e) {
        return e != null && e.getVehicle() instanceof Seated;
    }
}
