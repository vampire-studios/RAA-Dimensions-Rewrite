package net.vampirestudios.geogenesis_dimensions.block;

import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.Heightmap;
import net.vampirestudios.geogenesis_dimensions.PortalAttachments;
import net.vampirestudios.geogenesis_dimensions.material.MaterialAllocator;
import net.vampirestudios.geogenesis_dimensions.material.MaterialAssignment;
import net.vampirestudios.geogenesis_dimensions.material.MaterialDefinition;
import net.vampirestudios.geogenesis_dimensions.registry.MaterialRegistryHandles;

/**
 * Guarantees a safe way in and back out of a generated dimension. The first visit picks
 * an arrival point on real terrain near the origin (see {@link #resolveArrival}), and
 * arriving hand-places a small platform + fixed-shape frame + lit portal there directly
 * (no jigsaw/structure machinery - this needs to work regardless of what terrain, if
 * any, is there). Idempotent: checks the interior before placing so repeat arrivals are
 * a no-op.
 * <p>
 * The frame skin/portal_index used here is arbitrary (v1 simplification) - this
 * portal's only job is routing back to the overworld, and
 * {@link DimensionalPortalBlock#getPortalDestination} decides that purely from "am I
 * in a generated dimension", not from portal_index.
 */
public final class PortalReturnPlacer {

	/** Compact spiral of nearby columns searched for a solid arrival point without triggering a large chunk-gen spike. */
	private static final int[][] ARRIVAL_SEARCH_COLUMNS = {
			{0, 0}, {16, 0}, {-16, 0}, {0, 16}, {0, -16},
			{16, 16}, {16, -16}, {-16, 16}, {-16, -16}
	};
	private static final int ARRIVAL_HEADROOM = 3;
	private static final int FALLBACK_MIN_Y = 64;

	private PortalReturnPlacer() {}

	/**
	 * The dimension's arrival point, chosen once and remembered. Worlds that already have
	 * a return portal at the old fixed point keep using it.
	 */
	public static BlockPos resolveArrival(ServerLevel targetLevel) {
		ServerLevel overworld = targetLevel.getServer().overworld();
		BlockPos stored = PortalAttachments.getArrivalPosition(overworld, targetLevel.dimension());
		if (stored != null) return stored;

		BlockPos legacy = PortalAttachments.DIMENSION_SPAWN_POS;
		BlockPos arrival = targetLevel.getBlockState(legacy).is(GeogenesisBlocks.DIMENSIONAL_PORTAL)
				? legacy
				: findArrival(targetLevel);
		PortalAttachments.setArrivalPosition(overworld, targetLevel.dimension(), arrival);
		return arrival;
	}

	private static BlockPos findArrival(ServerLevel level) {
		for (int[] column : ARRIVAL_SEARCH_COLUMNS) {
			BlockPos ground = level.dimensionType().hasCeiling()
					? findPocketFloor(level, column[0], column[1])
					: findOpenGround(level, column[0], column[1]);
			// The platform replaces the ground block, and the frame's bottom row sits on it.
			if (ground != null) return ground.above(2);
		}
		// Nothing to stand on nearby (open void or sea), so the platform floats above sea level.
		return new BlockPos(0, Math.max(level.getSeaLevel() + 2, FALLBACK_MIN_Y), 0);
	}

	private static BlockPos findOpenGround(ServerLevel level, int x, int z) {
		int topY = level.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, x, z) - 1;
		if (topY < level.getMinY()) return null;

		BlockPos ground = new BlockPos(x, topY, z);
		return isStandable(level, ground) ? ground : null;
	}

	/** Scans down through a ceiling for the highest floor with room to stand on it. */
	private static BlockPos findPocketFloor(ServerLevel level, int x, int z) {
		int openBlocks = 0;
		for (int y = level.getMaxY(); y > level.getMinY(); y--) {
			BlockPos pos = new BlockPos(x, y, z);
			if (level.getBlockState(pos).isAir()) {
				openBlocks++;
				continue;
			}
			if (openBlocks >= ARRIVAL_HEADROOM && isStandable(level, pos)) return pos;
			openBlocks = 0;
		}
		return null;
	}

	private static boolean isStandable(ServerLevel level, BlockPos pos) {
		BlockState state = level.getBlockState(pos);
		return state.getFluidState().isEmpty()
				&& state.isCollisionShapeFullBlock(level, pos)
				&& !state.is(Blocks.BEDROCK)
				&& !state.is(BlockTags.LEAVES)
				&& !state.is(BlockTags.LOGS);
	}

	public static void ensureReturnPortalPlaced(ServerLevel targetLevel, BlockPos spawnPos) {
		if (targetLevel.getBlockState(spawnPos).is(GeogenesisBlocks.DIMENSIONAL_PORTAL)) return;

		// spawnPos lands on the first interior column/row (x=1, y=1 relative to origin).
		BlockPos frameOrigin = spawnPos.offset(-1, -1, 0);

		BlockState air = Blocks.AIR.defaultBlockState();
		BlockState platform = platformFor(targetLevel);
		for (int x = -1; x <= PortalFrameShape.WIDTH; x++) {
			for (int z = -1; z <= 1; z++) {
				targetLevel.setBlockAndUpdate(frameOrigin.offset(x, -1, z), platform);
				// The spot may be on a slope or in a tight pocket, so clear room around the frame.
				for (int y = 0; y <= PortalFrameShape.HEIGHT; y++) {
					BlockPos pos = frameOrigin.offset(x, y, z);
					if (!targetLevel.getBlockState(pos).is(Blocks.BEDROCK)) {
						targetLevel.setBlockAndUpdate(pos, air);
					}
				}
			}
		}

		BlockState frameState = GeogenesisBlocks.FRAME_TEMPERATE.defaultBlockState();
		for (BlockPos pos : PortalFrameShape.framePositions(frameOrigin)) {
			targetLevel.setBlockAndUpdate(pos, frameState);
		}

		BlockState portalState = GeogenesisBlocks.DIMENSIONAL_PORTAL.defaultBlockState()
				.setValue(DimensionalPortalBlock.AXIS, net.minecraft.core.Direction.Axis.X)
				.setValue(DimensionalPortalBlock.PORTAL_INDEX, 0);
		for (BlockPos pos : PortalFrameShape.interiorPositions(frameOrigin)) {
			targetLevel.setBlockAndUpdate(pos, portalState);
		}
	}

	/** Bricks of the dimension's own primary stone, so the arrival looks like it belongs there. */
	private static BlockState platformFor(ServerLevel level) {
		MaterialAssignment materials = MaterialAllocator.forDimension(level.dimension());
		if (materials == null) return Blocks.STONE_BRICKS.defaultBlockState();

		return MaterialRegistryHandles
				.block(MaterialDefinition.Family.STONE, materials.primaryStone(), MaterialShape.STONE_BRICKS)
				.map(Block::defaultBlockState)
				.orElseGet(Blocks.STONE_BRICKS::defaultBlockState);
	}
}
