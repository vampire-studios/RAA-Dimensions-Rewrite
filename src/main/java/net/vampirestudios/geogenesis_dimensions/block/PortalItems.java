package net.vampirestudios.geogenesis_dimensions.block;

import net.minecraft.core.Registry;
import net.minecraft.core.component.DataComponentType;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.item.Item;
import net.vampirestudios.packwright.api.RuntimeResourcePack;
import net.vampirestudios.packwright.assets.item.ItemModel;
import net.vampirestudios.packwright.assets.item.ItemModelDefinition;
import net.vampirestudios.packwright.assets.models.Model;

/**
 * The single "portal key" item type used by all three {@link PortalMechanism}s (lights
 * a frame, fills a ring socket, or activates a shrine directly) - one shared Item,
 * routed per-instance via the {@link #PORTAL_INDEX} data component rather than one
 * item per dimension, mirroring the parametric-block {@code mat} approach from the
 * materials work. Visually identical (reuses an existing vanilla icon, no new art) -
 * players tell keys apart by their custom display name (set per dimension when minted;
 * see {@code GeogenesisDimensions.generateForWorldSeed}), not their icon.
 */
public final class PortalItems {

	private static final String MOD_ID = "geogenesis_dimensions";

	public static DataComponentType<Integer> PORTAL_INDEX;
	public static Item PORTAL_KEY;
	public static Item PORTAL_LOCATOR;

	private PortalItems() {}

	public static void init() {
		PORTAL_INDEX = Registry.register(BuiltInRegistries.DATA_COMPONENT_TYPE,
				Identifier.fromNamespaceAndPath(MOD_ID, "portal_index"),
				DataComponentType.<Integer>builder()
						.persistent(com.mojang.serialization.Codec.INT)
						.networkSynchronized(ByteBufCodecs.VAR_INT)
						.build());

		Identifier id = Identifier.fromNamespaceAndPath(MOD_ID, "portal_key");
		PORTAL_KEY = Registry.register(BuiltInRegistries.ITEM, id,
				new Item(new Item.Properties().setId(ResourceKey.create(Registries.ITEM, id)).stacksTo(16)));

		Identifier locatorId = Identifier.fromNamespaceAndPath(MOD_ID, "portal_locator");
		PORTAL_LOCATOR = Registry.register(BuiltInRegistries.ITEM, locatorId,
				new PortalLocatorItem(new Item.Properties().setId(ResourceKey.create(Registries.ITEM, locatorId)).stacksTo(1)));
	}

	public static void generateDataResources(RuntimeResourcePack pack) {
		String recipeJson = """
				{
				  "type": "minecraft:crafting_shapeless",
				  "category": "equipment",
				  "ingredients": [
				    "minecraft:compass",
				    "minecraft:amethyst_shard"
				  ],
				  "result": {
				    "id": "geogenesis_dimensions:portal_locator"
				  }
				}
				""";
		pack.addResource(net.minecraft.server.packs.PackType.SERVER_DATA, Identifier.fromNamespaceAndPath(MOD_ID, "recipe/portal_locator.json"),
				recipeJson.getBytes(java.nio.charset.StandardCharsets.UTF_8));
	}

	public static void generateResources(RuntimeResourcePack pack) {
		Identifier modelId = Identifier.fromNamespaceAndPath(MOD_ID, "item/portal_key");
		pack.addModel(Model.model("minecraft:item/amethyst_shard"), modelId);
		pack.addItemModelInfo(new ItemModelDefinition(ItemModel.model(modelId)), Identifier.fromNamespaceAndPath(MOD_ID, "portal_key"));

		Identifier locatorModelId = Identifier.fromNamespaceAndPath(MOD_ID, "item/portal_locator");
		pack.addModel(Model.model("minecraft:item/compass"), locatorModelId);
		pack.addItemModelInfo(new ItemModelDefinition(ItemModel.model(locatorModelId)), Identifier.fromNamespaceAndPath(MOD_ID, "portal_locator"));
	}
}
