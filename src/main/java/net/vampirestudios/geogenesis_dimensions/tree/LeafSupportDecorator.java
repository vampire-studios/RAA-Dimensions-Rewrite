package net.vampirestudios.geogenesis_dimensions.tree;

import com.mojang.serialization.Codec;
import com.mojang.serialization.MapCodec;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.block.RotatedPillarBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.feature.treedecorators.TreeDecorator;
import net.minecraft.world.level.levelgen.feature.treedecorators.TreeDecoratorType;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * Grows hidden log branches inside a tree's canopy so that no leaf is more than
 * {@code max_leaf_distance} steps (counted through connected leaves, like {@code LeavesBlock} does)
 * from a log. Without this, large or ragged crowns leave outer leaves out of reach of the trunk;
 * the first block update nearby recomputes their distance and they decay, and the decay spreads.
 *
 * <p>Each pass finds the closest out-of-reach leaf and turns the chain of leaves leading to it from
 * the nearest log into a log branch, so branches stay connected to the trunk and read naturally
 * inside the crown. Leaf clusters not connected to any log get one log at their heart.</p>
 */
public class LeafSupportDecorator extends TreeDecorator {
	public static final MapCodec<LeafSupportDecorator> CODEC = Codec.intRange(1, 6)
			.optionalFieldOf("max_leaf_distance", 5)
			.xmap(LeafSupportDecorator::new, decorator -> decorator.maxLeafDistance);

	/** Safety cap on branches per tree; real canopies need only a handful. */
	private static final int MAX_BRANCHES = 32;

	private final int maxLeafDistance;

	public LeafSupportDecorator(int maxLeafDistance) {
		this.maxLeafDistance = maxLeafDistance;
	}

	@Override
	protected TreeDecoratorType<?> type() {
		return GeogenesisTreePlacers.LEAF_SUPPORT;
	}

	@Override
	public void place(Context context) {
		List<BlockPos> logs = context.logs();
		List<BlockPos> leaves = context.leaves();
		if (logs.isEmpty() || leaves.isEmpty()) return;

		BlockState logState = context.level().getBlockState(logs.get(0));
		if (!logState.hasProperty(RotatedPillarBlock.AXIS)) return;

		Set<BlockPos> leafSet = new LinkedHashSet<>(leaves.size());
		for (BlockPos leaf : leaves) leafSet.add(leaf.immutable());
		List<BlockPos> sources = new ArrayList<>(logs.size());
		for (BlockPos log : logs) sources.add(log.immutable());

		for (int branch = 0; branch < MAX_BRANCHES; branch++) {
			Map<BlockPos, Integer> distance = new HashMap<>();
			Map<BlockPos, BlockPos> parent = new HashMap<>();
			spreadFromLogs(sources, leafSet, distance, parent);

			BlockPos farLeaf = closestOutOfReach(leafSet, distance);
			if (farLeaf != null) {
				// Turn the leaves on the path from the nearest log up to (not including) the far leaf into logs
				List<BlockPos> path = new ArrayList<>();
				for (BlockPos step = parent.get(farLeaf); step != null && distance.get(step) > 0; step = parent.get(step)) {
					path.add(step);
				}
				placeBranch(context, logState, path, parent, leafSet, sources);
				continue;
			}

			BlockPos stranded = firstUnreached(leafSet, distance);
			if (stranded == null) return;
			// A leaf cluster with no log at all: anchor it with one log at the leaf found first
			placeBranch(context, logState, List.of(stranded), parent, leafSet, sources);
		}
	}

	private static void spreadFromLogs(
			List<BlockPos> sources,
			Set<BlockPos> leafSet,
			Map<BlockPos, Integer> distance,
			Map<BlockPos, BlockPos> parent
	) {
		ArrayDeque<BlockPos> queue = new ArrayDeque<>();
		for (BlockPos source : sources) {
			if (distance.putIfAbsent(source, 0) == null) queue.add(source);
		}
		while (!queue.isEmpty()) {
			BlockPos current = queue.poll();
			int next = distance.get(current) + 1;
			for (Direction direction : Direction.values()) {
				BlockPos neighbour = current.relative(direction);
				if (leafSet.contains(neighbour) && !distance.containsKey(neighbour)) {
					distance.put(neighbour, next);
					parent.put(neighbour, current);
					queue.add(neighbour);
				}
			}
		}
	}

	private BlockPos closestOutOfReach(Set<BlockPos> leafSet, Map<BlockPos, Integer> distance) {
		BlockPos best = null;
		int bestDistance = Integer.MAX_VALUE;
		for (BlockPos leaf : leafSet) {
			Integer d = distance.get(leaf);
			if (d != null && d > maxLeafDistance && d < bestDistance) {
				best = leaf;
				bestDistance = d;
			}
		}
		return best;
	}

	private static BlockPos firstUnreached(Set<BlockPos> leafSet, Map<BlockPos, Integer> distance) {
		for (BlockPos leaf : leafSet) {
			if (!distance.containsKey(leaf)) return leaf;
		}
		return null;
	}

	private static void placeBranch(
			Context context,
			BlockState logState,
			List<BlockPos> path,
			Map<BlockPos, BlockPos> parent,
			Set<BlockPos> leafSet,
			List<BlockPos> sources
	) {
		Set<BlockPos> placed = new HashSet<>();
		for (BlockPos pos : path) {
			if (!placed.add(pos)) continue;
			BlockPos from = parent.get(pos);
			Direction.Axis axis = from == null ? Direction.Axis.Y : axisBetween(from, pos);
			context.setBlock(pos, logState.trySetValue(RotatedPillarBlock.AXIS, axis));
			leafSet.remove(pos);
			sources.add(pos);
		}
	}

	private static Direction.Axis axisBetween(BlockPos from, BlockPos to) {
		if (from.getY() != to.getY()) return Direction.Axis.Y;
		return from.getX() != to.getX() ? Direction.Axis.X : Direction.Axis.Z;
	}
}
