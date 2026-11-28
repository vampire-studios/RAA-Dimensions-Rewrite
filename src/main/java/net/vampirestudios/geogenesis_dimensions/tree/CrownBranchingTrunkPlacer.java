package net.vampirestudios.geogenesis_dimensions.tree;

import com.mojang.serialization.Codec;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.util.valueproviders.IntProvider;
import net.minecraft.util.valueproviders.IntProviders;
import net.minecraft.util.valueproviders.UniformInt;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.block.RotatedPillarBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.feature.TreeFeature;
import net.minecraft.world.level.levelgen.feature.foliageplacers.FoliagePlacer.FoliageAttachment;
import net.minecraft.world.level.levelgen.feature.trunkplacers.TrunkPlacer;
import net.minecraft.world.level.levelgen.feature.trunkplacers.TrunkPlacerType;

import java.util.ArrayList;
import java.util.List;
import java.util.function.BiConsumer;
import java.util.function.Function;

/**
 * A straight 1x1 trunk with a few short branches spiralling around its upper part. Each branch
 * angles upward and ends in its own small crown, so the tree reads as a broad, layered canopy
 * held up by clearly visible logs, while the lower trunk always stays bare.
 */
public class CrownBranchingTrunkPlacer extends TrunkPlacer {
	public static final MapCodec<CrownBranchingTrunkPlacer> CODEC = RecordCodecBuilder.mapCodec(i -> trunkPlacerParts(i)
			.and(i.group(
					IntProviders.codec(1, 6).fieldOf("branch_count").forGetter(p -> p.branchCount),
					IntProviders.codec(1, 5).fieldOf("branch_length").forGetter(p -> p.branchLength),
					Codec.floatRange(0.2F, 0.9F).fieldOf("branch_start").forGetter(p -> p.branchStart)
			))
			.apply(i, CrownBranchingTrunkPlacer::new));

	private final IntProvider branchCount;
	private final IntProvider branchLength;
	/** Fraction of the trunk height where the lowest branch may start. */
	private final float branchStart;

	public CrownBranchingTrunkPlacer(
			int baseHeight,
			int heightRandA,
			int heightRandB,
			IntProvider branchCount,
			IntProvider branchLength,
			float branchStart
	) {
		super(baseHeight, heightRandA, heightRandB);
		this.branchCount = branchCount;
		this.branchLength = branchLength;
		this.branchStart = branchStart;
	}

	public static CrownBranchingTrunkPlacer of(
			int baseHeight,
			int heightRandA,
			int heightRandB,
			int minBranches,
			int maxBranches,
			int minBranchLength,
			int maxBranchLength,
			float branchStart
	) {
		return new CrownBranchingTrunkPlacer(
				baseHeight, heightRandA, heightRandB,
				UniformInt.of(minBranches, maxBranches),
				UniformInt.of(minBranchLength, maxBranchLength),
				branchStart
		);
	}

	@Override
	protected TrunkPlacerType<?> type() {
		return GeogenesisTreePlacers.CROWN_BRANCHING_TRUNK;
	}

	@Override
	public List<FoliageAttachment> placeTrunk(
			WorldGenLevel level,
			BiConsumer<BlockPos, BlockState> trunkSetter,
			RandomSource random,
			int treeHeight,
			BlockPos origin,
			TreeFeature tree
	) {
		placeBelowTrunkBlock(level, trunkSetter, random, origin.below(), tree);
		for (int y = 0; y < treeHeight; y++) {
			placeLog(level, trunkSetter, random, origin.above(y), tree);
		}

		List<FoliageAttachment> attachments = new ArrayList<>();
		attachments.add(new FoliageAttachment(origin.above(treeHeight), 0, false));

		int branches = branchCount.sample(random);
		int lowest = Math.max(TreeShapeRules.MIN_BARE_TRUNK + 1, Mth.floor(treeHeight * branchStart));
		int highest = Math.max(lowest, treeHeight - 2);
		Direction direction = Direction.Plane.HORIZONTAL.getRandomDirection(random);
		for (int b = 0; b < branches; b++) {
			int startY = branches == 1 ? highest : lowest + (highest - lowest) * b / (branches - 1);
			attachments.add(growBranch(level, trunkSetter, random, tree, origin.above(startY), direction, branchLength.sample(random)));
			// Spiral around the trunk so crowns don't pile up on one side
			direction = random.nextBoolean() ? direction.getClockWise() : direction.getOpposite();
		}
		return attachments;
	}

	private FoliageAttachment growBranch(
			WorldGenLevel level,
			BiConsumer<BlockPos, BlockState> trunkSetter,
			RandomSource random,
			TreeFeature tree,
			BlockPos start,
			Direction direction,
			int length
	) {
		Function<BlockState, BlockState> sideways = state -> state.trySetValue(RotatedPillarBlock.AXIS, direction.getAxis());
		BlockPos.MutableBlockPos cursor = start.mutable();
		for (int step = 1; step <= length; step++) {
			cursor.move(direction);
			placeLog(level, trunkSetter, random, cursor, tree, sideways);
			// Climb every other step so branches angle upward and stay face-connected
			if (step % 2 == 0 && step < length) {
				cursor.move(Direction.UP);
				placeLog(level, trunkSetter, random, cursor, tree);
			}
		}
		return new FoliageAttachment(cursor.above(), -1, false);
	}
}
