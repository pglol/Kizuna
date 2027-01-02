package net.pglol.katamod.client;

import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.minecraft.client.MinecraftClient;
import net.pglol.kata.client.Clock;
import net.pglol.katamod.Characters;
import net.pglol.katamod.wear.Persona;

/** The character creator, the wardrobe and the clothes shop (see Characters.Open and Characters.Act): opened when the server says so. */
final class CharacterScreens {
    private CharacterScreens() {}

    static void init() {
        ClientPlayNetworking.registerGlobalReceiver(Characters.Open.ID, (m, ctx) -> {
            if (!Clock.replaying()) open(ctx.client(), m);
        });
    }

    private static void open(MinecraftClient mc, Characters.Open m) {
        Persona p = m.persona().isEmpty() ? null : Characters.read(m.persona());
        if (p != null) p.having.clear(); // (the story's things aren't clothes of yours)
        switch (m.what()) {
            case "creator" -> mc.setScreen(new CharacterCreator(false, null, m.owned()));
            case "edit" -> {
                if (p != null) mc.setScreen(new CharacterCreator(true, p, m.owned()));
            }
            case "wardrobe", "shop" -> {
                boolean shop = m.what().equals("shop");
                if (p != null) mc.setScreen(new CharacterRail(shop, p, m.owned(), m.money()));
            }
            // (only if they're still in there)
            case "till" -> {
                if (p != null && mc.currentScreen instanceof CharacterRail r && r.shop()) r.heard(p, m.owned(), m.money());
            }
            default -> { }
        }
    }
}
