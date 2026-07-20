package net.vampirestudios.geogenesis_dimensions;

import java.util.Locale;
import java.util.Random;
import java.util.Set;

/**
 * Seed-based naming helper for biomes and dimensions.
 *
 * - Biome names depend on BiomeKind + temperature/humidity.
 * - Dimension names depend on TerrainShape + TerrainTraits + BiomeTheme.
 *
 * Theme semantics are inferred from the theme's biome kinds rather than from
 * theme id substrings, so renaming a theme does not change naming behavior.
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

    private static final String[] LAND_VARIANTS = {
            "Hills", "Plateau", "Slopes", "Lowlands", "Highlands", "Bluffs",
            "Basin", "Ridge", "Valley", "Uplands", "Terraces", "Fields"
    };

    private static final String[] WATER_VARIANTS = {
            "Reach", "Shelf", "Basin", "Trench", "Shoals", "Banks", "Delta", "Deeps"
    };

    private static final String[] CAVE_VARIANTS = {
            "Depths", "Hollows", "Vaults", "Grottoes", "Chambers", "Underways"
    };

    private static final String[] EXOTIC_VARIANTS = {
            "Reach", "Drift", "Crown", "Edge", "Expanse", "Fold", "Wilds"
    };

    /**
     * Main biome name API.
     */
    public static String biomeName(
            Random random,
            BiomeKind kind,
            float temperature,
            float humidity,
            boolean variant
    ) {
        String base = biomeBase(kind, random);
        if (variant && random.nextFloat() < 0.35f) {
            base += " " + variantSuffix(random, kind);
        }
        return dedupeAdjacentWords(combinePrefix(climatePrefix(kind, temperature, humidity, random), base));
    }

    private static String variantSuffix(Random random, BiomeKind kind) {
        String[] suffixes = switch (kind.category()) {
            case OCEAN, FRESHWATER, COAST -> WATER_VARIANTS;
            case CAVE -> CAVE_VARIANTS;
            case EXOTIC, VOLCANIC -> EXOTIC_VARIANTS;
            default -> LAND_VARIANTS;
        };
        return pick(random, suffixes);
    }

    private static String combinePrefix(String prefix, String base) {
        if (prefix == null || prefix.isBlank()) return base;

        String normalizedPrefix = prefix.toLowerCase(Locale.ROOT);
        String normalizedBase = base.toLowerCase(Locale.ROOT);
        if (normalizedBase.startsWith(normalizedPrefix + " ")
                || normalizedBase.contains(" " + normalizedPrefix + " ")) {
            return base;
        }
        return prefix + " " + base;
    }

    private static String biomeBase(BiomeKind kind, Random r) {
        return switch (kind) {
            case TEMPERATE_FOREST -> pick(r, TEMPERATE_FOREST_BASES);
            case BOREAL_FOREST -> pick(r, BOREAL_FOREST_BASES);
            case RAINFOREST -> pick(r, TROPICAL_FOREST_BASES);
            case DRY_FOREST -> pick(r, MEDITERRANEAN_FOREST_BASES);
            case AUTUMN_FOREST -> pick(r, AUTUMN_FOREST_BASES);
            case BLOSSOM_FOREST -> pick(r, BLOSSOM_FOREST_BASES);
            case MANGROVE_FOREST, FLOODED_FOREST -> pick(r, MANGROVE_BASES);
            case SHADOW_FOREST -> pick(r, SHADOW_FEN_BASES);
            case LUMINOUS_FOREST -> pick(r, GLOWING_FOREST_BASES);
            case FUNGAL_FOREST -> pick(r, FUNGAL_FOREST_BASES);

            case PLAINS -> pick(r, PLAINS_BASES);
            case MEADOW, ALPINE_MEADOW, HEATH -> pick(r, MEADOW_BASES);
            case PRAIRIE -> pick(r, PRAIRIE_BASES);
            case SAVANNA -> pick(r, SAVANNA_BASES);
            case STEPPE -> pick(r, STEPPE_BASES);
            case TUNDRA -> pick(r, TUNDRA_BASES);

            case SWAMP -> pick(r, SWAMP_BASES);
            case MARSH -> pick(r, MARSH_BASES);
            case BOG -> pick(r, BOG_BASES);
            case FEN -> pick(r, FEN_BASES);

            case SAND_DESERT, DUNE_COAST -> pick(r, DESERT_SANDY_BASES);
            case ROCK_DESERT, BADLANDS -> pick(r, DESERT_ROCKY_BASES);
            case SALT_FLATS -> pick(r, SALT_FLATS_BASES);
            case ASH_BARRENS -> pick(r, INFERNAL_WASTES_BASES);
            case GLASS_FIELDS -> pick(r, GEODE_GARDEN_BASES);

            case STONY_BARRENS -> pick(r, STONY_PEAKS_BASES);
            case ALPINE -> pick(r, MOUNTAIN_BASES);
            case VOLCANIC_HIGHLANDS -> pick(r, VOLCANIC_MOUNTAIN_BASES);

            case BEACH -> pick(r, COAST_BEACH_BASES);
            case ROCKY_COAST -> pick(r, COAST_CLIFF_BASES);
            case RIVER -> pick(r, RIVER_BASES);
            case LAKE -> pick(r, LAKE_BASES);

            case TEMPERATE_OCEAN, DEEP_OCEAN, KELP_SEA -> pick(r, OCEAN_TEMPERATE_BASES);
            case TROPICAL_OCEAN, REEF -> pick(r, OCEAN_TROPICAL_BASES);
            case FROZEN_OCEAN -> pick(r, OCEAN_FROZEN_BASES);
            case BRINE_SEA, ABYSSAL_SEA -> pick(r, OCEAN_TEMPERATE_BASES);

            case LUSH_CAVES, ROOT_CAVES -> pick(r, LUSH_CAVES_BASES);
            case DRIPSTONE_CAVES -> pick(r, DRIPSTONE_CAVES_BASES);
            case CRYSTAL_CAVES -> pick(r, CRYSTAL_CAVES_BASES);
            case GEODE_GARDEN -> pick(r, GEODE_GARDEN_BASES);
            case FUNGAL_CAVES -> pick(r, FUNGAL_FOREST_BASES);
            case SHADOW_CAVES -> pick(r, DEEP_DARK_BASES);

            case BASALT_FIELDS, LAVA_DELTAS -> pick(r, INFERNAL_BASALT_BASES);
            case BRIMSTONE_BARRENS -> pick(r, INFERNAL_BRIMSTONE_BASES);
            case EMBER_WASTES -> pick(r, INFERNAL_WASTES_BASES);

            case ASTRAL_MEADOW -> pick(r, VOID_MEADOW_BASES);
            case CHORUS_WASTES -> pick(r, END_ISLANDS_BASES);
            case VOID_WASTES -> pick(r, VOID_MEADOW_BASES);
            case OBSIDIAN_FIELDS -> pick(r, END_ISLANDS_BASES);
            case CRYSTAL_GARDEN -> pick(r, GEODE_GARDEN_BASES);
        };
    }

    private static String climatePrefix(BiomeKind kind,
                                        float temp,
                                        float humidity,
                                        Random r) {

        if (kind.category() == BiomeKind.Category.EXOTIC) {
            String[] exotic = {"Starward", "Hollow", "Prismatic", "Silent", "Far", "Outer", "Drifting", "Lucent"};
            return r.nextFloat() < 0.75f ? pick(r, exotic) : "";
        }

        if (kind.category() == BiomeKind.Category.VOLCANIC) {
            String[] volcanic = {"Scorched", "Ashen", "Basalt", "Cindered", "Blazing", "Charred", "Sulfurous", "Emberlit"};
            return pick(r, volcanic);
        }

        if (kind.category() == BiomeKind.Category.CAVE) {
            String[] cave = {"Deep", "Hollow", "Echoing", "Buried", "Rooted", "Subterranean", "Shadowed", "Glittering"};
            return r.nextFloat() < 0.65f ? pick(r, cave) : "";
        }

        if (kind.category() == BiomeKind.Category.OCEAN || kind.category() == BiomeKind.Category.FRESHWATER || kind.category() == BiomeKind.Category.COAST) {
            String[] water = {"Tidal", "Mist", "Salt", "Windwashed", "Blue", "Reed", "Foam", "Storm"};
            return r.nextFloat() < 0.45f ? pick(r, water) : "";
        }

        if (kind.visualResponse() == BiomeKind.VisualResponse.EXOTIC || kind.visualResponse() == BiomeKind.VisualResponse.DARK) {
            String[] magic = {"Luminous", "Moonlit", "Dusk", "Strange", "Pale", "Whispering", "Glimmering", "Veiled"};
            return r.nextFloat() < 0.55f ? pick(r, magic) : "";
        }

        if (temp <= 0.15f || kind.temperature() == BiomeKind.Temperature.FROZEN) {
            String[] cold = {"Frozen", "Snowy", "Cold", "Rime", "Frosted", "Glacial", "Pale", "Winter"};
            return r.nextFloat() < 0.55f ? pick(r, cold) : "";
        }
        if (temp >= 1.25f || kind.moisture() == BiomeKind.Moisture.PARCHED) {
            String[] hot = {"Sun-Burned", "Dry", "Parched", "Scorched", "Golden", "Dusty", "Bleached", "Red"};
            return r.nextFloat() < 0.55f ? pick(r, hot) : "";
        }
        if (humidity >= 0.85f) {
            String[] wet = {"Rainy", "Misty", "Wet", "Verdant", "Lush", "Mossy", "Damp", "Green"};
            return r.nextFloat() < 0.45f ? pick(r, wet) : "";
        }
        return "";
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
            // place nouns only - words like "Between"/"Nothing" break "<place> of the ..." patterns
            new String[] {"Void", "Horizon", "Verge", "Expanse", "Silence", "Drift", "Hush", "Edge"},
            new String[] {"Eye", "Door", "Crown", "Bell", "Mirror", "Key", "Mouth", "Throne"},
            new String[] {"Void", "Empty Horizon", "Nowhere", "Silent Drift", "Between", "Hollow Sky"}
    );

    /**
     * Main dimension name API.
     */
    public static String dimensionName(
            Random random,
            TerrainShape shape,
            Set<TerrainTrait> traits,
            BiomeTheme theme,
            float averageTemperature
    ) {
        DimensionLexicon lexicon = lexiconFor(shape, traits, theme);
        String name = buildDimensionName(random, lexicon, averageTemperature);
        ThemeSignals signals = ThemeSignals.from(theme);

        if (random.nextFloat() < 0.18f && !signals.infernal() && !signals.voidLike() && !signals.abyssal()) {
            name = climateDimensionName(random, averageTemperature, name);
        }
        return dedupeAdjacentWords(name);
    }

    /**
     * Independently rolled parts can collide into "Hollow Hollows" or
     * "The Hollow Hollow Sky"; keep only the later, usually more specific word.
     */
    private static String dedupeAdjacentWords(String name) {
        String[] words = name.split(" ");
        StringBuilder out = new StringBuilder();
        String previous = null;
        for (String word : words) {
            if (previous != null) {
                String a = previous.toLowerCase(Locale.ROOT);
                String b = word.toLowerCase(Locale.ROOT);
                if (b.equals(a) || (a.length() >= 4 && b.startsWith(a))) {
                    // replace the previous word with this one ("Hollow Hollows" -> "Hollows")
                    out.setLength(out.length() - previous.length());
                    out.append(word);
                    previous = word;
                    continue;
                }
            }
            if (!out.isEmpty()) out.append(' ');
            out.append(word);
            previous = word;
        }
        return out.toString();
    }

    private static DimensionLexicon lexiconFor(
            TerrainShape shape,
            Set<TerrainTrait> traits,
            BiomeTheme theme
    ) {
        ThemeSignals signals = ThemeSignals.from(theme);

        if (signals.infernal()) return INFERNAL_LEXICON;
        if (signals.brimstone()) return BRIMSTONE_LEXICON;
        if (signals.basaltic()) return BASALT_LEXICON;
        if (signals.abyssal()) return ABYSS_LEXICON;
        if (signals.voidLike()) return VOID_LEXICON;
        if (signals.endLike()) return END_LEXICON;
        if (signals.crystalline()) return CRYSTAL_SKY_LEXICON;
        if (signals.geothermal()) return GEOTHERMAL_LEXICON;
        if (signals.frozen()) return FROZEN_LEXICON;
        if (signals.tropical()) return TROPICAL_LEXICON;
        if (signals.wetland()) return SWAMP_LEXICON;
        if (signals.aquatic()) return OCEAN_LEXICON;
        if (signals.arid()) return ARID_LEXICON;
        if (signals.fungal() || signals.cavernBiased()) return CAVERN_LEXICON;

        if (traits.contains(TerrainTrait.ARCHIPELAGIC)) return ARCHIPELAGO_LEXICON;
        if (traits.contains(TerrainTrait.OCEANIC)) return OCEAN_LEXICON;
        if (traits.contains(TerrainTrait.DUNED) || traits.contains(TerrainTrait.CANYONED)) return ARID_LEXICON;
        if (traits.contains(TerrainTrait.MOUNTAINOUS)
                || traits.contains(TerrainTrait.HIGHLAND)
                || traits.contains(TerrainTrait.SPIRED)
                || traits.contains(TerrainTrait.CLIFFED)) {
            return MOUNTAIN_LEXICON;
        }

        return switch (shape) {
            case FLOATING_ISLANDS, FRAGMENTED, COLUMNAR, CEILING -> SKY_LEXICON;
            case CAVERNOUS, POCKETED, TUBULAR, CELLULAR, INTERIOR -> CAVERN_LEXICON;
            case VOID -> VOID_LEXICON;
            default -> OVERWORLD_LEXICON;
        };
    }

    private record ThemeSignals(
            boolean infernal,
            boolean brimstone,
            boolean basaltic,
            boolean abyssal,
            boolean voidLike,
            boolean endLike,
            boolean crystalline,
            boolean geothermal,
            boolean frozen,
            boolean tropical,
            boolean wetland,
            boolean aquatic,
            boolean arid,
            boolean fungal,
            boolean cavernBiased
    ) {
        static ThemeSignals from(BiomeTheme theme) {
            var biomes = theme.allBiomes();
            int total = Math.max(1, biomes.size());
            int volcanic = 0;
            int cave = 0;
            int wetland = 0;
            int aquatic = 0;
            int arid = 0;
            int frozen = 0;
            boolean brimstone = false;
            boolean basaltic = false;
            boolean abyssal = false;
            boolean voidLike = false;
            boolean endLike = false;
            boolean crystalline = false;
            boolean geothermal = false;
            boolean tropical = false;
            boolean fungal = false;

            for (BiomeKind kind : biomes) {
                switch (kind.category()) {
                    case VOLCANIC -> volcanic++;
                    case CAVE -> cave++;
                    case WETLAND -> wetland++;
                    case OCEAN, FRESHWATER, COAST -> aquatic++;
                    case ARID -> arid++;
                    default -> { }
                }
                if (kind.temperature() == BiomeKind.Temperature.FROZEN
                        || kind.temperature() == BiomeKind.Temperature.COLD) frozen++;

                brimstone |= kind == BiomeKind.BRIMSTONE_BARRENS;
                basaltic |= kind == BiomeKind.BASALT_FIELDS || kind == BiomeKind.LAVA_DELTAS;
                abyssal |= kind == BiomeKind.ABYSSAL_SEA || kind == BiomeKind.BRINE_SEA;
                voidLike |= kind == BiomeKind.VOID_WASTES || kind == BiomeKind.OBSIDIAN_FIELDS;
                endLike |= kind == BiomeKind.CHORUS_WASTES;
                crystalline |= kind == BiomeKind.CRYSTAL_CAVES
                        || kind == BiomeKind.GEODE_GARDEN
                        || kind == BiomeKind.CRYSTAL_GARDEN
                        || kind == BiomeKind.GLASS_FIELDS;
                geothermal |= kind == BiomeKind.VOLCANIC_HIGHLANDS
                        || kind == BiomeKind.BRIMSTONE_BARRENS
                        || kind == BiomeKind.LAVA_DELTAS;
                tropical |= kind == BiomeKind.RAINFOREST
                        || kind == BiomeKind.MANGROVE_FOREST
                        || kind == BiomeKind.TROPICAL_OCEAN
                        || kind == BiomeKind.REEF;
                fungal |= kind == BiomeKind.FUNGAL_FOREST || kind == BiomeKind.FUNGAL_CAVES;
            }

            return new ThemeSignals(
                    volcanic * 2 >= total || biomes.contains(BiomeKind.EMBER_WASTES),
                    brimstone,
                    basaltic,
                    abyssal,
                    voidLike,
                    endLike,
                    crystalline,
                    geothermal,
                    frozen * 2 >= total,
                    tropical,
                    wetland * 2 >= total,
                    aquatic * 2 >= total,
                    arid * 2 >= total,
                    fungal,
                    cave * 2 >= total
            );
        }
    }

    /** Counting words that need a plural relic: "Nine Lanterns", not "Nine Lantern". */
    private static final Set<String> PLURAL_NUMBER_WORDS = Set.of(
            "Seven", "Nine", "Thirteen", "Forty", "Hundred", "Twin",
            "Three", "Five", "Eleven", "Seventeen", "Thirty", "Seventy"
    );

    private static String buildDimensionName(Random r, DimensionLexicon lexicon, float avgTemp) {
        return switch (r.nextInt(12)) {
            case 0 -> "The " + epithet(r, lexicon) + " " + titleNoun(r, lexicon);
            case 1 -> placeName(r, lexicon) + " " + place(r, lexicon);
            case 2 -> numberedRelic(r, lexicon);
            case 3 -> "The " + titleNoun(r, lexicon) + " of " + placeName(r, lexicon);
            case 4 -> compoundPlace(r, lexicon);
            case 5 -> placeName(r, lexicon);
            case 6 -> epithet(r, lexicon) + " " + place(r, lexicon);
            case 7 -> relic(r, lexicon) + " of " + placeName(r, lexicon);
            case 8 -> titleNoun(r, lexicon) + " Beyond the " + relic(r, lexicon);
            case 9 -> possessiveName(r, lexicon);
            case 10 -> epithet(r, lexicon) + " " + placeName(r, lexicon);
            default -> climateDescriptor(avgTemp, r) + " " + titleNoun(r, lexicon);
        };
    }

    /** "Vaeldor's Reach", "Morthaneth's Lantern" - a coined name owning a place or relic. */
    private static String possessiveName(Random r, DimensionLexicon lexicon) {
        String owner = placeName(r, lexicon);
        String possessive = owner.endsWith("s") ? owner + "'" : owner + "'s";
        String owned = r.nextBoolean() ? place(r, lexicon) : relic(r, lexicon);
        return possessive + " " + owned;
    }

    private static String numberedRelic(Random r, DimensionLexicon lexicon) {
        String number = pick(r, DIM_NUMBER_WORDS);
        String relic = relic(r, lexicon);
        return number + " " + (PLURAL_NUMBER_WORDS.contains(number) ? pluralize(relic) : relic);
    }

    private static String pluralize(String noun) {
        if (noun.endsWith("y") && noun.length() > 1 && isConsonant(noun.charAt(noun.length() - 2))) {
            return noun.substring(0, noun.length() - 1) + "ies";
        }
        if (noun.endsWith("s") || noun.endsWith("x") || noun.endsWith("ch") || noun.endsWith("sh")) {
            return noun + "es";
        }
        return noun + "s";
    }

    /** "Moss" + "Marches" -> "Mossmarches" (one compound word, not "MossMarches"). */
    private static String compoundPlace(Random r, DimensionLexicon lexicon) {
        String fragment = properFragment(r, lexicon).toLowerCase(Locale.ROOT);
        String place = place(r, lexicon).toLowerCase(Locale.ROOT);
        if (place.startsWith(fragment)) {
            return titleCase(place);
        }
        if (place.charAt(0) == fragment.charAt(fragment.length() - 1)) {
            place = place.substring(1);
        }
        return titleCase(fragment + place);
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
        // vary the bridging vowel by the consonant it follows, so coined names
        // don't all share the same "-u-" sound
        return switch (ch) {
            case 'b', 'd', 'p' -> 'o';
            case 'k', 'g', 'q' -> 'a';
            case 'l', 'r', 'n', 'm' -> 'e';
            case 't', 's', 'x', 'z' -> 'i';
            default -> 'u';
        };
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

    private static String climateDimensionName(Random random, float averageTemperature, String fallback) {
        String descriptor = climateDescriptor(averageTemperature, random);
        if (fallback.startsWith("The ")) {
            return "The " + descriptor + " " + fallback.substring(4);
        }
        return combinePrefix(descriptor, fallback);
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