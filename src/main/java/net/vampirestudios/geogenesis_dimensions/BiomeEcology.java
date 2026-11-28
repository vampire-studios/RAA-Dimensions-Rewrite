package net.vampirestudios.geogenesis_dimensions;

import net.minecraft.resources.Identifier;
import net.vampirestudios.packwright.data.worldgen.biome.Biome;

import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;

import static net.vampirestudios.packwright.util.ResourceHelpers.vanillaId;

/**
 * Per-{@link BiomeKind} ecology of a generated biome: its placed features (vanilla
 * 26.4 features, the dimension's custom trees and geological landmarks) and its mob
 * spawns. Split out of {@link SeededWorldgenBuilder}.
 */
final class BiomeEcology {
	private static final Set<String> CUSTOM_TREE_REPLACED_VANILLA_FEATURES = Set.of(
			"minecraft:acacia",
			"minecraft:acacia_checked",
			"minecraft:dark_forest_vegetation",
			"minecraft:jungle_bush",
			"minecraft:pine_on_snow",
			"minecraft:spruce_on_snow",
			"minecraft:trees_birch",
			"minecraft:trees_birch_and_oak_leaf_litter",
			"minecraft:trees_cherry",
			"minecraft:trees_dappled_forest",
			"minecraft:trees_flower_forest",
			"minecraft:trees_grove",
			"minecraft:trees_jungle",
			"minecraft:trees_mangrove",
			"minecraft:trees_meadow",
			"minecraft:trees_old_growth_pine_taiga",
			"minecraft:trees_old_growth_spruce_taiga",
			"minecraft:trees_plains",
			"minecraft:trees_savanna",
			"minecraft:trees_snowy",
			"minecraft:trees_sparse_jungle",
			"minecraft:trees_swamp",
			"minecraft:trees_taiga",
			"minecraft:trees_windswept_forest",
			"minecraft:trees_windswept_hills",
			"minecraft:trees_windswept_savanna",
			"minecraft:orange_poplar",
			"minecraft:red_poplar",
			"minecraft:yellow_poplar"
	);

	private BiomeEcology() {}

	/**
	 * Populates every biome with verified 26.4-pre-1 vanilla placed features plus custom
	 * dimension trees and custom geological landmarks, in a strict global canonical order
	 * per step so {@code FeatureSorter} never encounters ordering cycles.
	 */
	static void populateFeatures(
			Biome.Generation gen,
			BiomeKind kind,
			TerrainSelection terrain,
			Identifier customTreeFeatureId,
			DimensionFeatures.DimensionFeatureSuite suite,
			Identifier[] oreFeatureIds,
			boolean replaceVanillaTrees,
			Identifier fixturesFeatureId
	) {
		Set<String> step2 = new LinkedHashSet<>(); // local_modifications
		Set<String> step3 = new LinkedHashSet<>(); // underground_structures
		Set<String> step5 = new LinkedHashSet<>(); // surface_structures / fluid_springs
		Set<String> step6 = new LinkedHashSet<>(); // underground_ores
		Set<String> step7 = new LinkedHashSet<>(); // underground_decoration
		Set<String> step9 = new LinkedHashSet<>(); // vegetal_decoration
		Set<String> step10 = new LinkedHashSet<>(); // top_layer_modification

		// Step 3: dungeons
		step3.add("minecraft:monster_room");
		step3.add("minecraft:monster_room_deep");

		// Step 6: per-dimension mineral table first (fixed order across all biomes)
		for (Identifier oreId : oreFeatureIds) {
			step6.add(oreId.toString());
		}

		// Step 7: subtle underground glow lichen everywhere
		step7.add("minecraft:glow_lichen");

		// Step 10: snow/ice top layer
		step10.add("minecraft:freeze_top_layer");

		// Trait-driven geological landmarks (custom dimension materials!)
		if (terrain.has(TerrainTrait.SPIRED) && kind.category() != BiomeKind.Category.OCEAN) {
			step2.add(suite.stoneSpire().toString());
		}
		if (terrain.has(TerrainTrait.KARSTIC) || terrain.has(TerrainTrait.ERODED) || terrain.has(TerrainTrait.CRATERED)) {
			step2.add(suite.stoneBoulder().toString());
		}

		// Rich per-BiomeKind ecology using verified 26.4-pre-1 features
		switch (kind) {
			// --- Grasslands ---
			case PLAINS -> {
				step2.add(suite.stoneBoulder().toString());
				step9.add("minecraft:trees_plains");
				step9.add("minecraft:flower_plain");
				step9.add("minecraft:patch_grass_plain");
				step9.add("minecraft:patch_tall_grass_2");
				step9.add("minecraft:patch_sunflower");
				step9.add("minecraft:patch_pumpkin");
			}
			case MEADOW -> {
				step9.add("minecraft:trees_meadow");
				step9.add("minecraft:flower_meadow");
				step9.add("minecraft:wildflowers_meadow");
				step9.add("minecraft:patch_grass_meadow");
				step9.add("minecraft:patch_tall_grass");
			}
			case PRAIRIE -> {
				step9.add("minecraft:trees_plains");
				step9.add("minecraft:flower_plains");
				step9.add("minecraft:patch_grass_plain");
				step9.add("minecraft:patch_tall_grass_2");
				step9.add("minecraft:patch_bush");
			}
			case STEPPE -> {
				step2.add(suite.stoneBoulder().toString());
				step9.add("minecraft:patch_grass_savanna");
				step9.add("minecraft:patch_dry_grass_badlands");
				step9.add("minecraft:patch_dead_bush");
			}
			case SAVANNA -> {
				step2.add(suite.stoneBoulder().toString());
				step9.add("minecraft:trees_savanna");
				step9.add("minecraft:patch_grass_savanna");
				step9.add("minecraft:patch_tall_grass");
				step9.add("minecraft:flower_warm");
			}
			case TUNDRA -> {
				step2.add(suite.iceCrevasse().toString());
				step2.add("minecraft:ice_patch");
				step9.add("minecraft:trees_snowy");
				step9.add("minecraft:patch_grass_normal");
				step9.add("minecraft:pile_snow");
			}
			case HEATH -> {
				step2.add(suite.stoneBoulder().toString());
				step9.add("minecraft:patch_bush");
				step9.add("minecraft:patch_large_fern");
				step9.add("minecraft:patch_berry_common");
				step9.add("minecraft:flower_default");
			}
			case ALPINE_MEADOW -> {
				step2.add(suite.stoneBoulder().toString());
				step9.add("minecraft:trees_grove");
				step9.add("minecraft:flower_meadow");
				step9.add("minecraft:wildflowers_meadow");
				step9.add("minecraft:patch_grass_meadow");
				step9.add("minecraft:patch_berry_rare");
			}

			// --- Forests ---
			case TEMPERATE_FOREST -> {
				step2.add(suite.stoneBoulder().toString());
				step9.add("minecraft:trees_birch_and_oak_leaf_litter");
				step9.add("minecraft:fallen_oak_tree");
				step9.add("minecraft:forest_flowers");
				step9.add("minecraft:wildflowers_birch_forest");
				step9.add("minecraft:patch_grass_forest");
				step9.add("minecraft:patch_leaf_litter");
				step9.add("minecraft:brown_mushroom_normal");
				step9.add("minecraft:red_mushroom_normal");
			}
			case BOREAL_FOREST -> {
				step2.add("minecraft:forest_rock");
				step2.add(suite.stoneBoulder().toString());
				step9.add("minecraft:trees_old_growth_pine_taiga");
				step9.add("minecraft:fallen_spruce_tree");
				step9.add("minecraft:patch_large_fern");
				step9.add("minecraft:patch_taiga_grass");
				step9.add("minecraft:patch_berry_common");
				step9.add("minecraft:brown_mushroom_taiga");
				step9.add("minecraft:red_mushroom_taiga");
			}
			case AUTUMN_FOREST -> {
				step2.add(suite.stoneBoulder().toString());
				step9.add("minecraft:orange_poplar");
				step9.add("minecraft:red_poplar");
				step9.add("minecraft:yellow_poplar");
				step9.add("minecraft:fallen_poplar_tree");
				step9.add("minecraft:patch_leaf_litter");
				step9.add("minecraft:patch_grass_forest");
				step9.add("minecraft:patch_pumpkin");
				step9.add("minecraft:brown_mushroom_normal");
			}
			case BLOSSOM_FOREST -> {
				step9.add("minecraft:trees_cherry");
				step9.add("minecraft:flower_cherry");
				step9.add("minecraft:flower_flower_forest");
				step9.add("minecraft:wildflowers_meadow");
				step9.add("minecraft:patch_grass_forest");
			}
			case DRY_FOREST -> {
				step2.add(suite.stoneBoulder().toString());
				step9.add("minecraft:trees_windswept_savanna");
				step9.add("minecraft:patch_grass_savanna");
				step9.add("minecraft:patch_dry_grass_badlands");
				step9.add("minecraft:patch_bush");
			}
			case RAINFOREST -> {
				step9.add("minecraft:trees_jungle");
				step9.add("minecraft:fallen_jungle_tree");
				step9.add("minecraft:bamboo_light");
				step9.add("minecraft:patch_grass_jungle");
				step9.add("minecraft:patch_large_fern");
				step9.add("minecraft:patch_melon");
				step9.add("minecraft:vines");
				step9.add("minecraft:flower_warm");
			}
			case MANGROVE_FOREST -> {
				step6.add("minecraft:disk_clay");
				step9.add("minecraft:trees_mangrove");
				step9.add("minecraft:patch_grass_normal");
				step9.add("minecraft:patch_waterlily");
				step9.add("minecraft:patch_firefly_bush_near_water_swamp");
				step9.add("minecraft:seagrass_swamp");
			}
			case FLOODED_FOREST -> {
				step6.add("minecraft:disk_clay");
				step9.add("minecraft:trees_swamp");
				step9.add("minecraft:patch_waterlily");
				step9.add("minecraft:patch_sugar_cane_swamp");
				step9.add("minecraft:patch_firefly_bush_swamp");
				step9.add("minecraft:vines");
			}
			case SHADOW_FOREST -> {
				step2.add(suite.stoneBoulder().toString());
				step9.add("minecraft:dark_forest_vegetation");
				step9.add("minecraft:pale_moss_patch");
				step9.add("minecraft:pale_garden_flowers");
				step9.add("minecraft:patch_leaf_litter");
				step9.add("minecraft:brown_mushroom_old_growth");
				step9.add("minecraft:red_mushroom_old_growth");
			}
			case LUMINOUS_FOREST -> {
				step2.add(suite.crystalSpire().toString());
				step7.add("minecraft:amethyst_geode");
				step9.add("minecraft:trees_dappled_forest");
				step9.add("minecraft:spore_blossom");
				step9.add("minecraft:patch_firefly_bush_near_water");
				step9.add("minecraft:flower_flower_forest");
				step9.add("minecraft:patch_grass_forest");
			}
			case FUNGAL_FOREST -> {
				step9.add("minecraft:mushroom_island_vegetation");
				step9.add("minecraft:warped_fungi");
				step9.add("minecraft:brown_mushroom_old_growth");
				step9.add("minecraft:red_mushroom_old_growth");
				step9.add("minecraft:patch_grass_normal");
			}

			// --- Wetlands ---
			case SWAMP -> {
				step6.add("minecraft:disk_clay");
				step9.add("minecraft:trees_swamp");
				step9.add("minecraft:flower_swamp");
				step9.add("minecraft:patch_waterlily");
				step9.add("minecraft:patch_sugar_cane_swamp");
				step9.add("minecraft:patch_firefly_bush_swamp");
				step9.add("minecraft:brown_mushroom_swamp");
				step9.add("minecraft:red_mushroom_swamp");
				step9.add("minecraft:seagrass_swamp");
			}
			case MARSH -> {
				step6.add("minecraft:disk_clay");
				step9.add("minecraft:patch_grass_normal");
				step9.add("minecraft:patch_tall_grass");
				step9.add("minecraft:patch_waterlily");
				step9.add("minecraft:patch_sugar_cane");
				step9.add("minecraft:patch_firefly_bush_near_water");
				step9.add("minecraft:seagrass_swamp");
			}
			case FEN -> {
				step6.add("minecraft:disk_clay");
				step9.add("minecraft:flower_swamp");
				step9.add("minecraft:patch_large_fern");
				step9.add("minecraft:patch_waterlily");
				step9.add("minecraft:patch_firefly_bush_near_water");
				step9.add("minecraft:brown_mushroom_swamp");
			}
			case BOG -> {
				step2.add(suite.stoneBoulder().toString());
				step6.add("minecraft:disk_clay");
				step9.add("minecraft:pale_moss_patch");
				step9.add("minecraft:patch_waterlily");
				step9.add("minecraft:brown_mushroom_swamp");
				step9.add("minecraft:red_mushroom_swamp");
				step9.add("minecraft:patch_firefly_bush_swamp");
			}

			// --- Arid & Barren ---
			case SAND_DESERT -> {
				step5.add("minecraft:desert_well");
				step5.add("minecraft:fossil_upper");
				step6.add("minecraft:ore_copper");
				step9.add("minecraft:patch_cactus_desert");
				step9.add("minecraft:patch_dead_bush_2");
				step9.add("minecraft:patch_dry_grass_desert");
				step9.add("minecraft:patch_sugar_cane_desert");
			}
			case ROCK_DESERT -> {
				step2.add(suite.stoneBoulder().toString());
				step2.add(suite.stoneSpire().toString());
				step5.add("minecraft:fossil_upper");
				step6.add("minecraft:ore_copper");
				step9.add("minecraft:patch_dead_bush");
				step9.add("minecraft:patch_dry_grass_desert");
				step9.add("minecraft:patch_cactus");
			}
			case BADLANDS -> {
				step2.add(suite.stoneSpire().toString());
				step6.add("minecraft:ore_gold_extra");
				step9.add("minecraft:trees_badlands");
				step9.add("minecraft:patch_grass_badlands");
				step9.add("minecraft:patch_dry_grass_badlands");
				step9.add("minecraft:patch_dead_bush_badlands");
				step9.add("minecraft:patch_cactus_decorated");
			}
			case SALT_FLATS -> {
				step2.add(suite.crystalSpire().toString());
				step6.add("minecraft:ore_copper");
				step9.add("minecraft:patch_dead_bush");
			}
			case ASH_BARRENS -> {
				step2.add(suite.basaltCluster().toString());
				step5.add("minecraft:sulfur_spike_cluster");
				step7.add("minecraft:basalt_blobs");
				step9.add("minecraft:patch_dead_bush");
				step9.add("minecraft:patch_red_shrub");
			}
			case GLASS_FIELDS -> {
				step2.add(suite.crystalSpire().toString());
				step2.add(suite.stoneSpire().toString());
				step7.add("minecraft:amethyst_geode");
				step9.add("minecraft:patch_dead_bush");
			}

			// --- Rocky & Alpine ---
			case STONY_BARRENS -> {
				step2.add(suite.stoneBoulder().toString());
				step2.add(suite.stoneSpire().toString());
				step6.add("minecraft:ore_copper_large");
				step6.add("minecraft:ore_emerald");
				step9.add("minecraft:patch_grass_badlands");
			}
			case ALPINE -> {
				step2.add(suite.iceCrevasse().toString());
				step2.add("minecraft:ice_spike");
				step2.add(suite.stoneBoulder().toString());
				step6.add("minecraft:ore_emerald");
				step7.add("minecraft:icicle_cluster");
				step7.add("minecraft:ice_crystals");
				step9.add("minecraft:pile_snow");
				step9.add("minecraft:snow_layers");
			}
			case VOLCANIC_HIGHLANDS -> {
				step2.add(suite.basaltCluster().toString());
				step2.add(suite.stoneSpire().toString());
				step5.add("minecraft:sulfur_spike_cluster");
				step5.add("minecraft:spring_lava");
				step6.add("minecraft:ore_magma");
				step7.add("minecraft:basalt_blobs");
				step7.add("minecraft:blackstone_blobs");
			}

			// --- Coasts & Freshwater ---
			case BEACH -> {
				step6.add("minecraft:disk_sand");
				step6.add("minecraft:disk_clay");
				step9.add("minecraft:patch_sugar_cane");
				step9.add("minecraft:seagrass_normal");
			}
			case ROCKY_COAST -> {
				step2.add(suite.stoneBoulder().toString());
				step6.add("minecraft:disk_gravel");
				step9.add("minecraft:seagrass_cold");
			}
			case DUNE_COAST -> {
				step6.add("minecraft:disk_sand");
				step9.add("minecraft:patch_dry_grass_desert");
				step9.add("minecraft:patch_dead_bush");
				step9.add("minecraft:seagrass_warm");
			}
			case RIVER -> {
				step6.add("minecraft:disk_sand");
				step6.add("minecraft:disk_clay");
				step6.add("minecraft:disk_gravel");
				step9.add("minecraft:seagrass_river");
				step9.add("minecraft:patch_sugar_cane");
				step9.add("minecraft:patch_firefly_bush_near_water");
			}
			case LAKE -> {
				step6.add("minecraft:disk_sand");
				step6.add("minecraft:disk_clay");
				step9.add("minecraft:seagrass_river");
				step9.add("minecraft:patch_waterlily");
				step9.add("minecraft:patch_sugar_cane");
			}

			// --- Oceans ---
			case TEMPERATE_OCEAN -> {
				step6.add("minecraft:disk_sand");
				step6.add("minecraft:disk_gravel");
				step9.add("minecraft:seagrass_normal");
				step9.add("minecraft:kelp_cold");
			}
			case TROPICAL_OCEAN -> {
				step6.add("minecraft:disk_sand");
				step9.add("minecraft:seagrass_warm");
				step9.add("minecraft:kelp_warm");
				step9.add("minecraft:sea_pickle");
			}
			case FROZEN_OCEAN -> {
				step2.add("minecraft:iceberg_packed");
				step2.add("minecraft:iceberg_blue");
				step2.add("minecraft:blue_ice");
				step6.add("minecraft:disk_gravel");
				step9.add("minecraft:seagrass_cold");
			}
			case DEEP_OCEAN -> {
				step6.add("minecraft:disk_gravel");
				step7.add("minecraft:underwater_magma");
				step9.add("minecraft:seagrass_deep_cold");
				step9.add("minecraft:kelp_cold");
			}
			case REEF -> {
				step6.add("minecraft:disk_sand");
				step9.add("minecraft:warm_ocean_vegetation");
				step9.add("minecraft:seagrass_warm");
				step9.add("minecraft:sea_pickle");
				step9.add("minecraft:kelp_warm");
			}
			case KELP_SEA -> {
				step6.add("minecraft:disk_sand");
				step6.add("minecraft:disk_gravel");
				step9.add("minecraft:kelp_cold");
				step9.add("minecraft:seagrass_deep_cold");
			}
			case BRINE_SEA -> {
				step5.add("minecraft:sulfur_pool");
				step6.add("minecraft:disk_gravel");
				step7.add("minecraft:underwater_magma");
			}
			case ABYSSAL_SEA -> {
				step2.add(suite.obsidianSpire().toString());
				step6.add("minecraft:disk_gravel");
				step7.add("minecraft:underwater_magma");
				step9.add("minecraft:seagrass_deep_cold");
			}

			// --- Subterranean Caves ---
			case LUSH_CAVES -> {
				step7.add("minecraft:lush_caves_ceiling_vegetation");
				step7.add("minecraft:cave_vines");
				step7.add("minecraft:lush_caves_clay");
				step7.add("minecraft:lush_caves_vegetation");
				step7.add("minecraft:rooted_azalea_tree");
				step7.add("minecraft:spore_blossom");
				step7.add("minecraft:classic_vines_cave_feature");
			}
			case ROOT_CAVES -> {
				step7.add("minecraft:lush_caves_ceiling_vegetation");
				step7.add("minecraft:lush_caves_vegetation");
				step7.add("minecraft:rooted_azalea_tree");
				step7.add("minecraft:cave_vines");
				step9.add("minecraft:brown_mushroom_normal");
			}
			case DRIPSTONE_CAVES -> {
				step2.add(suite.stoneBoulder().toString());
				step6.add("minecraft:ore_copper_large");
				step7.add("minecraft:large_dripstone");
				step7.add("minecraft:dripstone_cluster");
				step7.add("minecraft:pointed_dripstone");
			}
			case CRYSTAL_CAVES -> {
				step2.add(suite.crystalSpire().toString());
				step7.add("minecraft:amethyst_geode");
				step7.add("minecraft:ice_crystals");
				step7.add("minecraft:glowstone");
			}
			case GEODE_GARDEN -> {
				step2.add(suite.crystalSpire().toString());
				step7.add("minecraft:amethyst_geode");
				step7.add("minecraft:lush_caves_vegetation");
				step7.add("minecraft:spore_blossom");
				step7.add("minecraft:glowstone");
			}
			case FUNGAL_CAVES -> {
				step7.add("minecraft:lush_caves_ceiling_vegetation");
				step9.add("minecraft:mushroom_island_vegetation");
				step9.add("minecraft:warped_fungi");
				step9.add("minecraft:crimson_fungi");
				step9.add("minecraft:brown_mushroom_nether");
				step9.add("minecraft:red_mushroom_nether");
			}
			case SHADOW_CAVES -> {
				step2.add(suite.obsidianSpire().toString());
				step7.add("minecraft:sculk_vein");
				step7.add("minecraft:sculk_patch_deep_dark");
			}

			// --- Volcanic & Infernal ---
			case BASALT_FIELDS -> {
				step2.add(suite.basaltCluster().toString());
				step5.add("minecraft:large_basalt_columns");
				step5.add("minecraft:small_basalt_columns");
				step5.add("minecraft:spring_delta");
				step6.add("minecraft:ore_magma");
				step7.add("minecraft:basalt_blobs");
				step7.add("minecraft:blackstone_blobs");
				step7.add("minecraft:glowstone");
			}
			case BRIMSTONE_BARRENS -> {
				step2.add(suite.basaltCluster().toString());
				step5.add("minecraft:sulfur_pool");
				step5.add("minecraft:sulfur_spike_cluster");
				step5.add("minecraft:rooted_sulfur_spring");
				step6.add("minecraft:ore_magma");
				step6.add("minecraft:ore_quartz_nether");
				step7.add("minecraft:glowstone");
				step9.add("minecraft:patch_fire");
			}
			case LAVA_DELTAS -> {
				step2.add(suite.lavaDelta().toString());
				step2.add(suite.basaltCluster().toString());
				step5.add("minecraft:delta");
				step5.add("minecraft:small_basalt_columns");
				step5.add("minecraft:spring_delta");
				step6.add("minecraft:ore_magma");
				step7.add("minecraft:basalt_blobs");
			}
			case EMBER_WASTES -> {
				step2.add(suite.lavaDelta().toString());
				step5.add("minecraft:spring_lava");
				step6.add("minecraft:ore_magma");
				step6.add("minecraft:ore_quartz_nether");
				step7.add("minecraft:glowstone");
				step7.add("minecraft:glowstone_extra");
				step9.add("minecraft:patch_fire");
				step9.add("minecraft:patch_soul_fire");
				step9.add("minecraft:crimson_fungi");
				step9.add("minecraft:patch_crimson_roots");
			}

			// --- Exotic & Void ---
			case ASTRAL_MEADOW -> {
				step2.add(suite.crystalSpire().toString());
				step7.add("minecraft:amethyst_geode");
				step9.add("minecraft:flower_meadow");
				step9.add("minecraft:wildflowers_meadow");
				step9.add("minecraft:patch_grass_meadow");
				step9.add("minecraft:patch_firefly_bush_near_water");
			}
			case CHORUS_WASTES -> {
				step2.add(suite.obsidianSpire().toString());
				step9.add("minecraft:chorus_plant");
			}
			case VOID_WASTES -> {
				step2.add(suite.obsidianSpire().toString());
				step2.add(suite.stoneSpire().toString());
				step9.add("minecraft:chorus_plant");
			}
			case OBSIDIAN_FIELDS -> {
				step2.add(suite.obsidianSpire().toString());
				step2.add(suite.basaltCluster().toString());
				step7.add("minecraft:blackstone_blobs");
				step7.add("minecraft:amethyst_geode");
			}
			case CRYSTAL_GARDEN -> {
				step2.add(suite.crystalSpire().toString());
				step2.add(suite.stoneSpire().toString());
				step7.add("minecraft:amethyst_geode");
				step7.add("minecraft:ice_crystals");
				step9.add("minecraft:flower_cherry");
				step9.add("minecraft:spore_blossom");
				step9.add("minecraft:patch_grass_normal");
			}

			// --- Newer worlds ---
			case GLACIER -> {
				step2.add(suite.iceCrevasse().toString());
				step2.add("minecraft:ice_spike");
				step2.add("minecraft:ice_patch");
				step7.add("minecraft:blue_ice");
				step9.add("minecraft:pile_ice");
			}
			case DRY_SEABED -> {
				step2.add(suite.stoneBoulder().toString());
				step7.add("minecraft:fossil_upper");
				step7.add("minecraft:fossil_lower");
				step9.add("minecraft:patch_dead_bush");
			}
			case LUNAR_REGOLITH -> {
				step2.add(suite.stoneBoulder().toString());
				step7.add("minecraft:amethyst_geode");
			}
			case CLOUD_FIELDS -> {
				step9.add("minecraft:flower_meadow");
				step9.add("minecraft:patch_grass_meadow");
			}
			case LIMINAL_HALLS, POOLROOMS, LIGHTS_OUT, PARKING_LEVEL, PIPE_WORKS,
					SERVER_VAULTS, ATRIUM_MALL, ARCHIVE_STACKS, LIMINAL_HOTEL -> {
				// Nothing grows in the halls; their lights, pools and props come from the fixtures below
			}
		}

		// Natural geological & ecological landmark features (strictly ordered per step to prevent cycle conflicts)
		if (kind == BiomeKind.STONY_BARRENS || kind == BiomeKind.BADLANDS || kind == BiomeKind.ROCK_DESERT
				|| kind == BiomeKind.DRY_SEABED || kind == BiomeKind.ALPINE) {
			step2.add(suite.stoneArch().toString());
		}
		if (kind == BiomeKind.GLACIER || kind == BiomeKind.TUNDRA || kind == BiomeKind.ALPINE
				|| kind == BiomeKind.FROZEN_OCEAN) {
			step2.add(suite.iceArch().toString());
		}
		if (kind == BiomeKind.DRY_SEABED || kind == BiomeKind.SALT_FLATS || kind == BiomeKind.ASH_BARRENS
				|| kind == BiomeKind.ABYSSAL_SEA || kind == BiomeKind.DEEP_OCEAN) {
			step2.add(suite.seabedFossil().toString());
		}
		if (kind == BiomeKind.LUNAR_REGOLITH || kind == BiomeKind.VOID_WASTES || kind == BiomeKind.OBSIDIAN_FIELDS
				|| kind == BiomeKind.SAND_DESERT || kind == BiomeKind.ROCK_DESERT
				|| kind == BiomeKind.ASH_BARRENS || kind == BiomeKind.SALT_FLATS) {
			step2.add(suite.impactMeteor().toString());
		}
		if (kind.category() == BiomeKind.Category.VOLCANIC || kind == BiomeKind.VOLCANIC_HIGHLANDS) {
			step5.add(suite.fumarole().toString());
		}
		if (kind == BiomeKind.ALPINE || kind == BiomeKind.TUNDRA || kind == BiomeKind.VOLCANIC_HIGHLANDS
				|| kind == BiomeKind.BASALT_FIELDS || kind == BiomeKind.STONY_BARRENS) {
			step5.add(suite.hotSpring().toString());
		}
		if (kind == BiomeKind.SAND_DESERT || kind == BiomeKind.ROCK_DESERT || kind == BiomeKind.DUNE_COAST
				|| kind == BiomeKind.BADLANDS) {
			step5.add(suite.oasisPool().toString());
		}
		if ((kind.category() == BiomeKind.Category.FOREST || kind.category() == BiomeKind.Category.WETLAND)
				&& !kind.barren()) {
			step9.add(suite.fallenLog().toString());
		}
		if (kind == BiomeKind.FUNGAL_FOREST || kind == BiomeKind.FUNGAL_CAVES || kind == BiomeKind.LUMINOUS_FOREST
				|| kind == BiomeKind.SHADOW_FOREST || kind == BiomeKind.SWAMP || kind == BiomeKind.BOG) {
			step9.add(suite.giantGlowingMushroom().toString());
		}
		boolean overhangShape = terrain.shape() == TerrainShape.CEILING
				|| terrain.shape() == TerrainShape.CAVERNOUS
				|| terrain.shape() == TerrainShape.INTERIOR
				|| terrain.shape() == TerrainShape.FLOATING_ISLANDS
				|| terrain.shape() == TerrainShape.MEGAFLORA;
		if (kind == BiomeKind.LUSH_CAVES || kind == BiomeKind.ROOT_CAVES || kind == BiomeKind.RAINFOREST
				|| kind == BiomeKind.MANGROVE_FOREST || kind == BiomeKind.FLOODED_FOREST
				|| kind == BiomeKind.LUMINOUS_FOREST
				|| (overhangShape && !kind.barren() && (kind.category() == BiomeKind.Category.FOREST
				|| kind.category() == BiomeKind.Category.CAVE))) {
			step9.add(suite.hangingVineCurtain().toString());
		}

		if (fixturesFeatureId != null) {
			step10.add(fixturesFeatureId.toString());
		}

		// Replace vanilla trees with this dimension's custom material tree guild when enabled
		if (customTreeFeatureId != null) {
			if (replaceVanillaTrees) {
				step9.removeIf(CUSTOM_TREE_REPLACED_VANILLA_FEATURES::contains);
			}
			step9.add(customTreeFeatureId.toString());
		}

		// Emit every step in globally deterministic lexicographical order per step
		// (prevents cross-biome DAG cycles in FeatureSorter!)
		emitStep(gen, 2, step2);
		emitStep(gen, 3, step3);
		emitStep(gen, 5, step5);
		emitStep(gen, 6, step6);
		emitStep(gen, 7, step7);
		emitStep(gen, 9, step9);
		emitStep(gen, 10, step10);
	}

	private static void emitStep(Biome.Generation gen, int step, Set<String> featureIds) {
		if (featureIds.isEmpty()) return;
		List<String> sorted = new ArrayList<>(featureIds);
		Collections.sort(sorted);
		for (String idStr : sorted) {
			gen.addFeature(step, Identifier.parse(idStr));
		}
	}

	// ---------------------------------------------------------------------
	// Rich Biome-Specific Mob Ecosystems
	// ---------------------------------------------------------------------

	static void populateSpawns(Biome.SpawnSettings spawn, BiomeKind kind) {
		// Ambient cave bats in enclosed/cave/forest/rocky places
		if (kind.category() == BiomeKind.Category.CAVE || kind.category() == BiomeKind.Category.FOREST
				|| kind.category() == BiomeKind.Category.ROCKY) {
			spawn.addSpawner("ambient", vanillaId("bat"), 10, 4, 8);
		}

		switch (kind.category()) {
			case FOREST -> {
				spawn.addSpawner("creature", vanillaId("pig"), 10, 2, 4)
						.addSpawner("creature", vanillaId("chicken"), 10, 2, 4)
						.addSpawner("creature", vanillaId("cow"), 8, 2, 4);
				if (kind == BiomeKind.BOREAL_FOREST || kind == BiomeKind.AUTUMN_FOREST) {
					spawn.addSpawner("creature", vanillaId("wolf"), 8, 2, 4)
							.addSpawner("creature", vanillaId("fox"), 8, 2, 4)
							.addSpawner("creature", vanillaId("rabbit"), 6, 2, 3);
				} else if (kind == BiomeKind.RAINFOREST) {
					spawn.addSpawner("creature", vanillaId("parrot"), 24, 1, 3)
							.addSpawner("creature", vanillaId("ocelot"), 4, 1, 2)
							.addSpawner("creature", vanillaId("panda"), 3, 1, 2);
				} else if (kind == BiomeKind.BLOSSOM_FOREST || kind == BiomeKind.LUMINOUS_FOREST) {
					spawn.addSpawner("creature", vanillaId("bee"), 10, 2, 4)
							.addSpawner("creature", vanillaId("rabbit"), 6, 2, 3);
				} else if (kind == BiomeKind.MANGROVE_FOREST || kind == BiomeKind.FLOODED_FOREST) {
					spawn.addSpawner("creature", vanillaId("frog"), 12, 2, 5)
							.addSpawner("water_ambient", vanillaId("tropical_fish"), 16, 4, 8);
				} else if (kind == BiomeKind.FUNGAL_FOREST) {
					spawn.addSpawner("creature", vanillaId("mooshroom"), 8, 2, 5);
				}
				addStandardOverworldMonsters(spawn, kind == BiomeKind.SHADOW_FOREST);
			}
			case GRASSLAND -> {
				spawn.addSpawner("creature", vanillaId("sheep"), 12, 2, 4)
						.addSpawner("creature", vanillaId("cow"), 8, 2, 4);
				if (kind == BiomeKind.PLAINS || kind == BiomeKind.PRAIRIE) {
					spawn.addSpawner("creature", vanillaId("horse"), 6, 2, 5)
							.addSpawner("creature", vanillaId("donkey"), 2, 1, 3);
				} else if (kind == BiomeKind.MEADOW || kind == BiomeKind.ALPINE_MEADOW) {
					spawn.addSpawner("creature", vanillaId("bee"), 10, 2, 4)
							.addSpawner("creature", vanillaId("rabbit"), 8, 2, 3)
							.addSpawner("creature", vanillaId("goat"), 6, 1, 3);
				} else if (kind == BiomeKind.SAVANNA || kind == BiomeKind.STEPPE) {
					spawn.addSpawner("creature", vanillaId("armadillo"), 8, 2, 3)
							.addSpawner("creature", vanillaId("llama"), 6, 2, 4);
				} else if (kind == BiomeKind.TUNDRA) {
					spawn.addSpawner("creature", vanillaId("rabbit"), 10, 2, 3)
							.addSpawner("creature", vanillaId("polar_bear"), 3, 1, 2)
							.addSpawner("creature", vanillaId("fox"), 6, 2, 3);
				}
				if (kind == BiomeKind.TUNDRA) {
					spawn.addSpawner("monster", vanillaId("stray"), 80, 2, 4)
							.addSpawner("monster", vanillaId("zombie"), 60, 2, 4)
							.addSpawner("monster", vanillaId("spider"), 60, 2, 3);
				} else {
					addStandardOverworldMonsters(spawn, false);
				}
			}
			case WETLAND -> {
				spawn.addSpawner("creature", vanillaId("frog"), 14, 2, 5)
						.addSpawner("creature", vanillaId("pig"), 6, 2, 4)
						.addSpawner("monster", vanillaId("slime"), 30, 1, 2)
						.addSpawner("monster", vanillaId("bogged"), 45, 2, 4)
						.addSpawner("monster", vanillaId("witch"), 8, 1, 1);
				addStandardOverworldMonsters(spawn, false);
			}
			case ARID -> {
				spawn.addSpawner("creature", vanillaId("rabbit"), 8, 2, 3);
				if (kind == BiomeKind.SAND_DESERT) {
					spawn.addSpawner("creature", vanillaId("camel"), 3, 1, 2);
				}
				spawn.addSpawner("monster", vanillaId("husk"), 90, 3, 4)
						.addSpawner("monster", vanillaId("skeleton"), 75, 2, 4)
						.addSpawner("monster", vanillaId("spider"), 65, 2, 3)
						.addSpawner("monster", vanillaId("creeper"), 55, 1, 2);
			}
			case ROCKY -> {
				if (kind == BiomeKind.ALPINE) {
					spawn.addSpawner("creature", vanillaId("goat"), 10, 2, 4)
							.addSpawner("monster", vanillaId("stray"), 75, 2, 4);
				} else {
					spawn.addSpawner("creature", vanillaId("goat"), 6, 1, 3)
							.addSpawner("creature", vanillaId("llama"), 5, 2, 4);
				}
				addStandardOverworldMonsters(spawn, false);
			}
			case COAST -> {
				if (kind == BiomeKind.BEACH || kind == BiomeKind.DUNE_COAST) {
					spawn.addSpawner("creature", vanillaId("turtle"), 8, 2, 5);
				}
				addStandardOverworldMonsters(spawn, false);
			}
			case FRESHWATER -> {
				spawn.addSpawner("water_creature", vanillaId("squid"), 4, 1, 4)
						.addSpawner("water_ambient", vanillaId("salmon"), 12, 2, 5)
						.addSpawner("monster", vanillaId("drowned"), 60, 1, 3);
			}
			case OCEAN -> {
				if (kind == BiomeKind.REEF || kind == BiomeKind.TROPICAL_OCEAN) {
					spawn.addSpawner("water_ambient", vanillaId("tropical_fish"), 28, 6, 10)
							.addSpawner("water_ambient", vanillaId("pufferfish"), 12, 1, 3)
							.addSpawner("water_creature", vanillaId("dolphin"), 4, 1, 2)
							.addSpawner("water_creature", vanillaId("squid"), 6, 1, 4);
				} else if (kind == BiomeKind.FROZEN_OCEAN) {
					spawn.addSpawner("creature", vanillaId("polar_bear"), 3, 1, 2)
							.addSpawner("water_ambient", vanillaId("salmon"), 12, 2, 5)
							.addSpawner("water_creature", vanillaId("squid"), 4, 1, 3);
				} else if (kind == BiomeKind.ABYSSAL_SEA || kind == BiomeKind.DEEP_OCEAN) {
					spawn.addSpawner("underground_water_creature", vanillaId("glow_squid"), 12, 2, 5)
							.addSpawner("water_creature", vanillaId("squid"), 6, 1, 4);
				} else {
					spawn.addSpawner("water_ambient", vanillaId("cod"), 15, 3, 6)
							.addSpawner("water_creature", vanillaId("squid"), 6, 1, 4)
							.addSpawner("water_creature", vanillaId("dolphin"), 2, 1, 2);
				}
				spawn.addSpawner("monster", vanillaId("drowned"), 70, 1, 3);
			}
			case CAVE -> {
				if (kind == BiomeKind.LUSH_CAVES || kind == BiomeKind.ROOT_CAVES) {
					spawn.addSpawner("axolotls", vanillaId("axolotl"), 12, 2, 5)
							.addSpawner("water_ambient", vanillaId("tropical_fish"), 18, 4, 8);
				}
				spawn.addSpawner("underground_water_creature", vanillaId("glow_squid"), 10, 2, 5);
				if (kind != BiomeKind.SHADOW_CAVES) {
					addStandardOverworldMonsters(spawn, false);
				}
			}
			case VOLCANIC -> {
				spawn.addSpawner("creature", vanillaId("strider"), 30, 1, 3)
						.addSpawner("monster", vanillaId("magma_cube"), 60, 2, 4)
						.addSpawner("monster", vanillaId("zombified_piglin"), 55, 2, 4)
						.addSpawner("monster", vanillaId("ghast"), 16, 1, 2)
						.addSpawner("monster", vanillaId("piglin"), 20, 2, 4);
			}
			case EXOTIC -> {
				spawn.addSpawner("monster", vanillaId("enderman"), 70, 2, 4);
				if (kind == BiomeKind.ASTRAL_MEADOW || kind == BiomeKind.CRYSTAL_GARDEN) {
					spawn.addSpawner("creature", vanillaId("bee"), 8, 2, 4)
							.addSpawner("underground_water_creature", vanillaId("glow_squid"), 8, 2, 4);
				} else {
					spawn.addSpawner("monster", vanillaId("phantom"), 10, 1, 2);
				}
			}
		}
	}

	private static void addStandardOverworldMonsters(Biome.SpawnSettings spawn, boolean spooky) {
		spawn.addSpawner("monster", vanillaId("zombie"), 90, 3, 4)
				.addSpawner("monster", vanillaId("skeleton"), 85, 2, 4)
				.addSpawner("monster", vanillaId("spider"), 80, 2, 3)
				.addSpawner("monster", vanillaId("creeper"), 75, 1, 3)
				.addSpawner("monster", vanillaId("enderman"), spooky ? 25 : 10, 1, 3);
		if (spooky) {
			spawn.addSpawner("monster", vanillaId("witch"), 12, 1, 2);
		}
	}
}
