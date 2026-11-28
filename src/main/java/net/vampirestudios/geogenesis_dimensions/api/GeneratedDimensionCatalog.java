package net.vampirestudios.geogenesis_dimensions.api;

import net.fabricmc.fabric.api.event.Event;
import net.fabricmc.fabric.api.event.EventFactory;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.level.Level;
import net.vampirestudios.packwright.api.RuntimeResourcePack;

import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

import static net.vampirestudios.geogenesis_dimensions.GeogenesisDimensions.modId;

/**
 * Runtime catalog and integration hook for companion mods (e.g., RAA-Materials).
 *
 * <p>During world load, after Geogenesis Dimensions finishes generating all dimensions,
 * biomes, and per-dimension biome tags, {@link #GENERATED} fires with the complete list
 * of {@link GeneratedDimensionMetadata} and the active runtime data/asset packs so listeners
 * can attach per-dimension ores, features, loot, or recipes to {@code #geogenesis_dimensions:dimension/<path>}.</p>
 */
public final class GeneratedDimensionCatalog {

	/** Biome tag containing every generated dimension biome in the current world. */
	public static final Identifier GENERATED_BIOMES_TAG = modId("generated_biomes");

	/** Fired once per world seed after all dimensions and their biome tags have been written. */
	public static final Event<Listener> GENERATED = EventFactory.createArrayBacked(
			Listener.class,
			listeners -> (worldSeed, dimensions, dataPack, assetPack) -> {
				for (Listener listener : listeners) {
					listener.onDimensionsGenerated(worldSeed, dimensions, dataPack, assetPack);
				}
			}
	);

	private static volatile List<GeneratedDimensionMetadata> CURRENT = List.of();
	private static volatile Map<ResourceKey<Level>, GeneratedDimensionMetadata> BY_KEY = Map.of();

	private GeneratedDimensionCatalog() {}

	/** Returns the biome tag id ({@code geogenesis_dimensions:dimension/<dimensionPath>}) for one dimension. */
	public static Identifier dimensionBiomeTag(String dimensionPath) {
		return modId("dimension/" + dimensionPath);
	}

	/** All dimensions generated for the currently loaded world, in portal-index order. */
	public static List<GeneratedDimensionMetadata> all() {
		return CURRENT;
	}

	/** Looks up metadata for one generated dimension by its {@link ResourceKey}. */
	public static Optional<GeneratedDimensionMetadata> get(ResourceKey<Level> key) {
		if (key == null) return Optional.empty();
		return Optional.ofNullable(BY_KEY.get(key));
	}

	/** Clears catalog state before regenerating or on server stop. */
	public static void clear() {
		CURRENT = List.of();
		BY_KEY = Map.of();
	}

	/** Publishes the finished world's generated dimensions and notifies {@link #GENERATED} listeners. */
	public static void publish(
			long worldSeed,
			List<GeneratedDimensionMetadata> dimensions,
			RuntimeResourcePack dataPack,
			RuntimeResourcePack assetPack
	) {
		List<GeneratedDimensionMetadata> copy = List.copyOf(dimensions);
		Map<ResourceKey<Level>, GeneratedDimensionMetadata> index = new LinkedHashMap<>();
		for (GeneratedDimensionMetadata meta : copy) {
			index.put(meta.dimensionKey(), meta);
		}
		CURRENT = copy;
		BY_KEY = Collections.unmodifiableMap(index);
		GENERATED.invoker().onDimensionsGenerated(worldSeed, copy, dataPack, assetPack);
	}

	@FunctionalInterface
	public interface Listener {
		void onDimensionsGenerated(
				long worldSeed,
				List<GeneratedDimensionMetadata> dimensions,
				RuntimeResourcePack dataPack,
				RuntimeResourcePack assetPack
		);
	}
}
