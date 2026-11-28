package net.vampirestudios.geogenesis_dimensions.registry;

import com.nerjal.registry_shenanigans.CleanupReceiver;
import com.nerjal.registry_shenanigans.RegistryContext;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.StringTag;
import net.minecraft.nbt.Tag;
import net.minecraft.resources.Identifier;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.state.BlockState;

import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Optional;

import static net.vampirestudios.geogenesis_dimensions.GeogenesisDimensions.MOD_ID;

/**
 * Keeps saved chunks and inventories intact when they reference a generated material
 * this world no longer has (material names come from the seed and the generator, so a
 * generator change can rename them). Without these, the game loads such blocks as air
 * and discards such items; with them, each one falls back to the closest vanilla shape.
 *
 * <p>Vanilla counterparts share the shape's block properties, so {@code facing},
 * {@code half} and the like survive the swap. Properties a counterpart doesn't have are
 * ignored when the state is read.</p>
 */
final class MissingMaterialAdapters {
	private static final String ADAPTER_NAME = "missing_material_fallback";

	/** Checked in order, so longer suffixes must come before the shorter ones they end with. */
	private static final Map<String, String> VANILLA_BY_SUFFIX = orderedFallbacks();

	private MissingMaterialAdapters() {}

	static void register(RegistryContext context) {
		context.registerBlockStateAdapter(ADAPTER_NAME, MOD_ID, MissingMaterialAdapters::adaptBlockState);
		context.registerItemStackAdapter(ADAPTER_NAME, MOD_ID, MissingMaterialAdapters::adaptItemStack);
	}

	static void remove(CleanupReceiver receiver) {
		receiver.removeAdapter(BlockState.class, MOD_ID, ADAPTER_NAME);
		receiver.removeAdapter(ItemStack.class, MOD_ID, ADAPTER_NAME);
	}

	/** Block states arrive as {@code {Name, Properties}} or as a bare id string. */
	private static Optional<Tag> adaptBlockState(Tag state) {
		return adaptNamed(state, "Name");
	}

	/** Item stacks arrive as {@code {id, count, components}} or as a bare id string. */
	private static Optional<Tag> adaptItemStack(Tag stack) {
		return adaptNamed(stack, "id");
	}

	/**
	 * Swaps a missing material's id for its vanilla fallback, keeping everything else in the
	 * compound (block properties, count, components). RRE passes a copy, so editing it is fine.
	 */
	private static Optional<Tag> adaptNamed(Tag tag, String idKey) {
		Optional<CompoundTag> compound = tag.asCompound();
		if (compound.isPresent()) {
			CompoundTag value = compound.get();
			return value.getString(idKey)
					.flatMap(MissingMaterialAdapters::fallbackFor)
					.map(fallback -> {
						value.putString(idKey, fallback);
						return value;
					});
		}
		return tag.asString()
				.flatMap(MissingMaterialAdapters::fallbackFor)
				.map(StringTag::valueOf);
	}

	private static Optional<String> fallbackFor(String rawId) {
		Identifier id = Identifier.tryParse(rawId);
		if (id == null || !id.getNamespace().equals(MOD_ID)) return Optional.empty();

		String path = id.getPath();
		if (path.startsWith("polished_")) {
			if (path.endsWith("_stairs")) return Optional.of("minecraft:polished_andesite_stairs");
			if (path.endsWith("_slab")) return Optional.of("minecraft:polished_andesite_slab");
			if (path.endsWith("_wall")) return Optional.of("minecraft:polished_blackstone_wall");
			return Optional.of("minecraft:polished_andesite");
		}
		if (path.startsWith("chiseled_")) {
			return Optional.of("minecraft:chiseled_stone_bricks");
		}
		if (path.startsWith("stripped_")) {
			if (path.endsWith("_log")) return Optional.of("minecraft:stripped_oak_log");
			if (path.endsWith("_wood")) return Optional.of("minecraft:stripped_oak_wood");
		}
		for (Map.Entry<String, String> entry : VANILLA_BY_SUFFIX.entrySet()) {
			if (path.endsWith(entry.getKey())) return Optional.of(entry.getValue());
		}
		return Optional.of("minecraft:stone");
	}

	private static Map<String, String> orderedFallbacks() {
		Map<String, String> fallbacks = new LinkedHashMap<>();
		fallbacks.put("_brick_stairs", "minecraft:stone_brick_stairs");
		fallbacks.put("_brick_slab", "minecraft:stone_brick_slab");
		fallbacks.put("_brick_wall", "minecraft:stone_brick_wall");
		fallbacks.put("_bricks", "minecraft:stone_bricks");
		fallbacks.put("_tiles", "minecraft:stone_bricks");
		fallbacks.put("_wall", "minecraft:cobblestone_wall");
		fallbacks.put("_log", "minecraft:oak_log");
		fallbacks.put("_wood", "minecraft:oak_wood");
		fallbacks.put("_planks", "minecraft:oak_planks");
		fallbacks.put("_stairs", "minecraft:oak_stairs");
		fallbacks.put("_slab", "minecraft:oak_slab");
		fallbacks.put("_fence_gate", "minecraft:oak_fence_gate");
		fallbacks.put("_fence", "minecraft:oak_fence");
		fallbacks.put("_trapdoor", "minecraft:oak_trapdoor");
		fallbacks.put("_door", "minecraft:oak_door");
		fallbacks.put("_button", "minecraft:oak_button");
		fallbacks.put("_pressure_plate", "minecraft:oak_pressure_plate");
		fallbacks.put("_sapling", "minecraft:oak_sapling");
		fallbacks.put("_leaves", "minecraft:oak_leaves");
		return Collections.unmodifiableMap(fallbacks);
	}
}
