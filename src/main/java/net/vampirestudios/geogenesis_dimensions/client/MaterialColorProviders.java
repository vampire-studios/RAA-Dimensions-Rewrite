package net.vampirestudios.geogenesis_dimensions.client;

import net.fabricmc.fabric.api.client.rendering.v1.BlockColorRegistry;
import net.fabricmc.fabric.api.resource.v1.ResourceLoader;
import net.minecraft.server.packs.PackType;
import net.minecraft.world.level.block.Block;
import net.vampirestudios.geogenesis_dimensions.block.MaterialBound;
import net.vampirestudios.geogenesis_dimensions.block.MaterialShape;
import net.vampirestudios.geogenesis_dimensions.material.MaterialColorTable;
import net.vampirestudios.geogenesis_dimensions.registry.MaterialRegistryHandles;

import static net.vampirestudios.geogenesis_dimensions.GeogenesisDimensions.modId;

/**
 * Registers block tint providers for the per-material blocks the RRE loader created
 * for the active world. The blocks only exist once a world load has run, so this
 * re-registers on every client resource reload (the generated asset pack activation
 * triggers one), picking up whatever is currently in {@link MaterialRegistryHandles}.
 */
final class MaterialColorProviders {
	private MaterialColorProviders() {}

	static void init() {
		register();
		ResourceLoader.get(PackType.CLIENT_RESOURCES).registerReloadListener(
				modId("material_color_providers"),
				(manager, applyExecutor, preparationBarrier, profiler) ->
						preparationBarrier.wait(null).thenRunAsync(MaterialColorProviders::register, applyExecutor)
		);
	}

	private static void register() {
		MaterialRegistryHandles.forEachBlock(MaterialColorProviders::registerFor);
	}

	private static void registerFor(MaterialShape shape, Block block) {
		if (!(block instanceof MaterialBound bound)) return;
		int index = bound.definition().index();

		// tintIndex 0 = primary/wood-grain (inner), tintIndex 1 = bark (ring overlay
		// + sides) - matches the layered log model's face tintIndexes.
		if (shape == MaterialShape.LOG) {
			BlockColorRegistry.register((state, level, pos, tintValues) -> {
				tintValues.add(opaque(MaterialColorTable.woodColor(index)));
				tintValues.add(opaque(MaterialColorTable.barkColor(index)));
			}, block);
		} else if (shape == MaterialShape.WOOD) {
			BlockColorRegistry.register((state, level, pos, tintValues) ->
					tintValues.add(opaque(MaterialColorTable.barkColor(index))), block);
		} else if (shape == MaterialShape.SAPLING) {
			BlockColorRegistry.register((state, level, pos, tintValues) -> {
				tintValues.add(opaque(MaterialColorTable.woodColor(index)));
				tintValues.add(opaque(MaterialColorTable.woodLeavesColor(index)));
			}, block);
		} else if (shape == MaterialShape.LEAVES) {
			BlockColorRegistry.register((state, level, pos, tintValues) ->
					tintValues.add(opaque(MaterialColorTable.leavesColor(index))), block);
		} else {
			int color = shape.family() == net.vampirestudios.geogenesis_dimensions.material.MaterialDefinition.Family.STONE
					? MaterialColorTable.stoneColor(index)
					: MaterialColorTable.woodColor(index);
			BlockColorRegistry.register((state, level, pos, tintValues) ->
					tintValues.add(opaque(color)), block);
		}
	}

	private static int opaque(int color) {
		return color | 0xFF000000;
	}
}
