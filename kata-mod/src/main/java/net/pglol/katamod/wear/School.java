package net.pglol.katamod.wear;

import java.util.ArrayList;
import java.util.List;

import net.pglol.katamod.wear.Paint.Area;

import static net.pglol.katamod.wear.Paint.*;
import static net.pglol.katamod.wear.Rail.in;

/**
 * The high school wardrobe. Tops stand no more than half a pixel off the body, jackets 0.7 or more, so any jacket goes over any top;
 * what's for the neck looks at what's already on, and lies on that (see front). Everything's squared up, and its slants go in steps.
 */
final class School {
    private School() {}

    private static final int WHITE = 0xEFECE6, GOLD = 0xC9A45A, SILVER = 0xB9BDC6, PEARL = 0xC4C0B6;
    private static final Limb[] UPPER = {Limb.ARM_R, Limb.ARM_L}, LOWER = {Limb.FOREARM_R, Limb.FOREARM_L}, THIGHS = {Limb.THIGH_R, Limb.THIGH_L}, SHINS = {Limb.SHIN_R, Limb.SHIN_L};
    /** How freely a tie or a ribbon hangs, and how the next one on knows it, to take it off first. */
    private static final float TIED = 0.21f;

    static void hang() {
        tops();
        jackets();
        bottoms();
        necks();
        feet();
    }

    private static void tops() {
        Rail.add("gakuran", "Gakuran", Slot.TOP, 0, "school starter boys", (p, c) -> gakuran(p, c, 12.5, false), in("Black", 0x292B36, GOLD), in("Navy", 0x2B3652, SILVER), in("Charcoal", 0x474A54, GOLD));
        Rail.add("school_gakuran_plain", "Gakuran, hidden buttons", Slot.TOP, 6400, "school formal boys", (p, c) -> gakuran(p, c, 12.5, true), in("Navy", 0x2B3652, 0x161C2E), in("Black", 0x292B36, 0x14151B), in("Grey", 0x676B76, 0x353840));
        Rail.add("school_gakuran_short", "Gakuran, cut short", Slot.TOP, 7200, "school street boys", (p, c) -> gakuran(p, c, 10.2, false), in("Black", 0x292B36, GOLD), in("White", 0xE2DFD8, GOLD), in("Wine", 0x55283A, SILVER));
        Rail.add("school_gakuran_hoodie", "Gakuran over a hoodie", Slot.TOP, 9800, "school street boys", School::gakuranHoodie, in("Red", 0x292B36, 0xA83A36, GOLD), in("Grey", 0x292B36, 0x9A9CA3, GOLD), in("Cream", 0x2B3652, 0xDCD0B8, SILVER), in("Mustard", 0x292B36, 0xC08F38, GOLD));
        Rail.add("school_shirt", "Shirt, tucked in", Slot.TOP, 0, "school starter formal", School::shirt, in("White", WHITE), in("Pale blue", 0xC4D3E4), in("Cream", 0xE9DFC8));
        Rail.add("school_shirt_loose", "Shirt with rolled sleeves and a loose tie", Slot.TOP, 2800, "school", School::shirtLoose, in("White, red tie", WHITE, 0x8C2F36, 0xC9B27A), in("White, navy tie", WHITE, 0x2C3A5E, 0xA9B4C8), in("Blue, green tie", 0xBFD0E2, 0x2F5547, 0xC9B27A));
        Rail.add("school_shirt_summer", "Summer shirt", Slot.TOP, 0, "school starter summer", School::shirtSummer, in("White", WHITE, WHITE), in("Navy trim", WHITE, 0x2F3E63), in("Pale blue", 0xC4D3E4, 0xEDEAE3));
        Rail.add("school_polo", "Polo shirt", Slot.TOP, 1800, "school summer", School::polo, in("White", WHITE, 0x2F3E63), in("Navy", 0x33426A, 0xE6E3DC), in("Sky", 0xA9C4DC, WHITE), in("Maroon", 0x762E3A, 0xE6E3DC));
        Rail.add("school_sailor_summer", "Sailor top, summer", Slot.TOP, 0, "school starter summer girls", (p, c) -> sailor(p, c, false, false), in("Navy and red", WHITE, 0x2C3856, 0xF0EDE6, 0xB23B3F), in("Teal", WHITE, 0x2F6468, 0xF0EDE6, 0xE0B04E), in("Grey and blue", WHITE, 0x6C7686, 0xF0EDE6, 0x35548C));
        Rail.add("school_sailor_winter", "Sailor top, winter", Slot.TOP, 0, "school starter winter girls", (p, c) -> sailor(p, c, true, false), in("Navy", 0x303B5C, 0x232B45, 0xE8E4DC, 0xB23B3F), in("Black", 0x2F3039, 0x1F2027, 0xC9A45A, 0x8F2C38), in("Wine", 0x5A2B38, 0x45202C, 0xE8E4DC, 0xE6DCC6));
        Rail.add("school_sailor_buttoned", "Sailor top, buttoned", Slot.TOP, 4200, "school girls", (p, c) -> sailor(p, c, true, true), in("White", WHITE, 0x2C3856, 0xF0EDE6, 0xB23B3F), in("Grey", 0xA9ACB3, 0x4A4D58, 0xE8E4DC, 0x8F2C38), in("Navy", 0x303B5C, WHITE, 0x303B5C, 0xC9A45A));
        Rail.add("school_vest", "Knit vest over a shirt", Slot.TOP, 0, "school starter", (p, c) -> jumper(p, c, false, false), in("Cream", 0xDCCFB4, 0x34456A, 0x8F3A3E), in("Navy", 0x33405F, 0xB8BECB, 0x8F3A3E), in("Grey", 0x8D9097, 0x3B4660, 0xE2DFD8), in("Bottle green", 0x2F4E43, 0xCDB980, 0xCDB980));
        Rail.add("school_vest_diamond", "Diamond vest over a shirt", Slot.TOP, 3800, "school", (p, c) -> jumper(p, c, false, true), in("Navy", 0x33405F, 0x8F3A3E, 0xDCCFB4), in("Camel", 0xB98F5E, 0x5A3D28, 0xE9DFC8), in("Green", 0x2F4E43, 0xCDB980, 0x8F3A3E));
        Rail.add("school_jumper", "V-neck jumper", Slot.TOP, 3600, "school winter", (p, c) -> jumper(p, c, true, false), in("Navy", 0x33405F, 0xB8BECB, 0x8F3A3E), in("Camel", 0xB98F5E, 0x7A5636, 0xE9DFC8), in("Grey", 0x8D9097, 0x3B4660, 0x3B4660), in("Wine", 0x6E2C3A, 0xD8C9A6, 0xD8C9A6), in("Cream", 0xDCCFB4, 0x34456A, 0x8F3A3E));
        Rail.add("school_sweatshirt", "School sweatshirt", Slot.TOP, 2900, "school", School::sweatshirt, in("Grey", 0x9A9CA3, 0x34456A), in("Navy", 0x33405F, 0xD9CDA6), in("Green", 0x3A5B4B, 0xE0D3B0), in("Cream", 0xE0D6C0, 0x8F3A3E));
        Rail.add("school_hoodie", "School hoodie", Slot.TOP, 4200, "school street", School::hoodie, in("Grey", 0x9A9CA3, 0xE9E6DF), in("Navy", 0x33405F, 0xE9E6DF), in("Green", 0x3A5B4B, 0xE0D3B0), in("Maroon", 0x702F3A, 0xE9E6DF), in("Black", 0x30313A, 0xC8C9CE));
        Rail.add("school_pe_shirt", "PE T-shirt", Slot.TOP, 0, "school sport starter summer", School::peShirt, in("Navy trim", 0xF0EEE9, 0x2F3E63), in("Red trim", 0xF0EEE9, 0xA83A3C), in("Green trim", 0xF0EEE9, 0x2F6B4F));
        Rail.add("school_football_shirt", "Football shirt", Slot.TOP, 3900, "school sport", (p, c) -> kit(p, c, true), in("Blue, 10", 0x2D5596, 0xEDEAE3, 0xEDEAE3, 10), in("Red, 7", 0xA8332F, 0xEDEAE3, 0xEDEAE3, 7), in("Green, 9", 0x2E6B4A, 0xE0C25A, 0xE0C25A, 9), in("White, 11", 0xECEAE4, 0x2A2C36, 0x2A2C36, 11));
        Rail.add("school_basketball_vest", "Basketball vest", Slot.TOP, 3600, "school sport summer", (p, c) -> kit(p, c, false), in("Black, 23", 0x2D2E37, 0xC2483A, 0xEDEAE3, 23), in("White, 4", 0xECEAE4, 0x2F4F8C, 0x2F4F8C, 4), in("Purple, 8", 0x54407C, 0xD9B04C, 0xEDEAE3, 8), in("Orange, 15", 0xC96A2E, 0x2A2C36, 0xEDEAE3, 15));
        Rail.add("school_gi_top", "Training gi", Slot.TOP, 5800, "school sport traditional", (p, c) -> gi(p, c, true), in("White, white belt", 0xECE8DE, 0xD0CABA), in("White, black belt", 0xECE8DE, 0x2A2A31), in("White, brown belt", 0xECE8DE, 0x6A4630), in("Blue, black belt", 0x34548C, 0x26262C));
        Rail.add("school_kendo_top", "Kendo jacket", Slot.TOP, 6800, "school sport traditional", (p, c) -> gi(p, c, false), in("Indigo", 0x2F3A60), in("White", 0xE6E1D5), in("Black", 0x2F2F37));
    }

    private static void jackets() {
        Rail.add("school_gakuran_open", "Gakuran, worn open", Slot.OUTER, 7800, "school boys", (p, c) -> gakuranOpen(p, c[0], c[1], 0.72, 12.7), in("Black", 0x292B36, GOLD), in("Navy", 0x2B3652, SILVER), in("White", 0xE2DFD8, GOLD));
        Rail.add("school_gakuran_long", "Long gakuran, worn open", Slot.OUTER, 13800, "school street boys", School::gakuranLong, in("Black", 0x292B36, GOLD, 0x6E2C3A), in("White", 0xE2DFD8, GOLD, 0x2B3652), in("Wine", 0x55283A, SILVER, 0x292B36));
        Rail.add("school_blazer", "Blazer", Slot.OUTER, 0, "school starter formal", (p, c) -> blazer(p, c, 0), in("Navy", 0x303D60, GOLD, 0x303D60), in("Grey", 0x6E737E, 0x2E313A, 0x6E737E), in("Camel", 0xA98258, 0x5A3D28, 0xA98258), in("Green", 0x2F4A40, GOLD, 0x2F4A40), in("Wine", 0x5E2A36, GOLD, 0x5E2A36));
        Rail.add("school_blazer_open", "Blazer, worn open", Slot.OUTER, 0, "school starter", (p, c) -> blazer(p, c, 1), in("Navy", 0x303D60, GOLD, 0x303D60), in("Grey", 0x6E737E, 0x2E313A, 0x6E737E), in("Camel", 0xA98258, 0x5A3D28, 0xA98258), in("Black", 0x2D2E37, SILVER, 0x2D2E37));
        Rail.add("school_blazer_piped", "Blazer with piping", Slot.OUTER, 9200, "school formal", (p, c) -> blazer(p, c, 0), in("Navy and white", 0x303D60, GOLD, 0xE8E4DC), in("Wine and gold", 0x5E2A36, GOLD, 0xD8B96A), in("Black and red", 0x2D2E37, SILVER, 0xB23B3F), in("Cream and navy", 0xDCD0B8, GOLD, 0x303D60));
        Rail.add("school_blazer_double", "Double-breasted blazer", Slot.OUTER, 9800, "school formal", (p, c) -> blazer(p, c, 2), in("Navy", 0x303D60, GOLD, 0x303D60), in("Brown", 0x5C4536, 0x2E211A, 0x5C4536), in("Cream", 0xDCD0B8, GOLD, 0xDCD0B8), in("Grey", 0x6E737E, 0x2E313A, 0x6E737E));
        Rail.add("school_cardigan", "Oversized cardigan", Slot.OUTER, 4800, "school street", (p, c) -> cardigan(p, c, true), in("Cream", 0xDCCDAE, 0x7A5A3C), in("Camel", 0xB58A58, 0x5A3D28), in("Grey", 0x85888F, 0x33353C), in("Navy", 0x374466, 0xD9D5CC), in("Dusty pink", 0xC79A9C, 0xEFE8E0));
        Rail.add("school_cardigan_buttoned", "Cardigan, buttoned", Slot.OUTER, 3900, "school", (p, c) -> cardigan(p, c, false), in("Navy", 0x374466, 0xD9D5CC), in("Grey", 0x85888F, 0xE6E3DC), in("Camel", 0xB58A58, 0x5A3D28), in("Cream", 0xDCCDAE, 0x7A5A3C));
        Rail.add("school_hoodie_zip", "Zipped hoodie, worn open", Slot.OUTER, 4900, "school street", School::hoodieZip, in("Grey", 0x8F929A, 0xE9E6DF), in("Black", 0x30313A, 0xB23B3F), in("Navy", 0x33405F, 0xE9E6DF), in("Green", 0x3A5B4B, 0xE0D3B0));
        Rail.add("school_duffle", "Duffle coat", Slot.OUTER, 14800, "school winter outdoor", School::duffle, in("Camel", 0xB08A58, 0x4A3222, 0xE2D6BC), in("Navy", 0x303B5A, 0xB98F5E, 0xE2D6BC), in("Charcoal", 0x4A4D56, 0xB98F5E, 0xA9A49A), in("Bottle green", 0x2F4A40, 0xB98F5E, 0xD8C9A6));
        Rail.add("school_pea_coat", "Short winter coat", Slot.OUTER, 12600, "school winter outdoor", School::peaCoat, in("Navy", 0x303B5A, 0x171C2C), in("Grey", 0x7A7D86, 0x33353D), in("Camel", 0xB08A58, 0x4A3222));
        Rail.add("school_track_top", "Track top", Slot.OUTER, 0, "school sport starter", (p, c) -> trackTop(p, c, true), in("Navy", 0x2D3A62, 0xEDEAE3), in("Maroon", 0x762E3A, 0xEDEAE3), in("Green", 0x2F6450, 0xE9D9A0), in("Blue", 0x3A68A8, 0xEDEAE3), in("Black", 0x2D2E37, 0xC2483A));
        Rail.add("school_track_top_plain", "Track top, plain", Slot.OUTER, 2600, "school sport", (p, c) -> trackTop(p, c, false), in("Maroon", 0x762E3A, 0xEDEAE3), in("Navy", 0x2D3A62, 0xEDEAE3), in("Green", 0x2F6450, 0xEDEAE3));
    }

    private static void bottoms() {
        Rail.add("school_trousers", "School trousers", Slot.BOTTOM, 0, "school starter", School::trousers, in("Black", 0x2B2D38), in("Navy", 0x2D3855), in("Grey", 0x62666F), in("Khaki", 0x8D7B5E));
        Rail.add("school_trousers_rolled", "Tapered trousers, rolled", Slot.BOTTOM, 3800, "school street", School::rolled, in("Black", 0x2D2E38, 0x676A76), in("Grey", 0x6C7079, 0xA6A9B0), in("Navy", 0x303B5A, 0x7482A4), in("Beige", 0xB09C78, 0xDCCFB4));
        Rail.add("school_trousers_wide", "Wide trousers", Slot.BOTTOM, 4600, "school street boys", School::wide, in("Black", 0x2B2D38, GOLD), in("Wine", 0x55283A, GOLD), in("White", 0xE2DFD8, GOLD), in("Grey", 0x62666F, SILVER));
        Rail.add("pleated_skirt", "Pleated skirt", Slot.BOTTOM, 0, "school starter girls", (p, c) -> skirt(p, c, 6, 5, LINES), in("Navy", 0x303B5A, 0xC9CED8), in("Grey", 0x6B7079, 0xD9D6CE), in("Black", 0x2D2E37, 0x9A3A42));
        Rail.add("school_skirt_plain", "Box-pleated skirt", Slot.BOTTOM, 2600, "school girls", School::boxSkirt, in("Navy", 0x303B5A), in("Grey", 0x6B7079), in("Camel", 0xB79869), in("Wine", 0x6A2E3A));
        Rail.add("school_skirt_check", "Checked skirt", Slot.BOTTOM, 0, "school starter girls", (p, c) -> skirt(p, c, 6, 5, CHECK), in("Red", 0x8C343C, 0x33304A, 0xDAC48A), in("Grey", 0x8A8D95, 0x4A4D58, 0xB05A60), in("Navy", 0x3A4C78, 0x1F2944, 0xC9B27A), in("Green", 0x3B6252, 0x1E332C, 0xD9CDA6), in("Camel", 0xBB9C6C, 0x6B4A33, 0xEFE6D2));
        Rail.add("school_skirt_knee", "Pleated skirt, below the knee", Slot.BOTTOM, 2900, "school girls", (p, c) -> skirt(p, c, 8.5, 4, PLAIN), in("Navy", 0x303B5A), in("Charcoal", 0x484B54), in("Brown", 0x5C4536));
        Rail.add("school_skirt_knee_check", "Checked skirt, below the knee", Slot.BOTTOM, 3400, "school girls", (p, c) -> skirt(p, c, 8.5, 4, CHECK), in("Navy", 0x3A4C78, 0x1F2944, 0xC9B27A), in("Wine", 0x743340, 0x2E1A26, 0xCFC3A8), in("Grey", 0x8A8D95, 0x4A4D58, 0x4F74A8));
        Rail.add("school_skirt_long", "Long skirt", Slot.BOTTOM, 4200, "school street girls", (p, c) -> skirt(p, c, 10.5, 3, PLAIN), in("Navy", 0x2D3855), in("Black", 0x2D2E37), in("Wine", 0x55283A));
        Rail.add("school_shorts", "School shorts", Slot.BOTTOM, 2400, "school summer", School::shorts, in("Navy", 0x303B5A), in("Grey", 0x6B6F79), in("Khaki", 0x9C8864), in("Black", 0x2D2E37));
        Rail.add("school_pe_shorts", "PE shorts", Slot.BOTTOM, 0, "school sport starter summer", (p, c) -> gameShorts(p, c, 5, 0.45), in("Navy", 0x33426A, 0xEDEAE3), in("Maroon", 0x762E3A, 0xEDEAE3), in("Green", 0x2F6450, 0xEDEAE3));
        Rail.add("school_football_shorts", "Football shorts", Slot.BOTTOM, 2200, "school sport", (p, c) -> gameShorts(p, c, 5.5, 0.6), in("White", 0xE8E6E0, 0x2D5596), in("Blue", 0x2D5596, 0xEDEAE3), in("Red", 0xA8332F, 0xEDEAE3), in("Black", 0x2D2E37, 0xEDEAE3));
        Rail.add("school_basketball_shorts", "Basketball shorts", Slot.BOTTOM, 2800, "school sport summer", (p, c) -> gameShorts(p, c, 6, 0.8), in("Black", 0x2D2E37, 0xC2483A), in("White", 0xE8E6E0, 0x2F4F8C), in("Purple", 0x54407C, 0xD9B04C), in("Orange", 0xC96A2E, 0x2A2C36));
        Rail.add("school_track_bottoms", "Track bottoms", Slot.BOTTOM, 0, "school sport starter", School::trackBottoms, in("Navy", 0x2D3A62, 0xEDEAE3), in("Maroon", 0x762E3A, 0xEDEAE3), in("Green", 0x2F6450, 0xE9D9A0), in("Blue", 0x3A68A8, 0xEDEAE3), in("Black", 0x2D2E37, 0xC2483A));
        Rail.add("school_gi_trousers", "Gi trousers", Slot.BOTTOM, 3400, "school sport traditional", School::giTrousers, in("White", 0xECE8DE), in("Blue", 0x34548C), in("Black", 0x2F2F37));
        Rail.add("school_hakama", "Kendo hakama", Slot.BOTTOM, 8800, "school sport traditional", School::hakama, in("Indigo", 0x2D375A), in("Black", 0x2F2F37), in("White", 0xE2DDD0));
    }

    private static void necks() {
        Rail.add("school_tie", "School tie", Slot.NECK, 0, "school starter formal", (p, c) -> tie(p, c, false), in("Wine", 0x7E2C36, 0xD0B676), in("Navy", 0x2C3A5E, 0xB4BDCC), in("Green", 0x2F5547, 0xD0B676), in("Black", 0x2D2E37, 0x6C6F7A), in("Blue", 0x3F66A0, 0xE6E2D8));
        Rail.add("school_tie_loose", "School tie, loosened", Slot.NECK, 0, "school starter", (p, c) -> tie(p, c, true), in("Wine", 0x7E2C36, 0xD0B676), in("Navy", 0x2C3A5E, 0xB4BDCC), in("Green", 0x2F5547, 0xD0B676), in("Black", 0x2D2E37, 0x6C6F7A));
        Rail.add("school_bow", "School bow", Slot.NECK, 0, "school starter girls", (p, c) -> bow(p, c, true), in("Red", 0xA8353C, 0xD8C07E), in("Navy", 0x3A4C7A, 0xC9CED8), in("Pink", 0xC88490, 0x8C4A5A), in("Green", 0x35604F, 0xD8C07E));
        Rail.add("school_bow_small", "School bow, small", Slot.NECK, 1500, "school", (p, c) -> bow(p, c, false), in("Red", 0xA8353C, 0xA8353C), in("Black", 0x33343E, 0x33343E), in("Navy", 0x3A4C7A, 0x3A4C7A), in("Yellow", 0xD2A443, 0xD2A443));
        Rail.add("school_ribbon", "Ribbon tie", Slot.NECK, 0, "school starter girls", School::ribbon, in("Red", 0xA8353C), in("Navy", 0x3A4C7A), in("Yellow", 0xD2A443), in("Black", 0x33343E));
        Rail.add("school_scarf", "Winter scarf", Slot.NECK, 2600, "school winter outdoor", (p, c) -> scarf(p, c, true), in("Red check", 0xA23A3A, 0x39303E, 0xE0D3B4), in("Grey", 0x8C8F97, 0x5D616B, 0xDAD7CF), in("Navy stripe", 0x3A4C7A, 0xD9D5CA, 0xD9D5CA), in("Cream", 0xDDD0B4, 0xA98B62, 0x7C5B3C));
        Rail.add("school_scarf_loose", "Scarf, hanging loose", Slot.NECK, 2600, "school winter street", (p, c) -> scarf(p, c, false), in("Navy stripe", 0x3A4C7A, 0xD9D5CA, 0xD9D5CA), in("Red", 0xA23A3A, 0x8A2E30, 0xE0D3B4), in("Mustard", 0xC08F38, 0x94692A, 0xEFE6D2));
    }

    private static void feet() {
        Rail.add("school_socks_knee", "Knee socks", Slot.SOCKS, 0, "school starter", School::kneeSocks, in("Navy", 0x2D3855, 0x4A5A80), in("Black", 0x2B2C34, 0x4C4E58), in("White", 0xECEAE4, 0xCFCCC4), in("Navy, white band", 0x2D3855, 0xE6E2DA));
        Rail.add("school_socks_crew", "Crew socks", Slot.SOCKS, 0, "school sport starter", School::crewSocks, in("White", 0xECEAE4, 0x34456A), in("White, red stripe", 0xECEAE4, 0xB23B3F), in("Black", 0x2D2E37, 0xD9D6CE), in("Grey", 0x8D9097, 0xE6E3DC));
        Rail.add("school_socks_loose", "Loose socks", Slot.SOCKS, 1600, "school street girls", School::looseSocks, in("White", 0xEFECE6), in("Cream", 0xE2D7BF), in("Black", 0x3A3B45));
        Rail.add("school_tights", "Tights", Slot.SOCKS, 1500, "school winter", School::tights, in("Black", 0x302E37), in("Navy", 0x303B5A), in("Brown", 0x4A352C), in("Grey", 0x6C6E77));
        Rail.add("school_kneepads", "Volleyball kneepads", Slot.SOCKS, 2400, "school sport", School::kneepads, in("Black", 0x30313A, 0xECEAE4), in("White", 0xE4E1DA, 0xECEAE4), in("Blue", 0x35548C, 0xECEAE4));
        Rail.add("loafers", "Loafers", Slot.SHOES, 0, "school starter formal", School::loafers, in("Brown", 0x5F3A28), in("Black", 0x2F2F38), in("Oxblood", 0x652E30));
        Rail.add("school_lace_shoes", "Laced leather shoes", Slot.SHOES, 6200, "school formal", School::laced, in("Black", 0x2F2F38), in("Brown", 0x6A4630), in("Tan", 0xA47848));
        Rail.add("school_indoor_shoes", "Indoor shoes", Slot.SHOES, 0, "school starter", (p, c) -> indoor(p, c, true), in("Red toe", 0xEFEDE7, 0xB23B3F), in("Blue toe", 0xEFEDE7, 0x3A5E9C), in("Green toe", 0xEFEDE7, 0x3B7A58), in("Yellow toe", 0xEFEDE7, 0xD6A83E));
        Rail.add("school_indoor_laced", "Indoor shoes, laced", Slot.SHOES, 1900, "school", (p, c) -> indoor(p, c, false), in("Red", 0xEFEDE7, 0xB23B3F), in("Blue", 0xEFEDE7, 0x3A5E9C), in("Green", 0xEFEDE7, 0x3B7A58));
        Rail.add("school_trainers", "School trainers", Slot.SHOES, 0, "school sport starter", (p, c) -> trainer(p, c), in("White", 0xECEAE4, 0x3A5E9C, 0xF3F1EC), in("Navy", 0x33426A, 0xE6E3DC, 0xF0EEE8), in("Black and red", 0x30313A, 0xB23B3F, 0xECEAE4), in("Grey", 0x9A9DA4, 0xC7793A, 0xECEAE4));
        Rail.add("school_court_boots", "Basketball boots", Slot.SHOES, 6900, "school sport", School::courtBoots, in("Red", 0xB23B3F, 0x2D2E37, 0xF0EEE8), in("White", 0xECEAE4, 0x54407C, 0xF0EEE8), in("Black", 0x30313A, 0xC96A2E, 0xF0EEE8));
    }

    // ---- cutting and sewing ----

    /** -1 for what's on the body's right, 1 for its left. */
    private static int side(Limb l) {
        return l == Limb.ARM_R || l == Limb.FOREARM_R || l == Limb.THIGH_R || l == Limb.SHIN_R ? -1 : 1;
    }

    /** A box given as it is on the right; on the left (s 1), the same mirrored. */
    private static Box on(Paint p, Limb l, int s, double x, double y, double z, double w, double h, double d) {
        return p.box(l, s < 0 ? x : -x - w, y, z, w, h, d);
    }

    private static Box on(Paint p, Limb l, double x, double y, double z, double w, double h, double d) {
        return on(p, l, side(l), x, y, z, w, h, d);
    }

    /** Cloth round a leg, kept narrow on the inside so that the two legs are told apart. */
    private static Box leg(Paint p, Limb l, double out, double y0, double y1) {
        return on(p, l, -2 - out, y0, -2 - out, 3.85 + out, y1 - y0, 4 + 2 * out);
    }

    private static boolean pale(int rgb) {
        return (rgb >> 8 & 255) > 190;
    }

    /** As Paint's, but what's pale already goes whiter and not yellower, and isn't shaded to a dull grey. */
    private static int mul(int rgb, float k) {
        return !pale(rgb) ? Paint.mul(rgb, k) : k > 1 ? mix(rgb, 0xFFFFFF, Math.min(0.5f, (k - 1) * 2)) : Paint.mul(rgb, 1 - (1 - k) * 0.72f);
    }

    /** Plain cloth: one colour in whole Minecraft pixels, here and there one a shade darker, and a darker row along the bottom. */
    private static Box sew(Box b, int rgb) {
        int at = Math.round(b.x * 6 + b.y * 10 + b.z * 14);
        boolean ends = b.limb != Limb.CHEST && b.limb != Limb.ARM_R && b.limb != Limb.ARM_L && b.limb != Limb.THIGH_R && b.limb != Limb.THIGH_L; // (the rest go on below)
        for (int f = 0; f < 6; f++) {
            int n = b.across(f), m = b.down(f);
            float lit = f == TOP ? 1.07f : f == BOTTOM ? 0.68f : f == BACK ? 0.96f : 1;
            for (int j = 0; j < m; j++) for (int i = 0; i < n; i++) {
                int h = (i / 2 + 3 * f + at) * 0x45D9F3B ^ (j / 2 + at) * 0x119DE1F3;
                float k = ends && f < TOP && m > 6 && j >= m - 2 ? 0.9f : !pale(rgb) && n * m > 20 && (h >>> 13 & 7) == 0 ? 0.96f : 1;
                b.px(f, i, j, mul(rgb, k * lit));
            }
        }
        return b;
    }

    /** A piece cut to a shape, built up of square steps (see cut). */
    private record Piece(List<Box> rows, int s, boolean back) {
        private int face() {
            return back ? BACK : FRONT;
        }

        Piece sew(int rgb) {
            for (Box b : rows) School.sew(b, rgb);
            return this;
        }

        /** A line down it, this many pixels in from the inner edge (below 0, from the outer: -1 the edge itself). */
        Piece line(int in, int rgb) {
            int was = 0;
            for (int q = 0; q < rows.size(); q++) {
                Box b = rows.get(q);
                int n = b.pw, i = in >= 0 ? in : n + in;
                if (i < 0 || i >= n) continue;
                if (s > 0 == back) i = n - 1 - i;
                b.rect(face(), i, 0, i, b.ph - 1, rgb);
                // (and along the step from the one above)
                int here = Math.round(2 * (back ? b.x + b.w : b.x)) * (back ? -1 : 1) + i;
                if (q > 0) for (int x = Math.min(was, here); x <= Math.max(was, here); x++) b.px(face(), i + x - here, 0, rgb);
                was = here;
            }
            return this;
        }

        /** Its lower edge, step by step. */
        Piece hem(int rgb) {
            for (int q = 0; q < rows.size(); q++) {
                Box b = rows.get(q), next = q + 1 < rows.size() ? rows.get(q + 1) : null;
                for (int i = 0; i < b.pw; i++) {
                    double x = back ? b.x + b.w - (i + 0.5) * b.w / b.pw : b.x + (i + 0.5) * b.w / b.pw;
                    if (next == null || x < next.x || x > next.x + next.w) b.px(face(), i, b.ph - 1, rgb);
                }
            }
            return this;
        }

        /** Across it, this many pixels down. */
        Piece row(int j, int rgb) {
            for (Box b : rows) {
                if (j < b.ph) {
                    b.rect(face(), 0, j, b.pw - 1, j, rgb);
                    break;
                }
                j -= b.ph;
            }
            return this;
        }

        Piece hang(float k) {
            Box top = rows.get(0);
            for (Box b : rows) b.about(top.px, top.y, top.pz).hang(k);
            return this;
        }

        Piece small() {
            for (Box b : rows) b.small();
            return this;
        }
    }

    /**
     * A flat piece of any shape, in square steps: four corners of its outer face (x y z), the top inner, top outer, bottom inner and bottom
     * outer, as they are on the body's right; s 1 mirrors it. d thick, inwards. In front or behind: by its z.
     */
    private static Piece cut(Paint p, Limb l, int s, double d, double... q) {
        double y0 = Math.min(q[1], q[4]), y1 = Math.max(q[7], q[10]), h = y1 - y0;
        int rows = Math.max(1, (int) Math.round(h / (h < 3.2 ? 0.5 : 1)));
        boolean back = q[2] + q[8] > 0;
        List<Box> made = new ArrayList<>();
        int[] loop = {0, 3, 9, 6, 0};
        double lo = 0, hi = 0, zz = 0, from = y0;
        for (int i = 0; i <= rows; i++) {
            double y = y0 + (i + 0.5) * h / rows, a = 99, b = -99, t = (i + 0.5) / rows, z = (q[2] + q[5]) / 2 * (1 - t) + (q[8] + q[11]) / 2 * t;
            if (i < rows) {
                for (int e = 0; e < 4; e++) {
                    double ya = q[loop[e] + 1], yb = q[loop[e + 1] + 1];
                    if (Math.abs(ya - yb) < 1e-6 || y < Math.min(ya, yb) || y > Math.max(ya, yb)) continue;
                    double x = q[loop[e]] + (q[loop[e + 1]] - q[loop[e]]) * (y - ya) / (yb - ya);
                    a = Math.min(a, x);
                    b = Math.max(b, x);
                }
                if (a > b) continue;
                a = Math.round(a * 2) / 2.0;
                b = Math.max(a + 0.5, Math.round(b * 2) / 2.0);
            }
            double here = y0 + i * h / rows;
            if (i > 0 && hi > lo && (i == rows || a != lo || b != hi || Math.abs(z - zz) > 0.14)) {
                made.add(p.box(l, s < 0 ? lo : -hi, from, back ? zz - d : zz, hi - lo, here - from, d));
                hi = lo;
            }
            if (hi <= lo) {
                lo = a;
                hi = b;
                zz = z;
                from = here;
            }
        }
        return new Piece(made, s, back);
    }

    /** A line across the face of a piece, this many pixels down (below 0: up from the bottom). */
    private static Box across(Box b, int f, int j, int rgb) {
        int y = j < 0 ? b.down(f) + j : j, n = b.across(f);
        for (int i = 0; i < n; i++) if (y >= 0 && y < b.down(f) && b.faces[f][y * n + i] != 0) b.px(f, i, y, rgb);
        return b;
    }

    /** All the way round, leaving open what's open. */
    private static Box round(Box b, int j, int rgb) {
        for (int f : ROUND) across(b, f, j, rgb);
        return b;
    }

    /** One fold: whole pixels a shade darker, going down in steps. */
    private static void fold(Box b, int f, int i, int j, int l, int way, int rgb) {
        for (int s = 0; s < l; s++) for (int q = 0; q < 4; q++) {
            int x = i + way * s * 2 + (q & 1), y = j + s * 2 + (q >> 1);
            if (x >= 0 && x < b.across(f) && y < b.down(f) && b.faces[f][y * b.across(f) + x] != 0) b.px(f, x, y, mul(rgb, pale(rgb) ? 0.92f : 0.88f));
        }
    }

    /** Ribbing: raised and sunk by turns. */
    private static Box ribs(Box b, int rgb) {
        sew(b, rgb);
        for (int f = 0; f < 4; f++) for (int j = 0; j < b.down(f); j++) for (int i = 0; i < b.across(f); i++) b.px(f, i, j, mul(rgb, i % 2 == 0 ? 1.06f : 0.84f));
        return b;
    }

    /** Knitted: thick cables down the wider faces, crossing over by turns. */
    private static Box knit(Box b, int rgb) {
        sew(b, rgb);
        for (int f = 0; f < 4; f++) {
            int n = b.across(f), m = b.down(f);
            if (n < 8) {
                for (int i = 1; i < n; i += 3) b.rect(f, i, 0, i, m - 1, mul(rgb, 0.9f));
                continue;
            }
            int cables = n > 11 ? 2 : 1;
            for (int s = 0; s < cables; s++) for (int j = 0; j < m; j++) {
                int c = cables == 1 ? n / 2 - 2 : s == 0 ? n / 4 - 2 : n - n / 4 - 2;
                b.px(f, c - 1, j, mul(rgb, 0.86f)).px(f, c + 4, j, mul(rgb, 0.86f));
                for (int i = 0; i < 4; i++) b.px(f, c + i, j, mul(rgb, i < 2 == (j / 3 % 2 == 0) ? 1.09f : 0.97f));
            }
        }
        return b;
    }

    /** How wide the front stands open: a at the neck, b at y 8, c at the hem; and below "to", not at all. */
    private record Front(double a, double b, double c, double hem, double to) {
        double at(double y) {
            if (y > to) return -1;
            double low = Math.min(8, to), v = y < low ? a + (b - a) * Math.max(0, y) / low : hem <= 8 ? b : b + (c - b) * (y - 8) / (hem - 8);
            return Math.max(0.5, Math.round(v * 2) / 2.0);
        }
    }

    private static final Front SHUT = new Front(-1, -1, -1, 12, 0);

    /** Open to the hem. */
    private static Front opened(double a, double b, double c, double hem) {
        return new Front(a, b, c, hem, 99);
    }

    /** Open only down to a point. */
    private static Front vee(double a, double to) {
        return new Front(a, 0.5, 0, 12, to);
    }

    /** Cuts the front of a piece away. */
    private static Box openUp(Box b, Front o) {
        for (int j = 0; j < b.ph; j++) {
            double wide = o.at(b.y + (j / 2 * 2 + 1.0) * b.h / b.ph);
            for (int i = 0; i < b.pw; i++) {
                if (Math.abs((i + 0.5) / b.pw - 0.5) * b.w >= wide) continue;
                b.hole(FRONT, i, j);
                if (j == b.ph - 1) b.hole(BOTTOM, i, 0);
                if (j == 0) b.hole(TOP, i, b.pd - 1);
            }
        }
        return b;
    }

    /** Skin where a collar's open. */
    private static void neck(Paint p, Front o) {
        for (int y = 0; y < 12; y++) for (int x = 0; x < 16; x++) if (Math.abs(x + 0.5 - 8) / 2 < o.at(y / 2.0 + 0.25) + 0.5) p.px(Area.BODY, UNDER, FRONT, x, y, mul(p.flesh, y < 2 ? 0.86f : 0.95f));
    }

    /**
     * The body of a garment: chest, hips and, if it's asked for, a hem that stands a step further off. This far out and down to the hem, its front
     * cut as it's told; and the flat of it underneath. how: how many folds (0 to 2).
     */
    private static Box[] body(Paint p, int rgb, double out, double hem, Front o, int how, boolean edge) {
        // a top goes into a hakama, and no further than the start of a skirt
        boolean skirt = false;
        for (Box b : p.boxes) skirt |= b.limb == Limb.SKIRT_FRONT;
        if (out < 0.6 && hem > 9.3 && high(p) || out < 0.4 && hem > 11.2 && skirt) {
            hem = high(p) ? 9.3 : 11.2;
            edge = false;
        }
        int rows = (int) Math.min(24, Math.round(hem * 2));
        for (int f : ROUND) for (int y = 0; y < rows; y++) for (int x = 0; x < Area.BODY.across(f); x++)
            if (f != FRONT || Math.abs(x + 0.5 - 8) / 2 >= o.at(y / 2.0 + 0.25)) p.cloth(Area.BODY, UNDER, f, x, y, rgb);
        p.rect(Area.BODY, UNDER, TOP, 0, 0, 15, 7, rgb);
        Box chest = sew(p.shell(Limb.CHEST, out, -0.15, 8.1), rgb), hips = sew(p.shell(Limb.HIPS, out + 0.06, 7.9, hem), rgb), low = edge ? sew(p.shell(Limb.HIPS, out + 0.2, hem - 1, hem + 0.02), mul(rgb, 1.04f)) : null;
        // it pulls from under the arms, and gathers at the waist
        if (how > 0) for (int f : new int[] {FRONT, BACK}) {
            int n = chest.across(f);
            fold(chest, f, 0, 6, 3, 1, rgb);
            fold(chest, f, n - 2, 8, 2, -1, rgb);
            if (how > 1) fold(chest, f, n - 4, 12, 2, 1, rgb);
            fold(hips, f, 2, 2, 2, -1, rgb);
            fold(hips, f, n - 4, 0, 2, 1, rgb);
        }
        openUp(chest, o);
        openUp(hips, o);
        return low == null ? new Box[] {chest, hips} : new Box[] {chest, hips, openUp(low, o)};
    }

    /** A stepped shoulder and the upper arm down to here. */
    private static Box[] shoulders(Paint p, int rgb, double out, double to) {
        Box[] b = new Box[2];
        for (int n = 0; n < 2; n++) {
            sew(p.shell(UPPER[n], Math.max(0.06, out - 0.34), -2.2 - out * 0.45, -1.7), mul(rgb, 1.05f));
            b[n] = sew(p.shell(UPPER[n], out, -1.84 - out * 0.15, to), rgb);
            b[n].rect(n == 0 ? RIGHT : LEFT, 0, 0, 9, 1, mul(rgb, 1.05f));
        }
        return b;
    }

    /** A long sleeve: stepped at the shoulder, creased at the elbow, the forearm this much looser than the upper arm. */
    private static Box[] sleeves(Paint p, int rgb, double out, double to, double looser) {
        p.sleeves(UNDER, (int) Math.min(19, to * 2 + 3), rgb);
        Box[] up = shoulders(p, rgb, out, 4.2), b = new Box[4];
        for (int n = 0; n < 2; n++) {
            b[n] = sew(p.shell(LOWER[n], out + 0.05 + looser, 3.8, to), rgb);
            b[n + 2] = up[n];
            int w = n == 0 ? 1 : -1, edge = b[n].pw;
            fold(up[n], FRONT, n == 0 ? 0 : edge - 2, 8, 2, w, rgb);
            fold(up[n], BACK, n == 0 ? 2 : edge - 4, 8, 2, w, rgb);
            fold(b[n], FRONT, n == 0 ? edge - 2 : 0, 0, 2, -w, rgb);
            fold(b[n], n == 0 ? RIGHT : LEFT, 2, 2, 2, 1, rgb);
        }
        return b;
    }

    /** Sleeves to the middle of the upper arm, with a hem that stands out. */
    private static void shortSleeves(Paint p, int rgb, int trim, double out, double to) {
        p.sleeves(UNDER, (int) Math.round(to * 2 + 3), rgb);
        Box[] b = shoulders(p, rgb, out, to - 0.5);
        for (int n = 0; n < 2; n++) {
            fold(b[n], FRONT, n == 0 ? 0 : b[n].pw - 2, 4, 2, n == 0 ? 1 : -1, rgb);
            sew(p.shell(UPPER[n], out + 0.16, to - 1, to), trim);
        }
    }

    /** A turned cuff at the wrist, with a button. */
    private static void cuffs(Paint p, int rgb, double out, double from, double to, int button) {
        for (Limb l : LOWER) {
            round(sew(p.shell(l, out, from, to), rgb), 0, mul(rgb, 0.8f));
            if (button >= 0) on(p, l, -2.16 - out, from + 0.4, 0.5, 0.3, 0.5, 0.5).fill(button).small();
        }
    }

    /** A square button with the light on its corner. */
    private static Box button(Paint p, Limb l, double x, double y, double z, double size, int rgb) {
        Box b = p.box(l, x - size / 2, y, z, size, size, 0.3).fill(rgb);
        if (b.pw > 1) b.px(FRONT, 0, 0, mul(rgb, 1.35f)).px(FRONT, 1, 1, mul(rgb, 0.7f));
        return b.small();
    }

    /** The collar of a shirt: two leaves that go down in steps to a point, and the fall of it behind. open: unbuttoned, and lying wide. */
    private static void collar(Paint p, int rgb, double z, boolean open) {
        int lit = mul(rgb, 1.05f), low = mul(rgb, 0.72f);
        for (int s = -1; s <= 1; s += 2)
            (open ? cut(p, Limb.CHEST, s, 0.32, -1.5, -0.1, z, -3.5, -0.1, z, -2.5, 1.9, z, -3.5, 1.9, z) : cut(p, Limb.CHEST, s, 0.32, -0.5, -0.1, z, -3.5, -0.1, z, -1.5, 2.4, z, -2.5, 2.4, z)).sew(lit).hem(low);
        across(sew(p.box(Limb.CHEST, -3.5, -0.15, -z - 0.32, 7, 1.15, 0.32), lit), BACK, -1, low);
    }

    /** What a shirt's closed with: the strip down the front and its buttons. */
    private static void placket(Paint p, int rgb, double out, double from, double to, int buttons, int button) {
        sew(p.box(Limb.CHEST, -0.5, from, -2.1 - out, 1, 8 - from, 0.3), mul(rgb, 1.02f)).rect(FRONT, 1, 0, 1, 20, mul(rgb, 0.86f));
        if (to > 8.5) sew(p.box(Limb.HIPS, -0.5, 7.95, -2.3 - out, 1, to - 7.95, 0.3), mul(rgb, 1.02f)).rect(FRONT, 1, 0, 1, 20, mul(rgb, 0.86f));
        for (int i = 0; i < buttons; i++) p.box(Limb.CHEST, -0.5, from + 1 + i * 1.75, -2.2 - out, 0.5, 0.5, 0.2).fill(button).small();
    }

    /** A patch pocket with its turned top. */
    private static void pocket(Paint p, Limb l, int s, double x, double y, double z, double w, double h, int rgb) {
        Box b = sew(on(p, l, s, x, y, z, w, h, 0.3), mul(rgb, 1.03f));
        across(across(b, FRONT, 1, mul(rgb, 0.76f)), FRONT, -1, mul(rgb, 0.86f));
    }

    /** A flap over a pocket at the hip. */
    private static void flap(Paint p, int s, int rgb, double out, double y, double x, double w) {
        across(sew(on(p, Limb.HIPS, s, x, y, -2.44 - out, w, 1, 0.3), mul(rgb, 1.14f)), FRONT, -1, mul(rgb, 0.7f));
    }

    /** A hakama or the like on, tied above the waist: whatever's worn goes into it. */
    private static boolean high(Paint p) {
        for (Box b : p.boxes) if (b.limb == Limb.HIPS && b.y < 7.5) return true;
        return false;
    }

    /** A belt or a waistband, out of the way of whatever hangs over it. */
    private static void overWaist(Paint p) {
        if (!high(p)) p.boxes.removeIf(b -> b.limb == Limb.HIPS && b.y >= 8 && b.y + b.h <= 12.1);
    }

    /** A shirt's body and its flat; tucked, it blouses a little over the belt. */
    private static void shirtBody(Paint p, int rgb, boolean tucked, Front o) {
        if (!tucked) overWaist(p);
        Box[] b = body(p, rgb, 0.28, tucked ? 9 : 12, o, tucked ? 1 : 2, !tucked);
        if (tucked) {
            Box k = sew(p.shell(Limb.HIPS, 0.42, 7.95, 8.9), rgb);
            for (int f : new int[] {FRONT, BACK}) for (int i = 2; i < k.pw; i += 5) k.rect(f, i, 0, i + 1, 1, mul(rgb, 0.86f));
        }
        // the yoke across the back, and the pleat below it
        across(b[0], BACK, 3, mul(rgb, 0.84f));
        sew(p.box(Limb.CHEST, -0.5, 2, 2.2, 1, 6, 0.2), mul(rgb, 1.02f)).rect(BACK, 0, 0, 0, 20, mul(rgb, 0.86f)).small();
    }

    // ---- tops ----

    /** The stand-up collar with its white edge, five brass buttons, cuffs, pocket flaps. plain: hooked up inside, edged with braid instead. */
    private static void gakuran(Paint p, int[] c, double hem, boolean plain) {
        int rgb = c[0], lit = mul(rgb, 1.26f), low = mul(rgb, pale(rgb) ? 0.78f : 0.62f);
        double out = 0.4;
        if (hem > 11) overWaist(p);
        Box[] b = body(p, rgb, out, hem, SHUT, 2, true);
        for (Box x : b) x.rect(BACK, x.pw / 2, 0, x.pw / 2, 20, low); // the seam down the back
        Box[] arms = sleeves(p, rgb, 0.36, 7.2, 0);
        cuffs(p, mul(rgb, 1.14f), 0.56, 7, 8.4, -1);
        if (plain) {
            for (Limb l : LOWER) p.shell(l, 0.62, 7, 7.5).fill(c[1]);
            for (int n = 0; n < 2; n++) arms[n].rect(n == 0 ? RIGHT : LEFT, 4, 0, 4, 20, low);
        } else for (Limb l : LOWER) for (int i = 0; i < 2; i++) on(p, l, -2.8, 7.5, -1 + i, 0.4, 0.5, 0.5).fill(c[1]).small();
        // the front laps over
        int edge = plain ? c[1] : low;
        sew(p.box(Limb.CHEST, -0.5, 1, -2.24 - out, 1.5, 7.1, 0.3), mul(rgb, 1.08f)).rect(FRONT, 0, 0, 0, 20, edge).rect(FRONT, 1, 0, 1, 20, plain ? c[1] : lit);
        sew(p.box(Limb.HIPS, -0.5, 8, -2.3 - out, 1.5, hem - 7.95, 0.3), mul(rgb, 1.08f)).rect(FRONT, 0, 0, 0, 20, edge).rect(FRONT, 1, 0, 1, 20, plain ? c[1] : lit);
        if (plain) p.shell(Limb.HIPS, out + 0.24, hem - 0.5, hem + 0.05).fill(c[1]);
        else {
            for (int i = 0; i < 4; i++) button(p, Limb.CHEST, 0.5, 1.6 + i * 1.75, -2.44 - out, 1, c[1]);
            button(p, Limb.HIPS, 0.5, 8.6, -2.5 - out, 1, c[1]);
        }
        stand(p, rgb, 2.34 + out, plain ? -1 : c[1], plain ? c[1] : WHITE, 1.5);
        sew(p.box(Limb.CHEST, 2, 3, -2.14 - out, 2, 0.5, 0.3), lit);
        if (hem > 11 && !plain) for (int s = -1; s <= 1; s += 2) flap(p, s, rgb, out, 9.5, -4, 2);
    }

    /** A gakuran's collar, standing round the neck, a pale edge inside it, hooked in front. */
    private static void stand(Paint p, int rgb, double z, int pin, int edge, double high) {
        int lit = mul(rgb, 1.3f);
        for (int s = -1; s <= 1; s += 2) {
            across(sew(on(p, Limb.CHEST, s, -4, -0.1, -z, 3.9, high, 0.4), lit), FRONT, 0, edge);
            if (pin >= 0) on(p, Limb.CHEST, s, -3, 0.5, -z - 0.15, 0.5, 0.5, 0.2).fill(pin).small();
            sew(on(p, Limb.CHEST, s, -4.45, -0.25, 0.2 - z, 0.5, high, 2 * z - 0.4), lit);
        }
        across(sew(p.box(Limb.CHEST, -4, -0.1, z - 0.4, 8, high, 0.4), lit), BACK, 0, edge);
    }

    /** A gakuran hanging open, buttons down one edge, the collar undone. */
    private static Front gakuranOpen(Paint p, int rgb, int brass, double out, double hem) {
        int lit = mul(rgb, 1.26f), low = mul(rgb, pale(rgb) ? 0.78f : 0.62f);
        Front o = opened(1.5, 2, 2.5, hem);
        Box[] b = body(p, rgb, out, hem, o, 2, true);
        for (Box x : b) x.rect(BACK, x.pw / 2, 0, x.pw / 2, 20, low);
        sleeves(p, rgb, out - 0.1, 7.2, 0);
        cuffs(p, mul(rgb, 1.14f), out + 0.1, 7, 8.5, -1);
        for (Limb l : LOWER) for (int i = 0; i < 2; i++) on(p, l, -2.3 - out, 7.5, -1 + i, 0.4, 0.5, 0.5).fill(brass).small();
        edges(p, rgb, out, hem, 1, lit, low);
        for (int i = 0; i < 4; i++) button(p, Limb.CHEST, i < 2 ? -2 : -2.5, 1.9 + i * 1.7, -2.46 - out, 1, brass);
        button(p, Limb.HIPS, -2.5, 9, -2.62 - out, 1, brass);
        for (int s = -1; s <= 1; s += 2) {
            across(sew(on(p, Limb.CHEST, s, -4.2, -0.15, -2.5 - out, 2.7, 1.5, 0.45), lit), FRONT, 0, WHITE).rect(FRONT, s < 0 ? 4 : 0, 0, s < 0 ? 4 : 0, 2, WHITE);
            sew(on(p, Limb.CHEST, s, -4.1 - out, -0.25, -2.2 - out, 0.5, 1.5, 4.4 + 2 * out), lit);
            flap(p, s, rgb, out, 9.6, -4.5, 1.5);
        }
        across(sew(p.box(Limb.CHEST, -4, -0.1, 1.95 + out, 8, 1.5, 0.45), lit), BACK, 0, WHITE);
        return o;
    }

    /** The two front edges of an open jacket, w wide, falling apart a step at the waist, a line down each side of them. */
    private static void edges(Paint p, int rgb, double out, double hem, double w, int lit, int low) {
        for (int s = -1; s <= 1; s += 2) {
            double y = -2.2 - out, z = -2.36 - out;
            cut(p, Limb.CHEST, s, 0.3, -1.5, 0, y, -1.5 - w, 0, y, -2, 8.1, y, -2 - w, 8.1, y).sew(mul(rgb, 1.06f)).line(0, lit).line(-1, low);
            cut(p, Limb.HIPS, s, 0.3, -2, 8, z, -2 - w, 8, z, -2.5, hem + 0.05, z, -2.5 - w, hem + 0.05, z).sew(mul(rgb, 1.06f)).line(0, lit).line(-1, low);
        }
    }

    /** The delinquent's: a hoodie's hood and pocket showing where the gakuran hangs open. */
    private static void gakuranHoodie(Paint p, int[] c) {
        overWaist(p);
        hoodieBody(p, c[1], WHITE, 0.14, 11.9, true);
        gakuranOpen(p, c[0], c[2], 0.5, 12.6);
        hood(p, c[1], WHITE, 2.95);
        for (Limb l : LOWER) ribs(p.shell(l, 0.3, 8.2, 9), c[1]); // the hoodie's cuffs come out of the sleeves
    }

    /** Buttoned to the neck, the pocket on the left, cuffs done up, tucked into the belt. */
    private static void shirt(Paint p, int[] c) {
        shirtBody(p, c[0], true, SHUT);
        sleeves(p, c[0], 0.34, 7.2, 0.06);
        cuffs(p, mul(c[0], 1.03f), 0.38, 7.1, 8.4, PEARL);
        placket(p, c[0], 0.28, 0.4, 8, 4, PEARL);
        pocket(p, Limb.CHEST, 1, -3.5, 3, -2.42, 2, 2, c[0]);
        collar(p, c[0], -2.74, false);
    }

    /** Out over the trousers, two buttons undone, sleeves pushed up in thick rolls, the tie dragged down. */
    private static void shirtLoose(Paint p, int[] c) {
        Front o = vee(1.5, 2.6);
        neck(p, o);
        shirtBody(p, c[0], false, o);
        p.sleeves(UNDER, 12, c[0]);
        shoulders(p, c[0], 0.36, 3.9);
        for (Limb l : LOWER) {
            round(sew(p.shell(l, 0.6, 3.5, 4.5), mul(c[0], 1.03f)), 1, mul(c[0], 0.8f));
            sew(p.shell(l, 0.44, 4.4, 5), mul(c[0], 0.92f));
        }
        placket(p, c[0], 0.28, 2.5, 12, 3, PEARL);
        pocket(p, Limb.CHEST, 1, -3.5, 3, -2.42, 2, 2, c[0]);
        // the tails, longer before and behind than at the sides
        for (int s = -1; s <= 1; s += 2) for (int f = -1; f <= 1; f += 2) cut(p, Limb.HIPS, s, 0.3, 0, 11.9, f * 2.5, -4, 11.9, f * 2.5, 0, 12.9, f * 2.5, -3, 12.9, f * 2.5).sew(c[0]).hem(mul(c[0], 0.82f));
        collar(p, c[0], -2.72, true);
        tie(p, new int[] {c[1], c[2]}, true);
    }

    private static void shirtSummer(Paint p, int[] c) {
        Front o = vee(1, 1.6);
        neck(p, o);
        shirtBody(p, c[0], false, o);
        shortSleeves(p, c[0], c[1], 0.36, 2.6);
        placket(p, c[0], 0.28, 1.6, 12, 4, PEARL);
        pocket(p, Limb.CHEST, 1, -3.5, 3, -2.42, 2, 2, c[0]);
        on(p, Limb.CHEST, 1, -3.5, 3, -2.5, 2, 0.5, 0.3).fill(c[1]).small();
        collar(p, c[0], -2.72, true);
    }

    /** Knitted cotton, a soft collar edged in the other colour, a short placket of two buttons, ribbed sleeves. */
    private static void polo(Paint p, int[] c) {
        Front o = vee(1, 1.1);
        overWaist(p);
        neck(p, o);
        Box[] b = body(p, c[0], 0.32, 11.9, o, 2, true);
        round(b[b.length - 1], b[b.length - 1].ph - 1, mul(c[0], 0.84f));
        shortSleeves(p, c[0], c[0], 0.36, 2.6);
        for (Limb l : UPPER) p.shell(l, 0.58, 2.1, 2.65).fill(c[1]);
        sew(p.box(Limb.CHEST, -0.5, 1, -2.46, 1, 2.5, 0.3), mul(c[0], 1.06f)).rect(FRONT, 0, 4, 1, 4, mul(c[0], 0.8f));
        for (int i = 0; i < 2; i++) p.box(Limb.CHEST, -0.25, 1.4 + i, -2.56, 0.5, 0.5, 0.2).fill(c[1]).small();
        for (int s = -1; s <= 1; s += 2) across(sew(on(p, Limb.CHEST, s, -3.5, -0.1, -2.72, 3, 1.6, 0.32), mul(c[0], 1.06f)), FRONT, -1, c[1]);
        across(sew(p.box(Limb.CHEST, -3.5, -0.15, 2.4, 7, 1.15, 0.32), mul(c[0], 1.06f)), BACK, -1, c[1]);
    }

    /** The square collar behind and its long points in front with their lines, a ribbon drawn through. buttoned: shut down the front, a narrow ribbon at the neck. */
    private static void sailor(Paint p, int[] c, boolean winter, boolean buttoned) {
        double v = buttoned ? 2 : 3.4;
        Front o = vee(1.5, v);
        overWaist(p);
        neck(p, o);
        body(p, c[0], 0.28, 11.6, o, 1, true);
        if (winter) {
            sleeves(p, c[0], 0.34, 7.2, 0.1);
            for (Limb l : LOWER) {
                sew(p.shell(l, 0.5, 6.9, 8.4), c[1]);
                p.shell(l, 0.56, 7.3, 7.8).fill(c[2]);
            }
        } else {
            shortSleeves(p, c[0], c[1], 0.38, 2.6);
            for (Limb l : UPPER) p.shell(l, 0.6, 1.9, 2.4).fill(c[2]);
        }
        if (buttoned) placket(p, c[0], 0.28, 2, 11.6, 3, c[3]);
        else across(sew(p.box(Limb.CHEST, -1.5, 2, -2.34, 3, 1.4, 0.3), c[1]), FRONT, 1, c[2]); // the piece across the throat
        for (int s = -1; s <= 1; s += 2) {
            double end = buttoned ? 3 : 4.5;
            cut(p, Limb.CHEST, s, 0.32, -1.5, -0.1, -2.66, -4.5, -0.1, -2.66, 0, end, -2.66, -1, end, -2.66).sew(c[1]).line(-2, c[2]);
            sew(on(p, Limb.CHEST, s, -4.5, -0.25, -2.5, 1, 0.5, 5), c[1]);
        }
        Box k = sew(p.box(Limb.CHEST, -4.5, -0.2, 2.34, 9, 4.9, 0.34), c[1]);
        for (int q = 1; q <= 3; q += 2) k.rect(BACK, q, 0, q, k.ph - 1 - q, c[2]).rect(BACK, k.pw - 1 - q, 0, k.pw - 1 - q, k.ph - 1 - q, c[2]).rect(BACK, q, k.ph - 1 - q, k.pw - 1 - q, k.ph - 1 - q, c[2]);
        if (buttoned) ribbon(p, new int[] {c[3]});
        else knot(p, c[3], c[3], 4, -2.7, 2, 3.5);
    }

    /** A bow: two square loops with their hollows, the knot, and two tails. */
    private static void knot(Paint p, int rgb, int trim, double y, double z, double wide, double tail) {
        int lit = mul(rgb, 1.14f), low = mul(rgb, 0.68f);
        for (int s = -1; s <= 1; s += 2) {
            if (tail > 0) {
                Piece t = cut(p, Limb.CHEST, s, 0.22, 0, y, z, -1, y, z, -0.5, y + tail, z, -1.5, y + tail, z).sew(mul(rgb, 0.92f)).line(-1, low);
                across(t.hang(TIED).rows.get(t.rows.size() - 1), FRONT, -1, trim == rgb ? low : trim);
            }
            on(p, Limb.CHEST, s, -wide, y - 0.75, z - 0.35, wide - 0.25, 1.5, 0.5).fill(lit).rect(FRONT, s < 0 ? (int) (wide * 2) - 2 : 1, 1, s < 0 ? (int) (wide * 2) - 2 : 1, 1, low).hang(TIED);
            if (trim != rgb) p.boxes.get(p.boxes.size() - 1).rect(FRONT, s < 0 ? 0 : 3, 0, s < 0 ? 0 : 3, 2, trim);
            on(p, Limb.CHEST, s, -wide - 0.5, y - 1, z - 0.3, 0.5, 2, 0.4).fill(mul(rgb, 0.94f)).hang(TIED);
        }
        p.box(Limb.CHEST, -0.5, y - 0.5, z - 0.55, 1, 1, 0.6).fill(mul(rgb, 1.02f)).px(FRONT, 1, 1, low).hang(TIED);
    }

    /** Knitted over a shirt: the shirt's collar out at the neck, ribbing round the V, the armholes or the wrists, and the hem. */
    private static void jumper(Paint p, int[] c, boolean sleeved, boolean diamonds) {
        int shirt = WHITE;
        shirtBody(p, shirt, true, SHUT);
        overWaist(p);
        Front o = vee(2, 4);
        Box[] b = body(p, c[0], 0.42, 11.1, o, 0, false);
        for (Box x : b) openUp(diamonds ? x : knit(x, c[0]), o);
        if (diamonds) for (int f : new int[] {FRONT, BACK}) diamonds(b, f, c);
        ribs(p.shell(Limb.HIPS, 0.64, 10.4, 11.5), c[0]);
        if (!diamonds) {
            p.shell(Limb.HIPS, 0.54, 8.6, 9.1).fill(c[1]);
            p.shell(Limb.HIPS, 0.54, 9.6, 10.1).fill(c[2]);
        }
        if (sleeved) {
            Box[] arms = sleeves(p, c[0], 0.36, 7.2, 0.06);
            for (Box x : arms) for (int f : ROUND) for (int i = 1; i < x.across(f); i += 3) x.rect(f, i, 0, i, x.ph - 1, mul(c[0], 0.9f));
            for (Limb l : LOWER) round(ribs(p.shell(l, 0.34, 7.1, 8.4), c[0]), 0, c[1]);
        } else {
            sleeves(p, shirt, 0.32, 7.2, 0.06);
            cuffs(p, mul(shirt, 1.03f), 0.34, 7.1, 8.4, PEARL);
            for (Limb l : UPPER) {
                ribs(on(p, l, -0.5, -1.9, -2.46, 1.6, 1.9, 4.92), c[0]);
                sew(on(p, l, -0.5, -2.4, -2.2, 1.6, 0.6, 4.4), mul(c[0], 1.05f));
            }
        }
        for (int s = -1; s <= 1; s += 2) cut(p, Limb.CHEST, s, 0.3, -2, 0, -2.56, -3, 0, -2.56, 0, 4.9, -2.56, -0.5, 4.9, -2.56).sew(mul(c[0], 1.1f)).line(0, c[1]);
        placket(p, shirt, 0.26, 0.4, 8, 2, PEARL);
        collar(p, shirt, -2.76, false);
    }

    /** Diamonds in two columns, in whole pixels, a pale one in the middle of each. */
    private static void diamonds(Box[] b, int f, int[] c) {
        for (Box x : b) for (int j = 0; j < x.ph; j++) for (int i = 0; i < x.pw; i++) {
            if (x.faces[f][j * x.pw + i] == 0) continue;
            int y = (int) Math.floor((x.y + 0.15) * 2 + j) / 2, a = (int) ((i + 0.5) * 9 / x.pw), far = Math.abs(Math.floorMod(a, 4) - 2) + Math.abs(Math.floorMod(y, 4) - 2);
            if (far < 2) x.px(f, i, j, far == 0 ? c[2] : c[1]);
        }
    }

    /** Thick and plain: ribbed at the neck, wrists and hem, a coloured panel let in across the chest. */
    private static void sweatshirt(Paint p, int[] c) {
        Front o = new Front(1.5, 1.5, 1.5, 12, 0.6);
        overWaist(p);
        neck(p, o);
        body(p, c[0], 0.42, 11.3, o, 2, false);
        ribs(p.shell(Limb.HIPS, 0.36, 11.1, 12.2), c[0]);
        sleeves(p, c[0], 0.42, 7.3, 0.06);
        for (Limb l : LOWER) ribs(p.shell(l, 0.34, 7.2, 8.4), c[0]);
        crew(p, mul(c[0], 1.1f), 2.58);
        Box bar = p.shell(Limb.CHEST, 0.5, 3.5, 5.5);
        sew(bar, c[1]);
        for (int n = 0; n < 2; n++) sew(p.shell(UPPER[n], 0.5, 1.5, 3.5), c[1]);
        // the corner let in below the collar
        sew(p.box(Limb.CHEST, -0.5, 1.5, -2.52, 1, 1, 0.2), mul(c[0], 0.84f)).small();
    }

    /** A round neck's ribbed edge. */
    private static void crew(Paint p, int rgb, double z) {
        for (int s = -1; s <= 1; s += 2) sew(on(p, Limb.CHEST, s, -2.5, -0.1, -z, 1, 1, 0.3), rgb);
        sew(p.box(Limb.CHEST, -1.5, 0.6, -z, 3, 0.8, 0.3), rgb);
        sew(p.box(Limb.CHEST, -2.5, -0.15, z - 0.3, 5, 0.8, 0.3), rgb);
    }

    /** The body of a hoodie: thick, its ribbed hem drawn in, one pocket for both hands, two cords. */
    private static void hoodieBody(Paint p, int rgb, int cord, double out, double hem, boolean cords) {
        body(p, rgb, out, hem - 0.9, SHUT, 2, false);
        ribs(p.shell(Limb.HIPS, out - 0.06, hem - 1, hem + 0.1), rgb);
        double f = -2.24 - out;
        for (int s = -1; s <= 1; s += 2) {
            cut(p, Limb.HIPS, s, 0.3, 0, 7.8, f, -2, 7.8, f, 0, 10.8, f, -3.5, 10.8, f).sew(mul(rgb, 1.06f)).row(0, mul(rgb, 0.8f)).line(-1, mul(rgb, 0.74f));
            if (!cords) continue;
            p.box(Limb.CHEST, s < 0 ? -1.5 : 1, 1.2, -2.2 - out, 0.5, s < 0 ? 3.5 : 3, 0.25).fill(cord).small();
            p.box(Limb.CHEST, s < 0 ? -1.5 : 1, s < 0 ? 4.7 : 4.2, -2.26 - out, 0.5, 0.5, 0.3).fill(mul(cord, 0.6f)).small();
        }
    }

    /** A hood lying on the back: its rim, the hollow of it, the bag hanging below in two steps, its two sides meeting at the throat. */
    private static void hood(Paint p, int rgb, int lining, double z) {
        int lit = mul(rgb, 1.1f), low = mul(rgb, 0.66f);
        for (int s = -1; s <= 1; s += 2) {
            cut(p, Limb.CHEST, s, 0.45, -1, -0.1, -z, -4.5, -0.1, -z, 0, 2.4, -z, -1.5, 2.4, -z).sew(lit).hem(low);
            sew(on(p, Limb.CHEST, s, -4.5, -0.45, -z + 0.3, 1, 1.5, z + 2.6), lit);
        }
        double e = (z - 2.8) * 0.15; // (one hood over another: a little wider)
        Box rim = sew(p.box(Limb.CHEST, -4.06 - e, -0.45 - e, z - 0.5, 8.12 + 2 * e, 1.5, 1.2), lit);
        rim.rect(TOP, 2, 0, rim.pw - 3, rim.pd - 1, mul(lining, 0.6f));
        Box bag = sew(p.box(Limb.CHEST, -3.5 - e, 0.9, z - 0.5, 7 + 2 * e, 1.5 + e, 1), rgb), tip = sew(p.box(Limb.CHEST, -2 - e, 2.3, z - 0.5, 4 + 2 * e, 1.2 + e, 0.8), rgb);
        for (Box x : new Box[] {bag, tip}) across(x.rect(BACK, x.pw / 2, 0, x.pw / 2, x.ph - 1, low), BACK, -1, low);
        across(rim, BACK, -1, mul(rgb, 0.8f));
    }

    private static void hoodie(Paint p, int[] c) {
        overWaist(p);
        hoodieBody(p, c[0], c[1], 0.42, 12, true);
        sleeves(p, c[0], 0.42, 7.3, 0.06);
        for (Limb l : LOWER) ribs(p.shell(l, 0.32, 7.2, 8.4), c[0]);
        hood(p, c[0], c[1], 2.8);
        // a patch sewn on the chest, and bands round the arms
        on(p, Limb.CHEST, 1, -3.5, 4, -2.56, 1.5, 1.5, 0.25).fill(c[1]).px(FRONT, 1, 1, c[0]).small();
        for (Limb l : UPPER) for (int i = 0; i < 2; i++) p.shell(l, 0.48, 1.4 + i, 1.9 + i).fill(c[1]);
    }

    /** White, its collar and sleeves edged in the year's colour, a name sewn on the chest. */
    private static void peShirt(Paint p, int[] c) {
        Front o = new Front(1.5, 1.5, 1.5, 12, 0.6);
        overWaist(p);
        neck(p, o);
        body(p, c[0], 0.32, 12, o, 2, true);
        shortSleeves(p, c[0], c[1], 0.38, 2.8);
        crew(p, c[1], 2.48);
        Box tag = p.box(Limb.CHEST, 0.5, 3, -2.46, 3, 2, 0.2).fill(0xFAF8F4);
        tag.rect(FRONT, 0, 0, 5, 0, c[1]).rect(FRONT, 1, 2, 4, 2, 0x3A3D48);
        for (int s = -1; s <= 1; s += 2) sew(on(p, Limb.CHEST, s, -4.44, 2.6, -0.5, 0.3, 5.4, 1), c[1]);
    }

    private static final int[][] DIGITS = {{7, 5, 5, 5, 7}, {2, 6, 2, 2, 7}, {7, 1, 7, 4, 7}, {7, 1, 7, 1, 7}, {5, 5, 7, 1, 1}, {7, 4, 7, 1, 7}, {7, 4, 7, 5, 7}, {7, 1, 1, 1, 1}, {7, 5, 7, 5, 7}, {7, 5, 7, 1, 7}};

    /** A number standing off the cloth, its middle at x 0, each square of it this big. */
    private static void number(Paint p, int n, double y, double z, double size, int rgb) {
        String t = Integer.toString(n);
        double wide = (t.length() * 4 - 1) * size;
        for (int q = 0; q < t.length(); q++) for (int j = 0; j < 5; j++) for (int i = 0; i < 3; i++) {
            int row = DIGITS[t.charAt(q) - '0'][j], l = 0;
            while (i + l < 3 && (row >> 2 - i - l & 1) != 0) l++;
            if (l == 0) continue;
            double x = -wide / 2 + (q * 4 + i) * size;
            p.box(Limb.CHEST, z < 0 ? x : -x - l * size, y + j * size, z, l * size, size, 0.2).fade(rgb, rgb);
            i += l;
        }
    }

    /** A team's shirt (or, without sleeves, its vest): bands at the neck and sides, the number small in front and large behind. */
    private static void kit(Paint p, int[] c, boolean sleeves) {
        Front o = sleeves ? vee(1.5, 1.6) : new Front(2, 1, 1, 12, 1.6);
        overWaist(p);
        neck(p, o);
        int trim = c[1];
        Box[] b = body(p, c[0], 0.34, sleeves ? 12 : 12.4, o, 1, true);
        round(b[b.length - 1], b[b.length - 1].ph - 1, trim);
        for (int s = -1; s <= 1; s += 2) {
            sew(on(p, Limb.CHEST, s, -4.46, 2.5, -1, 0.3, 5.6, 2), trim);
            sew(on(p, Limb.HIPS, s, -4.66, 7.9, -1, 0.35, sleeves ? 4.1 : 4.5, 2), trim);
            if (sleeves) cut(p, Limb.CHEST, s, 0.3, -1.5, -0.1, -2.5, -2.5, -0.1, -2.5, 0, 2.4, -2.5, -0.5, 2.4, -2.5).sew(trim);
            else {
                cut(p, Limb.CHEST, s, 0.3, -2, -0.1, -2.5, -2.5, -0.1, -2.5, 0, 2.4, -2.5, -1.5, 2.4, -2.5).sew(trim);
                // the edges of the armholes, out over the shoulder
                sew(on(p, Limb.CHEST, s, -4.5, -0.3, -2.42, 1, 0.6, 4.84), c[0]);
                for (int f = -1; f <= 1; f += 2) on(p, Limb.CHEST, s, -4.44, 0.2, f < 0 ? -2.48 : 2.18, 0.5, 3, 0.3).fill(trim);
            }
        }
        sew(p.box(Limb.CHEST, -2.5, -0.15, 2.2, 5, 0.8, 0.3), trim);
        if (sleeves) {
            shortSleeves(p, c[0], trim, 0.4, 3.2);
            for (Limb l : UPPER) on(p, l, -2.5, -1.9, -0.5, 0.3, 4.2, 1).fill(trim);
        }
        number(p, c[3], 3, -2.5, 0.5, c[2]);
        number(p, c[3], 1.5, 2.3, 1, c[2]);
    }

    /** Heavy cotton crossed left over right, a thick collar all the way down, wide sleeves. belted: a skirt with slits and a belt tied in front; else tucked away for a hakama. */
    private static void gi(Paint p, int[] c, boolean belted) {
        int rgb = c[0], edge = mul(rgb, 1.07f), low = mul(rgb, 0.78f);
        Front o = vee(1.5, 3);
        neck(p, o);
        Box[] b = body(p, rgb, 0.36, 9.3, o, 0, false);
        // the weave: one pixel in two, regular
        for (Box x : b) for (int f = 0; f < 4; f++) for (int j = 0; j < x.ph; j++) for (int i = 0; i < x.across(f); i++)
            if ((i / 2 + j / 2) % 2 == 0 && x.faces[f][j * x.across(f) + i] != 0) x.px(f, i, j, mul(rgb, 0.93f));
        p.sleeves(UNDER, 15, rgb);
        shoulders(p, rgb, 0.44, 4.2);
        for (int n = 0; n < 2; n++) {
            Box x = sew(p.shell(LOWER[n], 0.56, 3.6, 5.5), rgb), y = sew(p.shell(LOWER[n], 0.74, 5, 6.5), rgb);
            round(y, 1, low);
            fold(x, FRONT, n == 0 ? 6 : 0, 0, 2, n == 0 ? -1 : 1, rgb);
        }
        // the collar: the right side goes under, the left over it
        cut(p, Limb.CHEST, -1, 0.3, -1.5, -0.1, -2.54, -3, -0.1, -2.54, 1, 5, -2.54, -0.5, 5, -2.54).sew(edge).line(-1, low);
        cut(p, Limb.CHEST, 1, 0.36, -1.5, -0.1, -2.68, -3, -0.1, -2.68, 3, 8.1, -2.68, 1.5, 8.1, -2.68).sew(edge).line(-1, low);
        sew(p.box(Limb.CHEST, -3, -0.15, 2.3, 6, 1, 0.4), edge);
        if (!belted) return;
        int belt = c[1], dark = mul(belt, 0.72f);
        for (int s = -1; s <= 1; s += 2) {
            for (int f = -1; f <= 1; f += 2) {
                double z = f * 2.5;
                cut(p, f < 0 ? Limb.SKIRT_FRONT : Limb.SKIRT_BACK, s, 0.35, 0, 9.6, z, -4.5, 9.6, z, 0, 14, z + f * 0.4, -4.5, 14, z + f * 0.4).sew(rgb).line(-1, low).hem(low);
            }
            sew(on(p, Limb.SKIRT_SIDE, s, -4.6, 9.6, -2.3, 0.35, 4, 4.6), rgb).rect(s < 0 ? RIGHT : LEFT, 0, 7, 20, 7, low);
            cut(p, Limb.SKIRT_FRONT, s, 0.28, 0, 9.9, -3, -1, 9.9, -3, -1, s < 0 ? 13.5 : 13, -3.25, -2, s < 0 ? 13.5 : 13, -3.25).sew(belt).hem(dark).hang(0.1f);
        }
        round(sew(p.shell(Limb.HIPS, 0.62, 8.9, 10), belt), 1, dark);
        sew(p.box(Limb.HIPS, -1, 8.8, -3.1, 2, 1.3, 0.5), mul(belt, 1.12f)).rect(FRONT, 2, 1, 2, 1, dark);
    }

    // ---- jackets ----

    /**
     * Notched lapels, a badge over the breast pocket, flaps, a vent behind. way: 0 buttoned, 1 hanging open, 2 double-breasted. c: the
     * cloth, the buttons, the edging (the cloth's own colour: none).
     */
    private static void blazer(Paint p, int[] c, int way) {
        int rgb = c[0], lit = mul(rgb, 1.15f), low = mul(rgb, 0.68f), edge = c[2] == rgb ? mul(rgb, 0.8f) : c[2];
        boolean open = way == 1, piped = c[2] != rgb;
        double out = 0.72, hem = way == 2 ? 13.2 : 12.9, z = -2 - out, foot = open ? 6 : way == 2 ? 5 : 5.5;
        Front o = open ? opened(1.5, 2, 2.5, hem) : vee(2, foot);
        Box[] b = body(p, rgb, out, hem, o, 2, true);
        for (Box x : b) x.rect(BACK, x.pw / 2, 0, x.pw / 2, 20, low);
        sleeves(p, rgb, 0.62, 7.3, 0);
        for (Limb l : LOWER) {
            round(sew(p.shell(l, 0.76, 7.2, 8.4), mul(rgb, 1.08f)), 0, edge);
            for (int i = 0; i < 2; i++) on(p, l, -3, 7.6, -0.5 + i, 0.35, 0.5, 0.5).fill(c[1]).small();
        }
        for (int s = -1; s <= 1; s += 2) {
            double in = open ? -2 : 0;
            cut(p, Limb.CHEST, s, 0.3, -2, 1.4, z - 0.32, -4.5, 1.4, z - 0.32, in, foot + 0.9, z - 0.32, in - 1, foot + 0.9, z - 0.32).sew(lit).line(-1, edge);
            sew(on(p, Limb.CHEST, s, -3.5, -0.1, z - 0.36, 1.5, 1.6, 0.32), mul(rgb, 1.24f)).rect(FRONT, 0, 2, 9, 2, piped ? edge : low);
            sew(on(p, Limb.CHEST, s, -4.25, -0.3, z + 0.1, 0.8, 1.2, 5.3), mul(rgb, 1.24f));
            flap(p, s, rgb, out, 9.7, -4.5, open ? 1.5 : 2.5);
            if (piped) on(p, Limb.HIPS, s, -4.5, 9.7, -2.46 - out, open ? 1.5 : 2.5, 0.5, 0.2).fill(edge).small();
        }
        across(sew(p.box(Limb.CHEST, -3.5, -0.15, -z - 0.06, 7, 1.5, 0.4), mul(rgb, 1.24f)), BACK, -1, piped ? edge : low);
        if (open) {
            edges(p, rgb, out, hem, 0.5, piped ? edge : mul(rgb, 1.15f), low);
            button(p, Limb.CHEST, -2.75, 7, z - 0.3, 1, c[1]);
            button(p, Limb.HIPS, -3, 8.6, z - 0.4, 1, c[1]);
        } else {
            // the left side laps over, and is cut away below the last button
            double x = way == 2 ? 2 : 0.5;
            sew(p.box(Limb.CHEST, -x, foot, z - 0.18, x + 1, 8.1 - foot, 0.3), mul(rgb, 1.04f)).rect(FRONT, 0, 0, 0, 20, piped ? edge : low);
            cut(p, Limb.HIPS, 1, 0.3, x, 8, z - 0.34, -1, 8, z - 0.34, way == 2 ? x : -0.5, hem + 0.1, z - 0.34, -1.5, hem + 0.1, z - 0.34).sew(mul(rgb, 1.04f)).line(0, piped ? edge : low);
            for (int s = way == 2 ? -1 : 1; s <= 1; s += 2) {
                double at = way == 2 ? s * 1.5 : 0.5;
                button(p, Limb.CHEST, at, foot + 0.9, z - 0.4, 1, c[1]);
                button(p, Limb.HIPS, at, 8.6, z - 0.56, 1, c[1]);
            }
        }
        if (piped) p.shell(Limb.HIPS, out + 0.24, hem - 0.45, hem + 0.06).fill(edge);
        if (piped) openUp(p.boxes.get(p.boxes.size() - 1), o);
        sew(on(p, Limb.CHEST, 1, -4, 4.4, z - 0.16, 1.5, 0.5, 0.3), lit);
        Box badge = on(p, Limb.CHEST, 1, -4, 2.9, z - 0.2, 1.5, 1.5, 0.3).fill(0x9A3A42);
        badge.rect(FRONT, 0, 0, 2, 0, c[1]).px(FRONT, 1, 1, c[1]).small();
        p.box(Limb.HIPS, -0.25, 9.6, 2.9 - 0.3, 0.5, hem - 9.5, 0.4).fill(low).small(); // the vent
    }

    /** Cable knit with deep ribbing and patch pockets. big: wide, down over the hands, left undone; else close, and buttoned below a V. */
    private static void cardigan(Paint p, int[] c, boolean big) {
        if (!big) flat(p);
        int rgb = c[0], band = mul(rgb, 1.08f), low = mul(rgb, 0.84f);
        double out = big ? 0.8 : 0.7, hem = big ? 13.2 : 12.4, z = -2.22 - out, zh = -2.4 - out;
        Front o = big ? opened(1.5, 2, 2, hem) : vee(2, 4.5);
        for (Box x : body(p, rgb, out, hem - 1, o, 0, false)) openUp(knit(x, rgb), o);
        Box[] arms = sleeves(p, rgb, out - 0.08, 7.8, big ? 0.14 : 0);
        for (Box x : arms) knit(x, rgb);
        for (Limb l : LOWER) ribs(p.shell(l, out - 0.14, 7.6, big ? 9.2 : 8.5), rgb);
        openUp(ribs(p.shell(Limb.HIPS, out + 0.14, hem - 1.1, hem + 0.1), rgb), o);
        for (int s = -1; s <= 1; s += 2) {
            List<Piece> k = new ArrayList<>();
            if (big) {
                k.add(cut(p, Limb.CHEST, s, 0.4, -1.5, -0.1, z, -2.5, -0.1, z, -2, 8.1, z, -3, 8.1, z));
                k.add(cut(p, Limb.HIPS, s, 0.4, -2, 8, zh, -3, 8, zh, -2, hem + 0.2, zh, -3, hem + 0.2, zh));
            } else {
                k.add(cut(p, Limb.CHEST, s, 0.4, -2, -0.1, z, -3, -0.1, z, 0.5, 5.4, z, -0.5, 5.4, z));
                if (s < 0) {
                    k.add(cut(p, Limb.CHEST, s, 0.4, 0.5, 5.4, z, -0.5, 5.4, z, 0.5, 8.1, z, -0.5, 8.1, z));
                    k.add(cut(p, Limb.HIPS, s, 0.4, 0.5, 8, zh, -0.5, 8, zh, 0.5, hem + 0.2, zh, -0.5, hem + 0.2, zh));
                }
            }
            for (Piece x : k) x.sew(band).line(-1, low);
            pocket(p, Limb.HIPS, s, big ? -4.5 : -4, 9, zh, big ? 1.5 : 2.5, big ? 2.5 : 2, rgb);
        }
        sew(p.box(Limb.CHEST, -2.5, -0.15, 1.95 + out, 5, 1, 0.4), band);
        for (int i = 0; i < (big ? 3 : 2); i++) button(p, Limb.CHEST, big ? 2.5 : 0, big ? 2.5 + i * 2 : 5.1 + i * 1.7, z - 0.2, 1, c[1]);
        button(p, Limb.HIPS, big ? 2.5 : 0, 8.8, zh - 0.2, 1, c[1]);
        if (big) button(p, Limb.HIPS, 2.5, 10.8, zh - 0.2, 1, c[1]);
    }

    /** A zip that's left undone, a hood, ribs drawn in at the wrists and hem. */
    private static void hoodieZip(Paint p, int[] c) {
        int rgb = c[0];
        double out = 0.74, hem = 12.4;
        Front o = opened(1.5, 2, 2.5, hem);
        body(p, rgb, out, hem - 1, o, 2, false);
        openUp(ribs(p.shell(Limb.HIPS, out, hem - 1.1, hem), rgb), o);
        sleeves(p, rgb, 0.66, 7.3, 0.08);
        for (Limb l : LOWER) ribs(p.shell(l, 0.58, 7.2, 8.6), rgb);
        edges(p, rgb, out, hem, 0.5, 0xA9ACB3, 0x6E717A);
        for (int s = -1; s <= 1; s += 2) {
            cut(p, Limb.HIPS, s, 0.3, -3, 8.2, -2.34 - out, -4, 8.2, -2.34 - out, -3, 11, -2.34 - out, -4.5, 11, -2.34 - out).sew(mul(rgb, 1.08f)).line(-1, mul(rgb, 0.74f));
            p.box(Limb.CHEST, s < 0 ? -2.5 : 2, 1.6, -2.4 - out, 0.5, s < 0 ? 3 : 3.5, 0.25).fill(c[1]).small();
        }
        for (Limb l : UPPER) round(sew(p.shell(l, 0.72, 1, 2), c[1]), 1, mul(c[1], 0.9f));
        hood(p, rgb, c[1], 3.25);
    }

    /** The bold one: down to the shins, its skirts swinging with the legs, and a coloured lining in them. */
    private static void gakuranLong(Paint p, int[] c) {
        int rgb = c[0], low = mul(rgb, 0.62f);
        gakuranOpen(p, rgb, c[1], 0.78, 12);
        for (Area a : LEGS) for (int y = 0; y < 14; y++) for (int x = 0; x < 8; x++) p.cloth(a, UNDER, BACK, x, y, rgb);
        skirts(p, rgb, c[2], 2.94, 11, 20, 2.5);
        for (int s = -1; s <= 1; s += 2) on(p, Limb.SKIRT_FRONT, s, -3.5, 11.9, -3.35, 1, 1, 0.3).fill(c[1]).px(FRONT, 0, 0, mul(c[1], 1.35f)).small();
        across(p.box(Limb.SKIRT_BACK, -0.25, 11.4, 2.9, 0.5, 8.5, 0.4).fill(low), BACK, 0, rgb);
    }

    /** The skirts of a long coat: behind, at the sides, and in front as far as this from the middle; lined, and going with the legs. */
    private static void skirts(Paint p, int rgb, int lining, double z, double top, double hem, double apart) {
        int low = mul(rgb, 0.8f);
        // a skirt under it: away where the coat hides it, and hanging straight where it comes out below
        java.util.function.Predicate<Box> under = b -> b.limb == Limb.SKIRT_BACK || b.limb == Limb.SKIRT_SIDE || b.limb == Limb.SKIRT_FRONT && (apart == 0 || Math.abs(b.x + b.w / 2) > apart - 0.3);
        p.boxes.removeIf(b -> under.test(b) && b.y + b.h <= hem + 0.2);
        for (Box b : p.boxes) if (under.test(b)) b.turn(0, 0, 0).taper(1, 1);
        for (int s = -1; s <= 1; s += 2) {
            int q = s < 0 ? RIGHT : LEFT;
            Piece a = cut(p, Limb.SKIRT_FRONT, s, 0.4, -apart, top, -z, -5, top, -z, -apart, hem, -z - 0.5, -5, hem, -z - 0.5).sew(rgb).line(0, low).hem(low);
            Piece b = cut(p, Limb.SKIRT_BACK, s, 0.4, 0, top, z, -5, top, z, 0, hem, z + 0.5, -5, hem, z + 0.5).sew(rgb).hem(low);
            for (Box x : a.rows) x.rect(BACK, 0, 0, x.pw - 1, x.ph - 1, lining);
            for (Box x : b.rows) x.rect(FRONT, 0, 0, x.pw - 1, x.ph - 1, lining);
            for (int i = 0; i < 2; i++) for (int j = 0; j < 2; j++) {
                // two steps down each side, each going with its leg
                double y0 = j == 0 ? top : (top + hem) / 2, y1 = j == 0 ? (top + hem) / 2 : hem;
                Box w = sew(on(p, i == 0 ? Limb.SKIRT_FRONT : Limb.SKIRT_BACK, s, -5.04 - j * 0.12 + i * 0.1, y0, i == 0 ? -z + 0.1 - j * 0.3 : -1, 0.4, y1 - y0, z + 0.9 + j * 0.3), rgb);
                if (j == 1) w.rect(q, 0, w.ph - 1, w.pd - 1, w.ph - 1, low);
                w.rect(s < 0 ? LEFT : RIGHT, 0, 0, w.pd - 1, w.ph - 1, lining);
            }
            sew(on(p, Limb.SKIRT_SIDE, s, -4.86, top, -z + 0.3, 0.4, hem - top - 0.1, 2 * z - 0.6), mul(rgb, 0.9f));
        }
    }

    /** Thick wool to the thigh: horn toggles in rope loops, a yoke over the shoulders, big pockets with flaps, a hood. */
    private static void duffle(Paint p, int[] c) {
        untie(p);
        int rgb = c[0], lit = mul(rgb, 1.1f), low = mul(rgb, 0.7f), rope = c[2], horn = c[1];
        body(p, rgb, 0.9, 12, SHUT, 2, false);
        for (Area a : LEGS) p.wrap(a, UNDER, 0, 9, rgb);
        sleeves(p, rgb, 0.8, 7.3, 0);
        for (Limb l : LOWER) {
            round(sew(p.shell(l, 1, 7.1, 8.6), lit), 0, low);
            sew(on(p, l, -3.2, 7.5, -2, 0.35, 0.6, 2), mul(rgb, 0.84f)).small();
        }
        skirts(p, rgb, mul(rgb, 0.6f), 3.04, 11, 17, 0);
        for (int s = -1; s <= 1; s += 2) {
            sew(on(p, Limb.CHEST, s, -5, 0, -3.1, 5, 2.5, 0.3), lit).rect(FRONT, 0, 4, 9, 4, low);
            sew(on(p, Limb.CHEST, s, -5, 0, 2.8, 5, 3, 0.3), lit).rect(BACK, 0, 5, 9, 5, low);
            pocket(p, Limb.SKIRT_FRONT, s, -4.5, 12.5, -3.6, 3, 3, rgb);
            sew(on(p, Limb.SKIRT_FRONT, s, -4.5, 12, -3.72, 3, 1, 0.3), lit).rect(FRONT, 0, 1, 5, 1, low);
        }
        // the front laps over; four toggles
        sew(p.box(Limb.CHEST, -1, 1.5, -3.2, 2, 6.6, 0.3), mul(rgb, 1.05f)).rect(FRONT, 0, 0, 0, 20, low);
        sew(p.box(Limb.HIPS, -1, 8, -3.2, 2, 4, 0.3), mul(rgb, 1.05f)).rect(FRONT, 0, 0, 0, 20, low);
        for (int i = 0; i < 4; i++) {
            Limb l = i < 3 ? Limb.CHEST : Limb.HIPS;
            double y = 2.5 + i * 2.15;
            for (int s = -1; s <= 1; s += 2) {
                on(p, l, s, -2.5, y, -3.36, 2, 0.5, 0.25).fill(rope).small();
                sew(on(p, l, s, -3, y - 0.25, -3.4, 1, 1, 0.3), horn);
            }
            p.box(l, -1, y, -3.7, 2, 0.5, 0.5).fade(mul(horn, 1.3f), mul(horn, 0.9f));
        }
        hood(p, rgb, rope, 3.36);
    }

    /** Square and heavy, two rows of buttons, wide lapels that could be turned up, slanted pockets. */
    private static void peaCoat(Paint p, int[] c) {
        flat(p);
        int rgb = c[0], lit = mul(rgb, 1.13f), low = mul(rgb, 0.7f);
        double out = 0.9, hem = 13.6, z = -2 - out;
        Front o = vee(2, 3.5);
        Box[] b = body(p, rgb, out, hem, o, 2, true);
        for (Box x : b) x.rect(BACK, x.pw / 2, 0, x.pw / 2, 20, low);
        sleeves(p, rgb, 0.8, 7.3, 0);
        for (Limb l : LOWER) {
            round(sew(p.shell(l, 1, 7.1, 8.6), lit), 0, low);
            on(p, l, -3.2, 7.7, 0, 0.35, 0.5, 0.5).fill(c[1]).small();
        }
        for (int s = -1; s <= 1; s += 2) {
            cut(p, Limb.CHEST, s, 0.35, -2, 1.9, z - 0.34, -5, 1.9, z - 0.34, 0, 5, z - 0.34, -2, 5, z - 0.34).sew(lit).hem(low);
            sew(on(p, Limb.CHEST, s, -4.5, -0.1, z - 0.42, 2.5, 2, 0.4), mul(rgb, 1.22f)).rect(FRONT, 0, 3, 9, 3, low);
            sew(on(p, Limb.CHEST, s, -4.9, -0.35, z, 0.9, 1.6, 5.8), mul(rgb, 1.22f));
            cut(p, Limb.HIPS, s, 0.3, -3, 9, z - 0.34, -3.5, 9, z - 0.34, -4, 12, z - 0.34, -4.5, 12, z - 0.34).sew(lit).line(-1, low);
            for (int i = 0; i < 2; i++) button(p, i == 0 ? Limb.CHEST : Limb.HIPS, s * 1.5, i == 0 ? 6 : 8.6, z - (i == 0 ? 0.4 : 0.56), 1, mul(c[1], 1.5f));
            button(p, Limb.HIPS, s * 1.5, 11, z - 0.56, 1, mul(c[1], 1.5f));
        }
        across(sew(p.box(Limb.CHEST, -4.5, -0.15, -z - 0.05, 9, 2, 0.45), mul(rgb, 1.22f)), BACK, -1, low);
        sew(p.box(Limb.CHEST, -2, 5, z - 0.2, 3, 3.1, 0.3), mul(rgb, 1.04f)).rect(FRONT, 0, 0, 0, 20, low);
        sew(p.box(Limb.HIPS, -2, 8, z - 0.34, 3, hem - 7.9, 0.3), mul(rgb, 1.04f)).rect(FRONT, 0, 0, 0, 20, low);
    }

    /** Zipped to a stand-up collar. bold: a bright-edged yoke and two stripes down each sleeve; else one stripe and a name on the chest. */
    private static void trackTop(Paint p, int[] c, boolean bold) {
        untie(p);
        int rgb = c[0], lit = mul(rgb, 1.13f), low = mul(rgb, 0.74f), trim = c[1];
        double out = 0.7;
        body(p, rgb, out, 11.5, SHUT, 2, false);
        ribs(p.shell(Limb.HIPS, 0.68, 11.3, 12.6), rgb);
        sleeves(p, rgb, 0.62, 7.3, 0.08);
        for (Limb l : LOWER) ribs(p.shell(l, 0.56, 7.2, 8.5), rgb);
        for (int n = 0; n < 2; n++) for (int i = 0; i < (bold ? 2 : 1); i++) {
            on(p, UPPER[n], -2.76, -1.9, bold ? -1 + i * 1.5 : -0.5, 0.3, 6, bold ? 0.5 : 1).fill(trim);
            on(p, LOWER[n], -2.89, 3.9, bold ? -1 + i * 1.5 : -0.5, 0.3, 3.4, bold ? 0.5 : 1).fill(trim);
        }
        for (int s = -1; s <= 1; s += 2) {
            if (bold) {
                sew(on(p, Limb.CHEST, s, -4.5, 0, -2.84, 4.5, 3, 0.25), lit).rect(FRONT, 0, 5, 9, 5, trim);
                sew(on(p, Limb.CHEST, s, -4.5, 0, 2.59, 4.5, 3, 0.25), lit).rect(BACK, 0, 5, 9, 5, trim);
            }
            across(sew(on(p, Limb.CHEST, s, -4, -0.1, -3.06, 3.75, 1.6, 0.4), lit), FRONT, 0, trim);
            sew(on(p, Limb.CHEST, s, -4.5, -0.3, -2.8, 0.6, 1.6, 5.6), lit);
            cut(p, Limb.HIPS, s, 0.25, -2.5, 8.4, -2.9, -3, 8.4, -2.9, -3.5, 11, -2.9, -4, 11, -2.9).sew(bold ? trim : low).small();
        }
        across(sew(p.box(Limb.CHEST, -4, -0.15, 2.62, 8, 1.6, 0.45), lit), BACK, 0, trim);
        Box zip = p.box(Limb.CHEST, -0.25, 0.2, -2.98, 0.5, 7.9, 0.3).fill(0xB4B6BC), zap = p.box(Limb.HIPS, -0.25, 8, -2.98, 0.5, 4.6, 0.3).fill(0xB4B6BC);
        for (Box x : new Box[] {zip, zap}) for (int j = 1; j < x.ph; j += 2) x.px(FRONT, 0, j, 0x7E818A);
        p.box(Limb.CHEST, -0.5, 1.7, -3.14, 1, 1, 0.25).fill(0xD2D3D8).small();
        if (!bold) on(p, Limb.CHEST, 1, -3.5, 3, -2.84, 2.5, 1.5, 0.25).fill(0xF2F0EA).rect(FRONT, 1, 1, 3, 1, 0x3A3D48);
    }

    // ---- bottoms ----

    /** Socks that would come through a trouser leg, out of the way between these two (the leg's own y). */
    private static void overSocks(Paint p, double from, double to) {
        p.boxes.removeIf(b -> (b.limb == Limb.THIGH_R || b.limb == Limb.THIGH_L || b.limb == Limb.SHIN_R || b.limb == Limb.SHIN_L) && b.y + b.h / 2 > from && b.y + b.h / 2 < to);
    }

    /** The top of a pair of trousers: belt and buckle, loops, fly, slanted pockets, two pockets behind. */
    private static void waist(Paint p, int rgb, int belt) {
        int low = mul(rgb, 0.72f);
        Box h = sew(p.shell(Limb.HIPS, 0.24, 9.4, 12.3), rgb);
        h.rect(BACK, h.pw / 2, 0, h.pw / 2, 9, low).rect(FRONT, h.pw / 2, 0, h.pw / 2, 9, low);
        sew(p.shell(Limb.HIPS, 0.34, 9, 10), belt);
        p.box(Limb.HIPS, -1, 9, -2.46, 2, 1, 0.3).fill(0xB8AC90).rect(FRONT, 1, 1, 2, 1, belt);
        for (int s = -1; s <= 1; s += 2) {
            for (int f = -1; f <= 1; f += 2) on(p, Limb.HIPS, s, -2.5, 8.9, f < 0 ? -2.42 : 2.22, 0.5, 1.2, 0.2).fill(mul(rgb, 1.1f)).small();
            cut(p, Limb.HIPS, s, 0.2, -2.5, 10.2, -2.36, -3, 10.2, -2.36, -3.5, 12.2, -2.36, -4, 12.2, -2.36).sew(low).small();
            on(p, Limb.HIPS, s, -3.5, 10.7, 2.14, 2.5, 0.5, 0.25).fill(low).small();
        }
    }

    /** Straight, pressed to an edge down the front, breaking in a step over the shoe. */
    private static void trousers(Paint p, int[] c) {
        int rgb = c[0], lit = mul(rgb, 1.17f), low = mul(rgb, 0.76f);
        overSocks(p, -1, 11);
        p.trousers(20, rgb);
        waist(p, rgb, 0x3A2C26);
        for (int n = 0; n < 2; n++) {
            Box a = sew(leg(p, THIGHS[n], 0.26, -0.2, 6.2), rgb), b = sew(leg(p, SHINS[n], 0.3, 5.8, 10.2), rgb);
            for (Box x : new Box[] {a, b}) x.rect(n == 0 ? RIGHT : LEFT, 4, 0, 4, 20, low);
            fold(a, FRONT, n == 0 ? 6 : 0, 2, 2, n == 0 ? -1 : 1, rgb);
            fold(b, BACK, n == 0 ? 0 : 6, 0, 2, n == 0 ? 1 : -1, rgb);
            fold(b, FRONT, n == 0 ? 0 : 6, 4, 2, n == 0 ? 1 : -1, rgb);
            on(p, THIGHS[n], -0.5, 0.4, -2.4, 0.5, 5.7, 0.25).fill(lit);
            on(p, SHINS[n], -0.5, 6, -2.44, 0.5, 4, 0.25).fill(lit);
            sew(leg(p, SHINS[n], 0.5, 9.9, 11), mul(rgb, 1.05f));
            sew(on(p, SHINS[n], -2.4, 10.2, -2.74, 4.15, 1.1, 0.6), mul(rgb, 1.05f)).rect(FRONT, 4, 0, 4, 2, lit);
        }
    }

    /** Roomy at the thigh, narrow at the ankle, turned up twice to show the paler inside. */
    private static void rolled(Paint p, int[] c) {
        int rgb = c[0], low = mul(rgb, 0.76f);
        overSocks(p, -1, 9.3);
        p.trousers(18, rgb);
        waist(p, rgb, 0x4A342A);
        for (int n = 0; n < 2; n++) {
            Box a = sew(leg(p, THIGHS[n], 0.5, -0.1, 5.2), rgb), k = sew(leg(p, SHINS[n], 0.4, 5, 7.4), rgb), b = sew(leg(p, SHINS[n], 0.28, 7.2, 8.8), rgb);
            for (Box x : new Box[] {a, k, b}) x.rect(n == 0 ? RIGHT : LEFT, 4, 0, 4, 20, low);
            int w = n == 0 ? -1 : 1;
            fold(a, FRONT, n == 0 ? 6 : 0, 0, 3, w, rgb);
            fold(a, BACK, n == 0 ? 0 : 6, 2, 3, -w, rgb);
            fold(k, FRONT, n == 0 ? 0 : 6, 0, 2, -w, rgb);
            round(sew(leg(p, SHINS[n], 0.56, 8.4, 9.4), c[1]), 1, mul(c[1], 0.84f));
            sew(leg(p, SHINS[n], 0.4, 9.3, 9.9), mul(c[1], 0.86f));
        }
    }

    /** The delinquent's: high-waisted under a broad belt, very wide to the knee and all the way down, drawn in at the ankle. */
    private static void wide(Paint p, int[] c) {
        int rgb = c[0], low = mul(rgb, 0.76f);
        overSocks(p, -1, 11);
        p.trousers(20, rgb);
        sew(p.shell(Limb.HIPS, 0.3, 8.4, 12.3), rgb);
        sew(p.shell(Limb.HIPS, 0.4, 8.5, 9.9), 0x3A2C26);
        p.box(Limb.HIPS, -1, 8.5, -2.52, 2, 1.4, 0.3).fill(c[1]).rect(FRONT, 1, 1, 2, 1, 0x3A2C26);
        for (int n = 0; n < 2; n++) {
            int w = n == 0 ? -1 : 1;
            Box a = sew(leg(p, THIGHS[n], 0.7, -0.1, 6.2), rgb), b = sew(leg(p, SHINS[n], 0.86, 5.8, 9.6), rgb), d = sew(leg(p, SHINS[n], 0.62, 9.4, 10.5), rgb);
            sew(leg(p, SHINS[n], 0.4, 10.3, 11), low);
            for (Box x : new Box[] {a, b}) {
                // two pressed pleats fall from the waist
                int i = n == 0 ? 2 : x.pw - 4;
                x.rect(FRONT, i, 0, i, 20, mul(rgb, 1.17f)).rect(FRONT, i + 1, 0, i + 1, 20, low);
                x.rect(n == 0 ? RIGHT : LEFT, 5, 0, 5, 20, low);
            }
            fold(a, FRONT, n == 0 ? 7 : 1, 4, 3, w, rgb);
            fold(a, BACK, n == 0 ? 0 : 7, 2, 3, -w, rgb);
            fold(b, FRONT, n == 0 ? 7 : 1, 2, 2, w, rgb);
            fold(b, BACK, n == 0 ? 7 : 1, 1, 3, w, rgb);
            fold(d, FRONT, 2, 0, 1, 1, rgb);
        }
    }

    /** What's woven into a skirt: f the face, from: how far round its first pixel is. */
    private interface Weave {
        void on(Box b, int f, int from, int[] c, float k);
    }

    private static final Weave PLAIN = (b, f, from, c, k) -> across(b, f, -1, mul(c[0], 0.78f * k)),
        LINES = (b, f, from, c, k) -> {
            across(b, f, -2, mul(c[1], k));
            across(b, f, -4, mul(c[1], k));
        },
        CHECK = (b, f, from, c, k) -> {
            // in whole pixels: bands crossing, a fine line between them
            int n = b.across(f), m = b.down(f);
            for (int j = 0; j < m; j++) for (int i = 0; i < n; i++) {
                int x = Math.floorMod(from + i, 8), y = j % 8;
                boolean a = x == 2 || x == 3, d = y == 2 || y == 3;
                int v = a && d ? c[1] : a || d ? mix(c[0], c[1], 0.55f) : x == 6 || y == 6 ? mix(c[0], c[2], 0.75f) : c[0];
                b.px(f, i, j, mul(v, k * (j == m - 1 ? 0.86f : 1)));
            }
        };

    /** The waist of a skirt: a band with its clasp, and the start of the cloth below. */
    private static void band(Paint p, int rgb, double len) {
        p.wrap(Area.BODY, UNDER, 18, 23, rgb);
        for (Area a : LEGS) for (int f : ROUND) p.rect(a, UNDER, f, 0, 0, 7, len > 8 ? 9 : 5, mul(rgb, 0.5f));
        round(sew(p.shell(Limb.HIPS, 0.34, 9, 10.2), mul(rgb, 1.1f)), 1, mul(rgb, 0.72f));
        sew(p.shell(Limb.HIPS, 0.38, 10.1, 11), rgb);
        p.box(Limb.HIPS, 2.5, 9.1, -2.46, 1, 1, 0.3).fill(0xC9B27A).small();
    }

    /**
     * Knife pleats, each its own fold of cloth over a darker one behind. len: how long; lean: how far it stands out. The sides go with the
     * front and with the back as well, so it never opens when you run.
     */
    private static void skirt(Paint p, int[] c, double len, double lean, Weave weave) {
        int rgb = c[0];
        band(p, rgb, len);
        double top = 10.6;
        float a = (float) (lean + 6);
        for (int s = -1; s <= 1; s += 2) for (int layer = 0; layer < 2; layer++) for (int i = 0; i < 5 - layer; i++) {
            double x = -4.45 + (i + layer * 0.5) * 1.78, f = layer == 0 ? 2.46 : 2.14;
            float k = layer == 0 ? 1 : 0.66f;
            int q = s < 0 ? FRONT : BACK;
            Box b = sew(p.box(s < 0 ? Limb.SKIRT_FRONT : Limb.SKIRT_BACK, x, top, s < 0 ? -f : f - 0.45, 1.8, len, 0.45), mul(rgb, k));
            b.turn(s * a, 0, (float) (-(x + 0.89) * (lean + 2) / 3.56));
            weave.on(b, q, i * 4, c, k);
            for (int j = 0; j < b.ph; j++) b.px(q, 0, j, mul(b.faces[q][j * b.pw] & 0xFFFFFF, 1.14f)).px(q, 3, j, mul(b.faces[q][j * b.pw + 3] & 0xFFFFFF, 0.8f));
        }
        for (int s = -1; s <= 1; s += 2) {
            int q = s < 0 ? RIGHT : LEFT;
            for (int i = 0; i < 3; i++) {
                Box b = sew(on(p, Limb.SKIRT_SIDE, s, -4.62 + (i == 1 ? 0.06 : 0), top, -2.4 + i * 1.6, 0.45, len, 1.6), mul(rgb, i == 1 ? 0.92f : 1)).turn((i - 1) * a * 0.85f, 0, s * -(float) (lean + 2));
                weave.on(b, q, i * 3, c, i == 1 ? 0.92f : 1);
                for (int j = 0; j < b.ph; j++) b.px(q, 0, j, mul(b.faces[q][j * b.pd] & 0xFFFFFF, 1.14f)).px(q, b.pd - 1, j, mul(b.faces[q][j * b.pd + b.pd - 1] & 0xFFFFFF, 0.8f));
            }
            // behind them, whole pieces that widen to the hem: one that stays, one with each leg
            float wide = (float) (1 + 2 * len * Math.tan(Math.toRadians(a * 0.85)) / 4.6);
            for (int i = 0; i < 3; i++) {
                Box b = sew(on(p, i == 0 ? Limb.SKIRT_FRONT : i == 1 ? Limb.SKIRT_BACK : Limb.SKIRT_SIDE, s, -4.06 - i * 0.14, top, -2.3, 0.3, len - 0.1 - i * 0.05, 4.6), mul(rgb, 0.8f)).turn(0, 0, s * -(float) (lean + 2)).taper(1, wide);
                weave.on(b, q, 0, c, 0.8f);
            }
        }
    }

    /** The plainer one: a flat panel in front and behind with one deep pleat at each side of it, a stitched hem. */
    private static void boxSkirt(Paint p, int[] c) {
        int rgb = c[0], low = mul(rgb, 0.72f);
        double top = 10.6, len = 6.4;
        band(p, rgb, len);
        for (int s = -1; s <= 1; s += 2) {
            int q = s < 0 ? FRONT : BACK;
            Limb l = s < 0 ? Limb.SKIRT_FRONT : Limb.SKIRT_BACK;
            sew(p.box(l, -4.3, top, s < 0 ? -2.1 : 1.7, 8.6, len - 0.1, 0.4), mul(rgb, 0.7f)).turn(s * 10, 0, 0);
            Box m = sew(p.box(l, -2, top, s < 0 ? -2.44 : 2.04, 4, len, 0.4), mul(rgb, 1.05f)).turn(s * 10, 0, 0);
            across(m.rect(q, 0, 0, 0, 20, mul(rgb, 1.15f)).rect(q, m.pw - 1, 0, m.pw - 1, 20, low), q, -2, low);
            for (int w = -1; w <= 1; w += 2) across(sew(on(p, l, w, -4.5, top, s < 0 ? -2.36 : 1.96, 2, len, 0.4), rgb).turn(s * 10, 0, w * -4), q, -2, low);
        }
        for (int s = -1; s <= 1; s += 2) {
            int q = s < 0 ? RIGHT : LEFT;
            across(sew(on(p, Limb.SKIRT_SIDE, s, -4.62, top, -2.4, 0.4, len, 4.8), rgb).turn(0, 0, s * -10), q, -2, low);
            for (int f = -1; f <= 1; f += 2) across(sew(on(p, f < 0 ? Limb.SKIRT_FRONT : Limb.SKIRT_BACK, s, f < 0 ? -4.4 : -4.2, top, f < 0 ? -2.3 : -1.9, 0.4, len, 4.2), mul(rgb, 0.9f)).turn(f * 5, 0, s * -10), q, -2, low);
        }
    }

    /** Tailored, to above the knee, with a turned hem. */
    private static void shorts(Paint p, int[] c) {
        int rgb = c[0], low = mul(rgb, 0.76f);
        overSocks(p, -1, 4.6);
        p.trousers(10, rgb);
        waist(p, rgb, 0x5A4030);
        for (int n = 0; n < 2; n++) {
            Box a = sew(leg(p, THIGHS[n], 0.42, -0.1, 4.6), rgb);
            a.rect(n == 0 ? RIGHT : LEFT, 4, 0, 4, 9, low);
            fold(a, FRONT, n == 0 ? 6 : 0, 2, 2, n == 0 ? -1 : 1, rgb);
            fold(a, BACK, n == 0 ? 0 : 6, 2, 2, n == 0 ? 1 : -1, rgb);
            on(p, THIGHS[n], -0.5, 0.3, -2.54, 0.5, 4, 0.25).fill(mul(rgb, 1.15f));
            round(sew(leg(p, THIGHS[n], 0.62, 4.2, 5.2), mul(rgb, 1.08f)), 1, low);
        }
    }

    /** A gathered waist, and its cord in two ends. */
    private static void drawn(Paint p, int rgb, int cord) {
        sew(p.shell(Limb.HIPS, 0.3, 9.6, 12.3), rgb);
        ribs(p.shell(Limb.HIPS, 0.38, 9.1, 10.1), rgb);
        for (int s = -1; s <= 1; s += 2) p.box(Limb.HIPS, s < 0 ? -1 : 0.5, 9.9, -2.48, 0.5, s < 0 ? 2 : 1.5, 0.2).fill(cord).small();
    }

    /** For games: a stripe and a slit at the side, legs that stand well away. */
    private static void gameShorts(Paint p, int[] c, double to, double out) {
        int rgb = c[0], trim = c[1];
        overSocks(p, -1, to - 0.6);
        p.trousers((int) (to * 2), rgb);
        drawn(p, rgb, trim);
        for (int n = 0; n < 2; n++) {
            int s = n == 0 ? -1 : 1;
            Box a = sew(leg(p, THIGHS[n], out, -0.15, to - 0.8), rgb), h = sew(leg(p, THIGHS[n], out + 0.16, to - 1, to), rgb);
            round(h, 1, trim);
            fold(a, FRONT, n == 0 ? 6 : 1, 0, 3, s, rgb);
            fold(a, FRONT, n == 0 ? 0 : 7, 4, 2, -s, rgb);
            fold(a, BACK, n == 0 ? 0 : 7, 1, 3, -s, rgb);
            on(p, THIGHS[n], -2.2 - out, 0, -1, 0.3, to - 1, 2).fill(trim);
            on(p, THIGHS[n], -2.3 - out, to - 1, -0.5, 0.3, 1.05, 1).fill(mul(rgb, 0.6f)).small();
        }
    }

    /** Soft and roomy, two stripes down the side, gathered at the ankle. */
    private static void trackBottoms(Paint p, int[] c) {
        int rgb = c[0], trim = c[1];
        overSocks(p, -1, 11);
        p.trousers(20, rgb);
        drawn(p, rgb, trim);
        for (int n = 0; n < 2; n++) {
            int s = n == 0 ? -1 : 1;
            Box a = sew(leg(p, THIGHS[n], 0.44, -0.15, 6.2), rgb), b = sew(leg(p, SHINS[n], 0.5, 5.8, 9.4), rgb);
            fold(a, FRONT, n == 0 ? 6 : 0, 2, 2, s, rgb);
            fold(a, BACK, n == 0 ? 0 : 6, 2, 3, -s, rgb);
            fold(b, FRONT, n == 0 ? 0 : 6, 0, 2, -s, rgb);
            fold(b, BACK, n == 0 ? 6 : 0, 2, 2, s, rgb);
            for (int i = 0; i < 2; i++) {
                on(p, THIGHS[n], -2.6, 0, -1 + i * 1.5, 0.3, 6, 0.5).fill(trim);
                on(p, SHINS[n], -2.66, 5.9, -1 + i * 1.5, 0.3, 3.4, 0.5).fill(trim);
            }
            Box d = sew(leg(p, SHINS[n], 0.64, 9.2, 10.2), rgb);
            fold(d, FRONT, n == 0 ? 2 : 4, 0, 1, s, rgb);
            ribs(leg(p, SHINS[n], 0.38, 10, 10.9), rgb);
        }
    }

    /** Wide cotton that stops above the ankle: a drawstring, patches sewn over the knees, a stitched hem. */
    private static void giTrousers(Paint p, int[] c) {
        int rgb = c[0], low = mul(rgb, 0.82f);
        overSocks(p, -1, 9.4);
        p.trousers(18, rgb);
        round(sew(p.shell(Limb.HIPS, 0.3, 9.2, 12.3), rgb), 1, low);
        for (int s = -1; s <= 1; s += 2) p.box(Limb.HIPS, s < 0 ? -1 : 0.5, 9.5, -2.48, 0.5, s < 0 ? 2 : 1.5, 0.2).fill(mul(rgb, 0.9f)).small();
        for (int n = 0; n < 2; n++) {
            int s = n == 0 ? -1 : 1;
            Box a = sew(leg(p, THIGHS[n], 0.5, -0.1, 6.2), rgb), b = sew(leg(p, SHINS[n], 0.66, 5.9, 8.8), rgb), h = sew(leg(p, SHINS[n], 0.8, 8.5, 9.6), rgb);
            fold(a, FRONT, n == 0 ? 6 : 1, 0, 3, s, rgb);
            fold(a, BACK, n == 0 ? 0 : 6, 2, 3, -s, rgb);
            fold(b, BACK, n == 0 ? 6 : 1, 0, 2, s, rgb);
            round(h, 0, low);
            Box k = sew(on(p, SHINS[n], -2, 5.6, -2.84, 3.5, 2.4, 0.35), mul(rgb, 1.03f));
            k.rect(FRONT, 0, 0, 6, 0, low).rect(FRONT, 0, 4, 6, 4, low).rect(FRONT, 0, 0, 0, 4, low).rect(FRONT, 6, 0, 6, 4, low);
        }
    }

    /** Deep pleats down the front, one behind, a stiff board at the small of the back, and its bands tied in front. */
    private static void hakama(Paint p, int[] c) {
        int rgb = c[0], lit = mul(rgb, 1.15f), low = mul(rgb, 0.7f);
        overSocks(p, -1, 9);
        p.wrap(Area.BODY, UNDER, 16, 23, rgb);
        for (Area a : LEGS) p.wrap(a, UNDER, 0, 18, mul(rgb, 0.7f));
        sew(p.shell(Limb.HIPS, 0.5, 8.4, 11.4), rgb);
        round(sew(p.shell(Limb.HIPS, 0.64, 8.5, 9.9), lit), 1, low);
        for (Limb l : THIGHS) sew(leg(p, l, 0.3, 0, 6.2), mul(rgb, 0.7f));
        for (Limb l : SHINS) sew(leg(p, l, 0.34, 5.8, 8.6), mul(rgb, 0.7f));
        for (int s = -1; s <= 1; s += 2) cut(p, Limb.HIPS, s, 0.35, 0, 7.3, 2.95, -2, 7.3, 2.95, 0, 9.8, 2.95, -3.5, 9.8, 2.95).sew(lit).row(0, low);
        sew(p.box(Limb.HIPS, -1, 8.5, -3.06, 2, 1.4, 0.5), mul(rgb, 1.25f)).rect(FRONT, 2, 0, 2, 2, low);
        double top = 10.1, hem = 21.4;
        for (int s = -1; s <= 1; s += 2) {
            cut(p, Limb.SKIRT_FRONT, s, 0.3, 0, 9.7, -3.1, -1, 9.7, -3.1, -0.5, s < 0 ? 14.5 : 13.7, -3.5, -1.5, s < 0 ? 14.5 : 13.7, -3.5).sew(lit).hem(low).hang(0.1f);
            for (int i = 0; i < 3; i++) {
                // pleats lapping outwards, each a step further back
                double a = -i * 1.5, f = -2.72 + i * 0.18, g = -3.6 + i * 0.18, h = i == 2 ? 0.5 : 0;
                cut(p, Limb.SKIRT_FRONT, s, 0.45, a, top, f, a - 1.5, top, f, a, hem, g, a - 1.5 - h, hem, g).sew(mul(rgb, 1 - i * 0.03f)).line(0, low).line(-1, lit).hem(low);
            }
            cut(p, Limb.SKIRT_BACK, s, 0.45, 0, top, 2.72, -2, top, 2.72, 0, hem, 3.5, -2, hem, 3.5).sew(rgb).line(0, low).line(-1, lit).hem(low);
            cut(p, Limb.SKIRT_BACK, s, 0.45, -2, top, 2.52, -4.5, top, 2.52, -2, hem, 3.3, -5, hem, 3.3).sew(mul(rgb, 0.96f)).line(-1, lit).hem(low);
            int q = s < 0 ? RIGHT : LEFT;
            for (int f = -1; f <= 1; f += 2) for (int j = 0; j < 2; j++) {
                // the open sides, with the cloth inside them, in two steps
                double y = j == 0 ? top : 15.5;
                Box w = sew(on(p, f < 0 ? Limb.SKIRT_FRONT : Limb.SKIRT_BACK, s, f < 0 ? -4.74 - j * 0.3 : -4.6 - j * 0.3, y, f < 0 ? -2.3 - j * 0.5 : -1.5, 0.4, j == 0 ? 5.6 : hem - y, 3.8 + j * 0.5), mul(rgb, f < 0 ? 0.96f : 0.86f));
                w.rect(q, 3, 0, 3, 30, low);
                if (j == 1) across(w, q, -1, low);
            }
            sew(on(p, Limb.SKIRT_SIDE, s, -4.5, top, -2.5, 0.4, hem - top - 0.2, 5), mul(rgb, 0.78f));
        }
    }

    // ---- for the neck ----

    /** How far forward whatever's on comes here: what a tie lies on. */
    private static double front(Paint p, double x, double y) {
        double z = -2.1;
        for (Box b : p.boxes) {
            if (b.small || b.hang > 0 || b.free != null || b.limb != Limb.CHEST && b.limb != Limb.HIPS) continue;
            if (b.x > x - 0.25 || b.x + b.w < x + 0.25 || b.y > y || b.y + b.h < y) continue;
            int i = (int) Math.min(b.pw - 1, (x - b.x) / b.w * b.pw), j = (int) Math.min(b.ph - 1, (y - b.y) / b.h * b.ph);
            if (b.faces[FRONT][j * b.pw + i] != 0) z = Math.min(z, b.z);
        }
        return z;
    }

    /** Off with whatever's tied there already. */
    private static void untie(Paint p) {
        p.boxes.removeIf(b -> b.hang == TIED);
    }

    /** Closed over: a bow that stands too far out to go under comes off; a tie stays. */
    private static void flat(Paint p) {
        for (Box b : p.boxes) if (b.hang == TIED && b.z < -2.9) {
            untie(p);
            return;
        }
    }

    /** How far down it can hang before something closes over it. */
    private static double reach(Paint p, double from, double to, double lie) {
        double end = from;
        while (end < to && front(p, 0, end + 0.2) > lie - 0.25) end += 0.1;
        return end;
    }

    /** Striped in steps, its knot between the points of the collar, tucked into whatever closes over it. loose: pulled down and askew. */
    private static void tie(Paint p, int[] c, boolean loose) {
        untie(p);
        int rgb = c[0], low = mul(rgb, 0.74f);
        double y = loose ? 2 : 0.5, lie = front(p, 0, y + 1), z = lie - 0.16, end = reach(p, y + 1.2, loose ? 9.8 : 9.3, lie), x = loose ? 0.25 : 0;
        p.box(Limb.CHEST, -1, y, z - 0.24, 2, 1, 0.5).fill(mul(rgb, 1.14f)).rect(FRONT, 2, 0, 3, 0, c[1]).rect(FRONT, 0, 1, 3, 1, mul(rgb, 0.95f)).hang(TIED);
        p.box(Limb.CHEST, -0.5, y + 1, z - 0.14, 1, 0.5, 0.4).fill(low).hang(TIED);
        double mid = Math.min(end, 4.6), stop = Math.min(end, 8.05);
        stripes(p.box(Limb.CHEST, -0.75 + x / 2, y + 1.3, z, 1.5, Math.max(0.5, mid - y - 1.3), 0.26), c);
        if (stop > mid) stripes(p.box(Limb.CHEST, -1 + x, mid - 0.05, z - 0.04, 2, stop - mid + 0.05, 0.28), c);
        if (end > 8.4) {
            stripes(p.box(Limb.HIPS, -1 + x, 7.95, z - 0.1, 2, end - 8.4, 0.28), c);
            p.box(Limb.HIPS, -0.5 + x, end - 0.5, z - 0.1, 1, 0.5, 0.28).fill(rgb).hang(TIED);
        }
        // the loop of it, where the collar leaves it bare
        if (loose) for (int s = -1; s <= 1; s += 2) cut(p, Limb.CHEST, s, 0.2, -1.5, 0, z, -2, 0, z, -0.5, y + 0.4, z, -1, y + 0.4, z).sew(mul(rgb, 0.9f)).hang(TIED);
    }

    private static void stripes(Box b, int[] c) {
        b.fill(c[0]);
        int from = Math.round(b.y * 2);
        for (int j = 0; j < b.ph; j++) for (int i = 0; i < b.pw; i++) {
            int q = Math.floorMod(from + j + i, 6);
            if (q == 1) b.px(FRONT, i, j, c[1]);
            else if (q == 2) b.px(FRONT, i, j, mul(c[0], 0.8f));
        }
        b.hang(TIED);
    }

    /** big: two pairs of loops and tails; else a small, neat one. */
    private static void bow(Paint p, int[] c, boolean big) {
        untie(p);
        double z = Math.min(front(p, 0, 1.3), -2.5) - 0.3;
        if (big) {
            knot(p, c[0], c[1], 1.6, z, 2, 2.9);
            for (int s = -1; s <= 1; s += 2) on(p, Limb.CHEST, s, -1.5, 1.1, z - 0.55, 1.1, 1, 0.3).fill(c[0]).hang(TIED);
        } else knot(p, c[0], c[1], 1.3, z, 1, 0);
    }

    /** A narrow ribbon in a flat bow, its long ends hanging. */
    private static void ribbon(Paint p, int[] c) {
        untie(p);
        int rgb = c[0], low = mul(rgb, 0.74f);
        double lie = front(p, 0, 1.3), z = Math.min(lie, -2.5) - 0.26, end = Math.max(3.5, reach(p, 2, 6.6, lie));
        for (int s = -1; s <= 1; s += 2) {
            on(p, Limb.CHEST, s, -1, 1.5, z, 0.5, (s < 0 ? end : Math.max(3, end - 1)) - 1.5, 0.22).fill(rgb).hang(TIED);
            on(p, Limb.CHEST, s, -2, 0.7, z - 0.25, 1.75, 1, 0.3).fill(mul(rgb, 1.14f)).rect(FRONT, 1, 1, 2, 1, low).hang(TIED);
        }
        p.box(Limb.CHEST, -0.5, 0.7, z - 0.4, 1, 1, 0.5).fill(rgb).hang(TIED);
    }

    /** wound: twice round, thick, one end down the front. Else just laid over the shoulders, both ends hanging. */
    private static void scarf(Paint p, int[] c, boolean wound) {
        int rgb = c[0];
        double z = Math.min(front(p, 0, 1.2), Math.min(front(p, 2, 1), front(p, -2, 1))) - 0.1, back = 2.6;
        for (Box b : p.boxes) if (b.limb == Limb.CHEST && !b.small && b.y < 1.5 && b.free == null) back = Math.max(back, Math.min(3, b.z + b.d));
        for (int turn = 0; turn < (wound ? 2 : 1); turn++) {
            double y = turn == 0 ? 1 : -0.3, f = z - (turn == 0 ? 0.5 : 0.8), w = turn == 0 ? 4 : 4.5;
            if (wound) plaid(sew(p.box(Limb.CHEST, -w, y, f, 2 * w, 1.5, 1), rgb), c, 0);
            if (!wound) y = -0.2;
            plaid(sew(p.box(Limb.CHEST, -w, y, back - 0.4, 2 * w, 1.5, 1), rgb), c, 0);
            for (int s = -1; s <= 1; s += 2) plaid(sew(on(p, Limb.CHEST, s, -w - 0.5, y - 0.2, f + 0.3, 1, 1.5, back - f), rgb), c, 0);
        }
        double q = z;
        for (double y = 3; y < 9; y += 0.5) q = Math.min(q, Math.min(front(p, 2.5, y), front(p, -2.5, y)));
        q = Math.max(q, -3.4) - 0.4;
        for (int s = wound ? 1 : -1; s <= 1; s += 2) {
            double to = wound ? 8 : s < 0 ? 8 : 7;
            plaid(sew(on(p, Limb.CHEST, s, wound ? -3 : -4, wound ? 1.5 : -0.1, q, 2, to - (wound ? 1.5 : -0.1), 0.45), rgb), c, 3);
            for (int i = 0; i < 2; i++) on(p, Limb.CHEST, s, (wound ? -3 : -4) + i, to, q + 0.05, 0.5, 0.8, 0.3).fill(c[2]).small();
            for (int i = 0; i < 2; i++) on(p, Limb.CHEST, s, (wound ? -2.5 : -3.5) + i, to, q + 0.05, 0.5, 0.5, 0.3).fill(rgb).small();
        }
    }

    /** A scarf's pattern in whole pixels: bands across, and a thin line beside each. */
    private static Box plaid(Box b, int[] c, int from) {
        boolean tall = b.ph > b.pw;
        for (int f = 0; f < 4; f++) for (int j = 0; j < b.down(f); j++) for (int i = 0; i < b.across(f); i++) {
            int a = (tall ? j + from : i) % 8;
            if (a == 2 || a == 3) b.px(f, i, j, c[1]);
            else if (a == 5) b.px(f, i, j, c[2]);
        }
        return b;
    }

    // ---- socks and shoes ----

    private static void kneeSocks(Paint p, int[] c) {
        int rgb = c[0];
        for (Area a : LEGS) p.wrap(a, UNDER, 11, 23, rgb);
        for (int n = 0; n < 2; n++) {
            Box b = sew(leg(p, SHINS[n], 0.14, 6, 10.9), rgb);
            fold(b, FRONT, n == 0 ? 0 : 6, 6, 1, 1, rgb);
            round(ribs(leg(p, SHINS[n], 0.28, 5.6, 7), rgb), 1, c[1]);
            sew(leg(p, SHINS[n], 0.22, 10, 10.5), mul(rgb, 0.88f)).small();
        }
    }

    private static void crewSocks(Paint p, int[] c) {
        for (Area a : LEGS) p.wrap(a, UNDER, 16, 23, c[0]);
        for (Limb l : SHINS) {
            sew(leg(p, l, 0.16, 8.6, 10.9), c[0]);
            round(ribs(leg(p, l, 0.28, 8, 9.5), c[0]), 1, c[1]);
            sew(leg(p, l, 0.26, 10, 10.5), mul(c[0], 0.88f)).small();
        }
    }

    /** Far too long, pushed down in heavy rolls, widest over the shoe. */
    private static void looseSocks(Paint p, int[] c) {
        int rgb = c[0];
        for (Area a : LEGS) p.wrap(a, UNDER, 12, 23, rgb);
        double[] out = {0.3, 0.56, 0.44, 0.76, 0.6, 0.96};
        for (Limb l : SHINS) for (int i = 0; i < out.length; i++) {
            Box b = sew(leg(p, l, out[i], 6 + i * 0.8, 6.95 + i * 0.8), mul(rgb, i % 2 == 0 ? 0.88f : 1));
            round(b, 1, mul(rgb, 0.86f));
        }
    }

    private static void tights(Paint p, int[] c) {
        int rgb = c[0];
        for (Area a : LEGS) p.wrap(a, UNDER, 0, 23, rgb);
        for (int n = 0; n < 2; n++) {
            Box a = sew(leg(p, THIGHS[n], 0.1, 0, 6.05), rgb), b = sew(leg(p, SHINS[n], 0.12, 5.95, 11), rgb);
            for (Box x : new Box[] {a, b}) x.rect(FRONT, n == 0 ? 2 : 4, 0, n == 0 ? 3 : 5, 20, mul(rgb, 1.16f)).rect(BACK, 4, 0, 4, 20, mul(rgb, 0.8f)); // the light down the front of the leg, the seam behind
            sew(leg(p, SHINS[n], 0.2, 10, 10.5), mul(rgb, 0.86f)).small();
        }
    }

    /** Thick pads over the knees, ribbed above and below, and short socks. */
    private static void kneepads(Paint p, int[] c) {
        crewSocks(p, new int[] {c[1], c[0]});
        int rgb = c[0];
        for (Area a : LEGS) p.wrap(a, UNDER, 10, 14, rgb);
        for (Limb l : SHINS) {
            ribs(leg(p, l, 0.24, 5, 8), rgb);
            sew(on(p, l, -2.25, 5.4, -2.8, 4, 2.2, 0.9), mul(rgb, 1.14f)).rect(FRONT, 0, 2, 9, 2, mul(rgb, 0.76f));
            sew(on(p, l, -1.75, 5.7, -3, 3, 1.5, 0.4), mul(rgb, 1.24f));
        }
    }

    /** A sole: as wide as the shoe, its front a step narrower. heel: how long a heel stands apart (0: none). */
    private static void sole(Paint p, Limb l, int edge, int rgb, double y, double heel) {
        round(on(p, l, -2.4, y, -3, 4.2, 12.06 - y, 5.5).fill(rgb), 0, edge);
        round(on(p, l, -1.9, y, -3.5, 3.2, 12.06 - y, 0.5).fill(rgb), 0, edge);
        if (heel > 0) on(p, l, -2.46, y + 0.1, 2.56 - heel, 4.3, 12.1 - y, heel).fill(mul(rgb, 0.8f));
    }

    /** The upper of a shoe: a square block for the foot, a lower one for the toe, and a narrower end to it. Gives the foot and the toe. */
    private static Box[] upper(Paint p, Limb l, double top, double toe, double y, int rgb, int cap) {
        Box foot = sew(on(p, l, -2.3, top, -1.5, 4.1, y - top, 3.86), rgb), front = sew(on(p, l, -2.24, toe, -2.9, 4, y - toe, 1.6), cap);
        on(p, l, -1.8, toe + 0.25, -3.4, 3.1, y - toe - 0.25, 0.6).fill(mul(cap, 0.96f));
        return new Box[] {foot, front};
    }

    /** A moccasin toe with its raised plug, a strap with its slot, a stacked heel, a pale line where the sole's sewn. */
    private static void loafers(Paint p, int[] c) {
        int rgb = c[0], lit = mul(rgb, 1.18f);
        for (Area a : LEGS) p.wrap(a, UNDER, 21, 23, rgb);
        for (Limb l : SHINS) {
            round(upper(p, l, 10.3, 10.7, 11.6, rgb, rgb)[0], 0, lit);
            on(p, l, -1.5, 10.55, -2.7, 2.5, 0.4, 1.3).fill(lit).rect(TOP, 1, 1, 2, 1, mul(rgb, 1.6f));
            on(p, l, -2.38, 10.4, -1.9, 4.24, 1, 0.9).fill(mul(rgb, 0.84f)).rect(TOP, 3, 0, 5, 0, 0x140D0B);
            sole(p, l, mul(rgb, 1.45f), mul(rgb, 0.5f), 11.5, 1.5);
        }
    }

    /** Smart ones: a stitched cap, laces over a tongue, a heel. */
    private static void laced(Paint p, int[] c) {
        int rgb = c[0], lit = mul(rgb, 1.18f);
        for (Area a : LEGS) p.wrap(a, UNDER, 21, 23, rgb);
        for (Limb l : SHINS) {
            Box[] b = upper(p, l, 10, 10.7, 11.6, rgb, mul(rgb, 1.1f));
            round(b[0], 0, lit);
            on(p, l, -2.28, 10.66, -2.1, 4.08, 0.95, 0.5).fill(mul(rgb, 0.76f));
            on(p, l, -1.25, 9.8, -2, 2, 0.9, 1).fill(lit);
            for (int i = 0; i < 2; i++) on(p, l, -1.25, 9.95 + i * 0.45, -2.14, 2, 0.25, 0.2).fill(mul(rgb, 0.5f)).small();
            sole(p, l, mul(rgb, 1.45f), mul(rgb, 0.5f), 11.5, 1.5);
        }
    }

    /** White canvas for indoors: a rubber toe in the year's colour, a loop at the heel. strap: a band of elastic across; else laces. */
    private static void indoor(Paint p, int[] c, boolean strap) {
        int rgb = c[0], low = mul(rgb, 0.82f);
        for (Area a : LEGS) p.wrap(a, UNDER, 21, 23, rgb);
        for (Limb l : SHINS) {
            round(upper(p, l, 10.3, 10.8, 11.6, rgb, c[1])[0], 0, strap ? low : c[1]);
            if (strap) on(p, l, -2.38, 10.2, -1.7, 4.24, 1.2, 1).fill(mul(rgb, 1.03f)).rect(TOP, 0, 1, 9, 1, low).rect(FRONT, 0, 1, 9, 1, low);
            else {
                on(p, l, -1.25, 10.1, -1.8, 2, 0.8, 1).fill(mul(rgb, 1.03f));
                for (int i = 0; i < 2; i++) on(p, l, -1.25, 10.2 + i * 0.4, -1.94, 2, 0.25, 0.2).fill(c[1]).small();
            }
            on(p, l, -0.75, 10, 2.16, 1, 1.2, 0.3).fill(c[1]).small();
            sole(p, l, mul(rgb, 1.03f), c[1], 11.5, 0);
        }
    }

    /** Laces over a padded tongue, a flash down the side, a heel panel with its tab, a deep two-part sole. */
    private static void trainer(Paint p, int[] c) {
        int rgb = c[0], accent = c[1], pale = c[2];
        for (Area a : LEGS) p.wrap(a, UNDER, 21, 23, rgb);
        for (Limb l : SHINS) {
            upper(p, l, 10, 10.7, 11.4, rgb, accent);
            sew(on(p, l, -2.28, 10.5, -2.4, 4.08, 1, 1.2), mul(rgb, 1.05f));
            on(p, l, -1.25, 9.7, -2, 2, 1, 1).fill(mul(rgb, 1.1f));
            for (int i = 0; i < 2; i++) on(p, l, -1.25, 9.95 + i * 0.45, -2.14, 2, 0.25, 0.2).fill(pale).small();
            on(p, l, -2.48, 10.4, -0.5, 0.25, 1, 0.5).fill(accent);
            on(p, l, -2.48, 10.4, 0.5, 0.25, 1, 0.5).fill(accent);
            sew(on(p, l, -2.43, 10.4, 1.44, 4.28, 1, 1), accent);
            on(p, l, -0.75, 9.6, 2.12, 1, 1, 0.3).fill(pale).small();
            sole(p, l, mul(pale, 1.02f), pale, 11.3, 0);
            on(p, l, -2.46, 11.75, -2.9, 4.3, 0.34, 5.5).fill(mul(accent, 0.8f));
        }
    }

    /** The same, up over the ankle: a padded collar, laces all the way, a square patch at the ankle bone. */
    private static void courtBoots(Paint p, int[] c) {
        int rgb = c[0], low = mul(rgb, 0.74f);
        overSocks(p, 8.9, 12);
        trainer(p, c);
        for (Area a : LEGS) p.wrap(a, UNDER, 17, 21, rgb);
        for (Limb l : SHINS) {
            sew(leg(p, l, 0.44, 8.8, 10.4), rgb);
            round(sew(leg(p, l, 0.6, 8.3, 9.3), mul(rgb, 1.1f)), 1, low);
            on(p, l, -2.68, 9.4, -0.5, 0.3, 1, 1).fill(c[1]);
            sew(on(p, l, -1.25, 7.9, -2.84, 2, 2.4, 0.5), c[2]);
            for (int i = 0; i < 2; i++) on(p, l, -1.25, 9 + i * 0.7, -2.96, 2, 0.25, 0.2).fill(c[1]).small();
        }
    }
}
