package net.vampirestudios.geogenesis_dimensions.structure;

import java.util.Objects;
import java.util.function.Function;

/** One weighted template of a landmark; the empty suffix is the landmark's base template. */
public record LandmarkVariant(
		String suffix,
		int weight,
		Function<StructurePalette, byte[]> factory
) {
	public LandmarkVariant {
		Objects.requireNonNull(suffix, "suffix");
		Objects.requireNonNull(factory, "factory");

		if (!suffix.isEmpty() && !suffix.matches("[a-z0-9_/-]+")) {
			throw new IllegalArgumentException("Invalid structure variant suffix: " + suffix);
		}
		if (weight < 1) {
			throw new IllegalArgumentException("Variant weight must be positive");
		}
	}

	public static LandmarkVariant of(String suffix, int weight, Function<StructurePalette, byte[]> factory) {
		return new LandmarkVariant(suffix, weight, factory);
	}

	String templateName(String dimensionPath) {
		return suffix.isEmpty() ? dimensionPath : dimensionPath + "_" + suffix;
	}
}
