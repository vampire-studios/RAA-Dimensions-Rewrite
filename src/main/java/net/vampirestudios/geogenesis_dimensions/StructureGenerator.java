package net.vampirestudios.geogenesis_dimensions;

import net.minecraft.resources.Identifier;
import net.minecraft.server.packs.PackType;
import net.vampirestudios.packwright.api.RuntimeResourcePack;

import java.nio.charset.StandardCharsets;
import java.util.Collection;
import java.util.Random;
import java.util.stream.Collectors;

import static net.vampirestudios.geogenesis_dimensions.GeogenesisDimensions.MOD_ID;
import static net.vampirestudios.geogenesis_dimensions.GeogenesisDimensions.modId;

/**
 * First-pass "progression" content: one simple jigsaw structure per dimension, themed
 * by terrain profile + biome theme, referencing this mod's own hand-authored ruin structure
 * NBT (see {@link CustomRuinStructures}) instead of a vanilla structure template.
 * Single self-contained pieces only - no multi-piece jigsaw chains, which keeps this
 * safe against dangling jigsaw connectors.
 * <p>
 * NOTE: written as raw JSON via {@code addResource} instead of packwright's own
 * {@code TemplatePool}/{@code Structure}/{@code StructureSet} builder classes - the
 * published packwright version's {@code TemplatePool.Element} codec flattens
 * "element"/"weight" into one object instead of nesting {@code {"element": {...},
 * "weight": N}} as vanilla's real schema requires, which crashes registry loading.
 * Raw JSON matching the verified vanilla shape sidesteps that bug entirely.
 */
final class StructureGenerator {

	private StructureGenerator() {}

	/** Registers this mod's own ruin structure NBT once per pack. Safe to call multiple times. */
	static void registerRuinTemplates(RuntimeResourcePack rrp) {
		CustomRuinStructures.registerAll(rrp);
	}

	static void addStructureForDimension(RuntimeResourcePack rrp, TerrainSelection terrain, ThemeEnvironment environment,
			BiomeTheme biomeTheme, String dimensionPath, Collection<Identifier> biomeIds, Random random) {
		addStructureForDimension(rrp, terrain, environment, biomeTheme, dimensionPath, biomeIds, random, null);
	}

	static void addStructureForDimension(RuntimeResourcePack rrp, TerrainSelection terrain, ThemeEnvironment environment,
			BiomeTheme biomeTheme, String dimensionPath, Collection<Identifier> biomeIds, Random random,
			CivilizationSystem.History history) {
		CustomRuinStructures.Theme theme = themeFor(terrain, environment, biomeTheme);

		String poolPath = dimensionPath + "_ruin_pool";
		String templatePoolJson = """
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
				""".formatted(CustomRuinStructures.structureLocation(theme));
		addJson(rrp, "worldgen/template_pool/" + poolPath, templatePoolJson);

		String biomesJson = biomeIds.stream()
				.map(id -> "\"" + id + "\"")
				.collect(Collectors.joining(",\n    "));

		String structurePath = dimensionPath + "_ruin";
		String structureJson = """
				{
				  "type": "minecraft:jigsaw",
				  "biomes": [
				    %s
				  ],
				  "step": "surface_structures",
				  "terrain_adaptation": "beard_thin",
				  "spawn_overrides": {},
				  "start_pool": "%s:%s",
				  "size": 1,
				  "start_height": {"absolute": 0},
				  "project_start_to_heightmap": "OCEAN_FLOOR_WG",
				  "use_expansion_hack": false,
				  "max_distance_from_center": 10
				}
				""".formatted(biomesJson, MOD_ID, poolPath);
		addJson(rrp, "worldgen/structure/" + structurePath, structureJson);

		String structureSetPath = dimensionPath + "_ruin_set";
		int salt = random.nextInt(1_000_000);
		int spacing = structureSpacing(history);
		int separation = Math.max(4, spacing / 2);
		String structureSetJson = """
				{
				  "placement": {
				    "type": "minecraft:random_spread",
				    "salt": %d,
				    "separation": %d,
				    "spacing": %d
				  },
				  "structures": [
				    {
				      "structure": "%s:%s",
				      "weight": 1
				    }
				  ]
				}
				""".formatted(salt, separation, spacing, MOD_ID, structurePath);
		addJson(rrp, "worldgen/structure_set/" + structureSetPath, structureSetJson);
	}

	private static void addJson(RuntimeResourcePack rrp, String path, String json) {
		Identifier id = modId(path + ".json");
		rrp.addResource(PackType.SERVER_DATA, id, json.getBytes(StandardCharsets.UTF_8));
	}

	private static CustomRuinStructures.Theme themeFor(TerrainSelection terrain, ThemeEnvironment environment, BiomeTheme biomeTheme) {
		String id = biomeTheme.id();
		if (id.contains("sunscorched") || id.contains("saltwind") || id.contains("dustfall")
				|| id.contains("desert") || id.contains("dune") || id.contains("badland")) {
			return CustomRuinStructures.ARID;
		}
		if (id.contains("jade") || id.contains("coral") || id.contains("reef") || id.contains("mangrove")) {
			return CustomRuinStructures.TROPICAL;
		}
		if (id.contains("blueglass") || id.contains("aurora") || id.contains("phantom_tundra")) {
			return CustomRuinStructures.FROZEN;
		}
		if (id.contains("mire") || id.contains("shadow") || id.contains("glowroot")
				|| id.contains("marsh") || id.contains("fen") || id.contains("spore")) {
			return CustomRuinStructures.SWAMPY;
		}
		if (id.contains("ember") || id.contains("brimstone") || id.contains("sulfur")
				|| id.contains("cinder") || id.contains("scarlet")) {
			return CustomRuinStructures.INFERNAL;
		}
		TerrainShape shape = terrain.shape();
		if (shape == TerrainShape.FLOATING_ISLANDS || shape == TerrainShape.VOID
				|| terrain.has(TerrainTrait.CRATERED) || environment.abyssal()
				|| id.contains("aether") || id.contains("void") || id.contains("starless")
				|| id.contains("chorus") || id.contains("celestial") || id.contains("astral")) {
			return CustomRuinStructures.SKY_END;
		}
		if (environment.infernal() || terrain.has(TerrainTrait.RIFTED)) return CustomRuinStructures.INFERNAL;
		return CustomRuinStructures.TEMPERATE;
	}

	private static int structureSpacing(CivilizationSystem.History history) {
		if (history == null) return 20;
		if (history.isCivilized()) return 12;
		if (history.isAbandoned()) return 14;
		if (history.isDead()) return 28;
		if (history.hasCivilizationInfluence()) return 16;
		return 22;
	}
}
