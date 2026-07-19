package net.vampirestudios.geogenesis_dimensions;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.Identifier;
import net.minecraft.server.packs.PackType;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.vampirestudios.geogenesis_dimensions.block.ParametricMaterialBlocks;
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

/**
 * Generates and registers material-themed landmarks for each generated dimension.
 *
 * <p>Landmarks are divided into weighted placement groups so one candidate position
 * chooses one landmark instead of every landmark independently attempting to generate.
 * This keeps dimensions populated without covering them in overlapping ruins.</p>
 */
final class MaterialCairnStructure {

	private static final String MOD_ID = "geogenesis_dimensions";
	private static final String SURFACE_HEIGHTMAP = "WORLD_SURFACE_WG";

	private static final List<StructureDefinition> STRUCTURES = List.of(
			// Minor landmarks: frequent navigation points and small discoveries.
			structure("cairn", "cairns", PlacementGroup.MINOR, 6, 10,
					TerrainAdaptation.BEARD_THIN, MaterialCairnStructure::buildCairnNbt),
			structure("standing_stone", "standing_stones", PlacementGroup.MINOR, 5, 12,
					TerrainAdaptation.BEARD_THIN, MaterialCairnStructure::buildStandingStoneNbt),
			structure("waystone", "waystones", PlacementGroup.MINOR, 5, 12,
					TerrainAdaptation.BEARD_THIN, MaterialCairnStructure::buildWaystoneNbt),
			structure("well", "wells", PlacementGroup.MINOR, 4, 14,
					TerrainAdaptation.BEARD_THIN, MaterialCairnStructure::buildWellNbt),
			structure("stone_circle", "stone_circles", PlacementGroup.MINOR, 2, 16,
					TerrainAdaptation.BEARD_THIN, MaterialCairnStructure::buildStoneCircleNbt),

			// Medium landmarks: proper ruins with interiors, loot, or long silhouettes.
			structure("arch", "arches", PlacementGroup.MEDIUM, 5, 16,
					TerrainAdaptation.BEARD_THIN, MaterialCairnStructure::buildArchNbt),
			structure("ruined_shrine", "ruined_shrines", PlacementGroup.MEDIUM, 4, 18,
					TerrainAdaptation.BEARD_BOX, MaterialCairnStructure::buildRuinedShrineNbt),
			structure("tomb", "tombs", PlacementGroup.MEDIUM, 3, 18,
					TerrainAdaptation.BEARD_BOX, MaterialCairnStructure::buildTombNbt),
			structure("aqueduct", "aqueducts", PlacementGroup.MEDIUM, 2, 24,
					TerrainAdaptation.BEARD_THIN, MaterialCairnStructure::buildAqueductNbt),

			// Major landmarks: deliberately uncommon skyline structures.
			structure("watchtower", "watchtowers", PlacementGroup.MAJOR, 5, 24,
					TerrainAdaptation.BEARD_BOX, MaterialCairnStructure::buildWatchtowerNbt),
			structure("reliquary", "reliquaries", PlacementGroup.MAJOR, 4, 28,
					TerrainAdaptation.BEARD_BOX, MaterialCairnStructure::buildReliquaryNbt),
			structure("bridge_gate", "bridge_gates", PlacementGroup.MAJOR, 4, 30,
					TerrainAdaptation.BEARD_THIN, MaterialCairnStructure::buildBridgeGateNbt),
			structure("beacon_spire", "beacon_spires", PlacementGroup.MAJOR, 2, 30,
					TerrainAdaptation.BEARD_BOX, MaterialCairnStructure::buildBeaconSpireNbt)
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
		return new StructureDefinition(
				name,
				folder,
				group,
				weight,
				maxDistance,
				terrainAdaptation,
				factory
		);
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
		String templatePath = definition.folder() + "/" + dimensionPath;

		rrp.addData(id("structure/" + templatePath + ".nbt"), definition.factory().apply(palette));
		addTemplatePoolJson(rrp, poolName, id(templatePath).toString());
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
		return Identifier.fromNamespaceAndPath(MOD_ID, path);
	}

	private static void addTemplatePoolJson(RuntimeResourcePack rrp, String poolName, String templateLocation) {
		String json = """
				{
				  "fallback": "minecraft:empty",
				  "elements": [
				    {
				      "element": {
				        "element_type": "minecraft:single_pool_element",
				        "location": "%s",
				        "processors": "minecraft:empty",
				        "projection": "rigid"
				      },
				      "weight": 1
				    }
				  ]
				}
				""".formatted(templateLocation);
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
			Function<Palette, byte[]> factory
	) {
		private StructureDefinition {
			Objects.requireNonNull(name, "name");
			Objects.requireNonNull(folder, "folder");
			Objects.requireNonNull(group, "group");
			Objects.requireNonNull(terrainAdaptation, "terrainAdaptation");
			Objects.requireNonNull(factory, "factory");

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
		}
	}

	private record Palette(
			BlockState stone,
			BlockState bricks,
			BlockState polished,
			BlockState chiseled,
			BlockState tiles
	) {
		private static Palette create(int material) {
			return new Palette(
					materialBlock(ParametricMaterialBlocks.STONE, material),
					materialBlock(ParametricMaterialBlocks.STONE_BRICKS, material),
					materialBlock(ParametricMaterialBlocks.POLISHED_STONE, material),
					materialBlock(ParametricMaterialBlocks.CHISELED_STONE, material),
					materialBlock(ParametricMaterialBlocks.STONE_TILES, material)
			);
		}

		private BlockState foundation(int x, int y, int z) {
			int value = pattern(x, y, z, 11);
			return value == 0 ? bricks : (value <= 2 ? polished : stone);
		}

		private BlockState floor(int x, int y, int z) {
			int value = pattern(x, y, z, 13);
			return value == 0 ? chiseled : (value <= 3 ? polished : tiles);
		}

		private BlockState wall(int x, int y, int z) {
			int value = pattern(x, y, z, 17);
			return value == 0 ? chiseled : (value <= 3 ? stone : bricks);
		}

		private BlockState weathered(int x, int y, int z) {
			int value = pattern(x, y, z, 9);
			return value == 0 ? chiseled : (value <= 2 ? stone : bricks);
		}

		private static int pattern(int x, int y, int z, int modulus) {
			int hash = x * 73_856_093 ^ y * 19_349_663 ^ z * 83_492_791;
			hash ^= hash >>> 16;
			return Math.floorMod(hash, modulus);
		}

		private static BlockState materialBlock(Block block, int material) {
			return block.defaultBlockState().setValue(ParametricMaterialBlocks.MAT, material);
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

		private void place(int x, int y, int z, BlockState state) {
			place(x, y, z, state, null);
		}

		private void placeIfEmpty(int x, int y, int z, BlockState state) {
			Objects.requireNonNull(state, "state");
			checkBounds(x, y, z);
			Position position = new Position(x, y, z);
			blocks.putIfAbsent(position, new StructureNbtWriter.PlacedBlock(x, y, z, state, null));
		}

		private void pillar(int x, int z, int minY, int maxY, BlockState state) {
			if (maxY < minY) {
				throw new IllegalArgumentException("maxY cannot be smaller than minY");
			}
			for (int y = minY; y <= maxY; y++) {
				place(x, y, z, state);
			}
		}

		private void pillarIfEmpty(int x, int z, int minY, int maxY, BlockState state) {
			if (maxY < minY) {
				throw new IllegalArgumentException("maxY cannot be smaller than minY");
			}
			for (int y = minY; y <= maxY; y++) {
				placeIfEmpty(x, y, z, state);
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
			Objects.requireNonNull(state, "state");
			checkBounds(x, y, z);

			Position position = new Position(x, y, z);
			if (blocks.containsKey(position)) {
				throw new IllegalStateException("Duplicate block at [" + x + ", " + y + ", " + z + "]");
			}

			blocks.put(
					position,
					new StructureNbtWriter.PlacedBlock(x, y, z, state, blockEntityData)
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