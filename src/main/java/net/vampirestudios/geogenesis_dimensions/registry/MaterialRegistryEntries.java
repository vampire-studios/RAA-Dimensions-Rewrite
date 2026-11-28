package net.vampirestudios.geogenesis_dimensions.registry;

import com.nerjal.registry_shenanigans.EntryCollector;
import com.nerjal.registry_shenanigans.LocalExtensionRegisterHelper;
import com.nerjal.registry_shenanigans.RemoteExtensionRegisterHelper;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.FriendlyByteBuf;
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
 * client-side ({@code GeogenesisDimensionsLoader#collectValues}). A remote client has to
 * register every entry at the numeric ids the server assigned, so the two sides only
 * differ in how a {@link Registrar} files each entry.
 *
 * <p>Each {@link MaterialShape} spec carries its own block factory and properties, so
 * registration is one loop over the family's shapes; shapes that build on an earlier
 * one (stairs on bricks/planks) resolve it through the per-material lookup.</p>
 */
public final class MaterialRegistryEntries {
	private MaterialRegistryEntries() {}

	private interface Registrar {
		Block block(ResourceKey<Block> key, Block block);

		Item item(ResourceKey<Item> key, Item item);
	}

	public static void registerFor(LocalExtensionRegisterHelper helper, MaterialDefinition def) {
		register(def, new Registrar() {
			@Override
			public Block block(ResourceKey<Block> key, Block block) {
				return helper.registerExtensionBlockHelper(key, block);
			}

			@Override
			public Item item(ResourceKey<Item> key, Item item) {
				return helper.registerExtension(Registries.ITEM, key, item);
			}
		});
	}

	/** Registers a material at the numeric ids {@link #writeNetworkIds} put in {@code buffer}. */
	public static void registerFor(RemoteExtensionRegisterHelper helper, MaterialDefinition def, FriendlyByteBuf buffer) {
		register(def, new Registrar() {
			@Override
			public Block block(ResourceKey<Block> key, Block block) {
				int blockId = buffer.readVarInt();
				int firstStateId = buffer.readVarInt();
				return helper.registerExtensionBlockHelper(key, block, blockId, firstStateId);
			}

			@Override
			public Item item(ResourceKey<Item> key, Item item) {
				return helper.registerExtension(Registries.ITEM, key, item, buffer.readVarInt());
			}
		});
	}

	/** Writes one block id, first state id and item id per shape, in {@link MaterialShape#forFamily} order. */
	public static void writeNetworkIds(FriendlyByteBuf buffer, EntryCollector collector, MaterialDefinition def) {
		for (MaterialShape shape : MaterialShape.forFamily(def.family())) {
			Block block = MaterialRegistryHandles.block(def.family(), def.index(), shape).orElseThrow();
			Item item = MaterialRegistryHandles.item(def.family(), def.index(), shape).orElseThrow();
			buffer.writeVarInt(BuiltInRegistries.BLOCK.getId(block));
			buffer.writeVarInt(collector.getFirstStateIdForBlock(block));
			buffer.writeVarInt(BuiltInRegistries.ITEM.getId(item));
		}
	}

	private static void register(MaterialDefinition def, Registrar registrar) {
		Map<MaterialShape, Block> registered = new LinkedHashMap<>();
		for (MaterialShape shape : MaterialShape.forFamily(def.family())) {
			registered.put(shape, block(registrar, def, shape, registered::get));
		}
	}

	/** Registers a block plus its paired BlockItem for the given shape, and stores both in the handles. */
	private static Block block(Registrar registrar, MaterialDefinition def, MaterialShape shape,
								MaterialShape.ShapeBlocks priorBlocks) {
		Identifier id = shape.blockId(def.name());
		var blockKey = ResourceKey.create(Registries.BLOCK, id);
		Block block = shape.createBlock(priorBlocks, shape.newProperties().setId(blockKey), def);
		block = registrar.block(blockKey, block);
		MaterialRegistryHandles.putBlock(def.family(), def.index(), shape, block);

		var itemKey = ResourceKey.create(Registries.ITEM, id);
		Item blockItem = new BlockItem(block, shape.newItemProperties().setId(itemKey));
		blockItem = registrar.item(itemKey, blockItem);
		// Vanilla only links Item.BY_BLOCK inside Items.registerBlock, which runtime
		// extensions bypass - without this, block.asItem() is AIR and pick-block breaks.
		if (blockItem instanceof BlockItem bi) {
			bi.registerBlocks(Item.BY_BLOCK, blockItem);
		}
		MaterialRegistryHandles.putItem(def.family(), def.index(), shape, blockItem);
		return block;
	}
}
