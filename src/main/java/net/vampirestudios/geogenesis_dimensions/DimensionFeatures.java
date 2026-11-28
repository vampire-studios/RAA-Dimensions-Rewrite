package net.vampirestudios.geogenesis_dimensions;

import com.mojang.serialization.Codec;
import com.mojang.serialization.Dynamic;
import com.mojang.serialization.JavaOps;
import net.minecraft.resources.Identifier;
import net.minecraft.world.level.levelgen.feature.foliageplacers.FoliagePlacer;
import net.minecraft.world.level.levelgen.feature.treedecorators.TreeDecorator;
import net.minecraft.world.level.levelgen.feature.trunkplacers.TrunkPlacer;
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
import net.vampirestudios.geogenesis_dimensions.material.MaterialAssignment;
import net.vampirestudios.geogenesis_dimensions.tree.CrownBranchingTrunkPlacer;
import net.vampirestudios.geogenesis_dimensions.tree.DomeFoliagePlacer;
import net.vampirestudios.geogenesis_dimensions.tree.LeafSupportDecorator;
import net.vampirestudios.geogenesis_dimensions.tree.TieredFoliagePlacer;
import net.vampirestudios.geogenesis_dimensions.tree.TwistingTrunkPlacer;
import net.vampirestudios.geogenesis_dimensions.tree.WeepingFoliagePlacer;
import net.vampirestudios.packwright.api.RuntimeResourcePack;
import net.vampirestudios.packwright.data.worldgen.IntProvider;
import net.vampirestudios.packwright.data.worldgen.WorldgenBlockState;
import net.vampirestudios.packwright.data.worldgen.feature.BlockStateProvider;
import net.vampirestudios.packwright.data.worldgen.feature.Feature;
import net.vampirestudios.packwright.data.worldgen.feature.Features;
import net.vampirestudios.packwright.data.worldgen.feature.PlacedFeature;
import net.vampirestudios.packwright.data.worldgen.feature.builders.TreeFeatureBuilder;
import net.vampirestudios.packwright.data.worldgen.feature.foliage.TreeFoliagePlacer;
import net.vampirestudios.packwright.data.worldgen.feature.tree.root.MangroveRootPlacement;
import net.vampirestudios.packwright.data.worldgen.feature.tree.root.TreeRootPlacer;
import net.vampirestudios.packwright.data.worldgen.feature.tree.size.TreeFeatureSize;

import java.util.ArrayList;
import java.util.EnumMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;

import static net.vampirestudios.geogenesis_dimensions.GeogenesisDimensions.modId;

/**
 * Registers dimension-specific trees and custom geological landmark features built
 * from each dimension's allocated wood, foliage, and stone materials.
 *
 * <p>Trees are grouped into ecological canopy roles (dense woodland, conifer, blossom,
 * spreading savanna, rooted wetland, sparse grassland, and multi-layer subterranean
 * {@code count_on_every_layer} trees so forests also grow inside caverns, dual-surface
 * worlds, and on every deck of layered dimensions).</p>
 */
final class DimensionFeatures {

	private static final String TREE_HEIGHTMAP = "MOTION_BLOCKING_NO_LEAVES";

	/** Furthest a leaf may be from a log (through other leaves); vanilla decays leaves past 6. */
	private static final int MAX_LEAF_DISTANCE = 5;
	private static final String SURFACE_HEIGHTMAP = "WORLD_SURFACE_WG";

	private static final PlacedFeature.Offset BLOCK_BELOW = new PlacedFeature.Offset(0, -1, 0);

	private static final List<Identifier> ADDITIONAL_TREE_GROUND = List.of(
			vanilla("grass_block"),
			vanilla("moss_block"),
			vanilla("mycelium"),
			vanilla("mud"),
			vanilla("clay")
	);

	private static final PlacedFeature.AnyOfPredicate VALID_TREE_GROUND =
			new PlacedFeature.AnyOfPredicate(List.of(
					new PlacedFeature.MatchingBlockTagPredicate("minecraft:dirt", BLOCK_BELOW),
					new PlacedFeature.MatchingBlocksPredicate(ADDITIONAL_TREE_GROUND, BLOCK_BELOW)
			));

	private static final PlacedFeature.BlockPredicate SOLID_GROUND_BELOW =
			PlacedFeature.BlockPredicate.hasSturdyFace(BLOCK_BELOW, "up");

	private DimensionFeatures() {
	}

	/**
	 * Ecological tree canopy guilds, allowing different biomes in the same dimension to
	 * display distinct custom tree silhouettes and densities using the dimension's own
	 * woods and leaves.
	 */
	enum TreeGuild {
		DENSE_WOODLAND(5),
		CONIFER(5),
		BLOSSOM(4),
		SPREADING_DRY(2),
		WETLAND_ROOTED(4),
		SPARSE_OPEN(1),
		SUBTERRANEAN_LAYER(3);

		final int baseCount;

		TreeGuild(int baseCount) {
			this.baseCount = baseCount;
		}
	}

	/**
	 * Complete set of custom placed features registered for one generated dimension.
	 */
	record DimensionFeatureSuite(
			Map<TreeGuild, Identifier> treesByGuild,
			Identifier stoneBoulder,
			Identifier stoneSpire,
			Identifier crystalSpire,
			Identifier obsidianSpire,
			Identifier basaltCluster,
			Identifier lavaDelta,
			Identifier iceCrevasse,
			Identifier fallenLog,
			Identifier fumarole,
			Identifier impactMeteor,
			Identifier giantGlowingMushroom,
			Identifier stoneArch,
			Identifier hotSpring,
			Identifier hangingVineCurtain,
			Identifier oasisPool,
			Identifier seabedFossil,
			Identifier iceArch
	) {
		Identifier treeFor(BiomeKind kind, boolean multiLayer) {
			if (treesByGuild.isEmpty()) return null;
			if (multiLayer) {
				return treesByGuild.get(TreeGuild.SUBTERRANEAN_LAYER);
			}
			TreeGuild guild = switch (kind) {
				case BOREAL_FOREST, ALPINE_MEADOW -> TreeGuild.CONIFER;
				case BLOSSOM_FOREST, ASTRAL_MEADOW, LUMINOUS_FOREST -> TreeGuild.BLOSSOM;
				case SAVANNA, DRY_FOREST, AUTUMN_FOREST -> TreeGuild.SPREADING_DRY;
				case SWAMP, MANGROVE_FOREST, FLOODED_FOREST, MARSH, FEN, BOG -> TreeGuild.WETLAND_ROOTED;
				case PLAINS, MEADOW, PRAIRIE, STEPPE, HEATH, TUNDRA -> TreeGuild.SPARSE_OPEN;
				case LUSH_CAVES, ROOT_CAVES, FUNGAL_CAVES -> TreeGuild.SUBTERRANEAN_LAYER;
				default -> TreeGuild.DENSE_WOODLAND;
			};
			return treesByGuild.get(guild);
		}
	}

	/**
	 * Legacy convenience entrypoint returning all registered custom tree placed features.
	 */
	static Identifier[] registerTrees(
			RuntimeResourcePack rrp,
			String uniqueSuffix,
			MaterialAssignment materials
	) {
		DimensionFeatureSuite suite = registerSuite(rrp, uniqueSuffix, TerrainShape.SURFACE, materials);
		return suite.treesByGuild().values().toArray(Identifier[]::new);
	}

	/**
	 * Registers all custom trees and custom material landmark features for one dimension.
	 */
	static DimensionFeatureSuite registerSuite(
			RuntimeResourcePack rrp,
			String uniqueSuffix,
			TerrainShape shape,
			MaterialAssignment materials
	) {
		Objects.requireNonNull(rrp, "rrp");
		Objects.requireNonNull(uniqueSuffix, "uniqueSuffix");
		Objects.requireNonNull(shape, "shape");
		Objects.requireNonNull(materials, "materials");
		if (uniqueSuffix.isBlank()) {
			throw new IllegalArgumentException("Feature suffix cannot be blank");
		}

		GeogenesisDimensionsConfig.TreeSettings treeSettings = GeogenesisDimensionsConfig.active().treeSettings();
		Map<TreeGuild, Identifier> treesByGuild = new EnumMap<>(TreeGuild.class);

		if (treeSettings.customTreesEnabled() && materials.woodIndices().length > 0) {
			int seedHash = uniqueSuffix.hashCode();
			for (TreeGuild guild : TreeGuild.values()) {
				Identifier placedId = registerGuildTreeSelector(
						rrp, uniqueSuffix, guild, materials, seedHash, treeSettings
				);
				if (placedId != null) {
					treesByGuild.put(guild, placedId);
				}
			}
		}

		boolean multiLayer = usesMultiLayerPlacement(shape);
		Identifier accentStone = MaterialAllocator.stoneBlockId(
				materials.hasAccentStones() ? materials.accentStone(0) : materials.deepStone()
		);
		Identifier altAccentStone = MaterialAllocator.stoneBlockId(
				materials.hasAccentStones() ? materials.accentStone(1) : materials.primaryStone()
		);

		Identifier stoneBoulder = registerBoulderFeature(rrp, uniqueSuffix + "_boulder", accentStone, multiLayer);
		Identifier stoneSpire = registerSpikeFeature(rrp, uniqueSuffix + "_stone_spire", altAccentStone, 3, multiLayer);
		Identifier crystalSpire = registerSpikeFeature(rrp, uniqueSuffix + "_crystal_spire", vanilla("amethyst_block"), 3, multiLayer);
		Identifier obsidianSpire = registerSpikeFeature(rrp, uniqueSuffix + "_obsidian_spire", vanilla("obsidian"), 4, multiLayer);
		Identifier basaltCluster = registerBasaltCluster(rrp, uniqueSuffix + "_basalt_cluster", vanilla("basalt"), multiLayer);
		Identifier lavaDelta = registerLavaDelta(rrp, uniqueSuffix + "_lava_delta", multiLayer);
		Identifier iceCrevasse = registerIceCrevasse(rrp, uniqueSuffix + "_ice_crevasse");
		Identifier primaryStone = MaterialAllocator.stoneBlockId(materials.primaryStone());
		Identifier primaryLog = materials.woodIndices().length > 0
				? MaterialAllocator.logBlockId(materials.primaryWood())
				: vanilla("oak_log");
		Identifier primaryLeaves = materials.leavesIndices().length > 0
				? MaterialAllocator.leavesBlockId(materials.leavesIndices()[0])
				: vanilla("oak_leaves");
		Identifier fallenLog = registerFallenLog(rrp, uniqueSuffix + "_fallen_log", primaryLog, multiLayer);
		Identifier fumarole = registerFumarole(rrp, uniqueSuffix + "_fumarole", accentStone, multiLayer);
		Identifier impactMeteor = registerImpactMeteor(rrp, uniqueSuffix + "_impact_meteor", primaryStone, multiLayer);
		Identifier giantGlowingMushroom = registerGiantGlowingMushroom(rrp, uniqueSuffix + "_glowing_mushroom", multiLayer);
		Identifier stoneArch = registerStoneArch(rrp, uniqueSuffix + "_stone_arch", primaryStone, accentStone, multiLayer);
		Identifier hotSpring = registerHotSpring(rrp, uniqueSuffix + "_hot_spring", primaryStone, accentStone, multiLayer);
		Identifier hangingVineCurtain = registerHangingVineCurtain(rrp, uniqueSuffix + "_vine_curtain", primaryLeaves, multiLayer);
		Identifier oasisPool = registerOasisPool(rrp, uniqueSuffix + "_oasis_pool", primaryLog, primaryLeaves, multiLayer);
		Identifier seabedFossil = registerSeabedFossil(rrp, uniqueSuffix + "_seabed_fossil", primaryStone, multiLayer);
		Identifier iceArch = registerIceArch(rrp, uniqueSuffix + "_ice_arch", multiLayer);

		return new DimensionFeatureSuite(
				treesByGuild,
				stoneBoulder,
				stoneSpire,
				crystalSpire,
				obsidianSpire,
				basaltCluster,
				lavaDelta,
				iceCrevasse,
				fallenLog,
				fumarole,
				impactMeteor,
				giantGlowingMushroom,
				stoneArch,
				hotSpring,
				hangingVineCurtain,
				oasisPool,
				seabedFossil,
				iceArch
		);
	}

	private static Identifier registerFallenLog(RuntimeResourcePack rrp, String key, Identifier logId, boolean multiLayer) {
		Identifier featId = id("feat_" + key);
		Identifier placedId = id("placed_" + key);
		rrp.addFeature(featId, Feature.of(FallenLogFeature.TYPE_ID.toString()).property("log", logId));
		PlacedFeature placed = PlacedFeature.placedReference(featId).rarityFilter(3);
		if (multiLayer) placed.countOnEveryLayer(1).biomeFilter();
		else placed.inSquare().heightmap(SURFACE_HEIGHTMAP).surfaceWaterDepthFilter(0).biomeFilter();
		rrp.addPlacedFeature(placedId, placed);
		return placedId;
	}

	private static Identifier registerFumarole(RuntimeResourcePack rrp, String key, Identifier stoneId, boolean multiLayer) {
		Identifier featId = id("feat_" + key);
		Identifier placedId = id("placed_" + key);
		rrp.addFeature(featId, Feature.of(FumaroleFeature.TYPE_ID.toString()).property("stone", stoneId));
		PlacedFeature placed = PlacedFeature.placedReference(featId).rarityFilter(5);
		if (multiLayer) placed.countOnEveryLayer(1).biomeFilter();
		else placed.inSquare().heightmap(SURFACE_HEIGHTMAP).surfaceWaterDepthFilter(0).biomeFilter();
		rrp.addPlacedFeature(placedId, placed);
		return placedId;
	}

	private static Identifier registerImpactMeteor(RuntimeResourcePack rrp, String key, Identifier rimStoneId, boolean multiLayer) {
		Identifier featId = id("feat_" + key);
		Identifier placedId = id("placed_" + key);
		rrp.addFeature(featId, Feature.of(ImpactMeteorFeature.TYPE_ID.toString()).property("rim_stone", rimStoneId));
		PlacedFeature placed = PlacedFeature.placedReference(featId).rarityFilter(16);
		if (multiLayer) placed.countOnEveryLayer(1).biomeFilter();
		else placed.inSquare().heightmap(SURFACE_HEIGHTMAP).surfaceWaterDepthFilter(0).biomeFilter();
		rrp.addPlacedFeature(placedId, placed);
		return placedId;
	}

	private static Identifier registerGiantGlowingMushroom(RuntimeResourcePack rrp, String key, boolean multiLayer) {
		Identifier featId = id("feat_" + key);
		Identifier placedId = id("placed_" + key);
		boolean warped = (key.hashCode() & 1) == 0;
		rrp.addFeature(featId, Feature.of(GiantGlowingMushroomFeature.TYPE_ID.toString())
				.property("cap", vanilla(warped ? "warped_wart_block" : "red_mushroom_block"))
				.property("gill_light", vanilla("shroomlight")));
		PlacedFeature placed = PlacedFeature.placedReference(featId).rarityFilter(3);
		if (multiLayer) placed.countOnEveryLayer(1).biomeFilter();
		else placed.inSquare().heightmap(SURFACE_HEIGHTMAP).surfaceWaterDepthFilter(1).biomeFilter();
		rrp.addPlacedFeature(placedId, placed);
		return placedId;
	}

	private static Identifier registerStoneArch(
			RuntimeResourcePack rrp, String key, Identifier stoneId, Identifier accentStoneId, boolean multiLayer) {
		Identifier featId = id("feat_" + key);
		Identifier placedId = id("placed_" + key);
		rrp.addFeature(featId, Feature.of(StoneArchFeature.TYPE_ID.toString())
				.property("stone", stoneId)
				.property("accent_stone", accentStoneId));
		PlacedFeature placed = PlacedFeature.placedReference(featId).rarityFilter(12);
		if (multiLayer) placed.countOnEveryLayer(1).biomeFilter();
		else placed.inSquare().heightmap(SURFACE_HEIGHTMAP).surfaceWaterDepthFilter(0).biomeFilter();
		rrp.addPlacedFeature(placedId, placed);
		return placedId;
	}

	private static Identifier registerHotSpring(
			RuntimeResourcePack rrp, String key, Identifier stoneId, Identifier accentStoneId, boolean multiLayer) {
		Identifier featId = id("feat_" + key);
		Identifier placedId = id("placed_" + key);
		rrp.addFeature(featId, Feature.of(HotSpringFeature.TYPE_ID.toString())
				.property("stone", stoneId)
				.property("accent_stone", accentStoneId));
		PlacedFeature placed = PlacedFeature.placedReference(featId).rarityFilter(10);
		if (multiLayer) placed.countOnEveryLayer(1).biomeFilter();
		else placed.inSquare().heightmap(SURFACE_HEIGHTMAP).surfaceWaterDepthFilter(0).biomeFilter();
		rrp.addPlacedFeature(placedId, placed);
		return placedId;
	}

	private static Identifier registerHangingVineCurtain(
			RuntimeResourcePack rrp, String key, Identifier leavesId, boolean multiLayer) {
		Identifier featId = id("feat_" + key);
		Identifier placedId = id("placed_" + key);
		rrp.addFeature(featId, Feature.of(HangingVineCurtainFeature.TYPE_ID.toString())
				.property("leaves", leavesId));
		PlacedFeature placed = PlacedFeature.placedReference(featId).rarityFilter(2);
		if (multiLayer) placed.countOnEveryLayer(2).biomeFilter();
		else placed.inSquare().heightmap(SURFACE_HEIGHTMAP).biomeFilter();
		rrp.addPlacedFeature(placedId, placed);
		return placedId;
	}

	private static Identifier registerOasisPool(
			RuntimeResourcePack rrp, String key, Identifier logId, Identifier leavesId, boolean multiLayer) {
		Identifier featId = id("feat_" + key);
		Identifier placedId = id("placed_" + key);
		rrp.addFeature(featId, Feature.of(OasisPoolFeature.TYPE_ID.toString())
				.property("log", logId)
				.property("leaves", leavesId));
		PlacedFeature placed = PlacedFeature.placedReference(featId).rarityFilter(14);
		if (multiLayer) placed.countOnEveryLayer(1).biomeFilter();
		else placed.inSquare().heightmap(SURFACE_HEIGHTMAP).surfaceWaterDepthFilter(0).biomeFilter();
		rrp.addPlacedFeature(placedId, placed);
		return placedId;
	}

	private static Identifier registerSeabedFossil(
			RuntimeResourcePack rrp, String key, Identifier stoneId, boolean multiLayer) {
		Identifier featId = id("feat_" + key);
		Identifier placedId = id("placed_" + key);
		rrp.addFeature(featId, Feature.of(SeabedFossilFeature.TYPE_ID.toString())
				.property("stone", stoneId));
		PlacedFeature placed = PlacedFeature.placedReference(featId).rarityFilter(14);
		if (multiLayer) placed.countOnEveryLayer(1).biomeFilter();
		else placed.inSquare().heightmap("OCEAN_FLOOR_WG").biomeFilter();
		rrp.addPlacedFeature(placedId, placed);
		return placedId;
	}

	private static Identifier registerIceArch(RuntimeResourcePack rrp, String key, boolean multiLayer) {
		Identifier featId = id("feat_" + key);
		Identifier placedId = id("placed_" + key);
		rrp.addFeature(featId, Feature.of(IceArchFeature.TYPE_ID.toString()));
		PlacedFeature placed = PlacedFeature.placedReference(featId).rarityFilter(12);
		if (multiLayer) placed.countOnEveryLayer(1).biomeFilter();
		else placed.inSquare().heightmap(SURFACE_HEIGHTMAP).surfaceWaterDepthFilter(0).biomeFilter();
		rrp.addPlacedFeature(placedId, placed);
		return placedId;
	}

	private static boolean usesMultiLayerPlacement(TerrainShape shape) {
		return switch (shape) {
			case CAVERNOUS, DUAL_SURFACE, LAYERED, ISOLATED_LAYERS, INTERIOR, POCKETED, TUBULAR, CELLULAR -> true;
			default -> false;
		};
	}

	// ---------------------------------------------------------------------
	// Biome-tailored custom tree guilds
	// ---------------------------------------------------------------------

	private static Identifier registerGuildTreeSelector(
			RuntimeResourcePack rrp,
			String uniqueSuffix,
			TreeGuild guild,
			MaterialAssignment materials,
			int seedHash,
			GeogenesisDimensionsConfig.TreeSettings treeSettings
	) {
		TreeShape[] pool = shapesForGuild(guild);
		int woodCount = materials.woodIndices().length;
		List<Identifier> variants = new ArrayList<>();

		// Use up to 3 distinct wood species per guild so forests feel varied and natural
		int speciesCount = Math.min(woodCount, guild == TreeGuild.SPARSE_OPEN ? 2 : 3);
		int woodOffset = Math.floorMod(seedHash + guild.ordinal() * 7, woodCount);

		for (int s = 0; s < speciesCount; s++) {
			int materialSlot = (woodOffset + s) % woodCount;
			int woodIndex = materials.wood(materialSlot);
			int[] leafVariants = materials.leavesForWood(materialSlot);
			TreeShape shape = pool[Math.floorMod(seedHash + guild.ordinal() * 13 + s * 5, pool.length)];

			for (int l = 0; l < leafVariants.length; l++) {
				String key = "tree_" + uniqueSuffix + "_" + guild.name().toLowerCase(Locale.ROOT) + "_" + s + "_" + l;
				Identifier featId = id(key);
				rrp.addFeature(featId, createTreeFeature(woodIndex, leafVariants[l], shape));
				variants.add(featId);
			}
		}

		if (variants.isEmpty()) return null;

		String guildSlug = uniqueSuffix + "_" + guild.name().toLowerCase(Locale.ROOT);
		Identifier targetFeature;
		if (variants.size() == 1) {
			targetFeature = variants.get(0);
		} else {
			Identifier selectorId = id("tree_sel_" + guildSlug);
			var selector = Features.weightedRandomSelector();
			for (Identifier v : variants) {
				selector.feature(PlacedFeature.placedReference(v), 1);
			}
			rrp.addFeature(selectorId, selector.build());
			targetFeature = selectorId;
		}

		int count = treeSettings.scalePlacementCount(guild.baseCount);
		Identifier placedId = id("tree_placed_" + guildSlug);
		if (guild == TreeGuild.SUBTERRANEAN_LAYER) {
			rrp.addPlacedFeature(placedId, PlacedFeature.placedReference(targetFeature)
					.countOnEveryLayer(Math.max(1, count))
					.blockPredicateFilter(VALID_TREE_GROUND)
					.biomeFilter());
		} else if (guild == TreeGuild.SPARSE_OPEN) {
			rrp.addPlacedFeature(placedId, PlacedFeature.placedReference(targetFeature)
					.rarityFilter(Math.max(1, 5 - Math.min(4, count)))
					.inSquare()
					.heightmap(TREE_HEIGHTMAP)
					.surfaceWaterDepthFilter(0)
					.blockPredicateFilter(VALID_TREE_GROUND)
					.biomeFilter());
		} else {
			rrp.addPlacedFeature(placedId, PlacedFeature.placedReference(targetFeature)
					.count(count)
					.inSquare()
					.heightmap(TREE_HEIGHTMAP)
					.surfaceWaterDepthFilter(guild == TreeGuild.WETLAND_ROOTED ? 2 : 0)
					.blockPredicateFilter(VALID_TREE_GROUND)
					.biomeFilter());
		}
		return placedId;
	}

	private static TreeShape[] shapesForGuild(TreeGuild guild) {
		return switch (guild) {
			case DENSE_WOODLAND -> new TreeShape[] {
					TreeShape.TITAN_CANOPY, TreeShape.SOARING_REDWOOD, TreeShape.FANCY, TreeShape.DARK_OAK,
					TreeShape.GIANT_JUNGLE, TreeShape.MEGA_JUNGLE, TreeShape.WIDE_BRANCHING,
					TreeShape.GIANT_DARK_OAK, TreeShape.FANCY_DARK_OAK, TreeShape.TALL_POPLAR, TreeShape.MUSHROOM_POPLAR,
					TreeShape.CROWNED_OAK, TreeShape.TWISTED_DOME
			};
			case CONIFER -> new TreeShape[] {
					TreeShape.SOARING_REDWOOD, TreeShape.GIANT_MEGA_PINE, TreeShape.MEGA_PINE,
					TreeShape.PINE, TreeShape.BRANCHING_SPRUCE, TreeShape.FORKING_PINE,
					TreeShape.TALL_SPRUCE, TreeShape.BENT_PINE, TreeShape.TIERED_FIR
			};
			case BLOSSOM -> new TreeShape[] {
					TreeShape.GIANT_CHERRY, TreeShape.TITAN_CANOPY, TreeShape.CHERRY,
					TreeShape.ROOTED_CHERRY, TreeShape.CHERRY_CANOPY, TreeShape.WEEPING_CHERRY,
					TreeShape.FLOWERING_CANOPY, TreeShape.SPIRAL_GIANT, TreeShape.CROWNED_OAK
			};
			case SPREADING_DRY -> new TreeShape[] {
					TreeShape.UMBRELLA_ACACIA, TreeShape.SPIRAL_GIANT, TreeShape.ACACIA,
					TreeShape.BENT_BLOB, TreeShape.FANCY, TreeShape.RANDOM_CANOPY, TreeShape.TWISTED_DOME
			};
			case WETLAND_ROOTED -> new TreeShape[] {
					TreeShape.ANCIENT_MANGROVE, TreeShape.MANGROVE, TreeShape.ROOTED_FORK,
					TreeShape.ROOTED_CHERRY, TreeShape.MUSHROOM_POPLAR, TreeShape.DARK_OAK,
					TreeShape.WEEPING_WILLOW, TreeShape.GNARLED_WEEPER
			};
			case SPARSE_OPEN -> new TreeShape[] {
					TreeShape.FANCY, TreeShape.UMBRELLA_ACACIA, TreeShape.POPLAR,
					TreeShape.BENT_BLOB, TreeShape.JUNGLE_BUSH, TreeShape.BASIC_BLOB, TreeShape.TWISTED_DOME
			};
			case SUBTERRANEAN_LAYER -> new TreeShape[] {
					TreeShape.ANCIENT_MANGROVE, TreeShape.SPIRAL_GIANT, TreeShape.BENT_BLOB,
					TreeShape.ROOTED_FORK, TreeShape.MANGROVE, TreeShape.CHERRY_CANOPY,
					TreeShape.MUSHROOM_POPLAR, TreeShape.RANDOM_CANOPY, TreeShape.GNARLED_WEEPER
			};
		};
	}

	// ---------------------------------------------------------------------
	// Per-dimension custom geological landmark features
	// ---------------------------------------------------------------------

	private static Identifier registerBoulderFeature(
			RuntimeResourcePack rrp,
			String key,
			Identifier stoneId,
			boolean multiLayer
	) {
		Identifier featId = id("feat_" + key);
		Identifier placedId = id("placed_" + key);
		rrp.addFeature(featId, Features.blockBlob(stoneId, SOLID_GROUND_BELOW).build());

		PlacedFeature placed = PlacedFeature.placedReference(featId).rarityFilter(4);
		if (multiLayer) {
			placed.countOnEveryLayer(1).biomeFilter();
		} else {
			placed.inSquare().heightmap(SURFACE_HEIGHTMAP).surfaceWaterDepthFilter(1).biomeFilter();
		}
		rrp.addPlacedFeature(placedId, placed);
		return placedId;
	}

	private static Identifier registerSpikeFeature(
			RuntimeResourcePack rrp,
			String key,
			Identifier blockId,
			int rarity,
			boolean multiLayer
	) {
		Identifier featId = id("feat_" + key);
		Identifier placedId = id("placed_" + key);
		rrp.addFeature(featId, Features.spike(
				blockId,
				SOLID_GROUND_BELOW,
				PlacedFeature.BlockPredicate.anyOf(
						PlacedFeature.BlockPredicate.replaceable(),
						PlacedFeature.BlockPredicate.matchingBlocks(vanilla("snow"), vanilla("snow_block"), blockId)
				)
		).build());

		PlacedFeature placed = PlacedFeature.placedReference(featId).rarityFilter(rarity);
		if (multiLayer) {
			placed.countOnEveryLayer(1).biomeFilter();
		} else {
			placed.inSquare().heightmap(SURFACE_HEIGHTMAP).surfaceWaterDepthFilter(0).biomeFilter();
		}
		rrp.addPlacedFeature(placedId, placed);
		return placedId;
	}

	private static Identifier registerBasaltCluster(
			RuntimeResourcePack rrp,
			String key,
			Identifier blockId,
			boolean multiLayer
	) {
		Identifier featId = id("feat_" + key);
		Identifier placedId = id("placed_" + key);
		rrp.addFeature(featId, Features.steppedColumnCluster(blockId)
				.columnReach(IntProvider.uniform(1, 3))
				.columnCount(IntProvider.uniform(3, 8))
				.clusterReach(IntProvider.uniform(2, 4))
				.height(IntProvider.uniform(4, 10))
				.build());

		PlacedFeature placed = PlacedFeature.placedReference(featId).rarityFilter(3);
		if (multiLayer) {
			placed.countOnEveryLayer(2).biomeFilter();
		} else {
			placed.inSquare().heightmap(SURFACE_HEIGHTMAP).biomeFilter();
		}
		rrp.addPlacedFeature(placedId, placed);
		return placedId;
	}

	private static Identifier registerLavaDelta(
			RuntimeResourcePack rrp,
			String key,
			boolean multiLayer
	) {
		Identifier featId = id("feat_" + key);
		Identifier placedId = id("placed_" + key);
		rrp.addFeature(featId, Features.deltaFeature(vanilla("lava"), vanilla("magma_block"))
				.size(IntProvider.uniform(3, 8))
				.rimSize(IntProvider.uniform(1, 3))
				.build());

		PlacedFeature placed = PlacedFeature.placedReference(featId).rarityFilter(2);
		if (multiLayer) {
			placed.countOnEveryLayer(2).biomeFilter();
		} else {
			placed.inSquare().heightmap(SURFACE_HEIGHTMAP).biomeFilter();
		}
		rrp.addPlacedFeature(placedId, placed);
		return placedId;
	}

	private static Identifier registerIceCrevasse(RuntimeResourcePack rrp, String key) {
		Identifier featId = id("feat_" + key);
		Identifier placedId = id("placed_" + key);
		rrp.addFeature(featId, Features.crevasse()
				.maxWidth(5)
				.maxLength(14)
				.minFootprint(6)
				.cursorSurfaceSearchRange(16)
				.columnSurfaceSearchRange(12)
				.twistiness(4.0F)
				.tapering(0.45F)
				.turnFactor(0.4F)
				.carveDepth(IntProvider.uniform(5, 11))
				.fillDepth(IntProvider.uniform(1, 3))
				.surfaceBlock(BlockStateProvider.simple(vanilla("snow_block")))
				.fillBlock(BlockStateProvider.simple(vanilla("packed_ice")))
				.carvableBlocks(PlacedFeature.BlockPredicate.anyOf(
						PlacedFeature.BlockPredicate.matchingBlockTag("minecraft:dirt"),
						PlacedFeature.BlockPredicate.matchingBlockTag("minecraft:base_stone_overworld"),
						PlacedFeature.BlockPredicate.matchingBlocks(vanilla("snow_block"), vanilla("packed_ice"), vanilla("ice"), vanilla("gravel"))
				))
				.acceptableBarrier(PlacedFeature.BlockPredicate.matchingBlocks(vanilla("bedrock"), vanilla("water")))
				.build());

		rrp.addPlacedFeature(placedId, PlacedFeature.placedReference(featId)
				.rarityFilter(8)
				.inSquare()
				.heightmap(SURFACE_HEIGHTMAP)
				.surfaceWaterDepthFilter(0)
				.biomeFilter());
		return placedId;
	}

	// ---------------------------------------------------------------------
	// Tree shapes (all 32 rich canopy archetypes preserved)
	// ---------------------------------------------------------------------

	private static Feature createTreeFeature(int woodIndex, int leavesIndex, TreeShape shape) {
		Identifier logId = MaterialAllocator.logBlockId(woodIndex);
		Identifier leavesId = MaterialAllocator.leavesBlockId(leavesIndex);
		BlockStateProvider trunkProvider = BlockStateProvider.simple(trunkState(woodIndex));
		BlockStateProvider foliageProvider = BlockStateProvider.simple(foliageState(leavesIndex));

		Feature tree = createTreeShape(shape, trunkProvider, logId, leavesId)
				.trunkProvider(trunkProvider)
				.foliageProvider(foliageProvider)
				.ignoreVines()
				.build();
		return withLeafSupport(tree);
	}

	/**
	 * Appends the mod's {@link LeafSupportDecorator} to a built tree so every leaf ends up within
	 * {@value #MAX_LEAF_DISTANCE} steps of a log and nothing decays. Packwright's decorator list can't
	 * hold custom types, so the already-encoded list is extended and written back as raw data.
	 */
	private static Feature withLeafSupport(Feature tree) {
		List<Object> decorators = new ArrayList<>();
		if (tree.getProperties().values().get("decorators") instanceof List<?> existing) {
			decorators.addAll(existing);
		}
		decorators.add(TreeDecorator.CODEC
				.encodeStart(JavaOps.INSTANCE, new LeafSupportDecorator(MAX_LEAF_DISTANCE))
				.getOrThrow());
		tree.property("decorators", Codec.PASSTHROUGH, new Dynamic<>(JavaOps.INSTANCE, decorators));
		return tree;
	}

	/*
	 * Size limits every shape below follows, so trees stay readable and always show their logs:
	 *  - Trunk height (base + randA + randB): at most 11 for 1x1 trunks, at most 16 for 2x2 trunks.
	 *  - Foliage radius: at most 3 (4 only for the vanilla-proportioned CHERRY, whose crowns sit on branch
	 *    tips), so every leaf stays within 6 blocks of a log and never decays.
	 *  - Foliage height stays well below trunk height, leaving at least 2 exposed log blocks under the crown.
	 *  - Mind the vanilla codec minimums: cherry foliage height >= 4, poplar foliage height >= 5.
	 *  - Branching trunks use few, short branches and at most ~90 random-spread leaf attempts per attachment.
	 */
	private static TreeFeatureBuilder createTreeShape(
			TreeShape shape,
			BlockStateProvider rootProvider,
			Identifier logId,
			Identifier leavesId
	) {
		return switch (shape) {
			case BASIC_BLOB -> simpleTree(logId, leavesId)
					.straightTrunk(4, 2, 0)
					.blobFoliage(constant(2), constant(0), 3);
			case POPLAR -> simpleTree(logId, leavesId)
					// Uses vanilla yellow_poplar's own foliage numbers (exempt from the radius cap above;
					// the poplar codec requires foliage height 5..16)
					.poplarTrunk(7, 2, 0, uniform(2, 4), uniform(1, 3))
					.poplarFoliage(uniform(5, 6), constant(0), uniform(5, 6), 0.15F)
					.minimumSize(TreeFeatureSize.twoLayers(1, 0, 1))
					.shelfMushrooms(0.1F);
			case PINE -> simpleTree(logId, leavesId)
					.straightTrunk(7, 2, 1)
					.pineFoliage(constant(2), constant(0), uniform(3, 4));
			case ACACIA -> simpleTree(logId, leavesId)
					.forkingTrunk(5, 2, 2)
					.acaciaFoliage(constant(2), constant(0));
			case BENT_BLOB -> simpleTree(logId, leavesId)
					.bendingTrunk(5, 2, 1, 2, uniform(1, 3))
					.blobFoliage(constant(2), constant(0), 2);
			case FANCY -> simpleTree(logId, leavesId)
					.fancyTrunk(5, 3, 1)
					.fancyFoliage(constant(2), constant(1), 3)
					.minimumSize(TreeFeatureSize.twoLayers(0, 0, 0));
			case GIANT_JUNGLE -> simpleTree(logId, leavesId)
					.giantTrunk(8, 2, 1)
					.megaJungleFoliage(constant(2), constant(0), 3)
					.minimumSize(TreeFeatureSize.twoLayers(1, 1, 2));
			case MEGA_JUNGLE -> simpleTree(logId, leavesId)
					.megaJungleTrunk(9, 2, 1)
					.megaJungleFoliage(constant(2), constant(0), 3)
					.minimumSize(TreeFeatureSize.twoLayers(1, 1, 2));
			case DARK_OAK -> simpleTree(logId, leavesId)
					.darkOakTrunk(6, 2, 1)
					.foliagePlacer(TreeFoliagePlacer.darkOak(constant(0), constant(0)))
					.minimumSize(TreeFeatureSize.twoLayers(1, 1, 0));
			case CHERRY -> simpleTree(logId, leavesId)
					.cherryTrunk(7, 1, 0, uniform(1, 3), uniform(2, 4), uniform(-4, -3), constant(-1))
					.cherryFoliage(constant(4), constant(0), uniform(4, 5), 0.25F, 0.35F, 0.55F, 0.35F)
					.minimumSize(TreeFeatureSize.twoLayers(1, 0, 2));
			case BRANCHING_SPRUCE -> simpleTree(logId, leavesId)
					.upwardsBranchingTrunk(6, 2, 1, uniform(1, 3), 0.35F, uniform(1, 2), List.of(leavesId))
					.spruceFoliage(constant(2), constant(0), uniform(3, 5))
					.minimumSize(TreeFeatureSize.twoLayers(2, 0, 2));
			case RANDOM_CANOPY -> simpleTree(logId, leavesId)
					.straightTrunk(6, 1, 2)
					.randomSpreadFoliage(constant(3), constant(0), 3, 64)
					.minimumSize(TreeFeatureSize.twoLayers(1, 0, 2));
			case JUNGLE_BUSH -> simpleTree(logId, leavesId)
					.straightTrunk(3, 1, 0)
					.bushFoliage(constant(2), constant(0), 2)
					.minimumSize(TreeFeatureSize.twoLayers(0, 0, 1));
			case MANGROVE -> simpleTree(logId, leavesId)
					.bendingTrunk(5, 2, 1, 2, uniform(1, 2))
					.blobFoliage(constant(2), constant(0), 3)
					.rootPlacer(mangroveRoots(rootProvider))
					.minimumSize(TreeFeatureSize.twoLayers(1, 0, 2));
			case FORKING_PINE -> simpleTree(logId, leavesId)
					.forkingTrunk(6, 3, 1)
					.pineFoliage(constant(2), constant(0), uniform(2, 4))
					.minimumSize(TreeFeatureSize.threeLayers(1, 1, 0, 1, 2))
					.shelfMushrooms(0.12F);
			case GIANT_DARK_OAK -> simpleTree(logId, leavesId)
					.giantTrunk(6, 2, 2)
					.foliagePlacer(TreeFoliagePlacer.darkOak(constant(1), constant(0)))
					.minimumSize(TreeFeatureSize.twoLayers(1, 1, 1));
			case TALL_POPLAR -> simpleTree(logId, leavesId)
					.poplarTrunk(8, 2, 1, uniform(2, 3), uniform(1, 2))
					.randomSpreadFoliage(constant(2), constant(0), 3, 64)
					.minimumSize(TreeFeatureSize.twoLayers(2, 0, 2));
			case ROOTED_CHERRY -> simpleTree(logId, leavesId)
					.cherryTrunk(6, 2, 1, uniform(2, 3), uniform(2, 3), uniform(-3, -2), uniform(-1, 0))
					.randomSpreadFoliage(constant(2), constant(0), 2, 70)
					.rootPlacer(mangroveRoots(rootProvider))
					.minimumSize(TreeFeatureSize.threeLayers(1, 2, 0, 1, 2));
			case WIDE_BRANCHING -> simpleTree(logId, leavesId)
					.upwardsBranchingTrunk(6, 2, 1, uniform(2, 4), 0.45F, uniform(1, 2), List.of(leavesId))
					.randomSpreadFoliage(constant(3), constant(0), 2, 80)
					.minimumSize(TreeFeatureSize.twoLayers(1, 0, 3));
			case BENT_BUSH -> simpleTree(logId, leavesId)
					.bendingTrunk(4, 1, 1, 2, uniform(1, 2))
					.bushFoliage(constant(2), constant(0), 2)
					.minimumSize(TreeFeatureSize.twoLayers(0, 0, 1))
					.shelfMushrooms(0.08F);
			case FANCY_DARK_OAK -> simpleTree(logId, leavesId)
					.fancyTrunk(6, 2, 1)
					.foliagePlacer(TreeFoliagePlacer.darkOak(constant(1), constant(0)))
					.minimumSize(TreeFeatureSize.threeLayers(1, 2, 1, 1, 2));
			case MEGA_PINE -> simpleTree(logId, leavesId)
					.megaJungleTrunk(10, 2, 2)
					.megaPineFoliage(constant(1), constant(0), uniform(4, 6))
					.minimumSize(TreeFeatureSize.twoLayers(2, 0, 2));
			case CHERRY_CANOPY -> simpleTree(logId, leavesId)
					.straightTrunk(6, 1, 1)
					.cherryFoliage(constant(3), constant(0), constant(4), 0.4F, 0.2F, 0.7F, 0.45F)
					.minimumSize(TreeFeatureSize.twoLayers(1, 0, 1));
			case ROOTED_FORK -> simpleTree(logId, leavesId)
					.forkingTrunk(5, 2, 1)
					.blobFoliage(constant(2), constant(0), 2)
					.rootPlacer(mangroveRoots(rootProvider))
					.minimumSize(TreeFeatureSize.twoLayers(1, 0, 2))
					.shelfMushrooms(0.1F);
			case TALL_SPRUCE -> simpleTree(logId, leavesId)
					.straightTrunk(8, 2, 1)
					.spruceFoliage(constant(2), constant(0), uniform(3, 5))
					.minimumSize(TreeFeatureSize.twoLayers(2, 0, 3));
			case GIANT_MEGA_PINE -> simpleTree(logId, leavesId)
					.giantTrunk(10, 2, 2)
					.megaPineFoliage(constant(1), constant(0), uniform(5, 7))
					.minimumSize(TreeFeatureSize.twoLayers(2, 1, 3));
			case WEEPING_CHERRY -> simpleTree(logId, leavesId)
					.cherryTrunk(7, 1, 1, uniform(2, 3), uniform(2, 4), uniform(-4, -2), uniform(-1, 0))
					.randomSpreadFoliage(constant(3), constant(0), 3, 90)
					.minimumSize(TreeFeatureSize.threeLayers(1, 2, 0, 2, 3));
			case FLOWERING_CANOPY -> simpleTree(logId, leavesId)
					.fancyTrunk(6, 2, 1)
					.cherryFoliage(constant(3), constant(0), constant(4), 0.3F, 0.4F, 0.65F, 0.45F)
					.minimumSize(TreeFeatureSize.threeLayers(1, 2, 1, 1, 2));
			case BENT_PINE -> simpleTree(logId, leavesId)
					.bendingTrunk(7, 2, 1, 2, uniform(1, 3))
					.pineFoliage(constant(2), constant(0), uniform(3, 5))
					.minimumSize(TreeFeatureSize.twoLayers(2, 0, 2));
			case UMBRELLA_ACACIA -> simpleTree(logId, leavesId)
					.forkingTrunk(6, 2, 1)
					.acaciaFoliage(constant(3), constant(0))
					.minimumSize(TreeFeatureSize.twoLayers(1, 0, 2));
			case GIANT_CHERRY -> simpleTree(logId, leavesId)
					.giantTrunk(9, 2, 1)
					.cherryFoliage(constant(3), constant(0), constant(4), 0.2F, 0.3F, 0.6F, 0.4F)
					.minimumSize(TreeFeatureSize.twoLayers(2, 1, 3));
			case MUSHROOM_POPLAR -> simpleTree(logId, leavesId)
					.poplarTrunk(7, 2, 1, uniform(2, 3), uniform(1, 2))
					.blobFoliage(constant(2), constant(0), 3)
					.minimumSize(TreeFeatureSize.twoLayers(1, 0, 2))
					.shelfMushrooms(0.16F);
			case TITAN_CANOPY -> simpleTree(logId, leavesId)
					.megaJungleTrunk(12, 2, 2)
					.megaJungleFoliage(constant(2), constant(0), 3)
					.minimumSize(TreeFeatureSize.twoLayers(2, 1, 3));
			case SOARING_REDWOOD -> simpleTree(logId, leavesId)
					.giantTrunk(12, 2, 2)
					.megaPineFoliage(constant(1), constant(0), uniform(6, 8))
					.minimumSize(TreeFeatureSize.twoLayers(2, 1, 3));
			case SPIRAL_GIANT -> simpleTree(logId, leavesId)
					.upwardsBranchingTrunk(8, 2, 1, uniform(2, 4), 0.4F, uniform(1, 2), List.of(leavesId))
					.cherryFoliage(constant(3), constant(0), constant(4), 0.3F, 0.3F, 0.65F, 0.45F)
					.minimumSize(TreeFeatureSize.threeLayers(2, 1, 0, 2, 3));
			case ANCIENT_MANGROVE -> simpleTree(logId, leavesId)
					.upwardsBranchingTrunk(6, 2, 1, uniform(2, 4), 0.5F, uniform(1, 2), List.of(leavesId))
					.randomSpreadFoliage(constant(3), constant(0), 2, 80)
					.rootPlacer(mangroveRoots(rootProvider))
					.minimumSize(TreeFeatureSize.twoLayers(2, 0, 3))
					.shelfMushrooms(0.18F);

			// Custom placers: these always keep the lower trunk bare and their leaves within decay reach
			case CROWNED_OAK -> customFoliage(customTrunk(simpleTree(logId, leavesId),
							CrownBranchingTrunkPlacer.of(6, 2, 1, 2, 3, 2, 3, 0.5F)),
					DomeFoliagePlacer.of(2, 3))
					.minimumSize(TreeFeatureSize.twoLayers(1, 0, 2));
			case TWISTED_DOME -> customFoliage(customTrunk(simpleTree(logId, leavesId),
							new TwistingTrunkPlacer(6, 2, 1, 0.35F, 2, 0.4F)),
					DomeFoliagePlacer.of(3, 4))
					.minimumSize(TreeFeatureSize.twoLayers(1, 0, 2));
			case TIERED_FIR -> customFoliage(simpleTree(logId, leavesId)
							.straightTrunk(9, 2, 1),
					TieredFoliagePlacer.of(3, 3, 1))
					.minimumSize(TreeFeatureSize.twoLayers(2, 0, 2));
			case WEEPING_WILLOW -> customFoliage(customTrunk(simpleTree(logId, leavesId),
							CrownBranchingTrunkPlacer.of(6, 2, 0, 2, 3, 1, 2, 0.6F)),
					WeepingFoliagePlacer.of(2, 2, 1, 3, 0.6F))
					.minimumSize(TreeFeatureSize.twoLayers(1, 0, 2));
			case GNARLED_WEEPER -> customFoliage(customTrunk(simpleTree(logId, leavesId),
							new TwistingTrunkPlacer(5, 2, 1, 0.45F, 3, 0.3F)),
					WeepingFoliagePlacer.of(2, 2, 1, 2, 0.5F))
					.minimumSize(TreeFeatureSize.twoLayers(1, 0, 2));
		};
	}

	/** Swaps in one of the mod's own trunk placers; Packwright's builder only knows the vanilla ones. */
	private static TreeFeatureBuilder customTrunk(TreeFeatureBuilder builder, TrunkPlacer placer) {
		builder.property("trunk_placer", TrunkPlacer.CODEC, placer);
		return builder;
	}

	/** Swaps in one of the mod's own foliage placers; Packwright's builder only knows the vanilla ones. */
	private static TreeFeatureBuilder customFoliage(TreeFeatureBuilder builder, FoliagePlacer placer) {
		builder.property("foliage_placer", FoliagePlacer.CODEC, placer);
		return builder;
	}

	private static TreeFeatureBuilder simpleTree(Identifier logId, Identifier leavesId) {
		return Features.simpleTree(logId, leavesId);
	}

	private static TreeRootPlacer mangroveRoots(BlockStateProvider rootProvider) {
		return TreeRootPlacer.mangrove(
				constant(0),
				rootProvider,
				new MangroveRootPlacement(
						List.of(vanilla("air"), vanilla("water"), vanilla("vine"), vanilla("snow"), vanilla("short_grass"), vanilla("tall_grass")),
						List.of(vanilla("dirt"), vanilla("mud"), vanilla("clay")),
						rootProvider,
						5,
						8,
						0.5F
				)
		);
	}

	private static WorldgenBlockState trunkState(int materialIndex) {
		return WorldgenBlockState.blockState(MaterialAllocator.logBlockId(materialIndex)).property("axis", "y");
	}

	private static WorldgenBlockState foliageState(int materialIndex) {
		return WorldgenBlockState.blockState(MaterialAllocator.leavesBlockId(materialIndex))
				.property("distance", 1)
				.property("persistent", false)
				.property("waterlogged", false);
	}

	private static IntProvider constant(int value) {
		return IntProvider.constant(value);
	}

	private static IntProvider uniform(int minimum, int maximum) {
		return IntProvider.uniform(minimum, maximum);
	}

	private static Identifier id(String path) {
		return modId(path);
	}

	private static Identifier vanilla(String path) {
		return Identifier.withDefaultNamespace(path);
	}

	private enum TreeShape {
		BASIC_BLOB, POPLAR, PINE, ACACIA, BENT_BLOB, FANCY, GIANT_JUNGLE, MEGA_JUNGLE,
		DARK_OAK, CHERRY, BRANCHING_SPRUCE, RANDOM_CANOPY, JUNGLE_BUSH, MANGROVE,
		FORKING_PINE, GIANT_DARK_OAK, TALL_POPLAR, ROOTED_CHERRY, WIDE_BRANCHING,
		BENT_BUSH, FANCY_DARK_OAK, MEGA_PINE, CHERRY_CANOPY, ROOTED_FORK,
		TALL_SPRUCE, GIANT_MEGA_PINE, WEEPING_CHERRY, FLOWERING_CANOPY, BENT_PINE,
		UMBRELLA_ACACIA, GIANT_CHERRY, MUSHROOM_POPLAR,
		TITAN_CANOPY, SOARING_REDWOOD, SPIRAL_GIANT, ANCIENT_MANGROVE,
		// Built from the mod's own placers (see the tree package)
		CROWNED_OAK, TWISTED_DOME, TIERED_FIR, WEEPING_WILLOW, GNARLED_WEEPER
	}
}
