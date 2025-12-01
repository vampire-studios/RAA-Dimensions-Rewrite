package net.vampirestudios.raa_dimensions;

import java.util.Random;

/**
 * Seed-based naming helper for biomes and dimensions.
 *
 * - Biome names depend on BiomeKind + temperature/humidity.
 * - Dimension names depend on DimensionKind + avg temperature.
 *
 * All names are Minecraft-ish and type-aware
 * (e.g. skylands never get "Swamp", infernal never gets "Skylands").
 */
public final class SeedNameGenerator {

    private SeedNameGenerator() {}

    // ============================================================
    //  General helpers
    // ============================================================

    /** Deterministic short hash helper, useful for IDs. */
    public static String shortHash(long seed) {
        long x = seed ^ (seed >>> 33);
        x *= 0xff51afd7ed558ccdL;
        x ^= (x >>> 33);
        x *= 0xc4ceb9fe1a85ec53L;
        x ^= (x >>> 33);
        long positive = x & 0x7fffffffffffffffL;
        String base = Long.toString(positive, 36);
        return base.length() > 6 ? base.substring(0, 6) : base;
    }

    private static String pick(Random r, String[] arr) {
        return arr[r.nextInt(arr.length)];
    }

    // ============================================================
    //  Biome naming
    // ============================================================

    // Forest-style bases
    private static final String[] TEMPERATE_FOREST_BASES = {
            "Forest", "Oak Forest", "Mixed Forest"
    };

    private static final String[] BOREAL_FOREST_BASES = {
            "Taiga", "Spruce Forest", "Pine Forest"
    };

    private static final String[] TROPICAL_FOREST_BASES = {
            "Jungle", "Rainforest"
    };

    private static final String[] AUTUMN_FOREST_BASES = {
            "Autumn Forest", "Redleaf Forest"
    };

    private static final String[] BLOSSOM_FOREST_BASES = {
            "Blossom Forest", "Cherry Grove"
    };

    // Plains / grassland bases
    private static final String[] PLAINS_BASES = {
            "Plains", "Grassland"
    };

    private static final String[] MEADOW_BASES = {
            "Meadow", "Wildflower Meadow"
    };

    private static final String[] SAVANNA_BASES = {
            "Savanna", "Dry Grassland"
    };

    private static final String[] STEPPE_BASES = {
            "Steppe", "Open Steppe"
    };

    // Wetlands
    private static final String[] SWAMP_BASES = {
            "Swamp", "Wetlands"
    };

    private static final String[] MANGROVE_BASES = {
            "Mangrove Swamp", "Mangrove Wetlands"
    };

    private static final String[] MARSH_BASES = {
            "Marsh", "Reed Marsh"
    };

    private static final String[] BOG_BASES = {
            "Bog", "Peat Bog"
    };

    private static final String[] FEN_BASES = {
            "Fen", "Wet Fen"
    };

    // Deserts
    private static final String[] DESERT_SANDY_BASES = {
            "Desert", "Sand Dunes"
    };

    private static final String[] DESERT_ROCKY_BASES = {
            "Rocky Desert", "Stony Desert"
    };

    private static final String[] SALT_FLATS_BASES = {
            "Salt Flats", "Salt Desert"
    };

    // Mountains / highlands / tundra
    private static final String[] MOUNTAIN_BASES = {
            "Mountains", "Peaks", "Highlands"
    };

    private static final String[] STONY_PEAKS_BASES = {
            "Stony Peaks", "Rocky Peaks"
    };

    private static final String[] TUNDRA_BASES = {
            "Tundra", "Frozen Tundra"
    };

    private static final String[] VOLCANIC_MOUNTAIN_BASES = {
            "Volcanic Peaks", "Ashen Peaks"
    };

    // Coasts / ocean / rivers
    private static final String[] COAST_BEACH_BASES = {
            "Beach", "Sandy Shore"
    };

    private static final String[] COAST_CLIFF_BASES = {
            "Cliffs", "Rocky Coast"
    };

    private static final String[] COAST_DUNES_BASES = {
            "Dunes", "Coastal Dunes"
    };

    private static final String[] OCEAN_TEMPERATE_BASES = {
            "Ocean", "Open Ocean"
    };

    private static final String[] OCEAN_TROPICAL_BASES = {
            "Warm Ocean", "Tropical Sea"
    };

    private static final String[] OCEAN_FROZEN_BASES = {
            "Frozen Ocean", "Icy Sea"
    };

    private static final String[] RIVER_BASES = {
            "River", "Slow River"
    };

    private static final String[] LAKE_BASES = {
            "Lake", "Inland Lake"
    };

    // Caves
    private static final String[] LUSH_CAVES_BASES = {
            "Lush Caves", "Overgrown Caves"
    };

    private static final String[] DRIPSTONE_CAVES_BASES = {
            "Dripstone Caves", "Stony Caverns"
    };

    private static final String[] CRYSTAL_CAVES_BASES = {
            "Crystal Caves", "Geode Caverns"
    };

    private static final String[] DEEP_DARK_BASES = {
            "Deep Dark"
    };

    // Specials
    private static final String[] MUSHROOM_FIELDS_BASES = {
            "Mushroom Fields", "Mushroom Island"
    };

    // Fantasy-ish
    private static final String[] GLOWING_FOREST_BASES = {
            "Glowing Forest", "Luminous Grove"
    };

    private static final String[] SHADOW_FEN_BASES = {
            "Shadow Fen", "Dark Fen"
    };

    private static final String[] FUNGAL_FOREST_BASES = {
            "Fungal Forest", "Giant Mushroom Forest"
    };

    private static final String[] GEODE_GARDEN_BASES = {
            "Geode Garden", "Crystal Garden"
    };

    // Sky / void / end-ish
    private static final String[] SKY_LUSH_BASES = {
            "Skylands", "Floating Isles"
    };

    private static final String[] SKY_BARREN_BASES = {
            "Barren Skylands", "Shattered Isles"
    };

    private static final String[] SKY_STONY_BASES = {
            "Stony Skylands", "Rocky Isles"
    };

    private static final String[] VOID_MEADOW_BASES = {
            "Void Meadows", "Quiet Isles"
    };

    private static final String[] END_ISLANDS_BASES = {
            "End Islands", "Outer Islands"
    };

    // Infernal
    private static final String[] INFERNAL_WASTES_BASES = {
            "Wastes", "Ashen Wastes"
    };

    private static final String[] INFERNAL_BASALT_BASES = {
            "Basalt Fields", "Basalt Depths"
    };

    private static final String[] INFERNAL_BRIMSTONE_BASES = {
            "Brimstone Flats", "Brimstone Barrens"
    };

    private static final String[] VARIANT_SUFFIXES = {
            "Hills", "Plateau", "Slopes", "Lowlands", "Highlands"
    };

    /**
     * Main biome name API.
     *
     * @param r          random instance (seeded from world seed)
     * @param kind       biome archetype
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
            case MEDITERRANEAN_FOREST   -> "Forest";
            case AUTUMN_FOREST          -> pick(r, AUTUMN_FOREST_BASES);
            case BLOSSOM_FOREST         -> pick(r, BLOSSOM_FOREST_BASES);

            // Plains / grass
            case PLAINS                 -> pick(r, PLAINS_BASES);
            case MEADOW                 -> pick(r, MEADOW_BASES);
            case PRAIRIE                -> "Prairie";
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
            case SEMI_ARID_GRASSLAND    -> "Semi-Arid Grassland";
            case SALT_FLATS             -> pick(r, SALT_FLATS_BASES);

            // Mountains / tundra
            case ALPINE_MOUNTAIN        -> pick(r, MOUNTAIN_BASES);
            case HIGHLANDS              -> "Highlands";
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

            String[] sky = {"Windswept", "High", "Shattered", "Floating"};
            return r.nextFloat() < 0.75f ? pick(r, sky) : "";
        }

        // Infernal → scorched / ashen / basalt
        if (kind == BiomeKind.INFERNAL_WASTES ||
            kind == BiomeKind.INFERNAL_BASALT ||
            kind == BiomeKind.INFERNAL_BRIMSTONE) {

            String[] infernal = {"Scorched", "Ashen", "Basalt"};
            return pick(r, infernal);
        }

        // Deep cave → deep / dark / dripstone
        if (kind == BiomeKind.CAVERN_LUSH ||
            kind == BiomeKind.CAVERN_DRIPSTONE ||
            kind == BiomeKind.CAVERN_CRYSTAL ||
            kind == BiomeKind.DEEP_DARK) {

            String[] cave = {"Deep", "Dark"};
            return r.nextFloat() < 0.7f ? pick(r, cave) : "";
        }

        // Fungal / glowing / shadow
        if (kind == BiomeKind.GLOWING_FOREST ||
            kind == BiomeKind.SHADOW_FEN ||
            kind == BiomeKind.FUNGAL_FOREST ||
            kind == BiomeKind.GEODE_GARDEN) {

            String[] magic = {"Misty", "Twilit", "Shaded", "Glowing"};
            return r.nextFloat() < 0.6f ? pick(r, magic) : "";
        }

        // Generic climate bands (vanilla-ish)

        if (temp <= 0.15f) {
            String[] cold = {"Snowy", "Frozen"};
            return pick(r, cold);
        } else if (temp <= 0.3f) {
            String[] cool = {"Cold", "Cool"};
            return r.nextFloat() < 0.8f ? pick(r, cool) : "";
        } else if (temp >= 1.0f) {
            String[] hot = {"Hot", "Arid"};
            return r.nextFloat() < 0.9f ? pick(r, hot) : "";
        } else if (humidity >= 0.8f) {
            String[] wet = {"Lush", "Humid"};
            return r.nextFloat() < 0.7f ? pick(r, wet) : "";
        }

        String[] mild = {"Mild", "Temperate"};
        return r.nextFloat() < 0.3f ? pick(r, mild) : "";
    }

    // ============================================================
    //  Dimension naming
    // ============================================================

    private static final String[] DIM_OVERWORLD_THEMES = {
            "Highlands", "Lowlands", "Frontier", "Expanse", "Wilds"
    };

    private static final String[] DIM_TROPICAL_THEMES = {
            "Jungles", "Rainforest", "Tropics"
    };

    private static final String[] DIM_ARID_THEMES = {
            "Desert", "Dunes", "Mesa", "Badlands"
    };

    private static final String[] DIM_FROZEN_THEMES = {
            "Tundra", "Frozen Sea", "Snowfields"
    };

    private static final String[] DIM_MOUNTAIN_THEMES = {
            "Peaks", "Mountains", "Cliffs"
    };

    private static final String[] DIM_SWAMP_THEMES = {
            "Swamplands", "Marshes", "Wetlands"
    };

    private static final String[] DIM_ARCHIPELAGO_THEMES = {
            "Isles", "Islands", "Archipelago"
    };

    private static final String[] DIM_CAVERN_THEMES = {
            "Caverns", "Depths", "Underways", "Deep Caves"
    };

    private static final String[] DIM_SKY_THEMES = {
            "Skylands", "High Isles", "Floating Peaks"
    };

    private static final String[] DIM_SKY_BARREN_THEMES = {
            "Shattered Skylands", "Barren Isles"
    };

    private static final String[] DIM_SKY_CRYSTAL_THEMES = {
            "Crystal Skylands", "Glittering Isles"
    };

    private static final String[] DIM_INFERNAL_THEMES = {
            "Wastes", "Depths", "Barrens"
    };

    private static final String[] DIM_END_THEMES = {
            "End Isles", "Outer Islands", "Void Isles"
    };

    private static final String[] DIM_OCEANIC_THEMES = {
            "Sea", "Ocean", "Trenches"
    };

    private static final String[] DIM_VOID_THEMES = {
            "Void", "Endless Sky", "Horizon"
    };

    /**
     * Main dimension name API.
     */
    public static String dimensionName(Random r,
                                       DimensionKind kind,
                                       float avgTemp) {
        return switch (kind) {
            // Overworld variants
            case OVERWORLD_TEMPERATE   -> overworldDimName(r, avgTemp);
            case OVERWORLD_TROPICAL    -> tropicalDimName(r);
            case OVERWORLD_ARID        -> aridDimName(r);
            case OVERWORLD_FROZEN      -> frozenDimName(r);
            case OVERWORLD_MOUNTAINOUS -> mountainousDimName(r);
            case OVERWORLD_SWAMPY      -> swampDimName(r);
            case OVERWORLD_ARCHIPELAGO -> archipelagoDimName(r);
            case OVERWORLD_CAVERN_WORLD-> cavernWorldDimName(r);

            // Skylands
            case SKYLANDS_LUSH         -> skylandsLushDimName(r);
            case SKYLANDS_STONY        -> skylandsStonyDimName(r);
            case SKYLANDS_BARREN       -> skylandsBarrenDimName(r);
            case SKYLANDS_CRYSTAL      -> skylandsCrystalDimName(r);

            // Cavern / deep
            case CAVERN_LUSH           -> cavernLushDimName(r);
            case CAVERN_ABYSSAL        -> cavernAbyssDimName(r);
            case CAVERN_GEOTHERMAL     -> cavernGeoDimName(r);

            // Infernal
            case INFERNAL_CLASSIC      -> infernalClassicDimName(r);
            case INFERNAL_BASALT       -> infernalBasaltDimName(r);
            case INFERNAL_BRIMSTONE    -> infernalBrimstoneDimName(r);

            // End-like
            case END_ISLANDS           -> endIslandsDimName(r);
            case END_OUTER_VOID        -> endOuterVoidDimName(r);

            // Oceanic
            case OCEANIC_TRENCHES      -> oceanicTrenchesDimName(r, avgTemp);
            case OCEANIC_CORAL_SEA     -> coralSeaDimName(r);

            // Void / surreal
            case VOID_EMPTY            -> voidEmptyDimName(r);
            case VOID_SKY              -> voidSkyDimName(r);
        };
    }

    // ----- Overworld-like -----

    private static String overworldDimName(Random r, float temp) {
        String climate = climatePrefix(BiomeKind.PLAINS, temp, 0.5f, r);
        String theme = pick(r, DIM_OVERWORLD_THEMES);
        return climate.isEmpty() ? theme : climate + " " + theme;
    }

    private static String tropicalDimName(Random r) {
        String[] prefix = {"Tropical", "Lush"};
        String pre = r.nextFloat() < 0.7f ? pick(r, prefix) + " " : "";
        return pre + pick(r, DIM_TROPICAL_THEMES);
    }

    private static String aridDimName(Random r) {
        String[] prefix = {"Arid", "Hot", "Dry"};
        String pre = pick(r, prefix) + " ";
        return pre + pick(r, DIM_ARID_THEMES);
    }

    private static String frozenDimName(Random r) {
        String[] prefix = {"Frozen", "Snowy", "Icy"};
        String pre = pick(r, prefix) + " ";
        return pre + pick(r, DIM_FROZEN_THEMES);
    }

    private static String mountainousDimName(Random r) {
        String[] prefix = {"Stony", "Jagged", "High"};
        String pre = r.nextFloat() < 0.8f ? pick(r, prefix) + " " : "";
        return pre + pick(r, DIM_MOUNTAIN_THEMES);
    }

    private static String swampDimName(Random r) {
        String[] prefix = {"Misty", "Dark", "Shaded"};
        String pre = r.nextFloat() < 0.6f ? pick(r, prefix) + " " : "";
        return pre + pick(r, DIM_SWAMP_THEMES);
    }

    private static String archipelagoDimName(Random r) {
        String[] prefix = {"Tidal", "Coastal", "Windy"};
        String pre = r.nextFloat() < 0.6f ? pick(r, prefix) + " " : "";
        return pre + pick(r, DIM_ARCHIPELAGO_THEMES);
    }

    private static String cavernWorldDimName(Random r) {
        String[] prefix = {"Deep", "Dripstone", "Lush"};
        String pre = r.nextFloat() < 0.8f ? pick(r, prefix) + " " : "";
        return pre + pick(r, DIM_CAVERN_THEMES);
    }

    // ----- Skylands -----

    private static String skylandsLushDimName(Random r) {
        String[] prefix = {"Windswept", "Lush", "High"};
        String pre = r.nextFloat() < 0.8f ? pick(r, prefix) + " " : "";
        return pre + pick(r, DIM_SKY_THEMES);
    }

    private static String skylandsStonyDimName(Random r) {
        String[] prefix = {"Stony", "Jagged", "Shattered"};
        String pre = pick(r, prefix) + " ";
        return pre + pick(r, DIM_SKY_THEMES);
    }

    private static String skylandsBarrenDimName(Random r) {
        return pick(r, DIM_SKY_BARREN_THEMES);
    }

    private static String skylandsCrystalDimName(Random r) {
        return pick(r, DIM_SKY_CRYSTAL_THEMES);
    }

    // ----- Cavern -----

    private static String cavernLushDimName(Random r) {
        String[] prefix = {"Lush", "Overgrown"};
        String pre = pick(r, prefix) + " ";
        return pre + pick(r, DIM_CAVERN_THEMES);
    }

    private static String cavernAbyssDimName(Random r) {
        String[] prefix = {"Abyssal", "Deep"};
        String pre = pick(r, prefix) + " ";
        return pre + pick(r, DIM_CAVERN_THEMES);
    }

    private static String cavernGeoDimName(Random r) {
        String[] prefix = {"Geothermal", "Sulfuric"};
        String pre = pick(r, prefix) + " ";
        return pre + pick(r, DIM_CAVERN_THEMES);
    }

    // ----- Infernal -----

    private static String infernalClassicDimName(Random r) {
        String[] prefix = {"Scorched", "Infernal", "Ashen"};
        String pre = pick(r, prefix) + " ";
        return pre + pick(r, DIM_INFERNAL_THEMES);
    }

    private static String infernalBasaltDimName(Random r) {
        String[] prefix = {"Basalt", "Blackstone"};
        String pre = pick(r, prefix) + " ";
        return pre + pick(r, DIM_INFERNAL_THEMES);
    }

    private static String infernalBrimstoneDimName(Random r) {
        String[] prefix = {"Brimstone", "Sulfuric"};
        String pre = pick(r, prefix) + " ";
        return pre + pick(r, DIM_INFERNAL_THEMES);
    }

    // ----- End-like -----

    private static String endIslandsDimName(Random r) {
        String[] prefix = {"Outer", "High", "Shattered"};
        String pre = r.nextFloat() < 0.6f ? pick(r, prefix) + " " : "";
        return pre + pick(r, DIM_END_THEMES);
    }

    private static String endOuterVoidDimName(Random r) {
        String[] prefix = {"Outer", "Far"};
        String pre = pick(r, prefix) + " ";
        return pre + pick(r, DIM_END_THEMES);
    }

    // ----- Oceanic -----

    private static String oceanicTrenchesDimName(Random r, float temp) {
        String pre = "";
        if (temp <= 0.2f) {
            pre = "Frozen ";
        } else if (temp >= 0.9f) {
            pre = "Warm ";
        }
        String theme = pick(r, DIM_OCEANIC_THEMES);
        return pre + theme;
    }

    private static String coralSeaDimName(Random r) {
        String[] prefix = {"Coral", "Tropical"};
        String pre = pick(r, prefix) + " ";
        return pre + "Sea";
    }

    // ----- Void -----

    private static String voidEmptyDimName(Random r) {
        String[] prefix = {"Endless", "Silent", "Empty"};
        if (r.nextFloat() < 0.5f) {
            return pick(r, prefix) + " " + pick(r, DIM_VOID_THEMES);
        }
        return "The " + pick(r, DIM_VOID_THEMES);
    }

    private static String voidSkyDimName(Random r) {
        String[] prefix = {"High", "Open"};
        return pick(r, prefix) + " " + pick(r, DIM_VOID_THEMES);
    }
}
