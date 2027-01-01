package net.pglol.kata;

import net.fabricmc.fabric.api.itemgroup.v1.ItemGroupEvents;
import net.fabricmc.fabric.api.loot.v3.LootTableEvents;
import net.minecraft.item.Item;
import net.minecraft.item.ItemGroups;
import net.minecraft.loot.LootPool;
import net.minecraft.loot.condition.RandomChanceLootCondition;
import net.minecraft.loot.entry.ItemEntry;
import net.minecraft.registry.Registries;
import net.minecraft.registry.Registry;
import net.minecraft.util.Identifier;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Set;

/** Kata Core's own weapons (what each is and how it's held: kata_core/weapons.json, see api.Arms). */
public final class KataItems {
    private KataItems() {}

    static final String[] WEAPONS = {"bo_staff", "bat", "brass_knuckles", "bokken", "nunchucks", "kanabo", "nodachi", "nagamaki", "spear_nagamaki"};

    /** Those that turn up in chests: never made, never sold, only found (the town has its own ways, see kata's Finds). */
    private static final String[] OFTEN = {"bo_staff", "bat", "bokken", "nunchucks", "brass_knuckles"};
    private static final List<Item> LOOT = new ArrayList<>();
    private static final Set<String> CHESTS = Set.of("chests/village/village_weaponsmith", "chests/village/village_toolsmith", "chests/simple_dungeon", "chests/abandoned_mineshaft",
        "chests/pillager_outpost", "chests/shipwreck_supply", "chests/stronghold_corridor", "chests/woodland_mansion", "chests/jungle_temple", "chests/desert_pyramid");

    static void register() {
        LootTableEvents.MODIFY.register((key, table, source, reg) -> {
            if (!source.isBuiltin() || !key.getValue().getNamespace().equals("minecraft") || !CHESTS.contains(key.getValue().getPath())) return;
            LootPool.Builder pool = LootPool.builder().conditionally(RandomChanceLootCondition.builder(0.3f));
            for (Item i : LOOT) pool.with(ItemEntry.builder(i));
            table.pool(pool);
        });
        for (String n : WEAPONS) {
            Item i = Registry.register(Registries.ITEM, Identifier.of(KataCore.ID, n), new Item(new Item.Settings().maxCount(1)));
            if (Arrays.asList(OFTEN).contains(n)) LOOT.add(i);
            ItemGroupEvents.modifyEntriesEvent(ItemGroups.COMBAT).register(e -> e.add(i));
        }
    }
}
