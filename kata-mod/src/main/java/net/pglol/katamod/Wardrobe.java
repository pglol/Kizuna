package net.pglol.katamod;

import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.text.Text;
import net.pglol.katamod.wear.Garment;

/** Where clothes are bought and changed: the mall's shop, and the wardrobe at home. */
final class Wardrobe {
    private Wardrobe() {}

    static void register() {
    }

    /** "id:colour", paid for out of what they carry, and theirs. */
    static void buy(ServerPlayerEntity p, Characters.Sheet s, String v) {
        Garment g = Characters.garment(v);
        if (s == null || g == null || g.price() <= 0 || s.owned.contains(v)) return;
        int c = v.indexOf(':');
        int n = c < 0 ? -1 : v.substring(c + 1).matches("\\d{1,2}") ? Integer.parseInt(v.substring(c + 1)) : -1;
        if (n < 0 || n >= g.colours().size()) return;
        if (Money.of(p) < g.price()) {
            p.sendMessage(Text.literal("That's " + Money.yen(g.price()) + ": you haven't got it"), true);
            return;
        }
        Money.take(p, g.price());
        s.owned.add(v);
        Characters.changed(p);
        Characters.open(p, "shop");
    }
}
