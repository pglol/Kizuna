package net.pglol.katamod.wear;

import java.util.EnumMap;
import java.util.Map;

/** Who somebody is to look at: everything the creator asks, and what they have on. Nothing in it says how they fight. */
public final class Persona {
    /** The bodies there are. Shoulders, waist, hips, depth, arms, legs, against Alex's: all a little slimmer. */
    public static final String[] BUILDS = {"Slim", "Athletic", "Curved", "Sturdy"};
    public static final float[][] BUILD = {
        {0.90f, 0.86f, 0.90f, 0.90f, 0.90f, 0.91f}, {0.97f, 0.86f, 0.90f, 0.92f, 0.94f, 0.93f}, {0.88f, 0.80f, 0.94f, 0.90f, 0.86f, 0.93f}, {0.99f, 0.95f, 0.97f, 0.97f, 0.98f, 0.97f}};
    /** The shortest there is (a little under Minecraft's 1) and the tallest (an average man: they're still at school). */
    public static final float SHORTEST = 0.92f, TALLEST = 1.06f;

    public static final int[] SKINS = {0xF6DCC6, 0xEFC8A6, 0xE0AE84, 0xCB9468, 0xAE7650, 0x8E5B3B, 0x6E432B, 0x50301F};
    public static final String[] HAIR_COLOURS = {"Black", "Soft black", "Dark brown", "Brown", "Chestnut", "Honey", "Blond", "Platinum", "Silver", "White", "Auburn", "Red", "Blue black", "Navy", "Teal", "Plum", "Pink", "Ash"};
    public static final int[] HAIRS = {0x1A181D, 0x26221F, 0x3A2A21, 0x553827, 0x7A4A2E, 0xA9763F, 0xD9B566, 0xEBDCB4, 0xB9BDC6, 0xEDEDF0, 0x7A3324, 0xB0432E, 0x1C2233, 0x2D3C66, 0x2F7377, 0x573257, 0xD58BA4, 0x85807C};
    public static final int[] EYES = {0x3A2A20, 0x5B3A22, 0x8A5A2B, 0xB98A2E, 0x3E6B45, 0x3B6EA5, 0x5A6B7A, 0x7A3E8C, 0xB03A3A, 0x2A2A30};

    public String name = "";
    /** face: which eyes (Looks2D.EYES); eyes: their colour; mark: what else there is on it (Looks2D.MARKS). */
    public int build, skin = 1, face, eyes, brows, mouth;
    public int mark;
    /** 0 the shortest .. 1 the tallest. */
    public float height = 0.3f;
    public String hair = "";
    public int hairColour;
    /** A second colour in it (-1: none), and which parts have it (Dye.WAYS). */
    public int tip = -1, dye;
    /** What's on: "id:which colour". */
    public final Map<Slot, String> wearing = new EnumMap<>(Slot.class);
    /** What the story has them in for now, over what they have on there: seen on them, and no part of what they own, wear or pick from. */
    public final Map<Slot, String> having = new EnumMap<>(Slot.class);

    /** Somebody grown up: just how big they are (0: by their height, as anybody at school). */
    public transient float grown;

    public float size() {
        return grown > 0 ? grown : SHORTEST + (TALLEST - SHORTEST) * Math.max(0, Math.min(1, height));
    }

    public Persona wear(String id, int colour) {
        Garment g = Rail.of(id);
        if (g != null) wearing.put(g.slot(), id + ":" + colour);
        return this;
    }

    public Garment garment(Slot s) {
        return of(wearing.get(s));
    }

    private static Garment of(String v) {
        return v == null ? null : Rail.of(v.substring(0, v.indexOf(':') < 0 ? v.length() : v.indexOf(':')));
    }

    public int colour(Slot s) {
        return which(wearing.get(s));
    }

    private static int which(String v) {
        try {
            return v == null || v.indexOf(':') < 0 ? 0 : Integer.parseInt(v.substring(v.indexOf(':') + 1));
        } catch (NumberFormatException e) {
            return 0;
        }
    }

    /** As it's seen: what the story's put there, or what they're wearing. */
    private String seen(Slot s) {
        return having.getOrDefault(s, wearing.get(s));
    }

    private static int pick(int[] from, int i) {
        return from[Math.floorMod(i, from.length)];
    }

    /** Drawn: the body, the face, the hair, and everything on, in order. */
    public Paint paint() {
        int flesh = pick(SKINS, skin), dark = pick(HAIRS, hairColour);
        Paint p = new Paint(flesh, dark, 97L * hair.hashCode() + 31L * skin + 7L * hairColour + 5);
        for (Paint.Area a : Paint.Area.values()) p.wrap(a, Paint.UNDER, 0, 23, flesh);
        Looks2D.face(p, face, pick(EYES, eyes), brows, mouth, mark);
        Rail.Hair h = Rail.hairOf(hair);
        if (h != null) {
            h.cut().cut(p, dark, dark);
            if (tip >= 0) Dye.dye(p, dye, dark, pick(HAIRS, tip));
        }
        Looks2D.under(p);
        java.util.List<Box> socks = java.util.List.of(), bottom = java.util.List.of(), head = java.util.List.copyOf(p.boxes);
        for (Slot s : Slot.values()) {
            String v = seen(s);
            Garment g = of(v);
            if (g == null) continue;
            java.util.Set<Box> was = java.util.Collections.newSetFromMap(new java.util.IdentityHashMap<>());
            was.addAll(p.boxes);
            g.maker().make(p, g.colour(which(v)));
            java.util.List<Box> put = p.boxes.stream().filter(b -> !was.contains(b)).toList();
            switch (s) {
                case SOCKS -> socks = put;
                case BOTTOM -> {
                    bottom = put;
                    under(p, socks, put);
                }
                case TOP -> untuck(p, bottom, put);
                case SHOES -> {
                    if (of(seen(Slot.BOTTOM)) != null) Fit.shoes(p, of(seen(Slot.BOTTOM)), bottom, g, put);
                }
                case HEAD -> ties(p, head);
                default -> {
                }
            }
        }
        return p;
    }

    /** What held the hair that a hat's pressed away isn't left in the air: a tie, a band or a bead goes with the lock it was on. */
    private static void ties(Paint p, java.util.List<Box> head) {
        java.util.Set<Box> left = java.util.Collections.newSetFromMap(new java.util.IdentityHashMap<>());
        left.addAll(p.boxes);
        for (Box k : head) {
            if (k.hair || k.limb != Limb.HEAD || !left.contains(k)) continue;
            Box on = null;
            double least = 1e9;
            for (Box b : head) if (b.hair && b.limb == Limb.HEAD) {
                double x = Math.max(0, Math.abs(b.x + b.w / 2 - k.x - k.w / 2) - b.w / 2), y = Math.max(0, Math.abs(b.y + b.h / 2 - k.y - k.h / 2) - b.h / 2), z = Math.max(0, Math.abs(b.z + b.d / 2 - k.z - k.d / 2) - b.d / 2), d = x * x + y * y + z * z;
                if (d < least) {
                    least = d;
                    on = b;
                }
            }
            if (on != null && !left.contains(on)) p.boxes.removeIf(b -> b == k);
        }
    }

    /** Whoever made them: the part of the socks that's inside a trouser leg isn't there to come through it. */
    private static void under(Paint p, java.util.List<Box> socks, java.util.List<Box> legs) {
        for (Box k : socks) {
            float mid = k.y + k.h / 2;
            if (legs.stream().anyMatch(b -> b.limb == k.limb && b.w >= 4 && mid > b.y && mid < b.y + b.h)) p.boxes.removeIf(b -> b == k);
        }
    }

    /** And a belt isn't there to come through a top that hangs over it (a bib over the chest stays as it is). */
    private static void untuck(Paint p, java.util.List<Box> bottom, java.util.List<Box> top) {
        if (bottom.stream().anyMatch(b -> b.limb == Limb.CHEST)) return;
        if (top.stream().noneMatch(b -> b.limb == Limb.HIPS && b.w >= 7 && b.y + b.h >= 10.6)) return;
        for (Box k : bottom) if (k.limb == Limb.HIPS && k.y < 10.6 && k.y + k.h < 12.6) p.boxes.removeIf(b -> b == k);
    }
}
