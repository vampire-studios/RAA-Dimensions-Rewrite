package net.vampirestudios.geogenesis_dimensions.structure;

import net.minecraft.resources.Identifier;
import net.minecraft.server.packs.PackType;
import net.vampirestudios.packwright.api.RuntimeResourcePack;

import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.Objects;
import java.util.stream.Collectors;

import static net.vampirestudios.geogenesis_dimensions.GeogenesisDimensions.modId;

/**
 * Raw worldgen JSON for template pools, jigsaw structures, structure sets and processor lists.
 *
 * <p>Written as raw JSON via {@code addResource} instead of packwright's own builders: the
 * published packwright {@code TemplatePool.Element} codec flattens "element"/"weight" into one
 * object instead of nesting them as vanilla requires, which crashes registry loading.</p>
 */
public final class StructureJson {

	/**
	 * Structures whose start lands this close to the bottom of the world are rejected. In void
	 * and floating-island columns the heightmap finds no ground and reports the world bottom,
	 * which used to drop landmarks onto the void floor.
	 */
	public static final int BOTTOM_PADDING = 8;

	private StructureJson() {}

	public enum Projection {
		RIGID("rigid"),
		TERRAIN_MATCHING("terrain_matching");

		private final String serializedName;

		Projection(String serializedName) {
			this.serializedName = serializedName;
		}

		public String serializedName() {
			return serializedName;
		}
	}

	/**
	 * One weighted template-pool element.
	 *
	 * @param processors processor list id, or {@code minecraft:empty}
	 */
	public record PoolElement(String location, int weight, Projection projection, String processors) {
		public PoolElement {
			Objects.requireNonNull(location, "location");
			Objects.requireNonNull(projection, "projection");
			Objects.requireNonNull(processors, "processors");
			if (location.isBlank()) throw new IllegalArgumentException("Template location cannot be blank");
			if (weight < 1) throw new IllegalArgumentException("Template pool weight must be positive");
		}
	}

	/** A weighted structure entry of a structure set. */
	public record SetEntry(Identifier structure, int weight) {}

	/** One weighted mob entry inside a structure's {@code spawn_overrides}. */
	public record MobSpawn(String type, int weight, int minCount, int maxCount) {}

	/** One category entry inside a structure's {@code spawn_overrides}. */
	public record SpawnOverride(String category, String boundingBox, List<MobSpawn> spawns) {
		public SpawnOverride {
			Objects.requireNonNull(category, "category");
			Objects.requireNonNull(boundingBox, "boundingBox");
			spawns = List.copyOf(Objects.requireNonNull(spawns, "spawns"));
		}

		public static SpawnOverride monsters(MobSpawn... spawns) {
			return new SpawnOverride("monster", "full", List.of(spawns));
		}

		public static SpawnOverride pieceMonsters(MobSpawn... spawns) {
			return new SpawnOverride("monster", "piece", List.of(spawns));
		}
	}

	/**
	 * A jigsaw structure.
	 *
	 * @param heightmap heightmap the start is projected to, or {@code null} for an absolute start
	 * @param maxVertical vertical reach, or {@code 0} to use vanilla's default
	 */
	public record JigsawSpec(
			List<Identifier> biomes,
			String step,
			TerrainAdaptation terrainAdaptation,
			Identifier startPool,
			int size,
			int startHeight,
			String heightmap,
			int maxHorizontal,
			int maxVertical,
			List<SpawnOverride> spawnOverrides
	) {
		public JigsawSpec(
				List<Identifier> biomes,
				String step,
				TerrainAdaptation terrainAdaptation,
				Identifier startPool,
				int size,
				int startHeight,
				String heightmap,
				int maxHorizontal,
				int maxVertical
		) {
			this(biomes, step, terrainAdaptation, startPool, size, startHeight, heightmap, maxHorizontal, maxVertical, List.of());
		}

		public JigsawSpec {
			biomes = List.copyOf(biomes);
			spawnOverrides = spawnOverrides == null ? List.of() : List.copyOf(spawnOverrides);
			if (biomes.isEmpty()) throw new IllegalArgumentException("A structure needs at least one biome");
			if (size < 0 || size > 20) throw new IllegalArgumentException("Jigsaw size must be 0..20");
			if (maxHorizontal < 1 || maxHorizontal + terrainAdaptation.padding() > 128) {
				throw new IllegalArgumentException("Horizontal reach plus terrain adaptation must not exceed 128");
			}
		}
	}

	public static void templatePool(RuntimeResourcePack rrp, Identifier poolId, List<PoolElement> elements, String fallback) {
		if (elements.isEmpty()) {
			throw new IllegalArgumentException("A template pool must contain at least one entry: " + poolId);
		}
		String elementsJson = elements.stream()
				.map(element -> """
						    {
						      "element": {
						        "element_type": "minecraft:single_pool_element",
						        "location": "%s",
						        "processors": "%s",
						        "projection": "%s"
						      },
						      "weight": %d
						    }""".formatted(element.location(), element.processors(),
						element.projection().serializedName(), element.weight()))
				.collect(Collectors.joining(",\n"));

		String json = """
				{
				  "fallback": "%s",
				  "elements": [
				%s
				  ]
				}
				""".formatted(fallback, elementsJson);
		add(rrp, "template_pool", poolId, json);
	}

	public static void jigsawStructure(RuntimeResourcePack rrp, Identifier structureId, JigsawSpec spec) {
		String biomesJson = spec.biomes().stream()
				.map(identifier -> "    \"" + identifier + "\"")
				.collect(Collectors.joining(",\n"));
		String projection = spec.heightmap() == null
				? ""
				: "\n  \"project_start_to_heightmap\": \"" + spec.heightmap() + "\",";
		String maxDistance = spec.maxVertical() <= 0
				? Integer.toString(spec.maxHorizontal())
				: "{\"horizontal\": " + spec.maxHorizontal() + ", \"vertical\": " + spec.maxVertical() + "}";
		String spawnOverridesJson = serializeSpawnOverrides(spec.spawnOverrides());
		String json = """
				{
				  "type": "minecraft:jigsaw",
				  "biomes": [
				%s
				  ],
				  "step": "%s",
				  "terrain_adaptation": "%s",
				  "spawn_overrides": %s,
				  "start_pool": "%s",
				  "size": %d,
				  "start_height": {
				    "absolute": %d
				  },%s
				  "use_expansion_hack": false,
				  "max_distance_from_center": %s,
				  "dimension_padding": {
				    "bottom": %d,
				    "top": 0
				  }
				}
				""".formatted(
				biomesJson,
				spec.step(),
				spec.terrainAdaptation().serializedName(),
				spawnOverridesJson,
				spec.startPool(),
				spec.size(),
				spec.startHeight(),
				projection,
				maxDistance,
				BOTTOM_PADDING
		);
		add(rrp, "structure", structureId, json);
	}

	private static String serializeSpawnOverrides(List<SpawnOverride> overrides) {
		if (overrides == null || overrides.isEmpty()) return "{}";
		String entries = overrides.stream()
				.map(ov -> {
					String spawns = ov.spawns().stream()
							.map(m -> {
								String countJson = m.minCount() == m.maxCount()
										? Integer.toString(m.minCount())
										: """
												{"type": "minecraft:uniform", "min_inclusive": %d, "max_inclusive": %d}"""
												.formatted(m.minCount(), m.maxCount());
								return """
									          {
									            "type": "%s",
									            "weight": %d,
									            "count": %s
									          }""".formatted(m.type(), m.weight(), countJson);
							})
							.collect(Collectors.joining(",\n"));
					return """
							    "%s": {
							      "bounding_box": "%s",
							      "spawns": [
							%s
							      ]
							    }""".formatted(ov.category(), ov.boundingBox(), spawns);
				})
				.collect(Collectors.joining(",\n"));
		return "{\n" + entries + "\n  }";
	}

	public static void randomSpreadSet(RuntimeResourcePack rrp, Identifier setId, List<SetEntry> entries,
			int spacing, int separation, int salt) {
		if (separation >= spacing) {
			throw new IllegalArgumentException("Structure set separation must be smaller than spacing: " + setId);
		}
		String structuresJson = entries.stream()
				.map(entry -> """
						    {
						      "structure": "%s",
						      "weight": %d
						    }""".formatted(entry.structure(), entry.weight()))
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
		add(rrp, "structure_set", setId, json);
	}

	/** A processor list holding one rule processor with the given rule objects. */
	public static void ruleProcessorList(RuntimeResourcePack rrp, Identifier listId, List<String> rules) {
		String json = rules.isEmpty()
				? "{\n  \"processors\": []\n}\n"
				: """
				{
				  "processors": [
				    {
				      "processor_type": "minecraft:rule",
				      "rules": [
				%s
				      ]
				    }
				  ]
				}
				""".formatted(String.join(",\n", rules));
		add(rrp, "processor_list", listId, json);
	}

	/** A rule replacing {@code probability} of {@code block} (any state) with {@code output}. */
	public static String randomReplaceRule(String block, double probability, String output) {
		return """
				        {
				          "input_predicate": {
				            "predicate_type": "minecraft:random_block_match",
				            "block": "%s",
				            "probability": %s
				          },
				          "location_predicate": {
				            "predicate_type": "minecraft:always_true"
				          },
				          "output_state": "%s"
				        }""".formatted(block, probability, output);
	}

	/** A rule replacing {@code block} with {@code output} wherever it would overwrite {@code location}. */
	public static String locationReplaceRule(String block, String location, String output) {
		return """
				        {
				          "input_predicate": {
				            "predicate_type": "minecraft:block_match",
				            "block": "%s"
				          },
				          "location_predicate": {
				            "predicate_type": "minecraft:block_match",
				            "block": "%s"
				          },
				          "output_state": "%s"
				        }""".formatted(block, location, output);
	}

	public static Identifier id(String path) {
		return modId(path);
	}

	private static void add(RuntimeResourcePack rrp, String registry, Identifier id, String json) {
		rrp.addResource(
				PackType.SERVER_DATA,
				Identifier.fromNamespaceAndPath(id.getNamespace(), "worldgen/" + registry + "/" + id.getPath() + ".json"),
				json.getBytes(StandardCharsets.UTF_8)
		);
	}
}
