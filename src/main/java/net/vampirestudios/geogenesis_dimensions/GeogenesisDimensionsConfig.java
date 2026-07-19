package net.vampirestudios.geogenesis_dimensions;

import com.google.gson.GsonBuilder;
import com.google.gson.JsonObject;
import com.mojang.serialization.Codec;
import com.mojang.serialization.JsonOps;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.minecraft.util.GsonHelper;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.EnumMap;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.concurrent.atomic.AtomicReference;

/**
 * Mod config: how many dimensions to generate per world, how big each one is, and
 * which {@link TerrainProfile} terrain shapes are eligible and how heavily weighted.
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
		Map<TerrainProfile, Integer> terrainProfileWeights
) {
	private static final String MOD_ID = "geogenesis_dimensions";
	public static final int MAX_STONE_TYPES_PER_DIMENSION = 32;
	public static final int MAX_WOOD_TYPES_PER_DIMENSION = 32;
	public static final int MAX_LEAF_VARIANTS_PER_WOOD = 5;

	private static final Codec<Map<TerrainProfile, Integer>> TERRAIN_PROFILE_WEIGHTS_CODEC =
			Codec.unboundedMap(Codec.STRING, Codec.INT).xmap(
					GeogenesisDimensionsConfig::decodeTerrainProfileWeights,
					GeogenesisDimensionsConfig::encodeTerrainProfileWeights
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
			TERRAIN_PROFILE_WEIGHTS_CODEC.optionalFieldOf("terrain_profile_weights", defaultWeights())
					.forGetter(GeogenesisDimensionsConfig::terrainProfileWeights)
	).apply(i, GeogenesisDimensionsConfig::new));

	public GeogenesisDimensionsConfig {
		materialSettings = materialSettings == null ? MaterialSettings.defaults() : materialSettings;
		treeSettings = treeSettings == null ? TreeSettings.defaults() : treeSettings;
		structureSettings = structureSettings == null ? StructureSettings.defaults() : structureSettings;
		visualSettings = visualSettings == null ? VisualSettings.defaults() : visualSettings;
		terrainProfileWeights = terrainProfileWeights == null || terrainProfileWeights.isEmpty()
				? defaultWeights()
				: new EnumMap<>(terrainProfileWeights);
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
				defaultWeights()
		);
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
					cfg.terrainProfileWeights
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
			return roll(random, stoneTypesMin, stoneTypesMax);
		}

		public int rollWoodCount(java.util.Random random) {
			return roll(random, woodTypesMin, woodTypesMax);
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
			boolean materialCairnsEnabled
	) {
		public static final Codec<StructureSettings> CODEC = RecordCodecBuilder.create(i -> i.group(
				Codec.BOOL.optionalFieldOf("themed_ruins_enabled", true).forGetter(StructureSettings::themedRuinsEnabled),
				Codec.BOOL.optionalFieldOf("material_cairns_enabled", true).forGetter(StructureSettings::materialCairnsEnabled)
		).apply(i, StructureSettings::new));

		public static StructureSettings defaults() {
			return new StructureSettings(true, true);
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

	/** Every terrain profile enabled with equal weight by default. */
	public static Map<TerrainProfile, Integer> defaultWeights() {
		Map<TerrainProfile, Integer> weights = new EnumMap<>(TerrainProfile.class);
		for (TerrainProfile profile : TerrainProfile.values()) {
			weights.put(profile, 10);
		}
		return weights;
	}

	private static TerrainProfile terrainProfileByName(String name) {
		try {
			return TerrainProfile.valueOf(name);
		} catch (IllegalArgumentException ignored) {
			return switch (name) {
				case "ROLLING_PLAINS" -> TerrainProfile.PLAINS;
				case "FRACTURED_SKYLANDS", "SKY_OCEAN", "FLOATING_ARCHIPELAGO" -> TerrainProfile.SKYLANDS;
				case "LUSH_CAVERNS", "GEOTHERMAL_CAVERNS", "FLOODED_CAVERNS", "HOLLOW_EARTH",
						"FUNGAL_UNDERGROWTH" -> TerrainProfile.CAVERNS;
				case "ABYSSAL_TRENCHES" -> TerrainProfile.ABYSSAL;
				case "VOLCANIC_HIGHLANDS" -> TerrainProfile.INFERNAL;
				case "VOID_ARCHIPELAGO" -> TerrainProfile.VOID;
				case "ATOLL_SEA" -> TerrainProfile.OCEANIC;
				case "MOUNTAINOUS", "GLACIAL" -> TerrainProfile.MOUNTAINS;
				case "BADLAND_SPIRES" -> TerrainProfile.SPIRES;
				case "CRYSTALLINE" -> TerrainProfile.STRATA;
				case "TECTONIC_RIFTS" -> TerrainProfile.RIFTS;
				default -> null;
			};
		}
	}

	private static Map<TerrainProfile, Integer> decodeTerrainProfileWeights(Map<String, Integer> rawWeights) {
		Map<TerrainProfile, Integer> weights = new EnumMap<>(TerrainProfile.class);
		for (Map.Entry<String, Integer> entry : rawWeights.entrySet()) {
			TerrainProfile profile = terrainProfileByName(entry.getKey());
			if (profile == null) continue;

			int weight = entry.getValue() == null ? 0 : entry.getValue();
			weights.merge(profile, weight, Integer::sum);
		}
		return weights.isEmpty() ? defaultWeights() : weights;
	}

	private static Map<String, Integer> encodeTerrainProfileWeights(Map<TerrainProfile, Integer> weights) {
		Map<String, Integer> encoded = new LinkedHashMap<>();
		for (Map.Entry<TerrainProfile, Integer> entry : weights.entrySet()) {
			encoded.put(entry.getKey().name(), entry.getValue());
		}
		return encoded;
	}

	private static int roll(java.util.Random random, int min, int max) {
		return min >= max ? min : min + random.nextInt(max - min + 1);
	}

	private static int clamp(int value, int min, int max) {
		return Math.max(min, Math.min(max, value));
	}

	// ----- State / IO (mirrors GeogenesisConfig) -----

	private static final AtomicReference<GeogenesisDimensionsConfig> ACTIVE = new AtomicReference<>(defaults());
	private static Path CONFIG_PATH;

	public static GeogenesisDimensionsConfig active() {
		return ACTIVE.get();
	}

	public static void init(Path gameDir) {
		CONFIG_PATH = gameDir.resolve("config/" + MOD_ID + "/config.json");
		try {
			if (Files.notExists(CONFIG_PATH)) save(defaults());
		} catch (IOException ignored) {
		}
		load();
	}

	public static void load() {
		try {
			var json = GsonHelper.parse(Files.newBufferedReader(CONFIG_PATH));
			var result = CODEC.parse(JsonOps.INSTANCE, json);
			result.resultOrPartial(err -> log("[Config] " + err))
					.ifPresentOrElse(cfg -> {
						GeogenesisDimensionsConfig upgraded = upgradeLegacyDefaults(cfg);
						ACTIVE.set(upgraded);
						try {
							save(upgraded);
						} catch (IOException ignored) {
						}
					}, () -> log("[Config] Using defaults"));
		} catch (Exception e) {
			log("[Config] Failed to read: " + e.getMessage());
			ACTIVE.set(defaults());
		}
	}

	public static void save(GeogenesisDimensionsConfig cfg) throws IOException {
		Files.createDirectories(CONFIG_PATH.getParent());
		var gson = new GsonBuilder().setPrettyPrinting().create();
		Files.writeString(CONFIG_PATH, gson.toJson(fullJson(cfg)));
	}

	private static JsonObject fullJson(GeogenesisDimensionsConfig cfg) {
		JsonObject root = new JsonObject();
		root.addProperty("dimensions_per_world", cfg.dimensionsPerWorld());
		root.addProperty("biome_count_min", cfg.biomeCountMin());
		root.addProperty("biome_count_max", cfg.biomeCountMax());
		root.add("material_settings", materialSettingsJson(cfg.materialSettings()));
		root.add("tree_settings", treeSettingsJson(cfg.treeSettings()));
		root.add("structure_settings", structureSettingsJson(cfg.structureSettings()));
		root.add("visual_settings", visualSettingsJson(cfg.visualSettings()));
		root.add("terrain_profile_weights", terrainProfileWeightsJson(cfg.terrainProfileWeights()));
		return root;
	}

	private static JsonObject materialSettingsJson(MaterialSettings settings) {
		JsonObject json = new JsonObject();
		json.addProperty("stone_types_min", settings.stoneTypesMin());
		json.addProperty("stone_types_max", settings.stoneTypesMax());
		json.addProperty("wood_types_min", settings.woodTypesMin());
		json.addProperty("wood_types_max", settings.woodTypesMax());
		return json;
	}

	private static JsonObject treeSettingsJson(TreeSettings settings) {
		JsonObject json = new JsonObject();
		json.addProperty("custom_trees_enabled", settings.customTreesEnabled());
		json.addProperty("replace_vanilla_trees", settings.replaceVanillaTrees());
		json.addProperty("custom_tree_placement_percent", settings.customTreePlacementPercent());
		return json;
	}

	private static JsonObject structureSettingsJson(StructureSettings settings) {
		JsonObject json = new JsonObject();
		json.addProperty("themed_ruins_enabled", settings.themedRuinsEnabled());
		json.addProperty("material_cairns_enabled", settings.materialCairnsEnabled());
		return json;
	}

	private static JsonObject visualSettingsJson(VisualSettings settings) {
		JsonObject json = new JsonObject();
		json.addProperty("biome_color_variation_enabled", settings.biomeColorVariationEnabled());
		json.addProperty("sky_color_variation", settings.skyColorVariation());
		json.addProperty("fog_color_variation", settings.fogColorVariation());
		json.addProperty("water_color_variation", settings.waterColorVariation());
		json.addProperty("plant_color_variation", settings.plantColorVariation());
		json.addProperty("plant_palette_diversity_enabled", settings.plantPaletteDiversityEnabled());
		return json;
	}

	private static JsonObject terrainProfileWeightsJson(Map<TerrainProfile, Integer> weights) {
		JsonObject json = new JsonObject();
		for (TerrainProfile profile : TerrainProfile.values()) {
			json.addProperty(profile.name(), weights.getOrDefault(profile, 0));
		}
		return json;
	}

	private static void log(String s) {
		System.out.println("[GeogenesisDimensions] " + s);
	}
}
