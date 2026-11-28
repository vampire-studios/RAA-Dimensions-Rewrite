package net.vampirestudios.geogenesis_dimensions.block;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.InsideBlockEffectApplier;
import net.minecraft.world.entity.Relative;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.ScheduledTickAccess;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.Portal;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.EnumProperty;
import net.minecraft.world.level.block.state.properties.IntegerProperty;
import net.minecraft.world.level.portal.TeleportTransition;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;
import net.vampirestudios.geogenesis_dimensions.PortalAttachments;
import org.jspecify.annotations.Nullable;

import static net.vampirestudios.geogenesis_dimensions.GeogenesisDimensions.MOD_ID;

/**
 * Dimensional portal fill block supporting all 3 orientations:
 * <ul>
 *   <li>{@code AXIS = X}: vertical East-West frame portal (cascading break on frame loss).</li>
 *   <li>{@code AXIS = Z}: vertical North-South frame portal (cascading break on frame loss).</li>
 *   <li>{@code AXIS = Y}: flat horizontal portal used by Ring portals &amp; Pool Ritual portals.</li>
 * </ul>
 */
public class DimensionalPortalBlock extends Block implements Portal {

	public static final EnumProperty<Direction.Axis> AXIS = BlockStateProperties.AXIS;
	public static final IntegerProperty PORTAL_INDEX = IntegerProperty.create("portal_index", 0, 254);

	private static final VoxelShape X_AXIS_SHAPE = Block.box(0.0, 0.0, 6.0, 16.0, 16.0, 10.0);
	private static final VoxelShape Z_AXIS_SHAPE = Block.box(6.0, 0.0, 0.0, 10.0, 16.0, 16.0);
	private static final VoxelShape Y_AXIS_SHAPE = Block.box(0.0, 4.0, 0.0, 16.0, 12.0, 16.0);

	public DimensionalPortalBlock(BlockBehaviour.Properties properties) {
		super(properties);
		this.registerDefaultState(this.stateDefinition.any()
				.setValue(AXIS, Direction.Axis.X)
				.setValue(PORTAL_INDEX, 0));
	}

	@Override
	protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
		builder.add(AXIS, PORTAL_INDEX);
	}

	@Override
	protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
		return switch (state.getValue(AXIS)) {
			case Z -> Z_AXIS_SHAPE;
			case Y -> Y_AXIS_SHAPE;
			case X -> X_AXIS_SHAPE;
		};
	}

	@Override
	protected BlockState updateShape(
			BlockState state,
			LevelReader level,
			ScheduledTickAccess ticks,
			BlockPos pos,
			Direction direction,
			BlockPos neighborPos,
			BlockState neighborState,
			RandomSource random
	) {
		Direction.Axis portalAxis = state.getValue(AXIS);
		// Vertical frames (X or Z) extinguish cleanly if any structural neighbor in the frame plane breaks
		if (portalAxis != Direction.Axis.Y) {
			Direction.Axis dirAxis = direction.getAxis();
			boolean inPlane = (dirAxis == Direction.Axis.Y) || (dirAxis == portalAxis);
			if (inPlane
					&& !neighborState.is(this)
					&& !PortalFrameShape.isValidFrameBlock(level, neighborPos, neighborState)) {
				return Blocks.AIR.defaultBlockState();
			}
		}
		return super.updateShape(state, level, ticks, pos, direction, neighborPos, neighborState, random);
	}

	@Override
	protected void entityInside(BlockState state, Level level, BlockPos pos, Entity entity,
			InsideBlockEffectApplier effectApplier, boolean isPrecise) {
		if (entity.canUsePortal(false)) {
			entity.setAsInsidePortal(this, pos);
		}
	}

	@Override
	public @Nullable TeleportTransition getPortalDestination(ServerLevel currentLevel, Entity entity, BlockPos portalEntryPos) {
		ResourceKey<Level> currentDim = currentLevel.dimension();
		boolean inGeneratedDimension = currentDim.identifier().getNamespace().equals(MOD_ID);

		if (inGeneratedDimension) {
			return returnToOverworld(currentLevel, entity);
		} else {
			BlockState state = currentLevel.getBlockState(portalEntryPos);
			int portalIndex = state.hasProperty(PORTAL_INDEX) ? state.getValue(PORTAL_INDEX) : 0;
			return travelToGeneratedDimension(currentLevel, entity, portalEntryPos, portalIndex);
		}
	}

	private @Nullable TeleportTransition returnToOverworld(ServerLevel currentLevel, Entity entity) {
		ServerLevel overworld = currentLevel.getServer().getLevel(Level.OVERWORLD);
		if (overworld == null) return null;

		BlockPos returnPos = PortalAttachments.getReturnPosition(overworld, entity, currentLevel.dimension());
		if (returnPos == null) {
			returnPos = overworld.getRespawnData().pos();
		}

		Vec3 target = Vec3.atBottomCenterOf(returnPos).add(0.0, 0.2, 0.0);
		return new TeleportTransition(overworld, target, Vec3.ZERO, entity.getYRot(), entity.getXRot(),
				Relative.union(Relative.ROTATION), TeleportTransition.PLAY_PORTAL_SOUND);
	}

	private @Nullable TeleportTransition travelToGeneratedDimension(ServerLevel currentLevel, Entity entity, BlockPos portalEntryPos, int portalIndex) {
		ResourceKey<Level> targetDim = PortalAttachments.getTargetForPortalIndex(currentLevel, portalIndex);
		if (targetDim == null) return null;

		ServerLevel targetLevel = currentLevel.getServer().getLevel(targetDim);
		if (targetLevel == null) return null;

		if (currentLevel.dimension() == Level.OVERWORLD) {
			PortalAttachments.setReturnPosition(currentLevel, entity, targetDim, portalEntryPos);
		}
		PortalAttachments.markDiscovered(currentLevel, portalIndex);

		String label = PortalAttachments.getLabelForPortalIndex(currentLevel, portalIndex);
		BlockPos spawnPos = PortalReturnPlacer.resolveArrival(targetLevel);
		Vec3 target = Vec3.atBottomCenterOf(spawnPos);
		return new TeleportTransition(targetLevel, target, Vec3.ZERO, entity.getYRot(), entity.getXRot(),
				Relative.union(Relative.ROTATION),
				TeleportTransition.PLAY_PORTAL_SOUND.then(e -> {
					PortalReturnPlacer.ensureReturnPortalPlaced(targetLevel, spawnPos);
					if (e instanceof ServerPlayer sp) {
						sp.sendSystemMessage(Component.translatable("message." + MOD_ID + ".portal.entered", label), false);
					}
				}));
	}

	@Override
	public Portal.Transition getLocalTransition() {
		return Portal.Transition.CONFUSION;
	}

	@Override
	public void animateTick(BlockState state, Level level, BlockPos pos, RandomSource random) {
		if (random.nextInt(100) == 0) {
			level.playLocalSound(pos.getX() + 0.5, pos.getY() + 0.5, pos.getZ() + 0.5,
					net.minecraft.sounds.SoundEvents.PORTAL_AMBIENT, net.minecraft.sounds.SoundSource.BLOCKS,
					0.5F, random.nextFloat() * 0.4F + 0.8F, false);
		}
		for (int i = 0; i < 4; i++) {
			double x = pos.getX() + random.nextDouble();
			double y = pos.getY() + random.nextDouble();
			double z = pos.getZ() + random.nextDouble();
			double xa = (random.nextFloat() - 0.5) * 0.5;
			double ya = (random.nextFloat() - 0.5) * 0.5;
			double za = (random.nextFloat() - 0.5) * 0.5;
			level.addParticle(ParticleTypes.PORTAL, x, y, z, xa, ya, za);
		}
	}
}
