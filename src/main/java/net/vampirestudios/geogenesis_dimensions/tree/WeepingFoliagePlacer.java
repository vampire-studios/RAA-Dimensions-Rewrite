package net.vampirestudios.geogenesis_dimensions.tree;

import com.mojang.serialization.Codec;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.util.RandomSource;
import net.minecraft.util.valueproviders.ConstantInt;
import net.minecraft.util.valueproviders.IntProvider;
import net.minecraft.util.valueproviders.IntProviders;
import net.minecraft.util.valueproviders.UniformInt;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.levelgen.feature.TreeFeature;
import net.minecraft.world.level.levelgen.feature.foliageplacers.FoliagePlacer;
import net.minecraft.world.level.levelgen.feature.foliageplacers.FoliagePlacerType;

/**
 * A low rounded crown with curtains of leaves hanging from its rim, willow-style. Strands only hang
 * from rim leaves that actually generated, and are cut short where they would get too far from the
 * trunk for the leaves to survive.
 */
public class WeepingFoliagePlacer extends FoliagePlacer {
	public static final MapCodec<WeepingFoliagePlacer> CODEC = RecordCodecBuilder.mapCodec(i -> foliagePlacerParts(i)
			.and(i.group(
					Codec.intRange(1, 4).fieldOf("height").forGetter(p -> p.height),
					IntProviders.codec(1, 4).fieldOf("hang_length").forGetter(p -> p.hangLength),
					Codec.floatRange(0.0F, 1.0F).fieldOf("hang_chance").forGetter(p -> p.hangChance)
			))
			.apply(i, WeepingFoliagePlacer::new));

	private final int height;
	private final IntProvider hangLength;
	private final float hangChance;

	public WeepingFoliagePlacer(IntProvider radius, IntProvider offset, int height, IntProvider hangLength, float hangChance) {
		super(radius, offset);
		this.height = height;
		this.hangLength = hangLength;
		this.hangChance = hangChance;
	}

	public static WeepingFoliagePlacer of(int radius, int height, int minHang, int maxHang, float hangChance) {
		return new WeepingFoliagePlacer(ConstantInt.of(radius), ConstantInt.of(0), height, UniformInt.of(minHang, maxHang), hangChance);
	}

	@Override
	protected FoliagePlacerType<?> type() {
		return GeogenesisTreePlacers.WEEPING_FOLIAGE;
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
		boolean doubleTrunk = attachment.doubleTrunk();
		BlockPos center = attachment.pos();

		int bottom = offset - foliageHeight + 1;
		for (int y = offset; y >= bottom; y--) {
			int rowRadius = (y == offset && foliageHeight > 1) ? Math.max(1, radius - 1) : radius;
			placeLeavesRow(level, foliageSetter, random, tree, center, rowRadius, y, doubleTrunk);
		}

		// Curtains hanging from the outer ring of the bottom row
		int extra = doubleTrunk ? 1 : 0;
		BlockPos.MutableBlockPos cursor = new BlockPos.MutableBlockPos();
		for (int dx = -radius; dx <= radius + extra; dx++) {
			for (int dz = -radius; dz <= radius + extra; dz++) {
				int ax = Math.abs(doubleTrunk && dx > 0 ? dx - 1 : dx);
				int az = Math.abs(doubleTrunk && dz > 0 ? dz - 1 : dz);
				if (!TreeShapeRules.onDiscRim(ax, az, radius) || random.nextFloat() >= hangChance) continue;

				cursor.setWithOffset(center, dx, bottom, dz);
				if (!foliageSetter.isSet(cursor)) continue;

				int reachLeft = TreeShapeRules.MAX_LEAF_REACH - (ax + az + Math.abs(bottom + 1));
				int length = Math.min(hangLength.sample(random), reachLeft);
				for (int k = 0; k < length; k++) {
					cursor.move(Direction.DOWN);
					if (!tryPlaceLeaf(level, foliageSetter, random, tree, cursor)) break;
				}
			}
		}
	}

	@Override
	public int foliageHeight(RandomSource random, int treeHeight, TreeFeature tree) {
		return Math.max(1, Math.min(height, treeHeight - TreeShapeRules.MIN_BARE_TRUNK));
	}

	@Override
	protected boolean shouldSkipLocation(RandomSource random, int dx, int y, int dz, int range, boolean doubleTrunk) {
		return TreeShapeRules.beyondLeafReach(dx, y, dz) || TreeShapeRules.outsideRoundedDisc(dx, dz, range);
	}
}
