package net.vampirestudios.geogenesis_dimensions.api;

import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.level.Level;
import net.vampirestudios.geogenesis_dimensions.CivilizationSystem;
import net.vampirestudios.geogenesis_dimensions.TerrainShape;
import net.vampirestudios.geogenesis_dimensions.TerrainTrait;
import net.vampirestudios.geogenesis_dimensions.WorldArchetype;
import net.vampirestudios.geogenesis_dimensions.environment.DimensionEnvironment;

import java.util.List;
import java.util.Objects;
import java.util.Set;

/**
 * Immutable metadata snapshot for one runtime-generated dimension.
 *
 * <p>Exposed through {@link GeneratedDimensionCatalog} so companion mods (such as
 * RAA-Materials) can generate per-dimension ores, crystals, loot, or compat features
 * targeting {@link #biomeTag()} and matching the dimension's archetype, hazards, and stone palette.</p>
 */
public record GeneratedDimensionMetadata(
		ResourceKey<Level> dimensionKey,
		String dimensionPath,
		String displayName,
		int portalIndex,
		Identifier biomeTag,
		List<Identifier> biomeIds,
		WorldArchetype archetype,
		TerrainShape terrainShape,
		Set<TerrainTrait> terrainTraits,
		DimensionEnvironment.Effects environmentEffects,
		CivilizationSystem.History civilizationHistory,
		Identifier primaryStoneId,
		Identifier deepStoneId,
		List<Identifier> stoneBlockIds,
		List<Identifier> woodLogIds
) {
	public GeneratedDimensionMetadata {
		Objects.requireNonNull(dimensionKey, "dimensionKey");
		Objects.requireNonNull(dimensionPath, "dimensionPath");
		Objects.requireNonNull(displayName, "displayName");
		Objects.requireNonNull(biomeTag, "biomeTag");
		biomeIds = List.copyOf(Objects.requireNonNull(biomeIds, "biomeIds"));
		Objects.requireNonNull(archetype, "archetype");
		Objects.requireNonNull(terrainShape, "terrainShape");
		terrainTraits = Set.copyOf(Objects.requireNonNull(terrainTraits, "terrainTraits"));
		Objects.requireNonNull(environmentEffects, "environmentEffects");
		Objects.requireNonNull(primaryStoneId, "primaryStoneId");
		Objects.requireNonNull(deepStoneId, "deepStoneId");
		stoneBlockIds = List.copyOf(Objects.requireNonNull(stoneBlockIds, "stoneBlockIds"));
		woodLogIds = List.copyOf(Objects.requireNonNull(woodLogIds, "woodLogIds"));
	}
}
