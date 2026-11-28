package net.vampirestudios.geogenesis_dimensions;

import java.util.Set;

/**
 * High-level world archetype classifying the overall feel and silhouette of a generated
 * dimension: dramatic Overworld-like landscapes, enclosed Nether-like vault worlds,
 * skyborne End-like void archipelagos, surreal Alien/Fantasy mega-topologies, sculk-choked
 * Deep Dark worlds, airless moons, ocean worlds, and liminal dreamscapes.
 */
public enum WorldArchetype {
	OVERWORLD_LIKE("Overworld-Like"),
	NETHER_LIKE("Nether-Like"),
	END_LIKE("End-Like"),
	ALIEN_FANTASY("Alien / Fantasy"),
	DEEP_DARK("Deep Dark"),
	MOON("Moon"),
	OCEAN("Ocean World"),
	DREAM("Dream / Liminal");

	private final String displayName;

	WorldArchetype(String displayName) {
		this.displayName = displayName;
	}

	public String displayName() {
		return displayName;
	}

	public static WorldArchetype classify(TerrainShape shape, Set<TerrainTrait> traits) {
		return switch (shape) {
			case SURFACE -> (traits.contains(TerrainTrait.WARPED)
					|| (traits.contains(TerrainTrait.SPIRED) && traits.contains(TerrainTrait.OVERHANGING))
					|| (traits.contains(TerrainTrait.RIFTED) && traits.contains(TerrainTrait.KARSTIC)))
					? ALIEN_FANTASY
					: OVERWORLD_LIKE;
			case DUAL_SURFACE, CAVERNOUS, CEILING -> NETHER_LIKE;
			case FLOATING_ISLANDS, FRAGMENTED, VOID -> END_LIKE;
			case LAYERED, ISOLATED_LAYERS, INTERIOR, POCKETED, TUBULAR, COLUMNAR, CELLULAR,
			     MEGAFLORA, RINGWORLD -> ALIEN_FANTASY;
			case SINKHOLE, GLACIAL, MIRROR -> OVERWORLD_LIKE;
			case LUNAR, PLANETOIDS -> MOON;
			case SUBMERGED, DRAINED_OCEAN -> OCEAN;
			case CLOUD_SEA, MEGASTRUCTURE -> DREAM;
		};
	}

	/**
	 * Like {@link #classify(TerrainShape, Set)}, but lets the biome theme override the terrain's
	 * archetype: underground worlds themed on sculk are Deep Dark worlds.
	 */
	public static WorldArchetype classify(TerrainShape shape, Set<TerrainTrait> traits, BiomeTheme theme) {
		if (theme != null && BiomeThemeCatalog.isDeepDarkTheme(theme)) return DEEP_DARK;
		return classify(shape, traits);
	}
}
