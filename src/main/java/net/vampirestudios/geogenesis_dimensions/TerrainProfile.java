package net.vampirestudios.geogenesis_dimensions;

/**
 * High-level terrain profile for a generated dimension.
 * <p>
 * This intentionally describes shape/physical rules, not climate or biome identity.
 * A SKYLANDS profile can use arid, lush, oceanic, crystal, or void themes; a
 * CAVERNS profile can use lush, geothermal, abyssal, or fungal themes. Biome
 * identity lives in {@link BiomeTheme}.
 */
public enum TerrainProfile {
	NORMAL,
	PLAINS,
	SKYLANDS,
	CAVERNS,
	ABYSSAL,
	INFERNAL,
	VOID,
	ARCHIPELAGO,
	OCEANIC,
	MOUNTAINS,
	HIGHLANDS,
	MARSHLAND,
	DUNES,
	SPIRES,
	CANYONS,
	PLATEAUS,
	BASINS,
	RIFTS,
	CRATERED,
	STRATA,
	CHAOTIC
}
