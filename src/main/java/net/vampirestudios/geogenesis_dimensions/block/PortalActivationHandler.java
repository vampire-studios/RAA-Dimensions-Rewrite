package net.vampirestudios.geogenesis_dimensions.block;

import net.fabricmc.fabric.api.event.player.UseBlockCallback;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.Relative;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.portal.TeleportTransition;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.vampirestudios.geogenesis_dimensions.PortalAttachments;

import java.util.List;

/**
 * Activates all three {@link PortalMechanism}s. Every mechanism is triggered by
 * right-clicking with a {@code PortalKeyItem} carrying a {@code portal_index}
 * component (see {@link PortalItems}) - not flint and steel - so one unified item
 * concept routes frame-lighting, ring-filling, and shrine-teleporting alike, reworking
 * Phase 5's flint-and-steel-only design.
 */
public final class PortalActivationHandler {

	private PortalActivationHandler() {}

	public static void register() {
		UseBlockCallback.EVENT.register(PortalActivationHandler::onUseBlock);
	}

	private static InteractionResult onUseBlock(Player player, Level level, InteractionHand hand, BlockHitResult hitResult) {
		if (!(level instanceof ServerLevel serverLevel)) return InteractionResult.PASS;
		ItemStack heldKey = player.getItemInHand(hand);
		if (!heldKey.is(PortalItems.PORTAL_KEY)) return InteractionResult.PASS;
		Integer portalIndex = heldKey.get(PortalItems.PORTAL_INDEX);
		if (portalIndex == null) return InteractionResult.PASS;

		BlockPos clickedPos = hitResult.getBlockPos();
		Block clickedBlock = level.getBlockState(clickedPos).getBlock();

		if (GeogenesisBlocks.FRAME_BLOCKS_ORDERED.contains(clickedBlock)) {
			return tryLightFrame(serverLevel, player, hand, clickedPos, clickedBlock, portalIndex);
		}
		if (clickedBlock instanceof RingPortalBlock) {
			return tryFillSocket(serverLevel, player, hand, clickedPos, portalIndex);
		}
		if (clickedBlock == GeogenesisBlocks.SHRINE_PORTAL) {
			return tryActivateShrine(serverLevel, player, hand, clickedPos, portalIndex);
		}
		return InteractionResult.PASS;
	}

	// ---------------------------------------------------------------------
	// FRAME mechanism
	// ---------------------------------------------------------------------

	private static InteractionResult tryLightFrame(ServerLevel level, Player player, InteractionHand hand,
			BlockPos clickedPos, Block frameBlock, int portalIndex) {
		BlockPos origin = findMatchingFrameOrigin(level, clickedPos, frameBlock);
		if (origin == null) return InteractionResult.PASS;

		BlockState portalState = GeogenesisBlocks.DIMENSIONAL_PORTAL.defaultBlockState()
				.setValue(DimensionalPortalBlock.PORTAL_INDEX, portalIndex);
		for (BlockPos pos : PortalFrameShape.interiorPositions(origin)) {
			level.setBlockAndUpdate(pos, portalState);
		}

		playActivateSound(level, clickedPos);
		consumeKey(player, hand);
		return InteractionResult.SUCCESS;
	}

	private static BlockPos findMatchingFrameOrigin(ServerLevel level, BlockPos clickedPos, Block frameBlock) {
		for (int dx = 0; dx < PortalFrameShape.WIDTH; dx++) {
			for (int dy = 0; dy < PortalFrameShape.HEIGHT; dy++) {
				boolean border = dx == 0 || dx == PortalFrameShape.WIDTH - 1 || dy == 0 || dy == PortalFrameShape.HEIGHT - 1;
				if (!border) continue;

				BlockPos candidateOrigin = clickedPos.offset(-dx, -dy, 0);
				if (frameMatches(level, candidateOrigin, frameBlock)) return candidateOrigin;
			}
		}
		return null;
	}

	private static boolean frameMatches(ServerLevel level, BlockPos origin, Block frameBlock) {
		for (BlockPos pos : PortalFrameShape.framePositions(origin)) {
			if (!level.getBlockState(pos).is(frameBlock)) return false;
		}
		for (BlockPos pos : PortalFrameShape.interiorPositions(origin)) {
			if (!level.getBlockState(pos).is(Blocks.AIR)) return false;
		}
		return true;
	}

	// ---------------------------------------------------------------------
	// RING mechanism
	// ---------------------------------------------------------------------

	private static InteractionResult tryFillSocket(ServerLevel level, Player player, InteractionHand hand,
			BlockPos clickedPos, int portalIndex) {
		BlockState state = level.getBlockState(clickedPos);
		if (state.getValue(RingPortalBlock.FILLED)) return InteractionResult.PASS;

		level.setBlockAndUpdate(clickedPos, state.setValue(RingPortalBlock.FILLED, true));
		playActivateSound(level, clickedPos);
		consumeKey(player, hand);

		BlockPos origin = findMatchingRingOrigin(level, clickedPos);
		if (origin != null && allSocketsFilled(level, origin)) {
			BlockState portalState = GeogenesisBlocks.DIMENSIONAL_PORTAL.defaultBlockState()
					.setValue(DimensionalPortalBlock.PORTAL_INDEX, portalIndex);
			level.setBlockAndUpdate(RingShape.centerPosition(origin), portalState);
		}
		return InteractionResult.SUCCESS;
	}

	private static BlockPos findMatchingRingOrigin(ServerLevel level, BlockPos clickedPos) {
		for (int dx = 0; dx < RingShape.SIZE; dx++) {
			for (int dz = 0; dz < RingShape.SIZE; dz++) {
				if (dx == 1 && dz == 1) continue;
				BlockPos candidateOrigin = clickedPos.offset(-dx, 0, -dz);
				if (ringMatches(level, candidateOrigin)) return candidateOrigin;
			}
		}
		return null;
	}

	private static boolean ringMatches(ServerLevel level, BlockPos origin) {
		for (BlockPos pos : RingShape.socketPositions(origin)) {
			if (!(level.getBlockState(pos).getBlock() instanceof RingPortalBlock)) return false;
		}
		return level.getBlockState(RingShape.centerPosition(origin)).is(Blocks.AIR);
	}

	private static boolean allSocketsFilled(ServerLevel level, BlockPos origin) {
		for (BlockPos pos : RingShape.socketPositions(origin)) {
			if (!level.getBlockState(pos).getValue(RingPortalBlock.FILLED)) return false;
		}
		return true;
	}

	// ---------------------------------------------------------------------
	// SHRINE mechanism
	// ---------------------------------------------------------------------

	private static InteractionResult tryActivateShrine(ServerLevel level, Player player, InteractionHand hand,
			BlockPos shrinePos, int portalIndex) {
		ResourceKey<Level> targetDim = PortalAttachments.getTargetForPortalIndex(level, portalIndex);
		if (targetDim == null) return InteractionResult.PASS;

		ServerLevel targetLevel = level.getServer().getLevel(targetDim);
		if (targetLevel == null) return InteractionResult.PASS;

		if (level.dimension() == Level.OVERWORLD) {
			PortalAttachments.setReturnPosition(level, targetDim, shrinePos);
		}

		BlockPos spawnPos = PortalAttachments.DIMENSION_SPAWN_POS;
		Vec3 target = Vec3.atBottomCenterOf(spawnPos).add(0.5, 0.0, 0.5);
		TeleportTransition transition = new TeleportTransition(targetLevel, target, Vec3.ZERO,
				player.getYRot(), player.getXRot(), Relative.union(Relative.ROTATION),
				TeleportTransition.PLAY_PORTAL_SOUND.then(e -> PortalReturnPlacer.ensureReturnPortalPlaced(targetLevel, spawnPos)));

		Entity teleported = player.teleport(transition);
		if (teleported == null) return InteractionResult.PASS;

		consumeKey(player, hand);
		return InteractionResult.SUCCESS;
	}

	// ---------------------------------------------------------------------
	// Shared
	// ---------------------------------------------------------------------

	private static void playActivateSound(ServerLevel level, BlockPos pos) {
		level.playSound(null, pos, SoundEvents.FLINTANDSTEEL_USE, SoundSource.BLOCKS,
				1.0F, level.getRandom().nextFloat() * 0.4F + 0.8F);
	}

	private static void consumeKey(Player player, InteractionHand hand) {
		if (!player.getAbilities().instabuild) {
			player.getItemInHand(hand).shrink(1);
		}
	}
}
