package net.vampirestudios.geogenesis_dimensions.block;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.Identifier;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.vampirestudios.geogenesis_dimensions.GeogenesisDimensions;
import net.vampirestudios.geogenesis_dimensions.GeogenesisDimensionsConfig;

import java.util.ArrayList;
import java.util.List;

/**
 * Flexible rectangular portal frame detector supporting BOTH X (East-West) and Z
 * (North-South) orientations and arbitrary sizes from 4x5 (2x3 interior) up to
 * 16x16 (14x14 interior), plus valid frame-block checks across dimension frames,
 * obsidian, crying obsidian, amethyst, and generated dimension stones.
 */
final class PortalFrameShape {

	static final int WIDTH = 4;
	static final int HEIGHT = 5;
	static final int MIN_INTERIOR_WIDTH = 2;
	static final int MIN_INTERIOR_HEIGHT = 3;
	static final int MAX_INTERIOR_SIZE = 14;

	record DetectedFrame(Direction.Axis axis, List<BlockPos> interior) {}

	private PortalFrameShape() {}

	/** Fixed 4x5 X-axis frame positions (used for compact return portals). */
	static List<BlockPos> framePositions(BlockPos origin) {
		List<BlockPos> positions = new ArrayList<>();
		for (int x = 0; x < WIDTH; x++) {
			for (int y = 0; y < HEIGHT; y++) {
				boolean border = x == 0 || x == WIDTH - 1 || y == 0 || y == HEIGHT - 1;
				if (border) positions.add(origin.offset(x, y, 0));
			}
		}
		return positions;
	}

	/** Fixed 4x5 X-axis interior positions (used for compact return portals). */
	static List<BlockPos> interiorPositions(BlockPos origin) {
		List<BlockPos> positions = new ArrayList<>();
		for (int x = 1; x < WIDTH - 1; x++) {
			for (int y = 1; y < HEIGHT - 1; y++) {
				positions.add(origin.offset(x, y, 0));
			}
		}
		return positions;
	}

	/** Whether a block state is allowed as a portal frame material under current config. */
	static boolean isValidFrameBlock(BlockGetter level, BlockPos pos, BlockState state) {
		Block block = state.getBlock();
		if (GeogenesisBlocks.FRAME_BLOCKS_ORDERED.contains(block) || block == GeogenesisBlocks.SHRINE_PORTAL) return true;
		if (!GeogenesisDimensionsConfig.active().portalSettings().allowAnyStoneFrame()) return false;

		if (state.is(Blocks.OBSIDIAN) || state.is(Blocks.CRYING_OBSIDIAN) || state.is(Blocks.AMETHYST_BLOCK)) {
			return true;
		}
		// Allow any solid full generated dimension block (stones, bricks, polished stones, etc.)
		Identifier id = BuiltInRegistries.BLOCK.getKey(block);
		return id.getNamespace().equals(GeogenesisDimensions.MOD_ID)
				&& block != GeogenesisBlocks.DIMENSIONAL_PORTAL
				&& block != GeogenesisBlocks.RING_SOCKET
				&& state.isCollisionShapeFullBlock(level, pos);
	}

	/**
	 * Attempts to detect a valid closed rectangular portal frame adjacent to {@code clickedPos}
	 * along either the X axis or the Z axis (corners are optional, just like vanilla Nether portals).
	 */
	static DetectedFrame detectFrame(Level level, BlockPos clickedPos) {
		BlockState clickedState = level.getBlockState(clickedPos);
		if (!isValidFrameBlock(level, clickedPos, clickedState)) return null;

		// Probe each immediate neighbor of the clicked frame block to find an interior air cell
		for (Direction dir : Direction.values()) {
			BlockPos seed = clickedPos.relative(dir);
			if (!isOpenInterior(level.getBlockState(seed))) continue;

			// Try both horizontal axes
			DetectedFrame alongX = tryAxis(level, seed, Direction.Axis.X);
			if (alongX != null) return alongX;

			DetectedFrame alongZ = tryAxis(level, seed, Direction.Axis.Z);
			if (alongZ != null) return alongZ;
		}
		return null;
	}

	private static DetectedFrame tryAxis(Level level, BlockPos seed, Direction.Axis axis) {
		Direction posDir = (axis == Direction.Axis.X) ? Direction.EAST : Direction.SOUTH;
		Direction negDir = posDir.getOpposite();

		// Walk down to the bottom air cell of the opening
		BlockPos bottom = seed;
		int downSteps = 0;
		while (downSteps <= MAX_INTERIOR_SIZE && isOpenInterior(level.getBlockState(bottom.below()))) {
			bottom = bottom.below();
			downSteps++;
		}
		if (!isValidFrameBlock(level, bottom.below(), level.getBlockState(bottom.below()))) {
			return null;
		}

		// Walk left to the negative-most air cell on the bottom row
		BlockPos left = bottom;
		int leftSteps = 0;
		while (leftSteps <= MAX_INTERIOR_SIZE && isOpenInterior(level.getBlockState(left.relative(negDir)))) {
			left = left.relative(negDir);
			leftSteps++;
		}
		if (!isValidFrameBlock(level, left.relative(negDir), level.getBlockState(left.relative(negDir)))) {
			return null;
		}

		// Measure interior width
		int width = 0;
		BlockPos cursor = left;
		while (width <= MAX_INTERIOR_SIZE && isOpenInterior(level.getBlockState(cursor))) {
			if (!isValidFrameBlock(level, cursor.below(), level.getBlockState(cursor.below()))) {
				return null;
			}
			width++;
			cursor = cursor.relative(posDir);
		}
		if (width < MIN_INTERIOR_WIDTH || width > MAX_INTERIOR_SIZE) return null;
		if (!isValidFrameBlock(level, cursor, level.getBlockState(cursor))) return null;

		// Measure interior height and validate side pillars + interior air
		int height = 0;
		while (height <= MAX_INTERIOR_SIZE) {
			BlockPos rowStart = left.above(height);
			if (!isOpenInterior(level.getBlockState(rowStart))) {
				break;
			}
			// Left & right border frame blocks
			BlockPos leftWall = rowStart.relative(negDir);
			BlockPos rightWall = rowStart.relative(posDir, width);
			if (!isValidFrameBlock(level, leftWall, level.getBlockState(leftWall))
					|| !isValidFrameBlock(level, rightWall, level.getBlockState(rightWall))) {
				return null;
			}
			for (int i = 0; i < width; i++) {
				if (!isOpenInterior(level.getBlockState(rowStart.relative(posDir, i)))) {
					return null;
				}
			}
			height++;
		}
		if (height < MIN_INTERIOR_HEIGHT || height > MAX_INTERIOR_SIZE) return null;

		// Validate top lintel
		BlockPos topRow = left.above(height);
		for (int i = 0; i < width; i++) {
			BlockPos topBlock = topRow.relative(posDir, i);
			if (!isValidFrameBlock(level, topBlock, level.getBlockState(topBlock))) {
				return null;
			}
		}

		List<BlockPos> interior = new ArrayList<>(width * height);
		for (int dy = 0; dy < height; dy++) {
			for (int dx = 0; dx < width; dx++) {
				interior.add(left.above(dy).relative(posDir, dx));
			}
		}
		return new DetectedFrame(axis, interior);
	}

	private static boolean isOpenInterior(BlockState state) {
		return state.isAir() || state.is(GeogenesisBlocks.DIMENSIONAL_PORTAL);
	}
}
