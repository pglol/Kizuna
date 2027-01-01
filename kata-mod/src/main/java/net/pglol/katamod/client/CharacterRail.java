package net.pglol.katamod.client;

import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.minecraft.sound.SoundEvents;
import net.minecraft.util.math.MathHelper;
import net.pglol.katamod.Characters;
import net.pglol.katamod.wear.Garment;
import net.pglol.katamod.wear.Persona;
import net.pglol.katamod.wear.Rail;
import net.pglol.katamod.wear.Slot;
import org.lwjgl.glfw.GLFW;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.stream.IntStream;

/**
 * Clothes on a rail, and you beside it. In the wardrobe it's what's yours: click to put it on, or take it off. In the shop it's all there is
 * to buy: under the mouse you've got it on, a click keeps it on to look at with the rest, and it's yours once it's paid for.
 */
final class CharacterRail extends CharacterUi {
    private static final String[][] FILTERS = {{"All", ""}, {"School", "school"}, {"Street", "street"}, {"Sport", "sport"}, {"Work", "work"}, {"Formal", "formal"}, {"Home", "home"},
        {"Traditional", "traditional"}, {"Outdoor", "outdoor"}, {"Night", "night"}, {"Summer", "summer"}, {"Winter", "winter"}, {"Boys", "boys"}, {"Girls", "girls"}};

    private final boolean shop;
    private Persona me;
    private final Set<String> owned = new HashSet<>();
    private long money;
    private final List<Garment> all = new ArrayList<>();
    private final List<Slot> slots = new ArrayList<>();
    private final List<String[]> filters = new ArrayList<>();
    /** -1: everything. */
    private int slot = -1, filter;
    /** In the shop: what's being tried on over what they came in. */
    private final Map<Slot, String> trying = new HashMap<>();
    /** The colour last looked at of each. */
    private final Map<String, Integer> colour = new HashMap<>();
    private Garment picked;
    /** What the mouse is on, since when, and what's on the big one because of it. */
    private Garment over, overNow;
    private long overAt, askedAt, boughtAt, shortAt;
    private String buying = "", bought = "", on = "";

    CharacterRail(boolean shop, Persona me, List<String> owned, long money) {
        super(shop ? "Clothes shop" : "Wardrobe");
        this.shop = shop;
        this.me = me;
        this.owned.addAll(owned);
        this.money = money;
        fill();
        seal(shop ? "服" : "箪");
    }

    boolean shop() {
        return shop;
    }

    private void fill() {
        all.clear();
        for (Slot s : Slot.values()) for (Garment g : Rail.all(s)) if (shop ? g.price() > 0 : !mine(g).isEmpty()) all.add(g);
        slots.clear();
        for (Garment g : all) if (!slots.contains(g.slot())) slots.add(g.slot());
        filters.clear();
        for (String[] f : FILTERS) if (f[1].isEmpty() || all.stream().anyMatch(g -> g.tags().contains(f[1]))) filters.add(f);
    }

    /** The server's said how it is now (something's been bought). */
    void heard(Persona now, List<String> owned, long money) {
        me = now;
        this.owned.clear();
        this.owned.addAll(owned);
        this.money = money;
        fill();
        if (!buying.isEmpty() && this.owned.contains(buying)) {
            // It's theirs: and on them, as they've been looking at it.
            bought = buying;
            boughtAt = System.nanoTime();
            sound(SoundEvents.ENTITY_EXPERIENCE_ORB_PICKUP, 0.5f, 0.8f);
            Garment g = of(buying);
            trying.remove(g.slot());
            wear(g.slot(), buying);
        }
        buying = "";
    }

    private static Garment of(String v) {
        return Rail.of(v.substring(0, v.indexOf(':')));
    }

    @Override
    protected void init() {
        on = "";
        dress();
    }

    private List<Integer> mine(Garment g) {
        return IntStream.range(0, g.colours().size()).filter(i -> owned.contains(g.id() + ":" + i)).boxed().toList();
    }

    private int colourOf(Garment g) {
        Integer c = colour.get(g.id());
        if (c != null) return c;
        if (g.equals(me.garment(g.slot()))) return me.colour(g.slot());
        List<Integer> m = shop ? List.of() : mine(g);
        return m.isEmpty() ? 0 : m.get(0);
    }

    private String key(Garment g) {
        return g.id() + ":" + colourOf(g);
    }

    private void wear(Slot s, String v) {
        if (v == null) me.wearing.remove(s);
        else me.wearing.put(s, v);
        ClientPlayNetworking.send(new Characters.Act("wear", s + "=" + (v == null ? "" : v)));
    }

    /** What the big one has on: what's theirs, what they're trying, and what the mouse is on. */
    private void dress() {
        Persona p = CharacterPortraits.copy(me);
        p.wearing.putAll(trying);
        if (overNow != null) p.wearing.put(overNow.slot(), key(overNow));
        String look = json(p);
        if (look.equals(on)) return;
        on = look;
        shown = p;
        changed();
    }

    private void click(Garment g) {
        picked = g;
        String v = key(g);
        if (shop) {
            if (v.equals(trying.get(g.slot()))) trying.remove(g.slot());
            else if (v.equals(me.wearing.get(g.slot()))) trying.remove(g.slot());
            else trying.put(g.slot(), v);
        } else wear(g.slot(), v.equals(me.wearing.get(g.slot())) ? null : v);
        overNow = null;
        overAt = System.nanoTime();
    }

    private void dye(Garment g, int c) {
        colour.put(g.id(), c);
        String v = g.id() + ":" + c;
        if (shop) {
            if (v.equals(me.wearing.get(g.slot()))) trying.remove(g.slot());
            else trying.put(g.slot(), v);
        } else wear(g.slot(), v);
    }

    private void buy() {
        if (picked == null || !buying.isEmpty() && since(askedAt) < 4) return;
        String v = key(picked);
        if (owned.contains(v)) {
            trying.remove(picked.slot());
            wear(picked.slot(), v.equals(me.wearing.get(picked.slot())) ? null : v);
            return;
        }
        if (money < picked.price()) {
            shortAt = System.nanoTime();
            return;
        }
        buying = v;
        askedAt = System.nanoTime();
        ClientPlayNetworking.send(new Characters.Act("buy", v));
    }

    @Override
    void leave() {
        close();
    }

    @Override
    void enter() {
        if (shop && picked != null) buy();
    }

    private static String yen(long n) {
        return "¥" + String.format(Locale.ROOT, "%,d", n);
    }

    /** Close enough to see whichever part of them the rail's for. */
    private void look() {
        if (slot < 0 || slot >= slots.size()) aim(1.08f, 0.345f);
        else switch (slots.get(slot)) {
            case HEAD, EYES, EARS -> aim(1.62f, 0.8f);
            case NECK -> aim(1.4f, 0.66f);
            case TOP, OUTER, BAG, HANDS -> aim(1.16f, 0.5f);
            case BOTTOM -> aim(0.66f, 0.5f);
            default -> aim(0.36f, 0.62f);
        }
    }

    @Override
    void stage() {
        look();
        int mid = panelX / 2 + 6;
        middle("DRAG TO TURN    WHEEL TO ZOOM", mid, H - 13, SMALL * 0.9f, DIM, 1);
        float n = ease(since(boughtAt) / 0.25f) * (1 - MathHelper.clamp(since(boughtAt) - 2.2f, 0, 1));
        if (boughtAt != 0 && n > 0) {
            String s = of(bought).name() + ": it's yours";
            int w = Math.round(wide(s, TEXT)) + 22, y = H - 44 - Math.round(6 * n);
            BoutHud.para(c, mid - w / 2f, y, w, 18, 5, ink(INK, 0.92f * n));
            BoutHud.para(c, mid - w / 2f, y + 17, w, 1, 0, ink(GOLD, n));
            middle(s, mid, y + 6, TEXT, GOLD, n);
        }
    }

    @Override
    void panel() {
        int x = panelX + 24, w = panelW - 24 - 16;
        text(shop ? "Sora Threads" : "Your wardrobe", x, 13, 1.25f, PAPER, 1);
        box(x, 28, 24, 2, RED, 1);
        if (shop) {
            float poor = Math.max(0, 1 - since(shortAt) / 1.2f);
            right(yen(money), x + w + Math.round(3 * poor * MathHelper.sin(poor * 40)), 14, 1, poor > 0 ? RED : GOLD, 1);
            right("in your pocket", x + w, 25, SMALL, DIM, 1);
        } else right(owned.size() == 1 ? "1 thing" : owned.size() + " things", x + w, 16, TEXT, SOFT, 1);
        int at = 38, foot = H - 36;
        if (all.isEmpty()) {
            middle(shop ? "Nothing on the rails today" : "There's nothing in it yet", x + w / 2f, 80, TEXT, DIM, 1);
            middle(shop ? "Come back another time" : "The clothes shop's in Hinata Mall", x + w / 2f, 92, TEXT, DIM, 1);
            button("done", x + w - 92, H - 28, 92, 20, shop ? "Leave" : "Done", MAIN, true, this::leave);
            return;
        }
        boolean roomy = H >= 300;
        int low = picked == null ? 0 : 46, view = at;
        if (!roomy) at = scroll("rail", x - 2, view, w + 6, foot - view - low) + 1;
        List<String> names = new ArrayList<>(List.of("Everything"));
        for (Slot s : slots) names.add(s.label);
        at = chips("slot", x, at, w, names, slot + 1, i -> {
            slot = i - 1;
            top("rail");
        }) + 5;
        if (shop && filters.size() > 1) at = chips("filter", x, at, w, filters.stream().map(f -> f[0]).toList(), filter, i -> {
            filter = i;
            top("rail");
        }) + 5;
        if (roomy) at = scroll("rail", x - 2, at, w + 6, foot - at - low) + 1;
        List<Garment> some = all.stream().filter(g -> (slot < 0 || slot >= slots.size() || g.slot() == slots.get(slot)) && (!shop || filters.get(Math.min(filter, filters.size() - 1))[1].isEmpty()
            || g.tags().contains(filters.get(Math.min(filter, filters.size() - 1))[1]))).toList();
        int n = Math.max(3, Math.min(5, w / 72)), cw = (w - 5 * (n - 1)) / n, ch = cw + (shop ? 18 : 11);
        Garment under = null;
        for (int i = 0; i < some.size(); i++) {
            Garment g = some.get(i);
            int has = mine(g).size(), count = g.colours().size(), cx = x + i % n * (cw + 5), cy = at + i / n * (ch + 5);
            boolean worn = key(g).equals(shop && trying.containsKey(g.slot()) ? trying.get(g.slot()) : me.wearing.get(g.slot()));
            String price = !shop ? null : has == count ? "Owned" : yen(g.price());
            if (garment("g" + g.id(), cx, cy, cw, ch, me, g, colourOf(g), worn, price, has == count ? SOFT : money < g.price() ? DIM : GOLD, () -> click(g))) under = g;
            if (shop && has > 0 && inView(cy, ch)) { // (yours already, in this many of its colours)
                String s = has == count ? "✓" : has + "/" + count;
                int tw = Math.round(wide(s, SMALL)) + 5;
                box(cx + cw - tw - 2, cy + 2, tw, 9, INK, 0.8f);
                text(s, cx + cw - tw + 0.5f, cy + 4, SMALL, GOLD, 1);
            }
        }
        if (some.isEmpty()) middle("Nothing like that here", x + w / 2f, at + 24, TEXT, DIM, 1);
        end(at + (some.size() + n - 1) / n * (ch + 5));
        // (on for a moment, not only passed over: then they have it on)
        if (under != over) {
            over = under;
            overAt = System.nanoTime();
        }
        if (over != null && since(overAt) > 0.16f) overNow = over;
        else if (over == null && since(overAt) > 0.12f) overNow = null;
        dress();
        if (picked != null) about(x, foot - low + 6, w);
        // Leaving, and paying.
        if (!shop) button("done", x + w - 92, H - 28, 92, 20, "Done", MAIN, true, this::leave);
        else {
            button("done", x - 8, H - 28, 70, 20, "Leave", PLAIN, true, this::leave);
            boolean waiting = !buying.isEmpty() && since(askedAt) < 4;
            String say = "Choose something to try on";
            boolean can = picked != null && !waiting;
            if (picked != null) {
                String v = key(picked);
                say = waiting ? "Paying..." : owned.contains(v) ? v.equals(me.wearing.get(picked.slot())) ? "Take it off" : "Put it on"
                    : money < picked.price() ? yen(picked.price() - money) + " short" : "Buy   " + yen(picked.price());
                can &= owned.contains(v) || money >= picked.price();
            }
            button("buy", x + 70, H - 28, w - 70, 20, say, MAIN, can, this::buy);
        }
    }

    /** What's chosen: what it is, and the colours it comes in (the wardrobe: those that are theirs). */
    private void about(int x, int y, int w) {
        Garment g = picked;
        List<Integer> which = shop ? IntStream.range(0, g.colours().size()).boxed().toList() : mine(g);
        int[] in = which.stream().mapToInt(i -> i).toArray();
        box(x, y - 4, w, 1, PAPER, 0.1f);
        String[] names = which.stream().map(i -> g.colours().get(i).name() + (shop && owned.contains(g.id() + ":" + i) ? ", yours" : "")).toArray(String[]::new);
        swatches("col" + g.id() + "/", x, y + 1, w, fit(g.name().toUpperCase(), w * 0.62f, SMALL), colours(g, in), names, which.indexOf(colourOf(g)), i -> dye(g, in[i]));
    }

    @Override
    boolean key(int key) {
        if (key != GLFW.GLFW_KEY_Q && key != GLFW.GLFW_KEY_E && key != GLFW.GLFW_KEY_PAGE_UP && key != GLFW.GLFW_KEY_PAGE_DOWN) return false;
        int by = key == GLFW.GLFW_KEY_E || key == GLFW.GLFW_KEY_PAGE_DOWN ? 1 : -1;
        slot = Math.floorMod(slot + 1 + by, slots.size() + 1) - 1;
        top("rail");
        return true;
    }
}
