package net.vampirestudios.geogenesis_dimensions.block;

import net.minecraft.core.BlockPos;

import java.util.ArrayList;
import java.util.List;

/**
 * The fixed ring-of-sockets shape for the {@link PortalMechanism#RING} mechanism: a
 * flat 3x3 footprint, the 8 border cells are sockets, the center cell becomes the
 * portal - the same "step into a flat opening" topology as vanilla's end portal, just
 * built from our own {@link RingPortalBlock} sockets instead of eyes of ender.
 * {@code origin} is the footprint's minimum corner.
 */
final class RingShape {

	static final int SIZE = 3;

	private RingShape() {}

	static List<BlockPos> socketPositions(BlockPos origin) {
		List<BlockPos> positions = new ArrayList<>();
		for (int x = 0; x < SIZE; x++) {
			for (int z = 0; z < SIZE; z++) {
				if (x == 1 && z == 1) continue;
				positions.add(origin.offset(x, 0, z));
			}
		}
		return positions;
	}

	static BlockPos centerPosition(BlockPos origin) {
		return origin.offset(1, 0, 1);
	}
}
