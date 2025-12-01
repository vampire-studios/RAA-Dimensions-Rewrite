package net.vampirestudios.raa_dimensions;

import com.google.gson.Gson;
import com.google.gson.JsonObject;
import net.devtech.arrp.api.RuntimeResourcePack;
import net.devtech.arrp.json.worldgen.JAttributeValue;
import net.devtech.arrp.json.worldgen.biome.JBiome;
import net.devtech.arrp.json.worldgen.dimension.JDimension;
import net.devtech.arrp.json.worldgen.dimension.JDimensionType;
import net.minecraft.resources.Identifier;
import net.minecraft.server.packs.PackType;
import net.minecraft.tags.BlockTags;
import net.minecraft.util.Mth;
import net.minecraft.world.attribute.AmbientSounds;
import net.minecraft.world.attribute.BackgroundMusic;
import net.minecraft.world.attribute.BedRule;

import java.nio.charset.StandardCharsets;
import java.util.*;

/**
 * Builds seed-based biomes + a dimension using:
 * - BiomeKind / DimensionKind (for type)
 * - SeedNameGenerator (for names)
 * and injects them via ARRP.
 */
public final class SeededWorldgenBuilder {

    private SeededWorldgenBuilder() {}

    private static final String MOD_ID = "raa_dimensions";

    /**
     * Example: build one skylands-style dimension with 4 biomes,
     * all names + IDs derived from the given seed.
     */
    public static void buildForSeed(RuntimeResourcePack rrp, long seed) {
		Random r = new Random(seed);

		// Short hash so IDs are seed-flavoured but not insane
		String hash = SeedNameGenerator.shortHash(seed);

		// 1) Pool of allowed biome kinds for this dimension
		BiomeKind[] biomeKindPool = new BiomeKind[] {
				BiomeKind.SKY_ISLANDS_LUSH,
				BiomeKind.SKY_ISLANDS_STONY,
				BiomeKind.SKY_ISLANDS_BARREN,
				BiomeKind.GLOWING_FOREST,
				BiomeKind.TEMPERATE_FOREST,
				BiomeKind.BOREAL_FOREST,
				BiomeKind.AUTUMN_FOREST,
				BiomeKind.PLAINS,
				BiomeKind.MEADOW,
				BiomeKind.SWAMP,
				BiomeKind.SHADOW_FEN,
				BiomeKind.MUSHROOM_FIELDS,
				BiomeKind.CAVERN_LUSH,
				BiomeKind.ALPINE_MOUNTAIN,
				BiomeKind.TUNDRA,
				BiomeKind.VOID_MEADOW,
				BiomeKind.END_ISLANDS
		};

		// 2) How many biomes this dimension actually gets
		int biomeCount = 50; // tweak / make seed-based / per-dimension if you want

		// 3) Pick a dimension kind (this determines dimension naming style)
		DimensionKind dimKind = DimensionKind.SKYLANDS_LUSH;

		float totalTemp = 0.0f;

		// 4) Generate IDs + display names for each biome
		Map<Identifier, String> biomeIdToName = new LinkedHashMap<>();

		for (int i = 0; i < biomeCount; i++) {
			// Allow duplicates: same BiomeKind can be reused for multiple biomes
			BiomeKind kind = biomeKindPool[r.nextInt(biomeKindPool.length)];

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
			// NOTE: Random is now passed in so the same kind can look different per biome
			rrp.addBiome(biomeId, generateBiomeJson(kind, t, h, r));
		}

		float avgTemp = totalTemp / biomeCount;

		String dimensionName = SeedNameGenerator.dimensionName(r, dimKind, avgTemp);

		// e.g. "Shattered Sky Expanse" -> "shattered_sky_basin_3bvpqj"
		String dimensionPath     = nameToId(dimensionName, hash);
		String dimensionTypePath = dimensionPath + "_type";

		Identifier dimensionTypeId = Identifier.fromNamespaceAndPath(MOD_ID, dimensionTypePath);
		Identifier dimensionId     = Identifier.fromNamespaceAndPath(MOD_ID, dimensionPath);

		// 5) Dimension type
		rrp.addDimensionType(dimensionTypeId, generateDimensionTypeJson());

		// 6) Dimension itself (multi-noise with our generated biomes)
		rrp.addDimension(dimensionId, generateDimensionJson(dimensionTypeId, biomeIdToName));

		// 7) Lang file (if you want it)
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

    // ---------------------------------------------------------------------
    // JSON generators
    // ---------------------------------------------------------------------

	private static JBiome generateBiomeJson(BiomeKind kind, float temperature, float humidity, Random random) {
		// Per-biome palettes + attributes
		String fogColor;
		String skyColor;
		String waterColor;
		String grassColor;
		String dryFoliageColor;
		boolean hasPrecipitation;
		float spawnProbability;

		JBiome.Generation generation = new JBiome.Generation();
		JBiome.SpawnSettings spawn = new JBiome.SpawnSettings();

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
						.addCarver("minecraft:cave")
						.addCarver("minecraft:cave_extra_underground")
						.addCarver("minecraft:canyon")
						.addFeature(6, "minecraft:ore_coal_upper")
						.addFeature(6, "minecraft:ore_iron_middle")
						.addFeature(9, "minecraft:patch_grass_forest")
						.addFeature(9, "minecraft:forest_flowers")
						.addFeature(9, "minecraft:trees_plains");

				spawn
						.setCreatureSpawnProbability(spawnProbability)
						.addSpawner("creature", "minecraft:pig", 10, 2, 4)
						.addSpawner("creature", "minecraft:cow", 8, 2, 4)
						.addSpawner("creature", "minecraft:sheep", 10, 4, 4)
						.addSpawner("monster", "minecraft:zombie", 95, 4, 4)
						.addSpawner("monster", "minecraft:skeleton", 80, 4, 4);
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
						.addCarver("minecraft:cave")
						.addCarver("minecraft:cave_extra_underground")
						.addFeature(6, "minecraft:ore_coal_upper")
						.addFeature(6, "minecraft:ore_iron_middle")
						.addFeature(9, "minecraft:patch_grass_taiga")
						.addFeature(9, "minecraft:patch_grass_taiga_2")
						.addFeature(9, "minecraft:trees_taiga")
						.addFeature(9, "minecraft:trees_snowy");

				spawn
						.setCreatureSpawnProbability(spawnProbability)
						.addSpawner("creature", "minecraft:wolf", 6, 2, 3)
						.addSpawner("creature", "minecraft:fox", 4, 1, 2)
						.addSpawner("monster", "minecraft:zombie", 90, 4, 4)
						.addSpawner("monster", "minecraft:skeleton", 90, 4, 4);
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
						.addCarver("minecraft:cave")
						.addFeature(6, "minecraft:ore_coal_upper")
						.addFeature(6, "minecraft:ore_copper_large")
						.addFeature(9, "minecraft:patch_grass_jungle")
						.addFeature(9, "minecraft:jungle_bush")
						.addFeature(9, "minecraft:trees_jungle")
						.addFeature(9, "minecraft:trees_sparse_jungle");

				spawn
						.setCreatureSpawnProbability(spawnProbability)
						.addSpawner("creature", "minecraft:parrot", 8, 1, 2)
						.addSpawner("creature", "minecraft:ocelot", 4, 1, 2)
						.addSpawner("monster", "minecraft:zombie", 90, 4, 4)
						.addSpawner("monster", "minecraft:skeleton", 70, 4, 4)
						.addSpawner("monster", "minecraft:spider", 70, 2, 3);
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
						.addCarver("minecraft:cave")
						.addFeature(6, "minecraft:ore_copper")
						.addFeature(6, "minecraft:ore_iron_middle")
						.addFeature(9, "minecraft:patch_grass_normal")
						.addFeature(9, "minecraft:patch_grass_savanna")
						.addFeature(9, "minecraft:acacia")
						.addFeature(9, "minecraft:acacia_checked");

				spawn
						.setCreatureSpawnProbability(spawnProbability)
						.addSpawner("creature", "minecraft:sheep", 8, 2, 3)
						.addSpawner("creature", "minecraft:goat", 6, 1, 3)
						.addSpawner("monster", "minecraft:zombie", 90, 4, 4);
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
						.addCarver("minecraft:cave")
						.addFeature(6, "minecraft:ore_coal_upper")
						.addFeature(9, "minecraft:patch_grass_forest")
						.addFeature(9, "minecraft:forest_flowers")
						.addFeature(9, "minecraft:flower_forest_flowers")
						.addFeature(9, "minecraft:brown_mushroom_normal")
						.addFeature(9, "minecraft:red_mushroom_normal");

				spawn
						.setCreatureSpawnProbability(spawnProbability)
						.addSpawner("creature", "minecraft:fox", 6, 2, 3)
						.addSpawner("creature", "minecraft:rabbit", 6, 2, 3)
						.addSpawner("monster", "minecraft:zombie", 90, 4, 4)
						.addSpawner("monster", "minecraft:skeleton", 80, 4, 4);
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
						.addCarver("minecraft:cave")
						.addFeature(6, "minecraft:ore_coal_upper")
						.addFeature(9, "minecraft:patch_grass_plain")
						.addFeature(9, "minecraft:flower_plains")
						.addFeature(9, "minecraft:trees_plains");

				spawn
						.setCreatureSpawnProbability(spawnProbability)
						.addSpawner("creature", "minecraft:horse", 5, 2, 3)
						.addSpawner("creature", "minecraft:cow", 8, 2, 3)
						.addSpawner("monster", "minecraft:zombie", 95, 4, 4);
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
						.addCarver("minecraft:cave")
						.addFeature(6, "minecraft:ore_iron_middle")
						.addFeature(9, "minecraft:patch_grass_meadow")
						.addFeature(9, "minecraft:wildflowers_meadow")
						.addFeature(9, "minecraft:flower_meadow")
						.addFeature(9, "minecraft:trees_meadow");

				spawn
						.setCreatureSpawnProbability(spawnProbability)
						.addSpawner("creature", "minecraft:sheep", 10, 4, 4)
						.addSpawner("creature", "minecraft:cow", 6, 2, 3)
						.addSpawner("monster", "minecraft:zombie", 90, 4, 4)
						.addSpawner("monster", "minecraft:skeleton", 80, 4, 4);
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
						.addCarver("minecraft:cave")
						.addFeature(6, "minecraft:ore_iron_middle")
						.addFeature(9, "minecraft:patch_grass_plain")
						.addFeature(9, "minecraft:patch_grass_meadow");

				spawn
						.setCreatureSpawnProbability(spawnProbability)
						.addSpawner("creature", "minecraft:horse", 6, 2, 3)
						.addSpawner("creature", "minecraft:donkey", 2, 1, 2)
						.addSpawner("monster", "minecraft:zombie", 90, 4, 4);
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
						.addCarver("minecraft:cave")
						.addFeature(6, "minecraft:ore_iron_middle")
						.addFeature(9, "minecraft:patch_grass_savanna")
						.addFeature(9, "minecraft:trees_savanna")
						.addFeature(9, "minecraft:trees_windswept_savanna");

				spawn
						.setCreatureSpawnProbability(spawnProbability)
						.addSpawner("creature", "minecraft:horse", 4, 2, 3)
						.addSpawner("creature", "minecraft:llama", 2, 1, 2)
						.addSpawner("monster", "minecraft:zombie", 95, 4, 4);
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
						.addCarver("minecraft:cave")
						.addFeature(6, "minecraft:ore_coal_upper")
						.addFeature(9, "minecraft:patch_grass_normal")
						.addFeature(9, "minecraft:patch_dry_grass_desert");

				spawn
						.setCreatureSpawnProbability(spawnProbability)
						.addSpawner("creature", "minecraft:rabbit", 8, 2, 3)
						.addSpawner("monster", "minecraft:zombie", 90, 4, 4);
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
						.addCarver("minecraft:cave")
						.addFeature(6, "minecraft:ore_clay")
						.addFeature(9, "minecraft:trees_swamp")
						.addFeature(9, "minecraft:flower_swamp")
						.addFeature(9, "minecraft:patch_sugar_cane_swamp")
						.addFeature(9, "minecraft:patch_firefly_bush_swamp")
						.addFeature(9, "minecraft:patch_firefly_bush_near_water_swamp")
						.addFeature(9, "minecraft:seagrass_swamp");

				spawn
						.setCreatureSpawnProbability(spawnProbability)
						.addSpawner("creature", "minecraft:frog", 8, 2, 4)
						.addSpawner("monster", "minecraft:slime", 6, 1, 3)
						.addSpawner("monster", "minecraft:zombie", 90, 4, 4);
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
						.addCarver("minecraft:cave")
						.addFeature(6, "minecraft:ore_clay")
						.addFeature(9, "minecraft:trees_swamp")
						.addFeature(9, "minecraft:seagrass_swamp")
						.addFeature(9, "minecraft:patch_sugar_cane_swamp");

				spawn
						.setCreatureSpawnProbability(spawnProbability)
						.addSpawner("creature", "minecraft:frog", 10, 3, 4)
						.addSpawner("monster", "minecraft:zombie", 90, 4, 4);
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
						.addCarver("minecraft:cave")
						.addFeature(6, "minecraft:disk_clay")
						.addFeature(6, "minecraft:disk_grass")
						.addFeature(6, "minecraft:disk_gravel")
						.addFeature(9, "minecraft:seagrass_swamp");

				spawn
						.setCreatureSpawnProbability(spawnProbability)
						.addSpawner("creature", "minecraft:frog", 6, 2, 3)
						.addSpawner("monster", "minecraft:zombie", 90, 4, 4);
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
						.addCarver("minecraft:cave")
						.addFeature(6, "minecraft:disk_clay")
						.addFeature(9, "minecraft:brown_mushroom_swamp")
						.addFeature(9, "minecraft:red_mushroom_swamp");

				spawn
						.setCreatureSpawnProbability(spawnProbability)
						.addSpawner("monster", "minecraft:zombie", 90, 4, 4)
						.addSpawner("monster", "minecraft:skeleton", 80, 4, 4);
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
						.addCarver("minecraft:cave")
						.addFeature(6, "minecraft:disk_clay")
						.addFeature(6, "minecraft:disk_grass")
						.addFeature(9, "minecraft:patch_grass_normal");

				spawn
						.setCreatureSpawnProbability(spawnProbability)
						.addSpawner("creature", "minecraft:sheep", 6, 2, 3)
						.addSpawner("monster", "minecraft:zombie", 90, 4, 4);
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
						.addCarver("minecraft:cave")
						.addFeature(6, "minecraft:disk_sand")
						.addFeature(6, "minecraft:patch_cactus_desert")
						.addFeature(6, "minecraft:patch_dry_grass_desert")
						.addFeature(6, "minecraft:patch_sugar_cane_desert")
						.addFeature(6, "minecraft:desert_well")
						.addFeature(6, "minecraft:ore_gold");

				spawn
						.setCreatureSpawnProbability(spawnProbability)
						.addSpawner("creature", "minecraft:rabbit", 10, 2, 3)
						.addSpawner("monster", "minecraft:husk", 95, 4, 4);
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
						.addCarver("minecraft:cave")
						.addFeature(6, "minecraft:disk_sand")
						.addFeature(6, "minecraft:disk_gravel")
						.addFeature(6, "minecraft:patch_dead_bush")
						.addFeature(6, "minecraft:patch_dead_bush_2")
						.addFeature(6, "minecraft:forest_rock");

				spawn
						.setCreatureSpawnProbability(spawnProbability)
						.addSpawner("monster", "minecraft:husk", 90, 4, 4)
						.addSpawner("monster", "minecraft:zombie", 20, 2, 3);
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
						.addCarver("minecraft:cave")
						.addFeature(6, "minecraft:patch_grass_normal")
						.addFeature(6, "minecraft:patch_dry_grass_desert")
						.addFeature(6, "minecraft:patch_dry_grass_badlands");

				spawn
						.setCreatureSpawnProbability(spawnProbability)
						.addSpawner("creature", "minecraft:rabbit", 8, 2, 3)
						.addSpawner("monster", "minecraft:zombie", 90, 4, 4);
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
						.addCarver("minecraft:cave")
						.addFeature(6, "minecraft:disk_sand")
						.addFeature(6, "minecraft:disk_gravel")
						.addFeature(6, "minecraft:patch_dead_bush_2");

				spawn
						.setCreatureSpawnProbability(spawnProbability)
						.addSpawner("monster", "minecraft:husk", 40, 1, 2);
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
						.addCarver("minecraft:cave")
						.addFeature(6, "minecraft:ore_iron_upper")
						.addFeature(6, "minecraft:ore_coal_upper")
						.addFeature(9, "minecraft:trees_snowy")
						.addFeature(9, "minecraft:pine_on_snow")
						.addFeature(9, "minecraft:spruce_on_snow")
						.addFeature(9, "minecraft:ice_spike")
						.addFeature(9, "minecraft:pile_snow");

				spawn
						.setCreatureSpawnProbability(spawnProbability)
						.addSpawner("creature", "minecraft:goat", 10, 2, 3)
						.addSpawner("monster", "minecraft:stray", 30, 1, 2)
						.addSpawner("monster", "minecraft:zombie", 80, 4, 4);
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
						.addCarver("minecraft:cave")
						.addFeature(6, "minecraft:ore_iron_upper")
						.addFeature(6, "minecraft:forest_rock")
						.addFeature(9, "minecraft:patch_grass_forest")
						.addFeature(9, "minecraft:trees_plains");

				spawn
						.setCreatureSpawnProbability(spawnProbability)
						.addSpawner("creature", "minecraft:goat", 6, 2, 3)
						.addSpawner("monster", "minecraft:zombie", 90, 4, 4);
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
						.addCarver("minecraft:cave")
						.addFeature(6, "minecraft:ore_iron_upper")
						.addFeature(6, "minecraft:ore_coal_upper")
						.addFeature(6, "minecraft:forest_rock");

				spawn
						.setCreatureSpawnProbability(spawnProbability)
						.addSpawner("monster", "minecraft:goat", 4, 1, 2)
						.addSpawner("monster", "minecraft:zombie", 80, 4, 4);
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
						.addCarver("minecraft:cave")
						.addFeature(6, "minecraft:ore_coal_lower")
						.addFeature(9, "minecraft:pile_snow")
						.addFeature(9, "minecraft:ice_patch")
						.addFeature(9, "minecraft:ice_spike")
						.addFeature(9, "minecraft:patch_grass_taiga_2")
						.addFeature(9, "minecraft:trees_snowy");

				spawn
						.setCreatureSpawnProbability(spawnProbability)
						.addSpawner("monster", "minecraft:stray", 60, 1, 2)
						.addSpawner("monster", "minecraft:zombie", 70, 4, 4);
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
						.addCarver("minecraft:cave")
						.addFeature(6, "minecraft:basalt_blobs")
						.addFeature(6, "minecraft:basalt_pillar")
						.addFeature(6, "minecraft:small_basalt_columns")
						.addFeature(6, "minecraft:large_basalt_columns")
						.addFeature(6, "minecraft:ore_magma")
						.addFeature(6, "minecraft:underwater_magma");

				spawn
						.setCreatureSpawnProbability(spawnProbability)
						.addSpawner("monster", "minecraft:blaze", 20, 1, 2)
						.addSpawner("monster", "minecraft:magma_cube", 20, 1, 3)
						.addSpawner("monster", "minecraft:zombie", 50, 1, 2);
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
						.addCarver("minecraft:cave")
						.addFeature(6, "minecraft:disk_sand")
						.addFeature(6, "minecraft:disk_gravel")
						.addFeature(9, "minecraft:patch_grass_plain")
						.addFeature(9, "minecraft:trees_plains");

				spawn
						.setCreatureSpawnProbability(spawnProbability)
						.addSpawner("creature", "minecraft:turtle", 5, 1, 3)
						.addSpawner("monster", "minecraft:zombie", 90, 4, 4);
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
						.addCarver("minecraft:cave")
						.addFeature(6, "minecraft:disk_gravel")
						.addFeature(6, "minecraft:forest_rock")
						.addFeature(9, "minecraft:patch_grass_forest");

				spawn
						.setCreatureSpawnProbability(spawnProbability)
						.addSpawner("creature", "minecraft:goat", 4, 1, 2)
						.addSpawner("monster", "minecraft:zombie", 90, 4, 4);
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
						.addCarver("minecraft:cave")
						.addFeature(6, "minecraft:disk_sand")
						.addFeature(6, "minecraft:patch_dry_grass_desert")
						.addFeature(6, "minecraft:patch_grass_savanna");

				spawn
						.setCreatureSpawnProbability(spawnProbability)
						.addSpawner("creature", "minecraft:rabbit", 8, 2, 3)
						.addSpawner("monster", "minecraft:zombie", 80, 4, 4);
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
						.addCarver("minecraft:cave")
						.addFeature(6, "minecraft:seagrass_normal")
						.addFeature(6, "minecraft:seagrass_deep")
						.addFeature(6, "minecraft:seagrass_cold");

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
						.addCarver("minecraft:cave")
						.addFeature(6, "minecraft:seagrass_warm")
						.addFeature(6, "minecraft:seagrass_deep_warm")
						.addFeature(6, "minecraft:warm_ocean_vegetation");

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
						.addCarver("minecraft:cave")
						.addFeature(6, "minecraft:seagrass_deep_cold")
						.addFeature(6, "minecraft:seagrass_cold")
						.addFeature(6, "minecraft:underwater_magma")
						.addFeature(6, "minecraft:ice_patch");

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
						.addCarver("minecraft:cave")
						.addFeature(6, "minecraft:disk_gravel")
						.addFeature(6, "minecraft:disk_sand")
						.addFeature(6, "minecraft:seagrass_river");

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
						.addCarver("minecraft:cave")
						.addFeature(6, "minecraft:disk_clay")
						.addFeature(6, "minecraft:disk_grass")
						.addFeature(6, "minecraft:patch_grass_normal");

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
						.addCarver("minecraft:cave")
						.addFeature(6, "minecraft:lush_caves_vegetation")
						.addFeature(6, "minecraft:lush_caves_ceiling_vegetation")
						.addFeature(6, "minecraft:lush_caves_clay")
						.addFeature(6, "minecraft:cave_vines")
						.addFeature(6, "minecraft:spore_blossom")
						.addFeature(6, "minecraft:amethyst_geode");

				spawn
						.setCreatureSpawnProbability(spawnProbability)
						.addSpawner("monster", "minecraft:zombie", 80, 2, 3)
						.addSpawner("monster", "minecraft:skeleton", 80, 2, 3)
						.addSpawner("monster", "minecraft:spider", 60, 1, 2);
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
						.addCarver("minecraft:cave")
						.addFeature(6, "minecraft:large_dripstone")
						.addFeature(6, "minecraft:dripstone_cluster")
						.addFeature(6, "minecraft:pointed_dripstone")
						.addFeature(6, "minecraft:underwater_magma");

				spawn
						.setCreatureSpawnProbability(spawnProbability)
						.addSpawner("monster", "minecraft:zombie", 80, 2, 3)
						.addSpawner("monster", "minecraft:skeleton", 80, 2, 3);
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
						.addCarver("minecraft:cave")
						.addFeature(6, "minecraft:amethyst_geode")
						.addFeature(6, "minecraft:ore_lapis_buried")
						.addFeature(6, "minecraft:ore_diamond_buried");

				spawn
						.setCreatureSpawnProbability(spawnProbability)
						.addSpawner("monster", "minecraft:enderman", 20, 1, 2)
						.addSpawner("monster", "minecraft:zombie", 60, 2, 3);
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
						.addCarver("minecraft:cave")
						.addFeature(6, "minecraft:ore_tuff")
						.addFeature(6, "minecraft:ore_coal_lower")
						.addFeature(6, "minecraft:underwater_magma");

				spawn
						.setCreatureSpawnProbability(spawnProbability)
						.addSpawner("monster", "minecraft:zombie", 40, 1, 2)
						.addSpawner("monster", "minecraft:skeleton", 40, 1, 2);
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
						.addCarver("minecraft:cave")
						.addFeature(6, "minecraft:mushroom_island_vegetation")
						.addFeature(6, "minecraft:brown_mushroom_normal")
						.addFeature(6, "minecraft:red_mushroom_normal");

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
						.addCarver("minecraft:cave")
						.addFeature(6, "minecraft:ore_coal_upper")
						.addFeature(9, "minecraft:forest_flowers")
						.addFeature(9, "minecraft:flower_forest_flowers")
						.addFeature(9, "minecraft:wildflowers_birch_forest")
						.addFeature(9, "minecraft:trees_flower_forest");

				spawn
						.setCreatureSpawnProbability(spawnProbability)
						.addSpawner("creature", "minecraft:bee", 8, 2, 3)
						.addSpawner("creature", "minecraft:rabbit", 6, 2, 3)
						.addSpawner("monster", "minecraft:zombie", 90, 4, 4);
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
						.addCarver("minecraft:cave")
						.addFeature(6, "minecraft:ore_lapis")
						.addFeature(6, "minecraft:glow_lichen")
						.addFeature(6, "minecraft:glowstone")
						.addFeature(6, "minecraft:glowstone_extra")
						.addFeature(9, "minecraft:mushroom_island_vegetation");

				spawn
						.setCreatureSpawnProbability(spawnProbability)
						.addSpawner("monster", "minecraft:spider", 80, 2, 3)
						.addSpawner("monster", "minecraft:zombie", 60, 2, 3);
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
						.addCarver("minecraft:cave")
						.addFeature(6, "minecraft:dark_forest_vegetation")
						.addFeature(6, "minecraft:flower_swamp")
						.addFeature(6, "minecraft:patch_firefly_bush_swamp");

				spawn
						.setCreatureSpawnProbability(spawnProbability)
						.addSpawner("monster", "minecraft:zombie", 90, 4, 4)
						.addSpawner("monster", "minecraft:skeleton", 80, 4, 4)
						.addSpawner("monster", "minecraft:spider", 70, 2, 3);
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
						.addCarver("minecraft:cave")
						.addFeature(6, "minecraft:mushroom_island_vegetation")
						.addFeature(6, "minecraft:brown_mushroom_normal")
						.addFeature(6, "minecraft:red_mushroom_normal")
						.addFeature(6, "minecraft:brown_mushroom_swamp")
						.addFeature(6, "minecraft:red_mushroom_swamp");

				spawn
						.setCreatureSpawnProbability(spawnProbability)
						.addSpawner("monster", "minecraft:zombie", 80, 3, 4)
						.addSpawner("monster", "minecraft:spider", 80, 2, 3);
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
						.addCarver("minecraft:cave")
						.addFeature(6, "minecraft:amethyst_geode")
						.addFeature(6, "minecraft:spore_blossom")
						.addFeature(6, "minecraft:lush_caves_vegetation");

				spawn
						.setCreatureSpawnProbability(spawnProbability)
						.addSpawner("monster", "minecraft:silverfish", 40, 1, 2)
						.addSpawner("monster", "minecraft:zombie", 60, 2, 3);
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
						.addCarver("minecraft:cave")
						.addCarver("minecraft:cave_extra_underground")
						.addCarver("minecraft:canyon")
						.addFeature(6, "minecraft:ore_coal_upper")
						.addFeature(6, "minecraft:ore_iron_middle")
						.addFeature(6, "minecraft:ore_emerald")
						.addFeature(9, "minecraft:forest_flowers")
						.addFeature(9, "minecraft:trees_flower_forest");

				spawn
						.setCreatureSpawnProbability(spawnProbability)
						.addSpawner("creature", "minecraft:sheep", 10, 4, 4)
						.addSpawner("creature", "minecraft:cow", 8, 2, 3)
						.addSpawner("monster", "minecraft:zombie", 95, 4, 4)
						.addSpawner("monster", "minecraft:skeleton", 80, 4, 4);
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
						.addCarver("minecraft:cave")
						.addCarver("minecraft:cave_extra_underground")
						.addCarver("minecraft:canyon")
						.addFeature(6, "minecraft:ore_iron_upper")
						.addFeature(6, "minecraft:ore_copper")
						.addFeature(6, "minecraft:ore_coal_lower")
						.addFeature(9, "minecraft:forest_rock");

				spawn
						.setCreatureSpawnProbability(spawnProbability)
						.addSpawner("creature", "minecraft:goat", 6, 2, 3)
						.addSpawner("monster", "minecraft:zombie", 100, 4, 4)
						.addSpawner("monster", "minecraft:skeleton", 100, 4, 4)
						.addSpawner("monster", "minecraft:creeper", 50, 1, 2);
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
						.addCarver("minecraft:cave")
						.addCarver("minecraft:cave_extra_underground")
						.addFeature(6, "minecraft:disk_gravel")
						.addFeature(6, "minecraft:ore_iron_small")
						.addFeature(6, "minecraft:ore_gold");

				spawn
						.setCreatureSpawnProbability(spawnProbability)
						.addSpawner("monster", "minecraft:zombie", 80, 2, 3)
						.addSpawner("monster", "minecraft:skeleton", 80, 2, 3)
						.addSpawner("monster", "minecraft:enderman", 20, 1, 2);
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
						.addCarver("minecraft:cave")
						.addFeature(9, "minecraft:patch_grass_meadow")
						.addFeature(9, "minecraft:wildflowers_meadow")
						.addFeature(9, "minecraft:flower_meadow");

				spawn
						.setCreatureSpawnProbability(spawnProbability)
						.addSpawner("monster", "minecraft:enderman", 40, 1, 3)
						.addSpawner("monster", "minecraft:zombie", 60, 2, 3);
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
						.addCarver("minecraft:cave")
						.addFeature(6, "minecraft:end_island_decorated")
						.addFeature(6, "minecraft:end_spike")
						.addFeature(6, "minecraft:chorus_plant")
						.addFeature(6, "minecraft:end_gateway_return");

				spawn
						.setCreatureSpawnProbability(spawnProbability)
						.addSpawner("monster", "minecraft:enderman", 50, 1, 4);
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
						.addCarver("minecraft:cave")
						.addFeature(6, "minecraft:ore_quartz_nether")
						.addFeature(6, "minecraft:ore_gold_nether")
						.addFeature(6, "minecraft:ore_gravel_nether")
						.addFeature(6, "minecraft:nether_sprouts")
						.addFeature(6, "minecraft:glowstone")
						.addFeature(6, "minecraft:glowstone_extra");

				spawn
						.setCreatureSpawnProbability(spawnProbability)
						.addSpawner("monster", "minecraft:zombified_piglin", 90, 2, 4)
						.addSpawner("monster", "minecraft:ghast", 10, 1, 2);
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
						.addCarver("minecraft:cave")
						.addFeature(6, "minecraft:basalt_blobs")
						.addFeature(6, "minecraft:basalt_pillar")
						.addFeature(6, "minecraft:large_basalt_columns")
						.addFeature(6, "minecraft:small_basalt_columns")
						.addFeature(6, "minecraft:delta")
						.addFeature(6, "minecraft:ore_quartz_deltas")
						.addFeature(6, "minecraft:ore_gold_deltas")
						.addFeature(6, "minecraft:spring_delta");

				spawn
						.setCreatureSpawnProbability(spawnProbability)
						.addSpawner("monster", "minecraft:magma_cube", 60, 2, 4)
						.addSpawner("monster", "minecraft:ghast", 20, 1, 2);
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
						.addCarver("minecraft:cave")
						.addFeature(6, "minecraft:ore_magma")
						.addFeature(6, "minecraft:underwater_magma")
						.addFeature(6, "minecraft:glowstone")
						.addFeature(6, "minecraft:glowstone_extra");

				spawn
						.setCreatureSpawnProbability(spawnProbability)
						.addSpawner("monster", "minecraft:blaze", 40, 1, 3)
						.addSpawner("monster", "minecraft:magma_cube", 40, 1, 3);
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
						.addCarver("minecraft:cave")
						.addCarver("minecraft:cave_extra_underground")
						.addFeature(6, "minecraft:ore_coal_upper")
						.addFeature(6, "minecraft:ore_iron_middle");

				spawn
						.setCreatureSpawnProbability(spawnProbability)
						.addSpawner("monster", "minecraft:zombie", 95, 4, 4)
						.addSpawner("monster", "minecraft:skeleton", 80, 4, 4);
			}
		}

		// -----------------------------------------------------------------
		// NEW: small color variation per biome instance of the same kind
		// -----------------------------------------------------------------
		fogColor        = perturbColor(fogColor,        random, 10);
		skyColor        = perturbColor(skyColor,        random, 10);
		waterColor      = perturbColor(waterColor,      random, 8);
		grassColor      = perturbColor(grassColor,      random, 8);
		dryFoliageColor = perturbColor(dryFoliageColor, random, 8);

		// Environment attribute map (sky/fog/water colors as hex strings)
		var attribMap = new HashMap<String, JAttributeValue>();
		attribMap.put("minecraft:visual/sky_color", JAttributeValue.ofString(skyColor));
		attribMap.put("minecraft:visual/fog_color", JAttributeValue.ofString(fogColor));
		attribMap.put("minecraft:visual/water_fog_color", JAttributeValue.ofString(waterColor));

		return JBiome.biome()
				.hasPrecipitation(hasPrecipitation)
				.temperature(temperature)
				.downfall(humidity)
				.temperatureModifier("none") // safe with your optionalFieldOf default
				.effects(new JBiome.Effects()
						.waterColor(hex(waterColor))
						.foliageColor(hex(grassColor))
						.dryFoliageColor(hex(dryFoliageColor))
						.grassColor(hex(grassColor))
				)
				.attributes(attribMap)
				.generation(generation)
				.spawnSettings(spawn);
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

    private static JDimensionType generateDimensionTypeJson() {
        // Pretty generic overworld-like dimension type
		return JDimensionType.dimensionType()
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
				.skybox(JDimensionType.Skybox.OVERWORLD)
				.cardinalLight(JDimensionType.CardinalLightType.DEFAULT)
				.timelinesTag("#minecraft:in_overworld")
				.attribute("minecraft:visual/sky_color", "#78a7ff")
				.attribute("minecraft:visual/fog_color", "#c0d8ff")
				.attribute("minecraft:visual/cloud_color", "#ccffffff")
				.attribute("minecraft:visual/cloud_height", 192.33f)
				.attribute("minecraft:gameplay/respawn_anchor_works", false)
				.attribute("minecraft:gameplay/nether_portal_spawns_piglin", true)
				.attribute("minecraft:gameplay/bed_rule", BedRule.CODEC, BedRule.CAN_SLEEP_WHEN_DARK)
				.attribute("minecraft:audio/background_music", BackgroundMusic.CODEC, BackgroundMusic.OVERWORLD)
				.attribute("minecraft:audio/ambient_sounds", AmbientSounds.CODEC, AmbientSounds.LEGACY_CAVE_SETTINGS);
    }

    private static JDimension generateDimensionJson(Identifier dimIdPath, Map<Identifier, String> biomes) {
        StringBuilder biomeEntries = new StringBuilder();
        int index = 0;

        // Simple multi-noise mapping; you can plug your actual noise params here
        for (Identifier path : biomes.keySet()) {
            if (index > 0) biomeEntries.append(",\n");

            float t = Mth.clamp(0.2f + 0.15f * index, 2.0f, -2.0f);
            float h = Mth.clamp(0.3f + 0.1f * index, 2.0f, -2.0f);
            float cont = Mth.clamp(-0.3f + 0.2f * index, 2.0f, -2.0f);
            float erosion = Mth.clamp(0.1f * index, 2.0f, -2.0f);
            float weird = Mth.clamp(-0.5f + 0.3f * index, 2.0f, -2.0f);

            biomeEntries.append("""
                {
                  "biome": "%s",
                  "parameters": {
                    "temperature": %s,
                    "humidity": %s,
                    "continentalness": %s,
                    "erosion": %s,
                    "weirdness": %s,
                    "depth": 0.0,
                    "offset": 0.0
                  }
                }
                """.formatted(
                    path.toString(),
					String.format(Locale.US, "%.2f", t),
					String.format(Locale.US, "%.2f", h),
					String.format(Locale.US, "%.2f", cont),
					String.format(Locale.US, "%.2f", erosion),
					String.format(Locale.US, "%.2f", weird)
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
            "settings": "minecraft:overworld"
          }
        }
        """.formatted(dimIdPath.getNamespace(), dimIdPath.getPath(), biomeEntries.toString());

		System.out.println(json);

		JsonObject jsonObject = new Gson().fromJson(json, JsonObject.class);

		return JDimension.dimension().json(jsonObject);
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
//		// Tag that dimension type will point at: #raa_dimensions:<dimensionPath>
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
