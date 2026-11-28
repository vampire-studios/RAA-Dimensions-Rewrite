package net.vampirestudios.geogenesis_dimensions.structure;

/** Vanilla structure terrain adaptation modes, by their serialized names. */
public enum TerrainAdaptation {
	NONE("none"),
	BURY("bury"),
	BEARD_THIN("beard_thin"),
	BEARD_BOX("beard_box"),
	ENCAPSULATE("encapsulate");

	private final String serializedName;

	TerrainAdaptation(String serializedName) {
		this.serializedName = serializedName;
	}

	public String serializedName() {
		return serializedName;
	}

	/** Extra horizontal reach the terrain adaptation adds; vanilla caps reach plus this at 128. */
	public int padding() {
		return this == NONE ? 0 : 12;
	}
}
