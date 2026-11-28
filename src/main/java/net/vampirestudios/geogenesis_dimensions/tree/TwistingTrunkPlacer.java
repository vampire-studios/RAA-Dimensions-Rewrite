package net.vampirestudios.geogenesis_dimensions.tree;

import com.mojang.serialization.Codec;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.util.RandomSource;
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

/**
 * A gnarled 1x1 trunk that rises straight for its lower third, then drifts sideways a few times
 * (each shift is a horizontal log, so the trunk stays connected) and can fork near the top into a
 * second, smaller crown. Total sideways drift is capped by {@code max_lean}.
 */
public class TwistingTrunkPlacer extends TrunkPlacer {
	public static final MapCodec<TwistingTrunkPlacer> CODEC = RecordCodecBuilder.mapCodec(i -> trunkPlacerParts(i)
			.and(i.group(
					Codec.floatRange(0.0F, 1.0F).fieldOf("lean_chance").forGetter(p -> p.leanChance),
					Codec.intRange(0, 4).fieldOf("max_lean").forGetter(p -> p.maxLean),
					Codec.floatRange(0.0F, 1.0F).fieldOf("fork_chance").forGetter(p -> p.forkChance)
			))
			.apply(i, TwistingTrunkPlacer::new));

	private final float leanChance;
	private final int maxLean;
	private final float forkChance;

	public TwistingTrunkPlacer(int baseHeight, int heightRandA, int heightRandB, float leanChance, int maxLean, float forkChance) {
		super(baseHeight, heightRandA, heightRandB);
		this.leanChance = leanChance;
		this.maxLean = maxLean;
		this.forkChance = forkChance;
	}

	@Override
	protected TrunkPlacerType<?> type() {
		return GeogenesisTreePlacers.TWISTING_TRUNK;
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

		BlockPos.MutableBlockPos cursor = origin.mutable();
		Direction lean = Direction.Plane.HORIZONTAL.getRandomDirection(random);
		int bareTrunk = Math.max(TreeShapeRules.MIN_BARE_TRUNK, treeHeight / 3);
		int leans = 0;
		// Column of the vertical log at each trunk level, so a fork always attaches to real trunk
		BlockPos[] trunkColumn = new BlockPos[treeHeight];

		for (int y = 0; y < treeHeight; y++) {
			cursor.setY(origin.getY() + y);
			placeLog(level, trunkSetter, random, cursor, tree);
			trunkColumn[y] = cursor.immutable();

			if (y >= bareTrunk && y < treeHeight - 2 && leans < maxLean && random.nextFloat() < leanChance) {
				if (random.nextInt(3) == 0) {
					lean = random.nextBoolean() ? lean.getClockWise() : lean.getCounterClockWise();
				}
				Direction.Axis axis = lean.getAxis();
				cursor.move(lean);
				placeLog(level, trunkSetter, random, cursor, tree, state -> state.trySetValue(RotatedPillarBlock.AXIS, axis));
				leans++;
			}
		}

		List<FoliageAttachment> attachments = new ArrayList<>();
		attachments.add(new FoliageAttachment(
				new BlockPos(cursor.getX(), origin.getY() + treeHeight, cursor.getZ()), 0, false));

		if (treeHeight >= 6 && random.nextFloat() < forkChance) {
			int forkLevel = Math.min(treeHeight - 1, Math.max(bareTrunk + 1, treeHeight - 3));
			attachments.add(growFork(level, trunkSetter, random, tree, trunkColumn[forkLevel], lean.getOpposite()));
		}
		return attachments;
	}

	private FoliageAttachment growFork(
			WorldGenLevel level,
			BiConsumer<BlockPos, BlockState> trunkSetter,
			RandomSource random,
			TreeFeature tree,
			BlockPos trunkLog,
			Direction direction
	) {
		Direction.Axis axis = direction.getAxis();
		BlockPos.MutableBlockPos fork = trunkLog.mutable();
		for (int step = 0; step < 2; step++) {
			fork.move(direction);
			placeLog(level, trunkSetter, random, fork, tree, state -> state.trySetValue(RotatedPillarBlock.AXIS, axis));
		}
		fork.move(Direction.UP);
		placeLog(level, trunkSetter, random, fork, tree);
		return new FoliageAttachment(fork.above(), -1, false);
	}
}
