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
import net.vampirestudios.geogenesis_dimensions.block.GeogenesisCreativeTabs;
import net.vampirestudios.geogenesis_dimensions.block.GeogenesisBlocks;
import net.vampirestudios.geogenesis_dimensions.block.ParametricMaterialBlocks;
import net.vampirestudios.geogenesis_dimensions.block.PortalActivationHandler;
import net.vampirestudios.geogenesis_dimensions.block.PortalItems;
import net.vampirestudios.geogenesis_dimensions.material.MaterialAllocator;
import net.vampirestudios.packwright.api.RuntimeResourcePack;
import net.vampirestudios.packwright.api.SidedPackwrightCallback;
import net.vampirestudios.packwright.assets.lang.Lang;

import java.util.List;
import java.util.Map;
import java.util.Random;
import java.util.concurrent.atomic.AtomicReference;

public class GeogenesisDimensions implements ModInitializer {
	public static MinecraftServer SERVER;

	private static final AtomicReference<RuntimeResourcePack> CURRENT_DATA_PACK = new AtomicReference<>();
	private static final AtomicReference<RuntimeResourcePack> PENDING_ASSET_PACK = new AtomicReference<>();
	private static final AtomicReference<RuntimeResourcePack> CURRENT_ASSET_PACK = new AtomicReference<>();
	private static final AtomicReference<Map<Identifier, com.google.gson.JsonElement>> PENDING_DIMENSIONS = new AtomicReference<>();
	private static RuntimeResourcePack STATIC_ASSET_PACK;
	private static volatile Long lastGeneratedSeed;
	private static volatile List<ResourceKey<Level>> pendingPortalTargets = List.of();
	private static volatile boolean serverStarted;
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

		ServerLifecycleEvents.SERVER_STARTING.register(server -> SERVER = server);
		ServerLifecycleEvents.SERVER_STOPPED.register(server -> {
			SERVER = null;
			serverStarted = false;
			clearGeneratedWorldState();
		});
		ServerLifecycleEvents.SERVER_STARTED.register(server -> {
			serverStarted = true;
			activateAssetPack(PENDING_ASSET_PACK.get(), server);
			List<ResourceKey<Level>> targets = pendingPortalTargets;
			ServerLevel overworld = server.overworld();
			if (!targets.isEmpty()) {
				PortalAttachments.setPortalTargets(overworld, targets);
			}
		});

		SidedPackwrightCallback.AFTER_VANILLA.register((type, packs) -> {
			if (type == PackType.SERVER_DATA) {
				RuntimeResourcePack pack = CURRENT_DATA_PACK.get();
				if (pack != null) packs.add(pack);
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

	private static RuntimeResourcePack buildStaticAssetPack() {
		RuntimeResourcePack pack = RuntimeResourcePack.create("geogenesis_dimensions:static_assets");
		pack.addResourcePackMcmeta("Geogenesis Dimensions static assets");
		GeogenesisBlocks.generateClientResources(pack);
		MaterialAllocator.generateFallbackClientResources(pack);
		Lang lang = Lang.lang();
		GeogenesisBlocks.addClientLangEntries(lang);
		GeogenesisBlocks.writeClientLang(pack, lang);
		pack.dump();
		return pack;
	}

	private static void clearGeneratedWorldState() {
		CURRENT_DATA_PACK.set(null);
		PENDING_ASSET_PACK.set(null);
		CURRENT_ASSET_PACK.set(null);
		PENDING_DIMENSIONS.set(null);
		lastGeneratedSeed = null;
		pendingPortalTargets = List.of();
		MaterialAllocator.reset();
	}

	/**
	 * Builds the dimensions for the given world seed and makes them the pack that gets
	 * added on the next {@code PackwrightCallback.AFTER_VANILLA} firing. Safe to call
	 * multiple times; re-generating for the same seed twice in a row is a no-op.
	 */
	public static synchronized void generateForWorldSeed(long seed) {
		if (lastGeneratedSeed != null && lastGeneratedSeed == seed) return;

		GeogenesisDimensionsConfig config = GeogenesisDimensionsConfig.active();
		Random masterRandom = new Random(seed);

		RuntimeResourcePack dataPack = RuntimeResourcePack.create("geogenesis_dimensions:data_" + seed);
		RuntimeResourcePack assetPack = RuntimeResourcePack.create("geogenesis_dimensions:assets_" + seed);
		dataPack.addDataPackMcmeta("Geogenesis Dimensions generated world data");
		assetPack.addResourcePackMcmeta("Geogenesis Dimensions generated assets");

		if (config.structureSettings().themedRuinsEnabled()) {
			StructureGenerator.registerRuinTemplates(dataPack);
		}
		OverworldPortalStructure.register(dataPack, new Random(seed ^ 0x4D6F64706F727461L));
		GeogenesisBlocks.generateDataResources(dataPack);
		GeogenesisBlocks.generateClientResources(assetPack);
		Lang clientLangEntries = Lang.lang();
		GeogenesisBlocks.addClientLangEntries(clientLangEntries);
		MaterialAllocator.reset();

		List<CivilizationSystem.DimensionPlan> dimensionPlans = new java.util.ArrayList<>();
		for (int i = 0; i < config.dimensionsPerWorld(); i++) {
			TerrainProfile profile = pickWeightedTerrainProfile(masterRandom, config.terrainProfileWeights());
			long dimensionSeed = masterRandom.nextLong();
			dimensionPlans.add(new CivilizationSystem.DimensionPlan(dimensionSeed, profile));
		}

		Map<Long, CivilizationSystem.History> histories = CivilizationSystem.generate(seed, dimensionPlans);
		List<ResourceKey<Level>> generatedDimensions = new java.util.ArrayList<>();
		Map<Identifier, com.google.gson.JsonElement> pendingDimensions = new java.util.LinkedHashMap<>();
		for (CivilizationSystem.DimensionPlan plan : dimensionPlans) {
			generatedDimensions.add(SeededWorldgenBuilder.buildForSeed(
					dataPack,
					assetPack,
					plan.seed(),
					plan.profile(),
					histories.get(plan.seed()),
					pendingDimensions,
					clientLangEntries
			));
		}
		MaterialAllocator.flushBlockStates(assetPack);
		GeogenesisBlocks.writeClientLang(assetPack, clientLangEntries);

		// One portal_index per generated dimension, in generation order - any of the 3
		// PortalMechanisms (frame/ring/shrine) reads this same list via a key item's
		// portal_index component, so no per-mechanism routing table is needed.
		pendingPortalTargets = List.copyOf(generatedDimensions);

		// Only mark this seed as "done" once generation has actually reached the end -
		// an exception anywhere above must leave this unset so the next attempt (e.g. on
		// world reload) retries instead of silently no-op'ing forever.
		lastGeneratedSeed = seed;

		dataPack.dump();
		assetPack.dump();
		PENDING_DIMENSIONS.set(pendingDimensions);
		CURRENT_DATA_PACK.set(dataPack);
		PENDING_ASSET_PACK.set(assetPack);
		CURRENT_ASSET_PACK.set(assetPack);
		if (serverStarted && SERVER != null) {
			ServerLevel overworld = SERVER.overworld();
			if (overworld != null) {
				PortalAttachments.setPortalTargets(overworld, pendingPortalTargets);
			}
			activateAssetPack(assetPack, SERVER);
		}
	}

	private static TerrainProfile pickWeightedTerrainProfile(Random random, Map<TerrainProfile, Integer> weights) {
		List<Map.Entry<TerrainProfile, Integer>> entries = weights.entrySet().stream()
				.filter(e -> e.getValue() != null && e.getValue() > 0)
				.toList();
		if (entries.isEmpty()) {
			return TerrainProfile.values()[random.nextInt(TerrainProfile.values().length)];
		}

		int totalWeight = entries.stream().mapToInt(Map.Entry::getValue).sum();
		int roll = random.nextInt(totalWeight);
		int cumulative = 0;
		for (Map.Entry<TerrainProfile, Integer> entry : entries) {
			cumulative += entry.getValue();
			if (roll < cumulative) return entry.getKey();
		}
		return entries.getLast().getKey();
	}
}
