package net.pglol.katamod.wear;

import net.pglol.katamod.wear.Paint.Area;

import static net.pglol.katamod.wear.Paint.*;
import static net.pglol.katamod.wear.Rail.in;

/**
 * What the town works, rests and prays in. How far things stand off the body, so that any top goes under any jacket: tops 0.3 (hanging
 * out over a belt, 0.8 at the hips), what's sewn on them no further out than z -2.75; jackets and aprons 0.85 and up.
 */
final class Town {
    private Town() {}

    private static final Limb[] UPPER = {Limb.ARM_R, Limb.ARM_L}, FORE = {Limb.FOREARM_R, Limb.FOREARM_L}, THIGHS = {Limb.THIGH_R, Limb.THIGH_L}, SHINS = {Limb.SHIN_R, Limb.SHIN_L};
    private static final int WHITE = 0xEEEBE4, BRASS = 0xC9A45A, STEEL = 0xB4B9C2, LEATHER = 0x3A2A22, RUBBER = 0x24252A, SILVER = 0xD5DADF;

    static void hang() {
        // the office, and the school's staff room
        Rail.add("work_shirt", "Shirt, sleeves rolled", Slot.TOP, 3200, "work formal", Town::shirt, in("White", WHITE, 0xC9CDD4), in("Sky", 0xB5C8DC, 0xEEEBE4), in("Blue stripe", 0xE6E9EC, 0x8FA6C6, 1), in("Sand", 0xD8C8AC, 0xF0E8D8), in("Charcoal", 0x4A4E58, 0x2E3038));
        Rail.add("work_shirt_tie", "Shirt, tie and lanyard", Slot.TOP, 4200, "work formal", Town::shirtTie, in("White and navy", WHITE, 0x2C3A5C, 0x3D6CA0), in("White and wine", WHITE, 0x7A2E38, 0x3A3F4A), in("Blue and grey", 0xBBCBDD, 0x4B525E, 0x2F7A6C), in("White and green", WHITE, 0x35594A, 0xB0762E));
        Rail.add("work_waistcoat", "Waistcoat and shirt", Slot.TOP, 5800, "work formal", Town::waistcoat, in("Charcoal", 0x3C4049, WHITE, 0x7A2E38), in("Brown check", 0x6A5240, 0xE8E0D0, 0x2F4A44, 1), in("Navy", 0x2B3650, 0xC6D3E2, 0xB08A42), in("Black", 0x25262C, WHITE, 0x25262C));
        Rail.add("work_blouse", "Blouse with a bow", Slot.TOP, 3600, "work formal girls", Town::blouse, in("Ivory", 0xF0E9DB, 0xE0D4BE), in("Powder blue", 0xC3D3E2, 0xA4BBD2), in("Rose", 0xE3C2BE, 0xCF9D9A), in("Forest", 0x4B6A5A, 0x3A5447), in("Wine", 0x7C3A46, 0x622C37));
        Rail.add("work_suit_jacket", "Suit jacket", Slot.OUTER, 12800, "work formal", Town::suitJacket, in("Charcoal", 0x3D4049, 0xE9E6DF), in("Navy", 0x28324B, 0xE9E6DF), in("Grey", 0x6C717B, 0x8C2F38), in("Black", 0x22232A, 0xE9E6DF), in("Brown", 0x5C4535, 0xD8B878));
        Rail.add("work_fitted_jacket", "Fitted jacket", Slot.OUTER, 11800, "work formal girls", Town::fittedJacket, in("Charcoal", 0x40434C, 0x2C2E35), in("Navy", 0x2B3650, 0x1D2539), in("Cream", 0xDCCFB8, 0xB9A98E), in("Rose grey", 0x9C7F80, 0x6F595B));
        Rail.add("work_cardigan", "Knitted cardigan", Slot.OUTER, 5200, "work home winter", Town::cardigan, in("Oatmeal", 0xC9B798, 0x7A5C3E), in("Moss", 0x66705A, 0x3E3226), in("Wine", 0x733A42, 0x2C2022), in("Slate", 0x66727F, 0x343A43), in("Mustard", 0xB98F3F, 0x5A4022));
        Rail.add("work_suit_trousers", "Suit trousers", Slot.BOTTOM, 6800, "work formal", Town::suitTrousers, in("Charcoal", 0x3D4049), in("Navy", 0x28324B), in("Grey", 0x6C717B), in("Black", 0x22232A), in("Brown", 0x5C4535));
        Rail.add("work_pencil_skirt", "Pencil skirt", Slot.BOTTOM, 5600, "work formal girls", Town::pencilSkirt, in("Charcoal", 0x40434C), in("Navy", 0x2B3650), in("Cream", 0xDCCFB8), in("Rose grey", 0x9C7F80));
        Rail.add("work_oxfords", "Laced leather shoes", Slot.SHOES, 7200, "work formal", Town::oxfords, in("Black", 0x26262B), in("Brown", 0x5A3826), in("Oxblood", 0x5B2528));
        Rail.add("work_pumps", "Low heels", Slot.SHOES, 6400, "work formal girls", Town::pumps, in("Black", 0x26262B, 0xB79F6A), in("Navy", 0x2B3650, 0xB79F6A), in("Beige", 0xC6A98A, 0x8C6E50));
        Rail.add("work_lanyard", "Lanyard and pass", Slot.NECK, 600, "work", Town::lanyard, in("Blue", 0x2F5C98), in("Red", 0xA03A34), in("Green", 0x35704E));
        // the clinic and the lab
        Rail.add("work_lab_coat", "Lab coat", Slot.OUTER, 6200, "work", Town::labCoat, in("White", 0xEDEFF0, 0x3D6CA0), in("Ice", 0xD3DFE6, 0xA03A34));
        Rail.add("work_scrubs", "Scrubs", Slot.TOP, 0, "work", Town::scrubs, in("Teal", 0x3F7F82, 0x2E6265), in("Navy", 0x34466B, 0x26344F), in("Rose", 0xC48A94, 0xA26C77), in("Mint", 0x8FBBA6, 0x6E9B86));
        Rail.add("work_scrub_trousers", "Scrub trousers", Slot.BOTTOM, 0, "work", Town::scrubTrousers, in("Teal", 0x3F7F82), in("Navy", 0x34466B), in("Rose", 0xC48A94), in("Mint", 0x8FBBA6));
        // kitchens and counters
        Rail.add("work_chef_jacket", "Chef's whites", Slot.TOP, 6400, "work", Town::chefJacket, in("White", 0xEFEDE8, 0x2C2E35, 0x8C2F2A), in("White and navy", 0xEFEDE8, 0x2B3650, 0x2B3650), in("Black", 0x2B2C32, 0xC9A45A, 0x8C2F2A));
        Rail.add("work_chef_trousers", "Kitchen trousers", Slot.BOTTOM, 3800, "work", Town::chefTrousers, in("Small check", 0xDCDAD4, 0x34363E), in("Black", 0x2A2B31, 0x2A2B31), in("Blue check", 0xC8D2DD, 0x3A5078));
        Rail.add("work_chef_hat", "Chef's hat", Slot.HEAD, 2200, "work", Town::chefHat, in("White", 0xF1EFEA), in("Black", 0x2C2D33));
        Rail.add("work_ramen_tee", "Kitchen T-shirt", Slot.TOP, 2400, "work summer", Town::ramenTee, in("Black", 0x2A2A30, 0xC03A2E), in("Navy", 0x2B3650, WHITE), in("Brick", 0x8E3B30, 0xEBDDC4), in("White", 0xE9E6DF, 0x2B3650));
        Rail.add("work_towel_band", "Rolled towel headband", Slot.HEAD, 700, "work summer", Town::towelBand, in("White", 0xEDEAE2, 0x5B7CA8), in("Indigo", 0x35466E, 0xDAD9D2), in("Red", 0xA83A32, 0xEDE4D4));
        Rail.add("work_waist_apron", "Long waist apron", Slot.OUTER, 2600, "work", Town::waistApron, in("Black", 0x2A2A30, 0x8C2F2A), in("Indigo", 0x2F3F66, WHITE), in("White", 0xE9E6DF, 0xB9B4A8), in("Rust", 0x8A4A30, 0xE2CFAE));
        Rail.add("work_shop_apron", "Shop apron", Slot.OUTER, 2400, "work", Town::shopApron, in("Green", 0x3F6B4F, 0xE4D9BC), in("Navy", 0x2F3D5C, 0xD9A84A), in("Red", 0x9C3A32, 0xEDE4D4), in("Mustard", 0xC0933F, 0x4A3A28));
        Rail.add("work_barista_apron", "Barista's apron", Slot.OUTER, 4800, "work", Town::baristaApron, in("Denim", 0x46566F, 0x7A4E30), in("Coffee", 0x4E3A2E, 0xB78550), in("Charcoal", 0x3A3C42, 0x8A5A36), in("Olive", 0x5C6047, 0x6A4329));
        Rail.add("work_konbini", "Corner shop tunic", Slot.TOP, 0, "work", Town::konbini, in("Blue and orange", 0xE9EBEC, 0x2F62A0, 0xD9803A), in("Green and gold", 0xE9EBEC, 0x2F7A58, 0xD9B04A), in("Plum and teal", 0xE9EBEC, 0x6B4378, 0x3A8C8C));
        Rail.add("work_kitchen_clogs", "Kitchen clogs", Slot.SHOES, 2600, "work", Town::clogs, in("Black", 0x2B2C31), in("White", 0xDEDDD8), in("Navy", 0x2F3D5C));
        // sites, workshops, the land and the harbour
        Rail.add("work_site_shirt", "Site shirt", Slot.TOP, 3400, "work outdoor", Town::siteShirt, in("Grey", 0x7B8088, 0x3A3D44), in("Navy", 0x33415F, 0xC9783A), in("Lilac", 0x8C84A6, 0x4B4563), in("Sand", 0xB7A37E, 0x5A4A34));
        Rail.add("work_site_trousers", "Wide site trousers", Slot.BOTTOM, 5400, "work street outdoor", Town::siteTrousers, in("Navy", 0x2E3A58), in("Grey", 0x767B84), in("Plum", 0x53405E), in("Sand", 0xA99470), in("Black", 0x2A2B31));
        Rail.add("work_hivis", "Hi-vis vest", Slot.OUTER, 1800, "work outdoor", Town::hivis, in("Orange", 0xE2692E, 0xD9DA4A), in("Yellow", 0xCBD63C, 0xE2692E), in("Blue", 0x2F5C98, 0xD9DA4A));
        Rail.add("work_helmet", "Site helmet", Slot.HEAD, 2200, "work outdoor", Town::helmet, in("Yellow", 0xE0B53A, 0x3A7A52), in("White", 0xE8E8E4, 0x3A7A52), in("Blue", 0x3A68A4, 0xE8E8E4));
        Rail.add("work_site_boots", "Work boots", Slot.SHOES, 6800, "work outdoor street", Town::siteBoots, in("Tan", 0xA8743C, 0xD9C08A), in("Black", 0x2B2A2C, 0x7A7C82), in("Brown", 0x5C3E2A, 0xB98A4A));
        Rail.add("work_jika_tabi", "Split-toed boots", Slot.SHOES, 3800, "work outdoor traditional", Town::jikaTabi, in("Black", 0x2A2B31), in("Indigo", 0x2F3D62), in("White", 0xDAD8D0));
        Rail.add("work_coveralls", "Mechanic's coveralls", Slot.TOP, 7800, "work", Town::coveralls, in("Navy", 0x34425F, 0xC9783A), in("Grey", 0x767C86, 0x8C2F2A), in("Green", 0x4C6350, 0xD9C08A), in("Rust", 0x95502F, 0x2C2E35));
        Rail.add("work_dungarees", "Dungarees", Slot.BOTTOM, 6200, "work outdoor street", Town::dungarees, in("Denim", 0x4A628A, 0xC99A4A), in("Dark denim", 0x2E3B57, 0xC99A4A), in("Brown", 0x735439, 0xDAC08E), in("Olive", 0x616848, 0xC9B27A));
        Rail.add("work_flannel", "Checked work shirt", Slot.TOP, 3600, "work outdoor home", Town::flannel, in("Red", 0x9A3D35, 0x33282C, 0xD9B7A0), in("Green", 0x4E6B4E, 0x28332C, 0xC9CFA8), in("Blue", 0x46608A, 0x27304A, 0xC4D2E2), in("Brown", 0x85643F, 0x3E2E22, 0xE2CBA0));
        Rail.add("work_waders", "Fisher's waders", Slot.BOTTOM, 6600, "work outdoor", Town::waders, in("Olive", 0x59603F, 0x2E3226), in("Orange", 0xC9662E, 0x33302E), in("Navy", 0x33435F, 0x23262E));
        Rail.add("work_wellingtons", "Rubber boots", Slot.SHOES, 2800, "work outdoor", Town::wellingtons, in("Green", 0x4A5E44, 0xC9B98A), in("Black", 0x2A2B30, 0x8C2F2A), in("White", 0xDFE0DD, 0x5B7CA8), in("Yellow", 0xD8AC38, 0x7A5A22));
        Rail.add("work_straw_hat", "Straw hat", Slot.HEAD, 1900, "work outdoor summer", Town::strawHat, in("Straw, navy band", 0xD3B06A, 0x2F3D5C), in("Straw, red band", 0xCBA661, 0x9C3A32), in("Dark straw", 0xA5814A, 0x33302E));
        Rail.add("work_neck_towel", "Towel round the neck", Slot.NECK, 600, "work outdoor summer", Town::neckTowel, in("White", 0xEAE7DF, 0x5B7CA8), in("Yellow", 0xDCC274, 0x8A6A30), in("Blue", 0x7E9CBE, 0xEAE7DF));
        // streets, stations, doors
        Rail.add("work_delivery_jacket", "Delivery jacket", Slot.OUTER, 0, "work outdoor", Town::deliveryJacket, in("Green", 0x3B6650, 0xD8C894, 0x2A2D33), in("Blue", 0x39598A, 0xE0E2E2, 0x2A2D33), in("Brown", 0x6A4B33, 0xD9A84A, 0x2F2722));
        Rail.add("work_delivery_cap", "Delivery cap", Slot.HEAD, 0, "work outdoor", Town::deliveryCap, in("Green", 0x3B6650, 0xD8C894), in("Blue", 0x39598A, 0xE0E2E2), in("Brown", 0x6A4B33, 0xD9A84A));
        Rail.add("work_station_jacket", "Station uniform", Slot.TOP, 0, "work formal", Town::stationJacket, in("Navy", 0x29334D, BRASS, 0x8C2F38), in("Grey", 0x737A86, BRASS, 0x2C3A5C), in("Green", 0x36504A, 0xD5DADF, 0x2A2B31));
        Rail.add("work_station_cap", "Station cap", Slot.HEAD, 0, "work formal", Town::stationCap, in("Navy", 0x29334D, 0x9C3A36, BRASS), in("Grey", 0x737A86, 0x2C3A5C, BRASS), in("Green", 0x36504A, 0x24352F, 0xD5DADF));
        Rail.add("work_uniform_trousers", "Uniform trousers", Slot.BOTTOM, 0, "work formal", Town::uniformTrousers, in("Navy", 0x29334D, 0x9C3A36), in("Grey", 0x737A86, 0x2C3A5C), in("Green", 0x36504A, 0xD5DADF), in("Police navy", 0x262E42, 0x262E42), in("Guard blue", 0x35425F, 0x8FA2C0));
        Rail.add("work_police_shirt", "Police shirt", Slot.TOP, 0, "work", Town::policeShirt, in("Blue", 0xA9BDD4, 0x262E42), in("Winter navy", 0x2F3850, 0x1E2434));
        Rail.add("work_police_vest", "Police vest and belt", Slot.OUTER, 0, "work", Town::policeVest, in("Navy", 0x262D40, 0x15171E), in("Black", 0x23242A, 0x15161A));
        Rail.add("work_police_cap", "Police cap", Slot.HEAD, 0, "work", Town::policeCap, in("Navy", 0x262E42, 0x171B28, BRASS));
        Rail.add("work_guard", "Security guard's uniform", Slot.TOP, 0, "work", Town::guard, in("Blue", 0x8FA5C2, 0x2A3650, 0xE9E6DF), in("Grey", 0xA3A8B0, 0x33363E, 0xD9B04A));
        Rail.add("work_guard_cap", "Security guard's cap", Slot.HEAD, 0, "work", Town::policeCap, in("Blue", 0x35425F, 0x232C42, SILVER), in("Grey", 0x4B5058, 0x2C2E35, SILVER));
        Rail.add("work_post_jacket", "Postal jacket", Slot.TOP, 0, "work outdoor", Town::postJacket, in("Navy and red", 0x2F4268, 0xB23A32), in("Grey and red", 0x8A9098, 0xB23A32));
        Rail.add("work_post_cap", "Postal cap", Slot.HEAD, 0, "work outdoor", Town::deliveryCap, in("Navy and red", 0x2F4268, 0xB23A32), in("Grey and red", 0x8A9098, 0xB23A32));
        Rail.add("work_tabard", "Cleaner's tabard", Slot.OUTER, 1600, "work", Town::tabard, in("Aqua", 0x6FA9AE, 0xE9EDEC), in("Pink check", 0xCF9AA2, 0xF0E4E4, 1), in("Blue", 0x5D7CA8, 0xE3E9EF));
        Rail.add("work_track_top", "Trainer's track top", Slot.TOP, 5200, "sport work", Town::trackTop, in("Navy", 0x2D3A5C, WHITE, 0xC23A34), in("Black", 0x28292F, 0xD9A84A, 0xD9A84A), in("Teal", 0x2F6E72, WHITE, 0x1E3D42), in("Red", 0x9C3434, WHITE, 0x2A2B31), in("Grey", 0x8B9099, 0x2D3A5C, 0x2D3A5C));
        Rail.add("work_track_pants", "Trainer's track pants", Slot.BOTTOM, 4200, "sport work", Town::trackPants, in("Navy", 0x2D3A5C, WHITE), in("Black", 0x28292F, 0xD9A84A), in("Teal", 0x2F6E72, WHITE), in("Red", 0x9C3434, WHITE), in("Grey", 0x8B9099, 0x2D3A5C));
        Rail.add("work_trainers", "Plain trainers", Slot.SHOES, 4800, "sport home", Town::trainers, in("White", 0xE6E5E1, 0x5B6B84), in("Grey", 0x8F949C, 0xC2553A), in("Navy", 0x33415F, 0xE6E5E1), in("Black", 0x2A2B31, 0x8B9099));
        // home
        Rail.add("work_polo", "Polo shirt", Slot.TOP, 2800, "home summer starter", Town::polo, in("Navy", 0x33425F, 0xE6E3DB), in("Bottle green", 0x3E5F4E, 0xD9C08A), in("Maroon", 0x74383D, 0xDCC9B8), in("Pale blue", 0xA8BDD2, 0x3A4C6E), in("Cream stripe", 0xE0D7C2, 0x6A7F9C, 1));
        Rail.add("work_chinos", "Chinos", Slot.BOTTOM, 4200, "home work starter", Town::chinos, in("Khaki", 0xB49B72), in("Stone", 0xCFC5B0), in("Navy", 0x36425C), in("Olive", 0x6C6C4D), in("Brown", 0x775A42));
        Rail.add("work_soft_blouse", "Soft blouse", Slot.TOP, 3000, "home summer girls starter", Town::softBlouse, in("Cream", 0xEDE5D3, 0xB98C72), in("Blue", 0xA9BFD3, 0xEFEAE0), in("Terracotta", 0xB96F56, 0xEAD2BC), in("Sage", 0x9DAE92, 0xF0EBDD), in("Lilac", 0xB3A5C4, 0xF0EBF0));
        Rail.add("work_long_skirt", "Long skirt", Slot.BOTTOM, 4400, "home girls starter", Town::longSkirt, in("Camel", 0xB38D5F, 0x8C6A42), in("Navy flowers", 0x35425F, 0xD9C5B0, 1), in("Brick", 0x8E4B3D, 0xD9A98A), in("Olive", 0x70704F, 0x54543A), in("Grey", 0x7E828A, 0x5C6068));
        Rail.add("work_quilted_vest", "Quilted vest", Slot.OUTER, 3800, "home winter", Town::quiltedVest, in("Plum", 0x6B4A5E, 0xCBB0A0), in("Moss", 0x5F6A4E, 0xCDBD92), in("Navy", 0x3A4763, 0xB9A88E), in("Brown", 0x7A5A42, 0xDCC8A0));
        Rail.add("work_pyjama_top", "Pyjama top", Slot.TOP, 2600, "home night starter", Town::pyjamaTop, in("Blue stripe", 0xB9CBDD, 0x5B7CA8), in("Pink stripe", 0xE6C6C8, 0xB9737C), in("Mint stripe", 0xBFD8CA, 0x5F9580), in("Navy, stars", 0x36426A, 0xE6D694, 1));
        Rail.add("work_pyjama_trousers", "Pyjama trousers", Slot.BOTTOM, 2200, "home night starter", Town::pyjamaTrousers, in("Blue stripe", 0xB9CBDD, 0x5B7CA8), in("Pink stripe", 0xE6C6C8, 0xB9737C), in("Mint stripe", 0xBFD8CA, 0x5F9580), in("Navy, stars", 0x36426A, 0xE6D694, 1));
        Rail.add("work_slippers", "House slippers", Slot.SHOES, 900, "home night", Town::slippers, in("Grey", 0x8A8D94, 0xE4DED2), in("Red check", 0x9C4A42, 0xE8DCC8, 1), in("Brown", 0x775A42, 0xE2D3B8));
        Rail.add("work_raincoat", "Raincoat, hood up", Slot.OUTER, 5400, "outdoor", Town::raincoat, in("Yellow", 0xDDB23C, 0x8E6E22), in("Navy", 0x34446A, 0xC9CDD4), in("Clear grey", 0xA9B4BC, 0x66727C), in("Red", 0xA83C36, 0xE6D8C4), in("Sage", 0x7E9480, 0xE0D9C4));
        // the old ways
        Rail.add("work_yukata", "Yukata", Slot.TOP, 6800, "traditional summer home", Town::yukata, in("Indigo waves", 0x2F3F68, 0xC7D2E2, 0xA9834A, 1), in("White waves", 0xE4E4DE, 0x46608A, 0x2F3F68, 1), in("Grey stripe", 0x6C727C, 0x4B505A, 0x2A2B31, 2), in("Red flowers", 0x9C3E44, 0xF0DCC8, 0xD9B45A, 3), in("Lilac flowers", 0xA496BC, 0xF0EBF0, 0x5A4878, 3));
        Rail.add("work_kimono", "Kimono with an obi", Slot.TOP, 24000, "traditional formal girls", Town::kimono, in("Plum blossom", 0x6B3550, 0xE8B9C0, 0xD0AE62, 0x8C2F38), in("Deep green", 0x35574C, 0xE4D9B4, 0xB85C3E, 0xE8DCC0), in("Sky", 0x8FAAC6, 0xF2EEE6, 0x3E4C74, 0xD0AE62), in("Black and gold", 0x28262E, 0xC9A45A, 0x9C3A32, 0xE8DCC0));
        Rail.add("work_samue", "Samue jacket", Slot.TOP, 5800, "traditional work home", Town::samue, in("Indigo", 0x35456A, 0x232F4C), in("Charcoal", 0x4A4C52, 0x2E3035), in("Brown", 0x6E5643, 0x4A3829), in("Moss", 0x616A52, 0x424938));
        Rail.add("work_samue_trousers", "Samue trousers", Slot.BOTTOM, 4200, "traditional work home", Town::samueTrousers, in("Indigo", 0x35456A), in("Charcoal", 0x4A4C52), in("Brown", 0x6E5643), in("Moss", 0x616A52));
        Rail.add("work_robe", "Monk's robe", Slot.TOP, 0, "traditional formal work", Town::robe, in("Black and ochre", 0x2C2B30, 0xB4803A, 0xD9B26A), in("Grey and brown", 0x6E7076, 0x6A4A34, 0xA98658), in("Saffron", 0xC07F36, 0x7A3A2C, 0xC9A45A));
        Rail.add("work_gi", "Training gi", Slot.TOP, 5200, "traditional sport", Town::gi, in("White, black belt", 0xEDEAE2, 0x25252B), in("White, white belt", 0xEDEAE2, 0xD8D3C6), in("White, brown belt", 0xEDEAE2, 0x6A4630), in("White, blue belt", 0xEDEAE2, 0x35558C), in("Black", 0x2A2B31, 0x9C3A32));
        Rail.add("work_gi_trousers", "Gi trousers", Slot.BOTTOM, 3200, "traditional sport", Town::giTrousers, in("White", 0xE8E5DD), in("Black", 0x2A2B31));
        Rail.add("work_geta", "Wooden geta", Slot.SHOES, 3200, "traditional summer", Town::geta, in("Plain, black thong", 0xB98E5C, 0x2A2A30), in("Dark, red thong", 0x5C3E2A, 0xA83A32), in("Plain, indigo thong", 0xC49C6C, 0x35456A));
        Rail.add("work_zori", "Zori and split socks", Slot.SHOES, 4600, "traditional formal", Town::zori, in("Straw", 0xC2A56C, 0xE8E4DA), in("Red", 0x8C2F38, 0xD0AE62), in("Black", 0x2A2A30, 0xE8E4DA));
        Rail.add("work_sedge_hat", "Sedge hat", Slot.HEAD, 3400, "traditional outdoor", Town::sedgeHat, in("Straw", 0xC2A262, 0x5A4028), in("Dark", 0x8A6A42, 0x33261C));
        // other ways of dressing for the same jobs
        Rail.add("work_double_jacket", "Double-breasted jacket", Slot.OUTER, 14800, "work formal", Town::doubleJacket, in("Navy", 0x28324B, BRASS), in("Charcoal", 0x3D4049, 0x22232A), in("Camel", 0xA98459, 0x4A3222));
        Rail.add("work_knit_vest", "Knitted vest and shirt", Slot.TOP, 4800, "work home formal", Town::knitVest, in("Grey", 0x7C8189, WHITE, 0x2C3A5C), in("Bottle green", 0x3E5B4C, WHITE, 0xB08A42), in("Wine", 0x74383F, 0xC6D3E2, 0x2B3650), in("Mustard", 0xB98F3F, WHITE, 0x4A3222));
        Rail.add("work_short_lab_coat", "Clinic jacket", Slot.OUTER, 4600, "work", Town::clinicJacket, in("White", 0xEDEFF0, 0x3D6CA0), in("Mint", 0xBBD6CA, 0x4E8070));
        Rail.add("work_nurse_tunic", "Nurse's tunic", Slot.TOP, 0, "work", Town::nurseTunic, in("White and blue", 0xECEEEF, 0x3D6CA0), in("Pink", 0xDDB0B6, 0xF2ECEA), in("Sky", 0xA4C0D8, 0xF2F2F0));
        Rail.add("work_cook_wrap", "Cook's wrapped jacket", Slot.TOP, 3800, "work traditional", Town::cookWrap, in("White", 0xE9E6DF, 0x2F3F66), in("Indigo", 0x2F3F66, WHITE), in("Black", 0x2A2A30, 0xA83A32));
        Rail.add("work_cook_cap", "Cook's round cap", Slot.HEAD, 1200, "work", Town::cookCap, in("White", 0xEDEAE2, 0xC9C4B8), in("Indigo", 0x2F3F66, 0xDAD9D2), in("Black", 0x2A2A30, 0xA83A32));
        Rail.add("work_bandana", "Tied kitchen scarf", Slot.HEAD, 900, "work", Town::bandana, in("Black", 0x2F3037, 0x55575F), in("Red", 0x9C3A32, 0xEBDDC4), in("Navy", 0x2F3D5C, 0xC7D2E2), in("Green", 0x3F6B4F, 0xE4D9BC));
        Rail.add("work_short_apron", "Short waist apron", Slot.OUTER, 1800, "work", Town::shortApron, in("Black", 0x2A2A30, 0x6A6C74), in("Denim", 0x46566F, 0xC99A4A), in("Brown", 0x5C4232, 0xD0AE7A), in("Stripe", 0xDEDACF, 0x35456A, 1));
        Rail.add("work_chef_short", "Chef's short jacket", Slot.TOP, 5200, "work summer", Town::chefShort, in("White", 0xEFEDE8, 0x8C2F2A), in("Black", 0x2B2C32, 0xDCDAD4), in("Slate", 0x66707D, 0x2A2B31));
        Rail.add("work_cover_apron", "Sleeved apron", Slot.OUTER, 3200, "work home", Town::coverApron, in("White", 0xEDEAE2, 0xC9C4B8), in("Pale blue", 0xB4C6D6, 0xEDEAE2), in("Flowers", 0xD9C2B4, 0x9C4A52, 1));
        Rail.add("work_market_apron", "Market apron", Slot.OUTER, 2800, "work", Town::marketApron, in("Indigo", 0x2F3F66, 0xE4DED0), in("Green", 0x35594A, 0xD9B45A), in("Black", 0x2A2B31, 0xC03A2E));
        Rail.add("work_konbini_vest", "Corner shop vest", Slot.OUTER, 0, "work", Town::konbiniVest, in("Blue and orange", 0x2F62A0, 0xD9803A), in("Green and gold", 0x2F7A58, 0xD9B04A), in("Plum and teal", 0x6B4378, 0x3A8C8C));
        Rail.add("work_hivis_jacket", "Hi-vis jacket", Slot.OUTER, 4800, "work outdoor winter", Town::hivisJacket, in("Orange and navy", 0xE2692E, 0x2B3650), in("Yellow and navy", 0xCBD63C, 0x2B3650), in("Yellow and grey", 0xCBD63C, 0x4A4D55));
        Rail.add("work_lamp_helmet", "Helmet with a lamp", Slot.HEAD, 3600, "work outdoor night", Town::lampHelmet, in("White", 0xE8E8E4, 0x3A3C42), in("Green", 0x4C7A5A, 0x2A2B31), in("Orange", 0xD9713A, 0x2A2B31));
        Rail.add("work_tied_coveralls", "Coveralls tied at the waist", Slot.TOP, 6800, "work street summer", Town::tiedCoveralls, in("Navy", 0x34425F, 0xDAD8D0), in("Grey", 0x767C86, 0x2A2B31), in("Green", 0x4C6350, 0xDAD8D0), in("Rust", 0x95502F, 0xD8C8AC));
        Rail.add("work_delivery_vest", "Delivery vest", Slot.OUTER, 0, "work outdoor summer", Town::deliveryVest, in("Green", 0x3B6650, 0xD8C894), in("Blue", 0x39598A, 0xE0E2E2), in("Brown", 0x6A4B33, 0xD9A84A));
        Rail.add("work_station_shirt", "Station shirt", Slot.TOP, 0, "work summer", Town::stationShirt, in("White and navy", WHITE, 0x29334D, 0x29334D), in("White and grey", WHITE, 0x737A86, 0x2C3A5C), in("Ice and green", 0xD5DEE2, 0x36504A, 0x36504A));
        Rail.add("work_station_kepi", "Station round cap", Slot.HEAD, 0, "work formal", Town::kepi, in("Navy", 0x29334D, 0x9C3A36, BRASS), in("Grey", 0x737A86, 0x2C3A5C, BRASS), in("Green", 0x36504A, 0x24352F, 0xD5DADF));
        Rail.add("work_police_coat", "Police winter jacket", Slot.OUTER, 0, "work winter", Town::policeCoat, in("Navy", 0x262E42, 0x171B28));
        Rail.add("work_police_field_cap", "Police field cap", Slot.HEAD, 0, "work", Town::deliveryCap, in("Navy", 0x262E42, 0x171B28, BRASS));
        Rail.add("work_guard_jacket", "Security guard's jacket", Slot.OUTER, 0, "work winter", Town::guardJacket, in("Blue", 0x35425F, 0xD9DA4A), in("Grey", 0x4B5058, 0xE2692E));
        Rail.add("work_smock", "Field smock", Slot.TOP, 2800, "work outdoor", Town::smock, in("Small flowers", 0x5B6B84, 0xE0D4C0, 1), in("Grey", 0x8A8D86, 0x5C6058), in("Plum flowers", 0x735066, 0xE6C6C0, 1));
        Rail.add("work_field_bonnet", "Field bonnet", Slot.HEAD, 1600, "work outdoor summer", Town::fieldBonnet, in("Blue flowers", 0x7E9CBE, 0xF0EBDD, 1), in("Pink flowers", 0xCF9AA2, 0xF4ECE6, 1), in("Plain straw", 0xCDB98E, 0x8A6A42));
        Rail.add("work_oilskin", "Fisher's oilskin", Slot.OUTER, 5800, "work outdoor", Town::oilskin, in("Yellow", 0xD8AC38, 0x33302E), in("Orange", 0xC9662E, 0x33302E), in("Dark green", 0x3E5344, 0xC9B98A));
        Rail.add("work_post_shirt", "Postal shirt", Slot.TOP, 0, "work outdoor summer", Town::postShirt, in("Blue and red", 0xB5C8DC, 0xB23A32, 0x2F4268), in("Grey and red", 0xD0D3D6, 0xB23A32, 0x5B6069));
        Rail.add("work_cleaner_tunic", "Cleaner's tunic", Slot.TOP, 0, "work", Town::cleanerTunic, in("Grey green", 0x7F948A, 0x4E6058), in("Blue", 0x6F8CB4, 0x35456A), in("Plum", 0x8A6478, 0xE0D0D4));
        Rail.add("work_trainer_tee", "Trainer's T-shirt and whistle", Slot.TOP, 2800, "sport work summer", Town::trainerTee, in("White and navy", 0xE6E5E1, 0x2D3A5C), in("Black and gold", 0x28292F, 0xD9A84A), in("Red and white", 0x9C3434, 0xE6E5E1), in("Teal and white", 0x2F6E72, 0xE6E5E1));
        Rail.add("work_hanten", "Padded house jacket", Slot.OUTER, 5600, "traditional home winter", Town::hanten, in("Navy stripe", 0x35426A, 0x8C94A8, 1), in("Red check", 0x8E3B3A, 0x3A2428, 2), in("Brown stripe", 0x6A4E3A, 0xB99A70, 1));
        Rail.add("work_haori", "Haori", Slot.OUTER, 16000, "traditional formal", Town::haori, in("Black", 0x28282E, WHITE), in("Grey", 0x6C727C, WHITE), in("Deep blue", 0x2F3F62, 0xC9A45A), in("Brown", 0x5C4535, 0xD8B878));
        Rail.add("work_plain_kimono", "Everyday kimono", Slot.TOP, 14000, "traditional work home girls", Town::plainKimono, in("Blue stripe", 0x5B7396, 0x3E5272, 0xC2A56C, 2), in("Tea", 0x8C7458, 0x6E5943, 0x35574C, 2), in("Grey pink", 0xB59A9C, 0xE8DADA, 0x6B3550, 1));
        Rail.add("work_poncho", "Rain poncho", Slot.OUTER, 2400, "outdoor", Town::poncho, in("Clear blue", 0x9DB6C8, 0x6A8498), in("Yellow", 0xDDB23C, 0x8E6E22), in("Olive", 0x6A7052, 0x454A36));
        Rail.add("work_cropped_trousers", "Easy cropped trousers", Slot.BOTTOM, 3600, "home summer", Town::croppedTrousers, in("Stone", 0xCFC5B0), in("Navy", 0x36425C), in("Grey", 0x85898F), in("Brick", 0x8E4B3D));
    }

    // ---- patterns: a colour for every pixel of a piece, from the one that's there ----

    private interface Weave {
        int at(int f, int i, int j, int was);
    }

    private static Box weave(Box b, Weave d) {
        for (int f = 0; f < 4; f++) for (int j = 0; j < b.down(f); j++) for (int i = 0; i < b.across(f); i++) {
            int was = b.faces[f][j * b.across(f) + i];
            if (was != 0) b.px(f, i, j, d.at(f, i, j, was & 0xFFFFFF));
        }
        return b;
    }

    // (All of them in whole Minecraft pixels, two of ours each way.)

    /** Upright stripes, one in so many. */
    private static Weave stripes(int every, int rgb, float how) {
        return (f, i, j, was) -> i / 2 % every == every / 2 ? mix(was, rgb, how) : was;
    }

    /** Checks: broad dark bars both ways, darkest where they cross, and a light one between. */
    private static Weave plaid(int dark, int light) {
        return (f, i, j, was) -> {
            int a = i / 2 % 4, b = j / 2 % 4;
            return a == 0 && b == 0 ? mix(was, dark, 0.85f) : a == 0 || b == 0 ? mix(was, dark, 0.45f) : a == 2 && b == 2 ? mix(was, light, 0.45f) : was;
        };
    }

    private static Weave check(int rgb) {
        return (f, i, j, was) -> (i / 2 + j / 2) % 2 == 0 ? mix(was, rgb, 0.6f) : was;
    }

    /** Broad ribs of knitting. */
    private static Weave knit() {
        return (f, i, j, was) -> mul(was, i / 2 % 2 == 0 ? 1.05f : 0.88f);
    }

    /** Square flowers: four petals round a heart, set out like bricks. */
    private static Weave flowers(int petal, int heart) {
        return (f, i, j, was) -> {
            int row = j / 2 / 5, x = (i / 2 + row * 3 + f) % 6, y = j / 2 % 5;
            return x == 1 && y == 1 ? heart : x == 1 && (y == 0 || y == 2) || y == 1 && (x == 0 || x == 2) ? petal : was;
        };
    }

    /** Waves in steps. */
    private static Weave waves(int rgb) {
        return (f, i, j, was) -> {
            int x = (i / 2 + j / 2 / 4 * 3) % 6, y = j / 2 % 4;
            return y == 0 && (x == 2 || x == 3) || y == 1 && (x == 1 || x == 4) || y == 2 && (x == 0 || x == 5) ? mix(was, rgb, 0.7f) : was;
        };
    }

    private static Weave stars(int rgb) {
        return (f, i, j, was) -> (i / 2 * 3 + j / 2 * 5 + f) % 11 == 0 ? rgb : was;
    }

    // ---- cloth round the body ----

    /** The same round both arms or both legs (the left a hair's breadth further out, so they don't flicker where they cross). */
    private static void pair(Paint p, Limb[] both, double out, double y0, double y1, java.util.function.Consumer<Box> make) {
        if (both == UPPER && y0 < -2) y0 = Math.min(y0, -2.05 - out);
        for (int i = 0; i < 2; i++) make.accept(p.shell(both[i], out + i * 0.02, y0, y1));
    }

    /** The body of a top: chest and hips apart. end: where it stops (9.6 tucked in, 12 and more hanging out). */
    private static Box[] body(Paint p, int rgb, double hips, double end, double how) {
        p.wrap(Area.BODY, UNDER, 0, end > 10 ? 23 : 18, rgb);
        return new Box[] {p.shell(Limb.CHEST, 0.3, -0.1, 8.1).cloth(rgb, how), p.shell(Limb.HIPS, hips, 7.8, end).cloth(rgb, how * 0.7)};
    }

    /** The body of a jacket, over whatever top there is. open: how many pixels of it are missing down the middle of the front. */
    private static Box[] over(Paint p, int rgb, double out, double end, double how, int open) {
        for (int f : ROUND) for (int y = 0; y < Math.min(24, end * 2); y++) for (int x = 0; x < Area.BODY.across(f); x++)
            if (f != FRONT || Math.abs(x - 7.5) > open / 2.0) p.cloth(Area.BODY, OVER, f, x, y, rgb);
        Box[] b = {p.shell(Limb.CHEST, out, -0.15, 8.1).cloth(rgb, how), p.shell(Limb.HIPS, out + 0.1, 7.9, end).cloth(rgb, how * 0.7)};
        for (Box q : b) if (open > 0) gap(q, 0, q.ph, open / 2.0, open / 2.0);
        return b;
    }

    /** What's sewn on the front of whatever's under a jacket goes out of sight from where the jacket's done up (from: how far down that is). */
    private static void closed(Paint p, double from, double out) {
        p.boxes.removeIf(b -> !b.hair && b.free == null && (b.limb == Limb.CHEST || b.limb == Limb.HIPS) && b.middle() > from && (b.z < -2 - out || b.limb == Limb.HIPS && b.z + b.d > 2 + out));
    }

    /** A hat going on: what's above it goes, and a long column that only starts up there is cut off where the hat begins. */
    private static void press(Paint p, double above) {
        p.tuck(above);
        p.boxes.removeIf(b -> {
            if (!b.hair || b.limb != Limb.HEAD) return false;
            for (float[] q : b.corners()) if (q[1] > above + 0.2) return false;
            return true;
        });
        for (Box b : p.boxes) if (b.hair && b.limb == Limb.HEAD) {
            float[][] c = b.corners();
            boolean over = false;
            for (float[] q : c) over |= q[1] < above + 0.2;
            if (!over) continue;
            b.free = new float[8][];
            for (int i = 0; i < 8; i++) b.free[i] = new float[] {c[i][0], (float) Math.max(c[i][1], above + 0.2), c[i][2]};
        }
    }

    /** A gap in the front of a piece, from row j0 to j1, this far to each side at its top and at its bottom. */
    private static void gap(Box b, int j0, int j1, double top, double low) {
        double mid = (b.across(FRONT) - 1) / 2.0;
        for (int j = j0; j < j1; j++) {
            double half = Math.round((top + (low - top) * ((j - j0) / 2 * 2) / Math.max(1, j1 - j0)) / 2) * 2; // (in whole pixels)
            if (half < 1) half = Math.min(1, Math.max(top, low));
            for (int i = 0; i < b.across(FRONT); i++) if (Math.abs(i - mid) < half) b.hole(FRONT, i, j);
        }
        for (int i = 0; i < b.across(TOP); i++) for (int j = b.down(TOP) - 3; j < b.down(TOP); j++) if (j0 == 0 && Math.abs(i - mid) < top) b.hole(TOP, i, j);
    }

    /** A jacket's sleeve flattens whatever's thick under it. */
    private static void flatten(Paint p, double out) {
        p.boxes.removeIf(b -> sleeve(b) && bulky(b, out));
    }

    private static boolean sleeve(Box b) {
        return b.limb == Limb.ARM_R || b.limb == Limb.ARM_L || b.limb == Limb.FOREARM_R || b.limb == Limb.FOREARM_L;
    }

    private static boolean bulky(Box b, double out) {
        for (float[] q : b.corners()) if (Math.abs(q[2]) > 1.97 + out || Math.abs(q[0] + (b.limb == Limb.ARM_R || b.limb == Limb.FOREARM_R ? 0.5 : -0.5)) > 1.47 + out || q[1] < -2.02 - out) return true;
        return false;
    }

    private static void longSleeves(Paint p, int rgb, double out, double how, Weave d) {
        if (out > 0.5) flatten(p, out);
        p.sleeves(out > 0.5 ? OVER : UNDER, 19, rgb);
        pair(p, UPPER, out, -2.3, 4.2, b -> weave(b.cloth(rgb, how), d));
        pair(p, FORE, out + 0.05, 3.7, 8, b -> weave(b.cloth(rgb, how), d));
    }

    private static final Weave PLAIN = (f, i, j, was) -> was;

    private static void cuffs(Paint p, int rgb, double out, int button) {
        int i = 0;
        for (Limb l : FORE) {
            p.shell(l, out, 7.1, 8.35).cloth(rgb, 0).band(0, mul(rgb, 0.74f));
            if (button >= 0) p.box(l, i == 0 ? -2.25 - out : 1.75 + out, 7.4, -0.3, 0.5, 0.6, 0.6).fill(button).small();
            i++;
        }
    }

    /** Sleeves rolled to the elbow: a fat turned-up band in two folds. */
    private static void rolled(Paint p, int rgb, Weave d) {
        p.sleeves(UNDER, 12, rgb);
        pair(p, UPPER, 0.28, -2.3, 3.6, b -> weave(b.cloth(rgb, 0.8), d));
        pair(p, UPPER, 0.5, 2.3, 3.5, b -> weave(b.cloth(mul(rgb, 1.05f), 0), d).band(0, mul(rgb, 0.78f)));
        pair(p, UPPER, 0.62, 3.1, 4.3, b -> weave(b.cloth(mul(rgb, 1.08f), 0), d).band(1, mul(rgb, 0.78f)).turn(0, 0, 2));
    }

    /** Short sleeves that stand away from the arm, with a sewn hem. */
    private static void shortSleeves(Paint p, int rgb, double out, double end, int hem, Weave d) {
        p.sleeves(UNDER, (int) (end + 2) * 2 - 1, rgb);
        pair(p, UPPER, out, -2.3, end, b -> {
            weave(b.cloth(rgb, 0.6), d).taper(1.1f, 1.08f);
            if (hem >= 0) b.band(b.ph - 2, hem);
        });
    }

    /** A shirt's collar: the stand behind, and two points that fold over in front. */
    private static void collar(Paint p, int rgb, double long_, double z) {
        p.box(Limb.CHEST, -2.6, -0.3, 2.1, 5.2, 1.3, 0.55).cloth(rgb, 0);
        for (int s = -1; s <= 1; s += 2) {
            p.box(Limb.CHEST, s * 1.45 - 1, -0.15, z, 2, long_, 0.45).cloth(mul(rgb, 1.04f), 0).rect(FRONT, 0, (int) (long_ * 2) - 1, 3, (int) (long_ * 2) - 1, mul(rgb, 0.8f)).turn(0, 0, s * 24).taper(0.55f, 1);
        }
    }

    /** The strip a shirt buttons on, and its buttons. */
    private static void placket(Paint p, int rgb, int button, double z, double from, double to) {
        double end = Math.min(to, 8);
        p.box(Limb.CHEST, -0.6, from, z, 1.2, end - from, 0.3).cloth(mul(rgb, 1.05f), 0).rect(FRONT, 1, 0, 1, 15, mul(rgb, 0.86f));
        if (to > 8) p.box(Limb.HIPS, -0.6, 7.9, z, 1.2, to - 7.9, 0.3).cloth(mul(rgb, 1.05f), 0).rect(FRONT, 1, 0, 1, 15, mul(rgb, 0.86f));
        for (double y = from + 0.7; y < to - 0.6; y += 1.9) p.box(y < 7.6 ? Limb.CHEST : Limb.HIPS, -0.25, y, z - 0.15, 0.5, 0.5, 0.3).fill(button).small();
    }

    /** A tie: its knot, a dimple under it, the blade with its stripes. */
    private static void tie(Paint p, int rgb, int stripe) {
        p.box(Limb.CHEST, -0.6, 0.1, -2.78, 1.2, 1, 0.55).cloth(mul(rgb, 1.15f), 0).taper(0.75f, 1);
        Weave d = (f, i, j, was) -> f == FRONT && (i + j) % 5 == 0 ? mix(was, stripe, 0.7f) : was;
        weave(p.box(Limb.CHEST, -0.55, 1, -2.7, 1.1, 7.1, 0.4).cloth(rgb, 0), d).taper(1.4f, 1).px(FRONT, 1, 0, mul(rgb, 0.6f));
        weave(p.box(Limb.HIPS, -0.78, 7.95, -2.74, 1.56, 1.4, 0.4).cloth(rgb, 0), d).taper(0.35f, 1);
    }

    /** One side of a jacket's front turned back: a strip along the edge of the opening, from the neck in to where it buttons. */
    private static void lapel(Paint p, int rgb, double wide, double at, double down, double z, int edge) {
        double turn = Math.toDegrees(Math.atan2(at, down)), length = Math.hypot(at, down) + 0.3;
        for (int s = -1; s <= 1; s += 2) {
            Box b = p.box(Limb.CHEST, s * (at + 0.55) - wide / 2, -0.1, z, wide, length, 0.45).cloth(rgb, 0).taper(0.45f, 1).turn(0, 0, (float) (s * turn));
            b.rect(FRONT, s < 0 ? 0 : b.pw - 1, 1, s < 0 ? 0 : b.pw - 1, b.ph - 1, edge);
            // the notch, and the collar above it
            p.box(Limb.CHEST, s * (at + 0.95) - 0.9, -0.15, z - 0.12, 1.8, 1.5, 0.45).cloth(mul(rgb, 0.88f), 0).turn(0, 0, (float) (s * (turn + 14))).rect(FRONT, 0, 2, 3, 2, edge);
        }
        p.box(Limb.CHEST, -3, -0.25, 2.55, 6, 1.5, 0.6).cloth(mul(rgb, 0.9f), 0);
    }

    /** A pocket with its flap. */
    private static void pocket(Paint p, Limb l, int rgb, double x, double y, double z, double w, double h, boolean flap) {
        int dark = mul(rgb, 0.72f);
        Box b = p.box(l, x, y, z, w, h, 0.4).cloth(mul(rgb, 1.03f), 0);
        b.rect(FRONT, 0, 0, 0, b.ph, dark).rect(FRONT, b.pw - 1, 0, b.pw - 1, b.ph, dark).rect(FRONT, 0, b.ph - 1, b.pw, b.ph - 1, dark);
        if (flap) p.box(l, x - 0.1, y - 0.1, z - 0.18, w + 0.2, Math.min(1, h * 0.45), 0.4).cloth(mul(rgb, 1.12f), 0).small();
        else b.rect(FRONT, 0, 0, b.pw, 0, mul(rgb, 1.2f));
    }

    private static void belt(Paint p, int rgb, int buckle) {
        p.shell(Limb.HIPS, 0.45, 9.1, 10.1).cloth(rgb, 0);
        p.box(Limb.HIPS, -0.8, 9, -2.72, 1.6, 1.2, 0.5).fill(buckle).rect(FRONT, 1, 1, 1, 1, mul(rgb, 0.7f));
        for (int s = -1; s <= 1; s += 2) p.box(Limb.HIPS, s * 2.6 - 0.25, 8.95, -2.6, 0.5, 1.3, 0.3).fill(mul(rgb, 1.35f)).small();
    }

    /** Trousers: the seat, thighs and shins apart, wider towards the hem by this much, a hem that breaks on the shoe. end: where they stop. */
    private static void legs(Paint p, int rgb, double thigh, double shin, double end, double how, boolean crease, Weave d) {
        p.trousers((int) (end * 2) - 2, rgb);
        weave(p.shell(Limb.HIPS, 0.3, 9.2, 12.2).cloth(rgb, 0.3), d).rect(FRONT, 8, 1, 8, 5, mul(rgb, 0.74f));
        pair(p, THIGHS, thigh, -0.2, 6.2, b -> {
            weave(b.cloth(rgb, how), d);
            if (crease) for (int j = 0; j < b.ph; j++) b.px(FRONT, b.pw / 2, j, mul(rgb, 1.2f)).px(BACK, b.pw / 2, j, mul(rgb, 1.12f));
        });
        pair(p, SHINS, shin, 5.6, end - 0.5, b -> {
            weave(b.cloth(rgb, how), d).taper(1.05f, 1.05f);
            if (crease) for (int j = 0; j < b.ph; j++) b.px(FRONT, b.pw / 2, j, mul(rgb, 1.2f)).px(BACK, b.pw / 2, j, mul(rgb, 1.12f));
        });
        pair(p, SHINS, shin + 0.2, end - 1.1, end, b -> weave(b.cloth(mul(rgb, 1.05f), 0.4), d).band(0, mul(rgb, 0.8f)));
    }

    /** Pockets cut slantwise into the hips, and two patch pockets behind. */
    private static void trouserPockets(Paint p, int rgb) {
        for (int s = -1; s <= 1; s += 2) {
            p.box(Limb.HIPS, s * 3.4 - 0.2, 10, -2.5, 0.4, 2, 0.4).fill(mul(rgb, 0.68f)).turn(0, 0, s * 24).small();
            p.box(Limb.HIPS, s * 2 - 1.1, 10.3, 2.15, 2.2, 1.5, 0.35).cloth(mul(rgb, 0.96f), 0).rect(BACK, 0, 0, 4, 0, mul(rgb, 0.7f)).small();
        }
    }

    /**
     * Cloth that hangs below the hips and swings with the legs, from y0 to y1: strips in front and behind, a piece at each side. flare: degrees
     * it stands out. split: this much open down the front. How many strips, and what's done to each of them.
     */
    private static void drape(Paint p, int rgb, double out, double y0, double y1, double flare, int strips, double split, boolean sides, Weave d, java.util.function.Consumer<Box> hem) {
        double wide = 8 + 2 * out, tall = y1 - y0, spread = flare * 2 / wide;
        for (int back = 0; back < 2; back++) for (int i = 0; i < strips; i++) {
            double from = -wide / 2 + wide * i / strips, to = -wide / 2 + wide * (i + 1) / strips;
            if (back == 0 && split > 0) {
                if (from >= -split && to <= split) continue;
                if (from < -split && to > -split) to = -split;
                if (to > split && from < split) from = split;
            }
            double w = to - from, mid = (from + to) / 2, lift = (i % 2) * 0.14;
            Box b = p.box(back == 0 ? Limb.SKIRT_FRONT : Limb.SKIRT_BACK, from, y0, back == 0 ? -2 - out - lift : 1.5 + out + lift, w, tall, 0.5).cloth(i % 2 == 0 ? rgb : mul(rgb, 1.05f), 0.35);
            b.turn((float) (back == 0 ? -flare : flare), 0, (float) (-mid * spread)).taper((float) (1 + tall * Math.sin(Math.toRadians(w * spread)) / w + 0.03), 1);
            int along = (int) Math.round((from + wide / 2) * 2);
            weave(b, (f, u, j, was) -> d.at(f, u + along, j, was)); // (the pattern runs on from one fold to the next)
            if (hem != null) hem.accept(b);
        }
        for (int s = -1; s <= 1 && sides; s += 2) {
            Box b = p.box(Limb.SKIRT_SIDE, s < 0 ? -4 - out - 0.05 : 3.55 + out, y0, -1.9 - out, 0.5, tall - 0.1, 3.8 + 2 * out).cloth(mul(rgb, 0.97f), 0.6);
            b.turn(0, 0, (float) (-s * flare)).taper(1, (float) (1 + 2 * tall * Math.sin(Math.toRadians(flare)) / (3.8 + 2 * out)));
            weave(b, d);
            if (hem != null) hem.accept(b);
        }
    }

    /** All in one, to the ankles: whatever's worn below goes, and the legs under it are wrapped in the same cloth, so none show as it swings. */
    private static void allInOne(Paint p, int under, double to) {
        p.boxes.removeIf(b -> switch (b.limb) {
            case HIPS, THIGH_R, THIGH_L, SKIRT_FRONT, SKIRT_BACK, SKIRT_SIDE -> true;
            case SHIN_R, SHIN_L -> b.middle() < 9.6;
            default -> false;
        });
        p.trousers((int) (to * 2) - 1, under);
        pair(p, THIGHS, 0.05, 0, 6.2, b -> b.cloth(under, 0.4));
        pair(p, SHINS, 0.1, 5.8, to, b -> b.cloth(under, 0.4));
    }

    // ---- the office ----

    private static void yoke(Paint p, int rgb) {
        p.box(Limb.CHEST, -4, 0, 2.1, 8, 2, 0.35).cloth(mul(rgb, 1.05f), 0).rect(BACK, 0, 3, 16, 3, mul(rgb, 0.76f));
    }

    private static void shirt(Paint p, int[] c) {
        Weave d = c.length > 2 ? stripes(2, c[1], 0.9f) : PLAIN;
        for (Box b : body(p, c[0], 0.26, 9.6, 0.5)) weave(b, d);
        rolled(p, c[0], d);
        collar(p, c[0], 2, -2.72);
        placket(p, c[0], mul(c[0], 0.6f), -2.5, 1, 9.4);
        pocket(p, Limb.CHEST, c[0], 1.5, 3, -2.55, 2, 2, false);
        yoke(p, c[0]);
        p.box(Limb.CHEST, -0.5, 2, 2.05, 1, 6, 0.35).cloth(mul(c[0], 0.94f), 0).small();
    }

    /** Tie done up, a pass on its cord, a pen in the pocket. */
    private static void shirtTie(Paint p, int[] c) {
        body(p, c[0], 0.26, 9.6, 0.5);
        longSleeves(p, c[0], 0.26, 0.5, PLAIN);
        cuffs(p, mul(c[0], 1.02f), 0.42, mul(c[0], 0.6f));
        placket(p, c[0], mul(c[0], 0.6f), -2.45, 1, 9.4);
        pocket(p, Limb.CHEST, c[0], 1.5, 3, -2.55, 2, 2, false);
        p.box(Limb.CHEST, 2.5, 2, -2.72, 0.5, 1.5, 0.3).fill(c[1]).small();
        yoke(p, c[0]);
        tie(p, c[1], mix(c[1], WHITE, 0.55f));
        collar(p, c[0], 1.5, -2.8);
        pass(p, c[2], -3);
    }

    /** A cord round the neck, meeting at a clip, and the pass that hangs from it with somebody's picture on. */
    private static void pass(Paint p, int rgb, double z) {
        for (int s = -1; s <= 1; s += 2) p.box(Limb.CHEST, s * 2.7 - 0.25, -0.1, z, 0.5, 6.3, 0.25).fill(rgb).turn(0, 0, s * 23);
        p.box(Limb.CHEST, -0.5, 5.3, z - 0.1, 1, 0.8, 0.35).fill(STEEL).small();
        p.box(Limb.CHEST, -1, 6, z - 0.12, 2, 2, 0.3).fill(0xEDF0F2).rect(FRONT, 0, 0, 3, 0, rgb).rect(FRONT, 0, 1, 1, 3, 0xC79A7C).rect(FRONT, 0, 1, 1, 1, 0x3A2F2C).rect(FRONT, 2, 2, 3, 2, 0x9AA3AE);
    }

    private static void lanyard(Paint p, int[] c) {
        pass(p, c[0], -3.05);
    }

    /** A sleeveless layer over a shirt: its V, cut away at the arms. */
    private static Box[] vest(Paint p, int rgb, double end, double deep, Weave d) {
        for (int f : ROUND) for (int y = 2; y < 20; y++) for (int x = 0; x < Area.BODY.across(f); x++) if (f != FRONT || Math.abs(x - 7.5) > (deep * 2 - y) / 2.0) p.cloth(Area.BODY, UNDER, f, x, y, rgb);
        Box[] b = {weave(p.shell(Limb.CHEST, 0.56, 0.1, 8.1).cloth(rgb, 0.3), d), weave(p.shell(Limb.HIPS, 0.8, 7.9, end).cloth(rgb, 0.2), d)};
        gap(b[0], 0, (int) (deep * 2), 6, 1);
        return b;
    }

    /** The edges of a V, as bands: this wide, meeting this far down. */
    private static void vee(Paint p, int rgb, double at, double deep, double wide, double z, Weave d) {
        float turn = (float) Math.toDegrees(Math.atan2(at, deep));
        for (int s = -1; s <= 1; s += 2) weave(p.box(Limb.CHEST, s * at - wide / 2, -0.1, z - (s > 0 ? 0.06 : 0), wide, Math.hypot(at, deep) + 0.3, 0.45).cloth(rgb, 0), d).turn(0, 0, s * turn);
    }

    /** A shirt with its sleeves rolled, the waistcoat cut in a deep V over it, two points at the bottom, a strap and buckle behind. */
    private static void waistcoat(Paint p, int[] c) {
        body(p, c[1], 0.26, 9.6, 0.4);
        rolled(p, c[1], PLAIN);
        Weave d = c.length > 3 ? plaid(mul(c[0], 0.6f), 0xC9A97E) : PLAIN;
        vest(p, c[0], 9.9, 4.5, d);
        tie(p, c[2], mix(c[2], WHITE, 0.4f));
        p.boxes.remove(p.boxes.size() - 1); // (its end's tucked in)
        p.boxes.remove(p.boxes.size() - 1);
        p.box(Limb.CHEST, -0.55, 1, -2.7, 1.1, 3.6, 0.4).cloth(c[2], 0).taper(1.3f, 1);
        vee(p, mul(c[0], 1.18f), 2.9, 4.8, 1, -2.9, PLAIN);
        collar(p, c[1], 1.5, -3.05);
        for (int s = -1; s <= 1; s += 2) {
            weave(p.box(Limb.HIPS, s * 1.5 - 1.5, 9, -3, 3, 2, 0.5).cloth(c[0], 0), d).taper(0.33f, 1);
            p.box(Limb.HIPS, s * 2.5 - 1, 8, -3, 2, 0.5, 0.35).fill(mul(c[0], 1.3f)).small();
        }
        for (int i = 0; i < 4; i++) p.box(i < 2 ? Limb.CHEST : Limb.HIPS, -0.3, 5.4 + i * 1.3, i < 2 ? -2.95 : -3.1, 0.6, 0.6, 0.45).fill(BRASS).small();
        p.box(Limb.CHEST, -4, 6, 2.4, 8, 1, 0.35).fill(mul(c[0], 0.75f));
        p.box(Limb.CHEST, -1, 5.75, 2.55, 2, 1.5, 0.35).fill(BRASS).rect(BACK, 1, 1, 2, 1, mul(c[0], 0.6f)).small();
    }

    /** The same idea in wool: ribs, a striped edge to the V, a ribbed hem, shirt cuffs below. */
    private static void knitVest(Paint p, int[] c) {
        body(p, c[1], 0.26, 9.6, 0.4);
        longSleeves(p, c[1], 0.28, 0.5, PLAIN);
        cuffs(p, mul(c[1], 1.02f), 0.44, mul(c[1], 0.6f));
        vest(p, c[0], 11, 4, knit());
        vee(p, mul(c[0], 1.15f), 2.7, 4.2, 1.5, -2.9, (f, i, j, was) -> i == 1 ? c[2] : was);
        weave(p.shell(Limb.HIPS, 0.92, 10.6, 12).cloth(mul(c[0], 0.9f), 0).band(0, c[2]), knit());
        for (int q = 0; q < 2; q++) p.box(UPPER[q], q == 0 ? -2.6 : 1.1, -2.6, -2.5, 1.5, 0.5, 5).fill(mul(c[0], 1.12f));
        p.box(Limb.CHEST, -0.5, 1, -2.6, 1, 2.5, 0.4).fill(mul(c[1], 1.05f));
        collar(p, c[1], 2, -3);
        // crossed needles of a pattern down the front
        for (int s = -1; s <= 1; s += 2) for (int i = 0; i < 2; i++) p.box(Limb.CHEST, s * 2.5 - 0.5, 4.7 + i * 1.6, -2.72, 1, 1, 0.3).fill(mul(c[0], i == 0 ? 1.3f : 0.7f)).small();
    }

    /** Full sleeves, gathered at the wrist. */
    private static void full(Paint p, int rgb, Weave d) {
        p.sleeves(UNDER, 19, rgb);
        pair(p, UPPER, 0.3, -2.3, 4.2, b -> weave(b.cloth(rgb, 0.5), d).taper(1.06f, 1.06f));
        pair(p, FORE, 0.42, 3.6, 7.4, b -> {
            weave(b.cloth(rgb, 0.5), d).taper(1.06f, 1.06f);
            for (int f : ROUND) for (int i = 0; i < b.across(f); i++) if (i / 2 % 2 == 1) b.px(f, i, b.ph - 1, mul(rgb, 0.76f)).px(f, i, b.ph - 2, mul(rgb, 0.76f));
        });
        pair(p, FORE, 0.25, 7.2, 8.4, b -> b.cloth(mul(rgb, 1.05f), 0).band(0, mul(rgb, 0.75f)));
    }

    /** Full sleeves gathered into a cuff, a soft bow with its ends hanging, gathers from the shoulder. */
    private static void blouse(Paint p, int[] c) {
        Box[] b = body(p, c[0], 0.26, 9.6, 0.3);
        for (int i = 2; i < 16; i += 4) for (int j = 2; j < 8; j++) b[0].px(FRONT, i, j, mul(c[0], 0.88f)).px(BACK, i, j, mul(c[0], 0.86f));
        full(p, c[0], PLAIN);
        placket(p, c[0], c[1], -2.5, 1, 9.4);
        p.box(Limb.CHEST, -3, -0.2, -2.7, 6, 1, 0.5).cloth(c[1], 0);
        p.box(Limb.CHEST, -3, -0.3, 2.1, 6, 1.2, 0.5).cloth(c[1], 0);
        for (int s = -1; s <= 1; s += 2) {
            p.box(Limb.CHEST, s * 1.4 - 1, 0.5, -3, 2, 1.5, 0.6).cloth(mul(c[1], 1.07f), 0).turn(0, 0, s * -11).px(FRONT, s < 0 ? 3 : 0, 1, mul(c[1], 0.7f));
            p.box(Limb.CHEST, s * 0.8 - 0.5, 1.6, -2.9, 1, 3.5, 0.35).cloth(c[1], 0).turn(0, 0, s * -9).hang(0.3f);
        }
        p.box(Limb.CHEST, -0.5, 0.7, -3.25, 1, 1, 0.6).cloth(mul(c[1], 1.15f), 0);
    }

    /** The jacket of a suit: padded shoulders, notched lapels over the shirt and tie, two buttons, a folded handkerchief, vents behind. */
    private static void suitJacket(Paint p, int[] c) {
        closed(p, 5.5, 0.82);
        Box[] b = over(p, c[0], 0.82, 12.8, 0.4, 0);
        gap(b[0], 0, 12, 6, 1);
        gap(b[1], 4, b[1].ph, 0.5, 3);
        b[0].rect(FRONT, 10, 11, 10, 15, mul(c[0], 0.66f));
        b[1].rect(FRONT, 10, 0, 10, 3, mul(c[0], 0.66f));
        for (int s = 0; s < 2; s++) b[1].rect(BACK, s == 0 ? 5 : 14, 3, s == 0 ? 5 : 14, 9, mul(c[0], 0.6f));
        suitSleeves(p, c[0], mul(c[0], 0.5f));
        lapel(p, mul(c[0], 1.15f), 2, 2.5, 6, -3.25, mul(c[0], 0.68f));
        for (int i = 0; i < 2; i++) p.box(i == 0 ? Limb.CHEST : Limb.HIPS, 0, 6.5 + i * 2, -3.15, 0.65, 0.65, 0.45).fill(mul(c[0], 0.5f)).small();
        for (int s = -1; s <= 1; s += 2) p.box(Limb.HIPS, s * 3 - 1.25, 10, -3.2, 2.5, 1, 0.4).cloth(mul(c[0], 1.2f), 0);
        p.box(Limb.CHEST, 2, 3, -3.02, 2, 0.5, 0.3).fill(mul(c[0], 1.25f)).small();
        p.box(Limb.CHEST, 2.5, 2.2, -3.1, 1, 1, 0.3).fill(c[1]).small();
    }

    private static void suitSleeves(Paint p, int rgb, int button) {
        longSleeves(p, rgb, 0.62, 0.5, PLAIN);
        cuffs(p, mul(rgb, 1.05f), 0.8, -1);
        for (int q = 0; q < 2; q++) for (int i = 0; i < 2; i++) p.box(FORE[q], q == 0 ? -3.05 : 2.55, 7.35, 0.2 + i * 0.9, 0.5, 0.5, 0.5).fill(button).small();
        for (int i = 0; i < 2; i++) p.box(UPPER[i], i == 0 ? -2.75 : -1.35, -2.75, -2.75, 4.1, 0.9, 5.5).cloth(mul(rgb, 1.08f), 0);
    }

    /** Lapped right across with two rows of buttons, broad peaked lapels, straight at the hem. */
    private static void doubleJacket(Paint p, int[] c) {
        closed(p, 4.5, 0.82);
        Box[] b = over(p, c[0], 0.82, 13, 0.4, 0);
        gap(b[0], 0, 10, 6, 1);
        for (int j = 3; j < b[1].ph; j++) b[1].px(BACK, 9, j, mul(c[0], 0.6f));
        suitSleeves(p, c[0], c[1]);
        p.box(Limb.CHEST, -2.5, 5.2, -3.12, 5.5, 2.9, 0.45).cloth(c[0], 0).rect(FRONT, 0, 0, 0, 5, mul(c[0], 0.68f));
        p.box(Limb.HIPS, -2.5, 7.9, -3.22, 5.5, 5.1, 0.45).cloth(c[0], 0.2).rect(FRONT, 0, 0, 0, 9, mul(c[0], 0.68f));
        lapel(p, mul(c[0], 1.15f), 2.5, 2.5, 5.2, -3.35, mul(c[0], 0.68f));
        for (int s = -1; s <= 1; s += 2) {
            p.box(Limb.CHEST, s * 3.1 - 0.6, 1.2, -3.6, 1.2, 1.2, 0.4).cloth(mul(c[0], 1.22f), 0).turn(0, 0, s * 45);
            for (int i = 0; i < 3; i++) p.box(i == 0 ? Limb.CHEST : Limb.HIPS, s * 1.5 - 0.4, 6.3 + i * 2, -3.5, 0.8, 0.8, 0.45).fill(c[1]).px(FRONT, 0, 0, mul(c[1], 1.4f)).small();
            p.box(Limb.HIPS, s * 3.6 - 1, 10, -3.3, 2, 1, 0.4).cloth(mul(c[0], 1.2f), 0);
        }
    }

    /** Shorter, close at the waist, a peplum below it, one button, its edges bound. */
    private static void fittedJacket(Paint p, int[] c) {
        closed(p, 5, 0.78);
        Box[] b = over(p, c[0], 0.78, 10.6, 0.3, 0);
        gap(b[0], 0, 12, 6, 1);
        gap(b[1], 1, b[1].ph, 0.6, 3.4);
        for (int s = 0; s < 2; s++) for (int j = 4; j < 16; j++) b[0].px(FRONT, s == 0 ? 4 : 14, j, mul(c[0], 0.78f)).px(BACK, s == 0 ? 5 : 13, j, mul(c[0], 0.78f));
        longSleeves(p, c[0], 0.58, 0.4, PLAIN);
        cuffs(p, c[1], 0.74, BRASS);
        lapel(p, mul(c[0], 1.14f), 2, 2.4, 5.8, -3.2, c[1]);
        drape(p, c[0], 0.9, 10.2, 12.7, 12, 6, 1.3, true, PLAIN, q -> q.band(q.ph - 1, c[1]));
        p.box(Limb.CHEST, -0.5, 6, -3.15, 1, 1, 0.5).fill(BRASS).px(FRONT, 0, 0, mul(BRASS, 1.35f)).small();
        for (int s = -1; s <= 1; s += 2) p.box(Limb.HIPS, s * 3 - 1, 9.3, -3.1, 2, 0.5, 0.4).cloth(c[1], 0).small();
        p.box(Limb.CHEST, 2.5, 2.5, -3.1, 1, 1, 0.35).fill(0xD9C9A0).px(FRONT, 1, 1, 0xB08A42).small();
    }

    /** Thick wool: ribs all over, a deep V, big horn buttons, ribbed hem and cuffs turned back, pockets pulled out of shape. */
    private static void cardigan(Paint p, int[] c) {
        closed(p, 5.5, 0.86);
        Box[] b = over(p, c[0], 0.86, 12.2, 0, 0);
        for (Box q : b) weave(q, knit());
        gap(b[0], 0, 12, 6, 1);
        longSleeves(p, c[0], 0.7, 0, knit());
        pair(p, FORE, 0.98, 6.6, 8.5, q -> weave(q.cloth(mul(c[0], 0.86f), 0), knit()).band(0, mul(c[0], 1.12f)));
        weave(p.shell(Limb.HIPS, 1.14, 11.4, 12.9).cloth(mul(c[0], 0.86f), 0), knit());
        vee(p, mul(c[0], 1.14f), 2.75, 6, 1.5, -3.25, PLAIN);
        for (int s = -1; s <= 1; s += 2) weave(p.box(Limb.HIPS, s * 2.9 - 1.5, 8.6, -3.35, 3, 2.5, 0.5).cloth(mul(c[0], 1.04f), 0), knit()).rect(FRONT, 0, 0, 5, 0, mul(c[0], 1.25f)).rect(FRONT, 0, 1, 5, 1, mul(c[0], 0.66f));
        p.box(Limb.CHEST, -3, -0.35, 2.5, 6, 1.5, 0.6).cloth(mul(c[0], 1.1f), 0);
        p.box(Limb.CHEST, -0.75, 6, -3.3, 1.5, 2.1, 0.45).cloth(mul(c[0], 1.14f), 0);
        p.box(Limb.HIPS, -0.75, 8, -3.35, 1.5, 4.9, 0.45).cloth(mul(c[0], 1.14f), 0);
        for (int i = 0; i < 4; i++) p.box(i == 0 ? Limb.CHEST : Limb.HIPS, -0.5, 6.4 + i * 1.7, -3.65, 1, 1, 0.4).fill(c[1]).px(FRONT, 0, 0, mul(c[1], 1.5f)).small();
    }

    private static void suitTrousers(Paint p, int[] c) {
        legs(p, c[0], 0.24, 0.26, 11, 0.4, true, PLAIN);
        trouserPockets(p, c[0]);
        belt(p, 0x2A2422, 0xB8B4A8);
    }

    /** Close to the knee, a waistband, seams that shape it, a slit behind, tights under it. */
    private static void pencilSkirt(Paint p, int[] c) {
        p.wrap(Area.BODY, UNDER, 18, 23, c[0]);
        int tights = mix(p.flesh, 0x2A262C, 0.6f);
        for (Area a : LEGS) p.wrap(a, UNDER, 0, 21, tights);
        p.shell(Limb.HIPS, 0.4, 9, 11.4).cloth(c[0], 0.2).band(1, mul(c[0], 0.72f));
        drape(p, c[0], 0.42, 11, 17.5, 2.2, 3, 0, true, PLAIN, b -> {
            b.band(b.ph - 2, mul(c[0], 0.8f));
            if (b.limb != Limb.SKIRT_SIDE) for (int j = 0; j < b.ph; j++) b.px(b.limb == Limb.SKIRT_FRONT ? FRONT : BACK, 0, j, mul(c[0], 0.82f));
        });
        p.box(Limb.SKIRT_BACK, -0.25, 14.5, 2.3, 0.5, 3, 0.5).fill(mul(c[0], 0.5f)).turn(2.4f, 0, 0).small();
        p.box(Limb.HIPS, -0.25, 9.3, 2.2, 0.5, 2, 0.4).fill(mul(c[0], 0.66f)).small();
        p.box(Limb.HIPS, 2.5, 9, -2.6, 1, 1, 0.4).fill(BRASS).small();
    }

    /** A shoe: a shaped toe, the body of it, a welt, a heel. */
    private static void shoe(Paint p, int rgb, int sole, double high, double toe, double heel) {
        for (Area a : LEGS) p.wrap(a, UNDER, 21, 23, rgb);
        for (Limb l : SHINS) {
            p.box(l, -2.2, 12 - high, -1.7, 4.4, high - 0.3, 3.95).cloth(rgb, 0.2);
            p.box(l, -2.1, 10.7, -1.6 - toe, 4.2, 1, toe + 0.1).cloth(mul(rgb, 1.1f), 0);
            p.box(l, -2.3, 11.55, -1.75 - toe, 4.6, 0.48, toe + 4.2).fill(sole);
            if (heel > 0) p.box(l, -2.3, 11.5, 0.9, 4.6, 0.53, 1.55).fill(mul(sole, 0.75f));
        }
    }

    /** Laces across a shoe's top, each its own, and a bow. */
    private static void laces(Paint p, int rgb, double y, int rows, double z) {
        for (Limb l : SHINS) for (int i = 0; i < rows; i++) p.box(l, -1, y + i * 0.6, z - i * 0.5, 2, 0.35, 0.5).fill(rgb).small();
    }

    private static void oxfords(Paint p, int[] c) {
        shoe(p, c[0], mul(c[0], 0.42f), 1.8, 1.9, 1);
        for (Limb l : SHINS) p.box(l, -2.15, 10.6, -3.55, 4.3, 1, 1).fill(mul(c[0], 1.35f)).small(); // (the cap of the toe)
        laces(p, mul(c[0], 0.5f), 10.1, 2, -1.95);
    }

    private static void pumps(Paint p, int[] c) {
        for (Area a : LEGS) p.wrap(a, UNDER, 22, 23, c[0]);
        for (Limb l : SHINS) {
            p.box(l, -2.1, 10.9, -3, 4.2, 0.8, 1.5).cloth(c[0], 0);
            for (int s = -1; s <= 1; s += 2) p.box(l, s < 0 ? -2.2 : 1.85, 11, -1.9, 0.35, 0.75, 4.1).cloth(c[0], 0);
            p.box(l, -2.15, 10.2, 1.75, 4.3, 1.4, 0.5).cloth(c[0], 0);
            p.box(l, -2.1, 11.65, -3, 4.2, 0.38, 3.1).fill(mul(c[0], 0.5f));
            p.box(l, -1, 11.3, 0.9, 2, 0.72, 1.3).fill(mul(c[0], 0.7f));
            p.box(l, -0.5, 10.7, -2.9, 1, 0.3, 1).fill(c[1]).small();
        }
    }

    // ---- the clinic and the lab ----

    /** To the knee and open down the front: lapels, pens in the breast pocket, big patch pockets, a half belt behind, its skirts swinging with the legs. */
    private static void labCoat(Paint p, int[] c) {
        Box[] b = over(p, c[0], 0.88, 11.6, 0.5, 5);
        gap(b[0], 0, 8, 6, 2.5);
        longSleeves(p, c[0], 0.66, 0.5, PLAIN);
        cuffs(p, mul(c[0], 1.02f), 0.82, mul(c[0], 0.6f));
        lapel(p, mul(c[0], 1.04f), 2, 2, 5.4, -3.3, mul(c[0], 0.74f));
        drape(p, c[0], 1, 11.2, 18.6, 6, 6, 1.25, true, PLAIN, q -> q.band(q.ph - 2, mul(c[0], 0.82f)));
        for (int s = -1; s <= 1; s += 2) {
            p.box(Limb.CHEST, s * 1.5 - 0.25, 4.5, -3.06, 0.5, 3.6, 0.35).fill(mul(c[0], 0.84f));
            p.box(Limb.HIPS, s * 1.5 - 0.25, 7.9, -3.16, 0.5, 3.6, 0.35).fill(mul(c[0], 0.84f));
            pocket(p, Limb.HIPS, c[0], s * 3.3 - 1.25, 9, -3.4, 2.5, 2.5, false);
        }
        pocket(p, Limb.CHEST, c[0], 2, 3, -3.2, 2, 2, false);
        p.box(Limb.CHEST, 2.5, 2, -3.1, 0.5, 1.2, 0.3).fill(c[1]).small();
        p.box(Limb.CHEST, 3.25, 2.3, -3.1, 0.5, 1, 0.3).fill(0x2A2B31).small();
        p.box(Limb.CHEST, -3.75, 3.3, -3.15, 2, 1, 0.3).fill(0xF4F6F7).rect(FRONT, 0, 0, 3, 0, c[1]).small();
        p.box(Limb.HIPS, -3, 8, 2.95, 6, 1, 0.35).cloth(mul(c[0], 1.02f), 0).px(BACK, 1, 1, mul(c[0], 0.55f)).px(BACK, 10, 1, mul(c[0], 0.55f));
    }

    /** To the hip, done up at the shoulder and down one side, a stand collar piped in colour. */
    private static void clinicJacket(Paint p, int[] c) {
        closed(p, 0, 0.86);
        over(p, c[0], 0.86, 12.9, 0.4, 0);
        longSleeves(p, c[0], 0.64, 0.4, PLAIN);
        pair(p, FORE, 0.8, 7.2, 8.4, b -> b.cloth(c[0], 0).band(0, c[1]));
        for (int s = -1; s <= 1; s += 2) p.box(Limb.CHEST, s * 1.5 - 1.5, -0.3, -3.2, 3, 1.3, 0.5).cloth(mul(c[0], 1.03f), 0).rect(FRONT, 0, 0, 5, 0, c[1]);
        p.box(Limb.CHEST, -3, -0.3, 2.6, 6, 1.5, 0.5).cloth(c[0], 0);
        p.box(Limb.CHEST, -2.5, 1, -3.1, 0.5, 7.1, 0.35).fill(c[1]);
        p.box(Limb.HIPS, -2.5, 7.9, -3.2, 0.5, 5, 0.35).fill(c[1]);
        for (int i = 0; i < 5; i++) p.box(i < 3 ? Limb.CHEST : Limb.HIPS, -1.7, 1.5 + i * 2.2, i < 3 ? -3.1 : -3.2, 0.7, 0.7, 0.4).fill(mul(c[0], 0.68f)).small();
        for (int s = -1; s <= 1; s += 2) pocket(p, Limb.HIPS, c[0], s * 2.9 - 1.25, 9.6, -3.3, 2.5, 2.5, false);
        pocket(p, Limb.CHEST, c[0], 1.5, 3, -3.15, 2, 2, false);
        p.box(Limb.CHEST, 2, 2, -3.1, 0.5, 1.2, 0.3).fill(c[1]).small();
        p.box(Limb.HIPS, -3, 8, 2.95, 6, 1, 0.35).cloth(mul(c[0], 1.02f), 0);
    }

    private static void stethoscope(Paint p, double z) {
        int dark = 0x2A2C33;
        p.box(Limb.CHEST, -3, 0, 2.5, 6, 0.5, 0.55).fill(dark);
        p.box(Limb.CHEST, -3, 0, z, 0.5, 5, 0.45).fill(dark).turn(0, 0, -7);
        p.box(Limb.CHEST, 2.5, 0, z, 0.5, 4, 0.45).fill(dark).turn(0, 0, 11);
        p.box(Limb.CHEST, -2.9, 4.9, z - 0.15, 1.5, 1.5, 0.5).fill(STEEL).px(FRONT, 0, 0, 0xEEF1F4);
        p.box(Limb.CHEST, 1.3, 4, z, 0.5, 1, 0.35).fill(STEEL).small();
    }

    /** A loose top cut in a V with a band round it, a pocket with pens, slits at the sides, and a stethoscope round the neck. */
    private static void scrubs(Paint p, int[] c) {
        Box[] b = body(p, c[0], 0.8, 12.9, 0.6);
        gap(b[0], 0, 6, 4, 1);
        for (int y = 0; y < 6; y++) for (int x = 0; x < 16; x++) if (Math.abs(x - 7.5) < 4.5 - y * 0.7) p.px(Area.BODY, UNDER, FRONT, x, y, mul(p.flesh, 0.95f));
        shortSleeves(p, c[0], 0.5, 2.3, c[1], PLAIN);
        vee(p, c[1], 1.9, 3.2, 1, -2.6, PLAIN);
        for (int s = -1; s <= 1; s += 2) {
            pocket(p, Limb.HIPS, c[0], s * 2.5 - 1.25, 9.6, -3.05, 2.5, 2.5, false);
            p.box(Limb.HIPS, s < 0 ? -5 : 4.6, 11, -0.25, 0.4, 2, 0.5).fill(mul(c[0], 0.55f)).small();
        }
        p.box(Limb.CHEST, -2.6, -0.2, 2.1, 5.2, 1, 0.5).cloth(c[1], 0);
        pocket(p, Limb.CHEST, c[0], 1.5, 3, -2.6, 2, 2, false);
        p.box(Limb.CHEST, 2, 2, -2.62, 0.5, 1.2, 0.3).fill(WHITE).small();
        stethoscope(p, -2.95);
    }

    /** Buttoned aslant from the shoulder, its collar and the turn of its sleeves another colour, a watch pinned on upside down. */
    private static void nurseTunic(Paint p, int[] c) {
        body(p, c[0], 0.8, 13, 0.3);
        shortSleeves(p, c[0], 0.5, 2.3, -1, PLAIN);
        pair(p, UPPER, 0.66, 1.4, 2.5, b -> b.cloth(c[1], 0));
        for (int s = -1; s <= 1; s += 2) {
            p.box(Limb.CHEST, s * 1.5 - 1, -0.15, -2.72, 2, 2, 0.45).cloth(c[1], 0).turn(0, 0, s * 22);
            pocket(p, Limb.HIPS, c[0], s * 2.6 - 1.25, 9.8, -3.05, 2.5, 2.5, false);
            p.box(Limb.HIPS, s * 2.6 - 1.25, 9.6, -3.15, 2.5, 0.5, 0.35).fill(c[1]).small();
        }
        p.box(Limb.CHEST, -2.6, -0.3, 2.1, 5.2, 1.5, 0.5).cloth(c[1], 0);
        for (int i = 0; i < 5; i++) p.box(i < 4 ? Limb.CHEST : Limb.HIPS, 0.4 - i * 0.55, 1.5 + i * 1.8, i < 4 ? -2.65 : -3.05, 0.6, 0.6, 0.4).fill(c[1]).small();
        p.box(Limb.HIPS, -4.9, 8.2, -2.95, 9.8, 0.5, 5.9).fill(mul(c[0], 0.86f));
        p.box(Limb.CHEST, 2.2, 3, -2.7, 1, 0.5, 0.35).fill(STEEL).small();
        p.box(Limb.CHEST, 2.2, 3.5, -2.75, 1, 1.2, 0.35).fill(0xF4F4F0).px(FRONT, 0, 1, 0x3A3C42).small();
    }

    private static void scrubTrousers(Paint p, int[] c) {
        legs(p, c[0], 0.4, 0.42, 11, 0.5, false, PLAIN);
        for (Limb l : THIGHS) p.box(l, l == Limb.THIGH_R ? -2.65 : 2.2, 2.4, -1.5, 0.45, 2.5, 3).cloth(mul(c[0], 1.07f), 0).small();
        for (int s = -1; s <= 1; s += 2) p.box(Limb.HIPS, s * 0.5 - 0.25, 9.6, -2.6, 0.5, 2, 0.3).fill(WHITE).turn(0, 0, s * -10).small();
    }

    // ---- kitchens and counters ----

    /** Double-breasted, two rows of buttons, a stand collar with a neckerchief in it, its edges piped, cuffs turned back. */
    private static void chefJacket(Paint p, int[] c) {
        body(p, c[0], 0.8, 12.8, 0.5);
        longSleeves(p, c[0], 0.34, 0.5, PLAIN);
        pair(p, FORE, 0.6, 6.4, 8.3, b -> b.cloth(mul(c[0], 1.03f), 0).band(0, c[1]));
        p.box(Limb.CHEST, -2.75, 0.8, -2.68, 5.5, 7.3, 0.45).cloth(mul(c[0], 1.03f), 0).rect(FRONT, 0, 0, 0, 15, c[1]);
        p.box(Limb.HIPS, -2.75, 7.9, -3.05, 5.5, 4.9, 0.5).cloth(mul(c[0], 1.03f), 0).rect(FRONT, 0, 0, 0, 9, c[1]);
        for (int i = 0; i < 5; i++) for (int s = -1; s <= 1; s += 2) {
            boolean hip = i > 2;
            p.box(hip ? Limb.HIPS : Limb.CHEST, s * 1.5 - 0.5, 1.7 + i * 2.2, hip ? -3.3 : -2.9, 1, 1, 0.4).fill(c[1]).px(FRONT, 0, 0, mul(c[1], 1.5f)).small();
        }
        chefCollar(p, c);
        p.box(UPPER[1], 2.2, 0.3, -1.2, 0.5, 2, 2.5).cloth(mul(c[0], 1.03f), 0).small();
        for (int i = 0; i < 2; i++) p.box(UPPER[1], 2.35, -0.5, -0.9 + i, 0.5, 1.5, 0.5).fill(i == 0 ? c[1] : STEEL).small();
    }

    private static void chefCollar(Paint p, int[] c) {
        int scarf = c[c.length - 1];
        p.box(Limb.CHEST, -2.7, -0.3, 2.1, 5.4, 1.5, 0.55).cloth(c[0], 0);
        for (int s = -1; s <= 1; s += 2) {
            p.box(Limb.CHEST, s * 1.6 - 1.25, -0.3, -2.85, 2.5, 1.3, 0.5).cloth(mul(c[0], 1.04f), 0);
            p.box(Limb.CHEST, s * 0.5 - 0.5, 1, -3, 1, 1.5, 0.4).cloth(scarf, 0).turn(0, 0, s * -20);
        }
        p.box(Limb.CHEST, -0.75, 0.1, -3.1, 1.5, 1, 0.5).cloth(mul(scarf, 1.15f), 0);
    }

    /** One row of studs down the side, short sleeves with a turned edge, a panel of mesh down the back. */
    private static void chefShort(Paint p, int[] c) {
        Box[] b = body(p, c[0], 0.8, 12.8, 0.4);
        for (Box q : b) q.rect(BACK, 6, 0, 11, 15, mul(c[0], 0.86f));
        shortSleeves(p, c[0], 0.52, 2.6, -1, PLAIN);
        pair(p, UPPER, 0.68, 1.6, 2.7, q -> q.cloth(c[1], 0));
        p.box(Limb.CHEST, 1, 0.8, -2.68, 0.5, 7.3, 0.35).fill(c[1]);
        p.box(Limb.HIPS, 1, 7.9, -3.05, 0.5, 4.9, 0.35).fill(c[1]);
        for (int i = 0; i < 5; i++) p.box(i < 3 ? Limb.CHEST : Limb.HIPS, 1.75, 1.6 + i * 2.2, i < 3 ? -2.75 : -3.1, 0.7, 0.7, 0.4).fill(STEEL).small();
        chefCollar(p, c);
        pocket(p, Limb.CHEST, c[0], -3, 3.2, -2.6, 2, 2, false);
        p.box(Limb.CHEST, -2.5, 2.4, -2.62, 0.5, 1, 0.3).fill(c[1]).small();
    }

    private static void chefTrousers(Paint p, int[] c) {
        boolean plain = c[0] == c[1];
        legs(p, c[0], 0.42, 0.42, 11, plain ? 0.5 : 0, false, plain ? PLAIN : check(c[1]));
        trouserPockets(p, c[0]);
        p.shell(Limb.HIPS, 0.42, 9.1, 10).cloth(mul(c[0], 0.85f), 0);
    }

    /** A tall pleated hat, full at the top, in its stiff band. */
    private static void chefHat(Paint p, int[] c) {
        press(p, -5.8);
        p.shell(Limb.HEAD, 1.1, -8.4, -5.6).cloth(c[0], 0);
        Weave pleats = (f, i, j, was) -> mul(was, i / 2 % 2 == 0 ? 0.88f : 1.02f);
        weave(p.box(Limb.HEAD, -5.5, -11.3, -5.5, 11, 3, 11).cloth(c[0], 0), pleats);
        weave(p.box(Limb.HEAD, -5, -12.3, -4, 9, 1.2, 9).cloth(mul(c[0], 1.02f), 0), pleats);
        weave(p.box(Limb.HEAD, -3, -13, -4.5, 6, 1, 6).cloth(mul(c[0], 1.03f), 0), pleats);
        weave(p.box(Limb.HEAD, 2.5, -12, -3, 3.5, 2, 6).cloth(mul(c[0], 0.96f), 0), pleats);
    }

    /** A flat round cap with a stiff side and a coloured edge. */
    private static void cookCap(Paint p, int[] c) {
        press(p, -6);
        p.shell(Limb.HEAD, 1.15, -8.9, -5.9).cloth(c[0], 0).rect(FRONT, 0, 4, 20, 5, c[1]).rect(RIGHT, 0, 4, 20, 5, c[1]).rect(LEFT, 0, 4, 20, 5, c[1]).rect(BACK, 0, 4, 20, 5, c[1]);
        p.box(Limb.HEAD, -4.5, -9.4, -4.5, 9, 0.7, 9).cloth(mul(c[0], 1.05f), 0);
        p.box(Limb.HEAD, -0.5, -6.9, 5, 1, 1, 0.5).fill(mul(c[0], 0.7f)).small();
        for (int s = -1; s <= 1; s += 2) p.box(Limb.HEAD, s < 0 ? -5.25 : 4.8, -8, -1, 0.5, 1, 2).fill(mul(c[0], 0.82f)).small();
    }

    /** A scarf over the crown, folded at the brow, its knot and two ends behind. */
    private static void bandana(Paint p, int[] c) {
        press(p, -6.2);
        Weave dots = (f, i, j, was) -> i / 2 % 3 == 1 && j / 2 % 2 == 1 ? c[1] : was;
        weave(p.shell(Limb.HEAD, 1.15, -8.8, -5.9).cloth(c[0], 0), dots);
        p.box(Limb.HEAD, -4, -9.5, -4, 8, 0.9, 8.5).cloth(mul(c[0], 1.05f), 0);
        p.shell(Limb.HEAD, 1.28, -6.9, -5.8).cloth(mul(c[0], 1.12f), 0);
        p.box(Limb.HEAD, -1, -6.5, 5.1, 2, 1.5, 1).cloth(mul(c[0], 1.15f), 0);
        for (int s = -1; s <= 1; s += 2) weave(p.box(Limb.HEAD, s * 0.9 - 0.75, -5.5, 5, 1.5, 3.5, 0.5).cloth(c[0], 0), dots).turn(8, 0, s * -16).hang(0.4f);
    }

    /** Heavy cotton: a thick ribbed neck, sleeves pushed up on the shoulder, a printed bowl on the back and a little one in front. */
    private static void ramenTee(Paint p, int[] c) {
        Box[] b = body(p, c[0], 0.8, 12.7, 0.6);
        shortSleeves(p, c[0], 0.5, 1.9, -1, PLAIN);
        pair(p, UPPER, 0.68, 0.9, 1.9, q -> q.cloth(mul(c[0], 1.14f), 0));
        neckBand(p, mul(c[0], 1.18f));
        // the bowl: steam, its rim, its foot
        String[] bowl = {"..x.x..", ".x.x...", ".......", "xxxxxxx", "xxxxxxx", ".xxxxx."};
        for (int j = 0; j < 12; j++) for (int i = 0; i < 14; i++) if (bowl[j / 2].charAt(i / 2) == 'x') b[0].px(BACK, 2 + i, 2 + j, c[1]);
        b[0].rect(FRONT, 11, 5, 15, 6, c[1]).rect(FRONT, 12, 7, 14, 7, c[1]).px(FRONT, 12, 3, c[1]).px(FRONT, 14, 3, c[1]);
        p.shell(Limb.HIPS, 0.86, 12, 12.9).cloth(mul(c[0], 1.06f), 0);
    }

    private static void neckBand(Paint p, int rgb) {
        p.box(Limb.CHEST, -2.5, -0.2, -2.62, 5, 1, 0.45).cloth(rgb, 0);
        p.box(Limb.CHEST, -2.5, -0.2, 2.15, 5, 1, 0.45).cloth(rgb, 0);
    }

    /** Crossed in front and tied at the side, loose sleeves to the elbow, its neck edged, a pair of bars across the back. */
    private static void cookWrap(Paint p, int[] c) {
        Box[] b = body(p, c[0], 0.8, 13, 0.5);
        b[0].rect(BACK, 4, 4, 13, 5, c[1]).rect(BACK, 4, 8, 13, 9, c[1]);
        p.sleeves(UNDER, 12, c[0]);
        pair(p, UPPER, 0.6, -2.3, 4, q -> q.cloth(c[0], 0.4).taper(1.1f, 1.15f));
        pair(p, UPPER, 0.95, 3, 4.2, q -> q.cloth(c[1], 0));
        wrapFront(p, c[1], c[1], -2.65, 8);
        p.shell(Limb.HIPS, 0.9, 8.6, 9.5).cloth(c[1], 0);
        knot(p, c[1], -2.5, 9, -3.3);
    }

    /** The neck of anything wrapped over, its left side on top: a band down each edge, meeting low on the right, and behind the neck. */
    private static void wrapFront(Paint p, int band, int inner, double z, double low) {
        p.box(Limb.CHEST, -3.2, -0.2, z, 1.5, 5, 0.4).cloth(mul(inner, 0.88f), 0).turn(0, 0, -34);
        Box b = p.box(Limb.CHEST, 1.7, -0.3, z - 0.15, 1.5, Math.hypot(4.8, low) - 0.4, 0.45).cloth(band, 0).turn(0, 0, (float) Math.toDegrees(Math.atan2(4.6, low)));
        b.rect(FRONT, 0, 0, 0, b.ph, mul(band, 0.74f));
        p.box(Limb.CHEST, -3, -0.35, -z - 0.5, 6, 1.5, 0.5).cloth(band, 0);
    }

    /** A flat knot with its two ends. */
    private static void knot(Paint p, int rgb, double x, double y, double z) {
        for (int s = -1; s <= 1; s += 2) p.box(Limb.HIPS, x + s * 0.5 - 0.5, y + 0.4, z, 1, 2.8, 0.35).cloth(rgb, 0).turn(0, 0, s * -14).hang(0.4f);
        p.box(Limb.HIPS, x - 0.75, y - 0.5, z - 0.2, 1.5, 1.3, 0.6).cloth(mul(rgb, 1.2f), 0);
    }

    /** A towel twisted into a rope round the head, tied at one side of the brow with the ends up. */
    private static void towelBand(Paint p, int[] c) {
        for (int f = 0; f < 4; f++) for (int i = 0; i < 5; i++) {
            double a = -5.5 + i * 2.2, up = i % 2 * 0.3;
            boolean wide = f == FRONT || f == BACK;
            int rgb = mul(c[0], i % 2 == 1 ? 0.9f : 1);
            (wide ? p.box(Limb.HEAD, a, -7.5 + up, f == FRONT ? -5.9 : 4.9, 2.2, 1.5, 1) : p.box(Limb.HEAD, f == RIGHT ? -5.9 : 4.9, -7.5 + up, a, 1, 1.5, 2.2)).cloth(rgb, 0).rect(f, 1, 1, 2, 2, c[1]).rect(f, 2, 0, 3, 0, c[1]);
        }
        p.box(Limb.HEAD, 1, -8, -6.6, 2, 2, 1.3).cloth(mul(c[0], 1.03f), 0).rect(FRONT, 1, 1, 2, 2, mul(c[0], 0.78f));
        for (int s = -1; s <= 1; s += 2) p.box(Limb.HEAD, 2 + s * 1.4 - 0.75, -9.5, -6.3, 1.5, 2, 0.7).cloth(c[0], 0).turn(0, 0, s * 30).rect(FRONT, 0, 0, 2, 0, c[1]);
    }

    /** From the waist to below the knee: a folded top, strings tied in front, a stripe along the hem, a cloth tucked in. */
    private static void waistApron(Paint p, int[] c) {
        apronTop(p, c[0], mul(c[0], 1.18f), 1.05);
        front(p, c[0], 1, 10.8, 18.8, 4, b -> b.rect(outside(b), 0, b.ph - 4, 20, b.ph - 3, c[1]));
        bow(p, c[0], -3.4, 9.1, false);
        p.box(Limb.HIPS, 2.3, 9.2, -3.5, 1.5, 3, 0.5).cloth(WHITE, 0).rect(FRONT, 0, 4, 3, 4, 0x5B7CA8).hang(0.4f);
    }

    private static int outside(Box b) {
        return b.limb == Limb.SKIRT_FRONT ? FRONT : b.limb == Limb.SKIRT_BACK ? BACK : b.x < 0 ? RIGHT : LEFT;
    }

    private static void apronTop(Paint p, int rgb, int band, double out) {
        for (int f : new int[] {RIGHT, FRONT, LEFT}) p.rect(Area.BODY, OVER, f, f == RIGHT ? 3 : 0, 17, f == LEFT ? 4 : Area.BODY.across(f) - 1, 23, rgb);
        p.shell(Limb.HIPS, 0.95, 8.7, 11.2).cloth(rgb, 0).open(BACK);
        p.shell(Limb.HIPS, out, 8.6, 9.5).cloth(band, 0);
    }

    /** To the middle of the thigh, pockets in three, a pad and pen in one of them, strings behind. */
    private static void shortApron(Paint p, int[] c) {
        Weave d = c.length > 2 ? stripes(3, c[1], 0.85f) : PLAIN;
        apronTop(p, c[0], mul(c[0], 0.8f), 1.05);
        front(p, c[0], 1, 10.8, 14.6, 5, b -> weave(b, d).rect(outside(b), 0, b.ph - 1, 20, b.ph - 1, c[1]));
        for (int i = -1; i <= 1; i++) pocket(p, Limb.HIPS, c[0], i * 2.6 - 1.25, 9.8, -3.35, 2.5, 2, false);
        p.box(Limb.HIPS, -3.3, 8.9, -3.3, 1.5, 1.5, 0.35).fill(0xF2F0EA).rect(FRONT, 0, 0, 2, 0, c[1]).small();
        p.box(Limb.HIPS, 2.3, 8.7, -3.3, 0.5, 1.5, 0.35).fill(0x2A2B31).small();
        p.box(Limb.HIPS, 3, 8.9, -3.3, 0.5, 1.5, 0.35).fill(0xA83A32).small();
        bow(p, c[0], 3.1, 9, true);
    }

    /** An apron's skirt: in front and a little round the sides. */
    private static void front(Paint p, int rgb, double out, double y0, double y1, double flare, java.util.function.Consumer<Box> hem) {
        double w = (8 + 2 * out) / 4, tall = y1 - y0;
        for (int i = 0; i < 4; i++) {
            double x = -4 - out + i * w, mid = x + w / 2;
            Box b = p.box(Limb.SKIRT_FRONT, x, y0, -2 - out - (i % 2) * 0.12, w, tall, 0.45).cloth(rgb, 0.2).turn((float) -flare, 0, (float) (-mid * 0.7)).taper((float) (1.04 + tall * 0.012), 1);
            b.rect(FRONT, 0, b.ph - 1, 9, b.ph - 1, mul(rgb, 0.7f));
            hem.accept(b);
        }
        for (int s = -1; s <= 1; s += 2) hem.accept(p.box(Limb.SKIRT_SIDE, s < 0 ? -4 - out : 3.6 + out, y0, -1.9 - out, 0.4, tall - 0.3, 3).cloth(mul(rgb, 0.94f), 0.2).turn(0, 0, (float) (-s * flare * 0.7)).taper(1, 1.15f));
    }

    /** Strings tied in a bow with its ends hanging, in front or behind. */
    private static void bow(Paint p, int rgb, double z, double y, boolean back) {
        int lit = mul(rgb, 1.25f);
        for (int s = -1; s <= 1; s += 2) {
            p.box(Limb.HIPS, s * 1.1 - 0.75, y - 0.5, z, 1.5, 1, 0.5).cloth(lit, 0).px(back ? BACK : FRONT, 1, 1, mul(rgb, 0.6f));
            p.box(Limb.HIPS, s * 0.6 - 0.25, y + 0.3, z + 0.05, 0.5, 2.5, 0.3).fill(lit).turn(0, 0, s * -13).hang(0.5f);
        }
        p.box(Limb.HIPS, -0.5, y - 0.5, z - (back ? -0.2 : 0.2), 1, 1, 0.5).cloth(mul(rgb, 1.4f), 0);
    }

    /** An apron's bib, in front of whatever's under it. */
    private static Box bib(Paint p, int rgb, double half, double top) {
        p.rect(Area.BODY, OVER, FRONT, (int) (8 - half * 2), (int) (top * 2), (int) (7 + half * 2), 23, rgb);
        Box b = p.box(Limb.CHEST, -half, top, -3.15, half * 2, 8.1 - top, 0.5).cloth(rgb, 0.3);
        return b.rect(FRONT, 0, 0, b.pw, 1, mul(rgb, 1.2f));
    }

    /** Straps over the shoulders and down the back to the waist. cross: they cross behind. */
    private static void straps(Paint p, int rgb, double x, double wide, double top, boolean cross) {
        for (int s = -1; s <= 1; s += 2) {
            p.box(Limb.CHEST, s * x - wide / 2, -0.35, -3.1, wide, top + 0.9, 0.35).fill(rgb);
            p.box(Limb.CHEST, s * x - wide / 2, -0.4, -2.9, wide, 0.4, 5.9).fill(rgb);
            p.box(Limb.CHEST, s * x - wide / 2, -0.35, 2.7 + (s > 0 ? 0.12 : 0), wide, cross ? 9.6 : 8.4, 0.35).fill(mul(rgb, 0.95f)).turn(0, 0, cross ? s * 30 : 0);
        }
    }

    private static void badge(Paint p, double x, double y, double z, int line) {
        p.box(Limb.CHEST, x, y, z, 2, 1, 0.3).fill(0xF2F0EA).rect(FRONT, 0, 0, 3, 0, line).small();
    }

    /** A bib with a name badge, its edges bound, one wide pocket sewn down the middle, tied behind. */
    private static void shopApron(Paint p, int[] c) {
        Box b = bib(p, c[0], 3, 2);
        b.rect(FRONT, 0, 0, 0, b.ph, c[1]).rect(FRONT, b.pw - 1, 0, b.pw - 1, b.ph, c[1]).rect(FRONT, 0, 0, b.pw, 0, c[1]);
        straps(p, mul(c[0], 0.85f), 2.5, 1, 2, false);
        p.shell(Limb.HIPS, 0.95, 7.9, 11.2).cloth(c[0], 0).open(BACK);
        p.shell(Limb.HIPS, 1.02, 8.5, 9.5).cloth(mul(c[0], 0.8f), 0);
        front(p, c[0], 1, 10.8, 16.6, 5, q -> q.rect(outside(q), 0, q.ph - 2, 20, q.ph - 1, c[1]));
        p.box(Limb.HIPS, -3, 9.8, -3.4, 6, 2.5, 0.45).cloth(mul(c[0], 1.08f), 0).rect(FRONT, 0, 0, 12, 0, c[1]).rect(FRONT, 6, 1, 6, 4, mul(c[0], 0.7f));
        p.box(Limb.HIPS, 1, 9, -3.25, 0.5, 1.2, 0.3).fill(0xC23A34).small();
        badge(p, 0.5, 3.2, -3.35, mul(c[0], 1.5f));
        // a leaf sewn on the bib
        p.box(Limb.CHEST, -2, 3.2, -3.3, 1.5, 1.5, 0.3).fill(c[1]).hole(FRONT, 0, 0).hole(FRONT, 2, 2).px(FRONT, 1, 1, mul(c[1], 0.7f)).small();
        bow(p, c[0], 3.1, 9, true);
    }

    /** Heavy cloth on leather: straps that cross behind and buckle in front, brass rivets, a towel through its loop, pockets for pens. */
    private static void baristaApron(Paint p, int[] c) {
        Box b = bib(p, c[0], 3, 2.2);
        int stitch = mix(c[0], 0xE8D2A8, 0.5f);
        b.rect(FRONT, 1, 2, 1, b.ph, stitch).rect(FRONT, b.pw - 2, 2, b.pw - 2, b.ph, stitch);
        straps(p, c[1], 2.5, 1, 2.3, true);
        for (int s = -1; s <= 1; s += 2) {
            p.box(Limb.CHEST, s * 2.5 - 0.75, 2, -3.4, 1.5, 1, 0.4).fill(BRASS).px(FRONT, 1, 1, mul(c[1], 0.7f));
            p.box(Limb.HIPS, s * 3.1 - 0.25, 9.9, -3.55, 0.5, 0.5, 0.3).fill(BRASS).small();
        }
        p.shell(Limb.HIPS, 0.95, 7.9, 11.2).cloth(c[0], 0).open(BACK);
        p.shell(Limb.HIPS, 1.03, 8.5, 9.5).cloth(c[1], 0);
        front(p, c[0], 1, 10.8, 18, 4, q -> q.rect(outside(q), 0, q.ph - 2, 20, q.ph - 2, stitch));
        pocket(p, Limb.HIPS, c[0], -3.5, 9.8, -3.42, 3, 2.5, false);
        p.box(Limb.HIPS, -3.5, 9.7, -3.55, 3, 0.5, 0.3).fill(c[1]).small();
        p.box(Limb.CHEST, -1.5, 4, -3.38, 2.5, 2, 0.35).cloth(c[1], 0).rect(FRONT, 2, 0, 2, 3, mul(c[1], 0.7f));
        p.box(Limb.CHEST, -1, 3.1, -3.3, 0.5, 1.2, 0.3).fill(WHITE).small();
        p.box(Limb.CHEST, 0.2, 3.3, -3.3, 0.5, 1, 0.3).fill(0x2A2B31).small();
        p.box(Limb.HIPS, 1.8, 9.4, -3.6, 1.5, 3.5, 0.5).cloth(0xE4DED0, 0).rect(FRONT, 0, 5, 3, 5, c[1]).hang(0.4f);
        p.box(Limb.HIPS, 1.5, 9, -3.75, 2, 0.5, 0.4).fill(c[1]).small();
    }

    /** Worn over everything, with sleeves of its own: a square neck, elastic at the elbow, two pockets, tied twice behind. */
    private static void coverApron(Paint p, int[] c) {
        Weave d = c.length > 2 ? flowers(c[1], 0xE6D694) : PLAIN;
        closed(p, 2, 0.9);
        Box[] b = over(p, c[0], 0.9, 11.6, 0.3, 0);
        for (Box q : b) weave(q, d);
        gap(b[0], 0, 4, 6, 6);
        longSleeves(p, c[0], 0.7, 0.4, d);
        pair(p, FORE, 0.95, 4.6, 7.2, q -> weave(q.cloth(c[0], 0.3), d));
        pair(p, FORE, 0.8, 7.2, 8.2, q -> q.cloth(c[1], 0));
        p.box(Limb.CHEST, -2, 1.7, -3.15, 4, 0.7, 0.4).cloth(c[1], 0);
        for (int s = -1; s <= 1; s += 2) {
            p.box(Limb.CHEST, s * 1.9 - 0.3, -0.1, -3.15, 0.6, 2.4, 0.4).cloth(c[1], 0);
            weave(p.box(Limb.HIPS, s * 2.5 - 1.25, 9.3, -3.4, 2.5, 2.5, 0.45).cloth(mul(c[0], 1.05f), 0), d).rect(FRONT, 0, 0, 4, 0, c[1]);
        }
        drape(p, c[0], 1, 11.2, 17, 7, 6, 0, true, d, q -> q.band(q.ph - 1, c[1]));
        bow(p, c[1], 3.1, 8.9, true);
    }

    /** One broad cloth front and back to the knee, a halter round the neck, a big square mark printed on it, a wide tie with its ends in front. */
    private static void marketApron(Paint p, int[] c) {
        Box b = bib(p, c[0], 3.5, 1.3);
        b.rect(FRONT, 4, 4, 9, 5, c[1]).rect(FRONT, 4, 4, 5, 11, c[1]).rect(FRONT, 8, 4, 9, 11, c[1]).rect(FRONT, 4, 10, 9, 11, c[1]);
        straps(p, c[1], 2, 1, 1.4, false);
        p.shell(Limb.HIPS, 0.95, 7.9, 11.2).cloth(c[0], 0);
        p.shell(Limb.HIPS, 1.08, 8.5, 10).cloth(c[1], 0);
        front(p, c[0], 1, 10.8, 18.4, 4, q -> q.rect(outside(q), 0, q.ph - 4, 20, q.ph - 3, c[1]));
        knot(p, mul(c[1], 0.94f), 2, 9.2, -3.5);
        p.box(Limb.HIPS, -3.6, 9.6, -3.5, 1.5, 3, 0.5).cloth(WHITE, 0).rect(FRONT, 0, 4, 3, 4, c[0]).hang(0.4f);
    }

    /** A zipped tunic in white, broad stripes of the shop's two colours round the body and the sleeves, a coloured collar, a badge. */
    private static void konbini(Paint p, int[] c) {
        Box[] b = body(p, c[0], 0.8, 12.8, 0.3);
        for (int f : ROUND) {
            b[0].rect(f, 0, 7, 20, 10, c[1]).rect(f, 0, 11, 20, 12, c[2]);
            b[1].rect(f, 0, 7, 20, 8, c[1]);
            p.rect(Area.BODY, UNDER, f, 0, 7, Area.BODY.across(f) - 1, 10, c[1]);
        }
        shortSleeves(p, c[0], 0.52, 2.6, -1, PLAIN);
        pair(p, UPPER, 0.68, 1.6, 2.7, q -> q.cloth(c[1], 0).band(0, c[2]));
        for (int s = -1; s <= 1; s += 2) {
            p.box(Limb.CHEST, s * 1.5 - 1, -0.2, -2.75, 2, 2, 0.45).cloth(c[1], 0).turn(0, 0, s * 20);
            pocket(p, Limb.HIPS, c[0], s * 2.5 - 1.25, 9.3, -3.1, 2.5, 2, false);
            p.box(Limb.HIPS, s * 2.5 - 1.25, 9.2, -3.2, 2.5, 0.5, 0.3).fill(c[2]).small();
        }
        p.box(Limb.CHEST, -2.6, -0.3, 2.1, 5.2, 1.5, 0.55).cloth(c[1], 0);
        zip(p, mul(c[0], 0.7f), -2.6, -3, 1.2, 12.8);
        badge(p, 1.3, 2.1, -2.7, c[2]);
        p.box(Limb.CHEST, -3, 1.9, -2.68, 1.5, 1.5, 0.3).fill(c[2]).px(FRONT, 1, 1, c[1]).small();
    }

    private static void zip(Paint p, int rgb, double z, double low, double from, double to) {
        p.box(Limb.CHEST, -0.25, from, z, 0.5, 8.1 - from, 0.35).fill(rgb);
        p.box(Limb.HIPS, -0.25, 7.9, low, 0.5, to - 7.9, 0.35).fill(rgb);
        p.box(Limb.CHEST, -0.25, from, z - 0.2, 0.5, 1, 0.3).fill(STEEL).small();
    }

    /** Two halves of the shop's colours, a deep V, worn over anything. */
    private static void konbiniVest(Paint p, int[] c) {
        closed(p, 4, 0.86);
        Box[] b = over(p, c[0], 0.86, 12.6, 0.3, 0);
        b[0].rect(FRONT, 0, 9, 20, 12, c[1]).rect(BACK, 0, 9, 20, 12, c[1]).rect(RIGHT, 0, 9, 12, 12, c[1]).rect(LEFT, 0, 9, 12, 12, c[1]);
        gap(b[0], 0, 8, 6, 1);
        armholes(b[0]);
        vee(p, c[1], 2.7, 4, 1, -3.1, PLAIN);
        zip(p, mul(c[0], 0.65f), -3.1, -3.25, 4, 12.6);
        for (int s = -1; s <= 1; s += 2) pocket(p, Limb.HIPS, c[0], s * 2.7 - 1.25, 9.4, -3.3, 2.5, 2.5, true);
        p.shell(Limb.HIPS, 1.04, 11.8, 12.8).cloth(c[1], 0);
        badge(p, 1.6, 3, -3.15, c[1]);
        p.box(Limb.CHEST, -1.5, 2.5, 2.75, 3, 1.5, 0.3).fill(WHITE).rect(BACK, 1, 1, 4, 1, c[1]).small();
    }

    private static void armholes(Box b) {
        for (int f : new int[] {RIGHT, LEFT}) for (int j = 0; j < 7; j++) for (int i = 2; i < b.pd - 2; i++) b.hole(f, i, j);
    }

    private static void clogs(Paint p, int[] c) {
        shoe(p, c[0], mul(c[0], 0.7f), 1.5, 1.8, 0);
        for (Limb l : SHINS) {
            p.box(l, -2.3, 10.2, -2.5, 4.6, 1, 3).cloth(mul(c[0], 1.1f), 0);
            p.box(l, -2.4, 11.3, -3.55, 4.8, 0.76, 6.1).fill(mul(c[0], 0.78f));
            for (int i = 0; i < 2; i++) p.box(l, -1.5 + i * 2, 10.05, -1.5, 1, 0.3, 1).fill(mul(c[0], 0.5f)).small();
        }
    }

    // ---- sites, workshops, the land and the harbour ----

    /** A tough shirt with a stand collar, bound cuffs, a pen pocket on the sleeve, flaps on both breast pockets. */
    private static void siteShirt(Paint p, int[] c) {
        body(p, c[0], 0.27, 9.6, 0.6);
        longSleeves(p, c[0], 0.38, 0.6, PLAIN);
        cuffs(p, c[1], 0.44, mul(c[1], 1.5f));
        placket(p, c[0], c[1], -2.5, 0.8, 9.4);
        for (int s = -1; s <= 1; s += 2) {
            p.box(Limb.CHEST, s * 1.5 - 1.25, -0.25, -2.72, 2.5, 1.5, 0.5).cloth(c[1], 0);
            pocket(p, Limb.CHEST, c[0], s * 2.35 - 1, 2.6, -2.55, 2, 2.5, true);
        }
        p.box(Limb.CHEST, -2.75, -0.3, 2.1, 5.5, 1.5, 0.55).cloth(c[1], 0);
        p.box(Limb.CHEST, -4, 2, 2.1, 8, 0.5, 0.3).fill(mul(c[0], 0.74f));
        p.box(UPPER[1], 2.1, 0, -1, 0.5, 2, 2).cloth(mul(c[0], 1.1f), 0).small();
        p.box(UPPER[1], 2.3, -0.6, -0.25, 0.5, 1.2, 0.5).fill(0xD9B04A).small();
    }

    /** Close at the hip, very full from the thigh down, and gathered in tight above the boot: nobody else has the shape. */
    private static void siteTrousers(Paint p, int[] c) {
        p.trousers(20, c[0]);
        p.shell(Limb.HIPS, 0.3, 9.2, 12.2).cloth(c[0], 0.3).rect(FRONT, 8, 1, 8, 5, mul(c[0], 0.7f));
        pair(p, THIGHS, 0.45, -0.2, 6.3, b -> b.cloth(c[0], 0.6).taper(1.24f, 1.34f));
        pair(p, SHINS, 0.95, 5.5, 9.3, b -> b.cloth(c[0], 0.6).taper(1.06f, 1.08f));
        pair(p, SHINS, 0.75, 9, 10.1, b -> b.cloth(mul(c[0], 0.86f), 0));
        pair(p, SHINS, 0.4, 9.9, 10.9, b -> b.cloth(mul(c[0], 1.14f), 0));
        for (Limb l : SHINS) for (int i = 0; i < 2; i++) p.box(l, l == Limb.SHIN_R ? -2.65 : 2.25, 10.1, -1 + i, 0.4, 0.5, 0.5).fill(BRASS).small();
        trouserPockets(p, c[0]);
        for (Limb l : THIGHS) {
            p.box(l, l == Limb.THIGH_R ? -3.15 : 2.65, 1.6, -1.5, 0.5, 3, 3).cloth(mul(c[0], 1.06f), 0);
            p.box(l, l == Limb.THIGH_R ? -3.3 : 2.8, 1.4, -1.5, 0.5, 1, 3).cloth(mul(c[0], 1.2f), 0);
        }
        belt(p, 0x8A6A3A, STEEL);
        p.box(Limb.HIPS, 3, 9.9, -2.9, 1.5, 2, 0.7).cloth(LEATHER, 0).rect(FRONT, 0, 0, 2, 0, 0x6A4A34);
        p.box(Limb.HIPS, 3.5, 9, -2.8, 0.5, 1.5, 0.4).fill(0xC23A34).small();
    }

    /** Bright bands with a silver line along them: round the chest and the hips. */
    private static void bright(Paint p, int band, double out) {
        for (int i = 0; i < 2; i++) {
            Limb l = i == 0 ? Limb.CHEST : Limb.HIPS;
            double y = i == 0 ? 4.9 : 9.4;
            p.shell(l, out + i * 0.08, y, y + 2).fill(band);
            p.shell(l, out + 0.08 + i * 0.08, y + 0.5, y + 1.5).fill(SILVER);
        }
    }

    /** A loud colour, two broad bright bands round it and one over each shoulder, a zip, a radio pocket. */
    private static void hivis(Paint p, int[] c) {
        closed(p, 3, 0.86);
        Box[] b = over(p, c[0], 0.86, 12.3, 0, 0);
        gap(b[0], 0, 6, 4, 1);
        armholes(b[0]);
        bright(p, c[1], 0.98);
        for (int s = -1; s <= 1; s += 2) {
            for (int q = 0; q < 2; q++) p.box(Limb.CHEST, s * 3 - 0.75, -0.3, q == 0 ? -3.1 : 2.8, 1.5, 5.3, 0.3).fill(c[1]).rect(q == 0 ? FRONT : BACK, 1, 0, 1, 10, SILVER);
            p.box(Limb.CHEST, s * 3 - 0.75, -0.4, -3, 1.5, 0.35, 6).fill(c[1]);
        }
        zip(p, 0x3A3C42, -3.12, -3.3, 2.5, 12.3);
        p.box(Limb.CHEST, 1.5, 2.5, -3.5, 1.5, 2, 0.7).fill(0x2A2B31).rect(FRONT, 0, 2, 2, 2, 0x5A5D65);
        p.box(Limb.CHEST, 2.5, 1, -3.3, 0.5, 1.6, 0.4).fill(0x1E1F24).small();
        pocket(p, Limb.HIPS, c[0], -4, 11, -3.3, 2.5, 1.2, false);
    }

    /** A work blouson: bright above and dark below, the bands on its sleeves as well, a high collar, a hem that grips. */
    private static void hivisJacket(Paint p, int[] c) {
        closed(p, 0, 0.9);
        Box[] b = over(p, c[0], 0.9, 11.8, 0.3, 0);
        for (int f : ROUND) b[1].rect(f, 0, 0, 20, 20, c[1]);
        longSleeves(p, c[0], 0.72, 0.4, PLAIN);
        pair(p, FORE, 0.84, 4.6, 6, q -> q.fill(0xD9DA4A).band(1, SILVER).band(2, SILVER));
        pair(p, FORE, 0.86, 6.7, 8.5, q -> q.cloth(c[1], 0));
        p.shell(Limb.CHEST, 1.02, 4.4, 6.4).fill(0xD9DA4A);
        p.shell(Limb.CHEST, 1.1, 4.9, 5.9).fill(SILVER);
        weave(p.shell(Limb.HIPS, 1.08, 11.4, 12.8).cloth(c[1], 0), knit());
        highCollar(p, c[1]);
        zip(p, STEEL, -3.2, -3.25, 0.8, 11.6);
        for (int s = -1; s <= 1; s += 2) pocket(p, Limb.HIPS, mul(c[1], 1.1f), s * 2.8 - 1.25, 8.5, -3.3, 2.5, 2.5, true);
        pocket(p, Limb.CHEST, c[0], 1, 1.8, -3.2, 2.5, 2, true);
    }

    /** A collar that stands up all round, over whatever's under it. */
    private static void highCollar(Paint p, int rgb) {
        for (int s = -1; s <= 1; s += 2) p.box(Limb.CHEST, s * 1.7 - 1.5, -0.5, -3.3, 3, 1.6, 0.6).cloth(mul(rgb, 1.1f), 0).rect(FRONT, s < 0 ? 5 : 0, 0, s < 0 ? 5 : 0, 3, mul(rgb, 0.7f));
        p.box(Limb.CHEST, -3.2, -0.5, 2.6, 6.4, 1.7, 0.6).cloth(mul(rgb, 1.1f), 0);
    }

    private static void shellHelmet(Paint p, int rgb) {
        press(p, -5.6);
        p.shell(Limb.HEAD, 1.35, -6.2, -5.5).fill(mul(rgb, 0.9f));
        p.shell(Limb.HEAD, 1.1, -8.6, -6).fill(rgb);
        p.box(Limb.HEAD, -4.5, -9.7, -4.5, 9, 1.2, 9).fill(mul(rgb, 1.06f));
        for (int s = -1; s <= 1; s += 2) {
            p.box(Limb.HEAD, s < 0 ? -4.5 : 4.1, -5.6, -2, 0.4, 5.7, 0.5).fill(0x3A3C42);
            p.box(Limb.HEAD, s * 2.2 - 2.2, -0.15, -3.1, 4.4, 0.35, 0.6).fill(0x3A3C42);
        }
    }

    /** A hard shell with ridges, a peak in front, a badge, and its strap under the chin. */
    private static void helmet(Paint p, int[] c) {
        shellHelmet(p, c[0]);
        p.box(Limb.HEAD, -4.5, -6.1, -7, 9, 0.6, 2).fill(c[0]);
        p.box(Limb.HEAD, -3, -10.3, -3.5, 6, 0.8, 7).fill(mul(c[0], 1.1f));
        p.box(Limb.HEAD, -1, -10.7, -4, 2, 1, 8).fill(mul(c[0], 1.16f));
        for (int s = -1; s <= 1; s += 2) p.box(Limb.HEAD, s * 3 - 0.5, -10, -4, 1, 0.5, 8).fill(mul(c[0], 1.16f));
        p.box(Limb.HEAD, -5.2, -7, -5.2, 10.4, 0.5, 10.4).fill(c[1]);
        p.box(Limb.HEAD, -1, -9.2, -5.35, 2, 2, 0.4).fill(0xF2F2EE).rect(FRONT, 1, 0, 2, 3, c[1]).rect(FRONT, 0, 1, 3, 2, c[1]).small();
    }

    /** Smooth, with a brim all round, goggles pushed up on a strap, and a lamp in front. */
    private static void lampHelmet(Paint p, int[] c) {
        shellHelmet(p, c[0]);
        p.shell(Limb.HEAD, 1.9, -6, -5.5).fill(mul(c[0], 0.95f));
        p.box(Limb.HEAD, -3, -10.2, -3, 6, 0.7, 6).fill(mul(c[0], 1.1f));
        p.shell(Limb.HEAD, 1.25, -7.6, -6.6).fill(c[1]);
        p.box(Limb.HEAD, -1.5, -8.6, -6.1, 3, 2.5, 1.1).fill(0x3A3C42);
        p.box(Limb.HEAD, -1, -8.1, -6.4, 2, 1.5, 0.5).fill(0xF6EFC2).px(FRONT, 0, 0, 0xFFFFFF);
        for (int s = -1; s <= 1; s += 2) p.box(Limb.HEAD, s < 0 ? -5.7 : 5, -7.8, -1, 0.7, 1.5, 2).fill(STEEL).small();
    }

    private static void siteBoots(Paint p, int[] c) {
        shoe(p, c[0], 0x2A2724, 2.9, 2, 1);
        for (Limb l : SHINS) {
            p.shell(l, 0.5, 8.9, 9.9).cloth(mul(c[0], 0.75f), 0);
            p.box(l, -2.15, 10.5, -3.6, 4.3, 1.1, 1.3).fill(mul(c[0], 0.78f));
            p.box(l, -1, 9, -2.55, 2, 1.8, 0.5).cloth(mul(c[0], 1.14f), 0);
            p.box(l, -2.45, 11.35, -3.9, 4.9, 0.72, 6.5).fill(0x33302C).band(0, c[1]);
            p.box(l, -0.5, 8.4, 2.2, 1, 1, 0.35).fill(c[1]).small();
        }
        laces(p, c[1], 9.2, 3, -2.75);
    }

    /** Cloth boots, the big toe apart, hooks up the back of the calf. */
    private static void jikaTabi(Paint p, int[] c) {
        for (Area a : LEGS) p.wrap(a, UNDER, 15, 23, c[0]);
        int i = 0;
        for (Limb l : SHINS) {
            p.shell(l, 0.26 + i * 0.02, 8.2, 11.7).cloth(c[0], 0.3);
            p.shell(l, 0.4, 7.9, 8.9).cloth(mul(c[0], 1.3f), 0);
            p.box(l, i == 0 ? -2.15 : -0.35, 10.7, -3.2, 2.5, 1, 1.4).cloth(mul(c[0], 1.12f), 0);
            p.box(l, i == 0 ? 0.75 : -2.15, 10.7, -3.2, 1.4, 1, 1.4).cloth(mul(c[0], 1.12f), 0);
            p.box(l, -2.3, 11.45, -3.3, 4.6, 0.6, 5.7).fill(0x8A6A48);
            for (int k = 0; k < 3; k++) p.box(l, i == 0 ? -2.45 : 2.1, 9 + k * 0.8, 0.5, 0.35, 0.5, 1).fill(BRASS).small();
            i++;
        }
    }

    private static void coverallLegs(Paint p, int[] c) {
        allInOne(p, c[0], 10.9);
        legs(p, c[0], 0.42, 0.42, 11, 0.6, false, PLAIN);
        for (Limb l : SHINS) p.box(l, -2, 5.7, -2.75, 4, 2.5, 0.45).cloth(mul(c[0], 0.86f), 0).rect(FRONT, 2, 2, 3, 3, mul(c[0], 0.62f));
        p.box(Limb.HIPS, 1.6, 10, 2.5, 1.5, 3, 0.5).cloth(0xA83A32, 0).hang(0.4f);
        p.box(Limb.HIPS, -3.4, 10.2, 2.4, 2.5, 1.7, 0.35).cloth(mul(c[0], 1.07f), 0).small();
    }

    /** One piece from the collar to the boots: a zip under a flap, a belt of its own cloth, double knees, a rag in the back pocket, oil on it. */
    private static void coveralls(Paint p, int[] c) {
        coverallLegs(p, c);
        body(p, c[0], 0.5, 12.3, 0.6);
        longSleeves(p, c[0], 0.4, 0.6, PLAIN);
        pair(p, FORE, 0.56, 6.3, 7.8, b -> b.cloth(mul(c[0], 1.12f), 0));
        for (int s = -1; s <= 1; s += 2) {
            p.box(Limb.CHEST, s * 1.6 - 1, -0.2, -2.75, 2, 2, 0.5).cloth(mul(c[0], 1.14f), 0).turn(0, 0, s * 26);
            pocket(p, Limb.CHEST, c[0], s * 2.4 - 1, 3, -2.6, 2, 2.5, true);
            p.box(Limb.HIPS, s * 3.3 - 0.25, 10.2, -2.75, 0.5, 2, 0.4).fill(c[1]).turn(0, 0, s * 20).small();
        }
        p.box(Limb.CHEST, -2.8, -0.3, 2.1, 5.6, 1.5, 0.6).cloth(mul(c[0], 1.1f), 0);
        p.box(Limb.CHEST, -0.5, 1, -2.66, 1, 7.1, 0.4).cloth(mul(c[0], 0.9f), 0).rect(FRONT, 1, 0, 1, 14, STEEL);
        p.box(Limb.HIPS, -0.5, 7.9, -2.8, 1, 4.4, 0.45).cloth(mul(c[0], 0.9f), 0).rect(FRONT, 1, 0, 1, 9, STEEL);
        p.shell(Limb.HIPS, 0.64, 8.6, 9.6).cloth(mul(c[0], 0.82f), 0);
        p.box(Limb.HIPS, -1, 8.5, -2.95, 2, 1.2, 0.5).fill(STEEL).rect(FRONT, 1, 1, 2, 1, mul(c[0], 0.6f));
        badge(p, 1.4, 1.9, -2.72, c[1]);
        p.box(UPPER[0], -2.65, -1, -1.25, 0.4, 2, 2.5).fill(c[1]).rect(RIGHT, 1, 1, 3, 2, 0xF0EADC).small();
    }

    /** The same, let down to the waist and its sleeves knotted in front, a T-shirt above it. */
    private static void tiedCoveralls(Paint p, int[] c) {
        coverallLegs(p, c);
        body(p, c[1], 0.26, 9.6, 0.5);
        shortSleeves(p, c[1], 0.46, 1.9, mul(c[1], 0.78f), PLAIN);
        neckBand(p, mul(c[1], 1.1f));
        pocket(p, Limb.CHEST, c[1], 1.5, 3, -2.55, 2, 2, false);
        p.shell(Limb.HIPS, 0.5, 9.4, 12.3).cloth(c[0], 0.4);
        // the top of it, folded down over the hips; the sleeves round the waist and over one another
        p.shell(Limb.HIPS, 0.95, 8.4, 10).cloth(mul(c[0], 1.08f), 0.4);
        p.box(Limb.HIPS, -4, 9.5, 2.3, 8, 3, 0.7).cloth(c[0], 0.5).rect(BACK, 7, 0, 8, 5, mul(c[0], 0.75f));
        for (int s = -1; s <= 1; s += 2) {
            p.box(Limb.HIPS, s * 1.5 - 1.5, 8.2, -3.45, 3, 1.8, 0.8).cloth(mul(c[0], 1.1f), 0).turn(0, 0, s * 10);
            Box b = p.box(s < 0 ? Limb.SKIRT_FRONT : Limb.SKIRT_FRONT, s * 1.2 - 0.9, 9.6, -3.5 + (s > 0 ? 0.1 : 0), 1.8, 4.8 + s * 0.5, 0.7).cloth(c[0], 0.3).turn(-4, 0, s * -10).hang(0.3f);
            b.rect(FRONT, 0, b.ph - 3, 3, b.ph - 1, mul(c[0], 1.2f)).rect(FRONT, 0, b.ph - 4, 3, b.ph - 4, mul(c[0], 0.66f));
        }
        p.box(Limb.HIPS, -1, 8.3, -3.8, 2, 1.8, 0.9).cloth(mul(c[0], 1.16f), 0);
    }

    /** A bib and wide straps with brass buckles over whatever's worn on top, a double knee, a loop for a hammer, seams sewn in a bright thread. */
    private static void dungarees(Paint p, int[] c) {
        legs(p, c[0], 0.5, 0.5, 11, 0.6, false, (f, i, j, was) -> (f == RIGHT || f == LEFT) && i == 4 ? mix(was, c[1], 0.5f) : was);
        pair(p, SHINS, 0.78, 9.7, 11, b -> b.cloth(mul(c[0], 1.3f), 0));
        p.shell(Limb.HIPS, 1, 7.9, 13).cloth(c[0], 0.3).band(1, mul(c[0], 0.75f));
        Box b = p.box(Limb.CHEST, -3, 2.2, -2.95, 6, 5.9, 0.5).cloth(c[0], 0);
        b.rect(FRONT, 0, 0, 12, 0, mul(c[0], 1.25f)).rect(FRONT, 0, 1, 12, 1, mix(c[0], c[1], 0.7f));
        pocket(p, Limb.CHEST, c[0], -1.5, 4, -3.2, 3, 2.5, false);
        p.boxes.get(p.boxes.size() - 1).rect(FRONT, 0, 0, 6, 0, mix(c[0], c[1], 0.8f));
        p.box(Limb.CHEST, -3, 4.6, 2.35, 6, 3.5, 0.45).cloth(c[0], 0);
        for (int s = -1; s <= 1; s += 2) {
            p.box(Limb.CHEST, s * 2.5 - 0.5, -0.35, -2.95, 1, 2.9, 0.4).cloth(mul(c[0], 1.08f), 0);
            p.box(Limb.CHEST, s * 2.5 - 0.5, -0.4, -2.8, 1, 0.4, 5.6).cloth(mul(c[0], 1.08f), 0);
            p.box(Limb.CHEST, s * 2.5 - 0.5, -0.35, 2.4 + (s > 0 ? 0.1 : 0), 1, 5.6, 0.4).cloth(mul(c[0], 1.04f), 0).turn(0, 0, s * 12);
            p.box(Limb.CHEST, s * 2.5 - 0.75, 2, -3.25, 1.5, 1, 0.45).fill(BRASS).px(FRONT, 1, 1, mul(c[0], 0.7f));
            p.box(Limb.HIPS, s < 0 ? -5.1 : 4.7, 8.5, -0.5, 0.45, 1, 1).fill(BRASS).small();
            pocket(p, Limb.HIPS, c[0], s * 2.2 - 1.25, 9.8, 2.85, 2.5, 2, false);
        }
        for (Limb l : SHINS) p.box(l, -2, 5.6, -2.85, 4, 2.5, 0.45).cloth(mul(c[0], 1.14f), 0).small();
        p.box(Limb.THIGH_L, 2.45, 1.2, -0.5, 0.4, 2.5, 1).cloth(mul(c[0], 1.1f), 0).small();
    }

    /** Brushed cotton in checks, worn loose with the sleeves rolled, pockets on both sides, the front open at the neck on a white vest. */
    private static void flannel(Paint p, int[] c) {
        Weave d = plaid(c[1], c[2]);
        Box[] b = body(p, c[0], 0.8, 12.9, 0);
        for (Box q : b) weave(q, d);
        for (int y = 0; y < 5; y++) p.rect(Area.BODY, UNDER, FRONT, 5, y, 10, y, WHITE);
        gap(b[0], 0, 4, 4, 1);
        rolled(p, c[0], d);
        for (int s = -1; s <= 1; s += 2) {
            p.box(Limb.CHEST, s * 1.9 - 1, -0.2, -2.75, 2, 2, 0.45).cloth(mul(c[0], 1.1f), 0).turn(0, 0, s * 28);
            pocket(p, Limb.CHEST, mix(c[0], c[1], 0.25f), s * 2.4 - 1, 3, -2.6, 2, 2, true);
            weave(p.box(Limb.HIPS, s * 2.2 - 2, 12.4, -2.85, 4, 1, 0.4).cloth(c[0], 0), d);
        }
        p.box(Limb.CHEST, -2.75, -0.3, 2.1, 5.5, 1.5, 0.55).cloth(mul(c[0], 1.1f), 0);
        weave(p.box(Limb.HIPS, -3.5, 12.4, 2.4, 7, 1.5, 0.45).cloth(c[0], 0), d);
        p.box(Limb.CHEST, -0.5, 2, -2.5, 1, 6.1, 0.3).cloth(mul(c[0], 0.9f), 0);
        p.box(Limb.HIPS, -0.5, 7.9, -2.95, 1, 4.9, 0.3).cloth(mul(c[0], 0.9f), 0);
        for (int i = 0; i < 5; i++) p.box(i < 3 ? Limb.CHEST : Limb.HIPS, -0.25, 2.8 + i * 2, i < 3 ? -2.65 : -3.1, 0.5, 0.5, 0.3).fill(WHITE).small();
    }

    /** Cotton to the thigh, gathered at the yoke and the wrists, a scarf at the neck, a big pocket across the front. */
    private static void smock(Paint p, int[] c) {
        Weave d = c.length > 2 ? flowers(c[1], 0xD9B45A) : PLAIN;
        Box[] b = body(p, c[0], 0.85, 11.6, 0.3);
        for (Box q : b) weave(q, d);
        full(p, c[0], d);
        pair(p, FORE, 0.62, 3.9, 7.6, q -> q.cloth(mul(c[1], 0.94f), 0.3).band(0, mul(c[1], 0.7f))); // (sleeve covers)
        drape(p, c[0], 0.85, 11.2, 14.6, 7, 6, 0, true, d, q -> q.band(q.ph - 1, mul(c[0], 0.72f)));
        p.box(Limb.CHEST, -4, 2.5, -2.65, 8, 0.5, 0.35).fill(mul(c[0], 0.75f));
        p.box(Limb.HIPS, -3, 9, -3.25, 6, 2.5, 0.5).cloth(mul(c[0], 1.1f), 0).rect(FRONT, 0, 0, 12, 0, c[1]).rect(FRONT, 6, 1, 6, 4, mul(c[0], 0.72f));
        p.box(Limb.CHEST, -3, -0.3, -2.9, 6, 1.5, 0.6).cloth(WHITE, 0.3);
        p.box(Limb.CHEST, -3, -0.3, 2.1, 6, 1.5, 0.6).cloth(WHITE, 0);
        for (int s = -1; s <= 1; s += 2) p.box(Limb.CHEST, s * 0.6 - 0.5, 0.9, -3.1, 1, 2, 0.4).cloth(WHITE, 0).turn(0, 0, s * -16);
    }

    /** Rubber to the chest: thick, shiny at the folds, held up by braces, for over rubber boots. */
    private static void waders(Paint p, int[] c) {
        p.wrap(Area.BODY, UNDER, 8, 23, c[0]);
        legs(p, c[0], 0.62, 0.66, 10.6, 0.4, false, (f, i, j, was) -> i / 2 == 1 && j > 2 && j < 9 ? mul(was, 1.25f) : was);
        p.shell(Limb.HIPS, 0.92, 7.8, 12.5).cloth(c[0], 0.3);
        p.shell(Limb.CHEST, 0.88, 3.9, 8.1).cloth(c[0], 0.3).band(0, mul(c[0], 1.35f));
        p.box(Limb.CHEST, -2.5, 2.9, -2.9, 5, 1.2, 0.5).cloth(c[0], 0).rect(FRONT, 0, 0, 10, 0, mul(c[0], 1.35f));
        pocket(p, Limb.CHEST, c[0], -2, 4.8, -3.2, 4, 2.5, true);
        for (int s = -1; s <= 1; s += 2) {
            p.box(Limb.CHEST, s * 2.3 - 0.5, -0.35, -2.9, 1, 3.7, 0.35).fill(c[1]);
            p.box(Limb.CHEST, s * 2.3 - 0.5, -0.4, -2.75, 1, 0.35, 5.5).fill(c[1]);
            p.box(Limb.CHEST, s * 2.3 - 0.5, -0.35, 2.4, 1, 4.6, 0.35).fill(c[1]).turn(0, 0, s * 10);
            p.box(Limb.CHEST, s * 2.3 - 0.75, 2.9, -3.15, 1.5, 1, 0.4).fill(STEEL).small();
        }
        p.shell(Limb.HIPS, 1.02, 9, 10).fill(c[1]);
        p.box(Limb.HIPS, -1, 8.9, -3.35, 2, 1.2, 0.5).fill(STEEL);
        for (Limb l : SHINS) p.box(l, -2, 5.5, -3, 4, 2.5, 0.6).cloth(mul(c[0], 0.82f), 0);
    }

    private static void wellingtons(Paint p, int[] c) {
        for (Area a : LEGS) p.wrap(a, UNDER, 13, 23, c[0]);
        int i = 0;
        for (Limb l : SHINS) {
            p.shell(l, 0.72 + i++ * 0.02, 7, 11.6).cloth(c[0], 0).rect(FRONT, 2, 2, 3, 6, mul(c[0], 1.3f));
            p.shell(l, 0.86, 6.8, 7.8).fill(c[1]);
            p.box(l, -2.3, 10.4, -3.5, 4.6, 1.3, 2.2).cloth(mul(c[0], 1.06f), 0).rect(TOP, 2, 1, 3, 2, mul(c[0], 1.4f));
            p.box(l, -2.5, 11.3, -3.7, 5, 0.75, 6.4).fill(mul(c[0], 0.55f));
            p.box(l, l == Limb.SHIN_R ? -3 : 2.6, 7.8, 0, 0.4, 1.5, 1).fill(mul(c[0], 0.6f)).small();
        }
    }

    /** A long rubber coat: a flap over its clasps, a corduroy collar, welded seams, drops of a storm cape over the shoulders. */
    private static void oilskin(Paint p, int[] c) {
        closed(p, 0, 0.95);
        over(p, c[0], 0.95, 11.6, 0.2, 0);
        longSleeves(p, c[0], 0.75, 0.3, PLAIN);
        pair(p, FORE, 0.95, 7, 8.5, b -> b.cloth(mul(c[0], 1.08f), 0).band(0, mul(c[0], 0.7f)));
        p.shell(Limb.CHEST, 1.1, 0, 3.5).cloth(mul(c[0], 1.07f), 0);
        drape(p, c[0], 1.05, 11.2, 17, 7, 4, 0, true, PLAIN, q -> q.band(q.ph - 2, mul(c[0], 0.8f)));
        p.box(Limb.CHEST, -1, 0.6, -3.35, 2, 7.5, 0.5).cloth(mul(c[0], 1.05f), 0);
        p.box(Limb.HIPS, -1, 7.9, -3.4, 2, 3.8, 0.5).cloth(mul(c[0], 1.05f), 0);
        for (int i = 0; i < 4; i++) p.box(i < 3 ? Limb.CHEST : Limb.HIPS, -1.5, 1.9 + i * 2.2, -3.65, 3, 0.7, 0.45).fill(c[1]).rect(FRONT, 2, 0, 3, 0, STEEL).small();
        highCollar(p, c[1]);
        for (int s = -1; s <= 1; s += 2) pocket(p, Limb.HIPS, c[0], s * 3.1 - 1.25, 9, -3.5, 2.5, 2.5, true);
    }

    /** A broad disc: three slabs laid across each other, so its edge goes round in steps. */
    private static void disc(Paint p, int rgb, double r, double y, double h, Weave d) {
        double[][] s = {{1, 0.5}, {0.5, 1}, {0.8, 0.8}};
        for (int i = 0; i < 3; i++) {
            Box b = p.box(Limb.HEAD, -r * s[i][0], y - i * 0.03, -r * s[i][1], 2 * r * s[i][0], h, 2 * r * s[i][1]).fill(rgb);
            weave(b, d);
            for (int f = TOP; f <= BOTTOM; f++) for (int j = 0; j < b.down(f); j++) for (int q = 0; q < b.across(f); q++) {
                double x = Math.abs((q + 0.5) / b.across(f) * b.w - b.w / 2), z = Math.abs((j + 0.5) / b.down(f) * b.d - b.d / 2);
                b.px(f, q, j, mul(rgb, (f == BOTTOM ? 0.62f : 1.02f) * ((int) Math.max(x, z) % 2 == 0 ? 1 : 0.88f)));
            }
        }
    }

    private static final Weave STRAW = (f, i, j, was) -> mul(was, (i / 2 + j / 2) % 2 == 0 ? 1.03f : 0.88f);

    /** Woven rings of straw, a band with its ends hanging, a cord under the chin. */
    private static void strawHat(Paint p, int[] c) {
        press(p, -5.9);
        disc(p, c[0], 7.5, -6.3, 0.5, STRAW);
        disc(p, c[0], 5.5, -8.4, 2.3, STRAW);
        disc(p, c[0], 4.5, -9.4, 1.1, STRAW);
        disc(p, c[1], 5.7, -7.4, 1, PLAIN);
        p.box(Limb.HEAD, 3, -6.9, 5.2, 1, 2.5, 0.35).cloth(c[1], 0).hang(0.3f);
        for (int s = -1; s <= 1; s += 2) p.box(Limb.HEAD, s < 0 ? -4.5 : 4.1, -6, -1.6, 0.4, 6, 0.5).fill(mul(c[1], 0.8f)).small();
    }

    /** A cotton bonnet: a deep stiff peak, a full crown, a flap that covers the neck, tied under the chin. */
    private static void fieldBonnet(Paint p, int[] c) {
        Weave d = c.length > 2 ? flowers(c[1], 0xD9B45A) : STRAW;
        press(p, -5.7);
        p.boxes.removeIf(b -> b.hair && b.middle() < 2 && Math.max(Math.abs(mid(b, 0)), mid(b, 2)) > 4.2 && mid(b, 2) > -3.7);
        weave(p.shell(Limb.HEAD, 1, -8.8, -5.7).cloth(c[0], 0), d);
        weave(p.box(Limb.HEAD, -4, -9.6, -4, 8, 1, 8.5).cloth(c[0], 0), d);
        p.shell(Limb.HEAD, 1.12, -6.6, -5.6).cloth(c[1], 0);
        weave(p.box(Limb.HEAD, -5, -6.6, -8.2, 10, 0.6, 3.4).cloth(c[0], 0), d).turn(9, 0, 0);
        weave(p.box(Limb.HEAD, -5, -5.8, 4.6, 10, 6.5, 0.5).cloth(c[0], 0.2), d).turn(5, 0, 0).hang(0.3f);
        for (int s = -1; s <= 1; s += 2) {
            weave(p.box(Limb.HEAD, s < 0 ? -5.1 : 4.6, -5.8, -2, 0.5, 6, 7).cloth(c[0], 0.2), d);
            p.box(Limb.HEAD, s < 0 ? -4.6 : 4.2, -1, -3, 0.4, 1.5, 1.2).cloth(c[1], 0);
            p.box(Limb.HEAD, s * 2.3 - 2.3, 0, -3.2, 4.6, 0.5, 1).cloth(c[1], 0);
            p.box(Limb.HEAD, s * 0.9 - 0.75, 0.2, -3.9, 1.5, 1, 0.6).cloth(mul(c[1], 1.05f), 0).turn(0, 0, s * 14);
        }
    }

    /** Where the middle of a piece is (0 across, 1 down, 2 back). */
    private static double mid(Box b, int axis) {
        double m = 0;
        for (float[] q : b.corners()) m += q[axis] / 8;
        return m;
    }

    /** Hung round the neck, its two ends down the front, one longer. */
    private static void neckTowel(Paint p, int[] c) {
        p.box(Limb.CHEST, -3.5, -0.4, 2.2, 7, 1.5, 1).cloth(c[0], 0);
        for (int s = -1; s <= 1; s += 2) {
            p.box(Limb.CHEST, s * 2.5 - 1, -0.55, -3.3, 2, 0.8, 6.4).cloth(c[0], 0);
            double l = s < 0 ? 5.5 : 6.5;
            Box b = p.box(Limb.CHEST, s * 2.5 - 1, -0.2, -3.6, 2, l, 0.7).cloth(c[0], 0.3);
            b.rect(FRONT, 0, b.ph - 3, 3, b.ph - 3, c[1]).rect(FRONT, 0, b.ph - 5, 3, b.ph - 5, c[1]);
            for (int i = 0; i < 2; i++) p.box(Limb.CHEST, s * 2.5 - 1 + i * 1.25, l - 0.2, -3.5, 0.75, 0.6, 0.4).fill(mul(c[0], 0.92f)).small();
        }
    }

    // ---- streets, stations, doors ----

    /** Straps of rank on both shoulders. */
    private static void epaulettes(Paint p, int rgb, int line, double out) {
        for (Limb l : UPPER) {
            Box b = p.box(l, l == Limb.ARM_R ? -2 - out : -1, -2.35 - out, -1, 3 + out, 0.5, 2).cloth(rgb, 0);
            b.rect(TOP, 1, 0, 1, 3, line).rect(TOP, 3, 0, 3, 3, line).rect(l == Limb.ARM_R ? RIGHT : LEFT, 1, 0, 2, 0, line);
        }
    }

    /** What a uniform shirt's built from: short or long sleeves, a tie, straps on the shoulders, flapped pockets, a badge. */
    private static void uniform(Paint p, int rgb, int trim, int line, boolean shorts, boolean tie, int badge) {
        body(p, rgb, 0.26, 9.6, 0.4);
        if (shorts) {
            shortSleeves(p, rgb, 0.46, 2.3, -1, PLAIN);
            pair(p, UPPER, 0.6, 1.4, 2.4, b -> b.cloth(mul(rgb, 1.06f), 0).band(0, mul(rgb, 0.76f)));
        } else {
            longSleeves(p, rgb, 0.3, 0.5, PLAIN);
            cuffs(p, mul(rgb, 1.04f), 0.46, line);
        }
        placket(p, rgb, mul(rgb, 0.6f), -2.45, 1, 9.4);
        if (tie) {
            tie(p, trim, mul(trim, 1.25f));
            p.box(Limb.CHEST, -0.75, 4.6, -2.95, 1.5, 0.5, 0.3).fill(line).small();
        }
        collar(p, rgb, tie ? 1.5 : 2, -2.8);
        yoke(p, rgb);
        for (int s = -1; s <= 1; s += 2) pocket(p, Limb.CHEST, rgb, s * 2.5 - 1, 2.8, -2.55, 2, 2.2, true);
        epaulettes(p, trim, line, 0.5);
        p.box(Limb.CHEST, 2, 1.6, -2.72, 1, 1, 0.35).fill(badge).px(FRONT, 0, 0, mul(badge, 1.35f)).small();
        p.box(UPPER[1], 2.25, -0.7, -1, 0.4, 2, 2).fill(trim).rect(LEFT, 1, 1, 2, 2, badge).small();
    }

    private static void policeShirt(Paint p, int[] c) {
        uniform(p, c[0], c[1], STEEL, false, true, BRASS);
        p.box(Limb.CHEST, -3.5, 1.9, -2.72, 2, 0.5, 0.35).fill(0xD5DADF).small();
    }

    private static void stationShirt(Paint p, int[] c) {
        uniform(p, c[0], c[1], BRASS, true, true, c[2]);
        badge(p, -3.5, 1.7, -2.75, c[2]);
        p.box(Limb.CHEST, 2.25, 2, -2.75, 0.5, 1, 0.3).fill(0x2A2B31).small();
    }

    private static void postShirt(Paint p, int[] c) {
        uniform(p, c[0], c[2], c[1], true, false, c[1]);
        for (int f : ROUND) for (Box b : p.boxes) if (b.limb == Limb.CHEST && b.h > 8) b.rect(f, 0, 11, 20, 12, c[1]);
        badge(p, -3.5, 1.7, -2.75, c[1]);
    }

    /** A plaited white cord from the shoulder to the pocket, a belt with a torch, a bright armband. */
    private static void guard(Paint p, int[] c) {
        uniform(p, c[0], c[1], SILVER, false, true, SILVER);
        for (int i = 0; i < 5; i++) p.box(Limb.CHEST, 3.5 - i * 0.55, 0.3 + (i < 3 ? i * 1.2 : 4.4 - i * 0.6), -2.95, 0.7, 1.3, 0.4).fill(i % 2 == 0 ? c[2] : mul(c[2], 0.82f));
        p.shell(UPPER[1], 0.62, 1.2, 3).fill(0xD9DA4A).band(1, SILVER).band(2, SILVER);
        duty(p, 0x1E1F25, 0.62);
    }

    /** A belt of pouches: radio, torch, keys. */
    private static void duty(Paint p, int rgb, double out) {
        p.shell(Limb.HIPS, out, 9, 10.2).fill(rgb);
        p.box(Limb.HIPS, -1, 8.9, -2.5 - out, 2, 1.4, 0.5).fill(STEEL).rect(FRONT, 1, 1, 2, 1, rgb);
        p.box(Limb.HIPS, -3.9, 9.1, -2.7 - out, 1.5, 2, 1).fill(mul(rgb, 1.3f)).rect(FRONT, 0, 0, 2, 0, mul(rgb, 1.8f));
        p.box(Limb.HIPS, 1.7, 9.1, -2.7 - out, 1.5, 1.5, 1).fill(mul(rgb, 1.3f)).rect(FRONT, 0, 0, 2, 0, mul(rgb, 1.8f));
        p.box(Limb.HIPS, 3.4, 9, -2.6 - out, 0.8, 2.5, 0.8).fill(0x3A3C42).small();
        p.box(Limb.HIPS, -3, 9.2, 1.8 + out, 2, 1.5, 0.9).fill(mul(rgb, 1.25f));
        p.box(Limb.HIPS, 1, 9.2, 1.8 + out, 2, 1.5, 0.9).fill(mul(rgb, 1.25f));
    }

    /** A stiff vest over the shirt: panels, pouches, a radio at the shoulder with its curled lead, a belt with everything on it. */
    private static void policeVest(Paint p, int[] c) {
        closed(p, 2, 0.9);
        Box[] b = over(p, c[0], 0.9, 9.2, 0, 0);
        gap(b[0], 0, 3, 4, 2);
        armholes(b[0]);
        for (Box q : new Box[] {b[0]}) q.rect(FRONT, 0, 6, 20, 6, mul(c[0], 0.7f)).rect(BACK, 0, 5, 20, 8, 0xD5DADF).rect(BACK, 2, 6, 17, 7, c[0]);
        for (int s = -1; s <= 1; s += 2) {
            p.box(Limb.CHEST, s * 3 - 1, -0.45, -3.05, 2, 0.5, 6.1).cloth(mul(c[0], 1.12f), 0);
            for (int i = 0; i < 2; i++) pocket(p, Limb.CHEST, mul(c[0], 1.1f), s * 2.4 - 1 + (i == 0 ? 0 : 0), 3.3 + i * 2.4, -3.35, 2, 2.1, true);
            p.box(Limb.HIPS, s < 0 ? -5.2 : 4.8, 7.9, -1, 0.45, 1, 2).fill(c[1]).small();
        }
        zip(p, c[1], -3.1, -3.15, 1.5, 9);
        p.box(Limb.CHEST, 2.2, 0.8, -3.6, 1.5, 2, 0.8).fill(0x1C1D22).rect(FRONT, 0, 1, 2, 2, 0x4A4D55).px(FRONT, 0, 0, 0xC23A34);
        for (int i = 0; i < 3; i++) p.box(Limb.CHEST, 3.5, 2.8 + i, -3.45 - i % 2 * 0.15, 0.5, 1, 0.5).fill(0x1C1D22).small();
        p.box(Limb.CHEST, -3.1, 1.3, -3.2, 1.5, 1.5, 0.4).fill(BRASS).px(FRONT, 1, 1, mul(BRASS, 1.4f)).small();
        duty(p, c[1], 0.95);
    }

    /** What a blouson's made of: a high collar, a zip under a flap, a hem and cuffs that grip, flapped pockets. */
    private static void blouson(Paint p, int rgb, int dark) {
        closed(p, 0, 0.92);
        over(p, rgb, 0.92, 11.6, 0.4, 0);
        longSleeves(p, rgb, 0.74, 0.5, PLAIN);
        pair(p, FORE, 0.62, 7.4, 8.5, q -> q.cloth(dark, 0));
        p.shell(Limb.HIPS, 0.86, 11.4, 12.7).cloth(dark, 0);
        highCollar(p, rgb);
        p.box(Limb.CHEST, -0.75, 1, -3.25, 1.5, 7.1, 0.4).cloth(mul(rgb, 1.08f), 0).rect(FRONT, 0, 0, 0, 14, mul(rgb, 0.68f));
        p.box(Limb.HIPS, -0.75, 7.9, -3.35, 1.5, 4, 0.4).cloth(mul(rgb, 1.08f), 0).rect(FRONT, 0, 0, 0, 14, mul(rgb, 0.68f));
    }

    private static void policeCoat(Paint p, int[] c) {
        blouson(p, c[0], c[1]);
        epaulettes(p, mul(c[0], 1.15f), BRASS, 0.9);
        for (int s = -1; s <= 1; s += 2) {
            pocket(p, Limb.CHEST, c[0], s * 2.6 - 1.25, 2.8, -3.2, 2.5, 2.5, true);
            pocket(p, Limb.HIPS, c[0], s * 2.9 - 1.25, 10.4, -3.25, 2.5, 1, false);
        }
        p.box(Limb.CHEST, 2, 1.3, -3.25, 1.5, 1.5, 0.4).fill(BRASS).px(FRONT, 1, 1, mul(BRASS, 1.4f)).small();
        p.box(Limb.CHEST, -3.5, 2, 2.85, 7, 1.5, 0.3).fill(0xD5DADF).rect(BACK, 1, 1, 12, 1, c[0]);
        p.box(UPPER[1], 2.7, -0.7, -1, 0.4, 2, 2).fill(BRASS).rect(LEFT, 1, 1, 2, 2, c[0]).small();
        duty(p, c[1], 1.05);
    }

    private static void guardJacket(Paint p, int[] c) {
        blouson(p, c[0], mul(c[0], 0.66f));
        p.shell(Limb.CHEST, 1, 4.6, 6.6).fill(c[1]);
        p.shell(Limb.CHEST, 1.08, 5.1, 6.1).fill(SILVER);
        pair(p, UPPER, 0.84, 1.4, 3.4, b -> b.fill(c[1]).band(1, SILVER).band(2, SILVER));
        epaulettes(p, mul(c[0], 1.2f), SILVER, 0.9);
        badge(p, 1.5, 2.6, -3.3, SILVER);
        for (int s = -1; s <= 1; s += 2) pocket(p, Limb.HIPS, c[0], s * 2.9 - 1.25, 9, -3.3, 2.5, 2.5, true);
        p.box(Limb.CHEST, -3, 1.8, 2.85, 6, 2, 0.3).fill(SILVER).rect(BACK, 1, 1, 10, 2, c[0]);
    }

    /** A cap with a peak: a stiff band, a crown that spreads above it, a badge, a braid. */
    private static void peaked(Paint p, int rgb, int band, int metal) {
        press(p, -5.6);
        p.shell(Limb.HEAD, 0.95, -7.2, -5.5).fill(band);
        p.box(Limb.HEAD, -5.8, -9, -5.8, 11.6, 2, 11.6).cloth(rgb, 0);
        p.box(Limb.HEAD, -5, -9.6, -5, 10, 0.7, 10).cloth(mul(rgb, 1.08f), 0);
        p.box(Limb.HEAD, -3.5, -10.3, -5.6, 7, 1.5, 2).cloth(mul(rgb, 1.1f), 0); // (it stands up in front)
        p.box(Limb.HEAD, -4, -5.9, -7.3, 8, 0.5, 2.6).fill(0x1B1C21).turn(10, 0, 0).rect(TOP, 0, 3, 15, 4, 0x3A3C45);
        p.box(Limb.HEAD, -4, -6.3, -5.35, 8, 0.5, 0.5).fill(metal);
        p.box(Limb.HEAD, -1, -8.8, -6.2, 2, 2, 0.5).fill(metal).rect(FRONT, 1, 1, 2, 2, mul(metal, 1.4f));
        for (int s = -1; s <= 1; s += 2) p.box(Limb.HEAD, s * 4.4 - 0.5, -6.5, -5.3, 1, 1, 0.5).fill(mul(metal, 1.15f)).small();
    }

    private static void policeCap(Paint p, int[] c) {
        peaked(p, c[0], c[1], c[2]);
    }

    private static void stationCap(Paint p, int[] c) {
        peaked(p, c[0], c[1], c[2]);
        p.shell(Limb.HEAD, 1.02, -7.3, -6.8).fill(c[2]);
    }

    /** Straight sided and flat on top, two lines of braid round it. */
    private static void kepi(Paint p, int[] c) {
        press(p, -5.6);
        p.shell(Limb.HEAD, 1, -9.4, -5.5).cloth(c[0], 0);
        p.shell(Limb.HEAD, 1.12, -6.8, -5.5).fill(c[1]);
        p.shell(Limb.HEAD, 1.1, -9.3, -8.8).fill(c[2]);
        p.box(Limb.HEAD, -4.5, -9.8, -4.5, 9, 0.5, 9).cloth(mul(c[0], 1.08f), 0);
        p.box(Limb.HEAD, -4, -5.9, -7.3, 8, 0.5, 2.6).fill(0x1B1C21).turn(8, 0, 0);
        p.box(Limb.HEAD, -1, -8.5, -5.5, 2, 1.5, 0.5).fill(c[2]).px(FRONT, 1, 1, mul(c[2], 1.4f));
        p.box(Limb.HEAD, -4, -6.3, -5.5, 8, 0.5, 0.5).fill(c[2]);
    }

    /** A soft cap: panels, a button on top, a long peak, a patch in front, a strap behind. */
    private static void deliveryCap(Paint p, int[] c) {
        press(p, -5.6);
        Box b = p.shell(Limb.HEAD, 0.95, -8.7, -5.5).cloth(c[0], 0);
        for (int f : ROUND) b.rect(f, 9, 0, 10, 6, mul(c[0], 0.86f));
        p.box(Limb.HEAD, -4.3, -9.5, -4.3, 8.6, 0.9, 8.6).cloth(mul(c[0], 1.06f), 0);
        p.box(Limb.HEAD, -0.5, -9.9, -0.5, 1, 0.5, 1).fill(c[1]).small();
        p.box(Limb.HEAD, -4, -6.2, -8.2, 8, 0.6, 3.5).cloth(c[1], 0).turn(7, 0, 0);
        p.box(Limb.HEAD, -1.5, -8.3, -5.25, 3, 2, 0.5).fill(c[c.length - 1]).rect(FRONT, 1, 1, 4, 2, c[0]);
        p.box(Limb.HEAD, -2, -6.4, 4.8, 4, 0.8, 0.4).fill(mul(c[0], 0.66f)).small();
    }

    /** Double-breasted to the hip, brass down both sides, a stand collar edged in colour, rings of braid at the cuffs. */
    private static void stationJacket(Paint p, int[] c) {
        body(p, c[0], 0.8, 13, 0.4);
        longSleeves(p, c[0], 0.34, 0.5, PLAIN);
        pair(p, FORE, 0.5, 6.4, 8.4, b -> b.cloth(c[0], 0).band(1, c[1]).band(3, c[1]));
        p.box(Limb.CHEST, -3, 1, -2.68, 5.5, 7.1, 0.45).cloth(mul(c[0], 1.06f), 0).rect(FRONT, 0, 0, 0, 15, c[2]);
        p.box(Limb.HIPS, -3, 7.9, -3.05, 5.5, 5.1, 0.5).cloth(mul(c[0], 1.06f), 0).rect(FRONT, 0, 0, 0, 10, c[2]);
        for (int i = 0; i < 5; i++) for (int s = -1; s <= 1; s += 2) p.box(i < 3 ? Limb.CHEST : Limb.HIPS, s * 1.6 - 0.6, 1.5 + i * 2.2, i < 3 ? -2.95 : -3.35, 0.8, 0.8, 0.45).fill(c[1]).px(FRONT, 0, 0, mul(c[1], 1.4f)).small();
        for (int s = -1; s <= 1; s += 2) {
            p.box(Limb.CHEST, s * 1.6 - 1.5, -0.3, -2.9, 3, 1.5, 0.5).cloth(mul(c[0], 1.12f), 0).rect(FRONT, 0, 2, 6, 2, c[2]);
            p.box(Limb.CHEST, s * 2.3 - 0.5, 0, -3.05, 1, 0.5, 0.35).fill(c[1]).small();
            p.box(Limb.HIPS, s * 3.4 - 1, 10, -3.15, 2, 1, 0.45).cloth(mul(c[0], 1.16f), 0);
        }
        p.box(Limb.CHEST, -3, -0.3, 2.1, 6, 1.5, 0.55).cloth(mul(c[0], 1.1f), 0);
        epaulettes(p, mul(c[0], 1.1f), c[1], 0.55);
        p.box(Limb.HIPS, -0.25, 9, 2.7, 0.5, 4, 0.35).fill(mul(c[0], 0.6f)).small();
    }

    private static void uniformTrousers(Paint p, int[] c) {
        legs(p, c[0], 0.26, 0.28, 11, 0.4, true, PLAIN);
        for (int i = 0; i < 2; i++) {
            p.box(THIGHS[i], i == 0 ? -2.4 : 2.05, -0.2, -0.5, 0.35, 6.3, 1).fill(c[1]);
            p.box(SHINS[i], i == 0 ? -2.45 : 2.1, 5.8, -0.5, 0.35, 5, 1).fill(c[1]);
        }
        trouserPockets(p, c[0]);
        belt(p, 0x1E1F25, BRASS);
    }

    /** Padded and quilted across the shoulders, a reflective chevron, a flap for papers, a scanner clipped on. */
    private static void deliveryJacket(Paint p, int[] c) {
        blouson(p, c[0], c[2]);
        p.shell(Limb.CHEST, 1.02, -0.1, 2.5).cloth(c[1], 0).open(TOP);
        p.shell(Limb.CHEST, 1.06, 2.4, 2.9).fill(SILVER);
        pair(p, UPPER, 0.9, -2.5, 0.6, b -> b.cloth(c[1], 0));
        pair(p, UPPER, 0.94, 0.5, 1, b -> b.fill(SILVER));
        p.box(Limb.CHEST, -0.75, 1, -3.4, 1.5, 2, 0.4).cloth(c[1], 0);
        for (int s = -1; s <= 1; s += 2) pocket(p, Limb.HIPS, c[0], s * 2.9 - 1.25, 8.8, -3.3, 2.5, 2.5, true);
        pocket(p, Limb.CHEST, c[0], 1.2, 3.6, -3.25, 2.5, 2.5, false);
        p.box(Limb.CHEST, 1.5, 3, -3.2, 1.5, 1.5, 0.4).fill(0xF2F0EA).small();
        p.box(Limb.CHEST, -3, 4, -3.5, 1.5, 2.5, 0.7).fill(0x2A2B31).rect(FRONT, 0, 1, 2, 2, 0x7FB0A0);
        p.box(Limb.CHEST, -2.5, 3.8, 2.8, 5, 2.5, 0.3).fill(c[1]).rect(BACK, 2, 1, 7, 1, c[0]).rect(BACK, 5, 2, 7, 3, c[0]);
    }

    /** Sleeveless, all pockets, a mesh back, bright edges. */
    private static void deliveryVest(Paint p, int[] c) {
        closed(p, 3, 0.86);
        Box[] b = over(p, c[0], 0.86, 12.4, 0.2, 0);
        gap(b[0], 0, 6, 6, 1);
        armholes(b[0]);
        b[0].rect(BACK, 4, 4, 14, 11, mul(c[0], 0.8f)).rect(BACK, 4, 6, 14, 7, c[1]);
        vee(p, c[1], 2.5, 3, 1, -3.1, PLAIN);
        zip(p, mul(c[0], 0.6f), -3.1, -3.25, 3, 12.4);
        p.shell(Limb.HIPS, 1.02, 11.8, 12.6).fill(c[1]);
        for (int s = -1; s <= 1; s += 2) {
            pocket(p, Limb.CHEST, mul(c[0], 1.07f), s * 2.6 - 1.25, 4, -3.3, 2.5, 2.5, true);
            pocket(p, Limb.HIPS, mul(c[0], 1.07f), s * 2.7 - 1.5, 8.4, -3.5, 3, 3, true);
        }
        p.box(Limb.CHEST, 1.7, 2.9, -3.2, 0.5, 1.5, 0.4).fill(0x2A2B31).small();
        p.box(Limb.CHEST, 2.5, 2.9, -3.2, 0.5, 1.5, 0.4).fill(c[1]).small();
    }

    /** Zipped to the throat, a red band at the breast and round each sleeve, a flap that keeps the rain off the pockets. */
    private static void postJacket(Paint p, int[] c) {
        Box[] b = body(p, c[0], 0.8, 12.6, 0.4);
        longSleeves(p, c[0], 0.4, 0.5, PLAIN);
        cuffs(p, mul(c[0], 0.78f), 0.56, -1);
        for (int f : ROUND) b[0].rect(f, 0, 6, 20, 9, c[1]);
        for (int f : ROUND) b[0].rect(f, 0, 10, 20, 10, SILVER);
        pair(p, UPPER, 0.52, 1, 2.9, q -> q.fill(c[1]).band(3, SILVER));
        p.box(Limb.CHEST, -2.8, -0.3, 2.1, 5.6, 1.5, 0.6).cloth(c[1], 0);
        for (int s = -1; s <= 1; s += 2) {
            p.box(Limb.CHEST, s * 1.5 - 1.25, -0.3, -2.8, 2.5, 1.8, 0.5).cloth(c[1], 0).turn(0, 0, s * 8);
            pocket(p, Limb.HIPS, c[0], s * 2.6 - 1.25, 9, -3.1, 2.5, 2.5, true);
        }
        zip(p, STEEL, -2.65, -3, 1.3, 12.6);
        badge(p, 1.3, 1.7, -2.7, c[1]);
        p.shell(Limb.HIPS, 0.9, 11.9, 12.8).cloth(mul(c[0], 0.78f), 0);
    }

    // ---- cleaning ----

    /** Two panels tied at the sides over anything, edges bound, a pocket with gloves and a cloth. */
    private static void tabard(Paint p, int[] c) {
        Weave d = c.length > 2 ? check(c[1]) : PLAIN;
        for (int f : new int[] {FRONT, BACK}) p.rect(Area.BODY, OVER, f, 1, 2, 14, 23, c[0]);
        for (int q = 0; q < 2; q++) {
            int f = q == 0 ? FRONT : BACK;
            Box a = weave(p.box(Limb.CHEST, -4, 1.5, q == 0 ? -3.1 : 2.6, 8, 6.6, 0.5).cloth(c[0], 0), d), b = weave(p.box(Limb.HIPS, -4.2, 7.9, q == 0 ? -3.2 : 2.7, 8.4, 5, 0.5).cloth(c[0], 0), d);
            a.rect(f, 0, 0, 0, 20, c[1]).rect(f, a.pw - 1, 0, a.pw - 1, 20, c[1]).rect(f, 0, 0, 20, 0, c[1]);
            b.rect(f, 0, 0, 0, 20, c[1]).rect(f, b.pw - 1, 0, b.pw - 1, 20, c[1]).rect(f, 0, b.ph - 1, 20, b.ph - 1, c[1]);
        }
        straps(p, c[1], 3, 1.5, 1.7, false);
        for (int s = -1; s <= 1; s += 2) for (int i = 0; i < 2; i++) p.box(Limb.HIPS, s < 0 ? -5 : 4.5, 8.5 + i * 2, -2.9, 0.5, 0.7, 5.8).fill(c[1]);
        p.box(Limb.HIPS, -3, 9.3, -3.5, 6, 2.5, 0.5).cloth(mul(c[0], 1.1f), 0).rect(FRONT, 0, 0, 12, 0, c[1]);
        p.box(Limb.HIPS, 0.8, 8.3, -3.45, 1.5, 1.5, 0.5).fill(0xD9C24A).small();
        p.box(Limb.HIPS, -2.5, 8.6, -3.45, 2, 1.2, 0.5).fill(0xEDEAE2).small();
    }

    /** A zipped tunic with a contrast yoke, turned sleeves, keys on a clip. */
    private static void cleanerTunic(Paint p, int[] c) {
        Box[] b = body(p, c[0], 0.8, 13, 0.4);
        for (int f : ROUND) b[0].rect(f, 0, 0, 20, 4, c[1]);
        shortSleeves(p, c[1], 0.5, 2.4, -1, PLAIN);
        pair(p, UPPER, 0.66, 1.5, 2.6, q -> q.cloth(c[0], 0));
        for (int s = -1; s <= 1; s += 2) {
            p.box(Limb.CHEST, s * 1.5 - 1, -0.2, -2.75, 2, 2, 0.45).cloth(mul(c[1], 1.1f), 0).turn(0, 0, s * 22);
            pocket(p, Limb.HIPS, c[0], s * 2.5 - 1.5, 9.4, -3.1, 3, 3, false);
            p.box(Limb.HIPS, s * 2.5 - 1.5, 9.2, -3.2, 3, 0.5, 0.35).fill(c[1]).small();
        }
        p.box(Limb.CHEST, -2.6, -0.3, 2.1, 5.2, 1.5, 0.55).cloth(mul(c[1], 1.1f), 0);
        zip(p, mul(c[1], 0.8f), -2.65, -3, 1.2, 13);
        badge(p, 1.3, 3, -2.7, c[1]);
        p.box(Limb.HIPS, 3.9, 8.6, -3, 0.5, 1.5, 0.5).fill(STEEL).small();
        p.box(Limb.HIPS, 3.7, 9.9, -3.1, 1, 1, 0.5).fill(BRASS).small();
    }

    // ---- the gym ----

    /** Smooth cloth zipped high, a broad panel down each side and sleeve, ribbed hem, a whistle on a cord. */
    private static void trackTop(Paint p, int[] c) {
        Box[] b = body(p, c[0], 0.8, 11.8, 0.4);
        longSleeves(p, c[0], 0.42, 0.5, PLAIN);
        for (int q = 0; q < 2; q++) {
            p.box(UPPER[q], q == 0 ? -2.6 : 2.2, -2.35, -0.75, 0.4, 6.5, 1.5).fill(c[1]);
            p.box(FORE[q], q == 0 ? -2.65 : 2.25, 3.8, -0.75, 0.4, 3.9, 1.5).fill(c[1]);
            b[0].rect(q == 0 ? RIGHT : LEFT, 2, 0, 6, 15, c[1]);
        }
        b[0].rect(FRONT, 0, 7, 20, 8, c[1]).rect(BACK, 0, 7, 20, 8, c[1]);
        pair(p, FORE, 0.34, 7.6, 8.5, q -> q.cloth(c[2], 0));
        p.shell(Limb.HIPS, 0.72, 11.6, 12.7).cloth(c[2], 0);
        for (int s = -1; s <= 1; s += 2) {
            p.box(Limb.CHEST, s * 1.5 - 1.25, -0.4, -2.85, 2.5, 1.5, 0.55).cloth(c[2], 0);
            p.box(Limb.HIPS, s * 3.2 - 0.25, 9, -3, 0.5, 2, 0.35).fill(c[1]).turn(0, 0, s * 12).small();
        }
        p.box(Limb.CHEST, -2.8, -0.4, 2.1, 5.6, 1.6, 0.6).cloth(c[2], 0);
        zip(p, c[1], -2.65, -3, 0.9, 11.6);
        whistle(p, c[2]);
    }

    private static void whistle(Paint p, int cord) {
        for (int s = -1; s <= 1; s += 2) p.box(Limb.CHEST, s * 2.2 - 0.25, 0, -2.95, 0.5, 4.8, 0.3).fill(mul(cord, 1.2f)).turn(0, 0, s * 24);
        p.box(Limb.CHEST, -0.75, 4.4, -3.2, 1.5, 1, 0.6).fill(STEEL).px(FRONT, 0, 0, 0xF2F4F6).px(FRONT, 2, 1, 0x3A3C42);
    }

    /** Close on the arms, a panel of colour across the shoulders, a stopwatch's cord and a whistle. */
    private static void trainerTee(Paint p, int[] c) {
        Box[] b = body(p, c[0], 0.8, 12.6, 0.4);
        for (int f : ROUND) b[0].rect(f, 0, 0, 20, 3, c[1]);
        for (int f : new int[] {RIGHT, LEFT}) for (Box q : b) q.rect(f, 3, 0, 6, 20, c[1]);
        shortSleeves(p, c[1], 0.36, 1.9, -1, PLAIN);
        pair(p, UPPER, 0.5, 1.2, 2, q -> q.cloth(c[0], 0));
        neckBand(p, c[0]);
        whistle(p, 0xA83A32);
        b[0].rect(BACK, 5, 6, 12, 7, c[1]).rect(BACK, 5, 9, 12, 9, c[1]);
        p.box(Limb.CHEST, 1.5, 2.5, -2.65, 1, 1, 0.3).fill(c[1]).small();
        p.shell(Limb.FOREARM_L, 0.3, 7.6, 8.4).fill(0x2A2B31);
        p.box(Limb.FOREARM_L, 2.1, 7.4, -0.75, 0.6, 1.2, 1.5).fill(STEEL).small();
    }

    private static void trackPants(Paint p, int[] c) {
        legs(p, c[0], 0.42, 0.44, 10.6, 0.5, false, PLAIN);
        pair(p, SHINS, 0.3, 10.1, 11, b -> b.cloth(mul(c[0], 0.78f), 0));
        for (int i = 0; i < 2; i++) {
            p.box(THIGHS[i], i == 0 ? -2.6 : 2.25, -0.2, -0.75, 0.35, 6.3, 1.5).fill(c[1]);
            p.box(SHINS[i], i == 0 ? -2.75 : 2.4, 5.8, -0.75, 0.35, 4.6, 1.5).fill(c[1]);
        }
        p.shell(Limb.HIPS, 0.42, 9.1, 10).cloth(mul(c[0], 0.82f), 0);
        for (int s = -1; s <= 1; s += 2) p.box(Limb.HIPS, s * 0.5 - 0.25, 9.6, -2.65, 0.5, 2.3, 0.3).fill(c[1]).turn(0, 0, s * -8).hang(0.5f).small();
    }

    private static void trainers(Paint p, int[] c) {
        shoe(p, c[0], 0xE9E7E0, 2.3, 1.9, 0);
        for (Limb l : SHINS) {
            p.box(l, -2.4, 11.2, -3.6, 4.8, 0.86, 6.1).fill(0xE9E7E0).band(0, mul(c[1], 1.1f));
            p.box(l, -2.1, 9.5, 1.3, 4.2, 1, 1.1).cloth(c[1], 0);
            p.box(l, -1, 9.5, -2.1, 2, 1, 0.5).cloth(mul(c[0], 1.05f), 0);
            for (int s = -1; s <= 1; s += 2) p.box(l, s < 0 ? -2.45 : 2.05, 10.2, -1, 0.4, 1, 1.5).fill(c[1]).small();
        }
        laces(p, mul(c[0], 0.8f), 10, 2, -2.2);
    }

    // ---- home ----

    /** A soft collar, a short placket with its buttons undone, banded sleeves, hanging loose over the belt. */
    private static void polo(Paint p, int[] c) {
        Box[] b = body(p, c[0], 0.8, 12.7, 0.5);
        if (c.length > 2) for (Box q : b) weave(q, (f, i, j, was) -> j / 2 % 3 == 1 ? c[1] : was);
        shortSleeves(p, c[0], 0.5, 2.2, -1, PLAIN);
        pair(p, UPPER, 0.62, 1.6, 2.5, q -> q.cloth(c[1], 0));
        gap(b[0], 0, 3, 1.5, 1);
        for (int y = 0; y < 4; y++) p.rect(Area.BODY, UNDER, FRONT, 6, y, 9, y, mul(p.flesh, 0.95f));
        for (int s = -1; s <= 1; s += 2) {
            p.box(Limb.CHEST, s * 1.8 - 1, -0.2, -2.72, 2, 2, 0.45).cloth(mul(c[0], 1.12f), 0).turn(0, 0, s * 24).rect(FRONT, 0, 3, 3, 3, c[1]);
            p.box(Limb.HIPS, s < 0 ? -5 : 4.6, 11.4, -0.5, 0.4, 1.3, 1).fill(c[1]).small();
        }
        p.box(Limb.CHEST, -2.6, -0.3, 2.1, 5.2, 1.5, 0.55).cloth(mul(c[0], 1.12f), 0).rect(BACK, 0, 2, 10, 2, c[1]);
        p.box(Limb.CHEST, -0.5, 1.5, -2.55, 1, 2.5, 0.35).cloth(mul(c[0], 1.1f), 0);
        for (int i = 0; i < 2; i++) p.box(Limb.CHEST, -0.25, 1.9 + i, -2.7, 0.5, 0.5, 0.3).fill(c[1]).small();
        pocket(p, Limb.CHEST, c[0], 1.5, 3, -2.55, 2, 2, false);
    }

    private static void chinos(Paint p, int[] c) {
        legs(p, c[0], 0.34, 0.34, 10.6, 0.5, false, PLAIN);
        pair(p, SHINS, 0.56, 9.5, 10.7, b -> b.cloth(mul(c[0], 1.16f), 0).band(0, mul(c[0], 0.8f))); // (turned up)
        for (Limb l : SHINS) p.shell(l, 0.1, 10.5, 11.4).cloth(0x4A4E58, 0);
        trouserPockets(p, c[0]);
        belt(p, 0x6A4630, BRASS);
    }

    /** Wide and short, a drawstring, big pockets. */
    private static void croppedTrousers(Paint p, int[] c) {
        p.trousers(16, c[0]);
        p.shell(Limb.HIPS, 0.34, 9.2, 12.2).cloth(c[0], 0.3);
        pair(p, THIGHS, 0.45, -0.2, 6.2, b -> b.cloth(c[0], 0.5).taper(1.1f, 1.12f));
        pair(p, SHINS, 0.72, 5.6, 9, b -> b.cloth(c[0], 0.4));
        pair(p, SHINS, 0.84, 8, 9, b -> b.cloth(mul(c[0], 1.1f), 0));
        weave(p.shell(Limb.HIPS, 0.45, 9.1, 10.1).cloth(mul(c[0], 0.9f), 0), knit());
        for (int s = -1; s <= 1; s += 2) p.box(Limb.HIPS, s * 0.5 - 0.25, 9.6, -2.7, 0.5, 2.2, 0.3).fill(WHITE).turn(0, 0, s * -9).hang(0.5f).small();
        for (Limb l : THIGHS) p.box(l, l == Limb.THIGH_R ? -2.85 : 2.4, 1, -1.5, 0.45, 2.5, 3).cloth(mul(c[0], 1.08f), 0);
        trouserPockets(p, c[0]);
    }

    /** A round collar with a scalloped edge, gathers under the yoke, sleeves to the elbow with a frill, covered buttons. */
    private static void softBlouse(Paint p, int[] c) {
        Box[] b = body(p, c[0], 0.26, 9.6, 0.3);
        for (int i = 2; i < 16; i += 4) b[0].rect(FRONT, i, 4, i, 9, mul(c[0], 0.86f)).rect(BACK, i, 4, i, 9, mul(c[0], 0.86f));
        p.sleeves(UNDER, 11, c[0]);
        pair(p, UPPER, 0.55, -2.4, 2.8, q -> q.cloth(c[0], 0.5).taper(1.08f, 1.08f));
        pair(p, UPPER, 0.4, 2.6, 3.4, q -> q.cloth(c[1], 0));
        pair(p, UPPER, 0.8, 3.3, 4.2, q -> weave(q.cloth(c[0], 0), knit()));
        for (int s = -1; s <= 1; s += 2) for (int i = 0; i < 2; i++) p.box(Limb.CHEST, s * (1.1 + i * 1.7) - 1, -0.1 + i * 0.1, -2.72 - i * 0.05, 2, 2 - i * 0.5, 0.45).cloth(mul(c[0], 1.05f), 0).rect(FRONT, 0, 3 - i, 3, 3 - i, c[1]);
        p.box(Limb.CHEST, -3, -0.3, 2.1, 6, 2, 0.5).cloth(mul(c[0], 1.05f), 0).rect(BACK, 0, 3, 12, 3, c[1]);
        placket(p, c[0], c[1], -2.5, 2, 9.4);
        p.box(Limb.CHEST, -3.8, 3.1, -2.4, 7.6, 0.5, 0.3).fill(mul(c[0], 0.84f)).small();
    }

    /** Nearly to the ankle, in soft folds that swing, a gathered waist with a tie, a deep hem. */
    private static void longSkirt(Paint p, int[] c) {
        Weave d = c.length > 2 ? flowers(c[1], 0xC9785A) : PLAIN;
        p.wrap(Area.BODY, UNDER, 18, 23, c[0]);
        for (Area a : LEGS) p.wrap(a, UNDER, 0, 17, mul(c[0], 0.62f));
        pair(p, THIGHS, 0.03, 0, 6.2, b -> b.cloth(mul(c[0], 0.62f), 0));
        weave(p.shell(Limb.HIPS, 0.42, 9, 11.4).cloth(c[0], 0.2), d);
        weave(p.shell(Limb.HIPS, 0.55, 8.9, 9.9).cloth(mul(c[0], 0.9f), 0), knit());
        drape(p, c[0], 0.5, 11, 20.4, 7, 6, 0, true, d, b -> b.band(b.ph - 3, c.length > 2 ? mul(c[0], 0.75f) : c[1]).band(b.ph - 4, c.length > 2 ? mul(c[0], 0.75f) : c[1]));
        bow(p, c[0], -3, 9.3, false);
    }

    /** Padding sewn into squares, a stand collar, its edges bound in print, two toggles. */
    private static void quiltedVest(Paint p, int[] c) {
        Weave quilt = (f, i, j, was) -> i % 4 == 0 || j % 4 == 0 ? mul(was, 0.8f) : i % 4 == 2 && j % 4 == 2 ? mul(was, 1.12f) : was;
        closed(p, 2.5, 1);
        Box[] b = over(p, c[0], 1, 12.2, 0, 0);
        for (Box q : b) weave(q, quilt);
        gap(b[0], 0, 5, 4, 1);
        armholes(b[0]);
        for (int q = 0; q < 2; q++) p.box(UPPER[q], q == 0 ? -2.4 : 0.4, -2.9, -2.9, 2, 1, 5.8).cloth(c[1], 0);
        vee(p, c[1], 2.3, 2.6, 1, -3.3, PLAIN);
        p.box(Limb.CHEST, -3, -0.5, 2.7, 6, 1.7, 0.7).cloth(c[1], 0);
        p.box(Limb.CHEST, -0.5, 2.5, -3.35, 1, 5.6, 0.4).cloth(c[1], 0);
        p.box(Limb.HIPS, -0.5, 7.9, -3.45, 1, 4.5, 0.4).cloth(c[1], 0);
        p.shell(Limb.HIPS, 1.16, 11.8, 12.8).cloth(c[1], 0);
        for (int i = 0; i < 3; i++) p.box(i < 2 ? Limb.CHEST : Limb.HIPS, -1, 3.4 + i * 2.6, i < 2 ? -3.7 : -3.8, 2, 0.6, 0.5).fill(0x5A4028).small();
        for (int s = -1; s <= 1; s += 2) {
            weave(p.box(Limb.HIPS, s * 2.9 - 1.25, 8.7, -3.5, 2.5, 2.5, 0.5).cloth(c[0], 0), quilt).rect(FRONT, 0, 0, 4, 0, c[1]);
        }
    }

    private static Weave night(int[] c) {
        return c.length > 2 ? stars(c[1]) : stripes(3, c[1], 0.75f);
    }

    /** Loose and striped, a notched collar with piping, a pocket, big buttons. */
    private static void pyjamaTop(Paint p, int[] c) {
        Weave d = night(c);
        for (Box b : body(p, c[0], 0.85, 12.9, 0)) weave(b, d);
        longSleeves(p, c[0], 0.44, 0, d);
        pair(p, FORE, 0.62, 7, 8.4, b -> b.cloth(mul(c[0], 1.05f), 0).band(0, c[1]));
        for (int s = -1; s <= 1; s += 2) {
            p.box(Limb.CHEST, s * 1.6 - 1.25, -0.2, -2.75, 2.5, 2.5, 0.45).cloth(mul(c[0], 1.07f), 0).turn(0, 0, s * 26).rect(FRONT, 0, 4, 4, 4, c[1]);
            weave(p.box(Limb.HIPS, s * 2.6 - 1.25, 9.6, -3.15, 2.5, 2.5, 0.45).cloth(c[0], 0), d).rect(FRONT, 0, 0, 4, 0, c[1]);
        }
        p.box(Limb.CHEST, -2.8, -0.3, 2.1, 5.6, 1.5, 0.6).cloth(mul(c[0], 1.07f), 0).rect(BACK, 0, 2, 12, 2, c[1]);
        p.box(Limb.CHEST, -0.5, 1.8, -2.6, 1, 6.3, 0.35).cloth(mul(c[0], 1.06f), 0).rect(FRONT, 0, 0, 0, 12, c[1]);
        p.box(Limb.HIPS, -0.5, 7.9, -3.05, 1, 5, 0.35).cloth(mul(c[0], 1.06f), 0).rect(FRONT, 0, 0, 0, 12, c[1]);
        for (int i = 0; i < 4; i++) p.box(i < 3 ? Limb.CHEST : Limb.HIPS, -0.25, 2.6 + i * 2.2, i < 3 ? -2.8 : -3.25, 0.75, 0.75, 0.35).fill(c[1]).small();
        weave(p.box(Limb.CHEST, 1.5, 3, -2.62, 2, 2, 0.4).cloth(c[0], 0), d).rect(FRONT, 0, 0, 3, 0, c[1]);
    }

    private static void pyjamaTrousers(Paint p, int[] c) {
        legs(p, c[0], 0.5, 0.52, 11.2, 0, false, night(c));
        pair(p, SHINS, 0.8, 10.2, 11.3, b -> b.cloth(mul(c[0], 1.05f), 0).band(0, c[1]));
        for (int s = -1; s <= 1; s += 2) p.box(Limb.HIPS, s * 0.5 - 0.25, 9.6, -2.75, 0.5, 2, 0.3).fill(c[1]).turn(0, 0, s * -9).small();
    }

    private static void slippers(Paint p, int[] c) {
        Weave d = c.length > 2 ? plaid(mul(c[0], 0.5f), c[1]) : PLAIN;
        for (Limb l : SHINS) {
            p.box(l, -2.4, 11.5, -3.3, 4.8, 0.56, 5.9).fill(mul(c[0], 0.55f));
            p.box(l, -2.2, 11.2, -1.5, 4.4, 0.4, 3.9).cloth(c[1], 0);
            weave(p.box(l, -2.4, 10.1, -3.3, 4.8, 1.5, 3.1).cloth(c[0], 0), d);
            p.box(l, -2.5, 9.9, -0.9, 5, 1.4, 0.9).cloth(c[1], 0);
        }
    }

    /** Hair that won't go under a hood is pressed away; what's round the face stays. */
    private static void hood(Paint p, int rgb, int trim) {
        p.boxes.removeIf(b -> {
            if (!b.hair || b.limb != Limb.HEAD) return false;
            for (float[] q : b.corners()) if (Math.abs(q[0]) > 4.95 || q[1] < -8.9 || q[2] > 4.9 || q[1] > 0.4 || q[2] < -5.6) return true;
            return false;
        });
        for (int f : ROUND) for (int y = 0; y < 16; y++) for (int x = 0; x < 16; x++) if (f != FRONT) p.clear(Area.HEAD, OVER, f, x, y);
        p.box(Limb.HEAD, -5.5, -9.5, -5, 11, 0.6, 10.5).cloth(mul(rgb, 1.06f), 0);
        p.box(Limb.HEAD, -4, -10, -3.5, 8, 0.6, 8).cloth(mul(rgb, 1.1f), 0);
        p.box(Limb.HEAD, -5.5, -9.4, 5, 11, 10, 0.6).cloth(mul(rgb, 0.96f), 0.3);
        p.box(Limb.HEAD, -3.5, -8, 5.5, 7, 6.5, 0.6).cloth(rgb, 0);
        p.box(Limb.HEAD, -0.5, -9, 5.6, 1, 9, 0.6).cloth(mul(rgb, 0.84f), 0);
        for (int s = -1; s <= 1; s += 2) {
            p.box(Limb.HEAD, s < 0 ? -5.6 : 5, -9.3, -4.9, 0.6, 10, 10.3).cloth(rgb, 0.3);
            p.box(Limb.HEAD, s < 0 ? -5.7 : 4.7, -9, -5.5, 1, 9.3, 0.8).cloth(trim, 0);
            p.box(Limb.HEAD, s * 2.9 - 2.3, -0.1, -5.2, 4.6, 0.9, 1.2).cloth(mul(rgb, 0.95f), 0);
            p.box(Limb.CHEST, s * 1.3 - 0.25, 0.8, -3.6, 0.5, 2.5, 0.4).fill(trim).hang(0.5f).small();
        }
        p.box(Limb.HEAD, -5.7, -9.7, -6.6, 11.4, 0.6, 2.2).cloth(trim, 0).turn(6, 0, 0);
    }

    /** To the knee, its hood up with a peak, a flap with press studs, a cape behind for the air, deep welted pockets. */
    private static void raincoat(Paint p, int[] c) {
        closed(p, 0, 1);
        over(p, c[0], 1, 11.6, 0.2, 0);
        longSleeves(p, c[0], 0.8, 0.3, PLAIN);
        pair(p, FORE, 1, 6.9, 8.6, b -> b.cloth(mul(c[0], 1.06f), 0).band(0, c[1]));
        drape(p, c[0], 1.1, 11.2, 18, 8, 6, 0, true, PLAIN, q -> q.band(q.ph - 2, mul(c[0], 0.82f)));
        p.box(Limb.CHEST, -1, 0.6, -3.4, 2, 7.5, 0.5).cloth(mul(c[0], 1.07f), 0);
        p.box(Limb.HIPS, -1, 7.9, -3.5, 2, 3.8, 0.5).cloth(mul(c[0], 1.07f), 0);
        for (int i = 0; i < 5; i++) p.box(i < 3 ? Limb.CHEST : Limb.HIPS, -0.25, 1.6 + i * 2.2, -3.65, 0.5, 0.5, 0.4).fill(c[1]).small();
        p.box(Limb.CHEST, -4.6, 0.3, 2.9, 9.2, 4, 0.5).cloth(mul(c[0], 1.05f), 0).rect(BACK, 0, 7, 20, 7, mul(c[0], 0.76f));
        for (int s = -1; s <= 1; s += 2) pocket(p, Limb.HIPS, c[0], s * 3.2 - 1.25, 9, -3.5, 2.5, 2.5, true);
        hood(p, c[0], c[1]);
    }

    /** One square of light cloth over everything, arms and all, its hood up. */
    private static void poncho(Paint p, int[] c) {
        for (int f : ROUND) p.rect(Area.BODY, OVER, f, 0, 0, Area.BODY.across(f) - 1, 23, c[0]);
        p.sleeves(OVER, 13, c[0]);
        closed(p, 0, 1.1);
        flatten(p, 0.88);
        pair(p, UPPER, 0.9, -2.5, 3.2, b -> b.cloth(c[0], 0.3).taper(1.12f, 1.16f));
        pair(p, UPPER, 1.25, 2.6, 4.4, b -> b.cloth(c[0], 0).band(2, c[1]));
        p.shell(Limb.CHEST, 1.1, -0.2, 8.1).cloth(c[0], 0.3);
        p.shell(Limb.HIPS, 1.2, 7.9, 11.5).cloth(c[0], 0.3);
        drape(p, c[0], 1.25, 11.2, 16.6, 9, 4, 0, true, PLAIN, q -> q.band(q.ph - 2, c[1]).band(q.ph - 1, c[1]));
        for (int i = 0; i < 3; i++) p.box(Limb.CHEST, -0.5, 1.2 + i * 1.5, -3.35, 1, 0.5, 0.4).fill(c[1]).small();
        p.box(Limb.HIPS, -2.5, 8, -3.5, 5, 3, 0.5).cloth(mul(c[0], 1.07f), 0).rect(FRONT, 0, 0, 10, 0, c[1]);
        for (int s = -1; s <= 1; s += 2) p.box(Limb.HIPS, s < 0 ? -5.5 : 5.1, 9, -0.5, 0.4, 1, 1).fill(c[1]).small();
        hood(p, c[0], c[1]);
    }

    // ---- the old ways ----

    /** Square sleeves that hang from the arm: a pouch behind the wrist, this deep, lined. */
    private static void wideSleeves(Paint p, int rgb, int lining, double drop, Weave d) {
        p.sleeves(UNDER, 17, rgb);
        pair(p, UPPER, 0.5, -2.35, 4.2, b -> weave(b.cloth(rgb, 0.3), d));
        pair(p, FORE, 0.75, 3.7, 7.2, b -> weave(b.cloth(rgb, 0.3), d));
        pair(p, FORE, 0.62, 7, 7.5, b -> b.cloth(lining, 0));
        for (int i = 0; i < 2; i++) {
            Box b = weave(p.box(FORE[i], i == 0 ? -2.6 : -1.6, 4, 1.2, 4.2, drop, 2.2).cloth(rgb, 0.2), d);
            b.rect(FRONT, 0, 7, b.pw, b.ph - 2, lining).hang(0.3f);
        }
    }

    /** A wrapped robe to the ankles: crossed at the neck, its edge running down the left of the front, narrow enough to shorten a step. */
    private static void wrapped(Paint p, int rgb, int band, int inner, double low, Weave d, java.util.function.Consumer<Box> hem) {
        allInOne(p, mul(rgb, 0.72f), 10.6);
        for (Box b : body(p, rgb, 0.42, 12.2, 0.3)) weave(b, d);
        drape(p, rgb, 0.5, 11.4, low, 2.5, 4, 0, true, d, hem);
        p.box(Limb.SKIRT_FRONT, 1.3, 11.4, -2.82, 0.5, low - 11.5, 0.3).fill(mul(rgb, 0.68f)).turn(-2.5f, 0, 0);
        wrapFront(p, band, inner, -2.65, 8);
        p.box(Limb.CHEST, -2.2, 0.2, -2.55, 4.4, 1, 0.3).cloth(inner, 0);
    }

    private static Weave print(int[] c) {
        return switch (c[3]) {
            case 1 -> waves(c[1]);
            case 2 -> stripes(2, c[1], 0.85f);
            default -> flowers(c[1], c[2]);
        };
    }

    /** Light printed cotton, a soft narrow sash low on the hips, knotted behind. */
    private static void yukata(Paint p, int[] c) {
        Weave d = print(c);
        wrapped(p, c[0], mul(c[0], 0.9f), WHITE, 21.5, d, null);
        wideSleeves(p, c[0], mul(c[0], 0.66f), 5, d);
        p.shell(Limb.HIPS, 0.62, 8, 9.8).cloth(c[2], 0).band(1, mul(c[2], 1.25f));
        p.box(Limb.HIPS, -1, 7.6, 2.6, 2, 2, 1).cloth(mul(c[2], 1.1f), 0);
        for (int s = -1; s <= 1; s += 2) p.box(Limb.HIPS, s * 1.3 - 0.75, 8, 2.7, 1.5, 3, 0.5).cloth(c[2], 0).turn(0, 0, s * -18);
        p.box(Limb.HIPS, 2.4, 9.5, -3.1, 1.5, 2.5, 0.5).cloth(mul(c[2], 0.8f), 0).hang(0.3f).small();
    }

    /** Silk with flowers that gather at the hem and the sleeves, a broad obi with a cord tied over it, its bow flat behind, a white under-collar. */
    private static void kimono(Paint p, int[] c) {
        Weave bloom = flowers(c[1], c[2]);
        wrapped(p, c[0], mul(c[0], 1.15f), WHITE, 22.3, PLAIN, b -> {
            for (int f : ROUND) for (int j = b.ph - 9; j < b.ph; j++) for (int i = 0; i < b.across(f); i++) b.px(f, i, j, j == b.ph - 1 ? c[2] : bloom.at(f, i + (int) Math.round((b.x + 5) * 2), j, b.faces[f][j * b.across(f) + i] & 0xFFFFFF));
        });
        wideSleeves(p, c[0], c[3], 7, (f, i, j, was) -> j > 5 ? bloom.at(f, i, j, was) : was);
        Weave brocade = (f, i, j, was) -> (i / 2 + j / 2) % 4 == 0 ? mul(c[2], 1.25f) : (i / 2 - j / 2 + 40) % 4 == 0 ? mul(c[2], 0.8f) : was;
        weave(p.shell(Limb.CHEST, 0.72, 4.6, 8.1).cloth(c[2], 0), brocade).band(0, c[3]);
        weave(p.shell(Limb.HIPS, 0.74, 7.9, 9.6).cloth(c[2], 0), brocade);
        p.shell(Limb.CHEST, 0.9, 6.3, 7).fill(c[3]);
        p.box(Limb.CHEST, -0.75, 6.1, -3.3, 1.5, 1.1, 0.5).fill(mul(c[3], 1.1f)).px(FRONT, 1, 1, BRASS);
        // the bow: a drum behind, and the flap under it
        weave(p.box(Limb.CHEST, -2.5, 4.3, 2.7, 5, 3.8, 1.3).cloth(c[2], 0), brocade);
        weave(p.box(Limb.HIPS, -2, 8, 2.8, 4, 3, 0.7).cloth(mul(c[2], 0.94f), 0), brocade);
        p.box(Limb.CHEST, -2.7, 6.2, 3.8, 5.4, 0.7, 0.4).fill(c[3]);
    }

    /** Woven stripes, sleeves tied back for work, a half-width obi in a flat knot, an apron's worth of wear in it. */
    private static void plainKimono(Paint p, int[] c) {
        Weave d = print(new int[] {c[0], c[1], c[2], c[3]});
        wrapped(p, c[0], mul(c[0], 0.82f), WHITE, 22, d, null);
        p.sleeves(UNDER, 13, c[0]);
        pair(p, UPPER, 0.6, -2.35, 3.8, b -> weave(b.cloth(c[0], 0.3), d).taper(1.12f, 1.16f));
        pair(p, UPPER, 0.95, 3, 4.3, b -> b.cloth(mul(c[0], 1.12f), 0.3));
        for (int s = -1; s <= 1; s += 2) {
            p.box(Limb.CHEST, s * 3.4 - 0.5, -0.4, -2.85, 1, 5, 0.4).fill(WHITE);
            p.box(Limb.CHEST, s * 3 - 0.5, -0.4, 2.35 + (s > 0 ? 0.1 : 0), 1, 7.6, 0.4).fill(WHITE).turn(0, 0, s * 42);
            p.box(Limb.CHEST, s * 3.4 - 0.5, -0.5, -2.7, 1, 0.5, 5.4).fill(WHITE);
        }
        p.shell(Limb.CHEST, 0.66, 6, 8.1).cloth(c[2], 0).band(1, mul(c[2], 1.25f));
        p.shell(Limb.HIPS, 0.68, 7.9, 9.4).cloth(c[2], 0);
        p.box(Limb.HIPS, -2, 7.2, 2.65, 4, 1.5, 0.8).cloth(mul(c[2], 1.12f), 0);
        p.box(Limb.HIPS, -1, 6.9, 3, 2, 2.2, 0.8).cloth(c[2], 0);
    }

    /** A wrapped jacket for work: tied at the side with its own strings, straight sleeves gathered at the wrist, deep pockets. */
    private static void samue(Paint p, int[] c) {
        body(p, c[0], 0.82, 13.4, 0.5);
        longSleeves(p, c[0], 0.55, 0.5, PLAIN);
        pair(p, FORE, 0.42, 7.2, 8.4, b -> b.cloth(c[1], 0));
        wrapFront(p, c[1], WHITE, -2.65, 8);
        p.box(Limb.HIPS, -3, 7.9, -3.05, 1.5, 5.5, 0.45).cloth(c[1], 0);
        knot(p, mul(c[0], 1.15f), -3, 9, -3.4);
        for (int s = -1; s <= 1; s += 2) p.box(Limb.HIPS, s < 0 ? -5 : 4.6, 11.4, -0.5, 0.4, 2, 1).fill(c[1]).small();
        pocket(p, Limb.HIPS, c[0], 1, 9.8, -3.1, 2.5, 2.5, false);
        pocket(p, Limb.CHEST, c[0], 1.5, 4, -2.6, 2, 2, false);
        p.box(Limb.HIPS, -0.25, 7.9, 2.65, 0.5, 5.5, 0.35).fill(mul(c[0], 0.74f)).small();
    }

    private static void samueTrousers(Paint p, int[] c) {
        legs(p, c[0], 0.55, 0.55, 10.4, 0.6, false, PLAIN);
        pair(p, SHINS, 0.3, 10.1, 11, b -> b.cloth(mul(c[0], 0.78f), 0));
        for (int s = -1; s <= 1; s += 2) p.box(Limb.HIPS, s * 0.5 - 0.25, 9.6, -2.7, 0.5, 2, 0.3).fill(WHITE).small();
        for (Limb l : SHINS) p.box(l, -2, 5.6, -2.85, 4, 2, 0.45).cloth(mul(c[0], 0.9f), 0);
    }

    /** Black to the ankles with great sleeves, white at the neck, a stole of patches from the left shoulder across the body, beads at the wrist. */
    private static void robe(Paint p, int[] c) {
        wrapped(p, c[0], mul(c[0], 1.18f), WHITE, 22.3, PLAIN, null);
        wideSleeves(p, c[0], mul(c[0], 0.6f), 7.5, PLAIN);
        p.shell(Limb.HIPS, 0.56, 8.2, 9.2).cloth(mul(c[0], 1.3f), 0);
        // patches sewn together, the seams showing
        Weave patches = (f, i, j, was) -> i % 6 == 0 || j % 8 == 0 ? c[2] : was;
        weave(p.box(Limb.CHEST, 1, -0.4, -3.25, 4, 9.4, 0.5).cloth(c[1], 0), patches).turn(0, 0, 38);
        weave(p.box(Limb.CHEST, 1, -0.4, 2.55, 4, 9.4, 0.5).cloth(c[1], 0), patches).turn(0, 0, 38);
        p.box(Limb.CHEST, 1.6, -0.55, -3.1, 2.8, 0.6, 6.1).cloth(c[1], 0);
        for (int q = 0; q < 2; q++) weave(p.box(Limb.CHEST, -4.9, 5, q == 0 ? -3.2 : 2.5, 5, 3.1, 0.5).cloth(c[1], 0), patches);
        weave(p.box(Limb.CHEST, -5.05, 5, -2.9, 0.5, 3.1, 5.8).cloth(c[1], 0), patches);
        weave(p.box(Limb.HIPS, -4.9, 7.5, -3.3, 6.5, 5, 0.5).cloth(c[1], 0), patches);
        weave(p.box(Limb.HIPS, -4.9, 7.5, 2.6, 6.5, 5, 0.5).cloth(c[1], 0), patches);
        weave(p.box(Limb.HIPS, -5.1, 7.5, -3, 0.5, 5, 6).cloth(c[1], 0), patches);
        p.box(Limb.CHEST, 1.3, 2.2, -3.6, 1.5, 1.5, 0.4).fill(0xD8C8A0).px(FRONT, 1, 1, c[1]);
        p.shell(Limb.FOREARM_L, 0.15, 8.1, 8.7).fill(0x5A3A26);
        for (int i = 0; i < 3; i++) p.box(Limb.FOREARM_L, -0.9 + i, 8, -2.5, 0.7, 0.8, 0.6).fill(0x7A4E30).small();
    }

    /** Heavy white cotton, crossed deep, its skirts split at the sides, a belt tied in front with its ends hanging. */
    private static void gi(Paint p, int[] c) {
        body(p, c[0], 0.82, 13.6, 0.5);
        for (int y = 0; y < 4; y++) p.rect(Area.BODY, UNDER, FRONT, 6, y, 9, y, mul(p.flesh, 0.95f));
        p.sleeves(UNDER, 15, c[0]);
        pair(p, UPPER, 0.55, -2.35, 4.2, b -> b.cloth(c[0], 0.5));
        pair(p, FORE, 0.7, 3.7, 6.6, b -> b.cloth(c[0], 0.4).band(4, mul(c[0], 0.84f)));
        wrapFront(p, mul(c[0], 1.04f), c[0], -2.65, 8);
        p.box(Limb.HIPS, -3.2, 7.9, -3.05, 1.5, 5.6, 0.45).cloth(mul(c[0], 1.04f), 0);
        p.box(Limb.CHEST, -4, 3, 2.1, 8, 0.5, 0.35).fill(mul(c[0], 0.84f));
        for (int s = -1; s <= 1; s += 2) p.box(Limb.HIPS, s < 0 ? -5 : 4.6, 11, -0.5, 0.4, 2.6, 1).fill(mul(c[0], 0.72f)).small();
        p.shell(Limb.HIPS, 1, 8.7, 9.9).cloth(c[1], 0);
        for (int s = -1; s <= 1; s += 2) p.box(Limb.HIPS, s * 0.9 - 0.5, 9.5, -3.5, 1, 4, 0.5).cloth(c[1], 0).turn(0, 0, s * -16).hang(0.5f);
        p.box(Limb.HIPS, -1, 8.5, -3.7, 2, 1.5, 0.8).cloth(mul(c[1], 1.25f), 0);
    }

    private static void giTrousers(Paint p, int[] c) {
        legs(p, c[0], 0.5, 0.58, 10.2, 0.6, false, PLAIN);
        for (Limb l : SHINS) p.box(l, -2, 5.6, -2.85, 4, 2, 0.45).cloth(mul(c[0], 0.95f), 0);
    }

    /** Wadded cotton in broad stripes or checks, a black band down the front edges, loose square sleeves, tied with a cord. */
    private static void hanten(Paint p, int[] c) {
        Weave d = c[2] == 1 ? stripes(3, c[1], 0.8f) : plaid(c[1], 0xD9B7A0);
        flatten(p, 0.83);
        unbow(p);
        Box[] b = over(p, c[0], 1, 12.9, 0, 3);
        for (Box q : b) weave(q, d);
        p.sleeves(OVER, 14, c[0]);
        pair(p, UPPER, 0.85, -2.4, 4.2, q -> weave(q.cloth(c[0], 0), d));
        pair(p, FORE, 1.1, 3.6, 6.4, q -> weave(q.cloth(c[0], 0), d).taper(1.06f, 1.12f));
        pair(p, FORE, 1, 6.2, 6.9, q -> q.cloth(0x2A2A30, 0));
        openBand(p, 0x2A2A30, 2, -3.45, 12.9);
        for (int s = -1; s <= 1; s += 2) {
            weave(p.box(Limb.HIPS, s * 3.4 - 1.25, 9.4, -3.5, 2.5, 2.5, 0.5).cloth(mul(c[0], 1.06f), 0), d).rect(FRONT, 0, 0, 4, 0, 0x2A2A30);
            p.box(Limb.CHEST, s * 0.8 - 0.75, 5, -3.7, 1.5, 0.5, 0.4).fill(0xE0D4BE).small();
            p.box(Limb.CHEST, s * 0.5 - 0.25, 5.3, -3.75, 0.5, 2, 0.4).fill(0xE0D4BE).turn(0, 0, s * -12).hang(0.5f).small();
        }
    }

    /** A band down both edges of something worn open, and round the neck. */
    private static void openBand(Paint p, int rgb, double x, double z, double to) {
        for (int s = -1; s <= 1; s += 2) {
            p.box(Limb.CHEST, s * x - 0.75, -0.35, z, 1.5, 8.5, 0.6).cloth(rgb, 0);
            p.box(Limb.HIPS, s * x - 0.75, 7.9, z - 0.05, 1.5, to - 7.9, 0.6).cloth(rgb, 0);
            p.box(Limb.CHEST, s * x - 0.75, -0.5, z + 0.3, 1.5, 0.5, -2 * z - 0.6).cloth(rgb, 0);
        }
        p.box(Limb.CHEST, -x - 0.75, -0.45, -z - 0.6, 2 * x + 1.5, 1.6, 0.6).cloth(rgb, 0);
    }

    /** A bow tied behind goes flat under a jacket. */
    private static void unbow(Paint p) {
        p.boxes.removeIf(b -> !b.hair && (b.limb == Limb.CHEST || b.limb == Limb.HIPS) && b.middle() > 3 && b.z + b.d > 2.9);
    }

    /** Worn open over a kimono or anything else: to the thigh, great square sleeves, a white mark at each breast, a cord with tassels. */
    private static void haori(Paint p, int[] c) {
        flatten(p, 0.83);
        unbow(p);
        over(p, c[0], 0.95, 11.6, 0.3, 5);
        p.sleeves(OVER, 16, c[0]);
        pair(p, UPPER, 0.85, -2.4, 4.2, b -> b.cloth(c[0], 0.3));
        pair(p, FORE, 1.1, 3.6, 7.3, b -> b.cloth(c[0], 0.3));
        for (int i = 0; i < 2; i++) p.box(FORE[i], i == 0 ? -3 : -1.9, 4, 1.4, 4.9, 6.5, 2.4).cloth(c[0], 0.3).rect(FRONT, 0, 8, 12, 11, mul(c[0], 0.62f)).hang(0.3f);
        drape(p, c[0], 1, 11.2, 16, 5, 6, 1.7, true, PLAIN, q -> q.band(q.ph - 1, mul(c[0], 0.7f)));
        openBand(p, mul(c[0], 1.2f), 2, -3.35, 12);
        for (int s = -1; s <= 1; s += 2) {
            p.box(Limb.CHEST, s * 3.4 - 0.5, 2.5, -3.1, 1, 1, 0.3).fill(c[1]).small();
            p.box(Limb.CHEST, s * 0.7 - 0.8, 4.6, -3.6, 1.6, 0.5, 0.4).fill(WHITE);
            p.box(Limb.CHEST, s * 0.4 - 0.25, 5, -3.65, 0.5, 2.5, 0.4).fill(WHITE).turn(0, 0, s * -8).hang(0.5f);
        }
        p.box(Limb.CHEST, -0.5, 1.5, 2.9, 1, 1, 0.3).fill(c[1]).small();
    }

    /** A board on two teeth, a thong between the toes. */
    private static void geta(Paint p, int[] c) {
        for (Limb l : SHINS) {
            p.box(l, -2.3, 11, -3.3, 4.6, 0.5, 6).fill(c[0]).rect(TOP, 2, 0, 3, 11, mul(c[0], 0.9f));
            for (int i = 0; i < 2; i++) p.box(l, -2.1, 11.4, -1.9 + i * 2.7, 4.2, 0.66, 0.8).fill(mul(c[0], 0.74f));
            for (int s = -1; s <= 1; s += 2) p.box(l, s * 1.1 - 0.4, 10.5, -2.4, 0.8, 0.6, 3).fill(c[1]).turn(0, s * 20, 0);
            p.box(l, -0.25, 10.4, -2.8, 0.5, 0.8, 0.6).fill(mul(c[1], 1.3f)).small();
        }
    }

    private static void zori(Paint p, int[] c) {
        for (Area a : LEGS) p.wrap(a, UNDER, 17, 23, WHITE);
        int i = 0;
        for (Limb l : SHINS) {
            p.shell(l, 0.2 + i * 0.02, 8.9, 11.2).cloth(WHITE, 0.2);
            p.box(l, i == 0 ? -2.1 : -0.3, 10.3, -3, 2.4, 0.9, 1.4).cloth(WHITE, 0);
            p.box(l, i == 0 ? 0.7 : -2.1, 10.3, -3, 1.4, 0.9, 1.4).cloth(WHITE, 0);
            p.box(l, -2.4, 11.1, -3.3, 4.8, 0.95, 6).fill(c[0]).band(1, mul(c[0], 0.7f));
            for (int s = -1; s <= 1; s += 2) p.box(l, s * 1.2 - 0.4, 10.05, -2.5, 0.8, 0.6, 2.4).fill(c[1]).turn(0, s * 20, 0);
            i++;
        }
    }

    /** A wide cone of sedge, ribs under the weave, tied under the chin. */
    private static void sedgeHat(Paint p, int[] c) {
        press(p, -5.9);
        double[] r = {7.5, 6.5, 5.4, 3.7, 1.9};
        for (int i = 0; i < r.length; i++) disc(p, mul(c[0], 0.94f + i * 0.03f), r[i], -6.2 - i * 0.95, 1, STRAW);
        p.box(Limb.HEAD, -0.5, -10.7, -0.5, 1, 0.8, 1).fill(c[1]);
        for (int s = -1; s <= 1; s += 2) {
            p.box(Limb.HEAD, s < 0 ? -4.5 : 4.1, -5.6, -1.6, 0.4, 5.6, 0.5).fill(c[1]).small();
            p.box(Limb.HEAD, s * 2.2 - 2.2, 0, -3, 4.4, 0.4, 0.5).fill(c[1]).small();
        }
    }
}
