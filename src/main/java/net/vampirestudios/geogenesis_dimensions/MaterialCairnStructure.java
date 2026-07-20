package net.vampirestudios.geogenesis_dimensions;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.Identifier;
import net.minecraft.server.packs.PackType;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.vampirestudios.geogenesis_dimensions.block.MaterialShape;
import net.vampirestudios.geogenesis_dimensions.material.MaterialAssignment;
import net.vampirestudios.packwright.api.RuntimeResourcePack;

import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Collection;
import java.util.Comparator;
import java.util.EnumMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Random;
import java.util.function.Function;
import java.util.stream.Collectors;

import static net.vampirestudios.geogenesis_dimensions.GeogenesisDimensions.modId;

/**
 * Generates and registers material-themed landmarks for each generated dimension.
 *
 * <p>Landmarks are divided into weighted placement groups so one candidate position
 * chooses one landmark instead of every landmark independently attempting to generate.
 * This keeps dimensions populated without covering them in overlapping ruins.</p>
 */
final class MaterialCairnStructure {

	private static final String SURFACE_HEIGHTMAP = "WORLD_SURFACE_WG";

	private static final List<StructureDefinition> STRUCTURES = List.of(
			// Minor landmarks: frequent navigation points and small discoveries.
			structure("cairn", "cairns", PlacementGroup.MINOR, 6, 12,
					TerrainAdaptation.BEARD_THIN, List.of(
							variant("", 5, MaterialCairnStructure::buildCairnNbt),
							variant("tall", 2, MaterialCairnStructure::buildTallCairnNbt),
							variant("ringed", 2, MaterialCairnStructure::buildRingedCairnNbt)
					)),
			structure("standing_stone", "standing_stones", PlacementGroup.MINOR, 5, 14,
					TerrainAdaptation.BEARD_THIN, List.of(
							variant("", 4, MaterialCairnStructure::buildStandingStoneNbt),
							variant("split", 2, MaterialCairnStructure::buildSplitStandingStoneNbt),
							variant("altar", 1, MaterialCairnStructure::buildAltarStandingStoneNbt)
					)),
			structure("waystone", "waystones", PlacementGroup.MINOR, 5, 14,
					TerrainAdaptation.BEARD_THIN, List.of(
							variant("", 4, MaterialCairnStructure::buildWaystoneNbt),
							variant("twin", 2, MaterialCairnStructure::buildTwinWaystoneNbt)
					)),
			structure("well", "wells", PlacementGroup.MINOR, 4, 14,
					TerrainAdaptation.BEARD_THIN, List.of(
							variant("", 4, MaterialCairnStructure::buildWellNbt),
							variant("dry", 1, MaterialCairnStructure::buildDryWellNbt)
					)),
			structure("stone_circle", "stone_circles", PlacementGroup.MINOR, 3, 18,
					TerrainAdaptation.BEARD_THIN, List.of(
							variant("", 3, MaterialCairnStructure::buildStoneCircleNbt),
							variant("broken", 2, MaterialCairnStructure::buildBrokenStoneCircleNbt)
					)),
			structure("obelisk", "obelisks", PlacementGroup.MINOR, 4, 14,
					TerrainAdaptation.BEARD_THIN, MaterialCairnStructure::buildObeliskNbt),
			structure("roadside_altar", "roadside_altars", PlacementGroup.MINOR, 3, 14,
					TerrainAdaptation.BEARD_THIN, MaterialCairnStructure::buildRoadsideAltarNbt),
			structure("fallen_column", "fallen_columns", PlacementGroup.MINOR, 3, 16,
					TerrainAdaptation.BEARD_THIN, MaterialCairnStructure::buildFallenColumnNbt),

			// Medium landmarks: proper ruins with interiors, loot, or long silhouettes.
			structure("arch", "arches", PlacementGroup.MEDIUM, 5, 20,
					TerrainAdaptation.BEARD_THIN, List.of(
							variant("", 4, MaterialCairnStructure::buildArchNbt),
							variant("collapsed", 2, MaterialCairnStructure::buildCollapsedArchNbt),
							variant("twin", 1, MaterialCairnStructure::buildTwinArchNbt)
					)),
			structure("ruined_shrine", "ruined_shrines", PlacementGroup.MEDIUM, 4, 20,
					TerrainAdaptation.BEARD_BOX, List.of(
							variant("", 3, MaterialCairnStructure::buildRuinedShrineNbt),
							variant("open_air", 2, MaterialCairnStructure::buildOpenAirShrineNbt)
					)),
			structure("tomb", "tombs", PlacementGroup.MEDIUM, 3, 20,
					TerrainAdaptation.BEARD_BOX, List.of(
							variant("", 3, MaterialCairnStructure::buildTombNbt),
							variant("pillared", 1, MaterialCairnStructure::buildPillaredTombNbt)
					)),
			structure("aqueduct", "aqueducts", PlacementGroup.MEDIUM, 2, 28,
					TerrainAdaptation.BEARD_THIN, List.of(
							variant("", 3, MaterialCairnStructure::buildAqueductNbt),
							variant("broken", 2, MaterialCairnStructure::buildBrokenAqueductNbt)
					)),
			structure("ruined_house", "ruined_houses", PlacementGroup.MEDIUM, 5, 20,
					TerrainAdaptation.BEARD_BOX, List.of(
							variant("", 3, MaterialCairnStructure::buildRuinedHouseNbt),
							variant("courtyard", 1, MaterialCairnStructure::buildCourtyardHouseNbt)
					)),
			structure("colonnade", "colonnades", PlacementGroup.MEDIUM, 3, 22,
					TerrainAdaptation.BEARD_THIN, MaterialCairnStructure::buildColonnadeNbt),
			structure("gate_ruin", "gate_ruins", PlacementGroup.MEDIUM, 3, 22,
					TerrainAdaptation.BEARD_THIN, MaterialCairnStructure::buildGateRuinNbt),
			structure("sunken_court", "sunken_courts", PlacementGroup.MEDIUM, 2, 24,
					TerrainAdaptation.BEARD_BOX, MaterialCairnStructure::buildSunkenCourtNbt),

			// Major landmarks: deliberately uncommon skyline structures.
			structure("watchtower", "watchtowers", PlacementGroup.MAJOR, 5, 26,
					TerrainAdaptation.BEARD_BOX, List.of(
							variant("", 4, MaterialCairnStructure::buildWatchtowerNbt),
							variant("collapsed", 2, MaterialCairnStructure::buildCollapsedWatchtowerNbt)
					)),
			structure("reliquary", "reliquaries", PlacementGroup.MAJOR, 4, 30,
					TerrainAdaptation.BEARD_BOX, MaterialCairnStructure::buildReliquaryNbt),
			structure("bridge_gate", "bridge_gates", PlacementGroup.MAJOR, 4, 32,
					TerrainAdaptation.BEARD_THIN, MaterialCairnStructure::buildBridgeGateNbt),
			structure("beacon_spire", "beacon_spires", PlacementGroup.MAJOR, 2, 32,
					TerrainAdaptation.BEARD_BOX, List.of(
							variant("", 3, MaterialCairnStructure::buildBeaconSpireNbt),
							variant("split_crown", 1, MaterialCairnStructure::buildSplitCrownSpireNbt)
					)),
			structure("amphitheater", "amphitheaters", PlacementGroup.MAJOR, 2, 34,
					TerrainAdaptation.BEARD_BOX, MaterialCairnStructure::buildAmphitheaterNbt),
			structure("ruined_keep", "ruined_keeps", PlacementGroup.MAJOR, 2, 36,
					TerrainAdaptation.BEARD_BOX, MaterialCairnStructure::buildRuinedKeepNbt)
	);

	private MaterialCairnStructure() {}

	/**
	 * Registers every material landmark for one generated dimension.
	 *
	 * @param rrp runtime data pack receiving the generated resources
	 * @param dimensionPath stable path used to name this dimension's generated resources
	 * @param biomeIds biomes in which the structures may generate
	 * @param random source used to derive dimension-specific placement salts
	 * @param materials material assignment for the generated dimension
	 */
	static void registerForDimension(
			RuntimeResourcePack rrp,
			String dimensionPath,
			Collection<Identifier> biomeIds,
			Random random,
			MaterialAssignment materials
	) {
		Objects.requireNonNull(rrp, "rrp");
		Objects.requireNonNull(dimensionPath, "dimensionPath");
		Objects.requireNonNull(biomeIds, "biomeIds");
		Objects.requireNonNull(random, "random");
		Objects.requireNonNull(materials, "materials");

		if (dimensionPath.isBlank()) {
			throw new IllegalArgumentException("dimensionPath cannot be blank");
		}

		List<Identifier> sortedBiomeIds = biomeIds.stream()
				.map(id -> Objects.requireNonNull(id, "biomeIds cannot contain null"))
				.distinct()
				.sorted(Comparator.comparing(Identifier::toString))
				.toList();

		if (sortedBiomeIds.isEmpty()) {
			throw new IllegalArgumentException("At least one biome is required for " + dimensionPath);
		}

		Palette palette = Palette.create(materials.primaryStone());

		/*
		 * Consume the caller's random source only once. Placement salts are derived from
		 * stable group names, so reordering definitions does not move every candidate.
		 */
		int dimensionSalt = random.nextInt();
		Map<PlacementGroup, List<StructureDefinition>> groupedStructures = new EnumMap<>(PlacementGroup.class);

		for (StructureDefinition definition : STRUCTURES) {
			registerStructure(rrp, dimensionPath, sortedBiomeIds, palette, definition);
			groupedStructures.computeIfAbsent(definition.group(), ignored -> new ArrayList<>())
					.add(definition);
		}

		for (PlacementGroup group : PlacementGroup.values()) {
			List<StructureDefinition> definitions = groupedStructures.getOrDefault(group, List.of());
			if (definitions.isEmpty()) {
				continue;
			}

			String setName = dimensionPath + "_" + group.path();
			addStructureSetJson(
					rrp,
					dimensionPath,
					setName,
					definitions,
					group.spacing(),
					group.separation(),
					createPlacementSalt(dimensionSalt, setName)
			);
		}
	}

	private static StructureDefinition structure(
			String name,
			String folder,
			PlacementGroup group,
			int weight,
			int maxDistance,
			TerrainAdaptation terrainAdaptation,
			Function<Palette, byte[]> factory
	) {
		return structure(
				name,
				folder,
				group,
				weight,
				maxDistance,
				terrainAdaptation,
				List.of(variant("", 1, factory))
		);
	}

	private static StructureDefinition structure(
			String name,
			String folder,
			PlacementGroup group,
			int weight,
			int maxDistance,
			TerrainAdaptation terrainAdaptation,
			List<StructureVariant> variants
	) {
		return new StructureDefinition(
				name,
				folder,
				group,
				weight,
				maxDistance,
				terrainAdaptation,
				List.copyOf(variants)
		);
	}

	private static StructureVariant variant(
			String suffix,
			int weight,
			Function<Palette, byte[]> factory
	) {
		return new StructureVariant(suffix, weight, factory);
	}

	private static void registerStructure(
			RuntimeResourcePack rrp,
			String dimensionPath,
			List<Identifier> biomeIds,
			Palette palette,
			StructureDefinition definition
	) {
		String structureName = structureName(dimensionPath, definition);
		String poolName = structureName + "_pool";
		List<TemplatePoolEntry> poolEntries = new ArrayList<>(definition.variants().size());

		for (StructureVariant variant : definition.variants()) {
			String templateName = variant.templateName(dimensionPath);
			String templatePath = definition.folder() + "/" + templateName;

			rrp.addData(
					id("structure/" + templatePath + ".nbt"),
					variant.factory().apply(palette)
			);
			poolEntries.add(new TemplatePoolEntry(id(templatePath).toString(), variant.weight()));
		}

		addTemplatePoolJson(rrp, poolName, poolEntries);
		addStructureJson(
				rrp,
				structureName,
				poolName,
				biomeIds,
				definition.maxDistance(),
				definition.terrainAdaptation()
		);
	}

	private static String structureName(String dimensionPath, StructureDefinition definition) {
		return dimensionPath + "_" + definition.name();
	}

	private static int createPlacementSalt(int dimensionSalt, String value) {
		int hash = 0x811C9DC5 ^ dimensionSalt;
		String namespacedValue = id(value).toString();

		for (int i = 0; i < namespacedValue.length(); i++) {
			hash ^= namespacedValue.charAt(i);
			hash *= 0x01000193;
		}

		return hash & Integer.MAX_VALUE;
	}

	private static Identifier id(String path) {
		return modId(path);
	}

	private static void addTemplatePoolJson(
			RuntimeResourcePack rrp,
			String poolName,
			List<TemplatePoolEntry> entries
	) {
		if (entries.isEmpty()) {
			throw new IllegalArgumentException("A template pool must contain at least one entry");
		}

		String elementsJson = entries.stream()
				.map(entry -> """
						{
						  "element": {
						    "element_type": "minecraft:single_pool_element",
						    "location": "%s",
						    "processors": "minecraft:empty",
						    "projection": "rigid"
						  },
						  "weight": %d
						}
						""".formatted(entry.location(), entry.weight()))
				.collect(Collectors.joining(",\n"));

		String json = """
				{
				  "fallback": "minecraft:empty",
				  "elements": [
				%s
				  ]
				}
				""".formatted(elementsJson);
		rrp.addResource(
				PackType.SERVER_DATA,
				id("worldgen/template_pool/" + poolName + ".json"),
				json.getBytes(StandardCharsets.UTF_8)
		);
	}

	private static void addStructureJson(
			RuntimeResourcePack rrp,
			String structureName,
			String poolName,
			List<Identifier> biomeIds,
			int maxDistance,
			TerrainAdaptation terrainAdaptation
	) {
		String biomesJson = biomeIds.stream()
				.map(identifier -> "    \"" + identifier + "\"")
				.collect(Collectors.joining(",\n"));
		String json = """
				{
				  "type": "minecraft:jigsaw",
				  "biomes": [
				%s
				  ],
				  "step": "surface_structures",
				  "terrain_adaptation": "%s",
				  "spawn_overrides": {},
				  "start_pool": "%s",
				  "size": 1,
				  "start_height": {
				    "absolute": 0
				  },
				  "project_start_to_heightmap": "%s",
				  "use_expansion_hack": false,
				  "max_distance_from_center": %d
				}
				""".formatted(
				biomesJson,
				terrainAdaptation.serializedName(),
				id(poolName),
				SURFACE_HEIGHTMAP,
				maxDistance
		);
		rrp.addResource(
				PackType.SERVER_DATA,
				id("worldgen/structure/" + structureName + ".json"),
				json.getBytes(StandardCharsets.UTF_8)
		);
	}

	private static void addStructureSetJson(
			RuntimeResourcePack rrp,
			String dimensionPath,
			String setName,
			List<StructureDefinition> definitions,
			int spacing,
			int separation,
			int salt
	) {
		String structuresJson = definitions.stream()
				.map(definition -> """
						    {
						      "structure": "%s",
						      "weight": %d
						    }
						""".formatted(
						id(structureName(dimensionPath, definition)),
						definition.weight()
				))
				.collect(Collectors.joining(",\n"));

		String json = """
				{
				  "placement": {
				    "type": "minecraft:random_spread",
				    "salt": %d,
				    "separation": %d,
				    "spacing": %d
				  },
				  "structures": [
				%s
				  ]
				}
				""".formatted(salt, separation, spacing, structuresJson);
		rrp.addResource(
				PackType.SERVER_DATA,
				id("worldgen/structure_set/" + setName + ".json"),
				json.getBytes(StandardCharsets.UTF_8)
		);
	}

	/** A stepped burial cairn with a concealed central cache. */
	private static byte[] buildCairnNbt(Palette palette) {
		TemplateBuilder template = new TemplateBuilder(5, 5, 5);

		for (int x = 0; x < 5; x++) {
			for (int z = 0; z < 5; z++) {
				boolean corner = (x == 0 || x == 4) && (z == 0 || z == 4);
				if (!corner && (x != 2 || z != 2)) {
					template.place(x, 0, z, palette.foundation(x, 0, z));
				}
			}
		}

		for (int x = 1; x <= 3; x++) {
			for (int z = 1; z <= 3; z++) {
				if ((x + z) % 2 == 0) {
					template.place(x, 1, z, palette.weathered(x, 1, z));
				}
			}
		}

		for (int[] position : new int[][] {{2, 2}, {1, 2}, {3, 2}, {2, 1}, {2, 3}}) {
			template.placeIfEmpty(position[0], 2, position[1], palette.weathered(position[0], 2, position[1]));
		}
		template.place(2, 3, 2, palette.polished());
		template.place(2, 4, 2, palette.chiseled());
		template.placeChest(2, 0, 2, "minecraft:chests/simple_dungeon");

		return template.build();
	}

	/** A broad menhir with satellite stones and a ritual compass carved into the ground. */
	private static byte[] buildStandingStoneNbt(Palette palette) {
		TemplateBuilder template = new TemplateBuilder(7, 9, 7);

		for (int x = 0; x < 7; x++) {
			for (int z = 0; z < 7; z++) {
				int dx = x - 3;
				int dz = z - 3;
				int distanceSquared = dx * dx + dz * dz;
				boolean ring = distanceSquared >= 8 && distanceSquared <= 13;
				boolean compass = x == 3 || z == 3;
				if (ring || compass) {
					template.place(x, 0, z, ring ? palette.foundation(x, 0, z) : palette.tiles());
				}
			}
		}

		for (int y = 1; y <= 7; y++) {
			template.place(3, y, 3, y == 4 ? palette.chiseled() : palette.polished());
			if (y <= 5) {
				template.place(3, y, 2, palette.weathered(3, y, 2));
			}
			if (y <= 3) {
				template.place(3, y, 4, palette.weathered(3, y, 4));
			}
		}

		for (int[] satellite : new int[][] {{1, 1}, {1, 5}, {5, 1}, {5, 5}}) {
			template.pillar(satellite[0], satellite[1], 1, 2, palette.stone());
			template.place(satellite[0], 3, satellite[1], palette.chiseled());
		}

		template.place(3, 8, 3, Blocks.AMETHYST_BLOCK.defaultBlockState());
		return template.build();
	}

	/** A compact roadside marker with four readable faces and a luminous crown. */
	private static byte[] buildWaystoneNbt(Palette palette) {
		TemplateBuilder template = new TemplateBuilder(7, 7, 7);

		for (int x = 1; x <= 5; x++) {
			for (int z = 1; z <= 5; z++) {
				boolean diamond = Math.abs(x - 3) + Math.abs(z - 3) <= 3;
				if (diamond) {
					template.place(x, 0, z, palette.floor(x, 0, z));
				}
			}
		}

		for (int y = 1; y <= 4; y++) {
			template.place(3, y, 3, y == 2 ? palette.chiseled() : palette.polished());
		}

		for (int[] face : new int[][] {{3, 2}, {3, 4}, {2, 3}, {4, 3}}) {
			template.place(face[0], 2, face[1], palette.chiseled());
			template.place(face[0], 3, face[1], palette.bricks());
		}

		for (int[] corner : new int[][] {{1, 3}, {5, 3}, {3, 1}, {3, 5}}) {
			template.place(corner[0], 1, corner[1], palette.polished());
			template.place(corner[0], 2, corner[1], palette.chiseled());
		}

		template.place(3, 5, 3, Blocks.GLOWSTONE.defaultBlockState());
		template.place(3, 6, 3, Blocks.AMETHYST_BLOCK.defaultBlockState());
		return template.build();
	}

	/** A roofed ritual well with a stable rim, central water basin, and corner supports. */
	private static byte[] buildWellNbt(Palette palette) {
		TemplateBuilder template = new TemplateBuilder(7, 7, 7);

		for (int x = 0; x < 7; x++) {
			for (int z = 0; z < 7; z++) {
				boolean outerRing = x == 0 || x == 6 || z == 0 || z == 6;
				boolean basin = x >= 2 && x <= 4 && z >= 2 && z <= 4;
				if (outerRing) {
					template.place(x, 0, z, palette.foundation(x, 0, z));
				} else if (basin) {
					template.place(x, 0, z, Blocks.WATER.defaultBlockState());
				} else {
					template.place(x, 0, z, palette.floor(x, 0, z));
				}
			}
		}

		for (int x = 1; x <= 5; x++) {
			for (int z = 1; z <= 5; z++) {
				boolean rim = x == 1 || x == 5 || z == 1 || z == 5;
				if (rim) {
					template.place(x, 1, z, palette.weathered(x, 1, z));
				}
			}
		}

		for (int[] corner : new int[][] {{1, 1}, {1, 5}, {5, 1}, {5, 5}}) {
			template.pillar(corner[0], corner[1], 2, 4, palette.polished());
			template.place(corner[0], 5, corner[1], palette.chiseled());
		}

		for (int x = 1; x <= 5; x++) {
			template.placeIfEmpty(x, 5, 1, palette.bricks());
			template.placeIfEmpty(x, 5, 5, palette.bricks());
		}
		for (int z = 2; z <= 4; z++) {
			template.place(3, 5, z, palette.tiles());
		}

		template.place(3, 6, 3, Blocks.GLOWSTONE.defaultBlockState());
		return template.build();
	}

	/** A ring of uneven monoliths around a low central offering table. */
	private static byte[] buildStoneCircleNbt(Palette palette) {
		TemplateBuilder template = new TemplateBuilder(13, 7, 13);
		int center = 6;

		for (int x = 1; x <= 11; x++) {
			for (int z = 1; z <= 11; z++) {
				int dx = x - center;
				int dz = z - center;
				int distanceSquared = dx * dx + dz * dz;
				if (distanceSquared >= 22 && distanceSquared <= 32) {
					template.place(x, 0, z, palette.foundation(x, 0, z));
				}
			}
		}

		int[][] monoliths = {
				{6, 1, 5}, {9, 2, 4}, {11, 6, 6}, {9, 10, 5},
				{6, 11, 4}, {3, 10, 6}, {1, 6, 5}, {3, 2, 4}
		};
		for (int[] monolith : monoliths) {
			int x = monolith[0];
			int z = monolith[1];
			int height = monolith[2];
			for (int y = 1; y <= height; y++) {
				template.place(x, y, z, y == height ? palette.chiseled() : palette.weathered(x, y, z));
			}
		}

		for (int x = 4; x <= 8; x++) {
			for (int z = 4; z <= 8; z++) {
				if (Math.abs(x - center) + Math.abs(z - center) <= 2) {
					template.place(x, 0, z, palette.tiles());
				}
			}
		}
		for (int x = 5; x <= 7; x++) {
			for (int z = 5; z <= 7; z++) {
				template.place(x, 1, z, palette.polished());
			}
		}
		template.place(6, 2, 6, Blocks.AMETHYST_BLOCK.defaultBlockState());
		return template.build();
	}

	/** A thick ceremonial arch with stepped voussoirs and side buttresses. */
	private static byte[] buildArchNbt(Palette palette) {
		TemplateBuilder template = new TemplateBuilder(9, 8, 5);

		for (int x = 0; x < 9; x++) {
			for (int z = 0; z < 5; z++) {
				boolean path = z == 2;
				boolean plinth = (x <= 2 || x >= 6) && z >= 1 && z <= 3;
				if (path || plinth) {
					template.place(x, 0, z, plinth ? palette.foundation(x, 0, z) : palette.tiles());
				}
			}
		}

		for (int y = 1; y <= 5; y++) {
			for (int z = 1; z <= 3; z++) {
				template.place(2, y, z, y == 3 ? palette.chiseled() : palette.weathered(2, y, z));
				template.place(6, y, z, y == 4 ? palette.chiseled() : palette.weathered(6, y, z));
			}
		}

		for (int z = 1; z <= 3; z++) {
			template.place(3, 6, z, palette.bricks());
			template.place(4, 7, z, z == 2 ? palette.chiseled() : palette.polished());
			template.place(5, 6, z, palette.bricks());
		}

		for (int[] buttress : new int[][] {{1, 1}, {1, 3}, {7, 1}, {7, 3}}) {
			template.pillar(buttress[0], buttress[1], 1, 3, palette.polished());
			template.place(buttress[0], 4, buttress[1], palette.chiseled());
		}

		return template.build();
	}

	/** An open-front shrine with a broken roof, raised altar, and a single guarded cache. */
	private static byte[] buildRuinedShrineNbt(Palette palette) {
		TemplateBuilder template = new TemplateBuilder(11, 9, 9);

		for (int x = 0; x < 11; x++) {
			for (int z = 0; z < 9; z++) {
				boolean border = x == 0 || x == 10 || z == 0 || z == 8;
				boolean interior = x >= 1 && x <= 9 && z >= 1 && z <= 7;
				if (border || interior) {
					template.place(x, 0, z, border ? palette.foundation(x, 0, z) : palette.floor(x, 0, z));
				}
			}
		}

		for (int y = 1; y <= 5; y++) {
			for (int x = 0; x < 11; x++) {
				boolean doorway = zDoorway(x, y, 4, 6, 3);
				boolean broken = y >= 4 && (x == 1 || x == 9);
				if (!doorway && !broken) {
					template.place(x, y, 8, palette.wall(x, y, 8));
				}
			}
			for (int z = 1; z < 8; z++) {
				boolean sideWindow = y == 3 && (z == 3 || z == 6);
				if (!sideWindow && !(y >= 5 && z <= 2)) {
					template.place(0, y, z, palette.wall(0, y, z));
				}
				if (!sideWindow && !(y >= 4 && z >= 6)) {
					template.place(10, y, z, palette.wall(10, y, z));
				}
			}
		}

		for (int[] pillar : new int[][] {{2, 2}, {8, 2}, {2, 6}, {8, 6}}) {
			template.pillar(pillar[0], pillar[1], 1, 6, palette.polished());
			template.place(pillar[0], 7, pillar[1], palette.chiseled());
		}

		for (int x = 2; x <= 8; x++) {
			template.placeIfEmpty(x, 7, 6, palette.bricks());
		}
		for (int z = 2; z <= 6; z++) {
			template.placeIfEmpty(2, 7, z, palette.bricks());
		}

		for (int x = 4; x <= 6; x++) {
			for (int z = 5; z <= 7; z++) {
				template.place(x, 1, z, palette.polished());
			}
		}
		template.place(5, 2, 6, Blocks.AMETHYST_BLOCK.defaultBlockState());
		template.place(5, 3, 6, Blocks.GLOWSTONE.defaultBlockState());
		template.placeChest(8, 1, 4, "minecraft:chests/stronghold_corridor");

		return template.build();
	}

	/** A compact surface crypt with a sealed chamber and central stone sarcophagus. */
	private static byte[] buildTombNbt(Palette palette) {
		TemplateBuilder template = new TemplateBuilder(11, 8, 11);

		for (int x = 0; x < 11; x++) {
			for (int z = 0; z < 11; z++) {
				boolean roundedCorner = (x <= 1 || x >= 9) && (z <= 1 || z >= 9);
				if (!roundedCorner) {
					template.place(x, 0, z, palette.foundation(x, 0, z));
				}
			}
		}

		for (int y = 1; y <= 5; y++) {
			for (int x = 1; x <= 9; x++) {
				for (int z = 1; z <= 9; z++) {
					boolean wall = x == 1 || x == 9 || z == 1 || z == 9;
					boolean doorway = z == 1 && x >= 4 && x <= 6 && y <= 3;
					boolean window = y == 3 && ((x == 1 || x == 9) && (z == 4 || z == 7));
					boolean upperDamage = y == 5 && ((x <= 2 && z >= 7) || (x >= 8 && z <= 3));
					if (wall && !doorway && !window && !upperDamage) {
						template.place(x, y, z, palette.wall(x, y, z));
					}
				}
			}
		}

		for (int layer = 0; layer < 2; layer++) {
			int min = 1 + layer;
			int max = 9 - layer;
			int y = 6 + layer;
			for (int x = min; x <= max; x++) {
				for (int z = min; z <= max; z++) {
					boolean rim = x == min || x == max || z == min || z == max;
					if (rim) {
						template.placeIfEmpty(x, y, z, layer == 0 ? palette.bricks() : palette.tiles());
					}
				}
			}
		}

		for (int x = 4; x <= 6; x++) {
			for (int z = 5; z <= 7; z++) {
				if (x != 5 || z != 5) {
					template.place(x, 1, z, palette.polished());
				}
			}
		}
		template.place(5, 2, 6, palette.chiseled());
		template.placeChest(5, 1, 5, "minecraft:chests/desert_pyramid");
		template.place(5, 4, 8, Blocks.GLOWSTONE.defaultBlockState());

		return template.build();
	}

	/** A raised aqueduct fragment with three passable arches and an open water channel. */
	private static byte[] buildAqueductNbt(Palette palette) {
		TemplateBuilder template = new TemplateBuilder(19, 11, 5);

		for (int x = 0; x < 19; x++) {
			for (int z = 0; z < 5; z++) {
				boolean foundation = x % 6 == 0 || x == 18;
				if (foundation) {
					template.place(x, 0, z, palette.foundation(x, 0, z));
				}
			}
		}

		for (int x : new int[] {0, 6, 12, 18}) {
			for (int z = 0; z < 5; z++) {
				for (int y = 1; y <= 7; y++) {
					template.place(x, y, z, y == 4 ? palette.chiseled() : palette.wall(x, y, z));
				}
			}
		}

		for (int spanStart : new int[] {0, 6, 12}) {
			for (int z = 0; z < 5; z++) {
				template.place(spanStart + 1, 7, z, palette.bricks());
				template.place(spanStart + 5, 7, z, palette.bricks());
				template.place(spanStart + 2, 8, z, palette.bricks());
				template.place(spanStart + 4, 8, z, palette.bricks());
				template.place(spanStart + 3, 8, z, palette.chiseled());
			}
		}

		for (int x = 0; x < 19; x++) {
			for (int z = 0; z < 5; z++) {
				template.placeIfEmpty(x, 9, z, z == 0 || z == 4 ? palette.bricks() : palette.tiles());
			}
		}
		for (int x = 0; x < 19; x++) {
			template.place(x, 10, 0, palette.polished());
			template.place(x, 10, 4, palette.polished());
			for (int z = 1; z <= 3; z++) {
				template.place(x, 10, z, Blocks.WATER.defaultBlockState());
			}
		}

		return template.build();
	}

	/** A multi-level ruined watchtower with interior stairs, windows, and battlements. */
	private static byte[] buildWatchtowerNbt(Palette palette) {
		TemplateBuilder template = new TemplateBuilder(11, 16, 11);

		for (int x = 0; x < 11; x++) {
			for (int z = 0; z < 11; z++) {
				boolean outerBorder = x == 0 || x == 10 || z == 0 || z == 10;
				boolean towerFloor = x >= 2 && x <= 8 && z >= 2 && z <= 8;
				if (outerBorder || towerFloor) {
					template.place(x, 0, z, outerBorder ? palette.foundation(x, 0, z) : palette.floor(x, 0, z));
				}
			}
		}

		for (int y = 1; y <= 11; y++) {
			for (int x = 2; x <= 8; x++) {
				for (int z = 2; z <= 8; z++) {
					boolean wall = x == 2 || x == 8 || z == 2 || z == 8;
					boolean doorway = z == 2 && x >= 4 && x <= 6 && y <= 3;
					boolean window = (y == 5 || y == 9)
							&& ((x == 5 && (z == 2 || z == 8)) || (z == 5 && (x == 2 || x == 8)));
					boolean brokenTop = y >= 10 && ((x == 2 && z >= 6) || (z == 8 && x <= 4));
					if (wall && !doorway && !window && !brokenTop) {
						template.place(x, y, z, palette.wall(x, y, z));
					}
				}
			}
		}

		for (int floorY : new int[] {4, 8}) {
			for (int x = 3; x <= 7; x++) {
				for (int z = 3; z <= 7; z++) {
					if (!(x == 5 && z == 5)) {
						template.placeIfEmpty(x, floorY, z, palette.tiles());
					}
				}
			}
		}

		int[][] stairPath = {
				{3, 3}, {4, 3}, {5, 3}, {6, 3}, {7, 3},
				{7, 4}, {7, 5}, {7, 6}, {7, 7},
				{6, 7}, {5, 7}, {4, 7}, {3, 7},
				{3, 6}, {3, 5}, {3, 4}
		};
		for (int y = 1; y <= 11; y++) {
			int[] step = stairPath[(y - 1) % stairPath.length];
			template.placeIfEmpty(step[0], y, step[1], palette.polished());
		}

		for (int x = 1; x <= 9; x++) {
			for (int z = 1; z <= 9; z++) {
				boolean rim = x == 1 || x == 9 || z == 1 || z == 9;
				boolean platform = x >= 3 && x <= 7 && z >= 3 && z <= 7;
				if (rim || platform) {
					template.placeIfEmpty(x, 12, z, rim ? palette.polished() : palette.tiles());
				}
			}
		}

		for (int x = 1; x <= 9; x += 2) {
			template.placeIfEmpty(x, 13, 1, palette.chiseled());
			template.placeIfEmpty(x, 13, 9, palette.chiseled());
		}
		for (int z = 3; z <= 7; z += 2) {
			template.placeIfEmpty(1, 13, z, palette.chiseled());
			template.placeIfEmpty(9, 13, z, palette.chiseled());
		}

		for (int[] corner : new int[][] {{1, 1}, {1, 9}, {9, 1}, {9, 9}}) {
			template.placeIfEmpty(corner[0], 14, corner[1], palette.polished());
			template.place(corner[0], 15, corner[1], Blocks.AMETHYST_BLOCK.defaultBlockState());
		}

		template.placeChest(5, 1, 7, "minecraft:chests/abandoned_mineshaft");
		template.place(5, 13, 5, Blocks.GLOWSTONE.defaultBlockState());
		return template.build();
	}

	/** A ruined ceremonial hall with side aisles, an altar, partial vaulting, and two caches. */
	private static byte[] buildReliquaryNbt(Palette palette) {
		TemplateBuilder template = new TemplateBuilder(15, 11, 13);

		for (int x = 0; x < 15; x++) {
			for (int z = 0; z < 13; z++) {
				boolean border = x == 0 || x == 14 || z == 0 || z == 12;
				boolean aisle = x == 7 || z == 6;
				template.place(x, 0, z, border
						? palette.foundation(x, 0, z)
						: (aisle ? palette.polished() : palette.floor(x, 0, z)));
			}
		}

		for (int y = 1; y <= 6; y++) {
			for (int x = 0; x < 15; x++) {
				boolean frontDoor = zDoorway(x, y, 6, 8, 4);
				boolean backOpening = x == 7 && y <= 3;
				boolean window = y == 3 && (x == 2 || x == 5 || x == 9 || x == 12);
				if (!frontDoor && !window) {
					template.place(x, y, 0, palette.wall(x, y, 0));
				}
				if (!backOpening && !window && !(y >= 5 && x <= 2)) {
					template.place(x, y, 12, palette.wall(x, y, 12));
				}
			}
			for (int z = 1; z < 12; z++) {
				boolean window = y == 3 && (z == 3 || z == 6 || z == 9);
				if (!window && !(y >= 5 && z >= 9)) {
					template.place(0, y, z, palette.wall(0, y, z));
				}
				if (!window && !(y >= 6 && z <= 3)) {
					template.place(14, y, z, palette.wall(14, y, z));
				}
			}
		}

		for (int[] pillar : new int[][] {
				{2, 2}, {2, 10}, {12, 2}, {12, 10},
				{4, 4}, {4, 8}, {10, 4}, {10, 8}, {7, 6}
		}) {
			for (int y = 1; y <= 8; y++) {
				template.placeIfEmpty(
						pillar[0],
						y,
						pillar[1],
						y == 4 || y == 8 ? palette.chiseled() : palette.polished()
				);
			}
		}

		for (int x = 2; x <= 12; x++) {
			template.placeIfEmpty(x, 8, 2, palette.bricks());
			template.placeIfEmpty(x, 8, 10, palette.bricks());
		}
		for (int z = 3; z <= 9; z++) {
			template.placeIfEmpty(4, 9, z, palette.tiles());
			template.placeIfEmpty(10, 9, z, palette.tiles());
		}
		for (int x = 5; x <= 9; x++) {
			template.placeIfEmpty(x, 10, 6, x == 7 ? palette.chiseled() : palette.bricks());
		}

		for (int x = 5; x <= 9; x++) {
			for (int z = 8; z <= 10; z++) {
				template.placeIfEmpty(x, 1, z, palette.polished());
			}
		}
		template.place(7, 2, 9, Blocks.AMETHYST_BLOCK.defaultBlockState());
		template.place(7, 3, 9, Blocks.GLOWSTONE.defaultBlockState());
		template.placeChest(3, 1, 6, "minecraft:chests/ancient_city");
		template.placeChest(11, 1, 6, "minecraft:chests/stronghold_corridor");

		return template.build();
	}

	/** A raised bridge segment with parapets, support piers, and a monumental central gate. */
	private static byte[] buildBridgeGateNbt(Palette palette) {
		TemplateBuilder template = new TemplateBuilder(21, 10, 7);

		for (int x : new int[] {1, 5, 10, 15, 19}) {
			for (int z = 0; z < 7; z++) {
				for (int y = 0; y <= 1; y++) {
					template.place(x, y, z, palette.foundation(x, y, z));
				}
			}
		}

		for (int x = 0; x < 21; x++) {
			for (int z = 0; z < 7; z++) {
				template.placeIfEmpty(x, 2, z, z == 0 || z == 6 ? palette.bricks() : palette.tiles());
			}
		}

		for (int x = 0; x < 21; x++) {
			template.placeIfEmpty(x, 3, 0, palette.wall(x, 3, 0));
			template.placeIfEmpty(x, 3, 6, palette.wall(x, 3, 6));
		}
		for (int x = 1; x < 20; x += 3) {
			template.placeIfEmpty(x, 4, 0, palette.chiseled());
			template.placeIfEmpty(x, 4, 6, palette.chiseled());
		}

		for (int y = 3; y <= 7; y++) {
			for (int z = 0; z < 7; z++) {
				boolean opening = z >= 2 && z <= 4 && y <= 6;
				if (!opening) {
					template.placeIfEmpty(10, y, z, y == 5 ? palette.chiseled() : palette.wall(10, y, z));
				}
			}
		}
		for (int z = 1; z <= 5; z++) {
			template.placeIfEmpty(9, 7, z, palette.bricks());
			template.placeIfEmpty(11, 7, z, palette.bricks());
		}
		template.place(10, 8, 2, palette.bricks());
		template.place(10, 8, 3, palette.chiseled());
		template.place(10, 8, 4, palette.bricks());
		template.place(10, 9, 3, Blocks.AMETHYST_BLOCK.defaultBlockState());

		for (int[] tower : new int[][] {{8, 0}, {8, 6}, {12, 0}, {12, 6}}) {
			template.pillarIfEmpty(tower[0], tower[1], 3, 6, palette.polished());
			template.placeIfEmpty(tower[0], 7, tower[1], palette.chiseled());
		}

		template.placeChest(17, 3, 3, "minecraft:chests/ruined_portal");
		return template.build();
	}

	/** A tall stepped spire that acts as a rare long-distance landmark. */
	private static byte[] buildBeaconSpireNbt(Palette palette) {
		TemplateBuilder template = new TemplateBuilder(11, 18, 11);
		int center = 5;

		for (int x = 0; x < 11; x++) {
			for (int z = 0; z < 11; z++) {
				int distance = Math.abs(x - center) + Math.abs(z - center);
				if (distance <= 8) {
					template.place(x, 0, z, palette.foundation(x, 0, z));
				}
				if (distance <= 6) {
					template.placeIfEmpty(x, 1, z, palette.floor(x, 1, z));
				}
				if (distance <= 4) {
					template.placeIfEmpty(x, 2, z, palette.polished());
				}
			}
		}

		for (int y = 3; y <= 14; y++) {
			int radius = y <= 6 ? 2 : (y <= 10 ? 1 : 0);
			for (int x = center - radius; x <= center + radius; x++) {
				for (int z = center - radius; z <= center + radius; z++) {
					boolean edge = x == center - radius || x == center + radius
							|| z == center - radius || z == center + radius;
					if (radius == 0 || edge) {
						template.placeIfEmpty(x, y, z, y % 4 == 0
								? palette.chiseled()
								: palette.wall(x, y, z));
					}
				}
			}
		}

		for (int[] buttress : new int[][] {{2, 5}, {8, 5}, {5, 2}, {5, 8}}) {
			for (int y = 3; y <= 7; y++) {
				int inwardX = Integer.compare(center, buttress[0]);
				int inwardZ = Integer.compare(center, buttress[1]);
				int x = buttress[0] + inwardX * Math.max(0, y - 5);
				int z = buttress[1] + inwardZ * Math.max(0, y - 5);
				template.placeIfEmpty(x, y, z, y == 7 ? palette.chiseled() : palette.polished());
			}
		}

		for (int x = 3; x <= 7; x++) {
			for (int z = 3; z <= 7; z++) {
				boolean rim = x == 3 || x == 7 || z == 3 || z == 7;
				if (rim) {
					template.placeIfEmpty(x, 15, z, palette.tiles());
				}
			}
		}
		template.place(5, 15, 5, Blocks.GLOWSTONE.defaultBlockState());
		template.place(5, 16, 5, palette.chiseled());
		template.place(5, 17, 5, Blocks.AMETHYST_BLOCK.defaultBlockState());
		template.placeChest(5, 3, 5, "minecraft:chests/end_city_treasure");

		return template.build();
	}

	/** A taller cairn variant with a narrow memorial stack and buried cache. */
	private static byte[] buildTallCairnNbt(Palette palette) {
		TemplateBuilder template = new TemplateBuilder(7, 8, 7);
		int center = 3;

		for (int x = 0; x < 7; x++) {
			for (int z = 0; z < 7; z++) {
				int distance = Math.abs(x - center) + Math.abs(z - center);
				if (distance <= 4 && (x != center || z != center)) {
					template.place(x, 0, z, palette.foundation(x, 0, z));
				}
				if (distance <= 3 && distance > 0 && (x + z) % 2 == 0) {
					template.placeIfEmpty(x, 1, z, palette.weathered(x, 1, z));
				}
			}
		}

		template.placeChest(center, 0, center, "minecraft:chests/simple_dungeon");
		for (int y = 2; y <= 5; y++) {
			template.place(center, y, center, y == 4 ? palette.chiseled() : palette.polished());
			if (y <= 3) {
				template.place(center - 1, y, center, palette.weathered(center - 1, y, center));
				template.place(center + 1, y, center, palette.weathered(center + 1, y, center));
			}
		}
		template.place(center, 6, center, palette.chiseled());
		template.place(center, 7, center, Blocks.AMETHYST_BLOCK.defaultBlockState());
		return template.build();
	}

	/** A low cairn enclosed by a ceremonial ring of marker stones. */
	private static byte[] buildRingedCairnNbt(Palette palette) {
		TemplateBuilder template = new TemplateBuilder(9, 6, 9);
		int center = 4;

		for (int x = 0; x < 9; x++) {
			for (int z = 0; z < 9; z++) {
				int dx = x - center;
				int dz = z - center;
				int distanceSquared = dx * dx + dz * dz;
				if (distanceSquared >= 10 && distanceSquared <= 18) {
					template.place(x, 0, z, palette.foundation(x, 0, z));
				}
				if (Math.abs(dx) + Math.abs(dz) <= 3 && (x != center || z != center)) {
					template.placeIfEmpty(x, 0, z, palette.floor(x, 0, z));
				}
			}
		}

		template.placeChest(center, 0, center, "minecraft:chests/simple_dungeon");
		for (int x = center - 2; x <= center + 2; x++) {
			for (int z = center - 2; z <= center + 2; z++) {
				if (Math.abs(x - center) + Math.abs(z - center) <= 2 && (x + z) % 2 == 0) {
					template.place(x, 1, z, palette.weathered(x, 1, z));
				}
			}
		}
		for (int[] position : new int[][] {{4, 2}, {3, 3}, {5, 3}, {3, 5}, {5, 5}, {4, 6}}) {
			template.place(position[0], 2, position[1], palette.bricks());
		}
		template.place(center, 3, center, palette.polished());
		template.place(center, 4, center, palette.chiseled());

		for (int[] marker : new int[][] {{4, 0}, {8, 4}, {4, 8}, {0, 4}}) {
			template.placeIfEmpty(marker[0], 1, marker[1], palette.polished());
			template.place(marker[0], 2, marker[1], palette.chiseled());
		}
		return template.build();
	}

	/** Two fractured monoliths leaning away from a shared ritual base. */
	private static byte[] buildSplitStandingStoneNbt(Palette palette) {
		TemplateBuilder template = new TemplateBuilder(9, 10, 7);

		for (int x = 1; x <= 7; x++) {
			for (int z = 1; z <= 5; z++) {
				if (Math.abs(x - 4) + Math.abs(z - 3) <= 4) {
					template.place(x, 0, z, palette.floor(x, 0, z));
				}
			}
		}

		int[][] left = {{3, 3}, {3, 3}, {3, 3}, {2, 3}, {2, 3}, {2, 3}, {1, 3}};
		int[][] right = {{5, 3}, {5, 3}, {5, 3}, {6, 3}, {6, 3}, {6, 3}, {7, 3}, {7, 3}};
		for (int y = 1; y <= left.length; y++) {
			int[] position = left[y - 1];
			template.place(position[0], y, position[1], y == left.length ? palette.chiseled() : palette.weathered(position[0], y, position[1]));
		}
		for (int y = 1; y <= right.length; y++) {
			int[] position = right[y - 1];
			template.place(position[0], y, position[1], y == right.length ? palette.chiseled() : palette.weathered(position[0], y, position[1]));
		}

		for (int x = 3; x <= 5; x++) {
			template.place(x, 1, 1, palette.polished());
		}
		template.place(4, 2, 1, Blocks.AMETHYST_BLOCK.defaultBlockState());
		return template.build();
	}

	/** A broad monolith standing behind a low outdoor offering altar. */
	private static byte[] buildAltarStandingStoneNbt(Palette palette) {
		TemplateBuilder template = new TemplateBuilder(9, 8, 9);

		for (int x = 1; x <= 7; x++) {
			for (int z = 1; z <= 7; z++) {
				if (Math.abs(x - 4) + Math.abs(z - 4) <= 5) {
					template.place(x, 0, z, palette.floor(x, 0, z));
				}
			}
		}

		for (int y = 1; y <= 6; y++) {
			for (int x = 3; x <= 5; x++) {
				template.place(x, y, 6, y == 3 ? palette.chiseled() : palette.weathered(x, y, 6));
			}
		}
		template.place(4, 7, 6, Blocks.AMETHYST_BLOCK.defaultBlockState());

		for (int x = 3; x <= 5; x++) {
			for (int z = 2; z <= 4; z++) {
				template.place(x, 1, z, palette.polished());
			}
		}
		template.place(4, 2, 3, palette.chiseled());
		template.place(4, 3, 3, Blocks.GLOWSTONE.defaultBlockState());
		return template.build();
	}

	/** A paired waystone with a luminous lintel between its marker pillars. */
	private static byte[] buildTwinWaystoneNbt(Palette palette) {
		TemplateBuilder template = new TemplateBuilder(9, 8, 7);

		for (int x = 1; x <= 7; x++) {
			for (int z = 1; z <= 5; z++) {
				if (Math.abs(x - 4) + Math.abs(z - 3) <= 5) {
					template.place(x, 0, z, palette.floor(x, 0, z));
				}
			}
		}

		for (int x : new int[] {3, 5}) {
			for (int y = 1; y <= 5; y++) {
				template.place(x, y, 3, y == 3 ? palette.chiseled() : palette.polished());
			}
			for (int z : new int[] {2, 4}) {
				template.place(x, 2, z, palette.bricks());
				template.place(x, 3, z, palette.chiseled());
			}
		}
		for (int x = 3; x <= 5; x++) {
			if (x == 4) {
				template.place(x, 6, 3, Blocks.GLOWSTONE.defaultBlockState());
			} else {
				template.place(x, 6, 3, palette.bricks());
			}
		}
		template.place(4, 7, 3, Blocks.AMETHYST_BLOCK.defaultBlockState());
		return template.build();
	}

	/** A dry, partially collapsed well whose basin conceals a small cache. */
	private static byte[] buildDryWellNbt(Palette palette) {
		TemplateBuilder template = new TemplateBuilder(7, 6, 7);

		for (int x = 0; x < 7; x++) {
			for (int z = 0; z < 7; z++) {
				boolean border = x == 0 || x == 6 || z == 0 || z == 6;
				boolean center = x == 3 && z == 3;
				if (!center) {
					template.place(x, 0, z, border ? palette.foundation(x, 0, z) : palette.floor(x, 0, z));
				}
			}
		}
		template.placeChest(3, 0, 3, "minecraft:chests/abandoned_mineshaft");

		for (int x = 1; x <= 5; x++) {
			for (int z = 1; z <= 5; z++) {
				boolean rim = x == 1 || x == 5 || z == 1 || z == 5;
				boolean collapsed = (x >= 4 && z == 1) || (x == 5 && z <= 3);
				if (rim && !collapsed) {
					template.place(x, 1, z, palette.weathered(x, 1, z));
				}
			}
		}
		for (int[] support : new int[][] {{1, 1}, {1, 5}, {5, 5}}) {
			template.pillarIfEmpty(support[0], support[1], 2, 4, palette.polished());
			template.placeIfEmpty(support[0], 5, support[1], palette.chiseled());
		}
		for (int x = 1; x <= 4; x++) {
			template.placeIfEmpty(x, 5, 5, palette.bricks());
		}
		return template.build();
	}

	/** A damaged stone circle with missing uprights and a fractured central dais. */
	private static byte[] buildBrokenStoneCircleNbt(Palette palette) {
		TemplateBuilder template = new TemplateBuilder(13, 7, 13);
		int center = 6;

		for (int x = 1; x <= 11; x++) {
			for (int z = 1; z <= 11; z++) {
				int dx = x - center;
				int dz = z - center;
				int distanceSquared = dx * dx + dz * dz;
				if (distanceSquared >= 22 && distanceSquared <= 32 && (x + z) % 3 != 0) {
					template.place(x, 0, z, palette.foundation(x, 0, z));
				}
			}
		}

		int[][] monoliths = {
				{6, 1, 4}, {10, 3, 5}, {11, 7, 3}, {8, 11, 5}, {2, 9, 4}, {1, 5, 2}
		};
		for (int[] monolith : monoliths) {
			for (int y = 1; y <= monolith[2]; y++) {
				template.place(monolith[0], y, monolith[1], y == monolith[2]
						? palette.chiseled()
						: palette.weathered(monolith[0], y, monolith[1]));
			}
		}

		for (int x = 4; x <= 8; x++) {
			for (int z = 4; z <= 8; z++) {
				if (Math.abs(x - center) + Math.abs(z - center) <= 3 && (x + z) % 4 != 0) {
					template.place(x, 0, z, palette.tiles());
				}
			}
		}
		template.place(6, 1, 6, palette.chiseled());
		template.place(7, 1, 6, Blocks.AMETHYST_BLOCK.defaultBlockState());
		return template.build();
	}

	/** A compact stepped obelisk used as a directional or territorial marker. */
	private static byte[] buildObeliskNbt(Palette palette) {
		TemplateBuilder template = new TemplateBuilder(7, 12, 7);
		int center = 3;

		for (int x = 0; x < 7; x++) {
			for (int z = 0; z < 7; z++) {
				int distance = Math.abs(x - center) + Math.abs(z - center);
				if (distance <= 4) {
					template.place(x, 0, z, palette.foundation(x, 0, z));
				}
				if (distance <= 2) {
					template.place(x, 1, z, palette.polished());
				}
			}
		}

		for (int y = 2; y <= 9; y++) {
			int radius = y <= 3 ? 1 : 0;
			for (int x = center - radius; x <= center + radius; x++) {
				for (int z = center - radius; z <= center + radius; z++) {
					if (radius == 0 || x == center - radius || x == center + radius
							|| z == center - radius || z == center + radius) {
						template.place(x, y, z, y == 5 ? palette.chiseled() : palette.wall(x, y, z));
					}
				}
			}
		}
		template.place(center, 10, center, palette.chiseled());
		template.place(center, 11, center, Blocks.AMETHYST_BLOCK.defaultBlockState());
		return template.build();
	}

	/** A small roadside altar with a processional path and luminous offering niche. */
	private static byte[] buildRoadsideAltarNbt(Palette palette) {
		TemplateBuilder template = new TemplateBuilder(9, 7, 7);

		for (int x = 0; x < 9; x++) {
			for (int z = 0; z < 7; z++) {
				boolean path = z == 3;
				boolean court = x >= 4 && x <= 8 && z >= 1 && z <= 5;
				if (path || court) {
					template.place(x, 0, z, path ? palette.tiles() : palette.floor(x, 0, z));
				}
			}
		}

		for (int y = 1; y <= 5; y++) {
			for (int z = 1; z <= 5; z++) {
				boolean niche = z >= 2 && z <= 4 && y <= 3;
				if (!niche) {
					template.place(8, y, z, palette.wall(8, y, z));
				}
			}
		}
		for (int z = 2; z <= 4; z++) {
			template.place(6, 1, z, palette.polished());
		}
		template.place(7, 2, 3, palette.chiseled());
		template.place(8, 3, 3, Blocks.GLOWSTONE.defaultBlockState());
		template.place(8, 6, 3, Blocks.AMETHYST_BLOCK.defaultBlockState());
		return template.build();
	}

	/** A shattered monumental column lying beside its surviving plinth. */
	private static byte[] buildFallenColumnNbt(Palette palette) {
		TemplateBuilder template = new TemplateBuilder(13, 5, 7);

		for (int x = 0; x < 13; x++) {
			for (int z = 1; z <= 5; z++) {
				if ((x <= 3 || x >= 5) && (x + z) % 3 != 0) {
					template.place(x, 0, z, palette.foundation(x, 0, z));
				}
			}
		}

		for (int x = 3; x <= 10; x++) {
			template.place(x, 1, 3, x == 6 ? palette.chiseled() : palette.polished());
			if (x <= 8) {
				template.place(x, 2, 3, palette.weathered(x, 2, 3));
			}
		}
		for (int y = 1; y <= 3; y++) {
			for (int z = 2; z <= 4; z++) {
				template.placeIfEmpty(1, y, z, y == 2 ? palette.chiseled() : palette.bricks());
			}
		}
		template.place(1, 4, 3, Blocks.AMETHYST_BLOCK.defaultBlockState());
		return template.build();
	}

	/** A heavily damaged arch whose surviving half frames a rubble-strewn path. */
	private static byte[] buildCollapsedArchNbt(Palette palette) {
		TemplateBuilder template = new TemplateBuilder(11, 7, 7);

		for (int x = 0; x < 11; x++) {
			for (int z = 1; z <= 5; z++) {
				if (z == 3 || x <= 3 || x >= 7) {
					template.place(x, 0, z, z == 3 ? palette.tiles() : palette.foundation(x, 0, z));
				}
			}
		}

		for (int y = 1; y <= 5; y++) {
			for (int z = 2; z <= 4; z++) {
				template.place(2, y, z, palette.wall(2, y, z));
				if (y <= 3) {
					template.place(8, y, z, palette.weathered(8, y, z));
				}
			}
		}
		for (int z = 2; z <= 4; z++) {
			template.place(3, 6, z, palette.bricks());
			template.place(4, 6, z, z == 3 ? palette.chiseled() : palette.bricks());
		}
		for (int[] rubble : new int[][] {{6, 1}, {7, 2}, {8, 5}, {9, 4}, {5, 5}}) {
			template.place(rubble[0], 1, rubble[1], palette.weathered(rubble[0], 1, rubble[1]));
		}
		return template.build();
	}

	/** A long ceremonial gateway composed of two adjacent arches. */
	private static byte[] buildTwinArchNbt(Palette palette) {
		TemplateBuilder template = new TemplateBuilder(15, 9, 5);

		for (int x = 0; x < 15; x++) {
			for (int z = 0; z < 5; z++) {
				if (z == 2 || x <= 2 || (x >= 6 && x <= 8) || x >= 12) {
					template.place(x, 0, z, z == 2 ? palette.tiles() : palette.foundation(x, 0, z));
				}
			}
		}

		for (int x : new int[] {2, 7, 12}) {
			for (int z = 1; z <= 3; z++) {
				for (int y = 1; y <= 6; y++) {
					template.place(x, y, z, y == 4 ? palette.chiseled() : palette.wall(x, y, z));
				}
			}
		}
		for (int spanStart : new int[] {2, 7}) {
			for (int z = 1; z <= 3; z++) {
				template.place(spanStart + 1, 7, z, palette.bricks());
				template.place(spanStart + 4, 7, z, palette.bricks());
				template.place(spanStart + 2, 8, z, palette.polished());
				template.place(spanStart + 3, 8, z, palette.polished());
			}
		}
		return template.build();
	}

	/** An open-air shrine enclosed by partial columns rather than solid walls. */
	private static byte[] buildOpenAirShrineNbt(Palette palette) {
		TemplateBuilder template = new TemplateBuilder(13, 8, 11);

		for (int x = 0; x < 13; x++) {
			for (int z = 0; z < 11; z++) {
				boolean border = x == 0 || x == 12 || z == 0 || z == 10;
				template.place(x, 0, z, border ? palette.foundation(x, 0, z) : palette.floor(x, 0, z));
			}
		}

		for (int[] pillar : new int[][] {
				{1, 1}, {4, 1}, {8, 1}, {11, 1},
				{1, 9}, {4, 9}, {8, 9}, {11, 9},
				{1, 4}, {1, 6}, {11, 4}, {11, 6}
		}) {
			int height = (pillar[0] + pillar[1]) % 3 == 0 ? 5 : 6;
			template.pillar(pillar[0], pillar[1], 1, height, palette.polished());
			template.place(pillar[0], height + 1, pillar[1], palette.chiseled());
		}
		for (int x = 3; x <= 9; x++) {
			for (int z = 6; z <= 8; z++) {
				template.place(x, 1, z, palette.polished());
			}
		}
		template.place(6, 2, 7, Blocks.AMETHYST_BLOCK.defaultBlockState());
		template.place(6, 3, 7, Blocks.GLOWSTONE.defaultBlockState());
		template.placeChest(10, 1, 5, "minecraft:chests/stronghold_corridor");
		return template.build();
	}

	/** A pillared mausoleum with a raised roofline and central sarcophagus. */
	private static byte[] buildPillaredTombNbt(Palette palette) {
		TemplateBuilder template = new TemplateBuilder(13, 9, 13);

		for (int x = 0; x < 13; x++) {
			for (int z = 0; z < 13; z++) {
				boolean clippedCorner = (x <= 1 || x >= 11) && (z <= 1 || z >= 11);
				if (!clippedCorner) {
					template.place(x, 0, z, palette.foundation(x, 0, z));
				}
			}
		}

		for (int y = 1; y <= 5; y++) {
			for (int x = 2; x <= 10; x++) {
				for (int z = 2; z <= 10; z++) {
					boolean wall = x == 2 || x == 10 || z == 2 || z == 10;
					boolean doorway = z == 2 && x >= 5 && x <= 7 && y <= 3;
					boolean window = y == 3 && ((x == 2 || x == 10) && z == 6);
					if (wall && !doorway && !window) {
						template.place(x, y, z, palette.wall(x, y, z));
					}
				}
			}
		}
		for (int[] pillar : new int[][] {{1, 3}, {1, 9}, {11, 3}, {11, 9}}) {
			template.pillar(pillar[0], pillar[1], 1, 6, palette.polished());
			template.place(pillar[0], 7, pillar[1], palette.chiseled());
		}
		for (int x = 2; x <= 10; x++) {
			for (int z = 2; z <= 10; z++) {
				if (x == 2 || x == 10 || z == 2 || z == 10) {
					template.placeIfEmpty(x, 6, z, palette.bricks());
				}
			}
		}
		for (int x = 4; x <= 8; x++) {
			for (int z = 5; z <= 8; z++) {
				if (x != 6 || z != 6) {
					template.place(x, 1, z, palette.polished());
				}
			}
		}
		template.place(6, 2, 7, palette.chiseled());
		template.placeChest(6, 1, 6, "minecraft:chests/desert_pyramid");
		template.place(6, 8, 6, Blocks.AMETHYST_BLOCK.defaultBlockState());
		return template.build();
	}

	/** A fractured aqueduct with a dry channel and one collapsed span. */
	private static byte[] buildBrokenAqueductNbt(Palette palette) {
		TemplateBuilder template = new TemplateBuilder(19, 10, 5);

		for (int x : new int[] {0, 6, 12, 18}) {
			for (int z = 0; z < 5; z++) {
				for (int y = 0; y <= (x == 12 ? 4 : 7); y++) {
					template.place(x, y, z, y == 4 ? palette.chiseled() : palette.wall(x, y, z));
				}
			}
		}
		for (int spanStart : new int[] {0, 6}) {
			for (int z = 0; z < 5; z++) {
				template.place(spanStart + 1, 7, z, palette.bricks());
				template.place(spanStart + 5, 7, z, palette.bricks());
				template.place(spanStart + 2, 8, z, palette.bricks());
				template.place(spanStart + 4, 8, z, palette.bricks());
				template.place(spanStart + 3, 8, z, palette.chiseled());
			}
		}
		for (int x = 0; x <= 11; x++) {
			for (int z = 0; z < 5; z++) {
				template.placeIfEmpty(x, 9, z, z == 0 || z == 4 ? palette.bricks() : palette.tiles());
			}
		}
		for (int[] rubble : new int[][] {{13, 1}, {14, 2}, {15, 3}, {16, 1}, {17, 4}}) {
			template.place(rubble[0], 0, rubble[1], palette.foundation(rubble[0], 0, rubble[1]));
			template.place(rubble[0], 1, rubble[1], palette.weathered(rubble[0], 1, rubble[1]));
		}
		return template.build();
	}

	/** A compact ruined dwelling with a hearth, partial roof, and cellar cache. */
	private static byte[] buildRuinedHouseNbt(Palette palette) {
		TemplateBuilder template = new TemplateBuilder(13, 9, 11);

		for (int x = 0; x < 13; x++) {
			for (int z = 0; z < 11; z++) {
				template.place(x, 0, z, x == 0 || x == 12 || z == 0 || z == 10
						? palette.foundation(x, 0, z)
						: palette.floor(x, 0, z));
			}
		}
		for (int y = 1; y <= 5; y++) {
			for (int x = 0; x < 13; x++) {
				boolean doorway = zDoorway(x, y, 5, 7, 3);
				boolean window = y == 3 && (x == 2 || x == 10);
				if (!doorway && !window) {
					template.place(x, y, 0, palette.wall(x, y, 0));
				}
				if (!(y >= 4 && x >= 8) && !window) {
					template.place(x, y, 10, palette.wall(x, y, 10));
				}
			}
			for (int z = 1; z < 10; z++) {
				boolean sideWindow = y == 3 && (z == 3 || z == 7);
				if (!sideWindow && !(y >= 5 && z <= 3)) {
					template.place(0, y, z, palette.wall(0, y, z));
				}
				if (!sideWindow && !(y >= 4 && z >= 7)) {
					template.place(12, y, z, palette.wall(12, y, z));
				}
			}
		}
		for (int[] pillar : new int[][] {{1, 1}, {11, 1}, {1, 9}, {11, 9}}) {
			template.pillarIfEmpty(pillar[0], pillar[1], 1, 6, palette.polished());
		}
		for (int x = 1; x <= 7; x++) {
			for (int z = 1; z <= 9; z++) {
				if (x == 1 || x == 7 || z == 1 || z == 9) {
					template.placeIfEmpty(x, 7, z, palette.tiles());
				}
			}
		}
		for (int x = 2; x <= 4; x++) {
			for (int z = 6; z <= 8; z++) {
				template.place(x, 1, z, palette.polished());
			}
		}
		template.place(3, 2, 7, Blocks.GLOWSTONE.defaultBlockState());
		template.placeChest(10, 1, 8, "minecraft:chests/village/village_mason");
		return template.build();
	}

	/** A larger residential ruin arranged around a paved central courtyard. */
	private static byte[] buildCourtyardHouseNbt(Palette palette) {
		TemplateBuilder template = new TemplateBuilder(15, 8, 15);

		for (int x = 0; x < 15; x++) {
			for (int z = 0; z < 15; z++) {
				boolean courtyard = x >= 5 && x <= 9 && z >= 5 && z <= 9;
				boolean border = x == 0 || x == 14 || z == 0 || z == 14;
				template.place(x, 0, z, courtyard
						? palette.tiles()
						: (border ? palette.foundation(x, 0, z) : palette.floor(x, 0, z)));
			}
		}
		for (int y = 1; y <= 5; y++) {
			for (int x = 0; x < 15; x++) {
				boolean entrance = zDoorway(x, y, 6, 8, 3);
				if (!entrance && !(y >= 4 && x <= 3)) {
					template.place(x, y, 0, palette.wall(x, y, 0));
				}
				if (!(y >= 5 && x >= 10)) {
					template.place(x, y, 14, palette.wall(x, y, 14));
				}
			}
			for (int z = 1; z < 14; z++) {
				if (!(y >= 4 && z >= 9)) {
					template.place(0, y, z, palette.wall(0, y, z));
				}
				if (!(y >= 5 && z <= 4)) {
					template.place(14, y, z, palette.wall(14, y, z));
				}
			}
		}
		for (int[] pillar : new int[][] {{4, 4}, {10, 4}, {4, 10}, {10, 10}}) {
			template.pillar(pillar[0], pillar[1], 1, 6, palette.polished());
			template.place(pillar[0], 7, pillar[1], palette.chiseled());
		}
		for (int x = 5; x <= 9; x++) {
			template.place(x, 1, 5, palette.bricks());
			template.place(x, 1, 9, palette.bricks());
		}
		for (int z = 6; z <= 8; z++) {
			template.place(5, 1, z, palette.bricks());
			template.place(9, 1, z, palette.bricks());
		}
		template.place(7, 1, 7, Blocks.WATER.defaultBlockState());
		template.placeChest(12, 1, 12, "minecraft:chests/village/village_temple");
		return template.build();
	}

	/** A long civic colonnade with a raised central processional walk. */
	private static byte[] buildColonnadeNbt(Palette palette) {
		TemplateBuilder template = new TemplateBuilder(17, 9, 9);

		for (int x = 0; x < 17; x++) {
			for (int z = 0; z < 9; z++) {
				boolean walkway = z >= 3 && z <= 5;
				if (walkway || x % 4 == 0) {
					template.place(x, 0, z, walkway ? palette.tiles() : palette.foundation(x, 0, z));
				}
			}
		}
		for (int x : new int[] {0, 4, 8, 12, 16}) {
			for (int z : new int[] {1, 7}) {
				template.pillar(x, z, 1, 6, palette.polished());
				template.place(x, 7, z, palette.chiseled());
			}
		}
		for (int x = 0; x < 17; x++) {
			template.placeIfEmpty(x, 8, 1, x % 4 == 0 ? palette.chiseled() : palette.bricks());
			template.placeIfEmpty(x, 8, 7, x % 4 == 0 ? palette.chiseled() : palette.bricks());
		}
		template.place(8, 1, 4, Blocks.AMETHYST_BLOCK.defaultBlockState());
		return template.build();
	}

	/** A freestanding ruined gatehouse wall with side towers and broken crenellations. */
	private static byte[] buildGateRuinNbt(Palette palette) {
		TemplateBuilder template = new TemplateBuilder(15, 10, 7);

		for (int x = 0; x < 15; x++) {
			for (int z = 0; z < 7; z++) {
				if (z == 3 || x <= 3 || x >= 11) {
					template.place(x, 0, z, z == 3 ? palette.tiles() : palette.foundation(x, 0, z));
				}
			}
		}
		for (int y = 1; y <= 7; y++) {
			for (int z = 1; z <= 5; z++) {
				boolean opening = z >= 2 && z <= 4 && y <= 5;
				if (!opening) {
					template.place(7, y, z, palette.wall(7, y, z));
				}
			}
		}
		for (int x : new int[] {2, 12}) {
			for (int z = 1; z <= 5; z++) {
				for (int y = 1; y <= (x == 2 ? 8 : 6); y++) {
					template.place(x, y, z, y == 4 ? palette.chiseled() : palette.wall(x, y, z));
				}
			}
		}
		for (int z = 1; z <= 5; z++) {
			template.place(6, 7, z, palette.bricks());
			template.place(8, 7, z, palette.bricks());
		}
		template.place(7, 8, 2, palette.bricks());
		template.place(7, 8, 3, palette.chiseled());
		template.place(7, 8, 4, palette.bricks());
		template.place(7, 9, 3, Blocks.AMETHYST_BLOCK.defaultBlockState());
		return template.build();
	}

	/** A stepped ritual court whose raised perimeter makes the center appear sunken. */
	private static byte[] buildSunkenCourtNbt(Palette palette) {
		TemplateBuilder template = new TemplateBuilder(15, 7, 15);
		int center = 7;

		for (int x = 0; x < 15; x++) {
			for (int z = 0; z < 15; z++) {
				int ring = Math.max(Math.abs(x - center), Math.abs(z - center));
				if (ring <= 7) {
					template.place(x, 0, z, ring >= 6 ? palette.foundation(x, 0, z) : palette.floor(x, 0, z));
				}
				if (ring >= 5) {
					template.place(x, 1, z, palette.bricks());
				}
				if (ring == 7) {
					template.place(x, 2, z, palette.polished());
				}
			}
		}
		for (int[] stair : new int[][] {
				{7, 0, 3}, {7, 1, 2}, {7, 2, 1},
				{7, 12, 1}, {7, 13, 2}, {7, 14, 3},
				{0, 7, 3}, {1, 7, 2}, {2, 7, 1},
				{12, 7, 1}, {13, 7, 2}, {14, 7, 3}
		}) {
			template.placeIfEmpty(stair[0], stair[2], stair[1], palette.tiles());
		}
		for (int x = 5; x <= 9; x++) {
			for (int z = 5; z <= 9; z++) {
				if (x == 5 || x == 9 || z == 5 || z == 9) {
					template.place(x, 1, z, palette.polished());
				}
			}
		}
		template.place(7, 1, 7, Blocks.WATER.defaultBlockState());
		template.place(7, 2, 7, Blocks.AMETHYST_BLOCK.defaultBlockState());
		return template.build();
	}

	/** A shortened, partially collapsed watchtower with an exposed upper chamber. */
	private static byte[] buildCollapsedWatchtowerNbt(Palette palette) {
		TemplateBuilder template = new TemplateBuilder(13, 11, 13);

		for (int x = 0; x < 13; x++) {
			for (int z = 0; z < 13; z++) {
				boolean border = x == 0 || x == 12 || z == 0 || z == 12;
				boolean floor = x >= 3 && x <= 9 && z >= 3 && z <= 9;
				if (border || floor) {
					template.place(x, 0, z, border ? palette.foundation(x, 0, z) : palette.floor(x, 0, z));
				}
			}
		}
		for (int y = 1; y <= 8; y++) {
			for (int x = 3; x <= 9; x++) {
				for (int z = 3; z <= 9; z++) {
					boolean wall = x == 3 || x == 9 || z == 3 || z == 9;
					boolean doorway = z == 3 && x >= 5 && x <= 7 && y <= 3;
					boolean broken = (y >= 6 && x == 9 && z >= 6) || (y >= 7 && z == 9 && x <= 5);
					if (wall && !doorway && !broken) {
						template.place(x, y, z, palette.wall(x, y, z));
					}
				}
			}
		}
		for (int x = 4; x <= 8; x++) {
			for (int z = 4; z <= 8; z++) {
				template.placeIfEmpty(x, 5, z, palette.tiles());
			}
		}
		for (int[] rubble : new int[][] {{9, 10}, {10, 9}, {8, 11}, {11, 8}, {10, 6}}) {
			template.place(rubble[0], 1, rubble[1], palette.weathered(rubble[0], 1, rubble[1]));
		}
		template.placeChest(6, 1, 8, "minecraft:chests/abandoned_mineshaft");
		template.place(4, 9, 4, Blocks.AMETHYST_BLOCK.defaultBlockState());
		return template.build();
	}

	/** A beacon spire whose summit splits into four illuminated prongs. */
	private static byte[] buildSplitCrownSpireNbt(Palette palette) {
		TemplateBuilder template = new TemplateBuilder(13, 19, 13);
		int center = 6;

		for (int x = 0; x < 13; x++) {
			for (int z = 0; z < 13; z++) {
				int distance = Math.abs(x - center) + Math.abs(z - center);
				if (distance <= 9) {
					template.place(x, 0, z, palette.foundation(x, 0, z));
				}
				if (distance <= 6) {
					template.placeIfEmpty(x, 1, z, palette.floor(x, 1, z));
				}
			}
		}
		for (int y = 2; y <= 13; y++) {
			int radius = y <= 5 ? 2 : (y <= 9 ? 1 : 0);
			for (int x = center - radius; x <= center + radius; x++) {
				for (int z = center - radius; z <= center + radius; z++) {
					boolean edge = radius == 0 || x == center - radius || x == center + radius
							|| z == center - radius || z == center + radius;
					if (edge) {
						template.place(x, y, z, y % 4 == 1 ? palette.chiseled() : palette.wall(x, y, z));
					}
				}
			}
		}
		for (int[] offset : new int[][] {{-2, 0}, {2, 0}, {0, -2}, {0, 2}}) {
			int x = center + offset[0];
			int z = center + offset[1];
			for (int y = 13; y <= 17; y++) {
				template.place(x, y, z, y == 15 ? palette.chiseled() : palette.polished());
			}
			template.place(x, 18, z, Blocks.AMETHYST_BLOCK.defaultBlockState());
		}
		template.place(center, 14, center, Blocks.GLOWSTONE.defaultBlockState());
		template.placeChest(center, 2, center, "minecraft:chests/end_city_treasure");
		return template.build();
	}

	/** A ruined semicircular amphitheater with tiered seating and a ritual stage. */
	private static byte[] buildAmphitheaterNbt(Palette palette) {
		TemplateBuilder template = new TemplateBuilder(21, 9, 21);
		int centerX = 10;
		int centerZ = 15;

		for (int x = 0; x < 21; x++) {
			for (int z = 0; z < 21; z++) {
				int dx = x - centerX;
				int dz = z - centerZ;
				int distanceSquared = dx * dx + dz * dz;
				boolean semicircle = z <= centerZ && distanceSquared <= 196;
				if (semicircle) {
					template.place(x, 0, z, palette.foundation(x, 0, z));
				}
				for (int tier = 0; tier < 4; tier++) {
					int outer = 13 - tier * 2;
					int inner = outer - 1;
					if (z <= centerZ && distanceSquared <= outer * outer && distanceSquared >= inner * inner) {
						template.placeIfEmpty(x, tier + 1, z, tier % 2 == 0 ? palette.tiles() : palette.polished());
					}
				}
			}
		}
		for (int x = 5; x <= 15; x++) {
			for (int z = 14; z <= 18; z++) {
				template.placeIfEmpty(x, 1, z, palette.tiles());
			}
		}
		for (int[] column : new int[][] {{4, 17}, {7, 19}, {13, 19}, {16, 17}}) {
			template.placeIfEmpty(column[0], 0, column[1], palette.foundation(column[0], 0, column[1]));
			template.pillar(column[0], column[1], 1, 6, palette.polished());
			template.place(column[0], 7, column[1], palette.chiseled());
		}
		template.place(10, 2, 17, Blocks.AMETHYST_BLOCK.defaultBlockState());
		template.place(10, 3, 17, Blocks.GLOWSTONE.defaultBlockState());
		template.placeChest(3, 1, 15, "minecraft:chests/ancient_city");
		return template.build();
	}

	/** A broad ruined keep with corner towers, courtyard, hall, and guarded treasury. */
	private static byte[] buildRuinedKeepNbt(Palette palette) {
		TemplateBuilder template = new TemplateBuilder(21, 15, 21);

		for (int x = 0; x < 21; x++) {
			for (int z = 0; z < 21; z++) {
				boolean outer = x == 0 || x == 20 || z == 0 || z == 20;
				boolean tower = (x <= 4 || x >= 16) && (z <= 4 || z >= 16);
				boolean hall = x >= 6 && x <= 14 && z >= 11 && z <= 18;
				if (outer || tower || hall) {
					template.place(x, 0, z, outer || tower
							? palette.foundation(x, 0, z)
							: palette.floor(x, 0, z));
				}
			}
		}
		for (int y = 1; y <= 8; y++) {
			for (int x = 0; x < 21; x++) {
				boolean gate = zDoorway(x, y, 8, 12, 5);
				boolean brokenNorth = y >= 7 && x <= 5;
				if (!gate && !brokenNorth) {
					template.place(x, y, 0, palette.wall(x, y, 0));
				}
				if (!(y >= 6 && x >= 15)) {
					template.place(x, y, 20, palette.wall(x, y, 20));
				}
			}
			for (int z = 1; z < 20; z++) {
				if (!(y >= 7 && z >= 14)) {
					template.place(0, y, z, palette.wall(0, y, z));
				}
				if (!(y >= 6 && z <= 6)) {
					template.place(20, y, z, palette.wall(20, y, z));
				}
			}
		}
		for (int[] tower : new int[][] {{2, 2}, {18, 2}, {2, 18}, {18, 18}}) {
			for (int y = 1; y <= 11; y++) {
				for (int x = tower[0] - 2; x <= tower[0] + 2; x++) {
					for (int z = tower[1] - 2; z <= tower[1] + 2; z++) {
						boolean wall = x == tower[0] - 2 || x == tower[0] + 2
								|| z == tower[1] - 2 || z == tower[1] + 2;
						boolean broken = tower[0] == 18 && tower[1] == 18 && y >= 9 && x >= 18;
						if (wall && !broken) {
							template.placeIfEmpty(x, y, z, y == 6 ? palette.chiseled() : palette.wall(x, y, z));
						}
					}
				}
			}
		}
		for (int y = 1; y <= 6; y++) {
			for (int x = 6; x <= 14; x++) {
				boolean entrance = zDoorway(x, y, 9, 11, 3);
				if (!entrance) {
					template.place(x, y, 11, palette.wall(x, y, 11));
				}
				if (!(y >= 5 && x <= 8)) {
					template.place(x, y, 18, palette.wall(x, y, 18));
				}
			}
			for (int z = 12; z < 18; z++) {
				template.place(6, y, z, palette.wall(6, y, z));
				if (!(y >= 5 && z >= 16)) {
					template.place(14, y, z, palette.wall(14, y, z));
				}
			}
		}
		for (int x = 7; x <= 13; x++) {
			for (int z = 12; z <= 17; z++) {
				template.placeIfEmpty(x, 7, z, palette.tiles());
			}
		}
		for (int x = 8; x <= 12; x++) {
			for (int z = 15; z <= 17; z++) {
				if (x != 10 || z != 15) {
					template.place(x, 1, z, palette.polished());
				}
			}
		}
		template.place(10, 2, 16, Blocks.AMETHYST_BLOCK.defaultBlockState());
		template.place(10, 3, 16, Blocks.GLOWSTONE.defaultBlockState());
		template.placeChest(10, 1, 15, "minecraft:chests/end_city_treasure");
		return template.build();
	}

	private static boolean zDoorway(int x, int y, int minX, int maxX, int maxY) {
		return x >= minX && x <= maxX && y <= maxY;
	}

	private static CompoundTag chest(String lootTable) {
		CompoundTag tag = new CompoundTag();
		tag.putString("id", "minecraft:chest");
		tag.putString("LootTable", lootTable);
		return tag;
	}

	private enum PlacementGroup {
		MINOR("minor_landmarks", 18, 8),
		MEDIUM("landmarks", 34, 14),
		MAJOR("major_landmarks", 52, 24);

		private final String path;
		private final int spacing;
		private final int separation;

		PlacementGroup(String path, int spacing, int separation) {
			this.path = path;
			this.spacing = spacing;
			this.separation = separation;
		}

		private String path() {
			return path;
		}

		private int spacing() {
			return spacing;
		}

		private int separation() {
			return separation;
		}
	}

	private enum TerrainAdaptation {
		BEARD_THIN("beard_thin"),
		BEARD_BOX("beard_box");

		private final String serializedName;

		TerrainAdaptation(String serializedName) {
			this.serializedName = serializedName;
		}

		private String serializedName() {
			return serializedName;
		}
	}

	private record StructureDefinition(
			String name,
			String folder,
			PlacementGroup group,
			int weight,
			int maxDistance,
			TerrainAdaptation terrainAdaptation,
			List<StructureVariant> variants
	) {
		private StructureDefinition {
			Objects.requireNonNull(name, "name");
			Objects.requireNonNull(folder, "folder");
			Objects.requireNonNull(group, "group");
			Objects.requireNonNull(terrainAdaptation, "terrainAdaptation");
			variants = List.copyOf(Objects.requireNonNull(variants, "variants"));

			if (name.isBlank()) {
				throw new IllegalArgumentException("Structure name cannot be blank");
			}
			if (folder.isBlank()) {
				throw new IllegalArgumentException("Structure folder cannot be blank");
			}
			if (weight < 1) {
				throw new IllegalArgumentException("weight must be positive");
			}
			if (maxDistance < 1 || maxDistance > 128) {
				throw new IllegalArgumentException("maxDistance must be between 1 and 128");
			}
			if (variants.isEmpty()) {
				throw new IllegalArgumentException("A structure must define at least one template variant");
			}
			if (variants.stream().map(StructureVariant::suffix).distinct().count() != variants.size()) {
				throw new IllegalArgumentException("Structure variants must use unique suffixes: " + name);
			}
		}
	}

	private record StructureVariant(
			String suffix,
			int weight,
			Function<Palette, byte[]> factory
	) {
		private StructureVariant {
			Objects.requireNonNull(suffix, "suffix");
			Objects.requireNonNull(factory, "factory");

			if (!suffix.isEmpty() && !suffix.matches("[a-z0-9_/-]+")) {
				throw new IllegalArgumentException("Invalid structure variant suffix: " + suffix);
			}
			if (weight < 1) {
				throw new IllegalArgumentException("Variant weight must be positive");
			}
		}

		private String templateName(String dimensionPath) {
			return suffix.isEmpty() ? dimensionPath : dimensionPath + "_" + suffix;
		}
	}

	private record TemplatePoolEntry(String location, int weight) {
		private TemplatePoolEntry {
			Objects.requireNonNull(location, "location");
			if (location.isBlank()) {
				throw new IllegalArgumentException("Template location cannot be blank");
			}
			if (weight < 1) {
				throw new IllegalArgumentException("Template pool weight must be positive");
			}
		}
	}

	private record Palette(
			CompoundTag stone,
			CompoundTag bricks,
			CompoundTag polished,
			CompoundTag chiseled,
			CompoundTag tiles
	) {
		private static Palette create(int material) {
			return new Palette(
					materialBlock(MaterialShape.STONE, material),
					materialBlock(MaterialShape.STONE_BRICKS, material),
					materialBlock(MaterialShape.POLISHED_STONE, material),
					materialBlock(MaterialShape.CHISELED_STONE, material),
					materialBlock(MaterialShape.STONE_TILES, material)
			);
		}

		private CompoundTag foundation(int x, int y, int z) {
			int value = pattern(x, y, z, 11);
			return value == 0 ? bricks : (value <= 2 ? polished : stone);
		}

		private CompoundTag floor(int x, int y, int z) {
			int value = pattern(x, y, z, 13);
			return value == 0 ? chiseled : (value <= 3 ? polished : tiles);
		}

		private CompoundTag wall(int x, int y, int z) {
			int value = pattern(x, y, z, 17);
			return value == 0 ? chiseled : (value <= 3 ? stone : bricks);
		}

		private CompoundTag weathered(int x, int y, int z) {
			int value = pattern(x, y, z, 9);
			return value == 0 ? chiseled : (value <= 2 ? stone : bricks);
		}

		private static int pattern(int x, int y, int z, int modulus) {
			int hash = x * 73_856_093 ^ y * 19_349_663 ^ z * 83_492_791;
			hash ^= hash >>> 16;
			return Math.floorMod(hash, modulus);
		}

		/**
		 * Raw palette NBT ({@code Name} only) instead of a live BlockState - the
		 * per-material blocks aren't registered yet when templates are baked (they get
		 * registered at world load by the RRE loader).
		 */
		private static CompoundTag materialBlock(MaterialShape shape, int material) {
			CompoundTag tag = new CompoundTag();
			tag.putString("Name",
					net.vampirestudios.geogenesis_dimensions.material.MaterialAllocator.shapeBlockId(shape, material).toString());
			return tag;
		}
	}

	/**
	 * Checked builder for structure-template block lists.
	 *
	 * <p>{@link #place(int, int, int, BlockState)} rejects accidental duplicates, while
	 * {@link #placeIfEmpty(int, int, int, BlockState)} is used deliberately where layered
	 * architectural helpers may meet.</p>
	 */
	private static final class TemplateBuilder {

		private final int width;
		private final int height;
		private final int depth;
		private final Map<Position, StructureNbtWriter.PlacedBlock> blocks = new LinkedHashMap<>();

		private TemplateBuilder(int width, int height, int depth) {
			if (width < 1 || height < 1 || depth < 1) {
				throw new IllegalArgumentException("Template dimensions must be positive");
			}

			this.width = width;
			this.height = height;
			this.depth = depth;
		}

		private void place(int x, int y, int z, CompoundTag stateTag) {
			place(x, y, z, stateTag, null);
		}

		private void place(int x, int y, int z, BlockState state) {
			place(x, y, z, StructureNbtWriter.stateTag(state), null);
		}

		private void placeIfEmpty(int x, int y, int z, CompoundTag stateTag) {
			Objects.requireNonNull(stateTag, "stateTag");
			checkBounds(x, y, z);
			Position position = new Position(x, y, z);
			blocks.putIfAbsent(position, new StructureNbtWriter.PlacedBlock(x, y, z, stateTag, null));
		}

		private void placeIfEmpty(int x, int y, int z, BlockState state) {
			placeIfEmpty(x, y, z, StructureNbtWriter.stateTag(state));
		}

		private void pillar(int x, int z, int minY, int maxY, CompoundTag stateTag) {
			if (maxY < minY) {
				throw new IllegalArgumentException("maxY cannot be smaller than minY");
			}
			for (int y = minY; y <= maxY; y++) {
				place(x, y, z, stateTag);
			}
		}

		private void pillarIfEmpty(int x, int z, int minY, int maxY, CompoundTag stateTag) {
			if (maxY < minY) {
				throw new IllegalArgumentException("maxY cannot be smaller than minY");
			}
			for (int y = minY; y <= maxY; y++) {
				placeIfEmpty(x, y, z, stateTag);
			}
		}

		private void placeChest(int x, int y, int z, String lootTable) {
			place(
					x,
					y,
					z,
					Blocks.CHEST.defaultBlockState(),
					chest(lootTable)
			);
		}

		private void place(
				int x,
				int y,
				int z,
				BlockState state,
				CompoundTag blockEntityData
		) {
			place(x, y, z, StructureNbtWriter.stateTag(state), blockEntityData);
		}

		private void place(
				int x,
				int y,
				int z,
				CompoundTag stateTag,
				CompoundTag blockEntityData
		) {
			Objects.requireNonNull(stateTag, "stateTag");
			checkBounds(x, y, z);

			Position position = new Position(x, y, z);
			if (blocks.containsKey(position)) {
				throw new IllegalStateException("Duplicate block at [" + x + ", " + y + ", " + z + "]");
			}

			blocks.put(
					position,
					new StructureNbtWriter.PlacedBlock(x, y, z, stateTag, blockEntityData)
			);
		}

		private void checkBounds(int x, int y, int z) {
			if (x < 0 || x >= width || y < 0 || y >= height || z < 0 || z >= depth) {
				throw new IndexOutOfBoundsException(
						"Block [" + x + ", " + y + ", " + z + "] lies outside "
								+ width + "x" + height + "x" + depth + " template"
				);
			}
		}

		private byte[] build() {
			return StructureNbtWriter.write(new ArrayList<>(blocks.values()), width, height, depth);
		}
	}

	private record Position(int x, int y, int z) {}
}
