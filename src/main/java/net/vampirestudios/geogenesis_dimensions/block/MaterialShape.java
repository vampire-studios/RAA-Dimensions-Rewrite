package net.vampirestudios.geogenesis_dimensions.block;

import net.minecraft.resources.Identifier;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.storage.loot.providers.number.ints.ContextIntProviders;
import net.vampirestudios.geogenesis_dimensions.material.MaterialDefinition;
import net.vampirestudios.geogenesis_dimensions.material.MaterialDefinition.Family;

import java.util.ArrayList;
import java.util.Collections;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import java.util.function.BiFunction;
import java.util.function.Supplier;

import static net.vampirestudios.geogenesis_dimensions.GeogenesisDimensions.modId;

/**
 * Every per-material block shape this mod registers. Each shape becomes a real block
 * per material, named vanilla-style - {@code <modid>:gromschist_wall},
 * {@code <modid>:polished_gromschist}, {@code <modid>:mangr_planks} - built as
 * {@code [prefix_]materialName[_suffix]}.
 *
 * <p>Shapes are plain specs rather than enum constants: each one carries its id
 * template, family, block properties, and block factory, and registers itself into
 * the per-family list on construction. The {@link #shapeId()} used for model folders
 * and display-name lookups is derived from the same prefix/suffix ({@code "wall"},
 * {@code "polished_stairs"}, {@code "brick_slab"}, ...), with the bare family word for
 * the base shape, and is asserted unique.</p>
 *
 * <p>Adding a shape is one declaration here plus its asset baker, e.g.:</p>
 * <pre>{@code
 * public static final MaterialShape MOSSY_STONE_BRICKS =
 *         stone("mossy", "bricks", simple(ParametricMaterialBlocks.MaterialBlock::new));
 * }</pre>
 * <p>Registration, handles, creative-tab ordering and client tinting pick it up
 * automatically; only {@code MaterialAllocator.bakeStone} needs a
 * {@code bakeCube(..., MOSSY_STONE_BRICKS, name, mossyTex, color)} line (plus a
 * display-name case in {@code MaterialNames} if the derived words aren't right).</p>
 */
public final class MaterialShape {

	/** Looks up blocks already created for the material currently being registered. */
	@FunctionalInterface
	public interface ShapeBlocks {
		Block get(MaterialShape shape);
	}

	/** Creates the runtime block for one shape of one material. */
	@FunctionalInterface
	public interface Factory {
		Block create(ShapeBlocks blocks, BlockBehaviour.Properties props, MaterialDefinition def);
	}

	private static final Map<Family, List<MaterialShape>> BY_FAMILY = new EnumMap<>(Family.class);

	public static final MaterialShape STONE =
			stone("", "", simple(ParametricMaterialBlocks.MaterialBlock::new));
	public static final MaterialShape STONE_WALL =
			stone("", "wall", simple(ParametricMaterialBlocks.MaterialWallBlock::new));
	public static final MaterialShape STONE_BRICKS =
			stone("", "bricks", simple(ParametricMaterialBlocks.MaterialBlock::new));
	public static final MaterialShape STONE_STAIRS =
			stone("", "brick_stairs", stairsBasedOn(STONE_BRICKS));
	public static final MaterialShape STONE_SLAB =
			stone("", "brick_slab", simple(ParametricMaterialBlocks.MaterialSlabBlock::new));
	public static final MaterialShape STONE_BRICK_WALL =
			stone("", "brick_wall", simple(ParametricMaterialBlocks.MaterialWallBlock::new));
	public static final MaterialShape POLISHED_STONE =
			stone("polished", "", simple(ParametricMaterialBlocks.MaterialBlock::new));
	public static final MaterialShape POLISHED_STONE_STAIRS =
			stone("polished", "stairs", stairsBasedOn(POLISHED_STONE));
	public static final MaterialShape POLISHED_STONE_SLAB =
			stone("polished", "slab", simple(ParametricMaterialBlocks.MaterialSlabBlock::new));
	public static final MaterialShape POLISHED_STONE_WALL =
			stone("polished", "wall", simple(ParametricMaterialBlocks.MaterialWallBlock::new));
	public static final MaterialShape CHISELED_STONE =
			stone("chiseled", "", simple(ParametricMaterialBlocks.MaterialBlock::new));
	public static final MaterialShape STONE_TILES =
			stone("", "tiles", simple(ParametricMaterialBlocks.MaterialBlock::new));

	public static final MaterialShape LOG =
			wood("", "log", simple(ParametricMaterialBlocks.MaterialPillarBlock::new));
	public static final MaterialShape STRIPPED_LOG =
			wood("stripped", "log", simple(ParametricMaterialBlocks.MaterialPillarBlock::new));
	public static final MaterialShape WOOD =
			wood("", "wood", simple(ParametricMaterialBlocks.MaterialPillarBlock::new));
	public static final MaterialShape STRIPPED_WOOD =
			wood("stripped", "wood", simple(ParametricMaterialBlocks.MaterialPillarBlock::new));
	public static final MaterialShape PLANKS =
			wood("", "planks", simple(ParametricMaterialBlocks.MaterialBlock::new));
	public static final MaterialShape STAIRS =
			wood("", "stairs", stairsBasedOn(PLANKS));
	public static final MaterialShape SLAB =
			wood("", "slab", simple(ParametricMaterialBlocks.MaterialSlabBlock::new));
	public static final MaterialShape FENCE =
			wood("", "fence", simple(ParametricMaterialBlocks.MaterialFenceBlock::new));
	public static final MaterialShape FENCE_GATE =
			wood("", "fence_gate", (blocks, props, def) ->
					new ParametricMaterialBlocks.MaterialFenceGateBlock(ParametricMaterialBlocks.WOOD_TYPE, props, def));
	public static final MaterialShape DOOR = wood("", "door",
			() -> ParametricMaterialBlocks.woodProps().noOcclusion(),
			(blocks, props, def) ->
					new ParametricMaterialBlocks.MaterialDoorBlock(ParametricMaterialBlocks.BLOCK_SET_TYPE, props, def));
	public static final MaterialShape TRAPDOOR = wood("", "trapdoor",
			() -> ParametricMaterialBlocks.woodProps().noOcclusion(),
			(blocks, props, def) ->
					new ParametricMaterialBlocks.MaterialTrapDoorBlock(ParametricMaterialBlocks.BLOCK_SET_TYPE, props, def));
	public static final MaterialShape BUTTON = wood("", "button",
			() -> ParametricMaterialBlocks.woodProps().noCollision().noOcclusion(),
			(blocks, props, def) ->
					new ParametricMaterialBlocks.MaterialButtonBlock(ParametricMaterialBlocks.BLOCK_SET_TYPE, 30, props, def));
	public static final MaterialShape PRESSURE_PLATE = wood("", "pressure_plate",
			() -> ParametricMaterialBlocks.woodProps().noCollision().noOcclusion(),
			(blocks, props, def) ->
					new ParametricMaterialBlocks.MaterialPressurePlateBlock(ParametricMaterialBlocks.BLOCK_SET_TYPE, props, def));
	public static final MaterialShape SAPLING = wood("", "sapling",
			ParametricMaterialBlocks::saplingProps,
			simple(ParametricMaterialBlocks.MaterialSaplingBlock::new));

	// Leaves material names already carry their variant prefix and the "_leaves" word
	// ("pale_<wood>_leaves", see MaterialAllocator.bakeLeaves), so the id is the name as-is.
	public static final MaterialShape LEAVES = register(new MaterialShape(
			Family.LEAVES, "", "",
			ParametricMaterialBlocks::leavesProps,
			simple(ParametricMaterialBlocks.MaterialLeavesBlock::new)));

	private final String shapeId;
	private final Family family;
	private final String idPrefix;
	private final String idSuffix;
	private final Supplier<BlockBehaviour.Properties> props;
	private final Factory factory;

	private MaterialShape(Family family, String idPrefix, String idSuffix,
						  Supplier<BlockBehaviour.Properties> props, Factory factory) {
		this.shapeId = deriveShapeId(family, idPrefix, idSuffix);
		this.family = family;
		this.idPrefix = idPrefix;
		this.idSuffix = idSuffix;
		this.props = props;
		this.factory = factory;
	}

	/**
	 * The model-folder / display-lookup key, from the same words as the block id:
	 * {@code "wall"}, {@code "polished"}, {@code "brick_stairs"}, {@code "stripped_log"};
	 * the bare family word for a shape with neither prefix nor suffix.
	 */
	private static String deriveShapeId(Family family, String idPrefix, String idSuffix) {
		if (idPrefix.isEmpty() && idSuffix.isEmpty()) {
			return family.name().toLowerCase(java.util.Locale.ROOT);
		}
		if (idPrefix.isEmpty()) return idSuffix;
		if (idSuffix.isEmpty()) return idPrefix;
		return idPrefix + "_" + idSuffix;
	}

	private static MaterialShape stone(String idPrefix, String idSuffix, Factory factory) {
		return register(new MaterialShape(Family.STONE, idPrefix, idSuffix,
				ParametricMaterialBlocks::stoneProps, factory));
	}

	private static MaterialShape wood(String idPrefix, String idSuffix, Factory factory) {
		return wood(idPrefix, idSuffix, ParametricMaterialBlocks::woodProps, factory);
	}

	private static MaterialShape wood(String idPrefix, String idSuffix,
									  Supplier<BlockBehaviour.Properties> props, Factory factory) {
		return register(new MaterialShape(Family.WOOD, idPrefix, idSuffix, props, factory));
	}

	private static MaterialShape register(MaterialShape shape) {
		for (List<MaterialShape> shapes : BY_FAMILY.values()) {
			for (MaterialShape existing : shapes) {
				if (existing.shapeId.equals(shape.shapeId)) {
					throw new IllegalStateException("Duplicate material shape id '" + shape.shapeId + "'");
				}
			}
		}
		BY_FAMILY.computeIfAbsent(shape.family, key -> new ArrayList<>()).add(shape);
		return shape;
	}

	private static Factory simple(BiFunction<BlockBehaviour.Properties, MaterialDefinition, Block> constructor) {
		return (blocks, props, def) -> constructor.apply(props, def);
	}

	private static Factory stairsBasedOn(MaterialShape base) {
		return (blocks, props, def) -> new ParametricMaterialBlocks.MaterialStairBlock(
				blocks.get(base).defaultBlockState(), props, def);
	}

	public String shapeId() {
		return shapeId;
	}

	public Family family() {
		return family;
	}

	/** A fresh set of base block properties for this shape (before the registry id is set). */
	public BlockBehaviour.Properties newProperties() {
		return props.get();
	}

	/**
	 * A fresh set of item properties for this shape's {@code BlockItem}, with Minecraft 26.4
	 * native furnace fuel ({@code COOKING_FUEL}) and composter ({@code COMPOSTABLE}) components
	 * matching vanilla wood/leaves/sapling values.
	 */
	public Item.Properties newItemProperties() {
		Item.Properties itemProps = new Item.Properties();
		switch (shapeId) {
			case "log", "stripped_log", "wood", "stripped_wood", "planks", "stairs",
					"fence", "fence_gate", "trapdoor", "pressure_plate" ->
					itemProps.cookingFuel(ContextIntProviders.COOKING_TIME_WOOD_BLOCKS);
			case "slab" -> itemProps.cookingFuel(ContextIntProviders.COOKING_TIME_WOOD_SLABS);
			case "door" -> itemProps.cookingFuel(ContextIntProviders.COOKING_TIME_WOOD_ITEMS_SMALL);
			case "button" -> itemProps.cookingFuel(ContextIntProviders.COOKING_TIME_WOOD_ITEMS_EXTRA_SMALL);
			case "sapling" -> itemProps
					.cookingFuel(ContextIntProviders.COOKING_TIME_WOOD_ITEMS_EXTRA_SMALL)
					.compostable(ContextIntProviders.COMPOSTABLE_LOW);
			case "leaves" -> itemProps.compostable(ContextIntProviders.COMPOSTABLE_LOW);
			default -> {
			}
		}
		return itemProps;
	}

	/** Builds this shape's runtime block; {@code blocks} resolves same-material dependencies. */
	public Block createBlock(ShapeBlocks blocks, BlockBehaviour.Properties props, MaterialDefinition def) {
		return factory.create(blocks, props, def);
	}

	/** The registered block/item id for this shape of the given material, e.g. {@code gromschist_wall}. */
	public Identifier blockId(String materialName) {
		StringBuilder path = new StringBuilder();
		if (!idPrefix.isEmpty()) {
			path.append(idPrefix).append('_');
		}
		path.append(materialName);
		if (!idSuffix.isEmpty()) {
			// Generated material names can already end with a shape word ("witchwood",
			// "mangr_plank"); don't double it up into witchwood_wood / mangr_plank_planks.
			if (materialName.endsWith(idSuffix)) {
				// suffix already present, nothing to add
			} else if (idSuffix.equals("planks") && materialName.endsWith("plank")) {
				path.append('s');
			} else {
				path.append('_').append(idSuffix);
			}
		}
		return modId(path.toString());
	}

	/** Every shape of the family, in declaration (= registration and creative-tab) order. */
	public static List<MaterialShape> forFamily(Family family) {
		return Collections.unmodifiableList(BY_FAMILY.getOrDefault(family, List.of()));
	}

	@Override
	public String toString() {
		return shapeId;
	}
}
