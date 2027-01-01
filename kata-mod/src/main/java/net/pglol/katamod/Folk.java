package net.pglol.katamod;

import net.pglol.katamod.wear.Persona;

/** The town's people in the town's clothes: who somebody is to look at, from their one number (see Kata Core's Looks). */
public final class Folk {
    private Folk() {}

    /** Always the same for the same look. Null: as Kata Core draws them. */
    public static Persona persona(int look) {
        return null;
    }
}
