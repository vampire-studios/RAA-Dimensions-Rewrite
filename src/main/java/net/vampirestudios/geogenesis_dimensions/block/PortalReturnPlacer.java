package net.vampirestudios.geogenesis_dimensions.block;

import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;

/**
 * Guarantees a way back to the overworld from a generated dimension: on first arrival
 * at {@link net.vampirestudios.geogenesis_dimensions.PortalAttachments#DIMENSION_SPAWN_POS},
 * hand-places a small platform + fixed-shape frame + lit portal there directly (no
 * jigsaw/structure machinery - this needs to work regardless of what terrain, if any,
 * exists at that fixed coordinate). Idempotent: checks the interior before placing so
 * repeat arrivals are a no-op.
 * <p>
 * The frame skin/portal_index used here is arbitrary (v1 simplification) - this
 * portal's only job is routing back to the overworld, and
 * {@link DimensionalPortalBlock#getPortalDestination} decides that purely from "am I
 * in a generated dimension", not from portal_index.
 */
final class PortalReturnPlacer {

	private PortalReturnPlacer() {}

	static void ensureReturnPortalPlaced(ServerLevel targetLevel, BlockPos spawnPos) {
		if (targetLevel.getBlockState(spawnPos).is(GeogenesisBlocks.DIMENSIONAL_PORTAL)) return;

		// spawnPos lands on the first interior column/row (x=1, y=1 relative to origin).
		BlockPos frameOrigin = spawnPos.offset(-1, -1, 0);

		BlockState platform = Blocks.STONE_BRICKS.defaultBlockState();
		for (int x = -1; x <= PortalFrameShape.WIDTH; x++) {
			for (int z = -1; z <= 1; z++) {
				targetLevel.setBlockAndUpdate(frameOrigin.offset(x, -1, z), platform);
			}
		}

		BlockState frameState = GeogenesisBlocks.FRAME_TEMPERATE.defaultBlockState();
		for (BlockPos pos : PortalFrameShape.framePositions(frameOrigin)) {
			targetLevel.setBlockAndUpdate(pos, frameState);
		}

		BlockState portalState = GeogenesisBlocks.DIMENSIONAL_PORTAL.defaultBlockState()
				.setValue(DimensionalPortalBlock.PORTAL_INDEX, 0);
		for (BlockPos pos : PortalFrameShape.interiorPositions(frameOrigin)) {
			targetLevel.setBlockAndUpdate(pos, portalState);
		}
	}
}
