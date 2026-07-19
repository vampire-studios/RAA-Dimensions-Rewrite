package net.vampirestudios.geogenesis_dimensions.block;

import net.fabricmc.fabric.api.creativetab.v1.FabricCreativeModeTab;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Block;
import net.vampirestudios.geogenesis_dimensions.GeogenesisDimensionsConfig;
import net.vampirestudios.geogenesis_dimensions.material.MaterialAllocator;

import java.util.List;

public final class GeogenesisCreativeTabs {
	private static final String MOD_ID = "geogenesis_dimensions";

	public static CreativeModeTab MAIN;

	private GeogenesisCreativeTabs() {}

	public static void init() {
		MAIN = Registry.register(BuiltInRegistries.CREATIVE_MODE_TAB,
				Identifier.fromNamespaceAndPath(MOD_ID, "main"),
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

							for (int i = 0; i < portalKeyCount(); i++) {
								ItemStack key = new ItemStack(PortalItems.PORTAL_KEY);
								key.set(PortalItems.PORTAL_INDEX, i);
								output.accept(key);
							}

							for (Block block : stoneMaterialBlocks()) {
								addMaterialVariants(output, block, MaterialAllocator.knownStoneIndices());
							}
							for (Block block : woodMaterialBlocks()) {
								addMaterialVariants(output, block, MaterialAllocator.knownWoodIndices());
							}
						})
						.build());
	}

	private static int portalKeyCount() {
		return Math.max(1, GeogenesisDimensionsConfig.active().dimensionsPerWorld());
	}

	private static List<Block> stoneMaterialBlocks() {
		return List.of(
				ParametricMaterialBlocks.STONE,
				ParametricMaterialBlocks.STONE_WALL,
				ParametricMaterialBlocks.STONE_BRICKS,
				ParametricMaterialBlocks.STONE_STAIRS,
				ParametricMaterialBlocks.STONE_SLAB,
				ParametricMaterialBlocks.STONE_BRICK_WALL,
				ParametricMaterialBlocks.POLISHED_STONE,
				ParametricMaterialBlocks.POLISHED_STONE_STAIRS,
				ParametricMaterialBlocks.POLISHED_STONE_SLAB,
				ParametricMaterialBlocks.POLISHED_STONE_WALL,
				ParametricMaterialBlocks.CHISELED_STONE,
				ParametricMaterialBlocks.STONE_TILES
		);
	}

	private static List<Block> woodMaterialBlocks() {
		return List.of(
				ParametricMaterialBlocks.LOG,
				ParametricMaterialBlocks.STRIPPED_LOG,
				ParametricMaterialBlocks.WOOD,
				ParametricMaterialBlocks.STRIPPED_WOOD,
				ParametricMaterialBlocks.PLANKS,
				ParametricMaterialBlocks.STAIRS,
				ParametricMaterialBlocks.SLAB,
				ParametricMaterialBlocks.FENCE,
				ParametricMaterialBlocks.FENCE_GATE,
				ParametricMaterialBlocks.DOOR,
				ParametricMaterialBlocks.TRAPDOOR,
				ParametricMaterialBlocks.BUTTON,
				ParametricMaterialBlocks.PRESSURE_PLATE,
				ParametricMaterialBlocks.LEAVES,
				ParametricMaterialBlocks.SAPLING
		);
	}

	private static void add(CreativeModeTab.Output output, Block block) {
		output.accept(new ItemStack(block));
	}

	private static void addMaterialVariants(CreativeModeTab.Output output, Block block, int[] indices) {
		if (indices.length == 0) {
			addMaterialVariant(output, block, 0);
			return;
		}
		for (int i : indices) {
			addMaterialVariant(output, block, i);
		}
	}

	private static void addMaterialVariant(CreativeModeTab.Output output, Block block, int index) {
		ItemStack stack = new ItemStack(block);
		stack.set(ParametricMaterialBlocks.MATERIAL_INDEX, index);
		output.accept(stack);
	}
}
