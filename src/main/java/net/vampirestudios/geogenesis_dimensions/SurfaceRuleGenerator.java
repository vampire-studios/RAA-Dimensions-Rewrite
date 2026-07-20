package net.vampirestudios.geogenesis_dimensions;

import net.minecraft.resources.Identifier;
import net.vampirestudios.geogenesis_dimensions.material.MaterialAllocator;
import net.vampirestudios.geogenesis_dimensions.material.MaterialAssignment;
import net.vampirestudios.packwright.api.RuntimeResourcePack;
import net.vampirestudios.packwright.data.worldgen.VerticalAnchor;
import net.vampirestudios.packwright.data.worldgen.WorldgenBlockState;
import net.vampirestudios.packwright.data.worldgen.material.AbovePreliminarySurfaceMaterialCondition;
import net.vampirestudios.packwright.data.worldgen.material.BiomeMaterialCondition;
import net.vampirestudios.packwright.data.worldgen.material.BlockMaterialRule;
import net.vampirestudios.packwright.data.worldgen.material.ConditionalMaterialRule;
import net.vampirestudios.packwright.data.worldgen.material.MaterialCondition;
import net.vampirestudios.packwright.data.worldgen.material.MaterialRule;
import net.vampirestudios.packwright.data.worldgen.material.NotMaterialCondition;
import net.vampirestudios.packwright.data.worldgen.material.SequenceMaterialRule;
import net.vampirestudios.packwright.data.worldgen.material.StoneDepthMaterialCondition;
import net.vampirestudios.packwright.data.worldgen.material.YAboveMaterialCondition;
import net.vampirestudios.packwright.data.worldgen.noise.DensityFunction;
import net.vampirestudios.packwright.data.worldgen.noise.DensityFunctions;
import net.vampirestudios.packwright.data.worldgen.noise.NoiseParameters;
import net.vampirestudios.packwright.data.worldgen.noise.NoiseRouter;
import net.vampirestudios.packwright.data.worldgen.noise.NoiseSettings;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.Random;
import java.util.Set;

import static net.vampirestudios.geogenesis_dimensions.GeogenesisDimensions.modId;
import static net.vampirestudios.packwright.data.worldgen.noise.DensityFunctions.mul;
import static net.vampirestudios.packwright.util.ResourceHelpers.vanillaId;

/**
 * Builds generated-dimension noise settings and surface material rules.
 *
 * <p>The dimension's fundamental density layout comes from {@link TerrainShape}.
 * {@link TerrainTrait terrain traits} then modify relief, formations, terrain
 * distribution, connectivity, and overall character without replacing the base
 * topology.</p>
 *
 * <p>This class deliberately uses only reusable vanilla density-function
 * references and Packwright's typed worldgen model. Shape functions are kept
 * separate so every shape has a distinct implementation instead of silently
 * aliasing another shape.</p>
 */
final class SurfaceRuleGenerator {

	private static final int MIN_Y = -64;
	private static final int HEIGHT = 384;
	private static final int TOP_Y = MIN_Y + HEIGHT;

	private static final long FALLBACK_PALETTE_SALT = 0x5A17E3B42C91D6F0L;
	private static final long UNDERGROUND_SALT = 0x329BA17EC4480FD1L;

	private SurfaceRuleGenerator() {}

	/**
	 * Registers air-filled noise settings for a generated dimension.
	 */
	static Identifier registerNoiseSettings(
			RuntimeResourcePack rrp,
			String dimensionPath,
			TerrainShape shape,
			Set<TerrainTrait> traits,
			Map<Identifier, String> biomeIdToName,
			Map<Identifier, BiomeKind> biomeIdToKind,
			MaterialAssignment materials,
			Random random
	) {
		return registerNoiseSettings(
				rrp,
				dimensionPath,
				shape,
				traits,
				biomeIdToName,
				biomeIdToKind,
				materials,
				WorldgenBlockState.blockState(vanillaId("air")),
				random
		);
	}

	/**
	 * Registers noise settings with an explicit default fluid.
	 *
	 * <p>The overload keeps fluid identity separate from terrain topology, which
	 * allows oceanic, infernal, astral, or otherwise unusual dimensions to reuse
	 * the same terrain shapes.</p>
	 */
	static Identifier registerNoiseSettings(
			RuntimeResourcePack rrp,
			String dimensionPath,
			TerrainShape shape,
			Set<TerrainTrait> traits,
			Map<Identifier, String> biomeIdToName,
			Map<Identifier, BiomeKind> biomeIdToKind,
			MaterialAssignment materials,
			WorldgenBlockState defaultFluid,
			Random random
	) {
		Objects.requireNonNull(rrp, "rrp");
		Objects.requireNonNull(dimensionPath, "dimensionPath");
		Objects.requireNonNull(shape, "shape");
		Objects.requireNonNull(traits, "traits");
		Objects.requireNonNull(biomeIdToName, "biomeIdToName");
		Objects.requireNonNull(biomeIdToKind, "biomeIdToKind");
		Objects.requireNonNull(materials, "materials");
		Objects.requireNonNull(defaultFluid, "defaultFluid");
		Objects.requireNonNull(random, "random");

		Set<TerrainTrait> terrainTraits = Set.copyOf(traits);
		noiseFields = new DimensionNoiseFields(rrp, dimensionPath, random);
		long terrainSeed = random.nextLong();
		long materialSeed = random.nextLong();
		TerrainParameters parameters = parametersFor(shape, terrainTraits, new Random(terrainSeed));

		Identifier materialRuleId = modId(dimensionPath + "/main");
		rrp.addMaterialRule(materialRuleId, mainMaterialRule(
				shape,
				terrainTraits,
				biomeIdToName,
				biomeIdToKind,
				materials,
				materialSeed
		));

		Identifier noiseSettingsId = modId(dimensionPath + "_settings");
		NoiseSettings settings = NoiseSettings.settings()
				.seaLevel(parameters.seaLevel())
				.legacyRandomSource(false)
				.defaultBlockId(MaterialAllocator.stoneBlockId(materials.primaryStone()))
				.defaultFluid(defaultFluid)
				.noiseSimple(MIN_Y, HEIGHT, 1, 2)
				.materialRule(materialRuleId)
				.disableMobGeneration(false)
				.noiseRouter(noiseRouter(shape, terrainTraits, parameters));

		rrp.addNoiseSettings(noiseSettingsId, settings);
		return noiseSettingsId;
	}

	// ---------------------------------------------------------------------
	// Per-dimension noise fields
	// ---------------------------------------------------------------------

	/**
	 * The dimension currently being generated; set at the top of
	 * {@link #registerNoiseSettings} (generation is single-threaded) and read by the
	 * shape/trait density builders below.
	 */
	private static DimensionNoiseFields noiseFields;

	/**
	 * Independent noise fields for one dimension, replacing the shared vanilla
	 * {@code overworld/*} density functions. Minecraft seeds every registered noise
	 * from the world seed <em>plus its id</em>, and these ids include the dimension
	 * path - so each dimension gets its own continents, relief, and climate layout
	 * instead of re-sampling the overworld's fields at the same coordinates, and the
	 * octave/amplitude jitter varies the feature scale from dimension to dimension.
	 */
	private static final class DimensionNoiseFields {
		final DensityFunction temperature;
		final DensityFunction vegetation;
		final DensityFunction continents;
		final DensityFunction erosion;
		final DensityFunction ridges;
		/** dedicated field for large formations (craters, basins, shelves), so they stop
		 * mirroring the landmass field they used to share */
		final DensityFunction formation;
		/** 3d relief replacing {@code overworld/sloped_cheese} */
		final DensityFunction relief;
		final DensityFunction jagged;
		/** 3d carve fields replacing the shared {@code overworld/caves/*} functions;
		 * low-|value| bands make tunnels, high bands make pillars */
		final DensityFunction cavernA;
		final DensityFunction cavernB;
		final DensityFunction cavernC;

		DimensionNoiseFields(RuntimeResourcePack rrp, String dimensionPath, Random random) {
			this.temperature = field2d(rrp, dimensionPath, "temperature", random, -10, 1.5, 0, 1, 0, 0, 0);
			this.vegetation = field2d(rrp, dimensionPath, "vegetation", random, -8, 1, 1, 0, 0, 0, 0);
			this.continents = field2d(rrp, dimensionPath, "continents", random, -9, 1, 1, 2, 2, 2, 1, 1, 1, 1);
			this.erosion = field2d(rrp, dimensionPath, "erosion", random, -9, 1, 1, 0, 1, 1);
			this.ridges = field2d(rrp, dimensionPath, "ridges", random, -7, 1, 2, 1, 0, 0, 0);
			this.formation = field2d(rrp, dimensionPath, "formation", random, -8, 1, 2, 1, 1);
			Identifier reliefNoise = registerNoise(rrp, dimensionPath, "relief", random, -8, 1, 1, 1, 1);
			this.relief = DensityFunctions.interpolated(mul(
					DensityFunctions.noise(reliefNoise, 0.25, 0.25),
					constant(1.10 + random.nextDouble() * 0.55)
			));
			this.jagged = field2d(rrp, dimensionPath, "jagged", random, -10, 1, 1, 1, 0, 1);
			this.cavernA = field3d(rrp, dimensionPath, "cavern_a", random);
			this.cavernB = field3d(rrp, dimensionPath, "cavern_b", random);
			this.cavernC = field3d(rrp, dimensionPath, "cavern_c", random);
		}

		private static DensityFunction field3d(RuntimeResourcePack rrp, String dimensionPath, String key, Random random) {
			Identifier id = registerNoise(rrp, dimensionPath, key, random, -7, 1, 1, 1);
			return DensityFunctions.interpolated(DensityFunctions.noise(id, 1.0, 0.6 + random.nextDouble() * 0.5));
		}

		private static DensityFunction field2d(RuntimeResourcePack rrp, String dimensionPath, String key,
											   Random random, int baseOctave, double... amplitudes) {
			Identifier id = registerNoise(rrp, dimensionPath, key, random, baseOctave, amplitudes);
			return DensityFunctions.flatCache(DensityFunctions.noise(id, 0.25, 0.0));
		}

		private static Identifier registerNoise(RuntimeResourcePack rrp, String dimensionPath, String key,
												Random random, int baseOctave, double... amplitudes) {
			int firstOctave = baseOctave + random.nextInt(3) - 1;
			double[] jittered = new double[amplitudes.length];
			for (int i = 0; i < amplitudes.length; i++) {
				jittered[i] = amplitudes[i] == 0 ? 0 : amplitudes[i] * (0.75 + random.nextDouble() * 0.5);
			}
			Identifier id = modId(dimensionPath + "/" + key);
			rrp.addNoise(id, NoiseParameters.of(firstOctave, jittered));
			return id;
		}
	}

	// ---------------------------------------------------------------------
	// Material rules
	// ---------------------------------------------------------------------

	private static MaterialRule mainMaterialRule(
			TerrainShape shape,
			Set<TerrainTrait> traits,
			Map<Identifier, String> biomeIdToName,
			Map<Identifier, BiomeKind> biomeIdToKind,
			MaterialAssignment materials,
			long materialSeed
	) {
		List<MaterialRule> rules = new ArrayList<>();
		addBoundaryRules(rules, shape);
		rules.add(surfaceRule(shape, traits, biomeIdToName, biomeIdToKind, materials, materialSeed));
		rules.add(undergroundRule(traits, biomeIdToName, biomeIdToKind, materials, materialSeed));
		return sequence(rules);
	}

	private static void addBoundaryRules(List<MaterialRule> rules, TerrainShape shape) {
		if (hasBottomBoundary(shape)) {
			rules.add(condition(
					new NotMaterialCondition(yAbove(MIN_Y + 5)),
					block(vanillaId("bedrock"))
			));
		}
		if (hasTopBoundary(shape)) {
			rules.add(condition(
					yAbove(TOP_Y - 5),
					block(vanillaId("bedrock"))
			));
		}
	}

	private static boolean hasBottomBoundary(TerrainShape shape) {
		return switch (shape) {
			case SURFACE, DUAL_SURFACE, CAVERNOUS, LAYERED, ISOLATED_LAYERS,
			     INTERIOR, POCKETED, TUBULAR, CELLULAR -> true;
			case CEILING, FLOATING_ISLANDS, FRAGMENTED, COLUMNAR, VOID -> false;
		};
	}

	private static boolean hasTopBoundary(TerrainShape shape) {
		return switch (shape) {
			case CEILING, DUAL_SURFACE, CAVERNOUS, INTERIOR, POCKETED,
			     TUBULAR, CELLULAR -> true;
			case SURFACE, FLOATING_ISLANDS, FRAGMENTED, LAYERED,
			     ISOLATED_LAYERS, COLUMNAR, VOID -> false;
		};
	}

	private static MaterialRule surfaceRule(
			TerrainShape shape,
			Set<TerrainTrait> traits,
			Map<Identifier, String> biomeIdToName,
			Map<Identifier, BiomeKind> biomeIdToKind,
			MaterialAssignment materials,
			long materialSeed
	) {
		List<MaterialRule> rules = new ArrayList<>();
		Map<String, MaterialRule> sharedLayers = new LinkedHashMap<>();

		for (Map.Entry<Identifier, String> entry : sortedBiomeEntries(biomeIdToName)) {
			Identifier biomeId = entry.getKey();
			BiomeKind kind = biomeIdToKind.get(biomeId);
			int accentIndex = stableIndex(biomeId);
			int stoneIndex = materials.hasAccentStones()
					? materials.accentStone(accentIndex)
					: materials.primaryStone();
			int altStoneIndex = materials.hasAccentStones()
					? materials.accentStone(accentIndex + 1)
					: materials.deepStone();

			Random paletteRandom = randomFor(materialSeed, biomeId.toString());
			SurfacePalette palette = surfacePalette(
					shape,
					traits,
					kind,
					entry.getValue(),
					stoneIndex,
					altStoneIndex,
					paletteRandom
			);

			String layerKey = palette.key() + "|" + shape + "|" + surfaceMode(shape, kind);
			MaterialRule layers = sharedLayers.computeIfAbsent(
					layerKey,
					ignored -> surfaceLayersFor(shape, kind, palette)
			);
			rules.add(condition(biome(biomeId), layers));
		}

		Random fallbackRandom = new Random(mix64(materialSeed ^ FALLBACK_PALETTE_SALT));
		SurfacePalette fallback = fallbackPalette(
				shape,
				traits,
				materials.primaryStone(),
				materials.deepStone(),
				fallbackRandom
		);
		rules.add(surfaceLayersFor(shape, null, fallback));
		return sequence(rules);
	}

	private static MaterialRule surfaceLayersFor(TerrainShape shape, BiomeKind kind, SurfacePalette palette) {
		List<MaterialRule> rules = new ArrayList<>();
		SurfaceMode mode = surfaceMode(shape, kind);

		if (mode.floor()) {
			MaterialRule floor = floorSurfaceLayers(palette);
			if (mode.floorUsesPreliminarySurface()) {
				rules.add(condition(abovePreliminarySurface(), floor));
			} else {
				rules.add(floor);
			}
		}

		if (mode.ceiling()) {
			rules.add(ceilingSurfaceLayers(palette));
		}

		return sequence(rules);
	}

	private static SurfaceMode surfaceMode(TerrainShape shape, BiomeKind kind) {
		boolean caveBiome = kind != null && kind.category() == BiomeKind.Category.CAVE;
		if (caveBiome) {
			return new SurfaceMode(true, true, false);
		}

		return switch (shape) {
			case SURFACE -> new SurfaceMode(true, false, true);
			case CEILING -> new SurfaceMode(false, true, false);
			case DUAL_SURFACE -> new SurfaceMode(true, true, true);
			case CAVERNOUS, INTERIOR, POCKETED, TUBULAR, CELLULAR ->
					new SurfaceMode(true, true, false);
			case FLOATING_ISLANDS, FRAGMENTED, COLUMNAR, VOID ->
					new SurfaceMode(true, true, true);
			case LAYERED, ISOLATED_LAYERS -> new SurfaceMode(true, true, false);
		};
	}

	private static MaterialRule floorSurfaceLayers(SurfacePalette palette) {
		return sequence(List.of(
				condition(stoneDepth(0, false, SurfaceFace.FLOOR), block(palette.top())),
				condition(stoneDepth(0, true, SurfaceFace.FLOOR), block(palette.filler()))
		));
	}

	private static MaterialRule ceilingSurfaceLayers(SurfacePalette palette) {
		return sequence(List.of(
				condition(stoneDepth(0, false, SurfaceFace.CEILING), block(palette.ceiling())),
				condition(stoneDepth(0, true, SurfaceFace.CEILING), block(palette.filler()))
		));
	}

	private static MaterialRule undergroundRule(
			Set<TerrainTrait> traits,
			Map<Identifier, String> biomeIdToName,
			Map<Identifier, BiomeKind> biomeIdToKind,
			MaterialAssignment materials,
			long materialSeed
	) {
		List<MaterialRule> rules = new ArrayList<>();

		if (traits.contains(TerrainTrait.STRATIFIED) && materials.hasAccentStones()) {
			Random strataRandom = new Random(mix64(materialSeed ^ UNDERGROUND_SALT));
			int upper = materials.accentStone(strataRandom.nextInt(1_000_000));
			int middle = materials.primaryStone();
			int lower = materials.accentStone(strataRandom.nextInt(1_000_000));
			rules.add(condition(yAbove(112), block(MaterialAllocator.stoneBlockId(upper))));
			rules.add(condition(yAbove(32), block(MaterialAllocator.stoneBlockId(middle))));
			rules.add(condition(yAbove(-32), block(MaterialAllocator.stoneBlockId(lower))));
		}

		for (Map.Entry<Identifier, String> entry : sortedBiomeEntries(biomeIdToName)) {
			Identifier biomeId = entry.getKey();
			BiomeKind kind = biomeIdToKind.get(biomeId);
			if (!usesBiomeStone(kind)) {
				continue;
			}

			int stoneIndex = materials.hasAccentStones()
					? materials.accentStone(stableIndex(biomeId))
					: materials.primaryStone();
			rules.add(condition(
					biome(biomeId),
					block(MaterialAllocator.stoneBlockId(stoneIndex))
			));
		}

		rules.add(condition(
				new NotMaterialCondition(yAbove(0)),
				block(MaterialAllocator.stoneBlockId(materials.deepStone()))
		));
		rules.add(block(MaterialAllocator.stoneBlockId(materials.primaryStone())));
		return sequence(rules);
	}

	private static boolean usesBiomeStone(BiomeKind kind) {
		if (kind == null) {
			return false;
		}
		return switch (kind.category()) {
			case CAVE, ROCKY, VOLCANIC, EXOTIC -> true;
			case GRASSLAND, FOREST, WETLAND, ARID, COAST, FRESHWATER, OCEAN -> false;
		};
	}

	private static SurfacePalette surfacePalette(
			TerrainShape shape,
			Set<TerrainTrait> traits,
			BiomeKind kind,
			String biomeName,
			int stoneIndex,
			int altStoneIndex,
			Random random
	) {
		if (kind == null) {
			return namedFallbackPalette(shape, traits, biomeName, stoneIndex, altStoneIndex, random);
		}

		return switch (kind.category()) {
			case ARID -> aridPalette(kind, stoneIndex, altStoneIndex, random);
			case WETLAND -> palette(
					choice(random, state("mud"), state("grass_block"), state("clay")),
					choice(random, state("mud"), state("clay"), state("dirt"))
			);
			case OCEAN, FRESHWATER -> waterPalette(kind, stoneIndex, random);
			case COAST -> coastPalette(kind, stoneIndex, altStoneIndex, random);
			case ROCKY -> rockyPalette(stoneIndex, altStoneIndex, random);
			case CAVE -> cavePalette(kind, stoneIndex, altStoneIndex, random);
			case VOLCANIC -> volcanicPalette(kind, stoneIndex, altStoneIndex, random);
			case EXOTIC -> exoticPalette(kind, stoneIndex, altStoneIndex, random);
			case FOREST -> forestPalette(kind, random);
			case GRASSLAND -> grasslandPalette(kind, traits, random);
		};
	}

	private static SurfacePalette aridPalette(BiomeKind kind, int stoneIndex, int altStoneIndex, Random random) {
		return switch (kind) {
			case SAND_DESERT, DUNE_COAST -> sandPalette(random.nextBoolean());
			case SALT_FLATS -> palette(
					choice(random, state("calcite"), state("smooth_quartz"), state("sand")),
					choice(random, state("calcite"), state("sandstone"), stone(stoneIndex))
			);
			case ASH_BARRENS -> palette(
					choice(random, state("blackstone"), state("basalt"), state("tuff")),
					choice(random, state("basalt"), state("tuff"), stone(altStoneIndex))
			);
			case GLASS_FIELDS -> palette(
					choice(random, state("glass"), state("sand"), state("calcite")),
					choice(random, state("sandstone"), state("calcite"), stone(stoneIndex))
			);
			case BADLANDS -> palette(
					choice(random, state("red_sand"), state("terracotta"), stone(stoneIndex)),
					choice(random, state("red_sandstone"), state("terracotta"), stone(altStoneIndex))
			);
			default -> random.nextBoolean()
					? sandPalette(false)
					: rockyPalette(stoneIndex, altStoneIndex, random);
		};
	}

	private static SurfacePalette waterPalette(BiomeKind kind, int stoneIndex, Random random) {
		if (kind == BiomeKind.FROZEN_OCEAN) {
			return palette(
					choice(random, state("gravel"), state("clay"), state("snow_block")),
					choice(random, state("gravel"), state("packed_ice"), stone(stoneIndex))
			);
		}
		if (kind == BiomeKind.REEF || kind == BiomeKind.TROPICAL_OCEAN) {
			return palette(
					choice(random, state("sand"), state("clay"), state("gravel")),
					choice(random, state("sand"), state("clay"), state("calcite"))
			);
		}
		if (kind == BiomeKind.BRINE_SEA || kind == BiomeKind.ABYSSAL_SEA || kind == BiomeKind.DEEP_OCEAN) {
			return palette(
					choice(random, state("gravel"), state("clay"), stone(stoneIndex)),
					choice(random, state("gravel"), state("clay"), state("deepslate"))
			);
		}
		return palette(
				choice(random, state("sand"), state("gravel"), state("clay")),
				choice(random, state("sand"), state("gravel"), state("clay"))
		);
	}

	private static SurfacePalette coastPalette(BiomeKind kind, int stoneIndex, int altStoneIndex, Random random) {
		return switch (kind) {
			case BEACH, DUNE_COAST -> sandPalette(random.nextBoolean());
			case ROCKY_COAST -> palette(
					choice(random, stone(stoneIndex), state("gravel")),
					choice(random, stone(altStoneIndex), state("gravel"))
			);
			default -> palette(
					choice(random, state("sand"), state("gravel"), state("grass_block")),
					choice(random, state("sand"), state("gravel"), state("dirt"))
			);
		};
	}

	private static SurfacePalette cavePalette(BiomeKind kind, int stoneIndex, int altStoneIndex, Random random) {
		return switch (kind) {
			case LUSH_CAVES, ROOT_CAVES -> palette(
					choice(random, state("moss_block"), state("clay"), stone(stoneIndex)),
					choice(random, state("clay"), state("rooted_dirt"), stone(altStoneIndex)),
					choice(random, state("moss_block"), state("rooted_dirt"), stone(stoneIndex))
			);
			case DRIPSTONE_CAVES -> palette(
					choice(random, state("dripstone_block"), stone(stoneIndex)),
					choice(random, state("tuff"), stone(altStoneIndex)),
					choice(random, state("dripstone_block"), stone(stoneIndex))
			);
			case CRYSTAL_CAVES, GEODE_GARDEN -> palette(
					choice(random, state("calcite"), state("amethyst_block"), stone(stoneIndex)),
					choice(random, state("smooth_basalt"), state("calcite"), stone(altStoneIndex)),
					choice(random, state("calcite"), state("smooth_basalt"), stone(stoneIndex))
			);
			case FUNGAL_CAVES -> palette(
					choice(random, state("mycelium"), state("moss_block"), stone(stoneIndex)),
					choice(random, state("rooted_dirt"), state("clay"), stone(altStoneIndex)),
					choice(random, state("mycelium"), state("moss_block"), stone(stoneIndex))
			);
			case SHADOW_CAVES -> palette(
					choice(random, state("sculk"), state("deepslate"), stone(stoneIndex)),
					choice(random, state("deepslate"), state("blackstone"), stone(altStoneIndex)),
					choice(random, state("sculk"), state("deepslate"), stone(stoneIndex))
			);
			default -> rockyPalette(stoneIndex, altStoneIndex, random);
		};
	}

	private static SurfacePalette volcanicPalette(BiomeKind kind, int stoneIndex, int altStoneIndex, Random random) {
		return switch (kind) {
			case BASALT_FIELDS, LAVA_DELTAS -> palette(
					choice(random, state("basalt"), state("blackstone"), stone(stoneIndex)),
					choice(random, state("blackstone"), state("basalt"), stone(altStoneIndex))
			);
			case BRIMSTONE_BARRENS -> palette(
					choice(random, state("blackstone"), state("tuff"), stone(stoneIndex)),
					choice(random, state("basalt"), state("netherrack"), stone(altStoneIndex))
			);
			case EMBER_WASTES -> palette(
					choice(random, state("netherrack"), state("blackstone"), stone(stoneIndex)),
					choice(random, state("netherrack"), state("basalt"), stone(altStoneIndex))
			);
			default -> palette(
					choice(random, state("basalt"), stone(stoneIndex)),
					choice(random, state("blackstone"), stone(altStoneIndex))
			);
		};
	}

	private static SurfacePalette exoticPalette(BiomeKind kind, int stoneIndex, int altStoneIndex, Random random) {
		return switch (kind) {
			case CHORUS_WASTES, VOID_WASTES -> palette(
					choice(random, state("end_stone"), stone(stoneIndex)),
					choice(random, state("end_stone"), stone(altStoneIndex))
			);
			case OBSIDIAN_FIELDS -> palette(
					choice(random, state("obsidian"), state("blackstone"), stone(stoneIndex)),
					choice(random, state("blackstone"), stone(altStoneIndex))
			);
			case CRYSTAL_GARDEN -> palette(
					choice(random, state("calcite"), state("amethyst_block"), stone(stoneIndex)),
					choice(random, state("smooth_basalt"), state("calcite"), stone(altStoneIndex))
			);
			case ASTRAL_MEADOW -> palette(
					choice(random, state("grass_block"), state("moss_block"), state("end_stone")),
					choice(random, state("dirt"), state("rooted_dirt"), state("end_stone"))
			);
			default -> rockyPalette(stoneIndex, altStoneIndex, random);
		};
	}

	private static SurfacePalette forestPalette(BiomeKind kind, Random random) {
		if (kind == BiomeKind.FUNGAL_FOREST) {
			return palette(choice(random, state("mycelium"), state("moss_block")), topsoilFiller(random));
		}
		if (kind == BiomeKind.LUMINOUS_FOREST) {
			return palette(
					choice(random, state("moss_block"), state("grass_block")),
					choice(random, state("rooted_dirt"), state("dirt"), state("moss_block"))
			);
		}
		if (kind == BiomeKind.SHADOW_FOREST) {
			return palette(
					choice(random, state("podzol"), state("mycelium"), state("moss_block")),
					choice(random, state("rooted_dirt"), state("mud"), state("dirt"))
			);
		}
		if (kind == BiomeKind.DRY_FOREST) {
			return palette(
					choice(random, state("grass_block"), state("coarse_dirt"), state("podzol")),
					choice(random, state("coarse_dirt"), state("dirt"), state("rooted_dirt"))
			);
		}
		return livingPalette(random);
	}

	private static SurfacePalette grasslandPalette(BiomeKind kind, Set<TerrainTrait> traits, Random random) {
		if (kind == BiomeKind.TUNDRA || kind == BiomeKind.ALPINE_MEADOW) {
			return palette(
					choice(random, state("snow_block"), state("grass_block"), state("powder_snow")),
					choice(random, state("dirt"), state("gravel"), state("powder_snow"))
			);
		}
		if (kind == BiomeKind.SAVANNA || kind == BiomeKind.STEPPE || traits.contains(TerrainTrait.DUNED)) {
			return palette(
					choice(random, state("grass_block"), state("coarse_dirt"), state("sand")),
					choice(random, state("coarse_dirt"), state("dirt"), state("sandstone"))
			);
		}
		return palette(
				choice(random, state("grass_block"), state("coarse_dirt"), state("moss_block"), state("grass_block")),
				topsoilFiller(random)
		);
	}

	private static SurfacePalette namedFallbackPalette(
			TerrainShape shape,
			Set<TerrainTrait> traits,
			String biomeName,
			int stoneIndex,
			int altStoneIndex,
			Random random
	) {
		String name = biomeName == null ? "" : biomeName.toLowerCase(Locale.ROOT);
		if (containsAny(name, "desert", "dune", "sand", "salt", "beach")) {
			return sandPalette(random.nextBoolean());
		}
		if (containsAny(name, "marsh", "swamp", "bog", "fen", "mire")) {
			return palette(state("mud"), state("clay"));
		}
		if (containsAny(name, "ocean", "reef", "river", "lake", "shore")) {
			return palette(state("gravel"), state("clay"));
		}
		if (containsAny(name, "frost", "frozen", "snow", "ice", "tundra")) {
			return palette(state("snow_block"), stone(stoneIndex));
		}
		if (containsAny(name, "infernal", "ember", "brimstone", "basalt", "volcanic")) {
			return palette(state("netherrack"), stone(stoneIndex));
		}
		if (containsAny(name, "void", "end", "chorus", "starless")) {
			return palette(state("end_stone"), stone(stoneIndex));
		}
		if (containsAny(name, "cave", "cavern", "deep", "geode", "crystal", "stone")) {
			return rockyPalette(stoneIndex, altStoneIndex, random);
		}
		return fallbackPalette(shape, traits, stoneIndex, altStoneIndex, random);
	}

	private static SurfacePalette fallbackPalette(
			TerrainShape shape,
			Set<TerrainTrait> traits,
			int stoneIndex,
			int altStoneIndex,
			Random random
	) {
		if (shape == TerrainShape.FLOATING_ISLANDS || shape == TerrainShape.FRAGMENTED) {
			return traits.contains(TerrainTrait.SMOOTH)
					? livingPalette(random)
					: rockyPalette(stoneIndex, altStoneIndex, random);
		}
		if (shape == TerrainShape.CAVERNOUS || shape == TerrainShape.INTERIOR
				|| shape == TerrainShape.POCKETED || shape == TerrainShape.TUBULAR
				|| shape == TerrainShape.CELLULAR) {
			return rockyPalette(stoneIndex, altStoneIndex, random);
		}
		if (shape == TerrainShape.VOID || traits.contains(TerrainTrait.ISOLATED)) {
			return palette(
					choice(random, state("end_stone"), stone(stoneIndex)),
					choice(random, state("end_stone"), stone(altStoneIndex))
			);
		}
		if (traits.contains(TerrainTrait.DUNED)) {
			return sandPalette(random.nextBoolean());
		}
		if (traits.contains(TerrainTrait.BASINED) || traits.contains(TerrainTrait.OCEANIC)) {
			return palette(
					choice(random, state("gravel"), state("sand"), state("clay")),
					choice(random, state("gravel"), state("clay"), stone(stoneIndex))
			);
		}
		if (traits.contains(TerrainTrait.MOUNTAINOUS) || traits.contains(TerrainTrait.HIGHLAND)
				|| traits.contains(TerrainTrait.SPIRED) || traits.contains(TerrainTrait.CLIFFED)) {
			return rockyPalette(stoneIndex, altStoneIndex, random);
		}
		return livingPalette(random);
	}

	private static SurfacePalette livingPalette(Random random) {
		return palette(
				choice(random, state("grass_block"), state("podzol"), state("moss_block"), state("grass_block")),
				topsoilFiller(random)
		);
	}

	private static WorldgenBlockState topsoilFiller(Random random) {
		return choice(random, state("dirt"), state("rooted_dirt"), state("coarse_dirt"));
	}

	private static SurfacePalette rockyPalette(int stoneIndex, int altStoneIndex, Random random) {
		return palette(
				choice(random, stone(stoneIndex), state("gravel"), state("tuff"), state("calcite")),
				choice(random, stone(altStoneIndex), stone(stoneIndex), state("gravel"), state("tuff"))
		);
	}

	private static SurfacePalette sandPalette(boolean red) {
		return red
				? palette(state("red_sand"), state("red_sandstone"))
				: palette(state("sand"), state("sandstone"));
	}

	private static SurfacePalette palette(WorldgenBlockState top, WorldgenBlockState filler) {
		return new SurfacePalette(top, filler, filler);
	}

	private static SurfacePalette palette(
			WorldgenBlockState top,
			WorldgenBlockState filler,
			WorldgenBlockState ceiling
	) {
		return new SurfacePalette(top, filler, ceiling);
	}

	// ---------------------------------------------------------------------
	// Noise router and base shapes
	// ---------------------------------------------------------------------

	private static NoiseRouter noiseRouter(
			TerrainShape shape,
			Set<TerrainTrait> traits,
			TerrainParameters parameters
	) {
		DensityFunction finalDensity = finalDensity(shape, traits, parameters);
		return NoiseRouter.router()
				.temperature(scale(noiseFields.temperature, parameters.temperatureAmplitude()))
				.vegetation(scale(noiseFields.vegetation, parameters.vegetationAmplitude()))
				.continents(scale(noiseFields.continents, parameters.continentAmplitude()))
				.erosion(scale(noiseFields.erosion, parameters.erosionAmplitude()))
				.depth(depthFunction(shape, parameters))
				.ridges(scale(noiseFields.ridges, parameters.ridgeAmplitude()))
				.preliminarySurfaceLevel(DensityFunctions.findTopSurface(
						finalDensity,
						DensityFunctions.constant(parameters.preliminaryUpperBound()),
						MIN_Y,
						8
				))
				.finalDensity(finalDensity);
	}

	private static DensityFunction finalDensity(
			TerrainShape shape,
			Set<TerrainTrait> traits,
			TerrainParameters parameters
	) {
		DensityFunction density = baseShapeDensity(shape, parameters);
		density = applyFormationTraits(density, traits, parameters);
		density = applyDistributionTraits(density, traits);
		density = applyConnectivityTraits(density, traits, parameters);
		density = applyCharacterTraits(density, traits);
		density = add(density, constant(parameters.densityBias()));
		return DensityFunctions.blendDensity(DensityFunctions.squeeze(density));
	}

	private static DensityFunction baseShapeDensity(TerrainShape shape, TerrainParameters p) {
		return switch (shape) {
			case SURFACE -> surfaceDensity(p);
			case CEILING -> ceilingDensity(p);
			case DUAL_SURFACE -> dualSurfaceDensity(p);
			case CAVERNOUS -> cavernousDensity(p);
			case FLOATING_ISLANDS -> floatingIslandsDensity(p);
			case FRAGMENTED -> fragmentedDensity(p);
			case LAYERED -> layeredDensity(p);
			case ISOLATED_LAYERS -> isolatedLayersDensity(p);
			case INTERIOR -> interiorDensity(p);
			case POCKETED -> pocketedDensity(p);
			case TUBULAR -> tubularDensity(p);
			case COLUMNAR -> columnarDensity(p);
			case CELLULAR -> cellularDensity(p);
			case VOID -> voidDensity(p);
		};
	}

	private static DensityFunction surfaceDensity(TerrainParameters p) {
		DensityFunction gradient = surfaceGradient(p.surfaceY(), p.surfaceTransition());
		DensityFunction relief = scale(noiseFields.relief, p.reliefAmplitude());
		DensityFunction continents = scale(noiseFields.continents, p.continentAmplitude() * 0.16);
		return add(add(gradient, relief), continents);
	}

	private static DensityFunction ceilingDensity(TerrainParameters p) {
		DensityFunction gradient = ceilingGradient(p.ceilingY(), p.surfaceTransition());
		DensityFunction relief = scale(noiseFields.relief, p.reliefAmplitude() * 0.78);
		DensityFunction ridges = scale(noiseFields.ridges, p.ridgeAmplitude() * 0.12);
		return add(add(gradient, relief), ridges);
	}

	private static DensityFunction dualSurfaceDensity(TerrainParameters p) {
		return max(surfaceDensity(p), ceilingDensity(p));
	}

	private static DensityFunction cavernousDensity(TerrainParameters p) {
		DensityFunction solid = boundedSolidVolume(MIN_Y + 4, TOP_Y - 4, 18, 0.74);
		DensityFunction spaghetti = lowNoiseMask(noiseFields.cavernB, 0.18, p.caveCarve());
		DensityFunction entrances = lowNoiseMask(noiseFields.cavernA, 0.14, p.caveCarve() * 0.72);
		DensityFunction chambers = min(
				lowNoiseMask(noiseFields.cavernC, 0.24, p.caveCarve() * 0.9),
				lowNoiseMask(noiseFields.erosion, 0.30, p.caveCarve() * 0.9)
		);
		return sub(solid, add(add(spaghetti, entrances), chambers));
	}

	private static DensityFunction floatingIslandsDensity(TerrainParameters p) {
		DensityFunction band = verticalBand(p.islandCenterY(), p.islandHalfHeight());
		DensityFunction land = add(
				scale(noiseFields.continents, p.continentAmplitude() * 0.82),
				scale(noiseFields.ridges, p.ridgeAmplitude() * 0.10)
		);
		return sub(add(band, land), constant(0.34));
	}

	private static DensityFunction fragmentedDensity(TerrainParameters p) {
		DensityFunction lowerBand = verticalBand(p.islandCenterY() - p.islandHalfHeight(), p.islandHalfHeight() / 2);
		DensityFunction upperBand = verticalBand(p.islandCenterY() + p.islandHalfHeight(), p.islandHalfHeight() / 2);
		DensityFunction verticalRange = max(lowerBand, upperBand);
		DensityFunction fragments = bandNoiseMask(noiseFields.ridges, 0.22, 0.78, 0.72, -0.72);
		DensityFunction breakup = scale(noiseFields.cavernA, 0.22);
		return add(add(verticalRange, fragments), breakup);
	}

	private static DensityFunction layeredDensity(TerrainParameters p) {
		int gap = p.layerGap();
		DensityFunction lower = add(
				verticalBand(p.surfaceY() - gap, p.layerHalfHeight()),
				scale(noiseFields.erosion, 0.13)
		);
		DensityFunction middle = add(
				verticalBand(p.surfaceY() + gap / 2, p.layerHalfHeight()),
				scale(noiseFields.continents, 0.12)
		);
		DensityFunction upper = add(
				verticalBand(p.surfaceY() + gap * 2, p.layerHalfHeight()),
				scale(noiseFields.ridges, 0.10)
		);
		DensityFunction layers = max(max(lower, middle), upper);
		DensityFunction connectors = highNoiseMask(noiseFields.ridges, 0.62, 2.0, 0.34, -0.20);
		return add(layers, connectors);
	}

	private static DensityFunction isolatedLayersDensity(TerrainParameters p) {
		int gap = p.layerGap() + 16;
		DensityFunction lower = sub(verticalBand(p.surfaceY() - gap, p.layerHalfHeight()), constant(0.08));
		DensityFunction middle = sub(verticalBand(p.surfaceY() + gap / 2, p.layerHalfHeight()), constant(0.08));
		DensityFunction upper = sub(verticalBand(p.surfaceY() + gap * 2, p.layerHalfHeight()), constant(0.08));
		return max(max(lower, middle), upper);
	}

	private static DensityFunction interiorDensity(TerrainParameters p) {
		int innerFloor = Math.max(MIN_Y + 28, p.surfaceY() - 36);
		int innerCeiling = Math.min(TOP_Y - 28, p.ceilingY() + 12);
		DensityFunction floorShell = add(
				surfaceGradient(innerFloor, p.surfaceTransition()),
				scale(noiseFields.relief, p.reliefAmplitude() * 0.55)
		);
		DensityFunction ceilingShell = add(
				ceilingGradient(innerCeiling, p.surfaceTransition()),
				scale(noiseFields.ridges, p.ridgeAmplitude() * 0.12)
		);
		DensityFunction ribs = bandNoiseMask(noiseFields.cavernC, 0.28, 0.48, 0.30, -0.12);
		return add(max(floorShell, ceilingShell), ribs);
	}

	private static DensityFunction pocketedDensity(TerrainParameters p) {
		DensityFunction solid = boundedSolidVolume(MIN_Y + 4, TOP_Y - 4, 14, 0.82);
		DensityFunction pocketA = min(
				lowNoiseMask(noiseFields.cavernA, 0.24, p.caveCarve() * 1.20),
				lowNoiseMask(noiseFields.ridges, 0.34, p.caveCarve() * 1.20)
		);
		DensityFunction pocketB = min(
				lowNoiseMask(noiseFields.continents, 0.28, p.caveCarve()),
				lowNoiseMask(noiseFields.cavernC, 0.30, p.caveCarve())
		);
		return sub(solid, add(pocketA, pocketB));
	}

	private static DensityFunction tubularDensity(TerrainParameters p) {
		DensityFunction solid = boundedSolidVolume(MIN_Y + 4, TOP_Y - 4, 14, 0.82);
		DensityFunction majorTubes = lowNoiseMask(noiseFields.cavernC, 0.13, p.caveCarve() * 1.42);
		DensityFunction branchTubes = min(
				lowNoiseMask(noiseFields.cavernB, 0.16, p.caveCarve()),
				lowNoiseMask(noiseFields.erosion, 0.34, p.caveCarve())
		);
		return sub(solid, add(majorTubes, branchTubes));
	}

	private static DensityFunction columnarDensity(TerrainParameters p) {
		DensityFunction verticalBounds = insideVerticalRange(MIN_Y + 10, TOP_Y - 10, 16);
		DensityFunction firstAxis = highNoiseMask(noiseFields.ridges, 0.58, 2.0, 0.95, -0.90);
		DensityFunction secondAxis = highNoiseMask(noiseFields.cavernA, 0.42, 2.0, 0.95, -0.90);
		DensityFunction columns = min(firstAxis, secondAxis);
		DensityFunction caps = verticalBand(p.islandCenterY(), p.islandHalfHeight() + 24);
		return min(verticalBounds, add(columns, scale(caps, 0.20)));
	}

	private static DensityFunction cellularDensity(TerrainParameters p) {
		DensityFunction verticalBounds = insideVerticalRange(MIN_Y + 6, TOP_Y - 6, 14);
		DensityFunction wallsA = bandNoiseMask(noiseFields.cavernA, 0.22, 0.38, 0.92, -0.82);
		DensityFunction wallsB = bandNoiseMask(noiseFields.ridges, 0.30, 0.48, 0.92, -0.82);
		DensityFunction cellWalls = max(wallsA, wallsB);
		DensityFunction openings = lowNoiseMask(noiseFields.cavernB, 0.10, 0.30);
		return sub(min(verticalBounds, cellWalls), openings);
	}

	private static DensityFunction voidDensity(TerrainParameters p) {
		DensityFunction rareMask = highNoiseMask(noiseFields.continents, 0.82, 2.0, 0.68, -1.05);
		DensityFunction band = verticalBand(p.islandCenterY(), Math.max(10, p.islandHalfHeight() / 3));
		DensityFunction detail = scale(noiseFields.ridges, 0.08);
		return add(add(band, rareMask), detail);
	}

	// ---------------------------------------------------------------------
	// Trait modifiers
	// ---------------------------------------------------------------------

	private static DensityFunction applyFormationTraits(
			DensityFunction density,
			Set<TerrainTrait> traits,
			TerrainParameters p
	) {
		DensityFunction result = density;

		if (traits.contains(TerrainTrait.PLATEAUED)) {
			DensityFunction plateaus = DensityFunctions.rangeChoice(
					noiseFields.continents,
					-0.18,
					0.58,
					constant(0.17),
					constant(-0.04)
			);
			result = add(result, plateaus);
		}
		if (traits.contains(TerrainTrait.TERRACED)) {
			DensityFunction terraces = add(
					DensityFunctions.rangeChoice(noiseFields.ridges, -1.0, -0.35, constant(-0.08), zero()),
					add(
							DensityFunctions.rangeChoice(noiseFields.ridges, 0.12, 0.42, constant(0.08), zero()),
							DensityFunctions.rangeChoice(noiseFields.ridges, 0.62, 1.1, constant(0.14), zero())
					)
			);
			result = add(result, terraces);
		}
		if (traits.contains(TerrainTrait.BASINED)) {
			result = sub(result, lowNoiseMask(noiseFields.formation, 0.24, 0.24));
		}
		if (traits.contains(TerrainTrait.CANYONED)) {
			result = sub(result, lowNoiseMask(noiseFields.ridges, 0.085, 0.70));
		}
		if (traits.contains(TerrainTrait.RIFTED)) {
			result = sub(result, lowNoiseMask(noiseFields.cavernA, 0.065, 0.92));
		}
		if (traits.contains(TerrainTrait.SPIRED)) {
			DensityFunction spires = min(
					highNoiseMask(noiseFields.ridges, 0.66, 2.0, 0.72, -0.14),
					highNoiseMask(noiseFields.cavernC, 0.48, 2.0, 0.72, -0.14)
			);
			result = add(result, scale(spires, 0.55));
		}
		if (traits.contains(TerrainTrait.CRATERED)) {
			DensityFunction craterFloor = lowNoiseMask(noiseFields.formation, 0.15, 0.42);
			DensityFunction craterRim = bandNoiseMask(noiseFields.formation, 0.15, 0.27, 0.28, 0.0);
			result = add(sub(result, craterFloor), craterRim);
		}
		if (traits.contains(TerrainTrait.DUNED)) {
			result = add(result, scale(abs(noiseFields.ridges), 0.10));
		}
		if (traits.contains(TerrainTrait.STRATIFIED)) {
			DensityFunction shelves = bandNoiseMask(noiseFields.formation, 0.20, 0.52, 0.10, -0.03);
			result = add(result, shelves);
		}
		if (traits.contains(TerrainTrait.CLIFFED)) {
			result = add(result, scale(DensityFunctions.squeeze(noiseFields.ridges), 0.19));
		}
		if (traits.contains(TerrainTrait.OVERHANGING)) {
			result = add(result, scale(noiseFields.cavernA, 0.24));
		}
		if (traits.contains(TerrainTrait.PERFORATED)) {
			result = sub(result, lowNoiseMask(noiseFields.cavernA, 0.12, 0.62));
		}
		if (traits.contains(TerrainTrait.KARSTIC)) {
			DensityFunction sinkholes = lowNoiseMask(noiseFields.cavernA, 0.10, 0.48);
			DensityFunction passages = lowNoiseMask(noiseFields.cavernC, 0.11, 0.38);
			DensityFunction towers = highNoiseMask(noiseFields.cavernC, 0.58, 2.0, 0.20, -0.04);
			result = add(sub(result, add(sinkholes, passages)), towers);
		}

		return result;
	}

	private static DensityFunction applyDistributionTraits(
			DensityFunction density,
			Set<TerrainTrait> traits
	) {
		DensityFunction result = density;

		if (traits.contains(TerrainTrait.CONTINENTAL)) {
			result = add(result, scale(noiseFields.continents, 0.20));
		}
		if (traits.contains(TerrainTrait.ARCHIPELAGIC)) {
			result = sub(add(result, scale(noiseFields.continents, 0.28)), constant(0.13));
		}
		if (traits.contains(TerrainTrait.OCEANIC)) {
			result = sub(result, constant(0.18));
		}
		if (traits.contains(TerrainTrait.SPARSE)) {
			result = sub(result, constant(0.16));
		}
		if (traits.contains(TerrainTrait.DENSE)) {
			result = add(result, constant(0.13));
		}

		return result;
	}

	private static DensityFunction applyConnectivityTraits(
			DensityFunction density,
			Set<TerrainTrait> traits,
			TerrainParameters p
	) {
		DensityFunction result = density;

		if (traits.contains(TerrainTrait.BRIDGED)) {
			DensityFunction bridgeAltitude = verticalBand(p.islandCenterY(), Math.max(8, p.layerHalfHeight()));
			DensityFunction bridgeMask = highNoiseMask(noiseFields.ridges, 0.56, 2.0, 0.34, -0.08);
			result = add(result, min(bridgeAltitude, bridgeMask));
		}
		if (traits.contains(TerrainTrait.LABYRINTHINE)) {
			result = sub(result, lowNoiseMask(noiseFields.cavernC, 0.13, 0.36));
		}
		if (traits.contains(TerrainTrait.ISOLATED)) {
			result = sub(result, lowNoiseMask(noiseFields.formation, 0.18, 0.24));
		}

		return result;
	}

	private static DensityFunction applyCharacterTraits(
			DensityFunction density,
			Set<TerrainTrait> traits
	) {
		DensityFunction result = density;

		if (traits.contains(TerrainTrait.SMOOTH)) {
			result = add(scale(result, 0.92), scale(noiseFields.erosion, -0.035));
		}
		if (traits.contains(TerrainTrait.JAGGED)) {
			result = add(result, scale(noiseFields.jagged, 0.18));
		}
		if (traits.contains(TerrainTrait.ERODED)) {
			result = sub(result, lowNoiseMask(noiseFields.erosion, 0.25, 0.16));
		}
		if (traits.contains(TerrainTrait.WARPED)) {
			result = add(
					result,
					add(
							scale(noiseFields.cavernA, 0.16),
							scale(noiseFields.ridges, -0.12)
					)
			);
		}

		return result;
	}

	// ---------------------------------------------------------------------
	// Vertical fields and reusable masks
	// ---------------------------------------------------------------------

	private static DensityFunction depthFunction(TerrainShape shape, TerrainParameters p) {
		return switch (shape) {
			case CAVERNOUS, INTERIOR, POCKETED, TUBULAR, CELLULAR ->
					DensityFunctions.yClampedGradient(MIN_Y, TOP_Y, 0.45, 0.90);
			case CEILING -> DensityFunctions.yClampedGradient(MIN_Y, TOP_Y, -0.60, 0.80);
			case DUAL_SURFACE, LAYERED, ISOLATED_LAYERS ->
					DensityFunctions.yClampedGradient(MIN_Y, TOP_Y, -0.20, 0.65);
			case VOID, FLOATING_ISLANDS, FRAGMENTED, COLUMNAR ->
					DensityFunctions.yClampedGradient(MIN_Y, TOP_Y, 0.20, -0.30);
			case SURFACE -> DensityFunctions.yClampedGradient(
					MIN_Y,
					TOP_Y,
					-0.90,
					0.35 + p.reliefAmplitude() * 0.20
			);
		};
	}

	/**
	 * Produces positive density below {@code surfaceY}, negative density above it,
	 * with the zero crossing centered on the requested surface.
	 */
	private static DensityFunction surfaceGradient(int surfaceY, int transition) {
		return DensityFunctions.yClampedGradient(
				surfaceY - transition,
				surfaceY + transition,
				1.0,
				-1.0
		);
	}

	/**
	 * Produces negative density below {@code ceilingY}, positive density above it,
	 * with the zero crossing centered on the requested ceiling surface.
	 */
	private static DensityFunction ceilingGradient(int ceilingY, int transition) {
		return DensityFunctions.yClampedGradient(
				ceilingY - transition,
				ceilingY + transition,
				-1.0,
				1.0
		);
	}

	private static DensityFunction verticalBand(int centerY, int halfHeight) {
		int lowerY = centerY - Math.max(2, halfHeight);
		int upperY = centerY + Math.max(2, halfHeight);
		DensityFunction lower = DensityFunctions.yClampedGradient(lowerY, centerY, -1.0, 1.0);
		DensityFunction upper = DensityFunctions.yClampedGradient(centerY, upperY, 1.0, -1.0);
		return min(lower, upper);
	}

	private static DensityFunction insideVerticalRange(int minimumY, int maximumY, int transition) {
		DensityFunction lower = DensityFunctions.yClampedGradient(
				minimumY - transition,
				minimumY + transition,
				-1.0,
				1.0
		);
		DensityFunction upper = DensityFunctions.yClampedGradient(
				maximumY - transition,
				maximumY + transition,
				1.0,
				-1.0
		);
		return min(lower, upper);
	}

	private static DensityFunction boundedSolidVolume(
			int minimumY,
			int maximumY,
			int transition,
			double solidity
	) {
		return add(scale(insideVerticalRange(minimumY, maximumY, transition), solidity), constant(0.30));
	}

	private static DensityFunction lowNoiseMask(DensityFunction field, double width, double amount) {
		return DensityFunctions.rangeChoice(
				abs(field),
				0.0,
				width,
				constant(amount),
				zero()
		);
	}

	private static DensityFunction highNoiseMask(
			DensityFunction field,
			double minimum,
			double maximum,
			double inside,
			double outside
	) {
		return DensityFunctions.rangeChoice(
				abs(field),
				minimum,
				maximum,
				constant(inside),
				constant(outside)
		);
	}

	private static DensityFunction bandNoiseMask(
			DensityFunction field,
			double minimum,
			double maximum,
			double inside,
			double outside
	) {
		return DensityFunctions.rangeChoice(
				abs(field),
				minimum,
				maximum,
				constant(inside),
				constant(outside)
		);
	}

	// ---------------------------------------------------------------------
	// Parameter sampling
	// ---------------------------------------------------------------------

	private static TerrainParameters parametersFor(
			TerrainShape shape,
			Set<TerrainTrait> traits,
			Random random
	) {
		int seaLevel = switch (shape) {
			case VOID -> randomBetween(random, 0, 18);
			case FLOATING_ISLANDS, FRAGMENTED, COLUMNAR -> randomBetween(random, 18, 44);
			case CAVERNOUS, INTERIOR, POCKETED, TUBULAR, CELLULAR -> randomBetween(random, 30, 60);
			case CEILING -> randomBetween(random, 18, 54);
			default -> randomBetween(random, 52, 80);
		};
		if (traits.contains(TerrainTrait.OCEANIC)) {
			seaLevel += randomBetween(random, 10, 24);
		}
		if (traits.contains(TerrainTrait.ARCHIPELAGIC)) {
			seaLevel += randomBetween(random, 5, 14);
		}
		if (traits.contains(TerrainTrait.BASINED)) {
			seaLevel += randomBetween(random, 4, 12);
		}
		seaLevel = clampInt(seaLevel, 0, 112);

		double relief = 0.46;
		if (traits.contains(TerrainTrait.FLAT)) relief -= 0.24;
		if (traits.contains(TerrainTrait.ROLLING)) relief += 0.04;
		if (traits.contains(TerrainTrait.HILLY)) relief += 0.16;
		if (traits.contains(TerrainTrait.HIGHLAND)) relief += 0.30;
		if (traits.contains(TerrainTrait.MOUNTAINOUS)) relief += 0.50;
		if (traits.contains(TerrainTrait.CLIFFED)) relief += 0.20;
		if (traits.contains(TerrainTrait.SPIRED)) relief += 0.24;
		if (traits.contains(TerrainTrait.SMOOTH)) relief -= 0.10;
		if (traits.contains(TerrainTrait.JAGGED)) relief += 0.14;
		relief = clamp(relief + random.nextDouble() * 0.14 - 0.07, 0.14, 1.18);

		double caveCarve = 0.58;
		if (shape == TerrainShape.CAVERNOUS || shape == TerrainShape.INTERIOR) caveCarve += 0.18;
		if (shape == TerrainShape.POCKETED || shape == TerrainShape.CELLULAR) caveCarve += 0.24;
		if (shape == TerrainShape.TUBULAR) caveCarve += 0.30;
		if (traits.contains(TerrainTrait.PERFORATED) || traits.contains(TerrainTrait.KARSTIC)) caveCarve += 0.16;
		if (traits.contains(TerrainTrait.DENSE)) caveCarve -= 0.08;
		caveCarve = clamp(caveCarve, 0.34, 1.10);

		int surfaceY = clampInt(
				seaLevel + randomBetween(random, 10, 34)
						+ (traits.contains(TerrainTrait.HIGHLAND) ? 18 : 0)
						+ (traits.contains(TerrainTrait.MOUNTAINOUS) ? 28 : 0)
						- (traits.contains(TerrainTrait.BASINED) ? 14 : 0),
				40,
				154
		);
		int ceilingY = clampInt(TOP_Y - randomBetween(random, 38, 92), 178, 304);
		int islandCenterY = clampInt(
				96 + randomBetween(random, -20, 94)
						+ (traits.contains(TerrainTrait.HIGHLAND) ? 24 : 0),
				68,
				224
		);

		int surfaceTransition = randomBetween(random, 18, 34);
		if (traits.contains(TerrainTrait.FLAT) || traits.contains(TerrainTrait.SMOOTH)) {
			surfaceTransition += 6;
		}
		if (traits.contains(TerrainTrait.CLIFFED) || traits.contains(TerrainTrait.JAGGED)) {
			surfaceTransition -= 5;
		}
		surfaceTransition = clampInt(surfaceTransition, 10, 42);

		int islandHalfHeight = randomBetween(random, 20, 42);
		if (traits.contains(TerrainTrait.FLAT)) islandHalfHeight -= 6;
		if (traits.contains(TerrainTrait.MOUNTAINOUS)) islandHalfHeight += 10;
		islandHalfHeight = clampInt(islandHalfHeight, 12, 58);

		int layerHalfHeight = randomBetween(random, 10, 20);
		int layerGap = randomBetween(random, 38, 62);

		double continentAmplitude = amplitudeForTrait(
				traits,
				TerrainTrait.CONTINENTAL,
				1.25,
				TerrainTrait.OCEANIC,
				0.55,
				0.95,
				random
		);
		double erosionAmplitude = amplitudeForTrait(
				traits,
				TerrainTrait.ERODED,
				1.30,
				TerrainTrait.SMOOTH,
				0.72,
				1.0,
				random
		);
		double ridgeAmplitude = amplitudeForTrait(
				traits,
				TerrainTrait.SPIRED,
				1.48,
				TerrainTrait.FLAT,
				0.55,
				0.95,
				random
		);
		double temperatureAmplitude = traits.contains(TerrainTrait.WARPED)
				? 1.35
				: 0.90 + random.nextDouble() * 0.35;
		double vegetationAmplitude = traits.contains(TerrainTrait.SPARSE)
				? 0.55
				: (traits.contains(TerrainTrait.DENSE)
				   ? 1.35
				   : 0.90 + random.nextDouble() * 0.35
				);

		double densityBias = 0.0;
		if (traits.contains(TerrainTrait.SPARSE)) densityBias -= 0.04;
		if (traits.contains(TerrainTrait.DENSE)) densityBias += 0.04;
		if (traits.contains(TerrainTrait.OCEANIC)) densityBias -= 0.03;

		int preliminaryUpperBound = switch (shape) {
			case CEILING, DUAL_SURFACE, CAVERNOUS, INTERIOR, POCKETED, TUBULAR, CELLULAR -> TOP_Y - 6;
			case FLOATING_ISLANDS, FRAGMENTED, COLUMNAR, VOID ->
					clampInt(islandCenterY + islandHalfHeight + 48, MIN_Y + 32, TOP_Y - 6);
			case LAYERED, ISOLATED_LAYERS ->
					clampInt(surfaceY + layerGap * 2 + layerHalfHeight + 32, MIN_Y + 32, TOP_Y - 6);
			case SURFACE -> clampInt(surfaceY + 112, MIN_Y + 32, TOP_Y - 6);
		};

		return new TerrainParameters(
				seaLevel,
				surfaceY,
				ceilingY,
				islandCenterY,
				preliminaryUpperBound,
				surfaceTransition,
				islandHalfHeight,
				layerHalfHeight,
				layerGap,
				relief,
				caveCarve,
				continentAmplitude,
				erosionAmplitude,
				ridgeAmplitude,
				temperatureAmplitude,
				vegetationAmplitude,
				densityBias
		);
	}

	private static double amplitudeForTrait(
			Set<TerrainTrait> traits,
			TerrainTrait highTrait,
			double high,
			TerrainTrait lowTrait,
			double low,
			double fallback,
			Random random
	) {
		double value = fallback + random.nextDouble() * 0.22 - 0.11;
		if (traits.contains(highTrait)) {
			value = high + random.nextDouble() * 0.25;
		}
		if (traits.contains(lowTrait)) {
			value = low + random.nextDouble() * 0.18;
		}
		return clamp(value, 0.15, 2.2);
	}

	// ---------------------------------------------------------------------
	// Packwright helpers
	// ---------------------------------------------------------------------

	private static DensityFunction zero() {
		return DensityFunctions.zero();
	}

	private static DensityFunction constant(double value) {
		return DensityFunctions.constant(value);
	}

	private static DensityFunction abs(DensityFunction function) {
		return DensityFunctions.abs(function);
	}

	private static DensityFunction scale(DensityFunction function, double factor) {
		return mul(constant(factor), function);
	}

	private static DensityFunction add(DensityFunction left, DensityFunction right) {
		return DensityFunctions.add(left, right);
	}

	private static DensityFunction sub(DensityFunction left, DensityFunction right) {
		return DensityFunctions.sub(left, right);
	}

	private static DensityFunction min(DensityFunction left, DensityFunction right) {
		return DensityFunctions.min(left, right);
	}

	private static DensityFunction max(DensityFunction left, DensityFunction right) {
		return DensityFunctions.max(left, right);
	}

	private static MaterialRule sequence(List<MaterialRule> rules) {
		return new SequenceMaterialRule(rules);
	}

	private static MaterialRule condition(MaterialCondition condition, MaterialRule thenRun) {
		return new ConditionalMaterialRule(condition, thenRun);
	}

	private static MaterialCondition biome(Identifier biomeId) {
		return new BiomeMaterialCondition(List.of(biomeId));
	}

	private static MaterialCondition abovePreliminarySurface() {
		return new AbovePreliminarySurfaceMaterialCondition();
	}

	private static MaterialCondition yAbove(int absoluteY) {
		return new YAboveMaterialCondition(VerticalAnchor.absolute(absoluteY), 0, false);
	}

	private static MaterialCondition stoneDepth(
			int offset,
			boolean addSurfaceDepth,
			SurfaceFace face
	) {
		return new StoneDepthMaterialCondition(offset, addSurfaceDepth, 0, face.serializedName);
	}

	private static MaterialRule block(Identifier block) {
		return block(WorldgenBlockState.blockState(block));
	}

	private static MaterialRule block(WorldgenBlockState state) {
		return new BlockMaterialRule(state);
	}

	private static WorldgenBlockState stone(int materialIndex) {
		return WorldgenBlockState.blockState(MaterialAllocator.stoneBlockId(materialIndex));
	}

	private static WorldgenBlockState state(String vanillaPath) {
		return WorldgenBlockState.blockState(vanillaId(vanillaPath));
	}

	private static List<Map.Entry<Identifier, String>> sortedBiomeEntries(Map<Identifier, String> biomeIdToName) {
		return biomeIdToName.entrySet()
				.stream()
				.sorted(Comparator.comparing(entry -> entry.getKey().toString()))
				.toList();
	}

	private static int stableIndex(Identifier id) {
		return Math.floorMod(id.toString().hashCode(), 1_000_000);
	}

	private static Random randomFor(long seed, String key) {
		long hash = 0xcbf29ce484222325L;
		for (int i = 0; i < key.length(); i++) {
			hash ^= key.charAt(i);
			hash *= 0x100000001b3L;
		}
		return new Random(mix64(seed ^ hash));
	}

	private static long mix64(long value) {
		value ^= value >>> 30;
		value *= 0xbf58476d1ce4e5b9L;
		value ^= value >>> 27;
		value *= 0x94d049bb133111ebL;
		return value ^ value >>> 31;
	}

	@SafeVarargs
	private static <T> T choice(Random random, T... values) {
		return values[random.nextInt(values.length)];
	}

	private static int randomBetween(Random random, int minInclusive, int maxInclusive) {
		return minInclusive >= maxInclusive
				? minInclusive
				: minInclusive + random.nextInt(maxInclusive - minInclusive + 1);
	}

	private static int clampInt(int value, int min, int max) {
		return Math.max(min, Math.min(max, value));
	}

	private static double clamp(double value, double min, double max) {
		return Math.max(min, Math.min(max, value));
	}

	private static boolean containsAny(String text, String... needles) {
		for (String needle : needles) {
			if (text.contains(needle)) {
				return true;
			}
		}
		return false;
	}

	private enum SurfaceFace {
		FLOOR("floor"),
		CEILING("ceiling");

		private final String serializedName;

		SurfaceFace(String serializedName) {
			this.serializedName = serializedName;
		}
	}

	private record SurfaceMode(boolean floor, boolean ceiling, boolean floorUsesPreliminarySurface) {}

	private record SurfacePalette(
			WorldgenBlockState top,
			WorldgenBlockState filler,
			WorldgenBlockState ceiling
	) {
		private SurfacePalette {
			Objects.requireNonNull(top, "top");
			Objects.requireNonNull(filler, "filler");
			Objects.requireNonNull(ceiling, "ceiling");
		}

		private String key() {
			return top + "|" + filler + "|" + ceiling;
		}
	}

	private record TerrainParameters(
			int seaLevel,
			int surfaceY,
			int ceilingY,
			int islandCenterY,
			int preliminaryUpperBound,
			int surfaceTransition,
			int islandHalfHeight,
			int layerHalfHeight,
			int layerGap,
			double reliefAmplitude,
			double caveCarve,
			double continentAmplitude,
			double erosionAmplitude,
			double ridgeAmplitude,
			double temperatureAmplitude,
			double vegetationAmplitude,
			double densityBias
	) {}
}
