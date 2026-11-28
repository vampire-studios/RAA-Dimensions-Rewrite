package net.vampirestudios.geogenesis_dimensions;

import com.google.gson.GsonBuilder;
import com.google.gson.JsonObject;
import com.mojang.serialization.Codec;
import com.mojang.serialization.JsonOps;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.minecraft.util.GsonHelper;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.EnumMap;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.concurrent.atomic.AtomicReference;

import static net.vampirestudios.geogenesis_dimensions.GeogenesisDimensions.MOD_ID;
import static net.vampirestudios.geogenesis_dimensions.WorldgenMath.clamp;
import static net.vampirestudios.geogenesis_dimensions.WorldgenMath.randomBetween;

/**
 * Mod config: how many dimensions to generate per world, how big each one is, and
 * which {@link TerrainShape} terrain shapes are eligible and how heavily weighted.
 * Pattern mirrors GeogenesisConfig from RAA-Materials: a Codec-backed record, an
 * AtomicReference for live access, defaults written on first run.
 */
public record GeogenesisDimensionsConfig(
		int dimensionsPerWorld,
		int biomeCountMin,
		int biomeCountMax,
		MaterialSettings materialSettings,
		TreeSettings treeSettings,
		StructureSettings structureSettings,
		VisualSettings visualSettings,
		PortalSettings portalSettings,
		Map<TerrainShape, Integer> terrainShapeWeights,
		EnvironmentSettings environmentSettings,
		boolean debugDumpPacks
) {
	public static final int MAX_STONE_TYPES_PER_DIMENSION = 32;
	public static final int MAX_WOOD_TYPES_PER_DIMENSION = 32;
	public static final int MAX_LEAF_VARIANTS_PER_WOOD = 5;

	private static final Codec<Map<TerrainShape, Integer>> TERRAIN_SHAPE_WEIGHTS_CODEC =
			Codec.unboundedMap(Codec.STRING, Codec.INT).xmap(
					GeogenesisDimensionsConfig::decodeTerrainShapeWeights,
					GeogenesisDimensionsConfig::encodeTerrainShapeWeights
			);

	public static final Codec<GeogenesisDimensionsConfig> CODEC = RecordCodecBuilder.create(i -> i.group(
			Codec.intRange(1, 32).fieldOf("dimensions_per_world").forGetter(GeogenesisDimensionsConfig::dimensionsPerWorld),
			Codec.intRange(1, 500).fieldOf("biome_count_min").forGetter(GeogenesisDimensionsConfig::biomeCountMin),
			Codec.intRange(1, 500).fieldOf("biome_count_max").forGetter(GeogenesisDimensionsConfig::biomeCountMax),
			MaterialSettings.CODEC.optionalFieldOf("material_settings", MaterialSettings.defaults())
					.forGetter(GeogenesisDimensionsConfig::materialSettings),
			TreeSettings.CODEC.optionalFieldOf("tree_settings", TreeSettings.defaults())
					.forGetter(GeogenesisDimensionsConfig::treeSettings),
			StructureSettings.CODEC.optionalFieldOf("structure_settings", StructureSettings.defaults())
					.forGetter(GeogenesisDimensionsConfig::structureSettings),
			VisualSettings.CODEC.optionalFieldOf("visual_settings", VisualSettings.defaults())
					.forGetter(GeogenesisDimensionsConfig::visualSettings),
			PortalSettings.CODEC.optionalFieldOf("portal_settings", PortalSettings.defaults())
					.forGetter(GeogenesisDimensionsConfig::portalSettings),
			TERRAIN_SHAPE_WEIGHTS_CODEC.optionalFieldOf("terrain_shape_weights", defaultWeights())
					.forGetter(GeogenesisDimensionsConfig::terrainShapeWeights),
			EnvironmentSettings.CODEC.optionalFieldOf("environment_settings", EnvironmentSettings.defaults())
					.forGetter(GeogenesisDimensionsConfig::environmentSettings),
			Codec.BOOL.optionalFieldOf("debug_dump_packs", false)
					.forGetter(GeogenesisDimensionsConfig::debugDumpPacks)
	).apply(i, GeogenesisDimensionsConfig::new));

	public GeogenesisDimensionsConfig {
		dimensionsPerWorld = clamp(dimensionsPerWorld, 1, 32);
		biomeCountMin = clamp(biomeCountMin, 1, 500);
		biomeCountMax = clamp(biomeCountMax, biomeCountMin, 500);
		materialSettings = materialSettings == null ? MaterialSettings.defaults() : materialSettings;
		treeSettings = treeSettings == null ? TreeSettings.defaults() : treeSettings;
		structureSettings = structureSettings == null ? StructureSettings.defaults() : structureSettings;
		visualSettings = visualSettings == null ? VisualSettings.defaults() : visualSettings;
		portalSettings = portalSettings == null ? PortalSettings.defaults() : portalSettings;
		terrainShapeWeights = terrainShapeWeights == null || terrainShapeWeights.isEmpty()
				? defaultWeights()
				: new EnumMap<>(terrainShapeWeights);
		environmentSettings = environmentSettings == null ? EnvironmentSettings.defaults() : environmentSettings;
	}

	public static GeogenesisDimensionsConfig defaults() {
		return new GeogenesisDimensionsConfig(
				10,
				4,
				10,
				MaterialSettings.defaults(),
				TreeSettings.defaults(),
				StructureSettings.defaults(),
				VisualSettings.defaults(),
				PortalSettings.defaults(),
				defaultWeights(),
				EnvironmentSettings.defaults(),
				false
		);
	}

	/**
	 * World rules the mod applies at runtime: altered gravity on moons, planetoids, and
	 * heavy tectonic worlds, plus occasional hazardous atmospheres and beneficial boons.
	 *
	 * @param hazardChance chance that an eligible dimension gets a hazard
	 * @param boonChance   chance that an eligible dimension gets an ambient boon
	 */
	public record EnvironmentSettings(
			boolean lowGravityEnabled,
			boolean highGravityEnabled,
			boolean hazardsEnabled,
			float hazardChance,
			boolean boonsEnabled,
			float boonChance
	) {
		public static final Codec<EnvironmentSettings> CODEC = RecordCodecBuilder.create(i -> i.group(
				Codec.BOOL.optionalFieldOf("low_gravity_enabled", true).forGetter(EnvironmentSettings::lowGravityEnabled),
				Codec.BOOL.optionalFieldOf("high_gravity_enabled", true).forGetter(EnvironmentSettings::highGravityEnabled),
				Codec.BOOL.optionalFieldOf("hazards_enabled", true).forGetter(EnvironmentSettings::hazardsEnabled),
				Codec.floatRange(0.0f, 1.0f).optionalFieldOf("hazard_chance", 0.25f).forGetter(EnvironmentSettings::hazardChance),
				Codec.BOOL.optionalFieldOf("boons_enabled", true).forGetter(EnvironmentSettings::boonsEnabled),
				Codec.floatRange(0.0f, 1.0f).optionalFieldOf("boon_chance", 0.25f).forGetter(EnvironmentSettings::boonChance)
		).apply(i, EnvironmentSettings::new));

		public EnvironmentSettings(boolean lowGravityEnabled, boolean highGravityEnabled,
		                           boolean hazardsEnabled, float hazardChance) {
			this(lowGravityEnabled, highGravityEnabled, hazardsEnabled, hazardChance, true, 0.25f);
		}

		public static EnvironmentSettings defaults() {
			return new EnvironmentSettings(true, true, true, 0.25f, true, 0.25f);
		}
	}

	public static int maxMaterialIndex() {
		int maxPerDimension = Math.max(
				active().materialSettings().stoneTypesMax(),
				active().materialSettings().woodTypesMax() * MAX_LEAF_VARIANTS_PER_WOOD
		);
		return Math.max(0, active().dimensionsPerWorld() * maxPerDimension - 1);
	}

	private static GeogenesisDimensionsConfig upgradeLegacyDefaults(GeogenesisDimensionsConfig cfg) {
		if (cfg.dimensionsPerWorld == 1 && cfg.biomeCountMin == 50 && cfg.biomeCountMax == 50) {
			return new GeogenesisDimensionsConfig(
					10,
					4,
					10,
					cfg.materialSettings,
					cfg.treeSettings,
					cfg.structureSettings,
					cfg.visualSettings,
					cfg.portalSettings,
					cfg.terrainShapeWeights,
					cfg.environmentSettings,
					cfg.debugDumpPacks
			);
		}
		if (cfg.terrainShapeWeights.equals(legacyDefaultWeights())
				|| cfg.terrainShapeWeights.equals(previousDefaultWeights())
				|| cfg.terrainShapeWeights.equals(fourteenShapeDefaultWeights())) {
			return new GeogenesisDimensionsConfig(
					cfg.dimensionsPerWorld,
					cfg.biomeCountMin,
					cfg.biomeCountMax,
					cfg.materialSettings,
					cfg.treeSettings,
					cfg.structureSettings,
					cfg.visualSettings,
					cfg.portalSettings,
					defaultWeights(),
					cfg.environmentSettings,
					cfg.debugDumpPacks
			);
		}
		return cfg;
	}

	public record MaterialSettings(
			int stoneTypesMin,
			int stoneTypesMax,
			int woodTypesMin,
			int woodTypesMax
	) {
		public static final Codec<MaterialSettings> CODEC = RecordCodecBuilder.create(i -> i.group(
				Codec.intRange(1, MAX_STONE_TYPES_PER_DIMENSION).optionalFieldOf("stone_types_min", 4).forGetter(MaterialSettings::stoneTypesMin),
				Codec.intRange(1, MAX_STONE_TYPES_PER_DIMENSION).optionalFieldOf("stone_types_max", 6).forGetter(MaterialSettings::stoneTypesMax),
				Codec.intRange(1, MAX_WOOD_TYPES_PER_DIMENSION).optionalFieldOf("wood_types_min", 3).forGetter(MaterialSettings::woodTypesMin),
				Codec.intRange(1, MAX_WOOD_TYPES_PER_DIMENSION).optionalFieldOf("wood_types_max", 5).forGetter(MaterialSettings::woodTypesMax)
		).apply(i, MaterialSettings::new));

		public MaterialSettings {
			stoneTypesMin = clamp(stoneTypesMin, 1, MAX_STONE_TYPES_PER_DIMENSION);
			stoneTypesMax = clamp(stoneTypesMax, stoneTypesMin, MAX_STONE_TYPES_PER_DIMENSION);
			woodTypesMin = clamp(woodTypesMin, 1, MAX_WOOD_TYPES_PER_DIMENSION);
			woodTypesMax = clamp(woodTypesMax, woodTypesMin, MAX_WOOD_TYPES_PER_DIMENSION);
		}

		public static MaterialSettings defaults() {
			return new MaterialSettings(4, 6, 3, 5);
		}

		public int rollStoneCount(java.util.Random random) {
			return randomBetween(random, stoneTypesMin, stoneTypesMax);
		}

		public int rollWoodCount(java.util.Random random) {
			return randomBetween(random, woodTypesMin, woodTypesMax);
		}
	}

	public record TreeSettings(
			boolean customTreesEnabled,
			boolean replaceVanillaTrees,
			int customTreePlacementPercent
	) {
		public static final Codec<TreeSettings> CODEC = RecordCodecBuilder.create(i -> i.group(
				Codec.BOOL.optionalFieldOf("custom_trees_enabled", true).forGetter(TreeSettings::customTreesEnabled),
				Codec.BOOL.optionalFieldOf("replace_vanilla_trees", true).forGetter(TreeSettings::replaceVanillaTrees),
				Codec.intRange(1, 500).optionalFieldOf("custom_tree_placement_percent", 80).forGetter(TreeSettings::customTreePlacementPercent)
		).apply(i, TreeSettings::new));

		public TreeSettings {
			customTreePlacementPercent = clamp(customTreePlacementPercent, 1, 500);
		}

		public static TreeSettings defaults() {
			return new TreeSettings(true, true, 80);
		}

		public int scalePlacementCount(int baseCount) {
			return Math.max(1, Math.round(baseCount * (customTreePlacementPercent / 100.0F)));
		}
	}

	public record StructureSettings(
			boolean themedRuinsEnabled,
			boolean materialCairnsEnabled,
			boolean jigsawStructuresEnabled
	) {
		public static final Codec<StructureSettings> CODEC = RecordCodecBuilder.create(i -> i.group(
				Codec.BOOL.optionalFieldOf("themed_ruins_enabled", true).forGetter(StructureSettings::themedRuinsEnabled),
				Codec.BOOL.optionalFieldOf("material_cairns_enabled", true).forGetter(StructureSettings::materialCairnsEnabled),
				Codec.BOOL.optionalFieldOf("jigsaw_structures_enabled", true).forGetter(StructureSettings::jigsawStructuresEnabled)
		).apply(i, StructureSettings::new));

		public static StructureSettings defaults() {
			return new StructureSettings(true, true, true);
		}
	}

	public record VisualSettings(
			boolean biomeColorVariationEnabled,
			int skyColorVariation,
			int fogColorVariation,
			int waterColorVariation,
			int plantColorVariation,
			boolean plantPaletteDiversityEnabled
	) {
		public static final Codec<VisualSettings> CODEC = RecordCodecBuilder.create(i -> i.group(
				Codec.BOOL.optionalFieldOf("biome_color_variation_enabled", true).forGetter(VisualSettings::biomeColorVariationEnabled),
				Codec.intRange(0, 64).optionalFieldOf("sky_color_variation", 3).forGetter(VisualSettings::skyColorVariation),
				Codec.intRange(0, 64).optionalFieldOf("fog_color_variation", 5).forGetter(VisualSettings::fogColorVariation),
				Codec.intRange(0, 64).optionalFieldOf("water_color_variation", 8).forGetter(VisualSettings::waterColorVariation),
				Codec.intRange(0, 64).optionalFieldOf("plant_color_variation", 8).forGetter(VisualSettings::plantColorVariation),
				Codec.BOOL.optionalFieldOf("plant_palette_diversity_enabled", true).forGetter(VisualSettings::plantPaletteDiversityEnabled)
		).apply(i, VisualSettings::new));

		public VisualSettings {
			skyColorVariation = clamp(skyColorVariation, 0, 64);
			fogColorVariation = clamp(fogColorVariation, 0, 64);
			waterColorVariation = clamp(waterColorVariation, 0, 64);
			plantColorVariation = clamp(plantColorVariation, 0, 64);
		}

		public static VisualSettings defaults() {
			return new VisualSettings(true, 3, 5, 8, 8, true);
		}
	}

	public record PortalSettings(
			boolean framePortalsEnabled,
			boolean ringPortalsEnabled,
			boolean shrinePortalsEnabled,
			boolean poolRitualPortalsEnabled,
			boolean naturalRiftsEnabled,
			boolean consumeKeyOnActivate,
			boolean allowAnyStoneFrame
	) {
		public static final Codec<PortalSettings> CODEC = RecordCodecBuilder.create(i -> i.group(
				Codec.BOOL.optionalFieldOf("frame_portals_enabled", true).forGetter(PortalSettings::framePortalsEnabled),
				Codec.BOOL.optionalFieldOf("ring_portals_enabled", true).forGetter(PortalSettings::ringPortalsEnabled),
				Codec.BOOL.optionalFieldOf("shrine_portals_enabled", true).forGetter(PortalSettings::shrinePortalsEnabled),
				Codec.BOOL.optionalFieldOf("pool_ritual_portals_enabled", true).forGetter(PortalSettings::poolRitualPortalsEnabled),
				Codec.BOOL.optionalFieldOf("natural_rifts_enabled", true).forGetter(PortalSettings::naturalRiftsEnabled),
				Codec.BOOL.optionalFieldOf("consume_key_on_activate", true).forGetter(PortalSettings::consumeKeyOnActivate),
				Codec.BOOL.optionalFieldOf("allow_any_stone_frame", true).forGetter(PortalSettings::allowAnyStoneFrame)
		).apply(i, PortalSettings::new));

		public static PortalSettings defaults() {
			return new PortalSettings(true, true, true, true, true, true, true);
		}
	}

	/**
	 * Balanced archetype weights across Overworld-like (~25%), Nether-like (~24%),
	 * End-like (~22%), and Alien / Fantasy (~29%) worlds so every generated world
	 * contains a vivid mix of dramatic landscapes and surreal topologies.
	 */
	public static Map<TerrainShape, Integer> defaultWeights() {
		Map<TerrainShape, Integer> weights = fourteenShapeDefaultWeights();
		// Newer worlds: sinkholes, moons, ocean worlds, dreamscapes and the rest
		weights.put(TerrainShape.SINKHOLE, 6);
		weights.put(TerrainShape.GLACIAL, 6);
		weights.put(TerrainShape.MEGAFLORA, 6);
		weights.put(TerrainShape.PLANETOIDS, 5);
		weights.put(TerrainShape.CLOUD_SEA, 5);
		weights.put(TerrainShape.DRAINED_OCEAN, 5);
		weights.put(TerrainShape.SUBMERGED, 5);
		weights.put(TerrainShape.LUNAR, 5);
		weights.put(TerrainShape.MIRROR, 3);
		weights.put(TerrainShape.MEGASTRUCTURE, 3);
		weights.put(TerrainShape.RINGWORLD, 3);
		return weights;
	}

	/** The defaults from before the newer shapes existed; configs still on these get upgraded. */
	private static Map<TerrainShape, Integer> fourteenShapeDefaultWeights() {
		Map<TerrainShape, Integer> weights = new EnumMap<>(TerrainShape.class);
		// Overworld-like (and occasional alien-warped surface worlds)
		weights.put(TerrainShape.SURFACE, 38);
		// Nether-like enclosed vault & hanging ceiling worlds
		weights.put(TerrainShape.DUAL_SURFACE, 12);
		weights.put(TerrainShape.CAVERNOUS, 12);
		weights.put(TerrainShape.CEILING, 5);
		// End-like floating archipelagos, shattered shards & astral void
		weights.put(TerrainShape.FLOATING_ISLANDS, 14);
		weights.put(TerrainShape.FRAGMENTED, 7);
		weights.put(TerrainShape.VOID, 5);
		// Alien / Fantasy mega-topologies
		weights.put(TerrainShape.LAYERED, 10);
		weights.put(TerrainShape.COLUMNAR, 9);
		weights.put(TerrainShape.INTERIOR, 8);
		weights.put(TerrainShape.TUBULAR, 5);
		weights.put(TerrainShape.CELLULAR, 4);
		weights.put(TerrainShape.POCKETED, 4);
		weights.put(TerrainShape.ISOLATED_LAYERS, 5);
		return weights;
	}

	private static Map<TerrainShape, Integer> previousDefaultWeights() {
		Map<TerrainShape, Integer> weights = new EnumMap<>(TerrainShape.class);
		weights.put(TerrainShape.SURFACE, 42);
		weights.put(TerrainShape.DUAL_SURFACE, 11);
		weights.put(TerrainShape.LAYERED, 10);
		weights.put(TerrainShape.FLOATING_ISLANDS, 10);
		weights.put(TerrainShape.CAVERNOUS, 8);
		weights.put(TerrainShape.INTERIOR, 6);
		weights.put(TerrainShape.COLUMNAR, 5);
		weights.put(TerrainShape.POCKETED, 5);
		weights.put(TerrainShape.CEILING, 4);
		weights.put(TerrainShape.TUBULAR, 4);
		weights.put(TerrainShape.CELLULAR, 4);
		weights.put(TerrainShape.FRAGMENTED, 4);
		weights.put(TerrainShape.ISOLATED_LAYERS, 4);
		weights.put(TerrainShape.VOID, 2);
		return weights;
	}

	private static Map<TerrainShape, Integer> legacyDefaultWeights() {
		Map<TerrainShape, Integer> weights = new EnumMap<>(TerrainShape.class);
		weights.put(TerrainShape.SURFACE, 28);
		weights.put(TerrainShape.FLOATING_ISLANDS, 10);
		weights.put(TerrainShape.CAVERNOUS, 9);
		weights.put(TerrainShape.LAYERED, 7);
		weights.put(TerrainShape.FRAGMENTED, 6);
		weights.put(TerrainShape.DUAL_SURFACE, 6);
		weights.put(TerrainShape.CEILING, 5);
		weights.put(TerrainShape.INTERIOR, 5);
		weights.put(TerrainShape.POCKETED, 5);
		weights.put(TerrainShape.TUBULAR, 4);
		weights.put(TerrainShape.COLUMNAR, 4);
		weights.put(TerrainShape.CELLULAR, 4);
		weights.put(TerrainShape.ISOLATED_LAYERS, 4);
		weights.put(TerrainShape.VOID, 3);
		return weights;
	}

	private static Map<TerrainShape, Integer> decodeTerrainShapeWeights(Map<String, Integer> rawWeights) {
		Map<TerrainShape, Integer> weights = new EnumMap<>(TerrainShape.class);
		for (Map.Entry<String, Integer> entry : rawWeights.entrySet()) {
			TerrainShape shape;
			try {
				shape = TerrainShape.valueOf(entry.getKey());
			} catch (IllegalArgumentException ignored) {
				continue;
			}
			weights.put(shape, entry.getValue() == null ? 0 : entry.getValue());
		}
		return weights.isEmpty() ? defaultWeights() : weights;
	}

	private static Map<String, Integer> encodeTerrainShapeWeights(Map<TerrainShape, Integer> weights) {
		Map<String, Integer> encoded = new LinkedHashMap<>();
		for (TerrainShape shape : TerrainShape.values()) {
			encoded.put(shape.name(), weights.getOrDefault(shape, 0));
		}
		return encoded;
	}


	// ----- State / IO (mirrors GeogenesisConfig) -----

	private static final Logger LOGGER = LoggerFactory.getLogger(GeogenesisDimensionsConfig.class);
	private static final AtomicReference<GeogenesisDimensionsConfig> ACTIVE = new AtomicReference<>(defaults());
	private static Path CONFIG_PATH;

	public static GeogenesisDimensionsConfig active() {
		return ACTIVE.get();
	}

	public static void init(Path gameDir) {
		CONFIG_PATH = gameDir.resolve("config/" + MOD_ID + "/config.json");
		if (Files.notExists(CONFIG_PATH)) {
			trySave(defaults());
		}
		load();
	}

	public static void load() {
		JsonObject json;
		try (var reader = Files.newBufferedReader(CONFIG_PATH)) {
			json = GsonHelper.parse(reader);
		} catch (IOException | RuntimeException e) {
			// Keep the broken file untouched so the user can fix it; don't overwrite it.
			LOGGER.error("Failed to read config {}, using defaults for this session", CONFIG_PATH, e);
			ACTIVE.set(defaults());
			return;
		}

		// The pre-split terrain_profile_weights option was never applied to
		// generation, so there is no user intent to carry over; drop the stale
		// key and let the save below rewrite the file with shape weights.
		json.remove("terrain_profile_weights");
		CODEC.parse(JsonOps.INSTANCE, json)
				.resultOrPartial(err -> LOGGER.warn("Problem in config {}: {}", CONFIG_PATH, err))
				.ifPresentOrElse(cfg -> {
					GeogenesisDimensionsConfig upgraded = upgradeLegacyDefaults(cfg);
					ACTIVE.set(upgraded);
					trySave(upgraded);
				}, () -> {
					LOGGER.warn("Config {} could not be parsed, using defaults for this session", CONFIG_PATH);
					ACTIVE.set(defaults());
				});
	}

	private static void trySave(GeogenesisDimensionsConfig cfg) {
		try {
			save(cfg);
		} catch (IOException e) {
			LOGGER.error("Failed to write config {}", CONFIG_PATH, e);
		}
	}

	public static void save(GeogenesisDimensionsConfig cfg) throws IOException {
		Files.createDirectories(CONFIG_PATH.getParent());
		var encoded = CODEC.encodeStart(JsonOps.INSTANCE, cfg)
				.getOrThrow(err -> new IOException("Failed to encode config: " + err));
		var gson = new GsonBuilder().setPrettyPrinting().create();
		Files.writeString(CONFIG_PATH, gson.toJson(encoded));
	}
}
