package net.vampirestudios.geogenesis_dimensions;

import com.google.gson.Gson;
import com.google.gson.JsonObject;
import com.mojang.serialization.JavaOps;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.packs.PackType;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.level.Level;
import net.vampirestudios.packwright.api.RuntimeResourcePack;
import net.vampirestudios.packwright.data.worldgen.AttributeValue;
import net.vampirestudios.packwright.data.worldgen.EnvironmentAttributes;
import net.vampirestudios.packwright.data.worldgen.biome.Biome;
import net.vampirestudios.packwright.data.worldgen.dimension.DimensionType;

import java.nio.charset.StandardCharsets;
import java.util.*;

import static net.vampirestudios.packwright.util.ResourceHelpers.vanillaId;

/**
 * Builds seed-based biomes + a dimension using:
 * - TerrainProfile + BiomeTheme + BiomeKind (for profile/theme/biome type)
 * - SeedNameGenerator (for names)
 * and injects them via ARRP.
 */
public final class SeededWorldgenBuilder {

    private SeededWorldgenBuilder() {}

    private static final String MOD_ID = "geogenesis_dimensions";
	private static final Gson GSON = new Gson();

	private record GeneratedBiome(Biome biome, String skyColor, String fogColor, String waterColor,
								  String grassColor, String dryFoliageColor) {}

	/**
	 * Build one dimension and optionally apply the civilization simulation history
	 * generated across the full set of dimensions for this world. The dimension's own
	 * {@code LevelStem} definition is written into {@code pendingDimensions} instead of
	 * {@code rrp} - it gets registered directly into the LEVEL_STEM registry at
	 * {@code DimensionRegistryEvents.LOAD} time (see {@code RegistryLoadTaskFreezeMixin}),
	 * not read back from a resource-pack file.
	 */
	public static ResourceKey<Level> buildForSeed(RuntimeResourcePack rrp, long seed, TerrainProfile profile,
			CivilizationSystem.History civilizationHistory, Map<Identifier, com.google.gson.JsonElement> pendingDimensions) {
		return buildForSeed(rrp, rrp, seed, profile, civilizationHistory, pendingDimensions);
	}

	public static ResourceKey<Level> buildForSeed(RuntimeResourcePack dataPack, RuntimeResourcePack assetPack, long seed, TerrainProfile profile,
			CivilizationSystem.History civilizationHistory, Map<Identifier, com.google.gson.JsonElement> pendingDimensions) {
		Random r = new Random(seed);

		// 0) This dimension's own material colors/indices, purely
		// from this dimension's own seed - see MaterialAllocator for the cursor/baking).
		net.vampirestudios.geogenesis_dimensions.material.MaterialAssignment materials =
				net.vampirestudios.geogenesis_dimensions.material.MaterialAllocator.allocate(assetPack, dataPack, r);
		BiomeTheme biomeTheme = BiomeThemeCatalog.themeFor(profile, r);

		// Short hash so IDs are seed-flavoured but not insane
		String hash = SeedNameGenerator.shortHash(seed);

		// 0b) This dimension's own custom-designed trees, using its own wood/leaves colors.
		Identifier[] treeFeatureIds = DimensionFeatures.registerTrees(dataPack, hash, materials);

		// 2) How many biomes this dimension actually gets
		GeogenesisDimensionsConfig config = GeogenesisDimensionsConfig.active();
		int biomeCount = config.biomeCountMin() >= config.biomeCountMax()
				? config.biomeCountMin()
				: config.biomeCountMin() + r.nextInt(config.biomeCountMax() - config.biomeCountMin() + 1);

		float totalTemp = 0.0f;

		// 4) Generate IDs + display names for each biome
		Map<Identifier, String> biomeIdToName = new LinkedHashMap<>();
		Map<Identifier, BiomeKind> biomeIdToKind = new LinkedHashMap<>();

		for (int i = 0; i < biomeCount; i++) {
			// Allow duplicates: same BiomeKind can be reused for multiple biomes,
			// but the selected dimension theme controls core/accent weighting.
			BiomeKind kind = biomeTheme.pickBiome(r, i);

			float t = baseTemperature(kind);
			float h = baseHumidity(kind);
			totalTemp += t;

			String biomeName = SeedNameGenerator.biomeName(r, kind, t, h, true);
			String biomePath = slugify(biomeName);
			Identifier biomeId = Identifier.fromNamespaceAndPath(MOD_ID, biomePath);

			// Avoid ID collisions if name generator repeats
			int suffix = 1;
			while (biomeIdToName.containsKey(biomeId)) {
				String altPath = biomePath + "_" + suffix++;
				biomeId = Identifier.fromNamespaceAndPath(MOD_ID, altPath);
			}

			biomeIdToName.put(biomeId, biomeName);
			biomeIdToKind.put(biomeId, kind);
			// NOTE: Random is now passed in so the same kind can look different per biome
			Identifier treeFeatureId = treeFeatureIds.length == 0 || !supportsCustomTrees(kind)
					? null
					: treeFeatureIds[i % treeFeatureIds.length];
			addBiome(dataPack, biomeId, generateBiomeJson(kind, t, h, r, treeFeatureId, biomeTheme));
		}

		float avgTemp = totalTemp / biomeCount;

		String dimensionName = SeedNameGenerator.dimensionName(r, profile, biomeTheme, avgTemp);

		// e.g. "Shattered Sky Expanse" -> "shattered_sky_basin_3bvpqj"
		String dimensionPath     = nameToId(dimensionName, hash);
		String dimensionTypePath = dimensionPath + "_type";

		Identifier dimensionTypeId = Identifier.fromNamespaceAndPath(MOD_ID, dimensionTypePath);
		Identifier dimensionId     = Identifier.fromNamespaceAndPath(MOD_ID, dimensionPath);

		// 5) Dimension type
		dataPack.addDimensionType(dimensionTypeId, generateDimensionTypeJson());

		// 5b) This dimension's own per-biome surface rules: living biomes keep a
		// dirt-like top for trees, while rocky/fantasy profiles expose custom stone,
		// sand, mud, clay, netherrack, end stone, etc. instead of the overworld grass blanket.
		String noiseSettingsRef = SurfaceRuleGenerator.registerNoiseSettings(dataPack, dimensionPath, profile, biomeIdToName, biomeIdToKind, materials, r);

		// 6) Dimension itself (multi-noise with our generated biomes) - registered directly
		// into the LEVEL_STEM registry at DimensionRegistryEvents.LOAD time, not via rrp.
		pendingDimensions.put(dimensionId, generateDimensionJson(dimensionTypeId, biomeIdToName, biomeIdToKind, noiseSettingsRef));

		// 7) A first-pass structure themed to this dimension's profile/theme.
		StructureGenerator.addStructureForDimension(dataPack, profile, biomeTheme, dimensionPath, biomeIdToName.keySet(), r, civilizationHistory);

		// 7b) A second, material-driven structure built from this dimension's own stone.
		MaterialCairnStructure.registerForDimension(dataPack, dimensionPath, biomeIdToName.keySet(), r, materials);

		// 8) Debuggable history hook for future lore/structure/biome systems.
		addCivilizationHistoryJson(dataPack, dimensionPath, dimensionName, civilizationHistory);

		// 9) Lang file (if you want it)
		// addClientJson(
		//         rrp,
		//         "lang/en_us",
		//         generateLangJson(
		//                 biomeIdToName.entrySet().stream()
		//                         .collect(Collectors.toMap(
		//                                 e -> e.getKey().toString(),
		//                                 Map.Entry::getValue
		//                         )),
		//                 dimensionPath,
		//                 dimensionName
		//         )
		// );

		ResourceKey<Level> dimensionKey = ResourceKey.create(Registries.DIMENSION, dimensionId);
		net.vampirestudios.geogenesis_dimensions.material.MaterialAllocator.record(dimensionKey, materials);
		return dimensionKey;
    }

	private static float baseTemperature(BiomeKind kind) {
		return switch (kind) {
			case TEMPERATE_FOREST     -> 0.7f;
			case BOREAL_FOREST        -> 0.25f;

			case PLAINS, MEADOW       -> 0.8f;
			case SAVANNA, STEPPE      -> 1.0f;

			case SWAMP, MARSH, FEN    -> 0.8f;
			case MANGROVE_SWAMP       -> 0.95f;
			case BOG                  -> 0.6f;

			case DESERT_SANDY         -> 2.0f;
			case DESERT_ROCKY         -> 1.8f;
			case SEMI_ARID_GRASSLAND  -> 1.4f;
			case SALT_FLATS           -> 1.5f;

			case ALPINE_MOUNTAIN      -> -0.3f;
			case HIGHLANDS            -> 0.4f;
			case STONY_PEAKS          -> 0.0f;
			case TUNDRA               -> -0.5f;
			case VOLCANIC_MOUNTAIN    -> 1.6f;

			case COAST_BEACH          -> 1.2f;
			case COAST_CLIFF          -> 0.9f;
			case COAST_DUNES          -> 1.3f;
			case OCEAN_TEMPERATE      -> 0.5f;
			case OCEAN_TROPICAL       -> 1.0f;
			case OCEAN_FROZEN         -> -1.0f;
			case RIVER, LAKE          -> 0.5f;

			case CAVERN_LUSH          -> 0.8f;
			case CAVERN_DRIPSTONE     -> 0.6f;
			case CAVERN_CRYSTAL       -> 0.4f;
			case DEEP_DARK            -> 0.1f;

			case MUSHROOM_FIELDS      -> 0.9f;
			case BLOSSOM_FOREST       -> 0.8f;

			case GLOWING_FOREST       -> 0.7f;
			case SHADOW_FEN           -> 0.5f;
			case FUNGAL_FOREST        -> 0.8f;
			case GEODE_GARDEN         -> 0.4f;

			case SKY_ISLANDS_LUSH     -> 0.8f;
			case SKY_ISLANDS_BARREN   -> 0.25f;
			case SKY_ISLANDS_STONY    -> 0.4f;
			case VOID_MEADOW          -> 0.3f;

			case INFERNAL_WASTES      -> 2.0f;
			case INFERNAL_BASALT      -> 1.7f;
			case INFERNAL_BRIMSTONE   -> 2.2f;

			default                   -> 0.6f;
		};
	}

	private static float baseHumidity(BiomeKind kind) {
		return switch (kind) {
			case TEMPERATE_FOREST     -> 0.8f;
			case BOREAL_FOREST        -> 0.7f;
			case AUTUMN_FOREST        -> 0.7f;
			case MUSHROOM_FIELDS      -> 1.0f;
			case BLOSSOM_FOREST       -> 0.9f;

			case PLAINS, MEADOW       -> 0.5f;
			case SAVANNA, STEPPE      -> 0.2f;

			case SWAMP, MARSH, FEN    -> 0.9f;
			case MANGROVE_SWAMP       -> 1.0f;
			case BOG                  -> 0.95f;

			case DESERT_SANDY         -> 0.05f;
			case DESERT_ROCKY         -> 0.1f;
			case SEMI_ARID_GRASSLAND  -> 0.25f;
			case SALT_FLATS           -> 0.0f;

			case ALPINE_MOUNTAIN      -> 0.5f;
			case HIGHLANDS            -> 0.5f;
			case STONY_PEAKS          -> 0.4f;
			case TUNDRA               -> 0.3f;
			case VOLCANIC_MOUNTAIN    -> 0.2f;

			case COAST_BEACH          -> 0.7f;
			case COAST_CLIFF          -> 0.6f;
			case COAST_DUNES          -> 0.4f;
			case OCEAN_TEMPERATE      -> 1.0f;
			case OCEAN_TROPICAL       -> 1.0f;
			case OCEAN_FROZEN         -> 0.85f;
			case RIVER, LAKE          -> 0.9f;

			case CAVERN_LUSH          -> 1.0f;
			case CAVERN_DRIPSTONE     -> 0.7f;
			case CAVERN_CRYSTAL       -> 0.6f;
			case DEEP_DARK            -> 0.2f;

			case GLOWING_FOREST       -> 1.0f;
			case SHADOW_FEN           -> 1.0f;
			case FUNGAL_FOREST        -> 1.0f;
			case GEODE_GARDEN         -> 0.7f;

			case SKY_ISLANDS_LUSH     -> 0.9f;
			case SKY_ISLANDS_BARREN   -> 0.1f;
			case SKY_ISLANDS_STONY    -> 0.4f;
			case VOID_MEADOW          -> 0.3f;

			case INFERNAL_WASTES      -> 0.0f;
			case INFERNAL_BASALT      -> 0.0f;
			case INFERNAL_BRIMSTONE   -> 0.0f;

			default                   -> 0.7f;
		};
	}

	private static boolean supportsCustomTrees(BiomeKind kind) {
		return switch (kind) {
			case TEMPERATE_FOREST, BOREAL_FOREST, TROPICAL_RAIN_FOREST, MEDITERRANEAN_FOREST, AUTUMN_FOREST,
					PLAINS, MEADOW, PRAIRIE, SAVANNA, STEPPE,
					SWAMP, MANGROVE_SWAMP, MARSH, BOG, FEN,
					HIGHLANDS, TUNDRA,
					MUSHROOM_FIELDS, BLOSSOM_FOREST,
					GLOWING_FOREST, SHADOW_FEN, FUNGAL_FOREST, GEODE_GARDEN,
					SKY_ISLANDS_LUSH, VOID_MEADOW -> true;
			default -> false;
		};
	}

    // ---------------------------------------------------------------------
    // JSON generators
    // ---------------------------------------------------------------------

	private static GeneratedBiome generateBiomeJson(BiomeKind kind, float temperature, float humidity, Random random,
													Identifier treeFeatureId, BiomeTheme biomeTheme) {
		// Per-biome palettes + attributes
		String fogColor;
		String skyColor;
		String waterColor;
		String grassColor;
		String dryFoliageColor;
		boolean hasPrecipitation;
		float spawnProbability;

		Biome.Generation generation = new Biome.Generation();
		Biome.SpawnSettings spawn = new Biome.SpawnSettings();

		switch (kind) {
			// ------------------------------------------------------
			// FORESTS
			// ------------------------------------------------------
			case TEMPERATE_FOREST -> {
				fogColor        = "#c0d8ff";
				skyColor        = "#78a7ff";
				waterColor      = "#3f76e4";
				grassColor      = "#7fb238";
				dryFoliageColor = "#8a8c2c";
				hasPrecipitation = true;
				spawnProbability = 0.3f;

				generation
						.addCarver(vanillaId("cave"))
						.addCarver(vanillaId("cave_extra_underground"))
						.addCarver(vanillaId("canyon"))
						.addFeature(6, vanillaId("ore_coal_upper"))
						.addFeature(6, vanillaId("ore_iron_middle"))
						.addFeature(9, vanillaId("forest_flowers"))
						.addFeature(9, vanillaId("patch_grass_forest"))
						.addFeature(9, vanillaId("trees_plains"));

				spawn
						.setCreatureSpawnProbability(spawnProbability)
						.addSpawner("creature", vanillaId("pig"), 10, 2, 4)
						.addSpawner("creature", vanillaId("cow"), 8, 2, 4)
						.addSpawner("creature", vanillaId("sheep"), 10, 4, 4)
						.addSpawner("monster", vanillaId("zombie"), 95, 4, 4)
						.addSpawner("monster", vanillaId("skeleton"), 80, 4, 4);
			}
			case BOREAL_FOREST -> {
				fogColor        = "#c6d0e0";
				skyColor        = "#7a8fb3";
				waterColor      = "#3a5e8c";
				grassColor      = "#6b8e4a";
				dryFoliageColor = "#7b7f3a";
				hasPrecipitation = true;
				spawnProbability = 0.22f;

				generation
						.addCarver(vanillaId("cave"))
						.addCarver(vanillaId("cave_extra_underground"))
						.addFeature(6, vanillaId("ore_coal_upper"))
						.addFeature(6, vanillaId("ore_iron_middle"))
						.addFeature(9, vanillaId("patch_grass_taiga"))
						.addFeature(9, vanillaId("patch_grass_taiga_2"))
						.addFeature(9, vanillaId("trees_snowy"))
						.addFeature(9, vanillaId("trees_taiga"));

				spawn
						.setCreatureSpawnProbability(spawnProbability)
						.addSpawner("creature", vanillaId("wolf"), 6, 2, 3)
						.addSpawner("creature", vanillaId("fox"), 4, 1, 2)
						.addSpawner("monster", vanillaId("zombie"), 90, 4, 4)
						.addSpawner("monster", vanillaId("skeleton"), 90, 4, 4);
			}
			case TROPICAL_RAIN_FOREST -> {
				fogColor        = "#b4e0aa";
				skyColor        = "#6ac0ff";
				waterColor      = "#3f76e4";
				grassColor      = "#4fbf4f";
				dryFoliageColor = "#4fa85a";
				hasPrecipitation = true;
				spawnProbability = 0.35f;

				generation
						.addCarver(vanillaId("cave"))
						.addFeature(6, vanillaId("ore_coal_upper"))
						.addFeature(6, vanillaId("ore_copper_large"))
						.addFeature(9, vanillaId("jungle_bush"))
						.addFeature(9, vanillaId("patch_grass_jungle"))
						.addFeature(9, vanillaId("trees_jungle"))
						.addFeature(9, vanillaId("trees_sparse_jungle"));

				spawn
						.setCreatureSpawnProbability(spawnProbability)
						.addSpawner("creature", vanillaId("parrot"), 8, 1, 2)
						.addSpawner("creature", vanillaId("ocelot"), 4, 1, 2)
						.addSpawner("monster", vanillaId("zombie"), 90, 4, 4)
						.addSpawner("monster", vanillaId("skeleton"), 70, 4, 4)
						.addSpawner("monster", vanillaId("spider"), 70, 2, 3);
			}
			case MEDITERRANEAN_FOREST -> {
				fogColor        = "#d8e0c0";
				skyColor        = "#87b0ff";
				waterColor      = "#3f76e4";
				grassColor      = "#8aa85a";
				dryFoliageColor = "#c2b560";
				hasPrecipitation = false;
				spawnProbability = 0.2f;

				generation
						.addCarver(vanillaId("cave"))
						.addFeature(6, vanillaId("ore_copper"))
						.addFeature(6, vanillaId("ore_iron_middle"))
						.addFeature(9, vanillaId("acacia"))
						.addFeature(9, vanillaId("acacia_checked"))
						.addFeature(9, vanillaId("patch_grass_normal"))
						.addFeature(9, vanillaId("patch_grass_savanna"));

				spawn
						.setCreatureSpawnProbability(spawnProbability)
						.addSpawner("creature", vanillaId("sheep"), 8, 2, 3)
						.addSpawner("creature", vanillaId("goat"), 6, 1, 3)
						.addSpawner("monster", vanillaId("zombie"), 90, 4, 4);
			}
			case AUTUMN_FOREST -> {
				fogColor        = "#e0c8aa";
				skyColor        = "#ffb07a";
				waterColor      = "#3f76e4";
				grassColor      = "#c0a85a";
				dryFoliageColor = "#e08c3a";
				hasPrecipitation = true;
				spawnProbability = 0.28f;

				generation
						.addCarver(vanillaId("cave"))
						.addFeature(6, vanillaId("ore_coal_upper"))
						.addFeature(9, vanillaId("brown_mushroom_normal"))
						.addFeature(9, vanillaId("flower_forest_flowers"))
						.addFeature(9, vanillaId("forest_flowers"))
						.addFeature(9, vanillaId("patch_grass_forest"))
						.addFeature(9, vanillaId("red_mushroom_normal"));

				spawn
						.setCreatureSpawnProbability(spawnProbability)
						.addSpawner("creature", vanillaId("fox"), 6, 2, 3)
						.addSpawner("creature", vanillaId("rabbit"), 6, 2, 3)
						.addSpawner("monster", vanillaId("zombie"), 90, 4, 4)
						.addSpawner("monster", vanillaId("skeleton"), 80, 4, 4);
			}

			// ------------------------------------------------------
			// PLAINS / GRASSLANDS
			// ------------------------------------------------------
			case PLAINS -> {
				fogColor        = "#c0d8ff";
				skyColor        = "#78a7ff";
				waterColor      = "#3f76e4";
				grassColor      = "#91bd59";
				dryFoliageColor = "#b1cf72";
				hasPrecipitation = true;
				spawnProbability = 0.25f;

				generation
						.addCarver(vanillaId("cave"))
						.addFeature(6, vanillaId("ore_coal_upper"))
						.addFeature(9, vanillaId("flower_plains"))
						.addFeature(9, vanillaId("patch_grass_plain"))
						.addFeature(9, vanillaId("trees_plains"));

				spawn
						.setCreatureSpawnProbability(spawnProbability)
						.addSpawner("creature", vanillaId("horse"), 5, 2, 3)
						.addSpawner("creature", vanillaId("cow"), 8, 2, 3)
						.addSpawner("monster", vanillaId("zombie"), 95, 4, 4);
			}
			case MEADOW -> {
				fogColor        = "#d0e8ff";
				skyColor        = "#80b7ff";
				waterColor      = "#3f76e4";
				grassColor      = "#8fdc6a";
				dryFoliageColor = "#b0dd7a";
				hasPrecipitation = true;
				spawnProbability = 0.3f;

				generation
						.addCarver(vanillaId("cave"))
						.addFeature(6, vanillaId("ore_iron_middle"))
						.addFeature(9, vanillaId("flower_meadow"))
						.addFeature(9, vanillaId("patch_grass_meadow"))
						.addFeature(9, vanillaId("trees_meadow"))
						.addFeature(9, vanillaId("wildflowers_meadow"));

				spawn
						.setCreatureSpawnProbability(spawnProbability)
						.addSpawner("creature", vanillaId("sheep"), 10, 4, 4)
						.addSpawner("creature", vanillaId("cow"), 6, 2, 3)
						.addSpawner("monster", vanillaId("zombie"), 90, 4, 4)
						.addSpawner("monster", vanillaId("skeleton"), 80, 4, 4);
			}
			case PRAIRIE -> {
				fogColor        = "#d8e4c0";
				skyColor        = "#82b6ff";
				waterColor      = "#3f76e4";
				grassColor      = "#a2c763";
				dryFoliageColor = "#d1cb7b";
				hasPrecipitation = false;
				spawnProbability = 0.22f;

				generation
						.addCarver(vanillaId("cave"))
						.addFeature(6, vanillaId("ore_iron_middle"))
						.addFeature(9, vanillaId("patch_grass_meadow"))
						.addFeature(9, vanillaId("patch_grass_plain"));

				spawn
						.setCreatureSpawnProbability(spawnProbability)
						.addSpawner("creature", vanillaId("horse"), 6, 2, 3)
						.addSpawner("creature", vanillaId("donkey"), 2, 1, 2)
						.addSpawner("monster", vanillaId("zombie"), 90, 4, 4);
			}
			case SAVANNA -> {
				fogColor        = "#e4e0c0";
				skyColor        = "#f2c878";
				waterColor      = "#3f76e4";
				grassColor      = "#b0b24b";
				dryFoliageColor = "#d3c24a";
				hasPrecipitation = false;
				spawnProbability = 0.18f;

				generation
						.addCarver(vanillaId("cave"))
						.addFeature(6, vanillaId("ore_iron_middle"))
						.addFeature(9, vanillaId("patch_grass_savanna"))
						.addFeature(9, vanillaId("trees_savanna"))
						.addFeature(9, vanillaId("trees_windswept_savanna"));

				spawn
						.setCreatureSpawnProbability(spawnProbability)
						.addSpawner("creature", vanillaId("horse"), 4, 2, 3)
						.addSpawner("creature", vanillaId("llama"), 2, 1, 2)
						.addSpawner("monster", vanillaId("zombie"), 95, 4, 4);
			}
			case STEPPE -> {
				fogColor        = "#dfdec5";
				skyColor        = "#b2cbdc";
				waterColor      = "#3f76e4";
				grassColor      = "#b5b57a";
				dryFoliageColor = "#d4c788";
				hasPrecipitation = false;
				spawnProbability = 0.15f;

				generation
						.addCarver(vanillaId("cave"))
						.addFeature(6, vanillaId("ore_coal_upper"))
						.addFeature(9, vanillaId("patch_dry_grass_desert"))
						.addFeature(9, vanillaId("patch_grass_normal"));

				spawn
						.setCreatureSpawnProbability(spawnProbability)
						.addSpawner("creature", vanillaId("rabbit"), 8, 2, 3)
						.addSpawner("monster", vanillaId("zombie"), 90, 4, 4);
			}

			// ------------------------------------------------------
			// WETLANDS
			// ------------------------------------------------------
			case SWAMP -> {
				fogColor        = "#6b6f4f";
				skyColor        = "#75815b";
				waterColor      = "#3a4f3d";
				grassColor      = "#6a8b52";
				dryFoliageColor = "#7b8c52";
				hasPrecipitation = true;
				spawnProbability = 0.28f;

				generation
						.addCarver(vanillaId("cave"))
						.addFeature(6, vanillaId("ore_clay"))
						.addFeature(9, vanillaId("flower_swamp"))
						.addFeature(9, vanillaId("patch_firefly_bush_near_water_swamp"))
						.addFeature(9, vanillaId("patch_firefly_bush_swamp"))
						.addFeature(9, vanillaId("patch_sugar_cane_swamp"))
						.addFeature(9, vanillaId("seagrass_swamp"))
						.addFeature(9, vanillaId("trees_swamp"));

				spawn
						.setCreatureSpawnProbability(spawnProbability)
						.addSpawner("creature", vanillaId("frog"), 8, 2, 4)
						.addSpawner("monster", vanillaId("slime"), 6, 1, 3)
						.addSpawner("monster", vanillaId("zombie"), 90, 4, 4);
			}
			case MANGROVE_SWAMP -> {
				fogColor        = "#54604c";
				skyColor        = "#647754";
				waterColor      = "#274233";
				grassColor      = "#5b8b4a";
				dryFoliageColor = "#6a9452";
				hasPrecipitation = true;
				spawnProbability = 0.3f;

				generation
						.addCarver(vanillaId("cave"))
						.addFeature(6, vanillaId("ore_clay"))
						.addFeature(9, vanillaId("patch_sugar_cane_swamp"))
						.addFeature(9, vanillaId("seagrass_swamp"))
						.addFeature(9, vanillaId("trees_swamp"));

				spawn
						.setCreatureSpawnProbability(spawnProbability)
						.addSpawner("creature", vanillaId("frog"), 10, 3, 4)
						.addSpawner("monster", vanillaId("zombie"), 90, 4, 4);
			}
			case MARSH -> {
				fogColor        = "#707857";
				skyColor        = "#7c8b66";
				waterColor      = "#375040";
				grassColor      = "#6c9a55";
				dryFoliageColor = "#7ba05c";
				hasPrecipitation = true;
				spawnProbability = 0.26f;

				generation
						.addCarver(vanillaId("cave"))
						.addFeature(6, vanillaId("disk_clay"))
						.addFeature(6, vanillaId("disk_gravel"))
						.addFeature(9, vanillaId("disk_grass"))
						.addFeature(9, vanillaId("seagrass_swamp"));

				spawn
						.setCreatureSpawnProbability(spawnProbability)
						.addSpawner("creature", vanillaId("frog"), 6, 2, 3)
						.addSpawner("monster", vanillaId("zombie"), 90, 4, 4);
			}
			case BOG -> {
				fogColor        = "#4a4f37";
				skyColor        = "#5b6744";
				waterColor      = "#242b23";
				grassColor      = "#4f7444";
				dryFoliageColor = "#5c7b47";
				hasPrecipitation = true;
				spawnProbability = 0.2f;

				generation
						.addCarver(vanillaId("cave"))
						.addFeature(6, vanillaId("disk_clay"))
						.addFeature(9, vanillaId("brown_mushroom_swamp"))
						.addFeature(9, vanillaId("red_mushroom_swamp"));

				spawn
						.setCreatureSpawnProbability(spawnProbability)
						.addSpawner("monster", vanillaId("zombie"), 90, 4, 4)
						.addSpawner("monster", vanillaId("skeleton"), 80, 4, 4);
			}
			case FEN -> {
				fogColor        = "#6e7d5c";
				skyColor        = "#7a8d6a";
				waterColor      = "#3b4c32";
				grassColor      = "#6fa26a";
				dryFoliageColor = "#7cb06d";
				hasPrecipitation = true;
				spawnProbability = 0.24f;

				generation
						.addCarver(vanillaId("cave"))
						.addFeature(6, vanillaId("disk_clay"))
						.addFeature(9, vanillaId("disk_grass"))
						.addFeature(9, vanillaId("patch_grass_normal"));

				spawn
						.setCreatureSpawnProbability(spawnProbability)
						.addSpawner("creature", vanillaId("sheep"), 6, 2, 3)
						.addSpawner("monster", vanillaId("zombie"), 90, 4, 4);
			}

			// ------------------------------------------------------
			// DESERTS / ARID
			// ------------------------------------------------------
			case DESERT_SANDY -> {
				fogColor        = "#f4e2b0";
				skyColor        = "#f6d87a";
				waterColor      = "#3f76e4";
				grassColor      = "#d0c06a";
				dryFoliageColor = "#e0d07a";
				hasPrecipitation = false;
				spawnProbability = 0.1f;

				generation
						.addCarver(vanillaId("cave"))
						.addFeature(6, vanillaId("desert_well"))
						.addFeature(6, vanillaId("disk_sand"))
						.addFeature(6, vanillaId("ore_gold"))
						.addFeature(9, vanillaId("patch_cactus_desert"))
						.addFeature(9, vanillaId("patch_dry_grass_desert"))
						.addFeature(9, vanillaId("patch_sugar_cane_desert"));

				spawn
						.setCreatureSpawnProbability(spawnProbability)
						.addSpawner("creature", vanillaId("rabbit"), 10, 2, 3)
						.addSpawner("monster", vanillaId("husk"), 95, 4, 4);
			}
			case DESERT_ROCKY -> {
				fogColor        = "#e4d2a0";
				skyColor        = "#e6c878";
				waterColor      = "#3f76e4";
				grassColor      = "#c4b077";
				dryFoliageColor = "#d4c08b";
				hasPrecipitation = false;
				spawnProbability = 0.08f;

				generation
						.addCarver(vanillaId("cave"))
						.addFeature(6, vanillaId("disk_gravel"))
						.addFeature(6, vanillaId("disk_sand"))
						.addFeature(6, vanillaId("forest_rock"))
						.addFeature(9, vanillaId("patch_dead_bush"))
						.addFeature(9, vanillaId("patch_dead_bush_2"));

				spawn
						.setCreatureSpawnProbability(spawnProbability)
						.addSpawner("monster", vanillaId("husk"), 90, 4, 4)
						.addSpawner("monster", vanillaId("zombie"), 20, 2, 3);
			}
			case SEMI_ARID_GRASSLAND -> {
				fogColor        = "#e1dfb8";
				skyColor        = "#e4d07a";
				waterColor      = "#3f76e4";
				grassColor      = "#c8c26d";
				dryFoliageColor = "#dcd37a";
				hasPrecipitation = false;
				spawnProbability = 0.14f;

				generation
						.addCarver(vanillaId("cave"))
						.addFeature(9, vanillaId("patch_dry_grass_badlands"))
						.addFeature(9, vanillaId("patch_dry_grass_desert"))
						.addFeature(9, vanillaId("patch_grass_normal"));

				spawn
						.setCreatureSpawnProbability(spawnProbability)
						.addSpawner("creature", vanillaId("rabbit"), 8, 2, 3)
						.addSpawner("monster", vanillaId("zombie"), 90, 4, 4);
			}
			case SALT_FLATS -> {
				fogColor        = "#f5f2e5";
				skyColor        = "#e7e3d4";
				waterColor      = "#97a1a9";
				grassColor      = "#dcdac9";
				dryFoliageColor = "#e4e1d0";
				hasPrecipitation = false;
				spawnProbability = 0.05f;

				generation
						.addCarver(vanillaId("cave"))
						.addFeature(6, vanillaId("disk_gravel"))
						.addFeature(6, vanillaId("disk_sand"))
						.addFeature(9, vanillaId("patch_dead_bush_2"));

				spawn
						.setCreatureSpawnProbability(spawnProbability)
						.addSpawner("monster", vanillaId("husk"), 40, 1, 2);
			}

			// ------------------------------------------------------
			// MOUNTAINS / HIGHLANDS / TUNDRA
			// ------------------------------------------------------
			case ALPINE_MOUNTAIN -> {
				fogColor        = "#d6e4f0";
				skyColor        = "#8fb2e8";
				waterColor      = "#3f76e4";
				grassColor      = "#9abf8b";
				dryFoliageColor = "#cfdcc0";
				hasPrecipitation = true;
				spawnProbability = 0.2f;

				generation
						.addCarver(vanillaId("cave"))
						.addFeature(6, vanillaId("ore_coal_upper"))
						.addFeature(6, vanillaId("ore_iron_upper"))
						.addFeature(9, vanillaId("ice_spike"))
						.addFeature(9, vanillaId("pile_snow"))
						.addFeature(9, vanillaId("pine_on_snow"))
						.addFeature(9, vanillaId("spruce_on_snow"))
						.addFeature(9, vanillaId("trees_snowy"));

				spawn
						.setCreatureSpawnProbability(spawnProbability)
						.addSpawner("creature", vanillaId("goat"), 10, 2, 3)
						.addSpawner("monster", vanillaId("stray"), 30, 1, 2)
						.addSpawner("monster", vanillaId("zombie"), 80, 4, 4);
			}
			case HIGHLANDS -> {
				fogColor        = "#cfd6ea";
				skyColor        = "#8ba3d6";
				waterColor      = "#3f76e4";
				grassColor      = "#8ab067";
				dryFoliageColor = "#b4c976";
				hasPrecipitation = true;
				spawnProbability = 0.22f;

				generation
						.addCarver(vanillaId("cave"))
						.addFeature(6, vanillaId("forest_rock"))
						.addFeature(6, vanillaId("ore_iron_upper"))
						.addFeature(9, vanillaId("patch_grass_forest"))
						.addFeature(9, vanillaId("trees_plains"));

				spawn
						.setCreatureSpawnProbability(spawnProbability)
						.addSpawner("creature", vanillaId("goat"), 6, 2, 3)
						.addSpawner("monster", vanillaId("zombie"), 90, 4, 4);
			}
			case STONY_PEAKS -> {
				fogColor        = "#d3d4d8";
				skyColor        = "#a5b1c4";
				waterColor      = "#3f76e4";
				grassColor      = "#9aa683";
				dryFoliageColor = "#b1b894";
				hasPrecipitation = true;
				spawnProbability = 0.16f;

				generation
						.addCarver(vanillaId("cave"))
						.addFeature(6, vanillaId("forest_rock"))
						.addFeature(6, vanillaId("ore_coal_upper"))
						.addFeature(6, vanillaId("ore_iron_upper"));

				spawn
						.setCreatureSpawnProbability(spawnProbability)
						.addSpawner("monster", vanillaId("goat"), 4, 1, 2)
						.addSpawner("monster", vanillaId("zombie"), 80, 4, 4);
			}
			case TUNDRA -> {
				fogColor        = "#dfe8f0";
				skyColor        = "#c7d6e8";
				waterColor      = "#3f76e4";
				grassColor      = "#b7c6b0";
				dryFoliageColor = "#c7d6c0";
				hasPrecipitation = true;
				spawnProbability = 0.12f;

				generation
						.addCarver(vanillaId("cave"))
						.addFeature(6, vanillaId("ore_coal_lower"))
						.addFeature(9, vanillaId("ice_patch"))
						.addFeature(9, vanillaId("ice_spike"))
						.addFeature(9, vanillaId("patch_grass_taiga_2"))
						.addFeature(9, vanillaId("pile_snow"))
						.addFeature(9, vanillaId("trees_snowy"));

				spawn
						.setCreatureSpawnProbability(spawnProbability)
						.addSpawner("monster", vanillaId("stray"), 60, 1, 2)
						.addSpawner("monster", vanillaId("zombie"), 70, 4, 4);
			}
			case VOLCANIC_MOUNTAIN -> {
				fogColor        = "#3a3030";
				skyColor        = "#704040";
				waterColor      = "#3f2f24";
				grassColor      = "#4f4f3a";
				dryFoliageColor = "#5a5a3f";
				hasPrecipitation = false;
				spawnProbability = 0.08f;

				generation
						.addCarver(vanillaId("cave"))
						.addFeature(6, vanillaId("basalt_blobs"))
						.addFeature(6, vanillaId("basalt_pillar"))
						.addFeature(6, vanillaId("large_basalt_columns"))
						.addFeature(6, vanillaId("ore_magma"))
						.addFeature(6, vanillaId("small_basalt_columns"))
						.addFeature(6, vanillaId("underwater_magma"));

				spawn
						.setCreatureSpawnProbability(spawnProbability)
						.addSpawner("monster", vanillaId("blaze"), 20, 1, 2)
						.addSpawner("monster", vanillaId("magma_cube"), 20, 1, 3)
						.addSpawner("monster", vanillaId("zombie"), 50, 1, 2);
			}

			// ------------------------------------------------------
			// COASTS / OCEANS / RIVERS
			// ------------------------------------------------------
			case COAST_BEACH -> {
				fogColor        = "#dfe8ff";
				skyColor        = "#88bfff";
				waterColor      = "#3f76e4";
				grassColor      = "#b9d18b";
				dryFoliageColor = "#d3db97";
				hasPrecipitation = true;
				spawnProbability = 0.2f;

				generation
						.addCarver(vanillaId("cave"))
						.addFeature(6, vanillaId("disk_gravel"))
						.addFeature(6, vanillaId("disk_sand"))
						.addFeature(9, vanillaId("patch_grass_plain"))
						.addFeature(9, vanillaId("trees_plains"));

				spawn
						.setCreatureSpawnProbability(spawnProbability)
						.addSpawner("creature", vanillaId("turtle"), 5, 1, 3)
						.addSpawner("monster", vanillaId("zombie"), 90, 4, 4);
			}
			case COAST_CLIFF -> {
				fogColor        = "#cfd6e0";
				skyColor        = "#7aa0cf";
				waterColor      = "#3f76e4";
				grassColor      = "#95b16b";
				dryFoliageColor = "#b4c37a";
				hasPrecipitation = true;
				spawnProbability = 0.18f;

				generation
						.addCarver(vanillaId("cave"))
						.addFeature(6, vanillaId("disk_gravel"))
						.addFeature(6, vanillaId("forest_rock"))
						.addFeature(9, vanillaId("patch_grass_forest"));

				spawn
						.setCreatureSpawnProbability(spawnProbability)
						.addSpawner("creature", vanillaId("goat"), 4, 1, 2)
						.addSpawner("monster", vanillaId("zombie"), 90, 4, 4);
			}
			case COAST_DUNES -> {
				fogColor        = "#f0e4c5";
				skyColor        = "#f2d690";
				waterColor      = "#3f76e4";
				grassColor      = "#d6cc7a";
				dryFoliageColor = "#e6da88";
				hasPrecipitation = false;
				spawnProbability = 0.14f;

				generation
						.addCarver(vanillaId("cave"))
						.addFeature(6, vanillaId("disk_sand"))
						.addFeature(9, vanillaId("patch_dry_grass_desert"))
						.addFeature(9, vanillaId("patch_grass_savanna"));

				spawn
						.setCreatureSpawnProbability(spawnProbability)
						.addSpawner("creature", vanillaId("rabbit"), 8, 2, 3)
						.addSpawner("monster", vanillaId("zombie"), 80, 4, 4);
			}
			case OCEAN_TEMPERATE -> {
				fogColor        = "#143858";
				skyColor        = "#446f9a";
				waterColor      = "#1f3f5f";
				grassColor      = "#4f7a6a"; // unused visually, but kept consistent
				dryFoliageColor = "#4f7a6a";
				hasPrecipitation = true;
				spawnProbability = 0.0f; // land creature probability

				generation
						.addCarver(vanillaId("cave"))
						.addFeature(9, vanillaId("seagrass_cold"))
						.addFeature(9, vanillaId("seagrass_deep"))
						.addFeature(9, vanillaId("seagrass_normal"));

				spawn
						.setCreatureSpawnProbability(spawnProbability);
			}
			case OCEAN_TROPICAL -> {
				fogColor        = "#0e3a4f";
				skyColor        = "#33c0ff";
				waterColor      = "#1f6fbf";
				grassColor      = "#4f9f7a";
				dryFoliageColor = "#4f9f7a";
				hasPrecipitation = true;
				spawnProbability = 0.0f;

				generation
						.addCarver(vanillaId("cave"))
						.addFeature(9, vanillaId("seagrass_deep_warm"))
						.addFeature(9, vanillaId("seagrass_warm"))
						.addFeature(9, vanillaId("warm_ocean_vegetation"));

				spawn.setCreatureSpawnProbability(spawnProbability);
			}
			case OCEAN_FROZEN -> {
				fogColor        = "#d0e8ff";
				skyColor        = "#b0cce8";
				waterColor      = "#2f4f7a";
				grassColor      = "#c0d4d4";
				dryFoliageColor = "#c0d4d4";
				hasPrecipitation = true;
				spawnProbability = 0.0f;

				generation
						.addCarver(vanillaId("cave"))
						.addFeature(6, vanillaId("underwater_magma"))
						.addFeature(9, vanillaId("ice_patch"))
						.addFeature(9, vanillaId("seagrass_cold"))
						.addFeature(9, vanillaId("seagrass_deep_cold"));

				spawn.setCreatureSpawnProbability(spawnProbability);
			}
			case RIVER -> {
				fogColor        = "#a0c0e4";
				skyColor        = "#78a7ff";
				waterColor      = "#3f76e4";
				grassColor      = "#7fb238";
				dryFoliageColor = "#8a8c2c";
				hasPrecipitation = true;
				spawnProbability = 0.05f;

				generation
						.addCarver(vanillaId("cave"))
						.addFeature(6, vanillaId("disk_gravel"))
						.addFeature(6, vanillaId("disk_sand"))
						.addFeature(9, vanillaId("seagrass_river"));

				spawn
						.setCreatureSpawnProbability(spawnProbability);
			}
			case LAKE -> {
				fogColor        = "#a8c4e0";
				skyColor        = "#78a7ff";
				waterColor      = "#3f76e4";
				grassColor      = "#7fb238";
				dryFoliageColor = "#8a8c2c";
				hasPrecipitation = true;
				spawnProbability = 0.1f;

				generation
						.addCarver(vanillaId("cave"))
						.addFeature(6, vanillaId("disk_clay"))
						.addFeature(9, vanillaId("disk_grass"))
						.addFeature(9, vanillaId("patch_grass_normal"));

				spawn
						.setCreatureSpawnProbability(spawnProbability);
			}

			// ------------------------------------------------------
			// CAVES / SUBTERRANEAN
			// ------------------------------------------------------
			case CAVERN_LUSH -> {
				fogColor        = "#304832";
				skyColor        = "#202020";
				waterColor      = "#2a4f3a";
				grassColor      = "#57b36a";
				dryFoliageColor = "#4f9b5a";
				hasPrecipitation = false;
				spawnProbability = 0.05f;

				generation
						.addCarver(vanillaId("cave"))
						.addFeature(6, vanillaId("amethyst_geode"))
						.addFeature(6, vanillaId("lush_caves_clay"))
						.addFeature(9, vanillaId("cave_vines"))
						.addFeature(9, vanillaId("lush_caves_ceiling_vegetation"))
						.addFeature(9, vanillaId("lush_caves_vegetation"))
						.addFeature(9, vanillaId("spore_blossom"));

				spawn
						.setCreatureSpawnProbability(spawnProbability)
						.addSpawner("monster", vanillaId("zombie"), 80, 2, 3)
						.addSpawner("monster", vanillaId("skeleton"), 80, 2, 3)
						.addSpawner("monster", vanillaId("spider"), 60, 1, 2);
			}
			case CAVERN_DRIPSTONE -> {
				fogColor        = "#3a302c";
				skyColor        = "#202020";
				waterColor      = "#2f3a4a";
				grassColor      = "#606060";
				dryFoliageColor = "#606060";
				hasPrecipitation = false;
				spawnProbability = 0.05f;

				generation
						.addCarver(vanillaId("cave"))
						.addFeature(6, vanillaId("dripstone_cluster"))
						.addFeature(6, vanillaId("large_dripstone"))
						.addFeature(6, vanillaId("pointed_dripstone"))
						.addFeature(6, vanillaId("underwater_magma"));

				spawn
						.setCreatureSpawnProbability(spawnProbability)
						.addSpawner("monster", vanillaId("zombie"), 80, 2, 3)
						.addSpawner("monster", vanillaId("skeleton"), 80, 2, 3);
			}
			case CAVERN_CRYSTAL -> {
				fogColor        = "#302840";
				skyColor        = "#201828";
				waterColor      = "#2a3a5a";
				grassColor      = "#7f7fff";
				dryFoliageColor = "#8888ff";
				hasPrecipitation = false;
				spawnProbability = 0.03f;

				generation
						.addCarver(vanillaId("cave"))
						.addFeature(6, vanillaId("amethyst_geode"))
						.addFeature(6, vanillaId("ore_diamond_buried"))
						.addFeature(6, vanillaId("ore_lapis_buried"));

				spawn
						.setCreatureSpawnProbability(spawnProbability)
						.addSpawner("monster", vanillaId("enderman"), 20, 1, 2)
						.addSpawner("monster", vanillaId("zombie"), 60, 2, 3);
			}
			case DEEP_DARK -> {
				fogColor        = "#06080b";
				skyColor        = "#030406";
				waterColor      = "#101525";
				grassColor      = "#202020";
				dryFoliageColor = "#202020";
				hasPrecipitation = false;
				spawnProbability = 0.0f;

				generation
						.addCarver(vanillaId("cave"))
						.addFeature(6, vanillaId("ore_coal_lower"))
						.addFeature(6, vanillaId("ore_tuff"))
						.addFeature(6, vanillaId("underwater_magma"));

				spawn
						.setCreatureSpawnProbability(spawnProbability)
						.addSpawner("monster", vanillaId("zombie"), 40, 1, 2)
						.addSpawner("monster", vanillaId("skeleton"), 40, 1, 2);
			}

			// ------------------------------------------------------
			// SPECIAL OVERWORLD-ISH
			// ------------------------------------------------------
			case MUSHROOM_FIELDS -> {
				fogColor        = "#c0a8c0";
				skyColor        = "#9b7fbf";
				waterColor      = "#3f76e4";
				grassColor      = "#8b7f93";
				dryFoliageColor = "#9b8fa3";
				hasPrecipitation = false;
				spawnProbability = 0.0f; // no hostile mob spawns by default in vanilla

				generation
						.addCarver(vanillaId("cave"))
						.addFeature(9, vanillaId("brown_mushroom_normal"))
						.addFeature(9, vanillaId("mushroom_island_vegetation"))
						.addFeature(9, vanillaId("red_mushroom_normal"));

				spawn.setCreatureSpawnProbability(spawnProbability);
			}
			case BLOSSOM_FOREST -> {
				fogColor        = "#f0d4e8";
				skyColor        = "#ffb0e0";
				waterColor      = "#3f76e4";
				grassColor      = "#96c87a";
				dryFoliageColor = "#b0d097";
				hasPrecipitation = true;
				spawnProbability = 0.26f;

				generation
						.addCarver(vanillaId("cave"))
						.addFeature(6, vanillaId("ore_coal_upper"))
						.addFeature(9, vanillaId("flower_forest_flowers"))
						.addFeature(9, vanillaId("forest_flowers"))
						.addFeature(9, vanillaId("trees_flower_forest"))
						.addFeature(9, vanillaId("wildflowers_birch_forest"));

				spawn
						.setCreatureSpawnProbability(spawnProbability)
						.addSpawner("creature", vanillaId("bee"), 8, 2, 3)
						.addSpawner("creature", vanillaId("rabbit"), 6, 2, 3)
						.addSpawner("monster", vanillaId("zombie"), 90, 4, 4);
			}

			// ------------------------------------------------------
			// FANTASY-ISH (BUT VANILLA-COMPATIBLE FEATURES)
			// ------------------------------------------------------
			case GLOWING_FOREST -> {
				fogColor        = "#2c1842";
				skyColor        = "#3a205a";
				waterColor      = "#264d73";
				grassColor      = "#3cab7a";
				dryFoliageColor = "#4fd08f";
				hasPrecipitation = true;
				spawnProbability = 0.22f;

				generation
						.addCarver(vanillaId("cave"))
						.addFeature(6, vanillaId("glow_lichen"))
						.addFeature(6, vanillaId("glowstone"))
						.addFeature(6, vanillaId("glowstone_extra"))
						.addFeature(6, vanillaId("ore_lapis"))
						.addFeature(9, vanillaId("mushroom_island_vegetation"));

				spawn
						.setCreatureSpawnProbability(spawnProbability)
						.addSpawner("monster", vanillaId("spider"), 80, 2, 3)
						.addSpawner("monster", vanillaId("zombie"), 60, 2, 3);
			}
			case SHADOW_FEN -> {
				fogColor        = "#141a10";
				skyColor        = "#303030";
				waterColor      = "#202b21";
				grassColor      = "#3f5f3a";
				dryFoliageColor = "#4b6a41";
				hasPrecipitation = true;
				spawnProbability = 0.2f;

				generation
						.addCarver(vanillaId("cave"))
						.addFeature(9, vanillaId("dark_forest_vegetation"))
						.addFeature(9, vanillaId("flower_swamp"))
						.addFeature(9, vanillaId("patch_firefly_bush_swamp"));

				spawn
						.setCreatureSpawnProbability(spawnProbability)
						.addSpawner("monster", vanillaId("zombie"), 90, 4, 4)
						.addSpawner("monster", vanillaId("skeleton"), 80, 4, 4)
						.addSpawner("monster", vanillaId("spider"), 70, 2, 3);
			}
			case FUNGAL_FOREST -> {
				fogColor        = "#3a2a40";
				skyColor        = "#553a62";
				waterColor      = "#3f76e4";
				grassColor      = "#6b8c5f";
				dryFoliageColor = "#7a9b6a";
				hasPrecipitation = true;
				spawnProbability = 0.2f;

				generation
						.addCarver(vanillaId("cave"))
						.addFeature(9, vanillaId("brown_mushroom_normal"))
						.addFeature(9, vanillaId("brown_mushroom_swamp"))
						.addFeature(9, vanillaId("mushroom_island_vegetation"))
						.addFeature(9, vanillaId("red_mushroom_normal"))
						.addFeature(9, vanillaId("red_mushroom_swamp"));

				spawn
						.setCreatureSpawnProbability(spawnProbability)
						.addSpawner("monster", vanillaId("zombie"), 80, 3, 4)
						.addSpawner("monster", vanillaId("spider"), 80, 2, 3);
			}
			case GEODE_GARDEN -> {
				fogColor        = "#302440";
				skyColor        = "#483068";
				waterColor      = "#3f76e4";
				grassColor      = "#6a9ba0";
				dryFoliageColor = "#7ab0b5";
				hasPrecipitation = false;
				spawnProbability = 0.05f;

				generation
						.addCarver(vanillaId("cave"))
						.addFeature(6, vanillaId("amethyst_geode"))
						.addFeature(9, vanillaId("lush_caves_vegetation"))
						.addFeature(9, vanillaId("spore_blossom"));

				spawn
						.setCreatureSpawnProbability(spawnProbability)
						.addSpawner("monster", vanillaId("silverfish"), 40, 1, 2)
						.addSpawner("monster", vanillaId("zombie"), 60, 2, 3);
			}

			// ------------------------------------------------------
			// SKY / FLOATING / END-ISH
			// ------------------------------------------------------
			case SKY_ISLANDS_LUSH -> {
				fogColor        = "#c0d8ff";
				skyColor        = "#78a7ff";
				waterColor      = "#3f76e4";
				grassColor      = "#7fb238";
				dryFoliageColor = "#8a8c2c";
				hasPrecipitation = true;
				spawnProbability = 0.25f;

				generation
						.addCarver(vanillaId("cave"))
						.addCarver(vanillaId("cave_extra_underground"))
						.addCarver(vanillaId("canyon"))
						.addFeature(6, vanillaId("ore_coal_upper"))
						.addFeature(6, vanillaId("ore_emerald"))
						.addFeature(6, vanillaId("ore_iron_middle"))
						.addFeature(9, vanillaId("forest_flowers"))
						.addFeature(9, vanillaId("trees_flower_forest"));

				spawn
						.setCreatureSpawnProbability(spawnProbability)
						.addSpawner("creature", vanillaId("sheep"), 10, 4, 4)
						.addSpawner("creature", vanillaId("cow"), 8, 2, 3)
						.addSpawner("monster", vanillaId("zombie"), 95, 4, 4)
						.addSpawner("monster", vanillaId("skeleton"), 80, 4, 4);
			}
			case SKY_ISLANDS_STONY -> {
				fogColor        = "#c3c6d0";
				skyColor        = "#8da0b8";
				waterColor      = "#3a5e8c";
				grassColor      = "#6b8e4a";
				dryFoliageColor = "#7b7f3a";
				hasPrecipitation = true;
				spawnProbability = 0.18f;

				generation
						.addCarver(vanillaId("cave"))
						.addCarver(vanillaId("cave_extra_underground"))
						.addCarver(vanillaId("canyon"))
						.addFeature(6, vanillaId("forest_rock"))
						.addFeature(6, vanillaId("ore_coal_lower"))
						.addFeature(6, vanillaId("ore_copper"))
						.addFeature(6, vanillaId("ore_iron_upper"));

				spawn
						.setCreatureSpawnProbability(spawnProbability)
						.addSpawner("creature", vanillaId("goat"), 6, 2, 3)
						.addSpawner("monster", vanillaId("zombie"), 100, 4, 4)
						.addSpawner("monster", vanillaId("skeleton"), 100, 4, 4)
						.addSpawner("monster", vanillaId("creeper"), 50, 1, 2);
			}
			case SKY_ISLANDS_BARREN -> {
				fogColor        = "#d4d4d4";
				skyColor        = "#a0a0a0";
				waterColor      = "#4a5c6e";
				grassColor      = "#8a8a6b";
				dryFoliageColor = "#9a9a6b";
				hasPrecipitation = false;
				spawnProbability = 0.05f;

				generation
						.addCarver(vanillaId("cave"))
						.addCarver(vanillaId("cave_extra_underground"))
						.addFeature(6, vanillaId("disk_gravel"))
						.addFeature(6, vanillaId("ore_gold"))
						.addFeature(6, vanillaId("ore_iron_small"));

				spawn
						.setCreatureSpawnProbability(spawnProbability)
						.addSpawner("monster", vanillaId("zombie"), 80, 2, 3)
						.addSpawner("monster", vanillaId("skeleton"), 80, 2, 3)
						.addSpawner("monster", vanillaId("enderman"), 20, 1, 2);
			}
			case VOID_MEADOW -> {
				fogColor        = "#1a1224";
				skyColor        = "#3a205a";
				waterColor      = "#3f76e4";
				grassColor      = "#8fdc6a";
				dryFoliageColor = "#b0dd7a";
				hasPrecipitation = false;
				spawnProbability = 0.15f;

				generation
						.addCarver(vanillaId("cave"))
						.addFeature(9, vanillaId("flower_meadow"))
						.addFeature(9, vanillaId("patch_grass_meadow"))
						.addFeature(9, vanillaId("wildflowers_meadow"));

				spawn
						.setCreatureSpawnProbability(spawnProbability)
						.addSpawner("monster", vanillaId("enderman"), 40, 1, 3)
						.addSpawner("monster", vanillaId("zombie"), 60, 2, 3);
			}
			case END_ISLANDS -> {
				fogColor        = "#080c10";
				skyColor        = "#1a1a2a";
				waterColor      = "#3f76e4";
				grassColor      = "#cfcf8f";
				dryFoliageColor = "#dfdf9f";
				hasPrecipitation = false;
				spawnProbability = 0.0f;

				generation
						.addCarver(vanillaId("cave"))
						.addFeature(6, vanillaId("chorus_plant"))
						.addFeature(6, vanillaId("end_gateway_return"))
						.addFeature(6, vanillaId("end_island_decorated"))
						.addFeature(6, vanillaId("end_spike"));

				spawn
						.setCreatureSpawnProbability(spawnProbability)
						.addSpawner("monster", vanillaId("enderman"), 50, 1, 4);
			}

			// ------------------------------------------------------
			// NETHER / INFERNAL
			// ------------------------------------------------------
			case INFERNAL_WASTES -> {
				fogColor        = "#2a0500";
				skyColor        = "#400808";
				waterColor      = "#3f2f24";
				grassColor      = "#3f3f3f";
				dryFoliageColor = "#3f3f3f";
				hasPrecipitation = false;
				spawnProbability = 0.0f;

				generation
						.addCarver(vanillaId("cave"))
						.addFeature(6, vanillaId("glowstone"))
						.addFeature(6, vanillaId("glowstone_extra"))
						.addFeature(6, vanillaId("nether_sprouts"))
						.addFeature(6, vanillaId("ore_gold_nether"))
						.addFeature(6, vanillaId("ore_gravel_nether"))
						.addFeature(6, vanillaId("ore_quartz_nether"));

				spawn
						.setCreatureSpawnProbability(spawnProbability)
						.addSpawner("monster", vanillaId("zombified_piglin"), 90, 2, 4)
						.addSpawner("monster", vanillaId("ghast"), 10, 1, 2);
			}
			case INFERNAL_BASALT -> {
				fogColor        = "#1e1318";
				skyColor        = "#2a181f";
				waterColor      = "#3f2f24";
				grassColor      = "#3c383a";
				dryFoliageColor = "#3c383a";
				hasPrecipitation = false;
				spawnProbability = 0.0f;

				generation
						.addCarver(vanillaId("cave"))
						.addFeature(6, vanillaId("basalt_blobs"))
						.addFeature(6, vanillaId("basalt_pillar"))
						.addFeature(6, vanillaId("delta"))
						.addFeature(6, vanillaId("large_basalt_columns"))
						.addFeature(6, vanillaId("ore_gold_deltas"))
						.addFeature(6, vanillaId("ore_quartz_deltas"))
						.addFeature(6, vanillaId("small_basalt_columns"))
						.addFeature(6, vanillaId("spring_delta"));

				spawn
						.setCreatureSpawnProbability(spawnProbability)
						.addSpawner("monster", vanillaId("magma_cube"), 60, 2, 4)
						.addSpawner("monster", vanillaId("ghast"), 20, 1, 2);
			}
			case INFERNAL_BRIMSTONE -> {
				fogColor        = "#3a1510";
				skyColor        = "#4a2018";
				waterColor      = "#3f2f24";
				grassColor      = "#4a3a2f";
				dryFoliageColor = "#4a3a2f";
				hasPrecipitation = false;
				spawnProbability = 0.0f;

				generation
						.addCarver(vanillaId("cave"))
						.addFeature(6, vanillaId("glowstone"))
						.addFeature(6, vanillaId("glowstone_extra"))
						.addFeature(6, vanillaId("ore_magma"))
						.addFeature(6, vanillaId("underwater_magma"));

				spawn
						.setCreatureSpawnProbability(spawnProbability)
						.addSpawner("monster", vanillaId("blaze"), 40, 1, 3)
						.addSpawner("monster", vanillaId("magma_cube"), 40, 1, 3);
			}

			// ------------------------------------------------------
			// DEFAULT FALLBACK
			// ------------------------------------------------------
			default -> {
				fogColor        = "#c0d8ff";
				skyColor        = "#78a7ff";
				waterColor      = "#3f76e4";
				grassColor      = "#7fb238";
				dryFoliageColor = "#8a8c2c";
				hasPrecipitation = true;
				spawnProbability = 0.2f;

				generation
						.addCarver(vanillaId("cave"))
						.addCarver(vanillaId("cave_extra_underground"))
						.addFeature(6, vanillaId("ore_coal_upper"))
						.addFeature(6, vanillaId("ore_iron_middle"));

				spawn
						.setCreatureSpawnProbability(spawnProbability)
						.addSpawner("monster", vanillaId("zombie"), 95, 4, 4)
						.addSpawner("monster", vanillaId("skeleton"), 80, 4, 4);
			}
		}

		if (treeFeatureId != null) {
			generation.addFeature(9, treeFeatureId);
		}

		// -----------------------------------------------------------------
		// NEW: small color variation per biome instance of the same kind
		// -----------------------------------------------------------------
		fogColor        = perturbColor(fogColor,        random, 10);
		skyColor        = perturbColor(skyColor,        random, 10);
		waterColor      = perturbColor(waterColor,      random, 8);
		grassColor      = diversifyPlantColor(perturbColor(grassColor,      random, 8), random, kind);
		dryFoliageColor = diversifyPlantColor(perturbColor(dryFoliageColor, random, 8), random, kind);

		BiomeTheme.Visuals themedVisuals = biomeTheme.applyVisuals(kind, skyColor, fogColor, waterColor,
				grassColor, dryFoliageColor, random);
		skyColor = themedVisuals.sky();
		fogColor = themedVisuals.fog();
		waterColor = themedVisuals.water();
		grassColor = themedVisuals.grass();
		dryFoliageColor = themedVisuals.foliage();

		// Environment attribute map (sky/fog/water colors as hex strings)
		var attribMap = new HashMap<Identifier, AttributeValue>();
		attribMap.put(EnvironmentAttributes.SKY_COLOR, AttributeValue.ofString(skyColor));
		attribMap.put(EnvironmentAttributes.FOG_COLOR, AttributeValue.ofString(fogColor));
		attribMap.put(EnvironmentAttributes.WATER_FOG_COLOR, AttributeValue.ofString(waterColor));

		Biome biome = Biome.biome()
				.hasPrecipitation(hasPrecipitation)
				.temperature(temperature)
				.downfall(humidity)
				.temperatureModifier("none") // safe with your optionalFieldOf default
				.effects(new Biome.Effects()
						.waterColor(hex(waterColor))
						.foliageColor(hex(grassColor))
						.dryFoliageColor(hex(dryFoliageColor))
						.grassColor(hex(grassColor))
				)
				.generation(generation)
				.attributes(attribMap)
				.spawnSettings(spawn);
		return new GeneratedBiome(biome, skyColor, fogColor, waterColor, grassColor, dryFoliageColor);
	}

	private static void addBiome(RuntimeResourcePack pack, Identifier id, GeneratedBiome generated) {
		Object encoded = Biome.CODEC.encodeStart(JavaOps.INSTANCE, generated.biome()).getOrThrow();
		if (encoded instanceof Map<?, ?> encodedMap) {
			Map<String, Object> root = mutableMap(encodedMap);
			Map<String, Object> effects = mutableMap((Map<?, ?>) root.getOrDefault("effects", Map.of()));
			effects.put("water_color", hex(generated.waterColor()));
			effects.put("sky_color", hex(generated.skyColor()));
			effects.put("fog_color", hex(generated.fogColor()));
			effects.put("water_fog_color", hex(generated.waterColor()));
			effects.put("grass_color", hex(generated.grassColor()));
			effects.put("foliage_color", hex(generated.grassColor()));
			effects.put("dry_foliage_color", hex(generated.dryFoliageColor()));
			root.put("effects", effects);
			pack.addResource(PackType.SERVER_DATA,
					Identifier.fromNamespaceAndPath(id.getNamespace(), "worldgen/biome/" + id.getPath() + ".json"),
					GSON.toJson(root).getBytes(StandardCharsets.UTF_8));
			return;
		}
		pack.addBiome(id, generated.biome());
	}

	private static Map<String, Object> mutableMap(Map<?, ?> source) {
		Map<String, Object> out = new LinkedHashMap<>();
		for (Map.Entry<?, ?> entry : source.entrySet()) {
			Object value = entry.getValue();
			if (value instanceof Map<?, ?> map) {
				value = mutableMap(map);
			} else if (value instanceof List<?> list) {
				value = mutableList(list);
			}
			out.put(String.valueOf(entry.getKey()), value);
		}
		return out;
	}

	private static List<Object> mutableList(List<?> source) {
		List<Object> out = new ArrayList<>(source.size());
		for (Object value : source) {
			if (value instanceof Map<?, ?> map) {
				value = mutableMap(map);
			} else if (value instanceof List<?> list) {
				value = mutableList(list);
			}
			out.add(value);
		}
		return out;
	}

	private static String diversifyPlantColor(String hex, Random random, BiomeKind kind) {
		if (hex == null || !hex.startsWith("#") || hex.length() != 7) return hex;
		if (kind.name().contains("INFERNAL") || kind == BiomeKind.DEEP_DARK || kind == BiomeKind.VOID_MEADOW) {
			return perturbColor(hex, random, 14);
		}

		int rgb = Integer.parseInt(hex.substring(1), 16);
		float[] hsb = java.awt.Color.RGBtoHSB((rgb >> 16) & 0xFF, (rgb >> 8) & 0xFF, rgb & 0xFF, null);
		int palette = random.nextInt(7);
		if (palette != 0) {
			hsb[0] = switch (palette) {
				case 1 -> 0.18f + random.nextFloat() * 0.08f; // gold / dry grass
				case 2 -> 0.30f + random.nextFloat() * 0.08f; // vivid green
				case 3 -> 0.43f + random.nextFloat() * 0.08f; // teal
				case 4 -> 0.58f + random.nextFloat() * 0.08f; // blue-green
				case 5 -> 0.78f + random.nextFloat() * 0.08f; // violet
				default -> 0.02f + random.nextFloat() * 0.08f; // red / autumn
			};
			hsb[1] = clamp01(0.35f + random.nextFloat() * 0.40f);
			hsb[2] = clamp01(Math.max(hsb[2], 0.42f) + (random.nextFloat() - 0.5f) * 0.18f);
		}
		return String.format("#%06x", java.awt.Color.HSBtoRGB(hsb[0], hsb[1], hsb[2]) & 0xFFFFFF);
	}

	private static float clamp01(float v) {
		return Math.max(0.0f, Math.min(1.0f, v));
	}

	private static String perturbColor(String hex, Random random, int maxDelta) {
		if (hex == null) return null;
		if (!hex.startsWith("#") || hex.length() != 7) {
			// If it’s not in #rrggbb format, just leave it alone
			return hex;
		}

		int rgb = Integer.parseInt(hex.substring(1), 16);
		int r = (rgb >> 16) & 0xFF;
		int g = (rgb >> 8) & 0xFF;
		int b = rgb & 0xFF;

		// small random offset in [-maxDelta, +maxDelta]
		r = clampColor(r + random.nextInt(maxDelta * 2 + 1) - maxDelta);
		g = clampColor(g + random.nextInt(maxDelta * 2 + 1) - maxDelta);
		b = clampColor(b + random.nextInt(maxDelta * 2 + 1) - maxDelta);

		return String.format("#%02x%02x%02x", r, g, b);
	}

	private static int clampColor(int v) {
		if (v < 0) return 0;
		if (v > 255) return 255;
		return v;
	}

	public static int hex(String hex) {
		if (hex == null) return 0;
		hex = hex.replace("#", "");
		if (hex.length() != 6) {
			throw new IllegalArgumentException("Invalid hex color: " + hex);
		}
		return Integer.parseInt(hex, 16);
	}

    private static DimensionType generateDimensionTypeJson() {
        // Pretty generic overworld-like dimension type
		return DimensionType.dimensionType()
				.hasFixedTime(false)
				.hasSkylight(true)
				.hasCeiling(false)
				.coordinateScale(1.0)
				.minY(-64)
				.height(384)
				.logicalHeight(384)
				.infiniburn(BlockTags.INFINIBURN_OVERWORLD)
				.ambientLight(0.0F)
				.monsterSpawnLightUniform(0, 7)
				.monsterSpawnBlockLightLimit(0)
				.skybox(DimensionType.Skybox.OVERWORLD)
				.cardinalLight(DimensionType.CardinalLightType.DEFAULT)
				.timelinesTag(vanillaId("in_overworld"))
				.attribute(EnvironmentAttributes.SKY_COLOR, "#78a7ff")
				.attribute(EnvironmentAttributes.FOG_COLOR, "#c0d8ff")
				.attribute(EnvironmentAttributes.CLOUD_COLOR, "#ccffffff")
				.attribute(EnvironmentAttributes.CLOUD_HEIGHT, 192.33)
				.attribute(EnvironmentAttributes.RESPAWN_ANCHOR_WORKS, false)
				.attribute(EnvironmentAttributes.NETHER_PORTAL_SPAWNS_PIGLINS, true)
				.bedRule(EnvironmentAttributes.BedRuleCondition.WHEN_DARK,
						EnvironmentAttributes.BedRuleCondition.WHEN_DARK, false);
    }

    /**
     * Maps a biome index to a value in [-2, 2] using a golden-ratio-style
     * low-discrepancy sequence, so points stay well spread across the axis
     * instead of clustering or saturating at the range boundary.
     */
    private static float noiseAxis(int index, float irrational) {
        float frac = index * irrational;
        frac -= (float) Math.floor(frac);
        return -2.0f + frac * 4.0f;
    }

    private static JsonObject generateDimensionJson(Identifier dimIdPath, Map<Identifier, String> biomes,
													Map<Identifier, BiomeKind> biomeKinds, String noiseSettingsRef) {
        StringBuilder biomeEntries = new StringBuilder();
        int index = 0;

        // Low-discrepancy (golden-ratio-style) spread across the full [-2, 2] parameter
        // range for every axis, so parameter points stay distinct no matter how many
        // biomes are in the dimension. (The old linear-per-index formula saturated at
        // the range boundary after ~12 biomes, so most biomes ended up sharing an
        // identical multi-noise point and became unreachable in world generation.)
        for (Identifier path : biomes.keySet()) {
            if (index > 0) biomeEntries.append(",\n");

            float t       = noiseAxis(index, 0.6180339887f);
            float h       = noiseAxis(index, 0.4142135624f);
            float cont    = noiseAxis(index, 0.3247179572f);
            float erosion = noiseAxis(index, 0.2360679775f);
            float weird   = noiseAxis(index, 0.1795871402f);

            // Cave/deep biome kinds are pushed into the underground depth pocket
            // instead of using a blind "every fifth biome" rule.
            boolean underground = isUndergroundBiome(biomeKinds.get(path));
            float depth = underground ? 1.2f + (index % 3) * 0.3f : 0.0f;

            biomeEntries.append("""
                {
                  "biome": "%s",
                  "parameters": {
                    "temperature": %s,
                    "humidity": %s,
                    "continentalness": %s,
                    "erosion": %s,
                    "weirdness": %s,
                    "depth": %s,
                    "offset": 0.0
                  }
                }
                """.formatted(
                    path.toString(),
					String.format(Locale.US, "%.2f", t),
					String.format(Locale.US, "%.2f", h),
					String.format(Locale.US, "%.2f", cont),
					String.format(Locale.US, "%.2f", erosion),
					String.format(Locale.US, "%.2f", weird),
					String.format(Locale.US, "%.2f", depth)
                ));

            index++;
        }

		var json = """
        {
          "type": "%s:%s",
          "generator": {
            "type": "minecraft:noise",
            "biome_source": {
              "type": "minecraft:multi_noise",
              "biomes": [
        		%s
              ]
            },
            "settings": "%s"
          }
        }
        """.formatted(dimIdPath.getNamespace(), dimIdPath.getPath(), biomeEntries.toString(), noiseSettingsRef);

		System.out.println(json);

		return new Gson().fromJson(json, JsonObject.class);
    }

	private static boolean isUndergroundBiome(BiomeKind kind) {
		return kind == BiomeKind.CAVERN_LUSH
				|| kind == BiomeKind.CAVERN_DRIPSTONE
				|| kind == BiomeKind.CAVERN_CRYSTAL
				|| kind == BiomeKind.DEEP_DARK;
	}


	private static void addNoiseSettingsForDimension(RuntimeResourcePack rrp, String noiseSettingsPath) {
		String json = """
        {
          "sea_level": 0,
          "disable_mob_generation": false,
          "aquifers_enabled": false,
          "ore_veins_enabled": true,
          "legacy_random_source": false,
          "noise": {
            "min_y": -64,
            "height": 384,
            "size_horizontal": 2,
            "size_vertical": 1
          },
          "default_block": {
            "Name": "minecraft:stone"
          },
          "default_fluid": {
            "Name": "minecraft:air"
          }
        }
        """;

		Identifier id = Identifier.fromNamespaceAndPath(MOD_ID, "worldgen/noise_settings/" + noiseSettingsPath + ".json");
		rrp.addResource(PackType.SERVER_DATA, id, json.getBytes(StandardCharsets.UTF_8));
	}

	private static void addCivilizationHistoryJson(RuntimeResourcePack rrp, String dimensionPath, String dimensionName,
			CivilizationSystem.History history) {
		if (history == null) return;

		StringBuilder influences = new StringBuilder();
		boolean first = true;
		for (Map.Entry<String, Double> entry : history.influences().entrySet()) {
			if (!first) influences.append(",\n");
			first = false;
			influences.append("    \"")
					.append(jsonEscape(entry.getKey()))
					.append("\": ")
					.append(String.format(Locale.US, "%.4f", entry.getValue()));
		}

		String json = """
				{
				  "dimension": "%s:%s",
				  "name": "%s",
				  "terrain_profile": "%s",
				  "flags": {
				    "dead": %s,
				    "abandoned": %s,
				    "civilized": %s
				  },
				  "home_civilization": "%s",
				  "home_civilization_tech_level": %d,
				  "influences": {
				%s
				  }
				}
				""".formatted(
				MOD_ID,
				dimensionPath,
				jsonEscape(dimensionName),
				history.profile().name(),
				history.isDead(),
				history.isAbandoned(),
				history.isCivilized(),
				jsonEscape(history.homeCivilization()),
				history.homeCivilizationTechLevel(),
				influences
		);

		Identifier id = Identifier.fromNamespaceAndPath(MOD_ID, "civilization_history/" + dimensionPath + ".json");
		rrp.addResource(PackType.SERVER_DATA, id, json.getBytes(StandardCharsets.UTF_8));
	}

	private static String jsonEscape(String value) {
		return value.replace("\\", "\\\\").replace("\"", "\\\"");
	}

//	private static void addTimelineForDimension(RuntimeResourcePack rrp, String dimensionPath) {
//		// One timeline id per dimension
//		String timelineIdPath = dimensionPath + "_daynight";
//
//		// Extremely simplified example timeline; adjust to match real format
//		String timelineJson = """
//        {
//          "attributes": {
//            "minecraft:visual/sky_color": "#78a7ff",
//            "minecraft:visual/fog_color": "#c0d8ff"
//          },
//          "stages": [
//            {
//              "from": 0,
//              "until": 12000,
//              "attributes": {
//                "minecraft:visual/sky_color": "#78a7ff",
//                "minecraft:visual/fog_color": "#c0d8ff"
//              }
//            },
//            {
//              "from": 12000,
//              "until": 24000,
//              "attributes": {
//                "minecraft:visual/sky_color": "#1a0b33",
//                "minecraft:visual/fog_color": "#301a40"
//              }
//            }
//          ]
//        }
//        """;
//
//		Identifier timelineId = Identifier.fromNamespaceAndPath(MOD_ID, timelineIdPath);
//		rrp.addTimeline(timelineId, timelineJson);
//
//		// Tag that dimension type will point at: #geogenesis_dimensions:<dimensionPath>
//		String tagJson = """
//        {
//          "replace": false,
//          "values": [
//            "%s:%s"
//          ]
//        }
//        """.formatted(MOD_ID, timelineIdPath);
//
//		Identifier tagId = Identifier.fromNamespaceAndPath(MOD_ID, "tags/timeline/" + dimensionPath + ".json");
//		rrp.addResource(PackType.SERVER_DATA, tagId, tagJson.getBytes(StandardCharsets.UTF_8));
//	}

	private static String generateLangJson(Map<String, String> biomeIdToName,
                                           String dimIdPath,
                                           String dimensionName) {
        StringBuilder sb = new StringBuilder();
        sb.append("{\n");

        boolean first = true;

        for (Map.Entry<String, String> e : biomeIdToName.entrySet()) {
            if (!first) sb.append(",\n");
            first = false;
            sb.append("  \"biome.")
              .append(MOD_ID).append(".").append(e.getKey())
              .append("\": \"").append(e.getValue()).append("\"");
        }

        if (!first) sb.append(",\n");
        sb.append("  \"dimension.")
          .append(MOD_ID).append(".").append(dimIdPath)
          .append("\": \"").append(dimensionName).append("\"\n");

        sb.append("}\n");
        return sb.toString();
    }

    private static void addClientJson(RuntimeResourcePack rrp,
                                      String pathWithoutExt,
                                      String json) {
        Identifier id = Identifier.fromNamespaceAndPath(MOD_ID, pathWithoutExt + ".json");
        rrp.addResource(PackType.CLIENT_RESOURCES, id, json.getBytes(StandardCharsets.UTF_8));
    }

	/**
	 * Turn a display name + hash into a safe path:
	 * "Luminous Sky Basin", "3bvpqj_0" -> "luminous_sky_basin_3bvpqj_0"
	 */
	private static String nameToId(String displayName, String hashSuffix) {
		String base = slugify(displayName);
		if (hashSuffix == null || hashSuffix.isEmpty()) {
			return base;
		}
		return base + "_" + hashSuffix;
	}

	/** Basic slugify: lower-case, spaces/punctuation -> '_', only [a-z0-9_]. */
	private static String slugify(String raw) {
		if (raw == null || raw.isEmpty()) return "unnamed";
		String lower = raw.toLowerCase(Locale.ROOT).trim();
		StringBuilder sb = new StringBuilder(lower.length());
		boolean lastUnderscore = false;

		for (int i = 0; i < lower.length(); i++) {
			char c = lower.charAt(i);
			boolean okLetter = (c >= 'a' && c <= 'z');
			boolean okDigit  = (c >= '0' && c <= '9');

			if (okLetter || okDigit) {
				sb.append(c);
				lastUnderscore = false;
			} else {
				if (!lastUnderscore && sb.length() > 0) {
					sb.append('_');
					lastUnderscore = true;
				}
			}
		}

		if (sb.length() == 0) return "unnamed";
		// strip trailing underscore
		int len = sb.length();
		if (sb.charAt(len - 1) == '_') {
			sb.setLength(len - 1);
		}
		return sb.toString();
	}
}
