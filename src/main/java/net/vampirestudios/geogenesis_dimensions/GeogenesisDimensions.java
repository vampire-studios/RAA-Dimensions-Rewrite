package net.vampirestudios.geogenesis_dimensions;

import com.google.gson.JsonElement;
import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.packs.PackType;
import net.minecraft.world.level.Level;
import net.vampirestudios.geogenesis_dimensions.api.DimensionRegistryEvents;
import net.vampirestudios.geogenesis_dimensions.block.*;
import net.vampirestudios.geogenesis_dimensions.material.MaterialAllocator;
import net.vampirestudios.geogenesis_dimensions.material.MaterialRoster;
import net.vampirestudios.geogenesis_dimensions.registry.MaterialSeed;
import net.vampirestudios.packwright.api.RuntimeResourcePack;
import net.vampirestudios.packwright.api.SidedPackwrightCallback;
import net.vampirestudios.packwright.assets.lang.Lang;
import net.vampirestudios.packwright.data.tags.Tag;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

import java.util.*;
import java.util.concurrent.atomic.AtomicReference;

public class GeogenesisDimensions implements ModInitializer {
	public static final String MOD_ID = "geogenesis_dimensions";
	public static final Logger LOGGER = LogManager.getLogger("GeogenesisDimensions");

	public static Identifier modId(String path) {
		return Identifier.fromNamespaceAndPath(MOD_ID, path);
	}

	/**
	 * Long-lived runtime data pack (RAA-Materials style): registered into every pack list
	 * from mod init, and (re)filled by {@code generateForWorldSeed} <em>during</em> the
	 * registry load - the resource manager holds a live reference, so content written
	 * mid-load is visible to the same load's tag/registry/data reads.
	 */
	private static final RuntimeResourcePack DATA_PACK = RuntimeResourcePack.create(MOD_ID + ":runtime_data");
	private static final AtomicReference<RuntimeResourcePack> PENDING_ASSET_PACK = new AtomicReference<>();
	private static final AtomicReference<RuntimeResourcePack> CURRENT_ASSET_PACK = new AtomicReference<>();
	private static final AtomicReference<Map<Identifier, com.google.gson.JsonElement>> PENDING_DIMENSIONS = new AtomicReference<>();
	private static RuntimeResourcePack STATIC_ASSET_PACK;
	private static volatile Long lastGeneratedSeed;
	private static volatile List<ResourceKey<Level>> pendingPortalTargets = List.of();
	private static volatile int assetPackVersion;

	@Override
	public void onInitialize() {
		GeogenesisDimensionsConfig.init(FabricLoader.getInstance().getGameDir());

		GeogenesisBlocks.init();
		ParametricMaterialBlocks.init();
		PortalItems.init();
		GeogenesisCreativeTabs.init();
		PortalActivationHandler.register();
		STATIC_ASSET_PACK = buildStaticAssetPack();
		initRuntimeDataPack();

		ServerLifecycleEvents.SERVER_STOPPED.register(server -> clearGeneratedWorldState());
		// SERVER_STARTED, not SERVER_STARTING: the worlds (server.overworld()) only
		// exist after loadLevel(), and everything below needs them.
		ServerLifecycleEvents.SERVER_STARTED.register(GeogenesisDimensions::onServerStarted);

		SidedPackwrightCallback.AFTER_VANILLA.register((type, packs) -> {
			if (type == PackType.SERVER_DATA) {
				packs.add(DATA_PACK);
				return;
			}

			if (STATIC_ASSET_PACK != null) {
				packs.add(STATIC_ASSET_PACK);
			}
			RuntimeResourcePack pack = CURRENT_ASSET_PACK.get();
			if (pack != null) packs.add(pack);
		});

		DimensionRegistryEvents.MODIFY.register(context -> {
			Map<Identifier, JsonElement> pending = PENDING_DIMENSIONS.get();

			if (pending == null) {
				return;
			}

			for (var entry : pending.entrySet()) {
				ResourceKey<Level> dimensionKey = ResourceKey.create(
						Registries.DIMENSION,
						entry.getKey()
				);

				if (context.contains(dimensionKey)) {
					continue;
				}

				context.registerJson(dimensionKey, entry.getValue())
						.mapError(error -> "Failed to register runtime dimension '" + entry.getKey() + "': " + error)
						.getOrThrow();
			}
		});
	}

	private static void onServerStarted(MinecraftServer server) {
		/*
		 * Dimensions and materials must already have been generated and registered by
		 * GeogenesisDimensionsLoader before Minecraft finishes loading its registries
		 * and constructs the server.
		 *
		 * Server startup is far too late to register actual blocks and items.
		 */
		if (MaterialRoster.isEmpty()) {
			LOGGER.error(
					"[Geogenesis Dimensions] No materials were registered during world loading. "
							+ "Generated content will be unavailable for this server session."
			);
			return;
		}

		/*
		 * Persist the seed selected by the early world-loading hook. This lets
		 * subsequent loads rebuild the same registry entries.
		 */
		MaterialSeed.persist(server);

		ServerLevel overworld = server.overworld();
		List<ResourceKey<Level>> targets = pendingPortalTargets;
		if (!targets.isEmpty()) {
			PortalAttachments.setPortalTargets(overworld, targets);
		}

		/*
		 * Assets are not registry entries in the same way blocks and items are, so
		 * they may be activated here and applied through a resource reload.
		 */
		activateAssetPack(PENDING_ASSET_PACK.get(), server);
	}

	public static int assetPackVersion() {
		return assetPackVersion;
	}

	private static void activateAssetPack(RuntimeResourcePack assetPack, MinecraftServer server) {
		if (assetPack == null) {
			return;
		}
		CURRENT_ASSET_PACK.set(assetPack);
		assetPackVersion++;
		server.reloadResources(server.getPackRepository().getSelectedIds())
				.exceptionally(e -> {
					e.printStackTrace();
					return null;
		});
	}

	/**
	 * RAA-Materials' {@code RRPGen.init()} equivalent: gives the long-lived data pack its
	 * static content - and therefore its namespaces - at mod init.
	 * {@code MultiPackResourceManager} snapshots each pack's namespaces when it is
	 * constructed, so every namespace the seeded generation later writes into (our own,
	 * plus the {@code minecraft}/{@code c} tag joins) must already exist in the pack
	 * before the first resource manager is built, or the mid-load generated content
	 * (noise settings, biomes, tags, ...) is invisible to that load.
	 */
	private static void initRuntimeDataPack() {
		DATA_PACK.addDataPackMcmeta("Geogenesis Dimensions generated world data");
		GeogenesisBlocks.generateDataResources(DATA_PACK);
		// Empty merge-tags purely to anchor the minecraft/c namespaces; the seeded
		// generation overwrites both files with the real values.
		DATA_PACK.addTag(Identifier.fromNamespaceAndPath("minecraft", "block/planks"), Tag.tag());
		DATA_PACK.addTag(Identifier.fromNamespaceAndPath("c", "block/natural_logs"), Tag.tag());
	}

	private static RuntimeResourcePack buildStaticAssetPack() {
		RuntimeResourcePack pack = RuntimeResourcePack.create(MOD_ID + ":static_assets");
		pack.addResourcePackMcmeta("Geogenesis Dimensions static assets");
		GeogenesisBlocks.generateClientResources(pack);
		Lang lang = Lang.lang();
		GeogenesisBlocks.addClientLangEntries(lang);
		GeogenesisBlocks.writeClientLang(pack, lang);
		pack.dump();
		return pack;
	}

	private static void clearGeneratedWorldState() {
		PENDING_ASSET_PACK.set(null);
		CURRENT_ASSET_PACK.set(null);
		PENDING_DIMENSIONS.set(null);
		lastGeneratedSeed = null;
		pendingPortalTargets = List.of();
		MaterialAllocator.reset();
	}

	/**
	 * Builds the dimensions and materials for the given generation seed, writing world
	 * data into the long-lived {@link #DATA_PACK}. Called by
	 * {@code GeogenesisDimensionsLoader} from inside {@code WorldLoader.load} with the
	 * seed resolved by {@code MaterialSeed}. Safe to call multiple times;
	 * re-generating for the same seed twice in a row is a no-op.
	 */
	public static synchronized void generateForWorldSeed(long seed) {
		if (lastGeneratedSeed != null && lastGeneratedSeed == seed) {
			return;
		}

		GeogenesisDimensionsConfig config = GeogenesisDimensionsConfig.active();

		// The long-lived data pack is already present in the pack list for the load
		// currently running. Writing into it makes the generated content visible
		// during this same load.
		RuntimeResourcePack dataPack = DATA_PACK;
		RuntimeResourcePack assetPack = RuntimeResourcePack.create(
				MOD_ID + ":assets_" + seed
		);

		dataPack.addDataPackMcmeta("Geogenesis Dimensions generated world data");
		assetPack.addResourcePackMcmeta("Geogenesis Dimensions generated assets");

		if (config.structureSettings().themedRuinsEnabled()) {
			StructureGenerator.registerRuinTemplates(dataPack);
		}

		OverworldPortalStructure.register(
				dataPack,
				randomFor(seed, "overworld_portal")
		);

		GeogenesisBlocks.generateDataResources(dataPack);
		GeogenesisBlocks.generateClientResources(assetPack);

		Lang clientLangEntries = Lang.lang();
		GeogenesisBlocks.addClientLangEntries(clientLangEntries);

		MaterialAllocator.reset();

		List<CivilizationSystem.DimensionPlan> dimensionPlans = new ArrayList<>();

		for (int index = 0; index < config.dimensionsPerWorld(); index++) {
			long dimensionSeed = dimensionSeed(seed, index);

			TerrainSelection terrain = TerrainSelector.select(
					randomFor(dimensionSeed, "terrain_selection")
			);

			dimensionPlans.add(new CivilizationSystem.DimensionPlan(
					dimensionSeed,
					terrain
			));
		}

		Map<Long, CivilizationSystem.History> histories =
				CivilizationSystem.generate(seed, dimensionPlans);

		List<ResourceKey<Level>> generatedDimensions = new ArrayList<>();
		Map<Identifier, JsonElement> pendingDimensions = new LinkedHashMap<>();

		for (CivilizationSystem.DimensionPlan plan : dimensionPlans) {
			generatedDimensions.add(
					SeededWorldgenBuilder.buildForSeed(
							dataPack,
							assetPack,
							plan.seed(),
							plan.terrain(),
							histories.get(plan.seed()),
							pendingDimensions,
							clientLangEntries
					)
			);
		}

		MaterialAllocator.flushWorldResources(dataPack);
		GeogenesisBlocks.writeClientLang(assetPack, clientLangEntries);

		/*
		 * One portal index per generated dimension, in generation order. All portal
		 * mechanisms use the same list through the key item's portal_index component.
		 */
		pendingPortalTargets = List.copyOf(generatedDimensions);

		/*
		 * Only mark the seed as complete after every generation step succeeds. If an
		 * exception occurs earlier, a later world load can retry generation.
		 */
		lastGeneratedSeed = seed;

		dataPack.dump();
		assetPack.dump();

		PENDING_DIMENSIONS.set(pendingDimensions);
		PENDING_ASSET_PACK.set(assetPack);
		CURRENT_ASSET_PACK.set(assetPack);
	}

	private static long dimensionSeed(long worldSeed, int dimensionIndex) {
		long value = worldSeed
				+ 0x9E3779B97F4A7C15L * (dimensionIndex + 1L);

		value ^= value >>> 30;
		value *= 0xBF58476D1CE4E5B9L;
		value ^= value >>> 27;
		value *= 0x94D049BB133111EBL;
		value ^= value >>> 31;

		return value;
	}

	private static Random randomFor(long seed, String channel) {
		long value = seed
				^ Integer.toUnsignedLong(channel.hashCode())
				* 0x9E3779B97F4A7C15L;

		value ^= value >>> 30;
		value *= 0xBF58476D1CE4E5B9L;
		value ^= value >>> 27;
		value *= 0x94D049BB133111EBL;
		value ^= value >>> 31;

		return new Random(value);
	}
}
