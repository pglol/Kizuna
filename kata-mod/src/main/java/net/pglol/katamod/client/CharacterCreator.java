package net.pglol.katamod.client;

import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.minecraft.client.MinecraftClient;
import net.minecraft.sound.SoundEvents;
import net.minecraft.util.math.MathHelper;
import net.pglol.katamod.Characters;
import net.pglol.katamod.wear.Dye;
import net.pglol.katamod.wear.Garment;
import net.pglol.katamod.wear.Looks2D;
import net.pglol.katamod.wear.Persona;
import net.pglol.katamod.wear.Rail;
import net.pglol.katamod.wear.Slot;
import org.lwjgl.glfw.GLFW;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Random;
import java.util.Set;
import java.util.stream.IntStream;

/**
 * Making a character, or changing the one you are: body, face, hair, clothes, and a last look before you begin. Starts from somebody
 * made up at random, so there's never a blank to look at. Escape asks before it throws anything away.
 */
final class CharacterCreator extends CharacterUi {
    private static final String[] SEALS = {"体", "顔", "髪", "服", "結"}, NAMES = {"BODY", "FACE", "HAIR", "CLOTHES", "READY"};
    private static final int BODY = 0, FACE = 1, HAIR = 2, CLOTHES = 3, READY = 4;
    private static final String[] SKIN_NAMES = {"Fair", "Light", "Warm", "Tan", "Bronze", "Brown", "Deep", "Dark"};
    private static final String[] EYE_COLOURS = {"Dark brown", "Brown", "Hazel", "Amber", "Green", "Blue", "Grey", "Violet", "Red", "Black"};
    /** What the hair can be narrowed to: what it's called, and the tag that says so. */
    private static final String[][] FILTERS = {{"All", ""}, {"Boys", "boys"}, {"Girls", "girls"}, {"Black hair", "black"}, {"Spiky", "spiky"}, {"Short", "short"}, {"Long", "long"}};
    /** How tall somebody is who's drawn at Minecraft's own size. */
    private static final float MIDDLING = 168.5f;
    private static final int LONGEST = 24;

    private final boolean edit;
    private final Set<String> owned;
    private final String began;
    private final Random r = new Random();
    /** What there is to put on here, by where it goes: what a new character may start in, or what this one has. */
    private final Map<Slot, List<Garment>> rail = new LinkedHashMap<>();
    private final Map<String, List<Integer>> comes = new java.util.HashMap<>();
    private int page, going = -1;
    private long wentAt = System.nanoTime();
    private boolean touched, typing, sent;
    private int caret, filter;
    /** On the hair page: the colours, not the styles. */
    private boolean dyeing;
    private Slot slot = Slot.TOP;
    private long wrongAt;

    CharacterCreator(boolean edit, Persona start, List<String> owned) {
        super(edit ? "Change your character" : "New character");
        this.edit = edit;
        this.owned = Set.copyOf(owned);
        for (Slot s : RAIL) for (Garment g : Rail.all(s)) {
            List<Integer> which = new ArrayList<>();
            for (int i = 0; i < g.colours().size(); i++) if (edit ? this.owned.contains(g.id() + ":" + i) : Characters.starter(g)) which.add(i);
            if (which.isEmpty()) continue;
            rail.computeIfAbsent(s, k -> new ArrayList<>()).add(g);
            comes.put(g.id(), which);
        }
        if (edit && start != null) shown = start;
        else anybody();
        began = json(shown);
        caret = shown.name.length();
        if (!rail.containsKey(slot) && !rail.isEmpty()) slot = rail.keySet().iterator().next();
        seal(SEALS[0]);
    }

    @Override
    protected void init() {
        changed();
    }

    private void alter() {
        touched = true;
        changed();
    }

    // ---- made up ----

    private void anybody() {
        shown.build = r.nextInt(Persona.BUILDS.length);
        shown.skin = r.nextInt(Persona.SKINS.length);
        shown.height = 0.1f + 0.6f * r.nextFloat();
        anyFace();
        anyHair();
        anyClothes();
    }

    private void anyFace() {
        shown.face = r.nextInt(Looks2D.EYES.length);
        shown.eyes = r.nextInt(r.nextInt(4) == 0 ? Persona.EYES.length : Math.min(8, Persona.EYES.length));
        shown.brows = r.nextInt(Looks2D.BROWS.length);
        shown.mouth = r.nextInt(Looks2D.MOUTHS.length);
        shown.mark = r.nextInt(3) == 0 ? r.nextInt(Looks2D.MARKS.length) : 0;
    }

    private void anyHair() {
        List<Rail.Hair> all = hairs();
        if (all.isEmpty()) all = new ArrayList<>(Rail.hairs());
        if (!all.isEmpty()) shown.hair = all.get(r.nextInt(all.size())).id();
        // (mostly the colours people are born with)
        shown.hairColour = r.nextInt(r.nextInt(5) == 0 ? Persona.HAIRS.length : Math.min(7, Persona.HAIRS.length));
        shown.dye = r.nextInt(6) == 0 ? 1 + r.nextInt(Dye.WAYS.length - 1) : 0;
        shown.tip = shown.dye == 0 ? -1 : (shown.hairColour + 1 + r.nextInt(Persona.HAIRS.length - 1)) % Persona.HAIRS.length;
    }

    private void anyClothes() {
        shown.wearing.clear();
        for (var e : rail.entrySet()) {
            float chance = switch (e.getKey()) {
                case TOP, BOTTOM, SHOES -> 1;
                case SOCKS -> 0.8f;
                case OUTER -> 0.3f;
                default -> 0.12f;
            };
            if (r.nextFloat() >= chance) continue;
            Garment g = e.getValue().get(r.nextInt(e.getValue().size()));
            List<Integer> in = comes.get(g.id());
            shown.wear(g.id(), in.get(r.nextInt(in.size())));
        }
    }

    // ---- from page to page ----

    private void go(int p) {
        p = MathHelper.clamp(p, 0, READY);
        if (p == page || going >= 0) return;
        typing = false;
        going = p;
        wentAt = System.nanoTime();
        sound(SoundEvents.BLOCK_BAMBOO_WOOD_BUTTON_CLICK_ON, 0.5f, 1.3f);
        seal(SEALS[p]);
        face(p == FACE ? 12 : p == HAIR ? 30 : p == READY ? 14 : 26);
    }

    @Override
    void enter() {
        if (typing) typing = false;
        else if (page < READY) go(page + 1);
        else begin();
    }

    @Override
    void leave() {
        if (edit ? json(shown).equals(began) : !touched) close();
        else ask(edit ? "Leave it as it was?" : "Leave without them?", edit ? "What you've changed won't be kept." : "This character won't be kept.", "Leave", this::close);
    }

    private boolean named() {
        return !shown.name.trim().isEmpty();
    }

    private void begin() {
        if (sent) return;
        if (!named()) {
            wrongAt = System.nanoTime();
            go(BODY);
            typing = true;
            caret = shown.name.length();
            return;
        }
        sent = true;
        shown.name = shown.name.trim();
        ClientPlayNetworking.send(new Characters.Act(edit ? "edit" : "make", Characters.json(shown)));
        sound(SoundEvents.BLOCK_BELL_USE, 0.5f, 0.8f);
        close();
    }

    // ---- the camera ----

    private void look() {
        switch (going >= 0 ? going : page) {
            case FACE -> aim(1.6f, 0.8f);
            case HAIR -> aim(1.5f, 0.62f);
            case CLOTHES -> {
                switch (slot) {
                    case HEAD, EYES, EARS -> aim(1.62f, 0.8f);
                    case NECK -> aim(1.4f, 0.66f);
                    case TOP, OUTER, BAG, HANDS -> aim(1.16f, 0.5f);
                    case BOTTOM -> aim(0.66f, 0.5f);
                    default -> aim(0.36f, 0.62f);
                }
            }
            default -> aim(1.08f, 0.345f);
        }
    }

    // ---- drawn ----

    @Override
    void stage() {
        look();
        float tall = glide("tall", page == BODY && going < 0 ? 1 : 0, 9);
        int mid = panelX / 2 + 6;
        if (tall > 0.02f) { // how tall, against a rule beside them
            float keep = fade;
            fade *= tall;
            int x = Math.max(8, mid - Math.round(H * 0.25f)), foot = Math.round(highAt(0)), head = Math.round(highAt(1.88f * glide("size2", shown.size(), 10)));
            box(x, head, 1, foot - head, PAPER, 0.28f);
            for (int cm = 0; cm <= 200; cm += 10) {
                int y = Math.round(highAt(1.88f * cm / MIDDLING));
                if (y >= head) box(x - (cm % 50 == 0 ? 5 : 3), y, cm % 50 == 0 ? 5 : 3, 1, PAPER, 0.28f);
            }
            box(x - 5, head, mid - x - 4, 1, RED, 0.75f);
            text(height() + " cm", x + 4, head - 9, TEXT, PAPER, 1);
            fade = keep;
        }
        float last = glide("last", page == READY && going < 0 ? 1 : 0, 9);
        if (last < 0.98f) middle("DRAG TO TURN    WHEEL TO ZOOM", mid, H - 13, SMALL * 0.9f, DIM, 1 - last);
    }

    private int height() {
        return Math.round(MIDDLING * shown.size());
    }

    private static String tallness(float h) {
        return h < 0.15f ? "A little short" : h < 0.4f ? "About average" : h < 0.65f ? "Tall" : h < 0.9f ? "Very tall" : "As tall as they come";
    }

    @Override
    void panel() {
        // One page goes, then the next comes in from its side.
        float t = since(wentAt);
        if (going >= 0 && t > 0.1f) {
            page = going;
            going = -1;
            wentAt = System.nanoTime();
            t = 0;
            top("page");
        }
        int x = panelX + 30, w = panelW - 30 - 16, top = 56, foot = H - 36;
        boolean on = live;
        tabs(x, 10, w);
        float keep = fade, a = going >= 0 ? 1 - ease(t / 0.1f) : ease(t / 0.3f);
        fade *= a;
        live = on && going < 0;
        c.getMatrices().push();
        c.getMatrices().translate(going >= 0 ? -8 * (1 - a) : 18 * (1 - a), 0, 0);
        switch (page) {
            case BODY -> body(x, top, w, foot - top);
            case FACE -> looks(x, top, w, foot - top);
            case HAIR -> hair(x, top, w, foot - top);
            case CLOTHES -> clothes(x, top, w, foot - top);
            default -> ready(x, top, w, foot - top);
        }
        c.getMatrices().pop();
        fade = keep;
        live = on;
        feet(x - 8, H - 28, w + 8);
    }

    private void tabs(int x, int y, int w) {
        int n = SEALS.length, gap = (w - 24) / (n - 1), at = going >= 0 ? going : page;
        box(x + 12, y + 11, gap * (n - 1), 1, PAPER, 0.12f);
        box(x + 12, y + 11, Math.round(gap * glide("way", at, 10)), 1, RED, 0.9f);
        for (int i = 0; i < n; i++) {
            int p = i, bx = x + i * gap;
            boolean on = hot("tab" + i, bx - 2, y - 2, 28, 36, () -> go(p));
            float v = glide("tab" + i, on ? 1 : 0, 14), s = glide("tabs" + i, i == at ? 1 : 0, 14);
            int lift = Math.round(2 * v);
            box(bx, y - lift, 23, 23, INK, 1);
            box(bx, y - lift, 23, 23, PAPER, 0.06f + 0.06f * v);
            box(bx, y - lift, 23, 23, RED, s);
            edge(bx, y - lift, 23, 23, i < at ? RED : PAPER, (i < at ? 0.8f : 0.3f) + 0.3f * v);
            middle(SEALS[i], bx + 11.5f, y + 4.5f - lift, 1.75f, i == at || v > 0.5f ? PAPER : SOFT, 1);
            middle(NAMES[i], bx + 11.5f, y + 28, SMALL, i == at ? PAPER : DIM, 1);
            if (chosen("tab" + i)) edge(bx - 2, y - 2, 27, 27, GOLD, 1);
        }
    }

    private void feet(int x, int y, int w) {
        int at = going >= 0 ? going : page, bw = Math.min(92, (w - 12) / 3);
        if (at == 0) button("back", x, y, bw, 20, edit ? "Cancel" : "Leave", PLAIN, true, this::leave);
        else button("back", x, y, bw, 20, "Back", PLAIN, true, () -> go(page - 1));
        String[] any = {edit ? "Random build" : "Random person", "Random face", "Random hair", "Random clothes"};
        if (at < READY) button("any", x + (w - bw) / 2, y, bw, 20, any[at], PLAIN, at != CLOTHES || !rail.isEmpty(), this::any);
        if (at < READY) button("next", x + w - bw, y, bw, 20, "Next", MAIN, true, () -> go(page + 1));
        else button("next", x + bw + 8, y, w - bw - 8, 20, edit ? "Keep the changes" : "Begin", MAIN, !sent, this::begin);
    }

    private void any() {
        switch (page) {
            case BODY -> {
                if (edit) {
                    shown.build = r.nextInt(Persona.BUILDS.length);
                    shown.skin = r.nextInt(Persona.SKINS.length);
                    shown.height = r.nextFloat();
                } else {
                    filter = 0;
                    anybody();
                }
            }
            case FACE -> anyFace();
            case HAIR -> anyHair();
            default -> anyClothes();
        }
        alter();
    }

    // ---- the pages ----

    private void body(int x, int y, int w, int h) {
        int top = scroll("page", x - 6, y, w + 10, h), at = top + 2;
        // What they're called.
        float wrong = Math.max(0, 1 - since(wrongAt) / 1.6f);
        at = head(x, at, w, "NAME", shown.name.length() > LONGEST - 6 ? shown.name.length() + " of " + LONGEST : null);
        boolean over = hot("name", x, at, w, 19, () -> {
            typing = true;
            caret = shown.name.length();
        });
        float v = glide("namev", over || typing ? 1 : 0, 14);
        int shake = Math.round(3 * wrong * MathHelper.sin(wrong * 40));
        box(x + shake, at, w, 19, PAPER, 0.06f + 0.05f * v);
        box(x + shake, at + 18, w, 1, wrong > 0 ? RED : typing ? GOLD : PAPER, typing || wrong > 0 ? 1 : 0.25f + 0.4f * v);
        if (chosen("name")) edge(x - 1, at - 1, w + 2, 21, GOLD, 1);
        if (shown.name.isEmpty() && !typing) text("What are they called?", x + 7, at + 6, 1, wrong > 0 ? RED : DIM, 1);
        text(shown.name, x + 7 + shake, at + 6, 1, PAPER, 1);
        if (typing && System.nanoTime() / 500_000_000L % 2 == 0) box(Math.round(x + 7 + wide(shown.name.substring(0, Math.min(caret, shown.name.length())), 1)), at + 4, 1, 11, GOLD, 1);
        at += 19 + 11;
        // Built.
        at = head(x, at, w, "BUILD", Persona.BUILDS[Math.floorMod(shown.build, Persona.BUILDS.length)]);
        int n = Persona.BUILDS.length, cw = (w - 5 * (n - 1)) / n, ch = Math.max(70, Math.min(100, cw * 5 / 4));
        for (int i = 0; i < n; i++) {
            int b = i;
            String look = "b" + i + shown.hair + faceOf(shown) + shown.wearing;
            card("build" + i, x + i * (cw + 5), at, cw, ch, look, () -> {
                Persona q = CharacterPortraits.copy(shown);
                q.build = b;
                return q;
            }, CharacterPicture.View.WHOLE, shown.build == i, Persona.BUILDS[i], null, 0, () -> {
                shown.build = b;
                alter();
            });
        }
        at += ch + 11;
        at = swatches("skin", x, at, w, "SKIN", single(Persona.SKINS), SKIN_NAMES, shown.skin, i -> {
            shown.skin = i;
            alter();
        }) + 11;
        at = head(x, at, w, "HEIGHT", height() + " cm   " + tallness(shown.height));
        at = slider("height", x + 4, at + 1, w - 8, shown.height, 0.05f, q -> {
            shown.height = q;
            touched = true; // (the same skin: only bigger)
        });
        end(at + 8);
    }

    private static int[][] single(int[] c) {
        return Arrays.stream(c).mapToObj(i -> new int[] {i}).toArray(int[][]::new);
    }

    private interface Put {
        void on(Persona p, int i);
    }

    /** A group of ways a part of the face can be, each shown on their own. Gives the y under them. */
    private int parts(String id, int x, int y, int w, String title, String[] names, int now, CharacterPicture.View view, float shape, Put put) {
        now = Math.floorMod(now, names.length);
        y = head(x, y, w, title, null);
        int n = Math.max(3, Math.min(5, w / 72)), cw = (w - 5 * (n - 1)) / n, ch = Math.round(cw * shape) + 11;
        for (int i = 0; i < names.length; i++) {
            int q = i, cx = x + i % n * (cw + 5), cy = y + i / n * (ch + 5);
            card(id + i, cx, cy, cw, ch, id + i + "," + faceOf(shown), () -> {
                Persona p = bare(shown);
                p.hair = "";
                put.on(p, q);
                return p;
            }, view, now == i, names[i], null, 0, () -> {
                put.on(shown, q);
                alter();
            });
        }
        return y + (names.length + n - 1) / n * (ch + 5) + 7;
    }

    private void looks(int x, int y, int w, int h) {
        int at = scroll("page", x - 6, y, w + 10, h) + 2;
        at = parts("eyes", x, at, w, "EYES", Arrays.stream(Looks2D.EYES).map(Looks2D.Eye::name).toArray(String[]::new), shown.face, CharacterPicture.View.EYES, 0.54f, (p, i) -> p.face = i);
        at = swatches("eyec", x, at, w, "EYE COLOUR", single(Persona.EYES), EYE_COLOURS, shown.eyes, i -> {
            shown.eyes = i;
            alter();
        }) + 12;
        at = parts("brow", x, at, w, "BROWS", Looks2D.BROWS, shown.brows, CharacterPicture.View.BROWS, 0.5f, (p, i) -> p.brows = i);
        at = parts("mouth", x, at, w, "MOUTH", Looks2D.MOUTHS, shown.mouth, CharacterPicture.View.MOUTH, 0.53f, (p, i) -> p.mouth = i);
        at = parts("mark", x, at, w, "MARKS", Looks2D.MARKS, shown.mark, CharacterPicture.View.FACE, 0.8f, (p, i) -> p.mark = i);
        end(at);
    }

    private List<Rail.Hair> hairs() {
        String tag = FILTERS[filter][1];
        List<Rail.Hair> out = new ArrayList<>();
        for (Rail.Hair q : Rail.hairs()) {
            // (what's nobody's in particular is everybody's)
            boolean anybodys = !q.tags().contains("boys") && !q.tags().contains("girls");
            if (tag.isEmpty() || q.tags().contains(tag) || (tag.equals("boys") || tag.equals("girls")) && anybodys) out.add(q);
        }
        return out;
    }

    private void hair(int x, int y, int w, int h) {
        int half = (w - 4) / 2;
        for (int i = 0; i < 2; i++) {
            boolean d = i == 1;
            int bx = x + i * (half + 4);
            boolean on = hot("hairtab" + i, bx, y, half, 15, () -> {
                dyeing = d;
                top("hair");
                top("dye");
            });
            float v = glide("ht" + i, on ? 1 : 0, 14), s = glide("hs" + i, dyeing == d ? 1 : 0, 14);
            box(bx, y, half, 15, PAPER, 0.05f + 0.05f * v + 0.04f * s);
            box(bx, y + 14, Math.round(half * s), 1, RED, 1);
            middle(d ? "Colour" : "Style", bx + half / 2f, y + 4.5f, TEXT, dyeing == d || v > 0.5f ? PAPER : SOFT, 1);
            if (chosen("hairtab" + i)) edge(bx - 1, y - 1, half + 2, 17, GOLD, 1);
        }
        if (dyeing) colour(x, y + 22, w, h - 22);
        else style(x, y + 22, w, h - 22);
    }

    private void style(int x, int y, int w, int h) {
        int at = filters("hairf", x, y, w, Arrays.stream(FILTERS).map(f -> f[0]).toList(), filter, i -> {
            filter = i;
            top("hair");
        }) + 6;
        int n = Math.max(3, Math.min(6, w / 68)), cw = (w - 5 * (n - 1)) / n, ch = cw + 11;
        List<Rail.Hair> all = hairs();
        int top = scroll("hair", x - 2, at, w + 6, h - (at - y));
        for (int i = 0; i < all.size(); i++) {
            Rail.Hair q = all.get(i);
            int cy = top + 2 + i / n * (ch + 5);
            card("hair" + q.id(), x + i % n * (cw + 5), cy, cw, ch, "h" + q.id() + faceOf(shown), () -> {
                Persona p = bare(shown);
                p.hair = q.id();
                return p;
            }, CharacterPicture.View.HAIR, q.id().equals(shown.hair), q.name(), null, 0, () -> {
                shown.hair = q.id();
                alter();
            });
        }
        if (all.isEmpty()) middle("Nothing like that yet", x + w / 2f, top + 20, TEXT, DIM, 1);
        end(top + 2 + (all.size() + n - 1) / n * (ch + 5));
    }

    private void colour(int x, int y, int w, int h) {
        int at = scroll("dye", x - 6, y, w + 10, h) + 2;
        at = swatches("hairc", x, at, w, "HAIR COLOUR", single(Persona.HAIRS), Persona.HAIR_COLOURS, shown.hairColour, i -> {
            shown.hairColour = i;
            alter();
        }) + 12;
        int way = shown.tip < 0 ? 0 : Math.floorMod(shown.dye, Dye.WAYS.length);
        at = head(x, at, w, "TWO COLOURS", Dye.WAYS[way]);
        int n = Math.max(4, Math.min(7, w / 52)), cw = (w - 5 * (n - 1)) / n, ch = cw + 11, other = second();
        for (int i = 0; i < Dye.WAYS.length; i++) {
            int q = i;
            card("way" + i, x + i % n * (cw + 5), at + i / n * (ch + 5), cw, ch, "w" + i + shown.hair + "," + other + "," + faceOf(shown), () -> {
                Persona p = bare(shown);
                p.dye = q;
                p.tip = q == 0 ? -1 : other;
                return p;
            }, CharacterPicture.View.HAIR, way == i, Dye.WAYS[i], null, 0, () -> {
                shown.tip = q == 0 ? -1 : other;
                shown.dye = q;
                alter();
            });
        }
        at += (Dye.WAYS.length + n - 1) / n * (ch + 5) + 7;
        if (way != 0) at = swatches("hairt", x, at, w, "SECOND COLOUR", single(Persona.HAIRS), Persona.HAIR_COLOURS, shown.tip, i -> {
            shown.tip = i;
            alter();
        }) + 8;
        end(at);
    }

    /** The second colour, or before there is one, one that'll show. */
    private int second() {
        if (shown.tip >= 0) return shown.tip;
        int blond = Math.min(6, Persona.HAIRS.length - 1);
        return shown.hairColour >= 4 && shown.hairColour <= 9 ? 0 : blond;
    }

    private void clothes(int x, int y, int w, int h) {
        if (rail.isEmpty()) {
            middle("There's nothing in the wardrobe", x + w / 2f, y + 30, TEXT, DIM, 1);
            return;
        }
        List<Slot> slots = new ArrayList<>(rail.keySet());
        int at = filters("slot", x, y, w, slots.stream().map(s -> s.label).toList(), slots.indexOf(slot), i -> {
            slot = slots.get(i);
            top("rail");
        }) + 6;
        Garment now = shown.garment(slot);
        int low = now == null ? 0 : 38, n = Math.max(3, Math.min(5, w / 72)), cw = (w - 5 * (n - 1)) / n, ch = cw + 11;
        int top = scroll("rail", x - 2, at, w + 6, h - (at - y) - low);
        List<Garment> all = rail.get(slot);
        for (int i = 0; i <= all.size(); i++) {
            int cx = x + i % n * (cw + 5), cy = top + 2 + i / n * (ch + 5);
            if (i == 0) {
                card("g0" + slot, cx, cy, cw, ch, null, null, CharacterPicture.View.GARMENT, now == null, "Nothing", null, 0, () -> {
                    shown.wearing.remove(slot);
                    alter();
                });
                continue;
            }
            Garment g = all.get(i - 1);
            List<Integer> in = comes.get(g.id());
            int col = g == now ? shown.colour(slot) : in.get(0);
            garment("g" + g.id(), cx, cy, cw, ch, shown, g, col, g == now, null, 0, () -> {
                shown.wear(g.id(), col);
                alter();
            });
        }
        end(top + 2 + (all.size() + n) / n * (ch + 5));
        if (now == null) return;
        int[] which = comes.getOrDefault(now.id(), List.of(0)).stream().mapToInt(i -> i).toArray();
        swatches("gc" + now.id() + "/", x, y + h - low + 8, w, now.name().toUpperCase(), colours(now, which), IntStream.of(which).mapToObj(i -> now.colours().get(i).name()).toArray(String[]::new),
            IntStream.range(0, which.length).filter(i -> which[i] == shown.colour(slot)).findFirst().orElse(-1), i -> {
                shown.wear(now.id(), which[i]);
                alter();
            });
    }

    private void ready(int x, int y, int w, int h) {
        int at = scroll("page", x - 6, y, w + 10, h) + 6;
        text(edit ? "THIS IS" : "MEET", x, at, SMALL, SOFT, 1);
        at += 10;
        float size = MathHelper.clamp(w / Math.max(1, wide(named() ? shown.name : "Nobody yet", 1)), 1, 2);
        text(named() ? shown.name : "Nobody yet", x, at, size, named() ? PAPER : DIM, 1);
        at += Math.round(9 * size) + 4;
        box(x, at, 34, 2, RED, 1);
        at += 12;
        if (!named()) {
            button("noname", x, at, Math.min(w, 150), 18, "Give them a name", PLAIN, true, () -> {
                go(BODY);
                typing = true;
                caret = 0;
            });
            at += 28;
        }
        Rail.Hair q = Rail.hairOf(shown.hair);
        String hair = (q == null ? "None" : q.name()) + ", " + Persona.HAIR_COLOURS[Math.floorMod(shown.hairColour, Persona.HAIR_COLOURS.length)].toLowerCase();
        if (q != null && shown.tip >= 0 && shown.dye > 0) hair += " and " + Persona.HAIR_COLOURS[Math.floorMod(shown.tip, Persona.HAIR_COLOURS.length)].toLowerCase();
        String mark = Looks2D.MARKS[Math.floorMod(shown.mark, Looks2D.MARKS.length)];
        at = line("line0", x, at, w, "Build", Persona.BUILDS[Math.floorMod(shown.build, Persona.BUILDS.length)] + ", " + height() + " cm", BODY);
        at = line("line1", x, at, w, "Eyes", Looks2D.EYES[Math.floorMod(shown.face, Looks2D.EYES.length)].name() + ", " + EYE_COLOURS[Math.floorMod(shown.eyes, EYE_COLOURS.length)].toLowerCase() + (shown.mark == 0 ? "" : ", " + mark.toLowerCase()), FACE);
        at = line("line2", x, at, w, "Hair", hair, HAIR);
        for (Slot s : RAIL) {
            Garment g = shown.garment(s);
            if (g != null) at = line("line" + s, x, at, w, s.label, g.name() + ", " + g.colours().get(Math.floorMod(shown.colour(s), g.colours().size())).name().toLowerCase(), CLOTHES);
        }
        end(at + 4);
    }

    /** One line of the last look: click it to go back and change it. */
    private int line(String id, int x, int y, int w, String what, String is, int to) {
        boolean on = hot(id, x, y, w, 15, () -> {
            if (to == CLOTHES) for (Slot s : rail.keySet()) if (id.equals("line" + s)) slot = s;
            go(to);
        });
        float v = glide(id, on ? 1 : 0, 14);
        box(x, y, w, 15, PAPER, 0.07f * v);
        box(x, y + 14, w, 1, PAPER, 0.09f);
        box(x, y + 14, Math.round(w * v), 1, RED, 0.9f * v);
        text(what, x + 2 + 3 * v, y + 4, TEXT, SOFT, 1);
        right(fit(is, w - wide(what, TEXT) - 16, TEXT), x + w - 2, y + 4, TEXT, PAPER, 1);
        return y + 16;
    }

    // ---- keys ----

    @Override
    public boolean mouseClicked(double x, double y, int button) {
        typing = false; // (a click on the name sets it again)
        return super.mouseClicked(x, y, button);
    }

    @Override
    boolean key(int key) {
        if (typing) {
            String s = shown.name;
            caret = MathHelper.clamp(caret, 0, s.length());
            switch (key) {
                case GLFW.GLFW_KEY_BACKSPACE -> {
                    if (caret == 0) return true;
                    int from = hasControlDown() ? s.lastIndexOf(' ', Math.max(0, caret - 2)) + 1 : caret - 1;
                    shown.name = s.substring(0, from) + s.substring(caret);
                    caret = from;
                    touched = true;
                }
                case GLFW.GLFW_KEY_DELETE -> {
                    if (caret < s.length()) shown.name = s.substring(0, caret) + s.substring(caret + 1);
                    touched = true;
                }
                case GLFW.GLFW_KEY_LEFT -> caret = Math.max(0, caret - 1);
                case GLFW.GLFW_KEY_RIGHT -> caret = Math.min(s.length(), caret + 1);
                case GLFW.GLFW_KEY_HOME -> caret = 0;
                case GLFW.GLFW_KEY_END -> caret = s.length();
                case GLFW.GLFW_KEY_V -> {
                    if (hasControlDown()) for (char q : MinecraftClient.getInstance().keyboard.getClipboard().toCharArray()) type(q);
                }
                case GLFW.GLFW_KEY_ENTER, GLFW.GLFW_KEY_KP_ENTER -> typing = false;
                case GLFW.GLFW_KEY_TAB, GLFW.GLFW_KEY_UP, GLFW.GLFW_KEY_DOWN, GLFW.GLFW_KEY_PAGE_UP, GLFW.GLFW_KEY_PAGE_DOWN -> {
                    typing = false;
                    return key(key);
                }
                default -> { }
            }
            return true;
        }
        if (key >= GLFW.GLFW_KEY_1 && key <= GLFW.GLFW_KEY_5) go(key - GLFW.GLFW_KEY_1);
        else if (key == GLFW.GLFW_KEY_PAGE_DOWN || key == GLFW.GLFW_KEY_E) go(page + 1);
        else if (key == GLFW.GLFW_KEY_PAGE_UP || key == GLFW.GLFW_KEY_Q) go(page - 1);
        else if (key == GLFW.GLFW_KEY_R && page < READY && going < 0) any();
        else return false;
        return true;
    }

    private void type(char q) {
        if (shown.name.length() >= LONGEST || !(Character.isLetter(q) || Character.isDigit(q) || q == ' ' || q == '\'' || q == '-')) return;
        if (q == ' ' && caret == 0) return;
        caret = MathHelper.clamp(caret, 0, shown.name.length());
        shown.name = shown.name.substring(0, caret) + q + shown.name.substring(caret);
        caret++;
        touched = true;
    }

    @Override
    public boolean charTyped(char q, int mods) {
        if (typing) type(q);
        return true;
    }
}
