package net.pglol.katamod.wear;

import java.util.List;
import java.util.Set;

/**
 * Something to wear. id: lower_case, never changed once it's out (it's what's saved). price: yen in the mall (0: not sold). tags say
 * who wears it and what for, and it's what the town's people are dressed by; use these words: school, sport, work, formal, street,
 * home, traditional, outdoor, night; and summer, winter; and boys, girls where it's cut for one (neither: anybody's).
 */
public record Garment(String id, String name, Slot slot, int price, Set<String> tags, List<Colour> colours, Maker maker) {
    /** One way it comes: what it's called, and the colours the maker's given (c[0] the main one). */
    public record Colour(String name, int... c) { }

    public interface Maker {
        void make(Paint p, int[] c);
    }

    public int[] colour(int i) {
        return colours.get(Math.floorMod(i, colours.size())).c();
    }
}
