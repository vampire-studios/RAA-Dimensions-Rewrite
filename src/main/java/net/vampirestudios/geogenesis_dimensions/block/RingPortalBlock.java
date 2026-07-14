package net.vampirestudios.geogenesis_dimensions.block;

import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BooleanProperty;

/**
 * A single socket in the {@link PortalMechanism#RING} mechanism's fixed
 * {@link RingShape}. Filling behavior lives in {@code PortalActivationHandler}, not
 * here - this class is just the block + its {@code filled} state.
 */
public class RingPortalBlock extends Block {

	public static final BooleanProperty FILLED = BooleanProperty.create("filled");

	public RingPortalBlock(BlockBehaviour.Properties properties) {
		super(properties);
		registerDefaultState(this.stateDefinition.any().setValue(FILLED, false));
	}

	@Override
	protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
		super.createBlockStateDefinition(builder);
		builder.add(FILLED);
	}
}
