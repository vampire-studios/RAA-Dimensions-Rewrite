package net.vampirestudios.geogenesis_dimensions;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.mojang.serialization.JsonOps;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.packs.PackType;
import net.minecraft.world.level.Level;
import net.vampirestudios.geogenesis_dimensions.DimensionAtmosphere.BiomeVisual;
import net.vampirestudios.geogenesis_dimensions.api.GeneratedDimensionCatalog;
import net.vampirestudios.geogenesis_dimensions.api.GeneratedDimensionMetadata;
import net.vampirestudios.geogenesis_dimensions.environment.DimensionEnvironment;
import net.vampirestudios.geogenesis_dimensions.feature.BackroomsFixturesFeature;
import net.vampirestudios.geogenesis_dimensions.structure.DimensionLootTables;
import net.vampirestudios.geogenesis_dimensions.structure.LandmarkStructures;
import net.vampirestudios.geogenesis_dimensions.structure.jigsaw.JigsawStructures;
import net.vampirestudios.geogenesis_dimensions.material.MaterialAllocator;
import net.vampirestudios.geogenesis_dimensions.material.MaterialAssignment;
import net.vampirestudios.geogenesis_dimensions.material.OKLCh;
import net.vampirestudios.packwright.api.RuntimeResourcePack;
import net.vampirestudios.packwright.assets.lang.Lang;
import net.vampirestudios.packwright.assets.timeline.Timeline;
import net.vampirestudios.packwright.data.tags.Tag;
import net.vampirestudios.packwright.data.worldgen.AttributeValue;
import net.vampirestudios.packwright.data.worldgen.EnvironmentAttributes;
import net.vampirestudios.packwright.data.worldgen.WorldgenBlockState;
import net.vampirestudios.packwright.data.worldgen.biome.Biome;
import net.vampirestudios.packwright.data.worldgen.dimension.Dimension;
import net.vampirestudios.packwright.data.worldgen.dimension.Parameter;
import net.vampirestudios.packwright.data.worldgen.dimension.Parameters;
import net.vampirestudios.packwright.data.worldgen.dimension.biomeSources.MultiNoise;

import java.nio.charset.StandardCharsets;
import java.util.*;

import static net.vampirestudios.geogenesis_dimensions.DimensionAtmosphere.blendHex;
import static net.vampirestudios.geogenesis_dimensions.DimensionAtmosphere.fogDistanceFor;
import static net.vampirestudios.geogenesis_dimensions.DimensionAtmosphere.generateDimensionTypeJson;
import static net.vampirestudios.geogenesis_dimensions.DimensionAtmosphere.hex;
import static net.vampirestudios.geogenesis_dimensions.DimensionAtmosphere.registerDimensionTimeline;
import static net.vampirestudios.geogenesis_dimensions.DimensionAtmosphere.signed;
import static net.vampirestudios.geogenesis_dimensions.DimensionAtmosphere.visualFor;
import static net.vampirestudios.geogenesis_dimensions.DimensionAtmosphere.waterFogDistanceFor;
import static net.vampirestudios.geogenesis_dimensions.GeogenesisDimensions.MOD_ID;
import static net.vampirestudios.geogenesis_dimensions.GeogenesisDimensions.modId;
import static net.vampirestudios.geogenesis_dimensions.SeedMixer.channelRandom;
import static net.vampirestudios.geogenesis_dimensions.WorldgenMath.randomBetween;
import static net.vampirestudios.packwright.util.ResourceHelpers.vanillaId;

/**
 * Builds one deterministic runtime-generated dimension with:
 * <ul>
 *     <li>Ecologically structured, deduplicated biome rosters matched to the dimension's
 *     {@link TerrainSelection} and {@link BiomeTheme} (including dedicated ocean, coast,
 *     river, alpine peak, subterranean cave, and multi-deck niches).</li>
 *     <li>Terrain-synced {@link MultiNoise} climate partitioning inside {@code [-1.0, 1.0]}
 *     so every generated biome actually appears in its intended geological niche.</li>
 *     <li>Rich, globally-ordered Minecraft 26.4 biome features, custom dimension tree
 *     guilds, custom material landmarks, full ecological mob spawns, perceptual OKLCh
 *     color harmony, and bespoke per-dimension sky/day-night {@link Timeline}s.</li>
 * </ul>
 */
public final class SeededWorldgenBuilder {

	private static final int MAX_NAME_REROLLS = 128;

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

	public record GeneratedDimension(
			ResourceKey<Level> key,
			String displayName,
			WorldArchetype archetype,
			GeneratedDimensionMetadata metadata
	) {}

	public static ResourceKey<Level> buildForSeed(
			RuntimeResourcePack dataPack,
			RuntimeResourcePack assetPack,
			long seed,
			TerrainSelection requestedTerrain,
			CivilizationSystem.History civilizationHistory,
			Map<Identifier, JsonElement> pendingDimensions,
			Lang clientLangEntries
	) {
		return buildDimensionForSeed(dataPack, assetPack, seed, requestedTerrain, civilizationHistory, pendingDimensions, clientLangEntries, 0, 1).key();
	}

	public static GeneratedDimension buildDimensionForSeed(
			RuntimeResourcePack dataPack,
			RuntimeResourcePack assetPack,
			long seed,
			TerrainSelection requestedTerrain,
			CivilizationSystem.History civilizationHistory,
			Map<Identifier, JsonElement> pendingDimensions,
			Lang clientLangEntries
	) {
		return buildDimensionForSeed(dataPack, assetPack, seed, requestedTerrain, civilizationHistory, pendingDimensions, clientLangEntries, 0, 1);
	}

	public static GeneratedDimension buildDimensionForSeed(
			RuntimeResourcePack dataPack,
			RuntimeResourcePack assetPack,
			long seed,
			TerrainSelection requestedTerrain,
			CivilizationSystem.History civilizationHistory,
			Map<Identifier, JsonElement> pendingDimensions,
			Lang clientLangEntries,
			int portalIndex,
			int totalDimensions
	) {
		Objects.requireNonNull(dataPack, "dataPack");
		Objects.requireNonNull(assetPack, "assetPack");
		Objects.requireNonNull(pendingDimensions, "pendingDimensions");
		Objects.requireNonNull(clientLangEntries, "clientLangEntries");

		GeogenesisDimensionsConfig config = GeogenesisDimensionsConfig.active();
		TerrainSelection terrain = requestedTerrain != null
				? requestedTerrain
				: TerrainSelector.select(channelRandom(seed, "terrain"));
		BiomeTheme biomeTheme = BiomeThemeCatalog.themeFor(
				terrain.shape(),
				terrain.traits(),
				channelRandom(seed, "theme")
		);
		ThemeEnvironment environment = ThemeEnvironment.from(biomeTheme);

		MaterialAssignment materials = MaterialAllocator.allocate(
				assetPack,
				dataPack,
				channelRandom(seed, "materials"),
				clientLangEntries
		);

		String featureSuffix = "dimension_" + stableToken(seed);
		DimensionFeatures.DimensionFeatureSuite featureSuite = DimensionFeatures.registerSuite(
				dataPack,
				featureSuffix,
				terrain.shape(),
				materials
		);
		DimensionOres.MineralProfile mineralProfile = DimensionOres.registerProfile(
				dataPack,
				featureSuffix,
				terrain.shape(),
				favouredMinerals(terrain, environment),
				channelRandom(seed, "ores")
		);
		Identifier[] oreFeatureIds = mineralProfile.placedFeatureIds();

		GeogenesisDimensionsConfig.TreeSettings treeSettings = config.treeSettings();
		GeogenesisDimensionsConfig.StructureSettings structureSettings = config.structureSettings();
		GeogenesisDimensionsConfig.VisualSettings visualSettings = config.visualSettings();

		Random biomeSelectionRandom = channelRandom(seed, "biome_selection");
		Random biomeNameRandom = channelRandom(seed, "biome_names");
		int targetBiomeCount = randomBetween(
				biomeSelectionRandom,
				config.biomeCountMin(),
				config.biomeCountMax()
		);

		List<BiomeSlot> roster = planBiomeRoster(targetBiomeCount, terrain, biomeTheme, environment, biomeSelectionRandom);

		List<GeneratedBiome> generatedBiomes = new ArrayList<>(roster.size());
		Map<Identifier, String> biomeIdToName = new LinkedHashMap<>();
		Map<Identifier, BiomeKind> biomeIdToKind = new LinkedHashMap<>();
		SurfaceRuleGenerator.MegastructureLayout megaLayout = terrain.shape() == TerrainShape.MEGASTRUCTURE
				? SurfaceRuleGenerator.MegastructureLayout.forDimension(seed, biomeTheme)
				: SurfaceRuleGenerator.MegastructureLayout.STANDARD;
		List<BackroomsFixturesFeature.ZoneEntry> builtZones = new ArrayList<>();

		for (int index = 0; index < roster.size(); index++) {
			BiomeSlot slot = roster.get(index);
			GeneratedBiome biome = createBiome(
					dataPack,
					seed,
					index,
					slot,
					terrain,
					biomeTheme,
					builtZones,
					biomeNameRandom,
					biomeIdToName,
					featureSuite,
					oreFeatureIds,
					treeSettings,
					visualSettings
			);
			generatedBiomes.add(biome);
			biomeIdToName.put(biome.id(), biome.name());
			biomeIdToKind.put(biome.id(), biome.kind());
		}
		if (!builtZones.isEmpty()) {
			registerBuiltZoneFixtures(dataPack, seed, builtZones, megaLayout);
		}

		float averageTemperature = (float) generatedBiomes.stream()
				.mapToDouble(GeneratedBiome::temperature)
				.average()
				.orElse(0.7);

		NamedId dimensionName = uniqueDimensionName(
				channelRandom(seed, "dimension_name"),
				terrain,
				biomeTheme,
				averageTemperature,
				civilizationHistory,
				pendingDimensions
		);
		String dimensionPath = dimensionName.id().getPath();
		Identifier dimensionId = dimensionName.id();
		Identifier dimensionTypeId = modId(dimensionPath + "_type");

		Identifier customTimelineId = registerDimensionTimeline(
				dataPack,
				dimensionPath,
				terrain,
				biomeTheme,
				environment,
				channelRandom(seed, "timeline")
		);

		dataPack.addDimensionType(
				dimensionTypeId,
				generateDimensionTypeJson(terrain, biomeTheme, environment, averageTemperature, customTimelineId, seed)
		);

		WorldgenBlockState defaultFluid = defaultFluidFor(terrain, environment);

		Identifier noiseSettingsRef = SurfaceRuleGenerator.registerNoiseSettings(
				dataPack,
				dimensionPath,
				terrain.shape(),
				terrain.traits(),
				biomeIdToName,
				biomeIdToKind,
				materials,
				defaultFluid,
				megaLayout,
				terrain.shape() == TerrainShape.MEGASTRUCTURE
						? climateBoxesOf(generatedBiomes, BiomeKind.PARKING_LEVEL)
						: List.of(),
				channelRandom(seed, "noise_settings")
		);

		pendingDimensions.put(
				dimensionId,
				generateDimensionJson(dimensionTypeId, generatedBiomes, terrain, noiseSettingsRef)
		);

		if (structureSettings.themedRuinsEnabled()) {
			StructureGenerator.addStructureForDimension(
					dataPack,
					terrain,
					environment,
					biomeTheme,
					dimensionPath,
					biomeIdToName.keySet(),
					channelRandom(seed, "themed_structures"),
					civilizationHistory
			);
		}

		WorldArchetype archetype = WorldArchetype.classify(terrain.shape(), terrain.traits(), biomeTheme);
		DimensionEnvironment.Effects envEffects = environmentEffectsFor(
				terrain, biomeTheme, environment, civilizationHistory, config.environmentSettings(),
				channelRandom(seed, "environment_effects")
		);

		// Emit per-dimension biome tag for companion mods (e.g. RAA-Materials per-dimension ores)
		Identifier dimBiomeTag = GeneratedDimensionCatalog.dimensionBiomeTag(dimensionPath);
		Tag biomeTagEntries = Tag.tag();
		biomeIdToName.keySet().forEach(biomeTagEntries::add);
		dataPack.addTag(modId("worldgen/biome/" + dimBiomeTag.getPath()), biomeTagEntries);

		// Per-dimension custom loot tables: lore books, explorer maps, hazard survival caches, relay keys
		String mineralSignature = mineralProfile.veinModifier() != DimensionOres.VeinModifier.STANDARD
				? mineralProfile.veinModifier().displayName()
				: null;
		DimensionLootTables.TableSet lootTables = DimensionLootTables.registerForDimension(
				dataPack,
				dimensionPath,
				dimensionName.name(),
				archetype,
				terrain,
				envEffects,
				civilizationHistory,
				portalIndex,
				totalDimensions,
				mineralSignature
		);

		List<Identifier> caveBiomeIds = biomeIdToKind.entrySet().stream()
				.filter(entry -> entry.getValue().category() == BiomeKind.Category.CAVE)
				.map(Map.Entry::getKey)
				.toList();
		List<Identifier> oceanBiomeIds = biomeIdToKind.entrySet().stream()
				.filter(entry -> entry.getValue().category() == BiomeKind.Category.OCEAN)
				.map(Map.Entry::getKey)
				.toList();

		if (structureSettings.materialCairnsEnabled()) {
			LandmarkStructures.registerForDimension(
					dataPack,
					dimensionPath,
					biomeIdToName.keySet(),
					channelRandom(seed, "material_cairns"),
					materials,
					lootTables
			);

			LandmarkStructures.registerForTopology(
					dataPack,
					dimensionPath,
					biomeIdToName.keySet(),
					caveBiomeIds,
					terrain,
					channelRandom(seed, "topology_structures"),
					materials,
					lootTables,
					megaLayout
			);

			LandmarkStructures.registerForBiomeNiches(
					dataPack,
					dimensionPath,
					biomeIdToKind,
					terrain,
					civilizationHistory,
					channelRandom(seed, "niche_structures"),
					materials,
					lootTables
			);

			if (totalDimensions > 1 || (civilizationHistory != null && civilizationHistory.hasCivilizationInfluence())) {
				LandmarkStructures.registerPortalRelay(
						dataPack,
						dimensionPath,
						biomeIdToName.keySet(),
						channelRandom(seed, "portal_relay"),
						materials,
						lootTables
				);
			}

			registerCivilizationStructures(
					dataPack,
					seed,
					dimensionPath,
					biomeIdToName.keySet(),
					civilizationHistory,
					materials,
					lootTables
			);
		}

		if (structureSettings.jigsawStructuresEnabled()) {
			JigsawStructures.registerForDimension(
					dataPack,
					dimensionPath,
					biomeIdToName.keySet(),
					oceanBiomeIds,
					channelRandom(seed, "jigsaw_structures"),
					materials,
					lootTables,
					terrain,
					civilizationHistory,
					megaLayout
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
		DimensionEnvironment.register(dimensionKey, envEffects);

		List<Identifier> stoneBlockIds = new ArrayList<>();
		for (int idx : materials.stoneIndices()) stoneBlockIds.add(MaterialAllocator.stoneBlockId(idx));
		List<Identifier> woodLogIds = new ArrayList<>();
		for (int idx : materials.woodIndices()) woodLogIds.add(MaterialAllocator.logBlockId(idx));

		GeneratedDimensionMetadata metadata = new GeneratedDimensionMetadata(
				dimensionKey,
				dimensionPath,
				dimensionName.name(),
				portalIndex,
				dimBiomeTag,
				List.copyOf(biomeIdToName.keySet()),
				archetype,
				terrain.shape(),
				terrain.traits(),
				envEffects,
				civilizationHistory,
				MaterialAllocator.stoneBlockId(materials.primaryStone()),
				MaterialAllocator.stoneBlockId(materials.deepStone()),
				stoneBlockIds,
				woodLogIds
		);
		return new GeneratedDimension(dimensionKey, dimensionName.name(), archetype, metadata);
	}

	/**
	 * Gravity, atmosphere hazards, and lucid resonance for a dimension. Moons and planetoid fields
	 * always have low gravity; dense/tectonic worlds occasionally have high gravity; corrupted
	 * worlds carry miasma; lucid worlds grant subtle lucid resonance.
	 */
	private static DimensionEnvironment.Effects environmentEffectsFor(
			TerrainSelection terrain,
			BiomeTheme theme,
			ThemeEnvironment environment,
			CivilizationSystem.History history,
			GeogenesisDimensionsConfig.EnvironmentSettings settings,
			Random random
	) {
		double gravity = switch (terrain.shape()) {
			case LUNAR -> 0.30 + random.nextDouble() * 0.15;
			case PLANETOIDS -> 0.45 + random.nextDouble() * 0.15;
			default -> {
				boolean heavyCandidate = terrain.has(TerrainTrait.DENSE)
						|| terrain.shape() == TerrainShape.COLUMNAR
						|| (history != null && history.isTectonic());
				yield (heavyCandidate && random.nextFloat() < 0.20f)
						? 1.32 + random.nextDouble() * 0.20
						: 1.0;
			}
		};

		DimensionEnvironment.Hazard hazard = DimensionEnvironment.Hazard.NONE;
		float roll = random.nextFloat();
		if (settings.hazardsEnabled() && roll < settings.hazardChance()) {
			boolean wetland = theme.allBiomes().stream().anyMatch(kind -> kind.category() == BiomeKind.Category.WETLAND);
			boolean fungal = theme.allBiomes().stream().anyMatch(kind ->
					kind == BiomeKind.FUNGAL_FOREST || kind == BiomeKind.FUNGAL_CAVES)
					|| theme.id().contains("spore") || theme.id().contains("fung");
			boolean sulfurous = theme.id().contains("sulfur") || theme.id().contains("brimstone");
			boolean dead = history != null && history.isDead();
			boolean corrupted = history != null && history.isCorrupted();
			boolean thinAirWorld = terrain.shape() == TerrainShape.LUNAR
					|| terrain.shape() == TerrainShape.PLANETOIDS
					|| terrain.shape() == TerrainShape.VOID;
			boolean deepWaterWorld = terrain.shape() == TerrainShape.SUBMERGED || environment.abyssal();

			if (corrupted) {
				hazard = DimensionEnvironment.Hazard.MIASMA;
			} else if (deepWaterWorld) {
				hazard = DimensionEnvironment.Hazard.PRESSURE;
			} else if (thinAirWorld) {
				hazard = DimensionEnvironment.Hazard.THIN_AIR;
			} else if (environment.infernal() || environment.hot()) {
				hazard = DimensionEnvironment.Hazard.SCORCHING;
			} else if (environment.frozen() || terrain.shape() == TerrainShape.GLACIAL) {
				hazard = DimensionEnvironment.Hazard.FREEZING;
			} else if (fungal) {
				hazard = DimensionEnvironment.Hazard.SPORE_BLIGHT;
			} else if (wetland || sulfurous || dead) {
				hazard = DimensionEnvironment.Hazard.TOXIC;
			}
		}

		DimensionEnvironment.Boon boon = DimensionEnvironment.Boon.NONE;
		float boonRoll = random.nextFloat();
		if (settings.boonsEnabled()) {
			if (history != null && history.isLucid()) {
				boon = DimensionEnvironment.Boon.LUCID;
			} else if (hazard == DimensionEnvironment.Hazard.NONE && boonRoll < settings.boonChance()) {
				boolean crystalline = environment.luminous()
						|| terrain.shape() == TerrainShape.MIRROR
						|| theme.allBiomes().stream().anyMatch(kind ->
								kind == BiomeKind.CRYSTAL_GARDEN
										|| kind == BiomeKind.CRYSTAL_CAVES
										|| kind == BiomeKind.GEODE_GARDEN);
				boolean skyWorld = isSkyborne(terrain.shape()) || terrain.shape() == TerrainShape.CLOUD_SEA;
				boolean lushWorld = terrain.shape() == TerrainShape.MEGAFLORA
						|| (history != null && history.isLush())
						|| theme.allBiomes().stream().anyMatch(kind ->
								kind == BiomeKind.BLOSSOM_FOREST
										|| kind == BiomeKind.RAINFOREST
										|| kind == BiomeKind.LUSH_CAVES);
				boolean waterWorld = terrain.shape() == TerrainShape.SUBMERGED || environment.aquatic();

				if (waterWorld) {
					boon = DimensionEnvironment.Boon.TIDAL_GRACE;
				} else if (skyWorld) {
					boon = DimensionEnvironment.Boon.AETHERIAL;
				} else if (crystalline) {
					boon = DimensionEnvironment.Boon.CRYSTAL_CLARITY;
				} else if (lushWorld) {
					boon = DimensionEnvironment.Boon.VITALITY;
				} else {
					boon = DimensionEnvironment.Boon.LUCID;
				}
			}
		}

		boolean gravityAllowed = (gravity < 1.0 && settings.lowGravityEnabled())
				|| (gravity > 1.0 && settings.highGravityEnabled());
		return new DimensionEnvironment.Effects(gravityAllowed ? gravity : 1.0, hazard, boon);
	}

	// ---------------------------------------------------------------------
	// Ecological Biome Roster Planner (deduplicated, terrain-aware niches)
	// ---------------------------------------------------------------------

	private static List<BiomeSlot> planBiomeRoster(
			int targetCount,
			TerrainSelection terrain,
			BiomeTheme theme,
			ThemeEnvironment env,
			Random random
	) {
		int count = Math.max(1, targetCount);
		TerrainShape shape = terrain.shape();
		List<BiomeSlot> slots = new ArrayList<>(count);
		Set<BiomeKind> used = EnumSet.noneOf(BiomeKind.class);

		List<BiomeKind> corePool = new ArrayList<>(theme.coreBiomes());
		List<BiomeKind> accentPool = new ArrayList<>(theme.accentBiomes());
		Collections.shuffle(corePool, random);
		Collections.shuffle(accentPool, random);

		boolean hasFluid = SurfaceRuleGenerator.holdsFluid(shape) && !env.voidLike();
		boolean multiDeck = (shape == TerrainShape.LAYERED || shape == TerrainShape.ISOLATED_LAYERS);
		boolean dualDeck = (shape == TerrainShape.DUAL_SURFACE);

		// 1. Always guarantee primary open-surface core biome(s) first
		for (BiomeKind k : corePool) {
			if (slots.size() >= count) break;
			if (!isUndergroundBiome(k) || !requiresOpenSurfaceBiome(shape)) {
				BiomeRole role = roleForKind(k, shape, true);
				slots.add(new BiomeSlot(k, role, assignBand(slots.size(), multiDeck, dualDeck)));
				used.add(k);
				if (slots.size() >= Math.max(1, count - 3)) break;
			}
		}

		// 2. Ensure terrain-matched niches when room allows (count >= 4)
		if (count >= 4 && hasOverworldWaters(shape) && hasFluid) {
			// Ocean niche if oceanic/archipelagic/continental
			boolean hasOcean = slots.stream().anyMatch(s -> s.role == BiomeRole.OCEAN);
			if (!hasOcean && (terrain.has(TerrainTrait.OCEANIC) || terrain.has(TerrainTrait.ARCHIPELAGIC)
					|| (terrain.has(TerrainTrait.CONTINENTAL) && random.nextFloat() < 0.72f))) {
				BiomeKind ocean = pickThemedOcean(theme, env, random);
				if (slots.size() < count) {
					slots.add(new BiomeSlot(ocean, BiomeRole.OCEAN, VerticalBand.SURFACE));
					used.add(ocean);
				}
			}
			// Coast / beach niche when an ocean is present
			boolean nowHasOcean = slots.stream().anyMatch(s -> s.role == BiomeRole.OCEAN);
			boolean hasCoast = slots.stream().anyMatch(s -> s.role == BiomeRole.COAST);
			if (nowHasOcean && !hasCoast && slots.size() < count && random.nextFloat() < 0.75f) {
				BiomeKind coast = pickThemedCoast(theme, env, terrain, random);
				slots.add(new BiomeSlot(coast, BiomeRole.COAST, VerticalBand.SURFACE));
				used.add(coast);
			}
			// River valley niche for continental/rolling/basined worlds
			boolean hasRiver = slots.stream().anyMatch(s -> s.role == BiomeRole.RIVER);
			if (!hasRiver && slots.size() < count && !env.infernal() && !terrain.has(TerrainTrait.OCEANIC)
					&& random.nextFloat() < 0.55f) {
				BiomeKind river = env.infernal() ? BiomeKind.LAVA_DELTAS : BiomeKind.RIVER;
				slots.add(new BiomeSlot(river, BiomeRole.RIVER, VerticalBand.SURFACE));
				used.add(river);
			}
		}

		// 3. Highland / Peak niche for dramatic vertical relief
		if (count >= 4 && (terrain.has(TerrainTrait.MOUNTAINOUS) || terrain.has(TerrainTrait.HIGHLAND)
				|| terrain.has(TerrainTrait.SPIRED) || terrain.has(TerrainTrait.CLIFFED))) {
			boolean hasPeak = slots.stream().anyMatch(s -> s.role == BiomeRole.PEAK);
			if (!hasPeak && slots.size() < count) {
				BiomeKind peak = pickThemedPeak(theme, env, random);
				slots.add(new BiomeSlot(peak, BiomeRole.PEAK, VerticalBand.SURFACE));
				used.add(peak);
			}
		}

		// 4. Dedicated subterranean cave biome(s) for worlds with real underground volume!
		if (count >= 4 && (shape == TerrainShape.SURFACE || shape == TerrainShape.DUAL_SURFACE || shape == TerrainShape.LAYERED
				|| hasDeepUnderground(shape))) {
			boolean hasCave = slots.stream().anyMatch(s -> s.role == BiomeRole.CAVE);
			if (!hasCave && slots.size() < count) {
				BiomeKind cave = pickThemedCave(theme, env, random);
				slots.add(new BiomeSlot(cave, BiomeRole.CAVE, VerticalBand.UNDERGROUND));
				used.add(cave);
			}
			if (count >= 8 && slots.size() < count && random.nextFloat() < 0.65f) {
				BiomeKind secondCave = pickThemedCave(theme, env, random);
				if (secondCave != slots.get(slots.size() - 1).kind) {
					slots.add(new BiomeSlot(secondCave, BiomeRole.CAVE, VerticalBand.UNDERGROUND));
					used.add(secondCave);
				}
			}
		}

		// 5. Fill remaining slots with unused core & accent biomes first (no duplicate spam!)
		for (BiomeKind k : accentPool) {
			if (slots.size() >= count) break;
			if (!used.contains(k)) {
				BiomeRole role = roleForKind(k, shape, false);
				slots.add(new BiomeSlot(k, role, assignBand(slots.size(), multiDeck, dualDeck)));
				used.add(k);
			}
		}
		for (BiomeKind k : corePool) {
			if (slots.size() >= count) break;
			if (!used.contains(k)) {
				BiomeRole role = roleForKind(k, shape, true);
				slots.add(new BiomeSlot(k, role, assignBand(slots.size(), multiDeck, dualDeck)));
				used.add(k);
			}
		}

		// 6. If targetCount exceeds unique biomes in the theme, add ecological variants
		while (slots.size() < count) {
			BiomeKind k = theme.pickBiome(random, slots.size());
			BiomeRole role = roleForKind(k, shape, false);
			slots.add(new BiomeSlot(k, role, assignBand(slots.size(), multiDeck, dualDeck)));
		}

		// Safety guarantee: open-surface dimensions always have at least one non-cave biome
		if (requiresOpenSurfaceBiome(shape) && slots.stream().noneMatch(s -> s.role != BiomeRole.CAVE)) {
			BiomeKind fallback = fallbackSurfaceBiome(terrain, env);
			slots.set(0, new BiomeSlot(fallback, BiomeRole.CORE_LAND, VerticalBand.SURFACE));
		}

		return slots;
	}

	private static VerticalBand assignBand(int slotIndex, boolean multiDeck, boolean dualDeck) {
		if (multiDeck) {
			return switch (slotIndex % 3) {
				case 0 -> VerticalBand.MIDDLE_DECK;
				case 1 -> VerticalBand.UPPER_DECK;
				default -> VerticalBand.LOWER_DECK;
			};
		}
		if (dualDeck) {
			return (slotIndex % 2 == 0) ? VerticalBand.LOWER_DECK : VerticalBand.UPPER_DECK;
		}
		return VerticalBand.SURFACE;
	}

	private static BiomeRole roleForKind(BiomeKind kind, TerrainShape shape, boolean isCore) {
		if (kind.category() == BiomeKind.Category.CAVE) {
			return isEnclosed(shape) ? BiomeRole.CORE_LAND : BiomeRole.CAVE;
		}
		if (kind.category() == BiomeKind.Category.OCEAN) return BiomeRole.OCEAN;
		if (kind.category() == BiomeKind.Category.COAST) return BiomeRole.COAST;
		if (kind.category() == BiomeKind.Category.FRESHWATER) return BiomeRole.RIVER;
		if (kind == BiomeKind.ALPINE || kind == BiomeKind.VOLCANIC_HIGHLANDS || kind == BiomeKind.STONY_BARRENS) {
			return isCore ? BiomeRole.CORE_LAND : BiomeRole.PEAK;
		}
		return isCore ? BiomeRole.CORE_LAND : BiomeRole.ACCENT_LAND;
	}

	private static BiomeKind pickThemedOcean(BiomeTheme theme, ThemeEnvironment env, Random random) {
		for (BiomeKind k : theme.allBiomes()) {
			if (k.category() == BiomeKind.Category.OCEAN) return k;
		}
		if (env.frozen()) return BiomeKind.FROZEN_OCEAN;
		if (env.infernal()) return BiomeKind.BRINE_SEA;
		if (env.abyssal() || env.voidLike()) return BiomeKind.ABYSSAL_SEA;
		if (env.hot()) return random.nextBoolean() ? BiomeKind.TROPICAL_OCEAN : BiomeKind.REEF;
		return random.nextBoolean() ? BiomeKind.TEMPERATE_OCEAN : BiomeKind.KELP_SEA;
	}

	private static BiomeKind pickThemedCoast(BiomeTheme theme, ThemeEnvironment env, TerrainSelection terrain, Random random) {
		for (BiomeKind k : theme.allBiomes()) {
			if (k.category() == BiomeKind.Category.COAST) return k;
		}
		if (terrain.has(TerrainTrait.CLIFFED) || env.frozen() || env.infernal()) return BiomeKind.ROCKY_COAST;
		if (terrain.has(TerrainTrait.DUNED) || env.hot()) return BiomeKind.DUNE_COAST;
		return random.nextFloat() < 0.65f ? BiomeKind.BEACH : BiomeKind.ROCKY_COAST;
	}

	private static BiomeKind pickThemedPeak(BiomeTheme theme, ThemeEnvironment env, Random random) {
		for (BiomeKind k : theme.allBiomes()) {
			if (k == BiomeKind.ALPINE || k == BiomeKind.VOLCANIC_HIGHLANDS || k == BiomeKind.STONY_BARRENS) return k;
		}
		if (env.infernal()) return BiomeKind.VOLCANIC_HIGHLANDS;
		if (env.frozen()) return BiomeKind.ALPINE;
		return random.nextBoolean() ? BiomeKind.ALPINE : BiomeKind.STONY_BARRENS;
	}

	private static BiomeKind pickThemedCave(BiomeTheme theme, ThemeEnvironment env, Random random) {
		List<BiomeKind> themedCaves = theme.allBiomes().stream()
				.filter(k -> k.category() == BiomeKind.Category.CAVE)
				.toList();
		if (!themedCaves.isEmpty()) {
			return themedCaves.get(random.nextInt(themedCaves.size()));
		}
		if (env.infernal()) return BiomeKind.DRIPSTONE_CAVES;
		if (env.voidLike() || env.abyssal()) return random.nextBoolean() ? BiomeKind.SHADOW_CAVES : BiomeKind.CRYSTAL_CAVES;
		if (env.luminous()) return random.nextBoolean() ? BiomeKind.GEODE_GARDEN : BiomeKind.LUSH_CAVES;
		BiomeKind[] general = {
				BiomeKind.LUSH_CAVES, BiomeKind.DRIPSTONE_CAVES, BiomeKind.CRYSTAL_CAVES,
				BiomeKind.GEODE_GARDEN, BiomeKind.FUNGAL_CAVES, BiomeKind.ROOT_CAVES, BiomeKind.SHADOW_CAVES
		};
		return general[random.nextInt(general.length)];
	}

	// ---------------------------------------------------------------------
	// Terrain-Synced MultiNoise Climate Distribution
	// ---------------------------------------------------------------------

	private static JsonElement generateDimensionJson(
			Identifier dimensionTypeId,
			List<GeneratedBiome> biomes,
			TerrainSelection terrain,
			Identifier noiseSettingsRef
	) {
		MultiNoise.Builder biomeSource = new MultiNoise.Builder();
		TerrainShape shape = terrain.shape();
		boolean multiDeck = (shape == TerrainShape.LAYERED || shape == TerrainShape.ISOLATED_LAYERS);
		boolean dualDeck = (shape == TerrainShape.DUAL_SURFACE);

		// Group biomes by ecological role so every niche sits cleanly in its matching terrain zone
		// with mathematically disjoint 6D MultiNoise parameter boxes (required by MC 26.4 Climate.ParameterList.validate).
		List<GeneratedBiome> caves = new ArrayList<>();
		List<GeneratedBiome> oceans = new ArrayList<>();
		List<GeneratedBiome> coasts = new ArrayList<>();
		List<GeneratedBiome> rivers = new ArrayList<>();
		List<GeneratedBiome> peaks = new ArrayList<>();
		List<GeneratedBiome> land = new ArrayList<>();

		for (GeneratedBiome b : biomes) {
			switch (b.role()) {
				case CAVE -> caves.add(b);
				case OCEAN -> oceans.add(b);
				case COAST -> coasts.add(b);
				case RIVER -> rivers.add(b);
				case PEAK -> peaks.add(b);
				case CORE_LAND, ACCENT_LAND -> land.add(b);
			}
		}

		// Multi-deck / dual-deck worlds partition the full depth axis across vertical decks,
		// so fold caves into the lower deck and keep surface features on the upper deck to prevent depth overlap.
		if (multiDeck || dualDeck) {
			for (GeneratedBiome c : caves) {
				land.add(new GeneratedBiome(c.id(), c.name(), c.kind(), BiomeRole.CORE_LAND, VerticalBand.LOWER_DECK, c.temperature(), c.humidity()));
			}
			caves.clear();
		}

		// If a dimension only has ocean/coast/peak biomes without land, fold them into land
		if (land.isEmpty()) {
			land.addAll(peaks);
			peaks.clear();
		}
		if (land.isEmpty()) {
			land.addAll(oceans);
			oceans.clear();
		}
		if (land.isEmpty()) {
			land.addAll(biomes);
			caves.clear();
			coasts.clear();
			rivers.clear();
		}

		// Depth ranges: surface groups strictly stay <= 0.28 when caves exist (caves occupy [0.28, 1.45]).
		Parameter surfaceDepth = (multiDeck || dualDeck)
				? depthForBand(VerticalBand.UPPER_DECK, dualDeck)
				: (!caves.isEmpty() ? Parameter.span(-1.35f, 0.28f) : surfaceDepthFor(shape));

		// Continentalness ranges (strictly non-overlapping):
		//   oceans: [-1.20, -0.24]
		//   coasts: [-0.24, -0.06] (or [-1.20, -0.06] if no oceans)
		//   land / peaks / rivers: starts where coasts/oceans end -> 1.20
		float landContMin = !coasts.isEmpty() ? -0.06f : (!oceans.isEmpty() ? -0.24f : -1.20f);
		Parameter landCont = Parameter.span(landContMin, 1.20f);
		Parameter landErosion = peaks.isEmpty()
				? Parameter.span(-1.10f, 1.10f)
				: Parameter.span(-0.22f, 1.10f);

		// 1. Land biomes: partition (temperature, humidity) across [-1, 1] x [-1, 1].
		//    When rivers exist on the surface deck, split land's weirdness around the river trough [-0.075, 0.075].
		if (multiDeck || dualDeck) {
			Map<VerticalBand, List<GeneratedBiome>> byBand = new EnumMap<>(VerticalBand.class);
			for (GeneratedBiome b : land) {
				VerticalBand band = switch (b.band()) {
					case LOWER_DECK, UNDERGROUND -> VerticalBand.LOWER_DECK;
					case MIDDLE_DECK -> dualDeck ? VerticalBand.LOWER_DECK : VerticalBand.MIDDLE_DECK;
					case UPPER_DECK, SURFACE -> VerticalBand.UPPER_DECK;
				};
				byBand.computeIfAbsent(band, ignored -> new ArrayList<>()).add(b);
			}
			for (Map.Entry<VerticalBand, List<GeneratedBiome>> entry : byBand.entrySet()) {
				VerticalBand band = entry.getKey();
				Parameter bandDepth = depthForBand(band, dualDeck);
				if (band == VerticalBand.UPPER_DECK) {
					addLandWithOptionalRiverSplit(biomeSource, entry.getValue(), landCont, landErosion, bandDepth, !rivers.isEmpty());
				} else {
					addClimatePartitioned(
							biomeSource, entry.getValue(),
							Parameter.span(-1.20f, 1.20f),
							Parameter.span(-1.10f, 1.10f),
							bandDepth,
							Parameter.span(-1.10f, 1.10f)
					);
				}
			}
		} else {
			addLandWithOptionalRiverSplit(biomeSource, land, landCont, landErosion, surfaceDepth, !rivers.isEmpty());
		}

		// 2. Alpine / Mountain Peak biomes: low erosion [-1.15, -0.22] + inland continentalness -> mountain crests!
		if (!peaks.isEmpty()) {
			addClimatePartitioned(
					biomeSource, peaks,
					landCont,
					Parameter.span(-1.15f, -0.22f),
					surfaceDepth,
					Parameter.span(-1.10f, 1.10f)
			);
		}

		// 3. Oceans: low continentalness [-1.20, -0.24] -> actual sea basins!
		if (!oceans.isEmpty()) {
			addClimatePartitioned(
					biomeSource, oceans,
					Parameter.span(-1.20f, -0.24f),
					Parameter.span(-1.10f, 1.10f),
					surfaceDepth,
					Parameter.span(-1.10f, 1.10f)
			);
		}

		// 4. Coasts & beaches: continentalness transition band wrapping oceans!
		if (!coasts.isEmpty()) {
			Parameter coastCont = oceans.isEmpty()
					? Parameter.span(-1.20f, -0.06f)
					: Parameter.span(-0.24f, -0.06f);
			addClimatePartitioned(
					biomeSource, coasts,
					coastCont,
					Parameter.span(-1.10f, 1.10f),
					surfaceDepth,
					Parameter.span(-1.10f, 1.10f)
			);
		}

		// 5. Rivers & freshwater valleys: ridge zero-crossings [-0.075, 0.075] inland!
		if (!rivers.isEmpty()) {
			addClimatePartitioned(
					biomeSource, rivers,
					landCont,
					landErosion,
					surfaceDepth,
					Parameter.span(-0.075f, 0.075f)
			);
		}

		// 6. Subterranean cave biomes: positive depth [0.28, 1.45] deep underground!
		if (!caves.isEmpty()) {
			addClimatePartitioned(
					biomeSource, caves,
					Parameter.span(-1.20f, 1.20f),
					Parameter.span(-1.10f, 1.10f),
					Parameter.span(0.28f, 1.45f),
					Parameter.span(-1.10f, 1.10f)
			);
		}

		Dimension dimension = Dimension.dimension()
				.type(dimensionTypeId)
				.noiseGenerator(noiseSettingsRef, biomeSource.build());
		return Dimension.CODEC.encodeStart(JsonOps.INSTANCE, dimension).getOrThrow();
	}

	private static void addLandWithOptionalRiverSplit(
			MultiNoise.Builder biomeSource,
			List<GeneratedBiome> land,
			Parameter landCont,
			Parameter landErosion,
			Parameter depth,
			boolean splitForRivers
	) {
		if (!splitForRivers) {
			addClimatePartitioned(biomeSource, land, landCont, landErosion, depth, Parameter.span(-1.10f, 1.10f));
		} else {
			addClimatePartitioned(biomeSource, land, landCont, landErosion, depth, Parameter.span(-1.10f, -0.075f));
			addClimatePartitioned(biomeSource, land, landCont, landErosion, depth, Parameter.span(0.075f, 1.10f));
		}
	}

	/**
	 * Partitions a group of biomes into balanced, non-starving Voronoi cells across the
	 * {@code (temperature, humidity)} plane in {@code [-1.0, 1.0]} sorted by each biome's
	 * real temperature and moisture so warm biomes neighbor warm biomes and wet biomes
	 * neighbor wet biomes!
	 */
	private static void addClimatePartitioned(
			MultiNoise.Builder builder,
			List<GeneratedBiome> group,
			Parameter continentalness,
			Parameter erosion,
			Parameter depth,
			Parameter weirdness
	) {
		for (ClimateCell cell : partitionClimate(group)) {
			builder.add(cell.biome().id(), new Parameters(
					Parameter.span(cell.box().minTemperature(), cell.box().maxTemperature()),
					Parameter.span(cell.box().minVegetation(), cell.box().maxVegetation()),
					continentalness,
					erosion,
					depth,
					weirdness,
					0.0f
			));
		}
	}

	/** One biome's share of the {@code (temperature, humidity)} plane. */
	private record ClimateCell(GeneratedBiome biome, SurfaceRuleGenerator.ClimateBox box) {}

	/**
	 * The {@code (temperature, humidity)} grid {@link #addClimatePartitioned} lays a biome group out on:
	 * sorted by temperature into columns, then by humidity within each column.
	 */
	private static List<ClimateCell> partitionClimate(List<GeneratedBiome> group) {
		int n = group.size();
		if (n == 0) return List.of();
		if (n == 1) {
			return List.of(new ClimateCell(group.get(0), new SurfaceRuleGenerator.ClimateBox(-1.0f, 1.0f, -1.0f, 1.0f)));
		}

		// Sort by temperature first, split into temperature bands, then sort each band by humidity
		List<GeneratedBiome> sorted = new ArrayList<>(group);
		sorted.sort(Comparator.comparingDouble(GeneratedBiome::temperature)
				.thenComparingDouble(GeneratedBiome::humidity)
				.thenComparing(b -> b.id().toString()));

		int cols = (int) Math.ceil(Math.sqrt(n));
		int rows = (int) Math.ceil((double) n / cols);

		List<ClimateCell> cells = new ArrayList<>(n);
		int idx = 0;
		for (int c = 0; c < cols && idx < n; c++) {
			float tMin = -1.0f + (2.0f * c) / cols;
			float tMax = -1.0f + (2.0f * (c + 1)) / cols;
			int remainingBiomes = n - idx;
			int remainingCols = cols - c;
			int inThisCol = Math.min(rows, (int) Math.ceil((double) remainingBiomes / remainingCols));

			List<GeneratedBiome> colBiomes = new ArrayList<>(sorted.subList(idx, idx + inThisCol));
			idx += inThisCol;
			colBiomes.sort(Comparator.comparingDouble(GeneratedBiome::humidity)
					.thenComparing(b -> b.id().toString()));

			for (int r = 0; r < inThisCol; r++) {
				float hMin = -1.0f + (2.0f * r) / inThisCol;
				float hMax = -1.0f + (2.0f * (r + 1)) / inThisCol;
				cells.add(new ClimateCell(colBiomes.get(r), new SurfaceRuleGenerator.ClimateBox(tMin, tMax, hMin, hMax)));
			}
		}
		return cells;
	}

	/**
	 * Where the biomes of {@code kind} sit in a built world's climate plane, for the terrain to read
	 * back. Only valid when every biome is land, which {@link #generateDimensionJson} then lays out with
	 * exactly this partition; for anything else this returns nothing.
	 */
	private static List<SurfaceRuleGenerator.ClimateBox> climateBoxesOf(List<GeneratedBiome> biomes, BiomeKind kind) {
		for (GeneratedBiome biome : biomes) {
			if (biome.role() != BiomeRole.CORE_LAND && biome.role() != BiomeRole.ACCENT_LAND) return List.of();
		}
		List<SurfaceRuleGenerator.ClimateBox> boxes = new ArrayList<>();
		for (ClimateCell cell : partitionClimate(biomes)) {
			if (cell.biome().kind() == kind) boxes.add(cell.box());
		}
		return boxes;
	}

	private static Parameter surfaceDepthFor(TerrainShape shape) {
		return switch (shape) {
			case SURFACE, SINKHOLE, GLACIAL, MEGAFLORA, MIRROR, DRAINED_OCEAN, LUNAR, SUBMERGED -> Parameter.span(-1.35f, 0.28f);
			case CEILING -> Parameter.span(-0.85f, 0.95f);
			case CAVERNOUS, INTERIOR, POCKETED, TUBULAR, CELLULAR -> Parameter.span(-0.90f, 1.00f);
			default -> Parameter.span(-1.00f, 1.00f);
		};
	}

	private static Parameter depthForBand(VerticalBand band, boolean dualDeck) {
		if (dualDeck) {
			return band == VerticalBand.UPPER_DECK
					? Parameter.span(-1.00f, 0.05f)
					: Parameter.span(0.05f, 1.00f);
		}
		return switch (band) {
			case UPPER_DECK -> Parameter.span(-1.05f, -0.24f);
			case MIDDLE_DECK -> Parameter.span(-0.24f, 0.28f);
			case LOWER_DECK -> Parameter.span(0.28f, 1.05f);
			default -> Parameter.span(-1.00f, 1.00f);
		};
	}

	// ---------------------------------------------------------------------
	// Biome creation: visuals, rich 26.4 features, mob ecosystems
	// ---------------------------------------------------------------------

	private static GeneratedBiome createBiome(
			RuntimeResourcePack dataPack,
			long seed,
			int index,
			BiomeSlot slot,
			TerrainSelection terrain,
			BiomeTheme theme,
			List<BackroomsFixturesFeature.ZoneEntry> builtZones,
			Random nameRandom,
			Map<Identifier, String> existingNames,
			DimensionFeatures.DimensionFeatureSuite featureSuite,
			Identifier[] oreFeatureIds,
			GeogenesisDimensionsConfig.TreeSettings treeSettings,
			GeogenesisDimensionsConfig.VisualSettings visualSettings
	) {
		BiomeKind kind = slot.kind();
		float temperature = variedTemperature(kind, channelRandom(seed, "biome_climate/" + index));
		float humidity = variedHumidity(kind, channelRandom(seed, "biome_humidity/" + index));
		NamedId named = uniqueBiomeName(nameRandom, kind, temperature, humidity, existingNames);

		boolean multiLayer = usesMultiLayerTrees(terrain.shape()) || slot.role() == BiomeRole.CAVE;
		Identifier customTree = (!treeSettings.customTreesEnabled() || doesNotSupportCustomTrees(kind))
				? null
				: featureSuite.treeFor(kind, multiLayer);
		Identifier fixtures = null;
		if (terrain.shape() == TerrainShape.MEGASTRUCTURE && kind.builtZone()) {
			// Every zone biome lists the dimension's one fixtures feature; it is written once all are known
			builtZones.add(builtZoneEntry(seed, named.id(), kind));
			fixtures = builtFixturesPlacedId(seed);
		}

		dataPack.addBiome(named.id(), generateBiome(
				kind,
				temperature,
				humidity,
				terrain,
				channelRandom(seed, "biome_visual/" + named.id()),
				customTree,
				featureSuite,
				oreFeatureIds,
				theme,
				visualSettings,
				treeSettings.replaceVanillaTrees(),
				fixtures
		));

		return new GeneratedBiome(named.id(), named.name(), kind, slot.role(), slot.band(), temperature, humidity);
	}

	/** The placed fixtures feature every zone biome of a built world lists. */
	private static Identifier builtFixturesPlacedId(long seed) {
		return modId("placed_built_fixtures/" + stableToken(seed));
	}

	/**
	 * Registers the built world's fixtures feature (ceiling lights on a grid, pools, pipes, parking
	 * lines, props) for all of its zone biomes. It has no placement modifiers and every zone biome lists
	 * the same placed feature, so it runs once per chunk and fits out each face for the zone it is in.
	 */
	private static void registerBuiltZoneFixtures(
			RuntimeResourcePack dataPack,
			long seed,
			List<BackroomsFixturesFeature.ZoneEntry> zones,
			SurfaceRuleGenerator.MegastructureLayout layout
	) {
		Identifier featureId = modId("built_fixtures/" + stableToken(seed));
		dataPack.addFeature(featureId, net.vampirestudios.packwright.data.worldgen.feature.Feature
				.of(BackroomsFixturesFeature.TYPE_ID.toString())
				.property("zones", zones, BackroomsFixturesFeature.ZoneEntry.CODEC)
				.property("min_y", layout.baseY())
				.property("max_y", layout.topY())
				.property("storey", layout.storey())
				.property("room_x", layout.roomX())
				.property("room_z", layout.roomZ()));
		dataPack.addPlacedFeature(builtFixturesPlacedId(seed),
				net.vampirestudios.packwright.data.worldgen.feature.PlacedFeature.placedReference(featureId));
	}

	/** Which fittings a zone biome gets, and its ceiling light. */
	private static BackroomsFixturesFeature.ZoneEntry builtZoneEntry(long seed, Identifier biomeId, BiomeKind kind) {
		BackroomsFixturesFeature.Zone zone = switch (kind) {
			case POOLROOMS -> BackroomsFixturesFeature.Zone.POOLROOMS;
			case LIGHTS_OUT -> BackroomsFixturesFeature.Zone.LIGHTS_OUT;
			case PARKING_LEVEL -> BackroomsFixturesFeature.Zone.PARKING;
			case PIPE_WORKS -> BackroomsFixturesFeature.Zone.PIPE_WORKS;
			case SERVER_VAULTS -> BackroomsFixturesFeature.Zone.SERVER_VAULTS;
			case ATRIUM_MALL -> BackroomsFixturesFeature.Zone.ATRIUM_MALL;
			case ARCHIVE_STACKS -> BackroomsFixturesFeature.Zone.ARCHIVE_STACKS;
			case LIMINAL_HOTEL -> BackroomsFixturesFeature.Zone.LIMINAL_HOTEL;
			default -> BackroomsFixturesFeature.Zone.HALLS;
		};
		// Drawn in a fixed order from a per-dimension source, so every biome of a zone gets the same light
		Random random = channelRandom(seed, "built_zone_lights");
		String[] hallsLights = {"sea_lantern", "pearlescent_froglight", "ochre_froglight", "glowstone"};
		String[] poolLights = {"sea_lantern", "pearlescent_froglight"};
		String[] parkingLights = {"pearlescent_froglight", "verdant_froglight", "sea_lantern"};
		String[] serverLights = {"sea_lantern", "verdant_froglight", "waxed_copper_bulb"};
		String[] mallLights = {"pearlescent_froglight", "ochre_froglight", "sea_lantern"};
		String[] archiveLights = {"ochre_froglight", "glowstone"};
		String[] hotelLights = {"ochre_froglight", "glowstone"};
		String hallsLight = hallsLights[random.nextInt(hallsLights.length)];
		String poolLight = poolLights[random.nextInt(poolLights.length)];
		String parkingLight = parkingLights[random.nextInt(parkingLights.length)];
		String serverLight = serverLights[random.nextInt(serverLights.length)];
		String mallLight = mallLights[random.nextInt(mallLights.length)];
		String archiveLight = archiveLights[random.nextInt(archiveLights.length)];
		String hotelLight = hotelLights[random.nextInt(hotelLights.length)];
		String light = switch (zone) {
			case HALLS, LIGHTS_OUT -> hallsLight;
			case POOLROOMS -> poolLight;
			case PARKING -> parkingLight;
			case PIPE_WORKS -> "waxed_copper_bulb";
			case SERVER_VAULTS -> serverLight;
			case ATRIUM_MALL -> mallLight;
			case ARCHIVE_STACKS -> archiveLight;
			case LIMINAL_HOTEL -> hotelLight;
		};
		return new BackroomsFixturesFeature.ZoneEntry(biomeId, zone, vanillaId(light));
	}

	private static boolean usesMultiLayerTrees(TerrainShape shape) {
		return switch (shape) {
			case CAVERNOUS, DUAL_SURFACE, LAYERED, ISOLATED_LAYERS, INTERIOR, POCKETED, TUBULAR, CELLULAR -> true;
			default -> false;
		};
	}

	private static Biome generateBiome(
			BiomeKind kind,
			float temperature,
			float humidity,
			TerrainSelection terrain,
			Random random,
			Identifier customTreeFeatureId,
			DimensionFeatures.DimensionFeatureSuite featureSuite,
			Identifier[] oreFeatureIds,
			BiomeTheme biomeTheme,
			GeogenesisDimensionsConfig.VisualSettings visualSettings,
			boolean replaceVanillaTrees,
			Identifier fixturesFeatureId
	) {
		BiomeVisual visual = visualFor(kind, temperature, humidity);
		Biome.Generation generation = new Biome.Generation();
		Biome.SpawnSettings spawn = new Biome.SpawnSettings();

		// Carvers (none in the built world, where caves would cut through the rooms and drain the pools)
		if (!kind.builtZone()) {
			generation.addCarver(vanillaId("cave"));
		}
		if (kind.category() == BiomeKind.Category.CAVE) {
			generation.addCarver(vanillaId("cave_extra_underground"));
		}
		if (!kind.builtZone() && supportsSurfaceCanyons(terrain.shape())
				&& kind.category() != BiomeKind.Category.OCEAN
				&& kind.category() != BiomeKind.Category.FRESHWATER) {
			generation.addCarver(vanillaId("canyon"));
		}

		// Collect features into step-indexed canonical lists (preserving strict global order!)
		BiomeEcology.populateFeatures(generation, kind, terrain, customTreeFeatureId, featureSuite, oreFeatureIds, replaceVanillaTrees, fixturesFeatureId);
		BiomeEcology.populateSpawns(spawn, kind);

		// Perceptual OKLCh color harmony blended with the dimension's theme palette
		String skyColor = visual.skyColor();
		String fogColor = visual.fogColor();
		String waterColor = visual.waterColor();
		String grassColor = visual.grassColor();
		String foliageColor = visual.foliageColor();
		String dryFoliageColor = visual.dryFoliageColor();

		if (visualSettings.biomeColorVariationEnabled()) {
			float skyAmt = visualSettings.skyColorVariation() / 160.0f;
			float fogAmt = visualSettings.fogColorVariation() / 160.0f;
			float waterAmt = visualSettings.waterColorVariation() / 140.0f;
			float plantAmt = visualSettings.plantColorVariation() / 120.0f;

			skyColor = OKLCh.shiftHex(skyColor, signed(random) * skyAmt * 0.6f, signed(random) * skyAmt * 0.4f, signed(random) * skyAmt * 1.1f);
			fogColor = OKLCh.shiftHex(fogColor, signed(random) * fogAmt * 0.6f, signed(random) * fogAmt * 0.4f, signed(random) * fogAmt * 1.1f);
			waterColor = OKLCh.shiftHex(waterColor, signed(random) * waterAmt * 0.5f, signed(random) * waterAmt * 0.5f, signed(random) * waterAmt * 0.9f);

			float hueShift = visualSettings.plantPaletteDiversityEnabled() ? signed(random) * 0.38f : signed(random) * 0.14f;
			grassColor = OKLCh.shiftHex(grassColor, signed(random) * plantAmt * 0.5f, signed(random) * plantAmt * 0.4f, hueShift);
			foliageColor = OKLCh.shiftHex(foliageColor, signed(random) * plantAmt * 0.5f, signed(random) * plantAmt * 0.4f, hueShift * 1.15f);
			dryFoliageColor = OKLCh.shiftHex(dryFoliageColor, signed(random) * plantAmt * 0.5f, signed(random) * plantAmt * 0.4f, hueShift * 0.85f);
		}

		BiomeTheme.Visuals themedVisuals = biomeTheme.applyVisuals(
				kind, skyColor, fogColor, waterColor, grassColor, foliageColor, random
		);
		skyColor = themedVisuals.sky();
		fogColor = themedVisuals.fog();
		waterColor = themedVisuals.water();
		grassColor = themedVisuals.grass();
		foliageColor = themedVisuals.foliage();
		dryFoliageColor = blendHex(dryFoliageColor, foliageColor, 0.42f);

		var attribMap = new HashMap<Identifier, AttributeValue>();
		attribMap.put(EnvironmentAttributes.SKY_COLOR, AttributeValue.ofString(skyColor));
		attribMap.put(EnvironmentAttributes.FOG_COLOR, AttributeValue.ofString(fogColor));
		attribMap.put(EnvironmentAttributes.WATER_FOG_COLOR, AttributeValue.ofString(waterColor));
		attribMap.put(EnvironmentAttributes.FOG_END_DISTANCE, AttributeValue.ofFloat(fogDistanceFor(kind, terrain.shape())));
		attribMap.put(EnvironmentAttributes.WATER_FOG_END_DISTANCE, AttributeValue.ofFloat(waterFogDistanceFor(kind)));

		Biome biome = Biome.biome()
				.hasPrecipitation(visual.hasPrecipitation())
				.temperature(temperature)
				.downfall(humidity)
				.temperatureModifier(kind == BiomeKind.FROZEN_OCEAN ? "frozen" : "none")
				.generation(generation)
				.attributes(attribMap);
		if (!spawn.isEmpty()) {
			biome.spawnSettings(spawn);
		}

		Biome.Effects effects = new Biome.Effects()
				.waterColor(hex(waterColor))
				.grassColor(hex(grassColor))
				.foliageColor(hex(foliageColor))
				.dryFoliageColor(hex(dryFoliageColor));
		if (kind.category() == BiomeKind.Category.WETLAND) {
			effects.grassColorModifier("swamp");
		} else if (kind == BiomeKind.SHADOW_FOREST) {
			effects.grassColorModifier("dark_forest");
		}
		// Work around Packwright Biome.effects() first-call null guard (sets effects reliably on 2nd call)
		return biome.effects(effects).effects(effects);
	}

	// ---------------------------------------------------------------------
	// Names, Civilization, & Helper Methods
	// ---------------------------------------------------------------------

	private static void registerCivilizationStructures(
			RuntimeResourcePack dataPack,
			long dimensionSeed,
			String dimensionPath,
			Collection<Identifier> biomeIds,
			CivilizationSystem.History history,
			MaterialAssignment materials,
			DimensionLootTables.TableSet lootTables
	) {
		if (history == null) return;
		List<Map.Entry<String, Double>> qualifying = history.influences().entrySet().stream()
				.filter(entry -> entry.getValue() >= 0.25)
				.sorted(Map.Entry.comparingByKey())
				.toList();
		if (qualifying.isEmpty()) {
			LandmarkStructures.registerForDimensionHistory(
					dataPack,
					dimensionPath,
					biomeIds,
					channelRandom(dimensionSeed, "dimension_history_structures"),
					materials,
					lootTables,
					history
			);
			return;
		}
		qualifying.forEach(entry -> {
			String civilizationName = entry.getKey();
			String civilizationPath = slugify(civilizationName);
			long structureSeed = civilizationStructureSeed(dimensionSeed, civilizationName);
			LandmarkStructures.registerForCivilization(
					dataPack, dimensionPath, civilizationPath, biomeIds, new Random(structureSeed), materials, lootTables, history
			);
		});
	}

	private static long civilizationStructureSeed(long dimensionSeed, String civilizationName) {
		return dimensionSeed ^ SeedMixer.fnv1a64(civilizationName);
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
			CivilizationSystem.History history,
			Map<Identifier, JsonElement> existing
	) {
		String lastName = "Unnamed Dimension";
		for (int attempt = 0; attempt < MAX_NAME_REROLLS; attempt++) {
			String name = SeedNameGenerator.dimensionName(
					random, terrain.shape(), terrain.traits(), theme, averageTemperature, history
			);
			lastName = name;
			Identifier id = idFromName(name);
			if (!existing.containsKey(id)) return new NamedId(name, id);
		}
		return qualifiedName(lastName, existing.keySet());
	}

	private static NamedId qualifiedName(String baseName, Collection<Identifier> existing) {
		for (String qualifier : NAME_QUALIFIERS) {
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
		float spread = kind.temperature() == BiomeKind.Temperature.VARIABLE ? 0.45f : 0.14f;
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
		float spread = kind.moisture() == BiomeKind.Moisture.VARIABLE ? 0.34f : 0.12f;
		return Math.clamp(baseHumidity(kind) + (random.nextFloat() - 0.5f) * spread, 0.0f, 1.0f);
	}

	private static Set<DimensionOres.Mineral> favouredMinerals(TerrainSelection terrain, ThemeEnvironment environment) {
		Set<DimensionOres.Mineral> favoured = EnumSet.noneOf(DimensionOres.Mineral.class);
		if (environment.hot()) favoured.add(DimensionOres.Mineral.GOLD);
		if (environment.infernal()) {
			favoured.add(DimensionOres.Mineral.REDSTONE);
			favoured.add(DimensionOres.Mineral.QUARTZ);
			if (terrain.has(TerrainTrait.RIFTED) || terrain.has(TerrainTrait.CRATERED)
					|| terrain.shape() == TerrainShape.CAVERNOUS || terrain.shape() == TerrainShape.DUAL_SURFACE) {
				favoured.add(DimensionOres.Mineral.ANCIENT_DEBRIS);
			}
		}
		if (environment.frozen()) favoured.add(DimensionOres.Mineral.LAPIS);
		if (environment.abyssal()) favoured.add(DimensionOres.Mineral.DIAMOND);
		if (environment.luminous()) {
			favoured.add(DimensionOres.Mineral.COPPER);
			favoured.add(DimensionOres.Mineral.QUARTZ);
		}
		if (terrain.has(TerrainTrait.MOUNTAINOUS) || terrain.has(TerrainTrait.HIGHLAND) || terrain.has(TerrainTrait.SPIRED)) {
			favoured.add(DimensionOres.Mineral.EMERALD);
		}
		return favoured;
	}

	private static WorldgenBlockState defaultFluidFor(TerrainSelection terrain, ThemeEnvironment environment) {
		if (!SurfaceRuleGenerator.holdsFluid(terrain.shape()) || environment.voidLike()) {
			return WorldgenBlockState.blockState(vanillaId("air"));
		}
		return WorldgenBlockState.blockState(vanillaId(environment.infernal() ? "lava" : "water"));
	}

	private static BiomeKind fallbackSurfaceBiome(TerrainSelection terrain, ThemeEnvironment environment) {
		if (terrain.has(TerrainTrait.OCEANIC)) {
			return environment.frozen() ? BiomeKind.FROZEN_OCEAN : BiomeKind.TEMPERATE_OCEAN;
		}
		if (terrain.has(TerrainTrait.ARCHIPELAGIC)) return BiomeKind.BEACH;
		if (terrain.has(TerrainTrait.DUNED)) return BiomeKind.SAND_DESERT;
		if (terrain.has(TerrainTrait.BASINED)) return BiomeKind.MARSH;
		if (terrain.has(TerrainTrait.RIFTED)) return BiomeKind.STONY_BARRENS;
		if (terrain.shape() == TerrainShape.VOID || terrain.shape() == TerrainShape.FRAGMENTED) return BiomeKind.ASTRAL_MEADOW;
		if (terrain.shape() == TerrainShape.FLOATING_ISLANDS) return BiomeKind.MEADOW;
		if (terrain.shape() == TerrainShape.LUNAR || terrain.shape() == TerrainShape.PLANETOIDS) return BiomeKind.LUNAR_REGOLITH;
		if (terrain.shape() == TerrainShape.GLACIAL) return BiomeKind.GLACIER;
		if (terrain.shape() == TerrainShape.DRAINED_OCEAN) return BiomeKind.DRY_SEABED;
		if (terrain.shape() == TerrainShape.SUBMERGED) return BiomeKind.TEMPERATE_OCEAN;
		return environment.frozen() ? BiomeKind.TUNDRA : BiomeKind.PLAINS;
	}

	private static boolean requiresOpenSurfaceBiome(TerrainShape shape) {
		return switch (shape) {
			case SURFACE, CEILING, DUAL_SURFACE, FLOATING_ISLANDS, FRAGMENTED,
			     LAYERED, ISOLATED_LAYERS, COLUMNAR, SINKHOLE, PLANETOIDS, CLOUD_SEA, DRAINED_OCEAN,
			     GLACIAL, MEGAFLORA, SUBMERGED, LUNAR, MIRROR, RINGWORLD -> true;
			default -> false;
		};
	}

	private static boolean supportsSurfaceCanyons(TerrainShape shape) {
		return switch (shape) {
			case SURFACE, DUAL_SURFACE, LAYERED, ISOLATED_LAYERS, INTERIOR,
			     SINKHOLE, GLACIAL, MEGAFLORA, MIRROR, DRAINED_OCEAN, LUNAR -> true;
			default -> false;
		};
	}

	/** Surface worlds with Overworld-style seas, coasts and rivers to give biome niches to. */
	private static boolean hasOverworldWaters(TerrainShape shape) {
		return switch (shape) {
			case SURFACE, GLACIAL, MEGAFLORA, MIRROR, CLOUD_SEA -> true;
			default -> false;
		};
	}

	/** Newer surface worlds with a real underground below their surface, worth cave biomes. */
	private static boolean hasDeepUnderground(TerrainShape shape) {
		return switch (shape) {
			case SINKHOLE, GLACIAL, MEGAFLORA, MIRROR, DRAINED_OCEAN, LUNAR, SUBMERGED -> true;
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

	static boolean isEnclosed(TerrainShape shape) {
		return switch (shape) {
			case CAVERNOUS, INTERIOR, POCKETED, TUBULAR, CELLULAR, MEGASTRUCTURE -> true;
			default -> false;
		};
	}

	static boolean isSkyborne(TerrainShape shape) {
		return switch (shape) {
			case FLOATING_ISLANDS, FRAGMENTED, COLUMNAR, VOID, PLANETOIDS, RINGWORLD -> true;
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

	private static String stableToken(long seed) {
		return Long.toUnsignedString(channelRandom(seed, "resource_token").nextLong(), 36);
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
				// possessives collapse
			} else if (!lastUnderscore && !builder.isEmpty()) {
				builder.append('_');
				lastUnderscore = true;
			}
		}

		if (builder.isEmpty()) return "unnamed";
		if (builder.charAt(builder.length() - 1) == '_') builder.setLength(builder.length() - 1);
		return builder.toString();
	}

	private enum BiomeRole {
		CORE_LAND, ACCENT_LAND, OCEAN, COAST, RIVER, PEAK, CAVE
	}

	private enum VerticalBand {
		SURFACE, LOWER_DECK, MIDDLE_DECK, UPPER_DECK, UNDERGROUND
	}

	private record BiomeSlot(BiomeKind kind, BiomeRole role, VerticalBand band) {}

	private record NamedId(String name, Identifier id) {}

	private record GeneratedBiome(
			Identifier id,
			String name,
			BiomeKind kind,
			BiomeRole role,
			VerticalBand band,
			float temperature,
			float humidity
	) {}
}
