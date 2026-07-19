package net.vampirestudios.geogenesis_dimensions;

import java.util.Random;

/**
 * Seed-based naming helper for biomes and dimensions.
 *
 * - Biome names depend on BiomeKind + temperature/humidity.
 * - Dimension names depend on TerrainProfile + BiomeTheme + avg temperature.
 *
 * Names prefer the selected biome theme first, then use terrain profile as a
 * fallback so physical shape and biome identity can be combined freely.
 */
public final class SeedNameGenerator {

    private SeedNameGenerator() {}

    // ============================================================
    //  General helpers
    // ============================================================

    private static String pick(Random r, String[] arr) {
        return arr[r.nextInt(arr.length)];
    }

    // ============================================================
    //  Biome naming
    // ============================================================

    // Forest-style bases
    private static final String[] TEMPERATE_FOREST_BASES = {
            "Forest", "Oak Forest", "Mixed Forest", "Woodland", "Old Growth Forest", "Birchwood",
            "Oakwood", "Greenwood", "Leafy Woods", "Briar Forest", "Mosswood", "Fernwood"
    };

    private static final String[] BOREAL_FOREST_BASES = {
            "Taiga", "Spruce Forest", "Pine Forest", "Fir Forest", "Snowy Woods", "Boreal Woods",
            "Needlewood", "Cold Taiga", "Frostpine Forest", "Tamarack Woods", "Northwood", "Larch Forest"
    };

    private static final String[] TROPICAL_FOREST_BASES = {
            "Jungle", "Rainforest", "Canopy Jungle", "Vine Jungle", "Monsoon Forest", "Palm Grove",
            "Tropical Wilds", "Green Tangle", "Rainwood", "Orchid Jungle", "Bamboo Jungle", "Steamy Forest"
    };

    private static final String[] AUTUMN_FOREST_BASES = {
            "Autumn Forest", "Redleaf Forest", "Goldleaf Woods", "Copperwood", "Falling Leaves",
            "Harvest Forest", "Maple Grove", "Russet Woods", "Amberleaf Forest", "October Woods"
    };

    private static final String[] BLOSSOM_FOREST_BASES = {
            "Blossom Forest", "Cherry Grove", "Flowering Woods", "Petal Grove", "Pinkwood",
            "Spring Grove", "Blooming Forest", "Orchard Woods", "Roseleaf Grove", "Blossom Thicket"
    };

    private static final String[] MEDITERRANEAN_FOREST_BASES = {
            "Forest", "Dry Woodland", "Olive Grove", "Cypress Woods", "Sunwood", "Scrub Forest",
            "Chaparral", "Laurel Woodland", "Stone Pine Woods", "Warm Grove"
    };

    // Plains / grassland bases
    private static final String[] PLAINS_BASES = {
            "Plains", "Grassland", "Open Fields", "Prairie", "Windgrass Plains", "Pasture",
            "Rolling Fields", "Green Steppe", "Meadowplain", "Wide Grasslands"
    };

    private static final String[] PRAIRIE_BASES = {
            "Prairie", "Tallgrass Prairie", "Open Prairie", "Flower Prairie", "Wind Prairie",
            "Big Grass", "Rolling Prairie", "Golden Prairie", "Wild Prairie", "Grass Sea"
    };

    private static final String[] MEADOW_BASES = {
            "Meadow", "Wildflower Meadow", "Blooming Meadow", "Cloverfield", "Flowerfield",
            "Soft Meadow", "Bee Meadow", "Sunlit Meadow", "Herbfield", "Petal Plain"
    };

    private static final String[] SAVANNA_BASES = {
            "Savanna", "Dry Grassland", "Acacia Savanna", "Sunplain", "Golden Grassland",
            "Scrubland", "Thorn Savanna", "Dry Steppe", "Baobab Plain", "Heatgrass"
    };

    private static final String[] STEPPE_BASES = {
            "Steppe", "Open Steppe", "Cold Steppe", "Wind Steppe", "Shortgrass Steppe",
            "Stone Steppe", "Dry Prairie", "Endless Steppe", "Greygrass", "High Steppe"
    };

    // Wetlands
    private static final String[] SWAMP_BASES = {
            "Swamp", "Wetlands", "Mire", "Low Marsh", "Boggy Woods", "Murkwater",
            "Sinking Swamp", "Willow Swamp", "Peatlands", "Reed Swamp"
    };

    private static final String[] MANGROVE_BASES = {
            "Mangrove Swamp", "Mangrove Wetlands", "Rooted Coast", "Mangrove Tangle",
            "Tidal Mangroves", "Redroot Swamp", "Brackish Mangroves", "Rootwater"
    };

    private static final String[] MARSH_BASES = {
            "Marsh", "Reed Marsh", "Rush Marsh", "Lowwater Marsh", "Sedge Marsh",
            "Mudflat Marsh", "Misty Marsh", "Frog Marsh", "Floodmarsh", "Reedbeds"
    };

    private static final String[] BOG_BASES = {
            "Bog", "Peat Bog", "Moss Bog", "Sour Bog", "Blackwater Bog", "Quaking Bog",
            "Bogland", "Mire Bog", "Sphagnum Bog", "Sunken Bog"
    };

    private static final String[] FEN_BASES = {
            "Fen", "Wet Fen", "Reed Fen", "Sedge Fen", "Low Fen", "Spring Fen",
            "Misty Fen", "Peat Fen", "Clearwater Fen", "Moss Fen"
    };

    // Deserts
    private static final String[] DESERT_SANDY_BASES = {
            "Desert", "Sand Dunes", "Erg", "Dunefield", "Sand Sea", "Mirage Desert",
            "Sun Desert", "Golden Wastes", "Dry Basin", "Sandy Expanse"
    };

    private static final String[] DESERT_ROCKY_BASES = {
            "Rocky Desert", "Stony Desert", "Badlands", "Mesa Desert", "Gravel Wastes",
            "Canyon Desert", "Scrub Desert", "Stone Flats", "Dry Uplands", "Redrock Desert"
    };

    private static final String[] SEMI_ARID_GRASSLAND_BASES = {
            "Semi-Arid Grassland", "Dry Prairie", "Scrub Grassland", "Thorn Grassland",
            "Sparse Steppe", "Sunbaked Grassland", "Brushland", "Dry Savanna", "Shortgrass Plain"
    };

    private static final String[] SALT_FLATS_BASES = {
            "Salt Flats", "Salt Desert", "White Flats", "Brine Flats", "Dry Lakebed",
            "Alkali Flats", "Crystal Pan", "Salt Pan", "Bleached Flats", "Mineral Flats"
    };

    // Mountains / highlands / tundra
    private static final String[] MOUNTAIN_BASES = {
            "Mountains", "Peaks", "Highlands", "Crags", "Ridges", "Massif", "Alpine Heights",
            "Stonehorns", "Cloud Peaks", "Mountain Range", "Sky Ridges", "Uplands"
    };

    private static final String[] HIGHLANDS_BASES = {
            "Highlands", "Uplands", "Heather Highlands", "Moorland Heights", "High Moors",
            "Rolling Uplands", "Windy Highlands", "Stone Highlands", "Cloudlands", "Rough Country"
    };

    private static final String[] STONY_PEAKS_BASES = {
            "Stony Peaks", "Rocky Peaks", "Needle Peaks", "Bare Peaks", "Granite Peaks",
            "Shattered Peaks", "Knife Ridges", "Stone Teeth", "Grey Summits", "Crag Peaks"
    };

    private static final String[] TUNDRA_BASES = {
            "Tundra", "Frozen Tundra", "Snowfields", "Ice Steppe", "Polar Wastes",
            "Cold Barrens", "Rime Plains", "Frost Flats", "Bleak Tundra", "Arctic Heath"
    };

    private static final String[] VOLCANIC_MOUNTAIN_BASES = {
            "Volcanic Peaks", "Ashen Peaks", "Cinder Peaks", "Magma Highlands",
            "Basalt Peaks", "Smoking Mountains", "Caldera Peaks", "Firecrags", "Lava Ridges"
    };

    // Coasts / ocean / rivers
    private static final String[] COAST_BEACH_BASES = {
            "Beach", "Sandy Shore", "Shell Beach", "Tide Beach", "Warm Shore",
            "Driftwood Coast", "White Sands", "Pebble Beach", "Sunset Shore", "Foamstrand"
    };

    private static final String[] COAST_CLIFF_BASES = {
            "Cliffs", "Rocky Coast", "Sea Cliffs", "Wind Cliffs", "Breaker Cliffs",
            "Salt Cliffs", "Gull Cliffs", "Stone Coast", "Cliffshore", "Wavecut Coast"
    };

    private static final String[] COAST_DUNES_BASES = {
            "Dunes", "Coastal Dunes", "Marram Dunes", "Salt Dunes", "Wind Dunes",
            "Shore Dunes", "Grass Dunes", "Sandspits", "Tide Dunes", "Rolling Dunes"
    };

    private static final String[] OCEAN_TEMPERATE_BASES = {
            "Ocean", "Open Ocean", "Cold Sea", "Grey Sea", "Deepwater", "Outer Sea",
            "Rolling Ocean", "Kelp Sea", "Wide Sea", "Storm Sea"
    };

    private static final String[] OCEAN_TROPICAL_BASES = {
            "Warm Ocean", "Tropical Sea", "Coral Sea", "Lagoon Sea", "Reefwater",
            "Bluewater", "Clear Sea", "Pearl Sea", "Atoll Waters", "Sunlit Sea"
    };

    private static final String[] OCEAN_FROZEN_BASES = {
            "Frozen Ocean", "Icy Sea", "Pack Ice", "Ice Floes", "Glacial Sea",
            "Frostwater", "Polar Sea", "Rime Ocean", "Coldwater", "White Sea"
    };

    private static final String[] RIVER_BASES = {
            "River", "Slow River", "Brook", "Creek", "Stream", "Wide River",
            "Winding River", "Stony River", "Reed River", "Clearwater"
    };

    private static final String[] LAKE_BASES = {
            "Lake", "Inland Lake", "Mirror Lake", "Reed Lake", "Deep Lake",
            "Highland Lake", "Stillwater", "Blue Lake", "Mere", "Pool"
    };

    // Caves
    private static final String[] LUSH_CAVES_BASES = {
            "Lush Caves", "Overgrown Caves", "Root Caves", "Moss Caves", "Glowroot Caves",
            "Fern Caverns", "Dripping Gardens", "Undergrove", "Verdant Caverns"
    };

    private static final String[] DRIPSTONE_CAVES_BASES = {
            "Dripstone Caves", "Stony Caverns", "Stalactite Caverns", "Limestone Caves",
            "Needle Caves", "Echoing Caves", "Wetstone Caverns", "Pillar Caverns"
    };

    private static final String[] CRYSTAL_CAVES_BASES = {
            "Crystal Caves", "Geode Caverns", "Amethyst Caves", "Prism Caverns",
            "Glass Caverns", "Gem Caves", "Glittering Grottoes", "Facet Caves"
    };

    private static final String[] DEEP_DARK_BASES = {
            "Deep Dark", "Ancient Depths", "Sculk Hollows", "Silent Depths", "Dark Hollows",
            "Buried Silence", "Echo Depths", "Blackstone Deeps"
    };

    // Specials
    private static final String[] MUSHROOM_FIELDS_BASES = {
            "Mushroom Fields", "Mushroom Island", "Mycelium Fields", "Toadstool Fields",
            "Fungal Plains", "Spore Fields", "Mushroom Meadow", "Caplands", "Shroomwilds"
    };

    // Fantasy-ish
    private static final String[] GLOWING_FOREST_BASES = {
            "Glowing Forest", "Luminous Grove", "Lantern Woods", "Glimmerwood",
            "Moonlit Grove", "Starleaf Forest", "Glowbloom Woods", "Radiant Thicket"
    };

    private static final String[] SHADOW_FEN_BASES = {
            "Shadow Fen", "Dark Fen", "Dusk Fen", "Moth Fen", "Moonless Fen",
            "Still Fen", "Grey Fen", "Whisper Fen", "Night Marsh"
    };

    private static final String[] FUNGAL_FOREST_BASES = {
            "Fungal Forest", "Giant Mushroom Forest", "Mushroom Woods", "Sporewood",
            "Mycelium Forest", "Cap Forest", "Toadstool Grove", "Fungus Thicket"
    };

    private static final String[] GEODE_GARDEN_BASES = {
            "Geode Garden", "Crystal Garden", "Amethyst Garden", "Prism Garden",
            "Quartz Garden", "Facet Grove", "Gem Bloom", "Glass Garden"
    };

    // Sky / void / end-ish
    private static final String[] SKY_LUSH_BASES = {
            "Skylands", "Floating Isles", "Cloud Meadows", "Aerial Gardens", "High Isles",
            "Drifting Woods", "Skygrove", "Wind Isles", "Upper Wilds"
    };

    private static final String[] SKY_BARREN_BASES = {
            "Barren Skylands", "Shattered Isles", "Empty Aeries", "Broken Skylands",
            "Windscoured Isles", "Lonely Heights", "High Wastes", "Cloud Barrens"
    };

    private static final String[] SKY_STONY_BASES = {
            "Stony Skylands", "Rocky Isles", "Floating Crags", "Sky Ridges",
            "Stone Aeries", "Cloudstone Isles", "High Spires", "Windcut Isles"
    };

    private static final String[] VOID_MEADOW_BASES = {
            "Void Meadows", "Quiet Isles", "Silent Meadows", "Hollow Isles",
            "Starless Fields", "Empty Greens", "Null Meadows", "Still Isles"
    };

    private static final String[] END_ISLANDS_BASES = {
            "End Islands", "Outer Islands", "Chorus Isles", "Obsidian Isles",
            "Far Islands", "Ender Drifts", "Remote Isles", "Outer Rim"
    };

    // Infernal
    private static final String[] INFERNAL_WASTES_BASES = {
            "Wastes", "Ashen Wastes", "Cinder Wastes", "Burning Barrens", "Scorched Flats",
            "Smoke Wastes", "Charlands", "Infernal Barrens", "Ember Wastes"
    };

    private static final String[] INFERNAL_BASALT_BASES = {
            "Basalt Fields", "Basalt Depths", "Blackstone Fields", "Column Fields",
            "Basalt Maze", "Lava Columns", "Cinder Columns", "Foundry Flats"
    };

    private static final String[] INFERNAL_BRIMSTONE_BASES = {
            "Brimstone Flats", "Brimstone Barrens", "Sulfur Pits", "Fume Flats",
            "Caustic Wastes", "Yellow Barrens", "Smoke Flats", "Bitter Flats"
    };

    private static final String[] VARIANT_SUFFIXES = {
            "Hills", "Plateau", "Slopes", "Lowlands", "Highlands", "Bluffs", "Basin",
            "Reach", "Ridge", "Valley", "Uplands", "Hollows", "Flats", "Terraces",
            "Fold", "Marches", "Wilds", "Edge", "Rise", "Shelf", "Crown", "Fields"
    };

    /**
     * Main biome name API.
     *
     * @param r          random instance (seeded from world seed)
     * @param kind       biome type
     * @param temperature vanilla-like temp [0..2]
     * @param humidity   approximate moisture [0..1]
     * @param variant    whether to occasionally use "X Hills / X Plateau" style variants
     */
    public static String biomeName(Random r,
                                   BiomeKind kind,
                                   float temperature,
                                   float humidity,
                                   boolean variant) {

        String climatePrefix = climatePrefix(kind, temperature, humidity, r);
        String base = biomeBase(kind, r);

        // Allow "Forest Hills", "Plains Plateau", etc.
        if (variant && r.nextFloat() < 0.35f) {
            String suffix = pick(r, VARIANT_SUFFIXES);
            return base + " " + suffix;
        }

        if (!climatePrefix.isEmpty()) {
            return climatePrefix + " " + base;
        }
        return base;
    }

    private static String biomeBase(BiomeKind kind, Random r) {
        return switch (kind) {
            // Forests
            case TEMPERATE_FOREST       -> pick(r, TEMPERATE_FOREST_BASES);
            case BOREAL_FOREST          -> pick(r, BOREAL_FOREST_BASES);
            case TROPICAL_RAIN_FOREST   -> pick(r, TROPICAL_FOREST_BASES);
            case MEDITERRANEAN_FOREST   -> pick(r, MEDITERRANEAN_FOREST_BASES);
            case AUTUMN_FOREST          -> pick(r, AUTUMN_FOREST_BASES);
            case BLOSSOM_FOREST         -> pick(r, BLOSSOM_FOREST_BASES);

            // Plains / grass
            case PLAINS                 -> pick(r, PLAINS_BASES);
            case MEADOW                 -> pick(r, MEADOW_BASES);
            case PRAIRIE                -> pick(r, PRAIRIE_BASES);
            case SAVANNA                -> pick(r, SAVANNA_BASES);
            case STEPPE                 -> pick(r, STEPPE_BASES);

            // Wetlands
            case SWAMP                  -> pick(r, SWAMP_BASES);
            case MANGROVE_SWAMP         -> pick(r, MANGROVE_BASES);
            case MARSH                  -> pick(r, MARSH_BASES);
            case BOG                    -> pick(r, BOG_BASES);
            case FEN                    -> pick(r, FEN_BASES);

            // Deserts
            case DESERT_SANDY           -> pick(r, DESERT_SANDY_BASES);
            case DESERT_ROCKY           -> pick(r, DESERT_ROCKY_BASES);
            case SEMI_ARID_GRASSLAND    -> pick(r, SEMI_ARID_GRASSLAND_BASES);
            case SALT_FLATS             -> pick(r, SALT_FLATS_BASES);

            // Mountains / tundra
            case ALPINE_MOUNTAIN        -> pick(r, MOUNTAIN_BASES);
            case HIGHLANDS              -> pick(r, HIGHLANDS_BASES);
            case STONY_PEAKS            -> pick(r, STONY_PEAKS_BASES);
            case TUNDRA                 -> pick(r, TUNDRA_BASES);
            case VOLCANIC_MOUNTAIN      -> pick(r, VOLCANIC_MOUNTAIN_BASES);

            // Coasts / oceans / rivers
            case COAST_BEACH            -> pick(r, COAST_BEACH_BASES);
            case COAST_CLIFF            -> pick(r, COAST_CLIFF_BASES);
            case COAST_DUNES            -> pick(r, COAST_DUNES_BASES);
            case OCEAN_TEMPERATE        -> pick(r, OCEAN_TEMPERATE_BASES);
            case OCEAN_TROPICAL         -> pick(r, OCEAN_TROPICAL_BASES);
            case OCEAN_FROZEN           -> pick(r, OCEAN_FROZEN_BASES);
            case RIVER                  -> pick(r, RIVER_BASES);
            case LAKE                   -> pick(r, LAKE_BASES);

            // Caves
            case CAVERN_LUSH            -> pick(r, LUSH_CAVES_BASES);
            case CAVERN_DRIPSTONE       -> pick(r, DRIPSTONE_CAVES_BASES);
            case CAVERN_CRYSTAL         -> pick(r, CRYSTAL_CAVES_BASES);
            case DEEP_DARK              -> pick(r, DEEP_DARK_BASES);

            // Specials
            case MUSHROOM_FIELDS        -> pick(r, MUSHROOM_FIELDS_BASES);

            // Fantasy-ish
            case GLOWING_FOREST         -> pick(r, GLOWING_FOREST_BASES);
            case SHADOW_FEN             -> pick(r, SHADOW_FEN_BASES);
            case FUNGAL_FOREST          -> pick(r, FUNGAL_FOREST_BASES);
            case GEODE_GARDEN           -> pick(r, GEODE_GARDEN_BASES);

            // Sky / void / end-ish
            case SKY_ISLANDS_LUSH       -> pick(r, SKY_LUSH_BASES);
            case SKY_ISLANDS_BARREN     -> pick(r, SKY_BARREN_BASES);
            case SKY_ISLANDS_STONY      -> pick(r, SKY_STONY_BASES);
            case VOID_MEADOW            -> pick(r, VOID_MEADOW_BASES);
            case END_ISLANDS            -> pick(r, END_ISLANDS_BASES);

            // Infernal
            case INFERNAL_WASTES        -> pick(r, INFERNAL_WASTES_BASES);
            case INFERNAL_BASALT        -> pick(r, INFERNAL_BASALT_BASES);
            case INFERNAL_BRIMSTONE     -> pick(r, INFERNAL_BRIMSTONE_BASES);
        };
    }

    private static String climatePrefix(BiomeKind kind,
                                        float temp,
                                        float humidity,
                                        Random r) {

        // Special-cases first

        // Sky / end-ish → windswept / high / shattered
        if (kind == BiomeKind.SKY_ISLANDS_LUSH ||
            kind == BiomeKind.SKY_ISLANDS_BARREN ||
            kind == BiomeKind.SKY_ISLANDS_STONY ||
            kind == BiomeKind.END_ISLANDS) {

            String[] sky = {"Windswept", "High", "Shattered", "Floating", "Cloudborne", "Drifting",
                    "Sunlit", "Open", "Aerial", "Stormhung", "Windcut", "Starward"};
            return r.nextFloat() < 0.75f ? pick(r, sky) : "";
        }

        // Infernal → scorched / ashen / basalt
        if (kind == BiomeKind.INFERNAL_WASTES ||
            kind == BiomeKind.INFERNAL_BASALT ||
            kind == BiomeKind.INFERNAL_BRIMSTONE) {

            String[] infernal = {"Scorched", "Ashen", "Basalt", "Cindered", "Blazing", "Charred",
                    "Sulfurous", "Smoky", "Emberlit", "Furnace"};
            return pick(r, infernal);
        }

        // Deep cave → deep / dark / dripstone
        if (kind == BiomeKind.CAVERN_LUSH ||
            kind == BiomeKind.CAVERN_DRIPSTONE ||
            kind == BiomeKind.CAVERN_CRYSTAL ||
            kind == BiomeKind.DEEP_DARK) {

            String[] cave = {"Deep", "Dark", "Buried", "Hollow", "Echoing", "Subterranean",
                    "Rooted", "Gloomy", "Stonebound", "Under"};
            return r.nextFloat() < 0.7f ? pick(r, cave) : "";
        }

        // Fungal / glowing / shadow
        if (kind == BiomeKind.GLOWING_FOREST ||
            kind == BiomeKind.SHADOW_FEN ||
            kind == BiomeKind.FUNGAL_FOREST ||
            kind == BiomeKind.GEODE_GARDEN) {

            String[] magic = {"Misty", "Twilit", "Shaded", "Glowing", "Dreaming", "Luminous",
                    "Moonlit", "Whispering", "Strange", "Glimmering"};
            return r.nextFloat() < 0.6f ? pick(r, magic) : "";
        }

        // Generic climate bands (vanilla-ish)

        if (temp <= 0.15f) {
            String[] cold = {"Snowy", "Frozen", "Rimebound", "Icy", "Frosted", "Wintry",
                    "Snowbound", "Glacial"};
            return pick(r, cold);
        } else if (temp <= 0.3f) {
            String[] cool = {"Cold", "Cool", "Misty", "Northern", "Pale", "Chill", "Brisk", "Grey"};
            return r.nextFloat() < 0.8f ? pick(r, cool) : "";
        } else if (temp >= 1.0f) {
            String[] hot = {"Hot", "Arid", "Sunbaked", "Parched", "Dry", "Burning", "Hazy", "Searing"};
            return r.nextFloat() < 0.9f ? pick(r, hot) : "";
        } else if (humidity >= 0.8f) {
            String[] wet = {"Lush", "Humid", "Rainy", "Sodden", "Misty", "Damp", "Verdant", "Mossy"};
            return r.nextFloat() < 0.7f ? pick(r, wet) : "";
        }

        String[] mild = {"Mild", "Temperate", "Gentle", "Soft", "Green", "Calm", "Fair", "Quiet"};
        return r.nextFloat() < 0.3f ? pick(r, mild) : "";
    }

    // ============================================================
    //  Dimension naming
    // ============================================================

    private record DimensionLexicon(
            String[] properFragments,
            String[] epithets,
            String[] places,
            String[] relics,
            String[] titleNouns
    ) {}

    private static final String[] DIM_ANCIENT_PREFIXES = {
            "Ael", "Ar", "Ash", "Cal", "Cor", "Dun", "Eld", "Fay", "Hal", "Ith",
            "Kar", "Lor", "Mor", "Nim", "Or", "Qir", "Ral", "Sol", "Tham", "Vael",
            "Aer", "Aun", "Bel", "Caer", "Dal", "Eir", "El", "Fen", "Gor", "Ior",
            "Kael", "Lun", "Maer", "Nael", "Oryn", "Pyr", "Quen", "Ryn", "Sael", "Tor",
            "Ul", "Vyr", "Wyn", "Yl", "Zan"
    };

    private static final String[] DIM_ANCIENT_SUFFIXES = {
            "ador", "ara", "ath", "avar", "drim", "dros", "ea", "eth", "heim", "ion",
            "mere", "mor", "ora", "os", "ovar", "ryn", "thar", "um", "uun", "vale",
            "ael", "anor", "aris", "dell", "dor", "dun", "fall", "gard", "hollow",
            "isle", "lyn", "mar", "mir", "neth", "orim", "reach", "seth", "thorn",
            "tir", "vane", "ward", "wyn"
    };

    private static final String[] DIM_OLD_STYLE_PREFIXES = {
            "ab", "ad", "ambi", "ante", "circum", "co", "com", "con", "contra", "de", "den", "dis", "di", "ex", "extra",
            "in", "en", "infra", "inter", "intra", "juxta", "me", "ne", "non", "ob", "ox", "per", "post", "prae", "preter",
            "pro", "quasi", "ques", "re", "red", "retro", "se", "sed", "sen", "sin", "sod", "sub", "subter", "super", "supra",
            "tran", "trans", "ult", "ultra", "out", "outr", "aero", "ana", "apo", "astro", "bene", "dia", "ecto",
            "endo", "epi", "exo", "hemi", "holo", "iso", "meta", "neo", "para", "peri", "proto", "semi", "tele"
    };

    private static final String[] DIM_OLD_STYLE_MIDDLES = {
            "al", "am", "an", "be", "bor", "cal", "co", "de", "duo", "eth", "en", "for", "gal", "in", "kary",
            "li", "lo", "la", "mi", "ma", "mun", "nat", "net", "nor", "nit", "or", "om", "per", "rhen", "rho", "ri",
            "sic", "sit", "tan", "tor", "tri", "vi", "w", "x", "z", "ael", "bar", "bel", "cer", "del", "dor",
            "far", "fen", "hal", "hel", "ior", "len", "lum", "mir", "mor", "nyx", "pol", "quor", "sar", "thal", "var"
    };

    private static final String[] DIM_NUMBER_WORDS = {
            "Seven", "Nine", "Thirteen", "Forty", "Hundred", "First", "Last", "Twin", "Broken", "Hidden",
            "Three", "Five", "Eleven", "Seventeen", "Thirty", "Seventy", "Elder", "Final", "Forgotten",
            "Lost", "Middle", "Second", "Secret", "Sleeping", "Third"
    };

    private static final String[] DIM_COMMON_PROPER_FRAGMENTS = {
            "Amber", "Ash", "Bell", "Briar", "Cairn", "Dawn", "Deep", "Elder", "Fallow", "Glass",
            "Hearth", "Lantern", "Moss", "Moon", "Pale", "Rain", "Root", "Silver", "Star", "Stone",
            "Thorn", "Veil", "Wind", "Winter"
    };

    private static final String[] DIM_COMMON_EPITHETS = {
            "Ancient", "Bright", "Broken", "Dreaming", "Echoing", "Elder", "Far", "Forgotten",
            "Hidden", "Hollow", "Last", "Lost", "Moonlit", "Old", "Rainworn", "Rootbound",
            "Secret", "Silent", "Sleeping", "Stormbound", "Twilit", "Veiled", "Wild", "Windworn"
    };

    private static final String[] DIM_COMMON_PLACES = {
            "Basin", "Border", "Crown", "Dales", "Dominion", "Edge", "Fold", "Frontier", "Gate",
            "Hearth", "Hollows", "Marches", "Reach", "Ridges", "Rise", "Road", "Shelf", "Spine",
            "Terrace", "Vale", "Vault", "Ward", "Wilds", "Wold"
    };

    private static final String[] DIM_COMMON_RELICS = {
            "Anchor", "Bell", "Bridge", "Cairn", "Compass", "Crown", "Door", "Flame", "Gate",
            "Heart", "Horn", "Key", "Lantern", "Mask", "Mirror", "Needle", "Pillar", "Reliquary",
            "Road", "Root", "Seal", "Spire", "Stone", "Throne"
    };

    private static final String[] DIM_COMMON_TITLE_NOUNS = {
            "Beyond", "Country", "Domain", "Dream", "Expanse", "Frontier", "Gardens", "Kingdom",
            "Lands", "Lowlands", "Marches", "Province", "Realm", "Reach", "Refuge", "Rise",
            "Territory", "Threshold", "Vale", "Wilds", "World", "Wreath"
    };

    private static final DimensionLexicon OVERWORLD_LEXICON = new DimensionLexicon(
            new String[] {"Green", "Moss", "Briar", "Oak", "River", "Hearth", "Amber", "Fern"},
            new String[] {"Mild", "Old", "Verdant", "Hollow", "Rainlit", "Rootbound", "Far", "Sunwarmed"},
            new String[] {"Marches", "Reach", "Weald", "Fold", "Vale", "Country", "Wilds", "Dominion"},
            new String[] {"Crown", "Lantern", "Root", "Gate", "Stone", "Road", "Well", "Throne"},
            new String[] {"Gardens", "Frontier", "Provinces", "Lowlands", "Green", "Fields"}
    );

    private static final DimensionLexicon TROPICAL_LEXICON = new DimensionLexicon(
            new String[] {"Jade", "Orchid", "Monsoon", "Emerald", "Canopy", "Parrot", "Vine", "Rain"},
            new String[] {"Humid", "Blooming", "Canopied", "Thunderous", "Fevergreen", "Flower-Choked", "Drowned", "Lush"},
            new String[] {"Canopy", "Basin", "Greenhouse", "Tangle", "Maw", "Grove", "Delta", "Jungle"},
            new String[] {"Idol", "Bloom", "Mask", "Seed", "Drum", "Obelisk", "Temple", "Crown"},
            new String[] {"Tropics", "Rainwild", "Jungles", "Verdure", "Bloomlands", "Canopies"}
    );

    private static final DimensionLexicon ARID_LEXICON = new DimensionLexicon(
            new String[] {"Glass", "Ochre", "Salt", "Cinder", "Sun", "Mirage", "Dust", "Copper"},
            new String[] {"Sun-Scoured", "Dry", "Bleached", "Thirsting", "Wind-Carved", "Brittle", "Gold-Burned", "Empty"},
            new String[] {"Erg", "Basin", "Flats", "Exile", "March", "Waste", "Dunes", "Badlands"},
            new String[] {"Spire", "Well", "Sundial", "Caravan", "Crown", "Vault", "Obelisk", "Road"},
            new String[] {"Desert", "Droughtlands", "Saltlands", "Dunes", "Barrens", "Mesa"}
    );

    private static final DimensionLexicon FROZEN_LEXICON = new DimensionLexicon(
            new String[] {"Frost", "Rime", "Aurora", "Glacier", "Pale", "Snow", "Hoar", "Winter"},
            new String[] {"Frozen", "Rimebound", "White", "Silent", "Northmost", "Star-Cold", "Ice-Sealed", "Pale"},
            new String[] {"Shelf", "Tundra", "Waste", "Boreal", "Drift", "March", "Icefield", "Exile"},
            new String[] {"Beacon", "Crown", "Horn", "Gate", "Needle", "Lantern", "Mirror", "Reliquary"},
            new String[] {"Snowfields", "Glaciers", "Frostlands", "White", "Tundra", "Icebound"}
    );

    private static final DimensionLexicon MOUNTAIN_LEXICON = new DimensionLexicon(
            new String[] {"Granite", "Anvil", "Thunder", "Eagle", "Iron", "Storm", "Crag", "Cairn"},
            new String[] {"Jagged", "High", "Stormcut", "Stone-Crowned", "Thin-Aired", "Echoing", "Ironbound", "Sky-Bruised"},
            new String[] {"Peaks", "Teeth", "Heights", "Crown", "Spine", "Ridge", "Cliffs", "Massif"},
            new String[] {"Anvil", "Horn", "Cairn", "Bridge", "Crown", "Forge", "Bell", "Summit"},
            new String[] {"Highlands", "Peaks", "Spine", "Mountains", "Clifflands", "Summits"}
    );

    private static final DimensionLexicon SWAMP_LEXICON = new DimensionLexicon(
            new String[] {"Murk", "Willow", "Reed", "Bog", "Mire", "Lantern", "Fen", "Peat"},
            new String[] {"Misty", "Sinking", "Damp", "Mothlit", "Stagnant", "Whispering", "Green-Black", "Half-Drowned"},
            new String[] {"Mire", "Fen", "Marsh", "Sink", "Reeds", "Lowwater", "Bog", "Wetlands"},
            new String[] {"Lantern", "Root", "Mask", "Causeway", "Bell", "Hut", "Moon", "Totem"},
            new String[] {"Mires", "Fens", "Swamplands", "Boglands", "Wetlands", "Lowwater"}
    );

    private static final DimensionLexicon ARCHIPELAGO_LEXICON = new DimensionLexicon(
            new String[] {"Tide", "Pearl", "Coral", "Gull", "Azure", "Current", "Shell", "Kelp"},
            new String[] {"Tidal", "Windlashed", "Saltbright", "Islanded", "Foam-Crowned", "Stormwashed", "Blue", "Far"},
            new String[] {"Isles", "Keys", "Shoals", "Skerries", "Chain", "Atoll", "Reef", "Archipelago"},
            new String[] {"Lighthouse", "Anchor", "Crown", "Compass", "Harbor", "Conch", "Beacon", "Shipbell"},
            new String[] {"Archipelago", "Isles", "Shoals", "Sea-Reach", "Keys", "Reeflands"}
    );

    private static final DimensionLexicon CAVERN_LEXICON = new DimensionLexicon(
            new String[] {"Under", "Root", "Mica", "Drip", "Deep", "Stone", "Glow", "Hollow"},
            new String[] {"Subterranean", "Hollow", "Deep", "Root-Tangled", "Glowlit", "Buried", "Echoing", "Below"},
            new String[] {"Caverns", "Underways", "Hollows", "Vaults", "Chasms", "Deeps", "Grottoes", "Underdark"},
            new String[] {"Pillar", "Bell", "Root", "Forge", "Well", "Vault", "Lantern", "Gate"},
            new String[] {"Depths", "Caverns", "Underways", "Hollows", "Deep", "Vaults"}
    );

    private static final DimensionLexicon SKY_LEXICON = new DimensionLexicon(
            new String[] {"Cloud", "Zephyr", "Halo", "Aerie", "Gale", "Sunspire", "Wind", "Dawn"},
            new String[] {"Floating", "Windborne", "High", "Cloudbitten", "Open", "Sunlit", "Drifting", "Blue"},
            new String[] {"Aeries", "Skyfields", "Isles", "Heights", "Cloudlands", "Spindrift", "Updraft", "Skyreach"},
            new String[] {"Halo", "Bridge", "Bell", "Spire", "Feather", "Beacon", "Crown", "Wing"},
            new String[] {"Skylands", "High Isles", "Cloudlands", "Aeries", "Upper Wilds", "Floating Peaks"}
    );

    private static final DimensionLexicon CRYSTAL_SKY_LEXICON = new DimensionLexicon(
            new String[] {"Prism", "Quartz", "Opal", "Amethyst", "Glass", "Lumen", "Facet", "Gleam"},
            new String[] {"Prismatic", "Glittering", "Glass-Bright", "Ringing", "Lucent", "Faceted", "Star-Cut", "Clear"},
            new String[] {"Spires", "Isles", "Needles", "Aeries", "Shards", "Refractions", "Haloes", "Vault"},
            new String[] {"Prism", "Lens", "Crown", "Chime", "Mirror", "Shard", "Obelisk", "Halo"},
            new String[] {"Crystal Skylands", "Prism Isles", "Glass Heights", "Shardfields", "Lucent Aeries", "Opal Reach"}
    );

    private static final DimensionLexicon ABYSS_LEXICON = new DimensionLexicon(
            new String[] {"Abyss", "Blackwater", "Hadal", "Grief", "Midnight", "Silt", "Trench", "Drown"},
            new String[] {"Abyssal", "Lightless", "Pressure-Crushed", "Midnight", "Silt-Choked", "Sunken", "Cold", "Bottomless"},
            new String[] {"Trenches", "Deeps", "Blacksea", "Abyss", "Fathoms", "Gulfs", "Rifts", "Descent"},
            new String[] {"Bell", "Anchor", "Eye", "Reliquary", "Maw", "Chain", "Lantern", "Gate"},
            new String[] {"Abyss", "Trenches", "Blackwater", "Fathoms", "Deep", "Sunken Reach"}
    );

    private static final DimensionLexicon GEOTHERMAL_LEXICON = new DimensionLexicon(
            new String[] {"Sulfur", "Steam", "Magma", "Geyser", "Copper", "Ember", "Basalt", "Fumarole"},
            new String[] {"Geothermal", "Steam-Veiled", "Sulfurous", "Warm", "Pressure-Cooked", "Copper-Stained", "Smoldering", "Mineral"},
            new String[] {"Vents", "Forges", "Faults", "Caldera", "Furnaces", "Springs", "Sinks", "Chambers"},
            new String[] {"Forge", "Vent", "Valve", "Crucible", "Anvil", "Pipe", "Crown", "Engine"},
            new String[] {"Vents", "Steamworks", "Furnaces", "Geothermal Deeps", "Sulfur Vaults", "Hot Hollows"}
    );

    private static final DimensionLexicon INFERNAL_LEXICON = new DimensionLexicon(
            new String[] {"Ash", "Ember", "Cinder", "Brim", "Pyre", "Char", "Scorch", "Hell"},
            new String[] {"Scorched", "Infernal", "Ashen", "Fire-Eaten", "Red", "Blistered", "Smoke-Drowned", "Wrathful"},
            new String[] {"Barrens", "Wastes", "Kilns", "Furnace", "Crucible", "Pyres", "Scars", "Depths"},
            new String[] {"Forge", "Crown", "Gate", "Brand", "Chain", "Furnace", "Anvil", "Throne"},
            new String[] {"Wastes", "Inferno", "Cinderlands", "Ashlands", "Burning Deep", "Barrens"}
    );

    private static final DimensionLexicon BASALT_LEXICON = new DimensionLexicon(
            new String[] {"Basalt", "Blackstone", "Obsidian", "Cinder", "Magma", "Char", "Pitch", "Ruin"},
            new String[] {"Black", "Basaltic", "Columned", "Smoke-Sealed", "Cracked", "Magma-Lit", "Hard", "Iron-Dark"},
            new String[] {"Columns", "Maze", "Causeway", "Steps", "Labyrinth", "Delta", "Ridges", "Foundry"},
            new String[] {"Pillar", "Gate", "Forge", "Crown", "Chain", "Kiln", "Hammer", "Bridge"},
            new String[] {"Basalt Maze", "Blackstone Reach", "Columnlands", "Foundry", "Basalt Delta", "Dark Ridges"}
    );

    private static final DimensionLexicon BRIMSTONE_LEXICON = new DimensionLexicon(
            new String[] {"Brimstone", "Sulfur", "Yellow", "Smoke", "Pyre", "Venom", "Acid", "Cinder"},
            new String[] {"Brimstone", "Sulfuric", "Choking", "Yellow", "Smoke-Bitten", "Caustic", "Bitter", "Fire-Soured"},
            new String[] {"Pits", "Barrens", "Flats", "Vents", "Fumes", "Scald", "Waste", "Badlands"},
            new String[] {"Vent", "Mask", "Censer", "Gate", "Brand", "Crucible", "Crown", "Pit"},
            new String[] {"Brimstone Flats", "Sulfur Pits", "Fume Barrens", "Yellow Wastes", "Scaldlands", "Smoke Flats"}
    );

    private static final DimensionLexicon END_LEXICON = new DimensionLexicon(
            new String[] {"End", "Obsidian", "Chorus", "Null", "Outer", "Far", "Violet", "Starless"},
            new String[] {"Outer", "Starless", "Chorus-Haunted", "Remote", "Obsidian", "Quiet", "Strange", "Far"},
            new String[] {"Isles", "Rim", "Reach", "Voidsea", "Farlands", "Arch", "Drift", "Exile"},
            new String[] {"Gate", "Eye", "Spire", "Crown", "Pylon", "Bridge", "Anchor", "Throne"},
            new String[] {"End Isles", "Outer Rim", "Void Isles", "Far Reach", "Chorus Drift", "Obsidian Exile"}
    );

    private static final DimensionLexicon OCEAN_LEXICON = new DimensionLexicon(
            new String[] {"Coral", "Sapphire", "Tide", "Pearl", "Warm", "Reef", "Blue", "Lagoon"},
            new String[] {"Coral-Crowned", "Tropical", "Warm", "Turquoise", "Saltbright", "Living", "Clear", "Tidal"},
            new String[] {"Sea", "Reef", "Lagoon", "Shoals", "Atoll", "Bluewater", "Current", "Bloom"},
            new String[] {"Conch", "Crown", "Beacon", "Shell", "Anchor", "Garden", "Temple", "Compass"},
            new String[] {"Coral Sea", "Reeflands", "Warm Sea", "Lagoon Reach", "Bluewater", "Pearl Shoals"}
    );

    private static final DimensionLexicon VOID_LEXICON = new DimensionLexicon(
            new String[] {"Null", "Hush", "Echo", "Black", "Last", "Hollow", "Absent", "Still"},
            new String[] {"Endless", "Silent", "Empty", "Unmoored", "Starless", "Hollow", "Falling", "Unlit"},
            new String[] {"Void", "Horizon", "Nowhere", "Between", "Silence", "Drift", "Nothing", "Edge"},
            new String[] {"Eye", "Door", "Crown", "Bell", "Mirror", "Key", "Mouth", "Throne"},
            new String[] {"Void", "Empty Horizon", "Nowhere", "Silent Drift", "Between", "Hollow Sky"}
    );

    /**
     * Main dimension name API.
     */
    public static String dimensionName(Random r,
                                       TerrainProfile profile,
                                       BiomeTheme theme,
                                       float avgTemp) {
        DimensionLexicon lexicon = lexiconFor(profile, theme);
        String name = buildDimensionName(r, lexicon, avgTemp);

        if (r.nextFloat() < 0.18f) {
            name = climateDimensionName(r, profile, avgTemp, name);
        }

        return name;
    }

    private static DimensionLexicon lexiconFor(TerrainProfile profile, BiomeTheme theme) {
        String id = theme.id();
        if (id.contains("coral") || id.contains("windworn") || id.contains("reef") || id.contains("shore")) return OCEAN_LEXICON;
        if (id.contains("sunscorched") || id.contains("saltwind") || id.contains("dustfall")
                || id.contains("desert") || id.contains("dune") || id.contains("badland")) return ARID_LEXICON;
        if (id.contains("blueglass") || id.contains("aurora") || id.contains("phantom_tundra")) return FROZEN_LEXICON;
        if (id.contains("mire") || id.contains("shadow") || id.contains("marsh") || id.contains("fen")) return SWAMP_LEXICON;
        if (id.contains("crystal") || id.contains("geode") || id.contains("opal") || id.contains("amethyst")) return CRYSTAL_SKY_LEXICON;
        if (id.contains("sulfur") || id.contains("vent") || id.contains("rift") || id.contains("chasm")) return GEOTHERMAL_LEXICON;
        if (id.contains("ember") || id.contains("scarlet")) return INFERNAL_LEXICON;
        if (id.contains("brimstone")) return BRIMSTONE_LEXICON;
        if (id.contains("cinder")) return BASALT_LEXICON;
        if (id.contains("chorus") || id.contains("astral")) return END_LEXICON;
        if (id.contains("starless") || id.contains("obsidian")) return VOID_LEXICON;
        if (id.contains("aerial") || id.contains("aether") || id.contains("shale") || id.contains("celestial")) return SKY_LEXICON;
        if (id.contains("rainforest") || id.contains("mangrove")) return TROPICAL_LEXICON;
        if (id.contains("fungal") || id.contains("spore") || id.contains("mycelium") || id.contains("glowroot")) return CAVERN_LEXICON;

        return switch (profile) {
            case SKYLANDS -> SKY_LEXICON;
            case CAVERNS, STRATA -> CAVERN_LEXICON;
            case RIFTS -> GEOTHERMAL_LEXICON;
            case ABYSSAL -> ABYSS_LEXICON;
            case INFERNAL -> INFERNAL_LEXICON;
            case VOID, CRATERED -> VOID_LEXICON;
            case ARCHIPELAGO -> ARCHIPELAGO_LEXICON;
            case OCEANIC, BASINS -> OCEAN_LEXICON;
            case MOUNTAINS, HIGHLANDS, SPIRES, PLATEAUS -> MOUNTAIN_LEXICON;
            case CANYONS, DUNES -> ARID_LEXICON;
            case MARSHLAND -> SWAMP_LEXICON;
            case CHAOTIC -> pickLexiconForTheme(id);
            default -> OVERWORLD_LEXICON;
        };
    }

    private static DimensionLexicon pickLexiconForTheme(String id) {
        if (id.contains("aether")) return SKY_LEXICON;
        if (id.contains("cave") || id.contains("root")) return CAVERN_LEXICON;
        if (id.contains("rainforest")) return TROPICAL_LEXICON;
        return OVERWORLD_LEXICON;
    }

    private static String buildDimensionName(Random r, DimensionLexicon lexicon, float avgTemp) {
        return switch (r.nextInt(10)) {
            case 0 -> "The " + epithet(r, lexicon) + " " + titleNoun(r, lexicon);
            case 1 -> placeName(r, lexicon) + " " + place(r, lexicon);
            case 2 -> pick(r, DIM_NUMBER_WORDS) + " " + relic(r, lexicon);
            case 3 -> place(r, lexicon) + " of the " + epithet(r, lexicon) + " " + relic(r, lexicon);
            case 4 -> properFragment(r, lexicon) + place(r, lexicon);
            case 5 -> placeName(r, lexicon);
            case 6 -> epithet(r, lexicon) + " " + place(r, lexicon);
            case 7 -> relic(r, lexicon) + " of " + placeName(r, lexicon);
            case 8 -> titleNoun(r, lexicon) + " Beyond the " + relic(r, lexicon);
            default -> climateDescriptor(avgTemp, r) + " " + titleNoun(r, lexicon);
        };
    }

    private static String properFragment(Random r, DimensionLexicon lexicon) {
        return lexiconPick(r, lexicon.properFragments(), DIM_COMMON_PROPER_FRAGMENTS);
    }

    private static String epithet(Random r, DimensionLexicon lexicon) {
        return lexiconPick(r, lexicon.epithets(), DIM_COMMON_EPITHETS);
    }

    private static String place(Random r, DimensionLexicon lexicon) {
        return lexiconPick(r, lexicon.places(), DIM_COMMON_PLACES);
    }

    private static String relic(Random r, DimensionLexicon lexicon) {
        return lexiconPick(r, lexicon.relics(), DIM_COMMON_RELICS);
    }

    private static String titleNoun(Random r, DimensionLexicon lexicon) {
        return lexiconPick(r, lexicon.titleNouns(), DIM_COMMON_TITLE_NOUNS);
    }

    private static String lexiconPick(Random r, String[] specific, String[] common) {
        return r.nextFloat() < 0.8f ? pick(r, specific) : pick(r, common);
    }

    private static String placeName(Random r, DimensionLexicon lexicon) {
        if (r.nextFloat() < 0.45f) {
            return oldStylePlaceName(r);
        }
        return ancientName(r, lexicon);
    }

    private static String oldStylePlaceName(Random r) {
        String prefix = pick(r, DIM_OLD_STYLE_PREFIXES);
        String middle = pick(r, DIM_OLD_STYLE_MIDDLES);
        return titleCase(combineSyllables(prefix, middle));
    }

    private static String combineSyllables(String a, String b) {
        if (a.isEmpty() || b.isEmpty()) return a + b;

        char bStart = b.charAt(0);
        char aEnd = a.charAt(a.length() - 1);
        if (bStart == aEnd) b = b.substring(1);
        if (isConsonant(aEnd) && isConsonant(bStart)) {
            return a + consonantFill(aEnd) + b;
        }

        return a + b;
    }

    private static boolean isConsonant(char ch) {
        return switch (ch) {
            case 'a', 'e', 'i', 'o', 'u', 'y' -> false;
            default -> true;
        };
    }

    private static char consonantFill(char ch) {
        return ch == 'd' ? 'o' : 'u';
    }

    private static String titleCase(String text) {
        if (text.isEmpty()) return text;
        return Character.toUpperCase(text.charAt(0)) + text.substring(1);
    }

    private static String ancientName(Random r, DimensionLexicon lexicon) {
        if (r.nextFloat() < 0.35f) {
            return properFragment(r, lexicon) + pick(r, DIM_ANCIENT_SUFFIXES);
        }
        return pick(r, DIM_ANCIENT_PREFIXES) + pick(r, DIM_ANCIENT_SUFFIXES);
    }

    private static String climateDimensionName(Random r, TerrainProfile profile, float avgTemp, String fallback) {
        if (profile == TerrainProfile.INFERNAL ||
                profile == TerrainProfile.VOID ||
                profile == TerrainProfile.ABYSSAL) {
            return fallback;
        }

        String descriptor = climateDescriptor(avgTemp, r);
        if (fallback.startsWith("The ")) {
            return "The " + descriptor + " " + fallback.substring(4);
        }
        return descriptor + " " + fallback;
    }

    private static String climateDescriptor(float avgTemp, Random r) {
        if (avgTemp <= 0.15f) {
            return pick(r, new String[] {"Frozen", "Rimebound", "Snowblind", "White", "Icebound", "Glacial", "Hoarfrost", "Winter"});
        }
        if (avgTemp <= 0.35f) {
            return pick(r, new String[] {"Cold", "Pale", "Mist-Cooled", "Northern", "Grey", "Frosted", "Still", "Chill"});
        }
        if (avgTemp >= 1.1f) {
            return pick(r, new String[] {"Sun-Burned", "Fevered", "Red", "Sweltering", "Parched", "Scorched", "Blazing", "Dusty"});
        }
        if (avgTemp >= 0.85f) {
            return pick(r, new String[] {"Warm", "Golden", "Hazy", "Stormfed", "Sunlit", "Balmy", "Thunderous", "Rainwarm"});
        }
        return pick(r, new String[] {"Mild", "Twilit", "Far", "Ancient", "Green", "Quiet", "Old", "Dreaming"});
    }
}
