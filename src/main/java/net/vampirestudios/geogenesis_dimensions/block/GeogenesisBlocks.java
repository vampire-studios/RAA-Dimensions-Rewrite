package net.vampirestudios.geogenesis_dimensions.block;

import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.material.MapColor;
import net.minecraft.world.level.material.PushReaction;
import net.vampirestudios.packwright.api.RuntimeResourcePack;
import net.vampirestudios.packwright.assets.blockstates.BlockState;
import net.vampirestudios.packwright.assets.blockstates.Variant;
import net.vampirestudios.packwright.assets.item.ItemModel;
import net.vampirestudios.packwright.assets.item.ItemModelDefinition;
import net.vampirestudios.packwright.assets.lang.Lang;
import net.vampirestudios.packwright.assets.models.Model;
import net.vampirestudios.packwright.data.loot.LootTable;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Block/item registration for the {@link PortalMechanism#FRAME} skins (7, fixed at
 * mod-init since block registries can't scale with the per-world dynamic dimension
 * count - see {@link net.vampirestudios.geogenesis_dimensions.PortalAttachments} for
 * how routing is actually assigned per world) plus the shared portal fill block and
 * the RING/SHRINE mechanism blocks. All reuse existing vanilla textures - no new art.
 */
public final class GeogenesisBlocks {

	public static final String MOD_ID = "geogenesis_dimensions";

	public static Block FRAME_TEMPERATE, FRAME_ARID, FRAME_TROPICAL, FRAME_FROZEN,
			FRAME_SWAMPY, FRAME_SKY_END, FRAME_INFERNAL;
	public static Block DIMENSIONAL_PORTAL;
	public static Block RING_SOCKET;
	public static Block SHRINE_PORTAL;

	/** Index-ordered - used by the FRAME mechanism to pick a visual skin (not a routing index anymore, see PortalAttachments). */
	public static List<Block> FRAME_BLOCKS_ORDERED;

	private GeogenesisBlocks() {}

	public static void init() {
		FRAME_TEMPERATE = regBlock("frame_temperate", frameProps().mapColor(MapColor.STONE).sound(SoundType.STONE));
		FRAME_ARID = regBlock("frame_arid", frameProps().mapColor(MapColor.SAND).sound(SoundType.STONE));
		FRAME_TROPICAL = regBlock("frame_tropical", frameProps().mapColor(MapColor.PLANT).sound(SoundType.STONE));
		FRAME_FROZEN = regBlock("frame_frozen", frameProps().mapColor(MapColor.ICE).sound(SoundType.GLASS));
		FRAME_SWAMPY = regBlock("frame_swampy", frameProps().mapColor(MapColor.COLOR_GREEN).sound(SoundType.STONE));
		FRAME_SKY_END = regBlock("frame_sky_end", frameProps().mapColor(MapColor.COLOR_YELLOW).sound(SoundType.STONE));
		FRAME_INFERNAL = regBlock("frame_infernal", frameProps().mapColor(MapColor.COLOR_BLACK).sound(SoundType.STONE));

		FRAME_BLOCKS_ORDERED = List.of(FRAME_TEMPERATE, FRAME_ARID, FRAME_TROPICAL, FRAME_FROZEN,
				FRAME_SWAMPY, FRAME_SKY_END, FRAME_INFERNAL);

		DIMENSIONAL_PORTAL = regBlockNoItem("dimensional_portal", DimensionalPortalBlock::new,
				BlockBehaviour.Properties.of()
						.noCollision()
						.strength(-1.0F)
						.sound(SoundType.GLASS)
						.lightLevel(state -> 11)
						.pushReaction(PushReaction.IMMOVEABLE));

		RING_SOCKET = regBlockNoItem("ring_socket", RingPortalBlock::new,
				frameProps().mapColor(MapColor.COLOR_PURPLE).sound(SoundType.STONE));
		SHRINE_PORTAL = regBlockNoItem("shrine_portal", ShrinePortalBlock::new,
				frameProps().mapColor(MapColor.COLOR_BLACK).sound(SoundType.STONE).lightLevel(state -> 7));

		regBlockItem("frame_temperate", FRAME_TEMPERATE);
		regBlockItem("frame_arid", FRAME_ARID);
		regBlockItem("frame_tropical", FRAME_TROPICAL);
		regBlockItem("frame_frozen", FRAME_FROZEN);
		regBlockItem("frame_swampy", FRAME_SWAMPY);
		regBlockItem("frame_sky_end", FRAME_SKY_END);
		regBlockItem("frame_infernal", FRAME_INFERNAL);
		regBlockItem("ring_socket", RING_SOCKET);
		regBlockItem("shrine_portal", SHRINE_PORTAL);
	}

	/** path -> reused vanilla block texture, no new art needed. */
	private static final Map<String, Identifier> FRAME_TEXTURES = new LinkedHashMap<>();
	static {
		FRAME_TEXTURES.put("frame_temperate", Identifier.withDefaultNamespace("block/stone"));
		FRAME_TEXTURES.put("frame_arid", Identifier.withDefaultNamespace("block/sandstone"));
		FRAME_TEXTURES.put("frame_tropical", Identifier.withDefaultNamespace("block/moss_block"));
		FRAME_TEXTURES.put("frame_frozen", Identifier.withDefaultNamespace("block/blue_ice"));
		FRAME_TEXTURES.put("frame_swampy", Identifier.withDefaultNamespace("block/mud"));
		FRAME_TEXTURES.put("frame_sky_end", Identifier.withDefaultNamespace("block/purpur_block"));
		FRAME_TEXTURES.put("frame_infernal", Identifier.withDefaultNamespace("block/blackstone"));
	}

	/**
	 * Blockstate/model/loot-table JSON for all 8 blocks, reusing existing vanilla
	 * textures (frames) and the vanilla nether_portal model+texture (portal fill) - no
	 * new art. Called once per generated pack (mirrors how
	 * {@code StructureGenerator.registerRuinTemplates} re-adds its static content to
	 * every fresh {@link RuntimeResourcePack}, since these blocks don't depend on seed).
	 */
	public static void generateResources(RuntimeResourcePack pack) {
		generateDataResources(pack);
		generateClientResources(pack);
		Lang lang = Lang.lang();
		addClientLangEntries(lang);
		writeClientLang(pack, lang);
	}

	public static void generateDataResources(RuntimeResourcePack pack) {
		FRAME_TEXTURES.forEach((path, texture) -> {
			Identifier blockId = Identifier.fromNamespaceAndPath(MOD_ID, path);
			pack.addLootTable(Identifier.fromNamespaceAndPath(MOD_ID, "blocks/" + path),
					LootTable.droppingSurvivesExplosion(blockId));
		});

		pack.addLootTable(Identifier.fromNamespaceAndPath(MOD_ID, "blocks/ring_socket"),
				LootTable.droppingSurvivesExplosion(Identifier.fromNamespaceAndPath(MOD_ID, "ring_socket")));
		pack.addLootTable(Identifier.fromNamespaceAndPath(MOD_ID, "blocks/shrine_portal"),
				LootTable.droppingSurvivesExplosion(Identifier.fromNamespaceAndPath(MOD_ID, "shrine_portal")));

		PortalItems.generateDataResources(pack);
		ParametricMaterialBlocks.generateResources(pack);
	}

	public static void generateClientResources(RuntimeResourcePack pack) {
		FRAME_TEXTURES.forEach((path, texture) -> {
			Identifier modelId = Identifier.fromNamespaceAndPath(MOD_ID, "block/" + path);
			Identifier itemModelId = Identifier.fromNamespaceAndPath(MOD_ID, "item/" + path);
			Identifier blockId = Identifier.fromNamespaceAndPath(MOD_ID, path);

			pack.addModel(Model.cubeAll(texture), modelId);
			pack.addModel(Model.model(modelId), itemModelId);
			pack.addItemModelInfo(new ItemModelDefinition(ItemModel.model(modelId)), Identifier.fromNamespaceAndPath(MOD_ID, path));
			pack.addBlockState(BlockState.state(BlockState.variant(BlockState.model(modelId))), blockId);
		});

		Variant portalVariant = BlockState.variant();
		var portalModel = BlockState.model(Identifier.withDefaultNamespace("block/nether_portal"));
		for (int portalIndex = 0; portalIndex <= 254; portalIndex++) {
			portalVariant.put("portal_index", portalIndex, portalModel);
		}
		pack.addBlockState(BlockState.state(portalVariant), Identifier.fromNamespaceAndPath(MOD_ID, "dimensional_portal"));

		Identifier ringUnfilledModel = Identifier.fromNamespaceAndPath(MOD_ID, "block/ring_socket_unfilled");
		Identifier ringFilledModel = Identifier.fromNamespaceAndPath(MOD_ID, "block/ring_socket_filled");
		pack.addModel(Model.cubeAll(Identifier.withDefaultNamespace("block/chiseled_stone_bricks")), ringUnfilledModel);
		pack.addModel(Model.cubeAll(Identifier.withDefaultNamespace("block/glowstone")), ringFilledModel);
		Variant ringVariant = BlockState.variant();
		ringVariant.put("filled", false, BlockState.model(ringUnfilledModel));
		ringVariant.put("filled", true, BlockState.model(ringFilledModel));
		pack.addBlockState(BlockState.state(ringVariant), Identifier.fromNamespaceAndPath(MOD_ID, "ring_socket"));
		pack.addModel(Model.model(ringUnfilledModel), Identifier.fromNamespaceAndPath(MOD_ID, "item/ring_socket"));
		pack.addItemModelInfo(new ItemModelDefinition(ItemModel.model(ringUnfilledModel)), Identifier.fromNamespaceAndPath(MOD_ID, "ring_socket"));

		Identifier shrineModel = Identifier.fromNamespaceAndPath(MOD_ID, "block/shrine_portal");
		pack.addModel(Model.cubeAll(Identifier.withDefaultNamespace("block/crying_obsidian")), shrineModel);
		pack.addBlockState(BlockState.state(BlockState.variant(BlockState.model(shrineModel))),
				Identifier.fromNamespaceAndPath(MOD_ID, "shrine_portal"));
		pack.addModel(Model.model(shrineModel), Identifier.fromNamespaceAndPath(MOD_ID, "item/shrine_portal"));
		pack.addItemModelInfo(new ItemModelDefinition(ItemModel.model(shrineModel)), Identifier.fromNamespaceAndPath(MOD_ID, "shrine_portal"));

		PortalItems.generateResources(pack);
	}

	public static void addClientLangEntries(Lang lang) {
		lang.itemGroup(Identifier.fromNamespaceAndPath(MOD_ID, "main"), "Geogenesis Dimensions");

		addBlockItemLang(lang, "frame_temperate", "Temperate Dimension Frame");
		addBlockItemLang(lang, "frame_arid", "Arid Dimension Frame");
		addBlockItemLang(lang, "frame_tropical", "Tropical Dimension Frame");
		addBlockItemLang(lang, "frame_frozen", "Frozen Dimension Frame");
		addBlockItemLang(lang, "frame_swampy", "Swampy Dimension Frame");
		addBlockItemLang(lang, "frame_sky_end", "Sky Dimension Frame");
		addBlockItemLang(lang, "frame_infernal", "Infernal Dimension Frame");
		addBlockItemLang(lang, "ring_socket", "Dimensional Ring Socket");
		addBlockItemLang(lang, "shrine_portal", "Dimensional Shrine");

		addBlockItemLang(lang, "material_stone", "Dimensional Stone");
		addBlockItemLang(lang, "material_stone_wall", "Dimensional Stone Wall");
		addBlockItemLang(lang, "material_stone_bricks", "Dimensional Stone Bricks");
		addBlockItemLang(lang, "material_stone_stairs", "Dimensional Stone Brick Stairs");
		addBlockItemLang(lang, "material_stone_slab", "Dimensional Stone Brick Slab");
		addBlockItemLang(lang, "material_stone_brick_wall", "Dimensional Stone Brick Wall");
		addBlockItemLang(lang, "material_polished_stone", "Dimensional Polished Stone");
		addBlockItemLang(lang, "material_polished_stone_stairs", "Dimensional Polished Stone Stairs");
		addBlockItemLang(lang, "material_polished_stone_slab", "Dimensional Polished Stone Slab");
		addBlockItemLang(lang, "material_polished_stone_wall", "Dimensional Polished Stone Wall");
		addBlockItemLang(lang, "material_chiseled_stone", "Dimensional Chiseled Stone");
		addBlockItemLang(lang, "material_stone_tiles", "Dimensional Stone Tiles");
		addBlockItemLang(lang, "material_log", "Dimensional Log");
		addBlockItemLang(lang, "material_stripped_log", "Stripped Dimensional Log");
		addBlockItemLang(lang, "material_wood", "Dimensional Wood");
		addBlockItemLang(lang, "material_stripped_wood", "Stripped Dimensional Wood");
		addBlockItemLang(lang, "material_planks", "Dimensional Planks");
		addBlockItemLang(lang, "material_stairs", "Dimensional Stairs");
		addBlockItemLang(lang, "material_slab", "Dimensional Slab");
		addBlockItemLang(lang, "material_fence", "Dimensional Fence");
		addBlockItemLang(lang, "material_fence_gate", "Dimensional Fence Gate");
		addBlockItemLang(lang, "material_door", "Dimensional Door");
		addBlockItemLang(lang, "material_trapdoor", "Dimensional Trapdoor");
		addBlockItemLang(lang, "material_button", "Dimensional Button");
		addBlockItemLang(lang, "material_pressure_plate", "Dimensional Pressure Plate");
		addBlockItemLang(lang, "material_leaves", "Dimensional Leaves");
		addBlockItemLang(lang, "material_sapling", "Dimensional Sapling");

		lang.item(Identifier.fromNamespaceAndPath(MOD_ID, "portal_key"), "Dimensional Key");
		lang.item(Identifier.fromNamespaceAndPath(MOD_ID, "portal_locator"), "Portal Locator");
		lang.entry("item.geogenesis_dimensions.portal_locator.found", "Nearest dimensional shrine: %s, %s");
		lang.entry("item.geogenesis_dimensions.portal_locator.not_found", "No dimensional shrine found nearby");
		lang.entry("item.geogenesis_dimensions.portal_locator.not_overworld", "Dimensional shrines are only tracked in the Overworld");
	}

	public static void writeClientLang(RuntimeResourcePack pack, Lang lang) {
		pack.addLang(Identifier.fromNamespaceAndPath(MOD_ID, "en_us"), lang);
	}

	private static void addBlockItemLang(Lang lang, String id, String name) {
		Identifier identifier = Identifier.fromNamespaceAndPath(MOD_ID, id);
		lang.block(identifier, name);
		lang.item(identifier, name);
	}

	private static BlockBehaviour.Properties frameProps() {
		return BlockBehaviour.Properties.of().strength(3.0F, 6.0F).requiresCorrectToolForDrops();
	}

	private static Block regBlock(String id, BlockBehaviour.Properties properties) {
		Identifier identifier = Identifier.fromNamespaceAndPath(MOD_ID, id);
		return Registry.register(BuiltInRegistries.BLOCK, identifier,
				new Block(properties.setId(ResourceKey.create(Registries.BLOCK, identifier))));
	}

	private static Block regBlockNoItem(String id, java.util.function.Function<BlockBehaviour.Properties, Block> factory, BlockBehaviour.Properties properties) {
		Identifier identifier = Identifier.fromNamespaceAndPath(MOD_ID, id);
		return Registry.register(BuiltInRegistries.BLOCK, identifier,
				factory.apply(properties.setId(ResourceKey.create(Registries.BLOCK, identifier))));
	}

	private static Item regBlockItem(String id, Block block) {
		Identifier identifier = Identifier.fromNamespaceAndPath(MOD_ID, id);
		return Registry.register(BuiltInRegistries.ITEM, identifier,
				new BlockItem(block, new Item.Properties().setId(ResourceKey.create(Registries.ITEM, identifier))));
	}
}
