package net.vampirestudios.geogenesis_dimensions;

import net.minecraft.resources.Identifier;
import net.vampirestudios.geogenesis_dimensions.material.MaterialAssignment;
import net.vampirestudios.packwright.api.RuntimeResourcePack;
import net.vampirestudios.packwright.data.worldgen.IntProvider;
import net.vampirestudios.packwright.data.worldgen.WorldgenBlockState;
import net.vampirestudios.packwright.data.worldgen.feature.BlockStateProvider;
import net.vampirestudios.packwright.data.worldgen.feature.Feature;
import net.vampirestudios.packwright.data.worldgen.feature.Features;
import net.vampirestudios.packwright.data.worldgen.feature.PlacedFeature;
import net.vampirestudios.packwright.data.worldgen.feature.builders.TreeFeatureBuilder;
import net.vampirestudios.packwright.data.worldgen.feature.foliage.TreeFoliagePlacer;
import net.vampirestudios.packwright.data.worldgen.feature.tree.root.MangroveRootPlacement;
import net.vampirestudios.packwright.data.worldgen.feature.tree.root.TreeRootPlacer;
import net.vampirestudios.packwright.data.worldgen.feature.tree.size.TreeFeatureSize;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

import static net.vampirestudios.geogenesis_dimensions.GeogenesisDimensions.modId;

/**
 * Registers dimension-specific trees using the wood and foliage materials
 * assigned to each generated dimension.
 *
 * <p>Each wood material receives one placed feature. If that wood has multiple
 * leaf variants, the placed feature chooses between configured tree variants
 * that all share the same trunk material. The initial tree shape and stride are
 * derived from the dimension's unique suffix, so dimensions do not all cycle
 * through the available shapes in the same order.</p>
 */
final class DimensionFeatures {

	private static final String TREE_HEIGHTMAP = "MOTION_BLOCKING_NO_LEAVES";

	private static final PlacedFeature.Offset BLOCK_BELOW =
			new PlacedFeature.Offset(0, -1, 0);

	private static final List<Identifier> ADDITIONAL_TREE_GROUND = List.of(
			vanilla("grass_block"),
			vanilla("moss_block"),
			vanilla("mycelium"),
			vanilla("mud"),
			vanilla("clay")
	);

	private static final PlacedFeature.AnyOfPredicate VALID_TREE_GROUND =
			new PlacedFeature.AnyOfPredicate(List.of(
					new PlacedFeature.MatchingBlockTagPredicate(
							"minecraft:dirt",
							BLOCK_BELOW
					),
					new PlacedFeature.MatchingBlocksPredicate(
							ADDITIONAL_TREE_GROUND,
							BLOCK_BELOW
					)
			));

	private DimensionFeatures() {
	}

	/**
	 * Registers all tree features belonging to a dimension.
	 *
	 * <p>Each wood material always gets its primary leaves, and rare extra
	 * leaf variants are grouped behind the same placed feature using the same
	 * trunk material with a different foliage {@code mat}.</p>
	 *
	 * @param rrp          runtime pack receiving the generated features
	 * @param uniqueSuffix suffix used to produce dimension-unique identifiers
	 * @param materials    material assignment for the dimension
	 * @return identifiers of the registered placed features
	 */
	static Identifier[] registerTrees(
			RuntimeResourcePack rrp,
			String uniqueSuffix,
			MaterialAssignment materials
	) {
		Objects.requireNonNull(rrp, "rrp");
		Objects.requireNonNull(uniqueSuffix, "uniqueSuffix");
		Objects.requireNonNull(materials, "materials");

		if (uniqueSuffix.isBlank()) {
			throw new IllegalArgumentException("Tree feature suffix cannot be blank");
		}

		GeogenesisDimensionsConfig.TreeSettings treeSettings = GeogenesisDimensionsConfig.active().treeSettings();
		if (!treeSettings.customTreesEnabled()) {
			return new Identifier[0];
		}

		int treeCount = materials.woodIndices().length;

		List<Identifier> placedFeatureIds = new ArrayList<>();
		int shapeSeed = uniqueSuffix.hashCode();
		int shapeOffset = Math.floorMod(
				shapeSeed,
				TreeShape.count()
		);
		int shapeStride = TreeShape.strideFor(shapeSeed);

		for (int materialIndex = 0; materialIndex < treeCount; materialIndex++) {
			TreeShape shape = TreeShape.fromIndex(
					shapeOffset + materialIndex * shapeStride
			);

			int[] leafVariants = materials.leavesForWood(materialIndex);
			List<Identifier> leafVariantFeatures = new ArrayList<>();
			for (int leafVariantIndex = 0; leafVariantIndex < leafVariants.length; leafVariantIndex++) {
				leafVariantFeatures.add(registerTreeFeature(
						rrp,
						uniqueSuffix + "_" + materialIndex + "_" + leafVariantIndex,
						materials.wood(materialIndex),
						leafVariants[leafVariantIndex],
						shape
				));
			}
			placedFeatureIds.add(registerTreeSelector(
					rrp,
					uniqueSuffix + "_" + materialIndex,
					leafVariantFeatures,
					treeSettings.scalePlacementCount(shape.placementCount())
			));
		}

		return placedFeatureIds.toArray(Identifier[]::new);
	}

	private static Identifier registerTreeFeature(
			RuntimeResourcePack rrp,
			String uniqueSuffix,
			int woodIndex,
			int leavesIndex,
			TreeShape shape
	) {
		Identifier featureId = id("tree_" + uniqueSuffix);

		rrp.addFeature(
				featureId,
				createTreeFeature(woodIndex, leavesIndex, shape)
		);

		return featureId;
	}

	private static Identifier registerTreeSelector(
			RuntimeResourcePack rrp,
			String uniqueSuffix,
			List<Identifier> featureIds,
			int placementCount
	) {
		Identifier placedFeatureId = id("tree_" + uniqueSuffix + "_placed");
		if (featureIds.size() == 1) {
			rrp.addPlacedFeature(
					placedFeatureId,
					createTreePlacement(featureIds.get(0), placementCount)
			);
			return placedFeatureId;
		}

		Identifier selectorId = id("tree_" + uniqueSuffix + "_selector");
		var selector = Features.weightedRandomSelector();
		for (Identifier featureId : featureIds) {
			selector.feature(PlacedFeature.placedReference(featureId), 1);
		}

		rrp.addFeature(selectorId, selector.build());
		rrp.addPlacedFeature(
				placedFeatureId,
				createTreePlacement(selectorId, placementCount)
		);

		return placedFeatureId;
	}

	private static Feature createTreeFeature(
			int woodIndex,
			int leavesIndex,
			TreeShape shape
	) {
		Identifier logId = net.vampirestudios.geogenesis_dimensions.material.MaterialAllocator.logBlockId(woodIndex);
		Identifier leavesId = net.vampirestudios.geogenesis_dimensions.material.MaterialAllocator.leavesBlockId(leavesIndex);
		WorldgenBlockState trunkState = trunkState(woodIndex);
		WorldgenBlockState foliageState = foliageState(leavesIndex);
		BlockStateProvider trunkProvider =
				BlockStateProvider.simple(trunkState);

		BlockStateProvider foliageProvider =
				BlockStateProvider.simple(foliageState);

		return createTreeShape(shape, trunkProvider, logId, leavesId)
				.trunkProvider(trunkProvider)
				.foliageProvider(foliageProvider)
				.ignoreVines()
				.build();
	}

	private static PlacedFeature createTreePlacement(Identifier featureId, int placementCount) {
		/*
		 * WORLD_SURFACE_WG treats leaves from previously generated trees as
		 * terrain, which can make later trees generate on top of canopies.
		 *
		 * MOTION_BLOCKING_NO_LEAVES matches vanilla tree placement behavior
		 * and resolves the terrain surface without treating leaves as ground.
		 */
		return PlacedFeature.placedReference(featureId)
				.count(placementCount)
				.inSquare()
				.heightmap(TREE_HEIGHTMAP)
				.surfaceWaterDepthFilter(0)
				.blockPredicateFilter(VALID_TREE_GROUND)
				.biomeFilter();
	}

	private static TreeFeatureBuilder createTreeShape(
			TreeShape shape,
			BlockStateProvider rootProvider,
			Identifier logId,
			Identifier leavesId
	) {
		return switch (shape) {
			case BASIC_BLOB -> simpleTree(logId, leavesId)
					.straightTrunk(4, 2, 0)
					.blobFoliage(
							constant(2),
							constant(0),
							3
					);
			case POPLAR -> Features.poplarTree(
					logId,
					leavesId
			);
			case PINE -> simpleTree(logId, leavesId)
					.straightTrunk(7, 3, 1)
					.pineFoliage(
							constant(2),
							constant(0),
							uniform(3, 5)
					);

			case ACACIA -> simpleTree(logId, leavesId)
					.forkingTrunk(5, 2, 2)
					.acaciaFoliage(
							constant(2),
							constant(0)
					);

			case BENT_BLOB -> simpleTree(logId, leavesId)
					.bendingTrunk(
							5,
							2,
							1,
							2,
							uniform(1, 3)
					)
					.blobFoliage(
							constant(2),
							constant(0),
							2
					);

			case FANCY -> simpleTree(logId, leavesId)
					.fancyTrunk(4, 3, 1)
					.fancyFoliage(
							constant(2),
							constant(1),
							4
					)
					.minimumSize(
							TreeFeatureSize.twoLayers(0, 0, 0)
					);

			case GIANT_JUNGLE -> simpleTree(logId, leavesId)
					.giantTrunk(7, 2, 1)
					.megaJungleFoliage(
							constant(2),
							constant(0),
							3
					)
					.minimumSize(
							TreeFeatureSize.twoLayers(1, 1, 2)
					);

			case MEGA_JUNGLE -> simpleTree(logId, leavesId)
					.megaJungleTrunk(8, 3, 1)
					.megaJungleFoliage(
							constant(2),
							constant(0),
							4
					)
					.minimumSize(
							TreeFeatureSize.twoLayers(1, 1, 2)
					);

			case DARK_OAK -> simpleTree(logId, leavesId)
					.darkOakTrunk(6, 2, 1)
					.foliagePlacer(
							TreeFoliagePlacer.darkOak(
									constant(0),
									constant(0)
							)
					)
					.minimumSize(
							TreeFeatureSize.twoLayers(1, 1, 0)
					);

			case CHERRY -> simpleTree(logId, leavesId)
					.cherryTrunk(
							6,
							2,
							1,
							uniform(1, 3),
							uniform(2, 5),
							uniform(-4, -2),
							uniform(-1, 1)
					)
					.cherryFoliage(
							constant(4),
							constant(0),
							uniform(4, 6),
							0.25F,
							0.35F,
							0.55F,
							0.35F
					)
					.minimumSize(
							TreeFeatureSize.twoLayers(1, 0, 2)
					);

			case BRANCHING_SPRUCE -> simpleTree(logId, leavesId)
					.upwardsBranchingTrunk(
							5,
							2,
							1,
							uniform(2, 5),
							0.55F,
							uniform(1, 2),
							List.of(leavesId)
					)
					.spruceFoliage(
							constant(2),
							constant(0),
							uniform(3, 6)
					)
					.minimumSize(
							TreeFeatureSize.twoLayers(2, 0, 2)
					);

			case RANDOM_CANOPY -> simpleTree(logId, leavesId)
					.straightTrunk(5, 1, 2)
					.randomSpreadFoliage(
							constant(3),
							constant(0),
							4,
							96
					)
					.minimumSize(
							TreeFeatureSize.twoLayers(1, 0, 2)
					);

			case JUNGLE_BUSH -> simpleTree(logId, leavesId)
					.straightTrunk(2, 1, 0)
					.bushFoliage(
							constant(2),
							constant(0),
							2
					)
					.minimumSize(
							TreeFeatureSize.twoLayers(0, 0, 1)
					);

			case MANGROVE -> simpleTree(logId, leavesId)
					.bendingTrunk(
							4,
							2,
							1,
							2,
							uniform(1, 2)
					)
					.blobFoliage(
							constant(2),
							constant(0),
							3
					)
					.rootPlacer(mangroveRoots(rootProvider))
					.minimumSize(
							TreeFeatureSize.twoLayers(1, 0, 2)
					);

			case FORKING_PINE -> simpleTree(logId, leavesId)
					.forkingTrunk(6, 3, 1)
					.pineFoliage(
							constant(2),
							constant(0),
							uniform(2, 4)
					)
					.minimumSize(
							TreeFeatureSize.threeLayers(
									1,
									1,
									0,
									1,
									2
							)
					)
					.shelfMushrooms(0.12F);

			case GIANT_DARK_OAK -> simpleTree(logId, leavesId)
					.giantTrunk(5, 2, 2)
					.foliagePlacer(
							TreeFoliagePlacer.darkOak(
									constant(1),
									constant(0)
							)
					)
					.minimumSize(
							TreeFeatureSize.twoLayers(1, 1, 1)
					);

			case TALL_POPLAR -> simpleTree(logId, leavesId)
					.poplarTrunk(
							9,
							4,
							1,
							uniform(2, 5),
							uniform(1, 3)
					)
					.randomSpreadFoliage(
							constant(2),
							constant(0),
							5,
							128
					)
					.minimumSize(
							TreeFeatureSize.twoLayers(2, 0, 2)
					);

			case ROOTED_CHERRY -> simpleTree(logId, leavesId)
					.cherryTrunk(
							5,
							2,
							1,
							uniform(2, 3),
							uniform(2, 3),
							uniform(-3, -1),
							uniform(-1, 1)
					)
					.randomSpreadFoliage(
							constant(2),
							constant(0),
							2,
							96
					)
					.rootPlacer(mangroveRoots(rootProvider))
					.minimumSize(
							TreeFeatureSize.threeLayers(
									1,
									2,
									0,
									1,
									2
							)
					);

			case WIDE_BRANCHING -> simpleTree(logId, leavesId)
					.upwardsBranchingTrunk(
							7,
							3,
							1,
							uniform(3, 7),
							0.7F,
							uniform(1, 3),
							List.of(leavesId)
					)
					.randomSpreadFoliage(
							constant(3),
							constant(0),
							3,
							160
					)
					.minimumSize(
							TreeFeatureSize.twoLayers(1, 0, 3)
					);

			case BENT_BUSH -> simpleTree(logId, leavesId)
					.bendingTrunk(
							3,
							2,
							1,
							1,
							uniform(2, 4)
					)
					.bushFoliage(
							constant(2),
							constant(0),
							3
					)
					.minimumSize(
							TreeFeatureSize.twoLayers(0, 0, 1)
					)
					.shelfMushrooms(0.08F);

			case FANCY_DARK_OAK -> simpleTree(logId, leavesId)
					.fancyTrunk(6, 4, 2)
					.foliagePlacer(
							TreeFoliagePlacer.darkOak(
									constant(1),
									constant(0)
							)
					)
					.minimumSize(
							TreeFeatureSize.threeLayers(
									1,
									2,
									1,
									1,
									2
							)
					);

			case MEGA_PINE -> simpleTree(logId, leavesId)
					.megaJungleTrunk(10, 4, 2)
					.megaPineFoliage(
							constant(1),
							constant(0),
							uniform(4, 7)
					)
					.minimumSize(
							TreeFeatureSize.twoLayers(2, 0, 2)
					);

			case CHERRY_CANOPY -> simpleTree(logId, leavesId)
					.straightTrunk(4, 2, 0)
					.cherryFoliage(
							constant(4),
							constant(0),
							uniform(4, 5),
							0.4F,
							0.2F,
							0.7F,
							0.45F
					)
					.minimumSize(
							TreeFeatureSize.twoLayers(1, 0, 1)
					);

			case ROOTED_FORK -> simpleTree(logId, leavesId)
					.forkingTrunk(4, 2, 2)
					.blobFoliage(
							constant(3),
							constant(0),
							2
					)
					.rootPlacer(mangroveRoots(rootProvider))
					.minimumSize(
							TreeFeatureSize.twoLayers(1, 0, 2)
					)
					.shelfMushrooms(0.1F);

			/*
			 * Additional variants
			 */

			case TALL_SPRUCE -> simpleTree(logId, leavesId)
					.straightTrunk(10, 4, 1)
					.spruceFoliage(
							constant(2),
							constant(0),
							uniform(5, 8)
					)
					.minimumSize(
							TreeFeatureSize.twoLayers(2, 0, 3)
					);

			case GIANT_MEGA_PINE -> simpleTree(logId, leavesId)
					.giantTrunk(9, 3, 1)
					.megaPineFoliage(
							constant(1),
							constant(0),
							uniform(5, 8)
					)
					.minimumSize(
							TreeFeatureSize.twoLayers(2, 1, 3)
					);

			case WEEPING_CHERRY -> simpleTree(logId, leavesId)
					.cherryTrunk(
							7,
							3,
							1,
							uniform(2, 3),
							uniform(3, 6),
							uniform(-5, -2),
							uniform(-2, 1)
					)
					.randomSpreadFoliage(
							constant(3),
							constant(0),
							5,
							192
					)
					.minimumSize(
							TreeFeatureSize.threeLayers(
									1,
									2,
									0,
									2,
									3
							)
					);

			case FLOWERING_CANOPY -> simpleTree(logId, leavesId)
					.fancyTrunk(5, 3, 2)
					.cherryFoliage(
							constant(5),
							constant(0),
							uniform(4, 6),
							0.3F,
							0.4F,
							0.65F,
							0.45F
					)
					.minimumSize(
							TreeFeatureSize.threeLayers(
									1,
									2,
									1,
									1,
									2
							)
					);

			case BENT_PINE -> simpleTree(logId, leavesId)
					.bendingTrunk(
							7,
							3,
							1,
							2,
							uniform(2, 4)
					)
					.pineFoliage(
							constant(2),
							constant(0),
							uniform(4, 7)
					)
					.minimumSize(
							TreeFeatureSize.twoLayers(2, 0, 2)
					);

			case UMBRELLA_ACACIA -> simpleTree(logId, leavesId)
					.forkingTrunk(7, 3, 2)
					.acaciaFoliage(
							constant(3),
							constant(0)
					)
					.minimumSize(
							TreeFeatureSize.twoLayers(1, 0, 2)
					);

			case GIANT_CHERRY -> simpleTree(logId, leavesId)
					.giantTrunk(8, 3, 1)
					.cherryFoliage(
							constant(5),
							constant(0),
							uniform(4, 6),
							0.2F,
							0.3F,
							0.6F,
							0.4F
					)
					.minimumSize(
							TreeFeatureSize.twoLayers(2, 1, 3)
					);

			case MUSHROOM_POPLAR -> simpleTree(logId, leavesId)
					.poplarTrunk(
							8,
							3,
							1,
							uniform(2, 4),
							uniform(1, 2)
					)
					.blobFoliage(
							constant(3),
							constant(0),
							4
					)
					.minimumSize(
							TreeFeatureSize.twoLayers(1, 0, 2)
					)
					.shelfMushrooms(0.16F);
		};
	}

	private static TreeFeatureBuilder simpleTree(Identifier logId, Identifier leavesId) {
		return Features.simpleTree(
				logId,
				leavesId
		);
	}

	private static TreeRootPlacer mangroveRoots(
			BlockStateProvider rootProvider
	) {
		return TreeRootPlacer.mangrove(
				constant(0),
				rootProvider,
				new MangroveRootPlacement(
						List.of(
								vanilla("air"),
								vanilla("water"),
								vanilla("vine"),
								vanilla("snow"),
								vanilla("short_grass"),
								vanilla("tall_grass")
						),
						List.of(
								vanilla("dirt"),
								vanilla("mud"),
								vanilla("clay")
						),
						rootProvider,
						5,
						8,
						0.5F
				)
		);
	}

	private static WorldgenBlockState trunkState(int materialIndex) {
		return WorldgenBlockState
				.blockState(net.vampirestudios.geogenesis_dimensions.material.MaterialAllocator.logBlockId(materialIndex))
				.property("axis", "y");
	}

	private static WorldgenBlockState foliageState(int materialIndex) {
		return WorldgenBlockState
				.blockState(net.vampirestudios.geogenesis_dimensions.material.MaterialAllocator.leavesBlockId(materialIndex))
				.property("distance", 1)
				.property("persistent", false)
				.property("waterlogged", false);
	}

	private static IntProvider constant(int value) {
		return IntProvider.constant(value);
	}

	private static IntProvider uniform(int minimum, int maximum) {
		return IntProvider.uniform(minimum, maximum);
	}

	private static Identifier id(String path) {
		return modId(path);
	}

	private static Identifier vanilla(String path) {
		return Identifier.withDefaultNamespace(path);
	}

	private enum TreeShape {
		BASIC_BLOB(4),
		POPLAR(3),
		PINE(3),
		ACACIA(3),
		BENT_BLOB(4),
		FANCY(2),
		GIANT_JUNGLE(1),
		MEGA_JUNGLE(1),
		DARK_OAK(2),
		CHERRY(3),
		BRANCHING_SPRUCE(3),
		RANDOM_CANOPY(3),
		JUNGLE_BUSH(6),
		MANGROVE(3),
		FORKING_PINE(3),
		GIANT_DARK_OAK(1),
		TALL_POPLAR(2),
		ROOTED_CHERRY(2),
		WIDE_BRANCHING(2),
		BENT_BUSH(5),
		FANCY_DARK_OAK(1),
		MEGA_PINE(1),
		CHERRY_CANOPY(4),
		ROOTED_FORK(3),
		TALL_SPRUCE(2),
		GIANT_MEGA_PINE(1),
		WEEPING_CHERRY(2),
		FLOWERING_CANOPY(2),
		BENT_PINE(2),
		UMBRELLA_ACACIA(3),
		GIANT_CHERRY(1),
		MUSHROOM_POPLAR(2);

		private static final TreeShape[] VALUES = values();
		private final int placementCount;

		TreeShape(int placementCount) {
			this.placementCount = placementCount;
		}

		static TreeShape fromIndex(int index) {
			return VALUES[Math.floorMod(index, VALUES.length)];
		}

		static int count() {
			return VALUES.length;
		}

		int placementCount() {
			return placementCount;
		}

		static int strideFor(int seed) {
			int count = count();
			if (count <= 1) {
				return 1;
			}

			int stride = 1 + Math.floorMod(mix(seed), count - 1);
			while (gcd(stride, count) != 1) {
				stride++;
			}

			return stride;
		}

		private static int mix(int value) {
			value ^= value >>> 16;
			value *= 0x7feb352d;
			value ^= value >>> 15;
			value *= 0x846ca68b;
			value ^= value >>> 16;
			return value;
		}

		private static int gcd(int a, int b) {
			while (b != 0) {
				int remainder = a % b;
				a = b;
				b = remainder;
			}
			return Math.abs(a);
		}

	}
}
