package net.vampirestudios.geogenesis_dimensions.material;

import net.minecraft.core.Direction;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.level.Level;
import net.vampirestudios.geogenesis_dimensions.GeogenesisDimensionsConfig;
import net.vampirestudios.geogenesis_dimensions.block.ParametricMaterialBlocks;
import net.vampirestudios.packwright.api.RuntimeResourcePack;
import net.vampirestudios.packwright.assets.blockstates.BlockState;
import net.vampirestudios.packwright.assets.blockstates.BlockstateTemplates;
import net.vampirestudios.packwright.assets.blockstates.SimpleModel;
import net.vampirestudios.packwright.assets.blockstates.Variant;
import net.vampirestudios.packwright.assets.item.ItemModel;
import net.vampirestudios.packwright.assets.item.ItemModelDefinition;
import net.vampirestudios.packwright.assets.item.SelectCase;
import net.vampirestudios.packwright.assets.item.models.ModelBasic;
import net.vampirestudios.packwright.assets.item.models.ModelSelect;
import net.vampirestudios.packwright.assets.item.properties.PropertyComponent;
import net.vampirestudios.packwright.assets.item.tints.Tint;
import net.vampirestudios.packwright.assets.models.Model;
import net.vampirestudios.packwright.data.recipe.Ingredient;
import net.vampirestudios.packwright.data.recipe.Ingredients;
import net.vampirestudios.packwright.data.recipe.Keys;
import net.vampirestudios.packwright.data.recipe.Pattern;
import net.vampirestudios.packwright.data.recipe.Recipe;
import net.vampirestudios.packwright.data.recipe.Result;
import net.vampirestudios.packwright.data.tags.Tag;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Random;

/**
 * Claims {@code mat} indices for each generated dimension's materials (4-6 stone,
 * 3-5 wood, and matching leaves per dimension) with independent cursors per block
 * family, so {@code material_stone mat=0}, {@code material_log mat=0}, and
 * {@code material_leaves mat=0} are separate valid materials. It records their tint
 * colors and accumulates the shared
 * parametric blocks' {@code mat=N} blockstate variants across every dimension in the
 * world - one blockstate JSON per shape, flushed once after all dimensions are
 * generated.
 * <p>
 * Stone and leaves also roll a base-texture <i>variant</i> per index (matching
 * RAA-Materials' {@code MaterialTexturePickers} - it picks among {@code stone_1..32}/
 * {@code stone_bricks_1..28}/{@code leaves_1..4}, we copied a smaller subset), so two
 * materials of the same kind differ in both color and pattern, not just color. Wood
 * (planks/log-adjacent shapes) has no texture variety in RAA-Materials either -
 * {@code MaterialTexturePickers.pickBlockTexture} always returns plain
 * {@code oak_planks} for wood - so planks/stairs/etc. here stay single-texture,
 * tint-only, matching that precedent. The one exception is {@code material_log}, which
 * uses a 2-element layered model (wood-grain interior + bark-ring overlay on the end
 * faces, bark on the sides) with two tint indices, ported from RAA-Materials' actual
 * {@code geogen_log.json} model geometry - {@code material_wood} stays a plain
 * all-bark cube_column (RAA-Materials' own {@code buildBarkTintedColumnFamily}, no
 * layering) since that's genuinely how vanilla's own log-vs-wood texturing works.
 * <p>
 * Simple shapes are emitted as {@code mat=N} multipart entries, while shaped blocks
 * such as stairs, slabs, doors, trapdoors, gates, buttons, and pressure plates get
 * full variant tables so their vanilla blockstate properties still pick the right
 * geometry.
 */
public final class MaterialAllocator {

	private static final String MOD_ID = "geogenesis_dimensions";

	private static final int STONE_VARIANT_COUNT = 32;
	private static final int STONE_BRICKS_VARIANT_COUNT = 28;
	private static final int STONE_POLISHED_VARIANT_COUNT = 15;
	private static final int STONE_CHISELED_VARIANT_COUNT = 5;
	private static final int STONE_TILES_VARIANT_COUNT = 8;
	private static final int LEAVES_VARIANT_COUNT = 4;
	private static final int SAPLING_VARIANT_COUNT = 7;

	private static final Identifier PLANKS_TEXTURE = Identifier.fromNamespaceAndPath(MOD_ID, "block/material/planks");
	private static final Identifier LOG_SIDE_TEXTURE = Identifier.fromNamespaceAndPath(MOD_ID, "block/material/log_side");
	private static final Identifier LOG_TOP_TEXTURE = Identifier.fromNamespaceAndPath(MOD_ID, "block/material/log_top");
	private static final Identifier STRIPPED_LOG_SIDE_TEXTURE = Identifier.fromNamespaceAndPath(MOD_ID, "block/material/stripped_log_side");
	private static final Identifier STRIPPED_LOG_TOP_TEXTURE = Identifier.fromNamespaceAndPath(MOD_ID, "block/material/stripped_log_top");
	private static final Identifier DOOR_BOTTOM_TEXTURE = Identifier.fromNamespaceAndPath(MOD_ID, "block/material/door_bottom");
	private static final Identifier DOOR_TOP_TEXTURE = Identifier.fromNamespaceAndPath(MOD_ID, "block/material/door_top");
	private static final Identifier DOOR_ITEM_TEXTURE = Identifier.fromNamespaceAndPath(MOD_ID, "item/material/door");
	private static final Identifier TRAPDOOR_TEXTURE = Identifier.fromNamespaceAndPath(MOD_ID, "block/material/trapdoor");

	private static final Identifier MATERIAL_INDEX_COMPONENT_PATH = Identifier.fromNamespaceAndPath(MOD_ID, "material_index");

	private static final String[] STONE_ADJECTIVES = {
			"ashen", "auric", "basaltic", "blue", "bone", "crimson", "dusky", "frosted",
			"glass", "iron", "jade", "lunar", "mottled", "opal", "rust", "silver", "storm", "violet"
	};
	private static final String[] STONE_NOUNS = {
			"andesite", "basalt", "chert", "dolomite", "gneiss", "granite", "marble", "quartzite",
			"schist", "serpentine", "shale", "slate", "soapstone", "syenite", "travertine", "tuff"
	};
	private static final String[] WOOD_ADJECTIVES = {
			"amber", "ashen", "black", "blue", "cinder", "copper", "crimson", "duskwoven",
			"frost", "golden", "green", "hollow", "ivory", "night", "red", "silver", "sun", "thorn"
	};
	private static final String[] WOOD_NOUNS = {
			"cedar", "cypress", "elder", "elm", "hemlock", "laurel", "linden", "mahogany",
			"maple", "myrtle", "pine", "rowan", "spruce", "willow", "witchwood", "yew"
	};
	private static final String[] LEAVES_ADJECTIVES = {
			"autumn", "bright", "crimson", "deep", "ember", "frost", "glimmer", "jade",
			"moon", "pale", "shadow", "silver", "spring", "storm", "sunlit", "verdant"
	};
	private static final String[] LEAVES_NOUNS = {
			"boughs", "canopy", "fronds", "garland", "grove", "needles", "sprays", "thicket"
	};

	private static int stoneCursor;
	private static int woodCursor;
	private static int leavesCursor;
	private static final Map<String, BlockState> BLOCK_STATES = new HashMap<>();
	private static final Map<String, Variant> VARIANT_STATES = new HashMap<>();
	private static final Map<String, ModelSelect> ITEM_SELECTS = new HashMap<>();
	private static final Map<ResourceKey<Level>, MaterialAssignment> DIMENSION_MATERIALS = new HashMap<>();
	private static final Map<String, Integer> USED_MATERIAL_MODEL_NAMES = new HashMap<>();
	private static final Map<Integer, String> WOOD_MODEL_NAMES = new HashMap<>();
	private static final Map<Integer, String> STONE_DISPLAY_NAMES = new HashMap<>();
	private static final Map<Integer, String> WOOD_DISPLAY_NAMES = new HashMap<>();

	private MaterialAllocator() {}

	/** Call once at the start of {@code generateForWorldSeed}, before any dimension is built. */
	public static void reset() {
		stoneCursor = 0;
		woodCursor = 0;
		leavesCursor = 0;
		BLOCK_STATES.clear();
		VARIANT_STATES.clear();
		ITEM_SELECTS.clear();
		DIMENSION_MATERIALS.clear();
		USED_MATERIAL_MODEL_NAMES.clear();
		WOOD_MODEL_NAMES.clear();
		STONE_DISPLAY_NAMES.clear();
		WOOD_DISPLAY_NAMES.clear();
		MaterialColorTable.clear();
		ParametricMaterialBlocks.clearDefaultMaterialIndices();
	}

	/** Claims material indices, rolls their colors/texture variants from {@code r}, and writes blockstate variants into {@code pack}. */
	public static MaterialAssignment allocate(RuntimeResourcePack pack, Random r) {
		return allocate(pack, pack, r);
	}

	/** Claims material indices, writing client assets to {@code assetPack} and data resources such as recipes to {@code dataPack}. */
	public static MaterialAssignment allocate(RuntimeResourcePack assetPack, RuntimeResourcePack dataPack, Random r) {
		int stoneCount = 4 + r.nextInt(GeogenesisDimensionsConfig.MAX_STONE_TYPES_PER_DIMENSION - 4 + 1);
		int woodCount = 3 + r.nextInt(GeogenesisDimensionsConfig.MAX_WOOD_TYPES_PER_DIMENSION - 3 + 1);
		MaterialColors.DimensionPalette palette = MaterialColors.dimensionPalette(r);
		addCommonStoneTags(dataPack);
		addCommonWoodTags(dataPack);

		int[] stone = claimStone(stoneCount);
		int[] wood = claimWood(woodCount);
		int[] leaves = claimLeaves(woodCount);

		for (int i = 0; i < stone.length; i++) bakeStone(assetPack, dataPack, r, stone[i], palette, i, stone.length);
		for (int i = 0; i < wood.length; i++) bakeWood(assetPack, dataPack, r, wood[i], palette, i, wood.length);
		for (int i = 0; i < leaves.length; i++) bakeLeaves(assetPack, r, leaves[i], palette, i, leaves.length);
		for (int idx : wood) bakeSapling(assetPack, r, idx);

		return new MaterialAssignment(stone, wood, leaves);
	}

	public static String displayNameFor(String shapeId, int index) {
		String base = switch (materialFamily(shapeId)) {
			case STONE -> STONE_DISPLAY_NAMES.get(index);
			case WOOD, LEAVES -> WOOD_DISPLAY_NAMES.get(index);
		};
		if (base == null) return null;
		return base + " " + formDisplayName(shapeId);
	}

	public static int[] knownStoneIndices() {
		return sortedKeys(STONE_DISPLAY_NAMES);
	}

	public static int[] knownWoodIndices() {
		return sortedKeys(WOOD_DISPLAY_NAMES);
	}

	public static void record(ResourceKey<Level> dimension, MaterialAssignment assignment) {
		DIMENSION_MATERIALS.put(dimension, assignment);
	}

	public static MaterialAssignment forDimension(ResourceKey<Level> dimension) {
		return DIMENSION_MATERIALS.get(dimension);
	}

	private static int[] sortedKeys(Map<Integer, String> names) {
		return names.keySet().stream().mapToInt(Integer::intValue).sorted().toArray();
	}

	/** Call once, after every dimension in the world has been generated. */
	public static void flushBlockStates(RuntimeResourcePack pack) {
		for (Map.Entry<String, Variant> entry : VARIANT_STATES.entrySet()) {
			pack.addBlockState(BlockState.state(entry.getValue()), Identifier.fromNamespaceAndPath(MOD_ID, entry.getKey()));
		}
		for (Map.Entry<String, BlockState> entry : BLOCK_STATES.entrySet()) {
			pack.addBlockState(entry.getValue(), Identifier.fromNamespaceAndPath(MOD_ID, entry.getKey()));
		}
		for (Map.Entry<String, ModelSelect> entry : ITEM_SELECTS.entrySet()) {
			pack.addItemModelInfo(new ItemModelDefinition(entry.getValue()), Identifier.fromNamespaceAndPath(MOD_ID, entry.getKey()));
		}
	}

	private static int[] claimStone(int count) {
		int[] out = claim(stoneCursor, count);
		stoneCursor += count;
		return out;
	}

	private static int[] claimWood(int count) {
		int[] out = claim(woodCursor, count);
		woodCursor += count;
		return out;
	}

	private static int[] claimLeaves(int count) {
		int[] out = claim(leavesCursor, count);
		leavesCursor += count;
		return out;
	}

	private static int[] claim(int start, int count) {
		int[] out = new int[count];
		for (int i = 0; i < count; i++) {
			out[i] = start + i;
		}
		return out;
	}

	private static void bakeStone(RuntimeResourcePack assetPack, RuntimeResourcePack dataPack, Random r, int idx,
								  MaterialColors.DimensionPalette palette, int ordinal, int count) {
		int color = MaterialColors.stoneColor(r, palette, ordinal, count);
		MaterialColorTable.putStone(idx, color);
		String materialName = claimMaterialModelName(r, NameFamily.STONE);
		STONE_DISPLAY_NAMES.put(idx, displayName(materialName));

		Identifier stoneTex = stoneTexture(1 + r.nextInt(STONE_VARIANT_COUNT));
		Identifier bricksTex = stoneBricksTexture(1 + r.nextInt(STONE_BRICKS_VARIANT_COUNT));
		Identifier polishedTex = stonePolishedTexture(1 + r.nextInt(STONE_POLISHED_VARIANT_COUNT));
		Identifier chiseledTex = stoneChiseledTexture(1 + r.nextInt(STONE_CHISELED_VARIANT_COUNT));
		Identifier tilesTex = stoneTilesTexture(1 + r.nextInt(STONE_TILES_VARIANT_COUNT));

		bakeNamedShape(assetPack, "material_stone", materialName, idx, stoneTex, color);
		bakeWall(assetPack, "material_stone_wall", materialName, idx, stoneTex, color);
		Identifier bricksModel = bakeNamedShape(assetPack, "material_stone_bricks", materialName, idx, bricksTex, color);
		bakeStairs(assetPack, "material_stone_stairs", materialName, idx, bricksTex, color);
		bakeSlab(assetPack, "material_stone_slab", materialName, idx, bricksTex, color, bricksModel);
		bakeWall(assetPack, "material_stone_brick_wall", materialName, idx, bricksTex, color);
		Identifier polishedModel = bakeNamedShape(assetPack, "material_polished_stone", materialName, idx, polishedTex, color);
		bakeStairs(assetPack, "material_polished_stone_stairs", materialName, idx, polishedTex, color);
		bakeSlab(assetPack, "material_polished_stone_slab", materialName, idx, polishedTex, color, polishedModel);
		bakeWall(assetPack, "material_polished_stone_wall", materialName, idx, polishedTex, color);
		bakeNamedShape(assetPack, "material_chiseled_stone", materialName, idx, chiseledTex, color);
		bakeNamedShape(assetPack, "material_stone_tiles", materialName, idx, tilesTex, color);
		addStoneRecipes(dataPack, idx);
	}

	private static void bakeWood(RuntimeResourcePack assetPack, RuntimeResourcePack dataPack, Random r, int idx,
								 MaterialColors.DimensionPalette palette, int ordinal, int count) {
		int color = MaterialColors.woodColor(r, palette, ordinal, count);
		int bark = MaterialColors.barkColor(r, palette, ordinal, count);
		MaterialColorTable.putWood(idx, color, bark);
		String materialName = claimMaterialModelName(r, NameFamily.WOOD);
		WOOD_MODEL_NAMES.put(idx, materialName);
		WOOD_DISPLAY_NAMES.put(idx, displayName(materialName));

		Identifier planksModel = addNamedCubeModel(assetPack, "material_planks", materialName, PLANKS_TEXTURE);
		addVariant("material_planks", idx, BlockState.model(planksModel));
		addItemCase("material_planks", idx, color, planksModel);

		// LOG: wood-grain interior (primary tint) + bark ring overlay on the ends, bark on the sides.
		Identifier logModel = addNamedLayeredLogModel(assetPack, materialName);
		addPillarVariant("material_log", idx, logModel);
		addItemCaseDualTint("material_log", idx, color, bark, logModel);

		Identifier strippedLogModel = addNamedColumnModel(assetPack, "material_stripped_log", materialName, STRIPPED_LOG_SIDE_TEXTURE, STRIPPED_LOG_TOP_TEXTURE);
		addPillarVariant("material_stripped_log", idx, strippedLogModel);
		addItemCase("material_stripped_log", idx, color, strippedLogModel);

		// WOOD: all-bark on every face (matches vanilla oak_wood / RAA-Materials' buildBarkTintedColumnFamily) - no layering.
		Identifier woodModel = addNamedColumnModel(assetPack, "material_wood", materialName, LOG_SIDE_TEXTURE, LOG_SIDE_TEXTURE);
		addPillarVariant("material_wood", idx, woodModel);
		addItemCase("material_wood", idx, bark, woodModel);

		Identifier strippedWoodModel = addNamedColumnModel(assetPack, "material_stripped_wood", materialName, STRIPPED_LOG_SIDE_TEXTURE, STRIPPED_LOG_SIDE_TEXTURE);
		addPillarVariant("material_stripped_wood", idx, strippedWoodModel);
		addItemCase("material_stripped_wood", idx, color, strippedWoodModel);

		bakeStairs(assetPack, "material_stairs", materialName, idx, PLANKS_TEXTURE, color);
		bakeSlab(assetPack, "material_slab", materialName, idx, PLANKS_TEXTURE, color, planksModel);
		bakeFence(assetPack, materialName, idx, color);
		bakeFenceGate(assetPack, materialName, idx, color);
		bakeDoor(assetPack, materialName, idx, color);
		bakeTrapdoor(assetPack, materialName, idx, color);
		bakeButton(assetPack, materialName, idx, color);
		bakePressurePlate(assetPack, materialName, idx, color);
		addWoodRecipes(dataPack, idx);
	}

	private static void bakeLeaves(RuntimeResourcePack pack, Random r, int idx,
								   MaterialColors.DimensionPalette palette, int ordinal, int count) {
		int color = MaterialColors.leavesColor(r, palette, ordinal, count);
		MaterialColorTable.putLeaves(idx, color);
		String materialName = WOOD_MODEL_NAMES.get(idx);
		if (materialName == null) {
			materialName = claimMaterialModelName(r, NameFamily.LEAVES);
		}
		Identifier leavesTex = leavesTexture(1 + r.nextInt(LEAVES_VARIANT_COUNT));
		bakeNamedShape(pack, "material_leaves", materialName, idx, leavesTex, color);
	}

	private static void bakeSapling(RuntimeResourcePack pack, Random r, int idx) {
		int baseVariant = 1 + r.nextInt(SAPLING_VARIANT_COUNT);
		String materialName = WOOD_MODEL_NAMES.get(idx);
		if (materialName == null) {
			materialName = claimMaterialModelName(r, NameFamily.LEAVES);
			WOOD_MODEL_NAMES.put(idx, materialName);
			WOOD_DISPLAY_NAMES.put(idx, displayName(materialName));
		}

		Identifier blockModelId = blockModelId("material_sapling", materialName);
		Identifier itemModelId = Identifier.fromNamespaceAndPath(MOD_ID, "item/material_sapling/" + materialName);
		Identifier baseTexture = saplingBaseTexture(baseVariant);
		Identifier leavesTexture = saplingLeavesTexture(baseVariant);

		pack.addModel(Model.model(MOD_ID + ":block/raa_cross_overlay")
				.textures(Model.textures()
						.var("base", texturePath(baseTexture))
						.var("overlay", texturePath(leavesTexture))), blockModelId);
		pack.addModel(Model.model("minecraft:item/generated")
				.textures(Model.textures()
						.var("layer0", texturePath(baseTexture))
						.var("layer1", texturePath(leavesTexture))), itemModelId);

		addVariant("material_sapling", idx, BlockState.model(blockModelId));
		addItemCaseDualTint("material_sapling", idx,
				MaterialColorTable.woodColor(idx), MaterialColorTable.leavesColor(idx), itemModelId);
	}

	/** Matches RAA-Materials' generated asset style: shared blocks use {@code mat=N}, but per-material models are named by material id. */
	private static Identifier bakeNamedShape(RuntimeResourcePack pack, String shapeId, String materialName, int idx, Identifier texture, int color) {
		Identifier modelId = blockModelId(shapeId, materialName);
		pack.addModel(tintedCubeAll(texture), modelId);
		addVariant(shapeId, idx, BlockState.model(modelId));
		addItemCase(shapeId, idx, color, modelId);
		return modelId;
	}

	private static Identifier addNamedCubeModel(RuntimeResourcePack pack, String shapeId, String materialName, Identifier texture) {
		Identifier modelId = blockModelId(shapeId, materialName);
		pack.addModel(tintedCubeAll(texture), modelId);
		return modelId;
	}

	private static Identifier addNamedColumnModel(RuntimeResourcePack pack, String shapeId, String materialName, Identifier side, Identifier top) {
		Identifier modelId = blockModelId(shapeId, materialName);
		pack.addModel(tintedCubeColumn(side, top), modelId);
		return modelId;
	}

	private static Identifier blockModelId(String shapeId, String materialName) {
		return Identifier.fromNamespaceAndPath(MOD_ID, "block/" + shapeId + "/" + materialName);
	}

	private static Identifier blockModelId(String shapeId, String materialName, String suffix) {
		return Identifier.fromNamespaceAndPath(MOD_ID, "block/" + shapeId + "/" + materialName + suffix);
	}

	private static Variant variantFor(String shapeId, int idx) {
		if (!VARIANT_STATES.containsKey(shapeId) && !BLOCK_STATES.containsKey(shapeId)) {
			ParametricMaterialBlocks.recordDefaultMaterialIndex(shapeId, idx);
		}
		return VARIANT_STATES.computeIfAbsent(shapeId, k -> BlockState.variant());
	}

	private static BlockState multipartFor(String shapeId, int idx) {
		if (!BLOCK_STATES.containsKey(shapeId) && !VARIANT_STATES.containsKey(shapeId)) {
			ParametricMaterialBlocks.recordDefaultMaterialIndex(shapeId, idx);
		}
		return BLOCK_STATES.computeIfAbsent(shapeId, k -> BlockState.state());
	}

	private static void addPillarVariant(String shapeId, int idx, Identifier modelId) {
		Variant variant = variantFor(shapeId, idx);
		var model = BlockState.model(modelId);
		variant.put(Map.of("mat", idx, "axis", "y"), model);
		variant.put(Map.of("mat", idx, "axis", "x"), BlockState.model(modelId).x(90).y(90));
		variant.put(Map.of("mat", idx, "axis", "z"), BlockState.model(modelId).x(90));
	}

	private static void bakeSlab(RuntimeResourcePack pack, String shapeId, String materialName, int idx, Identifier texture, int color, Identifier fullModel) {
		Identifier bottom = blockModelId(shapeId, materialName);
		Identifier top = blockModelId(shapeId, materialName, "_top");
		addSlabModels(pack, bottom, top, texture);
		BlockstateTemplates.addSlab(variantFor(shapeId, idx), Map.of("mat", idx),
				BlockState.model(bottom), BlockState.model(top), BlockState.model(fullModel));
		addItemCase(shapeId, idx, color, bottom);
	}

	private static void bakeStairs(RuntimeResourcePack pack, String shapeId, String materialName, int idx, Identifier texture, int color) {
		Identifier normal = blockModelId(shapeId, materialName);
		Identifier inner = blockModelId(shapeId, materialName, "_inner");
		Identifier outer = blockModelId(shapeId, materialName, "_outer");
		addStairModels(pack, normal, inner, outer, texture);
		addStairVariants(variantFor(shapeId, idx), idx, normal, inner, outer);
		addItemCase(shapeId, idx, color, normal);
	}

	private static void bakeFence(RuntimeResourcePack pack, String materialName, int idx, int color) {
		Identifier post = blockModelId("material_fence", materialName, "_post");
		Identifier side = blockModelId("material_fence", materialName, "_side");
		Identifier inventory = blockModelId("material_fence", materialName, "_inventory");
		addFenceModels(pack, post, side, inventory, PLANKS_TEXTURE);
		addFenceParts(multipartFor("material_fence", idx), Map.of("mat", idx), post, side);
		addItemCase("material_fence", idx, color, inventory);
	}

	private static void bakeWall(RuntimeResourcePack pack, String shapeId, String materialName, int idx, Identifier texture, int color) {
		Identifier post = blockModelId(shapeId, materialName, "_post");
		Identifier side = blockModelId(shapeId, materialName, "_side");
		Identifier sideTall = blockModelId(shapeId, materialName, "_side_tall");
		Identifier inventory = blockModelId(shapeId, materialName, "_inventory");
		addWallModels(pack, post, side, sideTall, inventory, texture);
		addWallParts(multipartFor(shapeId, idx), Map.of("mat", idx), post, side, sideTall);
		addItemCase(shapeId, idx, color, inventory);
	}

	private static void bakeFenceGate(RuntimeResourcePack pack, String materialName, int idx, int color) {
		Identifier gate = blockModelId("material_fence_gate", materialName);
		Identifier gateOpen = blockModelId("material_fence_gate", materialName, "_open");
		Identifier gateWall = blockModelId("material_fence_gate", materialName, "_wall");
		Identifier gateWallOpen = blockModelId("material_fence_gate", materialName, "_wall_open");
		addFenceGateModels(pack, gate, gateOpen, gateWall, gateWallOpen, PLANKS_TEXTURE);
		addFenceGateVariants(variantFor("material_fence_gate", idx), idx, gate, gateOpen, gateWall, gateWallOpen);
		addItemCase("material_fence_gate", idx, color, gate);
	}

	private static void bakeDoor(RuntimeResourcePack pack, String materialName, int idx, int color) {
		Identifier bottomLeft = blockModelId("material_door", materialName, "_bottom_left");
		Identifier bottomLeftOpen = blockModelId("material_door", materialName, "_bottom_left_open");
		Identifier bottomRight = blockModelId("material_door", materialName, "_bottom_right");
		Identifier bottomRightOpen = blockModelId("material_door", materialName, "_bottom_right_open");
		Identifier topLeft = blockModelId("material_door", materialName, "_top_left");
		Identifier topLeftOpen = blockModelId("material_door", materialName, "_top_left_open");
		Identifier topRight = blockModelId("material_door", materialName, "_top_right");
		Identifier topRightOpen = blockModelId("material_door", materialName, "_top_right_open");
		addDoorModels(pack, bottomLeft, bottomLeftOpen, bottomRight, bottomRightOpen,
				topLeft, topLeftOpen, topRight, topRightOpen, DOOR_BOTTOM_TEXTURE, DOOR_TOP_TEXTURE);
		addDoorVariants(variantFor("material_door", idx), idx, bottomLeft, bottomLeftOpen, bottomRight, bottomRightOpen,
				topLeft, topLeftOpen, topRight, topRightOpen);
		Identifier itemModel = Identifier.fromNamespaceAndPath(MOD_ID, "item/material_door/" + materialName);
		pack.addModel(Model.model("minecraft:item/generated")
				.textures(Model.textures().var("layer0", itemTexturePath(DOOR_ITEM_TEXTURE))), itemModel);
		addItemCase("material_door", idx, color, itemModel);
	}

	private static void bakeTrapdoor(RuntimeResourcePack pack, String materialName, int idx, int color) {
		Identifier bottom = blockModelId("material_trapdoor", materialName, "_bottom");
		Identifier top = blockModelId("material_trapdoor", materialName, "_top");
		Identifier open = blockModelId("material_trapdoor", materialName, "_open");
		addTrapdoorModels(pack, bottom, top, open, TRAPDOOR_TEXTURE);
		addTrapdoorVariants(variantFor("material_trapdoor", idx), idx, bottom, top, open);
		addItemCase("material_trapdoor", idx, color, bottom);
	}

	private static void bakeButton(RuntimeResourcePack pack, String materialName, int idx, int color) {
		Identifier button = blockModelId("material_button", materialName);
		Identifier pressed = blockModelId("material_button", materialName, "_pressed");
		Identifier inventory = blockModelId("material_button", materialName, "_inventory");
		addButtonModels(pack, button, pressed, inventory, PLANKS_TEXTURE);
		addButtonVariants(variantFor("material_button", idx), idx, button, pressed);
		addItemCase("material_button", idx, color, inventory);
	}

	private static void bakePressurePlate(RuntimeResourcePack pack, String materialName, int idx, int color) {
		Identifier up = blockModelId("material_pressure_plate", materialName);
		Identifier down = blockModelId("material_pressure_plate", materialName, "_down");
		addPressurePlateModels(pack, up, down, PLANKS_TEXTURE);
		addPressurePlateVariants(variantFor("material_pressure_plate", idx), idx, up, down);
		addItemCase("material_pressure_plate", idx, color, up);
	}

	private static void addSlabModels(RuntimeResourcePack pack, Identifier bottom, Identifier topModel, Identifier texture) {
		pack.addModel(Model.model(MOD_ID + ":block/raa_slab")
				.textures(Model.textures()
						.var("bottom", texturePath(texture))
						.var("top", texturePath(texture))
						.var("side", texturePath(texture))), bottom);
		pack.addModel(Model.model(MOD_ID + ":block/raa_slab_top")
				.textures(Model.textures()
						.var("bottom", texturePath(texture))
						.var("top", texturePath(texture))
						.var("side", texturePath(texture))), topModel);
	}

	private static void addStairModels(RuntimeResourcePack pack, Identifier normal, Identifier inner, Identifier outer, Identifier texture) {
		var textures = Model.textures()
				.var("bottom", texturePath(texture))
				.var("top", texturePath(texture))
				.var("side", texturePath(texture));
		pack.addModel(Model.model(MOD_ID + ":block/raa_stairs").textures(textures), normal);
		pack.addModel(Model.model(MOD_ID + ":block/raa_inner_stairs").textures(textures), inner);
		pack.addModel(Model.model(MOD_ID + ":block/raa_outer_stairs").textures(textures), outer);
	}

	private static void addFenceModels(RuntimeResourcePack pack, Identifier post, Identifier side, Identifier inventory, Identifier texture) {
		var textures = Model.textures().var("texture", texturePath(texture));
		pack.addModel(Model.model(MOD_ID + ":block/raa_fence_post").textures(textures), post);
		pack.addModel(Model.model(MOD_ID + ":block/raa_fence_side").textures(textures), side);
		pack.addModel(Model.model(MOD_ID + ":block/raa_fence_inventory").textures(textures), inventory);
	}

	private static void addWallModels(RuntimeResourcePack pack, Identifier post, Identifier side, Identifier sideTall, Identifier inventory, Identifier texture) {
		var textures = Model.textures().var("wall", texturePath(texture));
		pack.addModel(Model.model(MOD_ID + ":block/raa_wall_post").textures(textures), post);
		pack.addModel(Model.model(MOD_ID + ":block/raa_wall_side").textures(textures), side);
		pack.addModel(Model.model(MOD_ID + ":block/raa_wall_side_tall").textures(textures), sideTall);
		pack.addModel(Model.model(MOD_ID + ":block/raa_wall_inventory").textures(textures), inventory);
	}

	private static void addFenceGateModels(RuntimeResourcePack pack, Identifier gate, Identifier gateOpen, Identifier gateWall, Identifier gateWallOpen, Identifier texture) {
		var textures = Model.textures().var("texture", texturePath(texture));
		pack.addModel(Model.model(MOD_ID + ":block/raa_fence_gate").textures(textures), gate);
		pack.addModel(Model.model(MOD_ID + ":block/raa_fence_gate_open").textures(textures), gateOpen);
		pack.addModel(Model.model(MOD_ID + ":block/raa_fence_gate_wall").textures(textures), gateWall);
		pack.addModel(Model.model(MOD_ID + ":block/raa_fence_gate_wall_open").textures(textures), gateWallOpen);
	}

	private static void addDoorModels(RuntimeResourcePack pack, Identifier bottomLeft, Identifier bottomLeftOpen, Identifier bottomRight, Identifier bottomRightOpen,
									  Identifier topLeft, Identifier topLeftOpen, Identifier topRight, Identifier topRightOpen,
									  Identifier bottomTexture, Identifier topTexture) {
		var textures = Model.textures()
				.var("bottom", texturePath(bottomTexture))
				.var("top", texturePath(topTexture));
		pack.addModel(Model.model(MOD_ID + ":block/raa_door_bottom_left").textures(textures), bottomLeft);
		pack.addModel(Model.model(MOD_ID + ":block/raa_door_bottom_left_open").textures(textures), bottomLeftOpen);
		pack.addModel(Model.model(MOD_ID + ":block/raa_door_bottom_right").textures(textures), bottomRight);
		pack.addModel(Model.model(MOD_ID + ":block/raa_door_bottom_right_open").textures(textures), bottomRightOpen);
		pack.addModel(Model.model(MOD_ID + ":block/raa_door_top_left").textures(textures), topLeft);
		pack.addModel(Model.model(MOD_ID + ":block/raa_door_top_left_open").textures(textures), topLeftOpen);
		pack.addModel(Model.model(MOD_ID + ":block/raa_door_top_right").textures(textures), topRight);
		pack.addModel(Model.model(MOD_ID + ":block/raa_door_top_right_open").textures(textures), topRightOpen);
	}

	private static void addTrapdoorModels(RuntimeResourcePack pack, Identifier bottom, Identifier top, Identifier open, Identifier texture) {
		var textures = Model.textures().var("texture", texturePath(texture));
		pack.addModel(Model.model(MOD_ID + ":block/raa_trapdoor_bottom").textures(textures), bottom);
		pack.addModel(Model.model(MOD_ID + ":block/raa_trapdoor_top").textures(textures), top);
		pack.addModel(Model.model(MOD_ID + ":block/raa_trapdoor_open").textures(textures), open);
	}

	private static void addButtonModels(RuntimeResourcePack pack, Identifier button, Identifier pressed, Identifier inventory, Identifier texture) {
		var textures = Model.textures().var("texture", texturePath(texture));
		pack.addModel(Model.model(MOD_ID + ":block/raa_button").textures(textures), button);
		pack.addModel(Model.model(MOD_ID + ":block/raa_button_pressed").textures(textures), pressed);
		pack.addModel(Model.model(MOD_ID + ":block/raa_button_inventory").textures(textures), inventory);
	}

	private static void addPressurePlateModels(RuntimeResourcePack pack, Identifier up, Identifier down, Identifier texture) {
		var textures = Model.textures().var("texture", texturePath(texture));
		pack.addModel(Model.model(MOD_ID + ":block/raa_pressure_plate_up").textures(textures), up);
		pack.addModel(Model.model(MOD_ID + ":block/raa_pressure_plate_down").textures(textures), down);
	}

	private static void addButtonVariants(Variant variant, int mat, Identifier button, Identifier pressed) {
		for (String powered : List.of("false", "true")) {
			Identifier model = Boolean.parseBoolean(powered) ? pressed : button;

			variant.put(Map.of("mat", mat, "face", "floor", "facing", "north", "powered", powered), BlockState.model(model).uvlock().y(0));
			variant.put(Map.of("mat", mat, "face", "floor", "facing", "east", "powered", powered), BlockState.model(model).uvlock().y(90));
			variant.put(Map.of("mat", mat, "face", "floor", "facing", "south", "powered", powered), BlockState.model(model).uvlock().y(180));
			variant.put(Map.of("mat", mat, "face", "floor", "facing", "west", "powered", powered), BlockState.model(model).uvlock().y(270));

			variant.put(Map.of("mat", mat, "face", "wall", "facing", "north", "powered", powered), BlockState.model(model).uvlock().x(90).y(0));
			variant.put(Map.of("mat", mat, "face", "wall", "facing", "east", "powered", powered), BlockState.model(model).uvlock().x(90).y(90));
			variant.put(Map.of("mat", mat, "face", "wall", "facing", "south", "powered", powered), BlockState.model(model).uvlock().x(90).y(180));
			variant.put(Map.of("mat", mat, "face", "wall", "facing", "west", "powered", powered), BlockState.model(model).uvlock().x(90).y(270));

			variant.put(Map.of("mat", mat, "face", "ceiling", "facing", "north", "powered", powered), BlockState.model(model).uvlock().x(180).y(180));
			variant.put(Map.of("mat", mat, "face", "ceiling", "facing", "east", "powered", powered), BlockState.model(model).uvlock().x(180).y(270));
			variant.put(Map.of("mat", mat, "face", "ceiling", "facing", "south", "powered", powered), BlockState.model(model).uvlock().x(180).y(0));
			variant.put(Map.of("mat", mat, "face", "ceiling", "facing", "west", "powered", powered), BlockState.model(model).uvlock().x(180).y(90));
		}
	}

	private static void addPressurePlateVariants(Variant variant, int mat, Identifier up, Identifier down) {
		variant.put(Map.of("mat", mat, "powered", "false"), BlockState.model(up));
		variant.put(Map.of("mat", mat, "powered", "true"), BlockState.model(down));
	}

	private static void addStairVariants(Variant variant, int mat, Identifier normal, Identifier inner, Identifier outer) {
		record StairState(String facing, String half, String shape, Identifier model, int y, int x) {}

		String[] facings = {"east", "south", "west", "north"};
		int[] yForFacing = {0, 90, 180, 270};

		for (int fi = 0; fi < facings.length; fi++) {
			String facing = facings[fi];
			int y = yForFacing[fi];
			int yLeft = (y + 270) % 360;
			int yRight = (y + 90) % 360;

			for (var state : List.of(
					new StairState(facing, "bottom", "straight", normal, y, 0),
					new StairState(facing, "bottom", "inner_right", inner, y, 0),
					new StairState(facing, "bottom", "outer_right", outer, y, 0),
					new StairState(facing, "bottom", "inner_left", inner, yLeft, 0),
					new StairState(facing, "bottom", "outer_left", outer, yLeft, 0),
					new StairState(facing, "top", "straight", normal, y, 180),
					new StairState(facing, "top", "inner_left", inner, y, 180),
					new StairState(facing, "top", "outer_left", outer, y, 180),
					new StairState(facing, "top", "inner_right", inner, yRight, 180),
					new StairState(facing, "top", "outer_right", outer, yRight, 180)
			)) {
				var model = BlockState.model(state.model());
				if (state.x() != 0) model.x(state.x());
				if (state.y() != 0) model.y(state.y());
				if (state.x() != 0 || state.y() != 0) model.uvlock();
				variant.put(Map.of("mat", mat, "facing", state.facing(), "half", state.half(), "shape", state.shape()), model);
			}
		}
	}

	private static void addFenceParts(BlockState state, Map<String, ?> base, Identifier post, Identifier side) {
		state.add(BlockState.multipart(BlockState.model(post)).when(base));
		state.add(BlockState.multipart(BlockState.model(side).uvlock()).when(BlockstateTemplates.plus(base, "north", "true")));
		state.add(BlockState.multipart(BlockState.model(side).uvlock().y(90)).when(BlockstateTemplates.plus(base, "east", "true")));
		state.add(BlockState.multipart(BlockState.model(side).uvlock().y(180)).when(BlockstateTemplates.plus(base, "south", "true")));
		state.add(BlockState.multipart(BlockState.model(side).uvlock().y(270)).when(BlockstateTemplates.plus(base, "west", "true")));
	}

	private static void addWallParts(BlockState state, Map<String, ?> base, Identifier post, Identifier side, Identifier sideTall) {
		state.add(BlockState.multipart(BlockState.model(post)).when(base));
		state.add(BlockState.multipart(BlockState.model(side).uvlock()).when(BlockstateTemplates.plus(base, "north", "low")));
		state.add(BlockState.multipart(BlockState.model(side).uvlock().y(90)).when(BlockstateTemplates.plus(base, "east", "low")));
		state.add(BlockState.multipart(BlockState.model(side).uvlock().y(180)).when(BlockstateTemplates.plus(base, "south", "low")));
		state.add(BlockState.multipart(BlockState.model(side).uvlock().y(270)).when(BlockstateTemplates.plus(base, "west", "low")));
		state.add(BlockState.multipart(BlockState.model(sideTall).uvlock()).when(BlockstateTemplates.plus(base, "north", "tall")));
		state.add(BlockState.multipart(BlockState.model(sideTall).uvlock().y(90)).when(BlockstateTemplates.plus(base, "east", "tall")));
		state.add(BlockState.multipart(BlockState.model(sideTall).uvlock().y(180)).when(BlockstateTemplates.plus(base, "south", "tall")));
		state.add(BlockState.multipart(BlockState.model(sideTall).uvlock().y(270)).when(BlockstateTemplates.plus(base, "west", "tall")));
	}

	private static int facingToY(String facing) {
		return switch (facing) {
			case "west" -> 90;
			case "north" -> 180;
			case "east" -> 270;
			default -> 0;
		};
	}

	private static void addFenceGateVariants(Variant variant, int mat, Identifier gate, Identifier gateOpen, Identifier gateWall, Identifier gateWallOpen) {
		for (String facing : List.of("south", "west", "north", "east")) {
			int y = facingToY(facing);
			putFenceGate(variant, mat, facing, false, false, BlockState.model(gate).uvlock().y(y));
			putFenceGate(variant, mat, facing, false, true, BlockState.model(gateOpen).uvlock().y(y));
			putFenceGate(variant, mat, facing, true, false, BlockState.model(gateWall).uvlock().y(y));
			putFenceGate(variant, mat, facing, true, true, BlockState.model(gateWallOpen).uvlock().y(y));
		}
	}

	private static void putFenceGate(Variant variant, int mat, String facing, boolean inWall, boolean open, SimpleModel model) {
		variant.put(Map.of("mat", mat, "facing", facing, "in_wall", Boolean.toString(inWall), "open", Boolean.toString(open)), model);
	}

	private static void addTrapdoorVariants(Variant variant, int mat, Identifier bottom, Identifier top, Identifier openModel) {
		for (String facing : List.of("north", "east", "south", "west")) {
			int y = facingToY(facing);
			variant.put(Map.of("mat", mat, "facing", facing, "half", "bottom", "open", "false"), BlockState.model(bottom));
			variant.put(Map.of("mat", mat, "facing", facing, "half", "top", "open", "false"), BlockState.model(top));
			variant.put(Map.of("mat", mat, "facing", facing, "half", "bottom", "open", "true"), BlockState.model(openModel).y(y));
			variant.put(Map.of("mat", mat, "facing", facing, "half", "top", "open", "true"), BlockState.model(openModel).y(y));
		}
	}

	private static void addDoorVariants(Variant variant, int mat,
										Identifier bottomLeft, Identifier bottomLeftOpen, Identifier bottomRight, Identifier bottomRightOpen,
										Identifier topLeft, Identifier topLeftOpen, Identifier topRight, Identifier topRightOpen) {
		putDoorFacing(variant, mat, "east", 0, 90, 0, 270, bottomLeft, bottomLeftOpen, bottomRight, bottomRightOpen, topLeft, topLeftOpen, topRight, topRightOpen);
		putDoorFacing(variant, mat, "south", 90, 180, 90, 0, bottomLeft, bottomLeftOpen, bottomRight, bottomRightOpen, topLeft, topLeftOpen, topRight, topRightOpen);
		putDoorFacing(variant, mat, "west", 180, 270, 180, 90, bottomLeft, bottomLeftOpen, bottomRight, bottomRightOpen, topLeft, topLeftOpen, topRight, topRightOpen);
		putDoorFacing(variant, mat, "north", 270, 0, 270, 180, bottomLeft, bottomLeftOpen, bottomRight, bottomRightOpen, topLeft, topLeftOpen, topRight, topRightOpen);
	}

	private static void putDoorFacing(Variant variant, int mat, String facing,
									  int closedY, int leftOpenY, int rightClosedY, int rightOpenY,
									  Identifier bottomLeft, Identifier bottomLeftOpen, Identifier bottomRight, Identifier bottomRightOpen,
									  Identifier topLeft, Identifier topLeftOpen, Identifier topRight, Identifier topRightOpen) {
		putDoor(variant, mat, facing, "lower", "left", "false", BlockState.model(bottomLeft).y(closedY));
		putDoor(variant, mat, facing, "lower", "left", "true", BlockState.model(bottomLeftOpen).y(leftOpenY));
		putDoor(variant, mat, facing, "lower", "right", "false", BlockState.model(bottomRight).y(rightClosedY));
		putDoor(variant, mat, facing, "lower", "right", "true", BlockState.model(bottomRightOpen).y(rightOpenY));
		putDoor(variant, mat, facing, "upper", "left", "false", BlockState.model(topLeft).y(closedY));
		putDoor(variant, mat, facing, "upper", "left", "true", BlockState.model(topLeftOpen).y(leftOpenY));
		putDoor(variant, mat, facing, "upper", "right", "false", BlockState.model(topRight).y(rightClosedY));
		putDoor(variant, mat, facing, "upper", "right", "true", BlockState.model(topRightOpen).y(rightOpenY));
	}

	private static void putDoor(Variant variant, int mat, String facing, String half, String hinge, String open, SimpleModel model) {
		variant.put(Map.of("mat", mat, "facing", facing, "half", half, "hinge", hinge, "open", open), model);
	}

	private static String claimMaterialModelName(Random r, NameFamily family) {
		String base = switch (family) {
			case STONE -> pick(r, STONE_ADJECTIVES) + "_" + pick(r, STONE_NOUNS);
			case WOOD -> pick(r, WOOD_ADJECTIVES) + "_" + pick(r, WOOD_NOUNS);
			case LEAVES -> pick(r, LEAVES_ADJECTIVES) + "_" + pick(r, LEAVES_NOUNS);
		};
		String scope = family.name().toLowerCase();
		String key = scope + "/" + base;
		int next = USED_MATERIAL_MODEL_NAMES.getOrDefault(key, 0) + 1;
		USED_MATERIAL_MODEL_NAMES.put(key, next);
		return next == 1 ? base : base + "_" + next;
	}

	private static String pick(Random r, String[] values) {
		return values[r.nextInt(values.length)];
	}

	private static String displayName(String modelName) {
		StringBuilder out = new StringBuilder();
		for (String part : modelName.split("_")) {
			if (part.isBlank()) continue;
			if (!out.isEmpty()) out.append(' ');
			out.append(Character.toUpperCase(part.charAt(0)));
			if (part.length() > 1) out.append(part.substring(1));
		}
		return out.toString();
	}

	private static NameFamily materialFamily(String shapeId) {
		return switch (shapeId) {
			case "material_stone", "material_stone_wall", "material_stone_bricks", "material_stone_stairs", "material_stone_slab",
					"material_stone_brick_wall", "material_polished_stone", "material_polished_stone_stairs",
					"material_polished_stone_slab", "material_polished_stone_wall", "material_chiseled_stone",
					"material_stone_tiles" -> NameFamily.STONE;
			case "material_leaves" -> NameFamily.LEAVES;
			default -> NameFamily.WOOD;
		};
	}

	private static String formDisplayName(String shapeId) {
		return switch (shapeId) {
			case "material_stone" -> "Stone";
			case "material_stone_wall" -> "Stone Wall";
			case "material_stone_bricks" -> "Stone Bricks";
			case "material_stone_stairs" -> "Stone Brick Stairs";
			case "material_stone_slab" -> "Stone Brick Slab";
			case "material_stone_brick_wall" -> "Stone Brick Wall";
			case "material_polished_stone" -> "Polished Stone";
			case "material_polished_stone_stairs" -> "Polished Stone Stairs";
			case "material_polished_stone_slab" -> "Polished Stone Slab";
			case "material_polished_stone_wall" -> "Polished Stone Wall";
			case "material_chiseled_stone" -> "Chiseled Stone";
			case "material_stone_tiles" -> "Stone Tiles";
			case "material_log" -> "Log";
			case "material_stripped_log" -> "Stripped Log";
			case "material_wood" -> "Wood";
			case "material_stripped_wood" -> "Stripped Wood";
			case "material_planks" -> "Planks";
			case "material_stairs" -> "Stairs";
			case "material_slab" -> "Slab";
			case "material_fence" -> "Fence";
			case "material_fence_gate" -> "Fence Gate";
			case "material_door" -> "Door";
			case "material_trapdoor" -> "Trapdoor";
			case "material_button" -> "Button";
			case "material_pressure_plate" -> "Pressure Plate";
			case "material_leaves" -> "Leaves";
			case "material_sapling" -> "Sapling";
			default -> "Block";
		};
	}

	private static Identifier stoneTexture(int variant) {
		return Identifier.fromNamespaceAndPath(MOD_ID, "block/material/stone_" + variant);
	}

	private static Identifier stoneBricksTexture(int variant) {
		return Identifier.fromNamespaceAndPath(MOD_ID, "block/material/stone_bricks_" + variant);
	}

	private static Identifier stonePolishedTexture(int variant) {
		return Identifier.fromNamespaceAndPath(MOD_ID, "block/material/stone_polished_" + variant);
	}

	private static Identifier stoneChiseledTexture(int variant) {
		return Identifier.fromNamespaceAndPath(MOD_ID, "block/material/stone_chiseled_" + variant);
	}

	private static Identifier stoneTilesTexture(int variant) {
		return Identifier.fromNamespaceAndPath(MOD_ID, "block/material/stone_tiles_" + variant);
	}

	private static Identifier leavesTexture(int variant) {
		return Identifier.fromNamespaceAndPath(MOD_ID, "block/material/leaves_" + variant);
	}

	private static Identifier saplingBaseTexture(int variant) {
		return Identifier.fromNamespaceAndPath(MOD_ID, "block/material/sapling_" + variant + "_base");
	}

	private static Identifier saplingLeavesTexture(int variant) {
		return Identifier.fromNamespaceAndPath(MOD_ID, "block/material/sapling_" + variant + "_leaves");
	}

	/**
	 * Ported from RAA-Materials' {@code geogen_log.json}: an outer full-size cube using
	 * the bark texture on all 6 faces (tintIndex 1), plus a second, 1px-inset element
	 * whose up/down faces overlay the wood-grain texture (tintIndex 0) on top of the
	 * outer cube's end faces without a cullface - so the outer bark texture's ring
	 * shows around the edge and the inner wood-grain texture shows through the middle,
	 * matching a real log's cross-section (bark rim + wood-grain interior).
	 */
	private static Identifier addNamedLayeredLogModel(RuntimeResourcePack pack, String materialName) {
		Identifier modelId = blockModelId("material_log", materialName);
		pack.addModel(layeredLogModel(), modelId);
		return modelId;
	}

	private static Model layeredLogModel() {
		return Model.model("minecraft:block/block")
				.textures(Model.textures()
						.var("particle", texturePath(STRIPPED_LOG_TOP_TEXTURE))
						.var("inner", texturePath(STRIPPED_LOG_TOP_TEXTURE))
						.var("bark_side", texturePath(LOG_SIDE_TEXTURE))
						.var("bark_ring", texturePath(LOG_TOP_TEXTURE)))
				.element(Model.element()
						.bounds(0, 0, 0, 16, 16, 16)
						.faces(Model.faces()
								.north(Model.face("bark_side").uv(0, 0, 16, 16).cullface(Direction.NORTH).tintIndex(1))
								.south(Model.face("bark_side").uv(0, 0, 16, 16).cullface(Direction.SOUTH).tintIndex(1))
								.east(Model.face("bark_side").uv(0, 0, 16, 16).cullface(Direction.EAST).tintIndex(1))
								.west(Model.face("bark_side").uv(0, 0, 16, 16).cullface(Direction.WEST).tintIndex(1))
								.up(Model.face("bark_ring").uv(0, 0, 16, 16).cullface(Direction.UP).tintIndex(1))
								.down(Model.face("bark_ring").uv(0, 0, 16, 16).cullface(Direction.DOWN).tintIndex(1))))
				.element(Model.element()
						.bounds(1, 0, 1, 15, 16, 15)
						.faces(Model.faces()
								.up(Model.face("inner").uv(1, 1, 15, 15).tintIndex(0))
								.down(Model.face("inner").uv(1, 1, 15, 15).tintIndex(0))));
	}

	private enum NameFamily {
		STONE,
		WOOD,
		LEAVES
	}

	private static Model tintedCubeAll(Identifier texture) {
		return Model.model("minecraft:block/block")
				.textures(Model.textures().var("particle", texturePath(texture)).var("all", texturePath(texture)))
				.element(Model.element()
						.bounds(0, 0, 0, 16, 16, 16)
						.faces(Model.faces()
								.north(Model.face("all").uv(0, 0, 16, 16).cullface(Direction.NORTH).tintIndex(0))
								.east(Model.face("all").uv(0, 0, 16, 16).cullface(Direction.EAST).tintIndex(0))
								.south(Model.face("all").uv(0, 0, 16, 16).cullface(Direction.SOUTH).tintIndex(0))
								.west(Model.face("all").uv(0, 0, 16, 16).cullface(Direction.WEST).tintIndex(0))
								.up(Model.face("all").uv(0, 0, 16, 16).cullface(Direction.UP).tintIndex(0))
								.down(Model.face("all").uv(0, 0, 16, 16).cullface(Direction.DOWN).tintIndex(0))));
	}

	private static Model tintedCubeColumn(Identifier side, Identifier top) {
		return Model.model("minecraft:block/block")
				.textures(Model.textures()
						.var("particle", texturePath(side))
						.var("side", texturePath(side))
						.var("end", texturePath(top)))
				.element(Model.element()
						.bounds(0, 0, 0, 16, 16, 16)
						.faces(Model.faces()
								.down(Model.face("end").uv(0, 0, 16, 16).cullface(Direction.DOWN).tintIndex(0))
								.up(Model.face("end").uv(0, 0, 16, 16).cullface(Direction.UP).tintIndex(0))
								.north(Model.face("side").uv(0, 0, 16, 16).cullface(Direction.NORTH).tintIndex(0))
								.south(Model.face("side").uv(0, 0, 16, 16).cullface(Direction.SOUTH).tintIndex(0))
								.west(Model.face("side").uv(0, 0, 16, 16).cullface(Direction.WEST).tintIndex(0))
								.east(Model.face("side").uv(0, 0, 16, 16).cullface(Direction.EAST).tintIndex(0))));
	}

	private static String texturePath(Identifier texture) {
		return texture.getNamespace() + ":block/" + texture.getPath().replaceFirst("^block/", "");
	}

	private static String itemTexturePath(Identifier texture) {
		return texture.getNamespace() + ":item/" + texture.getPath().replaceFirst("^item/", "");
	}

	private static void addVariant(String shapeId, int idx, SimpleModel model) {
		if (!BLOCK_STATES.containsKey(shapeId)) {
			ParametricMaterialBlocks.recordDefaultMaterialIndex(shapeId, idx);
		}
		BlockState state = BLOCK_STATES.computeIfAbsent(shapeId, k -> BlockState.state());
		state.add(BlockState.multipart(model).when(Map.of("mat", idx)));
	}

	/**
	 * Item-side counterpart to {@link #addVariant} - since item rendering doesn't read
	 * blockstate properties, a {@code minecraft:select} item model keyed on the
	 * {@code material_index} data component (stamped onto drops/placements by
	 * {@code ParametricMaterialBlocks}) picks between one tinted case per index,
	 * matching RAA-Materials' own item-rendering approach.
	 */
	private static void addItemCase(String shapeId, int idx, int color, Identifier blockModelId) {
		ModelSelect select = itemSelectFor(shapeId);
		ItemModel model = ItemModel.model(blockModelId).tint(Tint.constant(color | 0xFF000000));
		boolean firstCase = select.getCases().isEmpty();
		select.addCase(SelectCase.of(idx, model));
		if (firstCase) {
			select.fallback(model);
		}
	}

	/** Item-side counterpart for the layered log model - two ordered tints (primary then bark), matching {@code layeredLogModel}'s tintIndex 0/1. */
	private static void addItemCaseDualTint(String shapeId, int idx, int primaryColor, int barkColor, Identifier blockModelId) {
		ModelSelect select = itemSelectFor(shapeId);
		ItemModel model = ItemModel.model(blockModelId);
		model.tint(Tint.constant(primaryColor | 0xFF000000));
		model.tint(Tint.constant(barkColor | 0xFF000000));
		boolean firstCase = select.getCases().isEmpty();
		select.addCase(SelectCase.of(idx, model));
		if (firstCase) {
			select.fallback(model);
		}
	}

	private static ModelSelect itemSelectFor(String shapeId) {
		return ITEM_SELECTS.computeIfAbsent(shapeId, k -> {
			ModelSelect s = ItemModel.select();
			s.property(PropertyComponent.component(MATERIAL_INDEX_COMPONENT_PATH.toString()));
			s.fallback(ModelBasic.of(Identifier.withDefaultNamespace("item/barrier")));
			return s;
		});
	}

	private static void addCommonWoodTags(RuntimeResourcePack pack) {
		Identifier log = Identifier.fromNamespaceAndPath(MOD_ID, "material_log");
		Identifier strippedLog = Identifier.fromNamespaceAndPath(MOD_ID, "material_stripped_log");
		Identifier wood = Identifier.fromNamespaceAndPath(MOD_ID, "material_wood");
		Identifier strippedWood = Identifier.fromNamespaceAndPath(MOD_ID, "material_stripped_wood");
		Identifier planks = Identifier.fromNamespaceAndPath(MOD_ID, "material_planks");
		Identifier stairs = Identifier.fromNamespaceAndPath(MOD_ID, "material_stairs");
		Identifier slab = Identifier.fromNamespaceAndPath(MOD_ID, "material_slab");
		Identifier fence = Identifier.fromNamespaceAndPath(MOD_ID, "material_fence");
		Identifier gate = Identifier.fromNamespaceAndPath(MOD_ID, "material_fence_gate");
		Identifier door = Identifier.fromNamespaceAndPath(MOD_ID, "material_door");
		Identifier trapdoor = Identifier.fromNamespaceAndPath(MOD_ID, "material_trapdoor");
		Identifier button = Identifier.fromNamespaceAndPath(MOD_ID, "material_button");
		Identifier pressurePlate = Identifier.fromNamespaceAndPath(MOD_ID, "material_pressure_plate");
		Identifier leaves = Identifier.fromNamespaceAndPath(MOD_ID, "material_leaves");
		Identifier sapling = Identifier.fromNamespaceAndPath(MOD_ID, "material_sapling");

		addItemTag(pack, "planks", planks);
		addItemTag(pack, "logs", log, strippedLog, wood, strippedWood);
		addItemTag(pack, "logs_that_burn", log, strippedLog, wood, strippedWood);
		addItemTag(pack, "wooden_stairs", stairs);
		addItemTag(pack, "wooden_slabs", slab);
		addItemTag(pack, "wooden_fences", fence);
		addItemTag(pack, "fence_gates", gate);
		addItemTag(pack, "wooden_doors", door);
		addItemTag(pack, "wooden_trapdoors", trapdoor);
		addItemTag(pack, "wooden_buttons", button);
		addItemTag(pack, "wooden_pressure_plates", pressurePlate);
		addItemTag(pack, "leaves", leaves);
		addItemTag(pack, "saplings", sapling);

		addBlockTag(pack, "planks", planks);
		addBlockTag(pack, "logs", log, strippedLog, wood, strippedWood);
		addBlockTag(pack, "logs_that_burn", log, strippedLog, wood, strippedWood);
		addBlockTag(pack, "wooden_stairs", stairs);
		addBlockTag(pack, "wooden_slabs", slab);
		addBlockTag(pack, "wooden_fences", fence);
		addBlockTag(pack, "fence_gates", gate);
		addBlockTag(pack, "wooden_doors", door);
		addBlockTag(pack, "wooden_trapdoors", trapdoor);
		addBlockTag(pack, "wooden_buttons", button);
		addBlockTag(pack, "wooden_pressure_plates", pressurePlate);
		addBlockTag(pack, "leaves", leaves);
		addBlockTag(pack, "saplings", sapling);
		addBlockTag(pack, "mineable/axe", log, strippedLog, wood, strippedWood, planks, stairs, slab, fence, gate, door, trapdoor, button, pressurePlate);
	}

	private static void addCommonStoneTags(RuntimeResourcePack pack) {
		Identifier stone = Identifier.fromNamespaceAndPath(MOD_ID, "material_stone");
		Identifier stoneWall = Identifier.fromNamespaceAndPath(MOD_ID, "material_stone_wall");
		Identifier stoneBricks = Identifier.fromNamespaceAndPath(MOD_ID, "material_stone_bricks");
		Identifier stoneStairs = Identifier.fromNamespaceAndPath(MOD_ID, "material_stone_stairs");
		Identifier stoneSlab = Identifier.fromNamespaceAndPath(MOD_ID, "material_stone_slab");
		Identifier stoneBrickWall = Identifier.fromNamespaceAndPath(MOD_ID, "material_stone_brick_wall");
		Identifier polished = Identifier.fromNamespaceAndPath(MOD_ID, "material_polished_stone");
		Identifier polishedStairs = Identifier.fromNamespaceAndPath(MOD_ID, "material_polished_stone_stairs");
		Identifier polishedSlab = Identifier.fromNamespaceAndPath(MOD_ID, "material_polished_stone_slab");
		Identifier polishedWall = Identifier.fromNamespaceAndPath(MOD_ID, "material_polished_stone_wall");
		Identifier chiseled = Identifier.fromNamespaceAndPath(MOD_ID, "material_chiseled_stone");
		Identifier tiles = Identifier.fromNamespaceAndPath(MOD_ID, "material_stone_tiles");

		addItemTag(pack, "walls", stoneWall, stoneBrickWall, polishedWall);
		addItemTag(pack, "stairs", stoneStairs, polishedStairs);
		addItemTag(pack, "slabs", stoneSlab, polishedSlab);

		addBlockTag(pack, "walls", stoneWall, stoneBrickWall, polishedWall);
		addBlockTag(pack, "stairs", stoneStairs, polishedStairs);
		addBlockTag(pack, "slabs", stoneSlab, polishedSlab);
		addBlockTag(pack, "mineable/pickaxe", stone, stoneWall, stoneBricks, stoneStairs, stoneSlab,
				stoneBrickWall, polished, polishedStairs, polishedSlab, polishedWall, chiseled, tiles);
		addBlockTag(pack, "needs_stone_tool", stone, stoneWall, stoneBricks, stoneStairs, stoneSlab,
				stoneBrickWall, polished, polishedStairs, polishedSlab, polishedWall, chiseled, tiles);
	}

	private static void addItemTag(RuntimeResourcePack pack, String path, Identifier... values) {
		pack.addTag(Identifier.fromNamespaceAndPath("minecraft", "item/" + path), Tag.of(values));
	}

	private static void addBlockTag(RuntimeResourcePack pack, String path, Identifier... values) {
		pack.addTag(Identifier.fromNamespaceAndPath("minecraft", "block/" + path), Tag.of(values));
	}

	private static void addStoneRecipes(RuntimeResourcePack pack, int idx) {
		addShapedRecipe(pack, "material_stone_wall_" + idx,
				List.of("###", "###"),
				Map.of("#", componentIngredient("material_stone", idx)),
				componentResult("material_stone_wall", idx, 6));
		addShapedRecipe(pack, "material_stone_bricks_from_stone_" + idx,
				List.of("##", "##"),
				Map.of("#", componentIngredient("material_stone", idx)),
				componentResult("material_stone_bricks", idx, 4));
		addShapedRecipe(pack, "material_stone_stairs_" + idx,
				List.of("#  ", "## ", "###"),
				Map.of("#", componentIngredient("material_stone_bricks", idx)),
				componentResult("material_stone_stairs", idx, 4));
		addShapedRecipe(pack, "material_stone_slab_" + idx,
				List.of("###"),
				Map.of("#", componentIngredient("material_stone_bricks", idx)),
				componentResult("material_stone_slab", idx, 6));
		addShapedRecipe(pack, "material_stone_brick_wall_" + idx,
				List.of("###", "###"),
				Map.of("#", componentIngredient("material_stone_bricks", idx)),
				componentResult("material_stone_brick_wall", idx, 6));
		addShapedRecipe(pack, "material_polished_stone_from_stone_" + idx,
				List.of("##", "##"),
				Map.of("#", componentIngredient("material_stone", idx)),
				componentResult("material_polished_stone", idx, 4));
		addShapedRecipe(pack, "material_polished_stone_stairs_" + idx,
				List.of("#  ", "## ", "###"),
				Map.of("#", componentIngredient("material_polished_stone", idx)),
				componentResult("material_polished_stone_stairs", idx, 4));
		addShapedRecipe(pack, "material_polished_stone_slab_" + idx,
				List.of("###"),
				Map.of("#", componentIngredient("material_polished_stone", idx)),
				componentResult("material_polished_stone_slab", idx, 6));
		addShapedRecipe(pack, "material_polished_stone_wall_" + idx,
				List.of("###", "###"),
				Map.of("#", componentIngredient("material_polished_stone", idx)),
				componentResult("material_polished_stone_wall", idx, 6));
		addShapedRecipe(pack, "material_chiseled_stone_from_slabs_" + idx,
				List.of("#", "#"),
				Map.of("#", componentIngredient("material_stone_slab", idx)),
				componentResult("material_chiseled_stone", idx, 1));
		addShapedRecipe(pack, "material_stone_tiles_from_polished_" + idx,
				List.of("##", "##"),
				Map.of("#", componentIngredient("material_polished_stone", idx)),
				componentResult("material_stone_tiles", idx, 4));
	}

	private static void addWoodRecipes(RuntimeResourcePack pack, int idx) {
		for (String input : List.of("material_log", "material_stripped_log", "material_wood", "material_stripped_wood")) {
			addShapelessRecipe(pack, "material_planks_from_" + input + "_" + idx,
					List.of(componentIngredient(input, idx)),
					componentResult("material_planks", idx, 4));
		}

		addShapedRecipe(pack, "material_wood_" + idx,
				List.of("##", "##"),
				Map.of("#", componentIngredient("material_log", idx)),
				componentResult("material_wood", idx, 3));
		addShapedRecipe(pack, "material_stripped_wood_" + idx,
				List.of("##", "##"),
				Map.of("#", componentIngredient("material_stripped_log", idx)),
				componentResult("material_stripped_wood", idx, 3));
		addShapedRecipe(pack, "material_stairs_" + idx,
				List.of("#  ", "## ", "###"),
				Map.of("#", componentIngredient("material_planks", idx)),
				componentResult("material_stairs", idx, 4));
		addShapedRecipe(pack, "material_slab_" + idx,
				List.of("###"),
				Map.of("#", componentIngredient("material_planks", idx)),
				componentResult("material_slab", idx, 6));
		addShapedRecipe(pack, "material_fence_" + idx,
				List.of("#S#", "#S#"),
				Map.of("#", componentIngredient("material_planks", idx), "S", itemIngredient("minecraft:stick")),
				componentResult("material_fence", idx, 3));
		addShapedRecipe(pack, "material_fence_gate_" + idx,
				List.of("S#S", "S#S"),
				Map.of("#", componentIngredient("material_planks", idx), "S", itemIngredient("minecraft:stick")),
				componentResult("material_fence_gate", idx, 1));
		addShapedRecipe(pack, "material_door_" + idx,
				List.of("##", "##", "##"),
				Map.of("#", componentIngredient("material_planks", idx)),
				componentResult("material_door", idx, 3));
		addShapedRecipe(pack, "material_trapdoor_" + idx,
				List.of("###", "###"),
				Map.of("#", componentIngredient("material_planks", idx)),
				componentResult("material_trapdoor", idx, 2));
		addShapelessRecipe(pack, "material_button_" + idx,
				List.of(componentIngredient("material_planks", idx)),
				componentResult("material_button", idx, 1));
		addShapedRecipe(pack, "material_pressure_plate_" + idx,
				List.of("##"),
				Map.of("#", componentIngredient("material_planks", idx)),
				componentResult("material_pressure_plate", idx, 1));
	}

	private static Ingredient componentIngredient(String itemId, int idx) {
		return Ingredient.fabricComponents(Identifier.fromNamespaceAndPath(MOD_ID, itemId),
				components -> components.addProperty(MATERIAL_INDEX_COMPONENT_PATH.toString(), idx));
	}

	private static Ingredient itemIngredient(String itemId) {
		return Ingredient.ingredient().item(Identifier.parse(itemId));
	}

	private static Result componentResult(String itemId, int idx, int count) {
		return Result.stackedResult(Identifier.fromNamespaceAndPath(MOD_ID, itemId), count)
				.components(components -> components.addProperty(MATERIAL_INDEX_COMPONENT_PATH.toString(), idx));
	}

	private static void addShapedRecipe(RuntimeResourcePack pack, String id, List<String> pattern,
										Map<String, Ingredient> key, Result result) {
		Keys keys = Keys.keys();
		key.forEach(keys::key);
		pack.addRecipe(Identifier.fromNamespaceAndPath(MOD_ID, id),
				Recipe.shaped(Pattern.pattern(pattern.toArray(String[]::new)), keys, result));
	}

	private static void addShapelessRecipe(RuntimeResourcePack pack, String id, List<Ingredient> ingredients,
										   Result result) {
		pack.addRecipe(Identifier.fromNamespaceAndPath(MOD_ID, id),
				Recipe.shapeless(Ingredients.ingredients().addAll(ingredients), result));
	}
}
