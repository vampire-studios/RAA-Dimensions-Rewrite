package net.vampirestudios.geogenesis_dimensions.registry;

import net.minecraft.world.item.Item;
import net.minecraft.world.level.block.Block;
import net.vampirestudios.geogenesis_dimensions.block.MaterialShape;
import net.vampirestudios.geogenesis_dimensions.material.MaterialDefinition;

import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Optional;

/**
 * Live handles to the per-material blocks/items registered by
 * {@link MaterialRegistryEntries} for the current world load, keyed by
 * (family, material index, shape). Insertion order is registration order, so
 * iterating {@link #blocks()} yields a stable creative-tab ordering.
 */
public final class MaterialRegistryHandles {
	private record Key(MaterialDefinition.Family family, int index) {}

	private static final Map<Key, Map<MaterialShape, Block>> BLOCKS = new LinkedHashMap<>();
	private static final Map<Key, Map<MaterialShape, Item>> ITEMS = new LinkedHashMap<>();

	private MaterialRegistryHandles() {}

	public static synchronized void putBlock(MaterialDefinition.Family family, int index, MaterialShape shape, Block block) {
		BLOCKS.computeIfAbsent(new Key(family, index), _ -> new LinkedHashMap<>()).put(shape, block);
	}

	public static synchronized void putItem(MaterialDefinition.Family family, int index, MaterialShape shape, Item item) {
		ITEMS.computeIfAbsent(new Key(family, index), _ -> new LinkedHashMap<>()).put(shape, item);
	}

	public static synchronized Optional<Block> block(MaterialDefinition.Family family, int index, MaterialShape shape) {
		return Optional.ofNullable(BLOCKS.getOrDefault(new Key(family, index), Map.of()).get(shape));
	}

	public static synchronized Optional<Item> item(MaterialDefinition.Family family, int index, MaterialShape shape) {
		return Optional.ofNullable(ITEMS.getOrDefault(new Key(family, index), Map.of()).get(shape));
	}

	/** Every registered per-material block, materials in registration order, shapes in declaration order. */
	public static synchronized java.util.List<Block> allBlocks() {
		java.util.List<Block> out = new java.util.ArrayList<>();
		for (Map<MaterialShape, Block> shapes : BLOCKS.values()) {
			out.addAll(shapes.values());
		}
		return Collections.unmodifiableList(out);
	}

	/** Visits every registered per-material block with its shape, materials in registration order. */
	public static synchronized void forEachBlock(java.util.function.BiConsumer<MaterialShape, Block> consumer) {
		for (Map<MaterialShape, Block> shapes : BLOCKS.values()) {
			shapes.forEach(consumer);
		}
	}

	public static synchronized void clear() {
		BLOCKS.clear();
		ITEMS.clear();
	}
}
