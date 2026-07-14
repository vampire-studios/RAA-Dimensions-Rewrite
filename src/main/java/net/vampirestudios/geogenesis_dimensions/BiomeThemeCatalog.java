package net.vampirestudios.geogenesis_dimensions;

import java.util.Collections;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import java.util.Random;

/**
 * Catalog of reusable biome themes and their compatibility with terrain profiles.
 * <p>
 * Terrain profile and biome theme are intentionally separate. A skylands dimension can
 * roll an arid, oceanic, crystal, lush, or void theme; a cavern profile can roll lush,
 * abyssal, fungal, or geothermal themes. This keeps terrain profiles generic instead
 * of growing SKYLANDS_LUSH/CAVERN_GEOTHERMAL/etc. variants.
 */
public final class BiomeThemeCatalog {

	private BiomeThemeCatalog() {}

	private static final BiomeTheme EMERALD_WILDWOOD = theme("emerald_wildwood", "Emerald Wildwood",
			palette("#7fb7ff", "#bfd9d8", "#2f78a8", "#4fa75f", "#5fb86d"), 0.28f, 0.55f,
			kinds(BiomeKind.TEMPERATE_FOREST, BiomeKind.BOREAL_FOREST, BiomeKind.PLAINS, BiomeKind.MEADOW),
			kinds(BiomeKind.BLOSSOM_FOREST, BiomeKind.MUSHROOM_FIELDS, BiomeKind.LAKE));
	private static final BiomeTheme AMBER_GROVE = theme("amber_grove", "Amber Grove",
			palette("#efad73", "#dfc59a", "#4b7192", "#b19045", "#d0773e"), 0.34f, 0.62f,
			kinds(BiomeKind.AUTUMN_FOREST, BiomeKind.MEDITERRANEAN_FOREST, BiomeKind.PRAIRIE, BiomeKind.STEPPE),
			kinds(BiomeKind.TEMPERATE_FOREST, BiomeKind.COAST_CLIFF));
	private static final BiomeTheme BLOSSOM_MIST = theme("blossom_mist", "Blossom Mist",
			palette("#b8a7ff", "#ead7ef", "#5f92c8", "#8fc87f", "#d58fb6"), 0.42f, 0.68f,
			kinds(BiomeKind.BLOSSOM_FOREST, BiomeKind.MEADOW, BiomeKind.PLAINS),
			kinds(BiomeKind.TEMPERATE_FOREST, BiomeKind.LAKE, BiomeKind.GLOWING_FOREST));
	private static final BiomeTheme JADE_RAINFOREST = theme("jade_rainforest", "Jade Rainforest",
			palette("#58c7ff", "#9fe5ca", "#1ca0ba", "#24b85e", "#25a873"), 0.35f, 0.7f,
			kinds(BiomeKind.TROPICAL_RAIN_FOREST, BiomeKind.MANGROVE_SWAMP, BiomeKind.OCEAN_TROPICAL),
			kinds(BiomeKind.COAST_BEACH, BiomeKind.RIVER, BiomeKind.GLOWING_FOREST));
	private static final BiomeTheme CORAL_PRISM = theme("coral_prism", "Coral Prism",
			palette("#3bd0ff", "#bceadf", "#0a9fc0", "#62c46b", "#ff77a8"), 0.5f, 0.82f,
			kinds(BiomeKind.OCEAN_TROPICAL, BiomeKind.COAST_BEACH, BiomeKind.MANGROVE_SWAMP),
			kinds(BiomeKind.TROPICAL_RAIN_FOREST, BiomeKind.BLOSSOM_FOREST, BiomeKind.LAKE));
	private static final BiomeTheme SUNSCORCHED_BADLANDS = theme("sunscorched_badlands", "Sunscorched Badlands",
			palette("#f0a85f", "#e2bd82", "#557083", "#c79a45", "#b76a3d"), 0.32f, 0.66f,
			kinds(BiomeKind.DESERT_ROCKY, BiomeKind.DESERT_SANDY, BiomeKind.SEMI_ARID_GRASSLAND),
			kinds(BiomeKind.SALT_FLATS, BiomeKind.STEPPE, BiomeKind.VOLCANIC_MOUNTAIN));
	private static final BiomeTheme SALTWIND_FLATS = theme("saltwind_flats", "Saltwind Flats",
			palette("#dfe9f2", "#e8e2cb", "#7c97a6", "#d1cf9a", "#c8b47b"), 0.42f, 0.58f,
			kinds(BiomeKind.SALT_FLATS, BiomeKind.COAST_DUNES, BiomeKind.DESERT_SANDY),
			kinds(BiomeKind.SEMI_ARID_GRASSLAND, BiomeKind.OCEAN_TEMPERATE));
	private static final BiomeTheme BLUEGLASS_TUNDRA = theme("blueglass_tundra", "Blueglass Tundra",
			palette("#b9d8ff", "#d8e5f4", "#6a92b8", "#a8c6c8", "#bfd5d1"), 0.34f, 0.62f,
			kinds(BiomeKind.TUNDRA, BiomeKind.ALPINE_MOUNTAIN, BiomeKind.OCEAN_FROZEN),
			kinds(BiomeKind.STONY_PEAKS, BiomeKind.LAKE));
	private static final BiomeTheme STORMPEAK_HEIGHTS = theme("stormpeak_heights", "Stormpeak Heights",
			palette("#899fc5", "#b8bec7", "#385f7f", "#7e9467", "#8f9f76"), 0.36f, 0.54f,
			kinds(BiomeKind.HIGHLANDS, BiomeKind.STONY_PEAKS, BiomeKind.ALPINE_MOUNTAIN),
			kinds(BiomeKind.VOLCANIC_MOUNTAIN, BiomeKind.CAVERN_CRYSTAL));
	private static final BiomeTheme CINDER_PEAKS = theme("cinder_peaks", "Cinder Peaks",
			palette("#8d5648", "#7a6a64", "#594238", "#776b4c", "#8d5842"), 0.44f, 0.7f,
			kinds(BiomeKind.VOLCANIC_MOUNTAIN, BiomeKind.STONY_PEAKS, BiomeKind.DESERT_ROCKY),
			kinds(BiomeKind.INFERNAL_BASALT, BiomeKind.HIGHLANDS));
	private static final BiomeTheme VERDANT_MIRE = theme("verdant_mire", "Verdant Mire",
			palette("#6f8f78", "#6e7f65", "#2f5843", "#4f8d57", "#5d8f62"), 0.42f, 0.68f,
			kinds(BiomeKind.SWAMP, BiomeKind.MARSH, BiomeKind.FEN),
			kinds(BiomeKind.BOG, BiomeKind.MANGROVE_SWAMP, BiomeKind.SHADOW_FEN));
	private static final BiomeTheme SHADOWFEN = theme("shadowfen", "Shadowfen",
			palette("#4a5368", "#3f4744", "#182d2f", "#415739", "#5a4f74"), 0.48f, 0.78f,
			kinds(BiomeKind.SHADOW_FEN, BiomeKind.BOG, BiomeKind.SWAMP),
			kinds(BiomeKind.DEEP_DARK, BiomeKind.FUNGAL_FOREST, BiomeKind.CAVERN_LUSH));
	private static final BiomeTheme WINDWORN_ISLES = theme("windworn_isles", "Windworn Isles",
			palette("#74bfff", "#c4dfeb", "#2c92bd", "#87b86b", "#a0b879"), 0.4f, 0.62f,
			kinds(BiomeKind.COAST_BEACH, BiomeKind.COAST_CLIFF, BiomeKind.OCEAN_TEMPERATE, BiomeKind.RIVER),
			kinds(BiomeKind.COAST_DUNES, BiomeKind.LAKE, BiomeKind.PRAIRIE));
	private static final BiomeTheme AERIAL_GARDEN = theme("aerial_garden", "Aerial Garden",
			palette("#8fd3ff", "#d4efe7", "#63b7d2", "#86cf6e", "#9fdc82"), 0.45f, 0.72f,
			kinds(BiomeKind.SKY_ISLANDS_LUSH, BiomeKind.MEADOW, BiomeKind.BLOSSOM_FOREST),
			kinds(BiomeKind.TEMPERATE_FOREST, BiomeKind.PLAINS, BiomeKind.GLOWING_FOREST));
	private static final BiomeTheme SHALE_AETHER = theme("shale_aether", "Shale Aether",
			palette("#a4b4d8", "#c8cbd2", "#597d9d", "#8b967a", "#9b9b88"), 0.38f, 0.58f,
			kinds(BiomeKind.SKY_ISLANDS_STONY, BiomeKind.STONY_PEAKS, BiomeKind.HIGHLANDS),
			kinds(BiomeKind.CAVERN_CRYSTAL, BiomeKind.SKY_ISLANDS_BARREN));
	private static final BiomeTheme DUSTFALL_SKY = theme("dustfall_sky", "Dustfall Sky",
			palette("#d09a70", "#c2a28b", "#6d6f7d", "#a89a5d", "#b47a54"), 0.42f, 0.66f,
			kinds(BiomeKind.SKY_ISLANDS_BARREN, BiomeKind.DESERT_ROCKY, BiomeKind.VOID_MEADOW),
			kinds(BiomeKind.SALT_FLATS, BiomeKind.END_ISLANDS));
	private static final BiomeTheme CRYSTAL_AETHER = theme("crystal_aether", "Crystal Aether",
			palette("#9aa7ff", "#d8c9ff", "#527cc6", "#7cc9ad", "#b08cff"), 0.52f, 0.84f,
			kinds(BiomeKind.CAVERN_CRYSTAL, BiomeKind.GEODE_GARDEN, BiomeKind.SKY_ISLANDS_LUSH),
			kinds(BiomeKind.GLOWING_FOREST, BiomeKind.VOID_MEADOW));
	private static final BiomeTheme GLOWROOT_CAVES = theme("glowroot_caves", "Glowroot Caves",
			palette("#355a55", "#2d3f39", "#1c3d45", "#38aa70", "#6fd28a"), 0.5f, 0.78f,
			kinds(BiomeKind.CAVERN_LUSH, BiomeKind.GLOWING_FOREST, BiomeKind.FUNGAL_FOREST),
			kinds(BiomeKind.MUSHROOM_FIELDS, BiomeKind.GEODE_GARDEN));
	private static final BiomeTheme ABYSSAL_GEODE = theme("abyssal_geode", "Abyssal Geode",
			palette("#1b2440", "#171c29", "#101b2d", "#34536c", "#5c4e9b"), 0.52f, 0.86f,
			kinds(BiomeKind.DEEP_DARK, BiomeKind.CAVERN_CRYSTAL, BiomeKind.GEODE_GARDEN),
			kinds(BiomeKind.SHADOW_FEN, BiomeKind.FUNGAL_FOREST));
	private static final BiomeTheme SULFUR_VENTS = theme("sulfur_vents", "Sulfur Vents",
			palette("#9f5b35", "#6d4c3d", "#4e352c", "#8f7750", "#b06a35"), 0.44f, 0.78f,
			kinds(BiomeKind.CAVERN_DRIPSTONE, BiomeKind.VOLCANIC_MOUNTAIN, BiomeKind.INFERNAL_BASALT),
			kinds(BiomeKind.INFERNAL_BRIMSTONE, BiomeKind.DESERT_ROCKY));
	private static final BiomeTheme EMBER_WASTES = theme("ember_wastes", "Ember Wastes",
			palette("#6f1c14", "#3e1714", "#3f211a", "#584033", "#a23b21"), 0.36f, 0.82f,
			kinds(BiomeKind.INFERNAL_WASTES, BiomeKind.VOLCANIC_MOUNTAIN),
			kinds(BiomeKind.INFERNAL_BASALT, BiomeKind.DESERT_ROCKY));
	private static final BiomeTheme BRIMSTONE_SEA = theme("brimstone_sea", "Brimstone Sea",
			palette("#9a461f", "#58331e", "#4d3120", "#736031", "#c88932"), 0.42f, 0.86f,
			kinds(BiomeKind.INFERNAL_BRIMSTONE, BiomeKind.INFERNAL_WASTES),
			kinds(BiomeKind.INFERNAL_BASALT, BiomeKind.VOLCANIC_MOUNTAIN));
	private static final BiomeTheme CHORUS_VOID = theme("chorus_void", "Chorus Void",
			palette("#34325d", "#25213a", "#1b2338", "#7066a0", "#a178c2"), 0.42f, 0.82f,
			kinds(BiomeKind.END_ISLANDS, BiomeKind.VOID_MEADOW),
			kinds(BiomeKind.SKY_ISLANDS_BARREN, BiomeKind.CAVERN_CRYSTAL));
	private static final BiomeTheme STARLESS_REACHES = theme("starless_reaches", "Starless Reaches",
			palette("#1d2035", "#11131d", "#101525", "#454266", "#6a5b91"), 0.44f, 0.86f,
			kinds(BiomeKind.VOID_MEADOW, BiomeKind.END_ISLANDS),
			kinds(BiomeKind.SKY_ISLANDS_BARREN, BiomeKind.DEEP_DARK));
	private static final BiomeTheme MOONLIT_ORCHARD = theme("moonlit_orchard", "Moonlit Orchard",
			palette("#7aa8ff", "#d7ddf7", "#3d6f9f", "#5e8f87", "#9b95d6"), 0.48f, 0.78f,
			kinds(BiomeKind.BLOSSOM_FOREST, BiomeKind.MEADOW, BiomeKind.TEMPERATE_FOREST),
			kinds(BiomeKind.GLOWING_FOREST, BiomeKind.VOID_MEADOW, BiomeKind.LAKE));
	private static final BiomeTheme AURORA_TAIGA = theme("aurora_taiga", "Aurora Taiga",
			palette("#74c4df", "#cfe5f2", "#3a82a0", "#6ca483", "#7fd3bd"), 0.38f, 0.68f,
			kinds(BiomeKind.BOREAL_FOREST, BiomeKind.TUNDRA, BiomeKind.ALPINE_MOUNTAIN),
			kinds(BiomeKind.GLOWING_FOREST, BiomeKind.OCEAN_FROZEN, BiomeKind.LAKE));
	private static final BiomeTheme RUNEBLOOM_FIELDS = theme("runebloom_fields", "Runebloom Fields",
			palette("#91baff", "#e4d2ff", "#6290b5", "#8ac95f", "#c47ad8"), 0.54f, 0.82f,
			kinds(BiomeKind.MEADOW, BiomeKind.PLAINS, BiomeKind.BLOSSOM_FOREST),
			kinds(BiomeKind.GLOWING_FOREST, BiomeKind.GEODE_GARDEN, BiomeKind.MUSHROOM_FIELDS));
	private static final BiomeTheme GLASS_DESERT = theme("glass_desert", "Glass Desert",
			palette("#edd08f", "#f1ddb0", "#8ab0be", "#c7b875", "#de9f62"), 0.38f, 0.72f,
			kinds(BiomeKind.DESERT_SANDY, BiomeKind.SALT_FLATS, BiomeKind.DESERT_ROCKY),
			kinds(BiomeKind.CAVERN_CRYSTAL, BiomeKind.GEODE_GARDEN, BiomeKind.COAST_DUNES));
	private static final BiomeTheme SINGING_DUNES = theme("singing_dunes", "Singing Dunes",
			palette("#e2a35f", "#d8b787", "#6f889b", "#b9a55b", "#c56c50"), 0.44f, 0.7f,
			kinds(BiomeKind.DESERT_SANDY, BiomeKind.COAST_DUNES, BiomeKind.SEMI_ARID_GRASSLAND),
			kinds(BiomeKind.SALT_FLATS, BiomeKind.SKY_ISLANDS_BARREN, BiomeKind.PRAIRIE));
	private static final BiomeTheme BLOODLEAF_GROVE = theme("bloodleaf_grove", "Bloodleaf Grove",
			palette("#9c5265", "#b88b8a", "#604c66", "#846a45", "#bf3545"), 0.42f, 0.78f,
			kinds(BiomeKind.AUTUMN_FOREST, BiomeKind.MEDITERRANEAN_FOREST, BiomeKind.SHADOW_FEN),
			kinds(BiomeKind.BLOSSOM_FOREST, BiomeKind.FUNGAL_FOREST, BiomeKind.BOG));
	private static final BiomeTheme SILVER_MANGROVE = theme("silver_mangrove", "Silver Mangrove",
			palette("#a6d6e4", "#cbd7cf", "#5d94a0", "#6fa875", "#a6bdac"), 0.46f, 0.76f,
			kinds(BiomeKind.MANGROVE_SWAMP, BiomeKind.SWAMP, BiomeKind.MARSH),
			kinds(BiomeKind.OCEAN_TEMPERATE, BiomeKind.RIVER, BiomeKind.GLOWING_FOREST));
	private static final BiomeTheme CELESTIAL_REEF = theme("celestial_reef", "Celestial Reef",
			palette("#50c7ff", "#c2ddff", "#2479bf", "#5abf9c", "#9385dc"), 0.56f, 0.88f,
			kinds(BiomeKind.OCEAN_TROPICAL, BiomeKind.SKY_ISLANDS_LUSH, BiomeKind.VOID_MEADOW),
			kinds(BiomeKind.CAVERN_CRYSTAL, BiomeKind.BLOSSOM_FOREST, BiomeKind.LAKE));
	private static final BiomeTheme MIRROR_MARSH = theme("mirror_marsh", "Mirror Marsh",
			palette("#83a8bb", "#aab8ba", "#315d66", "#667f64", "#879f9b"), 0.48f, 0.8f,
			kinds(BiomeKind.MARSH, BiomeKind.FEN, BiomeKind.LAKE),
			kinds(BiomeKind.SHADOW_FEN, BiomeKind.GEODE_GARDEN, BiomeKind.RIVER));
	private static final BiomeTheme DREAMSPORE_WOODS = theme("dreamspore_woods", "Dreamspore Woods",
			palette("#8f7ad6", "#bea9ce", "#4f607f", "#688857", "#ba78b0"), 0.58f, 0.86f,
			kinds(BiomeKind.FUNGAL_FOREST, BiomeKind.MUSHROOM_FIELDS, BiomeKind.GLOWING_FOREST),
			kinds(BiomeKind.SHADOW_FEN, BiomeKind.CAVERN_LUSH, BiomeKind.BLOSSOM_FOREST));
	private static final BiomeTheme ASHEN_PRAIRIE = theme("ashen_prairie", "Ashen Prairie",
			palette("#b08673", "#9d9289", "#5d6775", "#87805b", "#a15e4f"), 0.34f, 0.64f,
			kinds(BiomeKind.PRAIRIE, BiomeKind.STEPPE, BiomeKind.SEMI_ARID_GRASSLAND),
			kinds(BiomeKind.VOLCANIC_MOUNTAIN, BiomeKind.DESERT_ROCKY, BiomeKind.SALT_FLATS));
	private static final BiomeTheme THUNDERSTEPPE = theme("thundersteppe", "Thundersteppe",
			palette("#7d8fb1", "#aeb1a6", "#405d75", "#8b9652", "#b89a4d"), 0.4f, 0.7f,
			kinds(BiomeKind.STEPPE, BiomeKind.HIGHLANDS, BiomeKind.PRAIRIE),
			kinds(BiomeKind.STONY_PEAKS, BiomeKind.SAVANNA, BiomeKind.COAST_CLIFF));
	private static final BiomeTheme OPAL_CAVERNS = theme("opal_caverns", "Opal Caverns",
			palette("#9dd1e0", "#c9bddf", "#3f7291", "#6fb58c", "#d28fd4"), 0.58f, 0.9f,
			kinds(BiomeKind.CAVERN_CRYSTAL, BiomeKind.GEODE_GARDEN, BiomeKind.CAVERN_LUSH),
			kinds(BiomeKind.GLOWING_FOREST, BiomeKind.DEEP_DARK, BiomeKind.MUSHROOM_FIELDS));
	private static final BiomeTheme LUMINESCENT_DEPTHS = theme("luminescent_depths", "Luminescent Depths",
			palette("#29536b", "#20333f", "#123448", "#39a988", "#72d8b1"), 0.62f, 0.9f,
			kinds(BiomeKind.CAVERN_LUSH, BiomeKind.GLOWING_FOREST, BiomeKind.DEEP_DARK),
			kinds(BiomeKind.FUNGAL_FOREST, BiomeKind.GEODE_GARDEN, BiomeKind.SHADOW_FEN));
	private static final BiomeTheme MYCELIUM_CATHEDRAL = theme("mycelium_cathedral", "Mycelium Cathedral",
			palette("#6a5689", "#9c8aa0", "#35405e", "#738057", "#b386a5"), 0.58f, 0.84f,
			kinds(BiomeKind.FUNGAL_FOREST, BiomeKind.MUSHROOM_FIELDS, BiomeKind.CAVERN_LUSH),
			kinds(BiomeKind.DEEP_DARK, BiomeKind.GLOWING_FOREST, BiomeKind.SHADOW_FEN));
	private static final BiomeTheme SUNKEN_STARS = theme("sunken_stars", "Sunken Stars",
			palette("#324c89", "#1d2740", "#11234f", "#4c6f83", "#8a7fd8"), 0.54f, 0.9f,
			kinds(BiomeKind.DEEP_DARK, BiomeKind.OCEAN_FROZEN, BiomeKind.VOID_MEADOW),
			kinds(BiomeKind.CAVERN_CRYSTAL, BiomeKind.END_ISLANDS, BiomeKind.LAKE));
	private static final BiomeTheme OBSIDIAN_GARDEN = theme("obsidian_garden", "Obsidian Garden",
			palette("#332b44", "#2b2834", "#171b28", "#5e5b76", "#9266a8"), 0.48f, 0.86f,
			kinds(BiomeKind.VOID_MEADOW, BiomeKind.END_ISLANDS, BiomeKind.CAVERN_CRYSTAL),
			kinds(BiomeKind.SKY_ISLANDS_BARREN, BiomeKind.GEODE_GARDEN, BiomeKind.DEEP_DARK));
	private static final BiomeTheme ELDERSHADOW_WOODS = theme("eldershadow_woods", "Eldershadow Woods",
			palette("#44505d", "#3a423f", "#152831", "#3d5b43", "#6c5980"), 0.5f, 0.82f,
			kinds(BiomeKind.SHADOW_FEN, BiomeKind.BOREAL_FOREST, BiomeKind.FUNGAL_FOREST),
			kinds(BiomeKind.DEEP_DARK, BiomeKind.BOG, BiomeKind.GLOWING_FOREST));
	private static final BiomeTheme FEYSPRING_VALE = theme("feyspring_vale", "Feyspring Vale",
			palette("#8bcfff", "#d9ebd0", "#4fa0b8", "#83ce68", "#d0a0d8"), 0.6f, 0.86f,
			kinds(BiomeKind.MEADOW, BiomeKind.BLOSSOM_FOREST, BiomeKind.CAVERN_LUSH),
			kinds(BiomeKind.GLOWING_FOREST, BiomeKind.LAKE, BiomeKind.MUSHROOM_FIELDS));
	private static final BiomeTheme COPPER_SAVANNA = theme("copper_savanna", "Copper Savanna",
			palette("#d8915a", "#c9ad86", "#587f91", "#a6a754", "#c77942"), 0.36f, 0.66f,
			kinds(BiomeKind.SAVANNA, BiomeKind.STEPPE, BiomeKind.SEMI_ARID_GRASSLAND),
			kinds(BiomeKind.DESERT_ROCKY, BiomeKind.HIGHLANDS, BiomeKind.VOLCANIC_MOUNTAIN));
	private static final BiomeTheme PHANTOM_TUNDRA = theme("phantom_tundra", "Phantom Tundra",
			palette("#b6caff", "#d7dde8", "#7187b1", "#97adac", "#b7b4d7"), 0.44f, 0.8f,
			kinds(BiomeKind.TUNDRA, BiomeKind.OCEAN_FROZEN, BiomeKind.VOID_MEADOW),
			kinds(BiomeKind.ALPINE_MOUNTAIN, BiomeKind.END_ISLANDS, BiomeKind.DEEP_DARK));
	private static final BiomeTheme GOLDEN_CHORUS = theme("golden_chorus", "Golden Chorus",
			palette("#d0b66a", "#c6b08d", "#5f6688", "#9b9560", "#c7925f"), 0.48f, 0.82f,
			kinds(BiomeKind.END_ISLANDS, BiomeKind.VOID_MEADOW, BiomeKind.SKY_ISLANDS_BARREN),
			kinds(BiomeKind.DESERT_ROCKY, BiomeKind.SALT_FLATS, BiomeKind.CAVERN_CRYSTAL));
	private static final BiomeTheme AMETHYST_RAINFOREST = theme("amethyst_rainforest", "Amethyst Rainforest",
			palette("#7ec4ff", "#c9d4ff", "#307bb0", "#35b870", "#a578d4"), 0.56f, 0.88f,
			kinds(BiomeKind.TROPICAL_RAIN_FOREST, BiomeKind.GLOWING_FOREST, BiomeKind.GEODE_GARDEN),
			kinds(BiomeKind.MANGROVE_SWAMP, BiomeKind.BLOSSOM_FOREST, BiomeKind.CAVERN_CRYSTAL));
	private static final BiomeTheme BLACK_GLASS_SHORES = theme("black_glass_shores", "Black Glass Shores",
			palette("#6f859d", "#7c7e83", "#233142", "#70736d", "#8b6f8f"), 0.42f, 0.76f,
			kinds(BiomeKind.COAST_CLIFF, BiomeKind.COAST_DUNES, BiomeKind.DESERT_ROCKY),
			kinds(BiomeKind.OCEAN_TEMPERATE, BiomeKind.VOLCANIC_MOUNTAIN, BiomeKind.CAVERN_CRYSTAL));
	private static final BiomeTheme SCARLET_RIFTS = theme("scarlet_rifts", "Scarlet Rifts",
			palette("#8d332f", "#603b3c", "#402a32", "#765a42", "#c43d35"), 0.46f, 0.84f,
			kinds(BiomeKind.INFERNAL_BASALT, BiomeKind.VOLCANIC_MOUNTAIN, BiomeKind.DESERT_ROCKY),
			kinds(BiomeKind.INFERNAL_BRIMSTONE, BiomeKind.CAVERN_DRIPSTONE, BiomeKind.STONY_PEAKS));
	private static final BiomeTheme SAPPHIRE_STEPPE = theme("sapphire_steppe", "Sapphire Steppe",
			palette("#5fa8e0", "#b7c7df", "#356e9d", "#7eaa5a", "#6c95c8"), 0.42f, 0.72f,
			kinds(BiomeKind.STEPPE, BiomeKind.PRAIRIE, BiomeKind.MEADOW),
			kinds(BiomeKind.CAVERN_CRYSTAL, BiomeKind.LAKE, BiomeKind.HIGHLANDS));
	private static final BiomeTheme PEARLWOOD_FEN = theme("pearlwood_fen", "Pearlwood Fen",
			palette("#abcbd1", "#bbc7bd", "#557f86", "#7aa06c", "#d0c4a8"), 0.5f, 0.78f,
			kinds(BiomeKind.FEN, BiomeKind.BOG, BiomeKind.SWAMP),
			kinds(BiomeKind.BLOSSOM_FOREST, BiomeKind.RIVER, BiomeKind.GLOWING_FOREST));
	private static final BiomeTheme ASTRAL_BADLANDS = theme("astral_badlands", "Astral Badlands",
			palette("#b37d89", "#a78a9f", "#4d5479", "#8c7f5a", "#b86690"), 0.46f, 0.84f,
			kinds(BiomeKind.DESERT_ROCKY, BiomeKind.SKY_ISLANDS_BARREN, BiomeKind.VOID_MEADOW),
			kinds(BiomeKind.CAVERN_CRYSTAL, BiomeKind.END_ISLANDS, BiomeKind.SALT_FLATS));
	private static final BiomeTheme VIRIDIAN_CHASM = theme("viridian_chasm", "Viridian Chasm",
			palette("#48706d", "#39534b", "#143b40", "#36a968", "#6ccf77"), 0.54f, 0.84f,
			kinds(BiomeKind.CAVERN_LUSH, BiomeKind.FEN, BiomeKind.SHADOW_FEN),
			kinds(BiomeKind.GLOWING_FOREST, BiomeKind.CAVERN_DRIPSTONE, BiomeKind.GEODE_GARDEN));
	private static final BiomeTheme LAVENDER_HIGHLANDS = theme("lavender_highlands", "Lavender Highlands",
			palette("#9fa8df", "#c8c2dc", "#5773a1", "#839b6a", "#b889c9"), 0.46f, 0.76f,
			kinds(BiomeKind.HIGHLANDS, BiomeKind.MEADOW, BiomeKind.ALPINE_MOUNTAIN),
			kinds(BiomeKind.BLOSSOM_FOREST, BiomeKind.CAVERN_CRYSTAL, BiomeKind.STONY_PEAKS));
	private static final BiomeTheme RUSTED_FENS = theme("rusted_fens", "Rusted Fens",
			palette("#8f735f", "#80776a", "#3d5b5e", "#6f7f4c", "#b06b45"), 0.44f, 0.72f,
			kinds(BiomeKind.MARSH, BiomeKind.FEN, BiomeKind.SALT_FLATS),
			kinds(BiomeKind.SWAMP, BiomeKind.DESERT_ROCKY, BiomeKind.RIVER));

	private static final Map<TerrainProfile, BiomeTheme[]> THEMES = new EnumMap<>(TerrainProfile.class);

	static {
		put(TerrainProfile.NORMAL, EMERALD_WILDWOOD, AMBER_GROVE, BLOSSOM_MIST, JADE_RAINFOREST,
				SUNSCORCHED_BADLANDS, BLUEGLASS_TUNDRA, VERDANT_MIRE, SHADOWFEN, MOONLIT_ORCHARD,
				RUNEBLOOM_FIELDS, BLOODLEAF_GROVE, FEYSPRING_VALE, AMETHYST_RAINFOREST,
				ELDERSHADOW_WOODS, SAPPHIRE_STEPPE, LAVENDER_HIGHLANDS);
		put(TerrainProfile.PLAINS, EMERALD_WILDWOOD, AMBER_GROVE, BLOSSOM_MIST, RUNEBLOOM_FIELDS,
				ASHEN_PRAIRIE, THUNDERSTEPPE, COPPER_SAVANNA, SAPPHIRE_STEPPE, FEYSPRING_VALE,
				SUNSCORCHED_BADLANDS, BLUEGLASS_TUNDRA);
		put(TerrainProfile.SKYLANDS, AERIAL_GARDEN, SHALE_AETHER, DUSTFALL_SKY, CRYSTAL_AETHER,
				CORAL_PRISM, SUNSCORCHED_BADLANDS, CHORUS_VOID, CELESTIAL_REEF, GOLDEN_CHORUS,
				ASTRAL_BADLANDS, MOONLIT_ORCHARD, OPAL_CAVERNS, STARLESS_REACHES);
		put(TerrainProfile.CAVERNS, GLOWROOT_CAVES, ABYSSAL_GEODE, SULFUR_VENTS, SHADOWFEN,
				CRYSTAL_AETHER, EMBER_WASTES, OPAL_CAVERNS, LUMINESCENT_DEPTHS, MYCELIUM_CATHEDRAL,
				SUNKEN_STARS, OBSIDIAN_GARDEN, VIRIDIAN_CHASM, DREAMSPORE_WOODS);
		put(TerrainProfile.ABYSSAL, ABYSSAL_GEODE, STARLESS_REACHES, SHADOWFEN, CHORUS_VOID,
				GLOWROOT_CAVES, SUNKEN_STARS, MIRROR_MARSH, OBSIDIAN_GARDEN, CELESTIAL_REEF,
				BLACK_GLASS_SHORES, LUMINESCENT_DEPTHS, PHANTOM_TUNDRA);
		put(TerrainProfile.INFERNAL, EMBER_WASTES, BRIMSTONE_SEA, SULFUR_VENTS, CINDER_PEAKS,
				DUSTFALL_SKY, SCARLET_RIFTS, GLASS_DESERT, SINGING_DUNES, BLACK_GLASS_SHORES,
				OBSIDIAN_GARDEN, ASHEN_PRAIRIE);
		put(TerrainProfile.VOID, STARLESS_REACHES, CHORUS_VOID, DUSTFALL_SKY, CRYSTAL_AETHER,
				ABYSSAL_GEODE, GOLDEN_CHORUS, OBSIDIAN_GARDEN, SUNKEN_STARS, ASTRAL_BADLANDS,
				CELESTIAL_REEF, PHANTOM_TUNDRA);
		put(TerrainProfile.ARCHIPELAGO, WINDWORN_ISLES, CORAL_PRISM, SALTWIND_FLATS, JADE_RAINFOREST,
				BLUEGLASS_TUNDRA, SUNSCORCHED_BADLANDS, CELESTIAL_REEF, SILVER_MANGROVE,
				BLACK_GLASS_SHORES, GOLDEN_CHORUS, AMETHYST_RAINFOREST);
		put(TerrainProfile.OCEANIC, CORAL_PRISM, WINDWORN_ISLES, BLUEGLASS_TUNDRA, ABYSSAL_GEODE,
				SHADOWFEN, CELESTIAL_REEF, SUNKEN_STARS, SILVER_MANGROVE, BLACK_GLASS_SHORES,
				MIRROR_MARSH, PHANTOM_TUNDRA);
		put(TerrainProfile.MOUNTAINS, STORMPEAK_HEIGHTS, CINDER_PEAKS, BLUEGLASS_TUNDRA,
				SUNSCORCHED_BADLANDS, CRYSTAL_AETHER, AURORA_TAIGA, PHANTOM_TUNDRA,
				LAVENDER_HIGHLANDS, OBSIDIAN_GARDEN, SCARLET_RIFTS);
		put(TerrainProfile.HIGHLANDS, STORMPEAK_HEIGHTS, EMERALD_WILDWOOD, AMBER_GROVE,
				BLUEGLASS_TUNDRA, CINDER_PEAKS, AURORA_TAIGA, THUNDERSTEPPE, COPPER_SAVANNA,
				LAVENDER_HIGHLANDS, BLOODLEAF_GROVE);
		put(TerrainProfile.MARSHLAND, VERDANT_MIRE, SHADOWFEN, JADE_RAINFOREST, GLOWROOT_CAVES,
				CORAL_PRISM, MIRROR_MARSH, SILVER_MANGROVE, PEARLWOOD_FEN, RUSTED_FENS,
				DREAMSPORE_WOODS, ELDERSHADOW_WOODS);
		put(TerrainProfile.DUNES, SUNSCORCHED_BADLANDS, SALTWIND_FLATS, DUSTFALL_SKY,
				BRIMSTONE_SEA, CORAL_PRISM, GLASS_DESERT, SINGING_DUNES, ASTRAL_BADLANDS,
				COPPER_SAVANNA, GOLDEN_CHORUS);
		put(TerrainProfile.SPIRES, STORMPEAK_HEIGHTS, CINDER_PEAKS, SUNSCORCHED_BADLANDS,
				CRYSTAL_AETHER, SHALE_AETHER, OBSIDIAN_GARDEN, SCARLET_RIFTS, ASTRAL_BADLANDS,
				OPAL_CAVERNS);
		put(TerrainProfile.CANYONS, SUNSCORCHED_BADLANDS, SALTWIND_FLATS, CINDER_PEAKS,
				SULFUR_VENTS, COPPER_SAVANNA, BLACK_GLASS_SHORES, SCARLET_RIFTS, GLASS_DESERT,
				RUSTED_FENS);
		put(TerrainProfile.PLATEAUS, STORMPEAK_HEIGHTS, AMBER_GROVE, ASHEN_PRAIRIE,
				COPPER_SAVANNA, BLUEGLASS_TUNDRA, DUSTFALL_SKY, LAVENDER_HIGHLANDS,
				SAPPHIRE_STEPPE);
		put(TerrainProfile.BASINS, VERDANT_MIRE, WINDWORN_ISLES, MIRROR_MARSH, PEARLWOOD_FEN,
				SALTWIND_FLATS, CELESTIAL_REEF, SUNKEN_STARS, JADE_RAINFOREST, RUSTED_FENS);
		put(TerrainProfile.RIFTS, SULFUR_VENTS, SCARLET_RIFTS, CINDER_PEAKS, ABYSSAL_GEODE,
				VIRIDIAN_CHASM, OPAL_CAVERNS, OBSIDIAN_GARDEN, SUNSCORCHED_BADLANDS,
				BLACK_GLASS_SHORES);
		put(TerrainProfile.CRATERED, DUSTFALL_SKY, STARLESS_REACHES, ASTRAL_BADLANDS,
				OBSIDIAN_GARDEN, GLASS_DESERT, PHANTOM_TUNDRA, CHORUS_VOID, SUNKEN_STARS);
		put(TerrainProfile.STRATA, CINDER_PEAKS, SULFUR_VENTS, ABYSSAL_GEODE, CRYSTAL_AETHER,
				OPAL_CAVERNS, GLASS_DESERT, RUSTED_FENS, BLACK_GLASS_SHORES, SCARLET_RIFTS);
		put(TerrainProfile.CHAOTIC, EMERALD_WILDWOOD, CORAL_PRISM, SULFUR_VENTS, STARLESS_REACHES,
				DUSTFALL_SKY, CRYSTAL_AETHER, BRIMSTONE_SEA, SHADOWFEN, CELESTIAL_REEF,
				RUNEBLOOM_FIELDS, OBSIDIAN_GARDEN, SCARLET_RIFTS, DREAMSPORE_WOODS,
				ASTRAL_BADLANDS, SUNKEN_STARS);
	}

	public static BiomeTheme themeFor(TerrainProfile profile, Random random) {
		BiomeTheme[] themes = THEMES.get(profile);
		if (themes == null || themes.length == 0) {
			themes = THEMES.get(TerrainProfile.NORMAL);
		}
		return themes[random.nextInt(themes.length)];
	}

	public static Map<TerrainProfile, BiomeTheme[]> allThemes() {
		return Collections.unmodifiableMap(THEMES);
	}

	private static void put(TerrainProfile profile, BiomeTheme... themes) {
		THEMES.put(profile, themes);
	}

	private static BiomeTheme theme(String id, String displayName, BiomeTheme.Palette palette, float accentChance,
									float visualStrength, BiomeKind[] core, BiomeKind[] accent) {
		return new BiomeTheme(id, displayName, core, accent, palette, accentChance, visualStrength);
	}

	private static BiomeTheme.Palette palette(String sky, String fog, String water, String grass, String foliage) {
		return new BiomeTheme.Palette(sky, fog, water, grass, foliage);
	}

	private static BiomeKind[] kinds(BiomeKind... kinds) {
		return kinds;
	}

	static List<BiomeTheme> debugThemesFor(TerrainProfile profile) {
		BiomeTheme[] themes = THEMES.get(profile);
		return themes == null ? List.of() : List.of(themes);
	}
}
