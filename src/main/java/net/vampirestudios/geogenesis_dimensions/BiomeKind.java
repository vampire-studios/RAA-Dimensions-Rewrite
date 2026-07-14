package net.vampirestudios.geogenesis_dimensions;

/**
 * High-level biome types used by the name generator.
 * These are NOT registry keys, just hints that describe the biome's style.
 */
public enum BiomeKind {
    // Forests (overworld-ish, IRL inspired)
    TEMPERATE_FOREST,
    BOREAL_FOREST,
    TROPICAL_RAIN_FOREST,
    MEDITERRANEAN_FOREST,
    AUTUMN_FOREST,

    // Plains / Grasslands
    PLAINS,
    MEADOW,
    PRAIRIE,
    SAVANNA,
    STEPPE,

    // Wetlands
    SWAMP,
    MANGROVE_SWAMP,
    MARSH,
    BOG,
    FEN,

    // Deserts / Arid
    DESERT_SANDY,
    DESERT_ROCKY,
    SEMI_ARID_GRASSLAND,
    SALT_FLATS,

    // Mountains / Highlands / Tundra
    ALPINE_MOUNTAIN,
    HIGHLANDS,
    STONY_PEAKS,
    TUNDRA,
    VOLCANIC_MOUNTAIN,

    // Coasts / Oceans / Rivers
    COAST_BEACH,
    COAST_CLIFF,
    COAST_DUNES,
    OCEAN_TEMPERATE,
    OCEAN_TROPICAL,
    OCEAN_FROZEN,
    RIVER,
    LAKE,

    // Caves / Subterranean
    CAVERN_LUSH,
    CAVERN_DRIPSTONE,
    CAVERN_CRYSTAL,
    DEEP_DARK,

    // Special overworld-ish
    MUSHROOM_FIELDS,
    BLOSSOM_FOREST,

    // Fantasy-ish, but Minecraft-compatible
    GLOWING_FOREST,
    SHADOW_FEN,
    FUNGAL_FOREST,
    GEODE_GARDEN,

    // Sky / floating / end-ish
    SKY_ISLANDS_LUSH,
    SKY_ISLANDS_BARREN,
    SKY_ISLANDS_STONY,
    VOID_MEADOW,
    END_ISLANDS,

    // Nether / infernal style
    INFERNAL_WASTES,
    INFERNAL_BASALT,
    INFERNAL_BRIMSTONE
}
