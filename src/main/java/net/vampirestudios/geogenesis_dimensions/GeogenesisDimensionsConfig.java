package net.vampirestudios.geogenesis_dimensions;

import com.google.gson.GsonBuilder;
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
		Map<TerrainProfile, Integer> terrainProfileWeights
) {
	private static final String MOD_ID = "geogenesis_dimensions";
	public static final int MAX_STONE_TYPES_PER_DIMENSION = 6;
	public static final int MAX_WOOD_TYPES_PER_DIMENSION = 5;

	private static final Codec<Map<TerrainProfile, Integer>> TERRAIN_PROFILE_WEIGHTS_CODEC =
			Codec.unboundedMap(Codec.STRING, Codec.INT).xmap(
					GeogenesisDimensionsConfig::decodeTerrainProfileWeights,
					GeogenesisDimensionsConfig::encodeTerrainProfileWeights
			);

	public static final Codec<GeogenesisDimensionsConfig> CODEC = RecordCodecBuilder.create(i -> i.group(
			Codec.intRange(1, 32).fieldOf("dimensions_per_world").forGetter(GeogenesisDimensionsConfig::dimensionsPerWorld),
			Codec.intRange(1, 500).fieldOf("biome_count_min").forGetter(GeogenesisDimensionsConfig::biomeCountMin),
			Codec.intRange(1, 500).fieldOf("biome_count_max").forGetter(GeogenesisDimensionsConfig::biomeCountMax),
			TERRAIN_PROFILE_WEIGHTS_CODEC.optionalFieldOf("terrain_profile_weights", defaultWeights())
					.forGetter(GeogenesisDimensionsConfig::terrainProfileWeights)
	).apply(i, GeogenesisDimensionsConfig::new));

	public GeogenesisDimensionsConfig {
		terrainProfileWeights = terrainProfileWeights == null || terrainProfileWeights.isEmpty()
				? defaultWeights()
				: new EnumMap<>(terrainProfileWeights);
	}

	public static GeogenesisDimensionsConfig defaults() {
		return new GeogenesisDimensionsConfig(10, 4, 10, defaultWeights());
	}

	public static int maxMaterialIndex() {
		int maxPerDimension = Math.max(MAX_STONE_TYPES_PER_DIMENSION, MAX_WOOD_TYPES_PER_DIMENSION);
		return Math.max(0, active().dimensionsPerWorld() * maxPerDimension - 1);
	}

	private static GeogenesisDimensionsConfig upgradeLegacyDefaults(GeogenesisDimensionsConfig cfg) {
		if (cfg.dimensionsPerWorld == 1 && cfg.biomeCountMin == 50 && cfg.biomeCountMax == 50) {
			return new GeogenesisDimensionsConfig(10, 4, 10, cfg.terrainProfileWeights);
		}
		return cfg;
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
					.ifPresentOrElse(cfg -> ACTIVE.set(upgradeLegacyDefaults(cfg)), () -> log("[Config] Using defaults"));
		} catch (Exception e) {
			log("[Config] Failed to read: " + e.getMessage());
			ACTIVE.set(defaults());
		}
	}

	public static void save(GeogenesisDimensionsConfig cfg) throws IOException {
		var json = CODEC.encodeStart(JsonOps.INSTANCE, cfg)
				.resultOrPartial(err -> log("[Config] Encode error: " + err))
				.orElseThrow(() -> new IOException("encode failed"));
		Files.createDirectories(CONFIG_PATH.getParent());
		var gson = new GsonBuilder().setPrettyPrinting().create();
		Files.writeString(CONFIG_PATH, gson.toJson(json));
	}

	private static void log(String s) {
		System.out.println("[GeogenesisDimensions] " + s);
	}
}
