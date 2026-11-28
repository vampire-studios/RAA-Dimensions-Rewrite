package net.vampirestudios.geogenesis_dimensions.material;

import net.minecraft.core.Direction;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.level.Level;
import net.vampirestudios.geogenesis_dimensions.GeogenesisDimensionsConfig;
import net.vampirestudios.geogenesis_dimensions.block.MaterialShape;
import net.vampirestudios.packwright.api.RuntimeResourcePack;
import net.vampirestudios.packwright.assets.blockstates.BlockState;
import net.vampirestudios.packwright.assets.blockstates.BlockstateTemplates;
import net.vampirestudios.packwright.assets.blockstates.SimpleModel;
import net.vampirestudios.packwright.assets.blockstates.Variant;
import net.vampirestudios.packwright.assets.item.ItemModel;
import net.vampirestudios.packwright.assets.item.ItemModelDefinition;
import net.vampirestudios.packwright.assets.item.tints.Tint;
import net.vampirestudios.packwright.assets.lang.Lang;
import net.vampirestudios.packwright.assets.models.Model;
import net.vampirestudios.packwright.data.loot.Condition;
import net.vampirestudios.packwright.data.predicate.BlockPredicate;
import net.vampirestudios.packwright.data.loot.Entry;
import net.vampirestudios.packwright.data.loot.LootFunction;
import net.vampirestudios.packwright.data.loot.LootTable;
import net.vampirestudios.packwright.data.loot.providers.number.ContextIntProvider;
import net.vampirestudios.packwright.data.loot.Pool;
import net.vampirestudios.packwright.data.recipe.Ingredient;
import net.vampirestudios.packwright.data.recipe.Ingredients;
import net.vampirestudios.packwright.data.recipe.Keys;
import net.vampirestudios.packwright.data.recipe.Pattern;
import net.vampirestudios.packwright.data.recipe.Recipe;
import net.vampirestudios.packwright.data.recipe.Result;
import net.vampirestudios.packwright.data.tags.Tag;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Random;

import static net.vampirestudios.geogenesis_dimensions.GeogenesisDimensions.MOD_ID;
import static net.vampirestudios.geogenesis_dimensions.GeogenesisDimensions.modId;

/**
 * Claims material indices for each generated dimension's materials (4-6 stone, 3-5
 * wood, and matching leaves per dimension) with independent cursors per block family,
 * rolls their names/colors/texture variants, and bakes one full set of client assets
 * and data resources <em>per material block id</em>.
 * <p>
 * Ported to RAA-Materials' RRE-based registration rewrite: every material now becomes
 * real registered blocks ({@code <name>}, {@code <name>_planks}, {@code <name>_wall},
 * ...) created at world-load time by
 * {@link net.vampirestudios.geogenesis_dimensions.registry.MaterialRegistryEntries}
 * from the {@link MaterialRoster} this class fills in. Blockstates, item models, loot
 * tables, recipes, tags, and lang entries are therefore emitted per real block id -
 * the old shared-block {@code mat=N} variant accumulation and the
 * {@code material_index} data-component plumbing are gone.
 * <p>
 * Stone and leaves still roll a base-texture <i>variant</i> per material (picking among
 * {@code stone_1..32}/{@code stone_bricks_1..28}/{@code leaves_1..4}), so two materials
 * of the same kind differ in both color and pattern, not just color. Wood keeps the
 * layered log model (wood-grain interior + bark ring, two tint indices) ported from
 * RAA-Materials' {@code geogen_log.json}.
 */
public final class MaterialAllocator {

	private static final int STONE_VARIANT_COUNT = 32;
	private static final int STONE_BRICKS_VARIANT_COUNT = 28;
	private static final int STONE_POLISHED_VARIANT_COUNT = 15;
	private static final int STONE_CHISELED_VARIANT_COUNT = 5;
	private static final int STONE_TILES_VARIANT_COUNT = 8;
	private static final int LEAVES_VARIANT_COUNT = 4;
	private static final int SAPLING_VARIANT_COUNT = 7;

	private static final Identifier PLANKS_TEXTURE = modId("block/material/planks");
	private static final Identifier LOG_SIDE_TEXTURE = modId("block/material/log_side");
	private static final Identifier LOG_TOP_TEXTURE = modId("block/material/log_top");
	private static final Identifier STRIPPED_LOG_SIDE_TEXTURE = modId("block/material/stripped_log_side");
	private static final Identifier STRIPPED_LOG_TOP_TEXTURE = modId("block/material/stripped_log_top");
	private static final Identifier DOOR_BOTTOM_TEXTURE = modId("block/material/door_bottom");
	private static final Identifier DOOR_TOP_TEXTURE = modId("block/material/door_top");
	private static final Identifier DOOR_ITEM_TEXTURE = modId("item/material/door");
	private static final Identifier TRAPDOOR_TEXTURE = modId("block/material/trapdoor");

	private static int stoneCursor;
	private static int woodCursor;
	private static int leavesCursor;
	private static final Map<ResourceKey<Level>, MaterialAssignment> DIMENSION_MATERIALS = new HashMap<>();
	private static final Map<Integer, String> STONE_MODEL_NAMES = new HashMap<>();
	private static final Map<Integer, String> WOOD_MODEL_NAMES = new HashMap<>();
	private static final Map<Integer, String> LEAVES_MODEL_NAMES = new HashMap<>();
	private static final Map<Integer, String> STONE_DISPLAY_NAMES = new HashMap<>();
	private static final Map<Integer, String> WOOD_DISPLAY_NAMES = new HashMap<>();
	private static final Map<Integer, String> LEAVES_DISPLAY_NAMES = new HashMap<>();
	private static final Map<Integer, Integer> PRIMARY_LEAVES_BY_WOOD = new HashMap<>();
	/** Accumulated across every dimension in the world, flushed once via {@link #flushWorldResources}. */
	private static final Map<Identifier, List<Identifier>> TAG_VALUES = new LinkedHashMap<>();

	private MaterialAllocator() {}

	/** Call once at the start of {@code generateForWorldSeed}, before any dimension is built. */
	public static void reset() {
		stoneCursor = 0;
		woodCursor = 0;
		leavesCursor = 0;
		DIMENSION_MATERIALS.clear();
		MaterialNames.reset();
		STONE_MODEL_NAMES.clear();
		WOOD_MODEL_NAMES.clear();
		LEAVES_MODEL_NAMES.clear();
		STONE_DISPLAY_NAMES.clear();
		WOOD_DISPLAY_NAMES.clear();
		LEAVES_DISPLAY_NAMES.clear();
		PRIMARY_LEAVES_BY_WOOD.clear();
		TAG_VALUES.clear();
		MaterialColorTable.clear();
		MaterialRoster.clear();
	}

	/** Claims material indices, rolls their colors/texture variants from {@code r}, and bakes all per-block resources. */
	public static MaterialAssignment allocate(RuntimeResourcePack assetPack, RuntimeResourcePack dataPack, Random r, Lang lang) {
		GeogenesisDimensionsConfig.MaterialSettings config = GeogenesisDimensionsConfig.active().materialSettings();
		int stoneCount = config.rollStoneCount(r);
		int woodCount = config.rollWoodCount(r);
		MaterialColors.DimensionPalette palette = MaterialColors.dimensionPalette(r);

		int[] stone = claimStone(stoneCount);
		int[] wood = claimWood(woodCount);
		int[][] leavesByWood = claimLeavesByWood(r, woodCount);
		int[] leaves = flatten(leavesByWood);

		for (int i = 0; i < stone.length; i++) {
			bakeStone(assetPack, dataPack, lang, r, stone[i], palette, i, stone.length);
		}
		for (int woodOrdinal = 0; woodOrdinal < wood.length; woodOrdinal++) {
			int woodIdx = wood[woodOrdinal];
			int[] woodLeaves = leavesByWood[woodOrdinal];
			bakeWood(assetPack, dataPack, lang, r, woodIdx, palette, woodOrdinal, wood.length, woodLeaves[0]);
			for (int leafOrdinal = 0; leafOrdinal < woodLeaves.length; leafOrdinal++) {
				bakeLeaves(assetPack, dataPack, lang, r, woodIdx, woodLeaves[leafOrdinal], palette, leafOrdinal, woodLeaves.length);
			}
			PRIMARY_LEAVES_BY_WOOD.put(woodIdx, woodLeaves[0]);
			MaterialColorTable.putWoodLeaves(woodIdx, MaterialColorTable.leavesColor(woodLeaves[0]));
			bakeSapling(assetPack, dataPack, lang, r, woodIdx);
		}

		return new MaterialAssignment(stone, wood, leaves, leavesByWood);
	}

	public static void record(ResourceKey<Level> dimension, MaterialAssignment assignment) {
		DIMENSION_MATERIALS.put(dimension, assignment);
	}

	public static MaterialAssignment forDimension(ResourceKey<Level> dimension) {
		return DIMENSION_MATERIALS.get(dimension);
	}

	public static int primaryLeavesForWood(int woodIndex) {
		return PRIMARY_LEAVES_BY_WOOD.getOrDefault(woodIndex, woodIndex);
	}

	/** The registered block id for the given shape of the material at {@code index} (family-local index). */
	public static Identifier shapeBlockId(MaterialShape shape, int index) {
		String name = switch (shape.family()) {
			case STONE -> STONE_MODEL_NAMES.get(index);
			case WOOD -> WOOD_MODEL_NAMES.get(index);
			case LEAVES -> LEAVES_MODEL_NAMES.get(index);
		};
		if (name == null) {
			throw new IllegalStateException("No " + shape.family() + " material allocated for index " + index);
		}
		return shape.blockId(name);
	}

	public static Identifier stoneBlockId(int index) {
		return shapeBlockId(MaterialShape.STONE, index);
	}

	public static Identifier logBlockId(int index) {
		return shapeBlockId(MaterialShape.LOG, index);
	}

	public static Identifier leavesBlockId(int index) {
		return shapeBlockId(MaterialShape.LEAVES, index);
	}

	/** Call once, after every dimension in the world has been generated. */
	public static void flushWorldResources(RuntimeResourcePack dataPack) {
		for (Map.Entry<Identifier, List<Identifier>> entry : TAG_VALUES.entrySet()) {
			dataPack.addTag(entry.getKey(), Tag.of(entry.getValue().toArray(Identifier[]::new)));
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

	private static int[][] claimLeavesByWood(Random random, int woodCount) {
		int[][] out = new int[woodCount][];
		for (int i = 0; i < woodCount; i++) {
			out[i] = claimLeaves(GeogenesisDimensionsConfig.MAX_LEAF_VARIANTS_PER_WOOD);
		}
		return out;
	}

	private static int[] flatten(int[][] groups) {
		List<Integer> values = new ArrayList<>();
		for (int[] group : groups) {
			for (int value : group) {
				values.add(value);
			}
		}
		int[] out = new int[values.size()];
		for (int i = 0; i < values.size(); i++) {
			out[i] = values.get(i);
		}
		return out;
	}

	private static int[] claim(int start, int count) {
		int[] out = new int[count];
		for (int i = 0; i < count; i++) {
			out[i] = start + i;
		}
		return out;
	}

	// ---------------------------------------------------------------------
	// Per-material baking
	// ---------------------------------------------------------------------

	private static void bakeStone(RuntimeResourcePack assetPack, RuntimeResourcePack dataPack, Lang lang, Random r,
	                              int idx, MaterialColors.DimensionPalette palette, int ordinal, int count) {
		int color = MaterialColors.stoneColor(r, palette, ordinal, count);
		MaterialColorTable.putStone(idx, color);
		String name = MaterialNames.claimModelName(r, MaterialNames.Family.STONE, color);
		String display = MaterialNames.displayName(name);
		STONE_MODEL_NAMES.put(idx, name);
		STONE_DISPLAY_NAMES.put(idx, display);

		Identifier stoneTex = stoneTexture(1 + r.nextInt(STONE_VARIANT_COUNT));
		Identifier bricksTex = stoneBricksTexture(1 + r.nextInt(STONE_BRICKS_VARIANT_COUNT));
		Identifier polishedTex = stonePolishedTexture(1 + r.nextInt(STONE_POLISHED_VARIANT_COUNT));
		Identifier chiseledTex = stoneChiseledTexture(1 + r.nextInt(STONE_CHISELED_VARIANT_COUNT));
		Identifier tilesTex = stoneTilesTexture(1 + r.nextInt(STONE_TILES_VARIANT_COUNT));

		bakeCube(assetPack, dataPack, lang, MaterialShape.STONE, name, display, stoneTex, color);
		bakeWall(assetPack, dataPack, lang, MaterialShape.STONE_WALL, name, display, stoneTex, color);
		Identifier bricksModel = bakeCube(assetPack, dataPack, lang, MaterialShape.STONE_BRICKS, name, display, bricksTex, color);
		bakeStairs(assetPack, dataPack, lang, MaterialShape.STONE_STAIRS, name, display, bricksTex, color);
		bakeSlab(assetPack, dataPack, lang, MaterialShape.STONE_SLAB, name, display, bricksTex, color, bricksModel);
		bakeWall(assetPack, dataPack, lang, MaterialShape.STONE_BRICK_WALL, name, display, bricksTex, color);
		Identifier polishedModel = bakeCube(assetPack, dataPack, lang, MaterialShape.POLISHED_STONE, name, display, polishedTex, color);
		bakeStairs(assetPack, dataPack, lang, MaterialShape.POLISHED_STONE_STAIRS, name, display, polishedTex, color);
		bakeSlab(assetPack, dataPack, lang, MaterialShape.POLISHED_STONE_SLAB, name, display, polishedTex, color, polishedModel);
		bakeWall(assetPack, dataPack, lang, MaterialShape.POLISHED_STONE_WALL, name, display, polishedTex, color);
		bakeCube(assetPack, dataPack, lang, MaterialShape.CHISELED_STONE, name, display, chiseledTex, color);
		bakeCube(assetPack, dataPack, lang, MaterialShape.STONE_TILES, name, display, tilesTex, color);

		addStoneRecipes(dataPack, name);
		addStoneTags(name);

		MaterialRoster.add(new MaterialDefinition(
				MaterialDefinition.Family.STONE, idx, name, display, color, 0, -1));
	}

	private static void bakeWood(RuntimeResourcePack assetPack, RuntimeResourcePack dataPack, Lang lang, Random r,
	                             int idx, MaterialColors.DimensionPalette palette, int ordinal, int count, int primaryLeavesIdx) {
		int color = MaterialColors.woodColor(r, palette, ordinal, count);
		int bark = MaterialColors.barkColor(r, palette, ordinal, count);
		MaterialColorTable.putWood(idx, color, bark);
		String name = MaterialNames.claimModelName(r, MaterialNames.Family.WOOD, color);
		String display = MaterialNames.displayName(name);
		WOOD_MODEL_NAMES.put(idx, name);
		WOOD_DISPLAY_NAMES.put(idx, display);

		Identifier planksModel = bakeCube(assetPack, dataPack, lang, MaterialShape.PLANKS, name, display, PLANKS_TEXTURE, color);

		// LOG: wood-grain interior (primary tint) + bark ring overlay on the ends, bark on the sides.
		Identifier logModel = addNamedLayeredLogModel(assetPack, name);
		bakePillarWithModel(assetPack, dataPack, lang, MaterialShape.LOG, name, display, logModel, color, bark);

		Identifier strippedLogModel = addNamedColumnModel(assetPack, MaterialShape.STRIPPED_LOG.shapeId(), name, STRIPPED_LOG_SIDE_TEXTURE, STRIPPED_LOG_TOP_TEXTURE);
		bakePillarWithModel(assetPack, dataPack, lang, MaterialShape.STRIPPED_LOG, name, display, strippedLogModel, color, null);

		// WOOD: all-bark on every face (matches vanilla oak_wood) - no layering.
		Identifier woodModel = addNamedColumnModel(assetPack, MaterialShape.WOOD.shapeId(), name, LOG_SIDE_TEXTURE, LOG_SIDE_TEXTURE);
		bakePillarWithModel(assetPack, dataPack, lang, MaterialShape.WOOD, name, display, woodModel, bark, null);

		Identifier strippedWoodModel = addNamedColumnModel(assetPack, MaterialShape.STRIPPED_WOOD.shapeId(), name, STRIPPED_LOG_SIDE_TEXTURE, STRIPPED_LOG_SIDE_TEXTURE);
		bakePillarWithModel(assetPack, dataPack, lang, MaterialShape.STRIPPED_WOOD, name, display, strippedWoodModel, color, null);

		bakeStairs(assetPack, dataPack, lang, MaterialShape.STAIRS, name, display, PLANKS_TEXTURE, color);
		bakeSlab(assetPack, dataPack, lang, MaterialShape.SLAB, name, display, PLANKS_TEXTURE, color, planksModel);
		bakeFence(assetPack, dataPack, lang, name, display, color);
		bakeFenceGate(assetPack, dataPack, lang, name, display, color);
		bakeDoor(assetPack, dataPack, lang, name, display, color);
		bakeTrapdoor(assetPack, dataPack, lang, name, display, color);
		bakeButton(assetPack, dataPack, lang, name, display, color);
		bakePressurePlate(assetPack, dataPack, lang, name, display, color);
		addWoodRecipes(dataPack, name);
		addWoodTags(name);

		MaterialRoster.add(new MaterialDefinition(
				MaterialDefinition.Family.WOOD, idx, name, display, color, bark, primaryLeavesIdx));
	}

	private static void bakeLeaves(RuntimeResourcePack assetPack, RuntimeResourcePack dataPack, Lang lang, Random r,
	                               int woodIndex, int idx, MaterialColors.DimensionPalette palette, int ordinal, int count) {
		int color = MaterialColors.leavesColor(r, palette, ordinal, count);
		MaterialColorTable.putLeaves(idx, color);
		String woodName = WOOD_MODEL_NAMES.get(woodIndex);
		String base = woodName != null ? woodName : MaterialNames.claimModelName(r, MaterialNames.Family.LEAVES);
		// The material name carries the "leaves" word itself (MaterialShape.LEAVES adds no
		// suffix), giving vanilla-style ids: <wood>_leaves, <wood>_leaves_2, ...
		String name = ordinal == 0 ? base + "_leaves" : base + "_leaves_" + (ordinal + 1);
		String display = MaterialNames.leafDisplayName(
				woodIndex,
				WOOD_DISPLAY_NAMES.getOrDefault(woodIndex, MaterialNames.displayName(base)),
				color,
				ordinal,
				count
		);
		LEAVES_MODEL_NAMES.put(idx, name);
		LEAVES_DISPLAY_NAMES.put(idx, display);

		Identifier leavesTex = leavesTexture(1 + r.nextInt(LEAVES_VARIANT_COUNT));
		Identifier blockId = MaterialShape.LEAVES.blockId(name);
		Identifier modelId = blockModelId(MaterialShape.LEAVES.shapeId(), name);
		assetPack.addModel(tintedCubeAll(leavesTex), modelId);
		assetPack.addBlockState(BlockState.state(BlockState.variant(BlockState.model(modelId))), blockId);
		addTintedItemModel(assetPack, blockId, modelId, color);
		addLang(lang, blockId, MaterialNames.blockDisplayName(MaterialShape.LEAVES, display));

		Identifier saplingId = woodName != null ? MaterialShape.SAPLING.blockId(woodName) : null;
		dataPack.addLootTable(lootTableId(blockId), leavesLoot(blockId, saplingId));
		tagItem("leaves", blockId);
		tagBlock("leaves", blockId);
		tagBlock("mineable/hoe", blockId);

		MaterialRoster.add(new MaterialDefinition(
				MaterialDefinition.Family.LEAVES, idx, name, display, color, 0, woodIndex));
	}

	private static void bakeSapling(RuntimeResourcePack assetPack, RuntimeResourcePack dataPack, Lang lang, Random r, int woodIndex) {
		int baseVariant = 1 + r.nextInt(SAPLING_VARIANT_COUNT);
		String name = WOOD_MODEL_NAMES.get(woodIndex);
		String display = WOOD_DISPLAY_NAMES.getOrDefault(woodIndex, MaterialNames.displayName(name));

		Identifier blockId = MaterialShape.SAPLING.blockId(name);
		Identifier blockModelId = blockModelId(MaterialShape.SAPLING.shapeId(), name);
		Identifier itemModelId = modId("item/" + MaterialShape.SAPLING.shapeId() + "/" + name);
		Identifier baseTexture = saplingBaseTexture(baseVariant);
		Identifier leavesTexture = saplingLeavesTexture(baseVariant);

		assetPack.addModel(Model.model(MOD_ID + ":block/raa_cross_overlay")
				.textures(Model.textures()
						.var("base", texturePath(baseTexture))
						.var("overlay", texturePath(leavesTexture))), blockModelId);
		assetPack.addModel(Model.model("minecraft:item/generated")
				.textures(Model.textures()
						.var("layer0", texturePath(baseTexture))
						.var("layer1", texturePath(leavesTexture))), itemModelId);

		assetPack.addBlockState(BlockState.state(BlockState.variant(BlockState.model(blockModelId))), blockId);
		addDualTintedItemModel(assetPack, blockId, itemModelId,
				MaterialColorTable.woodColor(woodIndex), MaterialColorTable.woodLeavesColor(woodIndex));
		addLang(lang, blockId, MaterialNames.blockDisplayName(MaterialShape.SAPLING, display));

		dataPack.addLootTable(lootTableId(blockId), LootTable.droppingSurvivesExplosion(blockId));
		tagItem("saplings", blockId);
		tagBlock("saplings", blockId);
	}

	// ---------------------------------------------------------------------
	// Shape baking helpers (models + blockstate + item model + loot + lang)
	// ---------------------------------------------------------------------

	/** Bakes a tinted cube-all shape: model, single-variant blockstate, tinted item model, simple loot, lang. */
	private static Identifier bakeCube(RuntimeResourcePack assetPack, RuntimeResourcePack dataPack, Lang lang,
	                                   MaterialShape shape, String name, String display, Identifier texture, int color) {
		Identifier blockId = shape.blockId(name);
		Identifier modelId = blockModelId(shape.shapeId(), name);
		assetPack.addModel(tintedCubeAll(texture), modelId);
		assetPack.addBlockState(BlockState.state(BlockState.variant(BlockState.model(modelId))), blockId);
		addTintedItemModel(assetPack, blockId, modelId, color);
		addLang(lang, blockId, MaterialNames.blockDisplayName(shape, display));
		dataPack.addLootTable(lootTableId(blockId), LootTable.droppingSurvivesExplosion(blockId));
		return modelId;
	}

	/** Blockstate/item/loot/lang for a pillar shape whose model was already added; dual tint when {@code barkColor} != null. */
	private static void bakePillarWithModel(RuntimeResourcePack assetPack, RuntimeResourcePack dataPack, Lang lang,
	                                        MaterialShape shape, String name, String display, Identifier modelId,
	                                        int color, Integer barkColor) {
		Identifier blockId = shape.blockId(name);
		Variant variant = BlockState.variant();
		variant.put(Map.of("axis", "y"), BlockState.model(modelId));
		variant.put(Map.of("axis", "x"), BlockState.model(modelId).x(90).y(90));
		variant.put(Map.of("axis", "z"), BlockState.model(modelId).x(90));
		assetPack.addBlockState(BlockState.state(variant), blockId);
		if (barkColor != null) {
			addDualTintedItemModel(assetPack, blockId, modelId, color, barkColor);
		} else {
			addTintedItemModel(assetPack, blockId, modelId, color);
		}
		addLang(lang, blockId, MaterialNames.blockDisplayName(shape, display));
		dataPack.addLootTable(lootTableId(blockId), LootTable.droppingSurvivesExplosion(blockId));
	}

	private static void bakeStairs(RuntimeResourcePack assetPack, RuntimeResourcePack dataPack, Lang lang,
	                               MaterialShape shape, String name, String display, Identifier texture, int color) {
		Identifier blockId = shape.blockId(name);
		Identifier normal = blockModelId(shape.shapeId(), name);
		Identifier inner = blockModelId(shape.shapeId(), name, "_inner");
		Identifier outer = blockModelId(shape.shapeId(), name, "_outer");
		addStairModels(assetPack, normal, inner, outer, texture);
		Variant variant = BlockState.variant();
		addStairVariants(variant, normal, inner, outer);
		assetPack.addBlockState(BlockState.state(variant), blockId);
		addTintedItemModel(assetPack, blockId, normal, color);
		addLang(lang, blockId, MaterialNames.blockDisplayName(shape, display));
		dataPack.addLootTable(lootTableId(blockId), LootTable.droppingSurvivesExplosion(blockId));
	}

	private static void bakeSlab(RuntimeResourcePack assetPack, RuntimeResourcePack dataPack, Lang lang,
	                             MaterialShape shape, String name, String display, Identifier texture, int color, Identifier fullModel) {
		Identifier blockId = shape.blockId(name);
		Identifier bottom = blockModelId(shape.shapeId(), name);
		Identifier top = blockModelId(shape.shapeId(), name, "_top");
		addSlabModels(assetPack, bottom, top, texture);
		Variant variant = BlockState.variant();
		BlockstateTemplates.addSlab(variant, Map.of(),
				BlockState.model(bottom), BlockState.model(top), BlockState.model(fullModel));
		assetPack.addBlockState(BlockState.state(variant), blockId);
		addTintedItemModel(assetPack, blockId, bottom, color);
		addLang(lang, blockId, MaterialNames.blockDisplayName(shape, display));
		dataPack.addLootTable(lootTableId(blockId), slabLoot(blockId));
	}

	private static void bakeWall(RuntimeResourcePack assetPack, RuntimeResourcePack dataPack, Lang lang,
	                             MaterialShape shape, String name, String display, Identifier texture, int color) {
		Identifier blockId = shape.blockId(name);
		Identifier post = blockModelId(shape.shapeId(), name, "_post");
		Identifier side = blockModelId(shape.shapeId(), name, "_side");
		Identifier sideTall = blockModelId(shape.shapeId(), name, "_side_tall");
		Identifier inventory = blockModelId(shape.shapeId(), name, "_inventory");
		addWallModels(assetPack, post, side, sideTall, inventory, texture);
		BlockState state = BlockState.state();
		addWallParts(state, post, side, sideTall);
		assetPack.addBlockState(state, blockId);
		addTintedItemModel(assetPack, blockId, inventory, color);
		addLang(lang, blockId, MaterialNames.blockDisplayName(shape, display));
		dataPack.addLootTable(lootTableId(blockId), LootTable.droppingSurvivesExplosion(blockId));
	}

	private static void bakeFence(RuntimeResourcePack assetPack, RuntimeResourcePack dataPack, Lang lang,
	                              String name, String display, int color) {
		MaterialShape shape = MaterialShape.FENCE;
		Identifier blockId = shape.blockId(name);
		Identifier post = blockModelId(shape.shapeId(), name, "_post");
		Identifier side = blockModelId(shape.shapeId(), name, "_side");
		Identifier inventory = blockModelId(shape.shapeId(), name, "_inventory");
		addFenceModels(assetPack, post, side, inventory, PLANKS_TEXTURE);
		BlockState state = BlockState.state();
		addFenceParts(state, post, side);
		assetPack.addBlockState(state, blockId);
		addTintedItemModel(assetPack, blockId, inventory, color);
		addLang(lang, blockId, MaterialNames.blockDisplayName(shape, display));
		dataPack.addLootTable(lootTableId(blockId), LootTable.droppingSurvivesExplosion(blockId));
	}

	private static void bakeFenceGate(RuntimeResourcePack assetPack, RuntimeResourcePack dataPack, Lang lang,
	                                  String name, String display, int color) {
		MaterialShape shape = MaterialShape.FENCE_GATE;
		Identifier blockId = shape.blockId(name);
		Identifier gate = blockModelId(shape.shapeId(), name);
		Identifier gateOpen = blockModelId(shape.shapeId(), name, "_open");
		Identifier gateWall = blockModelId(shape.shapeId(), name, "_wall");
		Identifier gateWallOpen = blockModelId(shape.shapeId(), name, "_wall_open");
		addFenceGateModels(assetPack, gate, gateOpen, gateWall, gateWallOpen, PLANKS_TEXTURE);
		Variant variant = BlockState.variant();
		addFenceGateVariants(variant, gate, gateOpen, gateWall, gateWallOpen);
		assetPack.addBlockState(BlockState.state(variant), blockId);
		addTintedItemModel(assetPack, blockId, gate, color);
		addLang(lang, blockId, MaterialNames.blockDisplayName(shape, display));
		dataPack.addLootTable(lootTableId(blockId), LootTable.droppingSurvivesExplosion(blockId));
	}

	private static void bakeDoor(RuntimeResourcePack assetPack, RuntimeResourcePack dataPack, Lang lang,
	                             String name, String display, int color) {
		MaterialShape shape = MaterialShape.DOOR;
		Identifier blockId = shape.blockId(name);
		Identifier bottomLeft = blockModelId(shape.shapeId(), name, "_bottom_left");
		Identifier bottomLeftOpen = blockModelId(shape.shapeId(), name, "_bottom_left_open");
		Identifier bottomRight = blockModelId(shape.shapeId(), name, "_bottom_right");
		Identifier bottomRightOpen = blockModelId(shape.shapeId(), name, "_bottom_right_open");
		Identifier topLeft = blockModelId(shape.shapeId(), name, "_top_left");
		Identifier topLeftOpen = blockModelId(shape.shapeId(), name, "_top_left_open");
		Identifier topRight = blockModelId(shape.shapeId(), name, "_top_right");
		Identifier topRightOpen = blockModelId(shape.shapeId(), name, "_top_right_open");
		addDoorModels(assetPack, bottomLeft, bottomLeftOpen, bottomRight, bottomRightOpen,
				topLeft, topLeftOpen, topRight, topRightOpen, DOOR_BOTTOM_TEXTURE, DOOR_TOP_TEXTURE);
		Variant variant = BlockState.variant();
		addDoorVariants(variant, bottomLeft, bottomLeftOpen, bottomRight, bottomRightOpen,
				topLeft, topLeftOpen, topRight, topRightOpen);
		assetPack.addBlockState(BlockState.state(variant), blockId);

		Identifier itemModel = modId("item/" + MaterialShape.DOOR.shapeId() + "/" + name);
		assetPack.addModel(Model.model("minecraft:item/generated")
				.textures(Model.textures().var("layer0", itemTexturePath(DOOR_ITEM_TEXTURE))), itemModel);
		addTintedItemModel(assetPack, blockId, itemModel, color);
		addLang(lang, blockId, MaterialNames.blockDisplayName(shape, display));
		dataPack.addLootTable(lootTableId(blockId), doorLoot(blockId));
	}

	private static void bakeTrapdoor(RuntimeResourcePack assetPack, RuntimeResourcePack dataPack, Lang lang,
	                                 String name, String display, int color) {
		MaterialShape shape = MaterialShape.TRAPDOOR;
		Identifier blockId = shape.blockId(name);
		Identifier bottom = blockModelId(shape.shapeId(), name, "_bottom");
		Identifier top = blockModelId(shape.shapeId(), name, "_top");
		Identifier open = blockModelId(shape.shapeId(), name, "_open");
		addTrapdoorModels(assetPack, bottom, top, open, TRAPDOOR_TEXTURE);
		Variant variant = BlockState.variant();
		addTrapdoorVariants(variant, bottom, top, open);
		assetPack.addBlockState(BlockState.state(variant), blockId);
		addTintedItemModel(assetPack, blockId, bottom, color);
		addLang(lang, blockId, MaterialNames.blockDisplayName(shape, display));
		dataPack.addLootTable(lootTableId(blockId), LootTable.droppingSurvivesExplosion(blockId));
	}

	private static void bakeButton(RuntimeResourcePack assetPack, RuntimeResourcePack dataPack, Lang lang,
	                               String name, String display, int color) {
		MaterialShape shape = MaterialShape.BUTTON;
		Identifier blockId = shape.blockId(name);
		Identifier button = blockModelId(shape.shapeId(), name);
		Identifier pressed = blockModelId(shape.shapeId(), name, "_pressed");
		Identifier inventory = blockModelId(shape.shapeId(), name, "_inventory");
		addButtonModels(assetPack, button, pressed, inventory, PLANKS_TEXTURE);
		Variant variant = BlockState.variant();
		addButtonVariants(variant, button, pressed);
		assetPack.addBlockState(BlockState.state(variant), blockId);
		addTintedItemModel(assetPack, blockId, inventory, color);
		addLang(lang, blockId, MaterialNames.blockDisplayName(shape, display));
		dataPack.addLootTable(lootTableId(blockId), LootTable.droppingSurvivesExplosion(blockId));
	}

	private static void bakePressurePlate(RuntimeResourcePack assetPack, RuntimeResourcePack dataPack, Lang lang,
	                                      String name, String display, int color) {
		MaterialShape shape = MaterialShape.PRESSURE_PLATE;
		Identifier blockId = shape.blockId(name);
		Identifier up = blockModelId(shape.shapeId(), name);
		Identifier down = blockModelId(shape.shapeId(), name, "_down");
		addPressurePlateModels(assetPack, up, down, PLANKS_TEXTURE);
		Variant variant = BlockState.variant();
		addPressurePlateVariants(variant, up, down);
		assetPack.addBlockState(BlockState.state(variant), blockId);
		addTintedItemModel(assetPack, blockId, up, color);
		addLang(lang, blockId, MaterialNames.blockDisplayName(shape, display));
		dataPack.addLootTable(lootTableId(blockId), LootTable.droppingSurvivesExplosion(blockId));
	}

	// ---------------------------------------------------------------------
	// Item models, lang, loot
	// ---------------------------------------------------------------------

	private static void addTintedItemModel(RuntimeResourcePack pack, Identifier itemId, Identifier model, int color) {
		pack.addItemModelInfo(new ItemModelDefinition(
				ItemModel.model(model).tint(Tint.constant(color | 0xFF000000))), itemId);
	}

	/** Two ordered tints (primary then bark), matching {@code layeredLogModel}'s tintIndex 0/1. */
	private static void addDualTintedItemModel(RuntimeResourcePack pack, Identifier itemId, Identifier model, int primaryColor, int barkColor) {
		ItemModel itemModel = ItemModel.model(model);
		itemModel.tint(Tint.constant(primaryColor | 0xFF000000));
		itemModel.tint(Tint.constant(barkColor | 0xFF000000));
		pack.addItemModelInfo(new ItemModelDefinition(itemModel), itemId);
	}

	private static void addLang(Lang lang, Identifier blockId, String displayName) {
		lang.block(blockId, displayName);
		lang.item(blockId, displayName);
	}

	private static Identifier lootTableId(Identifier blockId) {
		return modId("blocks/" + blockId.getPath());
	}

	private static LootTable slabLoot(Identifier blockId) {
		return LootTable.block().pool(Pool.of().rolls(1)
				.entry(Entry.item(blockId)
						.function(LootFunction.setCount(ContextIntProvider.constant(2))
								.condition(Condition.matchBlock(BlockPredicate.of().blocks(blockId).state("type", "double"))))
						.condition(Condition.survivesExplosion())));
	}

	private static LootTable doorLoot(Identifier blockId) {
		// Entry.condition replaces the previous condition, so several must be AND-ed
		return LootTable.block().pool(Pool.of().rolls(1)
				.entry(Entry.item(blockId)
						.condition(Condition.allOf(
								Condition.matchBlock(BlockPredicate.of().blocks(blockId).state("half", "lower")),
								Condition.survivesExplosion()))));
	}

	private static LootTable leavesLoot(Identifier blockId, Identifier saplingId) {
		// bare strings reference the vanilla predicate files, like vanilla leaves tables do
		Condition canDropLeaves = Condition.anyOf("minecraft:tool/can_shear", "minecraft:tool/can_silk_touch");
		Condition cannotDropLeaves = Condition.invert(canDropLeaves);
		Entry selfEntry = Entry.item(blockId).condition(canDropLeaves);
		Entry saplingEntry = saplingId == null
				? null
				: Entry.item(saplingId)
				  .condition(Condition.allOf(
						  Condition.survivesExplosion(),
						  Condition.tableBonus(Identifier.withDefaultNamespace("fortune"),
								  0.05F, 0.0625F, 0.083333336F, 0.1F)));
		return LootTable.block()
				.pool(Pool.of().rolls(1)
						.entry(saplingEntry == null ? selfEntry : Entry.alternatives(selfEntry, saplingEntry)))
				.pool(Pool.of().rolls(1)
						.condition(cannotDropLeaves)
						.entry(Entry.item(Identifier.withDefaultNamespace("stick"))
								.condition(Condition.tableBonus(Identifier.withDefaultNamespace("fortune"),
										0.02F, 0.022222223F, 0.025F, 0.033333335F, 0.1F))
								.function(LootFunction.sequence(
										LootFunction.setCount(ContextIntProvider.uniform(1, 2)),
										LootFunction.explosionDecay()))))
				.randomSequence(lootTableId(blockId));
	}

	// ---------------------------------------------------------------------
	// Shared shape model builders (unchanged from the mat-property era)
	// ---------------------------------------------------------------------

	private static Identifier blockModelId(String shapeId, String materialName) {
		return blockModelId(shapeId, materialName, "");
	}

	private static Identifier blockModelId(String shapeId, String materialName, String suffix) {
		return modId("block/" + shapeId + "_" + materialName + suffix);
	}

	private static Identifier addNamedColumnModel(RuntimeResourcePack pack, String shapeId, String materialName, Identifier side, Identifier top) {
		Identifier modelId = blockModelId(shapeId, materialName);
		pack.addModel(tintedCubeColumn(side, top), modelId);
		return modelId;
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

	// ---------------------------------------------------------------------
	// Blockstate variant tables (same geometry as before, minus the mat key)
	// ---------------------------------------------------------------------

	private static void addButtonVariants(Variant variant, Identifier button, Identifier pressed) {
		for (String powered : List.of("false", "true")) {
			Identifier model = Boolean.parseBoolean(powered) ? pressed : button;

			variant.put(Map.of("face", "floor", "facing", "north", "powered", powered), BlockState.model(model).uvlock().y(0));
			variant.put(Map.of("face", "floor", "facing", "east", "powered", powered), BlockState.model(model).uvlock().y(90));
			variant.put(Map.of("face", "floor", "facing", "south", "powered", powered), BlockState.model(model).uvlock().y(180));
			variant.put(Map.of("face", "floor", "facing", "west", "powered", powered), BlockState.model(model).uvlock().y(270));

			variant.put(Map.of("face", "wall", "facing", "north", "powered", powered), BlockState.model(model).uvlock().x(90).y(0));
			variant.put(Map.of("face", "wall", "facing", "east", "powered", powered), BlockState.model(model).uvlock().x(90).y(90));
			variant.put(Map.of("face", "wall", "facing", "south", "powered", powered), BlockState.model(model).uvlock().x(90).y(180));
			variant.put(Map.of("face", "wall", "facing", "west", "powered", powered), BlockState.model(model).uvlock().x(90).y(270));

			variant.put(Map.of("face", "ceiling", "facing", "north", "powered", powered), BlockState.model(model).uvlock().x(180).y(180));
			variant.put(Map.of("face", "ceiling", "facing", "east", "powered", powered), BlockState.model(model).uvlock().x(180).y(270));
			variant.put(Map.of("face", "ceiling", "facing", "south", "powered", powered), BlockState.model(model).uvlock().x(180).y(0));
			variant.put(Map.of("face", "ceiling", "facing", "west", "powered", powered), BlockState.model(model).uvlock().x(180).y(90));
		}
	}

	private static void addPressurePlateVariants(Variant variant, Identifier up, Identifier down) {
		variant.put(Map.of("powered", "false"), BlockState.model(up));
		variant.put(Map.of("powered", "true"), BlockState.model(down));
	}

	private static void addStairVariants(Variant variant, Identifier normal, Identifier inner, Identifier outer) {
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
				variant.put(Map.of("facing", state.facing(), "half", state.half(), "shape", state.shape()), model);
			}
		}
	}

	private static void addFenceParts(BlockState state, Identifier post, Identifier side) {
		state.add(BlockState.multipart(BlockState.model(post)));
		state.add(BlockState.multipart(BlockState.model(side).uvlock()).when(Map.of("north", "true")));
		state.add(BlockState.multipart(BlockState.model(side).uvlock().y(90)).when(Map.of("east", "true")));
		state.add(BlockState.multipart(BlockState.model(side).uvlock().y(180)).when(Map.of("south", "true")));
		state.add(BlockState.multipart(BlockState.model(side).uvlock().y(270)).when(Map.of("west", "true")));
	}

	private static void addWallParts(BlockState state, Identifier post, Identifier side, Identifier sideTall) {
		state.add(BlockState.multipart(BlockState.model(post)).when(Map.of("up", "true")));
		state.add(BlockState.multipart(BlockState.model(side).uvlock()).when(Map.of("north", "low")));
		state.add(BlockState.multipart(BlockState.model(side).uvlock().y(90)).when(Map.of("east", "low")));
		state.add(BlockState.multipart(BlockState.model(side).uvlock().y(180)).when(Map.of("south", "low")));
		state.add(BlockState.multipart(BlockState.model(side).uvlock().y(270)).when(Map.of("west", "low")));
		state.add(BlockState.multipart(BlockState.model(sideTall).uvlock()).when(Map.of("north", "tall")));
		state.add(BlockState.multipart(BlockState.model(sideTall).uvlock().y(90)).when(Map.of("east", "tall")));
		state.add(BlockState.multipart(BlockState.model(sideTall).uvlock().y(180)).when(Map.of("south", "tall")));
		state.add(BlockState.multipart(BlockState.model(sideTall).uvlock().y(270)).when(Map.of("west", "tall")));
	}

	private static int facingToY(String facing) {
		return switch (facing) {
			case "west" -> 90;
			case "north" -> 180;
			case "east" -> 270;
			default -> 0;
		};
	}

	private static void addFenceGateVariants(Variant variant, Identifier gate, Identifier gateOpen, Identifier gateWall, Identifier gateWallOpen) {
		for (String facing : List.of("south", "west", "north", "east")) {
			int y = facingToY(facing);
			putFenceGate(variant, facing, false, false, BlockState.model(gate).uvlock().y(y));
			putFenceGate(variant, facing, false, true, BlockState.model(gateOpen).uvlock().y(y));
			putFenceGate(variant, facing, true, false, BlockState.model(gateWall).uvlock().y(y));
			putFenceGate(variant, facing, true, true, BlockState.model(gateWallOpen).uvlock().y(y));
		}
	}

	private static void putFenceGate(Variant variant, String facing, boolean inWall, boolean open, SimpleModel model) {
		variant.put(Map.of("facing", facing, "in_wall", Boolean.toString(inWall), "open", Boolean.toString(open)), model);
	}

	private static void addTrapdoorVariants(Variant variant, Identifier bottom, Identifier top, Identifier openModel) {
		for (String facing : List.of("north", "east", "south", "west")) {
			int y = facingToY(facing);
			variant.put(Map.of("facing", facing, "half", "bottom", "open", "false"), BlockState.model(bottom));
			variant.put(Map.of("facing", facing, "half", "top", "open", "false"), BlockState.model(top));
			variant.put(Map.of("facing", facing, "half", "bottom", "open", "true"), BlockState.model(openModel).y(y));
			variant.put(Map.of("facing", facing, "half", "top", "open", "true"), BlockState.model(openModel).y(y));
		}
	}

	private static void addDoorVariants(Variant variant,
	                                    Identifier bottomLeft, Identifier bottomLeftOpen, Identifier bottomRight, Identifier bottomRightOpen,
	                                    Identifier topLeft, Identifier topLeftOpen, Identifier topRight, Identifier topRightOpen) {
		putDoorFacing(variant, "east", 0, 90, 0, 270, bottomLeft, bottomLeftOpen, bottomRight, bottomRightOpen, topLeft, topLeftOpen, topRight, topRightOpen);
		putDoorFacing(variant, "south", 90, 180, 90, 0, bottomLeft, bottomLeftOpen, bottomRight, bottomRightOpen, topLeft, topLeftOpen, topRight, topRightOpen);
		putDoorFacing(variant, "west", 180, 270, 180, 90, bottomLeft, bottomLeftOpen, bottomRight, bottomRightOpen, topLeft, topLeftOpen, topRight, topRightOpen);
		putDoorFacing(variant, "north", 270, 0, 270, 180, bottomLeft, bottomLeftOpen, bottomRight, bottomRightOpen, topLeft, topLeftOpen, topRight, topRightOpen);
	}

	private static void putDoorFacing(Variant variant, String facing,
	                                  int closedY, int leftOpenY, int rightClosedY, int rightOpenY,
	                                  Identifier bottomLeft, Identifier bottomLeftOpen, Identifier bottomRight, Identifier bottomRightOpen,
	                                  Identifier topLeft, Identifier topLeftOpen, Identifier topRight, Identifier topRightOpen) {
		putDoor(variant, facing, "lower", "left", "false", BlockState.model(bottomLeft).y(closedY));
		putDoor(variant, facing, "lower", "left", "true", BlockState.model(bottomLeftOpen).y(leftOpenY));
		putDoor(variant, facing, "lower", "right", "false", BlockState.model(bottomRight).y(rightClosedY));
		putDoor(variant, facing, "lower", "right", "true", BlockState.model(bottomRightOpen).y(rightOpenY));
		putDoor(variant, facing, "upper", "left", "false", BlockState.model(topLeft).y(closedY));
		putDoor(variant, facing, "upper", "left", "true", BlockState.model(topLeftOpen).y(leftOpenY));
		putDoor(variant, facing, "upper", "right", "false", BlockState.model(topRight).y(rightClosedY));
		putDoor(variant, facing, "upper", "right", "true", BlockState.model(topRightOpen).y(rightOpenY));
	}

	private static void putDoor(Variant variant, String facing, String half, String hinge, String open, SimpleModel model) {
		variant.put(Map.of("facing", facing, "half", half, "hinge", hinge, "open", open), model);
	}

	// ---------------------------------------------------------------------
	// Textures / shared models
	// ---------------------------------------------------------------------

	private static Identifier stoneTexture(int variant) {
		return modId("block/material/stone_" + variant);
	}

	private static Identifier stoneBricksTexture(int variant) {
		return modId("block/material/stone_bricks_" + variant);
	}

	private static Identifier stonePolishedTexture(int variant) {
		return modId("block/material/stone_polished_" + variant);
	}

	private static Identifier stoneChiseledTexture(int variant) {
		return modId("block/material/stone_chiseled_" + variant);
	}

	private static Identifier stoneTilesTexture(int variant) {
		return modId("block/material/stone_tiles_" + variant);
	}

	private static Identifier leavesTexture(int variant) {
		return modId("block/material/leaves_" + variant);
	}

	private static Identifier saplingBaseTexture(int variant) {
		return modId("block/material/sapling_" + variant + "_base");
	}

	private static Identifier saplingLeavesTexture(int variant) {
		return modId("block/material/sapling_" + variant + "_leaves");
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
		Identifier modelId = blockModelId(MaterialShape.LOG.shapeId(), materialName);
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

	// ---------------------------------------------------------------------
	// Tags (accumulated per material, flushed once per world)
	// ---------------------------------------------------------------------

	private static void addStoneTags(String name) {
		Identifier stone = MaterialShape.STONE.blockId(name);
		Identifier stoneWall = MaterialShape.STONE_WALL.blockId(name);
		Identifier stoneBricks = MaterialShape.STONE_BRICKS.blockId(name);
		Identifier stoneStairs = MaterialShape.STONE_STAIRS.blockId(name);
		Identifier stoneSlab = MaterialShape.STONE_SLAB.blockId(name);
		Identifier stoneBrickWall = MaterialShape.STONE_BRICK_WALL.blockId(name);
		Identifier polished = MaterialShape.POLISHED_STONE.blockId(name);
		Identifier polishedStairs = MaterialShape.POLISHED_STONE_STAIRS.blockId(name);
		Identifier polishedSlab = MaterialShape.POLISHED_STONE_SLAB.blockId(name);
		Identifier polishedWall = MaterialShape.POLISHED_STONE_WALL.blockId(name);
		Identifier chiseled = MaterialShape.CHISELED_STONE.blockId(name);
		Identifier tiles = MaterialShape.STONE_TILES.blockId(name);

		tagItem("walls", stoneWall, stoneBrickWall, polishedWall);
		tagItem("stairs", stoneStairs, polishedStairs);
		tagItem("slabs", stoneSlab, polishedSlab);
		tagItem("stone_tool_materials", stone);
		tagItem("stone_crafting_materials", stone);

		tagBlock("walls", stoneWall, stoneBrickWall, polishedWall);
		tagBlock("stairs", stoneStairs, polishedStairs);
		tagBlock("slabs", stoneSlab, polishedSlab);
		// Vanilla ores, moss, dripstone, sculk and geodes only generate in stone with these tags.
		tagBlock("stone_ore_replaceables", stone);
		tagBlock("base_stone_overworld", stone);
		tagBlock("mineable/pickaxe", stone, stoneWall, stoneBricks, stoneStairs, stoneSlab,
				stoneBrickWall, polished, polishedStairs, polishedSlab, polishedWall, chiseled, tiles);
		tagBlock("needs_stone_tool", stone, stoneWall, stoneBricks, stoneStairs, stoneSlab,
				stoneBrickWall, polished, polishedStairs, polishedSlab, polishedWall, chiseled, tiles);
	}

	private static void addWoodTags(String name) {
		Identifier log = MaterialShape.LOG.blockId(name);
		Identifier strippedLog = MaterialShape.STRIPPED_LOG.blockId(name);
		Identifier wood = MaterialShape.WOOD.blockId(name);
		Identifier strippedWood = MaterialShape.STRIPPED_WOOD.blockId(name);
		Identifier planks = MaterialShape.PLANKS.blockId(name);
		Identifier stairs = MaterialShape.STAIRS.blockId(name);
		Identifier slab = MaterialShape.SLAB.blockId(name);
		Identifier fence = MaterialShape.FENCE.blockId(name);
		Identifier gate = MaterialShape.FENCE_GATE.blockId(name);
		Identifier door = MaterialShape.DOOR.blockId(name);
		Identifier trapdoor = MaterialShape.TRAPDOOR.blockId(name);
		Identifier button = MaterialShape.BUTTON.blockId(name);
		Identifier pressurePlate = MaterialShape.PRESSURE_PLATE.blockId(name);

		tagItem("planks", planks);
		tagItem("logs", log, strippedLog, wood, strippedWood);
		tagItem("logs_that_burn", log, strippedLog, wood, strippedWood);
		tagItem("wooden_stairs", stairs);
		tagItem("wooden_slabs", slab);
		tagItem("wooden_fences", fence);
		tagItem("fence_gates", gate);
		tagItem("wooden_doors", door);
		tagItem("wooden_trapdoors", trapdoor);
		tagItem("wooden_buttons", button);
		tagItem("wooden_pressure_plates", pressurePlate);

		tagBlock("planks", planks);
		tagBlock("logs", log, strippedLog, wood, strippedWood);
		tagBlock("logs_that_burn", log, strippedLog, wood, strippedWood);
		tagBlock("prevents_nearby_leaf_decay", log, strippedLog, wood, strippedWood);
		tagBlock("dolphin_jump", log, strippedLog, wood, strippedWood);
		tagBlock("causes_suffocation", log, strippedLog, wood, strippedWood);
		tagBlock("blocks_motion_in_heightmap", log, strippedLog, wood, strippedWood);
		tagBlock("parrots_spawnable_on", log, strippedLog, wood, strippedWood);
		tagBlock("lava_pool_stone_cannot_replace", log, strippedLog, wood, strippedWood);
		tagBlock("replaceable_by_trees", log, strippedLog, wood, strippedWood);
		tagBlock("blocks_motion_no_leaves", log, strippedLog, wood, strippedWood);
		tagBlock("blocks_motion_in_heightmap_no_leaves", log, strippedLog, wood, strippedWood);
		tagBlock("entities_can_teleport_to", log, strippedLog, wood, strippedWood);
		tagBlock("blocks_motion", log, strippedLog, wood, strippedWood);
		tagBlock("blocks_fluid_flow", log, strippedLog, wood, strippedWood);
		tagBlock("blocks_lava_fire_spread", log, strippedLog, wood, strippedWood);
		tagBlock("completes_find_tree_tutorial", log, strippedLog, wood, strippedWood);
		tagBlock("snaps_goat_horn", log, strippedLog, wood, strippedWood);
		tagBlock("ice_melts_when_destroyed_above", log, strippedLog, wood, strippedWood);
		tagCommonBlock("natural_logs", log);
		tagBlock("wooden_stairs", stairs);
		tagBlock("wooden_slabs", slab);
		tagBlock("wooden_fences", fence);
		tagBlock("fence_gates", gate);
		tagBlock("wooden_doors", door);
		tagBlock("wooden_trapdoors", trapdoor);
		tagBlock("wooden_buttons", button);
		tagBlock("wooden_pressure_plates", pressurePlate);
		tagBlock("mineable/axe", log, strippedLog, wood, strippedWood, planks, stairs, slab, fence, gate, door, trapdoor, button, pressurePlate);
	}

	private static void tagItem(String path, Identifier... values) {
		tag(Identifier.fromNamespaceAndPath("minecraft", "item/" + path), values);
	}

	private static void tagBlock(String path, Identifier... values) {
		tag(Identifier.fromNamespaceAndPath("minecraft", "block/" + path), values);
	}

	private static void tagCommonBlock(String path, Identifier... values) {
		tag(Identifier.fromNamespaceAndPath("c", "block/" + path), values);
	}

	private static void tag(Identifier tagId, Identifier... values) {
		List<Identifier> list = TAG_VALUES.computeIfAbsent(tagId, k -> new ArrayList<>());
		for (Identifier value : values) {
			if (!list.contains(value)) {
				list.add(value);
			}
		}
	}

	// ---------------------------------------------------------------------
	// Recipes (plain per-block ids - no material_index components anymore)
	// ---------------------------------------------------------------------

	private static void addStoneRecipes(RuntimeResourcePack pack, String name) {
		// Conflict-free crafting progression matching vanilla deepslate / tuff:
		// STONE (2x2) -> POLISHED_STONE (2x2) -> STONE_BRICKS (2x2) -> STONE_TILES
		addShapedRecipe(pack, recipeId(MaterialShape.STONE_WALL, name),
				List.of("###", "###"),
				Map.of("#", shapeIngredient(MaterialShape.STONE, name)),
				shapeResult(MaterialShape.STONE_WALL, name, 6));
		addShapedRecipe(pack, recipeId(MaterialShape.POLISHED_STONE, name) + "_from_stone",
				List.of("##", "##"),
				Map.of("#", shapeIngredient(MaterialShape.STONE, name)),
				shapeResult(MaterialShape.POLISHED_STONE, name, 4));
		addShapedRecipe(pack, recipeId(MaterialShape.STONE_BRICKS, name) + "_from_polished",
				List.of("##", "##"),
				Map.of("#", shapeIngredient(MaterialShape.POLISHED_STONE, name)),
				shapeResult(MaterialShape.STONE_BRICKS, name, 4));
		addShapedRecipe(pack, recipeId(MaterialShape.STONE_TILES, name) + "_from_bricks",
				List.of("##", "##"),
				Map.of("#", shapeIngredient(MaterialShape.STONE_BRICKS, name)),
				shapeResult(MaterialShape.STONE_TILES, name, 4));
		addShapedRecipe(pack, recipeId(MaterialShape.STONE_STAIRS, name),
				List.of("#  ", "## ", "###"),
				Map.of("#", shapeIngredient(MaterialShape.STONE_BRICKS, name)),
				shapeResult(MaterialShape.STONE_STAIRS, name, 4));
		addShapedRecipe(pack, recipeId(MaterialShape.STONE_SLAB, name),
				List.of("###"),
				Map.of("#", shapeIngredient(MaterialShape.STONE_BRICKS, name)),
				shapeResult(MaterialShape.STONE_SLAB, name, 6));
		addShapedRecipe(pack, recipeId(MaterialShape.STONE_BRICK_WALL, name),
				List.of("###", "###"),
				Map.of("#", shapeIngredient(MaterialShape.STONE_BRICKS, name)),
				shapeResult(MaterialShape.STONE_BRICK_WALL, name, 6));
		addShapedRecipe(pack, recipeId(MaterialShape.POLISHED_STONE_STAIRS, name),
				List.of("#  ", "## ", "###"),
				Map.of("#", shapeIngredient(MaterialShape.POLISHED_STONE, name)),
				shapeResult(MaterialShape.POLISHED_STONE_STAIRS, name, 4));
		addShapedRecipe(pack, recipeId(MaterialShape.POLISHED_STONE_SLAB, name),
				List.of("###"),
				Map.of("#", shapeIngredient(MaterialShape.POLISHED_STONE, name)),
				shapeResult(MaterialShape.POLISHED_STONE_SLAB, name, 6));
		addShapedRecipe(pack, recipeId(MaterialShape.POLISHED_STONE_WALL, name),
				List.of("###", "###"),
				Map.of("#", shapeIngredient(MaterialShape.POLISHED_STONE, name)),
				shapeResult(MaterialShape.POLISHED_STONE_WALL, name, 6));
		addShapedRecipe(pack, recipeId(MaterialShape.CHISELED_STONE, name) + "_from_slabs",
				List.of("#", "#"),
				Map.of("#", shapeIngredient(MaterialShape.STONE_SLAB, name)),
				shapeResult(MaterialShape.CHISELED_STONE, name, 1));

		// Stonecutting recipes from raw STONE -> all derived shapes
		addStonecutting(pack, name, MaterialShape.STONE, MaterialShape.STONE_WALL, 1);
		addStonecutting(pack, name, MaterialShape.STONE, MaterialShape.POLISHED_STONE, 1);
		addStonecutting(pack, name, MaterialShape.STONE, MaterialShape.POLISHED_STONE_STAIRS, 1);
		addStonecutting(pack, name, MaterialShape.STONE, MaterialShape.POLISHED_STONE_SLAB, 2);
		addStonecutting(pack, name, MaterialShape.STONE, MaterialShape.POLISHED_STONE_WALL, 1);
		addStonecutting(pack, name, MaterialShape.STONE, MaterialShape.STONE_BRICKS, 1);
		addStonecutting(pack, name, MaterialShape.STONE, MaterialShape.STONE_STAIRS, 1);
		addStonecutting(pack, name, MaterialShape.STONE, MaterialShape.STONE_SLAB, 2);
		addStonecutting(pack, name, MaterialShape.STONE, MaterialShape.STONE_BRICK_WALL, 1);
		addStonecutting(pack, name, MaterialShape.STONE, MaterialShape.CHISELED_STONE, 1);
		addStonecutting(pack, name, MaterialShape.STONE, MaterialShape.STONE_TILES, 1);

		// Stonecutting recipes from POLISHED_STONE -> polished trims, bricks, chiseled, tiles
		addStonecutting(pack, name, MaterialShape.POLISHED_STONE, MaterialShape.POLISHED_STONE_STAIRS, 1);
		addStonecutting(pack, name, MaterialShape.POLISHED_STONE, MaterialShape.POLISHED_STONE_SLAB, 2);
		addStonecutting(pack, name, MaterialShape.POLISHED_STONE, MaterialShape.POLISHED_STONE_WALL, 1);
		addStonecutting(pack, name, MaterialShape.POLISHED_STONE, MaterialShape.STONE_BRICKS, 1);
		addStonecutting(pack, name, MaterialShape.POLISHED_STONE, MaterialShape.STONE_STAIRS, 1);
		addStonecutting(pack, name, MaterialShape.POLISHED_STONE, MaterialShape.STONE_SLAB, 2);
		addStonecutting(pack, name, MaterialShape.POLISHED_STONE, MaterialShape.STONE_BRICK_WALL, 1);
		addStonecutting(pack, name, MaterialShape.POLISHED_STONE, MaterialShape.CHISELED_STONE, 1);
		addStonecutting(pack, name, MaterialShape.POLISHED_STONE, MaterialShape.STONE_TILES, 1);

		// Stonecutting recipes from STONE_BRICKS -> brick trims, chiseled, tiles
		addStonecutting(pack, name, MaterialShape.STONE_BRICKS, MaterialShape.STONE_STAIRS, 1);
		addStonecutting(pack, name, MaterialShape.STONE_BRICKS, MaterialShape.STONE_SLAB, 2);
		addStonecutting(pack, name, MaterialShape.STONE_BRICKS, MaterialShape.STONE_BRICK_WALL, 1);
		addStonecutting(pack, name, MaterialShape.STONE_BRICKS, MaterialShape.CHISELED_STONE, 1);
		addStonecutting(pack, name, MaterialShape.STONE_BRICKS, MaterialShape.STONE_TILES, 1);
	}

	private static void addStonecutting(RuntimeResourcePack pack, String name,
	                                    MaterialShape input, MaterialShape output, int count) {
		String id = recipeId(output, name) + "_from_" + input.shapeId() + "_stonecutting";
		pack.addRecipe(modId(id), Recipe.stonecutting(
				shapeIngredient(input, name),
				Result.stackedResult(output.blockId(name), count)));
	}

	private static void addWoodRecipes(RuntimeResourcePack pack, String name) {
		for (MaterialShape input : List.of(MaterialShape.LOG, MaterialShape.STRIPPED_LOG, MaterialShape.WOOD, MaterialShape.STRIPPED_WOOD)) {
			addShapelessRecipe(pack, recipeId(MaterialShape.PLANKS, name) + "_from_" + input.shapeId(),
					List.of(shapeIngredient(input, name)),
					shapeResult(MaterialShape.PLANKS, name, 4));
		}

		addShapedRecipe(pack, recipeId(MaterialShape.WOOD, name),
				List.of("##", "##"),
				Map.of("#", shapeIngredient(MaterialShape.LOG, name)),
				shapeResult(MaterialShape.WOOD, name, 3));
		addShapedRecipe(pack, recipeId(MaterialShape.STRIPPED_WOOD, name),
				List.of("##", "##"),
				Map.of("#", shapeIngredient(MaterialShape.STRIPPED_LOG, name)),
				shapeResult(MaterialShape.STRIPPED_WOOD, name, 3));
		addShapedRecipe(pack, recipeId(MaterialShape.STAIRS, name),
				List.of("#  ", "## ", "###"),
				Map.of("#", shapeIngredient(MaterialShape.PLANKS, name)),
				shapeResult(MaterialShape.STAIRS, name, 4));
		addShapedRecipe(pack, recipeId(MaterialShape.SLAB, name),
				List.of("###"),
				Map.of("#", shapeIngredient(MaterialShape.PLANKS, name)),
				shapeResult(MaterialShape.SLAB, name, 6));
		addShapedRecipe(pack, recipeId(MaterialShape.FENCE, name),
				List.of("#S#", "#S#"),
				Map.of("#", shapeIngredient(MaterialShape.PLANKS, name), "S", itemIngredient("minecraft:stick")),
				shapeResult(MaterialShape.FENCE, name, 3));
		addShapedRecipe(pack, recipeId(MaterialShape.FENCE_GATE, name),
				List.of("S#S", "S#S"),
				Map.of("#", shapeIngredient(MaterialShape.PLANKS, name), "S", itemIngredient("minecraft:stick")),
				shapeResult(MaterialShape.FENCE_GATE, name, 1));
		addShapedRecipe(pack, recipeId(MaterialShape.DOOR, name),
				List.of("##", "##", "##"),
				Map.of("#", shapeIngredient(MaterialShape.PLANKS, name)),
				shapeResult(MaterialShape.DOOR, name, 3));
		addShapedRecipe(pack, recipeId(MaterialShape.TRAPDOOR, name),
				List.of("###", "###"),
				Map.of("#", shapeIngredient(MaterialShape.PLANKS, name)),
				shapeResult(MaterialShape.TRAPDOOR, name, 2));
		addShapelessRecipe(pack, recipeId(MaterialShape.BUTTON, name),
				List.of(shapeIngredient(MaterialShape.PLANKS, name)),
				shapeResult(MaterialShape.BUTTON, name, 1));
		addShapedRecipe(pack, recipeId(MaterialShape.PRESSURE_PLATE, name),
				List.of("##"),
				Map.of("#", shapeIngredient(MaterialShape.PLANKS, name)),
				shapeResult(MaterialShape.PRESSURE_PLATE, name, 1));
	}

	/** Recipe file id matching the result block's registry path, e.g. {@code gromschist_wall}. */
	private static String recipeId(MaterialShape shape, String name) {
		return shape.blockId(name).getPath();
	}

	private static Ingredient shapeIngredient(MaterialShape shape, String name) {
		return Ingredient.ingredient().item(shape.blockId(name));
	}

	private static Ingredient itemIngredient(String itemId) {
		return Ingredient.ingredient().item(Identifier.parse(itemId));
	}

	private static Result shapeResult(MaterialShape shape, String name, int count) {
		return Result.stackedResult(shape.blockId(name), count);
	}

	private static void addShapedRecipe(RuntimeResourcePack pack, String id, List<String> pattern,
	                                    Map<String, Ingredient> key, Result result) {
		Keys keys = Keys.keys();
		key.forEach(keys::key);
		pack.addRecipe(modId(id),
				Recipe.shaped(Pattern.pattern(pattern.toArray(String[]::new)), keys, result));
	}

	private static void addShapelessRecipe(RuntimeResourcePack pack, String id, List<Ingredient> ingredients,
	                                       Result result) {
		pack.addRecipe(modId(id),
				Recipe.shapeless(Ingredients.ingredients().addAll(ingredients), result));
	}
}