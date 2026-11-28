package net.vampirestudios.geogenesis_dimensions.registry;

import net.minecraft.core.IdMapper;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.material.Fluid;
import net.vampirestudios.geogenesis_dimensions.mixin.DataComponentInitializersAccessor;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

import static net.vampirestudios.geogenesis_dimensions.GeogenesisDimensions.MOD_ID;

/**
 * Temporary workaround for an RRE bug. RRE snapshots the item component initializers
 * and the block/fluid state id mappers at the end of {@code Bootstrap.bootStrap}, and its
 * cleanup cuts them back to that length. Fabric runs mod initializers later (from the
 * {@code Minecraft} constructor, or after bootstrap in the server {@code Main}), so the
 * cleanup also removes everything mods registered at startup: our frames and portal
 * items lose their components (they render as empty slots) and our static blocks lose
 * their state ids ("No value with id -1").
 *
 * <p>This records those lists right before the first extension load, when they hold
 * exactly the startup content, and puts back whatever the cleanup cut off. Re-adding
 * at the original positions keeps every id the same. Once RRE takes its snapshot after
 * mod init, the cleanup stops cutting into this content and {@link #restore()} does
 * nothing, so this can then be deleted.
 */
public final class StartupRegistrySnapshot {
	private static final Logger LOGGER = LoggerFactory.getLogger(MOD_ID);

	private static List<Object> initializers;
	private static List<Object> blockStates;
	private static List<Object> fluidStates;

	private StartupRegistrySnapshot() {}

	/** Records the startup content. Only the first call does anything. */
	public static synchronized void captureOnce() {
		if (initializers != null) {
			return;
		}
		initializers = List.copyOf(initializerList());
		blockStates = copyIds(Block.BLOCK_STATE_REGISTRY);
		fluidStates = copyIds(Fluid.FLUID_STATE_REGISTRY);
		LOGGER.info("[Geogenesis Dimensions] Recorded startup registry state: {} component initializers, {} block states, {} fluid states",
				initializers.size(), blockStates.size(), fluidStates.size());
	}

	/** Puts back startup content that RRE's cleanup removed. Call after that cleanup. */
	public static synchronized void restore() {
		if (initializers == null) {
			return;
		}
		int restoredInitializers = restoreList(initializerList(), initializers, "component initializers");
		int restoredBlockStates = restoreIds(Block.BLOCK_STATE_REGISTRY, blockStates, "block states");
		int restoredFluidStates = restoreIds(Fluid.FLUID_STATE_REGISTRY, fluidStates, "fluid states");
		if (restoredInitializers + restoredBlockStates + restoredFluidStates > 0) {
			LOGGER.warn("[Geogenesis Dimensions] Restored startup entries removed by RRE cleanup: {} component initializers, {} block states, {} fluid states",
					restoredInitializers, restoredBlockStates, restoredFluidStates);
		}
	}

	private static List<Object> initializerList() {
		return ((DataComponentInitializersAccessor) BuiltInRegistries.DATA_COMPONENT_INITIALIZERS)
				.geogenesis_dimensions$getInitializers();
	}

	private static int restoreList(List<Object> live, List<Object> snapshot, String what) {
		int size = live.size();
		if (size >= snapshot.size()) {
			return 0;
		}
		if (size > 0 && live.get(size - 1) != snapshot.get(size - 1)) {
			LOGGER.error("[Geogenesis Dimensions] Not restoring {}: the list no longer matches the startup snapshot", what);
			return 0;
		}
		live.addAll(snapshot.subList(size, snapshot.size()));
		return snapshot.size() - size;
	}

	private static <T> List<Object> copyIds(IdMapper<T> mapper) {
		List<Object> out = new ArrayList<>(mapper.size());
		for (int id = 0; id < mapper.size(); id++) {
			out.add(mapper.byId(id));
		}
		return Collections.unmodifiableList(out);
	}

	@SuppressWarnings("unchecked")
	private static <T> int restoreIds(IdMapper<T> mapper, List<Object> snapshot, String what) {
		int size = mapper.size();
		if (size >= snapshot.size()) {
			return 0;
		}
		if (size > 0 && mapper.byId(size - 1) != snapshot.get(size - 1)) {
			LOGGER.error("[Geogenesis Dimensions] Not restoring {}: the id mapper no longer matches the startup snapshot", what);
			return 0;
		}
		int restored = 0;
		for (int id = size; id < snapshot.size(); id++) {
			T value = (T) snapshot.get(id);
			if (value == null || mapper.getId(value) != -1) {
				continue;
			}
			mapper.addMapping(value, id);
			restored++;
		}
		return restored;
	}
}
