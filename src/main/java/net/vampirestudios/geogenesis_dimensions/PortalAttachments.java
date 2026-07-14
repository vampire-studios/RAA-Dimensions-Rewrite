package net.vampirestudios.geogenesis_dimensions;

import com.mojang.serialization.Codec;
import net.fabricmc.fabric.api.attachment.v1.AttachmentRegistry;
import net.fabricmc.fabric.api.attachment.v1.AttachmentType;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.Level;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * World-scoped, persisted portal routing state - lives on the overworld level (an
 * arbitrary but consistent choice; this data isn't really "about" the overworld, it's
 * server-wide, but attachments are level-scoped so it needs a home). Mirrors the exact
 * pattern already proven in RAA-Materials' {@code MaterialAttachments}: an
 * AttachmentType per piece of state, backed by a Codec, read/written via
 * {@code ServerLevel#getAttachedOrCreate}/{@code #setAttached}.
 * <p>
 * Two pieces of state:
 * <ul>
 *   <li>{@code PORTAL_TARGETS} - which generated dimension each {@code portal_index}
 *       (one per generated dimension, assigned in generation order - see
 *       {@code GeogenesisDimensions.generateForWorldSeed}) leads to. Populated once at
 *       world-generation time and never changes after.</li>
 *   <li>{@code RETURN_POSITIONS} - for each generated dimension, the overworld
 *       position of the most recently used/created portal leading to it. Updated
 *       every time a player opens an overworld portal targeting that dimension.</li>
 * </ul>
 */
public final class PortalAttachments {

	public static final String MOD_ID = "geogenesis_dimensions";

	/** Fixed arrival point in every generated dimension - a return portal is guaranteed to exist here. */
	public static final BlockPos DIMENSION_SPAWN_POS = new BlockPos(0, 100, 0);

	private static final AttachmentType<List<ResourceKey<Level>>> PORTAL_TARGETS = AttachmentRegistry.create(
			Identifier.fromNamespaceAndPath(MOD_ID, "portal_targets"),
			(AttachmentRegistry.Builder<List<ResourceKey<Level>>> b) -> b
					.initializer(List::of)
					.persistent(Level.RESOURCE_KEY_CODEC.listOf())
	);

	private static final AttachmentType<Map<ResourceKey<Level>, BlockPos>> RETURN_POSITIONS = AttachmentRegistry.create(
			Identifier.fromNamespaceAndPath(MOD_ID, "return_positions"),
			(AttachmentRegistry.Builder<Map<ResourceKey<Level>, BlockPos>> b) -> b
					.initializer(Map::of)
					.persistent(Codec.unboundedMap(Level.RESOURCE_KEY_CODEC, BlockPos.CODEC))
	);

	private PortalAttachments() {}

	/** Called once per world, at generation time - see GeogenesisDimensions.generateForWorldSeed. */
	public static void setPortalTargets(ServerLevel overworld, List<ResourceKey<Level>> targetsByPortalIndex) {
		overworld.setAttached(PORTAL_TARGETS, List.copyOf(targetsByPortalIndex));
	}

	public static ResourceKey<Level> getTargetForPortalIndex(ServerLevel currentLevel, int portalIndex) {
		ServerLevel overworld = currentLevel.getServer().getLevel(Level.OVERWORLD);
		if (overworld == null) return null;
		List<ResourceKey<Level>> targets = overworld.getAttachedOrCreate(PORTAL_TARGETS);
		if (portalIndex < 0 || portalIndex >= targets.size()) return null;
		return targets.get(portalIndex);
	}

	public static void setReturnPosition(ServerLevel overworld, ResourceKey<Level> targetDim, BlockPos pos) {
		Map<ResourceKey<Level>, BlockPos> current = new HashMap<>(overworld.getAttachedOrCreate(RETURN_POSITIONS));
		current.put(targetDim, pos.immutable());
		overworld.setAttached(RETURN_POSITIONS, Map.copyOf(current));
	}

	public static BlockPos getReturnPosition(ServerLevel overworld, ResourceKey<Level> targetDim) {
		return overworld.getAttachedOrCreate(RETURN_POSITIONS).get(targetDim);
	}
}
