package net.vampirestudios.geogenesis_dimensions;

import com.google.gson.JsonElement;
import net.fabricmc.api.EnvType;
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
import net.vampirestudios.geogenesis_dimensions.api.GeneratedDimensionCatalog;
import net.vampirestudios.geogenesis_dimensions.api.GeneratedDimensionMetadata;
import net.vampirestudios.geogenesis_dimensions.block.*;
import net.vampirestudios.geogenesis_dimensions.environment.DimensionEnvironment;
import net.vampirestudios.geogenesis_dimensions.feature.BackroomsFixturesFeature;
import net.vampirestudios.geogenesis_dimensions.feature.FallenLogFeature;
import net.vampirestudios.geogenesis_dimensions.feature.FumaroleFeature;
import net.vampirestudios.geogenesis_dimensions.feature.GiantGlowingMushroomFeature;
import net.vampirestudios.geogenesis_dimensions.feature.HangingVineCurtainFeature;
import net.vampirestudios.geogenesis_dimensions.feature.HotSpringFeature;
import net.vampirestudios.geogenesis_dimensions.feature.IceArchFeature;
import net.vampirestudios.geogenesis_dimensions.feature.ImpactMeteorFeature;
import net.vampirestudios.geogenesis_dimensions.feature.OasisPoolFeature;
import net.vampirestudios.geogenesis_dimensions.feature.SeabedFossilFeature;
import net.vampirestudios.geogenesis_dimensions.feature.StoneArchFeature;
import net.vampirestudios.geogenesis_dimensions.material.MaterialAllocator;
import net.vampirestudios.geogenesis_dimensions.material.MaterialRoster;
import net.vampirestudios.geogenesis_dimensions.network.GeneratedAssetSync;
import net.vampirestudios.geogenesis_dimensions.registry.MaterialSeed;
import net.vampirestudios.geogenesis_dimensions.tree.GeogenesisTreePlacers;
import net.vampirestudios.packwright.api.RuntimeResourcePack;
import net.vampirestudios.packwright.api.SidedPackwrightCallback;
import net.vampirestudios.packwright.assets.lang.Lang;
import net.vampirestudios.packwright.data.tags.Tag;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.util.*;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.concurrent.atomic.AtomicReference;

public class GeogenesisDimensions implements ModInitializer {
	public static final String MOD_ID = "geogenesis_dimensions";
	public static final Logger LOGGER = LoggerFactory.getLogger("GeogenesisDimensions");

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
	private static volatile List<String> pendingPortalLabels = List.of();
	/** Bumped whenever a new asset pack becomes current; the client reloads when it changes. */
	private static final AtomicInteger ASSET_PACK_VERSION = new AtomicInteger();

	@Override
	public void onInitialize() {
		GeogenesisDimensionsConfig.init(FabricLoader.getInstance().getGameDir());

		GeogenesisTreePlacers.init();
		BackroomsFixturesFeature.register();
		FallenLogFeature.register();
		FumaroleFeature.register();
		ImpactMeteorFeature.register();
		GiantGlowingMushroomFeature.register();
		StoneArchFeature.register();
		HotSpringFeature.register();
		HangingVineCurtainFeature.register();
		OasisPoolFeature.register();
		SeabedFossilFeature.register();
		IceArchFeature.register();
		GeogenesisBlocks.init();
		ParametricMaterialBlocks.init();
		PortalItems.init();
		GeogenesisCreativeTabs.init();
		PortalActivationHandler.register();
		DimensionEnvironment.init();
		GeneratedAssetSync.init();
		GeogenesisCommands.register();
		if (FabricLoader.getInstance().getEnvironmentType() == EnvType.CLIENT) {
			STATIC_ASSET_PACK = buildStaticAssetPack();
		}
		initRuntimeDataPack();

		ServerLifecycleEvents.SERVER_STOPPED.register(server -> resetGeneratedWorldState());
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
		List<String> labels = pendingPortalLabels;
		if (!labels.isEmpty()) {
			PortalAttachments.setPortalLabels(overworld, labels);
		}

		/*
		 * Assets are not registry entries in the same way blocks and items are, so they
		 * are activated here. Only a client in this process picks them up (through the
		 * version bump); remote clients are sent the pack by GeneratedAssetSync on join.
		 * No server resource reload is needed: the data pack was complete during the
		 * registry load, and the asset pack is never read server-side.
		 */
		RuntimeResourcePack assetPack = PENDING_ASSET_PACK.get();
		if (assetPack != null) {
			installAssetPack(assetPack);
		}
	}

	public static int assetPackVersion() {
		return ASSET_PACK_VERSION.get();
	}

	/** The asset pack generated for the current world, or {@code null} before generation. */
	public static RuntimeResourcePack generatedAssetPack() {
		return PENDING_ASSET_PACK.get();
	}

	/**
	 * Makes {@code assetPack} the pack the client resource list mounts and tells an
	 * in-process client to reload. Used for both the locally generated pack and the
	 * one a remote client receives from its server.
	 */
	public static void installAssetPack(RuntimeResourcePack assetPack) {
		CURRENT_ASSET_PACK.set(Objects.requireNonNull(assetPack, "assetPack"));
		ASSET_PACK_VERSION.incrementAndGet();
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
		anchorRuntimeDataPack();
	}

	/**
	 * (Re-)establishes the namespaces {@link #DATA_PACK} needs to already contain before the
	 * seeded generation writes its per-world content - see {@link #generateForWorldSeed}, which
	 * calls this right after wiping the pack for a new world.
	 */
	private static void anchorRuntimeDataPack() {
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
		DimensionEnvironment.addLangEntries(lang);
		GeogenesisBlocks.writeClientLang(pack, lang);
		if (GeogenesisDimensionsConfig.active().debugDumpPacks()) {
			pack.dump();
		}
		return pack;
	}

	/**
	 * Drops everything the last world's generation left in memory: the world data in
	 * {@link #DATA_PACK} (noise settings, density functions, structures, ...), the pending
	 * level-stem JSON, and the "already generated this seed" marker. Runs on server stop
	 * and from RRE's extension cleanup ({@code GeogenesisDimensionsLoader#cleanup}), so the
	 * next registry load always regenerates from scratch instead of mixing in data that
	 * was written for the previous world's registries.
	 */
	public static synchronized void resetGeneratedWorldState() {
		DATA_PACK.clear(PackType.SERVER_DATA);
		initRuntimeDataPack();
		PENDING_ASSET_PACK.set(null);
		CURRENT_ASSET_PACK.set(null);
		PENDING_DIMENSIONS.set(null);
		lastGeneratedSeed = null;
		pendingPortalTargets = List.of();
		pendingPortalLabels = List.of();
		MaterialAllocator.reset();
		DimensionEnvironment.clear();
		GeneratedDimensionCatalog.clear();
		GeneratedAssetSync.invalidate();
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
		GeneratedAssetSync.invalidate();

		// The long-lived data pack is already present in the pack list for the load
		// currently running. Writing into it makes the generated content visible
		// during this same load.
		RuntimeResourcePack dataPack = DATA_PACK;
		RuntimeResourcePack assetPack = RuntimeResourcePack.create(
				MOD_ID + ":assets_" + seed
		);

		// A prior world this session left its dimensions/features/materials behind -
		// this pack can only ever be mutated in place (never swapped, see above), and
		// this library has no per-entry remove, so every previous world's leftover data
		// piles up forever unless wiped here. Left uncleared, the next registry load
		// re-parses last world's tree/material_rule files too, which now reference
		// block ids that no longer exist (this world's registration wiped and
		// replaced them) - "Unknown registry key" crashes on every second-plus world.
		dataPack.clear(PackType.SERVER_DATA);
		anchorRuntimeDataPack();

		dataPack.addDataPackMcmeta("Geogenesis Dimensions generated world data");
		assetPack.addResourcePackMcmeta("Geogenesis Dimensions generated assets");

		if (config.structureSettings().themedRuinsEnabled()) {
			StructureGenerator.registerRuinTemplates(dataPack);
		}

		OverworldPortalStructure.register(
				dataPack,
				SeedMixer.channelRandom(seed, "overworld_portal"),
				config.dimensionsPerWorld()
		);

		GeogenesisBlocks.generateClientResources(assetPack);

		Lang clientLangEntries = Lang.lang();
		GeogenesisBlocks.addClientLangEntries(clientLangEntries);
		DimensionEnvironment.addLangEntries(clientLangEntries);

		MaterialAllocator.reset();
		DimensionEnvironment.clear();
		GeneratedDimensionCatalog.clear();

		List<CivilizationSystem.DimensionPlan> dimensionPlans = new ArrayList<>();

		for (int index = 0; index < config.dimensionsPerWorld(); index++) {
			long dimensionSeed = SeedMixer.dimensionSeed(seed, index);

			TerrainSelection terrain = TerrainSelector.select(
					SeedMixer.channelRandom(dimensionSeed, "terrain_selection")
			);

			dimensionPlans.add(new CivilizationSystem.DimensionPlan(
					dimensionSeed,
					terrain
			));
		}

		Map<Long, CivilizationSystem.History> histories =
				CivilizationSystem.generate(seed, dimensionPlans);

		List<ResourceKey<Level>> generatedDimensions = new ArrayList<>();
		List<String> generatedLabels = new ArrayList<>();
		List<GeneratedDimensionMetadata> dimensionMetadata = new ArrayList<>();
		Map<Identifier, JsonElement> pendingDimensions = new LinkedHashMap<>();
		Tag allGeneratedBiomesTag = Tag.tag();

		int totalDimensions = dimensionPlans.size();
		for (int portalIndex = 0; portalIndex < totalDimensions; portalIndex++) {
			CivilizationSystem.DimensionPlan plan = dimensionPlans.get(portalIndex);
			SeededWorldgenBuilder.GeneratedDimension built = SeededWorldgenBuilder.buildDimensionForSeed(
					dataPack,
					assetPack,
					plan.seed(),
					plan.terrain(),
					histories.get(plan.seed()),
					pendingDimensions,
					clientLangEntries,
					portalIndex,
					totalDimensions
			);
			generatedDimensions.add(built.key());
			generatedLabels.add(built.displayName() + " [" + built.archetype().displayName()
					+ DimensionEnvironment.labelSuffix(built.key()) + "]");
			dimensionMetadata.add(built.metadata());
			built.metadata().biomeIds().forEach(allGeneratedBiomesTag::add);
		}

		dataPack.addTag(modId("worldgen/biome/" + GeneratedDimensionCatalog.GENERATED_BIOMES_TAG.getPath()),
				allGeneratedBiomesTag);
		GeneratedDimensionCatalog.publish(seed, dimensionMetadata, dataPack, assetPack);

		MaterialAllocator.flushWorldResources(dataPack);
		GeogenesisBlocks.writeClientLang(assetPack, clientLangEntries);

		/*
		 * One portal index per generated dimension, in generation order. All portal
		 * mechanisms use the same list through the key item's portal_index component.
		 */
		pendingPortalTargets = List.copyOf(generatedDimensions);
		pendingPortalLabels = List.copyOf(generatedLabels);

		/*
		 * Only mark the seed as complete after every generation step succeeds. If an
		 * exception occurs earlier, a later world load can retry generation.
		 */
		lastGeneratedSeed = seed;

		if (config.debugDumpPacks()) {
			dataPack.dump();
			assetPack.dump();
		}

		PENDING_DIMENSIONS.set(pendingDimensions);
		PENDING_ASSET_PACK.set(assetPack);
		CURRENT_ASSET_PACK.set(assetPack);
	}
}
