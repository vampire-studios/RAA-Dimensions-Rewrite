package net.vampirestudios.geogenesis_dimensions.tree;

import com.mojang.serialization.MapCodec;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.level.levelgen.feature.foliageplacers.FoliagePlacer;
import net.minecraft.world.level.levelgen.feature.foliageplacers.FoliagePlacerType;
import net.minecraft.world.level.levelgen.feature.treedecorators.TreeDecoratorType;
import net.minecraft.world.level.levelgen.feature.trunkplacers.TrunkPlacer;
import net.minecraft.world.level.levelgen.feature.trunkplacers.TrunkPlacerType;
import net.vampirestudios.geogenesis_dimensions.mixin.FoliagePlacerTypeAccessor;
import net.vampirestudios.geogenesis_dimensions.mixin.TreeDecoratorTypeAccessor;
import net.vampirestudios.geogenesis_dimensions.mixin.TrunkPlacerTypeAccessor;

import static net.vampirestudios.geogenesis_dimensions.GeogenesisDimensions.modId;

/**
 * Registers the mod's custom trunk placer, foliage placer and tree decorator types. They are
 * referenced from the generated tree features as {@code geogenesis_dimensions:<name>}.
 */
public final class GeogenesisTreePlacers {
	public static final TrunkPlacerType<CrownBranchingTrunkPlacer> CROWN_BRANCHING_TRUNK =
			trunk("crown_branching_trunk_placer", CrownBranchingTrunkPlacer.CODEC);
	public static final TrunkPlacerType<TwistingTrunkPlacer> TWISTING_TRUNK =
			trunk("twisting_trunk_placer", TwistingTrunkPlacer.CODEC);

	public static final FoliagePlacerType<DomeFoliagePlacer> DOME_FOLIAGE =
			foliage("dome_foliage_placer", DomeFoliagePlacer.CODEC);
	public static final FoliagePlacerType<TieredFoliagePlacer> TIERED_FOLIAGE =
			foliage("tiered_foliage_placer", TieredFoliagePlacer.CODEC);
	public static final FoliagePlacerType<WeepingFoliagePlacer> WEEPING_FOLIAGE =
			foliage("weeping_foliage_placer", WeepingFoliagePlacer.CODEC);

	public static final TreeDecoratorType<LeafSupportDecorator> LEAF_SUPPORT = Registry.register(
			BuiltInRegistries.TREE_DECORATOR_TYPE,
			modId("leaf_support"),
			TreeDecoratorTypeAccessor.geogenesis_dimensions$create(LeafSupportDecorator.CODEC)
	);

	private GeogenesisTreePlacers() {
	}

	/** Forces class loading, which registers every placer type. Call once from mod init. */
	public static void init() {
	}

	private static <P extends TrunkPlacer> TrunkPlacerType<P> trunk(String path, MapCodec<P> codec) {
		return Registry.register(BuiltInRegistries.TRUNK_PLACER_TYPE, modId(path), TrunkPlacerTypeAccessor.geogenesis_dimensions$create(codec));
	}

	private static <P extends FoliagePlacer> FoliagePlacerType<P> foliage(String path, MapCodec<P> codec) {
		return Registry.register(BuiltInRegistries.FOLIAGE_PLACER_TYPE, modId(path), FoliagePlacerTypeAccessor.geogenesis_dimensions$create(codec));
	}
}
