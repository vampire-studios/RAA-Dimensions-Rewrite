package net.vampirestudios.geogenesis_dimensions;

import net.minecraft.resources.Identifier;
import net.vampirestudios.geogenesis_dimensions.SurfaceRuleGenerator.DimensionFields;
import net.vampirestudios.geogenesis_dimensions.SurfaceRuleGenerator.TerrainParameters;
import net.vampirestudios.geogenesis_dimensions.WorldgenDsl.SurfaceFace;
import net.vampirestudios.geogenesis_dimensions.material.MaterialAllocator;
import net.vampirestudios.geogenesis_dimensions.material.MaterialAssignment;
import net.vampirestudios.packwright.api.RuntimeResourcePack;
import net.vampirestudios.packwright.data.worldgen.VerticalAnchor;
import net.vampirestudios.packwright.data.worldgen.WorldgenBlockState;
import net.vampirestudios.packwright.data.worldgen.material.MaterialCondition;
import net.vampirestudios.packwright.data.worldgen.material.MaterialRule;
import net.vampirestudios.packwright.data.worldgen.noise.DensityFunction;
import net.vampirestudios.packwright.data.worldgen.noise.DensityFunctions;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.Random;
import java.util.Set;

import static net.vampirestudios.geogenesis_dimensions.SeedMixer.fnvRandom;
import static net.vampirestudios.geogenesis_dimensions.SeedMixer.mix64;
import static net.vampirestudios.geogenesis_dimensions.SurfaceRuleGenerator.CELL_SIZE_XZ;
import static net.vampirestudios.geogenesis_dimensions.SurfaceRuleGenerator.CELL_SIZE_Y;
import static net.vampirestudios.geogenesis_dimensions.SurfaceRuleGenerator.MEGA_BASE_Y;
import static net.vampirestudios.geogenesis_dimensions.SurfaceRuleGenerator.MIN_Y;
import static net.vampirestudios.geogenesis_dimensions.SurfaceRuleGenerator.TOP_Y;
import static net.vampirestudios.geogenesis_dimensions.SurfaceRuleGenerator.canopyY;
import static net.vampirestudios.geogenesis_dimensions.SurfaceRuleGenerator.cloudY;
import static net.vampirestudios.geogenesis_dimensions.SurfaceRuleGenerator.hasBottomBoundary;
import static net.vampirestudios.geogenesis_dimensions.SurfaceRuleGenerator.hasTopBoundary;
import static net.vampirestudios.geogenesis_dimensions.SurfaceRuleGenerator.holdsFluid;
import static net.vampirestudios.geogenesis_dimensions.SurfaceRuleGenerator.iceLine;
import static net.vampirestudios.geogenesis_dimensions.WorldgenDsl.*;
import static net.vampirestudios.geogenesis_dimensions.WorldgenMath.clamp;
import static net.vampirestudios.packwright.data.worldgen.noise.DensityFunctions.mul;
import static net.vampirestudios.packwright.util.ResourceHelpers.vanillaId;

/**
 * Layered 26.4 material rules of a generated dimension: steep cliffs, underwater beds,
 * snowlines, noisy surface patches, 3D strata, bedrock and deep-stone transitions, the
 * built world's zone palettes, per-dimension ore veins, and the per-biome surface
 * palettes. Split out of {@link SurfaceRuleGenerator}, which builds the terrain density.
 */
final class SurfaceMaterialRules {
	private static final long FALLBACK_PALETTE_SALT = 0x5A17E3B42C91D6F0L;
	private static final long UNDERGROUND_SALT = 0x329BA17EC4480FD1L;
	private static final long SHAPE_MATERIAL_SALT = 0x6C1D8E2B94F37A05L;

	private static final OreVeinMineral[] ORE_VEIN_MINERALS = {
			new OreVeinMineral("iron_ore", "raw_iron_block"),
			new OreVeinMineral("copper_ore", "raw_copper_block"),
			new OreVeinMineral("gold_ore", "raw_gold_block"),
			new OreVeinMineral("coal_ore", "coal_block")
	};

	private SurfaceMaterialRules() {}

	// ---------------------------------------------------------------------
	// Layered 26.4 Material Rules (steep cliffs, underwater beds, snowline,
	// noisy patches, 3D strata, gradual bedrock & deep-stone transitions)
	// ---------------------------------------------------------------------

	static MaterialRule mainMaterialRule(
			TerrainShape shape,
			Set<TerrainTrait> traits,
			TerrainParameters parameters,
			DimensionFields fields,
			Map<Identifier, String> biomeIdToName,
			Map<Identifier, BiomeKind> biomeIdToKind,
			MaterialAssignment materials,
			long materialSeed,
			MaterialRule oreVein
	) {
		List<MaterialRule> rules = new ArrayList<>();
		addBoundaryRules(rules, shape);
		if (oreVein != null) {
			rules.add(oreVein);
		}
		if (shape == TerrainShape.MEGASTRUCTURE) {
			rules.add(megastructureMaterials(fields, biomeIdToKind, materials, materialSeed));
			return sequence(rules);
		}
		MaterialRule shapeRule = shapeMaterials(shape, parameters, fields, materials, materialSeed);
		if (shapeRule != null) {
			rules.add(shapeRule);
		}
		rules.add(surfaceRule(shape, traits, parameters, fields, biomeIdToName, biomeIdToKind, materials, materialSeed));
		rules.add(undergroundRule(traits, fields, biomeIdToName, biomeIdToKind, materials, materialSeed));
		return sequence(rules);
	}

	/**
	 * Materials a shape needs ahead of the biome surface rules: glacier ice above the ice line,
	 * cloud wool in the cloud deck, stalk and canopy blocks in megaflora worlds. Null for the rest.
	 */
	private static MaterialRule shapeMaterials(
			TerrainShape shape,
			TerrainParameters p,
			DimensionFields fields,
			MaterialAssignment materials,
			long materialSeed
	) {
		Random random = new Random(mix64(materialSeed ^ SHAPE_MATERIAL_SALT));
		return switch (shape) {
			case GLACIAL -> condition(
					MaterialCondition.yAbove(VerticalAnchor.absolute(iceLine(p)), 0, false),
					sequence(List.of(
							condition(stoneDepth(0, false, 0, SurfaceFace.FLOOR), block(state("snow_block"))),
							condition(MaterialCondition.noiseThreshold(fields.strataNoise, 0.5, 1.0, true), block(state("blue_ice"))),
							block(state("packed_ice"))
					))
			);
			case CLOUD_SEA -> {
				int cy = cloudY(p);
				yield condition(
						MaterialCondition.yAbove(VerticalAnchor.absolute(cy - 7), 0, false),
						condition(
								MaterialCondition.not(MaterialCondition.yAbove(VerticalAnchor.absolute(cy + 7), 0, false)),
								condition(
										// Just below the peaks' threshold, so peak flanks stay rock
										MaterialCondition.noiseThreshold(fields.peakNoiseId, -10.0, 0.16),
										sequence(List.of(
												condition(MaterialCondition.noiseThreshold(fields.surfacePatchNoise, 0.42, 1.0),
														block(state("light_gray_wool"))),
												block(state("white_wool"))
										))
								)
						)
				);
			}
			case MEGAFLORA -> {
				boolean mushrooms = materials.woodIndices().length == 0 || random.nextFloat() < 0.5f;
				WorldgenBlockState stalk;
				WorldgenBlockState cap;
				WorldgenBlockState capTop;
				if (mushrooms) {
					stalk = state("mushroom_stem");
					cap = random.nextBoolean() ? state("red_mushroom_block") : state("brown_mushroom_block");
					capTop = cap;
				} else {
					stalk = WorldgenBlockState.blockState(MaterialAllocator.shapeBlockId(
							net.vampirestudios.geogenesis_dimensions.block.MaterialShape.LOG, materials.primaryWood()))
							.property("axis", "y");
					cap = WorldgenBlockState.blockState(MaterialAllocator.shapeBlockId(
							net.vampirestudios.geogenesis_dimensions.block.MaterialShape.LEAVES, materials.primaryLeaves()))
							.property("persistent", true);
					capTop = state("moss_block");
				}
				yield sequence(List.of(
						condition(
								MaterialCondition.noiseThreshold(fields.stalkNoiseId, 0.52, 10.0),
								condition(MaterialCondition.yAbove(VerticalAnchor.absolute(p.terrainBaseline() - 2), 0, false), block(stalk))
						),
						condition(
								MaterialCondition.noiseThreshold(fields.stalkNoiseId, 0.22, 0.52),
								condition(
										MaterialCondition.yAbove(VerticalAnchor.absolute(canopyY(p) - 6), 0, false),
										sequence(List.of(
												condition(stoneDepth(0, false, 0, SurfaceFace.FLOOR), block(capTop)),
												block(cap)
										))
								)
						)
				));
			}
			default -> null;
		};
	}

	/**
	 * The built world, zone by zone. The halls (and any biome without a zone palette) get tiled floors
	 * with carpet patches, brick walls and polished ceilings in the dimension's own stone; the other
	 * zones get fixed palettes. Solid stone below the first storey. The ceiling lights are placed on a
	 * grid by the zone's fixtures feature, not here.
	 */
	private static MaterialRule megastructureMaterials(
			DimensionFields fields,
			Map<Identifier, BiomeKind> biomeIdToKind,
			MaterialAssignment materials,
			long materialSeed
	) {
		Random random = new Random(mix64(materialSeed ^ SHAPE_MATERIAL_SALT));
		int stoneIndex = materials.primaryStone();
		WorldgenBlockState tiles = WorldgenBlockState.blockState(MaterialAllocator.shapeBlockId(
				net.vampirestudios.geogenesis_dimensions.block.MaterialShape.STONE_TILES, stoneIndex));
		WorldgenBlockState polished = WorldgenBlockState.blockState(MaterialAllocator.shapeBlockId(
				net.vampirestudios.geogenesis_dimensions.block.MaterialShape.POLISHED_STONE, stoneIndex));
		WorldgenBlockState bricks = WorldgenBlockState.blockState(MaterialAllocator.shapeBlockId(
				net.vampirestudios.geogenesis_dimensions.block.MaterialShape.STONE_BRICKS, stoneIndex));
		WorldgenBlockState carpet = choice(random,
				state("white_wool"), state("light_gray_wool"), state("yellow_terracotta"), state("smooth_quartz"));
		WorldgenBlockState base = stone(stoneIndex);

		List<MaterialRule> rules = new ArrayList<>();
		List<Identifier> biomeIds = biomeIdToKind.keySet().stream()
				.sorted(Comparator.comparing(Identifier::toString))
				.toList();
		for (Identifier biomeId : biomeIds) {
			ZoneMaterials zone = zoneMaterials(biomeIdToKind.get(biomeId), base);
			if (zone != null) {
				rules.add(condition(biome(biomeId), zone.rule(fields)));
			}
		}
		rules.add(new ZoneMaterials(tiles, carpet, polished, bricks, base).rule(fields));
		return sequence(rules);
	}

	/** Fixed palettes of the built world's zones; null for the halls, which use the dimension's stone. */
	private static ZoneMaterials zoneMaterials(BiomeKind kind, WorldgenBlockState base) {
		if (kind == null) return null;
		return switch (kind) {
			// White tile everywhere, pale stone underneath
			case POOLROOMS -> new ZoneMaterials(
					state("quartz_bricks"), state("smooth_quartz"), state("smooth_quartz"), state("quartz_bricks"), state("calcite"));
			// Worn grey carpet and stained brown walls
			case LIGHTS_OUT -> new ZoneMaterials(
					state("gray_wool"), state("light_gray_wool"), state("polished_andesite"), state("brown_terracotta"), base);
			// Bare concrete
			case PARKING_LEVEL -> new ZoneMaterials(
					state("gray_concrete"), state("light_gray_concrete"), state("smooth_stone"), state("light_gray_concrete"), base);
			// Tuff floors and ceilings, mud-brick walls
			case PIPE_WORKS -> new ZoneMaterials(
					state("tuff_bricks"), state("polished_tuff"), state("polished_tuff"), state("mud_bricks"), base);
			// Dark server-vault floor tiles, polished blackstone ceilings, deepslate brick walls
			case SERVER_VAULTS -> new ZoneMaterials(
					state("deepslate_tiles"), state("polished_deepslate"), state("polished_blackstone"), state("deepslate_bricks"), base);
			// Pale dead-mall diorite concourse, calcite ceilings, warm terracotta storefronts
			case ATRIUM_MALL -> new ZoneMaterials(
					state("polished_diorite"), state("smooth_quartz"), state("calcite"), state("terracotta"), base);
			// Quiet wooden archive floors, polished andesite ceilings, stone-brick stack walls
			case ARCHIVE_STACKS -> new ZoneMaterials(
					state("oak_planks"), state("stripped_dark_oak_log"), state("polished_andesite"), state("stone_bricks"), base);
			// Plush crimson hotel carpet, pale ceilings, dark-oak wainscoted walls
			case LIMINAL_HOTEL -> new ZoneMaterials(
					state("red_wool"), state("brown_wool"), state("smooth_quartz"), state("dark_oak_planks"), base);
			default -> null;
		};
	}

	/** One zone's floor (with noise patches of a second block), ceiling, walls and the solid fill below. */
	private record ZoneMaterials(
			WorldgenBlockState floor,
			WorldgenBlockState floorPatch,
			WorldgenBlockState ceiling,
			WorldgenBlockState walls,
			WorldgenBlockState below
	) {
		MaterialRule rule(DimensionFields fields) {
			return sequence(List.of(
					condition(stoneDepth(0, false, 0, SurfaceFace.FLOOR), sequence(List.of(
							condition(MaterialCondition.noiseThreshold(fields.surfacePatchNoise, 0.3, 1.0), block(floorPatch)),
							block(floor)
					))),
					condition(stoneDepth(0, false, 0, SurfaceFace.CEILING), block(ceiling)),
					condition(MaterialCondition.yAbove(VerticalAnchor.absolute(MEGA_BASE_Y - 3), 0, false), block(walls)),
					block(below)
			));
		}
	}

	private static void addBoundaryRules(List<MaterialRule> rules, TerrainShape shape) {
		if (hasBottomBoundary(shape)) {
			rules.add(condition(
					MaterialCondition.verticalGradient(
							"bedrock_floor",
							VerticalAnchor.aboveBottom(0),
							VerticalAnchor.aboveBottom(5)
					),
					block(vanillaId("bedrock"))
			));
		}
		if (hasTopBoundary(shape)) {
			rules.add(condition(
					MaterialCondition.not(MaterialCondition.verticalGradient(
							"bedrock_roof",
							VerticalAnchor.belowTop(5),
							VerticalAnchor.belowTop(0)
					)),
					block(vanillaId("bedrock"))
			));
		}
	}

	private static MaterialRule surfaceRule(
			TerrainShape shape,
			Set<TerrainTrait> traits,
			TerrainParameters parameters,
			DimensionFields fields,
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

			Random paletteRandom = fnvRandom(materialSeed, biomeId.toString());
			SurfacePalette palette = surfacePalette(
					shape, traits, kind, entry.getValue(), stoneIndex, altStoneIndex, paletteRandom
			);

			String layerKey = palette.key() + "|" + shape + "|" + surfaceMode(shape, kind)
					+ "|" + (kind == BiomeKind.BADLANDS) + "|" + supportsSnowline(kind);
			MaterialRule layers = sharedLayers.computeIfAbsent(
					layerKey,
					ignored -> surfaceLayersFor(shape, kind, parameters, fields, palette)
			);
			rules.add(condition(biome(biomeId), layers));
		}

		Random fallbackRandom = new Random(mix64(materialSeed ^ FALLBACK_PALETTE_SALT));
		SurfacePalette fallback = fallbackPalette(shape, traits, materials.primaryStone(), materials.deepStone(), fallbackRandom);
		rules.add(surfaceLayersFor(shape, null, parameters, fields, fallback));
		return sequence(rules);
	}

	private static MaterialRule surfaceLayersFor(
			TerrainShape shape,
			BiomeKind kind,
			TerrainParameters parameters,
			DimensionFields fields,
			SurfacePalette palette
	) {
		List<MaterialRule> rules = new ArrayList<>();
		SurfaceMode mode = surfaceMode(shape, kind);

		// Steep cliffs expose bare cliff stone or badlands strata instead of stretched grass!
		if (kind == BiomeKind.BADLANDS) {
			rules.add(condition(
					MaterialCondition.steep(),
					MaterialRule.bandlands()
			));
		} else {
			rules.add(condition(
					MaterialCondition.steep(),
					condition(
							stoneDepth(0, true, 1, SurfaceFace.FLOOR),
							supportedBlock(palette.cliff(), palette)
					)
			));
		}

		if (mode.floor()) {
			MaterialRule floor = floorSurfaceLayers(kind, parameters, fields, palette, holdsFluid(shape));
			if (mode.floorUsesPreliminarySurface()) {
				rules.add(condition(abovePreliminarySurface(), floor));
			} else {
				rules.add(floor);
			}
		}

		if (mode.ceiling()) {
			rules.add(ceilingSurfaceLayers(fields, palette));
		}

		return sequence(rules);
	}

	private static MaterialRule floorSurfaceLayers(
			BiomeKind kind,
			TerrainParameters parameters,
			DimensionFields fields,
			SurfacePalette palette,
			boolean hasWater
	) {
		List<MaterialRule> topRules = new ArrayList<>();

		// High-altitude snowline on cold/temperate/alpine peaks
		if (supportsSnowline(kind)) {
			int snowY = clamp(parameters.surfaceY() + (kind == BiomeKind.ALPINE || kind == BiomeKind.TUNDRA ? 16 : 54), 96, 224);
			topRules.add(condition(
					MaterialCondition.yAbove(VerticalAnchor.absolute(snowY), 1, false),
					condition(
							MaterialCondition.noiseThreshold(fields.surfacePatchNoise, -0.35, 1.0),
							block(state("snow_block"))
					)
			));
		}

		// Badlands terracotta bands
		if (kind == BiomeKind.BADLANDS) {
			topRules.add(condition(
					MaterialCondition.yAbove(VerticalAnchor.absolute(parameters.seaLevel() + 14), 1, false),
					MaterialRule.bandlands()
			));
		}

		// Underwater bed replacement (sand/gravel/clay/mud below sea level instead of grass!)
		if (hasWater && !palette.underwater().equals(palette.top())) {
			topRules.add(condition(
					MaterialCondition.not(MaterialCondition.water(-1, 0, false)),
					supportedBlock(palette.underwater(), palette)
			));
		}

		// Noisy organic secondary surface patch (e.g. moss/podzol/coarse dirt/calcite/sculk)
		if (!palette.secondaryTop().equals(palette.top())) {
			topRules.add(condition(
					MaterialCondition.noiseThreshold(fields.surfacePatchNoise, 0.28, 1.0),
					supportedBlock(palette.secondaryTop(), palette)
			));
		}
		topRules.add(supportedBlock(palette.top(), palette));

		List<MaterialRule> fillerRules = new ArrayList<>();
		if (hasWater && !palette.underwater().equals(palette.filler())) {
			fillerRules.add(condition(
					MaterialCondition.not(MaterialCondition.water(-2, 0, false)),
					supportedBlock(palette.underwater(), palette)
			));
		}
		fillerRules.add(supportedBlock(palette.filler(), palette));

		return sequence(List.of(
				condition(stoneDepth(0, false, 0, SurfaceFace.FLOOR), sequence(topRules)),
				condition(stoneDepth(0, true, 2, SurfaceFace.FLOOR), sequence(fillerRules))
		));
	}

	private static MaterialRule ceilingSurfaceLayers(DimensionFields fields, SurfacePalette palette) {
		// Ceiling layers hang over open space by definition, so gravity blocks always use their settled form
		List<MaterialRule> ceilTop = new ArrayList<>();
		if (!palette.secondaryTop().equals(palette.ceiling())) {
			ceilTop.add(condition(
					MaterialCondition.noiseThreshold(fields.surfacePatchNoise, 0.35, 1.0),
					block(settledForm(palette.secondaryTop(), palette))
			));
		}
		ceilTop.add(block(settledForm(palette.ceiling(), palette)));

		return sequence(List.of(
				condition(stoneDepth(0, false, 0, SurfaceFace.CEILING), sequence(ceilTop)),
				condition(stoneDepth(0, true, 1, SurfaceFace.CEILING), supportedBlock(palette.filler(), palette))
		));
	}

	// ---------------------------------------------------------------------
	// Gravity-block support (no sand/gravel generated over air)
	// ---------------------------------------------------------------------

	/**
	 * Vanilla gravity blocks the palettes use, mapped to the vanilla block that replaces them where they
	 * would hang over air. An empty value means "use the palette's cliff stone".
	 */
	private static final Map<WorldgenBlockState, String> SETTLED_FORMS = Map.of(
			state("sand"), "sandstone",
			state("suspicious_sand"), "sandstone",
			state("red_sand"), "red_sandstone",
			state("gravel"), "",
			state("suspicious_gravel"), ""
	);

	private static boolean isFallingBlock(WorldgenBlockState state) {
		return SETTLED_FORMS.containsKey(state);
	}

	/** The non-falling stand-in for {@code state}; non-gravity blocks are returned unchanged. */
	private static WorldgenBlockState settledForm(WorldgenBlockState state, SurfacePalette palette) {
		String vanillaReplacement = SETTLED_FORMS.get(state);
		if (vanillaReplacement == null) return state;
		if (!vanillaReplacement.isEmpty()) return state(vanillaReplacement);
		return isFallingBlock(palette.cliff()) ? state("stone") : palette.cliff();
	}

	/**
	 * Places {@code state}, swapping a gravity block for its settled form wherever the block directly
	 * below is open (the same ON_CEILING guard vanilla puts under its sand and gravel). Without this,
	 * thin sheets, overhangs and island undersides generate unsupported sand that collapses into
	 * hundreds of falling-block entities the moment a neighbour updates.
	 */
	private static MaterialRule supportedBlock(WorldgenBlockState state, SurfacePalette palette) {
		if (!isFallingBlock(state)) return block(state);
		return sequence(List.of(
				condition(stoneDepth(0, false, 0, SurfaceFace.CEILING), block(settledForm(state, palette))),
				block(state)
		));
	}

	private static MaterialRule undergroundRule(
			Set<TerrainTrait> traits,
			DimensionFields fields,
			Map<Identifier, String> biomeIdToName,
			Map<Identifier, BiomeKind> biomeIdToKind,
			MaterialAssignment materials,
			long materialSeed
	) {
		List<MaterialRule> rules = new ArrayList<>();

		// Wavy 3D geological strata bands for STRATIFIED dimensions!
		if (traits.contains(TerrainTrait.STRATIFIED) && materials.hasAccentStones()) {
			Random strataRandom = new Random(mix64(materialSeed ^ UNDERGROUND_SALT));
			int upper = materials.accentStone(strataRandom.nextInt(1_000_000));
			int midBand = materials.accentStone(strataRandom.nextInt(1_000_000) + 1);
			int lower = materials.deepStone();
			rules.add(condition(
					MaterialCondition.noiseThreshold(fields.strataNoise, 0.32, 0.68, true),
					block(stone(upper))
			));
			rules.add(condition(
					MaterialCondition.noiseThreshold(fields.strataNoise, -0.52, -0.22, true),
					block(stone(midBand))
			));
			rules.add(condition(
					MaterialCondition.verticalGradient("strata_deep", VerticalAnchor.absolute(-36), VerticalAnchor.absolute(-16)),
					block(stone(lower))
			));
		}

		// Biome-specific bedrock/stone flavor for cave, rocky, volcanic, and exotic biomes
		for (Map.Entry<Identifier, String> entry : sortedBiomeEntries(biomeIdToName)) {
			Identifier biomeId = entry.getKey();
			BiomeKind kind = biomeIdToKind.get(biomeId);
			if (!usesBiomeStone(kind)) continue;

			int stoneIndex = materials.hasAccentStones()
					? materials.accentStone(stableIndex(biomeId))
					: materials.primaryStone();
			rules.add(condition(biome(biomeId), block(stone(stoneIndex))));
		}

		// Gradual organic transition from primary stone to deep stone around Y=-8..+16
		rules.add(condition(
				MaterialCondition.verticalGradient(
						"deep_stone_gradient",
						VerticalAnchor.absolute(-8),
						VerticalAnchor.absolute(16)
				),
				block(stone(materials.deepStone()))
		));
		// Required trailing fallback rule in 26.4 (replaces removed default_block)
		rules.add(block(stone(materials.primaryStone())));
		return sequence(rules);
	}

	private static boolean supportsSnowline(BiomeKind kind) {
		if (kind == null) return false;
		return switch (kind) {
			case ALPINE, ALPINE_MEADOW, TUNDRA, BOREAL_FOREST, STONY_BARRENS, HEATH -> true;
			default -> false;
		};
	}

	// ---------------------------------------------------------------------
	// Ore veins (26.4 OreVeinMaterialRule using upscale)
	// ---------------------------------------------------------------------

	static MaterialRule oreVeinRule(
			RuntimeResourcePack rrp,
			String dimensionPath,
			TerrainShape shape,
			TerrainParameters p,
			MaterialAssignment materials,
			long materialSeed
	) {
		int[] band = oreVeinBand(shape, p);
		int minY = band[0];
		int maxY = band[1];
		if (maxY - minY < 24) {
			return null;
		}

		Random random = fnvRandom(materialSeed, "ore_vein");
		OreVeinMineral mineral = ORE_VEIN_MINERALS[random.nextInt(ORE_VEIN_MINERALS.length)];
		int fillerStone = materials.hasAccentStones()
				? materials.accentStone(random.nextInt(1_000_000))
				: materials.deepStone();

		DensityFunction y = DensityFunctions.reference(vanillaId("y"));
		DensityFunction toggle = DensityFunctions.cache(
				veinField(rrp, dimensionPath, "vein_toggle", random, -8, 1.5, y, minY, maxY, 0.0)
		);
		DensityFunction ridgeA = veinField(rrp, dimensionPath, "vein_a", random, -7, 4.0, y, minY, maxY, 1.0);
		DensityFunction ridgeB = veinField(rrp, dimensionPath, "vein_b", random, -7, 4.0, y, minY, maxY, 1.0);
		Identifier gapNoise = DimensionFields.registerNoise(rrp, dimensionPath, "vein_gap", random, -5, 1.0);

		DensityFunction mask = DensityFunctions.cache(DensityFunctions.rangeChoice(
				toggle,
				-0.4,
				0.4,
				constant(-1.0),
				sub(constant(0.08), max(abs(ridgeA), abs(ridgeB)))
		));
		DensityFunction edgeFade = add(
				mul(DensityFunctions.clamp(min(sub(constant(maxY), y), sub(y, constant(minY))), 0.0, 20.0), constant(0.01)),
				constant(-0.2)
		);
		DensityFunction density = DensityFunctions.rangeChoice(
				y,
				minY,
				maxY,
				DensityFunctions.rangeChoice(
						mask,
						0.0,
						1_000_000.0,
						DensityFunctions.rangeChoice(
								add(sub(toggle, constant(0.4)), edgeFade),
								0.0,
								1_000_000.0,
								constant(0.7),
								constant(-1.0)
						),
						constant(-1.0)
				),
				constant(-1.0)
		);
		DensityFunction richness = add(DensityFunctions.clamp(abs(toggle), 0.4, 0.6), constant(-0.3));
		DensityFunction fillerGap = sub(constant(-0.3), DensityFunctions.noise(gapNoise, 1.0, 1.0));

		return MaterialRule.oreVein(
				WorldgenBlockState.blockState(vanillaId(mineral.ore())),
				WorldgenBlockState.blockState(vanillaId(mineral.rawBlock())),
				stone(fillerStone),
				0.02F,
				density,
				richness,
				fillerGap
		);
	}

	private static int[] oreVeinBand(TerrainShape shape, TerrainParameters p) {
		return switch (shape) {
			case SURFACE, DUAL_SURFACE, LAYERED, ISOLATED_LAYERS, SINKHOLE, CLOUD_SEA, DRAINED_OCEAN,
			     GLACIAL, MEGAFLORA, SUBMERGED, LUNAR, MIRROR, RINGWORLD -> new int[] {MIN_Y + 6, p.surfaceY() - 16};
			case CAVERNOUS, INTERIOR, POCKETED, TUBULAR, CELLULAR -> new int[] {MIN_Y + 8, TOP_Y - 24};
			case CEILING -> new int[] {p.ceilingY(), TOP_Y - 8};
			case FLOATING_ISLANDS, FRAGMENTED, COLUMNAR, VOID, PLANETOIDS ->
					new int[] {p.islandCenterY() - p.islandHalfHeight(), p.islandCenterY() + p.islandHalfHeight()};
			// Veins run through the solid ground under the built storeys.
			case MEGASTRUCTURE -> new int[] {MIN_Y + 8, MEGA_BASE_Y - 6};
		};
	}

	private static DensityFunction veinField(
			RuntimeResourcePack rrp,
			String dimensionPath,
			String key,
			Random random,
			int baseOctave,
			double scale,
			DensityFunction y,
			int minY,
			int maxY,
			double outsideBand
	) {
		Identifier id = DimensionFields.registerNoise(rrp, dimensionPath, key, random, baseOctave, 1.0);
		return upscale(
				DensityFunctions.rangeChoice(
						y,
						minY,
						maxY,
						DensityFunctions.noise(id, scale, scale),
						constant(outsideBand)
				),
				DensityFunctions.UpscaleMode.INTERPOLATE_LINEAR,
				CELL_SIZE_XZ,
				CELL_SIZE_Y
		);
	}

	// ---------------------------------------------------------------------
	// Surface palettes (5-block palettes: top, secondaryTop, filler, ceiling, cliff, underwater)
	// ---------------------------------------------------------------------

	private static SurfaceMode surfaceMode(TerrainShape shape, BiomeKind kind) {
		boolean caveBiome = kind != null && kind.category() == BiomeKind.Category.CAVE;
		if (caveBiome) {
			return new SurfaceMode(true, true, false);
		}
		return switch (shape) {
			case SURFACE, SINKHOLE, DRAINED_OCEAN, GLACIAL, SUBMERGED, LUNAR, MIRROR -> new SurfaceMode(true, false, true);
			case CEILING -> new SurfaceMode(false, true, false);
			case DUAL_SURFACE -> new SurfaceMode(true, true, false);
			case CAVERNOUS, INTERIOR, POCKETED, TUBULAR, CELLULAR, MEGASTRUCTURE -> new SurfaceMode(true, true, false);
			case FLOATING_ISLANDS, FRAGMENTED, COLUMNAR, VOID, PLANETOIDS, RINGWORLD -> new SurfaceMode(true, true, false);
			// Ground under clouds and canopies sits below the top surface, so it can't wait for it.
			case LAYERED, ISOLATED_LAYERS, CLOUD_SEA, MEGAFLORA -> new SurfaceMode(true, true, false);
		};
	}

	private static boolean usesBiomeStone(BiomeKind kind) {
		if (kind == null) return false;
		return switch (kind.category()) {
			case CAVE, ROCKY, VOLCANIC, EXOTIC -> true;
			default -> false;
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
		WorldgenBlockState cliffStone = stone(stoneIndex);
		return switch (kind.category()) {
			case ARID -> aridPalette(kind, stoneIndex, altStoneIndex, random);
			case WETLAND -> new SurfacePalette(
					choice(random, state("grass_block"), state("mud")),
					choice(random, state("mud"), state("moss_block"), state("clay")),
					choice(random, state("mud"), state("dirt"), state("clay")),
					state("mud"),
					cliffStone,
					choice(random, state("mud"), state("clay"))
			);
			case OCEAN, FRESHWATER -> waterPalette(kind, stoneIndex, random);
			case COAST -> coastPalette(kind, stoneIndex, altStoneIndex, random);
			case ROCKY -> rockyPalette(kind, stoneIndex, altStoneIndex, random);
			case CAVE -> cavePalette(kind, stoneIndex, altStoneIndex, random);
			case VOLCANIC -> volcanicPalette(kind, stoneIndex, altStoneIndex, random);
			case EXOTIC -> exoticPalette(kind, stoneIndex, altStoneIndex, random);
			case FOREST -> forestPalette(kind, cliffStone, random);
			case GRASSLAND -> grasslandPalette(kind, traits, cliffStone, random);
		};
	}

	private static SurfacePalette aridPalette(BiomeKind kind, int stoneIndex, int altStoneIndex, Random random) {
		return switch (kind) {
			case SAND_DESERT -> {
				boolean red = random.nextFloat() < 0.25f;
				WorldgenBlockState sand = state(red ? "red_sand" : "sand");
				WorldgenBlockState sandstone = state(red ? "red_sandstone" : "sandstone");
				yield new SurfacePalette(sand, sandstone, sandstone, sandstone, sandstone, sand);
			}
			case SALT_FLATS -> new SurfacePalette(
					state("calcite"), state("smooth_quartz"), state("calcite"),
					state("calcite"), stone(stoneIndex), state("sand")
			);
			case ASH_BARRENS -> new SurfacePalette(
					choice(random, state("blackstone"), state("basalt"), state("tuff")),
					state("tuff"),
					choice(random, state("basalt"), stone(altStoneIndex)),
					state("basalt"), state("blackstone"), state("gravel")
			);
			case GLASS_FIELDS -> new SurfacePalette(
					state("sand"), state("calcite"), state("sandstone"),
					state("calcite"), stone(stoneIndex), state("sand")
			);
			case BADLANDS -> new SurfacePalette(
					state("red_sand"), state("terracotta"), state("red_sandstone"),
					state("terracotta"), state("terracotta"), state("red_sand")
			);
			// Old sea floor: sand with dead coral reefs, clay beneath, salt where the last pools dried
			case DRY_SEABED -> new SurfacePalette(
					state("sand"),
					choice(random, state("dead_brain_coral_block"), state("dead_tube_coral_block"),
							state("dead_horn_coral_block"), state("calcite")),
					choice(random, state("sandstone"), state("clay")),
					state("sandstone"), stone(stoneIndex), state("clay")
			);
			default -> rockyPalette(kind, stoneIndex, altStoneIndex, random);
		};
	}

	private static SurfacePalette waterPalette(BiomeKind kind, int stoneIndex, Random random) {
		if (kind == BiomeKind.FROZEN_OCEAN) {
			return new SurfacePalette(
					state("gravel"), state("snow_block"), state("packed_ice"),
					state("packed_ice"), state("packed_ice"), state("gravel")
			);
		}
		if (kind == BiomeKind.REEF || kind == BiomeKind.TROPICAL_OCEAN) {
			return new SurfacePalette(
					state("sand"), state("calcite"), state("sand"),
					state("sandstone"), stone(stoneIndex), state("sand")
			);
		}
		if (kind == BiomeKind.BRINE_SEA || kind == BiomeKind.ABYSSAL_SEA || kind == BiomeKind.DEEP_OCEAN) {
			return new SurfacePalette(
					state("gravel"), state("deepslate"), state("clay"),
					state("deepslate"), state("deepslate"), state("gravel")
			);
		}
		return new SurfacePalette(
				choice(random, state("sand"), state("gravel")),
				state("clay"), state("gravel"),
				stone(stoneIndex), stone(stoneIndex), state("sand")
		);
	}

	private static SurfacePalette coastPalette(BiomeKind kind, int stoneIndex, int altStoneIndex, Random random) {
		return switch (kind) {
			case BEACH, DUNE_COAST -> new SurfacePalette(
					state("sand"), state("sandstone"), state("sand"),
					state("sandstone"), state("sandstone"), state("sand")
			);
			case ROCKY_COAST -> new SurfacePalette(
					stone(stoneIndex), state("gravel"), stone(altStoneIndex),
					stone(stoneIndex), stone(stoneIndex), state("gravel")
			);
			default -> new SurfacePalette(
					state("sand"), state("gravel"), state("sand"),
					stone(stoneIndex), stone(stoneIndex), state("sand")
			);
		};
	}

	private static SurfacePalette rockyPalette(BiomeKind kind, int stoneIndex, int altStoneIndex, Random random) {
		if (kind == BiomeKind.ALPINE) {
			return new SurfacePalette(
					state("snow_block"), stone(stoneIndex), stone(altStoneIndex),
					stone(stoneIndex), stone(stoneIndex), state("gravel")
			);
		}
		if (kind == BiomeKind.VOLCANIC_HIGHLANDS) {
			return new SurfacePalette(
					state("basalt"), state("blackstone"), stone(stoneIndex),
					state("basalt"), state("blackstone"), state("gravel")
			);
		}
		if (kind == BiomeKind.GLACIER) {
			return new SurfacePalette(
					state("snow_block"), state("blue_ice"), state("packed_ice"),
					state("packed_ice"), state("packed_ice"), state("gravel")
			);
		}
		return new SurfacePalette(
				stone(stoneIndex),
				choice(random, state("gravel"), state("tuff"), state("calcite"), stone(altStoneIndex)),
				stone(altStoneIndex),
				stone(stoneIndex),
				stone(stoneIndex),
				state("gravel")
		);
	}

	private static SurfacePalette cavePalette(BiomeKind kind, int stoneIndex, int altStoneIndex, Random random) {
		return switch (kind) {
			case LUSH_CAVES, ROOT_CAVES -> new SurfacePalette(
					state("moss_block"), state("clay"), state("rooted_dirt"),
					state("moss_block"), stone(stoneIndex), state("clay")
			);
			case DRIPSTONE_CAVES -> new SurfacePalette(
					state("dripstone_block"), stone(stoneIndex), state("tuff"),
					state("dripstone_block"), stone(stoneIndex), state("gravel")
			);
			case CRYSTAL_CAVES, GEODE_GARDEN -> new SurfacePalette(
					state("calcite"), state("amethyst_block"), state("smooth_basalt"),
					state("calcite"), state("smooth_basalt"), state("calcite")
			);
			case FUNGAL_CAVES -> new SurfacePalette(
					state("mycelium"), state("moss_block"), state("rooted_dirt"),
					state("moss_block"), stone(altStoneIndex), state("mud")
			);
			case SHADOW_CAVES -> new SurfacePalette(
					state("sculk"), state("deepslate"), state("deepslate"),
					state("sculk"), state("deepslate"), state("deepslate")
			);
			default -> rockyPalette(kind, stoneIndex, altStoneIndex, random);
		};
	}

	private static SurfacePalette volcanicPalette(BiomeKind kind, int stoneIndex, int altStoneIndex, Random random) {
		return switch (kind) {
			case BASALT_FIELDS, LAVA_DELTAS -> new SurfacePalette(
					state("basalt"), state("magma_block"), state("blackstone"),
					state("basalt"), state("basalt"), state("magma_block")
			);
			case BRIMSTONE_BARRENS -> new SurfacePalette(
					state("blackstone"), state("tuff"), state("basalt"),
					state("blackstone"), state("basalt"), state("magma_block")
			);
			case EMBER_WASTES -> new SurfacePalette(
					state("netherrack"), state("blackstone"), state("netherrack"),
					state("netherrack"), state("blackstone"), state("magma_block")
			);
			default -> new SurfacePalette(
					state("basalt"), stone(stoneIndex), state("blackstone"),
					state("basalt"), state("blackstone"), state("magma_block")
			);
		};
	}

	private static SurfacePalette exoticPalette(BiomeKind kind, int stoneIndex, int altStoneIndex, Random random) {
		return switch (kind) {
			case CHORUS_WASTES, VOID_WASTES -> new SurfacePalette(
					state("end_stone"), stone(stoneIndex), state("end_stone"),
					stone(altStoneIndex), stone(stoneIndex), state("end_stone")
			);
			case OBSIDIAN_FIELDS -> new SurfacePalette(
					state("blackstone"), state("obsidian"), stone(altStoneIndex),
					state("blackstone"), state("obsidian"), state("obsidian")
			);
			case CRYSTAL_GARDEN -> new SurfacePalette(
					state("calcite"), state("amethyst_block"), state("smooth_basalt"),
					state("calcite"), state("smooth_basalt"), state("calcite")
			);
			case ASTRAL_MEADOW -> new SurfacePalette(
					state("grass_block"), state("moss_block"), state("dirt"),
					stone(stoneIndex), stone(stoneIndex), state("sand")
			);
			// Pale dust over dark bedrock, never sand: nothing here should fall
			case LUNAR_REGOLITH -> new SurfacePalette(
					choice(random, state("calcite"), state("light_gray_concrete"), state("smooth_basalt")),
					choice(random, state("tuff"), state("smooth_basalt"), state("gray_concrete")),
					state("tuff"),
					state("smooth_basalt"), stone(stoneIndex), state("tuff")
			);
			case CLOUD_FIELDS -> new SurfacePalette(
					state("white_wool"), state("light_gray_wool"), state("white_wool"),
					state("white_wool"), state("snow_block"), state("white_wool")
			);
			case LIMINAL_HALLS, POOLROOMS, LIGHTS_OUT, PARKING_LEVEL, PIPE_WORKS,
					SERVER_VAULTS, ATRIUM_MALL, ARCHIVE_STACKS, LIMINAL_HOTEL -> new SurfacePalette(
					state("smooth_quartz"), state("yellow_terracotta"), state("smooth_stone"),
					state("smooth_quartz"), state("smooth_stone"), state("smooth_stone")
			);
			default -> rockyPalette(kind, stoneIndex, altStoneIndex, random);
		};
	}

	private static SurfacePalette forestPalette(BiomeKind kind, WorldgenBlockState cliffStone, Random random) {
		return switch (kind) {
			case FUNGAL_FOREST -> new SurfacePalette(
					state("mycelium"), state("moss_block"), state("dirt"),
					cliffStone, cliffStone, state("mud")
			);
			case LUMINOUS_FOREST -> new SurfacePalette(
					state("moss_block"), state("grass_block"), state("rooted_dirt"),
					state("moss_block"), cliffStone, state("clay")
			);
			case SHADOW_FOREST -> new SurfacePalette(
					state("podzol"), state("moss_block"), state("rooted_dirt"),
					cliffStone, cliffStone, state("mud")
			);
			case DRY_FOREST -> new SurfacePalette(
					state("grass_block"), state("coarse_dirt"), state("dirt"),
					cliffStone, cliffStone, state("sand")
			);
			case BOREAL_FOREST, AUTUMN_FOREST -> new SurfacePalette(
					state("grass_block"), state("podzol"), state("dirt"),
					cliffStone, cliffStone, state("gravel")
			);
			case MANGROVE_FOREST, FLOODED_FOREST -> new SurfacePalette(
					state("mud"), state("grass_block"), state("mud"),
					cliffStone, cliffStone, state("mud")
			);
			default -> new SurfacePalette(
					state("grass_block"),
					choice(random, state("moss_block"), state("podzol"), state("coarse_dirt")),
					topsoilFiller(random),
					cliffStone, cliffStone, state("sand")
			);
		};
	}

	private static SurfacePalette grasslandPalette(
			BiomeKind kind,
			Set<TerrainTrait> traits,
			WorldgenBlockState cliffStone,
			Random random
	) {
		if (kind == BiomeKind.TUNDRA) {
			return new SurfacePalette(
					state("snow_block"), state("grass_block"), state("dirt"),
					cliffStone, cliffStone, state("gravel")
			);
		}
		if (kind == BiomeKind.ALPINE_MEADOW) {
			return new SurfacePalette(
					state("grass_block"), state("snow_block"), state("dirt"),
					cliffStone, cliffStone, state("gravel")
			);
		}
		if (kind == BiomeKind.SAVANNA || kind == BiomeKind.STEPPE || traits.contains(TerrainTrait.DUNED)) {
			return new SurfacePalette(
					state("grass_block"), state("coarse_dirt"), state("dirt"),
					cliffStone, cliffStone, state("sand")
			);
		}
		return new SurfacePalette(
				state("grass_block"),
				choice(random, state("moss_block"), state("coarse_dirt"), state("grass_block")),
				topsoilFiller(random),
				cliffStone, cliffStone, state("sand")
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
			return aridPalette(BiomeKind.SAND_DESERT, stoneIndex, altStoneIndex, random);
		}
		if (containsAny(name, "marsh", "swamp", "bog", "fen", "mire")) {
			return new SurfacePalette(state("mud"), state("clay"), state("mud"), stone(stoneIndex), stone(stoneIndex), state("mud"));
		}
		if (containsAny(name, "frost", "frozen", "snow", "ice", "tundra")) {
			return rockyPalette(BiomeKind.ALPINE, stoneIndex, altStoneIndex, random);
		}
		if (containsAny(name, "infernal", "ember", "brimstone", "basalt", "volcanic")) {
			return volcanicPalette(BiomeKind.BASALT_FIELDS, stoneIndex, altStoneIndex, random);
		}
		if (containsAny(name, "void", "end", "chorus", "starless")) {
			return exoticPalette(BiomeKind.VOID_WASTES, stoneIndex, altStoneIndex, random);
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
		WorldgenBlockState cliff = stone(stoneIndex);
		if (shape == TerrainShape.CAVERNOUS || shape == TerrainShape.INTERIOR
				|| shape == TerrainShape.POCKETED || shape == TerrainShape.TUBULAR
				|| shape == TerrainShape.CELLULAR) {
			return rockyPalette(BiomeKind.STONY_BARRENS, stoneIndex, altStoneIndex, random);
		}
		if (shape == TerrainShape.VOID) {
			return exoticPalette(BiomeKind.VOID_WASTES, stoneIndex, altStoneIndex, random);
		}
		if (shape == TerrainShape.LUNAR) {
			return exoticPalette(BiomeKind.LUNAR_REGOLITH, stoneIndex, altStoneIndex, random);
		}
		if (shape == TerrainShape.GLACIAL) {
			return rockyPalette(BiomeKind.GLACIER, stoneIndex, altStoneIndex, random);
		}
		if (shape == TerrainShape.DRAINED_OCEAN) {
			return aridPalette(BiomeKind.DRY_SEABED, stoneIndex, altStoneIndex, random);
		}
		if (traits.contains(TerrainTrait.DUNED)) {
			return aridPalette(BiomeKind.SAND_DESERT, stoneIndex, altStoneIndex, random);
		}
		return new SurfacePalette(
				state("grass_block"), state("moss_block"), topsoilFiller(random),
				cliff, cliff, state("sand")
		);
	}

	private static WorldgenBlockState topsoilFiller(Random random) {
		return choice(random, state("dirt"), state("rooted_dirt"), state("coarse_dirt"));
	}

	private record SurfaceMode(boolean floor, boolean ceiling, boolean floorUsesPreliminarySurface) {}

	private record SurfacePalette(
			WorldgenBlockState top,
			WorldgenBlockState secondaryTop,
			WorldgenBlockState filler,
			WorldgenBlockState ceiling,
			WorldgenBlockState cliff,
			WorldgenBlockState underwater
	) {
		private SurfacePalette {
			Objects.requireNonNull(top, "top");
			Objects.requireNonNull(secondaryTop, "secondaryTop");
			Objects.requireNonNull(filler, "filler");
			Objects.requireNonNull(ceiling, "ceiling");
			Objects.requireNonNull(cliff, "cliff");
			Objects.requireNonNull(underwater, "underwater");
		}

		private String key() {
			return top + "|" + secondaryTop + "|" + filler + "|" + ceiling + "|" + cliff + "|" + underwater;
		}
	}

	private record OreVeinMineral(String ore, String rawBlock) {}
}
