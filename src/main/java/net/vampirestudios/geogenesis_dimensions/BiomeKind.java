package net.vampirestudios.geogenesis_dimensions;

/**
 * Reusable ecological and environmental biome archetypes.
 *
 * <p>A biome kind describes what a biome is like, not where its terrain exists.
 * Topology is supplied by {@link TerrainShape}, while large-scale geometry is
 * supplied by {@link TerrainTrait}. For example, {@link #MEADOW} can appear on
 * a normal surface, a floating island, an interior shell, or an isolated layer.</p>
 */
public enum BiomeKind {

	// Open land
	PLAINS(Category.GRASSLAND, Temperature.TEMPERATE, Moisture.MODERATE, VisualResponse.VEGETATED),
	MEADOW(Category.GRASSLAND, Temperature.COOL, Moisture.HUMID, VisualResponse.LUSH),
	PRAIRIE(Category.GRASSLAND, Temperature.TEMPERATE, Moisture.MODERATE, VisualResponse.VEGETATED),
	STEPPE(Category.GRASSLAND, Temperature.COOL, Moisture.DRY, VisualResponse.SPARSE),
	SAVANNA(Category.GRASSLAND, Temperature.WARM, Moisture.DRY, VisualResponse.SPARSE),
	TUNDRA(Category.GRASSLAND, Temperature.FROZEN, Moisture.DRY, VisualResponse.SPARSE),
	HEATH(Category.GRASSLAND, Temperature.COOL, Moisture.HUMID, VisualResponse.VEGETATED),
	ALPINE_MEADOW(Category.GRASSLAND, Temperature.COLD, Moisture.MODERATE, VisualResponse.VEGETATED),

	// Forests
	TEMPERATE_FOREST(Category.FOREST, Temperature.TEMPERATE, Moisture.HUMID, VisualResponse.LUSH),
	BOREAL_FOREST(Category.FOREST, Temperature.COLD, Moisture.MODERATE, VisualResponse.VEGETATED),
	AUTUMN_FOREST(Category.FOREST, Temperature.COOL, Moisture.MODERATE, VisualResponse.VEGETATED),
	BLOSSOM_FOREST(Category.FOREST, Temperature.TEMPERATE, Moisture.HUMID, VisualResponse.LUSH),
	DRY_FOREST(Category.FOREST, Temperature.WARM, Moisture.DRY, VisualResponse.SPARSE),
	RAINFOREST(Category.FOREST, Temperature.HOT, Moisture.SATURATED, VisualResponse.LUSH),
	MANGROVE_FOREST(Category.FOREST, Temperature.WARM, Moisture.SATURATED, VisualResponse.LUSH),
	FLOODED_FOREST(Category.FOREST, Temperature.WARM, Moisture.SATURATED, VisualResponse.LUSH),
	SHADOW_FOREST(Category.FOREST, Temperature.COOL, Moisture.HUMID, VisualResponse.DARK),
	LUMINOUS_FOREST(Category.FOREST, Temperature.VARIABLE, Moisture.HUMID, VisualResponse.EXOTIC),
	FUNGAL_FOREST(Category.FOREST, Temperature.VARIABLE, Moisture.HUMID, VisualResponse.SUBTERRANEAN),

	// Wetlands
	SWAMP(Category.WETLAND, Temperature.WARM, Moisture.SATURATED, VisualResponse.LUSH),
	MARSH(Category.WETLAND, Temperature.TEMPERATE, Moisture.SATURATED, VisualResponse.LUSH),
	FEN(Category.WETLAND, Temperature.COOL, Moisture.SATURATED, VisualResponse.VEGETATED),
	BOG(Category.WETLAND, Temperature.COOL, Moisture.SATURATED, VisualResponse.DARK),

	// Arid and barren land
	SAND_DESERT(Category.ARID, Temperature.HOT, Moisture.PARCHED, VisualResponse.BARREN),
	ROCK_DESERT(Category.ARID, Temperature.HOT, Moisture.PARCHED, VisualResponse.BARREN),
	BADLANDS(Category.ARID, Temperature.WARM, Moisture.PARCHED, VisualResponse.BARREN),
	SALT_FLATS(Category.ARID, Temperature.WARM, Moisture.PARCHED, VisualResponse.BARREN),
	ASH_BARRENS(Category.ARID, Temperature.HOT, Moisture.PARCHED, VisualResponse.VOLCANIC),
	GLASS_FIELDS(Category.ARID, Temperature.HOT, Moisture.PARCHED, VisualResponse.EXOTIC),

	// Rocky and high-altitude environments
	STONY_BARRENS(Category.ROCKY, Temperature.COOL, Moisture.DRY, VisualResponse.BARREN),
	ALPINE(Category.ROCKY, Temperature.FROZEN, Moisture.MODERATE, VisualResponse.SPARSE),
	VOLCANIC_HIGHLANDS(Category.ROCKY, Temperature.HOT, Moisture.PARCHED, VisualResponse.VOLCANIC),

	// Coasts and fresh water
	BEACH(Category.COAST, Temperature.TEMPERATE, Moisture.HUMID, VisualResponse.SPARSE),
	ROCKY_COAST(Category.COAST, Temperature.COOL, Moisture.HUMID, VisualResponse.BARREN),
	DUNE_COAST(Category.COAST, Temperature.WARM, Moisture.DRY, VisualResponse.SPARSE),
	RIVER(Category.FRESHWATER, Temperature.TEMPERATE, Moisture.AQUATIC, VisualResponse.AQUATIC),
	LAKE(Category.FRESHWATER, Temperature.TEMPERATE, Moisture.AQUATIC, VisualResponse.AQUATIC),

	// Oceans and seas
	TEMPERATE_OCEAN(Category.OCEAN, Temperature.TEMPERATE, Moisture.AQUATIC, VisualResponse.AQUATIC),
	TROPICAL_OCEAN(Category.OCEAN, Temperature.HOT, Moisture.AQUATIC, VisualResponse.AQUATIC),
	FROZEN_OCEAN(Category.OCEAN, Temperature.FROZEN, Moisture.AQUATIC, VisualResponse.AQUATIC),
	DEEP_OCEAN(Category.OCEAN, Temperature.COOL, Moisture.AQUATIC, VisualResponse.DARK_AQUATIC),
	REEF(Category.OCEAN, Temperature.WARM, Moisture.AQUATIC, VisualResponse.AQUATIC),
	KELP_SEA(Category.OCEAN, Temperature.COOL, Moisture.AQUATIC, VisualResponse.AQUATIC),
	BRINE_SEA(Category.OCEAN, Temperature.WARM, Moisture.AQUATIC, VisualResponse.DARK_AQUATIC),
	ABYSSAL_SEA(Category.OCEAN, Temperature.COLD, Moisture.AQUATIC, VisualResponse.DARK_AQUATIC),

	// Subterranean ecologies
	LUSH_CAVES(Category.CAVE, Temperature.TEMPERATE, Moisture.SATURATED, VisualResponse.SUBTERRANEAN),
	ROOT_CAVES(Category.CAVE, Temperature.TEMPERATE, Moisture.HUMID, VisualResponse.SUBTERRANEAN),
	DRIPSTONE_CAVES(Category.CAVE, Temperature.COOL, Moisture.MODERATE, VisualResponse.BARREN),
	CRYSTAL_CAVES(Category.CAVE, Temperature.VARIABLE, Moisture.MODERATE, VisualResponse.EXOTIC),
	GEODE_GARDEN(Category.CAVE, Temperature.VARIABLE, Moisture.HUMID, VisualResponse.EXOTIC),
	FUNGAL_CAVES(Category.CAVE, Temperature.VARIABLE, Moisture.HUMID, VisualResponse.SUBTERRANEAN),
	SHADOW_CAVES(Category.CAVE, Temperature.COLD, Moisture.HUMID, VisualResponse.DARK),

	// Volcanic and infernal environments
	BASALT_FIELDS(Category.VOLCANIC, Temperature.HOT, Moisture.PARCHED, VisualResponse.VOLCANIC),
	BRIMSTONE_BARRENS(Category.VOLCANIC, Temperature.SEARING, Moisture.PARCHED, VisualResponse.VOLCANIC),
	LAVA_DELTAS(Category.VOLCANIC, Temperature.SEARING, Moisture.PARCHED, VisualResponse.VOLCANIC),
	EMBER_WASTES(Category.VOLCANIC, Temperature.SEARING, Moisture.PARCHED, VisualResponse.VOLCANIC),

	// Exotic and void ecologies
	ASTRAL_MEADOW(Category.EXOTIC, Temperature.VARIABLE, Moisture.MODERATE, VisualResponse.EXOTIC),
	CHORUS_WASTES(Category.EXOTIC, Temperature.VARIABLE, Moisture.DRY, VisualResponse.EXOTIC),
	VOID_WASTES(Category.EXOTIC, Temperature.COLD, Moisture.PARCHED, VisualResponse.DARK),
	OBSIDIAN_FIELDS(Category.EXOTIC, Temperature.VARIABLE, Moisture.PARCHED, VisualResponse.DARK),
	CRYSTAL_GARDEN(Category.EXOTIC, Temperature.VARIABLE, Moisture.HUMID, VisualResponse.EXOTIC),

	// New-world ecologies
	GLACIER(Category.ROCKY, Temperature.FROZEN, Moisture.DRY, VisualResponse.BARREN),
	DRY_SEABED(Category.ARID, Temperature.WARM, Moisture.PARCHED, VisualResponse.BARREN),
	LUNAR_REGOLITH(Category.EXOTIC, Temperature.COLD, Moisture.PARCHED, VisualResponse.BARREN),
	CLOUD_FIELDS(Category.EXOTIC, Temperature.COOL, Moisture.HUMID, VisualResponse.EXOTIC),
	LIMINAL_HALLS(Category.EXOTIC, Temperature.TEMPERATE, Moisture.DRY, VisualResponse.DARK),

	// Further zones of the built world (MEGASTRUCTURE): tiled pool halls, unlit halls, concrete
	// parking decks, hot maintenance levels full of pipes, server vaults, dead malls, and archive stacks
	POOLROOMS(Category.EXOTIC, Temperature.WARM, Moisture.HUMID, VisualResponse.AQUATIC),
	LIGHTS_OUT(Category.EXOTIC, Temperature.COOL, Moisture.DRY, VisualResponse.DARK),
	PARKING_LEVEL(Category.EXOTIC, Temperature.COOL, Moisture.DRY, VisualResponse.BARREN),
	PIPE_WORKS(Category.EXOTIC, Temperature.WARM, Moisture.HUMID, VisualResponse.DARK),
	SERVER_VAULTS(Category.EXOTIC, Temperature.COOL, Moisture.DRY, VisualResponse.DARK),
	ATRIUM_MALL(Category.EXOTIC, Temperature.TEMPERATE, Moisture.MODERATE, VisualResponse.EXOTIC),
	ARCHIVE_STACKS(Category.EXOTIC, Temperature.TEMPERATE, Moisture.DRY, VisualResponse.DARK),
	LIMINAL_HOTEL(Category.EXOTIC, Temperature.WARM, Moisture.DRY, VisualResponse.EXOTIC);

	private final Category category;
	private final Temperature temperature;
	private final Moisture moisture;
	private final VisualResponse visualResponse;

	BiomeKind(Category category, Temperature temperature, Moisture moisture, VisualResponse visualResponse) {
		this.category = category;
		this.temperature = temperature;
		this.moisture = moisture;
		this.visualResponse = visualResponse;
	}

	public Category category() {
		return category;
	}

	public Temperature temperature() {
		return temperature;
	}

	public Moisture moisture() {
		return moisture;
	}

	public VisualResponse visualResponse() {
		return visualResponse;
	}

	public boolean aquatic() {
		return category == Category.FRESHWATER || category == Category.OCEAN;
	}

	public boolean barren() {
		return visualResponse.plantMultiplier() <= 0.25f;
	}

	public boolean allowsVeryDarkWater() {
		return visualResponse.allowsVeryDarkWater();
	}

	/** Whether this is a zone of the built world: rooms and halls rather than a landscape. */
	public boolean builtZone() {
		return switch (this) {
			case LIMINAL_HALLS, POOLROOMS, LIGHTS_OUT, PARKING_LEVEL, PIPE_WORKS,
					SERVER_VAULTS, ATRIUM_MALL, ARCHIVE_STACKS, LIMINAL_HOTEL -> true;
			default -> false;
		};
	}

	public enum Category {
		GRASSLAND,
		FOREST,
		WETLAND,
		ARID,
		ROCKY,
		COAST,
		FRESHWATER,
		OCEAN,
		CAVE,
		VOLCANIC,
		EXOTIC
	}

	public enum Temperature {
		FROZEN,
		COLD,
		COOL,
		TEMPERATE,
		WARM,
		HOT,
		SEARING,
		VARIABLE
	}

	public enum Moisture {
		PARCHED,
		DRY,
		MODERATE,
		HUMID,
		SATURATED,
		AQUATIC,
		VARIABLE
	}

	/**
	 * Controls how strongly a theme palette affects different biome visuals.
	 */
	public enum VisualResponse {
		LUSH(0.95f, 0.85f, 1.00f, false),
		VEGETATED(0.90f, 0.75f, 0.90f, false),
		SPARSE(1.00f, 0.70f, 0.50f, false),
		BARREN(1.05f, 0.65f, 0.20f, false),
		AQUATIC(0.95f, 1.05f, 0.75f, false),
		DARK_AQUATIC(1.15f, 1.15f, 0.35f, true),
		SUBTERRANEAN(1.10f, 0.80f, 0.80f, true),
		DARK(1.20f, 0.85f, 0.45f, true),
		VOLCANIC(1.20f, 0.60f, 0.20f, true),
		EXOTIC(1.25f, 0.90f, 0.70f, true);

		private final float atmosphereMultiplier;
		private final float waterMultiplier;
		private final float plantMultiplier;
		private final boolean allowsVeryDarkWater;

		VisualResponse(
				float atmosphereMultiplier,
				float waterMultiplier,
				float plantMultiplier,
				boolean allowsVeryDarkWater
		) {
			this.atmosphereMultiplier = atmosphereMultiplier;
			this.waterMultiplier = waterMultiplier;
			this.plantMultiplier = plantMultiplier;
			this.allowsVeryDarkWater = allowsVeryDarkWater;
		}

		public float atmosphereMultiplier() {
			return atmosphereMultiplier;
		}

		public float waterMultiplier() {
			return waterMultiplier;
		}

		public float plantMultiplier() {
			return plantMultiplier;
		}

		public boolean allowsVeryDarkWater() {
			return allowsVeryDarkWater;
		}
	}
}
