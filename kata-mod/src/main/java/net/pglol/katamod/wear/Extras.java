package net.pglol.katamod.wear;

import net.pglol.katamod.wear.Paint.Area;

import static net.pglol.katamod.wear.Paint.*;
import static net.pglol.katamod.wear.Rail.in;

/** Shoes, bags, hats, glasses, and everything small: what makes two people in the same uniform different. All in square blocks and steps. */
final class Extras {
    private Extras() {}

    private static final Limb[] SHINS = {Limb.SHIN_R, Limb.SHIN_L}, FOREARMS = {Limb.FOREARM_R, Limb.FOREARM_L};
    private static final int WHITE = 0xEFECE4, INK = 0x1D1E24, STEEL = 0xB9BEC8, GOLD = 0xCDA650, BRASS = 0xB89452;

    static void hang() {
        shoes();
        bags();
        hats();
        small();
    }

    private static void shoes() {
        Rail.add("ex_trainers", "Chunky trainers", Slot.SHOES, 0, "starter street sport", Extras::trainers, in("White and grey", 0xE9E6DF, 0xA9AFB8, 0x3F6E9C), in("Cream and rust", 0xE6DAC2, 0xB9A487, 0xB2532F), in("Black", 0x2A2B31, 0x484B55, 0xD8D5CC), in("Sage", 0xD9DCCB, 0x7F8F76, 0x4B5A48), in("Lilac", 0xE7E3EA, 0xA99BC0, 0x6C5A92));
        Rail.add("ex_plain_trainers", "Plain trainers", Slot.SHOES, 0, "starter street sport school", Extras::plainTrainers, in("White", 0xEAE7E0, 0xB9BEC8), in("Black", 0x2A2B31, 0xEAE7E0), in("Navy", 0x2E3F66, 0xEAE7E0), in("Red", 0xA3342F, 0xEAE7E0), in("Grey", 0x848A95, 0xEAE7E0));
        Rail.add("ex_hightops", "High-tops", Slot.SHOES, 0, "starter street school", Extras::hightops, in("Black", 0x26272D, WHITE, 0xB8443A), in("Red", 0xA3342F, WHITE, 0x26272D), in("Cream", 0xE2D8C2, 0xF1EDE4, 0x6A5B48), in("Navy", 0x2B3A5C, WHITE, 0xC9A45A), in("Forest", 0x36513F, WHITE, 0xD9C9A0));
        Rail.add("ex_canvas", "Canvas shoes", Slot.SHOES, 0, "starter school home street summer", Extras::canvas, in("White", 0xEAE7DF, 0xF4F1EA, 0x50739A), in("Black", 0x2B2C32, WHITE, 0xD5D1C7), in("Mustard", 0xC79A3A, WHITE, 0x6C5222), in("Washed blue", 0x6F8CA8, WHITE, 0x3C5570), in("Brick", 0x9C4B3B, WHITE, 0x5E2A22));
        Rail.add("ex_runners", "Runners", Slot.SHOES, 3900, "sport street", Extras::runners, in("Blue", 0x3A63A0, 0xE8ECF2, 0xE98B3A), in("Grey and lime", 0x7E858F, 0xE5E8EA, 0xB9CF45), in("Black and red", 0x2A2B31, 0x50535D, 0xC8423A), in("White and pink", 0xECE9E6, 0xC9CDD4, 0xD8788E), in("Teal", 0x2F7377, 0xDDE8E6, 0xF0C25A));
        Rail.add("ex_uwabaki", "Indoor school shoes", Slot.SHOES, 0, "starter school", Extras::uwabaki, in("Red toe", 0xECEAE4, 0xB13A3A), in("Blue toe", 0xECEAE4, 0x33568F), in("Green toe", 0xECEAE4, 0x3F7A57));
        Rail.add("ex_court", "Court shoes", Slot.SHOES, 6800, "sport street", Extras::court, in("White and green", 0xEDEAE3, 0x3F7A57, 0xD8D3C6), in("White and navy", 0xEDEAE3, 0x2E3F66, 0xD8D3C6), in("All white", 0xEFECE6, 0xDAD6CC, 0xC9C5BA), in("Black and gum", 0x2A2B30, 0x4A4C55, 0xB07B45));
        Rail.add("ex_skate", "Suede skate shoes", Slot.SHOES, 7400, "street", Extras::skate, in("Brown", 0x6B4A33, 0x8A6547, 0xB98A56), in("Black", 0x2B2A2E, 0x424148, 0xB98A56), in("Olive", 0x5C6142, 0x777C58, 0xE6E0D2), in("Plum", 0x5B3550, 0x7A4D6B, 0xE6E0D2), in("Dusty blue", 0x54718C, 0x7791A8, 0xE6E0D2));
        Rail.add("ex_platform_boots", "Platform boots", Slot.SHOES, 18500, "street night girls", Extras::platforms, in("Black", 0x222227, 0x3A3A43, STEEL), in("Oxblood", 0x5A2028, 0x7A333C, 0xC7B27C), in("White", 0xE6E3DC, 0xCFCBC2, 0x8D919B), in("Plum", 0x3F2A4A, 0x5F4370, STEEL));
        Rail.add("ex_work_boots", "Work boots", Slot.SHOES, 14800, "work outdoor street winter", Extras::workBoots, in("Wheat", 0xB98648, 0x6E4526, 0xE3D3AE), in("Brown", 0x6A4329, 0x3C2619, 0xD0B483), in("Black", 0x2B2A2C, 0x1C1C1F, 0xC7A048), in("Grey", 0x6B6C70, 0x3D3E44, 0xB5502F));
        Rail.add("ex_ankle_boots", "Ankle boots", Slot.SHOES, 12600, "formal street night", Extras::ankleBoots, in("Black", 0x242428, 0x45454E), in("Chestnut", 0x6E3F26, 0x3A2A22), in("Tan", 0xA47647, 0x56402C), in("Grey suede", 0x77757A, 0x4A494F));
        Rail.add("ex_buckle_boots", "Buckled boots", Slot.SHOES, 23800, "street night", Extras::buckleBoots, in("Black", 0x202126, 0x3A3B44, STEEL), in("Dark brown", 0x3D2A20, 0x5E4634, 0xC2A260), in("Bone", 0xD3CCBC, 0xB5AC99, 0x8A8D96));
        Rail.add("ex_rain_boots", "Rain boots", Slot.SHOES, 3200, "outdoor", Extras::rainBoots, in("Yellow", 0xDDB13C, 0xF2EEE2), in("Navy", 0x2C3C5E, 0xE8E4D8), in("Green", 0x46664C, 0xE0D8BE), in("Red", 0xB03D38, 0xF0EAE0));
        Rail.add("ex_mary_janes", "Strap shoes", Slot.SHOES, 6400, "school formal girls", Extras::maryJanes, in("Black", 0x222329, 0xE8E4DA, STEEL), in("Brown", 0x53301F, 0xE8DFCC, GOLD), in("Wine", 0x6B2430, 0xEDE8E0, GOLD), in("Cream", 0xCDBF9F, 0xF1EEE7, 0x8A6B3E));
        Rail.add("ex_slides", "Slides and socks", Slot.SHOES, 1900, "home summer", Extras::slides, in("Black", 0x2A2B30, 0xEDEAE4, 0xC7C9CF), in("Navy", 0x2E3F66, 0xEDEAE4, 0xB8443A), in("Grey", 0x8B8F98, 0x2E3037, 0xE6E3DB), in("Sand", 0xC2AB87, 0x6D7B62, 0xEFE7D6));
        Rail.add("ex_geta", "Geta", Slot.SHOES, 5200, "traditional summer", Extras::geta, in("Red thong", 0xA9794B, 0x9F2F32), in("Black thong", 0x6B4429, 0x24242A), in("Indigo thong", 0xBE9560, 0x2F4573), in("Lacquered", 0x2A1E1D, 0xB23A35));
        Rail.add("ex_zori", "Zori", Slot.SHOES, 4600, "traditional formal summer", Extras::zori, in("Straw", 0xC9AE74, 0x2C2C33, 0xECE8DE), in("Navy", 0x3A4769, 0xC5A860, 0xECE8DE), in("Wine", 0x732F3C, 0xD9C08A, 0xECE8DE), in("Black tabi", 0x8C7A58, 0x9F2F32, 0x25262C));
    }

    private static void bags() {
        Rail.add("ex_school_bag", "School bag", Slot.BAG, 0, "starter school", Extras::schoolBag, in("Brown", 0x5A3A26, 0x8A6340, GOLD, 0xB8443A), in("Black", 0x26272D, 0x454751, STEEL, 0x50739A), in("Navy", 0x2B3854, 0x4D5D80, GOLD, 0xE0C36A));
        Rail.add("ex_messenger", "Messenger bag", Slot.BAG, 7800, "street school work", Extras::messenger, in("Olive", 0x5F6547, 0x3E4330, 0xB79B62), in("Black", 0x2A2B31, 0x4A4D57, 0xB04438), in("Sand", 0xBCA47C, 0x6F5334, 0x4A3A2A), in("Slate", 0x50617A, 0x2E3848, 0xD8D3C6));
        Rail.add("ex_chest_sling", "Chest sling", Slot.BAG, 6900, "street night", Extras::sling, in("Black", 0x26272C, 0x454852, STEEL), in("Khaki", 0x8B8060, 0x5D5640, 0x2B2C31), in("Orange", 0xC4622E, 0x2E3037, 0xE8E4DA), in("Grey", 0x757B86, 0x3F434C, 0x8FC1C9));
        Rail.add("ex_waist_pack", "Waist pack", Slot.BAG, 4200, "street sport summer", Extras::waistPack, in("Black", 0x26272C, 0x454852, STEEL), in("Teal and plum", 0x2F7377, 0x573257, 0xE9C25C), in("Red", 0xA83A35, 0x2C2D33, 0xE8E4DA), in("Cream", 0xD9CFBA, 0x8B7554, 0x5A4632));
        Rail.add("ex_backpack", "Small backpack", Slot.BAG, 9800, "school street outdoor", Extras::backpack, in("Navy", 0x2E3E62, 0x1F2A44, 0x9A6B3E, 0xE0C36A), in("Grey", 0x7A808B, 0x484D57, 0x6B4A33, 0xB8443A), in("Green", 0x4B6650, 0x33463A, 0xA77C4A, 0xEDE8DC), in("Black", 0x27282D, 0x3F414A, 0x5A5D68, 0x8FC1C9), in("Dusty pink", 0xC58F92, 0x8F5E66, 0x7A4B3A, 0xF0E8DA));
        Rail.add("ex_tote", "Tote bag", Slot.BAG, 2400, "street home summer", Extras::tote, in("Natural", 0xDDD2B9, 0x3F5F86, 0xB8443A), in("Black", 0x2A2B30, 0xE4DFD3, 0xC9A45A), in("Green", 0x5B7A5E, 0xEDE6D3, 0xE0B84C), in("Striped", 0xE8E3D6, 0x36486E, 0x36486E));
        Rail.add("ex_drawstring", "Drawstring bag", Slot.BAG, 1800, "sport school", Extras::drawstring, in("Blue", 0x3A5E96, 0xE6E4DD), in("Red", 0xA83A38, 0x2A2B31), in("Black", 0x28292F, 0xB9CF45), in("Grey", 0x8A8F98, 0xE98B3A));
        Rail.add("ex_phone_pouch", "Phone pouch", Slot.BAG, 2900, "street summer", Extras::phonePouch, in("Black", 0x28292F, 0x8FC1C9, STEEL), in("Tan", 0xA87A4C, 0xE8DFCC, GOLD), in("Lilac", 0x9C8CB8, 0xEDE8F0, GOLD), in("Mint", 0x8FB8A6, 0xF0EEE6, STEEL));
        Rail.add("ex_camera", "Camera on a strap", Slot.BAG, 24000, "street outdoor", Extras::camera, in("Silver", 0xC3C6CB, 0x2A2A2F, 0x6B4429), in("Black", 0x3E4047, 0x222227, 0xB04438), in("Brown leather", 0xC3BBA6, 0x6B4429, 0x3E5A48));
        Rail.add("ex_belt_pouch", "Belt pouches", Slot.BAG, 5600, "work outdoor street", Extras::beltPouch, in("Brown", 0x6A4328, 0x3C271A, BRASS), in("Black", 0x27272C, 0x3D3D45, STEEL), in("Canvas", 0x8B8767, 0x5A4630, BRASS));
        Rail.add("ex_box_bag", "Little box bag", Slot.BAG, 8200, "street night girls", Extras::boxBag, in("Wine", 0x74303B, 0x4E1F28, GOLD), in("Black", 0x26262B, 0x45454E, GOLD), in("Cream", 0xE0D5C0, 0xA98560, GOLD), in("Sky", 0x8FAFC8, 0x5D7E9B, STEEL));
        Rail.add("ex_kinchaku", "Kinchaku pouch", Slot.BAG, 3400, "traditional summer", Extras::kinchaku, in("Indigo", 0x33497A, 0xE6E0D0, 0xB23A35), in("Red", 0xA93438, 0xF0E4C8, 0xD0A84C), in("Plum", 0x5D3A63, 0xE4C9D6, 0xD0A84C), in("Green", 0x3F6852, 0xE8E0C4, 0xE6E0D0));
    }

    private static void hats() {
        Rail.add("ex_cap", "Cap", Slot.HEAD, 0, "starter street sport summer", Extras::cap, in("Navy", 0x2C3C60, 0xD9D4C8), in("Black", 0x28292E, 0x8A8F98), in("Sand", 0xC2AC86, 0x6B4B34), in("Forest", 0x3B5645, 0xE0D4B4), in("Red", 0xA83733, 0xEDE8DE), in("Lilac", 0xA79BBE, 0xEFEBF2));
        Rail.add("ex_cap_back", "Cap, backwards", Slot.HEAD, 2600, "street sport summer", Extras::capBack, in("Black", 0x28292E, 0xC8423A), in("Navy", 0x2C3C60, 0xD9D4C8), in("Grey", 0x8A8F98, 0x3A3D46), in("Cream", 0xE2D8C4, 0x3F6E9C), in("Orange", 0xC4622E, 0x2A2B31));
        Rail.add("ex_beanie", "Beanie", Slot.HEAD, 2200, "street winter", Extras::beanie, in("Charcoal", 0x45474F), in("Mustard", 0xC4963A), in("Wine", 0x6E2C36), in("Cream", 0xDFD5C1), in("Teal", 0x33696C), in("Black", 0x27282C));
        Rail.add("ex_bobble", "Bobble hat", Slot.HEAD, 2900, "winter home outdoor", Extras::bobble, in("Red and white", 0xA63A38, 0xEDE8DE), in("Navy and grey", 0x2F3F63, 0xB9BEC8), in("Green and cream", 0x41654F, 0xE6DCC6), in("Pink", 0xCF8D9B, 0xF2EAE6));
        Rail.add("ex_bucket", "Bucket hat", Slot.HEAD, 3600, "street summer outdoor", Extras::bucket, in("Black", 0x2A2B30, 0x5A5D66), in("Sand", 0xC7B48F, 0x8A7350), in("Denim", 0x4F6C8C, 0xD8C79A), in("Olive", 0x636A48, 0x3F4530), in("White", 0xE8E4DB, 0xA9AFB8));
        Rail.add("ex_straw", "Straw hat", Slot.HEAD, 3800, "summer outdoor traditional", Extras::straw, in("Navy band", 0xD3B571, 0x2F3F63), in("Red band", 0xD3B571, 0xA6383A), in("Black band", 0xC2A566, 0x28292E));
        Rail.add("ex_beret", "Beret", Slot.HEAD, 4200, "street formal winter", Extras::beret, in("Black", 0x29292E), in("Wine", 0x7A2E38), in("Camel", 0xB58A55), in("Navy", 0x2E3D60), in("Moss", 0x5A6647));
        Rail.add("ex_sweatband", "Headband", Slot.HEAD, 900, "sport", Extras::sweatband, in("White", 0xEAE7DF, 0x3F6E9C), in("Black", 0x2A2B30, 0xC8423A), in("Red", 0xB03D38, 0xF0EAE0), in("Blue", 0x3A63A0, 0xF0EAE0));
        Rail.add("ex_hachimaki", "Long headband", Slot.HEAD, 1600, "sport traditional", Extras::hachimaki, in("Red", 0xB0322F, 0xD9584C), in("White", 0xEBE7DD, 0xC9C4B6), in("Black", 0x26272C, 0x50535D), in("Indigo", 0x34497A, 0x5B74A8));
        Rail.add("ex_goggles", "Goggles", Slot.HEAD, 7600, "street outdoor work", Extras::goggles, in("Brass", 0xB48A48, 0x4A2F20, 0x7FB4B8), in("Black", 0x3A3B42, 0x222227, 0xD98A3A), in("Steel", 0xA6ACB6, 0x3A3D46, 0x6F9FD0), in("White", 0xE4E1D9, 0x4B6FA0, 0xC9607A));
        Rail.add("ex_headphones", "Headphones", Slot.HEAD, 16800, "street home", Extras::headphonesOn, in("Black", 0x27282D, 0x50535D, 0xC8423A), in("White", 0xE8E5DE, 0xB9BEC8, 0x8FC1C9), in("Blue", 0x35588C, 0x22304C, 0xE8E4DA), in("Cream and tan", 0xE2D6BE, 0x9A6B3E, 0xC7A048));
        Rail.add("ex_hair_clips", "Hair clips", Slot.HEAD, 700, "school street girls", Extras::clips, in("Red and gold", 0xC23B3B, 0xE0B84C), in("Pastel", 0xE7A8B8, 0x9CC7D6), in("Black and white", 0x2A2B30, 0xEDEAE4), in("Green", 0x5E9A78, 0xF0E2B0));
        Rail.add("ex_ribbon", "Ribbon", Slot.HEAD, 1100, "school formal girls", Extras::ribbon, in("Red", 0xB03439), in("Navy", 0x2F3F66), in("Black", 0x28282D), in("White", 0xECE8E0), in("Pink", 0xD98FA2));
        Rail.add("ex_hairpin", "Flower hairpin", Slot.HEAD, 4800, "traditional formal night girls", Extras::hairpin, in("White plum", 0xF0E8E4, 0xD9A94A, 0xC9566A), in("Red", 0xBE3A40, 0xE7C25C, 0xF0E4D8), in("Violet", 0x8A6BB0, 0xE7D08C, 0xE6DCF0));
        Rail.add("ex_shades_up", "Shades, pushed up", Slot.HEAD, 3900, "street summer", Extras::shadesUp, in("Black", 0x24252A, 0x4A5062), in("Tortoise", 0x6A4426, 0x3A2A1E), in("White", 0xE8E4DB, 0x5B6F96));
    }

    private static void small() {
        Rail.add("ex_round_glasses", "Round glasses", Slot.EYES, 0, "starter school home", (p, c) -> glasses(p, c[0], 0, 0, 0), in("Gold", 0xC0994E), in("Black", 0x26272C), in("Silver", 0xA9AEB8), in("Tortoise", 0x6E4828));
        Rail.add("ex_square_glasses", "Square glasses", Slot.EYES, 3200, "school work formal", (p, c) -> glasses(p, c[0], 1, 0, 0), in("Black", 0x24252A), in("Brown", 0x5A3A26), in("Navy", 0x2E3F66), in("Red", 0xA33A38));
        Rail.add("ex_half_rims", "Half-rim glasses", Slot.EYES, 5400, "work formal school", (p, c) -> glasses(p, c[0], 2, 0, 0), in("Black", 0x25262B), in("Silver", 0x9EA4AF), in("Gold", 0xB8934C), in("Wine", 0x6B2A36));
        Rail.add("ex_low_rims", "Under-rim glasses", Slot.EYES, 4800, "school street", (p, c) -> glasses(p, c[0], 3, 0, 0), in("Red", 0xB0393B), in("Black", 0x25262B), in("Blue", 0x3A63A0), in("Green", 0x3F7A57));
        Rail.add("ex_sunglasses", "Sunglasses", Slot.EYES, 4900, "street summer night", (p, c) -> glasses(p, c[0], 1, c[1], 0.66f), in("Black", 0x1F2025, 0x14161E), in("Tortoise", 0x6A4426, 0x2C1C12), in("White", 0xE6E2D9, 0x1C2436), in("Gold", 0xBE964A, 0x1E2A22));
        Rail.add("ex_tinted", "Tinted glasses", Slot.EYES, 6200, "street night", (p, c) -> glasses(p, c[0], 0, c[1], 0.45f), in("Amber", 0xB8934C, 0xE09A2E), in("Rose", 0xC0B0A8, 0xE0667E), in("Blue", 0x9EA4AF, 0x3A7FD0), in("Green", 0x2A2B30, 0x4FA46A), in("Violet", 0xA9AEB8, 0x8A5AC8));
        Rail.add("ex_eyepatch", "Eyepatch", Slot.EYES, 1500, "street", Extras::eyepatch, in("Black", 0x222227, 0x3C3C44), in("White", 0xECE9E2, 0xC9C5BB), in("Brown", 0x4E3222, 0x6E4A32));

        Rail.add("ex_chain", "Chain", Slot.NECK, 5800, "street night", Extras::chain, in("Silver", 0xC4C9D2), in("Gold", 0xCFA544), in("Gunmetal", 0x6A6F7B));
        Rail.add("ex_pendant", "Pendant on a cord", Slot.NECK, 2600, "street traditional outdoor", Extras::pendant, in("Jade", 0x2C2622, 0x5FA080, GOLD), in("Red", 0x2A2B30, 0xB63A3A, STEEL), in("Blue", 0x4E3424, 0x4C7FB8, STEEL), in("Bone", 0x3A2A20, 0xE6DEC8, BRASS));
        Rail.add("ex_choker", "Choker", Slot.NECK, 1300, "street night girls", Extras::choker, in("Black", 0x222227, STEEL), in("Wine", 0x6B2430, GOLD), in("White", 0xEAE6DE, GOLD));
        Rail.add("ex_scarf", "Scarf", Slot.NECK, 3900, "winter street school", (p, c) -> scarf(p, c, true), in("Red check", 0xA63A38, 0xE0A08A), in("Grey check", 0x7E838D, 0x3E424C), in("Camel check", 0xB98F5C, 0x6F2F32), in("Navy and white", 0x2E3E62, 0xE4E0D6), in("Green check", 0x45664F, 0xD9CFAE));
        Rail.add("ex_plain_scarf", "Plain scarf", Slot.NECK, 2800, "winter street school", (p, c) -> scarf(p, c, false), in("Red", 0xA63A38, 0x7E2A2C), in("Black", 0x2C2D33, 0x4A4D56), in("Cream", 0xDCD2BE, 0xB5A98F), in("Navy", 0x2E3E62, 0x50669A));
        Rail.add("ex_snood", "Knitted snood", Slot.NECK, 3200, "winter home", Extras::snood, in("Cream", 0xDCD2BE), in("Charcoal", 0x484A52), in("Rust", 0xA4552F), in("Slate", 0x5A6F88));
        Rail.add("ex_bandana", "Bandana", Slot.NECK, 1200, "street outdoor", Extras::bandana, in("Red", 0xA83533, 0xF0E8DC), in("Navy", 0x2D3F68, 0xE8E4DA), in("Black", 0x28292E, 0xD8D4CA), in("Mustard", 0xC4963A, 0x4A3420));
        Rail.add("ex_mask", "Face mask", Slot.NECK, 400, "street work winter", Extras::maskUp, in("White", 0xEDEBE6, 0xC9CBCF), in("Black", 0x2A2B30, 0x484A52), in("Grey", 0x8D929B, 0x666B75), in("Pale blue", 0xA9C4D4, 0x7FA0B5));
        Rail.add("ex_mask_down", "Face mask, pulled down", Slot.NECK, 400, "street work winter", Extras::maskDown, in("White", 0xEDEBE6, 0xC9CBCF), in("Black", 0x2A2B30, 0x484A52), in("Grey", 0x8D929B, 0x666B75), in("Pale blue", 0xA9C4D4, 0x7FA0B5));
        Rail.add("ex_loose_tie", "Loose tie", Slot.NECK, 1900, "school work street", Extras::looseTie, in("Red stripe", 0x8E2F35, 0xD9C08A), in("Navy stripe", 0x2C3C60, 0xB9BEC8), in("Black", 0x26272C, 0x3C3E46), in("Green stripe", 0x38583F, 0xD9C08A));
        Rail.add("ex_neck_headphones", "Headphones round the neck", Slot.NECK, 16800, "street home", Extras::headphonesDown, in("Black", 0x27282D, 0x50535D, 0xC8423A), in("White", 0xE8E5DE, 0xB9BEC8, 0x8FC1C9), in("Blue", 0x35588C, 0x22304C, 0xE8E4DA), in("Cream and tan", 0xE2D6BE, 0x9A6B3E, 0xC7A048));

        Rail.add("ex_studs", "Studs", Slot.EARS, 1400, "street formal", Extras::studs, in("Silver", 0xD3D7DE), in("Gold", 0xD0A444), in("Black", 0x24252A), in("Red", 0xB63A3A));
        Rail.add("ex_hoops", "Hoops", Slot.EARS, 2200, "street night", Extras::hoops, in("Gold", 0xD0A444), in("Silver", 0xC4C9D2), in("Black", 0x2A2B30));
        Rail.add("ex_drops", "Long drops", Slot.EARS, 3600, "formal night traditional", Extras::drops, in("Red and gold", 0xD0A444, 0xB63238), in("Silver and blue", 0xC4C9D2, 0x3F74B0), in("Jade", 0xCFAE62, 0x5FA080), in("Black", 0xC4C9D2, 0x24252A));
        Rail.add("ex_cuffs", "Ear cuffs", Slot.EARS, 2800, "street night", Extras::cuffs, in("Silver", 0xC4C9D2), in("Gold", 0xD0A444), in("Gunmetal", 0x5E636E));
        Rail.add("ex_tassels", "Tassel earrings", Slot.EARS, 2400, "traditional night", Extras::tassels, in("Red", 0xD0A444, 0xB0322F), in("White", 0xC4C9D2, 0xECE8DE), in("Indigo", 0xD0A444, 0x34497A), in("Black", 0xC4C9D2, 0x26272C));

        Rail.add("ex_fingerless", "Fingerless gloves", Slot.HANDS, 3400, "street sport", Extras::fingerless, in("Black", 0x26272C, 0x50535D, STEEL), in("Brown", 0x573723, 0x7A5236, BRASS), in("Red", 0x9C3532, 0x2A2B30, STEEL), in("Navy", 0x2C3B5C, 0x4A5C82, 0xE8E4DA));
        Rail.add("ex_wristbands", "Wristbands", Slot.HANDS, 800, "sport", Extras::wristbands, in("White", 0xEAE7DF, 0x3F6E9C), in("Black", 0x2A2B30, 0xC8423A), in("Red", 0xB03D38, 0xF0EAE0), in("Yellow", 0xDDB13C, 0x2A2B30));
        Rail.add("ex_watch", "Watch", Slot.HANDS, 15800, "work formal school", Extras::watch, in("Steel", 0xB4B9C3, 0xB4B9C3, 0x24344F), in("Brown strap", 0x5E3B26, 0xCFA95A, 0xEFEADD), in("Black strap", 0x26272C, 0x6A6D78, 0x17181C), in("Red strap", 0xA83A35, STEEL, 0xEFEADD));
        Rail.add("ex_rings", "Rings", Slot.HANDS, 4600, "street night", Extras::rings, in("Silver", 0xC9CED7, 0x2C3344), in("Gold", 0xD2A648, 0xA3333A), in("Mixed", 0xD2A648, 0xC9CED7));
        Rail.add("ex_wraps", "Wrapped fists", Slot.HANDS, 600, "sport street", Extras::wraps, in("White", 0xE6E0D2), in("Worn", 0xC9BB9E), in("Black", 0x303138), in("Red", 0xA53A37));
        Rail.add("ex_long_gloves", "Long gloves", Slot.HANDS, 5200, "night formal street", Extras::longGloves, in("Black", 0x25262B, 0x454852), in("White", 0xE9E6DF, 0xC9C5BB), in("Wine", 0x66242F, 0x8C3E4A), in("Navy", 0x2B3854, 0x4A5A80));
        Rail.add("ex_beads", "Bead bracelets", Slot.HANDS, 1700, "traditional street", Extras::beads, in("Wood", 0x6E4528, 0xB98A56), in("Black and red", 0x26272C, 0xB23A35), in("Jade", 0x5FA080, 0xE0D4B0), in("White and blue", 0xE8E4DA, 0x4C7FB8));
    }

    // ---- what they're built with ----

    /** A strap, a cord, a band: along these points (x y z, then which way is out from the body there), this wide and this thick. */
    private static void band(Paint p, Limb limb, double wide, double thick, int rgb, int edge, double[]... q) {
        int n = q.length;
        float[][][] ring = new float[n][4][];
        boolean round = n > 2 && same(q[0], q[n - 1]); // (it goes right round: no seam)
        for (int i = 0; i < n; i++) {
            double[] a = round && i == 0 ? q[n - 2] : q[Math.max(0, i - 1)], b = round && i == n - 1 ? q[1] : q[Math.min(n - 1, i + 1)], o = q[i];
            double[] d = unit(b[0] - a[0], b[1] - a[1], b[2] - a[2]);
            double k = o[3] * d[0] + o[4] * d[1] + o[5] * d[2];
            double[] out = unit(o[3] - k * d[0], o[4] - k * d[1], o[5] - k * d[2]);
            double[] s = {out[1] * d[2] - out[2] * d[1], out[2] * d[0] - out[0] * d[2], out[0] * d[1] - out[1] * d[0]};
            double far = thick * Math.max(1, Math.abs(o[3]) + Math.abs(o[4]) + Math.abs(o[5]) > 1.9 ? 1.41 : 1); // (a square corner)
            for (int c = 0; c < 4; c++) {
                double w = (c & 1) == 0 ? -wide / 2 : wide / 2, t = (c & 2) == 0 ? far : 0;
                ring[i][c] = new float[] {(float) (o[0] + s[0] * w + out[0] * t), (float) (o[1] + s[1] * w + out[1] * t), (float) (o[2] + s[2] * w + out[2] * t)};
            }
        }
        for (int i = 0; i < n - 1; i++) {
            double l = Math.sqrt(Math.pow(q[i + 1][0] - q[i][0], 2) + Math.pow(q[i + 1][1] - q[i][1], 2) + Math.pow(q[i + 1][2] - q[i][2], 2));
            Box b = p.box(limb, 0, 0, 0, wide, l, thick);
            b.free = new float[8][];
            for (int c = 0; c < 4; c++) {
                b.free[(c & 1) + (c & 2) * 2] = ring[i][c];
                b.free[(c & 1) + (c & 2) * 2 + 2] = ring[i + 1][c];
            }
            b.fill(rgb);
            for (int f = 0; f < 4; f++) for (int j = 0; j < b.down(f); j++) for (int x = 0; x < b.across(f); x++) {
                boolean side = f == RIGHT || f == LEFT || b.across(f) > 2 && (x == 0 || x == b.across(f) - 1);
                b.px(f, x, j, side ? edge : rgb);
            }
            if (i > 0 || round) b.open(TOP);
            if (i < n - 2 || round) b.open(BOTTOM);
        }
    }

    private static boolean same(double[] a, double[] b) {
        return Math.abs(a[0] - b[0]) + Math.abs(a[1] - b[1]) + Math.abs(a[2] - b[2]) < 1e-6;
    }

    private static double[] unit(double x, double y, double z) {
        double l = Math.sqrt(x * x + y * y + z * z);
        return l < 1e-9 ? new double[] {0, 0, -1} : new double[] {x / l, y / l, z / l};
    }

    private static double[] at(double x, double y, double z, double ox, double oy, double oz) {
        return new double[] {x, y, z, ox, oy, oz};
    }

    /** Right round, level and square. tilt: how much higher the back is. */
    private static double[][] hoop(double x0, double x1, double z0, double z1, double y, double tilt) {
        double b = y - tilt;
        return new double[][] {at(x0, y, z0, -1, 0, -1), at(x0, b, z1, -1, 0, 1), at(x1, b, z1, 1, 0, 1), at(x1, y, z0, 1, 0, -1), at(x0, y, z0, -1, 0, -1)};
    }

    /** How far out what they've already got on stands: the front, the back, the side of it between these heights. */
    private static double[] fit(Paint p, double y0, double y1, Limb... limbs) {
        double f = -2.3, b = 2.3, s = 4.3;
        for (Box q : p.boxes) {
            if (q.hair || q.small || q.free != null || q.w < 3 || q.h < 1.5 || q.rx != 0 || q.ry != 0 || q.rz != 0 || q.y + q.h < y0 || q.y > y1) continue;
            for (Limb l : limbs) if (q.limb == l) {
                f = Math.min(f, q.z - 0.06);
                b = Math.max(b, q.z + q.d + 0.06);
                if (q.w > 7) s = Math.max(s, q.x + q.w + 0.06);
            }
        }
        return new double[] {Math.max(f, -3.7), Math.min(b, 3.7), Math.min(s, 5.2)};
    }

    /** A strap over the left shoulder, down to the right hip before and behind. Says how far out it lies: front, back, side. */
    private static double[] strap(Paint p, double wide, int rgb, int edge, double low) {
        double[] o = fit(p, 0, 9, Limb.CHEST, Limb.HIPS);
        double f = o[0], b = o[1], s = o[2];
        band(p, Limb.CHEST, wide, 0.3, rgb, edge, at(-s, low, 0, -1, 0, 0), at(-s, low - 0.5, f, -1, 0, -1), at(2.7, -0.4, f, 0, -1, -1), at(2.7, -0.4, b, 0, -1, 1), at(-s, low - 0.5, b, -1, 0, 1), at(-s, low, 0, -1, 0, 0));
        for (int y = 0; y < low * 2; y++) for (int x = 0; x < 2; x++) {
            int at = (int) Math.round(12.4 - (y / 2.0 + 0.4) * (5.4 + 2 * s) / (low - 0.1)) + x;
            p.cloth(Area.BODY, OVER, FRONT, at, y, rgb);
            p.cloth(Area.BODY, OVER, BACK, 15 - at, y, rgb);
        }
        return o;
    }

    /** A strap over each shoulder, from the ribs before to the ribs behind. */
    private static double[] straps(Paint p, double wide, int rgb, int edge, double low) {
        double[] o = fit(p, 0, 9, Limb.CHEST, Limb.HIPS);
        for (int s = -1; s <= 1; s += 2) {
            band(p, Limb.CHEST, wide, 0.3, rgb, edge, at(s * (o[2] - 0.1), low + 0.5, 0, s, 0, 0), at(s * (o[2] - 0.1), low, o[0], s, 0, -1), at(s * 2.7, low - 1.5, o[0], 0, 0, -1), at(s * 2.7, -0.4, o[0], 0, -1, -1), at(s * 2.7, -0.4, o[1], 0, -1, 1), at(s * 2.7, low, o[1], 0, 0, 1));
            for (int y = 0; y < low * 2; y++) for (int f : new int[] {FRONT, BACK}) p.rect(Area.BODY, OVER, f, s < 0 ? 2 : 12, y, s < 0 ? 3 : 13, y, rgb);
        }
        return o;
    }

    /** A buckle: a square of metal, dark in the middle. */
    private static void buckle(Paint p, Limb l, double x, double y, double z, double w, double h, int metal) {
        Box b = p.box(l, x, y, z, w, h, 0.3).fill(metal).small();
        for (int i = 1; i < b.pw - 1; i++) for (int j = 1; j < b.ph - 1; j++) b.px(FRONT, i, j, INK).px(BACK, i, j, INK);
    }

    /** A little dog on a cord, that swings. */
    private static void charm(Paint p, Limb l, double x, double y, double z, int cord, int fur) {
        Box[] all = {p.box(l, x - 0.25, y, z - 0.25, 0.5, 1, 0.5).fill(cord), p.box(l, x - 0.75, y + 1, z - 0.5, 1.5, 1, 1).fill(fur), p.box(l, x - 0.5, y + 2, z - 0.5, 1, 0.5, 1).fill(mul(fur, 0.9f)),
            p.box(l, x - 1, y + 1, z - 0.25, 0.3, 1, 0.5).fill(mul(fur, 0.62f)), p.box(l, x + 0.7, y + 1, z - 0.25, 0.3, 1, 0.5).fill(mul(fur, 0.62f))};
        for (int f : new int[] {FRONT, BACK}) all[1].px(f, 0, 0, INK).px(f, 2, 0, INK);
        for (Box b : all) b.about((float) x, (float) y, (float) z).hang(0.8f).small();
    }

    // ---- shoes ----

    private static void flat(Paint p, int from, int upper, int sole) {
        for (Area a : LEGS) {
            p.wrap(a, UNDER, from, 23, upper);
            for (int f : ROUND) p.rect(a, UNDER, f, 0, 23, 7, 23, sole);
            p.rect(a, UNDER, BOTTOM, 0, 0, 7, 7, mul(sole, 0.7f));
        }
    }

    /** A step of a shoe: this wide, from z0 to z1, its top at y and its foot at low. */
    private static Box step(Paint p, Limb l, double wide, double z0, double z1, double y, double low, int rgb) {
        return p.box(l, -wide / 2, y, z0, wide, low - y, z1 - z0).cloth(rgb, 0);
    }

    /** Laces: a bar across each step of the shoe, (z, y) of each from the toe up, and the two ends of a bow on the last. */
    private static void laces(Paint p, Limb l, double w, int rgb, boolean bow, double... zy) {
        for (int i = 0; i < zy.length; i += 2) p.box(l, -w / 2, zy[i + 1] - 0.2, zy[i] - 0.2, w, 0.4, 0.45).fill(rgb).small();
        if (!bow) return;
        double z = zy[zy.length - 2], y = zy[zy.length - 1];
        for (int s = -1; s <= 1; s += 2) {
            p.box(l, s < 0 ? -1.5 : 0.5, y - 0.35, z - 0.5, 1, 0.5, 0.35).fill(mul(rgb, 1.05f)).small();
            p.box(l, s < 0 ? -1 : 0.5, y + 0.15, z - 0.55, 0.5, 1, 0.3).fill(mul(rgb, 0.88f)).small();
        }
    }

    /** Big soles in three layers, panels sewn over panels, a thick tongue, a loop at the heel. */
    private static void trainers(Paint p, int[] c) {
        flat(p, 20, c[0], WHITE);
        for (Limb l : SHINS) {
            Box h = step(p, l, 4.5, -1, 2.45, 9.5, 11.2, c[0]);
            for (int f : new int[] {RIGHT, LEFT}) h.rect(f, f == RIGHT ? 0 : 4, 0, f == RIGHT ? 2 : 6, 2, c[1]);
            h.rect(BACK, 2, 0, 6, 2, c[1]);
            step(p, l, 4.1, -0.5, 2.3, 9.1, 9.7, mul(c[1], 0.8f));
            step(p, l, 4.4, -2.3, -0.9, 10, 11.2, c[0]);
            step(p, l, 4.2, -3.3, -2.2, 10.45, 11.2, c[0]);
            step(p, l, 4, -4, -3.2, 10.8, 11.3, c[1]);
            for (int s = -1; s <= 1; s += 2) { // (the panels at the side, each over the last)
                p.box(l, s < 0 ? -2.5 : 2.1, 10.5, -2.8, 0.4, 0.7, 2.6).fill(c[1]);
                p.box(l, s < 0 ? -2.6 : 2.2, 10.1, -1, 0.4, 1, 1).fill(c[2]).small();
            }
            p.box(l, -1, 8.5, -2.3, 2, 1.8, 0.9).cloth(mul(c[0], 0.94f), 0).rect(FRONT, 0, 0, 3, 0, c[2]);
            laces(p, l, 2.6, mix(c[0], 0xFFFFFF, 0.5f), true, -2.9, 10.4, -2.35, 9.95, -2.3, 9.4);
            p.box(l, -0.5, 8.9, 2.3, 1, 1.2, 0.45).fill(c[2]).small();
            // the sole: pale foam, deeper at the heel, a coloured line in it, a dark tread
            p.box(l, -2.5, 11.1, -4.1, 5, 0.6, 4.4).fill(WHITE);
            p.box(l, -2.6, 10.85, 0.2, 5.2, 0.85, 2.7).fill(WHITE);
            p.box(l, -2.55, 11.62, -4, 5.1, 0.42, 6.8).fill(mul(c[1], 0.6f));
        }
    }

    /** The same idea with everything left off: one colour, one stripe, one flat sole. */
    private static void plainTrainers(Paint p, int[] c) {
        flat(p, 20, c[0], c[1]);
        for (Limb l : SHINS) {
            step(p, l, 4.4, -1, 2.35, 9.6, 11.3, c[0]);
            step(p, l, 4.3, -2.5, -0.9, 10.1, 11.3, c[0]);
            step(p, l, 4.1, -3.6, -2.4, 10.6, 11.3, mul(c[0], 1.06f));
            for (int s = -1; s <= 1; s += 2) p.box(l, s < 0 ? -2.35 : 1.95, 10.1, -1.2, 0.4, 1.1, 0.9).fill(c[1]);
            p.box(l, -1, 8.9, -2.25, 2, 1.4, 0.8).cloth(mul(c[0], 0.88f), 0);
            p.box(l, -1, 9.6, 2.1, 2, 1, 0.4).fill(c[1]).small();
            laces(p, l, 2, c[1], true, -2.5, 10.1, -2.25, 9.6);
            p.box(l, -2.4, 11.2, -3.8, 4.8, 0.84, 6.4).fill(WHITE).band(1, mul(WHITE, 0.84f));
        }
    }

    /** Canvas to the ankle, a rubber toe, a laced front, a square patch on the ankle, a line round the sole. */
    private static void hightops(Paint p, int[] c) {
        flat(p, 16, c[0], c[1]);
        for (Limb l : SHINS) {
            Box s = p.shell(l, 0.24, 7.6, 11.2).cloth(c[0], 0);
            s.rect(BACK, 4, 0, 4, 6, c[1]);
            p.shell(l, 0.36, 7.4, 8).cloth(mul(c[0], 1.15f), 0);
            step(p, l, 4.3, -3, -2, 10, 11.2, c[0]);
            step(p, l, 4.1, -3.8, -2.9, 10.6, 11.3, c[1]);
            p.box(l, -1, 7, -2.6, 2, 3.2, 0.5).cloth(mul(c[0], 0.84f), 0);
            for (int i = -1; i <= 1; i += 2) p.box(l, i < 0 ? -2 : 1, 7.6, -2.55, 1, 3, 0.5).cloth(mul(c[0], 1.1f), 0);
            laces(p, l, 2.5, c[1], true, -3, 9.95, -2.7, 9.3, -2.7, 8.6, -2.7, 7.9);
            for (int i = -1; i <= 1; i += 2) p.box(l, i < 0 ? -2.5 : 2.05, 8.3, -0.75, 0.45, 1.5, 1.5).fill(c[1]).rect(i < 0 ? RIGHT : LEFT, 1, 1, 1, 1, c[2]).small();
            p.box(l, -2.45, 11, -3.95, 4.9, 1.04, 6.4).fill(c[1]).band(0, c[2]);
            p.box(l, -1, 10.5, 2.1, 2, 0.6, 0.45).fill(c[2]).small();
        }
    }

    /** Low, flat and thin-soled, a cap over the toe, a bit of bare ankle left. */
    private static void canvas(Paint p, int[] c) {
        flat(p, 21, c[0], c[1]);
        for (Limb l : SHINS) {
            step(p, l, 4.4, -1.1, 2.3, 10, 11.4, c[0]).rect(BACK, 4, 0, 4, 1, c[2]);
            step(p, l, 4.3, -2.6, -1, 10.45, 11.4, c[0]);
            step(p, l, 4.1, -3.6, -2.5, 10.8, 11.4, mix(c[0], c[1], 0.6f));
            p.box(l, -1, 9.5, -2.25, 2, 1.2, 0.7).cloth(mul(c[0], 0.88f), 0);
            laces(p, l, 2, mix(c[1], 0xFFFFFF, 0.3f), true, -2.5, 10.45, -2.25, 10);
            p.box(l, -2.35, 11.3, -3.8, 4.7, 0.74, 6.2).fill(c[1]).band(0, c[2]);
            p.box(l, -0.5, 10.9, 2.2, 1, 0.6, 0.35).fill(c[2]).small();
        }
    }

    /** Light and low: a sole that steps up at the toe and the heel, one bright stripe that climbs each side. */
    private static void runners(Paint p, int[] c) {
        flat(p, 20, c[0], c[1]);
        for (Limb l : SHINS) {
            step(p, l, 4.3, -1, 2.3, 9.6, 11.2, c[0]);
            step(p, l, 4.2, 0.2, 2.45, 9.1, 9.8, mul(c[0], 0.78f));
            step(p, l, 4.2, -2.5, -0.9, 10.1, 11.2, c[0]);
            step(p, l, 4, -3.5, -2.4, 10.6, 11.2, mul(c[0], 1.14f));
            for (int s = -1; s <= 1; s += 2) for (int i = 0; i < 3; i++) p.box(l, s < 0 ? -2.35 : 1.95, 9.9 + i * 0.4, 0.3 - i, 0.4, 0.5, 1.1).fill(c[2]).small(); // (a stripe in steps)
            p.box(l, -1.5, 9.6, 2.1, 3, 1.1, 0.4).fill(c[2]);
            p.box(l, -0.5, 8.6, 2.25, 1, 1, 0.3).fill(c[2]).small();
            p.box(l, -1, 8.8, -2.25, 2, 1.4, 0.8).cloth(c[1], 0);
            laces(p, l, 2, c[2], true, -2.9, 10.55, -2.4, 10.05, -2.25, 9.5);
            p.box(l, -2.4, 11.1, -3, 4.8, 0.55, 5).fill(c[1]);
            p.box(l, -2.1, 10.9, -4.1, 4.2, 0.6, 1.2).fill(c[1]);
            p.box(l, -2.3, 10.75, 1.9, 4.6, 0.8, 1.1).fill(c[1]);
            p.box(l, -2.3, 11.62, -3.6, 4.6, 0.42, 6).fill(c[2]).rect(RIGHT, 4, 0, 7, 0, INK).rect(LEFT, 4, 0, 7, 0, INK);
        }
    }

    /** What's worn inside a school: white, one elastic strap, the year's colour over the toe. */
    private static void uwabaki(Paint p, int[] c) {
        flat(p, 21, c[0], c[1]);
        for (Limb l : SHINS) {
            step(p, l, 4.3, -0.5, 2.2, 10.1, 11.4, c[0]);
            step(p, l, 4.2, -2.3, -0.4, 10.8, 11.4, c[0]).rect(TOP, 1, 0, 6, 3, mul(p.flesh, 0.85f));
            p.box(l, -2.25, 10.1, -1.9, 4.5, 0.9, 1).cloth(0xF6F4EE, 0);
            step(p, l, 4.1, -3.7, -2.2, 10.6, 11.4, c[1]);
            p.box(l, -2.35, 11.35, -3.85, 4.7, 0.69, 6.2).fill(c[0]).band(0, mul(c[0], 0.82f));
            p.box(l, -0.5, 9.6, 2.05, 1, 1, 0.35).fill(c[1]).small();
        }
    }

    /** Smooth leather, a row of little holes at the toe, a padded collar, a coloured heel. */
    private static void court(Paint p, int[] c) {
        flat(p, 20, c[0], c[2]);
        for (Limb l : SHINS) {
            step(p, l, 4.4, -1, 2.3, 9.7, 11.3, c[0]);
            step(p, l, 4.6, 0.4, 2.45, 9.4, 10.1, c[1]);
            p.box(l, -1.5, 9.9, 2.15, 3, 1.2, 0.4).cloth(c[1], 0);
            step(p, l, 4.3, -2.5, -0.9, 10.1, 11.3, c[0]);
            Box t = step(p, l, 4.1, -3.7, -2.4, 10.6, 11.3, c[0]);
            for (int i = 1; i < 8; i += 2) t.px(TOP, i, 1, mul(c[0], 0.6f));
            for (int s = -1; s <= 1; s += 2) {
                p.box(l, s < 0 ? -2.4 : 2, 10, -2, 0.4, 1.2, 2).cloth(mul(c[0], 0.93f), 0);
                p.box(l, s < 0 ? -2.5 : 2.1, 10.3, -1.5, 0.4, 0.9, 0.5).fill(c[1]).small();
                p.box(l, s < 0 ? -2.5 : 2.1, 10.3, -0.5, 0.4, 0.9, 0.5).fill(c[1]).small();
            }
            p.box(l, -1, 8.9, -2.25, 2, 1.4, 0.8).cloth(c[0], 0).rect(FRONT, 1, 0, 2, 0, c[1]);
            laces(p, l, 2, 0xF6F3EC, true, -2.45, 10.05, -2.25, 9.5);
            p.box(l, -2.45, 11.2, -3.9, 4.9, 0.84, 6.3).fill(c[2]).band(1, mul(c[2], 0.82f));
        }
    }

    /** Low and wide, worn pale at the edges, fat laces, a gum sole. */
    private static void skate(Paint p, int[] c) {
        flat(p, 20, c[0], c[2]);
        for (Limb l : SHINS) {
            step(p, l, 4.7, -1, 2.45, 9.8, 11.3, c[0]);
            step(p, l, 4.4, -0.3, 2.6, 9.3, 10, mul(c[0], 0.78f));
            step(p, l, 4.6, -2.6, -0.9, 10.2, 11.3, c[0]);
            step(p, l, 4.4, -3.9, -2.5, 10.6, 11.3, c[1]);
            for (int s = -1; s <= 1; s += 2) {
                p.box(l, s < 0 ? -2.55 : 2.15, 10.4, -2.6, 0.4, 0.8, 1.6).fill(c[1]);
                p.box(l, s < 0 ? -2.55 : 2.15, 10, 0.6, 0.4, 1.2, 1.5).fill(c[1]);
            }
            p.box(l, -1.5, 8.6, -2.35, 3, 1.8, 1).cloth(mul(c[0], 1.1f), 0).rect(FRONT, 1, 0, 4, 1, c[2]);
            laces(p, l, 3, 0xE9E3D5, true, -2.6, 10.15, -2.35, 9.5);
            p.box(l, -2.6, 11.15, -4.1, 5.2, 0.89, 6.8).fill(c[2]).band(1, mul(c[2], 0.8f));
        }
    }

    /** To the shin, on a sole as thick as a brick, laced all the way, a strap over the top. */
    private static void platforms(Paint p, int[] c) {
        flat(p, 12, c[0], INK);
        for (Limb l : SHINS) {
            p.shell(l, 0.55, 6.2, 8.8).cloth(c[0], 0).band(0, mul(c[0], 1.35f));
            p.shell(l, 0.46, 8.6, 10.4).cloth(c[0], 0.5);
            step(p, l, 4.4, -3.1, -2, 9.2, 10.5, c[0]);
            step(p, l, 4.2, -3.9, -3, 9.7, 10.5, c[1]);
            p.box(l, -1, 5.7, -2.95, 2, 3.6, 0.5).cloth(c[1], 0);
            laces(p, l, 2, c[2], false, -3.1, 9.15, -3, 8.6, -3, 8);
            p.shell(l, 0.7, 6.9, 7.7).cloth(c[1], 0);
            buckle(p, l, l == Limb.SHIN_R ? -2.2 : 0.7, 6.8, -3, 1.5, 1, c[2]);
            p.box(l, l == Limb.SHIN_R ? 2.35 : -2.75, 7.8, 0, 0.4, 2, 0.5).fill(c[2]).small(); // (the zip)
            Box s = p.box(l, -2.5, 10.4, -4.1, 5, 1.64, 4.3).fill(0x2F2F36);
            for (int f = 0; f < 4; f++) s.rect(f, 0, 1, s.across(f) - 1, 1, 0x19191D);
            p.box(l, -2.55, 10.2, 0.6, 5.1, 1.84, 2.2).fill(0x2F2F36).band(1, 0x19191D);
        }
    }

    /** Thick leather, a padded collar, fat laces, a pale line where it's sewn, a heavy sole. */
    private static void workBoots(Paint p, int[] c) {
        flat(p, 15, c[0], c[1]);
        for (Limb l : SHINS) {
            p.shell(l, 0.56, 7.7, 11).cloth(c[0], 0.5);
            p.shell(l, 0.74, 7.3, 8.3).cloth(c[1], 0);
            step(p, l, 4.8, -3.1, -2, 9.9, 11.1, c[0]);
            step(p, l, 4.6, -4, -3, 10.4, 11.1, mul(c[0], 1.1f)).rect(TOP, 1, 1, 7, 1, c[2]);
            for (int s = -1; s <= 1; s += 2) {
                p.box(l, s < 0 ? -2.75 : 2.35, 9.2, -1, 0.4, 1.9, 2.5).cloth(mul(c[0], 0.86f), 0).rect(s < 0 ? RIGHT : LEFT, 0, 0, 4, 0, c[2]);
                p.box(l, s < 0 ? -2 : 1, 8.2, -2.95, 1, 2, 0.5).cloth(mul(c[0], 1.1f), 0);
            }
            p.box(l, -1, 6.8, -3, 2, 3.4, 0.55).cloth(mul(c[0], 0.8f), 0);
            laces(p, l, 2.5, c[2], true, -3.15, 9.8, -3.1, 9.1, -3.1, 8.4);
            p.box(l, -0.5, 6.8, 2.55, 1, 1.2, 0.35).fill(c[1]).small();
            p.box(l, -2.6, 11, -4.1, 5.2, 0.42, 6.9).fill(c[2]);
            Box s = p.box(l, -2.65, 11.38, -4.15, 5.3, 0.66, 7).fill(mul(c[1], 0.6f));
            for (int f = 0; f < 4; f++) for (int i = 0; i < s.across(f); i += 4) s.px(f, i, 0, mul(c[1], 0.3f)).px(f, i + 1, 0, mul(c[1], 0.3f));
            p.box(l, -2.68, 11, 1, 5.36, 1.04, 1.9).fill(mul(c[1], 0.55f));
        }
    }

    /** Plain and close: an elastic square at each side, a tab to pull, a low stacked heel. */
    private static void ankleBoots(Paint p, int[] c) {
        flat(p, 16, c[0], c[1]);
        for (Limb l : SHINS) {
            p.shell(l, 0.3, 7.9, 11.4).cloth(c[0], 0.3).band(0, mul(c[0], 1.25f));
            for (int s = -1; s <= 1; s += 2) {
                Box g = p.box(l, s < 0 ? -2.45 : 2.05, 8.3, -1, 0.4, 2, 2).fill(c[1]);
                for (int j = 0; j < 4; j++) for (int i = 0; i < 4; i += 2) g.px(s < 0 ? RIGHT : LEFT, i, j, mul(c[1], 0.72f));
            }
            step(p, l, 4.4, -3.1, -2, 10.1, 11.5, c[0]);
            step(p, l, 4, -4, -3, 10.6, 11.5, mul(c[0], 1.1f)).rect(TOP, 2, 0, 3, 0, mul(c[0], 1.6f));
            for (int z = -1; z <= 1; z += 2) p.box(l, -0.5, 7.2, z < 0 ? -2.6 : 2.2, 1, 1.2, 0.4).fill(c[1]).small();
            p.box(l, -2.25, 11.4, -4.1, 4.5, 0.4, 4.8).fill(mul(c[1], 0.7f));
            p.box(l, -2.35, 11.2, 0.6, 4.7, 0.84, 1.9).fill(mul(c[1], 0.6f)).band(0, mul(c[1], 1.1f));
        }
    }

    /** Nearly to the knee, three straps across, every one with its own buckle. */
    private static void buckleBoots(Paint p, int[] c) {
        flat(p, 12, c[0], INK);
        for (Limb l : SHINS) {
            boolean r = l == Limb.SHIN_R;
            p.shell(l, 0.5, 6.1, 9).cloth(c[0], 0.5);
            p.shell(l, 0.42, 8.8, 11.2).cloth(c[0], 0.5);
            p.shell(l, 0.72, 5.8, 6.5).cloth(mul(c[1], 1.1f), 0);
            step(p, l, 4.6, -3.1, -2, 9.9, 11.3, c[0]);
            step(p, l, 4.3, -4, -3, 10.4, 11.3, c[1]);
            for (int i = 0; i < 3; i++) {
                double y = 6.95 + i * 1.1;
                p.shell(l, 0.66 - i * 0.03, y, y + 0.55).cloth(c[1], 0);
                buckle(p, l, r ? -2.1 : 0.6, y - 0.23, -3, 1.5, 1, c[2]);
                p.box(l, r ? -2.9 : 2.5, y + 0.05, -0.25, 0.4, 0.5, 0.5).fill(c[2]).small();
            }
            p.box(l, -2.45, 9.8, -2.75, 4.9, 0.6, 0.9).cloth(c[1], 0);
            buckle(p, l, r ? -2.1 : 0.6, 9.65, -3.3, 1.5, 1, c[2]);
            p.box(l, -2.5, 11.1, -4.1, 5, 0.94, 4.8).fill(0x232328);
            p.box(l, -2.55, 10.8, 0.6, 5.1, 1.24, 2.1).fill(0x232328).band(0, 0x45454E);
        }
    }

    /** Rubber: wide, one square shine, a pale line round the top and a pale toe. */
    private static void rainBoots(Paint p, int[] c) {
        flat(p, 12, c[0], c[1]);
        for (Limb l : SHINS) {
            Box s = p.shell(l, 0.72, 6.4, 9.2).cloth(c[0], 0);
            s.rect(FRONT, l == Limb.SHIN_R ? 1 : 8, 1, l == Limb.SHIN_R ? 2 : 9, 3, mul(c[0], 1.3f));
            p.shell(l, 0.86, 5.8, 6.5).fill(c[1]);
            p.shell(l, 0.5, 9, 11.3).cloth(c[0], 0);
            step(p, l, 4.6, -3.1, -2, 9.9, 11.4, c[0]);
            step(p, l, 4.3, -4, -3, 10.5, 11.4, c[0]).rect(TOP, 1, 0, 2, 1, mul(c[0], 1.3f));
            p.box(l, -2.25, 11, -4.15, 4.5, 0.5, 1.2).fill(c[1]);
            for (int i = -1; i <= 1; i += 2) p.box(l, i < 0 ? -3.1 : 2.6, 6.6, -0.5, 0.5, 1.5, 1).cloth(mul(c[0], 0.82f), 0).small();
            p.box(l, -2.5, 11.3, -4.1, 5, 0.74, 4.8).fill(c[1]);
            p.box(l, -2.6, 11, 0.7, 5.2, 1.04, 2.1).fill(mul(c[1], 0.9f));
        }
    }

    /** A square toe with a shine, a strap with a buckle, a little heel, over turned-down socks. */
    private static void maryJanes(Paint p, int[] c) {
        for (Area a : LEGS) p.wrap(a, UNDER, 18, 23, c[1]);
        flat(p, 21, c[0], INK);
        for (Limb l : SHINS) {
            boolean r = l == Limb.SHIN_R;
            p.shell(l, 0.12, 9, 11).cloth(c[1], 0);
            p.shell(l, 0.32, 8.6, 9.6).cloth(mul(c[1], 0.95f), 0);
            step(p, l, 4.5, 0.2, 2.3, 10.4, 11.5, c[0]);
            step(p, l, 4.45, -2.4, 0.3, 10.8, 11.5, c[0]).rect(TOP, 2, 0, 6, 4, c[1]);
            step(p, l, 4.2, -3.8, -2.3, 10.7, 11.5, mul(c[0], 1.1f)).rect(TOP, 1, 1, 2, 1, mul(c[0], 1.8f));
            p.box(l, -2.4, 10, -1.5, 4.8, 1, 0.9).cloth(mul(c[0], 1.2f), 0);
            p.box(l, r ? -2.6 : 2.1, 10.1, -1.6, 0.5, 0.9, 1.1).fill(c[2]).small();
            p.box(l, -2.3, 11.45, -3.9, 4.6, 0.4, 4.2).fill(0x232328);
            p.box(l, -2.3, 11.3, 0.6, 4.6, 0.74, 1.8).fill(0x232328);
        }
    }

    /** A wide band over thick ribbed socks, a foam bed. */
    private static void slides(Paint p, int[] c) {
        for (Area a : LEGS) p.wrap(a, UNDER, 15, 23, c[1]);
        for (Limb l : SHINS) {
            p.shell(l, 0.2, 8.4, 11.3).cloth(c[1], 0.3);
            p.shell(l, 0.32, 7.5, 8.5).cloth(c[1], 0).band(0, c[2]);
            step(p, l, 4, -3.5, -1.9, 10.4, 11.3, c[1]);
            Box b = step(p, l, 4.9, -2.9, -1, 9.9, 11.4, c[0]);
            b.rect(FRONT, 0, 0, 9, 0, c[2]).rect(TOP, 0, 1, 9, 2, c[2]);
            p.box(l, -2.4, 11.1, -4, 4.8, 0.45, 6.6).fill(mul(c[0], 1.18f));
            p.box(l, -2.45, 11.5, -4.05, 4.9, 0.54, 6.7).fill(mul(c[0], 0.75f));
        }
    }

    /** The foot and its toes, bare or in a split sock, and a thong between the first two. */
    private static void thong(Paint p, Limb l, int skin, int cord, double y) {
        boolean r = l == Limb.SHIN_R;
        p.box(l, -2.02, y - 1, -2.5, 4.04, 1, 4.5).fill(skin);
        p.box(l, r ? 0.3 : -1.8, y - 0.75, -3.5, 1.5, 0.75, 1.1).fill(skin); // (the big toe)
        p.box(l, r ? -1.8 : 0.1, y - 0.6, -3.3, 1.7, 0.6, 0.9).fill(mul(skin, 0.95f));
        double t = 0;
        p.box(l, t - 0.25, y - 1.1, -2.9, 0.5, 1.1, 0.6).fill(cord);
        for (int s = -1; s <= 1; s += 2) band(p, l, 0.6, 0.3, cord, mul(cord, 0.8f), at(t, y - 1, -2.4, 0, -1, 0), at(s * 2.03, y - 1, -0.9, s, -1, 0), at(s * 2.03, y, 0.3, s, 0, 0));
    }

    /** A plank of wood on two teeth. */
    private static void geta(Paint p, int[] c) {
        for (Area a : LEGS) p.wrap(a, UNDER, 21, 23, mul(c[0], 0.4f));
        for (Limb l : SHINS) {
            Box b = p.box(l, -2.1, 10.3, -4, 4.2, 0.7, 6.4).fill(c[0]);
            for (int i = 1; i < 8; i += 3) b.rect(TOP, i, 0, i, 12, mul(c[0], 0.86f));
            for (double z : new double[] {-2.6, 0.5}) p.box(l, -2.05, 10.95, z, 4.1, 1.09, 1).fill(mul(c[0], 0.72f));
            thong(p, l, p.flesh, c[1], 10.32);
        }
    }

    /** Woven, flat, over split socks with their little clasps. */
    private static void zori(Paint p, int[] c) {
        for (Area a : LEGS) p.wrap(a, UNDER, 16, 23, c[2]);
        for (Limb l : SHINS) {
            p.shell(l, 0.16, 8, 11.1).cloth(c[2], 0);
            for (int i = 0; i < 3; i++) p.box(l, l == Limb.SHIN_R ? 1.9 : -2.3, 8.3 + i * 0.9, 1, 0.4, 0.5, 0.5).fill(GOLD).small();
            Box b = p.box(l, -2.3, 11.05, -4, 4.6, 0.45, 6.6).fill(c[0]);
            for (int f = 0; f < 6; f++) for (int j = 0; j < b.down(f); j++) for (int i = 0; i < b.across(f); i++) if ((i / 2 + j / 2) % 2 == 0) b.px(f, i, j, mul(c[0], 0.86f));
            p.box(l, -2.35, 11.45, -4.05, 4.7, 0.59, 6.7).fill(c[1]);
            thong(p, l, c[2], c[1], 11.1);
        }
    }

    // ---- bags ----

    /** Stiff leather with two straps and brass locks, worn across and low on the back. */
    private static void schoolBag(Paint p, int[] c) {
        double z = strap(p, 1, c[1], mul(c[1], 0.75f), 8.6)[1] + 0.25;
        p.box(Limb.HIPS, -4, 7, z, 7, 5, 1.5).cloth(c[0], 0);
        Box f = p.box(Limb.HIPS, -4.2, 6.7, z - 0.05, 7.4, 3.2, 1.8).cloth(mul(c[0], 1.14f), 0);
        f.rect(BACK, 0, 5, 14, 5, c[1]);
        for (int s = 0; s < 2; s++) {
            double x = s == 0 ? -3 : 1;
            p.box(Limb.HIPS, x, 6.6, z + 1.6, 1, 4.4, 0.4).cloth(c[1], 0);
            buckle(p, Limb.HIPS, x - 0.25, 9.2, z + 1.8, 1.5, 1.5, c[2]);
        }
        p.box(Limb.HIPS, -1, 9.2, z + 1.5, 1, 1, 0.5).fill(c[2]).px(BACK, 1, 1, INK);
        p.box(Limb.HIPS, -1.7, 5.9, z + 0.6, 2.4, 0.5, 0.5).fill(c[1]);
        for (double x : new double[] {-1.7, 0.2}) p.box(Limb.HIPS, x, 6.3, z + 0.6, 0.5, 0.5, 0.5).fill(c[1]).small();
        charm(p, Limb.HIPS, -3.5, 7.6, z + 2.4, c[3], mix(c[3], 0xF0E6D4, 0.55f));
    }

    /** Soft canvas with a big flap, a pocket on it, and a wide strap with a pad. */
    private static void messenger(Paint p, int[] c) {
        double[] o = strap(p, 1.5, c[1], mul(c[1], 0.78f), 8.4);
        double z = o[1] + 0.25;
        p.box(Limb.HIPS, -4.3, 7.2, z, 7.6, 5, 1.6).cloth(c[0], 0.3);
        Box f = p.box(Limb.HIPS, -4.5, 6.9, z - 0.03, 8, 4, 1.95).cloth(mul(c[0], 1.1f), 0.3);
        f.rect(BACK, 0, 7, 15, 7, c[1]);
        p.box(Limb.HIPS, -3.3, 7.8, z + 1.8, 3, 2, 0.5).cloth(c[0], 0).rect(BACK, 0, 0, 5, 0, c[1]);
        for (int s = 0; s < 2; s++) {
            double x = s == 0 ? -3.2 : 1.2;
            p.box(Limb.HIPS, x, 10.3, z + 1.7, 1, 1.9, 0.4).fill(c[1]);
            buckle(p, Limb.HIPS, x - 0.25, 10.5, z + 1.9, 1.5, 1, c[2]);
        }
        buckle(p, Limb.CHEST, 1, 0.9, o[0] - 0.5, 1.5, 1.5, c[2]);
        p.box(Limb.CHEST, -1.6, 2.9, o[0] - 0.55, 2, 2, 0.5).cloth(mul(c[0], 1.05f), 0).turn(0, 0, 38);
    }

    /** A slim pack held square against the chest, two pockets on it. */
    private static void sling(Paint p, int[] c) {
        double[] o = strap(p, 1, c[1], mul(c[1], 0.75f), 7.4);
        double z = o[0] - 1.4;
        p.box(Limb.CHEST, -3, 2.9, z, 4.4, 3.5, 1.3).cloth(c[0], 0).rect(FRONT, 0, 1, 8, 1, mul(c[0], 0.55f));
        p.box(Limb.CHEST, -2.5, 4.1, z - 0.45, 3.4, 1.8, 0.5).cloth(mul(c[0], 1.14f), 0).rect(FRONT, 0, 0, 6, 0, c[1]);
        p.box(Limb.CHEST, 0.9, 3.3, z - 0.3, 0.5, 1, 0.35).fill(c[2]).hang(0.4f).small();
        p.box(Limb.CHEST, -2, 4.1, z - 0.7, 0.5, 1, 0.3).fill(c[2]).hang(0.4f).small();
        p.box(Limb.CHEST, -3.25, 3.4, z + 0.3, 0.3, 2.4, 0.8).fill(c[1]).small();
        buckle(p, Limb.CHEST, 1.2, 0.8, o[0] - 0.5, 1.5, 1.5, c[2]);
        buckle(p, Limb.CHEST, 1.2, 0.8, o[1] + 0.2, 1.5, 1.5, c[2]);
    }

    private static double[] belt(Paint p, double y, double wide, int rgb) {
        double[] o = fit(p, y - 0.5, y + 0.5, Limb.HIPS);
        band(p, Limb.HIPS, wide, 0.28, rgb, mul(rgb, 0.78f), hoop(-o[2], o[2], o[0], o[1], y, 0));
        p.wrap(Area.BODY, OVER, (int) (y * 2) - 1, (int) (y * 2), rgb);
        return o;
    }

    /** A zip, a pocket in front, the belt's end left hanging. */
    private static void waistPack(Paint p, int[] c) {
        double z = belt(p, 9.3, 1, c[1])[0];
        p.box(Limb.HIPS, -2.5, 8.5, z - 1.4, 5, 2.5, 1.45).cloth(c[0], 0).rect(FRONT, 0, 1, 9, 1, c[2]);
        for (int s = -1; s <= 1; s += 2) p.box(Limb.HIPS, s < 0 ? -3.5 : 2.5, 8.7, z - 0.8, 1, 1.7, 0.9).cloth(c[1], 0);
        p.box(Limb.HIPS, -2, 9.6, z - 1.85, 4, 1.5, 0.5).cloth(c[1], 0);
        p.box(Limb.HIPS, 1.5, 9, z - 1.75, 0.5, 1, 0.3).fill(c[2]).hang(0.5f).small();
        p.box(Limb.HIPS, -0.5, 10, z - 2, 1, 0.5, 0.3).fill(c[2]).small();
        buckle(p, Limb.HIPS, -4.2, 8.7, z - 0.5, 1, 1.2, mul(c[1], 0.6f));
        p.box(Limb.HIPS, -4.1, 9.8, z - 0.25, 0.5, 2, 0.25).fill(c[1]).hang(0.4f).small();
    }

    /** Low and flat on the back, so that a weapon goes over it: a flap, a pocket, leather tabs, somebody's charm. */
    private static void backpack(Paint p, int[] c) {
        double z = straps(p, 1, c[1], mul(c[1], 0.75f), 6.2)[1] + 0.2;
        p.box(Limb.HIPS, -3, 5.2, z, 6, 6.3, 1.5).cloth(c[0], 0);
        p.box(Limb.HIPS, -3.2, 4.8, z - 0.03, 6.4, 3, 1.85).cloth(mul(c[0], 1.14f), 0);
        p.box(Limb.HIPS, -2, 8.4, z + 1.3, 4, 2.5, 0.8).cloth(c[0], 0).rect(BACK, 0, 0, 7, 0, c[1]);
        for (int s = -1; s <= 1; s += 2) {
            p.box(Limb.HIPS, s * 1.5 - 0.5, 6.8, z + 1.65, 1, 2.2, 0.55).fill(c[2]);
            buckle(p, Limb.HIPS, s * 1.5 - 0.5, 7.9, z + 2.1, 1, 1, GOLD);
            p.box(Limb.HIPS, s < 0 ? -3.75 : 2.95, 8.5, z + 0.25, 0.8, 2.5, 1).cloth(c[1], 0); // (the side pockets)
        }
        p.box(Limb.HIPS, -1, 4, z + 0.4, 2, 0.5, 0.5).fill(c[2]);
        for (int s = -1; s <= 1; s += 2) p.box(Limb.HIPS, s * 0.75 - 0.25, 4.4, z + 0.4, 0.5, 0.5, 0.5).fill(c[2]).small();
        charm(p, Limb.HIPS, 2.6, 7.2, z + 2.4, c[3], mix(c[3], 0xF0E6D4, 0.5f));
    }

    /** Plain cloth on two long handles, brought round to the front of the right hip; a fish on it, and a charm. */
    private static void tote(Paint p, int[] c) {
        double z = strap(p, 0.7, mul(c[0], 0.94f), mul(c[0], 0.78f), 7.2)[0];
        Box b = p.box(Limb.HIPS, -4.5, 7.3, z - 1, 4.5, 5, 0.95).cloth(c[0], 0);
        if (c[1] == c[2]) for (int f = 0; f < 4; f++) for (int j = 2; j < 9; j += 4) b.rect(f, 0, j, b.across(f) - 1, j + 1, c[1]);
        else b.rect(FRONT, 2, 4, 5, 6, c[1]).rect(FRONT, 6, 4, 6, 4, c[1]).rect(FRONT, 6, 6, 6, 6, c[1]).px(FRONT, 3, 5, c[2]);
        p.box(Limb.HIPS, -4.6, 7.1, z - 1.1, 4.7, 0.6, 1.15).cloth(mul(c[0], 1.07f), 0);
        for (double x : new double[] {-3.75, -1.25}) p.box(Limb.HIPS, x, 5.6, z - 1, 0.5, 2.5, 0.25).fill(mul(c[0], 0.9f));
        p.box(Limb.HIPS, -3.75, 5.2, z - 1, 3, 0.5, 0.25).fill(mul(c[0], 0.9f));
        charm(p, Limb.HIPS, 0, 7.4, z - 0.8, c[2], mix(c[2], 0xF0E6D4, 0.5f));
    }

    /** A soft sack gathered at the neck, its cords the straps. */
    private static void drawstring(Paint p, int[] c) {
        double z = straps(p, 0.5, c[1], mul(c[1], 0.8f), 7)[1] + 0.2;
        p.box(Limb.HIPS, -3, 6.2, z, 6, 5.3, 1.7).cloth(c[0], 0.6).rect(BACK, 0, 6, 11, 7, c[1]);
        p.box(Limb.HIPS, -2.5, 5.6, z + 0.1, 5, 0.7, 1.4).cloth(mul(c[0], 0.8f), 0);
        Box n = p.box(Limb.HIPS, -3, 4.7, z, 6, 1, 1.6).cloth(mul(c[0], 1.1f), 0);
        for (int i = 2; i < 12; i += 4) n.rect(BACK, i, 0, i + 1, 1, mul(c[0], 0.85f));
        for (int s = -1; s <= 1; s += 2) {
            p.box(Limb.HIPS, s * 3 - 0.5, 10.5, z + 0.4, 1, 1, 1).fill(mul(c[0], 0.6f)).small();
            p.box(Limb.HIPS, s * 1 - 0.25, 5.8, z + 1.5, 0.5, 2, 0.35).fill(c[1]).hang(0.6f).small();
        }
    }

    /** Just big enough for a telephone, on a thin cord. */
    private static void phonePouch(Paint p, int[] c) {
        double z = strap(p, 0.45, mul(c[0], 1.15f), mul(c[0], 0.85f), 7.3)[0];
        p.box(Limb.HIPS, -4.2, 7.2, z - 0.75, 2.5, 4, 0.75).cloth(c[0], 0);
        p.box(Limb.HIPS, -4.35, 7, z - 0.9, 2.8, 1.6, 0.95).cloth(mul(c[0], 1.16f), 0);
        p.box(Limb.HIPS, -3.2, 8.2, z - 1.1, 0.5, 0.5, 0.35).fill(c[2]).small();
        p.box(Limb.HIPS, -3.7, 9.2, z - 0.95, 1.5, 1.5, 0.25).fill(c[1]);
        charm(p, Limb.HIPS, -1.4, 7.3, z - 0.8, c[2], c[1]);
    }

    /** Hung at the chest from a strap round the neck: a square lens, dials, a little window. */
    private static void camera(Paint p, int[] c) {
        double z = fit(p, 0, 7, Limb.CHEST)[0];
        for (int s = -1; s <= 1; s += 2) band(p, Limb.CHEST, 0.6, 0.25, c[2], mul(c[2], 0.78f), at(s * 2, 4.5, z - 0.5, 0, 0, -1), at(s * 2.5, 2.5, z, 0, 0, -1), at(s * 2.5, -0.35, z, 0, -1, -1), at(s * 2.5, -0.35, 2.3, 0, -1, 1));
        Box b = p.box(Limb.CHEST, -2, 4, z - 1.15, 4, 2.5, 1.15).fill(c[0]);
        for (int f = 0; f < 4; f++) b.rect(f, 0, 1, b.across(f) - 1, 3, c[1]);
        p.box(Limb.CHEST, -0.5, 3.5, z - 1.05, 1, 0.6, 1).fill(c[0]).px(FRONT, 1, 0, 0x6F9FC0);
        p.box(Limb.CHEST, -1, 4.3, z - 1.7, 2, 2, 0.6).fill(mul(c[0], 0.86f));
        p.box(Limb.CHEST, -0.75, 4.55, z - 2.1, 1.5, 1.5, 0.5).fill(0x26272C).rect(FRONT, 0, 0, 1, 1, 0x3F5F90).px(FRONT, 0, 0, 0x9CC4E0);
        p.box(Limb.CHEST, -1.75, 3.6, z - 0.85, 0.5, 0.5, 0.5).fill(0xC8423A).small();
        p.box(Limb.CHEST, 1, 3.6, z - 0.9, 0.75, 0.5, 0.7).fill(mul(c[0], 0.75f)).small();
    }

    /** Two leather pouches on a belt, before the right hip. */
    private static void beltPouch(Paint p, int[] c) {
        double z = belt(p, 9.2, 1, c[1])[0];
        buckle(p, Limb.HIPS, 0.4, 8.45, z - 0.5, 1.5, 1.5, c[2]);
        for (int i = 0; i < 2; i++) {
            double x = i == 0 ? -4.2 : -1.8, w = i == 0 ? 2.1 : 1.6, h = i == 0 ? 2.8 : 2.1;
            p.box(Limb.HIPS, x, 8.8, z - 1.05, w, h, 1.05).cloth(c[0], 0);
            p.box(Limb.HIPS, x - 0.1, 8.5, z - 1.25, w + 0.2, 1.3, 1.3).cloth(mul(c[0], 1.2f), 0);
            p.box(Limb.HIPS, x + w / 2 - 0.25, 9.5, z - 1.5, 0.5, 0.5, 0.35).fill(c[2]).small();
        }
    }

    /** Small, stiff and square, a gold clasp, a thin strap. */
    private static void boxBag(Paint p, int[] c) {
        double z = strap(p, 0.5, c[1], mul(c[1], 0.8f), 7.4)[0];
        p.box(Limb.HIPS, -4.4, 7.7, z - 1.3, 4, 3.6, 1.3).cloth(c[0], 0);
        p.box(Limb.HIPS, -4.5, 7.5, z - 1.5, 4.2, 2, 1.55).cloth(mul(c[0], 1.16f), 0).rect(FRONT, 0, 3, 7, 3, c[1]);
        p.box(Limb.HIPS, -2.9, 8.8, z - 1.75, 1, 1, 0.4).fill(c[2]);
        for (double x : new double[] {-4.3, -1}) p.box(Limb.HIPS, x, 7.1, z - 0.9, 0.5, 0.5, 0.5).fill(c[2]).small();
        p.box(Limb.HIPS, -0.5, 7.9, z - 1.2, 0.5, 0.5, 0.5).fill(c[2]).small();
        p.box(Limb.HIPS, -0.6, 8.4, z - 1.3, 0.7, 1.6, 0.7).fade(mul(c[1], 1.2f), c[1]).about(-0.25f, 7.9f, (float) z - 1).hang(0.7f).small();
    }

    /** A gathered pouch in printed cloth, tied to the waist by its cord. */
    private static void kinchaku(Paint p, int[] c) {
        double z = belt(p, 9, 0.5, c[2])[0];
        Box b = p.box(Limb.HIPS, -4, 9.8, z - 1.6, 3, 2.5, 1.6).cloth(c[0], 0);
        for (int f = 0; f < 4; f++) b.rect(f, 1, 1, 2, 2, c[1]);
        b.rect(FRONT, 4, 3, 5, 3, c[1]);
        p.box(Limb.HIPS, -3.5, 9.3, z - 1.3, 2, 0.5, 1.2).fill(c[2]);
        p.box(Limb.HIPS, -3.9, 8.5, z - 1.5, 2.8, 0.8, 1.5).cloth(mul(c[0], 1.14f), 0);
        for (int s = -1; s <= 1; s += 2) {
            p.box(Limb.HIPS, -2.5 + s * 0.75 - 0.25, 9.5, z - 1.95, 0.5, 1.5, 0.35).fill(c[2]).hang(0.7f).small();
        }
    }

    // ---- hats ----

    /** A hat going on, down to y: the hair over that is pressed away, and a long lock that starts above it is cut off at the brim. */
    private static void press(Paint p, double y) {
        p.tuck(y);
        for (Box b : new java.util.ArrayList<>(p.boxes)) if (b.hair && b.limb == Limb.HEAD && b.free == null && b.y < y - 0.1) {
            p.boxes.remove(b);
            part(p, b, y + 0.1, 99);
        }
    }

    /** Only what there is of a lock between these heights. */
    private static void part(Paint p, Box b, double from, double to) {
        int off = Math.max(0, (int) Math.round((from - b.y) * 2)), tall = Math.min(b.ph, (int) Math.round((to - b.y) * 2)) - off;
        if (tall < 1) return;
        Box n = p.box(b.limb, b.x, b.y + off / 2.0, b.z, b.w, tall / 2.0, b.d);
        for (int f = 0; f < 6; f++) for (int j = 0; j < n.down(f); j++) for (int i = 0; i < n.across(f); i++) n.faces[f][j * n.across(f) + i] = b.faces[f][Math.min(b.down(f) - 1, f < TOP ? j + off : j) * b.across(f) + i];
        n.about(b.px, b.py, b.pz).turn(b.rx, b.ry, b.rz).taper(b.taper, b.taperDeep).hang(b.hang);
        n.hair = true;
    }

    /** A band pulled tight round the hair: what stands out further than that is pressed in under it, and springs out again above and below. */
    private static double[] tie(Paint p, double y0, double y1) {
        double far = 5.25;
        for (Box b : new java.util.ArrayList<>(p.boxes)) {
            if (!b.hair || b.limb != Limb.HEAD || b.free != null || b.y >= y1 - 0.25 || b.y + b.h <= y0 + 0.25) continue;
            if (Math.max(Math.max(-b.x, b.x + b.w), Math.max(-b.z, b.z + b.d)) < far) continue;
            p.boxes.remove(b);
            part(p, b, -99, y0);
            part(p, b, y1, 99);
        }
        return new double[] {far, far, far};
    }

    /** How far out the hair stands between these heights: the sides, the front, the back. */
    private static double[] round(Paint p, double y0, double y1) {
        double s = 4.7, f = 4.7, k = 4.7;
        for (Box b : p.boxes) {
            if (!b.hair || b.limb != Limb.HEAD || b.free != null || Math.abs(b.rx) + Math.abs(b.rz) > 12 || b.y + b.h < y0 || b.y > y1) continue;
            double more = 0.12 + Math.sin(Math.toRadians(Math.abs(b.rx) + Math.abs(b.rz))) * Math.max(0, y1 - b.py);
            s = Math.max(s, Math.max(-b.x, b.x + b.w) + (b.rz != 0 ? more : 0.12));
            f = Math.max(f, -b.z + (b.rx < 0 ? more : 0.12));
            k = Math.max(k, b.z + b.d + (b.rx > 0 ? more : 0.12));
        }
        return new double[] {Math.min(s, 6.4), Math.min(f, 6.4), Math.min(k, 6.4)};
    }

    /** A band right round the hair; o: how far out that is (see round), more: and how much further. */
    private static Box ring(Paint p, double[] o, double more, double y0, double y1, int rgb) {
        return p.box(Limb.HEAD, -o[0] - more, y0, -o[1] - more, 2 * (o[0] + more), y1 - y0, o[1] + o[2] + 2 * more).cloth(rgb, 0).open(TOP).open(BOTTOM);
    }

    /** The crown of a hat in three square steps, its foot at y; out: how far off the head it stands; high: over the head. */
    private static Box[] dome(Paint p, int rgb, double y, double out, double high) {
        p.wrap(Area.HEAD, OVER, 0, (int) Math.round((y + 8) * 2) - 1, rgb);
        double w = 4 + out;
        return new Box[] {p.box(Limb.HEAD, -w, -8.5, -w, 2 * w, y + 8.5, 2 * w).cloth(rgb, 0).open(BOTTOM),
            p.box(Limb.HEAD, -w + 0.75, -8.5 - high * 0.6, -w + 0.75, 2 * w - 1.5, high * 0.6 + 0.1, 2 * w - 1.5).cloth(mul(rgb, 1.04f), 0).open(BOTTOM),
            p.box(Limb.HEAD, -w + 2, -8.5 - high, -w + 2, 2 * w - 4, high * 0.4 + 0.1, 2 * w - 4).cloth(mul(rgb, 1.08f), 0).open(BOTTOM)};
    }

    private static void capBody(Paint p, int[] c, int way) {
        press(p, -5.9);
        Box[] d = dome(p, c[0], -5.9, 1.1, 1.3);
        int seam = mul(c[0], 0.8f);
        for (int f = 0; f < 4; f++) d[0].rect(f, 9, 0, 10, 5, seam);
        p.box(Limb.HEAD, -0.5, -10.2, -0.5, 1, 0.5, 1).fill(c[1]);
        p.shell(Limb.HEAD, 1.22, -6.5, -5.5).cloth(mul(c[0], 0.86f), 0).open(TOP).open(BOTTOM);
        // the peak: a middle, and two sides a step lower and shorter
        for (int s = -1; s <= 1; s++) {
            double deep = s == 0 ? 3.5 : 2.75, x = s == 0 ? -2.5 : s < 0 ? -4.5 : 2.5;
            Box b = p.box(Limb.HEAD, x, s == 0 ? -6.1 : -5.85, way < 0 ? -5.1 - deep : 5.1, s == 0 ? 5 : 2, 0.5, deep).cloth(s == 0 ? mul(c[0], 1.1f) : c[0], 0);
            b.about(0, -6, way * 5).turn(way * -7, 0, 0);
            for (int i = 0; i < b.across(BOTTOM); i++) for (int j = 0; j < b.down(BOTTOM); j++) b.px(BOTTOM, i, j, mix(mul(c[0], 0.7f), c[1], 0.35f));
        }
    }

    private static void cap(Paint p, int[] c) {
        capBody(p, c, -1);
        // a plain patch on the front
        p.box(Limb.HEAD, -1.5, -8.6, -5.45, 3, 2, 0.5).fill(c[1]).rect(FRONT, 2, 1, 3, 2, c[0]);
    }

    private static void capBack(Paint p, int[] c) {
        capBody(p, c, 1);
        // the strap and the gap over it, now at the front
        p.box(Limb.HEAD, -1.5, -7.5, -5.25, 3, 1.2, 0.3).fill(mul(p.hair, 0.9f));
        p.box(Limb.HEAD, -2, -6.4, -5.55, 4, 0.8, 0.4).cloth(mul(c[0], 1.2f), 0);
        p.box(Limb.HEAD, 0.5, -6.5, -5.75, 1, 1, 0.3).fill(c[1]).small();
    }

    /** Ribs, one light and one dark, a whole pixel each. */
    private static void ribs(Box b, int rgb) {
        for (int f = 0; f < 4; f++) for (int i = 0; i < b.across(f); i++) b.rect(f, i, 0, i, b.down(f) - 1, mul(rgb, i / 2 % 2 == 0 ? 1.06f : 0.86f));
    }

    /** Rib-knit, with a deep fold, and slouching at the back. */
    private static void beanie(Paint p, int[] c) {
        press(p, -5.6);
        for (Box b : dome(p, c[0], -5.8, 1.15, 1.5)) ribs(b, c[0]);
        ribs(p.box(Limb.HEAD, -3.5, -10.7, 0.5, 7, 3, 5).cloth(c[0], 0), mul(c[0], 0.95f));
        ribs(p.shell(Limb.HEAD, 1.6, -7.3, -5.3).cloth(c[0], 0), mul(c[0], 1.1f));
        p.box(Limb.HEAD, 2.5, -6.8, -5.85, 1.5, 1, 0.4).fill(mix(c[0], 0xE8DFC8, 0.7f)).small();
    }

    /** A pattern knitted round it, flaps over the ears with cords, a square bobble. */
    private static void bobble(Paint p, int[] c) {
        press(p, -5.6);
        Box[] d = dome(p, c[0], -5.8, 1.15, 1.5);
        for (int f = 0; f < 4; f++) for (int i = 0; i < d[0].across(f); i++) if (i / 2 % 2 == 0) d[0].rect(f, i, 0, i, 1, c[1]);
        ribs(p.shell(Limb.HEAD, 1.5, -7.1, -5.3).cloth(c[1], 0), c[1]);
        p.box(Limb.HEAD, -1.5, -12.6, -1.5, 3, 3, 3).cloth(c[1], 0);
        p.box(Limb.HEAD, -2, -12.1, -1, 4, 2, 2).cloth(mul(c[1], 0.94f), 0);
        p.box(Limb.HEAD, -1, -12.1, -2, 2, 2, 4).cloth(mul(c[1], 0.94f), 0);
        double w = Math.max(5.15, round(p, -5, -3.5)[0]);
        for (int s = -1; s <= 1; s += 2) {
            p.box(Limb.HEAD, s < 0 ? -w - 0.8 : w, -5.5, -2, 0.8, 2, 4).cloth(c[0], 0);
            p.box(Limb.HEAD, s < 0 ? -w - 0.8 : w, -3.5, -1, 0.8, 1, 2).cloth(c[1], 0);
            p.box(Limb.HEAD, s * (w + 0.4) - 0.25, -2.5, -0.25, 0.5, 2.5, 0.5).fill(c[0]).hang(0.5f);
            p.box(Limb.HEAD, s * (w + 0.4) - 0.5, 0, -0.5, 1, 1, 1).cloth(c[1], 0).about((float) (s * (w + 0.4)), -2.5f, 0).hang(0.5f);
        }
    }

    /** A soft crown and a brim that goes down in two steps, a line of stitching on each. */
    private static void bucket(Paint p, int[] c) {
        press(p, -5.7);
        dome(p, c[0], -6.4, 1.1, 1);
        p.shell(Limb.HEAD, 1.25, -7.4, -6.4).fill(c[1]).open(TOP).open(BOTTOM);
        for (int i = 0; i < 2; i++) {
            Box b = p.shell(Limb.HEAD, 1.9 + i * 0.9, -6.5 + i * 0.6, -5.7 + i * 0.7).cloth(mul(c[0], 1.08f - i * 0.06f), 0);
            b.band(b.ph - 1, mul(c[0], 0.8f));
            b.rect(BOTTOM, 0, 0, b.pw - 1, b.pd - 1, mul(c[0], 0.6f));
        }
        for (int s = -1; s <= 1; s += 2) for (int i = 0; i < 2; i++) p.box(Limb.HEAD, s < 0 ? -5.3 : 4.9, -8.1, -1.25 + i * 2, 0.4, 0.5, 0.5).fill(STEEL).small();
    }

    /** Woven straw, a flat wide brim, a band with its ends loose. */
    private static void straw(Paint p, int[] c) {
        press(p, -5.9);
        Box[] d = dome(p, c[0], -6.4, 1.1, 1.3);
        Box b = p.box(Limb.HEAD, -7.5, -6.5, -7.5, 15, 0.5, 15).fill(c[0]);
        for (Box q : new Box[] {d[0], d[1], d[2], b}) for (int f = 0; f < 6; f++) for (int j = 0; j < q.down(f); j++) for (int i = 0; i < q.across(f); i++)
            if (q.faces[f][j * q.across(f) + i] != 0) q.px(f, i, j, mul(c[0], ((i / 2 + j / 2) % 2 == 0 ? 1.05f : 0.92f) * (f == BOTTOM ? 0.72f : 1)));
        p.shell(Limb.HEAD, 1.3, -7.7, -6.5).cloth(c[1], 0).open(TOP).open(BOTTOM);
        p.box(Limb.HEAD, -1, -8, 5.2, 2, 1.5, 0.6).cloth(mul(c[1], 1.15f), 0);
        for (int i = 0; i < 2; i++) p.box(Limb.HEAD, -1 + i, -6.9, 5.5, 1, 3.5 - i, 0.3).cloth(mul(c[1], 1 - i * 0.12f), 0).turn(40, 0, 0).hang(0.6f);
    }

    /** Soft felt pulled down to one side in steps, a stalk in the middle of it. */
    private static void beret(Paint p, int[] c) {
        press(p, -6.6);
        p.wrap(Area.HEAD, OVER, 0, 2, c[0]);
        p.shell(Limb.HEAD, 1.1, -7.5, -6.4).cloth(mul(c[0], 0.78f), 0).open(TOP);
        p.box(Limb.HEAD, -5.5, -9, -5.6, 12, 1.7, 11.5).cloth(c[0], 0);
        p.box(Limb.HEAD, -4.5, -9.8, -4.8, 9.5, 1, 9.8).cloth(mul(c[0], 1.08f), 0);
        p.box(Limb.HEAD, 4, -7.6, -4.6, 2.3, 1.6, 9).cloth(mul(c[0], 0.9f), 0);
        p.box(Limb.HEAD, -0.5, -10.7, -0.5, 1, 1, 1).fill(mul(c[0], 0.78f));
    }

    /** Towelling, with a stripe. */
    private static void sweatband(Paint p, int[] c) {
        double[] o = tie(p, -7.9, -5.9);
        ring(p, o, 0.3, -7.9, -5.9, c[0]);
        ring(p, o, 0.4, -7.15, -6.65, c[1]);
        for (int f : ROUND) p.rect(Area.HEAD, OVER, f, 0, 1, 15, 3, c[0]);
    }

    /** Tied at the back, two long tails that fly. */
    private static void hachimaki(Paint p, int[] c) {
        double[] o = tie(p, -7.5, -6.2);
        double k = o[2] + 0.3;
        ring(p, o, 0.3, -7.5, -6.2, c[0]);
        for (int f : ROUND) p.rect(Area.HEAD, OVER, f, 0, 2, 15, 3, c[0]);
        p.box(Limb.HEAD, -0.75, -7.8, k - 0.1, 1.5, 2, 1).cloth(mul(c[0], 1.12f), 0);
        for (int s = -1; s <= 1; s += 2) {
            p.box(Limb.HEAD, s < 0 ? -2.5 : 0.5, -7.6, k, 2, 1, 0.6).cloth(c[0], 0);
            Box t = p.box(Limb.HEAD, s < 0 ? -1.5 : 0.1, -6.4, k + 0.3, 1.4, s < 0 ? 6 : 4.8, 0.35).cloth(c[0], 0).about(s * 0.5f, -6.6f, (float) k + 0.4f).turn(20, 0, s * -9).hang(0.8f);
            for (int f : new int[] {FRONT, BACK}) t.rect(f, 0, t.ph - 2, 2, t.ph - 1, c[1]);
        }
    }

    /** Two square lenses in metal, pushed up off the eyes, on a wide strap. */
    private static void goggles(Paint p, int[] c) {
        double[] o = tie(p, -8.1, -6.9);
        double far = o[1] + 0.1, w = o[0] + 0.3;
        ring(p, o, 0.3, -8.1, -6.9, c[1]);
        for (int f : ROUND) p.rect(Area.HEAD, OVER, f, 0, 0, 15, 2, c[1]);
        for (int s = -1; s <= 1; s += 2) {
            double x = s < 0 ? -3.75 : 0.25;
            p.box(Limb.HEAD, x, -9, -far - 0.7, 3.5, 3, 0.8).cloth(mul(c[1], 1.2f), 0);
            Box r = p.box(Limb.HEAD, x + 0.25, -8.75, -far - 1.3, 3, 2.5, 0.7).fill(c[0]);
            r.rect(FRONT, 1, 1, 4, 3, c[2]).rect(FRONT, 1, 1, 2, 1, mix(c[2], 0xFFFFFF, 0.6f)).px(FRONT, 1, 2, mix(c[2], 0xFFFFFF, 0.6f));
            p.box(Limb.HEAD, s < 0 ? -w - 0.3 : w - 0.1, -8.25, -3, 0.4, 1.5, 1).fill(c[0]).small();
        }
        p.box(Limb.HEAD, -0.5, -8, -far - 1.1, 1, 0.75, 0.6).fill(c[0]);
    }

    /** Over the hair, the cups on the ears. */
    private static void headphonesOn(Paint p, int[] c) {
        p.boxes.removeIf(b -> b.hair && b.limb == Limb.HEAD && b.free == null && Math.abs(b.rx) + Math.abs(b.rz) > 12 && b.y < -8 && Math.abs(b.pz) < 2);
        double w = round(p, -9, -3)[0] + 0.05, high = -9;
        for (Box b : p.boxes) if (b.hair && b.limb == Limb.HEAD && b.free == null && b.z < 1 && b.z + b.d > -1) high = Math.min(high, b.y);
        double top = Math.max(high, -11) + 0.5;
        for (int s = -1; s <= 1; s += 2) {
            p.box(Limb.HEAD, s < 0 ? -w - 0.6 : w, top + 1, -0.75, 0.6, -5 - top, 1.5).cloth(c[0], 0);
            p.box(Limb.HEAD, s < 0 ? -w - 0.2 : w - 1.3, top, -0.75, 1.5, 1.1, 1.5).cloth(c[0], 0);
            p.box(Limb.HEAD, s < 0 ? -w : 4.3, -5.2, -1.75, w - 4.3, 3.5, 3.5).cloth(mul(c[1], 0.75f), 0);
            p.box(Limb.HEAD, s < 0 ? -w - 1 : w - 0.1, -5.5, -2, 1.1, 4, 4).fill(c[0]);
            p.box(Limb.HEAD, s < 0 ? -w - 1.3 : w + 0.9, -4.5, -1, 0.4, 2, 2).fill(c[2]).rect(s < 0 ? RIGHT : LEFT, 1, 1, 2, 2, c[1]);
        }
        p.box(Limb.HEAD, -4.7, top - 0.6, -0.75, 9.4, 0.7, 1.5).cloth(c[0], 0);
        p.box(Limb.HEAD, -2.5, top, -1, 5, 0.6, 2).cloth(c[1], 0);
        for (int x = 0; x < 16; x++) for (int y = 7; y <= 8; y++) p.cloth(Area.HEAD, OVER, TOP, x, y, c[0]);
        for (int f : new int[] {RIGHT, LEFT}) p.rect(Area.HEAD, OVER, f, 5, 6, 10, 11, c[0]);
    }

    /** Round the neck, the cups at the collar. */
    private static void headphonesDown(Paint p, int[] c) {
        double[] o = fit(p, 0, 2, Limb.CHEST);
        double z = o[0] - 1, b = Math.max(o[1], 3) + 0.9;
        for (int s = -1; s <= 1; s += 2) {
            p.box(Limb.CHEST, s < 0 ? -4.9 : 4.1, -0.4, z + 0.6, 0.8, 1, b - z - 0.6).cloth(c[0], 0);
            p.box(Limb.CHEST, s < 0 ? -4.2 : 0.7, 0.4, z + 0.1, 3.5, 3, 0.9).cloth(mul(c[1], 0.75f), 0);
            p.box(Limb.CHEST, s < 0 ? -4.45 : 0.45, 0.15, z - 0.8, 4, 3.5, 1).fill(c[0]);
            p.box(Limb.CHEST, s < 0 ? -3.45 : 1.45, 0.9, z - 1.1, 2, 2, 0.4).fill(c[2]).rect(FRONT, 1, 1, 2, 2, c[1]);
        }
        p.box(Limb.CHEST, -4.5, -0.45, b - 0.3, 9, 1, 0.8).cloth(c[0], 0);
        p.box(Limb.CHEST, -2.5, -0.3, b - 0.5, 5, 0.8, 0.5).cloth(c[1], 0);
        for (int x : new int[] {2, 9}) p.rect(Area.BODY, OVER, FRONT, x, 0, x + 4, 5, c[0]);
        p.rect(Area.BODY, OVER, BACK, 2, 0, 13, 1, c[0]);
    }

    /** Two slides and a little square on one side of the fringe, one over the other ear. */
    private static void clips(Paint p, int[] c) {
        double[] o = round(p, -7, -5);
        double w = o[0] - 0.1;
        double z = -o[1] - 0.35;
        p.box(Limb.HEAD, 2, -6.5, z, 2.5, 0.5, 0.5).fill(c[0]);
        p.box(Limb.HEAD, 2, -5.5, z, 2.5, 0.5, 0.5).fill(c[1]);
        p.box(Limb.HEAD, 4.2, -7, z - 0.1, 1, 1, 0.5).fill(c[1]).px(FRONT, 0, 0, mix(c[1], 0xFFFFFF, 0.5f));
        for (int s = -1; s <= 1; s += 2) {
            p.box(Limb.HEAD, s < 0 ? -w - 0.5 : w, -6, -3.5, 0.5, 0.75, 2.5).fill(c[s < 0 ? 0 : 1]);
            p.box(Limb.HEAD, s < 0 ? -w - 0.7 : w + 0.2, -6.25, -3.9, 0.5, 1.25, 1.25).fill(c[s < 0 ? 1 : 0]);
        }
    }

    /** One big bow at the back of the crown: loops with a hollow in them, a knot, tails down the hair. */
    private static void ribbon(Paint p, int[] c) {
        double y = -7.6, z = round(p, -9, -6.5)[2] - 0.1;
        for (int s = -1; s <= 1; s += 2) {
            p.box(Limb.HEAD, s < 0 ? -3.5 : 0.5, y - 1, z, 3, 2, 1.2).cloth(c[0], 0);
            p.box(Limb.HEAD, s < 0 ? -4.5 : 2.5, y - 1.5, z - 0.05, 2, 3, 1.4).cloth(mul(c[0], 1.08f), 0).rect(s < 0 ? RIGHT : LEFT, 1, 1, 1, 4, mul(c[0], 0.5f)).rect(BACK, 1, 2, 2, 3, mul(c[0], 0.8f));
            p.box(Limb.HEAD, s < 0 ? -2 : 0.5, y + 1, z + 0.4, 1.5, 3, 0.4).cloth(c[0], 0).about(0, (float) y, (float) z + 0.6f).turn(6, 0, 0).hang(0.5f);
            p.box(Limb.HEAD, s < 0 ? -2.5 : 0.9, y + 3.9, z + 0.4, 1.5, s < 0 ? 2.2 : 1.5, 0.4).cloth(mul(c[0], 0.92f), 0).about(0, (float) y, (float) z + 0.6f).turn(6, 0, 0).hang(0.5f);
        }
        p.box(Limb.HEAD, -0.75, y - 1, z + 0.1, 1.5, 2.2, 1.6).cloth(mul(c[0], 1.2f), 0);
        p.rect(Area.HEAD, OVER, BACK, 3, 0, 12, 3, c[0]);
    }

    /** Folded-cloth flowers over the left ear, and strings of petals that swing. */
    private static void hairpin(Paint p, int[] c) {
        double x = round(p, -8, -4)[0] - 0.1;
        double[][] at = {{-7, -3, 1.5}, {-5, -1.2, 1}, {-7.6, -0.2, 1}};
        for (double[] q : at) {
            int pet = q[2] > 1 ? c[0] : mix(c[0], c[2], 0.6f);
            p.box(Limb.HEAD, x, q[0] - q[2], q[1] - q[2] / 2, 0.6, q[2] * 2, q[2]).fill(pet);
            p.box(Limb.HEAD, x + 0.05, q[0] - q[2] / 2, q[1] - q[2], 0.6, q[2], q[2] * 2).fill(mul(pet, 0.93f));
            p.box(Limb.HEAD, x + 0.4, q[0] - 0.5, q[1] - 0.5, 0.5, 1, 1).fill(c[1]);
        }
        for (int i = 0; i < 3; i++) {
            float z = -3 + i;
            for (int k = 0; k < 4 - i / 2; k++) p.box(Limb.HEAD, x + 0.1, -5 + k, z - 0.25, 0.5, k % 2 == 0 ? 0.5 : 0.75, 0.5).fill(k % 2 == 0 ? c[1] : i == 1 ? c[2] : c[0]).about((float) x + 0.3f, -5, z).hang(0.8f).small();
        }
    }

    private static void shadesUp(Paint p, int[] c) {
        double[] o = round(p, -8.5, -6);
        double f = Math.min(o[1], 5.5), w = Math.min(o[0], 5.45);
        for (int s = -1; s <= 1; s += 2) {
            p.box(Limb.HEAD, s < 0 ? -3.75 : 0.25, -8.5, -f - 0.6, 3.5, 2.5, 0.6).fill(c[0]).rect(FRONT, 1, 1, 5, 3, c[1]).rect(FRONT, 1, 1, 2, 1, mix(c[1], 0xFFFFFF, 0.6f));
            p.box(Limb.HEAD, s < 0 ? -w - 0.3 : 3.7, -8.5, -f - 0.5, w - 3.4, 0.75, 0.5).fill(c[0]);
            p.box(Limb.HEAD, s < 0 ? -w - 0.3 : w - 0.1, -8.5, -f - 0.1, 0.4, 0.75, 6.5).fill(c[0]);
        }
        p.box(Limb.HEAD, -0.5, -8.2, -f - 0.5, 1, 0.5, 0.5).fill(c[0]);
    }

    // ---- glasses ----

    /** What's seen through a coloured lens: the eye, its lids, and the skin round it. */
    private static void tint(Paint p, int rgb, float how) {
        for (int m = 0; m < 2; m++) for (int y = Looks2D.EYE_Y; y < Looks2D.EYE_Y + Looks2D.EYE_H; y++) for (int i = 0; i < Looks2D.EYE_W; i++) {
            int x = (m == 0 ? Looks2D.EYE_X : Looks2D.EYE_MIRROR) + i;
            p.px(Area.HEAD, UNDER, FRONT, x, y, mix(p.get(Area.HEAD, UNDER, FRONT, x, y) & 0xFFFFFF, rgb, how));
        }
        for (Box b : p.boxes) if (b.when != 0) for (int i = 0; i < b.faces[FRONT].length; i++) if (b.faces[FRONT][i] != 0) b.faces[FRONT][i] = 0xFF000000 | mix(b.faces[FRONT][i] & 0xFFFFFF, rgb, how);
    }

    /** A rim round each eye, just outside the two by two pixels of it. kind: 0 round (its corners off), 1 square, 2 only the top of it, 3 only the bottom. */
    private static void glasses(Paint p, int rim, int kind, int lens, float how) {
        if (how > 0) tint(p, lens, how);
        int lit = mul(rim, 1.25f), low = mul(rim, 0.85f);
        double z = -4.65, t = 0.5, cut = kind == 0 ? 0.5 : 0;
        for (int s = -1; s <= 1; s += 2) {
            double x0 = s < 0 ? -3.5 : 0.5, x1 = x0 + 3, y0 = -4.5, y1 = -1.5;
            if (kind != 3) p.box(Limb.HEAD, x0 + cut, y0, z, 3 - 2 * cut, t, 0.3).fill(rim).px(FRONT, 1, 0, lit);
            if (kind != 2) p.box(Limb.HEAD, x0 + cut, y1 - t, z, 3 - 2 * cut, t, 0.3).fill(low);
            double a = kind == 3 ? y0 + 1.5 : y0 + t, b = kind == 2 ? y1 - 1.5 : y1 - t;
            p.box(Limb.HEAD, x0, a, z, t, b - a, 0.3).fill(rim);
            p.box(Limb.HEAD, x1 - t, a, z, t, b - a, 0.3).fill(rim);
            p.box(Limb.HEAD, s < 0 ? -4.4 : 3.5, kind == 3 ? -3 : -4, z + 0.02, 0.9, 0.5, 0.3).fill(rim);
            p.box(Limb.HEAD, s < 0 ? -4.4 : 4.1, kind == 3 ? -3 : -4, z + 0.3, 0.3, 0.5, 4.9).fill(rim);
        }
        p.box(Limb.HEAD, -0.5, kind == 3 ? -3 : -4, z - 0.02, 1, 0.5, 0.3).fill(rim);
    }

    /** Over the left eye, the band round under the hair. */
    private static void eyepatch(Paint p, int[] c) {
        band(p, Limb.HEAD, 0.5, 0.15, c[0], mul(c[0], 0.85f), at(2, -4.25, -4.05, 0, 0, -1), at(-4.05, -5.75, -4.05, -1, 0, -1), at(-4.05, -5.75, 4.55, -1, 0, 1), at(4.05, -4.25, 4.55, 1, 0, 1), at(4.05, -4.25, -4.05, 1, 0, -1), at(2, -4.25, -4.05, 0, 0, -1));
        p.box(Limb.HEAD, 0.5, -4.5, -4.6, 3, 2.5, 0.5).cloth(c[0], 0).rect(FRONT, 1, 1, 4, 3, c[1]);
        p.box(Limb.HEAD, 1, -2.05, -4.6, 2, 0.5, 0.5).fill(c[0]);
    }

    // ---- round the neck ----

    /** A cord or chain that hangs to a point on the chest, from behind the neck. */
    private static double necklace(Paint p, double wide, double thick, int a, int b, double low) {
        double z = fit(p, 0, low, Limb.CHEST)[0];
        for (int s = -1; s <= 1; s += 2) band(p, Limb.CHEST, wide, thick, a, b, at(s * 3, -0.35, 2, 0, -1, 0), at(s * 3, -0.35, z, 0, -1, -1), at(s * 2.5, low * 0.6, z, 0, 0, -1), at(0, low, z, 0, 0, -1));
        return z;
    }

    private static void chain(Paint p, int[] c) {
        int from = p.boxes.size();
        double z = necklace(p, 0.5, 0.35, c[0], c[0], 3.5);
        for (Box b : p.boxes.subList(from, p.boxes.size())) for (int f = 0; f < 4; f++) for (int j = 0; j < b.down(f); j++) for (int i = 0; i < b.across(f); i++) b.px(f, i, j, mul(c[0], j % 2 == 0 ? 1.15f : 0.62f)); // (link by link)
        p.box(Limb.CHEST, -0.5, 3.4, z - 0.55, 1, 1.5, 0.4).fill(c[0]).px(FRONT, 0, 0, mul(c[0], 1.35f)).hang(0.4f);
    }

    private static void pendant(Paint p, int[] c) {
        double z = necklace(p, 0.4, 0.25, c[0], c[0], 4);
        p.box(Limb.CHEST, -0.5, 3.7, z - 0.55, 1, 0.5, 0.5).fill(c[2]).small();
        // a bent bead, as they've been made there for ever
        p.box(Limb.CHEST, -1, 4.2, z - 0.7, 1.5, 1, 0.6).fill(c[1]).px(FRONT, 0, 0, mix(c[1], 0xFFFFFF, 0.5f)).about(0, 3.9f, (float) z - 0.4f).hang(0.4f);
        p.box(Limb.CHEST, 0, 5.15, z - 0.65, 1, 1, 0.55).fill(mul(c[1], 0.85f)).about(0, 3.9f, (float) z - 0.4f).hang(0.4f);
    }

    private static void choker(Paint p, int[] c) {
        double[] o = fit(p, 0, 0.6, Limb.CHEST);
        band(p, Limb.CHEST, 1, 0.3, c[0], c[0], hoop(-3.7, 3.7, o[0], o[1], 0.45, 0.2));
        for (int i = -1; i <= 1; i += 2) p.box(Limb.CHEST, i * 2 - 0.25, 0.2, o[0] - 0.5, 0.5, 0.5, 0.3).fill(c[1]).small();
        p.box(Limb.CHEST, -0.5, 0.3, o[0] - 0.6, 1, 1.5, 0.35).fill(c[1]).rect(FRONT, 0, 2, 1, 2, mul(c[1], 0.7f)).hang(0.3f);
        p.rect(Area.BODY, OVER, FRONT, 1, 0, 14, 0, c[0]);
    }

    /** Big squares, a thin line through them. */
    private static void check(Box b, int a, int c) {
        for (int f = 0; f < 6; f++) for (int j = 0; j < b.down(f); j++) for (int i = 0; i < b.across(f); i++) {
            boolean x = i % 6 > 3, y = j % 6 > 3;
            if (x || y) b.px(f, i, j, x && y ? c : mix(a, c, 0.45f));
        }
    }

    /** Wound twice and thick, the chin sunk in it; one end before, one behind. */
    private static void scarf(Paint p, int[] c, boolean checked) {
        double[] o = fit(p, 0, 2, Limb.CHEST);
        double f = Math.min(o[0] - 0.9, -4.3), b = Math.max(o[1] + 0.7, 3.7);
        Box low = p.box(Limb.CHEST, -4.6, 0.5, f + 0.3, 9.2, 1.7, b - f - 0.5).cloth(mul(c[0], 0.9f), 0);
        Box top = p.box(Limb.CHEST, -5, -0.8, f - 0.15, 10, 1.6, b - f + 0.3).cloth(mul(c[0], 1.07f), 0);
        Box k = p.box(Limb.CHEST, 1, 0.1, f - 0.7, 2.5, 2.5, 1.2).cloth(mul(c[0], 1.1f), 0);
        if (checked) for (Box q : new Box[] {low, top, k}) check(q, c[0], c[1]);
        for (int e = 0; e < 2; e++) {
            boolean front = e == 0;
            double l = front ? 6 : 4.5, z = front ? f - 0.2 : b - 0.1, x = front ? 1 : -3.5;
            Box t = p.box(Limb.CHEST, x, 1.9, z, 2.5, l, 0.6).cloth(c[0], 0).hang(0.45f);
            if (checked) check(t, c[0], c[1]);
            else for (int s = 0; s < 4; s++) t.rect(s, 0, t.ph - 3, t.across(s) - 1, t.ph - 2, c[1]);
            for (int i = 0; i < 3; i++) p.box(Limb.CHEST, x + i, 1.9 + l, z + 0.05, 0.5, 1, 0.5).fill(c[1]).about(t.px, t.py, t.pz).hang(0.45f).small();
        }
        p.wrap(Area.BODY, OVER, 0, 3, c[0]);
        p.rect(Area.BODY, OVER, FRONT, 10, 4, 13, 14, c[0]);
    }

    /** One fat knitted ring, fallen into three folds. */
    private static void snood(Paint p, int[] c) {
        double[] o = fit(p, 0, 2, Limb.CHEST);
        double f = Math.min(o[0] - 0.7, -4.3), b = Math.max(o[1] + 0.7, 3.8);
        double[][] q = {{-0.8, 4.6, 0, 1.2}, {0.3, 5, 0.4, 1.3}, {1.5, 4.4, 0.05, 1.2}};
        for (int i = 0; i < 3; i++) ribs(p.box(Limb.CHEST, -q[i][1], q[i][0], f - q[i][2], 2 * q[i][1], q[i][3], b - f + 2 * q[i][2]).cloth(c[0], 0), mul(c[0], 1.08f - i * 0.09f));
        p.wrap(Area.BODY, OVER, 0, 4, c[0]);
    }

    /** Folded to a point over the chest in steps, printed, and knotted behind. */
    private static void bandana(Paint p, int[] c) {
        double[] o = fit(p, 0, 3, Limb.CHEST);
        band(p, Limb.CHEST, 1.2, 0.5, c[0], mul(c[0], 0.82f), hoop(-4.25, 4.25, o[0] - 0.4, o[1] + 0.1, 0.35, 0.3));
        for (int i = 0; i < 4; i++) { // (the point)
            double w = 7 - i * 2;
            Box b = p.box(Limb.CHEST, -w / 2, 0.8 + i, o[0] - 1 + i * 0.12, w, 1.05, 0.6).cloth(mul(c[0], 1.08f - i * 0.04f), 0);
            for (int x = i == 3 ? 0 : 2; x < b.pw - 1; x += 4) b.rect(FRONT, x, i % 2, x + (i % 2 == 0 ? 1 : 0), i % 2, c[1]);
        }
        p.box(Limb.CHEST, -0.75, -0.5, o[1] + 0.3, 1.5, 1.3, 0.9).cloth(mul(c[0], 1.14f), 0);
        for (int s = -1; s <= 1; s += 2) p.box(Limb.CHEST, s < 0 ? -1.5 : 0.5, 0.7, o[1] + 0.5, 1, 2, 0.4).cloth(c[0], 0).hang(0.5f).rect(BACK, 0, 3, 1, 3, c[1]);
        p.rect(Area.BODY, OVER, FRONT, 2, 0, 13, 3, c[0]);
    }

    /** Pleated, hooked round the ears. Under the eyes. */
    private static void maskUp(Paint p, int[] c) {
        p.rect(Area.HEAD, UNDER, FRONT, 2, 12, 13, 15, c[0]);
        p.box(Limb.HEAD, -3, -1.95, -4.7, 6, 0.7, 0.7).cloth(c[0], 0).rect(FRONT, 4, 0, 7, 0, c[1]);
        p.box(Limb.HEAD, -3.5, -1.3, -5, 7, 1, 1).cloth(mul(c[0], 1.03f), 0).rect(FRONT, 0, 1, 13, 1, c[1]);
        p.box(Limb.HEAD, -3, -0.35, -4.8, 6, 0.7, 0.9).cloth(mul(c[0], 0.95f), 0);
        for (int s = -1; s <= 1; s += 2) for (double y : new double[] {-1.6, -0.6}) p.box(Limb.HEAD, s < 0 ? -4.2 : 4, y, -4, 0.2, 0.3, 4).fill(c[1]);
        for (int s = -1; s <= 1; s += 2) {
            p.box(Limb.HEAD, s < 0 ? -4.2 : 3.2, -1.6, -4.3, 1, 1.5, 0.4).cloth(mul(c[0], 0.9f), 0);
            p.box(Limb.HEAD, s < 0 ? -4.2 : 4, -3.5, -0.2, 0.2, 3.2, 0.3).fill(c[1]);
        }
    }

    private static void maskDown(Paint p, int[] c) {
        p.box(Limb.HEAD, -3, -0.45, -4.5, 6, 0.6, 1.3).cloth(mul(c[0], 1.02f), 0).rect(FRONT, 4, 0, 7, 0, c[1]);
        p.box(Limb.HEAD, -3.5, 0.05, -4.8, 7, 0.7, 1.7).cloth(c[0], 0);
        p.box(Limb.HEAD, -3, 0.7, -4.5, 6, 0.5, 1.5).cloth(mul(c[0], 0.86f), 0);
        for (int s = -1; s <= 1; s += 2) {
            p.box(Limb.HEAD, s < 0 ? -4.2 : 3.2, -0.5, -4.3, 1, 1, 0.9).cloth(mul(c[0], 0.88f), 0);
            p.box(Limb.HEAD, s < 0 ? -4.2 : 4, -0.4, -3.6, 0.2, 0.3, 3.6).fill(c[1]);
            p.box(Limb.HEAD, s < 0 ? -4.2 : 4, -3.5, -0.2, 0.2, 3.3, 0.3).fill(c[1]);
        }
    }

    /** The knot pulled down off the collar, the tie askew, the thin end longer than it should be. */
    private static void looseTie(Paint p, int[] c) {
        double z = fit(p, 0, 7, Limb.CHEST)[0];
        for (int s = -1; s <= 1; s += 2) band(p, Limb.CHEST, 0.8, 0.25, c[0], mul(c[0], 0.8f), at(s * 2.7, -0.4, 2, 0, -1, 0), at(s * 2.7, -0.4, z, 0, -1, -1), at(s * 0.4, 2, z, 0, 0, -1));
        p.box(Limb.CHEST, 0.1, 2.6, z - 0.2, 1, 6.2, 0.2).cloth(mul(c[0], 0.8f), 0).hang(0.3f);
        Box t = p.box(Limb.CHEST, -1, 2.7, z - 0.5, 1.5, 3, 0.35).cloth(c[0], 0).hang(0.3f);
        Box e = p.box(Limb.CHEST, -1.25, 5.6, z - 0.52, 2, 2.3, 0.37).cloth(c[0], 0).about(t.px, t.py, t.pz).hang(0.3f);
        p.box(Limb.CHEST, -0.75, 7.8, z - 0.5, 1, 0.6, 0.35).cloth(c[0], 0).about(t.px, t.py, t.pz).hang(0.3f);
        for (Box q : new Box[] {t, e}) for (int j = 0; j < q.ph; j++) for (int i = 0; i < q.pw; i++) if ((i + j) % 4 == 3) q.px(FRONT, i, j, c[1]);
        p.box(Limb.CHEST, -1, 1.6, z - 0.7, 1.9, 1.3, 0.65).cloth(mul(c[0], 1.16f), 0);
        p.rect(Area.BODY, OVER, FRONT, 7, 3, 8, 15, c[0]);
    }

    // ---- ears ----

    private static void studs(Paint p, int[] c) {
        for (int s = -1; s <= 1; s += 2) {
            p.box(Limb.HEAD, s < 0 ? -4.5 : 4, -2.5, -0.5, 0.5, 1, 1).fill(c[0]).px(s < 0 ? RIGHT : LEFT, 0, 0, mix(c[0], 0xFFFFFF, 0.6f));
            p.box(Limb.HEAD, s < 0 ? -4.35 : 4, -3.25, 0.5, 0.35, 0.5, 0.5).fill(c[0]).small();
        }
    }

    /** Square rings. */
    private static void hoops(Paint p, int[] c) {
        for (int s = -1; s <= 1; s += 2) {
            double x = s < 0 ? -4.7 : 4.2;
            p.box(Limb.HEAD, x, -2.5, -0.5, 0.5, 0.5, 1).fill(mul(c[0], 1.2f));
            for (int i = 0; i < 2; i++) p.box(Limb.HEAD, x, -2, i == 0 ? -1 : 0.5, 0.5, 1, 0.5).fill(c[0]);
            p.box(Limb.HEAD, x, -1, -0.5, 0.5, 0.5, 1).fill(mul(c[0], 0.85f));
        }
    }

    private static void drops(Paint p, int[] c) {
        for (int s = -1; s <= 1; s += 2) {
            float x = s * 4.5f;
            p.box(Limb.HEAD, x - 0.25, -2.5, -0.5, 0.5, 0.75, 0.75).fill(c[0]);
            p.box(Limb.HEAD, x - 0.15, -1.8, -0.3, 0.3, 1.6, 0.3).fill(c[0]).about(x, -2, -0.2f).hang(0.7f);
            p.box(Limb.HEAD, x - 0.3, -0.3, -0.7, 0.6, 0.5, 1).fill(c[0]).about(x, -2, -0.2f).hang(0.7f);
            p.box(Limb.HEAD, x - 0.25, 0.2, -0.7, 0.5, 1.5, 1).fill(c[1]).px(s < 0 ? RIGHT : LEFT, 0, 0, mix(c[1], 0xFFFFFF, 0.55f)).about(x, -2, -0.2f).hang(0.7f);
            p.box(Limb.HEAD, x - 0.24, 1.7, -0.45, 0.48, 0.5, 0.5).fill(mul(c[1], 0.85f)).about(x, -2, -0.2f).hang(0.7f).small();
        }
    }

    private static void cuffs(Paint p, int[] c) {
        for (int s = -1; s <= 1; s += 2) {
            for (int i = 0; i < (s > 0 ? 2 : 1); i++) p.box(Limb.HEAD, s < 0 ? -4.5 : 4, -4 + i * 0.9, 0, 0.5, 0.5, 1.25).fill(c[0]).px(s < 0 ? RIGHT : LEFT, 0, 0, mul(c[0], 1.3f));
            p.box(Limb.HEAD, s < 0 ? -4.5 : 4, -2.1, -0.5, 0.5, 0.75, 0.75).fill(c[0]);
            if (s > 0) p.box(Limb.HEAD, 4.2, -3.6, 1.1, 0.25, 2.5, 0.25).fill(mul(c[0], 0.85f)).small(); // (a chain that hangs from the top one)
        }
    }

    private static void tassels(Paint p, int[] c) {
        for (int s = -1; s <= 1; s += 2) {
            float x = s * 4.5f;
            p.box(Limb.HEAD, x - 0.25, -2.5, -0.5, 0.5, 0.75, 0.75).fill(c[0]);
            p.box(Limb.HEAD, x - 0.35, -1.75, -0.6, 0.7, 0.75, 0.9).fill(c[1]).about(x, -2, -0.2f).hang(0.7f);
            p.box(Limb.HEAD, x - 0.38, -1, -0.65, 0.76, 0.4, 1).fill(c[0]).about(x, -2, -0.2f).hang(0.7f);
            p.box(Limb.HEAD, x - 0.45, -0.6, -0.75, 0.9, 2.2, 1.2).fade(c[1], mul(c[1], 0.8f)).about(x, -2, -0.2f).hang(0.7f);
        }
    }

    // ---- hands ----

    /** Where a wrist's bare: under the sleeve's end, if there's a sleeve. */
    private static double wrist(Paint p, Limb l) {
        double y = 7;
        for (Box b : p.boxes) if (b.limb == l && !b.small && !b.hair && b.w > 2.5) y = Math.max(y, b.y + b.h);
        return Math.min(y, 8.6);
    }

    /** How far off the arm something goes to be over what's there. */
    private static double over(Paint p, Limb l, double y0, double y1) {
        double out = 0.2;
        for (Box b : p.boxes) if (b.limb == l && !b.small && !b.hair && b.w > 2.5 && b.y < y1 && b.y + b.h > y0 && b.rx == 0) out = Math.max(out, -2 - b.z + 0.08);
        return Math.min(out, 1.1);
    }

    private static boolean right(Limb l) {
        return l == Limb.FOREARM_R || l == Limb.ARM_R;
    }

    private static void fingerless(Paint p, int[] c) {
        for (Area a : ARMS) p.wrap(a, UNDER, 18, 21, c[0]);
        for (Limb l : FOREARMS) {
            int f = right(l) ? RIGHT : LEFT;
            double y = wrist(p, l) - 0.1;
            p.shell(l, 0.2, 7.3, 9.2).cloth(c[0], 0);
            p.shell(l, 0.36, y, y + 0.55).cloth(c[1], 0);
            p.box(l, right(l) ? -2.55 : 2.05, y, -1, 0.5, 0.55, 1.5).fill(c[2]).small();
            // pads over the knuckles
            for (int i = 0; i < 4; i++) p.box(l, right(l) ? -2.45 : 2, 8.75, -1.9 + i, 0.45, 0.5, 0.75).fill(c[1]).px(f, 0, 0, mul(c[1], 1.25f)).small();
            p.box(l, -1 + (right(l) ? 0 : 1), 8.4, -2.55, 1, 0.9, 0.6).cloth(mul(c[0], 1.14f), 0); // (the thumb)
        }
    }

    private static void wristbands(Paint p, int[] c) {
        for (Area a : ARMS) p.wrap(a, UNDER, 16, 18, c[0]);
        for (Limb l : FOREARMS) {
            double y = Math.min(wrist(p, l), 8) - 0.9, o = over(p, l, y, y + 1.5);
            p.shell(l, o + 0.15, y, y + 1.5).cloth(c[0], 0).band(1, c[1]);
        }
    }

    private static void watch(Paint p, int[] c) {
        Limb l = Limb.FOREARM_L;
        double y = Math.min(wrist(p, l), 8.5);
        p.wrap(Area.ARM_L, UNDER, 18, 19, c[0]);
        p.shell(l, 0.22, y, y + 0.75).cloth(c[0], 0);
        p.box(l, 2.05, y - 0.35, -1, 0.6, 1.4, 2).fill(c[1]);
        int hand = (c[2] >> 8 & 255) > 128 ? INK : WHITE;
        p.box(l, 2.5, y - 0.15, -0.75, 0.3, 1, 1.5).fill(c[2]).px(LEFT, 1, 0, hand).px(LEFT, 2, 1, hand);
        p.box(l, 2.15, y + 0.1, 0.95, 0.4, 0.5, 0.4).fill(mul(c[1], 0.8f)).small();
    }

    private static void rings(Paint p, int[] c) {
        for (Limb l : FOREARMS) {
            boolean r = right(l);
            int f = r ? RIGHT : LEFT;
            for (int i = 0; i < (r ? 3 : 2); i++) {
                double z = (r ? -1.75 : -0.75) + i * 1.2;
                p.box(l, r ? -2.25 : 1.75, 9, z, 0.5, 0.5, 0.75).fill(c[0]).px(f, 0, 0, mul(c[0], 1.3f));
                if (i == 1) p.box(l, r ? -2.5 : 2.1, 8.9, z + 0.1, 0.4, 0.7, 0.55).fill(c[1]);
                p.px(r ? Area.ARM_R : Area.ARM_L, UNDER, f, 1 + i * 2, 22, c[0]);
            }
            p.shell(l, 0.12, 9.05, 9.4).fill(c[0]).small();
        }
    }

    /** Cloth wound round and round the palm and the wrist in steps, the end working loose. */
    private static void wraps(Paint p, int[] c) {
        for (Area a : ARMS) for (int y = 12; y <= 21; y++) p.wrap(a, UNDER, y, y, mul(c[0], y % 4 > 1 ? 0.88f : 1));
        for (Limb l : FOREARMS) {
            boolean r = right(l);
            for (int i = 0; i < 5; i++) p.shell(l, i % 2 == 0 ? 0.28 : 0.18, 4.3 + i, 5.32 + i - (i == 4 ? 0.12 : 0)).cloth(mul(c[0], i % 2 == 0 ? 1.05f : 0.88f), 0);
            p.box(l, r ? -2.5 : 2.1, 8.6, -2.4, 0.4, 0.6, 4.8).cloth(mul(c[0], 1.1f), 0).turn(-10, 0, 0); // (one turn across the back of the hand)
            p.box(l, r ? -2.7 : 2.3, 5.5, 0.8, 0.4, 2.5, 0.8).cloth(c[0], 0).hang(0.6f);
        }
    }

    /** Past the elbow, close, lines up the back of the hand, a turned top. */
    private static void longGloves(Paint p, int[] c) {
        for (Area a : ARMS) p.wrap(a, UNDER, 9, 23, c[0]);
        for (Limb l : FOREARMS) {
            boolean r = right(l);
            Limb up = r ? Limb.ARM_R : Limb.ARM_L;
            int f = r ? RIGHT : LEFT;
            boolean sleeve = wrist(p, l) > 7; // (under a long sleeve only the hand's to be seen)
            if (!sleeve && over(p, up, 2.1, 4) <= 0.2) {
                p.shell(up, 0.17, 2.9, 4.1).cloth(c[0], 0);
                p.shell(up, 0.34, 2.1, 3).cloth(c[1], 0);
            }
            p.shell(l, 0.2, sleeve ? 7.5 : 3.9, 9.1).cloth(c[0], 0.6);
            p.shell(l, 0.14, 9, 10.12).cloth(mul(c[0], 1.06f), 0);
            for (int i = 0; i < 3; i++) p.box(l, r ? -2.35 : 1.95, 7.6, -1.5 + i * 1.25, 0.4, 1.4, 0.5).fill(c[1]).small();
            p.box(l, r ? -1 : 0, 8.4, -2.55, 1, 1, 0.6).cloth(mul(c[0], 1.14f), 0);
        }
    }

    private static void beads(Paint p, int[] c) {
        for (Limb l : FOREARMS) {
            boolean r = right(l);
            double y = Math.min(wrist(p, l), 8.5);
            for (int row = 0; row < (r ? 2 : 1); row++) {
                Box b = p.shell(l, 0.2 + row * 0.08, y + row * 0.65, y + 0.55 + row * 0.65).fill(mul(c[0], 0.7f));
                for (int f = 0; f < 4; f++) for (int i = 0; i < b.across(f); i++) b.px(f, i, 0, i % 2 == 0 ? mul(c[0], 0.66f) : i % 6 == 3 ? c[1] : mul(c[0], 1.15f));
                for (int i = 0; i < 3; i++) for (int s = 0; s < 2; s++) { // (every other one stands out)
                    p.box(l, (r ? -2 : -1) + 0.1 + i, y + row * 0.65 - 0.05, s == 0 ? -2.55 : 2.05, 0.65, 0.65, 0.5).fill(i == 1 ? c[1] : c[0]).small();
                    p.box(l, r == (s == 0) ? (r ? -2.55 : -1.55) : (r ? 1.05 : 2.05), y + row * 0.65 - 0.05, -1.6 + i * 1.25, 0.5, 0.65, 0.65).fill(i == 1 ? c[1] : c[0]).small();
                }
            }
            p.wrap(r ? Area.ARM_R : Area.ARM_L, UNDER, 18, 18, c[0]);
        }
    }
}
