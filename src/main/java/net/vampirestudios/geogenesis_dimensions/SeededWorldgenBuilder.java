package net.vampirestudios.geogenesis_dimensions;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.mojang.serialization.Dynamic;
import com.mojang.serialization.JsonOps;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.packs.PackType;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.level.Level;
import net.vampirestudios.geogenesis_dimensions.material.MaterialAllocator;
import net.vampirestudios.geogenesis_dimensions.material.MaterialAssignment;
import net.vampirestudios.packwright.api.RuntimeResourcePack;
import net.vampirestudios.packwright.assets.lang.Lang;
import net.vampirestudios.packwright.data.worldgen.AttributeValue;
import net.vampirestudios.packwright.data.worldgen.BedRule;
import net.vampirestudios.packwright.data.worldgen.EnvironmentAttributes;
import net.vampirestudios.packwright.data.worldgen.WorldgenBlockState;
import net.vampirestudios.packwright.data.worldgen.biome.Biome;
import net.vampirestudios.packwright.data.worldgen.dimension.Dimension;
import net.vampirestudios.packwright.data.worldgen.dimension.DimensionType;
import net.vampirestudios.packwright.data.worldgen.dimension.Parameter;
import net.vampirestudios.packwright.data.worldgen.dimension.Parameters;
import net.vampirestudios.packwright.data.worldgen.dimension.biomeSources.MultiNoise;

import java.nio.charset.StandardCharsets;
import java.util.*;

import static net.vampirestudios.geogenesis_dimensions.GeogenesisDimensions.MOD_ID;
import static net.vampirestudios.geogenesis_dimensions.GeogenesisDimensions.modId;
import static net.vampirestudios.packwright.util.ResourceHelpers.vanillaId;

/**
 * Builds one deterministic runtime-generated dimension from an explicit terrain
 * shape, independent terrain traits, and a compatible biome theme.
 *
 * <p>Randomness is divided into named deterministic channels. Adding an extra
 * visual roll or biome no longer silently changes materials, terrain topology,
 * structures, and dimension-type behavior.</p>
 */
public final class SeededWorldgenBuilder {

	private static final int MAX_NAME_REROLLS = 128;

	private static final Set<String> CUSTOM_TREE_REPLACED_VANILLA_FEATURES = Set.of(
			"minecraft:acacia",
			"minecraft:acacia_checked",
			"minecraft:dark_forest_vegetation",
			"minecraft:jungle_bush",
			"minecraft:pine_on_snow",
			"minecraft:spruce_on_snow",
			"minecraft:trees_flower_forest",
			"minecraft:trees_jungle",
			"minecraft:trees_meadow",
			"minecraft:trees_plains",
			"minecraft:trees_savanna",
			"minecraft:trees_snowy",
			"minecraft:trees_sparse_jungle",
			"minecraft:trees_swamp",
			"minecraft:trees_taiga",
			"minecraft:trees_windswept_savanna"
	);

	private static final String[] NAME_QUALIFIERS = {
			"Upper", "Lower", "Inner", "Outer", "Hidden", "Old", "New", "Far",
			"Deep", "High", "Wild", "Quiet", "Bright", "Distant", "Forgotten", "Hollow",
			"Ancient", "Broken", "Central", "Dawn", "Dim", "Dusky", "Eastern", "Fallen",
			"First", "Gilded", "Lone", "Lost", "Low", "Middle", "Mist", "Moonlit",
			"Northern", "Pale", "Prime", "Rooted", "Second", "Silent", "Southern", "Star",
			"Still", "Storm", "Sunken", "Twilight", "Veiled", "Western", "Windward", "Young"
	};

	private SeededWorldgenBuilder() {
	}

	public static ResourceKey<Level> buildForSeed(
			RuntimeResourcePack pack,
			long seed,
			CivilizationSystem.History civilizationHistory,
			Map<Identifier, JsonElement> pendingDimensions
	) {
		return buildForSeed(pack, pack, seed, null, civilizationHistory, pendingDimensions, Lang.lang());
	}

	public static ResourceKey<Level> buildForSeed(
			RuntimeResourcePack dataPack,
			RuntimeResourcePack assetPack,
			long seed,
			CivilizationSystem.History civilizationHistory,
			Map<Identifier, JsonElement> pendingDimensions
	) {
		return buildForSeed(dataPack, assetPack, seed, null, civilizationHistory, pendingDimensions, Lang.lang());
	}

	public static ResourceKey<Level> buildForSeed(
			RuntimeResourcePack dataPack,
			RuntimeResourcePack assetPack,
			long seed,
			CivilizationSystem.History civilizationHistory,
			Map<Identifier, JsonElement> pendingDimensions,
			Lang clientLangEntries
	) {
		return buildForSeed(dataPack, assetPack, seed, null, civilizationHistory, pendingDimensions, clientLangEntries);
	}

	/**
	 * Builds a dimension using a caller-supplied terrain selection.
	 */
	public static ResourceKey<Level> buildForSeed(
			RuntimeResourcePack dataPack,
			RuntimeResourcePack assetPack,
			long seed,
			TerrainSelection requestedTerrain,
			CivilizationSystem.History civilizationHistory,
			Map<Identifier, JsonElement> pendingDimensions,
			Lang clientLangEntries
	) {
		Objects.requireNonNull(dataPack, "dataPack");
		Objects.requireNonNull(assetPack, "assetPack");
		Objects.requireNonNull(pendingDimensions, "pendingDimensions");
		Objects.requireNonNull(clientLangEntries, "clientLangEntries");

		GeogenesisDimensionsConfig config = GeogenesisDimensionsConfig.active();
		TerrainSelection terrain = requestedTerrain != null
				? requestedTerrain
				: TerrainSelector.select(randomFor(seed, "terrain"));
		BiomeTheme biomeTheme = BiomeThemeCatalog.themeFor(
				terrain.shape(),
				terrain.traits(),
				randomFor(seed, "theme")
		);
		ThemeEnvironment environment = ThemeEnvironment.from(biomeTheme);

		MaterialAssignment materials = MaterialAllocator.allocate(
				assetPack,
				dataPack,
				randomFor(seed, "materials"),
				clientLangEntries
		);

		String featureSuffix = "dimension_" + stableToken(seed);
		Identifier[] treeFeatureIds = DimensionFeatures.registerTrees(dataPack, featureSuffix, materials);
		GeogenesisDimensionsConfig.TreeSettings treeSettings = config.treeSettings();
		GeogenesisDimensionsConfig.StructureSettings structureSettings = config.structureSettings();
		GeogenesisDimensionsConfig.VisualSettings visualSettings = config.visualSettings();

		Random biomeSelectionRandom = randomFor(seed, "biome_selection");
		Random biomeNameRandom = randomFor(seed, "biome_names");
		int biomeCount = randomBetween(
				biomeSelectionRandom,
				config.biomeCountMin(),
				config.biomeCountMax()
		);

		List<GeneratedBiome> generatedBiomes = new ArrayList<>();
		Map<Identifier, String> biomeIdToName = new LinkedHashMap<>();
		Map<Identifier, BiomeKind> biomeIdToKind = new LinkedHashMap<>();

		for (int index = 0; index < biomeCount; index++) {
			BiomeKind kind = biomeTheme.pickBiome(biomeSelectionRandom, index);
			GeneratedBiome biome = createBiome(
					dataPack,
					seed,
					index,
					kind,
					terrain,
					biomeTheme,
					biomeNameRandom,
					biomeIdToName,
					treeFeatureIds,
					treeSettings,
					visualSettings
			);
			generatedBiomes.add(biome);
			biomeIdToName.put(biome.id(), biome.name());
			biomeIdToKind.put(biome.id(), biome.kind());
		}

		if (requiresOpenSurfaceBiome(terrain.shape())
				&& generatedBiomes.stream().noneMatch(biome -> !isUndergroundBiome(biome.kind()))) {
			BiomeKind kind = fallbackSurfaceBiome(terrain, environment);
			GeneratedBiome biome = createBiome(
					dataPack,
					seed,
					generatedBiomes.size(),
					kind,
					terrain,
					biomeTheme,
					biomeNameRandom,
					biomeIdToName,
					treeFeatureIds,
					treeSettings,
					visualSettings
			);
			generatedBiomes.add(biome);
			biomeIdToName.put(biome.id(), biome.name());
			biomeIdToKind.put(biome.id(), biome.kind());
		}

		float averageTemperature = (float) generatedBiomes.stream()
				.mapToDouble(GeneratedBiome::temperature)
				.average()
				.orElse(0.7);

		NamedId dimensionName = uniqueDimensionName(
				randomFor(seed, "dimension_name"),
				terrain,
				biomeTheme,
				averageTemperature,
				pendingDimensions
		);
		String dimensionPath = dimensionName.id().getPath();
		Identifier dimensionId = dimensionName.id();
		Identifier dimensionTypeId = modId(dimensionPath + "_type");

		dataPack.addDimensionType(
				dimensionTypeId,
				generateDimensionTypeJson(terrain, biomeTheme, environment, averageTemperature, seed)
		);

		WorldgenBlockState defaultFluid = defaultFluidFor();

		Identifier noiseSettingsRef = SurfaceRuleGenerator.registerNoiseSettings(
				dataPack,
				dimensionPath,
				terrain.shape(),
				terrain.traits(),
				biomeIdToName,
				biomeIdToKind,
				materials,
				defaultFluid,
				randomFor(seed, "noise_settings")
		);

		pendingDimensions.put(
				dimensionId,
				generateDimensionJson(dimensionTypeId, generatedBiomes, terrain, noiseSettingsRef)
		);

		if (structureSettings.themedRuinsEnabled()) {
			// Transitional adapter until StructureGenerator is migrated to TerrainSelection.
			StructureGenerator.addStructureForDimension(
					dataPack,
					legacyProfileFor(terrain, environment),
					biomeTheme,
					dimensionPath,
					biomeIdToName.keySet(),
					randomFor(seed, "themed_structures"),
					civilizationHistory
			);
		}

		if (structureSettings.materialCairnsEnabled()) {
			MaterialCairnStructure.registerForDimension(
					dataPack,
					dimensionPath,
					biomeIdToName.keySet(),
					randomFor(seed, "material_cairns"),
					materials
			);
		}

		addCivilizationHistoryJson(
				dataPack,
				dimensionPath,
				dimensionName.name(),
				terrain,
				biomeTheme,
				civilizationHistory
		);
		addClientLangEntries(clientLangEntries, dimensionId, dimensionName.name(), biomeIdToName);

		ResourceKey<Level> dimensionKey = ResourceKey.create(Registries.DIMENSION, dimensionId);
		MaterialAllocator.record(dimensionKey, materials);
		return dimensionKey;
	}

	private static GeneratedBiome createBiome(
			RuntimeResourcePack dataPack,
			long seed,
			int index,
			BiomeKind kind,
			TerrainSelection terrain,
			BiomeTheme theme,
			Random nameRandom,
			Map<Identifier, String> existingNames,
			Identifier[] treeFeatureIds,
			GeogenesisDimensionsConfig.TreeSettings treeSettings,
			GeogenesisDimensionsConfig.VisualSettings visualSettings
	) {
		float temperature = variedTemperature(kind, randomFor(seed, "biome_climate/" + index));
		float humidity = variedHumidity(kind, randomFor(seed, "biome_humidity/" + index));
		NamedId named = uniqueBiomeName(nameRandom, kind, temperature, humidity, existingNames);

		Identifier[] customTrees = treeFeatureIds.length == 0
				|| !treeSettings.customTreesEnabled()
				|| doesNotSupportCustomTrees(kind)
				? new Identifier[0]
				: treeFeatureIds;

		dataPack.addBiome(named.id(), generateBiome(
				kind,
				temperature,
				humidity,
				terrain,
				randomFor(seed, "biome_visual/" + named.id()),
				customTrees,
				theme,
				visualSettings,
				treeSettings.replaceVanillaTrees()
		));

		return new GeneratedBiome(named.id(), named.name(), kind, temperature, humidity);
	}

	private static void addClientLangEntries(
			Lang lang,
			Identifier dimensionId,
			String dimensionName,
			Map<Identifier, String> biomeIdToName
	) {
		lang.entry("dimension." + dimensionId.getNamespace() + "." + dimensionId.getPath(), dimensionName);
		for (Map.Entry<Identifier, String> entry : biomeIdToName.entrySet()) {
			lang.biome(entry.getKey(), entry.getValue());
		}
	}

	private static NamedId uniqueBiomeName(
			Random random,
			BiomeKind kind,
			float temperature,
			float humidity,
			Map<Identifier, String> existing
	) {
		String lastName = "Unnamed Biome";
		for (int attempt = 0; attempt < MAX_NAME_REROLLS; attempt++) {
			String name = SeedNameGenerator.biomeName(random, kind, temperature, humidity, true);
			lastName = name;
			Identifier id = idFromName(name);
			if (!existing.containsKey(id)) return new NamedId(name, id);
		}
		return qualifiedName(lastName, existing.keySet());
	}

	private static NamedId uniqueDimensionName(
			Random random,
			TerrainSelection terrain,
			BiomeTheme theme,
			float averageTemperature,
			Map<Identifier, JsonElement> existing
	) {
		String lastName = "Unnamed Dimension";
		for (int attempt = 0; attempt < MAX_NAME_REROLLS; attempt++) {
			String name = SeedNameGenerator.dimensionName(
					random,
					terrain.shape(),
					terrain.traits(),
					theme,
					averageTemperature
			);
			lastName = name;
			Identifier id = idFromName(name);
			if (!existing.containsKey(id)) return new NamedId(name, id);
		}
		return qualifiedName(lastName, existing.keySet());
	}

	private static NamedId qualifiedName(String baseName, Collection<Identifier> existing) {
		for (String qualifier : NAME_QUALIFIERS) {
			// "The Silent Vale" qualifies as "The Upper Silent Vale", not "Upper The Silent Vale"
			String name = baseName.startsWith("The ")
					? "The " + qualifier + " " + baseName.substring(4)
					: qualifier + " " + baseName;
			Identifier id = idFromName(name);
			if (!existing.contains(id)) return new NamedId(name, id);
		}
		throw new IllegalStateException("Could not generate a unique name for '" + baseName + "'");
	}

	private static Identifier idFromName(String name) {
		return modId(slugify(name));
	}

	private static Biome generateBiome(BiomeKind kind, float temperature, float humidity, TerrainSelection terrain, Random random,
	                                   Identifier[] treeFeatureIds, BiomeTheme biomeTheme,
	                                   GeogenesisDimensionsConfig.VisualSettings visualSettings,
	                                   boolean replaceVanillaTrees) {
		BiomeVisual visual = visualFor(kind, temperature, humidity);
		Biome.Generation generation = new Biome.Generation();
		Biome.SpawnSettings spawn = new Biome.SpawnSettings();

		addBaseGeneration(generation, kind, terrain.shape());
		addCategoryGeneration(generation, kind, random);
		addCategorySpawns(spawn, kind);

		for (Identifier treeFeatureId : treeFeatureIds) {
			generation.addFeature(9, treeFeatureId);
		}
		if (replaceVanillaTrees && treeFeatureIds.length > 0) {
			generation = withoutReplacedVanillaTrees(generation);
		}

		String fogColor = visual.fogColor();
		String skyColor = visual.skyColor();
		String waterColor = visual.waterColor();
		String grassColor = visual.grassColor();
		String dryFoliageColor = visual.dryFoliageColor();

		if (visualSettings.biomeColorVariationEnabled()) {
			fogColor = perturbColor(fogColor, random, visualSettings.fogColorVariation());
			skyColor = perturbColor(skyColor, random, visualSettings.skyColorVariation());
			waterColor = perturbColor(waterColor, random, visualSettings.waterColorVariation());
			grassColor = perturbColor(grassColor, random, visualSettings.plantColorVariation());
			dryFoliageColor = perturbColor(dryFoliageColor, random, visualSettings.plantColorVariation());
			if (visualSettings.plantPaletteDiversityEnabled()) {
				grassColor = diversifyPlantColor(grassColor, random, kind);
				dryFoliageColor = diversifyPlantColor(dryFoliageColor, random, kind);
			}
		}

		BiomeTheme.Visuals themedVisuals = biomeTheme.applyVisuals(kind, skyColor, fogColor, waterColor,
				grassColor, dryFoliageColor, random);
		skyColor = themedVisuals.sky();
		fogColor = themedVisuals.fog();
		waterColor = themedVisuals.water();
		grassColor = themedVisuals.grass();
		dryFoliageColor = themedVisuals.foliage();

		var attribMap = new HashMap<Identifier, AttributeValue>();
		attribMap.put(EnvironmentAttributes.SKY_COLOR, AttributeValue.ofString(skyColor));
		attribMap.put(EnvironmentAttributes.FOG_COLOR, AttributeValue.ofString(fogColor));
		attribMap.put(EnvironmentAttributes.WATER_FOG_COLOR, AttributeValue.ofString(waterColor));
		if (!spawn.isEmpty()) {
			attribMap.put(vanillaId("gameplay/natural_mob_spawns"), naturalMobSpawns(spawn));
		}

		Biome biome = Biome.biome()
				.hasPrecipitation(visual.hasPrecipitation())
				.temperature(temperature)
				.downfall(humidity)
				.temperatureModifier("none")
				.generation(generation)
				.attributes(attribMap);

		return applyEffects(biome, new Biome.Effects()
				.waterColor(hex(waterColor))
				.foliageColor(hex(grassColor))
				.dryFoliageColor(hex(dryFoliageColor))
				.grassColor(hex(grassColor))
		);
	}

	private static void addBaseGeneration(Biome.Generation generation, BiomeKind kind, TerrainShape shape) {
		generation
				.addCarver(vanillaId("cave"))
				.addFeature(6, vanillaId("ore_coal_upper"))
				.addFeature(6, vanillaId("ore_iron_middle"));
		if (supportsSurfaceCanyons(shape)
				&& kind.category() != BiomeKind.Category.OCEAN
				&& kind.category() != BiomeKind.Category.FRESHWATER) {
			generation.addCarver(vanillaId("canyon"));
		}
	}

	// Biome generators
	// ---------------------------------------------------------------------

	private static void addCategoryGeneration(Biome.Generation generation, BiomeKind kind, Random random) {
		switch (kind.category()) {
			case FOREST ->
					generation.addFeature(9, vanillaTreeFor(kind, random)).addFeature(9, vanillaId(kind.moisture() == BiomeKind.Moisture.HUMID ? "patch_grass_jungle" : "patch_grass_forest")).addFeature(9, vanillaId("forest_flowers"));
			case GRASSLAND ->
					generation.addFeature(9, vanillaId(kind == BiomeKind.MEADOW || kind == BiomeKind.ALPINE_MEADOW ? "trees_meadow" : "trees_plains")).addFeature(9, vanillaId(kind == BiomeKind.SAVANNA ? "patch_grass_savanna" : "patch_grass_normal")).addFeature(9, vanillaId("flower_plain"));
			case WETLAND ->
					generation.addFeature(9, vanillaId("trees_swamp")).addFeature(9, vanillaId("patch_grass_normal")).addFeature(9, vanillaId("patch_waterlily"));
			case ARID -> generation.addFeature(6, vanillaId("ore_copper")).addFeature(9, vanillaId("patch_dead_bush"));
			case ROCKY ->
					generation.addFeature(6, vanillaId("ore_copper_large")).addFeature(9, vanillaId("patch_grass_badlands"));
			case COAST, FRESHWATER, OCEAN ->
					generation.addFeature(5, vanillaId("seagrass_river")).addFeature(5, vanillaId(kind == BiomeKind.REEF ? "warm_ocean_vegetation" : "seagrass_normal"));
			case CAVE ->
					generation.addCarver(vanillaId("cave_extra_underground")).addFeature(6, vanillaId("ore_lapis")).addFeature(9, caveVegetationFor(kind));
			case VOLCANIC ->
					generation.addFeature(6, vanillaId("ore_magma")).addFeature(6, vanillaId("ore_quartz_nether")).addFeature(6, vanillaId(kind == BiomeKind.BASALT_FIELDS || kind == BiomeKind.LAVA_DELTAS ? "basalt_blobs" : "glowstone"));
			case EXOTIC ->
					generation.addFeature(9, vanillaId(kind == BiomeKind.CHORUS_WASTES ? "chorus_plant" : "patch_grass_normal"));
		}
	}

	private static Identifier vanillaTreeFor(BiomeKind kind, Random random) {
		return switch (kind) {
			case BOREAL_FOREST -> vanillaId(random.nextBoolean() ? "trees_taiga" : "trees_snowy");
			case RAINFOREST -> vanillaId(random.nextBoolean() ? "trees_jungle" : "jungle_bush");
			case DRY_FOREST -> vanillaId("acacia");
			case MANGROVE_FOREST, FLOODED_FOREST -> vanillaId("trees_swamp");
			default -> vanillaId("trees_plains");
		};
	}

	private static Identifier caveVegetationFor(BiomeKind kind) {
		return switch (kind) {
			case LUSH_CAVES, ROOT_CAVES -> vanillaId("lush_caves_vegetation");
			case DRIPSTONE_CAVES -> vanillaId("dripstone_cluster");
			case CRYSTAL_CAVES, GEODE_GARDEN -> vanillaId("amethyst_geode");
			case FUNGAL_CAVES -> vanillaId("brown_mushroom_normal");
			case SHADOW_CAVES -> vanillaId("sculk_patch_deep_dark");
			default -> vanillaId("ore_lapis");
		};
	}

	private static void addCategorySpawns(Biome.SpawnSettings spawn, BiomeKind kind) {
		switch (kind.category()) {
			case FOREST ->
					spawn.addSpawner("creature", vanillaId("pig"), 8, 2, 4).addSpawner("creature", vanillaId(kind.temperature() == BiomeKind.Temperature.COLD ? "wolf" : "cow"), 7, 2, 4).addSpawner("monster", vanillaId("zombie"), 90, 4, 4).addSpawner("monster", vanillaId("skeleton"), 80, 4, 4);
			case GRASSLAND, WETLAND ->
					spawn.addSpawner("creature", vanillaId("sheep"), 10, 2, 4).addSpawner("creature", vanillaId(kind.category() == BiomeKind.Category.WETLAND ? "frog" : "cow"), 8, 2, 4).addSpawner("monster", vanillaId("zombie"), 95, 4, 4).addSpawner("monster", vanillaId("spider"), 70, 2, 3);
			case ARID, ROCKY, COAST, FRESHWATER, OCEAN, EXOTIC ->
					spawn.addSpawner("monster", vanillaId("zombie"), 90, 4, 4).addSpawner("monster", vanillaId("skeleton"), 85, 4, 4);
			case CAVE ->
					spawn.addSpawner("monster", vanillaId("zombie"), 95, 4, 4).addSpawner("monster", vanillaId("skeleton"), 90, 4, 4).addSpawner("monster", vanillaId("spider"), 80, 2, 3);
			case VOLCANIC ->
					spawn.addSpawner("monster", vanillaId("magma_cube"), 55, 1, 4).addSpawner("monster", vanillaId("zombified_piglin"), 65, 2, 4);
		}
	}

	private static BiomeVisual visualFor(BiomeKind kind, float temperature, float humidity) {
		String fogColor = "#c0d8ff";
		String skyColor = skyForTemperature(temperature);
		String waterColor = kind.allowsVeryDarkWater() ? "#1d2638" : "#3f76e4";
		String grassColor = "#7fb238";
		String dryFoliageColor = "#8a8c2c";
		boolean hasPrecipitation = humidity > 0.18F && kind.temperature() != BiomeKind.Temperature.SEARING;

		switch (kind.category()) {
			case FOREST -> {
				fogColor = kind == BiomeKind.SHADOW_FOREST ? "#667085" : (kind == BiomeKind.LUMINOUS_FOREST ? "#b8f0c8" : "#c0d8ff");
				grassColor = kind == BiomeKind.AUTUMN_FOREST ? "#c08035" : (kind == BiomeKind.BLOSSOM_FOREST ? "#9fcf8f" : "#6fa83f");
				dryFoliageColor = kind == BiomeKind.AUTUMN_FOREST ? "#b36a28" : "#7b8a36";
			}
			case GRASSLAND -> {
				grassColor = kind == BiomeKind.SAVANNA || kind == BiomeKind.STEPPE ? "#b7a14a" : "#87b94a";
				dryFoliageColor = kind == BiomeKind.TUNDRA ? "#8f9272" : "#9a8c38";
			}
			case WETLAND -> {
				fogColor = "#9fb8aa";
				waterColor = "#4d7055";
				grassColor = "#5f8f4a";
				dryFoliageColor = "#65713f";
			}
			case ARID -> {
				fogColor = "#ded0a0";
				waterColor = "#4f86a8";
				grassColor = "#bfa95b";
				dryFoliageColor = "#b08438";
				hasPrecipitation = false;
			}
			case ROCKY -> {
				fogColor = "#b8c0c8";
				grassColor = "#7c9052";
				dryFoliageColor = "#7a744a";
			}
			case COAST, FRESHWATER, OCEAN -> {
				fogColor = kind == BiomeKind.ABYSSAL_SEA ? "#263248" : "#b4d8ea";
				waterColor = kind == BiomeKind.TROPICAL_OCEAN || kind == BiomeKind.REEF ? "#32a8b8" : "#3f76e4";
				grassColor = "#7fa35c";
			}
			case CAVE -> {
				fogColor = kind == BiomeKind.SHADOW_CAVES ? "#1d2230" : "#708090";
				skyColor = "#303848";
				waterColor = kind == BiomeKind.SHADOW_CAVES ? "#161b28" : "#365f70";
				grassColor = kind == BiomeKind.LUSH_CAVES || kind == BiomeKind.ROOT_CAVES ? "#5da84f" : "#6f746e";
				dryFoliageColor = "#59644b";
				hasPrecipitation = false;
			}
			case VOLCANIC -> {
				fogColor = "#3a1510";
				skyColor = "#4a2018";
				waterColor = "#3f2f24";
				grassColor = "#4a3a2f";
				dryFoliageColor = "#4a3a2f";
				hasPrecipitation = false;
			}
			case EXOTIC -> {
				fogColor = kind == BiomeKind.VOID_WASTES ? "#161724" : "#8d86b8";
				skyColor = kind == BiomeKind.VOID_WASTES ? "#0f1018" : "#5d66b8";
				waterColor = kind.allowsVeryDarkWater() ? "#18192c" : "#4755a6";
				grassColor = kind == BiomeKind.ASTRAL_MEADOW ? "#6cbf8c" : "#7a6fb8";
				dryFoliageColor = "#7060a0";
				hasPrecipitation = kind == BiomeKind.ASTRAL_MEADOW;
			}
		}

		return new BiomeVisual(fogColor, skyColor, waterColor, grassColor, dryFoliageColor, hasPrecipitation);
	}

	private static String skyForTemperature(float temperature) {
		if (temperature <= 0.0F) return "#9bb8d8";
		if (temperature >= 1.45F) return "#e0a060";
		if (temperature >= 1.0F) return "#8db8ff";
		return "#78a7ff";
	}

	private static Biome applyEffects(Biome biome, Biome.Effects effects) {
		return biome.effects(effects);
	}

	private static AttributeValue naturalMobSpawns(Biome.SpawnSettings spawn) {
		JsonObject json = Biome.SpawnSettings.CODEC.encodeStart(JsonOps.INSTANCE, spawn)
				.getOrThrow()
				.getAsJsonObject();
		json.add("spawn_costs", new JsonObject());
		return new AttributeValue(new Dynamic<>(JsonOps.INSTANCE, json));
	}

	private static Biome.Generation withoutReplacedVanillaTrees(Biome.Generation generation) {
		Biome.Generation filtered = new Biome.Generation();
		for (Identifier carver : generation.getCarvers()) {
			filtered.addCarver(carver);
		}
		List<List<Identifier>> featureSteps = generation.getFeaturesByStep();
		for (int step = 0; step < featureSteps.size(); step++) {
			for (Identifier feature : featureSteps.get(step)) {
				if (!isReplacedVanillaTreeFeature(feature)) {
					filtered.addFeature(step, feature);
				}
			}
		}
		return filtered;
	}

	private static boolean isReplacedVanillaTreeFeature(Identifier feature) {
		return CUSTOM_TREE_REPLACED_VANILLA_FEATURES.contains(String.valueOf(feature));
	}

	private static String diversifyPlantColor(String hex, Random random, BiomeKind kind) {
		if (hex == null || !hex.startsWith("#") || hex.length() != 7) return hex;
		if (kind.category() == BiomeKind.Category.VOLCANIC || kind.category() == BiomeKind.Category.EXOTIC || kind.category() == BiomeKind.Category.CAVE && kind.allowsVeryDarkWater()) {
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
		return Math.clamp(v, 0.0f, 1.0f);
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
		return Math.min(v, 255);
	}

	public static int hex(String hex) {
		if (hex == null) return 0;
		hex = hex.replace("#", "");
		if (hex.length() != 6) {
			throw new IllegalArgumentException("Invalid hex color: " + hex);
		}
		return Integer.parseInt(hex, 16);
	}

	private static DimensionType generateDimensionTypeJson(
			TerrainSelection terrain,
			BiomeTheme theme,
			ThemeEnvironment environment,
			float averageTemperature,
			long seed
	) {
		Random random = randomFor(seed, "dimension_type");
		TerrainShape shape = terrain.shape();
		boolean enclosed = isEnclosed(shape);
		boolean skyborne = isSkyborne(shape);
		boolean voidLike = shape == TerrainShape.VOID || environment.voidLike();
		boolean infernal = environment.infernal();
		boolean hot = infernal || environment.hot() || averageTemperature >= 1.25f;
		boolean cold = environment.frozen() || averageTemperature <= 0.15f;

		boolean hasCeiling = switch (shape) {
			case CEILING, DUAL_SURFACE, CAVERNOUS, INTERIOR, POCKETED, TUBULAR, CELLULAR -> true;
			default -> false;
		};
		boolean hasSkylight = !enclosed && !(infernal && random.nextFloat() < 0.65f)
				&& !(voidLike && random.nextFloat() < 0.30f);
		float ambientLight = ambientLightFor(terrain, environment, random);

		DimensionType type = DimensionType.dimensionType()
				.hasFixedTime(false)
				.hasSkylight(hasSkylight)
				.hasCeiling(hasCeiling)
				.coordinateScale(coordinateScaleFor(terrain, environment, random))
				.minY(-64)
				.height(384)
				.logicalHeight(384)
				.infiniburn(infernal ? BlockTags.INFINIBURN_NETHER : BlockTags.INFINIBURN_OVERWORLD)
				.ambientLight(ambientLight)
				.monsterSpawnLightUniform(0, enclosed || voidLike ? 11 : 7)
				.monsterSpawnBlockLightLimit(enclosed || voidLike ? random.nextInt(3) : random.nextInt(2))
				.skybox(dimensionSkybox(terrain, environment, random))
				.cardinalLight(infernal || enclosed && random.nextBoolean()
						? DimensionType.CardinalLightType.NETHER
						: DimensionType.CardinalLightType.DEFAULT)
				.timelinesTag(timelineTagFor(hasSkylight, infernal, voidLike))
				.skyColor(theme.palette().sky())
				.fogColor(theme.palette().fog())
				.waterFogColor(theme.palette().water())
				.cloudColor(cloudColorFor(theme.palette().fog()))
				.cloudHeight(cloudHeightFor(terrain, skyborne, enclosed, random))
				.skyLightFactor(hasSkylight ? 1.0f : Math.max(0.15f, ambientLight + 0.15f))
				.skyLightLevel(hasSkylight ? 1.0f : ambientLight)
				.waterEvaporates(hot && random.nextFloat() < 0.78f)
				.fastLava(infernal || random.nextFloat() < 0.08f)
				.piglinsZombify(!infernal || random.nextFloat() < 0.25f)
				.snowGolemMelts(hot || (!cold && random.nextFloat() < 0.18f))
				.creakingActive(voidLike || enclosed && random.nextFloat() < 0.45f)
				.respawnAnchorWorks(infernal || voidLike && random.nextFloat() < 0.45f)
				.netherPortalSpawnsPiglins(infernal && random.nextFloat() < 0.75f);

		if (infernal && random.nextFloat() < 0.45f) {
			type.bedRule(BedRule.DESTROY_ON_USE);
		} else if (voidLike && random.nextFloat() < 0.25f) {
			type.bedRule(BedRule.DESTROY_ON_LEAVE);
		} else {
			type.bedRule(BedRule.CAN_SLEEP_WHEN_DARK);
		}
		return type;
	}

	private static double coordinateScaleFor(
			TerrainSelection terrain,
			ThemeEnvironment environment,
			Random random
	) {
		if (environment.infernal()) {
			return random.nextFloat() < 0.70f ? 8.0 : pick(random, 4.0, 6.0, 10.0);
		}
		if (terrain.shape() == TerrainShape.VOID) {
			return pick(random, 0.5, 0.75, 1.0, 1.5);
		}
		if (isSkyborne(terrain.shape()) || terrain.has(TerrainTrait.ARCHIPELAGIC) || terrain.has(TerrainTrait.OCEANIC)) {
			return pick(random, 0.75, 1.0, 1.25, 1.5);
		}
		if (isEnclosed(terrain.shape()) || terrain.has(TerrainTrait.RIFTED)) {
			return pick(random, 1.0, 1.25, 1.5, 2.0);
		}
		if (terrain.has(TerrainTrait.WARPED)) {
			return pick(random, 0.5, 1.0, 2.0, 4.0);
		}
		return pick(random, 0.75, 1.0, 1.0, 1.25);
	}

	private static Identifier timelineTagFor(boolean hasSkylight, boolean infernal, boolean voidLike) {
		if (voidLike) return vanillaId("in_end");
		if (infernal || !hasSkylight) return vanillaId("in_nether");
		return vanillaId("in_overworld");
	}

	private static float ambientLightFor(
			TerrainSelection terrain,
			ThemeEnvironment environment,
			Random random
	) {
		float base = switch (terrain.shape()) {
			case CAVERNOUS, TUBULAR, POCKETED, CELLULAR -> 0.08f;
			case INTERIOR, DUAL_SURFACE, CEILING -> 0.05f;
			case VOID, FRAGMENTED -> 0.03f;
			default -> 0.0f;
		};
		if (environment.infernal()) base += 0.12f + random.nextFloat() * 0.08f;
		if (environment.voidLike()) base += random.nextFloat() * 0.05f;
		if (environment.luminous()) base += 0.08f + random.nextFloat() * 0.08f;
		return Math.min(base, 0.35f);
	}

	private static DimensionType.Skybox dimensionSkybox(
			TerrainSelection terrain,
			ThemeEnvironment environment,
			Random random
	) {
		if (isEnclosed(terrain.shape())) {
			return random.nextFloat() < 0.82f ? DimensionType.Skybox.NONE : DimensionType.Skybox.OVERWORLD;
		}
		if (terrain.shape() == TerrainShape.VOID || environment.voidLike()) {
			return random.nextFloat() < 0.72f ? DimensionType.Skybox.END : DimensionType.Skybox.NONE;
		}
		if (environment.infernal() && random.nextFloat() < 0.45f) {
			return DimensionType.Skybox.NONE;
		}
		return DimensionType.Skybox.OVERWORLD;
	}

	private static float cloudHeightFor(
			TerrainSelection terrain,
			boolean skyborne,
			boolean enclosed,
			Random random
	) {
		if (enclosed) return 32.0f + random.nextFloat() * 48.0f;
		if (skyborne) return 224.0f + random.nextFloat() * 96.0f;
		if (terrain.has(TerrainTrait.MOUNTAINOUS)
				|| terrain.has(TerrainTrait.HIGHLAND)
				|| terrain.has(TerrainTrait.SPIRED)) {
			return 224.0f + random.nextFloat() * 64.0f;
		}
		if (terrain.has(TerrainTrait.OCEANIC)
				|| terrain.has(TerrainTrait.ARCHIPELAGIC)
				|| terrain.has(TerrainTrait.BASINED)) {
			return 128.0f + random.nextFloat() * 64.0f;
		}
		return 160.0f + random.nextFloat() * 96.0f;
	}

	private static String cloudColorFor(String fogColor) {
		if (fogColor == null || !fogColor.matches("#[0-9a-fA-F]{6}")) return "#ccffffff";
		return "#cc" + fogColor.substring(1);
	}

	private static JsonElement generateDimensionJson(
			Identifier dimensionTypeId,
			List<GeneratedBiome> biomes,
			TerrainSelection terrain,
			Identifier noiseSettingsRef
	) {
		MultiNoise.Builder biomeSource = new MultiNoise.Builder();
		List<GeneratedBiome> stableBiomes = biomes.stream()
				.sorted(Comparator.comparing(biome -> biome.id().toString()))
				.toList();

		for (int index = 0; index < stableBiomes.size(); index++) {
			GeneratedBiome biome = stableBiomes.get(index);
			float temperature = clampNoise(
					temperatureNoise(biome.temperature()) + noiseAxis(index, 0.6180339887f) * 0.11f
			);
			float humidity = clampNoise(
					humidityNoise(biome.humidity()) + noiseAxis(index, 0.4142135624f) * 0.10f
			);
			float continentalness = continentalnessFor(biome.kind(), terrain, index);
			float erosion = noiseAxis(index, 0.2360679775f);
			float weirdness = noiseAxis(index, 0.1795871402f);
			Parameter depth = depthFor(biome.kind(), terrain.shape());

			biomeSource.add(
					biome.id(),
					new Parameters(
							Parameter.point(temperature),
							Parameter.point(humidity),
							Parameter.point(continentalness),
							Parameter.point(erosion),
							depth,
							Parameter.point(weirdness),
							0.0f
					)
			);
		}

		Dimension dimension = Dimension.dimension()
				.type(dimensionTypeId)
				.noiseGenerator(noiseSettingsRef, biomeSource.build());
		return Dimension.CODEC.encodeStart(JsonOps.INSTANCE, dimension).getOrThrow();
	}

	private static Parameter depthFor(BiomeKind kind, TerrainShape shape) {
		if (isUndergroundBiome(kind)) return Parameter.span(0.35f, 1.0f);
		if (shape == TerrainShape.CEILING) return Parameter.span(-0.20f, 0.70f);
		if (isEnclosed(shape)) return Parameter.span(-0.15f, 0.80f);
		return Parameter.span(-1.0f, 0.35f);
	}

	private static float continentalnessFor(BiomeKind kind, TerrainSelection terrain, int index) {
		float center;
		if (kind.category() == BiomeKind.Category.OCEAN) center = -1.05f;
		else if (kind.category() == BiomeKind.Category.COAST) center = -0.45f;
		else if (kind.category() == BiomeKind.Category.FRESHWATER) center = -0.15f;
		else if (terrain.has(TerrainTrait.OCEANIC)) center = -0.35f;
		else if (terrain.has(TerrainTrait.ARCHIPELAGIC)) center = -0.10f;
		else if (terrain.has(TerrainTrait.CONTINENTAL)) center = 0.55f;
		else center = 0.20f;
		return clampNoise(center + noiseAxis(index, 0.3247179572f) * 0.42f);
	}

	private static float temperatureNoise(float temperature) {
		return clampNoise(-2.0f + ((temperature + 0.7f) / 2.7f) * 4.0f);
	}

	private static float humidityNoise(float humidity) {
		return clampNoise(-2.0f + Math.clamp(humidity, 0.0f, 1.0f) * 4.0f);
	}

	private static float noiseAxis(int index, float irrational) {
		float fraction = index * irrational;
		fraction -= (float) Math.floor(fraction);
		return -2.0f + fraction * 4.0f;
	}

	private static float clampNoise(float value) {
		return Math.clamp(value, -2.0f, 2.0f);
	}

	private static float baseTemperature(BiomeKind kind) {
		return switch (kind.temperature()) {
			case FROZEN -> -0.7f;
			case COLD -> 0.15f;
			case COOL -> 0.35f;
			case TEMPERATE -> 0.7f;
			case WARM -> 0.95f;
			case HOT -> 1.45f;
			case SEARING -> 2.0f;
			case VARIABLE -> kind.category() == BiomeKind.Category.EXOTIC ? 0.45f : 0.60f;
		};
	}

	private static float variedTemperature(BiomeKind kind, Random random) {
		float spread = kind.temperature() == BiomeKind.Temperature.VARIABLE ? 0.45f : 0.12f;
		return Math.clamp(baseTemperature(kind) + (random.nextFloat() - 0.5f) * spread, -0.7f, 2.0f);
	}

	private static float baseHumidity(BiomeKind kind) {
		return switch (kind.moisture()) {
			case PARCHED -> 0.0f;
			case DRY -> 0.18f;
			case MODERATE -> 0.55f;
			case HUMID -> 0.82f;
			case SATURATED -> 0.98f;
			case AQUATIC -> 1.0f;
			case VARIABLE -> kind.category() == BiomeKind.Category.EXOTIC ? 0.35f : 0.65f;
		};
	}

	private static float variedHumidity(BiomeKind kind, Random random) {
		float spread = kind.moisture() == BiomeKind.Moisture.VARIABLE ? 0.32f : 0.10f;
		return Math.clamp(baseHumidity(kind) + (random.nextFloat() - 0.5f) * spread, 0.0f, 1.0f);
	}

	private static WorldgenBlockState defaultFluidFor() {
		return WorldgenBlockState.blockState(vanillaId("air"));
	}

	private static BiomeKind fallbackSurfaceBiome(TerrainSelection terrain, ThemeEnvironment environment) {
		if (terrain.has(TerrainTrait.OCEANIC))
			return environment.frozen() ? BiomeKind.FROZEN_OCEAN : BiomeKind.TEMPERATE_OCEAN;
		if (terrain.has(TerrainTrait.ARCHIPELAGIC)) return BiomeKind.BEACH;
		if (terrain.has(TerrainTrait.DUNED)) return BiomeKind.SAND_DESERT;
		if (terrain.has(TerrainTrait.BASINED)) return BiomeKind.MARSH;
		if (terrain.has(TerrainTrait.RIFTED)) return BiomeKind.STONY_BARRENS;
		if (terrain.shape() == TerrainShape.VOID || terrain.shape() == TerrainShape.FRAGMENTED)
			return BiomeKind.ASTRAL_MEADOW;
		if (terrain.shape() == TerrainShape.FLOATING_ISLANDS) return BiomeKind.MEADOW;
		return environment.frozen() ? BiomeKind.TUNDRA : BiomeKind.PLAINS;
	}

	private static boolean requiresOpenSurfaceBiome(TerrainShape shape) {
		return switch (shape) {
			case SURFACE, CEILING, DUAL_SURFACE, FLOATING_ISLANDS, FRAGMENTED,
			     LAYERED, ISOLATED_LAYERS, COLUMNAR -> true;
			default -> false;
		};
	}

	private static boolean supportsSurfaceCanyons(TerrainShape shape) {
		return switch (shape) {
			case SURFACE, DUAL_SURFACE, LAYERED, ISOLATED_LAYERS, INTERIOR -> true;
			default -> false;
		};
	}

	private static boolean isUndergroundBiome(BiomeKind kind) {
		return kind != null && kind.category() == BiomeKind.Category.CAVE;
	}

	private static boolean doesNotSupportCustomTrees(BiomeKind kind) {
		return switch (kind.category()) {
			case FOREST, GRASSLAND, WETLAND -> kind.barren();
			case CAVE, EXOTIC -> kind != BiomeKind.ROOT_CAVES
					&& kind != BiomeKind.LUSH_CAVES
					&& kind != BiomeKind.ASTRAL_MEADOW;
			default -> true;
		};
	}

	private static boolean isEnclosed(TerrainShape shape) {
		return switch (shape) {
			case CAVERNOUS, INTERIOR, POCKETED, TUBULAR, CELLULAR -> true;
			default -> false;
		};
	}

	private static boolean isSkyborne(TerrainShape shape) {
		return switch (shape) {
			case FLOATING_ISLANDS, FRAGMENTED, COLUMNAR, VOID -> true;
			default -> false;
		};
	}

	private static void addCivilizationHistoryJson(
			RuntimeResourcePack pack,
			String dimensionPath,
			String dimensionName,
			TerrainSelection terrain,
			BiomeTheme theme,
			CivilizationSystem.History history
	) {
		if (history == null) return;

		JsonObject root = new JsonObject();
		root.addProperty("dimension", MOD_ID + ":" + dimensionPath);
		root.addProperty("name", dimensionName);
		root.addProperty("terrain_shape", terrain.shape().name().toLowerCase(Locale.ROOT));
		root.addProperty("biome_theme", theme.id());

		var traits = new com.google.gson.JsonArray();
		terrain.traits().stream()
				.sorted()
				.map(trait -> trait.name().toLowerCase(Locale.ROOT))
				.forEach(traits::add);
		root.add("terrain_traits", traits);

		JsonObject flags = new JsonObject();
		flags.addProperty("dead", history.isDead());
		flags.addProperty("abandoned", history.isAbandoned());
		flags.addProperty("civilized", history.isCivilized());
		root.add("flags", flags);

		root.addProperty("civilization_profile", history.profile().name());
		root.addProperty("home_civilization", history.homeCivilization());
		root.addProperty("home_civilization_tech_level", history.homeCivilizationTechLevel());

		JsonObject influences = new JsonObject();
		for (Map.Entry<String, Double> entry : history.influences().entrySet()) {
			influences.addProperty(entry.getKey(), entry.getValue());
		}
		root.add("influences", influences);

		Identifier id = modId("civilization_history/" + dimensionPath + ".json");
		pack.addResource(PackType.SERVER_DATA, id, root.toString().getBytes(StandardCharsets.UTF_8));
	}

	/**
	 * Temporary boundary adapter for systems that still accept TerrainProfile.
	 */
	private static TerrainProfile legacyProfileFor(TerrainSelection terrain, ThemeEnvironment environment) {
		if (environment.infernal()) return TerrainProfile.INFERNAL;
		if (terrain.shape() == TerrainShape.VOID) return TerrainProfile.VOID;
		if (environment.abyssal()) return TerrainProfile.ABYSSAL;
		if (terrain.shape() == TerrainShape.CAVERNOUS
				|| terrain.shape() == TerrainShape.POCKETED
				|| terrain.shape() == TerrainShape.TUBULAR
				|| terrain.shape() == TerrainShape.CELLULAR) return TerrainProfile.CAVERNS;
		if (terrain.shape() == TerrainShape.FLOATING_ISLANDS) return TerrainProfile.SKYLANDS;
		if (terrain.has(TerrainTrait.OCEANIC)) return TerrainProfile.OCEANIC;
		if (terrain.has(TerrainTrait.ARCHIPELAGIC)) return TerrainProfile.ARCHIPELAGO;
		if (terrain.has(TerrainTrait.MOUNTAINOUS)) return TerrainProfile.MOUNTAINS;
		if (terrain.has(TerrainTrait.HIGHLAND)) return TerrainProfile.HIGHLANDS;
		if (terrain.has(TerrainTrait.DUNED)) return TerrainProfile.DUNES;
		if (terrain.has(TerrainTrait.SPIRED)) return TerrainProfile.SPIRES;
		if (terrain.has(TerrainTrait.CANYONED)) return TerrainProfile.CANYONS;
		if (terrain.has(TerrainTrait.PLATEAUED)) return TerrainProfile.PLATEAUS;
		if (terrain.has(TerrainTrait.BASINED)) return TerrainProfile.BASINS;
		if (terrain.has(TerrainTrait.RIFTED)) return TerrainProfile.RIFTS;
		if (terrain.has(TerrainTrait.CRATERED)) return TerrainProfile.CRATERED;
		if (terrain.has(TerrainTrait.STRATIFIED)) return TerrainProfile.STRATA;
		if (terrain.has(TerrainTrait.WARPED)) return TerrainProfile.CHAOTIC;
		if (terrain.has(TerrainTrait.FLAT)) return TerrainProfile.PLAINS;
		return TerrainProfile.NORMAL;
	}

	private static Random randomFor(long seed, String channel) {
		long value = seed ^ Integer.toUnsignedLong(channel.hashCode()) * 0x9E3779B97F4A7C15L;
		value ^= value >>> 30;
		value *= 0xBF58476D1CE4E5B9L;
		value ^= value >>> 27;
		value *= 0x94D049BB133111EBL;
		value ^= value >>> 31;
		return new Random(value);
	}

	private static String stableToken(long seed) {
		return Long.toUnsignedString(randomFor(seed, "resource_token").nextLong(), 36);
	}

	private static int randomBetween(Random random, int minInclusive, int maxInclusive) {
		if (minInclusive >= maxInclusive) return minInclusive;
		return minInclusive + random.nextInt(maxInclusive - minInclusive + 1);
	}

	private static double pick(Random random, double... values) {
		return values[random.nextInt(values.length)];
	}

	private static String slugify(String raw) {
		if (raw == null || raw.isEmpty()) return "unnamed";
		String lower = raw.toLowerCase(Locale.ROOT).trim();
		StringBuilder builder = new StringBuilder(lower.length());
		boolean lastUnderscore = false;

		for (int index = 0; index < lower.length(); index++) {
			char character = lower.charAt(index);
			boolean letter = character >= 'a' && character <= 'z';
			boolean digit = character >= '0' && character <= '9';
			if (letter || digit) {
				builder.append(character);
				lastUnderscore = false;
			} else if (character == '\'') {
				// possessives collapse instead of splitting: "Vaeldor's" -> "vaeldors"
			} else if (!lastUnderscore && !builder.isEmpty()) {
				builder.append('_');
				lastUnderscore = true;
			}
		}

		if (builder.isEmpty()) return "unnamed";
		if (builder.charAt(builder.length() - 1) == '_') builder.setLength(builder.length() - 1);
		return builder.toString();
	}

	private record NamedId(String name, Identifier id) {
	}

	private record GeneratedBiome(
			Identifier id,
			String name,
			BiomeKind kind,
			float temperature,
			float humidity
	) {
	}

	private record BiomeVisual(String fogColor, String skyColor, String waterColor,
	                           String grassColor, String dryFoliageColor, boolean hasPrecipitation) {
	}

	private record ThemeEnvironment(
			boolean infernal,
			boolean voidLike,
			boolean abyssal,
			boolean aquatic,
			boolean frozen,
			boolean hot,
			boolean luminous
	) {
		static ThemeEnvironment from(BiomeTheme theme) {
			List<BiomeKind> biomes = theme.allBiomes();
			int total = Math.max(1, biomes.size());
			int volcanic = 0;
			int aquatic = 0;
			int frozen = 0;
			int hot = 0;
			boolean voidLike = false;
			boolean abyssal = false;
			boolean luminous = false;

			for (BiomeKind kind : biomes) {
				if (kind.category() == BiomeKind.Category.VOLCANIC) volcanic++;
				if (kind.aquatic()) aquatic++;
				if (kind.temperature() == BiomeKind.Temperature.FROZEN
						|| kind.temperature() == BiomeKind.Temperature.COLD) frozen++;
				if (kind.temperature() == BiomeKind.Temperature.HOT
						|| kind.temperature() == BiomeKind.Temperature.SEARING) hot++;
				voidLike |= kind == BiomeKind.VOID_WASTES
						|| kind == BiomeKind.OBSIDIAN_FIELDS
						|| kind == BiomeKind.CHORUS_WASTES;
				abyssal |= kind == BiomeKind.ABYSSAL_SEA || kind == BiomeKind.BRINE_SEA;
				luminous |= kind == BiomeKind.LUMINOUS_FOREST
						|| kind == BiomeKind.CRYSTAL_GARDEN
						|| kind == BiomeKind.CRYSTAL_CAVES
						|| kind == BiomeKind.GEODE_GARDEN;
			}

			return new ThemeEnvironment(
					volcanic * 2 >= total || biomes.contains(BiomeKind.EMBER_WASTES),
					voidLike,
					abyssal,
					aquatic * 2 >= total,
					frozen * 2 >= total,
					hot * 2 >= total,
					luminous
			);
		}
	}
}
