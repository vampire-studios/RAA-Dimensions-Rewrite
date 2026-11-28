package net.vampirestudios.geogenesis_dimensions.registry;

import com.nerjal.registry_shenanigans.CleanupReceiver;
import com.nerjal.registry_shenanigans.ClientConfiguration;
import com.nerjal.registry_shenanigans.EntryCollector;
import com.nerjal.registry_shenanigans.RegistryContext;
import com.nerjal.registry_shenanigans.RegistryExtensionLoader;
import net.minecraft.network.FriendlyByteBuf;
import net.vampirestudios.geogenesis_dimensions.GeogenesisDimensions;
import net.vampirestudios.geogenesis_dimensions.block.MaterialBound;
import net.vampirestudios.geogenesis_dimensions.material.MaterialColorTable;
import net.vampirestudios.geogenesis_dimensions.material.MaterialDefinition;
import net.vampirestudios.geogenesis_dimensions.material.MaterialRoster;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.util.concurrent.ThreadLocalRandom;

import static net.vampirestudios.geogenesis_dimensions.GeogenesisDimensions.MOD_ID;

/**
 * RRE entrypoint (ported from RAA-Materials' {@code GeogenesisMaterialsLoader}): runs
 * inside {@code WorldLoader.load}, before the server exists, so the dimensions and
 * material sets have to be generated right here from the seed captured by
 * {@link MaterialSeed} - the server-start events fire far too late for registration.
 */
public class GeogenesisDimensionsLoader implements RegistryExtensionLoader {
	private static final Logger LOGGER = LoggerFactory.getLogger(MOD_ID);

	@Override
	public void addRegistryExtensionValues(RegistryContext context) {
		StartupRegistrySnapshot.captureOnce();

		// A previous load this session (e.g. a world-creation screen context) may have
		// generated a different set - always start from a clean slate (RRE rolls the
		// registries themselves back; the pick-block map and our handles are ours).
		unlinkBlockItems();
		MaterialRegistryHandles.clear();

		// No capture means this is a load whose final seed can't be known yet (like the
		// world-creation screen). MaterialSeed may still provide a stable save-path
		// fallback; otherwise the first load uses randomness and persists it once the
		// server starts.
		long seed = MaterialSeed.consumePending()
				.orElseGet(() -> ThreadLocalRandom.current().nextLong());
		MaterialSeed.setActive(seed);

		GeogenesisDimensions.generateForWorldSeed(seed);

		int count = 0;
		for (MaterialDefinition def : MaterialRoster.all()) {
			MaterialRegistryEntries.registerFor(context, def);
			count++;
		}
		MissingMaterialAdapters.register(context);
		LOGGER.info("[Geogenesis Dimensions] Registered blocks/items for {} materials (seed {})", count, seed);
	}

	@Override
	public void writeValues(EntryCollector receiver) {
		// Send the full definition - a remote client has no way to resolve the
		// seed-generated materials this early in the configuration phase.
		for (MaterialDefinition def : MaterialRoster.all()) {
			FriendlyByteBuf buffer = receiver.newEntryBuffer();
			def.write(buffer);
			MaterialRegistryEntries.writeNetworkIds(buffer, receiver, def);
		}
	}

	@Override
	public void collectValues(FriendlyByteBuf buffer, ClientConfiguration configuration) {
		StartupRegistrySnapshot.captureOnce();

		while (buffer.readableBytes() > 0) {
			MaterialDefinition def = MaterialDefinition.read(buffer);
			MaterialRoster.add(def);
			MaterialRegistryEntries.registerFor(configuration, def, buffer);
			applyClientTables(def);
		}
	}

	@Override
	public void cleanup(CleanupReceiver cleanupReceiver) {
		// RRE cuts startup content out along with the extension values; put it back.
		StartupRegistrySnapshot.restore();

		unlinkBlockItems();
		MaterialRegistryHandles.clear();
		MissingMaterialAdapters.remove(cleanupReceiver);
		// RRE has just rolled the registries back; nothing generated for them may outlive
		// that, or the next load starts from the previous world's leftovers.
		GeogenesisDimensions.resetGeneratedWorldState();
	}

	/** Mirrors what {@code MaterialAllocator} does server-side so remote-client tinting works. */
	private static void applyClientTables(MaterialDefinition def) {
		switch (def.family()) {
			case STONE -> MaterialColorTable.putStone(def.index(), def.primaryColor());
			case WOOD -> MaterialColorTable.putWood(def.index(), def.primaryColor(), def.secondaryColor());
			case LEAVES -> {
				MaterialColorTable.putLeaves(def.index(), def.primaryColor());
				// Defs stream stones -> woods -> leaves, so the owning wood (linkedIndex)
				// is already known; give it its sapling/log foliage color if this is its
				// primary leaves variant.
				for (MaterialDefinition other : MaterialRoster.all()) {
					if (other.family() == MaterialDefinition.Family.WOOD && other.linkedIndex() == def.index()) {
						MaterialColorTable.putWoodLeaves(other.index(), def.primaryColor());
					}
				}
			}
		}
	}

	/**
	 * Drops our entries from the block-to-item pick-block map ({@code Item.BY_BLOCK});
	 * registration re-links them, and stale blocks from a rolled-back session must not
	 * accumulate there. Every per-material block implements {@link MaterialBound}.
	 */
	private static void unlinkBlockItems() {
		net.minecraft.world.item.Item.BY_BLOCK.keySet().removeIf(block -> block instanceof MaterialBound);
	}
}
