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
 * Conifer-style stacked tiers: a pointed tip, then separated leaf shelves that widen toward the
 * bottom, with bare trunk showing in the gaps between tiers. Meant for straight trunks, since the
 * tiers wrap around the trunk below the attachment.
 *
 * <p>The tier count adapts to the trunk: tiers that would cover the bottom of the trunk are dropped,
 * so the base of the trunk is always bare.</p>
 */
public class TieredFoliagePlacer extends FoliagePlacer {
	public static final MapCodec<TieredFoliagePlacer> CODEC = RecordCodecBuilder.mapCodec(i -> foliagePlacerParts(i)
			.and(i.group(
					Codec.intRange(1, 5).fieldOf("tiers").forGetter(p -> p.tiers),
					Codec.intRange(1, 3).fieldOf("tier_gap").forGetter(p -> p.tierGap)
			))
			.apply(i, TieredFoliagePlacer::new));

	/** Tip leaf plus the small cap row under it. */
	private static final int TIP_ROWS = 2;
	/** Each tier is a narrow row above a wide row. */
	private static final int ROWS_PER_TIER = 2;

	private final int tiers;
	private final int tierGap;

	public TieredFoliagePlacer(IntProvider radius, IntProvider offset, int tiers, int tierGap) {
		super(radius, offset);
		this.tiers = tiers;
		this.tierGap = tierGap;
	}

	public static TieredFoliagePlacer of(int radius, int tiers, int tierGap) {
		return new TieredFoliagePlacer(ConstantInt.of(radius), ConstantInt.of(0), tiers, tierGap);
	}

	@Override
	protected FoliagePlacerType<?> type() {
		return GeogenesisTreePlacers.TIERED_FOLIAGE;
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
		int tierCount = tiersFitting(foliageHeight);
		boolean doubleTrunk = attachment.doubleTrunk();

		int y = offset;
		placeLeavesRow(level, foliageSetter, random, tree, attachment.pos(), 0, y--, doubleTrunk);
		placeLeavesRow(level, foliageSetter, random, tree, attachment.pos(), 1, y--, doubleTrunk);

		for (int tier = 0; tier < tierCount; tier++) {
			y -= tierGap;
			int wide = 1 + Math.round((radius - 1) * (tier + 1) / (float) tierCount);
			placeLeavesRow(level, foliageSetter, random, tree, attachment.pos(), Math.max(1, wide - 1), y--, doubleTrunk);
			placeLeavesRow(level, foliageSetter, random, tree, attachment.pos(), wide, y--, doubleTrunk);
		}
	}

	private int tiersFitting(int foliageHeight) {
		int perTier = tierGap + ROWS_PER_TIER;
		return Math.max(1, Math.min(tiers, (foliageHeight - TIP_ROWS) / perTier));
	}

	@Override
	public int foliageHeight(RandomSource random, int treeHeight, TreeFeature tree) {
		int full = TIP_ROWS + tiers * (tierGap + ROWS_PER_TIER);
		int available = treeHeight - TreeShapeRules.MIN_BARE_TRUNK;
		return Math.max(TIP_ROWS + tierGap + ROWS_PER_TIER, Math.min(full, available));
	}

	@Override
	protected boolean shouldSkipLocation(RandomSource random, int dx, int y, int dz, int range, boolean doubleTrunk) {
		// Tiers sit around the trunk itself, so reach is measured sideways from the trunk column
		if (Math.abs(dx) + Math.abs(dz) >= TreeShapeRules.MAX_LEAF_REACH) return true;
		if (TreeShapeRules.outsideRoundedDisc(dx, dz, range)) return true;
		return range > 1 && TreeShapeRules.onDiscRim(dx, dz, range) && random.nextInt(4) == 0;
	}
}
