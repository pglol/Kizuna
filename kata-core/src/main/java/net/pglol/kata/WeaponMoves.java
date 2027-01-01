package net.pglol.kata;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import net.minecraft.entity.LivingEntity;
import net.minecraft.item.ItemStack;
import net.pglol.kata.api.Arms;
import net.pglol.kata.api.KataApi;

import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Collection;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

/**
 * How each kind of weapon fights: a whole set of moves of its own (kata_core/weapon_moves/NAME.json, or kata/weapon_moves/NAME.json in an
 * addon), named by a weapon category's "moves". With the weapon out they're the only moves there are, in the order they're written: nothing
 * is swapped in or out. The same file has its stance, its block and its finishers, all of them drawn from the poses in it (client ArmsForm).
 */
public final class WeaponMoves {
    private WeaponMoves() {}

    /** One kind's set. run: thrown off a sprint; launcher: with a jump. */
    public record Set(Fighting.Style style, JsonObject json, Fighting.Move run, Fighting.Move launcher) {
        public String id() {
            return style.id();
        }

        /** The move a press throws from a row (Fighting's; a back one is its front one: nobody turns their back with a weapon up). */
        public Fighting.Move pick(int row, boolean heavy, int step) {
            int[] q = style.starter()[front(row)];
            if (heavy && q[Fighting.HEAVY_SLOT] >= 0) return style.move(q[Fighting.HEAVY_SLOT]);
            int n = 0;
            for (int i = 0; i < Fighting.HEAVY_SLOT; i++) if (q[i] >= 0) n++;
            if (n == 0) return null;
            int want = Math.floorMod(step, n);
            for (int i = 0; i < Fighting.HEAVY_SLOT; i++) if (q[i] >= 0 && want-- == 0) return style.move(q[i]);
            return null;
        }
    }

    public static int front(int row) {
        return row == Fighting.BR ? Fighting.TR : row == Fighting.BL ? Fighting.TL : row;
    }

    private static final Map<String, Set> SETS = new LinkedHashMap<>();
    private static final Map<Fighting.Move, Set> OF = new HashMap<>();
    private static final java.util.Set<Fighting.Move> LOW = new java.util.HashSet<>();

    /** Every move of every set, read once as Fighting numbers its moves. */
    static List<Fighting.Move> load() {
        for (String n : new String[] {"blade", "bat", "heavy", "staff", "fists", "chain", "odachi", "nagamaki", "glaive"}) {
            try (var in = WeaponMoves.class.getResourceAsStream("/kata_core/weapon_moves/" + n + ".json")) {
                put(JsonParser.parseReader(new InputStreamReader(in, StandardCharsets.UTF_8)).getAsJsonObject());
            } catch (Exception e) {
                KataCore.LOG.error("Kata Core's own {} moves can't be read", n, e);
            }
        }
        try {
            for (KataApi.Found f : KataApi.all("weapon_moves")) {
                try {
                    put(f.json());
                } catch (Exception e) {
                    KataCore.LOG.error("Kata addon {}: bad weapon moves {}", f.mod(), f.name(), e);
                }
            }
        } catch (Throwable t) {
            KataCore.LOG.error("Couldn't look for addon weapon moves", t);
        }
        List<Fighting.Move> all = new ArrayList<>();
        for (Set s : SETS.values()) all.addAll(List.of(s.style.pool()));
        return all;
    }

    private static float num(JsonObject o, String k, float or) {
        return o.has(k) ? o.get(k).getAsFloat() : or;
    }

    private static boolean is(JsonObject o, String k) {
        return o.has(k) && o.get(k).getAsBoolean();
    }

    private static String str(JsonObject o, String k, String or) {
        return o.has(k) ? o.get(k).getAsString() : or;
    }

    private static void put(JsonObject o) {
        String id = o.get("id").getAsString();
        List<Fighting.Move> pool = new ArrayList<>();
        Fighting.Move run = null, up = null;
        for (JsonElement e : o.getAsJsonArray("moves")) {
            JsonObject m = e.getAsJsonObject();
            Fighting.Move v = new Fighting.Move(id + ":" + m.get("id").getAsString(), m.get("name").getAsString(), Fighting.Path.valueOf(m.get("path").getAsString().toUpperCase(Locale.ROOT)),
                str(m, "hand", "rear").equals("lead"), str(m, "kind", "light").equals("heavy"), str(m, "from", "front").equals("air") ? Fighting.From.AIR : Fighting.From.FRONT, false,
                m.get("contact").getAsFloat(), m.get("length").getAsFloat(), m.get("damage").getAsFloat(), num(m, "push", 0.3f), num(m, "lift", 0), 1, 0, false, is(m, "knockdown"), Fighting.Role.LINK);
            pool.add(v);
            if (is(m, "run")) run = v;
            if (is(m, "low")) LOW.add(v);
            if (up == null && v.path() == Fighting.Path.UPPER && !v.heavy() && v.from() != Fighting.From.AIR && !is(m, "run")) up = v;
        }
        Fighting.Style part = new Fighting.Style(id, o.get("name").getAsString(), str(o, "blurb", ""), Integer.parseInt(str(o, "color", "#D8403E").replace("#", ""), 16), pool.toArray(new Fighting.Move[0]), null);
        int[][] rows = new int[Fighting.ROWS][Fighting.SLOTS];
        JsonObject st = o.getAsJsonObject("starter");
        for (int q = 0; q < Fighting.ROWS; q++) {
            JsonArray a = st.getAsJsonArray(q == Fighting.AIR ? "air" : front(q) == Fighting.TR ? "top_right" : "top_left");
            for (int i = 0; i < Fighting.SLOTS; i++) {
                rows[q][i] = i >= a.size() || a.get(i).isJsonNull() ? -1 : part.index(a.get(i).getAsString());
                if (i < a.size() && !a.get(i).isJsonNull() && rows[q][i] < 0) throw new IllegalArgumentException("no move called " + a.get(i).getAsString());
            }
        }
        Set old = SETS.get(id), s = new Set(new Fighting.Style(id, part.name(), part.blurb(), part.color(), part.pool(), rows), o, run, up);
        if (old != null) for (Fighting.Move m : old.style.pool()) OF.remove(m);
        SETS.put(id, s);
        for (Fighting.Move m : pool) OF.put(m, s);
    }

    /** (Read with Fighting's own moves, so they're numbered the same everywhere.) */
    private static void ready() {
        if (Fighting.MOVES.length == 0) throw new IllegalStateException();
    }

    public static Collection<Set> all() {
        ready();
        return SETS.values();
    }

    public static Set named(String id) {
        ready();
        return id == null ? null : SETS.get(id);
    }

    /** The set a move belongs to, or null for one of the body's own. */
    public static Set of(Fighting.Move m) {
        return m == null ? null : OF.get(m);
    }

    /** One that goes for the legs. */
    public static boolean low(Fighting.Move m) {
        return LOW.contains(m);
    }

    /** What something's fought with, or null (not a weapon, or one that has no moves of its own). */
    public static Set of(ItemStack s) {
        Arms.Weapon w = Arms.of(s);
        return w == null ? null : named(w.moves());
    }

    /** What they've a weapon in their hand to fight with. */
    public static Set of(LivingEntity e) {
        return of(e.getMainHandStack());
    }

    /** Their finishers (see Finisher). */
    static List<Finisher.Kind> finishers() {
        List<Finisher.Kind> l = new ArrayList<>();
        for (Set s : all()) if (s.json.has("finishers")) for (JsonElement e : s.json.getAsJsonArray("finishers")) {
            JsonObject f = e.getAsJsonObject();
            JsonArray h = f.getAsJsonArray("hits");
            int[] hits = new int[h.size()];
            for (int i = 0; i < hits.length; i++) hits[i] = h.get(i).getAsInt();
            l.add(new Finisher.Kind(f.get("id").getAsString(), f.get("name").getAsString(), s.id(), is(f, "quick"), f.get("length").getAsInt(), hits, num(f, "gap", 1.4f), num(f, "pass_at", 0), num(f, "pass", 0),
                num(f, "along", 0.4f), num(f, "across", 0), num(f, "up", 0.4f), is(f, "crater")));
        }
        return l;
    }
}
