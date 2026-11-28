package net.vampirestudios.geogenesis_dimensions.block;

import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.fabricmc.fabric.api.event.player.PlayerBlockBreakEvents;
import net.fabricmc.fabric.api.event.player.UseBlockCallback;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.LightningBolt;
import net.minecraft.world.entity.Relative;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.material.FluidState;
import net.minecraft.world.level.material.Fluids;
import net.minecraft.world.level.portal.TeleportTransition;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.vampirestudios.geogenesis_dimensions.GeogenesisDimensions;
import net.vampirestudios.geogenesis_dimensions.GeogenesisDimensionsConfig;
import net.vampirestudios.geogenesis_dimensions.PortalAttachments;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Queue;
import java.util.Set;

import static net.vampirestudios.geogenesis_dimensions.GeogenesisDimensions.MOD_ID;

/**
 * Unified activation handler for all five configurable portal options:
 * <ol>
 *   <li><b>Flexible Vertical Frame</b>: X or Z axis, 4x5 up to 16x16, built from dimension frames,
 *       obsidian, crying obsidian, amethyst, or any generated dimension stone.</li>
 *   <li><b>Horizontal Ring</b>: 3x3 End-portal-style ring of {@code ring_socket} blocks.</li>
 *   <li><b>Shrine / Stargate Dialer</b>: sneak-right-click to cycle discovered dimensions, tap with
 *       empty hand to teleport, tap with blank key to imprint, or tap with attuned key to unlock &amp; go.</li>
 *   <li><b>Fluid Pool Ritual</b>: Twilight-Forest / Aether style — toss an attuned Dimensional Key
 *       into a 2x2..4x4 water or lava pool bordered by flowers, moss, leaves, amethyst, obsidian, or frame stone.</li>
 *   <li><b>Natural Ancient Rift Gateways</b>: Overworld gateway arches with a central keystone that
 *       awakens into a permanent portal linked to a deterministic dimension on right-click.</li>
 * </ol>
 */
public final class PortalActivationHandler {

	private static final int MAX_POOL_CELLS = 16;

	private PortalActivationHandler() {}

	public static void register() {
		UseBlockCallback.EVENT.register(PortalActivationHandler::onUseBlock);
		ServerTickEvents.END_LEVEL_TICK.register(PortalActivationHandler::onWorldTick);
		PlayerBlockBreakEvents.AFTER.register((level, player, pos, state, blockEntity) -> {
			if (level instanceof ServerLevel serverLevel && state.is(GeogenesisBlocks.SHRINE_PORTAL)) {
				PortalAttachments.clearShrineDial(serverLevel, pos);
			}
		});
	}

	private static InteractionResult onUseBlock(Player player, Level level, InteractionHand hand, BlockHitResult hitResult) {
		if (!(level instanceof ServerLevel serverLevel)) return InteractionResult.PASS;
		if (hand != InteractionHand.MAIN_HAND) return InteractionResult.PASS;

		GeogenesisDimensionsConfig.PortalSettings cfg = GeogenesisDimensionsConfig.active().portalSettings();
		BlockPos clickedPos = hitResult.getBlockPos();
		BlockState clickedState = level.getBlockState(clickedPos);
		Block clickedBlock = clickedState.getBlock();
		ItemStack held = player.getItemInHand(hand);

		// 1. SHRINE / ANCIENT RIFT KEYSTONE (works with empty hand, blank key, or attuned key!)
		if (clickedBlock == GeogenesisBlocks.SHRINE_PORTAL) {
			if (!cfg.shrinePortalsEnabled() && !cfg.naturalRiftsEnabled()) return InteractionResult.PASS;
			return handleShrineInteraction(serverLevel, player, hand, clickedPos, held, cfg);
		}

		// Remaining right-click mechanisms require an attuned Dimensional Key
		if (!held.is(PortalItems.PORTAL_KEY)) return InteractionResult.PASS;
		Integer portalIndex = held.get(PortalItems.PORTAL_INDEX);
		if (portalIndex == null) return InteractionResult.PASS;

		// 2. RING SOCKET mechanism
		if (clickedBlock instanceof RingPortalBlock) {
			if (!cfg.ringPortalsEnabled()) return InteractionResult.PASS;
			return tryFillSocket(serverLevel, player, hand, clickedPos, portalIndex, cfg);
		}

		// 3. FLEXIBLE VERTICAL FRAME mechanism (X or Z axis, 4x5..16x16)
		if (cfg.framePortalsEnabled() && PortalFrameShape.isValidFrameBlock(serverLevel, clickedPos, clickedState)) {
			return tryLightFrame(serverLevel, player, hand, clickedPos, portalIndex, cfg);
		}

		return InteractionResult.PASS;
	}

	// ---------------------------------------------------------------------
	// 1. Flexible Vertical FRAME mechanism (X & Z axes, 4x5 up to 16x16)
	// ---------------------------------------------------------------------

	private static InteractionResult tryLightFrame(
			ServerLevel level,
			Player player,
			InteractionHand hand,
			BlockPos clickedPos,
			int portalIndex,
			GeogenesisDimensionsConfig.PortalSettings cfg
	) {
		if (PortalAttachments.getTargetForPortalIndex(level, portalIndex) == null) {
			player.sendOverlayMessage(Component.translatable("message." + MOD_ID + ".portal.unbound_key"));
			return InteractionResult.PASS;
		}

		PortalFrameShape.DetectedFrame frame = PortalFrameShape.detectFrame(level, clickedPos);
		if (frame == null) return InteractionResult.PASS;

		BlockState portalState = GeogenesisBlocks.DIMENSIONAL_PORTAL.defaultBlockState()
				.setValue(DimensionalPortalBlock.AXIS, frame.axis())
				.setValue(DimensionalPortalBlock.PORTAL_INDEX, portalIndex);
		for (BlockPos pos : frame.interior()) {
			level.setBlockAndUpdate(pos, portalState);
		}

		PortalAttachments.markDiscovered(level, portalIndex);
		playActivateEffects(level, clickedPos);
		consumeKeyIfConfigured(player, hand, cfg);
		player.sendOverlayMessage(Component.translatable(
				"message." + MOD_ID + ".portal.frame_opened",
				PortalAttachments.getLabelForPortalIndex(level, portalIndex)));
		return InteractionResult.SUCCESS;
	}

	// ---------------------------------------------------------------------
	// 2. Horizontal RING mechanism (3x3 sockets -> flat AXIS=Y portal)
	// ---------------------------------------------------------------------

	private static InteractionResult tryFillSocket(
			ServerLevel level,
			Player player,
			InteractionHand hand,
			BlockPos clickedPos,
			int portalIndex,
			GeogenesisDimensionsConfig.PortalSettings cfg
	) {
		if (PortalAttachments.getTargetForPortalIndex(level, portalIndex) == null) {
			player.sendOverlayMessage(Component.translatable("message." + MOD_ID + ".portal.unbound_key"));
			return InteractionResult.PASS;
		}

		BlockState state = level.getBlockState(clickedPos);
		if (state.getValue(RingPortalBlock.FILLED)) return InteractionResult.PASS;

		level.setBlockAndUpdate(clickedPos, state.setValue(RingPortalBlock.FILLED, true));
		playActivateEffects(level, clickedPos);
		consumeKeyIfConfigured(player, hand, cfg);

		BlockPos origin = findMatchingRingOrigin(level, clickedPos);
		if (origin != null && allSocketsFilled(level, origin)) {
			BlockPos center = RingShape.centerPosition(origin);
			BlockState portalState = GeogenesisBlocks.DIMENSIONAL_PORTAL.defaultBlockState()
					.setValue(DimensionalPortalBlock.AXIS, Direction.Axis.Y)
					.setValue(DimensionalPortalBlock.PORTAL_INDEX, portalIndex);
			level.setBlockAndUpdate(center, portalState);
			PortalAttachments.markDiscovered(level, portalIndex);
			spawnVisualLightning(level, center);
			player.sendOverlayMessage(Component.translatable(
					"message." + MOD_ID + ".portal.ring_ignited",
					PortalAttachments.getLabelForPortalIndex(level, portalIndex)));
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
		BlockState center = level.getBlockState(RingShape.centerPosition(origin));
		return center.isAir() || center.is(GeogenesisBlocks.DIMENSIONAL_PORTAL);
	}

	private static boolean allSocketsFilled(ServerLevel level, BlockPos origin) {
		for (BlockPos pos : RingShape.socketPositions(origin)) {
			if (!level.getBlockState(pos).getValue(RingPortalBlock.FILLED)) return false;
		}
		return true;
	}

	// ---------------------------------------------------------------------
	// 3 & 5. SHRINE Dialer + Natural ANCIENT RIFT Gateway Awakening
	// ---------------------------------------------------------------------

	private static InteractionResult handleShrineInteraction(
			ServerLevel level,
			Player player,
			InteractionHand hand,
			BlockPos shrinePos,
			ItemStack held,
			GeogenesisDimensionsConfig.PortalSettings cfg
	) {
		int totalDims = PortalAttachments.getPortalCount(level);
		if (totalDims <= 0) return InteractionResult.PASS;

		// Check if this shrine block sits as the keystone of an Ancient Rift Gateway arch!
		if (cfg.naturalRiftsEnabled()) {
			PortalFrameShape.DetectedFrame attachedArch = detectGatewayArchAroundKeystone(level, shrinePos);
			if (attachedArch != null && !player.isShiftKeyDown() && !held.is(PortalItems.PORTAL_KEY)) {
				int targetIndex = resolveOrBindNaturalIndex(level, shrinePos);
				BlockState portalState = GeogenesisBlocks.DIMENSIONAL_PORTAL.defaultBlockState()
						.setValue(DimensionalPortalBlock.AXIS, attachedArch.axis())
						.setValue(DimensionalPortalBlock.PORTAL_INDEX, targetIndex);
				for (BlockPos pos : attachedArch.interior()) {
					level.setBlockAndUpdate(pos, portalState);
				}
				PortalAttachments.markDiscovered(level, targetIndex);
				spawnVisualLightning(level, shrinePos);
				playActivateEffects(level, shrinePos);
				player.sendOverlayMessage(Component.translatable(
						"message." + MOD_ID + ".portal.rift_awakened",
						PortalAttachments.getLabelForPortalIndex(level, targetIndex)));
				return InteractionResult.SUCCESS;
			}
		}

		if (!cfg.shrinePortalsEnabled()) return InteractionResult.PASS;

		// A) Holding a Dimensional Key
		if (held.is(PortalItems.PORTAL_KEY)) {
			Integer keyIndex = held.get(PortalItems.PORTAL_INDEX);
			if (keyIndex == null) {
				// Blank Key -> imprint the shrine's currently dialed (or natural) dimension onto the key!
				int dial = resolveOrBindNaturalIndex(level, shrinePos);
				PortalKeyItem.attuneStack(level, player, hand, held, dial);
				return InteractionResult.SUCCESS;
			}
			// Attuned Key -> unlock + dial shrine + teleport!
			PortalAttachments.markDiscovered(level, keyIndex);
			PortalAttachments.setShrineDial(level, shrinePos, keyIndex);
			if (teleportViaShrine(level, player, shrinePos, keyIndex)) {
				consumeKeyIfConfigured(player, hand, cfg);
				return InteractionResult.SUCCESS;
			}
			return InteractionResult.PASS;
		}

		// B) Sneak + Right-Click -> cycle Shrine dial across discovered dimensions (all dimensions in Creative)
		if (player.isShiftKeyDown()) {
			List<Integer> selectable = selectableDimensions(level, player, shrinePos);
			Integer current = PortalAttachments.getShrineDial(level, shrinePos);
			int nextIdx;
			if (current == null || !selectable.contains(current)) {
				nextIdx = selectable.get(0);
			} else {
				int posInList = selectable.indexOf(current);
				nextIdx = selectable.get((posInList + 1) % selectable.size());
			}
			PortalAttachments.setShrineDial(level, shrinePos, nextIdx);
			level.playSound(null, shrinePos, SoundEvents.AMETHYST_BLOCK_CHIME, SoundSource.BLOCKS, 0.9F, 1.25F);
			player.sendOverlayMessage(Component.translatable(
					"message." + MOD_ID + ".portal.shrine_dialed",
					PortalAttachments.getLabelForPortalIndex(level, nextIdx),
					selectable.indexOf(nextIdx) + 1,
					selectable.size()));
			return InteractionResult.SUCCESS;
		}

		// C) Normal Right-Click -> teleport to dialed (or naturally bound) dimension!
		int targetIndex = resolveOrBindNaturalIndex(level, shrinePos);
		return teleportViaShrine(level, player, shrinePos, targetIndex)
				? InteractionResult.SUCCESS
				: InteractionResult.PASS;
	}

	/** Detects if a Shrine keystone sits in the bottom center of a standing portal archway (Ancient Rift). */
	private static PortalFrameShape.DetectedFrame detectGatewayArchAroundKeystone(ServerLevel level, BlockPos keystonePos) {
		BlockPos above = keystonePos.above();
		if (!level.getBlockState(above).isAir()) return null;
		for (Direction dir : new Direction[] {Direction.EAST, Direction.WEST, Direction.NORTH, Direction.SOUTH}) {
			BlockPos frameCandidate = keystonePos.relative(dir);
			if (!PortalFrameShape.isValidFrameBlock(level, frameCandidate, level.getBlockState(frameCandidate))) continue;
			PortalFrameShape.DetectedFrame frame = PortalFrameShape.detectFrame(level, frameCandidate);
			if (frame != null && frame.interior().contains(above)) {
				return frame;
			}
		}
		return null;
	}

	private static int resolveOrBindNaturalIndex(ServerLevel level, BlockPos shrinePos) {
		Integer existing = PortalAttachments.getShrineDial(level, shrinePos);
		if (existing != null) return existing;
		int natural = PortalAttachments.naturalIndexForPosition(level, shrinePos);
		PortalAttachments.setShrineDial(level, shrinePos, natural);
		PortalAttachments.markDiscovered(level, natural);
		return natural;
	}

	private static List<Integer> selectableDimensions(ServerLevel level, Player player, BlockPos shrinePos) {
		int total = PortalAttachments.getPortalCount(level);
		if (player.getAbilities().instabuild) {
			List<Integer> all = new ArrayList<>(total);
			for (int i = 0; i < total; i++) all.add(i);
			return all;
		}
		List<Integer> discovered = new ArrayList<>(PortalAttachments.getDiscoveredDimensions(level));
		if (discovered.isEmpty()) {
			discovered.add(resolveOrBindNaturalIndex(level, shrinePos));
		}
		return discovered;
	}

	private static boolean teleportViaShrine(ServerLevel level, Player player, BlockPos shrinePos, int portalIndex) {
		ResourceKey<Level> targetDim = PortalAttachments.getTargetForPortalIndex(level, portalIndex);
		if (targetDim == null) return false;

		ServerLevel targetLevel = level.getServer().getLevel(targetDim);
		if (targetLevel == null) return false;

		if (level.dimension() == Level.OVERWORLD) {
			PortalAttachments.setReturnPosition(level, player, targetDim, shrinePos);
		}
		PortalAttachments.markDiscovered(level, portalIndex);

		String label = PortalAttachments.getLabelForPortalIndex(level, portalIndex);
		BlockPos spawnPos = PortalReturnPlacer.resolveArrival(targetLevel);
		Vec3 target = Vec3.atBottomCenterOf(spawnPos);
		TeleportTransition transition = new TeleportTransition(targetLevel, target, Vec3.ZERO,
				player.getYRot(), player.getXRot(), Relative.union(Relative.ROTATION),
				TeleportTransition.PLAY_PORTAL_SOUND.then(e -> {
					PortalReturnPlacer.ensureReturnPortalPlaced(targetLevel, spawnPos);
					if (e instanceof ServerPlayer sp) {
						sp.sendSystemMessage(Component.translatable("message." + MOD_ID + ".portal.entered", label), false);
					}
				}));

		Entity teleported = player.teleport(transition);
		return teleported != null;
	}

	// ---------------------------------------------------------------------
	// 4. FLUID POOL RITUAL (Twilight Forest / Aether item-toss portal!)
	// ---------------------------------------------------------------------

	private static void onWorldTick(ServerLevel level) {
		if ((level.getGameTime() % 5L) != 0L) return;
		GeogenesisDimensionsConfig.PortalSettings cfg = GeogenesisDimensionsConfig.active().portalSettings();
		if (!cfg.poolRitualPortalsEnabled()) return;
		if (level.dimension() != Level.OVERWORLD) return;

		for (ItemEntity itemEntity : level.getEntities(EntityTypes.ITEM, e -> !e.isRemoved() && e.getAge() >= 10)) {
			ItemStack stack = itemEntity.getItem();
			if (!stack.is(PortalItems.PORTAL_KEY)) continue;
			Integer portalIndex = stack.get(PortalItems.PORTAL_INDEX);
			if (portalIndex == null) continue;
			if (PortalAttachments.getTargetForPortalIndex(level, portalIndex) == null) continue;

			BlockPos pos = itemEntity.blockPosition();
			FluidState fluid = level.getFluidState(pos);
			if (!isRitualFluidSource(fluid)) continue;

			Set<BlockPos> pool = detectBorderedFluidPool(level, pos, fluid);
			if (pool == null) continue;

			// Ignite the pool into a flat horizontal dimensional portal!
			BlockState portalState = GeogenesisBlocks.DIMENSIONAL_PORTAL.defaultBlockState()
					.setValue(DimensionalPortalBlock.AXIS, Direction.Axis.Y)
					.setValue(DimensionalPortalBlock.PORTAL_INDEX, portalIndex);
			for (BlockPos cell : pool) {
				level.setBlockAndUpdate(cell, portalState);
			}

			PortalAttachments.markDiscovered(level, portalIndex);
			spawnVisualLightning(level, pos);
			playActivateEffects(level, pos);

			if (cfg.consumeKeyOnActivate()) {
				stack.shrink(1);
				if (stack.isEmpty()) {
					itemEntity.discard();
				} else {
					itemEntity.setItem(stack);
					itemEntity.setDeltaMovement(0.0, 0.45, 0.0);
				}
			} else {
				// Pop the key safely upward out of the newly opened portal
				itemEntity.setDeltaMovement(0.0, 0.45, 0.0);
			}

			String label = PortalAttachments.getLabelForPortalIndex(level, portalIndex);
			Component notice = Component.translatable("message." + MOD_ID + ".portal.pool_ignited", label);
			for (ServerPlayer nearby : level.players()) {
				if (nearby.blockPosition().closerThan(pos, 24.0)) {
					nearby.sendSystemMessage(notice, true);
				}
			}
		}
	}

	private static boolean isRitualFluidSource(FluidState state) {
		return state.isSource() && (state.is(Fluids.WATER) || state.is(Fluids.LAVA));
	}

	/**
	 * Flood-fills a connected horizontal water/lava source pool (4..16 blocks, at least 2x2)
	 * and verifies that every horizontal edge is solid ground and at least half of the perimeter
	 * carries ritual blocks or top decorations (flowers, moss, leaves, obsidian, amethyst, frame stone...).
	 */
	private static Set<BlockPos> detectBorderedFluidPool(ServerLevel level, BlockPos origin, FluidState targetFluid) {
		Set<BlockPos> pool = new HashSet<>();
		Queue<BlockPos> queue = new ArrayDeque<>();
		queue.add(origin);
		pool.add(origin);

		int minX = origin.getX(), maxX = origin.getX();
		int minZ = origin.getZ(), maxZ = origin.getZ();

		while (!queue.isEmpty()) {
			BlockPos cur = queue.poll();
			for (Direction dir : Direction.Plane.HORIZONTAL) {
				BlockPos next = cur.relative(dir);
				if (pool.contains(next)) continue;
				FluidState nextFluid = level.getFluidState(next);
				if (nextFluid.isSource() && nextFluid.getType() == targetFluid.getType()) {
					if (pool.size() >= MAX_POOL_CELLS) return null; // Too big (e.g., an ocean or lake)
					pool.add(next);
					queue.add(next);
					minX = Math.min(minX, next.getX());
					maxX = Math.max(maxX, next.getX());
					minZ = Math.min(minZ, next.getZ());
					maxZ = Math.max(maxZ, next.getZ());
				}
			}
		}

		// Require at least a 2x2 footprint (and <= 4x4 bounding box)
		if (pool.size() < 4 || (maxX - minX) < 1 || (maxZ - minZ) < 1 || (maxX - minX) > 3 || (maxZ - minZ) > 3) {
			return null;
		}

		// Every horizontal border block around the pool must be solid ground; at least half the perimeter must be ritual-decorated
		int perimeterEdges = 0;
		int ritualDecorCount = 0;
		for (BlockPos cell : pool) {
			if (!level.getBlockState(cell.below()).isCollisionShapeFullBlock(level, cell.below())) {
				return null;
			}
			for (Direction dir : Direction.Plane.HORIZONTAL) {
				BlockPos edge = cell.relative(dir);
				if (pool.contains(edge)) continue;
				perimeterEdges++;
				BlockState edgeState = level.getBlockState(edge);
				BlockState aboveEdge = level.getBlockState(edge.above());
				if (!edgeState.isCollisionShapeFullBlock(level, edge)) {
					return null;
				}
				if (isRitualBorderBlock(level, edge, edgeState) || isRitualTopDecoration(aboveEdge)) {
					ritualDecorCount++;
				}
			}
		}
		return ritualDecorCount >= 4 && ritualDecorCount * 2 >= perimeterEdges ? pool : null;
	}

	private static boolean isRitualBorderBlock(ServerLevel level, BlockPos pos, BlockState state) {
		if (PortalFrameShape.isValidFrameBlock(level, pos, state)) return true;
		return state.is(Blocks.MOSS_BLOCK)
				|| state.is(Blocks.MYCELIUM)
				|| state.is(Blocks.PODZOL)
				|| state.is(Blocks.GOLD_BLOCK)
				|| state.is(Blocks.DIAMOND_BLOCK)
				|| state.is(Blocks.GLOWSTONE)
				|| state.is(Blocks.SEA_LANTERN)
				|| state.is(Blocks.BUDDING_AMETHYST);
	}

	private static boolean isRitualTopDecoration(BlockState state) {
		if (state.isAir()) return false;
		if (state.is(BlockTags.FLOWERS) || state.is(BlockTags.LEAVES) || state.is(BlockTags.SAPLINGS)) return true;
		if (state.is(Blocks.AMETHYST_CLUSTER) || state.is(Blocks.LARGE_AMETHYST_BUD)
				|| state.is(Blocks.SHORT_GRASS) || state.is(Blocks.TALL_GRASS)
				|| state.is(Blocks.FERN) || state.is(Blocks.MOSS_CARPET)
				|| state.is(Blocks.RED_MUSHROOM) || state.is(Blocks.BROWN_MUSHROOM)
				|| state.is(Blocks.TORCH) || state.is(Blocks.SOUL_TORCH)
				|| state.is(Blocks.LANTERN) || state.is(Blocks.SOUL_LANTERN)) {
			return true;
		}
		Identifier id = BuiltInRegistries.BLOCK.getKey(state.getBlock());
		return id.getNamespace().equals(GeogenesisDimensions.MOD_ID);
	}

	// ---------------------------------------------------------------------
	// Shared VFX / Audio / Key consumption
	// ---------------------------------------------------------------------

	private static void playActivateEffects(ServerLevel level, BlockPos pos) {
		level.playSound(null, pos, SoundEvents.END_PORTAL_SPAWN, SoundSource.BLOCKS, 0.75F, 1.15F);
		level.sendParticles(ParticleTypes.PORTAL, pos.getX() + 0.5, pos.getY() + 1.0, pos.getZ() + 0.5,
				40, 0.8, 0.8, 0.8, 0.15);
	}

	private static void spawnVisualLightning(ServerLevel level, BlockPos pos) {
		LightningBolt bolt = EntityTypes.LIGHTNING_BOLT.create(level, EntitySpawnReason.TRIGGERED);
		if (bolt != null) {
			bolt.setPos(pos.getX() + 0.5, pos.getY(), pos.getZ() + 0.5);
			bolt.setVisualOnly(true);
			level.addFreshEntity(bolt);
		}
	}

	private static void consumeKeyIfConfigured(Player player, InteractionHand hand, GeogenesisDimensionsConfig.PortalSettings cfg) {
		if (cfg.consumeKeyOnActivate() && !player.getAbilities().instabuild) {
			player.getItemInHand(hand).shrink(1);
		}
	}
}
