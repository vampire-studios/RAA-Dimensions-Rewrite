package net.vampirestudios.geogenesis_dimensions.structure;

import java.util.List;
import java.util.Objects;

/** A single-piece landmark: its placement group, weight, reach, terrain adaptation and templates. */
public record LandmarkDefinition(
		String name,
		String folder,
		PlacementGroup group,
		int weight,
		int maxDistance,
		TerrainAdaptation terrainAdaptation,
		String step,
		String heightmap,
		int startHeight,
		List<StructureJson.SpawnOverride> spawnOverrides,
		List<LandmarkVariant> variants
) {
	public static final String DEFAULT_STEP = "surface_structures";
	public static final String DEFAULT_HEIGHTMAP = "OCEAN_FLOOR_WG";

	public LandmarkDefinition {
		Objects.requireNonNull(name, "name");
		Objects.requireNonNull(folder, "folder");
		Objects.requireNonNull(group, "group");
		Objects.requireNonNull(terrainAdaptation, "terrainAdaptation");
		Objects.requireNonNull(step, "step");
		spawnOverrides = spawnOverrides == null ? List.of() : List.copyOf(spawnOverrides);
		variants = List.copyOf(Objects.requireNonNull(variants, "variants"));

		if (name.isBlank()) {
			throw new IllegalArgumentException("Structure name cannot be blank");
		}
		if (folder.isBlank()) {
			throw new IllegalArgumentException("Structure folder cannot be blank");
		}
		if (step.isBlank()) {
			throw new IllegalArgumentException("Structure generation step cannot be blank");
		}
		if (weight < 1) {
			throw new IllegalArgumentException("weight must be positive");
		}
		if (maxDistance < 1 || maxDistance + terrainAdaptation.padding() > 128) {
			throw new IllegalArgumentException("maxDistance plus terrain adaptation must be between 1 and 128");
		}
		if (variants.isEmpty()) {
			throw new IllegalArgumentException("A structure must define at least one template variant");
		}
		if (variants.stream().map(LandmarkVariant::suffix).distinct().count() != variants.size()) {
			throw new IllegalArgumentException("Structure variants must use unique suffixes: " + name);
		}
	}

	public static LandmarkDefinition of(
			String name,
			String folder,
			PlacementGroup group,
			int weight,
			int maxDistance,
			TerrainAdaptation terrainAdaptation,
			List<LandmarkVariant> variants
	) {
		return new LandmarkDefinition(
				name, folder, group, weight, maxDistance, terrainAdaptation,
				DEFAULT_STEP, DEFAULT_HEIGHTMAP, 0, List.of(), variants
		);
	}

	public static LandmarkDefinition of(
			String name,
			String folder,
			PlacementGroup group,
			int weight,
			int maxDistance,
			TerrainAdaptation terrainAdaptation,
			String step,
			String heightmap,
			int startHeight,
			List<LandmarkVariant> variants
	) {
		return new LandmarkDefinition(
				name, folder, group, weight, maxDistance, terrainAdaptation,
				step, heightmap, startHeight, List.of(), variants
		);
	}

	/** Returns a copy of this definition with a different generation step, heightmap (or null for absolute Y), and start height. */
	public LandmarkDefinition withPlacement(String step, String heightmap, int startHeight) {
		return new LandmarkDefinition(
				name, folder, group, weight, maxDistance, terrainAdaptation,
				step, heightmap, startHeight, spawnOverrides, variants
		);
	}

	/** Returns a copy of this definition with custom mob {@code spawn_overrides}. */
	public LandmarkDefinition withSpawnOverrides(StructureJson.SpawnOverride... overrides) {
		return new LandmarkDefinition(
				name, folder, group, weight, maxDistance, terrainAdaptation,
				step, heightmap, startHeight, List.of(overrides), variants
		);
	}
}
