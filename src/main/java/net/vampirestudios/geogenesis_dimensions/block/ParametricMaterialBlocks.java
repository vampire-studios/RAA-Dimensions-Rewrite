package net.vampirestudios.geogenesis_dimensions.block;

import net.fabricmc.fabric.api.object.builder.v1.block.type.BlockSetTypeBuilder;
import net.fabricmc.fabric.api.object.builder.v1.block.type.WoodTypeBuilder;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.Registry;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.component.DataComponentType;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.BlockTags;
import net.minecraft.util.RandomSource;
import net.vampirestudios.geogenesis_dimensions.material.MaterialAllocator;
import net.vampirestudios.packwright.api.RuntimeResourcePack;
import net.vampirestudios.packwright.data.loot.Condition;
import net.vampirestudios.packwright.data.loot.Entry;
import net.vampirestudios.packwright.data.loot.LootTable;
import net.vampirestudios.packwright.data.loot.LootFunction;
import net.vampirestudios.packwright.data.loot.NumberProvider;
import net.vampirestudios.packwright.data.loot.Pool;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.ButtonBlock;
import net.minecraft.world.level.block.DoorBlock;
import net.minecraft.world.level.block.FenceBlock;
import net.minecraft.world.level.block.FenceGateBlock;
import net.minecraft.world.level.block.LeavesBlock;
import net.minecraft.world.level.block.sounds.AmbientLeavesBlockSoundPlayer;
import net.minecraft.world.level.block.PressurePlateBlock;
import net.minecraft.world.level.block.RotatedPillarBlock;
import net.minecraft.world.level.block.SaplingBlock;
import net.minecraft.world.level.block.SlabBlock;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.StairBlock;
import net.minecraft.world.level.block.TrapDoorBlock;
import net.minecraft.world.level.block.WallBlock;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.grower.TreeGrower;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockSetType;
import net.minecraft.world.level.block.state.properties.IntegerProperty;
import net.minecraft.world.level.block.state.properties.WoodType;
import net.minecraft.world.level.storage.loot.LootParams;
import net.vampirestudios.geogenesis_dimensions.GeogenesisDimensionsConfig;

import java.util.IdentityHashMap;
import java.util.List;
import java.util.Map;

/**
 * "Parametric" material blocks, ported from RAA-Materials' {@code ParametricBlock}
 * design ({@code content/ParametricBlock.java}): one shared {@code Block} instance
 * per shape, registered once for the whole mod (not per-dimension, not per-theme),
 * carrying a {@code mat} blockstate property that indexes into a per-world material
 * table (see {@code MaterialAllocator}). Which texture a given {@code mat} value shows
 * is decided by shared neutral models plus a live client-side tint provider, matching
 * the Geogenesis: Materials rendering style more closely than the old per-index baked
 * texture cache.
 * <p>
 * Scope trim: unlike {@code ParametricBlock}, {@code mat} here only ever selects the
 * material color - hardness/sound/tool-tier stay fixed per shape like a normal block,
 * not resolved per-material.
 */
public final class ParametricMaterialBlocks {

	public static final String MOD_ID = "geogenesis_dimensions";

	/** Shared across every parametric block/item, derived from the active dimension count and material-count caps. */
	public static final int MAX_MATERIAL_INDEX = GeogenesisDimensionsConfig.maxMaterialIndex();
	public static final IntegerProperty MAT = IntegerProperty.create("mat", 0, MAX_MATERIAL_INDEX);

	/** Stamped onto dropped/picked-up stacks so the item knows which live material index it came from. */
	public static DataComponentType<Integer> MATERIAL_INDEX;

	public static WoodType WOOD_TYPE;
	public static BlockSetType BLOCK_SET_TYPE;

	public static Block STONE, STONE_WALL, STONE_BRICKS, STONE_STAIRS, STONE_SLAB, STONE_BRICK_WALL,
			POLISHED_STONE, POLISHED_STONE_STAIRS, POLISHED_STONE_SLAB, POLISHED_STONE_WALL,
			CHISELED_STONE, STONE_TILES;
	public static Block LOG, STRIPPED_LOG, WOOD, STRIPPED_WOOD, PLANKS, STAIRS, SLAB,
			FENCE, FENCE_GATE, DOOR, TRAPDOOR, BUTTON, PRESSURE_PLATE;
	public static Block LEAVES, SAPLING;

	private static final Map<Block, Integer> DEFAULT_MATERIAL_BY_BLOCK = new IdentityHashMap<>();

	private ParametricMaterialBlocks() {}

	public static void init() {
		MATERIAL_INDEX = Registry.register(BuiltInRegistries.DATA_COMPONENT_TYPE,
				Identifier.fromNamespaceAndPath(MOD_ID, "material_index"),
				DataComponentType.<Integer>builder()
						.persistent(com.mojang.serialization.Codec.INT)
						.networkSynchronized(ByteBufCodecs.VAR_INT)
						.build());

		BLOCK_SET_TYPE = new BlockSetTypeBuilder().register(Identifier.fromNamespaceAndPath(MOD_ID, "material"));
		WOOD_TYPE = new WoodTypeBuilder().register(Identifier.fromNamespaceAndPath(MOD_ID, "material"), BLOCK_SET_TYPE);

		STONE = regBlock("material_stone", p -> new MatBlock(p), stoneProps());
		STONE_WALL = regBlock("material_stone_wall", p -> new MatWallBlock(p), stoneProps());
		STONE_BRICKS = regBlock("material_stone_bricks", p -> new MatBlock(p), stoneProps());
		STONE_STAIRS = regBlock("material_stone_stairs", p -> new MatStairBlock(STONE_BRICKS.defaultBlockState(), p), stoneProps());
		STONE_SLAB = regBlock("material_stone_slab", p -> new MatSlabBlock(p), stoneProps());
		STONE_BRICK_WALL = regBlock("material_stone_brick_wall", p -> new MatWallBlock(p), stoneProps());
		POLISHED_STONE = regBlock("material_polished_stone", p -> new MatBlock(p), stoneProps());
		POLISHED_STONE_STAIRS = regBlock("material_polished_stone_stairs", p -> new MatStairBlock(POLISHED_STONE.defaultBlockState(), p), stoneProps());
		POLISHED_STONE_SLAB = regBlock("material_polished_stone_slab", p -> new MatSlabBlock(p), stoneProps());
		POLISHED_STONE_WALL = regBlock("material_polished_stone_wall", p -> new MatWallBlock(p), stoneProps());
		CHISELED_STONE = regBlock("material_chiseled_stone", p -> new MatBlock(p), stoneProps());
		STONE_TILES = regBlock("material_stone_tiles", p -> new MatBlock(p), stoneProps());

		LOG = regBlock("material_log", p -> new MatPillarBlock(p), woodProps());
		STRIPPED_LOG = regBlock("material_stripped_log", p -> new MatPillarBlock(p), woodProps());
		WOOD = regBlock("material_wood", p -> new MatPillarBlock(p), woodProps());
		STRIPPED_WOOD = regBlock("material_stripped_wood", p -> new MatPillarBlock(p), woodProps());
		PLANKS = regBlock("material_planks", p -> new MatBlock(p), woodProps());
		STAIRS = regBlock("material_stairs", p -> new MatStairBlock(PLANKS.defaultBlockState(), p), woodProps());
		SLAB = regBlock("material_slab", p -> new MatSlabBlock(p), woodProps());
		FENCE = regBlock("material_fence", p -> new MatFenceBlock(p), woodProps());
		FENCE_GATE = regBlock("material_fence_gate", p -> new MatFenceGateBlock(WOOD_TYPE, p), woodProps());
		DOOR = regBlock("material_door", p -> new MatDoorBlock(BLOCK_SET_TYPE, p), woodProps().noOcclusion());
		TRAPDOOR = regBlock("material_trapdoor", p -> new MatTrapDoorBlock(BLOCK_SET_TYPE, p), woodProps().noOcclusion());
		BUTTON = regBlock("material_button", p -> new MatButtonBlock(BLOCK_SET_TYPE, 30, p), woodProps().noCollision().noOcclusion());
		PRESSURE_PLATE = regBlock("material_pressure_plate", p -> new MatPressurePlateBlock(BLOCK_SET_TYPE, p), woodProps().noCollision().noOcclusion());

		LEAVES = regBlock("material_leaves", p -> new MatLeavesBlock(p), leavesProps());
		SAPLING = regBlock("material_sapling", p -> new MatSaplingBlock(p), saplingProps());

		for (String id : List.of("material_stone", "material_stone_wall", "material_stone_bricks", "material_stone_stairs", "material_stone_slab",
				"material_stone_brick_wall", "material_polished_stone", "material_polished_stone_stairs",
				"material_polished_stone_slab", "material_polished_stone_wall", "material_chiseled_stone", "material_stone_tiles",
				"material_log", "material_stripped_log", "material_wood", "material_stripped_wood", "material_planks",
				"material_stairs", "material_slab", "material_fence", "material_fence_gate", "material_door",
				"material_trapdoor", "material_button", "material_pressure_plate", "material_leaves", "material_sapling")) {
			regBlockItem(id, blockById(id));
		}
	}

	public static void generateResources(RuntimeResourcePack pack) {
		for (String id : List.of("material_stone", "material_stone_wall", "material_stone_bricks", "material_stone_stairs", "material_stone_slab",
				"material_stone_brick_wall", "material_polished_stone", "material_polished_stone_stairs",
				"material_polished_stone_slab", "material_polished_stone_wall", "material_chiseled_stone", "material_stone_tiles",
				"material_log", "material_stripped_log", "material_wood", "material_stripped_wood", "material_planks",
				"material_stairs", "material_slab", "material_fence", "material_fence_gate", "material_door",
				"material_trapdoor", "material_button", "material_pressure_plate", "material_leaves", "material_sapling")) {
			Identifier blockId = Identifier.fromNamespaceAndPath(MOD_ID, id);
			pack.addLootTable(Identifier.fromNamespaceAndPath(MOD_ID, "blocks/" + id),
					lootTableFor(id, blockId));
		}
	}

	private static LootTable lootTableFor(String id, Identifier blockId) {
		if (id.equals("material_stone_slab") || id.equals("material_polished_stone_slab") || id.equals("material_slab")) {
			return LootTable.block().pool(Pool.of().rolls(1)
					.entry(Entry.item(blockId)
							.function(LootFunction.setCount(NumberProvider.constant(2))
									.condition(Condition.blockStateProperty(blockId).property("type", "double")))
							.condition(Condition.survivesExplosion())));
		}
		if (id.equals("material_door")) {
			return LootTable.block().pool(Pool.of().rolls(1)
					.entry(Entry.item(blockId)
							.condition(Condition.blockStateProperty(blockId).property("half", "lower"))
							.condition(Condition.survivesExplosion())));
		}
		if (id.equals("material_leaves")) {
			Condition canDropLeaves = Condition.anyOf(
					Condition.reference(Identifier.withDefaultNamespace("tool/can_shear")),
					Condition.reference(Identifier.withDefaultNamespace("tool/can_silk_touch"))
			);
			Condition cannotDropLeaves = Condition.invert(canDropLeaves);
			return LootTable.block()
					.pool(Pool.of().rolls(1)
							.entry(Entry.alternatives(
									Entry.item(blockId)
											.condition(canDropLeaves),
									Entry.item(Identifier.fromNamespaceAndPath(MOD_ID, "material_sapling"))
											.condition(Condition.survivesExplosion())
											.condition(Condition.tableBonus(Identifier.withDefaultNamespace("fortune"),
													0.05F, 0.0625F, 0.083333336F, 0.1F))
							)))
					.pool(Pool.of().rolls(1)
							.condition(cannotDropLeaves)
							.entry(Entry.item(Identifier.withDefaultNamespace("stick"))
									.condition(Condition.tableBonus(Identifier.withDefaultNamespace("fortune"),
											0.02F, 0.022222223F, 0.025F, 0.033333335F, 0.1F))
									.function(LootFunction.setCount(NumberProvider.uniform(1, 2)))
									.function(LootFunction.explosionDecay())))
					.randomSequence(Identifier.fromNamespaceAndPath(MOD_ID, "blocks/material_leaves"));
		}
		return LootTable.droppingSurvivesExplosion(blockId);
	}

	public static void recordDefaultMaterialIndex(String id, int index) {
		DEFAULT_MATERIAL_BY_BLOCK.putIfAbsent(blockById(id), index);
	}

	public static void clearDefaultMaterialIndices() {
		DEFAULT_MATERIAL_BY_BLOCK.clear();
	}

	private static int defaultMaterialIndex(Block block) {
		return DEFAULT_MATERIAL_BY_BLOCK.getOrDefault(block, 0);
	}

	private static Block blockById(String id) {
		return switch (id) {
			case "material_stone" -> STONE;
			case "material_stone_wall" -> STONE_WALL;
			case "material_stone_bricks" -> STONE_BRICKS;
			case "material_stone_stairs" -> STONE_STAIRS;
			case "material_stone_slab" -> STONE_SLAB;
			case "material_stone_brick_wall" -> STONE_BRICK_WALL;
			case "material_polished_stone" -> POLISHED_STONE;
			case "material_polished_stone_stairs" -> POLISHED_STONE_STAIRS;
			case "material_polished_stone_slab" -> POLISHED_STONE_SLAB;
			case "material_polished_stone_wall" -> POLISHED_STONE_WALL;
			case "material_chiseled_stone" -> CHISELED_STONE;
			case "material_stone_tiles" -> STONE_TILES;
			case "material_log" -> LOG;
			case "material_stripped_log" -> STRIPPED_LOG;
			case "material_wood" -> WOOD;
			case "material_stripped_wood" -> STRIPPED_WOOD;
			case "material_planks" -> PLANKS;
			case "material_stairs" -> STAIRS;
			case "material_slab" -> SLAB;
			case "material_fence" -> FENCE;
			case "material_fence_gate" -> FENCE_GATE;
			case "material_door" -> DOOR;
			case "material_trapdoor" -> TRAPDOOR;
			case "material_button" -> BUTTON;
			case "material_pressure_plate" -> PRESSURE_PLATE;
			case "material_leaves" -> LEAVES;
			case "material_sapling" -> SAPLING;
			default -> throw new IllegalArgumentException(id);
		};
	}

	private static BlockBehaviour.Properties stoneProps() {
		return BlockBehaviour.Properties.of().strength(1.5F, 6.0F).sound(SoundType.STONE).requiresCorrectToolForDrops();
	}

	private static BlockBehaviour.Properties woodProps() {
		return BlockBehaviour.Properties.of().strength(2.0F, 3.0F).sound(SoundType.WOOD).ignitedByLava();
	}

	private static BlockBehaviour.Properties leavesProps() {
		return BlockBehaviour.Properties.of().strength(0.2F).sound(SoundType.GRASS).noOcclusion()
				.isValidSpawn((state, level, pos, type) -> false)
				.isSuffocating((state, level, pos) -> false)
				.isViewBlocking((state, level, pos) -> false)
				.ignitedByLava();
	}

	private static BlockBehaviour.Properties saplingProps() {
		return BlockBehaviour.Properties.of().strength(0.0F).sound(SoundType.GRASS).noCollision().randomTicks().noOcclusion();
	}

	private static Block regBlock(String id, java.util.function.Function<BlockBehaviour.Properties, Block> factory, BlockBehaviour.Properties properties) {
		Identifier identifier = Identifier.fromNamespaceAndPath(MOD_ID, id);
		return Registry.register(BuiltInRegistries.BLOCK, identifier,
				factory.apply(properties.setId(ResourceKey.create(Registries.BLOCK, identifier))));
	}

	private static Item regBlockItem(String id, Block block) {
		Identifier identifier = Identifier.fromNamespaceAndPath(MOD_ID, id);
		return Registry.register(BuiltInRegistries.ITEM, identifier,
				new MatBlockItem(block, id, new Item.Properties()
						.setId(ResourceKey.create(Registries.ITEM, identifier))));
	}

	private static class MatBlockItem extends BlockItem {
		private final String shapeId;

		MatBlockItem(Block block, String shapeId, Item.Properties properties) {
			super(block, properties);
			this.shapeId = shapeId;
		}

		@Override
		public Component getName(ItemStack stack) {
			Integer index = stack.get(MATERIAL_INDEX);
			if (index == null) {
				var state = stack.get(DataComponents.BLOCK_STATE);
				if (state != null && state.get(MAT) != null) {
					index = state.get(MAT);
				}
			}
			String name = index == null ? null : MaterialAllocator.displayNameFor(shapeId, index);
			return name == null ? super.getName(stack) : Component.literal(name);
		}
	}

	/** Stamps the placed block's live {@code mat} value onto every dropped stack. */
	private static List<ItemStack> stampMaterialIndex(BlockState state, List<ItemStack> drops) {
		if (state.hasProperty(MAT)) {
			int index = state.getValue(MAT);
			for (ItemStack stack : drops) {
				stack.set(MATERIAL_INDEX, index);
			}
		}
		return drops;
	}

	/** Placement counterpart to {@link #stampMaterialIndex} - carries the held item's material_index onto the new block's MAT. */
	private static BlockState applyMatFromContext(BlockState state, BlockPlaceContext context) {
		if (state == null) return null;
		Integer index = context.getItemInHand().get(MATERIAL_INDEX);
		if (index == null) {
			index = defaultMaterialIndex(state.getBlock());
		}
		return state.setValue(MAT, index);
	}

	/** Pick-block (middle click) counterpart - carries the live block's MAT onto the cloned stack. */
	private static ItemStack stampMaterialIndexOnClone(BlockState state, ItemStack stack) {
		if (state.hasProperty(MAT)) {
			stack.set(MATERIAL_INDEX, state.getValue(MAT));
		}
		return stack;
	}

	// ---------------------------------------------------------------------
	// Thin MAT-property-adding subclasses, one per vanilla shape family
	// ---------------------------------------------------------------------

	private static class MatBlock extends Block {
		MatBlock(BlockBehaviour.Properties properties) {
			super(properties);
			registerDefaultState(this.stateDefinition.any().setValue(MAT, 0));
		}

		@Override
		protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
			super.createBlockStateDefinition(builder);
			builder.add(MAT);
		}

		@Override
		protected List<ItemStack> getDrops(BlockState state, LootParams.Builder params) {
			return stampMaterialIndex(state, super.getDrops(state, params));
		}

		@Override
		public BlockState getStateForPlacement(BlockPlaceContext context) {
			return applyMatFromContext(super.getStateForPlacement(context), context);
		}

		@Override
		protected ItemStack getCloneItemStack(LevelReader level, BlockPos pos, BlockState state, boolean includeData) {
			return stampMaterialIndexOnClone(state, super.getCloneItemStack(level, pos, state, includeData));
		}
	}

	private static class MatPillarBlock extends RotatedPillarBlock {
		MatPillarBlock(BlockBehaviour.Properties properties) {
			super(properties);
			registerDefaultState(defaultBlockState().setValue(MAT, 0));
		}

		@Override
		protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
			super.createBlockStateDefinition(builder);
			builder.add(MAT);
		}

		@Override
		protected List<ItemStack> getDrops(BlockState state, LootParams.Builder params) {
			return stampMaterialIndex(state, super.getDrops(state, params));
		}

		@Override
		public BlockState getStateForPlacement(BlockPlaceContext context) {
			return applyMatFromContext(super.getStateForPlacement(context), context);
		}

		@Override
		protected ItemStack getCloneItemStack(LevelReader level, BlockPos pos, BlockState state, boolean includeData) {
			return stampMaterialIndexOnClone(state, super.getCloneItemStack(level, pos, state, includeData));
		}
	}

	private static class MatStairBlock extends StairBlock {
		MatStairBlock(BlockState baseState, BlockBehaviour.Properties properties) {
			super(baseState, properties);
			registerDefaultState(this.stateDefinition.any().setValue(MAT, 0));
		}

		@Override
		protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
			super.createBlockStateDefinition(builder);
			builder.add(MAT);
		}

		@Override
		protected List<ItemStack> getDrops(BlockState state, LootParams.Builder params) {
			return stampMaterialIndex(state, super.getDrops(state, params));
		}

		@Override
		public BlockState getStateForPlacement(BlockPlaceContext context) {
			return applyMatFromContext(super.getStateForPlacement(context), context);
		}

		@Override
		protected ItemStack getCloneItemStack(LevelReader level, BlockPos pos, BlockState state, boolean includeData) {
			return stampMaterialIndexOnClone(state, super.getCloneItemStack(level, pos, state, includeData));
		}
	}

	private static class MatSlabBlock extends SlabBlock {
		MatSlabBlock(BlockBehaviour.Properties properties) {
			super(properties);
			registerDefaultState(this.stateDefinition.any().setValue(MAT, 0));
		}

		@Override
		protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
			super.createBlockStateDefinition(builder);
			builder.add(MAT);
		}

		@Override
		protected List<ItemStack> getDrops(BlockState state, LootParams.Builder params) {
			return stampMaterialIndex(state, super.getDrops(state, params));
		}

		@Override
		public BlockState getStateForPlacement(BlockPlaceContext context) {
			return applyMatFromContext(super.getStateForPlacement(context), context);
		}

		@Override
		protected ItemStack getCloneItemStack(LevelReader level, BlockPos pos, BlockState state, boolean includeData) {
			return stampMaterialIndexOnClone(state, super.getCloneItemStack(level, pos, state, includeData));
		}
	}

	private static class MatFenceBlock extends FenceBlock {
		MatFenceBlock(BlockBehaviour.Properties properties) {
			super(properties);
			registerDefaultState(this.stateDefinition.any().setValue(MAT, 0));
		}

		@Override
		protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
			super.createBlockStateDefinition(builder);
			builder.add(MAT);
		}

		@Override
		protected List<ItemStack> getDrops(BlockState state, LootParams.Builder params) {
			return stampMaterialIndex(state, super.getDrops(state, params));
		}

		@Override
		public BlockState getStateForPlacement(BlockPlaceContext context) {
			return applyMatFromContext(super.getStateForPlacement(context), context);
		}

		@Override
		protected ItemStack getCloneItemStack(LevelReader level, BlockPos pos, BlockState state, boolean includeData) {
			return stampMaterialIndexOnClone(state, super.getCloneItemStack(level, pos, state, includeData));
		}
	}

	private static class MatWallBlock extends WallBlock {
		MatWallBlock(BlockBehaviour.Properties properties) {
			super(properties);
			registerDefaultState(this.stateDefinition.any().setValue(MAT, 0));
		}

		@Override
		protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
			super.createBlockStateDefinition(builder);
			builder.add(MAT);
		}

		@Override
		protected List<ItemStack> getDrops(BlockState state, LootParams.Builder params) {
			return stampMaterialIndex(state, super.getDrops(state, params));
		}

		@Override
		public BlockState getStateForPlacement(BlockPlaceContext context) {
			return applyMatFromContext(super.getStateForPlacement(context), context);
		}

		@Override
		protected ItemStack getCloneItemStack(LevelReader level, BlockPos pos, BlockState state, boolean includeData) {
			return stampMaterialIndexOnClone(state, super.getCloneItemStack(level, pos, state, includeData));
		}
	}

	private static class MatFenceGateBlock extends FenceGateBlock {
		MatFenceGateBlock(WoodType type, BlockBehaviour.Properties properties) {
			super(type, properties);
			registerDefaultState(this.stateDefinition.any().setValue(MAT, 0));
		}

		@Override
		protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
			super.createBlockStateDefinition(builder);
			builder.add(MAT);
		}

		@Override
		protected List<ItemStack> getDrops(BlockState state, LootParams.Builder params) {
			return stampMaterialIndex(state, super.getDrops(state, params));
		}

		@Override
		public BlockState getStateForPlacement(BlockPlaceContext context) {
			return applyMatFromContext(super.getStateForPlacement(context), context);
		}

		@Override
		protected ItemStack getCloneItemStack(LevelReader level, BlockPos pos, BlockState state, boolean includeData) {
			return stampMaterialIndexOnClone(state, super.getCloneItemStack(level, pos, state, includeData));
		}
	}

	private static class MatDoorBlock extends DoorBlock {
		MatDoorBlock(BlockSetType type, BlockBehaviour.Properties properties) {
			super(type, properties);
			registerDefaultState(this.stateDefinition.any().setValue(MAT, 0));
		}

		@Override
		protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
			super.createBlockStateDefinition(builder);
			builder.add(MAT);
		}

		@Override
		protected List<ItemStack> getDrops(BlockState state, LootParams.Builder params) {
			return stampMaterialIndex(state, super.getDrops(state, params));
		}

		@Override
		public BlockState getStateForPlacement(BlockPlaceContext context) {
			return applyMatFromContext(super.getStateForPlacement(context), context);
		}

		@Override
		protected ItemStack getCloneItemStack(LevelReader level, BlockPos pos, BlockState state, boolean includeData) {
			return stampMaterialIndexOnClone(state, super.getCloneItemStack(level, pos, state, includeData));
		}
	}

	private static class MatTrapDoorBlock extends TrapDoorBlock {
		MatTrapDoorBlock(BlockSetType type, BlockBehaviour.Properties properties) {
			super(type, properties);
			registerDefaultState(this.stateDefinition.any().setValue(MAT, 0));
		}

		@Override
		protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
			super.createBlockStateDefinition(builder);
			builder.add(MAT);
		}

		@Override
		protected List<ItemStack> getDrops(BlockState state, LootParams.Builder params) {
			return stampMaterialIndex(state, super.getDrops(state, params));
		}

		@Override
		public BlockState getStateForPlacement(BlockPlaceContext context) {
			return applyMatFromContext(super.getStateForPlacement(context), context);
		}

		@Override
		protected ItemStack getCloneItemStack(LevelReader level, BlockPos pos, BlockState state, boolean includeData) {
			return stampMaterialIndexOnClone(state, super.getCloneItemStack(level, pos, state, includeData));
		}
	}

	private static class MatButtonBlock extends ButtonBlock {
		MatButtonBlock(BlockSetType type, int ticksToStayPressed, BlockBehaviour.Properties properties) {
			super(type, ticksToStayPressed, properties);
			registerDefaultState(this.stateDefinition.any().setValue(MAT, 0));
		}

		@Override
		protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
			super.createBlockStateDefinition(builder);
			builder.add(MAT);
		}

		@Override
		protected List<ItemStack> getDrops(BlockState state, LootParams.Builder params) {
			return stampMaterialIndex(state, super.getDrops(state, params));
		}

		@Override
		public BlockState getStateForPlacement(BlockPlaceContext context) {
			return applyMatFromContext(super.getStateForPlacement(context), context);
		}

		@Override
		protected ItemStack getCloneItemStack(LevelReader level, BlockPos pos, BlockState state, boolean includeData) {
			return stampMaterialIndexOnClone(state, super.getCloneItemStack(level, pos, state, includeData));
		}
	}

	private static class MatPressurePlateBlock extends PressurePlateBlock {
		MatPressurePlateBlock(BlockSetType type, BlockBehaviour.Properties properties) {
			super(type, properties);
			registerDefaultState(this.stateDefinition.any().setValue(MAT, 0));
		}

		@Override
		protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
			super.createBlockStateDefinition(builder);
			builder.add(MAT);
		}

		@Override
		protected List<ItemStack> getDrops(BlockState state, LootParams.Builder params) {
			return stampMaterialIndex(state, super.getDrops(state, params));
		}

		@Override
		public BlockState getStateForPlacement(BlockPlaceContext context) {
			return applyMatFromContext(super.getStateForPlacement(context), context);
		}

		@Override
		protected ItemStack getCloneItemStack(LevelReader level, BlockPos pos, BlockState state, boolean includeData) {
			return stampMaterialIndexOnClone(state, super.getCloneItemStack(level, pos, state, includeData));
		}
	}

	private static class MatLeavesBlock extends LeavesBlock {
		MatLeavesBlock(BlockBehaviour.Properties properties) {
			super(AmbientLeavesBlockSoundPlayer.noAmbientSound(), properties);
			registerDefaultState(defaultBlockState().setValue(MAT, 0));
		}

		@Override
		protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
			super.createBlockStateDefinition(builder);
			builder.add(MAT);
		}

		@Override
		protected List<ItemStack> getDrops(BlockState state, LootParams.Builder params) {
			return stampMaterialIndex(state, super.getDrops(state, params));
		}

		@Override
		public BlockState getStateForPlacement(BlockPlaceContext context) {
			return applyMatFromContext(super.getStateForPlacement(context), context);
		}

		@Override
		protected ItemStack getCloneItemStack(LevelReader level, BlockPos pos, BlockState state, boolean includeData) {
			return stampMaterialIndexOnClone(state, super.getCloneItemStack(level, pos, state, includeData));
		}
	}

	private static class MatSaplingBlock extends SaplingBlock {
		MatSaplingBlock(BlockBehaviour.Properties properties) {
			super(TreeGrower.OAK, properties);
			registerDefaultState(this.stateDefinition.any()
					.setValue(STAGE, 0)
					.setValue(MAT, 0));
		}

		@Override
		protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
			super.createBlockStateDefinition(builder);
			builder.add(MAT);
		}

		@Override
		public void advanceTree(ServerLevel level, BlockPos pos, BlockState state, RandomSource random) {
			int mat = state.getValue(MAT);
			int height = 4 + random.nextInt(3);
			if (!canGrowTree(level, pos, height + 2)) return;

			level.removeBlock(pos, false);
			for (int y = 0; y < height; y++) {
				placeLog(level, pos.above(y), mat, Direction.Axis.Y);
			}

			for (int y = height - 2; y <= height + 1; y++) {
				int radius = y >= height ? 1 : 2;
				for (int x = -radius; x <= radius; x++) {
					for (int z = -radius; z <= radius; z++) {
						if (Math.abs(x) == radius && Math.abs(z) == radius && random.nextBoolean()) continue;
						placeLeaves(level, pos.offset(x, y, z), mat);
					}
				}
			}
		}

		private static boolean canGrowTree(ServerLevel level, BlockPos pos, int height) {
			BlockState below = level.getBlockState(pos.below());
			if (!canGrowOn(below)) return false;
			for (int y = 0; y <= height; y++) {
				int radius = y < 2 ? 0 : 2;
				for (int x = -radius; x <= radius; x++) {
					for (int z = -radius; z <= radius; z++) {
						BlockPos check = pos.offset(x, y, z);
						if (check.equals(pos)) continue;
						BlockState state = level.getBlockState(check);
						if (!state.isAir() && !state.canBeReplaced()) {
							return false;
						}
					}
				}
			}
			return true;
		}

		private static boolean canGrowOn(BlockState state) {
			return state.is(BlockTags.DIRT)
					|| state.is(Blocks.GRASS_BLOCK)
					|| state.is(Blocks.MOSS_BLOCK)
					|| state.is(Blocks.MYCELIUM)
					|| state.is(Blocks.MUD)
					|| state.is(Blocks.CLAY);
		}

		private static void placeLog(ServerLevel level, BlockPos pos, int mat, Direction.Axis axis) {
			if (level.getBlockState(pos).canBeReplaced()) {
				level.setBlock(pos, LOG.defaultBlockState().setValue(MAT, mat).setValue(RotatedPillarBlock.AXIS, axis), 3);
			}
		}

		private static void placeLeaves(ServerLevel level, BlockPos pos, int mat) {
			BlockState existing = level.getBlockState(pos);
			if (existing.isAir() || existing.canBeReplaced()) {
				level.setBlock(pos, LEAVES.defaultBlockState()
						.setValue(MAT, MaterialAllocator.primaryLeavesForWood(mat))
						.setValue(LeavesBlock.DISTANCE, 1)
						.setValue(LeavesBlock.PERSISTENT, false)
						.setValue(LeavesBlock.WATERLOGGED, false), 3);
			}
		}

		@Override
		protected List<ItemStack> getDrops(BlockState state, LootParams.Builder params) {
			return stampMaterialIndex(state, super.getDrops(state, params));
		}

		@Override
		public BlockState getStateForPlacement(BlockPlaceContext context) {
			return applyMatFromContext(super.getStateForPlacement(context), context);
		}

		@Override
		protected ItemStack getCloneItemStack(LevelReader level, BlockPos pos, BlockState state, boolean includeData) {
			return stampMaterialIndexOnClone(state, super.getCloneItemStack(level, pos, state, includeData));
		}
	}
}
