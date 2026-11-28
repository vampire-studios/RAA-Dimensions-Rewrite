package net.vampirestudios.geogenesis_dimensions;

import java.util.EnumSet;
import java.util.Objects;
import java.util.Set;

/**
 * Immutable terrain topology and trait selection for one generated dimension.
 */
public record TerrainSelection(TerrainShape shape, Set<TerrainTrait> traits) {

	private static final Set<TerrainTrait> RELIEF = EnumSet.of(
			TerrainTrait.FLAT,
			TerrainTrait.ROLLING,
			TerrainTrait.HILLY,
			TerrainTrait.HIGHLAND,
			TerrainTrait.MOUNTAINOUS
	);

	public TerrainSelection {
		Objects.requireNonNull(shape, "shape");
		Objects.requireNonNull(traits, "traits");
		traits = Set.copyOf(traits);

		long reliefCount = traits.stream().filter(RELIEF::contains).count();
		if (reliefCount > 1) {
			throw new IllegalArgumentException("A terrain selection may only have one relief trait: " + traits);
		}
		if (traits.contains(TerrainTrait.SMOOTH) && traits.contains(TerrainTrait.JAGGED)) {
			throw new IllegalArgumentException("SMOOTH and JAGGED are mutually exclusive");
		}
		if (traits.contains(TerrainTrait.SPARSE) && traits.contains(TerrainTrait.DENSE)) {
			throw new IllegalArgumentException("SPARSE and DENSE are mutually exclusive");
		}
		if (traits.contains(TerrainTrait.CONTINENTAL) && traits.contains(TerrainTrait.ARCHIPELAGIC)) {
			throw new IllegalArgumentException("CONTINENTAL and ARCHIPELAGIC are mutually exclusive");
		}
	}

	public boolean has(TerrainTrait trait) {
		return traits.contains(trait);
	}

	public WorldArchetype archetype() {
		return WorldArchetype.classify(shape, traits);
	}
}