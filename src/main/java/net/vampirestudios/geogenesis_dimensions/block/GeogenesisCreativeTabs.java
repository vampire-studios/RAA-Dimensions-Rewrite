package net.vampirestudios.geogenesis_dimensions.block;

import net.fabricmc.fabric.api.creativetab.v1.FabricCreativeModeTab;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Block;
import net.vampirestudios.geogenesis_dimensions.GeogenesisDimensionsConfig;
import net.vampirestudios.geogenesis_dimensions.registry.MaterialRegistryHandles;

import static net.vampirestudios.geogenesis_dimensions.GeogenesisDimensions.MOD_ID;
import static net.vampirestudios.geogenesis_dimensions.GeogenesisDimensions.modId;

public final class GeogenesisCreativeTabs {
	public static CreativeModeTab MAIN;

	private GeogenesisCreativeTabs() {}

	public static void init() {
		MAIN = Registry.register(BuiltInRegistries.CREATIVE_MODE_TAB,
				modId("main"),
				FabricCreativeModeTab.builder()
						.title(Component.translatable("itemGroup." + MOD_ID + ".main"))
						.icon(() -> new ItemStack(PortalItems.PORTAL_KEY))
						.displayItems((parameters, output) -> {
							add(output, GeogenesisBlocks.FRAME_TEMPERATE);
							add(output, GeogenesisBlocks.FRAME_ARID);
							add(output, GeogenesisBlocks.FRAME_TROPICAL);
							add(output, GeogenesisBlocks.FRAME_FROZEN);
							add(output, GeogenesisBlocks.FRAME_SWAMPY);
							add(output, GeogenesisBlocks.FRAME_SKY_END);
							add(output, GeogenesisBlocks.FRAME_INFERNAL);
							add(output, GeogenesisBlocks.RING_SOCKET);
							add(output, GeogenesisBlocks.SHRINE_PORTAL);
							output.accept(new ItemStack(PortalItems.PORTAL_LOCATOR));
							// Blank Dimensional Key (for Survival-style attuning / imprinting)
							output.accept(new ItemStack(PortalItems.PORTAL_KEY));

							for (int i = 0; i < portalKeyCount(); i++) {
								ItemStack key = new ItemStack(PortalItems.PORTAL_KEY);
								key.set(PortalItems.PORTAL_INDEX, i);
								output.accept(key);
							}

							// Real per-material blocks, registered at world load via RRE -
							// listed straight from the live registration handles (empty
							// outside a loaded world).
							for (Block block : MaterialRegistryHandles.allBlocks()) {
								add(output, block);
							}
						})
						.build());
	}

	private static int portalKeyCount() {
		return Math.max(1, GeogenesisDimensionsConfig.active().dimensionsPerWorld());
	}

	private static void add(CreativeModeTab.Output output, Block block) {
		output.accept(new ItemStack(block));
	}
}
