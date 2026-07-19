package net.vampirestudios.geogenesis_dimensions;

import com.google.gson.Gson;
import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import com.google.gson.JsonPrimitive;
import net.minecraft.resources.Identifier;
import net.minecraft.server.packs.PackType;
import net.vampirestudios.geogenesis_dimensions.material.MaterialAssignment;
import net.vampirestudios.packwright.api.RuntimeResourcePack;

import com.google.gson.JsonElement;

import java.io.IOException;
import java.io.InputStream;
import java.io.UncheckedIOException;
import java.nio.charset.StandardCharsets;
import java.util.LinkedHashMap;
import java.util.Locale;
import java.util.Map;
import java.util.Random;

/**
 * Builds a per-dimension {@code worldgen/noise_settings/<path>_settings.json}, reusing
 * vanilla's real {@code overworld.json} as a template (bundled verbatim as a private
 * resource, {@code /geogenesis_dimensions_templates/overworld_noise_settings.json} -
 * copied from this snapshot's actual game data rather than hand-typed, since the
 * density-function tree under {@code noise_router} is large and easy to get subtly
 * wrong).
 * <p>
 * Terrain shape now varies per dimension too, without hand-authoring a new density
 * function graph (the highest-risk way to get this wrong): {@code sea_level} is
 * rerolled, and the five density functions that most directly drive macro terrain/biome
 * shape ({@code continents}, {@code erosion}, {@code ridges}, {@code temperature},
 * {@code vegetation}) get wrapped in a {@code minecraft:mul} that rescales their
 * amplitude by a per-dimension random factor - the underlying noise functions
 * themselves stay vanilla's own registry references (via {@link #scaled}), so this
 * can't introduce a malformed function graph, only a different amplitude on an
 * already-valid one.
 * <p>
 * This snapshot renamed vanilla's classic {@code surface_rule} to {@code material_rule}
 * (registry entries under {@code worldgen/material_rule/}, string-referenceable like
 * {@code "minecraft:bedrock_floor"} - confirmed by reading the real game data, not
 * assumed). Only two fields are overridden per dimension: {@code default_block} and
 * {@code material_rule}. The top/filler surface is generated per biome/profile instead
 * of delegating to {@code minecraft:overworld/surface}, and the deeper stone layer is a
 * stone indices. Stone index 0 is the normal base stone, index 1 is the deep
 * deepslate-like stone, and later indices are accent stones for biome geology.
 */
final class SurfaceRuleGenerator {

	private static final String MOD_ID = "geogenesis_dimensions";
	private static String templateJson;

	private SurfaceRuleGenerator() {}

	/** Registers the noise_settings resource and returns its "namespace:path" reference for the dimension json's "settings" field. */
	static Identifier registerNoiseSettings(RuntimeResourcePack rrp, String dimensionPath, TerrainProfile profile,
			Map<Identifier, String> biomeIdToName, Map<Identifier, BiomeKind> biomeIdToKind,
			MaterialAssignment materials, Random r) {
		JsonObject root = new Gson().fromJson(template(), JsonObject.class);
		TerrainShape shape = shapeFor(profile);

		int primaryStone = materials.primaryStone();
		root.add("default_block", materialStoneState(primaryStone));

		// Reroll sea level and rescale the macro-shape density functions so dimensions stop
		// sharing vanilla overworld's exact terrain silhouette. Ranges are kept close enough
		// to 1.0 that land/spawn-finding (spawn_target below still assumes roughly vanilla
		// value ranges) stays reliable - this widens the terrain's "personality" per
		// dimension without risking a sealess or spawn-less world.
		root.addProperty("sea_level", shape.seaLevel(r));
		JsonObject router = root.getAsJsonObject("noise_router");
		router.add("continents", scaled(router.get("continents"), shape.continents().roll(r)));
		router.add("erosion", scaled(router.get("erosion"), shape.erosion().roll(r)));
		router.add("ridges", scaled(router.get("ridges"), shape.ridges().roll(r)));
		router.add("temperature", scaled(router.get("temperature"), shape.temperature().roll(r)));
		router.add("vegetation", scaled(router.get("vegetation"), shape.vegetation().roll(r)));

		JsonArray undergroundSequence = new JsonArray();
		int i = 0;
		for (Map.Entry<Identifier, String> entry : biomeIdToName.entrySet()) {
			Identifier biomeId = entry.getKey();
			BiomeKind kind = biomeIdToKind.get(biomeId);
			if (isUndergroundBiome(kind)) {
				int stoneIndex = materials.hasAccentStones() ? materials.accentStone(i) : primaryStone;
				int altStoneIndex = materials.hasAccentStones() ? materials.accentStone(i + 1) : materials.deepStone();
				undergroundSequence.add(condition(biomeCondition(biomeId),
						undergroundBiomeRule(kind, stoneIndex, altStoneIndex, r)));
			} else if (materials.hasAccentStones() && i % 2 == 1) {
				undergroundSequence.add(condition(biomeCondition(biomeId), blockRule(materials.accentStone(i))));
			}
			i++;
		}
		undergroundSequence.add(condition(notCondition(yAbove(0)), blockRule(materials.deepStone())));
		undergroundSequence.add(blockRule(primaryStone));

		String undergroundRuleRef = registerMaterialRule(rrp, dimensionPath + "/underground", sequence(undergroundSequence));
		String surfaceRuleRef = registerMaterialRule(rrp, dimensionPath + "/surface",
				surfaceRule(rrp, dimensionPath, profile, biomeIdToName, biomeIdToKind, materials, r));
		JsonObject aboveSurfaceCondition = condition(abovePreliminarySurface(),
				ruleReference(surfaceRuleRef));

		JsonArray topSequence = new JsonArray();
		topSequence.add(new JsonPrimitive("minecraft:bedrock_floor"));
		topSequence.add(aboveSurfaceCondition);
		topSequence.add(new JsonPrimitive(undergroundRuleRef));

		String materialRuleRef = registerMaterialRule(rrp, dimensionPath + "/main", sequence(topSequence));
		root.addProperty("material_rule", materialRuleRef);

		String path = "worldgen/noise_settings/" + dimensionPath + "_settings";
		Identifier id = Identifier.fromNamespaceAndPath(MOD_ID, path + ".json");
		rrp.addResource(PackType.SERVER_DATA, id, root.toString().getBytes(StandardCharsets.UTF_8));

		return Identifier.fromNamespaceAndPath(MOD_ID, dimensionPath + "_settings");
	}

	private static JsonObject surfaceRule(RuntimeResourcePack rrp, String dimensionPath, TerrainProfile profile, Map<Identifier, String> biomeIdToName,
			Map<Identifier, BiomeKind> biomeIdToKind, MaterialAssignment materials, Random r) {
		JsonArray surfaceSequence = new JsonArray();
		Map<String, String> sharedLayers = new LinkedHashMap<>();
		int i = 0;
		for (Map.Entry<Identifier, String> entry : biomeIdToName.entrySet()) {
			Identifier biomeId = entry.getKey();
			int stoneIndex = materials.hasAccentStones() ? materials.accentStone(i) : materials.primaryStone();
			int altStoneIndex = materials.hasAccentStones() ? materials.accentStone(i + 1) : materials.deepStone();
			SurfacePalette palette = surfacePalette(profile, biomeIdToKind.get(biomeId), entry.getValue(),
					stoneIndex, altStoneIndex, r);
			surfaceSequence.add(condition(biomeCondition(biomeId),
					ruleReference(sharedSurfaceLayer(rrp, dimensionPath, sharedLayers, palette))));
			i++;
		}

		SurfacePalette fallback = profileFallbackPalette(profile, materials.primaryStone(), materials.deepStone(), r);
		surfaceSequence.add(ruleReference(sharedSurfaceLayer(rrp, dimensionPath, sharedLayers, fallback)));
		return sequence(surfaceSequence);
	}

	private static String sharedSurfaceLayer(RuntimeResourcePack rrp, String dimensionPath, Map<String, String> sharedLayers,
			SurfacePalette palette) {
		String key = palette.top().toString() + "|" + palette.filler();
		String existing = sharedLayers.get(key);
		if (existing != null) return existing;
		String ref = registerMaterialRule(rrp, dimensionPath + "/surface_layer/" + sharedLayers.size(), surfaceLayers(palette));
		sharedLayers.put(key, ref);
		return ref;
	}

	private static JsonObject surfaceLayers(SurfacePalette palette) {
		JsonArray layers = new JsonArray();
		layers.add(condition(stoneDepth(0, false), blockRule(palette.top())));
		layers.add(condition(stoneDepth(0, true), blockRule(palette.filler())));
		return sequence(layers);
	}

	private static SurfacePalette surfacePalette(TerrainProfile profile, BiomeKind kind, String biomeName,
			int stoneIndex, int altStoneIndex, Random r) {
		if (kind == null) return namedFallbackPalette(profile, biomeName, stoneIndex, altStoneIndex, r);

		return switch (kind) {
			case DESERT_SANDY, COAST_DUNES -> sandPalette(r.nextBoolean());
			case DESERT_ROCKY, SEMI_ARID_GRASSLAND, SALT_FLATS -> r.nextBoolean()
					? sandPalette(true)
					: new SurfacePalette(vanillaBlockState("minecraft:gravel"), materialStoneState(stoneIndex));

			case SWAMP, MANGROVE_SWAMP, MARSH, BOG, FEN -> new SurfacePalette(
					choice(r, vanillaBlockState("minecraft:mud"), vanillaBlockState("minecraft:grass_block"),
							vanillaBlockState("minecraft:grass_block")),
					choice(r, vanillaBlockState("minecraft:mud"), vanillaBlockState("minecraft:clay"),
							vanillaBlockState("minecraft:dirt")));

			case OCEAN_TEMPERATE, OCEAN_TROPICAL, RIVER, LAKE, COAST_BEACH -> new SurfacePalette(
					choice(r, vanillaBlockState("minecraft:sand"), vanillaBlockState("minecraft:gravel"),
							vanillaBlockState("minecraft:clay")),
					choice(r, vanillaBlockState("minecraft:sand"), vanillaBlockState("minecraft:gravel"),
							vanillaBlockState("minecraft:clay")));
			case OCEAN_FROZEN -> new SurfacePalette(
					choice(r, vanillaBlockState("minecraft:gravel"), vanillaBlockState("minecraft:clay"),
							vanillaBlockState("minecraft:snow_block")),
					choice(r, vanillaBlockState("minecraft:gravel"), vanillaBlockState("minecraft:packed_ice"),
							materialStoneState(stoneIndex)));
			case COAST_CLIFF -> new SurfacePalette(
					choice(r, materialStoneState(stoneIndex), vanillaBlockState("minecraft:gravel")),
					choice(r, materialStoneState(altStoneIndex), vanillaBlockState("minecraft:gravel")));

			case ALPINE_MOUNTAIN, TUNDRA -> new SurfacePalette(
					choice(r, vanillaBlockState("minecraft:snow_block"), materialStoneState(stoneIndex)),
					choice(r, materialStoneState(altStoneIndex), vanillaBlockState("minecraft:powder_snow"),
							vanillaBlockState("minecraft:gravel")));
			case HIGHLANDS, STONY_PEAKS -> rockyPalette(stoneIndex, altStoneIndex, r);
			case VOLCANIC_MOUNTAIN -> new SurfacePalette(
					choice(r, materialStoneState(stoneIndex), vanillaBlockState("minecraft:basalt"),
							vanillaBlockState("minecraft:blackstone")),
					choice(r, materialStoneState(altStoneIndex), vanillaBlockState("minecraft:basalt"),
							vanillaBlockState("minecraft:tuff")));

			case CAVERN_LUSH -> new SurfacePalette(
					choice(r, vanillaBlockState("minecraft:moss_block"), vanillaBlockState("minecraft:clay"),
							materialStoneState(stoneIndex)),
					choice(r, vanillaBlockState("minecraft:clay"), materialStoneState(altStoneIndex)));
			case CAVERN_DRIPSTONE -> new SurfacePalette(
					choice(r, vanillaBlockState("minecraft:dripstone_block"), materialStoneState(stoneIndex)),
					choice(r, vanillaBlockState("minecraft:tuff"), materialStoneState(altStoneIndex)));
			case CAVERN_CRYSTAL, GEODE_GARDEN -> new SurfacePalette(
					choice(r, vanillaBlockState("minecraft:calcite"), materialStoneState(stoneIndex)),
					choice(r, vanillaBlockState("minecraft:smooth_basalt"), materialStoneState(altStoneIndex)));
			case DEEP_DARK -> new SurfacePalette(
					choice(r, vanillaBlockState("minecraft:sculk"), materialStoneState(stoneIndex)),
					choice(r, vanillaBlockState("minecraft:deepslate"), materialStoneState(altStoneIndex)));

			case MUSHROOM_FIELDS, FUNGAL_FOREST -> new SurfacePalette(
					choice(r, vanillaBlockState("minecraft:mycelium"), vanillaBlockState("minecraft:moss_block")),
					topsoilFiller(r));
			case GLOWING_FOREST -> new SurfacePalette(
					choice(r, vanillaBlockState("minecraft:moss_block"), vanillaBlockState("minecraft:grass_block")),
					choice(r, vanillaBlockState("minecraft:rooted_dirt"), vanillaBlockState("minecraft:dirt"),
							vanillaBlockState("minecraft:moss_block")));
			case SHADOW_FEN -> new SurfacePalette(
					choice(r, vanillaBlockState("minecraft:mud"), vanillaBlockState("minecraft:mycelium"),
							vanillaBlockState("minecraft:moss_block")),
					choice(r, vanillaBlockState("minecraft:mud"), vanillaBlockState("minecraft:rooted_dirt"),
							vanillaBlockState("minecraft:clay")));

			case SKY_ISLANDS_BARREN, SKY_ISLANDS_STONY -> rockyPalette(stoneIndex, altStoneIndex, r);
			case SKY_ISLANDS_LUSH, VOID_MEADOW -> new SurfacePalette(
					choice(r, vanillaBlockState("minecraft:grass_block"), vanillaBlockState("minecraft:grass_block"),
							vanillaBlockState("minecraft:moss_block")),
					choice(r, vanillaBlockState("minecraft:dirt"), vanillaBlockState("minecraft:coarse_dirt"),
							vanillaBlockState("minecraft:rooted_dirt")));
			case END_ISLANDS -> new SurfacePalette(
					choice(r, vanillaBlockState("minecraft:end_stone"), materialStoneState(stoneIndex)),
					choice(r, vanillaBlockState("minecraft:end_stone"), materialStoneState(altStoneIndex)));

			case INFERNAL_WASTES -> new SurfacePalette(
					choice(r, vanillaBlockState("minecraft:netherrack"), materialStoneState(stoneIndex)),
					choice(r, vanillaBlockState("minecraft:netherrack"), materialStoneState(altStoneIndex)));
			case INFERNAL_BASALT -> new SurfacePalette(
					choice(r, vanillaBlockState("minecraft:basalt"), vanillaBlockState("minecraft:blackstone"),
							materialStoneState(stoneIndex)),
					choice(r, vanillaBlockState("minecraft:blackstone"), materialStoneState(altStoneIndex)));
			case INFERNAL_BRIMSTONE -> new SurfacePalette(
					choice(r, materialStoneState(stoneIndex), vanillaBlockState("minecraft:blackstone")),
					choice(r, vanillaBlockState("minecraft:basalt"), vanillaBlockState("minecraft:netherrack"),
							materialStoneState(altStoneIndex)));

			case TEMPERATE_FOREST, BOREAL_FOREST, TROPICAL_RAIN_FOREST, MEDITERRANEAN_FOREST, AUTUMN_FOREST,
					BLOSSOM_FOREST -> livingPalette(r);
			case PLAINS, MEADOW, PRAIRIE, SAVANNA, STEPPE -> new SurfacePalette(
					choice(r, vanillaBlockState("minecraft:grass_block"), vanillaBlockState("minecraft:coarse_dirt"),
							vanillaBlockState("minecraft:grass_block")),
					choice(r, vanillaBlockState("minecraft:dirt"), vanillaBlockState("minecraft:coarse_dirt"),
							vanillaBlockState("minecraft:rooted_dirt")));
		};
	}

	private static boolean isUndergroundBiome(BiomeKind kind) {
		return kind == BiomeKind.CAVERN_LUSH
				|| kind == BiomeKind.CAVERN_DRIPSTONE
				|| kind == BiomeKind.CAVERN_CRYSTAL
				|| kind == BiomeKind.DEEP_DARK;
	}

	private static JsonElement undergroundBiomeRule(BiomeKind kind, int stoneIndex, int altStoneIndex, Random r) {
		return switch (kind) {
			case CAVERN_LUSH -> blockRule(choice(r, vanillaBlockState("minecraft:moss_block"), vanillaBlockState("minecraft:clay"),
					materialStoneState(stoneIndex)));
			case CAVERN_DRIPSTONE -> blockRule(choice(r, vanillaBlockState("minecraft:dripstone_block"), vanillaBlockState("minecraft:tuff"),
					materialStoneState(stoneIndex)));
			case CAVERN_CRYSTAL -> blockRule(choice(r, vanillaBlockState("minecraft:calcite"), vanillaBlockState("minecraft:smooth_basalt"),
					materialStoneState(altStoneIndex)));
			case DEEP_DARK -> blockRule(choice(r, vanillaBlockState("minecraft:sculk"), vanillaBlockState("minecraft:deepslate"),
					materialStoneState(altStoneIndex)));
			default -> blockRule(materialStoneState(stoneIndex));
		};
	}

	private static SurfacePalette namedFallbackPalette(TerrainProfile profile, String biomeName,
			int stoneIndex, int altStoneIndex, Random r) {
		String name = biomeName == null ? "" : biomeName.toLowerCase(Locale.ROOT);
		if (containsAny(name, "desert", "dune", "sand", "salt", "beach")) return sandPalette(r.nextBoolean());
		if (containsAny(name, "marsh", "swamp", "bog", "fen", "mire")) {
			return new SurfacePalette(vanillaBlockState("minecraft:mud"), vanillaBlockState("minecraft:clay"));
		}
		if (containsAny(name, "ocean", "reef", "river", "lake", "shore")) {
			return new SurfacePalette(vanillaBlockState("minecraft:gravel"), vanillaBlockState("minecraft:clay"));
		}
		if (containsAny(name, "frost", "frozen", "snow", "ice", "tundra")) {
			return new SurfacePalette(vanillaBlockState("minecraft:snow_block"), materialStoneState(stoneIndex));
		}
		if (containsAny(name, "infernal", "ember", "brimstone", "basalt", "volcanic")) {
			return new SurfacePalette(vanillaBlockState("minecraft:netherrack"), materialStoneState(stoneIndex));
		}
		if (containsAny(name, "void", "end", "chorus", "starless")) {
			return new SurfacePalette(vanillaBlockState("minecraft:end_stone"), materialStoneState(stoneIndex));
		}
		if (containsAny(name, "cave", "cavern", "deep", "geode", "crystal", "stone")) {
			return rockyPalette(stoneIndex, altStoneIndex, r);
		}
		return profileFallbackPalette(profile, stoneIndex, altStoneIndex, r);
	}

	private static SurfacePalette profileFallbackPalette(TerrainProfile profile, int stoneIndex, int altStoneIndex, Random r) {
		return switch (profile) {
			case DUNES -> sandPalette(r.nextBoolean());
			case MARSHLAND, BASINS -> new SurfacePalette(
					choice(r, vanillaBlockState("minecraft:mud"), vanillaBlockState("minecraft:clay")),
					choice(r, vanillaBlockState("minecraft:mud"), vanillaBlockState("minecraft:clay"),
							vanillaBlockState("minecraft:dirt")));
			case ARCHIPELAGO, OCEANIC, ABYSSAL -> new SurfacePalette(
					choice(r, vanillaBlockState("minecraft:gravel"), vanillaBlockState("minecraft:sand"),
							vanillaBlockState("minecraft:clay")),
					choice(r, vanillaBlockState("minecraft:gravel"), vanillaBlockState("minecraft:clay"),
							materialStoneState(stoneIndex)));
			case INFERNAL -> new SurfacePalette(
					choice(r, vanillaBlockState("minecraft:netherrack"), vanillaBlockState("minecraft:basalt"),
							materialStoneState(stoneIndex)),
					choice(r, vanillaBlockState("minecraft:blackstone"), vanillaBlockState("minecraft:netherrack"),
							materialStoneState(altStoneIndex)));
			case VOID -> new SurfacePalette(
					choice(r, vanillaBlockState("minecraft:end_stone"), materialStoneState(stoneIndex)),
					choice(r, vanillaBlockState("minecraft:end_stone"), materialStoneState(altStoneIndex)));
			case CAVERNS, MOUNTAINS, HIGHLANDS, SPIRES, CANYONS, PLATEAUS, RIFTS, CRATERED, STRATA, CHAOTIC ->
					rockyPalette(stoneIndex, altStoneIndex, r);
			case SKYLANDS -> new SurfacePalette(
					choice(r, vanillaBlockState("minecraft:grass_block"), vanillaBlockState("minecraft:moss_block"),
							vanillaBlockState("minecraft:coarse_dirt")),
					choice(r, vanillaBlockState("minecraft:dirt"), vanillaBlockState("minecraft:coarse_dirt"),
							vanillaBlockState("minecraft:rooted_dirt")));
			default -> livingPalette(r);
		};
	}

	private static SurfacePalette livingPalette(Random r) {
		return new SurfacePalette(
				choice(r, vanillaBlockState("minecraft:grass_block"), vanillaBlockState("minecraft:podzol"),
						vanillaBlockState("minecraft:moss_block"), vanillaBlockState("minecraft:grass_block")),
				topsoilFiller(r));
	}

	private static JsonObject topsoilFiller(Random r) {
		return choice(r, vanillaBlockState("minecraft:dirt"), vanillaBlockState("minecraft:rooted_dirt"),
				vanillaBlockState("minecraft:coarse_dirt"));
	}

	private static SurfacePalette rockyPalette(int stoneIndex, int altStoneIndex, Random r) {
		return new SurfacePalette(
				choice(r, materialStoneState(stoneIndex), vanillaBlockState("minecraft:gravel"),
						vanillaBlockState("minecraft:tuff"), vanillaBlockState("minecraft:calcite")),
				choice(r, materialStoneState(altStoneIndex), materialStoneState(stoneIndex),
						vanillaBlockState("minecraft:gravel"), vanillaBlockState("minecraft:tuff")));
	}

	private static SurfacePalette sandPalette(boolean red) {
		if (red) {
			return new SurfacePalette(vanillaBlockState("minecraft:red_sand"), vanillaBlockState("minecraft:red_sandstone"));
		}
		return new SurfacePalette(vanillaBlockState("minecraft:sand"), vanillaBlockState("minecraft:sandstone"));
	}

	private static JsonObject choice(Random r, JsonObject... states) {
		return states[r.nextInt(states.length)];
	}

	private static boolean containsAny(String text, String... needles) {
		for (String needle : needles) {
			if (text.contains(needle)) return true;
		}
		return false;
	}

	private static TerrainShape shapeFor(TerrainProfile profile) {
		return switch (profile) {
			case PLAINS -> shape(58, 72, r(0.95, 1.25), r(1.05, 1.45), r(0.45, 0.9), r(0.8, 1.15), r(0.9, 1.35));
			case SKYLANDS -> shape(18, 42, r(0.45, 0.8), r(1.2, 1.75), r(1.15, 1.8), r(0.75, 1.25), r(0.55, 1.25));
			case CAVERNS -> shape(38, 62, r(0.7, 1.05), r(1.35, 1.9), r(1.0, 1.65), r(0.55, 1.0), r(0.45, 0.9));
			case ABYSSAL -> shape(22, 48, r(0.35, 0.75), r(1.1, 1.65), r(0.8, 1.4), r(0.35, 0.8), r(0.25, 0.65));
			case INFERNAL -> shape(22, 54, r(0.55, 0.95), r(1.05, 1.55), r(1.3, 2.05), r(1.45, 2.1), r(0.2, 0.55));
			case VOID -> shape(0, 24, r(0.18, 0.45), r(1.3, 2.0), r(0.9, 1.65), r(0.35, 0.9), r(0.15, 0.55));
			case ARCHIPELAGO -> shape(68, 88, r(0.45, 0.85), r(1.05, 1.55), r(0.65, 1.15), r(0.75, 1.2), r(0.75, 1.25));
			case OCEANIC -> shape(82, 104, r(0.35, 0.7), r(0.85, 1.35), r(0.45, 0.95), r(0.75, 1.2), r(0.55, 1.15));
			case MOUNTAINS -> shape(44, 70, r(0.95, 1.4), r(0.55, 1.0), r(1.65, 2.35), r(0.45, 1.0), r(0.45, 1.0));
			case HIGHLANDS -> shape(52, 78, r(1.0, 1.45), r(0.7, 1.15), r(1.15, 1.75), r(0.55, 1.05), r(0.65, 1.25));
			case MARSHLAND -> shape(70, 92, r(0.55, 0.9), r(1.15, 1.75), r(0.35, 0.75), r(0.75, 1.15), r(1.2, 1.8));
			case DUNES -> shape(38, 66, r(0.45, 0.85), r(1.15, 1.85), r(0.25, 0.7), r(1.15, 1.75), r(0.2, 0.65));
			case SPIRES -> shape(30, 58, r(0.7, 1.05), r(0.45, 0.9), r(1.7, 2.45), r(0.75, 1.35), r(0.35, 0.95));
			case CANYONS -> shape(28, 62, r(0.6, 0.95), r(1.25, 1.9), r(1.25, 2.05), r(0.95, 1.55), r(0.25, 0.75));
			case PLATEAUS -> shape(58, 86, r(1.1, 1.55), r(0.45, 0.85), r(0.65, 1.1), r(0.65, 1.2), r(0.55, 1.05));
			case BASINS -> shape(72, 98, r(0.55, 0.95), r(1.1, 1.7), r(0.35, 0.8), r(0.65, 1.15), r(0.85, 1.45));
			case RIFTS -> shape(18, 52, r(0.65, 1.05), r(1.35, 2.05), r(1.75, 2.6), r(0.8, 1.4), r(0.35, 0.9));
			case CRATERED -> shape(8, 44, r(0.2, 0.65), r(1.1, 1.75), r(1.0, 1.85), r(0.35, 1.0), r(0.15, 0.75));
			case STRATA -> shape(34, 66, r(0.65, 1.05), r(1.0, 1.55), r(1.45, 2.25), r(0.55, 1.1), r(0.55, 1.25));
			case CHAOTIC -> shape(0, 104, r(0.2, 1.5), r(0.35, 2.15), r(0.35, 2.5), r(0.2, 2.0), r(0.15, 2.0));
			default -> shape(40, 80, r(0.75, 1.35), r(0.75, 1.35), r(0.7, 1.4), r(0.7, 1.3), r(0.7, 1.3));
		};
	}

	private static TerrainShape shape(int seaMin, int seaMax, Range continents, Range erosion,
			Range ridges, Range temperature, Range vegetation) {
		return new TerrainShape(seaMin, seaMax, continents, erosion, ridges, temperature, vegetation);
	}

	private static Range r(double min, double max) {
		return new Range(min, max);
	}

	private record TerrainShape(int seaMin, int seaMax, Range continents, Range erosion,
								Range ridges, Range temperature, Range vegetation) {
		private int seaLevel(Random random) {
			return seaMin >= seaMax ? seaMin : seaMin + random.nextInt(seaMax - seaMin + 1);
		}
	}

	private record Range(double min, double max) {
		private double roll(Random random) {
			return min + random.nextDouble() * (max - min);
		}
	}

	/** Wraps a density function reference/tree in a {@code minecraft:mul} that rescales its output by {@code factor}. */
	private static JsonObject scaled(JsonElement densityFunction, double factor) {
		JsonObject mul = new JsonObject();
		mul.addProperty("type", "minecraft:mul");
		mul.addProperty("argument1", factor);
		mul.add("argument2", densityFunction);
		return mul;
	}

	private static JsonObject sequence(JsonArray sequence) {
		JsonObject rule = new JsonObject();
		rule.addProperty("type", "minecraft:sequence");
		rule.add("sequence", sequence);
		return rule;
	}

	private static JsonPrimitive ruleReference(String id) {
		return new JsonPrimitive(id);
	}

	private static String registerMaterialRule(RuntimeResourcePack rrp, String rulePath, JsonObject rule) {
		Identifier id = Identifier.fromNamespaceAndPath(MOD_ID, "worldgen/material_rule/" + rulePath + ".json");
		rrp.addResource(PackType.SERVER_DATA, id, rule.toString().getBytes(StandardCharsets.UTF_8));
		return MOD_ID + ":" + rulePath;
	}

	private static JsonObject condition(JsonObject ifTrue, JsonElement thenRun) {
		JsonObject condition = new JsonObject();
		condition.addProperty("type", "minecraft:condition");
		condition.add("if_true", ifTrue);
		condition.add("then_run", thenRun);
		return condition;
	}

	private static JsonObject biomeCondition(Identifier biomeId) {
		JsonObject ifTrue = new JsonObject();
		ifTrue.addProperty("type", "minecraft:biome");
		JsonArray biomes = new JsonArray();
		biomes.add(biomeId.toString());
		ifTrue.add("biome_is", biomes);
		return ifTrue;
	}

	private static JsonObject abovePreliminarySurface() {
		JsonObject condition = new JsonObject();
		condition.addProperty("type", "minecraft:above_preliminary_surface");
		return condition;
	}

	private static JsonObject notCondition(JsonObject inverted) {
		JsonObject condition = new JsonObject();
		condition.addProperty("type", "minecraft:not");
		condition.add("invert", inverted);
		return condition;
	}

	private static JsonObject yAbove(int absoluteY) {
		JsonObject condition = new JsonObject();
		condition.addProperty("type", "minecraft:y_above");
		JsonObject anchor = new JsonObject();
		anchor.addProperty("absolute", absoluteY);
		condition.add("anchor", anchor);
		condition.addProperty("surface_depth_multiplier", 0);
		condition.addProperty("add_stone_depth", false);
		return condition;
	}

	private static JsonObject stoneDepth(int offset, boolean addSurfaceDepth) {
		JsonObject condition = new JsonObject();
		condition.addProperty("type", "minecraft:stone_depth");
		condition.addProperty("offset", offset);
		condition.addProperty("add_surface_depth", addSurfaceDepth);
		condition.addProperty("secondary_depth_range", 0);
		condition.addProperty("surface_type", "floor");
		return condition;
	}

	private static JsonObject blockRule(int matIndex) {
		return blockRule(materialStoneState(matIndex));
	}

	private static JsonObject blockRule(JsonObject state) {
		JsonObject block = new JsonObject();
		block.addProperty("type", "minecraft:block");
		block.add("result_state", state);
		return block;
	}

	private static JsonObject materialStoneState(int matIndex) {
		JsonObject state = new JsonObject();
		state.addProperty("Name", MOD_ID + ":material_stone");
		JsonObject properties = new JsonObject();
		properties.addProperty("mat", String.valueOf(matIndex));
		state.add("Properties", properties);
		return state;
	}

	private static JsonObject vanillaBlockState(String id) {
		JsonObject state = new JsonObject();
		state.addProperty("Name", id);
		return state;
	}

	private record SurfacePalette(JsonObject top, JsonObject filler) {}

	private static String template() {
		if (templateJson == null) {
			String path = "/geogenesis_dimensions_templates/overworld_noise_settings.json";
			try (InputStream stream = SurfaceRuleGenerator.class.getResourceAsStream(path)) {
				if (stream == null) throw new IOException("Missing template: " + path);
				templateJson = new String(stream.readAllBytes(), StandardCharsets.UTF_8);
			} catch (IOException e) {
				throw new UncheckedIOException(e);
			}
		}
		return templateJson;
	}
}
