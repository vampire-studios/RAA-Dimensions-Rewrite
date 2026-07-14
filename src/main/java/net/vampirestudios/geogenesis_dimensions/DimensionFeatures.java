package net.vampirestudios.geogenesis_dimensions;

import net.minecraft.resources.Identifier;
import net.vampirestudios.geogenesis_dimensions.material.MaterialAssignment;
import net.vampirestudios.packwright.api.RuntimeResourcePack;
import net.vampirestudios.packwright.data.worldgen.WorldgenBlockState;
import net.vampirestudios.packwright.data.worldgen.feature.BlockStateProvider;
import net.vampirestudios.packwright.data.worldgen.feature.Feature;
import net.vampirestudios.packwright.data.worldgen.feature.Features;
import net.vampirestudios.packwright.data.worldgen.feature.PlacedFeature;

/**
 * Custom trees per dimension, trunk/foliage colored from that dimension's own
 * {@link MaterialAssignment} (not vanilla trees_* feature reuse). One placed feature
 * is registered per wood/leaves pair, then biomes cycle through them so a dimension
 * can visibly contain multiple wood types.
 */
final class DimensionFeatures {

	private static final String MOD_ID = "geogenesis_dimensions";

	private DimensionFeatures() {}

	/** Registers this dimension's tree features + placements and returns the placed-feature ids to add per biome. */
	static Identifier[] registerTrees(RuntimeResourcePack rrp, String uniqueSuffix, MaterialAssignment materials) {
		int count = Math.min(materials.woodIndices().length, materials.leavesIndices().length);
		Identifier[] placedIds = new Identifier[count];
		for (int i = 0; i < count; i++) {
			placedIds[i] = registerTree(rrp, uniqueSuffix + "_" + i, materials.wood(i), materials.leaves(i));
		}
		return placedIds;
	}

	private static Identifier registerTree(RuntimeResourcePack rrp, String uniqueSuffix, int woodIndex, int leavesIndex) {
		Identifier logId = Identifier.fromNamespaceAndPath(MOD_ID, "material_log");
		Identifier leavesId = Identifier.fromNamespaceAndPath(MOD_ID, "material_leaves");

		WorldgenBlockState trunkState = WorldgenBlockState.blockState(logId).property("mat", woodIndex);
		WorldgenBlockState leavesState = WorldgenBlockState.blockState(leavesId).property("mat", leavesIndex);

		Feature tree = Features.simpleTree(logId, leavesId)
				.trunkProvider(BlockStateProvider.simple(trunkState))
				.foliageProvider(BlockStateProvider.simple(leavesState))
				.build();

		Identifier featureId = Identifier.fromNamespaceAndPath(MOD_ID, "tree_" + uniqueSuffix);
		rrp.addFeature(featureId, tree);

		// WORLD_SURFACE_WG counts leaves as ground, so earlier trees in the same
		// VEGETAL_DECORATION step were making later ones spawn on top of their canopies.
		// MOTION_BLOCKING_NO_LEAVES (vanilla's own tree heightmap) skips leaves, and the
		// dirt-tag check below matches vanilla's filteredByBlockSurvival gate so trees stop
		// spawning over stone/sand/water.
		PlacedFeature placed = PlacedFeature.placedReference(featureId)
				.count(4)
				.inSquare()
				.heightmap("MOTION_BLOCKING_NO_LEAVES")
				.surfaceWaterDepthFilter(0)
				.blockPredicateFilter(new PlacedFeature.MatchingBlockTagPredicate(
						"minecraft:dirt", new PlacedFeature.Offset(0, -1, 0)))
				.biomeFilter();

		Identifier placedId = Identifier.fromNamespaceAndPath(MOD_ID, "tree_" + uniqueSuffix + "_placed");
		rrp.addPlacedFeature(placedId, placed);

		return placedId;
	}
}
