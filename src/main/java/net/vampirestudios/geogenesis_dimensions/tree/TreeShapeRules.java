package net.vampirestudios.geogenesis_dimensions.tree;

/**
 * Shared size rules for Geogenesis trunk and foliage placers, so every custom tree keeps a visible
 * bare trunk and never generates leaves too far from a log (vanilla leaves decay at distance 7).
 */
final class TreeShapeRules {

	/** Log blocks that stay uncovered at the base of every trunk. */
	static final int MIN_BARE_TRUNK = 2;

	/**
	 * Largest taxicab distance from a leaf to the nearest log (vanilla decays leaves at 7; this keeps a
	 * margin and matches {@code LeafSupportDecorator}'s default). Measured against the log right under a
	 * foliage attachment, which is always where the trunk or branch tip ends.
	 */
	static final int MAX_LEAF_REACH = 5;

	private TreeShapeRules() {
	}

	/** True when a leaf at offset ({@code dx}, {@code y}, {@code dz}) from an attachment could decay. */
	static boolean beyondLeafReach(int dx, int y, int dz) {
		return Math.abs(dx) + Math.abs(dz) + Math.abs(y + 1) > MAX_LEAF_REACH;
	}

	/** True outside a rounded disc of the given radius (smoother than vanilla's square rows). */
	static boolean outsideRoundedDisc(int dx, int dz, int radius) {
		return dx * dx + dz * dz > radius * radius + radius;
	}

	/** True on the outermost ring of a rounded disc of the given radius. */
	static boolean onDiscRim(int dx, int dz, int radius) {
		if (radius <= 0) return dx == 0 && dz == 0;
		int distSq = dx * dx + dz * dz;
		int inner = (radius - 1) * (radius - 1) + (radius - 1);
		return distSq > inner && !outsideRoundedDisc(dx, dz, radius);
	}
}
