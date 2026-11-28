package net.vampirestudios.geogenesis_dimensions;

import com.mojang.brigadier.CommandDispatcher;
import net.fabricmc.fabric.api.command.v2.CommandRegistrationCallback;
import net.minecraft.commands.CommandPermissionLevels;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.commands.arguments.IntegerArgument;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Relative;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.portal.TeleportTransition;
import net.minecraft.world.phys.Vec3;
import net.vampirestudios.geogenesis_dimensions.api.GeneratedDimensionCatalog;
import net.vampirestudios.geogenesis_dimensions.api.GeneratedDimensionMetadata;
import net.vampirestudios.geogenesis_dimensions.block.PortalReturnPlacer;
import net.vampirestudios.geogenesis_dimensions.environment.DimensionEnvironment;
import net.vampirestudios.geogenesis_dimensions.registry.MaterialSeed;

import java.util.List;
import java.util.Locale;

/**
 * Operator/debug commands under {@code /geogenesis}:
 * <ul>
 *   <li>{@code /geogenesis list}: lists every generated dimension, its index, archetype, terrain shape, and environment rules.</li>
 *   <li>{@code /geogenesis info}: prints seed and detailed metadata for the current dimension.</li>
 *   <li>{@code /geogenesis tp <index>}: teleports the executing player to the 1-based dimension index via {@link PortalReturnPlacer}.</li>
 * </ul>
 */
public final class GeogenesisCommands {

	private GeogenesisCommands() {}

	public static void register() {
		CommandRegistrationCallback.EVENT.register((dispatcher, registryAccess, environment) -> registerCommands(dispatcher));
	}

	private static void registerCommands(CommandDispatcher<CommandSourceStack> dispatcher) {
		dispatcher.register(Commands.literal("geogenesis")
				// Must be vanilla's PermissionProviderCheck: since 26.x the command tree
				// rejects arbitrary requires() lambdas ("use PermissionProviderCheck instead").
				.requires(Commands.hasPermission(CommandPermissionLevels.LEVEL_GAMEMASTERS))
				.then(Commands.literal("list")
						.executes(ctx -> listDimensions(ctx.getSource())))
				.then(Commands.literal("info")
						.executes(ctx -> inspectCurrentDimension(ctx.getSource())))
				.then(Commands.literal("tp")
						// Vanilla's wrapped argument, not Brigadier's IntegerArgumentType: since
						// 26.x the command tree rejects raw Brigadier types ("Invalid argument type").
						.then(Commands.argument("index", IntegerArgument.integer(1))
								.executes(ctx -> teleportToIndex(
										ctx.getSource(),
										IntegerArgument.getInteger(ctx, "index")
								)))));
	}

	private static int listDimensions(CommandSourceStack source) {
		List<GeneratedDimensionMetadata> all = GeneratedDimensionCatalog.all();
		if (all.isEmpty()) {
			source.sendSuccess(() -> Component.literal("No generated dimensions in this world."), false);
			return 0;
		}

		String seedText = MaterialSeed.active().isPresent()
				? Long.toString(MaterialSeed.active().getAsLong())
				: "unknown";
		source.sendSuccess(() -> Component.literal("Geogenesis Dimensions (" + all.size() + ", seed " + seedText + "):"), false);
		for (int i = 0; i < all.size(); i++) {
			GeneratedDimensionMetadata meta = all.get(i);
			String suffix = DimensionEnvironment.labelSuffix(meta.dimensionKey());
			String line = String.format(Locale.ROOT, " #%d %s [%s / %s%s] (%s)",
					i + 1,
					meta.displayName(),
					meta.archetype().displayName(),
					meta.terrainShape().name(),
					suffix,
					meta.dimensionKey().identifier());
			source.sendSuccess(() -> Component.literal(line), false);
		}
		return all.size();
	}

	private static int inspectCurrentDimension(CommandSourceStack source) {
		ResourceKey<Level> key = source.getLevel().dimension();
		var maybeMeta = GeneratedDimensionCatalog.get(key);
		if (maybeMeta.isEmpty()) {
			source.sendSuccess(() -> Component.literal("Current dimension (" + key.identifier() + ") is not a generated Geogenesis dimension."), false);
			return 0;
		}
		GeneratedDimensionMetadata meta = maybeMeta.get();
		DimensionEnvironment.Effects effects = DimensionEnvironment.effectsFor(key);
		String summary = String.format(
				Locale.ROOT,
				"%s (%s) | Archetype: %s | Shape: %s | Biomes: %d | Gravity: %.2fx | Hazard: %s | Boon: %s",
				meta.displayName(),
				key.identifier(),
				meta.archetype().displayName(),
				meta.terrainShape().name(),
				meta.biomeIds().size(),
				effects.gravityScale(),
				effects.hazard().id(),
				effects.boon().id()
		);
		source.sendSuccess(() -> Component.literal(summary), false);
		return 1;
	}

	private static int teleportToIndex(CommandSourceStack source, int oneBasedIndex) {
		ServerPlayer player = source.getPlayer();
		if (player == null) {
			source.sendFailure(Component.literal("This command must be run by a player."));
			return 0;
		}
		int portalIndex = oneBasedIndex - 1;
		ServerLevel current = source.getLevel();
		ResourceKey<Level> targetKey = PortalAttachments.getTargetForPortalIndex(current, portalIndex);
		if (targetKey == null) {
			source.sendFailure(Component.literal("No dimension exists at index #" + oneBasedIndex + "."));
			return 0;
		}
		ServerLevel targetLevel = source.getServer().getLevel(targetKey);
		if (targetLevel == null) {
			source.sendFailure(Component.literal("Target dimension " + targetKey.identifier() + " is not loaded."));
			return 0;
		}

		if (current.dimension() == Level.OVERWORLD) {
			PortalAttachments.setReturnPosition(current, player, targetKey, player.blockPosition());
		}
		PortalAttachments.markDiscovered(current, portalIndex);

		BlockPos arrival = PortalReturnPlacer.resolveArrival(targetLevel);
		Vec3 targetPos = Vec3.atBottomCenterOf(arrival);
		String label = PortalAttachments.getLabelForPortalIndex(current, portalIndex);
		TeleportTransition transition = new TeleportTransition(
				targetLevel,
				targetPos,
				Vec3.ZERO,
				player.getYRot(),
				player.getXRot(),
				Relative.union(Relative.ROTATION),
				TeleportTransition.PLAY_PORTAL_SOUND.then(entity -> PortalReturnPlacer.ensureReturnPortalPlaced(targetLevel, arrival))
		);
		player.teleport(transition);
		source.sendSuccess(() -> Component.literal("Teleported to #" + oneBasedIndex + ": " + label), true);
		return 1;
	}
}
