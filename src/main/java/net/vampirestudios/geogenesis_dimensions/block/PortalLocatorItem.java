package net.vampirestudios.geogenesis_dimensions.block;

import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.TagKey;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.levelgen.structure.Structure;
import net.vampirestudios.geogenesis_dimensions.OverworldPortalStructure;

import static net.vampirestudios.geogenesis_dimensions.GeogenesisDimensions.MOD_ID;

public class PortalLocatorItem extends Item {

	private static final TagKey<Structure> PORTAL_SHRINES = TagKey.create(
			Registries.STRUCTURE,
			OverworldPortalStructure.PORTAL_SHRINES_TAG
	);
	private static final int SEARCH_RADIUS = 128;
	private static final int COOLDOWN_TICKS = 100;

	public PortalLocatorItem(Properties properties) {
		super(properties);
	}

	@Override
	public InteractionResult use(Level level, Player player, InteractionHand hand) {
		if (!(level instanceof ServerLevel serverLevel)) {
			return InteractionResult.SUCCESS;
		}

		if (!serverLevel.dimension().equals(Level.OVERWORLD)) {
			player.sendSystemMessage(Component.translatable("item." + MOD_ID + ".portal_locator.not_overworld"));
			return InteractionResult.SUCCESS;
		}

		player.getCooldowns().addCooldown(player.getItemInHand(hand), COOLDOWN_TICKS);
		BlockPos nearest = serverLevel.findNearestMapStructure(PORTAL_SHRINES, player.blockPosition(), SEARCH_RADIUS, false);
		if (nearest == null) {
			player.sendSystemMessage(Component.translatable("item." + MOD_ID + ".portal_locator.not_found"));
			return InteractionResult.SUCCESS;
		}

		player.sendSystemMessage(Component.translatable(
				"item." + MOD_ID + ".portal_locator.found",
				nearest.getX(),
				nearest.getZ()
		));
		return InteractionResult.SUCCESS;
	}
}
