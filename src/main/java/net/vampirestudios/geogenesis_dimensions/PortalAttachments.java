package net.vampirestudios.geogenesis_dimensions;

import com.mojang.serialization.Codec;
import net.fabricmc.fabric.api.attachment.v1.AttachmentRegistry;
import net.fabricmc.fabric.api.attachment.v1.AttachmentType;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

import static net.vampirestudios.geogenesis_dimensions.GeogenesisDimensions.modId;

/**
 * World-scoped, persisted portal routing, discovery, and shrine-dialing state stored on
 * the Overworld level via Fabric Data Attachments.
 */
public final class PortalAttachments {

	/** Legacy arrival point used before terrain-aware arrival scanning was added. */
	public static final BlockPos DIMENSION_SPAWN_POS = new BlockPos(0, 100, 0);

	private static final AttachmentType<List<ResourceKey<Level>>> PORTAL_TARGETS = AttachmentRegistry.create(
			modId("portal_targets"),
			(AttachmentRegistry.Builder<List<ResourceKey<Level>>> b) -> b
					.initializer(List::of)
					.persistent(Level.RESOURCE_KEY_CODEC.listOf())
	);

	private static final AttachmentType<List<String>> PORTAL_LABELS = AttachmentRegistry.create(
			modId("portal_labels"),
			(AttachmentRegistry.Builder<List<String>> b) -> b
					.initializer(List::of)
					.persistent(Codec.STRING.listOf())
	);

	private static final AttachmentType<List<Integer>> DISCOVERED_DIMENSIONS = AttachmentRegistry.create(
			modId("discovered_dimensions"),
			(AttachmentRegistry.Builder<List<Integer>> b) -> b
					.initializer(List::of)
					.persistent(Codec.INT.listOf())
	);

	private static final AttachmentType<Map<String, Integer>> SHRINE_DIALS = AttachmentRegistry.create(
			modId("shrine_dials"),
			(AttachmentRegistry.Builder<Map<String, Integer>> b) -> b
					.initializer(Map::of)
					.persistent(Codec.unboundedMap(Codec.STRING, Codec.INT))
	);

	private static final AttachmentType<Map<ResourceKey<Level>, BlockPos>> RETURN_POSITIONS = AttachmentRegistry.create(
			modId("return_positions"),
			(AttachmentRegistry.Builder<Map<ResourceKey<Level>, BlockPos>> b) -> b
					.initializer(Map::of)
					.persistent(Codec.unboundedMap(Level.RESOURCE_KEY_CODEC, BlockPos.CODEC))
	);

	private static final AttachmentType<Map<String, BlockPos>> PLAYER_RETURN_POSITIONS = AttachmentRegistry.create(
			modId("player_return_positions"),
			(AttachmentRegistry.Builder<Map<String, BlockPos>> b) -> b
					.initializer(Map::of)
					.persistent(Codec.unboundedMap(Codec.STRING, BlockPos.CODEC))
	);

	private static final AttachmentType<Map<ResourceKey<Level>, BlockPos>> ARRIVAL_POSITIONS = AttachmentRegistry.create(
			modId("arrival_positions"),
			(AttachmentRegistry.Builder<Map<ResourceKey<Level>, BlockPos>> b) -> b
					.initializer(Map::of)
					.persistent(Codec.unboundedMap(Level.RESOURCE_KEY_CODEC, BlockPos.CODEC))
	);

	private PortalAttachments() {}

	public static void setPortalTargets(ServerLevel overworld, List<ResourceKey<Level>> targetsByPortalIndex) {
		overworld.setAttached(PORTAL_TARGETS, List.copyOf(targetsByPortalIndex));
	}

	public static void setPortalLabels(ServerLevel overworld, List<String> labelsByPortalIndex) {
		overworld.setAttached(PORTAL_LABELS, List.copyOf(labelsByPortalIndex));
	}

	public static int getPortalCount(ServerLevel currentLevel) {
		ServerLevel overworld = overworld(currentLevel);
		if (overworld == null) return 0;
		return overworld.getAttachedOrCreate(PORTAL_TARGETS).size();
	}

	public static ResourceKey<Level> getTargetForPortalIndex(ServerLevel currentLevel, int portalIndex) {
		ServerLevel overworld = overworld(currentLevel);
		if (overworld == null) return null;
		List<ResourceKey<Level>> targets = overworld.getAttachedOrCreate(PORTAL_TARGETS);
		if (portalIndex < 0 || portalIndex >= targets.size()) return null;
		return targets.get(portalIndex);
	}

	public static String getLabelForPortalIndex(ServerLevel currentLevel, int portalIndex) {
		ServerLevel overworld = overworld(currentLevel);
		if (overworld == null) return "Dimension #" + (portalIndex + 1);
		List<String> labels = overworld.getAttachedOrCreate(PORTAL_LABELS);
		if (portalIndex >= 0 && portalIndex < labels.size()) {
			return labels.get(portalIndex);
		}
		ResourceKey<Level> key = getTargetForPortalIndex(currentLevel, portalIndex);
		if (key != null) {
			return prettifyId(key.identifier().getPath());
		}
		return "Dimension #" + (portalIndex + 1);
	}

	public static boolean markDiscovered(ServerLevel currentLevel, int portalIndex) {
		ServerLevel overworld = overworld(currentLevel);
		if (overworld == null) return false;
		int count = getPortalCount(overworld);
		if (portalIndex < 0 || portalIndex >= count) return false;
		Set<Integer> discovered = new LinkedHashSet<>(overworld.getAttachedOrCreate(DISCOVERED_DIMENSIONS));
		boolean added = discovered.add(portalIndex);
		if (added) {
			overworld.setAttached(DISCOVERED_DIMENSIONS, List.copyOf(discovered));
		}
		return added;
	}

	public static List<Integer> getDiscoveredDimensions(ServerLevel currentLevel) {
		ServerLevel overworld = overworld(currentLevel);
		if (overworld == null) return List.of();
		return overworld.getAttachedOrCreate(DISCOVERED_DIMENSIONS);
	}

	public static List<Integer> getUndiscoveredDimensions(ServerLevel currentLevel) {
		int count = getPortalCount(currentLevel);
		Set<Integer> discovered = new LinkedHashSet<>(getDiscoveredDimensions(currentLevel));
		List<Integer> remaining = new ArrayList<>();
		for (int i = 0; i < count; i++) {
			if (!discovered.contains(i)) remaining.add(i);
		}
		return remaining;
	}

	public static Integer getShrineDial(ServerLevel currentLevel, BlockPos pos) {
		ServerLevel overworld = overworld(currentLevel);
		if (overworld == null) return null;
		return overworld.getAttachedOrCreate(SHRINE_DIALS).get(posKey(currentLevel, pos));
	}

	public static void setShrineDial(ServerLevel currentLevel, BlockPos pos, int portalIndex) {
		ServerLevel overworld = overworld(currentLevel);
		if (overworld == null) return;
		Map<String, Integer> map = new HashMap<>(overworld.getAttachedOrCreate(SHRINE_DIALS));
		map.put(posKey(currentLevel, pos), portalIndex);
		overworld.setAttached(SHRINE_DIALS, Map.copyOf(map));
	}

	public static void clearShrineDial(ServerLevel currentLevel, BlockPos pos) {
		ServerLevel overworld = overworld(currentLevel);
		if (overworld == null) return;
		Map<String, Integer> existing = overworld.getAttachedOrCreate(SHRINE_DIALS);
		String key = posKey(currentLevel, pos);
		if (!existing.containsKey(key)) return;
		Map<String, Integer> updated = new HashMap<>(existing);
		updated.remove(key);
		overworld.setAttached(SHRINE_DIALS, Map.copyOf(updated));
	}

	/** Deterministically maps any Overworld coordinates to a generated dimension index for natural shrines/rifts. */
	public static int naturalIndexForPosition(ServerLevel level, BlockPos pos) {
		int count = getPortalCount(level);
		if (count <= 0) return 0;
		long hash = ((long) (pos.getX() >> 5) * 341873128712L)
				^ ((long) (pos.getZ() >> 5) * 132897987541L)
				^ level.getSeed();
		hash ^= (hash >>> 33);
		hash *= 0xff51afd7ed558ccdL;
		hash ^= (hash >>> 33);
		return Math.floorMod(hash, count);
	}

	public static void setReturnPosition(ServerLevel overworld, ResourceKey<Level> targetDim, BlockPos pos) {
		Map<ResourceKey<Level>, BlockPos> current = new HashMap<>(overworld.getAttachedOrCreate(RETURN_POSITIONS));
		current.put(targetDim, pos.immutable());
		overworld.setAttached(RETURN_POSITIONS, Map.copyOf(current));
	}

	public static void setReturnPosition(ServerLevel overworld, Entity entity, ResourceKey<Level> targetDim, BlockPos pos) {
		setReturnPosition(overworld, targetDim, pos);
		if (entity instanceof Player player) {
			Map<String, BlockPos> perPlayer = new HashMap<>(overworld.getAttachedOrCreate(PLAYER_RETURN_POSITIONS));
			perPlayer.put(playerReturnKey(player.getUUID(), targetDim), pos.immutable());
			overworld.setAttached(PLAYER_RETURN_POSITIONS, Map.copyOf(perPlayer));
		}
	}

	public static BlockPos getReturnPosition(ServerLevel overworld, ResourceKey<Level> targetDim) {
		return overworld.getAttachedOrCreate(RETURN_POSITIONS).get(targetDim);
	}

	public static BlockPos getReturnPosition(ServerLevel overworld, Entity entity, ResourceKey<Level> targetDim) {
		if (entity instanceof Player player) {
			BlockPos personal = overworld.getAttachedOrCreate(PLAYER_RETURN_POSITIONS)
					.get(playerReturnKey(player.getUUID(), targetDim));
			if (personal != null) return personal;
		}
		return getReturnPosition(overworld, targetDim);
	}

	private static String playerReturnKey(UUID playerId, ResourceKey<Level> targetDim) {
		return playerId + "|" + targetDim.identifier();
	}

	public static void setArrivalPosition(ServerLevel overworld, ResourceKey<Level> dimension, BlockPos pos) {
		Map<ResourceKey<Level>, BlockPos> current = new HashMap<>(overworld.getAttachedOrCreate(ARRIVAL_POSITIONS));
		current.put(dimension, pos.immutable());
		overworld.setAttached(ARRIVAL_POSITIONS, Map.copyOf(current));
	}

	public static BlockPos getArrivalPosition(ServerLevel overworld, ResourceKey<Level> dimension) {
		return overworld.getAttachedOrCreate(ARRIVAL_POSITIONS).get(dimension);
	}

	private static ServerLevel overworld(ServerLevel currentLevel) {
		return currentLevel == null ? null : currentLevel.getServer().getLevel(Level.OVERWORLD);
	}

	private static String posKey(ServerLevel level, BlockPos pos) {
		return level.dimension().identifier() + "@" + pos.getX() + "," + pos.getY() + "," + pos.getZ();
	}

	private static String prettifyId(String path) {
		String[] parts = path.split("_");
		StringBuilder sb = new StringBuilder();
		for (String part : parts) {
			if (part.isEmpty()) continue;
			if (!sb.isEmpty()) sb.append(' ');
			sb.append(Character.toUpperCase(part.charAt(0))).append(part.substring(1));
		}
		return sb.isEmpty() ? path : sb.toString();
	}
}
