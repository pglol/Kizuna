package net.pglol.kata.client;

import com.google.gson.GsonBuilder;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.client.MinecraftClient;
import net.minecraft.entity.Entity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.util.math.MathHelper;
import net.pglol.kata.KataNet;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.Map;

/**
 * How a fighter looks doing it, picked by the player part by part and mixed as they like; nothing to do with the style
 * they fight in or the moves in their deck. (How they stand is not in it: that's the style's own, see Fight.stanceForm.) What each one looks like is StyleForm's (the body), Trails' and HitFx's (the
 * light). Kept in config/kizuna/kata_look.json, and told to everyone.
 */
public final class Look {
    private Look() {
    }

    public static final int DODGE = 0, TRAIL = 1, IMPACT = 2, RUN = 3, AURA = 4, TINT = 5, PARTS = 6;
    public static final int CLASSIC = 0, BRAWLER = 1, WHIRLWIND = 2, HEAVENLY = 3, KINDS = 4;
    /** Only for the dodge: gone from sight, and back off the line. */
    public static final int VANISH = 4;

    /** The runs: arms swept back behind, or scrappy, the run of someone never shown how. */
    public static final int SWEPT = 0, SCRAPPY = 1;
    private static final String[] RUNS = {"Swept back", "Scrappy"};

    static final String[] PART = {"Dodge", "Trail", "Impact", "Run", "Aura", "Soul colour"}, KIND = {"Classic", "Brawler", "Whirlwind", "Heavenly", "Vanish"};
    private static final String[] KEY = {"dodge", "trail", "impact", "run", "aura", "aura colour"};
    static final String[][] ABOUT = {
        {"A slip, a duck, a lean", "Dropped low and rolled under it", "Twirled off its line", "Laid right back, or skipped aside", "Slip a strike and you're gone"},
        {"A thin pale ribbon, on the big ones", "A short hot streak", "Long strands of wind", "One wide golden cut"},
        {"A ring and sharp lines", "A jagged star", "A spiral", "One long slash"},
        {"Arms swept back behind you", "Never taught: heavy feet, arms all over"},
        {"Flame off every part of you", "Water, held close and rolling", "Black, reaching, bright at the edge", "Embers under the skin", "Lightning over you, looking for somewhere to go",
            "Heavy and dark, and everything near you falls into it", "Whatever comes at you goes half the way, and half again", "A great current wound round you, that goes where you strike", "It swells, and lets go, and there's always more", "A voice: it goes through all of you, and shakes the air", "No end of small things, and one mind", "Strength, more than a body's for, and all of it lands"},
        {"Your soul: gold", "Your soul: azure", "Your soul: crimson", "Your soul: jade", "Your soul: violet", "Your soul: rose", "Your soul: ember", "Your soul: pearl", "Your soul: aqua", "Your soul: venom", "Your soul: midnight", "Your soul: ink"}};

    private static final int[] mine = new int[PARTS];
    private static final Map<Integer, Integer> OTHERS = new HashMap<>();
    private static boolean loaded;

    /** What someone picked for a part (anything that can't pick: a sparring partner brawls, the rest are classic). */
    public static int of(Entity e, int part) {
        if (e instanceof net.pglol.kata.Dummy) return BRAWLER;
        if (!(e instanceof PlayerEntity)) return CLASSIC;
        var me = MinecraftClient.getInstance().player;
        if (me != null && me.getId() == e.getId()) return mine(part);
        int all = OTHERS.getOrDefault(e.getId(), 0), k = all >> (part + 2) * 3 & 7; // (the lowest six bits were a stance and a way of striking once: those are the style's and the move's own)
        if (part >= AURA) k |= (all >> 24 + part - AURA & 1) << 3; // (there are more than eight of these: the rest of it's kept above)
        return k < kinds(part) ? k : CLASSIC;
    }

    /** How many there are to pick from for a part. */
    public static int kinds(int part) {
        return part == AURA ? Spirit.FORMS.length : part == TINT ? Spirit.COLOURS.length : part == RUN ? RUNS.length : part == DODGE ? KINDS + 1 : KINDS;
    }

    public static String name(int part, int kind) {
        return part == AURA ? Spirit.FORMS[kind] : part == TINT ? Spirit.COLOURS[kind] : part == RUN ? RUNS[kind] : KIND[kind];
    }

    public static int mine(int part) {
        load();
        return mine[part];
    }

    /** Pick one (part -1: all of them at once). */
    public static void pick(int part, int kind) {
        load();
        for (int i = 0; i < PARTS; i++) if (part < 0 && i < RUN || part == i) mine[i] = MathHelper.clamp(kind, 0, kinds(i) - 1);
        save();
        send();
    }

    static void heard(int entity, int packed) {
        if (OTHERS.size() > 512) OTHERS.clear();
        OTHERS.put(entity, packed);
    }

    static void send() {
        load();
        int packed = 0;
        for (int i = 0; i < PARTS; i++) packed |= (mine[i] & 7) << (i + 2) * 3 | (i >= AURA ? mine[i] >> 3 << 24 + i - AURA : 0);
        Fight.send(KataNet.LOOK, packed, 0);
    }

    private static Path file() {
        return FabricLoader.getInstance().getConfigDir().resolve("kizuna").resolve("kata_look.json");
    }

    static void reread() {
        loaded = false;
        send();
    }

    private static void load() {
        if (loaded) return;
        loaded = true;
        try {
            if (!Files.exists(file())) return;
            var o = com.google.gson.JsonParser.parseString(Files.readString(file())).getAsJsonObject();
            for (int i = 0; i < PARTS; i++) {
                String k = o.has(KEY[i]) ? o.get(KEY[i]).getAsString() : "";
                mine[i] = CLASSIC;
                for (int n = 0; n < kinds(i); n++) if (name(i, n).equalsIgnoreCase(k)) mine[i] = n;
            }
            for (int n = 0; n < Frames.LOOKS.length; n++) if (o.has("frames") && Frames.LOOKS[n].equalsIgnoreCase(o.get("frames").getAsString())) Frames.look = n;
        } catch (Exception ignored) { // (unreadable: as it was)
        }
    }

    /** Which drawing a big blow lands as (only on your own screen). */
    static void frames(int look) {
        load();
        Frames.look = look;
        save();
    }

    private static void save() {
        try {
            Map<String, String> o = new LinkedHashMap<>();
            for (int i = 0; i < PARTS; i++) o.put(KEY[i], name(i, mine[i]).toLowerCase());
            o.put("frames", Frames.LOOKS[Frames.look]);
            Files.createDirectories(file().getParent());
            Files.writeString(file(), new GsonBuilder().setPrettyPrinting().create().toJson(o));
        } catch (Exception ignored) {
        }
    }
}
