package net.vampirestudios.geogenesis_dimensions.block;

import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.InsideBlockEffectApplier;
import net.minecraft.world.entity.Relative;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Portal;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.IntegerProperty;
import net.minecraft.world.level.portal.TeleportTransition;
import net.minecraft.world.phys.Vec3;
import net.vampirestudios.geogenesis_dimensions.PortalAttachments;
import org.jspecify.annotations.Nullable;

import static net.vampirestudios.geogenesis_dimensions.GeogenesisDimensions.MOD_ID;

/**
 * The "inside the portal" fill block, modeled on vanilla's {@code NetherPortalBlock}
 * but deliberately simplified: our frame is always a fixed shape (not vanilla's
 * arbitrary-rectangle obsidian frames), and the target position on both sides is
 * always a known, remembered point rather than something found/created via a
 * PortalForcer-style search - see {@link PortalAttachments} for where that state
 * lives. No frame-break auto-despawn (vanilla's {@code updateShape} override) in v1.
 */
public class DimensionalPortalBlock extends Block implements Portal {

	/** Which generated dimension this specific portal instance was activated for (see {@link PortalAttachments}). */
	public static final IntegerProperty PORTAL_INDEX = IntegerProperty.create("portal_index", 0, 254);

	public DimensionalPortalBlock(BlockBehaviour.Properties properties) {
		super(properties);
		this.registerDefaultState(this.stateDefinition.any().setValue(PORTAL_INDEX, 0));
	}

	@Override
	protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
		builder.add(PORTAL_INDEX);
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

		BlockPos returnPos = PortalAttachments.getReturnPosition(overworld, currentLevel.dimension());
		if (returnPos == null) {
			returnPos = overworld.getRespawnData().pos();
		}

		Vec3 target = Vec3.atBottomCenterOf(returnPos).add(0.5, 0.0, 0.0);
		return new TeleportTransition(overworld, target, Vec3.ZERO, entity.getYRot(), entity.getXRot(),
				Relative.union(Relative.ROTATION), TeleportTransition.PLAY_PORTAL_SOUND);
	}

	private @Nullable TeleportTransition travelToGeneratedDimension(ServerLevel currentLevel, Entity entity, BlockPos portalEntryPos, int portalIndex) {
		ResourceKey<Level> targetDim = PortalAttachments.getTargetForPortalIndex(currentLevel, portalIndex);
		if (targetDim == null) return null;

		ServerLevel targetLevel = currentLevel.getServer().getLevel(targetDim);
		if (targetLevel == null) return null;

		// Remember where to send the player back to, keyed by the dimension they're entering.
		if (currentLevel.dimension() == Level.OVERWORLD) {
			PortalAttachments.setReturnPosition(currentLevel, targetDim, portalEntryPos);
		}

		BlockPos spawnPos = PortalAttachments.DIMENSION_SPAWN_POS;
		Vec3 target = Vec3.atBottomCenterOf(spawnPos).add(0.5, 0.0, 0.5);
		return new TeleportTransition(targetLevel, target, Vec3.ZERO, entity.getYRot(), entity.getXRot(),
				Relative.union(Relative.ROTATION),
				TeleportTransition.PLAY_PORTAL_SOUND.then(e -> PortalReturnPlacer.ensureReturnPortalPlaced(targetLevel, spawnPos)));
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
