package net.vampirestudios.geogenesis_dimensions.block;

import net.fabricmc.fabric.api.object.builder.v1.block.type.BlockSetTypeBuilder;
import net.fabricmc.fabric.api.object.builder.v1.block.type.WoodTypeBuilder;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.BlockTags;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.ButtonBlock;
import net.minecraft.world.level.block.DoorBlock;
import net.minecraft.world.level.block.FenceBlock;
import net.minecraft.world.level.block.FenceGateBlock;
import net.minecraft.world.level.block.LeavesBlock;
import net.minecraft.world.level.block.PressurePlateBlock;
import net.minecraft.world.level.block.RotatedPillarBlock;
import net.minecraft.world.level.block.SaplingBlock;
import net.minecraft.world.level.block.SlabBlock;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.StairBlock;
import net.minecraft.world.level.block.TrapDoorBlock;
import net.minecraft.world.level.block.WallBlock;
import net.minecraft.world.level.block.grower.TreeGrower;
import net.minecraft.world.level.block.sounds.AmbientLeavesBlockSoundPlayer;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockSetType;
import net.minecraft.world.level.block.state.properties.WoodType;
import net.vampirestudios.geogenesis_dimensions.material.MaterialDefinition;
import net.vampirestudios.geogenesis_dimensions.registry.MaterialRegistryHandles;

import static net.vampirestudios.geogenesis_dimensions.GeogenesisDimensions.modId;

/**
 * Per-material block classes, ported from RAA-Materials' RRE-based registration
 * rewrite: instead of one shared {@code Block} per shape carrying a {@code mat}
 * blockstate property, every generated material gets real blocks of its own,
 * registered at world-load time by
 * {@link net.vampirestudios.geogenesis_dimensions.registry.MaterialRegistryEntries}
 * through the runtime-registry-extensions library. Each class just pins its
 * {@link MaterialDefinition} (via {@link MaterialBound}) so tint providers, creative
 * tabs, and the RRE cleanup pass can resolve which material a block belongs to.
 */
public final class ParametricMaterialBlocks {

	public static WoodType WOOD_TYPE;
	public static BlockSetType BLOCK_SET_TYPE;

	private ParametricMaterialBlocks() {}

	public static void init() {
		BLOCK_SET_TYPE = new BlockSetTypeBuilder().register(modId("material"));
		WOOD_TYPE = new WoodTypeBuilder().register(modId("material"), BLOCK_SET_TYPE);
	}

	public static BlockBehaviour.Properties stoneProps() {
		return BlockBehaviour.Properties.of().strength(1.5F, 6.0F).sound(SoundType.STONE).requiresCorrectToolForDrops();
	}

	public static BlockBehaviour.Properties woodProps() {
		return BlockBehaviour.Properties.of().strength(2.0F, 3.0F).sound(SoundType.WOOD).ignitedByLava();
	}

	public static BlockBehaviour.Properties leavesProps() {
		return BlockBehaviour.Properties.of().strength(0.2F).sound(SoundType.GRASS).noOcclusion()
				.isValidSpawn((state, level, pos, type) -> false)
				.isSuffocating((state, level, pos) -> false)
				.isViewBlocking((state, level, pos) -> false)
				.ignitedByLava();
	}

	public static BlockBehaviour.Properties saplingProps() {
		return BlockBehaviour.Properties.of().strength(0.0F).sound(SoundType.GRASS).noCollision().randomTicks().noOcclusion();
	}

	// ---------------------------------------------------------------------
	// Thin definition-carrying subclasses, one per vanilla shape family
	// ---------------------------------------------------------------------

	public static class MaterialBlock extends Block implements MaterialBound {
		private final MaterialDefinition definition;

		public MaterialBlock(BlockBehaviour.Properties properties, MaterialDefinition definition) {
			super(properties);
			this.definition = definition;
		}

		@Override
		public MaterialDefinition definition() {
			return definition;
		}
	}

	public static class MaterialPillarBlock extends RotatedPillarBlock implements MaterialBound {
		private final MaterialDefinition definition;

		public MaterialPillarBlock(BlockBehaviour.Properties properties, MaterialDefinition definition) {
			super(properties);
			this.definition = definition;
		}

		@Override
		public MaterialDefinition definition() {
			return definition;
		}
	}

	public static class MaterialStairBlock extends StairBlock implements MaterialBound {
		private final MaterialDefinition definition;

		public MaterialStairBlock(BlockState baseState, BlockBehaviour.Properties properties, MaterialDefinition definition) {
			super(baseState, properties);
			this.definition = definition;
		}

		@Override
		public MaterialDefinition definition() {
			return definition;
		}
	}

	public static class MaterialSlabBlock extends SlabBlock implements MaterialBound {
		private final MaterialDefinition definition;

		public MaterialSlabBlock(BlockBehaviour.Properties properties, MaterialDefinition definition) {
			super(properties);
			this.definition = definition;
		}

		@Override
		public MaterialDefinition definition() {
			return definition;
		}
	}

	public static class MaterialWallBlock extends WallBlock implements MaterialBound {
		private final MaterialDefinition definition;

		public MaterialWallBlock(BlockBehaviour.Properties properties, MaterialDefinition definition) {
			super(properties);
			this.definition = definition;
		}

		@Override
		public MaterialDefinition definition() {
			return definition;
		}
	}

	public static class MaterialFenceBlock extends FenceBlock implements MaterialBound {
		private final MaterialDefinition definition;

		public MaterialFenceBlock(BlockBehaviour.Properties properties, MaterialDefinition definition) {
			super(properties);
			this.definition = definition;
		}

		@Override
		public MaterialDefinition definition() {
			return definition;
		}
	}

	public static class MaterialFenceGateBlock extends FenceGateBlock implements MaterialBound {
		private final MaterialDefinition definition;

		public MaterialFenceGateBlock(WoodType type, BlockBehaviour.Properties properties, MaterialDefinition definition) {
			super(type, properties);
			this.definition = definition;
		}

		@Override
		public MaterialDefinition definition() {
			return definition;
		}
	}

	public static class MaterialDoorBlock extends DoorBlock implements MaterialBound {
		private final MaterialDefinition definition;

		public MaterialDoorBlock(BlockSetType type, BlockBehaviour.Properties properties, MaterialDefinition definition) {
			super(type, properties);
			this.definition = definition;
		}

		@Override
		public MaterialDefinition definition() {
			return definition;
		}
	}

	public static class MaterialTrapDoorBlock extends TrapDoorBlock implements MaterialBound {
		private final MaterialDefinition definition;

		public MaterialTrapDoorBlock(BlockSetType type, BlockBehaviour.Properties properties, MaterialDefinition definition) {
			super(type, properties);
			this.definition = definition;
		}

		@Override
		public MaterialDefinition definition() {
			return definition;
		}
	}

	public static class MaterialButtonBlock extends ButtonBlock implements MaterialBound {
		private final MaterialDefinition definition;

		public MaterialButtonBlock(BlockSetType type, int ticksToStayPressed, BlockBehaviour.Properties properties, MaterialDefinition definition) {
			super(type, ticksToStayPressed, properties);
			this.definition = definition;
		}

		@Override
		public MaterialDefinition definition() {
			return definition;
		}
	}

	public static class MaterialPressurePlateBlock extends PressurePlateBlock implements MaterialBound {
		private final MaterialDefinition definition;

		public MaterialPressurePlateBlock(BlockSetType type, BlockBehaviour.Properties properties, MaterialDefinition definition) {
			super(type, properties);
			this.definition = definition;
		}

		@Override
		public MaterialDefinition definition() {
			return definition;
		}
	}

	public static class MaterialLeavesBlock extends LeavesBlock implements MaterialBound {
		private final MaterialDefinition definition;

		public MaterialLeavesBlock(BlockBehaviour.Properties properties, MaterialDefinition definition) {
			super(AmbientLeavesBlockSoundPlayer.noAmbientSound(), properties);
			this.definition = definition;
		}

		@Override
		public MaterialDefinition definition() {
			return definition;
		}
	}

	/**
	 * Grows a small hand-placed tree from this material's own log/leaves blocks,
	 * resolved live through {@link MaterialRegistryHandles} (the leaves material is a
	 * separate roster entry registered after the wood, so it can't be captured at
	 * construction time).
	 */
	public static class MaterialSaplingBlock extends SaplingBlock implements MaterialBound {
		private final MaterialDefinition definition;

		public MaterialSaplingBlock(BlockBehaviour.Properties properties, MaterialDefinition definition) {
			super(TreeGrower.OAK, properties);
			this.definition = definition;
		}

		@Override
		public MaterialDefinition definition() {
			return definition;
		}

		@Override
		public void advanceTree(ServerLevel level, BlockPos pos, BlockState state, RandomSource random) {
			Block log = MaterialRegistryHandles.block(MaterialDefinition.Family.WOOD, definition.index(), MaterialShape.LOG).orElse(null);
			Block leaves = MaterialRegistryHandles.block(MaterialDefinition.Family.LEAVES, definition.linkedIndex(), MaterialShape.LEAVES).orElse(null);
			if (log == null || leaves == null) return;

			int height = 4 + random.nextInt(3);
			if (!canGrowTree(level, pos, height + 2)) return;

			level.removeBlock(pos, false);
			for (int y = 0; y < height; y++) {
				placeLog(level, pos.above(y), log);
			}

			for (int y = height - 2; y <= height + 1; y++) {
				int radius = y >= height ? 1 : 2;
				for (int x = -radius; x <= radius; x++) {
					for (int z = -radius; z <= radius; z++) {
						if (Math.abs(x) == radius && Math.abs(z) == radius && random.nextBoolean()) continue;
						placeLeaves(level, pos.offset(x, y, z), leaves);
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

		private static void placeLog(ServerLevel level, BlockPos pos, Block log) {
			if (level.getBlockState(pos).canBeReplaced()) {
				level.setBlock(pos, log.defaultBlockState().setValue(RotatedPillarBlock.AXIS, Direction.Axis.Y), 3);
			}
		}

		private static void placeLeaves(ServerLevel level, BlockPos pos, Block leaves) {
			BlockState existing = level.getBlockState(pos);
			if (existing.isAir() || existing.canBeReplaced()) {
				level.setBlock(pos, leaves.defaultBlockState()
						.setValue(LeavesBlock.DISTANCE, 1)
						.setValue(LeavesBlock.PERSISTENT, false)
						.setValue(LeavesBlock.WATERLOGGED, false), 3);
			}
		}
	}
}
