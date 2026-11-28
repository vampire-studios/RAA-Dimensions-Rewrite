package net.vampirestudios.geogenesis_dimensions.block;

import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.sounds.BlockSoundSets;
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

import static net.vampirestudios.geogenesis_dimensions.GeogenesisDimensions.MOD_ID;
import static net.vampirestudios.geogenesis_dimensions.GeogenesisDimensions.modId;

/**
 * Block/item registration for the {@link PortalMechanism#FRAME} skins (7, fixed at
 * mod-init since block registries can't scale with the per-world dynamic dimension
 * count - see {@link net.vampirestudios.geogenesis_dimensions.PortalAttachments} for
 * how routing is actually assigned per world) plus the shared portal fill block and
 * the RING/SHRINE mechanism blocks. All reuse existing vanilla textures - no new art.
 */
public final class GeogenesisBlocks {

	public static Block FRAME_TEMPERATE, FRAME_ARID, FRAME_TROPICAL, FRAME_FROZEN,
			FRAME_SWAMPY, FRAME_SKY_END, FRAME_INFERNAL;
	public static Block DIMENSIONAL_PORTAL;
	public static Block RING_SOCKET;
	public static Block SHRINE_PORTAL;

	/** Index-ordered - used by the FRAME mechanism to pick a visual skin (not a routing index anymore, see PortalAttachments). */
	public static List<Block> FRAME_BLOCKS_ORDERED;

	private GeogenesisBlocks() {}

	public static void init() {
		FRAME_TEMPERATE = regBlock("frame_temperate", frameProps().mapColor(MapColor.STONE).sound(BlockSoundSets.STONE));
		FRAME_ARID = regBlock("frame_arid", frameProps().mapColor(MapColor.SAND).sound(BlockSoundSets.STONE));
		FRAME_TROPICAL = regBlock("frame_tropical", frameProps().mapColor(MapColor.PLANT).sound(BlockSoundSets.STONE));
		FRAME_FROZEN = regBlock("frame_frozen", frameProps().mapColor(MapColor.ICE).sound(BlockSoundSets.GLASS));
		FRAME_SWAMPY = regBlock("frame_swampy", frameProps().mapColor(MapColor.COLOR_GREEN).sound(BlockSoundSets.STONE));
		FRAME_SKY_END = regBlock("frame_sky_end", frameProps().mapColor(MapColor.COLOR_YELLOW).sound(BlockSoundSets.STONE));
		FRAME_INFERNAL = regBlock("frame_infernal", frameProps().mapColor(MapColor.COLOR_BLACK).sound(BlockSoundSets.STONE));

		FRAME_BLOCKS_ORDERED = List.of(FRAME_TEMPERATE, FRAME_ARID, FRAME_TROPICAL, FRAME_FROZEN,
				FRAME_SWAMPY, FRAME_SKY_END, FRAME_INFERNAL);

		DIMENSIONAL_PORTAL = regBlockNoItem("dimensional_portal", DimensionalPortalBlock::new,
				BlockBehaviour.Properties.of()
						.noCollision()
						.strength(-1.0F)
						.sound(BlockSoundSets.GLASS)
						.lightLevel(state -> 11)
						.pushReaction(PushReaction.IMMOVEABLE));

		RING_SOCKET = regBlockNoItem("ring_socket", RingPortalBlock::new,
				frameProps().mapColor(MapColor.COLOR_PURPLE).sound(BlockSoundSets.STONE));
		SHRINE_PORTAL = regBlockNoItem("shrine_portal", ShrinePortalBlock::new,
				frameProps().mapColor(MapColor.COLOR_BLACK).sound(BlockSoundSets.STONE).lightLevel(state -> 7));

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
			Identifier blockId = modId(path);
			pack.addLootTable(modId("blocks/" + path),
					LootTable.droppingSurvivesExplosion(blockId));
		});

		pack.addLootTable(modId("blocks/ring_socket"),
				LootTable.droppingSurvivesExplosion(modId("ring_socket")));
		pack.addLootTable(modId("blocks/shrine_portal"),
				LootTable.droppingSurvivesExplosion(modId("shrine_portal")));

		PortalItems.generateDataResources(pack);
	}

	public static void generateClientResources(RuntimeResourcePack pack) {
		FRAME_TEXTURES.forEach((path, texture) -> {
			Identifier modelId = modId("block/" + path);
			Identifier itemModelId = modId("item/" + path);
			Identifier blockId = modId(path);

			pack.addModel(Model.cubeAll(texture), modelId);
			pack.addModel(Model.model(modelId), itemModelId);
			pack.addItemModelInfo(new ItemModelDefinition(ItemModel.model(modelId)), modId(path));
			pack.addBlockState(BlockState.state(BlockState.variant(BlockState.model(modelId))), blockId);
		});

		// Clean 3-rule multipart blockstate for X (East-West), Z (North-South), and Y (flat horizontal) portals
		pack.addBlockState(BlockState.state(
				BlockState.multipart(BlockState.model(Identifier.withDefaultNamespace("block/nether_portal_ns")))
						.when(Map.of("axis", "x")),
				BlockState.multipart(BlockState.model(Identifier.withDefaultNamespace("block/nether_portal_ew")))
						.when(Map.of("axis", "z")),
				BlockState.multipart(BlockState.model(Identifier.withDefaultNamespace("block/nether_portal_ns")).x(90))
						.when(Map.of("axis", "y"))
		), modId("dimensional_portal"));

		Identifier ringUnfilledModel = modId("block/ring_socket_unfilled");
		Identifier ringFilledModel = modId("block/ring_socket_filled");
		pack.addModel(Model.cubeAll(Identifier.withDefaultNamespace("block/chiseled_stone_bricks")), ringUnfilledModel);
		pack.addModel(Model.cubeAll(Identifier.withDefaultNamespace("block/glowstone")), ringFilledModel);
		Variant ringVariant = BlockState.variant();
		ringVariant.put("filled", false, BlockState.model(ringUnfilledModel));
		ringVariant.put("filled", true, BlockState.model(ringFilledModel));
		pack.addBlockState(BlockState.state(ringVariant), modId("ring_socket"));
		pack.addModel(Model.model(ringUnfilledModel), modId("item/ring_socket"));
		pack.addItemModelInfo(new ItemModelDefinition(ItemModel.model(ringUnfilledModel)), modId("ring_socket"));

		Identifier shrineModel = modId("block/shrine_portal");
		pack.addModel(Model.cubeAll(Identifier.withDefaultNamespace("block/crying_obsidian")), shrineModel);
		pack.addBlockState(BlockState.state(BlockState.variant(BlockState.model(shrineModel))),
				modId("shrine_portal"));
		pack.addModel(Model.model(shrineModel), modId("item/shrine_portal"));
		pack.addItemModelInfo(new ItemModelDefinition(ItemModel.model(shrineModel)), modId("shrine_portal"));

		PortalItems.generateResources(pack);
	}

	public static void addClientLangEntries(Lang lang) {
		lang.itemGroup(modId("main"), "Geogenesis Dimensions");

		addBlockItemLang(lang, "frame_temperate", "Temperate Dimension Frame");
		addBlockItemLang(lang, "frame_arid", "Arid Dimension Frame");
		addBlockItemLang(lang, "frame_tropical", "Tropical Dimension Frame");
		addBlockItemLang(lang, "frame_frozen", "Frozen Dimension Frame");
		addBlockItemLang(lang, "frame_swampy", "Swampy Dimension Frame");
		addBlockItemLang(lang, "frame_sky_end", "Sky Dimension Frame");
		addBlockItemLang(lang, "frame_infernal", "Infernal Dimension Frame");
		addBlockItemLang(lang, "ring_socket", "Dimensional Ring Socket");
		addBlockItemLang(lang, "shrine_portal", "Dimensional Shrine");

		// Per-material block/item lang entries are generated by MaterialAllocator per world.

		lang.item(modId("portal_key"), "Dimensional Key");
		lang.entry("item." + MOD_ID + ".portal_key.named", "Key to %s");
		lang.entry("item." + MOD_ID + ".portal_key.blank_hint", "Blank Dimensional Key — Sneak + Right-click to attune, or use on a dialed Shrine.");
		lang.entry("item." + MOD_ID + ".portal_key.no_dimensions", "No generated dimensions found in this world.");
		lang.entry("item." + MOD_ID + ".portal_key.attuned_hint", "Attuned to %s — Light a Frame, fill a Ring, tap a Shrine, or toss in a bordered Pool!");
		lang.entry("item." + MOD_ID + ".portal_key.attuned", "Attuned key to %s!");
		lang.entry("item." + MOD_ID + ".portal_key.tooltip.blank", "Sneak + Right-click to attune to a dimension");
		lang.entry("item." + MOD_ID + ".portal_key.tooltip.bound", "Bound to Dimension #%s");
		lang.entry("message." + MOD_ID + ".portal.unbound_key", "This key is not bound to an active dimension.");
		lang.entry("message." + MOD_ID + ".portal.frame_opened", "Opened portal to %s");
		lang.entry("message." + MOD_ID + ".portal.ring_ignited", "Ring ignited to %s");
		lang.entry("message." + MOD_ID + ".portal.rift_awakened", "Awakened Ancient Rift to %s!");
		lang.entry("message." + MOD_ID + ".portal.shrine_dialed", "Shrine dialed to: %s (%s/%s)");
		lang.entry("message." + MOD_ID + ".portal.pool_ignited", "Ritual pool ignited to %s!");
		lang.entry("message." + MOD_ID + ".portal.entered", "Entered %s");
		lang.item(modId("portal_locator"), "Portal Locator");
		lang.entry("item." + MOD_ID + ".portal_locator.found", "Nearest dimensional shrine: %s, %s");
		lang.entry("item." + MOD_ID + ".portal_locator.not_found", "No dimensional shrine found nearby");
		lang.entry("item." + MOD_ID + ".portal_locator.not_overworld", "Dimensional shrines are only tracked in the Overworld");
	}

	public static void writeClientLang(RuntimeResourcePack pack, Lang lang) {
		pack.addLang(modId("en_us"), lang);
	}

	private static void addBlockItemLang(Lang lang, String id, String name) {
		Identifier identifier = modId(id);
		lang.block(identifier, name);
		lang.item(identifier, name);
	}

	private static BlockBehaviour.Properties frameProps() {
		return BlockBehaviour.Properties.of().strength(3.0F, 6.0F).requiresCorrectToolForDrops();
	}

	private static Block regBlock(String id, BlockBehaviour.Properties properties) {
		Identifier identifier = modId(id);
		return Registry.register(BuiltInRegistries.BLOCK, identifier,
				new Block(properties.setId(ResourceKey.create(Registries.BLOCK, identifier))));
	}

	private static Block regBlockNoItem(String id, java.util.function.Function<BlockBehaviour.Properties, Block> factory, BlockBehaviour.Properties properties) {
		Identifier identifier = modId(id);
		return Registry.register(BuiltInRegistries.BLOCK, identifier,
				factory.apply(properties.setId(ResourceKey.create(Registries.BLOCK, identifier))));
	}

	private static Item regBlockItem(String id, Block block) {
		Identifier identifier = modId(id);
		return Registry.register(BuiltInRegistries.ITEM, identifier,
				new BlockItem(block, new Item.Properties().setId(ResourceKey.create(Registries.ITEM, identifier))));
	}
}
