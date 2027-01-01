package net.pglol.kata.api;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.registry.Registries;
import net.minecraft.registry.RegistryKeys;
import net.minecraft.registry.tag.TagKey;
import net.minecraft.util.Identifier;
import net.pglol.kata.KataCore;

import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Collection;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Weapons. An item becomes one by naming the category it belongs to; the category says everything else (how it's held, where it's
 * worn till it's drawn, how it comes out, how the body carries it), and a weapon says only what's different about it:
 *
 * <pre>kata/weapons/oni_club.json in an addon's jar:
 * {"item": "mymod:oni_club", "category": "heavy", "scale": 1.3,
 *  "hold": {"pos": [0, -2, 0], "rot": [0, 0, 0]},
 *  "worn": {"on": "back", "pos": [-4, 0, 3.4], "rot": [0, 0, 150]}}</pre>
 *
 * An addon's own categories are kata/weapon_categories/NAME.json, each on top of a "parent" (a subcategory changes what it needs to:
 * see kata_core/weapon_categories.json for all of them). The same from code: {@link #category} and {@link #weapon}.
 * Lengths are in model pixels, turns in degrees. The model's grip is its middle (8, 8, 8), the weapon standing up along y.
 * See docs/KATA_ADDONS.md.
 */
public final class Arms {
    private Arms() {}

    /** Where something is and how it's turned: x to the left of the body, y down, z behind it. */
    public record Spot(String on, float[] pos, float[] rot, float scale) { }

    /** How one that's been left somewhere is left: on top of something, leant on a wall, in a rack. (The item there has this pitch, and the yaw
     *  it faces; one that was only dropped has neither, and lies as it fell.) */
    public enum Left {
        TOP(10), LEAN(20), RACK(30);

        public final float pitch;

        Left(float pitch) {
            this.pitch = pitch;
        }

        public static Left of(net.minecraft.entity.ItemEntity e) {
            for (Left l : values()) if (Math.abs(e.getPitch() - l.pitch) < 2) return l;
            return null;
        }
    }

    /** The far half of something on a chain: its own model, hung from this far up the handle. */
    public record Tail(Identifier model, float[] at, float chain) { }

    /**
     * What a weapon is, its category's word for whatever it doesn't say. `stance`: how the body has it (shoulder, staff, blade, fists,
     * chain, or side). `found`: the sorts of place it's come across in the town (dojo, school, alley, park, harbour, works, night, forest,
     * station, roof), `often`: how often against the others. `moves`: the set it fights with (see WeaponMoves). `sheath`: the model of what it's kept in, if it is, which stays where it's worn while it's out. `both`: one in each hand. `seconds`: drawing it, `grab`: how far into that the hand has it.
     */
    public record Weapon(String category, String kind, List<String> families, float scale, Spot hold, Spot worn, String stance, boolean both, int hands, String draw, float seconds,
                         float grab, float damage, float reach, String sound, Tail tail, List<String> found, float often, String moves, Identifier sheath) {
        /** Of this category, or one under it. */
        public boolean is(String cat) {
            return families.contains(cat);
        }
    }

    private static final Map<String, JsonObject> CATEGORIES = new LinkedHashMap<>();
    private static final Map<String, Weapon> WEAPONS = new LinkedHashMap<>();
    private static boolean loaded;

    /** A category (id: "bat", or "mymod:scythe"), on top of its "parent". */
    public static void category(String id, JsonObject o) {
        load();
        CATEGORIES.put(id, o);
    }

    /** An item (or every item in a "#tag") made a weapon of a category; what: anything it has different, or null. */
    public static void weapon(String item, String category, JsonObject what) {
        load();
        put(item, category, what == null ? new JsonObject() : what);
    }

    public static Collection<String> categories() {
        load();
        return CATEGORIES.keySet();
    }

    /** What weapon this is, or null for anything that isn't one. */
    public static Weapon of(ItemStack s) {
        if (s == null || s.isEmpty()) return null;
        load();
        Weapon w = WEAPONS.get(id(s.getItem()));
        if (w != null) return w;
        for (var e : WEAPONS.entrySet())
            if (e.getKey().charAt(0) == '#' && s.isIn(TagKey.of(RegistryKeys.ITEM, Identifier.of(e.getKey().substring(1))))) return e.getValue();
        return null;
    }

    /** Every item that's a weapon by its own name (not by a tag), and what it is. */
    public static Map<String, Weapon> all() {
        load();
        return java.util.Collections.unmodifiableMap(WEAPONS);
    }

    /** The models of every loose half and every scabbard there is. */
    public static List<Identifier> tails() {
        load();
        return WEAPONS.values().stream().flatMap(w -> java.util.stream.Stream.of(w.tail == null ? null : w.tail.model(), w.sheath)).filter(java.util.Objects::nonNull).distinct().toList();
    }

    private static String id(Item i) {
        return Registries.ITEM.getId(i).toString();
    }

    private static synchronized void load() {
        if (loaded) return;
        loaded = true;
        try {
            for (var e : core("weapon_categories.json").entrySet()) if (e.getValue().isJsonObject()) CATEGORIES.put(e.getKey(), e.getValue().getAsJsonObject());
        } catch (Exception e) {
            throw new IllegalStateException("Kata Core's own weapon categories can't be read", e);
        }
        for (KataApi.Found f : KataApi.all("weapon_categories")) CATEGORIES.put(f.name(), f.json());
        try {
            for (JsonElement e : core("weapons.json").getAsJsonArray("weapons")) put(e.getAsJsonObject());
        } catch (Exception e) {
            throw new IllegalStateException("Kata Core's own weapons can't be read", e);
        }
        for (KataApi.Found f : KataApi.all("weapons")) {
            try {
                put(f.json());
            } catch (Exception e) {
                KataCore.LOG.error("Kata addon {}: bad weapon {}", f.mod(), f.name(), e);
            }
        }
    }

    private static JsonObject core(String name) throws Exception {
        try (var in = Arms.class.getResourceAsStream("/kata_core/" + name)) {
            return JsonParser.parseReader(new InputStreamReader(in, StandardCharsets.UTF_8)).getAsJsonObject();
        }
    }

    private static void put(JsonObject o) {
        put(o.get("item").getAsString(), o.get("category").getAsString(), o);
    }

    private static void put(String item, String category, JsonObject own) {
        List<String> line = new ArrayList<>();
        for (String c = category; c != null; ) {
            JsonObject o = CATEGORIES.get(c);
            if (o == null || line.contains(c)) throw new IllegalArgumentException("No weapon category called " + c + " (there's " + String.join(", ", CATEGORIES.keySet()) + ")");
            line.add(c);
            c = o.has("parent") ? o.get("parent").getAsString() : null;
        }
        JsonObject all = new JsonObject();
        for (int i = line.size() - 1; i >= 0; i--) over(all, CATEGORIES.get(line.get(i)));
        over(all, own);
        JsonObject t = all.has("tail") ? all.getAsJsonObject("tail") : null;
        WEAPONS.put(item, new Weapon(category, str(all, "name", category), List.copyOf(line), num(all, "scale", 1), spot(all, "hold"), spot(all, "worn"), str(all, "stance", "side"),
            all.has("both") && all.get("both").getAsBoolean(), (int) num(all, "hands", 1), str(all, "draw", "hip"), Math.max(0.05f, num(all, "seconds", 0.5f)),
            num(all, "grab", 0.45f), num(all, "damage", 1), num(all, "reach", 0), str(all, "sound", "minecraft:item.armor.equip_leather"),
            t == null ? null : new Tail(Identifier.of(t.get("model").getAsString()), three(t, "at"), num(t, "chain", 2)), words(all, "found"), num(all, "often", 1), str(all, "moves", null), all.has("sheath") ? Identifier.of(all.get("sheath").getAsString()) : null));
    }

    /** b's values over a's, part by part. */
    private static void over(JsonObject a, JsonObject b) {
        for (var e : b.entrySet()) {
            if (e.getValue().isJsonObject() && a.has(e.getKey()) && a.get(e.getKey()).isJsonObject()) {
                JsonObject both = a.getAsJsonObject(e.getKey()).deepCopy();
                over(both, e.getValue().getAsJsonObject());
                a.add(e.getKey(), both);
            } else a.add(e.getKey(), e.getValue().deepCopy());
        }
    }

    private static Spot spot(JsonObject o, String k) {
        JsonObject s = o.has(k) ? o.getAsJsonObject(k) : new JsonObject();
        return new Spot(str(s, "on", "none"), three(s, "pos"), three(s, "rot"), num(s, "scale", 1));
    }

    private static float[] three(JsonObject o, String k) {
        JsonArray a = o.has(k) ? o.getAsJsonArray(k) : null;
        return a == null ? new float[3] : new float[] {a.get(0).getAsFloat(), a.get(1).getAsFloat(), a.get(2).getAsFloat()};
    }

    private static String str(JsonObject o, String k, String or) {
        return o.has(k) ? o.get(k).getAsString() : or;
    }

    private static List<String> words(JsonObject o, String k) {
        List<String> l = new ArrayList<>();
        if (o.has(k)) for (JsonElement e : o.getAsJsonArray(k)) l.add(e.getAsString());
        return List.copyOf(l);
    }

    private static float num(JsonObject o, String k, float or) {
        return o.has(k) ? o.get(k).getAsFloat() : or;
    }

    /** What an arm hits with a weapon in that hand (the right, or either with one in each): how much harder, and how much further off. */
    public static float damage(net.minecraft.entity.LivingEntity e, boolean right) {
        Weapon w = of(e.getMainHandStack());
        return w == null || !right && !w.both ? 1 : w.damage;
    }

    public static float reach(net.minecraft.entity.LivingEntity e, boolean right) {
        Weapon w = of(e.getMainHandStack());
        return w == null || !right && !w.both ? 0 : w.reach;
    }
}
