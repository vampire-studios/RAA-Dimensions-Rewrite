package net.vampirestudios.geogenesis_dimensions.tree;

import com.mojang.serialization.Codec;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.minecraft.util.RandomSource;
import net.minecraft.util.valueproviders.ConstantInt;
import net.minecraft.util.valueproviders.IntProvider;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.levelgen.feature.TreeFeature;
import net.minecraft.world.level.levelgen.feature.foliageplacers.FoliagePlacer;
import net.minecraft.world.level.levelgen.feature.foliageplacers.FoliagePlacerType;

/**
 * A rounded, dome-shaped crown: widest just above its slightly tucked underside, tapering to a
 * rounded top, with a lightly ragged rim. Rows are round discs rather than vanilla's squares.
 */
public class DomeFoliagePlacer extends FoliagePlacer {
	public static final MapCodec<DomeFoliagePlacer> CODEC = RecordCodecBuilder.mapCodec(i -> foliagePlacerParts(i)
			.and(Codec.intRange(1, 8).fieldOf("height").forGetter(p -> p.height))
			.apply(i, DomeFoliagePlacer::new));

	private final int height;

	public DomeFoliagePlacer(IntProvider radius, IntProvider offset, int height) {
		super(radius, offset);
		this.height = height;
	}

	public static DomeFoliagePlacer of(int radius, int height) {
		return new DomeFoliagePlacer(ConstantInt.of(radius), ConstantInt.of(0), height);
	}

	@Override
	protected FoliagePlacerType<?> type() {
		return GeogenesisTreePlacers.DOME_FOLIAGE;
	}

	@Override
	protected void createFoliage(
			WorldGenLevel level,
			FoliageSetter foliageSetter,
			RandomSource random,
			TreeFeature tree,
			int maxFreeTreeHeight,
			FoliageAttachment attachment,
			int foliageHeight,
			int foliageRadius,
			int offset
	) {
		int radius = Math.max(1, foliageRadius + attachment.radiusOffsetXZ());
		int bottom = offset - foliageHeight + 1;
		for (int y = offset; y >= bottom; y--) {
			int rowRadius = rowRadius(radius, y - bottom, foliageHeight);
			placeLeavesRow(level, foliageSetter, random, tree, attachment.pos(), rowRadius, y, attachment.doubleTrunk());
		}
	}

	private static int rowRadius(int radius, int rowFromBottom, int height) {
		if (height <= 1) return radius;
		double t = rowFromBottom / (double) (height - 1); // 0 = bottom row, 1 = top row
		double profile = t <= 0.35
				? 0.85 + t * (0.15 / 0.35)
				: Math.sqrt(Math.max(0.0, 1.0 - Math.pow((t - 0.35) / 0.65, 2.0)));
		return Math.max(1, (int) Math.round(radius * profile));
	}

	@Override
	public int foliageHeight(RandomSource random, int treeHeight, TreeFeature tree) {
		// Never taller than the trunk minus its bare section, so logs always show beneath the dome
		return Math.max(1, Math.min(height, treeHeight - TreeShapeRules.MIN_BARE_TRUNK));
	}

	@Override
	protected boolean shouldSkipLocation(RandomSource random, int dx, int y, int dz, int range, boolean doubleTrunk) {
		if (TreeShapeRules.beyondLeafReach(dx, y, dz) || TreeShapeRules.outsideRoundedDisc(dx, dz, range)) {
			return true;
		}
		return range > 1 && TreeShapeRules.onDiscRim(dx, dz, range) && random.nextInt(5) == 0;
	}
}
