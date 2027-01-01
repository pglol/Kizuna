package net.pglol.katamod.wear;

import java.util.ArrayList;
import java.util.Collection;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

/** Every garment there is, and every head of hair. Each file of them puts its own on here (see fill). */
public final class Rail {
    private Rail() {}

    /** Hair. tags: american, japanese (what it comes from), boys, girls (neither: anybody's), black, straight, wavy, curly, coily, locs, braids, short, long. */
    public record Hair(String id, String name, Set<String> tags, Cut cut) { }

    public interface Cut {
        /** root and tip: the colour it grows, and what its ends are dyed (the same, if they aren't). */
        void cut(Paint p, int root, int tip);
    }

    private static final Map<String, Garment> ALL = new LinkedHashMap<>();
    private static final Map<String, Hair> HAIR = new LinkedHashMap<>();
    private static boolean full;

    public static void add(String id, String name, Slot slot, int price, String tags, Garment.Maker m, Garment.Colour... colours) {
        if (ALL.put(id, new Garment(id, name, slot, price, Set.of(tags.trim().split("\\s+")), List.of(colours), m)) != null) throw new IllegalStateException("two of " + id);
    }

    public static void hair(String id, String name, String tags, Cut cut) {
        if (HAIR.put(id, new Hair(id, name, Set.of(tags.trim().split("\\s+")), cut)) != null) throw new IllegalStateException("two of " + id);
    }

    /** One way a garment comes. */
    public static Garment.Colour in(String name, int... c) {
        return new Garment.Colour(name, c);
    }

    private static synchronized void fill() {
        if (full) return;
        full = true;
        Hairs.hang();
        Coils.hang();
        School.hang();
        Street.hang();
        Town.hang();
        Extras.hang();
    }

    public static Garment of(String id) {
        fill();
        return ALL.get(id);
    }

    public static Collection<Garment> all() {
        fill();
        return ALL.values();
    }

    public static List<Garment> all(Slot s) {
        List<Garment> out = new ArrayList<>();
        for (Garment g : all()) if (g.slot() == s) out.add(g);
        return out;
    }

    public static Hair hairOf(String id) {
        fill();
        return HAIR.get(id);
    }

    public static Collection<Hair> hairs() {
        fill();
        return HAIR.values();
    }
}
