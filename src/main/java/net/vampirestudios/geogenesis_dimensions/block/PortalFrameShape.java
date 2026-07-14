package net.vampirestudios.geogenesis_dimensions.block;

import net.minecraft.core.BlockPos;

import java.util.ArrayList;
import java.util.List;

/**
 * The fixed portal shape used everywhere in this mod - a minimum-size vanilla nether
 * portal's proportions (4 wide x 5 tall, 2x3 interior), but always built flat along X
 * with the frame extending in X/Y only (no Z-axis orientation support in v1 - that's
 * vanilla PortalShape's arbitrary-rectangle/axis-detection machinery, deliberately not
 * reimplemented here; see the Phase 5 plan notes). {@code origin} is the frame's
 * bottom-left-most corner block.
 */
final class PortalFrameShape {

	static final int WIDTH = 4;
	static final int HEIGHT = 5;

	private PortalFrameShape() {}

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

	static List<BlockPos> interiorPositions(BlockPos origin) {
		List<BlockPos> positions = new ArrayList<>();
		for (int x = 1; x < WIDTH - 1; x++) {
			for (int y = 1; y < HEIGHT - 1; y++) {
				positions.add(origin.offset(x, y, 0));
			}
		}
		return positions;
	}
}
