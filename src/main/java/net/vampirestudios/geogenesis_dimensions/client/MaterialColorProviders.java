package net.vampirestudios.geogenesis_dimensions.client;

import net.fabricmc.fabric.api.client.rendering.v1.BlockColorRegistry;
import net.fabricmc.fabric.api.resource.v1.ResourceLoader;
import net.minecraft.resources.Identifier;
import net.minecraft.server.packs.PackType;
import net.minecraft.world.level.block.Block;
import net.vampirestudios.geogenesis_dimensions.block.ParametricMaterialBlocks;
import net.vampirestudios.geogenesis_dimensions.material.MaterialColorTable;

final class MaterialColorProviders {
	private static final String MOD_ID = "geogenesis_dimensions";

	private MaterialColorProviders() {}

	static void init() {
		register();
		ResourceLoader.get(PackType.CLIENT_RESOURCES).registerReloadListener(
				Identifier.fromNamespaceAndPath(MOD_ID, "material_color_providers"),
				(manager, applyExecutor, preparationBarrier, profiler) ->
						preparationBarrier.wait(null).thenRunAsync(MaterialColorProviders::register, applyExecutor)
		);
	}

	private static void register() {
		registerStone(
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

		registerWood(
				ParametricMaterialBlocks.STRIPPED_LOG,
				ParametricMaterialBlocks.STRIPPED_WOOD,
				ParametricMaterialBlocks.PLANKS,
				ParametricMaterialBlocks.STAIRS,
				ParametricMaterialBlocks.SLAB,
				ParametricMaterialBlocks.FENCE,
				ParametricMaterialBlocks.FENCE_GATE,
				ParametricMaterialBlocks.DOOR,
				ParametricMaterialBlocks.TRAPDOOR,
				ParametricMaterialBlocks.BUTTON,
				ParametricMaterialBlocks.PRESSURE_PLATE
		);

		registerBark(ParametricMaterialBlocks.WOOD);
		registerLogDualTint(ParametricMaterialBlocks.LOG);
		registerLeaves(ParametricMaterialBlocks.LEAVES);
		registerSapling(ParametricMaterialBlocks.SAPLING);
	}

	private static void registerStone(Block... blocks) {
		BlockColorRegistry.register((state, level, pos, tintValues) ->
				tintValues.add(opaque(MaterialColorTable.stoneColor(state.getValue(ParametricMaterialBlocks.MAT)))), blocks);
	}

	private static void registerWood(Block... blocks) {
		BlockColorRegistry.register((state, level, pos, tintValues) ->
				tintValues.add(opaque(MaterialColorTable.woodColor(state.getValue(ParametricMaterialBlocks.MAT)))), blocks);
	}

	private static void registerBark(Block... blocks) {
		BlockColorRegistry.register((state, level, pos, tintValues) ->
				tintValues.add(opaque(MaterialColorTable.barkColor(state.getValue(ParametricMaterialBlocks.MAT)))), blocks);
	}

	/** tintIndex 0 = primary/wood-grain (inner), tintIndex 1 = bark (ring overlay + sides) - matches {@code sharedLayeredLogModel}'s face tintIndexes. */
	private static void registerLogDualTint(Block... blocks) {
		BlockColorRegistry.register((state, level, pos, tintValues) -> {
			int mat = state.getValue(ParametricMaterialBlocks.MAT);
			tintValues.add(opaque(MaterialColorTable.woodColor(mat)));
			tintValues.add(opaque(MaterialColorTable.barkColor(mat)));
		}, blocks);
	}

	private static void registerLeaves(Block... blocks) {
		BlockColorRegistry.register((state, level, pos, tintValues) ->
				tintValues.add(opaque(MaterialColorTable.leavesColor(state.getValue(ParametricMaterialBlocks.MAT)))), blocks);
	}

	private static void registerSapling(Block... blocks) {
		BlockColorRegistry.register((state, level, pos, tintValues) -> {
			int mat = state.getValue(ParametricMaterialBlocks.MAT);
			tintValues.add(opaque(MaterialColorTable.woodColor(mat)));
			tintValues.add(opaque(MaterialColorTable.woodLeavesColor(mat)));
		}, blocks);
	}

	private static int opaque(int color) {
		return color | 0xFF000000;
	}
}
