package net.vampirestudios.geogenesis_dimensions.structure;

/**
 * Landmark placement groups. Every group is one structure set, so a candidate position picks
 * one landmark from the group instead of every landmark trying to generate on its own.
 */
public enum PlacementGroup {
	MINOR("minor_landmarks", 18, 8),
	MEDIUM("landmarks", 34, 14),
	MAJOR("major_landmarks", 52, 24),
	TOPOLOGY("topology_landmarks", 34, 15),
	COASTAL_RIVER("coastal_river_landmarks", 26, 12),
	OCEANIC("oceanic_landmarks", 34, 15),
	ALPINE_VOLCANIC("alpine_volcanic_landmarks", 30, 13),
	CLIMATE("climate_landmarks", 32, 14),
	WETLAND_FOREST("wetland_forest_landmarks", 28, 12),
	EXOTIC("exotic_landmarks", 34, 15),
	MEGASTRUCTURE("megastructure_rooms", 26, 12),
	PORTAL_RELAY("portal_relays", 64, 28),
	CIVILIZATION_OUTPOST("civilization_outposts", 40, 18),
	CIVILIZATION_CENTER("civilization_centers", 68, 30),
	CIVILIZATION_FRONTIER("civilization_frontier", 36, 16),
	CIVILIZATION_ARCANE("civilization_arcane", 56, 24),
	CIVILIZATION_RUIN("civilization_ruins", 44, 18);

	private final String path;
	private final int spacing;
	private final int separation;

	PlacementGroup(String path, int spacing, int separation) {
		this.path = path;
		this.spacing = spacing;
		this.separation = separation;
	}

	public String path() {
		return path;
	}

	public int spacing() {
		return spacing;
	}

	public int separation() {
		return separation;
	}
}
