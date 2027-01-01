package net.pglol.katamod;

import net.pglol.kata.Looks;
import net.pglol.katamod.wear.Garment;
import net.pglol.katamod.wear.Looks2D;
import net.pglol.katamod.wear.Persona;
import net.pglol.katamod.wear.Rail;
import net.pglol.katamod.wear.Slot;

import java.util.ArrayList;
import java.util.List;
import java.util.Random;
import java.util.Set;

/**
 * The town's people in the town's clothes: who somebody is to look at, from their one number (see Kata Core's Looks). That number has bits
 * to spare, which Kata Core never looks at: what they work as, how old they are, and whose cut of clothes they wear can go in there (see
 * with). Where they aren't said, they're guessed from the clothes and the hair, always the same way.
 */
public final class Folk {
    private Folk() {}

    /** What somebody works as, or is dressed for. NONE: whatever their look says. */
    public static final int NONE = 0, OFFICE = 1, TEACHER = 2, DOCTOR = 3, NURSE = 4, LAB = 5, CHEF = 6, RAMEN = 7, BARISTA = 8, SHOP = 9, KONBINI = 10, BUILDER = 11, MECHANIC = 12,
        DELIVERY = 13, STATION = 14, POLICE = 15, GUARD = 16, FARMER = 17, FISHER = 18, POST = 19, CLEANER = 20, TRAINER = 21, TEMPLE = 22, MONK = 23, AT_HOME = 24, BEDTIME = 25, FESTIVAL = 26, RAIN = 27;
    /** How old. */
    public static final int ANY_AGE = 0, YOUNG = 1, GROWN = 2, OLD = 3;
    /** Whose cut of clothes and hair. */
    public static final int EITHER = 0, BOYS = 1, GIRLS = 2;

    /** The same look, with what they do, how old they are and whose cut they wear said as well. */
    public static int with(int look, int job, int age, int cut) {
        return look & ~(0x1FF << 20) | (job & 31) << 20 | (age & 3) << 25 | (cut & 3) << 27;
    }

    // From Kata Core's colours to the nearest of ours.
    private static final int[] SKIN = {0, 1, 2, 4, 6}, HAIR = {0, 1, 2, 4, 5, 6, 11, 8, 13, 16}, SOBER = {0, 1, 2, 4, 5, 5, 10, 8, 12, 10}, EYES = {0, 5, 4, 2};
    private static final int[] ACCENT = {0xB8322B, 0x2F4E8C, 0x2F7A4C, 0xE0A64A, 0x6B3F8C, 0x2B8C8C, 0xD9713A, 0xD98AA6, 0xECE6DA, 0x25242A, 0x7A6A55, 0x8FA6B8};

    /** Always the same for the same look. Null: as Kata Core draws them (only for 0, the plain gi, which is nobody's look). */
    public static Persona persona(int look) {
        return look == 0 ? null : net.pglol.katamod.story.Rival.of(look, new Dresser(look).dress());
    }

    private static final class Dresser {
        final int look, outfit, accent, style, job, age;
        final boolean girl;
        final Random r;
        final Persona p = new Persona();

        Dresser(int look) {
            this.look = look;
            long h = look * 0x9E3779B97F4A7C15L;
            r = new Random(h ^ h >>> 29);
            outfit = Looks.outfit(look);
            accent = ACCENT[Looks.accent(look) % ACCENT.length];
            style = Looks.hair(look);
            int cut = look >> 27 & 3;
            girl = cut != EITHER ? cut == GIRLS : switch (outfit) {
                case Looks.GAKURAN, Looks.GAKURAN_OPEN -> false;
                case Looks.SAILOR, Looks.BLOUSE, Looks.DRESS -> true;
                default -> style == Looks.LONG || style == Looks.BOB || style == Looks.FRINGE && r.nextInt(3) > 0;
            };
            int a = look >> 25 & 3;
            age = a != ANY_AGE ? a : switch (outfit) {
                case Looks.GAKURAN, Looks.GAKURAN_OPEN, Looks.BLAZER, Looks.SAILOR, Looks.HOODIE, Looks.BOMBER -> YOUNG;
                case Looks.CARDIGAN -> OLD;
                case Looks.TEE, Looks.TRACKSUIT, Looks.DRESS, Looks.GI -> r.nextInt(3) == 0 ? GROWN : YOUNG;
                default -> Looks.hairColour(look) == Looks.GREY ? OLD : GROWN;
            };
            int j = look >> 20 & 31;
            job = j != NONE ? j : switch (outfit) { // (an apron or overalls could be anybody's: which, their number says)
                case Looks.APRON -> one(RAMEN, RAMEN, BARISTA, BARISTA, SHOP, SHOP, CHEF, KONBINI);
                case Looks.OVERALLS -> one(MECHANIC, MECHANIC, BUILDER, BUILDER, FARMER, CLEANER, DELIVERY, NONE, NONE);
                case Looks.SUIT -> one(OFFICE, OFFICE, OFFICE, OFFICE, OFFICE, OFFICE, OFFICE, STATION);
                default -> NONE;
            };
        }

        int one(int... of) {
            return of[r.nextInt(of.length)];
        }

        boolean in(int n) {
            return r.nextInt(n) == 0;
        }

        Persona dress() {
            int hc = Looks.hairColour(look);
            p.skin = SKIN[Looks.skin(look) % SKIN.length];
            p.hairColour = (age == YOUNG && job == NONE ? HAIR : SOBER)[hc % HAIR.length];
            if (age == OLD && hc != Looks.GREY && in(2)) p.hairColour = 17; // (going grey)
            p.eyes = EYES[Looks.eyes(look)];
            p.face = r.nextInt(Looks2D.EYES.length);
            p.brows = r.nextInt(Looks2D.BROWS.length);
            p.mouth = r.nextInt(Looks2D.MOUTHS.length);
            p.build = girl ? one(0, 0, 2, 2, 1, 3) : age == OLD ? one(0, 3, 3) : one(0, 1, 1, 3);
            p.hair = job == MONK || age == OLD && !girl && style == Looks.SHAVED && in(2) ? "" : hair();
            if (age == YOUNG && job == NONE && in(outfit == Looks.BOMBER || outfit == Looks.GAKURAN_OPEN || outfit == Looks.HOODIE ? 4 : 10)) {
                p.tip = one(5, 6, 7, 11, 13, 14, 16);
                p.dye = 1 + r.nextInt(net.pglol.katamod.wear.Dye.WAYS.length - 1);
            }
            if (job != NONE) work();
            else clothes();
            extras();
            return p;
        }

        // ---- the hair ----

        private static boolean any(String id, String... words) {
            for (String w : words) if (id.contains(w)) return true;
            return false;
        }

        /** The one that suits best, with a little chance in it, so that not everybody like them has the same. */
        private String hair() {
            boolean dark = p.skin >= 4, own = dark && r.nextInt(5) > 0;
            String best = "";
            double most = -1e9;
            for (Rail.Hair h : Rail.hairs()) {
                Set<String> t = h.tags();
                String id = h.id();
                double s = r.nextDouble() * 5;
                if (t.contains(girl ? "boys" : "girls")) s -= 100;
                if (t.contains(girl ? "girls" : "boys")) s += 1;
                boolean coily = t.contains("coily") || t.contains("locs") || t.contains("black") || t.contains("braids") && !t.contains("japanese");
                s += own ? coily ? 9 : t.contains("curly") ? 5 : 0 : coily ? dark ? -2 : -50 : 0;
                boolean wantLong = style == Looks.LONG, wantShort = style == Looks.SHORT || style == Looks.SPIKY || style == Looks.UNDERCUT || style == Looks.SHAVED || style == Looks.SWEPT;
                if (t.contains("long")) s += wantLong ? 4 : wantShort ? -5 : -1;
                if (t.contains("short")) s += wantShort ? 3 : wantLong ? -5 : 1;
                s += switch (style) {
                    case Looks.SPIKY -> any(id, "spik", "burst", "wind") ? 5 : 0;
                    case Looks.BOB -> any(id, "bob") ? 6 : 0;
                    case Looks.UNDERCUT -> any(id, "undercut", "fade", "taper") ? 5 : 0;
                    case Looks.SHAVED -> any(id, "buzz", "crop", "shave", "crew", "waves") ? 6 : 0;
                    case Looks.FRINGE -> any(id, "fringe", "bang", "hime") ? 5 : 0;
                    case Looks.SWEPT -> any(id, "swept", "wind", "side", "slick", "part") ? 5 : 0;
                    default -> 0;
                };
                boolean wild = any(id, "spik", "mohawk", "twin", "pigtail", "wolf", "mullet", "hime", "pompadour", "space", "burst");
                if (wild && (age == OLD || age == GROWN && outfit != Looks.TEE)) s -= age == OLD ? 12 : 7;
                if (age != YOUNG && any(id, "bun", "low", "neat", "crop", "side", "part", "short", "bob", "tied", "tail")) s += 3;
                if (s > most) {
                    most = s;
                    best = id;
                }
            }
            return best;
        }

        // ---- finding clothes ----

        /**
         * One garment for this place. what: kinds to choose from, a space between them: an id; ~word, anything with that in its id; or
         * #tag+tag, anything tagged so (never somebody's uniform, and nothing for school, work, sport, bed or old ways unless that's
         * asked for). After a | comes what to look for if there's none of those. Nothing at all is found: that place stays bare.
         */
        private Garment pick(Slot s, String what) {
            for (String group : what.split("\\|")) {
                List<Garment> found = new ArrayList<>();
                for (String w : group.trim().split("\\s+")) {
                    if (w.startsWith("~") || w.startsWith("#")) {
                        for (Garment g : Rail.all(s)) if (!found.contains(g) && suits(g) && (w.startsWith("~") ? g.id().contains(w.substring(1)) : tagged(g, w.substring(1)))) found.add(g);
                    } else {
                        Garment g = Rail.of(w);
                        if (g != null && g.slot() == s && suits(g)) found.add(g);
                    }
                }
                if (!found.isEmpty()) return found.get(r.nextInt(found.size()));
            }
            return null;
        }

        private boolean suits(Garment g) {
            return !g.tags().contains(girl ? "boys" : "girls") || g.tags().contains(girl ? "girls" : "boys");
        }

        private static final String[] ASKED = {"school", "work", "sport", "night", "traditional"};

        private static boolean tagged(Garment g, String tags) {
            List<String> want = List.of(tags.split("\\+"));
            if (!g.tags().containsAll(want)) return false;
            for (String t : ASKED) if (g.tags().contains(t) && !want.contains(t)) return false;
            return g.price() > 0 || !g.tags().contains("work");
        }

        /** On it goes, in any of its colours. */
        private Garment put(Slot s, String what) {
            Garment g = pick(s, what);
            if (g != null) p.wear(g.id(), r.nextInt(g.colours().size()));
            return g;
        }

        /** In the one nearest their own colour (a crew's jacket, a tie). */
        private Garment own(Slot s, String what) {
            Garment g = pick(s, what);
            if (g != null) p.wear(g.id(), nearest(g, accent));
            return g;
        }

        /** To go with something they have on already: the same colour by name, or the nearest there is. */
        private Garment match(Slot s, Slot with, String what) {
            Garment g = pick(s, what), o = p.garment(with);
            if (g == null) return null;
            int to = o == null ? 0 : nearest(g, o.colour(p.colour(with))[0]);
            if (o != null) for (int i = 0; i < g.colours().size(); i++) if (g.colours().get(i).name().equals(o.colours().get(Math.floorMod(p.colour(with), o.colours().size())).name())) to = i;
            p.wear(g.id(), to);
            return g;
        }

        private static int nearest(Garment g, int rgb) {
            int best = 0;
            long least = Long.MAX_VALUE;
            for (int i = 0; i < g.colours().size(); i++) {
                int[] c = g.colours().get(i).c();
                if (c.length == 0) continue;
                long d = 0;
                for (int s = 0; s <= 16; s += 8) d += (long) ((c[0] >> s & 255) - (rgb >> s & 255)) * ((c[0] >> s & 255) - (rgb >> s & 255));
                if (d < least) {
                    least = d;
                    best = i;
                }
            }
            return best;
        }

        private void plainShoes() {
            put(Slot.SHOES, "work_trainers work_trainers #street #home");
        }

        private void smartShoes() {
            put(Slot.SHOES, girl ? "work_pumps work_pumps work_oxfords #formal" : "work_oxfords #formal");
        }

        private void casualBottom() {
            put(Slot.BOTTOM, girl ? "#street #home work_chinos work_long_skirt" : "#street #home work_chinos");
        }

        // ---- dressed for work ----

        private void work() {
            switch (job) {
                case OFFICE -> office();
                case TEACHER -> {
                    put(Slot.TOP, girl ? "work_blouse work_shirt_tie work_shirt work_knit_vest" : "work_shirt_tie work_shirt_tie work_knit_vest work_waistcoat");
                    if (in(2) && !wearing("work_knit_vest") && !wearing("work_waistcoat")) put(Slot.OUTER, "work_cardigan");
                    put(Slot.BOTTOM, girl ? "work_pencil_skirt work_long_skirt work_suit_trousers" : "work_suit_trousers work_suit_trousers work_chinos");
                    smartShoes();
                }
                case DOCTOR -> {
                    put(Slot.TOP, "work_shirt_tie work_scrubs");
                    put(Slot.OUTER, "work_lab_coat work_lab_coat work_short_lab_coat");
                    if (wearing("work_scrubs")) match(Slot.BOTTOM, Slot.TOP, "work_scrub_trousers");
                    else put(Slot.BOTTOM, "work_suit_trousers");
                    put(Slot.SHOES, "work_trainers work_oxfords");
                }
                case NURSE -> {
                    put(Slot.TOP, "work_scrubs work_nurse_tunic");
                    if (wearing("work_scrubs")) match(Slot.BOTTOM, Slot.TOP, "work_scrub_trousers");
                    else p.wear("work_scrub_trousers", 1);
                    put(Slot.SHOES, "work_trainers work_kitchen_clogs");
                }
                case LAB -> {
                    put(Slot.TOP, "work_shirt work_shirt_tie work_knit_vest");
                    put(Slot.OUTER, "work_lab_coat work_lab_coat work_short_lab_coat");
                    put(Slot.BOTTOM, "work_chinos work_suit_trousers");
                    put(Slot.SHOES, "work_trainers work_oxfords");
                }
                case CHEF -> {
                    put(Slot.TOP, "work_chef_jacket work_chef_short");
                    put(Slot.BOTTOM, "work_chef_trousers");
                    put(Slot.HEAD, "work_chef_hat work_cook_cap work_bandana");
                    if (in(2)) put(Slot.OUTER, "work_waist_apron work_short_apron");
                    put(Slot.SHOES, "work_kitchen_clogs");
                }
                case RAMEN -> {
                    own(Slot.TOP, "work_ramen_tee work_ramen_tee work_cook_wrap");
                    put(Slot.BOTTOM, "work_chinos work_samue_trousers work_chef_trousers");
                    own(Slot.OUTER, "work_waist_apron work_waist_apron work_short_apron");
                    own(Slot.HEAD, "work_towel_band work_towel_band work_bandana work_cook_cap");
                    put(Slot.SHOES, "work_kitchen_clogs work_wellingtons");
                }
                case BARISTA -> {
                    put(Slot.TOP, "work_shirt work_shirt work_waistcoat work_ramen_tee");
                    put(Slot.BOTTOM, "work_chinos work_suit_trousers");
                    put(Slot.OUTER, wearing("work_waistcoat") ? "work_short_apron" : "work_barista_apron work_barista_apron work_short_apron");
                    if (in(5)) put(Slot.HEAD, "work_bandana");
                    put(Slot.SHOES, "work_oxfords work_trainers");
                }
                case SHOP -> {
                    put(Slot.TOP, girl ? "work_shirt work_polo work_soft_blouse" : "work_shirt work_polo work_flannel");
                    put(Slot.BOTTOM, girl ? "work_chinos work_long_skirt" : "work_chinos");
                    own(Slot.OUTER, girl ? "work_shop_apron work_shop_apron work_market_apron work_cover_apron" : "work_shop_apron work_shop_apron work_market_apron");
                    plainShoes();
                }
                case KONBINI -> {
                    Garment g = pick(Slot.TOP, "work_konbini work_konbini work_shirt");
                    if (g != null) p.wear(g.id(), 0); // (one shop, one set of colours)
                    if (wearing("work_shirt")) p.wear("work_konbini_vest", 0);
                    put(Slot.BOTTOM, "work_chinos work_suit_trousers");
                    put(Slot.SHOES, "work_trainers");
                }
                case BUILDER -> {
                    put(Slot.TOP, "work_site_shirt work_site_shirt work_flannel");
                    put(Slot.BOTTOM, "work_site_trousers");
                    put(Slot.OUTER, "work_hivis work_hivis work_hivis_jacket");
                    put(Slot.HEAD, "work_helmet work_helmet work_lamp_helmet");
                    put(Slot.SHOES, "work_site_boots work_jika_tabi");
                    if (in(3)) put(Slot.NECK, "work_neck_towel");
                }
                case MECHANIC -> {
                    own(Slot.TOP, "work_coveralls work_coveralls work_tied_coveralls work_ramen_tee");
                    if (wearing("work_ramen_tee")) put(Slot.BOTTOM, "work_dungarees");
                    if (in(4)) put(Slot.HEAD, "work_bandana work_towel_band");
                    put(Slot.SHOES, "work_site_boots");
                }
                case DELIVERY -> {
                    put(Slot.OUTER, "work_delivery_jacket work_delivery_vest");
                    match(Slot.HEAD, Slot.OUTER, "work_delivery_cap");
                    put(Slot.TOP, "work_polo work_shirt");
                    put(Slot.BOTTOM, "work_chinos");
                    put(Slot.SHOES, "work_trainers work_trainers work_site_boots");
                }
                case STATION -> {
                    int c = r.nextInt(3);
                    wear("work_station_jacket work_station_shirt", Slot.TOP, c);
                    wear("work_station_cap work_station_kepi", Slot.HEAD, c);
                    p.wear("work_uniform_trousers", c).wear("work_oxfords", 0);
                }
                case POLICE -> {
                    boolean winter = in(3);
                    p.wear("work_police_shirt", winter ? 1 : 0).wear(winter ? "work_police_coat" : "work_police_vest", 0).wear("work_uniform_trousers", 3);
                    put(Slot.HEAD, "work_police_cap work_police_cap work_police_field_cap");
                    put(Slot.SHOES, "work_oxfords");
                    p.wear("work_oxfords", 0);
                }
                case GUARD -> {
                    int c = r.nextInt(2);
                    p.wear("work_guard", c).wear("work_guard_cap", c).wear("work_uniform_trousers", c == 0 ? 4 : 1).wear("work_oxfords", 0);
                    if (in(3)) p.wear("work_guard_jacket", c);
                }
                case FARMER -> {
                    put(Slot.TOP, girl ? "work_smock work_smock work_flannel" : "work_flannel work_flannel work_site_shirt");
                    put(Slot.BOTTOM, wearing("work_flannel") ? "work_chinos work_site_trousers" : "work_site_trousers work_chinos");
                    put(Slot.HEAD, girl ? "work_field_bonnet work_straw_hat" : "work_straw_hat work_straw_hat work_towel_band");
                    if (!wearing("work_smock") && in(2)) put(Slot.NECK, "work_neck_towel");
                    put(Slot.SHOES, "work_wellingtons work_wellingtons work_jika_tabi");
                }
                case FISHER -> {
                    put(Slot.TOP, "work_flannel work_site_shirt");
                    put(Slot.BOTTOM, "work_waders");
                    if (in(2)) put(Slot.OUTER, "work_oilskin");
                    put(Slot.HEAD, "work_towel_band work_bandana");
                    put(Slot.SHOES, "work_wellingtons");
                }
                case POST -> {
                    int c = r.nextInt(2);
                    wear("work_post_jacket work_post_shirt", Slot.TOP, c);
                    p.wear("work_post_cap", c).wear("work_uniform_trousers", c == 0 ? 3 : 1);
                    put(Slot.SHOES, "work_trainers work_oxfords");
                }
                case CLEANER -> {
                    put(Slot.TOP, "work_cleaner_tunic work_polo");
                    if (wearing("work_polo")) put(Slot.OUTER, "work_tabard");
                    put(Slot.BOTTOM, "work_scrub_trousers work_chinos");
                    if (in(2)) put(Slot.HEAD, "work_bandana");
                    put(Slot.SHOES, "work_trainers work_kitchen_clogs");
                }
                case TRAINER -> {
                    own(Slot.TOP, "work_track_top work_trainer_tee");
                    match(Slot.BOTTOM, Slot.TOP, "work_track_pants");
                    put(Slot.SHOES, "work_trainers #sport");
                }
                case TEMPLE -> {
                    put(Slot.TOP, "work_samue");
                    match(Slot.BOTTOM, Slot.TOP, "work_samue_trousers");
                    if (in(3)) put(Slot.HEAD, "work_towel_band");
                    put(Slot.SHOES, "work_zori work_geta");
                }
                case MONK -> {
                    put(Slot.TOP, "work_robe");
                    if (in(3)) put(Slot.HEAD, "work_sedge_hat");
                    p.wear("work_zori", 0);
                }
                case AT_HOME -> home();
                case BEDTIME -> {
                    put(Slot.TOP, "work_pyjama_top");
                    match(Slot.BOTTOM, Slot.TOP, "work_pyjama_trousers");
                    if (in(3)) put(Slot.OUTER, "work_hanten");
                    put(Slot.SHOES, "work_slippers");
                }
                case FESTIVAL -> {
                    own(Slot.TOP, girl && age != YOUNG ? "work_yukata work_kimono" : "work_yukata");
                    put(Slot.SHOES, wearing("work_kimono") ? "work_zori" : "work_geta");
                }
                default -> {
                    clothes();
                    own(Slot.OUTER, "work_raincoat work_raincoat work_poncho");
                    p.wearing.remove(Slot.HEAD);
                    put(Slot.SHOES, "work_wellingtons");
                }
            }
        }

        private boolean wearing(String id) {
            Garment g = Rail.of(id);
            return g != null && p.garment(g.slot()) == g;
        }

        private void wear(String of, Slot s, int colour) {
            Garment g = pick(s, of);
            if (g != null) p.wear(g.id(), colour);
        }

        private void office() {
            if (girl) {
                put(Slot.TOP, "work_blouse work_blouse work_shirt_tie work_shirt");
                if (r.nextInt(3) > 0) put(Slot.OUTER, "work_fitted_jacket");
                match(Slot.BOTTOM, p.garment(Slot.OUTER) == null ? Slot.TOP : Slot.OUTER, "work_pencil_skirt work_pencil_skirt work_suit_trousers");
            } else {
                put(Slot.TOP, "work_shirt_tie work_shirt_tie work_shirt_tie work_waistcoat work_knit_vest");
                if (!wearing("work_waistcoat") && !wearing("work_knit_vest") && r.nextInt(5) > 0) put(Slot.OUTER, "work_suit_jacket work_suit_jacket work_suit_jacket work_double_jacket");
                match(Slot.BOTTOM, p.garment(Slot.OUTER) == null ? Slot.TOP : Slot.OUTER, "work_suit_trousers");
                if (p.garment(Slot.OUTER) == null && !wearing("work_waistcoat")) put(Slot.BOTTOM, "work_suit_trousers"); // (not trousers as white as the shirt)
            }
            smartShoes();
        }

        /** What's worn about the house and the street by the grown-up and the old. */
        private void home() {
            if (age == OLD) {
                if (in(4)) {
                    put(Slot.TOP, girl ? "work_plain_kimono" : "work_samue");
                    if (!girl) match(Slot.BOTTOM, Slot.TOP, "work_samue_trousers");
                    if (in(2)) put(Slot.OUTER, girl ? "work_haori work_hanten" : "work_hanten work_quilted_vest");
                    put(Slot.SHOES, "work_zori work_geta");
                    return;
                }
                put(Slot.TOP, girl ? "work_soft_blouse work_soft_blouse work_blouse" : "work_shirt work_flannel work_polo");
                put(Slot.OUTER, wearing("work_flannel") ? "work_quilted_vest" : "work_cardigan work_cardigan work_quilted_vest work_hanten");
                put(Slot.BOTTOM, girl ? "work_long_skirt work_long_skirt work_chinos" : "work_chinos work_suit_trousers");
            } else {
                put(Slot.TOP, girl ? "work_soft_blouse work_soft_blouse work_blouse #home" : "work_polo work_polo work_flannel work_shirt #home");
                put(Slot.BOTTOM, girl ? "work_long_skirt work_long_skirt work_chinos work_cropped_trousers" : "work_chinos work_chinos work_cropped_trousers");
                if (girl && in(4)) put(Slot.OUTER, "work_cardigan");
            }
            plainShoes();
        }

        // ---- and everybody else ----

        private void clothes() {
            switch (outfit) {
                case Looks.GAKURAN, Looks.GAKURAN_OPEN -> {
                    put(Slot.TOP, outfit == Looks.GAKURAN ? "gakuran ~gakuran | #school+boys | #school" : "~gakuran_open ~open_gakuran | ~gakuran | #school+boys | #school");
                    school("school_trousers ~school_trouser | #school");
                }
                case Looks.BLAZER -> {
                    Garment jacket = put(Slot.OUTER, "~blazer | #school+formal");
                    if (jacket == null) put(Slot.TOP, "~blazer | #school+formal | #school");
                    else put(Slot.TOP, "~school_shirt ~school_blouse | ~school_knit ~school_vest | work_shirt_tie");
                    school(girl ? "pleated_skirt ~pleat ~school_skirt | #school+girls | #school" : "school_trousers ~school_trouser | #school");
                }
                case Looks.SAILOR -> {
                    put(Slot.TOP, "~sailor | #school+girls | #school");
                    school("pleated_skirt ~pleat ~school_skirt | #school+girls | #school");
                }
                case Looks.SUIT -> office();
                case Looks.BLOUSE -> {
                    if (in(3)) home();
                    else office();
                }
                case Looks.CARDIGAN -> {
                    if (age == OLD) home();
                    else {
                        put(Slot.TOP, girl ? "work_soft_blouse work_shirt" : "work_shirt");
                        put(Slot.OUTER, "work_cardigan ~cardigan");
                        casualBottom();
                        plainShoes();
                    }
                }
                case Looks.OVERALLS -> {
                    put(Slot.TOP, "work_ramen_tee work_flannel ~tee ~striped");
                    put(Slot.BOTTOM, "work_dungarees");
                    plainShoes();
                }
                case Looks.HOODIE -> {
                    if (own(Slot.TOP, "~hoodie ~hoody | ~sweat") == null && own(Slot.OUTER, "~hoodie ~hoody | ~sweat") != null) put(Slot.TOP, "~tee | work_ramen_tee");
                    else if (p.garment(Slot.TOP) == null) own(Slot.TOP, "#street | work_track_top");
                    street();
                }
                case Looks.BOMBER -> {
                    put(Slot.TOP, "~tee | work_ramen_tee");
                    own(Slot.OUTER, "~bomber ~souvenir ~varsity | #street | work_delivery_jacket");
                    street();
                }
                case Looks.TRACKSUIT -> {
                    own(Slot.TOP, "work_track_top ~track #sport");
                    match(Slot.BOTTOM, Slot.TOP, "work_track_pants ~track | #sport");
                    put(Slot.SHOES, "work_trainers #sport #street");
                    put(Slot.SOCKS, "#sport");
                }
                case Looks.GI -> {
                    own(Slot.TOP, "work_gi");
                    p.wear("work_gi_trousers", p.colour(Slot.TOP) == 4 ? 1 : 0);
                    if (!in(3)) p.wear("work_gi", r.nextInt(4)).wear("work_gi_trousers", 0); // (mostly white; whatever belt they've got to)
                }
                case Looks.DRESS -> {
                    if (in(8)) {
                        own(Slot.TOP, "work_yukata");
                        put(Slot.SHOES, "work_geta");
                        return;
                    }
                    if (in(2) && own(Slot.TOP, "~dress") != null) {
                        put(Slot.SHOES, "work_pumps #street #home");
                        return;
                    }
                    own(Slot.TOP, "work_soft_blouse");
                    put(Slot.BOTTOM, "work_long_skirt work_long_skirt ~midi ~long_skirt");
                    put(Slot.SHOES, "work_pumps work_trainers #street");
                }
                default -> { // a T-shirt
                    if (age != YOUNG) home();
                    else {
                        own(Slot.TOP, "~tee #street #street+summer | work_ramen_tee work_polo");
                        street();
                    }
                }
            }
        }

        private void school(String bottom) {
            put(Slot.BOTTOM, bottom);
            Garment top = p.garment(Slot.TOP), low = p.garment(Slot.BOTTOM);
            if (top != null && low != null && outfit != Looks.SAILOR) p.wear(low.id(), Math.max(0, nearest(low, top.colour(p.colour(Slot.TOP))[0])));
            put(Slot.SOCKS, "#school");
            put(Slot.SHOES, "loafers ~loafer #school");
            if (in(3)) put(Slot.BAG, "#school");
        }

        private void street() {
            casualBottom();
            put(Slot.SOCKS, "#street");
            plainShoes();
            if (in(4)) put(Slot.HEAD, "#street");
            if (in(6)) put(Slot.NECK, "#street");
            if (in(6)) put(Slot.EARS, "#street");
        }

        /** Glasses for some, a bag for some, a pass round the neck in the office, something on the feet whatever happens. */
        private void extras() {
            if (p.garment(Slot.TOP) == null) put(Slot.TOP, girl ? "work_blouse work_soft_blouse" : "work_shirt");
            if (p.garment(Slot.BOTTOM) == null && wearing(girl ? "work_soft_blouse" : "work_shirt")) put(Slot.BOTTOM, "work_chinos");
            if (in(age == OLD || job == TEACHER || job == LAB || job == DOCTOR ? 3 : 8)) put(Slot.EYES, "~glasses ~specs ~frames | #formal #home");
            if ((job == OFFICE || job == LAB) && in(3) && !wearing("work_shirt_tie") && !wearing("work_blouse")) put(Slot.NECK, "work_lanyard");
            if (job == OFFICE && in(3)) put(Slot.BAG, "#formal #work+formal");
            if (p.garment(Slot.SOCKS) == null) put(Slot.SOCKS, job == NONE ? "#home #street" : "#formal #work #home");
            if (p.garment(Slot.SHOES) == null && outfit != Looks.GI) plainShoes();
        }
    }
}
