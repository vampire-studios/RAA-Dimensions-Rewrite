package net.vampirestudios.geogenesis_dimensions.block;

import net.minecraft.core.Registry;
import net.minecraft.core.component.DataComponentType;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.packs.PackType;
import net.minecraft.world.item.Item;
import net.vampirestudios.packwright.api.RuntimeResourcePack;
import net.vampirestudios.packwright.assets.item.ItemModel;
import net.vampirestudios.packwright.assets.item.ItemModelDefinition;
import net.vampirestudios.packwright.assets.models.Model;

import java.nio.charset.StandardCharsets;

import static net.vampirestudios.geogenesis_dimensions.GeogenesisDimensions.MOD_ID;
import static net.vampirestudios.geogenesis_dimensions.GeogenesisDimensions.modId;

/**
 * Registers the Dimensional Key ({@link PortalKeyItem}), Portal Locator, and all Survival
 * crafting recipes for portal mechanisms (Blank Key, Locator, Shrine, Ring Sockets, and Frames).
 */
public final class PortalItems {

	public static DataComponentType<Integer> PORTAL_INDEX;
	public static Item PORTAL_KEY;
	public static Item PORTAL_LOCATOR;

	private PortalItems() {}

	public static void init() {
		PORTAL_INDEX = Registry.register(BuiltInRegistries.DATA_COMPONENT_TYPE,
				modId("portal_index"),
				DataComponentType.<Integer>builder()
						.persistent(com.mojang.serialization.Codec.INT)
						.networkSynchronized(ByteBufCodecs.VAR_INT)
						.build());

		Identifier id = modId("portal_key");
		PORTAL_KEY = Registry.register(BuiltInRegistries.ITEM, id,
				new PortalKeyItem(new Item.Properties().setId(ResourceKey.create(Registries.ITEM, id)).stacksTo(16)));

		Identifier locatorId = modId("portal_locator");
		PORTAL_LOCATOR = Registry.register(BuiltInRegistries.ITEM, locatorId,
				new PortalLocatorItem(new Item.Properties().setId(ResourceKey.create(Registries.ITEM, locatorId)).stacksTo(1)));
	}

	public static void generateDataResources(RuntimeResourcePack pack) {
		// Portal Locator: compass + amethyst shard
		addRecipe(pack, "portal_locator", """
				{
				  "type": "minecraft:crafting_shapeless",
				  "category": "equipment",
				  "ingredients": [
				    "minecraft:compass",
				    "minecraft:amethyst_shard"
				  ],
				  "result": { "id": "%s:portal_locator" }
				}
				""".formatted(MOD_ID));

		// Blank Dimensional Key: amethyst shard + ender pearl + gold ingot
		addRecipe(pack, "portal_key", """
				{
				  "type": "minecraft:crafting_shapeless",
				  "category": "misc",
				  "ingredients": [
				    "minecraft:amethyst_shard",
				    "minecraft:ender_pearl",
				    "minecraft:gold_ingot"
				  ],
				  "result": { "id": "%s:portal_key", "count": 2 }
				}
				""".formatted(MOD_ID));

		// Dimensional Shrine (craftable Stargate dialer!)
		addRecipe(pack, "shrine_portal", """
				{
				  "type": "minecraft:crafting_shaped",
				  "category": "building",
				  "pattern": [
				    " A ",
				    "CEC",
				    "BBB"
				  ],
				  "key": {
				    "A": "minecraft:amethyst_block",
				    "C": "minecraft:crying_obsidian",
				    "E": "minecraft:ender_eye",
				    "B": "minecraft:polished_blackstone"
				  },
				  "result": { "id": "%s:shrine_portal", "count": 1 }
				}
				""".formatted(MOD_ID));

		// Ring Sockets (4 per craft)
		addRecipe(pack, "ring_socket", """
				{
				  "type": "minecraft:crafting_shaped",
				  "category": "building",
				  "pattern": [
				    "SAS",
				    "AEA",
				    "SAS"
				  ],
				  "key": {
				    "S": "minecraft:chiseled_stone_bricks",
				    "A": "minecraft:amethyst_shard",
				    "E": "minecraft:ender_pearl"
				  },
				  "result": { "id": "%s:ring_socket", "count": 4 }
				}
				""".formatted(MOD_ID));

		// Craftable cosmetic Dimension Frame blocks (4 per craft)
		addFrameRecipe(pack, "frame_temperate", "minecraft:stone_bricks");
		addFrameRecipe(pack, "frame_arid", "minecraft:sandstone");
		addFrameRecipe(pack, "frame_tropical", "minecraft:moss_block");
		addFrameRecipe(pack, "frame_frozen", "minecraft:blue_ice");
		addFrameRecipe(pack, "frame_swampy", "minecraft:packed_mud");
		addFrameRecipe(pack, "frame_sky_end", "minecraft:purpur_block");
		addFrameRecipe(pack, "frame_infernal", "minecraft:polished_blackstone");
	}

	private static void addFrameRecipe(RuntimeResourcePack pack, String framePath, String themeIngredient) {
		addRecipe(pack, framePath, """
				{
				  "type": "minecraft:crafting_shaped",
				  "category": "building",
				  "pattern": [
				    "BTB",
				    "TAT",
				    "BTB"
				  ],
				  "key": {
				    "B": "%s",
				    "T": "minecraft:obsidian",
				    "A": "minecraft:amethyst_shard"
				  },
				  "result": { "id": "%s:%s", "count": 4 }
				}
				""".formatted(themeIngredient, MOD_ID, framePath));
	}

	private static void addRecipe(RuntimeResourcePack pack, String path, String json) {
		pack.addResource(PackType.SERVER_DATA, modId("recipe/" + path + ".json"),
				json.getBytes(StandardCharsets.UTF_8));
	}

	public static void generateResources(RuntimeResourcePack pack) {
		Identifier modelId = modId("item/portal_key");
		pack.addModel(Model.model("minecraft:item/amethyst_shard"), modelId);
		pack.addItemModelInfo(new ItemModelDefinition(ItemModel.model(modelId)), modId("portal_key"));

		Identifier locatorModelId = modId("item/portal_locator");
		pack.addModel(Model.model("minecraft:item/compass_16"), locatorModelId);
		pack.addItemModelInfo(new ItemModelDefinition(ItemModel.model(locatorModelId)), modId("portal_locator"));
	}
}
