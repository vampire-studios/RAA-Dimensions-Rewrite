package net.vampirestudios.geogenesis_dimensions.block;

import net.vampirestudios.geogenesis_dimensions.material.MaterialDefinition;

/**
 * Marker for every runtime-registered per-material block. Used by the RRE loader to
 * drop stale entries from {@code Item.BY_BLOCK} between world loads (ported from
 * RAA-Materials' {@code MaterialBound}), and by client tint providers / creative tabs
 * to resolve which material a registered block belongs to.
 */
public interface MaterialBound {
	MaterialDefinition definition();
}
