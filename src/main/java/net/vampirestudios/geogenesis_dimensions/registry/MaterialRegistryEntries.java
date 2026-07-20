package net.vampirestudios.geogenesis_dimensions.registry;

import com.nerjal.registry_shenanigans.ExtensionRegisterHelper;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.block.Block;
import net.vampirestudios.geogenesis_dimensions.block.MaterialShape;
import net.vampirestudios.geogenesis_dimensions.material.MaterialDefinition;

import java.util.LinkedHashMap;
import java.util.Map;

/**
 * Registers the real, per-material Block/Item entries for a single
 * {@link MaterialDefinition} via the runtime-registry-extensions library (ported from
 * RAA-Materials' {@code MaterialRegistryEntries}). Called once per material, both
 * server-side ({@code GeogenesisDimensionsLoader#addRegistryExtensionValues}) and
 * client-side ({@code GeogenesisDimensionsLoader#collectValues}) - both
 * {@code RegistryContext} and {@code ClientConfiguration} implement
 * {@link ExtensionRegisterHelper}, so the same registration logic works unchanged on
 * either side.
 *
 * <p>Each {@link MaterialShape} spec carries its own block factory and properties, so
 * registration is one loop over the family's shapes; shapes that build on an earlier
 * one (stairs on bricks/planks) resolve it through the per-material lookup.</p>
 */
public final class MaterialRegistryEntries {
	private MaterialRegistryEntries() {}

	public static void registerFor(ExtensionRegisterHelper helper, MaterialDefinition def) {
		Map<MaterialShape, Block> registered = new LinkedHashMap<>();
		for (MaterialShape shape : MaterialShape.forFamily(def.family())) {
			registered.put(shape, block(helper, def, shape, registered::get));
		}
	}

	/** Registers a block plus its paired BlockItem for the given shape, and stores both in the handles. */
	private static Block block(ExtensionRegisterHelper helper, MaterialDefinition def, MaterialShape shape,
								MaterialShape.ShapeBlocks priorBlocks) {
		Identifier id = shape.blockId(def.name());
		var blockKey = ResourceKey.create(Registries.BLOCK, id);
		Block block = shape.createBlock(priorBlocks, shape.newProperties().setId(blockKey), def);
		block = helper.registerExtensionBlockHelper(blockKey, block);
		MaterialRegistryHandles.putBlock(def.family(), def.index(), shape, block);

		var itemKey = ResourceKey.create(Registries.ITEM, id);
		Item blockItem = new BlockItem(block, new Item.Properties().setId(itemKey));
		blockItem = helper.registerExtension(Registries.ITEM, itemKey, blockItem);
		// Vanilla only links Item.BY_BLOCK inside Items.registerBlock, which runtime
		// extensions bypass - without this, block.asItem() is AIR and pick-block breaks.
		if (blockItem instanceof BlockItem bi) {
			bi.registerBlocks(Item.BY_BLOCK, blockItem);
		}
		MaterialRegistryHandles.putItem(def.family(), def.index(), shape, blockItem);
		return block;
	}
}
