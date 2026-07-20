package net.vampirestudios.geogenesis_dimensions;

import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.EnumMap;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Random;
import java.util.Set;

import static net.vampirestudios.geogenesis_dimensions.BiomeKind.*;
import static net.vampirestudios.geogenesis_dimensions.TerrainShape.*;
import static net.vampirestudios.geogenesis_dimensions.TerrainTrait.*;

/**
 * Catalog of reusable biome themes and their terrain affinities.
 *
 * <p>Each entry declares its own supported {@link TerrainShape terrain shapes}
 * and weighted {@link TerrainTrait terrain traits}. This avoids the old system
 * of maintaining large, overlapping lists for profiles such as mountains,
 * caverns, skylands, and marshlands.</p>
 */
public final class BiomeThemeCatalog {

	/** Only themes scoring at least this fraction of the best match enter the random pool. */
	private static final float SELECTION_CUTOFF = 0.55f;

	private BiomeThemeCatalog() {}

	private static final ThemeEntry EMERALD_WILDWOOD = entry(
			"emerald_wildwood", "Emerald Wildwood",
			palette("#7fb7ff", "#bfd9d8", "#2f78a8", "#4fa75f", "#5fb86d"),
			0.28f, 0.55f,
			kinds(TEMPERATE_FOREST, BOREAL_FOREST, PLAINS, MEADOW),
			kinds(BLOSSOM_FOREST, FUNGAL_FOREST, LAKE)
	).shapes(18, SURFACE, LAYERED, ISOLATED_LAYERS)
			.shapes(12, FLOATING_ISLANDS, DUAL_SURFACE, INTERIOR)
			.shapes(8, CEILING)
			.traits(9, ROLLING, HILLY, DENSE, CONTINENTAL)
			.traits(5, HIGHLAND, BRIDGED, SMOOTH)
			.traits(-8, DUNED, OCEANIC, SPARSE)
			.build();

	private static final ThemeEntry AMBER_GROVE = entry(
			"amber_grove", "Amber Grove",
			palette("#efad73", "#dfc59a", "#4b7192", "#b19045", "#d0773e"),
			0.34f, 0.62f,
			kinds(AUTUMN_FOREST, DRY_FOREST, PRAIRIE, STEPPE),
			kinds(TEMPERATE_FOREST, ROCKY_COAST, HEATH)
	).shapes(18, SURFACE, LAYERED, ISOLATED_LAYERS)
			.shapes(11, FLOATING_ISLANDS, DUAL_SURFACE, INTERIOR)
			.traits(9, ROLLING, HILLY, HIGHLAND, CONTINENTAL)
			.traits(6, ERODED, PLATEAUED, SPARSE)
			.traits(-7, OCEANIC, DENSE)
			.build();

	private static final ThemeEntry BLOSSOM_MIST = entry(
			"blossom_mist", "Blossom Mist",
			palette("#b8a7ff", "#ead7ef", "#5f92c8", "#8fc87f", "#d58fb6"),
			0.42f, 0.68f,
			kinds(BLOSSOM_FOREST, MEADOW, PLAINS),
			kinds(TEMPERATE_FOREST, LAKE, LUMINOUS_FOREST)
	).shapes(18, SURFACE, FLOATING_ISLANDS, LAYERED, ISOLATED_LAYERS)
			.shapes(12, INTERIOR, DUAL_SURFACE)
			.shapes(8, CEILING, VOID)
			.traits(10, FLAT, ROLLING, SMOOTH, DENSE, BRIDGED)
			.traits(5, ARCHIPELAGIC, HIGHLAND)
			.traits(-8, DUNED, JAGGED, OCEANIC)
			.build();

	private static final ThemeEntry JADE_RAINFOREST = entry(
			"jade_rainforest", "Jade Rainforest",
			palette("#58c7ff", "#9fe5ca", "#1ca0ba", "#24b85e", "#25a873"),
			0.36f, 0.72f,
			kinds(RAINFOREST, MANGROVE_FOREST, FLOODED_FOREST),
			kinds(TROPICAL_OCEAN, RIVER, LUMINOUS_FOREST, LUSH_CAVES)
	).shapes(18, SURFACE, INTERIOR, LAYERED, ISOLATED_LAYERS, DUAL_SURFACE)
			.shapes(11, FLOATING_ISLANDS, CAVERNOUS, CEILING)
			.traits(11, DENSE, BASINED, HILLY, SMOOTH)
			.traits(7, OCEANIC, ARCHIPELAGIC, KARSTIC)
			.traits(-10, SPARSE, DUNED)
			.build();

	private static final ThemeEntry MOONLIT_ORCHARD = entry(
			"moonlit_orchard", "Moonlit Orchard",
			palette("#7aa8ff", "#d7ddf7", "#3d6f9f", "#5e8f87", "#9b95d6"),
			0.48f, 0.78f,
			kinds(BLOSSOM_FOREST, TEMPERATE_FOREST, HEATH),
			kinds(LUMINOUS_FOREST, ASTRAL_MEADOW, LAKE)
	).shapes(17, SURFACE, FLOATING_ISLANDS, LAYERED, ISOLATED_LAYERS)
			.shapes(13, INTERIOR, CEILING, VOID)
			.traits(9, ROLLING, SMOOTH, BRIDGED, DENSE)
			.traits(6, ARCHIPELAGIC, HIGHLAND, WARPED)
			.traits(-7, DUNED, OCEANIC)
			.build();

	private static final ThemeEntry FEYSPRING_VALE = entry(
			"feyspring_vale", "Feyspring Vale",
			palette("#8bcfff", "#d9ebd0", "#4fa0b8", "#83ce68", "#d0a0d8"),
			0.60f, 0.86f,
			kinds(MEADOW, BLOSSOM_FOREST, LUSH_CAVES),
			kinds(LUMINOUS_FOREST, LAKE, FUNGAL_FOREST, CRYSTAL_GARDEN)
	).shapes(18, SURFACE, INTERIOR, FLOATING_ISLANDS, LAYERED)
			.shapes(14, CAVERNOUS, POCKETED, CELLULAR, ISOLATED_LAYERS)
			.traits(10, DENSE, SMOOTH, BASINED, BRIDGED)
			.traits(7, PERFORATED, KARSTIC, WARPED)
			.traits(-8, SPARSE, DUNED)
			.build();

	private static final ThemeEntry RUNEBLOOM_FIELDS = entry(
			"runebloom_fields", "Runebloom Fields",
			palette("#91baff", "#e4d2ff", "#6290b5", "#8ac95f", "#c47ad8"),
			0.54f, 0.82f,
			kinds(MEADOW, PLAINS, ASTRAL_MEADOW),
			kinds(BLOSSOM_FOREST, LUMINOUS_FOREST, CRYSTAL_GARDEN)
	).shapes(18, SURFACE, FLOATING_ISLANDS, LAYERED, ISOLATED_LAYERS, VOID)
			.shapes(10, INTERIOR, CEILING)
			.traits(10, FLAT, ROLLING, SMOOTH, BRIDGED)
			.traits(7, ARCHIPELAGIC, WARPED, SPARSE)
			.traits(-8, OCEANIC, DUNED)
			.build();

	private static final ThemeEntry AURORA_TAIGA = entry(
			"aurora_taiga", "Aurora Taiga",
			palette("#74c4df", "#cfe5f2", "#3a82a0", "#6ca483", "#7fd3bd"),
			0.38f, 0.69f,
			kinds(BOREAL_FOREST, TUNDRA, ALPINE_MEADOW),
			kinds(LUMINOUS_FOREST, FROZEN_OCEAN, LAKE, ALPINE)
	).shapes(18, SURFACE, LAYERED, ISOLATED_LAYERS, COLUMNAR)
			.shapes(11, FLOATING_ISLANDS, INTERIOR, CEILING)
			.traits(10, HIGHLAND, MOUNTAINOUS, HILLY, DENSE)
			.traits(6, CLIFFED, BRIDGED, OCEANIC)
			.traits(-8, DUNED)
			.build();

	private static final ThemeEntry BLUEGLASS_TUNDRA = entry(
			"blueglass_tundra", "Blueglass Tundra",
			palette("#b9d8ff", "#d8e5f4", "#6a92b8", "#a8c6c8", "#bfd5d1"),
			0.34f, 0.63f,
			kinds(TUNDRA, ALPINE, FROZEN_OCEAN),
			kinds(STONY_BARRENS, LAKE, ALPINE_MEADOW)
	).shapes(18, SURFACE, LAYERED, ISOLATED_LAYERS, COLUMNAR)
			.shapes(12, FLOATING_ISLANDS, FRAGMENTED, INTERIOR)
			.traits(10, FLAT, HIGHLAND, OCEANIC, SPARSE, SMOOTH)
			.traits(7, CRATERED, CLIFFED)
			.traits(-7, DUNED, DENSE)
			.build();

	private static final ThemeEntry PHANTOM_TUNDRA = entry(
			"phantom_tundra", "Phantom Tundra",
			palette("#b6caff", "#d7dde8", "#7187b1", "#97adac", "#b7b4d7"),
			0.44f, 0.80f,
			kinds(TUNDRA, VOID_WASTES, FROZEN_OCEAN),
			kinds(ALPINE, CHORUS_WASTES, SHADOW_CAVES)
	).shapes(18, VOID, FRAGMENTED, FLOATING_ISLANDS, CELLULAR)
			.shapes(12, SURFACE, INTERIOR, ISOLATED_LAYERS)
			.traits(11, SPARSE, ISOLATED, CRATERED, WARPED)
			.traits(7, OCEANIC, JAGGED, ARCHIPELAGIC)
			.traits(-8, DENSE)
			.build();

	private static final ThemeEntry STORMPEAK_HEIGHTS = entry(
			"stormpeak_heights", "Stormpeak Heights",
			palette("#899fc5", "#b8bec7", "#385f7f", "#7e9467", "#8f9f76"),
			0.36f, 0.56f,
			kinds(ALPINE, STONY_BARRENS, ALPINE_MEADOW),
			kinds(VOLCANIC_HIGHLANDS, CRYSTAL_CAVES, BOREAL_FOREST)
	).shapes(19, SURFACE, COLUMNAR, FLOATING_ISLANDS, LAYERED)
			.shapes(13, CEILING, FRAGMENTED, ISOLATED_LAYERS)
			.traits(13, MOUNTAINOUS, SPIRED, CLIFFED, JAGGED, HIGHLAND)
			.traits(7, RIFTED, BRIDGED, STRATIFIED)
			.traits(-9, FLAT, SMOOTH)
			.build();

	private static final ThemeEntry COPPER_SAVANNA = entry(
			"copper_savanna", "Copper Savanna",
			palette("#d8915a", "#c9ad86", "#587f91", "#a6a754", "#c77942"),
			0.36f, 0.66f,
			kinds(SAVANNA, STEPPE, DRY_FOREST),
			kinds(ROCK_DESERT, VOLCANIC_HIGHLANDS, PRAIRIE)
	).shapes(18, SURFACE, LAYERED, ISOLATED_LAYERS)
			.shapes(10, FLOATING_ISLANDS, COLUMNAR)
			.traits(10, ROLLING, HILLY, PLATEAUED, CONTINENTAL, SPARSE)
			.traits(6, HIGHLAND, ERODED)
			.traits(-8, OCEANIC, DENSE)
			.build();

	private static final ThemeEntry SAPPHIRE_STEPPE = entry(
			"sapphire_steppe", "Sapphire Steppe",
			palette("#5fa8e0", "#b7c7df", "#356e9d", "#7eaa5a", "#6c95c8"),
			0.42f, 0.72f,
			kinds(STEPPE, PRAIRIE, HEATH),
			kinds(MEADOW, CRYSTAL_GARDEN, LAKE)
	).shapes(18, SURFACE, FLOATING_ISLANDS, LAYERED, ISOLATED_LAYERS)
			.shapes(10, VOID, INTERIOR)
			.traits(10, FLAT, ROLLING, HIGHLAND, SPARSE)
			.traits(7, PLATEAUED, BRIDGED, WARPED)
			.traits(-8, OCEANIC, DENSE)
			.build();

	private static final ThemeEntry ASHEN_PRAIRIE = entry(
			"ashen_prairie", "Ashen Prairie",
			palette("#b08673", "#9d9289", "#5d6775", "#87805b", "#a15e4f"),
			0.34f, 0.64f,
			kinds(PRAIRIE, STEPPE, ASH_BARRENS),
			kinds(VOLCANIC_HIGHLANDS, ROCK_DESERT, SALT_FLATS)
	).shapes(18, SURFACE, LAYERED, FRAGMENTED, ISOLATED_LAYERS)
			.shapes(10, FLOATING_ISLANDS, COLUMNAR)
			.traits(10, FLAT, ROLLING, ERODED, SPARSE, CRATERED)
			.traits(7, STRATIFIED, WARPED)
			.traits(-8, OCEANIC, DENSE)
			.build();

	private static final ThemeEntry SUNSCORCHED_BADLANDS = entry(
			"sunscorched_badlands", "Sunscorched Badlands",
			palette("#f0a85f", "#e2bd82", "#557083", "#c79a45", "#b76a3d"),
			0.32f, 0.67f,
			kinds(BADLANDS, ROCK_DESERT, SAND_DESERT),
			kinds(SALT_FLATS, STEPPE, VOLCANIC_HIGHLANDS)
	).shapes(19, SURFACE, FRAGMENTED, COLUMNAR, LAYERED)
			.shapes(11, FLOATING_ISLANDS, CEILING, VOID)
			.traits(13, CANYONED, PLATEAUED, ERODED, STRATIFIED, JAGGED, SPARSE)
			.traits(8, RIFTED, CLIFFED, CRATERED)
			.traits(-9, DENSE, SMOOTH)
			.build();

	private static final ThemeEntry SINGING_DUNES = entry(
			"singing_dunes", "Singing Dunes",
			palette("#e2a35f", "#d8b787", "#6f889b", "#b9a55b", "#c56c50"),
			0.44f, 0.70f,
			kinds(SAND_DESERT, DUNE_COAST, STEPPE),
			kinds(SALT_FLATS, ASTRAL_MEADOW, PRAIRIE)
	).shapes(19, SURFACE, LAYERED, ISOLATED_LAYERS)
			.shapes(11, FLOATING_ISLANDS, FRAGMENTED, VOID)
			.traits(14, DUNED, SMOOTH, SPARSE)
			.traits(7, ARCHIPELAGIC, ERODED, WARPED)
			.traits(-9, DENSE, MOUNTAINOUS)
			.build();

	private static final ThemeEntry SALTWIND_FLATS = entry(
			"saltwind_flats", "Saltwind Flats",
			palette("#dfe9f2", "#e8e2cb", "#7c97a6", "#d1cf9a", "#c8b47b"),
			0.42f, 0.59f,
			kinds(SALT_FLATS, DUNE_COAST, SAND_DESERT),
			kinds(STEPPE, TEMPERATE_OCEAN, ROCKY_COAST)
	).shapes(18, SURFACE, LAYERED, ISOLATED_LAYERS, DUAL_SURFACE)
			.shapes(11, FLOATING_ISLANDS, INTERIOR)
			.traits(12, FLAT, OCEANIC, ARCHIPELAGIC, DUNED, ERODED)
			.traits(7, SMOOTH, SPARSE)
			.traits(-8, DENSE, MOUNTAINOUS)
			.build();

	private static final ThemeEntry GLASS_DESERT = entry(
			"glass_desert", "Glass Desert",
			palette("#edd08f", "#f1ddb0", "#8ab0be", "#c7b875", "#de9f62"),
			0.38f, 0.73f,
			kinds(GLASS_FIELDS, SAND_DESERT, SALT_FLATS),
			kinds(CRYSTAL_CAVES, CRYSTAL_GARDEN, DUNE_COAST)
	).shapes(18, SURFACE, FRAGMENTED, VOID, FLOATING_ISLANDS, CELLULAR)
			.shapes(11, LAYERED, COLUMNAR)
			.traits(12, DUNED, CRATERED, STRATIFIED, WARPED, SPARSE)
			.traits(7, PERFORATED, JAGGED)
			.traits(-8, DENSE)
			.build();

	private static final ThemeEntry VERDANT_MIRE = entry(
			"verdant_mire", "Verdant Mire",
			palette("#6f8f78", "#6e7f65", "#2f5843", "#4f8d57", "#5d8f62"),
			0.42f, 0.68f,
			kinds(SWAMP, MARSH, FEN),
			kinds(BOG, MANGROVE_FOREST, FLOODED_FOREST)
	).shapes(19, SURFACE, INTERIOR, DUAL_SURFACE, LAYERED, ISOLATED_LAYERS)
			.shapes(13, POCKETED, CELLULAR, CAVERNOUS)
			.traits(13, FLAT, BASINED, OCEANIC, DENSE, SMOOTH)
			.traits(7, KARSTIC, LABYRINTHINE)
			.traits(-9, SPARSE, DUNED)
			.build();

	private static final ThemeEntry SHADOWFEN = entry(
			"shadowfen", "Shadowfen",
			palette("#4a5368", "#3f4744", "#182d2f", "#415739", "#5a4f74"),
			0.48f, 0.79f,
			kinds(BOG, SHADOW_FOREST, SWAMP),
			kinds(SHADOW_CAVES, FUNGAL_FOREST, LUSH_CAVES)
	).shapes(18, SURFACE, CAVERNOUS, INTERIOR, POCKETED, CELLULAR)
			.shapes(13, CEILING, DUAL_SURFACE, LAYERED, ISOLATED_LAYERS)
			.traits(12, BASINED, DENSE, LABYRINTHINE, OCEANIC)
			.traits(8, KARSTIC, PERFORATED, WARPED)
			.traits(-8, SPARSE, DUNED)
			.build();

	private static final ThemeEntry SILVER_MANGROVE = entry(
			"silver_mangrove", "Silver Mangrove",
			palette("#a6d6e4", "#cbd7cf", "#5d94a0", "#6fa875", "#a6bdac"),
			0.46f, 0.76f,
			kinds(MANGROVE_FOREST, FLOODED_FOREST, SWAMP),
			kinds(TEMPERATE_OCEAN, RIVER, LUMINOUS_FOREST)
	).shapes(19, SURFACE, INTERIOR, DUAL_SURFACE, LAYERED, ISOLATED_LAYERS)
			.shapes(11, FLOATING_ISLANDS, CELLULAR)
			.traits(13, OCEANIC, ARCHIPELAGIC, BASINED, DENSE)
			.traits(7, BRIDGED, SMOOTH)
			.traits(-9, SPARSE, DUNED)
			.build();

	private static final ThemeEntry PEARLWOOD_FEN = entry(
			"pearlwood_fen", "Pearlwood Fen",
			palette("#abcbd1", "#bbc7bd", "#557f86", "#7aa06c", "#d0c4a8"),
			0.50f, 0.78f,
			kinds(FEN, BOG, MARSH),
			kinds(BLOSSOM_FOREST, RIVER, LUMINOUS_FOREST)
	).shapes(18, SURFACE, INTERIOR, LAYERED, ISOLATED_LAYERS, POCKETED)
			.shapes(11, FLOATING_ISLANDS, CELLULAR)
			.traits(12, FLAT, BASINED, SMOOTH, DENSE)
			.traits(8, OCEANIC, ARCHIPELAGIC, WARPED)
			.traits(-8, SPARSE, DUNED)
			.build();

	private static final ThemeEntry WINDWORN_ISLES = entry(
			"windworn_isles", "Windworn Isles",
			palette("#74bfff", "#c4dfeb", "#2c92bd", "#87b86b", "#a0b879"),
			0.40f, 0.62f,
			kinds(BEACH, ROCKY_COAST, TEMPERATE_OCEAN, HEATH),
			kinds(DUNE_COAST, LAKE, PRAIRIE, KELP_SEA)
	).shapes(19, SURFACE, FLOATING_ISLANDS, LAYERED, ISOLATED_LAYERS)
			.shapes(12, DUAL_SURFACE, INTERIOR, VOID)
			.traits(14, ARCHIPELAGIC, OCEANIC, CLIFFED, BRIDGED, ERODED)
			.traits(7, SPARSE, OVERHANGING)
			.traits(-8, DENSE, CONTINENTAL)
			.build();

	private static final ThemeEntry CORAL_PRISM = entry(
			"coral_prism", "Coral Prism",
			palette("#3bd0ff", "#bceadf", "#0a9fc0", "#62c46b", "#ff77a8"),
			0.50f, 0.82f,
			kinds(REEF, TROPICAL_OCEAN, MANGROVE_FOREST),
			kinds(BEACH, RAINFOREST, BLOSSOM_FOREST, LAKE)
	).shapes(20, SURFACE, INTERIOR, DUAL_SURFACE, LAYERED, CELLULAR)
			.shapes(14, FLOATING_ISLANDS, ISOLATED_LAYERS)
			.traits(15, OCEANIC, ARCHIPELAGIC, BASINED, SMOOTH)
			.traits(8, DENSE, BRIDGED, PERFORATED)
			.traits(-10, SPARSE, DUNED)
			.build();

	private static final ThemeEntry CELESTIAL_REEF = entry(
			"celestial_reef", "Celestial Reef",
			palette("#50c7ff", "#c2ddff", "#2479bf", "#5abf9c", "#9385dc"),
			0.56f, 0.88f,
			kinds(REEF, ASTRAL_MEADOW, TROPICAL_OCEAN),
			kinds(CRYSTAL_CAVES, BLOSSOM_FOREST, LAKE, CRYSTAL_GARDEN)
	).shapes(20, FLOATING_ISLANDS, VOID, INTERIOR, CELLULAR, FRAGMENTED)
			.shapes(13, SURFACE, LAYERED, ISOLATED_LAYERS)
			.traits(14, OCEANIC, ARCHIPELAGIC, WARPED, BRIDGED)
			.traits(8, PERFORATED, ISOLATED, SMOOTH)
			.traits(-8, CONTINENTAL)
			.build();

	private static final ThemeEntry SUNKEN_STARS = entry(
			"sunken_stars", "Sunken Stars",
			palette("#324c89", "#1d2740", "#11234f", "#4c6f83", "#8a7fd8"),
			0.54f, 0.90f,
			kinds(ABYSSAL_SEA, DEEP_OCEAN, VOID_WASTES),
			kinds(CRYSTAL_CAVES, CHORUS_WASTES, LAKE)
	).shapes(20, INTERIOR, CAVERNOUS, CELLULAR, VOID, DUAL_SURFACE)
			.shapes(13, POCKETED, ISOLATED_LAYERS, LAYERED)
			.traits(15, OCEANIC, BASINED, ISOLATED, DENSE)
			.traits(8, CRATERED, PERFORATED, WARPED)
			.traits(-8, DUNED)
			.build();

	private static final ThemeEntry GLOWROOT_CAVES = entry(
			"glowroot_caves", "Glowroot Caves",
			palette("#355a55", "#2d3f39", "#1c3d45", "#38aa70", "#6fd28a"),
			0.50f, 0.79f,
			kinds(LUSH_CAVES, ROOT_CAVES, LUMINOUS_FOREST),
			kinds(FUNGAL_CAVES, FUNGAL_FOREST, GEODE_GARDEN)
	).shapes(21, CAVERNOUS, CEILING, DUAL_SURFACE, INTERIOR, POCKETED, TUBULAR, CELLULAR)
			.shapes(14, LAYERED, ISOLATED_LAYERS)
			.traits(14, DENSE, LABYRINTHINE, KARSTIC, BASINED)
			.traits(8, PERFORATED, BRIDGED, SMOOTH)
			.traits(-9, SPARSE, DUNED)
			.build();

	private static final ThemeEntry OPAL_CAVERNS = entry(
			"opal_caverns", "Opal Caverns",
			palette("#9dd1e0", "#c9bddf", "#3f7291", "#6fb58c", "#d28fd4"),
			0.58f, 0.90f,
			kinds(CRYSTAL_CAVES, GEODE_GARDEN, LUSH_CAVES),
			kinds(CRYSTAL_GARDEN, SHADOW_CAVES, FUNGAL_CAVES)
	).shapes(21, CAVERNOUS, INTERIOR, POCKETED, CELLULAR, TUBULAR)
			.shapes(15, COLUMNAR, FLOATING_ISLANDS, CEILING)
			.traits(15, STRATIFIED, PERFORATED, CRATERED, SPIRED)
			.traits(9, LABYRINTHINE, WARPED, DENSE)
			.traits(-8, DUNED)
			.build();

	private static final ThemeEntry MYCELIUM_CATHEDRAL = entry(
			"mycelium_cathedral", "Mycelium Cathedral",
			palette("#6a5689", "#9c8aa0", "#35405e", "#738057", "#b386a5"),
			0.58f, 0.84f,
			kinds(FUNGAL_CAVES, FUNGAL_FOREST, ROOT_CAVES),
			kinds(SHADOW_CAVES, LUMINOUS_FOREST, LUSH_CAVES)
	).shapes(21, CAVERNOUS, INTERIOR, POCKETED, TUBULAR, CELLULAR, CEILING)
			.shapes(13, LAYERED, ISOLATED_LAYERS)
			.traits(15, DENSE, LABYRINTHINE, PERFORATED, SMOOTH)
			.traits(8, KARSTIC, BRIDGED, WARPED)
			.traits(-9, SPARSE, DUNED)
			.build();

	private static final ThemeEntry LUMINESCENT_DEPTHS = entry(
			"luminescent_depths", "Luminescent Depths",
			palette("#29536b", "#20333f", "#123448", "#39a988", "#72d8b1"),
			0.62f, 0.90f,
			kinds(LUSH_CAVES, LUMINOUS_FOREST, SHADOW_CAVES),
			kinds(FUNGAL_CAVES, GEODE_GARDEN, BOG)
	).shapes(21, CAVERNOUS, INTERIOR, POCKETED, CELLULAR, TUBULAR)
			.shapes(14, CEILING, VOID, DUAL_SURFACE)
			.traits(14, DENSE, LABYRINTHINE, OCEANIC, BASINED)
			.traits(9, PERFORATED, WARPED, KARSTIC)
			.traits(-8, DUNED)
			.build();

	private static final ThemeEntry VIRIDIAN_CHASM = entry(
			"viridian_chasm", "Viridian Chasm",
			palette("#48706d", "#39534b", "#143b40", "#36a968", "#6ccf77"),
			0.54f, 0.84f,
			kinds(LUSH_CAVES, FEN, SHADOW_FOREST),
			kinds(LUMINOUS_FOREST, DRIPSTONE_CAVES, GEODE_GARDEN)
	).shapes(21, CAVERNOUS, TUBULAR, INTERIOR, CEILING, POCKETED)
			.shapes(14, SURFACE, FRAGMENTED, CELLULAR)
			.traits(15, RIFTED, CANYONED, DENSE, KARSTIC)
			.traits(9, LABYRINTHINE, PERFORATED, CLIFFED)
			.traits(-8, FLAT, DUNED)
			.build();

	private static final ThemeEntry ABYSSAL_GEODE = entry(
			"abyssal_geode", "Abyssal Geode",
			palette("#1b2440", "#171c29", "#101b2d", "#34536c", "#5c4e9b"),
			0.52f, 0.86f,
			kinds(SHADOW_CAVES, CRYSTAL_CAVES, GEODE_GARDEN),
			kinds(ABYSSAL_SEA, FUNGAL_CAVES, VOID_WASTES)
	).shapes(21, CAVERNOUS, CELLULAR, INTERIOR, VOID, FRAGMENTED, POCKETED)
			.shapes(14, TUBULAR, CEILING, ISOLATED_LAYERS)
			.traits(15, CRATERED, STRATIFIED, ISOLATED, OCEANIC)
			.traits(9, PERFORATED, WARPED, RIFTED)
			.traits(-8, DUNED)
			.build();

	private static final ThemeEntry EMBER_WASTES_THEME = entry(
			"ember_wastes", "Ember Wastes",
			palette("#6f1c14", "#3e1714", "#3f211a", "#584033", "#a23b21"),
			0.36f, 0.82f,
			kinds(EMBER_WASTES, ASH_BARRENS, VOLCANIC_HIGHLANDS),
			kinds(BASALT_FIELDS, ROCK_DESERT, LAVA_DELTAS)
	).shapes(20, SURFACE, CAVERNOUS, FRAGMENTED, LAYERED, COLUMNAR, TUBULAR)
			.shapes(13, CEILING, INTERIOR, FLOATING_ISLANDS)
			.traits(14, RIFTED, ERODED, SPARSE, JAGGED)
			.traits(9, CRATERED, STRATIFIED, CANYONED)
			.traits(-8, SMOOTH, DENSE)
			.build();

	private static final ThemeEntry BRIMSTONE_SEA = entry(
			"brimstone_sea", "Brimstone Sea",
			palette("#9a461f", "#58331e", "#4d3120", "#736031", "#c88932"),
			0.42f, 0.86f,
			kinds(BRIMSTONE_BARRENS, LAVA_DELTAS, BRINE_SEA),
			kinds(BASALT_FIELDS, VOLCANIC_HIGHLANDS, EMBER_WASTES)
	).shapes(20, CAVERNOUS, INTERIOR, SURFACE, DUAL_SURFACE, LAYERED, CELLULAR)
			.shapes(13, POCKETED, TUBULAR, CEILING)
			.traits(15, OCEANIC, BASINED, RIFTED)
			.traits(9, LABYRINTHINE, STRATIFIED, DENSE)
			.traits(-8, SMOOTH)
			.build();

	private static final ThemeEntry CINDER_PEAKS = entry(
			"cinder_peaks", "Cinder Peaks",
			palette("#8d5648", "#7a6a64", "#594238", "#776b4c", "#8d5842"),
			0.44f, 0.70f,
			kinds(VOLCANIC_HIGHLANDS, STONY_BARRENS, BASALT_FIELDS),
			kinds(BRIMSTONE_BARRENS, ALPINE, ASH_BARRENS)
	).shapes(20, SURFACE, COLUMNAR, FLOATING_ISLANDS, CEILING, FRAGMENTED, LAYERED)
			.shapes(13, CAVERNOUS, INTERIOR)
			.traits(15, MOUNTAINOUS, SPIRED, RIFTED, JAGGED)
			.traits(9, CLIFFED, STRATIFIED, CRATERED)
			.traits(-9, FLAT, SMOOTH)
			.build();

	private static final ThemeEntry SULFUR_VENTS = entry(
			"sulfur_vents", "Sulfur Vents",
			palette("#9f5b35", "#6d4c3d", "#4e352c", "#8f7750", "#b06a35"),
			0.44f, 0.78f,
			kinds(DRIPSTONE_CAVES, BRIMSTONE_BARRENS, BASALT_FIELDS),
			kinds(LAVA_DELTAS, ROCK_DESERT, VOLCANIC_HIGHLANDS)
	).shapes(21, CAVERNOUS, TUBULAR, INTERIOR, POCKETED, CEILING)
			.shapes(14, SURFACE, FRAGMENTED, CELLULAR)
			.traits(15, RIFTED, PERFORATED, STRATIFIED, LABYRINTHINE)
			.traits(9, KARSTIC, CANYONED, ERODED)
			.traits(-8, SMOOTH)
			.build();

	private static final ThemeEntry SCARLET_RIFTS = entry(
			"scarlet_rifts", "Scarlet Rifts",
			palette("#8d332f", "#603b3c", "#402a32", "#765a42", "#c43d35"),
			0.46f, 0.84f,
			kinds(BASALT_FIELDS, VOLCANIC_HIGHLANDS, ROCK_DESERT),
			kinds(BRIMSTONE_BARRENS, DRIPSTONE_CAVES, STONY_BARRENS)
	).shapes(21, FRAGMENTED, CAVERNOUS, COLUMNAR, SURFACE, TUBULAR)
			.shapes(14, VOID, CEILING, LAYERED)
			.traits(16, RIFTED, CANYONED, JAGGED, WARPED)
			.traits(9, SPIRED, PERFORATED, CLIFFED)
			.traits(-8, SMOOTH)
			.build();

	private static final ThemeEntry AERIAL_GARDEN = entry(
			"aerial_garden", "Aerial Garden",
			palette("#8fd3ff", "#d4efe7", "#63b7d2", "#86cf6e", "#9fdc82"),
			0.45f, 0.72f,
			kinds(MEADOW, TEMPERATE_FOREST, BLOSSOM_FOREST),
			kinds(PLAINS, LUMINOUS_FOREST, LAKE)
	).shapes(22, FLOATING_ISLANDS, COLUMNAR, CEILING, LAYERED, ISOLATED_LAYERS)
			.shapes(15, VOID, INTERIOR, FRAGMENTED)
			.traits(16, ARCHIPELAGIC, BRIDGED, OVERHANGING, SMOOTH, DENSE)
			.traits(9, HIGHLAND, TERRACED, SPIRED)
			.traits(-10, OCEANIC, DUNED)
			.build();

	private static final ThemeEntry SHALE_AETHER = entry(
			"shale_aether", "Shale Aether",
			palette("#a4b4d8", "#c8cbd2", "#597d9d", "#8b967a", "#9b9b88"),
			0.38f, 0.58f,
			kinds(STONY_BARRENS, ALPINE, HEATH),
			kinds(CRYSTAL_CAVES, VOID_WASTES, ALPINE_MEADOW)
	).shapes(22, FLOATING_ISLANDS, COLUMNAR, FRAGMENTED, CEILING, VOID)
			.shapes(13, LAYERED, ISOLATED_LAYERS)
			.traits(16, SPIRED, CLIFFED, JAGGED, STRATIFIED, ARCHIPELAGIC)
			.traits(9, BRIDGED, OVERHANGING, SPARSE)
			.traits(-9, FLAT, DENSE)
			.build();

	private static final ThemeEntry CRYSTAL_AETHER = entry(
			"crystal_aether", "Crystal Aether",
			palette("#9aa7ff", "#d8c9ff", "#527cc6", "#7cc9ad", "#b08cff"),
			0.52f, 0.84f,
			kinds(CRYSTAL_CAVES, CRYSTAL_GARDEN, ASTRAL_MEADOW),
			kinds(LUMINOUS_FOREST, GEODE_GARDEN, VOID_WASTES)
	).shapes(22, FLOATING_ISLANDS, VOID, FRAGMENTED, COLUMNAR, CELLULAR, INTERIOR)
			.shapes(15, CEILING, POCKETED, CAVERNOUS)
			.traits(16, SPIRED, CRATERED, PERFORATED, WARPED)
			.traits(10, STRATIFIED, BRIDGED, ARCHIPELAGIC)
			.traits(-8, DUNED)
			.build();

	private static final ThemeEntry DUSTFALL_SKY = entry(
			"dustfall_sky", "Dustfall Sky",
			palette("#d09a70", "#c2a28b", "#6d6f7d", "#a89a5d", "#b47a54"),
			0.42f, 0.66f,
			kinds(ROCK_DESERT, ASH_BARRENS, VOID_WASTES),
			kinds(SALT_FLATS, CHORUS_WASTES, STONY_BARRENS)
	).shapes(22, FLOATING_ISLANDS, FRAGMENTED, VOID, COLUMNAR)
			.shapes(13, CEILING, ISOLATED_LAYERS, SURFACE)
			.traits(16, SPARSE, ERODED, CRATERED, DUNED, ARCHIPELAGIC)
			.traits(9, JAGGED, WARPED, ISOLATED)
			.traits(-9, DENSE)
			.build();

	private static final ThemeEntry CHORUS_VOID = entry(
			"chorus_void", "Chorus Void",
			palette("#34325d", "#25213a", "#1b2338", "#7066a0", "#a178c2"),
			0.42f, 0.82f,
			kinds(CHORUS_WASTES, VOID_WASTES, ASTRAL_MEADOW),
			kinds(STONY_BARRENS, CRYSTAL_CAVES, CRYSTAL_GARDEN)
	).shapes(23, VOID, FLOATING_ISLANDS, FRAGMENTED, COLUMNAR, CELLULAR)
			.shapes(14, CEILING, ISOLATED_LAYERS, INTERIOR)
			.traits(17, SPARSE, ARCHIPELAGIC, WARPED, ISOLATED)
			.traits(10, SPIRED, BRIDGED, CRATERED)
			.traits(-10, DENSE, CONTINENTAL)
			.build();

	private static final ThemeEntry STARLESS_REACHES = entry(
			"starless_reaches", "Starless Reaches",
			palette("#1d2035", "#11131d", "#101525", "#454266", "#6a5b91"),
			0.44f, 0.86f,
			kinds(VOID_WASTES, SHADOW_CAVES, CHORUS_WASTES),
			kinds(STONY_BARRENS, ABYSSAL_SEA, OBSIDIAN_FIELDS)
	).shapes(23, VOID, FRAGMENTED, INTERIOR, CELLULAR, POCKETED)
			.shapes(15, CAVERNOUS, CEILING, FLOATING_ISLANDS)
			.traits(17, SPARSE, ISOLATED, WARPED, CRATERED)
			.traits(10, OCEANIC, PERFORATED, LABYRINTHINE)
			.traits(-9, DENSE)
			.build();

	private static final ThemeEntry OBSIDIAN_GARDEN = entry(
			"obsidian_garden", "Obsidian Garden",
			palette("#332b44", "#2b2834", "#171b28", "#5e5b76", "#9266a8"),
			0.48f, 0.86f,
			kinds(OBSIDIAN_FIELDS, VOID_WASTES, CRYSTAL_GARDEN),
			kinds(CHORUS_WASTES, GEODE_GARDEN, SHADOW_CAVES)
	).shapes(23, VOID, FRAGMENTED, CELLULAR, COLUMNAR, CAVERNOUS, INTERIOR)
			.shapes(15, FLOATING_ISLANDS, POCKETED, CEILING)
			.traits(17, CRATERED, SPIRED, STRATIFIED, WARPED)
			.traits(10, PERFORATED, ISOLATED, JAGGED)
			.traits(-8, SMOOTH)
			.build();

	private static final ThemeEntry GOLDEN_CHORUS = entry(
			"golden_chorus", "Golden Chorus",
			palette("#d0b66a", "#c6b08d", "#5f6688", "#9b9560", "#c7925f"),
			0.48f, 0.82f,
			kinds(CHORUS_WASTES, ASTRAL_MEADOW, STONY_BARRENS),
			kinds(ROCK_DESERT, SALT_FLATS, CRYSTAL_GARDEN)
	).shapes(22, VOID, FLOATING_ISLANDS, FRAGMENTED, COLUMNAR)
			.shapes(13, SURFACE, LAYERED, ISOLATED_LAYERS)
			.traits(16, DUNED, ARCHIPELAGIC, SPARSE, SPIRED)
			.traits(9, WARPED, BRIDGED, CRATERED)
			.traits(-9, DENSE, OCEANIC)
			.build();

	private static final ThemeEntry ASTRAL_BADLANDS = entry(
			"astral_badlands", "Astral Badlands",
			palette("#b37d89", "#a78a9f", "#4d5479", "#8c7f5a", "#b86690"),
			0.46f, 0.84f,
			kinds(BADLANDS, VOID_WASTES, ROCK_DESERT),
			kinds(CRYSTAL_CAVES, CHORUS_WASTES, SALT_FLATS)
	).shapes(22, VOID, FRAGMENTED, SURFACE, FLOATING_ISLANDS, COLUMNAR)
			.shapes(14, LAYERED, ISOLATED_LAYERS)
			.traits(17, CANYONED, CRATERED, ERODED, WARPED)
			.traits(10, STRATIFIED, SPARSE, RIFTED)
			.traits(-8, DENSE, SMOOTH)
			.build();

	private static final ThemeEntry DREAMSPORE_WOODS = entry(
			"dreamspore_woods", "Dreamspore Woods",
			palette("#8f7ad6", "#bea9ce", "#4f607f", "#688857", "#ba78b0"),
			0.58f, 0.86f,
			kinds(FUNGAL_FOREST, FUNGAL_CAVES, LUMINOUS_FOREST),
			kinds(SHADOW_FOREST, LUSH_CAVES, BLOSSOM_FOREST)
	).shapes(21, CAVERNOUS, INTERIOR, POCKETED, CELLULAR, SURFACE, FLOATING_ISLANDS)
			.shapes(14, TUBULAR, CEILING, LAYERED)
			.traits(15, DENSE, LABYRINTHINE, SMOOTH, PERFORATED)
			.traits(9, WARPED, KARSTIC, BRIDGED)
			.traits(-9, SPARSE, DUNED)
			.build();

	private static final ThemeEntry BLACK_GLASS_SHORES = entry(
			"black_glass_shores", "Black Glass Shores",
			palette("#6f859d", "#7c7e83", "#233142", "#70736d", "#8b6f8f"),
			0.42f, 0.76f,
			kinds(ROCKY_COAST, DUNE_COAST, OBSIDIAN_FIELDS),
			kinds(DEEP_OCEAN, VOLCANIC_HIGHLANDS, CRYSTAL_CAVES)
	).shapes(20, SURFACE, FLOATING_ISLANDS, FRAGMENTED, INTERIOR, DUAL_SURFACE)
			.shapes(13, VOID, LAYERED, ISOLATED_LAYERS)
			.traits(15, OCEANIC, CLIFFED, STRATIFIED, ERODED)
			.traits(9, ARCHIPELAGIC, JAGGED, WARPED)
			.traits(-8, DENSE, SMOOTH)
			.build();

	private static final List<ThemeEntry> ENTRIES = List.of(
			EMERALD_WILDWOOD, AMBER_GROVE, BLOSSOM_MIST, JADE_RAINFOREST, MOONLIT_ORCHARD,
			FEYSPRING_VALE, RUNEBLOOM_FIELDS, AURORA_TAIGA, BLUEGLASS_TUNDRA, PHANTOM_TUNDRA,
			STORMPEAK_HEIGHTS, COPPER_SAVANNA, SAPPHIRE_STEPPE, ASHEN_PRAIRIE,
			SUNSCORCHED_BADLANDS, SINGING_DUNES, SALTWIND_FLATS, GLASS_DESERT,
			VERDANT_MIRE, SHADOWFEN, SILVER_MANGROVE, PEARLWOOD_FEN,
			WINDWORN_ISLES, CORAL_PRISM, CELESTIAL_REEF, SUNKEN_STARS,
			GLOWROOT_CAVES, OPAL_CAVERNS, MYCELIUM_CATHEDRAL, LUMINESCENT_DEPTHS,
			VIRIDIAN_CHASM, ABYSSAL_GEODE, EMBER_WASTES_THEME, BRIMSTONE_SEA,
			CINDER_PEAKS, SULFUR_VENTS, SCARLET_RIFTS, AERIAL_GARDEN,
			SHALE_AETHER, CRYSTAL_AETHER, DUSTFALL_SKY, CHORUS_VOID,
			STARLESS_REACHES, OBSIDIAN_GARDEN, GOLDEN_CHORUS, ASTRAL_BADLANDS,
			DREAMSPORE_WOODS, BLACK_GLASS_SHORES
	);

	private static final Map<String, ThemeEntry> BY_ID;
	private static final Map<BiomeTheme, ThemeEntry> BY_THEME;

	static {
		Map<String, ThemeEntry> byId = new LinkedHashMap<>();
		Map<BiomeTheme, ThemeEntry> byTheme = new LinkedHashMap<>();
		EnumMap<TerrainShape, Integer> shapeCoverage = new EnumMap<>(TerrainShape.class);

		for (ThemeEntry entry : ENTRIES) {
			ThemeEntry previous = byId.put(entry.theme().id(), entry);
			if (previous != null) {
				throw new IllegalStateException("Duplicate biome theme id: " + entry.theme().id());
			}
			byTheme.put(entry.theme(), entry);
			entry.shapeWeights().keySet().forEach(shape -> shapeCoverage.merge(shape, 1, Integer::sum));
		}

		for (TerrainShape shape : TerrainShape.values()) {
			if (shapeCoverage.getOrDefault(shape, 0) == 0) {
				throw new IllegalStateException("No biome themes support terrain shape " + shape);
			}
		}

		BY_ID = Collections.unmodifiableMap(byId);
		BY_THEME = Collections.unmodifiableMap(byTheme);
	}

	/**
	 * Selects a theme using weighted compatibility with a terrain shape and its traits.
	 */
	public static BiomeTheme themeFor(TerrainShape shape, Set<TerrainTrait> traits, Random random) {
		Objects.requireNonNull(random, "random");
		List<ThemeMatch> matches = matchesFor(shape, traits);
		if (matches.isEmpty()) {
			throw new IllegalStateException("No biome themes support terrain shape " + shape);
		}

		int cutoff = Math.max(1, Math.round(matches.get(0).score() * SELECTION_CUTOFF));
		List<ThemeMatch> candidates = matches.stream()
				.takeWhile(match -> match.score() >= cutoff)
				.toList();

		long totalWeight = candidates.stream().mapToLong(ThemeMatch::score).sum();
		long roll = random.nextLong(totalWeight);
		for (ThemeMatch match : candidates) {
			roll -= match.score();
			if (roll < 0L) {
				return match.theme();
			}
		}
		return candidates.get(candidates.size() - 1).theme();
	}

	/**
	 * Returns every compatible theme sorted from strongest to weakest match.
	 */
	public static List<ThemeMatch> matchesFor(TerrainShape shape, Set<TerrainTrait> traits) {
		Objects.requireNonNull(shape, "shape");
		Objects.requireNonNull(traits, "traits");

		Set<TerrainTrait> stableTraits = traits.isEmpty()
				? Set.of()
				: Set.copyOf(new LinkedHashSet<>(traits));

		List<ThemeMatch> matches = new ArrayList<>();
		for (ThemeEntry entry : ENTRIES) {
			int score = entry.score(shape, stableTraits);
			if (score > 0) {
				matches.add(new ThemeMatch(entry.theme(), score));
			}
		}

		matches.sort(Comparator
				.comparingInt(ThemeMatch::score)
				.reversed()
				.thenComparing(match -> match.theme().id()));
		return List.copyOf(matches);
	}

	/**
	 * Calculates a theme's selection weight, or zero if it does not support the shape.
	 */
	public static int score(BiomeTheme theme, TerrainShape shape, Set<TerrainTrait> traits) {
		Objects.requireNonNull(theme, "theme");
		Objects.requireNonNull(shape, "shape");
		Objects.requireNonNull(traits, "traits");
		ThemeEntry entry = BY_THEME.get(theme);
		return entry == null ? 0 : entry.score(shape, traits);
	}

	public static TerrainAffinity affinityFor(BiomeTheme theme) {
		Objects.requireNonNull(theme, "theme");
		ThemeEntry entry = BY_THEME.get(theme);
		if (entry == null) {
			throw new IllegalArgumentException("Unknown biome theme: " + theme.id());
		}
		return new TerrainAffinity(entry.shapeWeights(), entry.traitWeights());
	}

	public static List<BiomeTheme> allThemes() {
		return ENTRIES.stream().map(ThemeEntry::theme).toList();
	}

	public static BiomeTheme byId(String id) {
		Objects.requireNonNull(id, "id");
		ThemeEntry entry = BY_ID.get(id);
		if (entry == null) {
			throw new IllegalArgumentException("Unknown biome theme id: " + id);
		}
		return entry.theme();
	}

	/**
	 * Returns every theme capable of producing the supplied biome kind.
	 */
	public static List<BiomeTheme> themesFor(BiomeKind kind) {
		Objects.requireNonNull(kind, "kind");
		return ENTRIES.stream()
				.map(ThemeEntry::theme)
				.filter(theme -> theme.allBiomes().contains(kind))
				.toList();
	}

	private static ThemeEntry.Builder entry(
			String id,
			String displayName,
			BiomeTheme.Palette palette,
			float accentChance,
			float visualStrength,
			List<BiomeKind> core,
			List<BiomeKind> accent
	) {
		return new ThemeEntry.Builder(new BiomeTheme(
				id,
				displayName,
				core,
				accent,
				palette,
				accentChance,
				visualStrength
		));
	}

	private static BiomeTheme.Palette palette(
			String sky,
			String fog,
			String water,
			String grass,
			String foliage
	) {
		return new BiomeTheme.Palette(sky, fog, water, grass, foliage);
	}

	private static List<BiomeKind> kinds(BiomeKind... kinds) {
		return List.of(kinds);
	}

	public record ThemeMatch(BiomeTheme theme, int score) {}

	public record TerrainAffinity(
			Map<TerrainShape, Integer> shapeWeights,
			Map<TerrainTrait, Integer> traitWeights
	) {
		public TerrainAffinity {
			shapeWeights = immutableEnumMap(TerrainShape.class, shapeWeights);
			traitWeights = immutableEnumMap(TerrainTrait.class, traitWeights);
		}
	}

	private record ThemeEntry(
			BiomeTheme theme,
			Map<TerrainShape, Integer> shapeWeights,
			Map<TerrainTrait, Integer> traitWeights
	) {
		private ThemeEntry {
			Objects.requireNonNull(theme, "theme");
			shapeWeights = immutableEnumMap(TerrainShape.class, shapeWeights);
			traitWeights = immutableEnumMap(TerrainTrait.class, traitWeights);
			if (shapeWeights.isEmpty()) {
				throw new IllegalArgumentException("Theme has no supported terrain shapes: " + theme.id());
			}
		}

		int score(TerrainShape shape, Set<TerrainTrait> traits) {
			int shapeWeight = shapeWeights.getOrDefault(shape, 0);
			if (shapeWeight <= 0) {
				return 0;
			}

			int score = shapeWeight;
			for (TerrainTrait trait : traits) {
				score += traitWeights.getOrDefault(trait, 0);
			}
			return Math.max(1, score);
		}

		private static final class Builder {
			private final BiomeTheme theme;
			private final EnumMap<TerrainShape, Integer> shapeWeights = new EnumMap<>(TerrainShape.class);
			private final EnumMap<TerrainTrait, Integer> traitWeights = new EnumMap<>(TerrainTrait.class);

			private Builder(BiomeTheme theme) {
				this.theme = theme;
			}

			Builder shapes(int weight, TerrainShape... shapes) {
				if (weight <= 0) {
					throw new IllegalArgumentException("Shape weights must be positive");
				}
				for (TerrainShape shape : shapes) {
					shapeWeights.put(Objects.requireNonNull(shape, "shape"), weight);
				}
				return this;
			}

			Builder traits(int weight, TerrainTrait... traits) {
				if (weight == 0) {
					throw new IllegalArgumentException("Trait weights cannot be zero");
				}
				for (TerrainTrait trait : traits) {
					traitWeights.put(Objects.requireNonNull(trait, "trait"), weight);
				}
				return this;
			}

			ThemeEntry build() {
				return new ThemeEntry(theme, shapeWeights, traitWeights);
			}
		}
	}

	private static <K extends Enum<K>> Map<K, Integer> immutableEnumMap(
			Class<K> keyType,
			Map<K, Integer> source
	) {
		EnumMap<K, Integer> copy = new EnumMap<>(keyType);
		copy.putAll(source);
		return Collections.unmodifiableMap(copy);
	}
}
