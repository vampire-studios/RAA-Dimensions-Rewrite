package net.vampirestudios.raa_dimensions;

/**
 * High-level dimension archetypes.
 * Used by the name generator to keep names coherent with worldgen.
 */
public enum DimensionKind {
    // Overworld-like
    OVERWORLD_TEMPERATE,
    OVERWORLD_TROPICAL,
    OVERWORLD_ARID,
    OVERWORLD_FROZEN,
    OVERWORLD_MOUNTAINOUS,
    OVERWORLD_SWAMPY,
    OVERWORLD_ARCHIPELAGO,
    OVERWORLD_CAVERN_WORLD,

    // Skylands / floating
    SKYLANDS_LUSH,
    SKYLANDS_STONY,
    SKYLANDS_BARREN,
    SKYLANDS_CRYSTAL,

    // Cavern / deep worlds
    CAVERN_LUSH,
    CAVERN_ABYSSAL,
    CAVERN_GEOTHERMAL,

    // Infernal / hell-like
    INFERNAL_CLASSIC,
    INFERNAL_BASALT,
    INFERNAL_BRIMSTONE,

    // End / void-ish
    END_ISLANDS,
    END_OUTER_VOID,

    // Ocean / water focused
    OCEANIC_TRENCHES,
    OCEANIC_CORAL_SEA,

    // Void / surreal
    VOID_EMPTY,
    VOID_SKY
}
