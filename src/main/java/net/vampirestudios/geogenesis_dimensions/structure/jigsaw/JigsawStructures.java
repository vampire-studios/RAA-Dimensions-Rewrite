package net.vampirestudios.geogenesis_dimensions.structure.jigsaw;

import net.minecraft.resources.Identifier;
import net.vampirestudios.geogenesis_dimensions.CivilizationSystem;
import net.vampirestudios.geogenesis_dimensions.SurfaceRuleGenerator;
import net.vampirestudios.geogenesis_dimensions.TerrainSelection;
import net.vampirestudios.geogenesis_dimensions.TerrainShape;
import net.vampirestudios.geogenesis_dimensions.TerrainTrait;
import net.vampirestudios.geogenesis_dimensions.material.MaterialAssignment;
import net.vampirestudios.geogenesis_dimensions.structure.DimensionLootTables;
import net.vampirestudios.geogenesis_dimensions.structure.LandmarkStructures;
import net.vampirestudios.geogenesis_dimensions.structure.StructureBlocks;
import net.vampirestudios.geogenesis_dimensions.structure.StructureJson;
import net.vampirestudios.geogenesis_dimensions.structure.StructurePalette;
import net.vampirestudios.geogenesis_dimensions.structure.TerrainAdaptation;
import net.vampirestudios.packwright.api.RuntimeResourcePack;
import net.vampirestudios.packwright.data.tags.Tag;

import java.util.ArrayList;
import java.util.Collection;
import java.util.EnumSet;
import java.util.List;
import java.util.Objects;
import java.util.Random;
import java.util.Set;

import static net.vampirestudios.geogenesis_dimensions.GeogenesisDimensions.modId;

/**
 * Registers the multi-piece jigsaw structures of a generated dimension
 * ({@link CatacombsStructure}, {@link DeepMineStructure}, {@link LabyrinthVaultStructure},
 * {@link SpireStructure}, {@link SkyFortressStructure}, {@link SettlementStructure},
 * {@link CitadelStructure}, {@link SunkenSanctuaryStructure}) and emits the per-dimension
 * explorer-map target structure tag.
 */
public final class JigsawStructures {

	/** Shapes with an open-sky upper surface that the heightmap can find. */
	private static final Set<TerrainShape> SURFACE_SHAPES = EnumSet.of(
			TerrainShape.SURFACE, TerrainShape.LAYERED, TerrainShape.ISOLATED_LAYERS,
			TerrainShape.COLUMNAR, TerrainShape.FRAGMENTED, TerrainShape.FLOATING_ISLANDS,
			TerrainShape.SINKHOLE, TerrainShape.DRAINED_OCEAN, TerrainShape.GLACIAL,
			TerrainShape.MEGAFLORA, TerrainShape.MIRROR, TerrainShape.RINGWORLD);

	/** Shapes with deep, continuous ground under that surface, for sprawling or buried structures. */
	private static final Set<TerrainShape> GROUND_SHAPES = EnumSet.of(
			TerrainShape.SURFACE, TerrainShape.LAYERED, TerrainShape.COLUMNAR,
			TerrainShape.SINKHOLE, TerrainShape.DRAINED_OCEAN, TerrainShape.GLACIAL,
			TerrainShape.MEGAFLORA, TerrainShape.MIRROR);

	/** Aerial topologies suited to floating multi-island Sky-Fortresses. */
	private static final Set<TerrainShape> SKY_FORTRESS_SHAPES = EnumSet.of(
			TerrainShape.FLOATING_ISLANDS, TerrainShape.FRAGMENTED,
			TerrainShape.PLANETOIDS, TerrainShape.CLOUD_SEA, TerrainShape.COLUMNAR);

	private static final List<String> SPAWNER_MOBS = List.of(
			"minecraft:skeleton", "minecraft:zombie", "minecraft:spider", "minecraft:cave_spider");

	/** How worn the structures look, from the dimension's civilization history. */
	public enum Decay {
		INTACT,
		WEATHERED,
		RUINED
	}

	/** Everything a structure needs to build and register its pieces for one dimension. */
	record Context(
			RuntimeResourcePack rrp,
			String dimensionPath,
			StructurePalette palette,
			List<Identifier> biomes,
			Decay decay,
			int dimensionSalt,
			String spawnerMob,
			boolean civilized
	) {}

	private JigsawStructures() {}

	public static void registerForDimension(
			RuntimeResourcePack rrp,
			String dimensionPath,
			Collection<Identifier> biomeIds,
			Random random,
			MaterialAssignment materials,
			TerrainSelection terrain,
			CivilizationSystem.History history
	) {
		registerForDimension(rrp, dimensionPath, biomeIds, List.of(), random, materials,
				DimensionLootTables.TableSet.VANILLA_DEFAULT, terrain, history);
	}

	public static void registerForDimension(
			RuntimeResourcePack rrp,
			String dimensionPath,
			Collection<Identifier> biomeIds,
			Collection<Identifier> oceanBiomeIds,
			Random random,
			MaterialAssignment materials,
			TerrainSelection terrain,
			CivilizationSystem.History history
	) {
		registerForDimension(rrp, dimensionPath, biomeIds, oceanBiomeIds, random, materials,
				DimensionLootTables.TableSet.VANILLA_DEFAULT, terrain, history);
	}

	public static void registerForDimension(
			RuntimeResourcePack rrp,
			String dimensionPath,
			Collection<Identifier> biomeIds,
			Collection<Identifier> oceanBiomeIds,
			Random random,
			MaterialAssignment materials,
			DimensionLootTables.TableSet lootTables,
			TerrainSelection terrain,
			CivilizationSystem.History history
	) {
		registerForDimension(rrp, dimensionPath, biomeIds, oceanBiomeIds, random, materials, lootTables,
				terrain, history, SurfaceRuleGenerator.MegastructureLayout.STANDARD);
	}

	public static void registerForDimension(
			RuntimeResourcePack rrp,
			String dimensionPath,
			Collection<Identifier> biomeIds,
			Collection<Identifier> oceanBiomeIds,
			Random random,
			MaterialAssignment materials,
			DimensionLootTables.TableSet lootTables,
			TerrainSelection terrain,
			CivilizationSystem.History history,
			SurfaceRuleGenerator.MegastructureLayout megaLayout
	) {
		Objects.requireNonNull(terrain, "terrain");
		SurfaceRuleGenerator.MegastructureLayout layout = megaLayout != null
				? megaLayout
				: SurfaceRuleGenerator.MegastructureLayout.STANDARD;
		// Consume the random source a fixed number of times, whatever gets registered.
		int dimensionSalt = random.nextInt();
		String spawnerMob = SPAWNER_MOBS.get(random.nextInt(SPAWNER_MOBS.size()));

		List<Identifier> sortedBiomes = LandmarkStructures.sortedBiomes(biomeIds, dimensionPath + " jigsaw structures");
		Context context = new Context(
				rrp,
				dimensionPath,
				StructurePalette.create(materials, lootTables),
				sortedBiomes,
				decayFor(history),
				dimensionSalt,
				spawnerMob,
				history != null && history.isCivilized()
		);

		TerrainShape shape = terrain.shape();
		boolean oceanic = terrain.has(TerrainTrait.OCEANIC) || shape == TerrainShape.SUBMERGED;
		boolean groundy = GROUND_SHAPES.contains(shape) && !oceanic;
		List<Identifier> explorerTargets = new ArrayList<>();

		if (SURFACE_SHAPES.contains(shape)) {
			SpireStructure.register(context);
			explorerTargets.add(StructureJson.id(dimensionPath + "_spire"));
		}
		if (SKY_FORTRESS_SHAPES.contains(shape)) {
			SkyFortressStructure.register(context);
			explorerTargets.add(StructureJson.id(dimensionPath + "_sky_fortress"));
		}
		if (shape == TerrainShape.MEGASTRUCTURE) {
			BackroomsFacilityStructure.register(context, layout);
			explorerTargets.add(StructureJson.id(dimensionPath + "_backrooms_facility"));
		}
		if (groundy) {
			CatacombsStructure.register(context);
			DeepMineStructure.register(context);
			LabyrinthVaultStructure.register(context);
			CitadelStructure.register(context);
			explorerTargets.add(StructureJson.id(dimensionPath + "_catacombs"));
			explorerTargets.add(StructureJson.id(dimensionPath + "_deep_mine"));
			explorerTargets.add(StructureJson.id(dimensionPath + "_labyrinth_vault"));
			explorerTargets.add(StructureJson.id(dimensionPath + "_citadel"));
			if (history != null && history.hasCivilizationInfluence()) {
				SettlementStructure.register(context);
			}
		}

		// Sunken Sanctuary: spawns on oceanic/submerged dimensions or inside dedicated ocean biomes.
		if (oceanic) {
			SunkenSanctuaryStructure.register(context, sortedBiomes);
			explorerTargets.add(StructureJson.id(dimensionPath + "_sunken_sanctuary"));
		} else if (oceanBiomeIds != null && !oceanBiomeIds.isEmpty()) {
			List<Identifier> sortedOceans = LandmarkStructures.sortedBiomes(oceanBiomeIds, dimensionPath + " ocean jigsaw structures");
			SunkenSanctuaryStructure.register(context, sortedOceans);
			explorerTargets.add(StructureJson.id(dimensionPath + "_sunken_sanctuary"));
		}

		// Always emit the explorer-map structure tag so explorer_map loot tables resolve cleanly.
		Tag tag = Tag.tag();
		for (Identifier target : explorerTargets) {
			tag.add(target);
		}
		rrp.addTag(modId("worldgen/structure/explorer_targets/" + dimensionPath), tag);
	}

	static Decay decayFor(CivilizationSystem.History history) {
		if (history == null) return Decay.WEATHERED;
		if (history.isDead()) return Decay.RUINED;
		if (history.isCivilized()) return Decay.INTACT;
		return Decay.WEATHERED;
	}

	/**
	 * Weathering rules shared by every family: worn masonry, broken glass and, for ruins,
	 * missing blocks and rotten woodwork. {@code extra} adds family-specific rules.
	 */
	static List<String> weatheringRules(Context context, List<String> extra) {
		StructurePalette palette = context.palette();
		String stone = StructureBlocks.blockId(palette.stone());
		String bricks = StructureBlocks.blockId(palette.bricks());
		String tiles = StructureBlocks.blockId(palette.tiles());
		String polished = StructureBlocks.blockId(palette.polished());
		String planks = StructureBlocks.blockId(palette.planks());

		List<String> rules = new ArrayList<>();
		switch (context.decay()) {
			case INTACT -> rules.add(StructureJson.randomReplaceRule(bricks, 0.04, stone));
			case WEATHERED -> {
				rules.add(StructureJson.randomReplaceRule(bricks, 0.16, stone));
				rules.add(StructureJson.randomReplaceRule(tiles, 0.10, stone));
				rules.add(StructureJson.randomReplaceRule(polished, 0.06, stone));
				rules.add(StructureJson.randomReplaceRule("minecraft:glass", 0.3, "minecraft:air"));
			}
			case RUINED -> {
				rules.add(StructureJson.randomReplaceRule(bricks, 0.08, "minecraft:air"));
				rules.add(StructureJson.randomReplaceRule(bricks, 0.24, stone));
				rules.add(StructureJson.randomReplaceRule(tiles, 0.15, stone));
				rules.add(StructureJson.randomReplaceRule(polished, 0.12, stone));
				rules.add(StructureJson.randomReplaceRule(planks, 0.22, "minecraft:air"));
				rules.add(StructureJson.randomReplaceRule("minecraft:glass", 0.75, "minecraft:air"));
				rules.add(StructureJson.randomReplaceRule("minecraft:air", 0.006, "minecraft:cobweb"));
			}
		}
		rules.addAll(extra);
		return rules;
	}

	/** Writes the structure and its own random-spread structure set. */
	static void writeStructure(JigsawFamily family, String startPool, int size, int startHeight, String heightmap,
			TerrainAdaptation adaptation, String step, int maxHorizontal, int maxVertical,
			int spacing, int separation) {
		writeStructure(family, startPool, size, startHeight, heightmap, adaptation, step, maxHorizontal, maxVertical,
				spacing, separation, List.of());
	}

	static void writeStructure(JigsawFamily family, String startPool, int size, int startHeight, String heightmap,
			TerrainAdaptation adaptation, String step, int maxHorizontal, int maxVertical,
			int spacing, int separation, List<StructureJson.SpawnOverride> spawnOverrides) {
		Context context = family.context();
		Identifier structureId = family.structureId();
		StructureJson.jigsawStructure(context.rrp(), structureId, new StructureJson.JigsawSpec(
				context.biomes(),
				step,
				adaptation,
				family.poolId(startPool),
				size,
				startHeight,
				heightmap,
				maxHorizontal,
				maxVertical,
				spawnOverrides
		));
		String setName = structureId.getPath() + "_set";
		StructureJson.randomSpreadSet(
				context.rrp(),
				StructureJson.id(setName),
				List.of(new StructureJson.SetEntry(structureId, 1)),
				spacing,
				separation,
				LandmarkStructures.placementSalt(context.dimensionSalt(), setName)
		);
	}
}
