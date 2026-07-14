package net.vampirestudios.geogenesis_dimensions.block;

import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockBehaviour;

/**
 * The {@link PortalMechanism#SHRINE} mechanism's single activation block - no frame, no
 * sockets, no lighting step. Right-clicking it while holding a {@code PortalKeyItem}
 * teleports immediately to that key's target (handled in
 * {@code PortalActivationHandler}, not here).
 */
public class ShrinePortalBlock extends Block {

	public ShrinePortalBlock(BlockBehaviour.Properties properties) {
		super(properties);
	}
}
