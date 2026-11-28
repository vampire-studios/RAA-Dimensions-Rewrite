package net.vampirestudios.geogenesis_dimensions.block;

import net.minecraft.ChatFormatting;
import net.minecraft.core.component.DataComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.component.TooltipDisplay;
import net.minecraft.world.level.Level;
import net.vampirestudios.geogenesis_dimensions.PortalAttachments;

import java.util.List;
import java.util.function.Consumer;

import static net.vampirestudios.geogenesis_dimensions.GeogenesisDimensions.MOD_ID;

/**
 * Unified Dimensional Key item:
 * <ul>
 *   <li><b>Blank key</b> (no {@code portal_index}): craftable in Survival; sneak-right-click
 *       in air to attune to an undiscovered dimension (or right-click a dialed Shrine to copy its target).</li>
 *   <li><b>Attuned key</b>: right-click in air to inspect its target dimension &amp; usage options;
 *       use on a Frame, Ring Socket, Shrine, or toss into a bordered Water/Lava pool to open a portal!</li>
 * </ul>
 */
public class PortalKeyItem extends Item {

	public PortalKeyItem(Properties properties) {
		super(properties);
	}

	@Override
	public void appendHoverText(
			ItemStack stack,
			TooltipContext context,
			TooltipDisplay tooltipDisplay,
			Consumer<Component> tooltipAdder,
			TooltipFlag flag
	) {
		Integer index = stack.get(PortalItems.PORTAL_INDEX);
		if (index == null) {
			tooltipAdder.accept(Component.translatable("item." + MOD_ID + ".portal_key.tooltip.blank")
					.withStyle(ChatFormatting.GRAY));
		} else {
			tooltipAdder.accept(Component.translatable("item." + MOD_ID + ".portal_key.tooltip.bound", index + 1)
					.withStyle(ChatFormatting.AQUA));
		}
	}

	@Override
	public InteractionResult use(Level level, Player player, InteractionHand hand) {
		ItemStack stack = player.getItemInHand(hand);
		if (!(level instanceof ServerLevel serverLevel)) {
			return InteractionResult.SUCCESS;
		}

		Integer index = stack.get(PortalItems.PORTAL_INDEX);
		if (index == null) {
			if (!player.isShiftKeyDown()) {
				player.sendOverlayMessage(Component.translatable("item." + MOD_ID + ".portal_key.blank_hint"));
				return InteractionResult.SUCCESS;
			}
			int count = PortalAttachments.getPortalCount(serverLevel);
			if (count <= 0) {
				player.sendOverlayMessage(Component.translatable("item." + MOD_ID + ".portal_key.no_dimensions"));
				return InteractionResult.SUCCESS;
			}
			List<Integer> undiscovered = PortalAttachments.getUndiscoveredDimensions(serverLevel);
			int chosen = !undiscovered.isEmpty()
					? undiscovered.get(serverLevel.getRandom().nextInt(undiscovered.size()))
					: serverLevel.getRandom().nextInt(count);

			attuneStack(serverLevel, player, hand, stack, chosen);
			return InteractionResult.SUCCESS;
		}

		String label = PortalAttachments.getLabelForPortalIndex(serverLevel, index);
		// Ensure custom display name stays synced with the real world's dimension name
		stack.set(DataComponents.CUSTOM_NAME, Component.translatable("item." + MOD_ID + ".portal_key.named", label));
		player.sendOverlayMessage(Component.translatable("item." + MOD_ID + ".portal_key.attuned_hint", label));
		return InteractionResult.SUCCESS;
	}

	static void attuneStack(ServerLevel level, Player player, InteractionHand hand, ItemStack stack, int portalIndex) {
		String label = PortalAttachments.getLabelForPortalIndex(level, portalIndex);
		PortalAttachments.markDiscovered(level, portalIndex);

		ItemStack attuned = new ItemStack(PortalItems.PORTAL_KEY, 1);
		attuned.set(PortalItems.PORTAL_INDEX, portalIndex);
		attuned.set(DataComponents.CUSTOM_NAME, Component.translatable("item." + MOD_ID + ".portal_key.named", label));

		if (stack.getCount() == 1 && !player.getAbilities().instabuild) {
			player.setItemInHand(hand, attuned);
		} else {
			if (!player.getAbilities().instabuild) {
				stack.shrink(1);
			}
			if (!player.getInventory().add(attuned)) {
				level.addFreshEntity(new net.minecraft.world.entity.item.ItemEntity(
						level, player.getX(), player.getY() + 0.5, player.getZ(), attuned));
			}
		}

		level.playSound(null, player.blockPosition(), SoundEvents.AMETHYST_BLOCK_CHIME, SoundSource.PLAYERS, 1.0F, 1.15F);
		player.sendOverlayMessage(Component.translatable("item." + MOD_ID + ".portal_key.attuned", label));
	}
}
