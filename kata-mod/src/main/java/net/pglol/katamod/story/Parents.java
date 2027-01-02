package net.pglol.katamod.story;

import net.pglol.katamod.wear.Garment;
import net.pglol.katamod.wear.Persona;
import net.pglol.katamod.wear.Rail;
import net.pglol.katamod.wear.Slot;

import java.util.List;
import java.util.Set;

/** Who a player's mother and father are to look at: theirs by the skin, the hair and the eyes, and the same two every time. */
public final class Parents {
    private Parents() {}

    private static final Set<String> TEXTURES = Set.of("straight", "wavy", "curly", "coily", "locs", "braids");

    public static Persona mum(Persona you) {
        return you == null ? null : one(you, "Mum", "girls", "boys", 2, 0.28f, 0);
    }

    public static Persona dad(Persona you) {
        return you == null ? null : one(you, "Dad", "boys", "girls", 3, 0.62f, 1);
    }

    /** Null if there's nothing on the rail for somebody grown up to wear. */
    private static Persona one(Persona you, String name, String their, String other, int build, float height, int which) {
        int seed = (you.name + you.hair).hashCode() * 31 + which * 7919;
        Persona p = new Persona();
        p.name = name;
        p.build = build;
        p.height = height;
        // One a shade lighter than the player and one a shade darker, or the same: either way round.
        int shade = (you.name.hashCode() & 1) == which ? 0 : (you.name.hashCode() & 2) == 0 ? 1 : -1;
        p.skin = Math.max(0, Math.min(Persona.SKINS.length - 1, you.skin + shade));
        p.face = Math.floorMod(seed >> 3, 4);
        p.eyes = you.eyes <= 6 && which == 0 ? you.eyes : Math.floorMod(seed >> 5, 2);
        p.brows = which;
        boolean natural = you.hairColour <= 6 || you.hairColour >= 10 && you.hairColour <= 12;
        p.hairColour = natural ? which == 0 ? you.hairColour : Math.min(you.hairColour <= 6 ? you.hairColour : 2, 3) : 2;
        // Hair that grows as theirs does, if there's any such.
        Rail.Hair own = Rail.hairOf(you.hair);
        String grows = own == null ? null : own.tags().stream().filter(TEXTURES::contains).findFirst().orElse(null);
        List<Rail.Hair> all = Rail.hairs().stream().filter(h -> h.tags().contains(their)).toList(), like = all.stream().filter(h -> grows != null && h.tags().contains(grows)).toList();
        List<Rail.Hair> from = like.isEmpty() ? all : like;
        if (!from.isEmpty()) p.hair = from.get(Math.floorMod(seed >> 7, from.size())).id();
        for (Slot s : new Slot[] {Slot.SOCKS, Slot.BOTTOM, Slot.TOP, Slot.SHOES, Slot.OUTER}) {
            Garment g = pick(s, other, seed + s.ordinal() * 977);
            if (g == null && (s == Slot.TOP || s == Slot.BOTTOM)) return null;
            if (g == null || s == Slot.OUTER && which == 1) continue;
            p.wear(g.id(), Math.floorMod(seed >> 11, Math.max(1, g.colours().size())));
        }
        return p;
    }

    /** What somebody'd have on to move house in: home things first, then the street's, then work's. */
    private static Garment pick(Slot s, String other, int seed) {
        for (String kind : new String[] {"home", "street", "work"}) {
            List<Garment> all = Rail.all(s).stream().filter(g -> g.tags().contains(kind) && !g.tags().contains(other)
                && !g.tags().contains("school") && !g.tags().contains("sport") && !g.tags().contains("night") && !g.tags().contains("formal")).toList();
            if (!all.isEmpty()) return all.get(Math.floorMod(seed, all.size()));
        }
        return null;
    }
}
