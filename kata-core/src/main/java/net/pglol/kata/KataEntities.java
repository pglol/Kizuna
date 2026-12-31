package net.pglol.kata;

import net.fabricmc.fabric.api.object.builder.v1.entity.FabricDefaultAttributeRegistry;
import net.minecraft.entity.EntityType;
import net.minecraft.entity.SpawnGroup;
import net.minecraft.registry.Registries;
import net.minecraft.registry.Registry;
import net.minecraft.util.Identifier;

/** Kata's own entities. */
public final class KataEntities {
    private KataEntities() {}

    public static EntityType<Dummy> DUMMY;
    /** A punching bag (see Bag): put there by whatever hangs it, never saved. */
    public static EntityType<Bag> BAG;

    static void init() {
        DUMMY = Registry.register(Registries.ENTITY_TYPE, Identifier.of(KataCore.ID, "dummy"),
            EntityType.Builder.create(Dummy::new, SpawnGroup.MISC).dimensions(0.6f, 1.8f).maxTrackingRange(10).build("dummy"));
        FabricDefaultAttributeRegistry.register(DUMMY, Dummy.attributes());
        BAG = Registry.register(Registries.ENTITY_TYPE, Identifier.of(KataCore.ID, "bag"),
            EntityType.Builder.<Bag>create(Bag::new, SpawnGroup.MISC).dimensions(0.6f, 1.2f).maxTrackingRange(4).disableSaving().disableSummon().build("bag"));
        FabricDefaultAttributeRegistry.register(BAG, Bag.attributes());
    }
}
