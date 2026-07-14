package net.vampirestudios.geogenesis_dimensions.block;

/**
 * Which of the three portal activation mechanisms a given dimension rolled - randomly
 * per dimension (via that dimension's own seed), not tied to its profile/theme. Reworks
 * Phase 5's single fixed-rectangle-frame design, which the user called out as boring.
 */
public enum PortalMechanism {
	/** Build one of the 7 existing frame skins, then activate it by right-clicking with that dimension's key. */
	FRAME,
	/** A fixed ring of sockets; fill every socket with the dimension's key item to auto-activate. */
	RING,
	/** A single block; right-click while holding the dimension's key to teleport immediately. */
	SHRINE;

	public static PortalMechanism random(java.util.Random r) {
		return values()[r.nextInt(values().length)];
	}
}
