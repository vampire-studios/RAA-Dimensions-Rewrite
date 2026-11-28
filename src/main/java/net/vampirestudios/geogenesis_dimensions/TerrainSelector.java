package net.vampirestudios.geogenesis_dimensions;

import java.util.EnumSet;
import java.util.Map;
import java.util.Random;
import java.util.Set;

/**
 * Selects compatible terrain topologies and rich combinations of traits so each
 * generated dimension has a distinct geological silhouette and play experience.
 */
public final class TerrainSelector {

	private TerrainSelector() {}

	public static TerrainSelection select(Random random) {
		return select(random, GeogenesisDimensionsConfig.active().terrainShapeWeights());
	}

	public static TerrainSelection select(Random random, Map<TerrainShape, Integer> shapeWeights) {
		TerrainShape shape = weightedShape(random, shapeWeights);
		EnumSet<TerrainTrait> traits = EnumSet.noneOf(TerrainTrait.class);

		addShapeDefaults(shape, traits, random);
		addRelief(shape, traits, random);
		addFormationTraits(shape, traits, random);
		addDistributionTraits(shape, traits, random);
		addConnectivityTraits(shape, traits, random);
		addCharacterTrait(shape, traits, random);

		return new TerrainSelection(shape, traits);
	}

	private static TerrainShape weightedShape(Random random, Map<TerrainShape, Integer> weights) {
		int total = 0;
		for (TerrainShape shape : TerrainShape.values()) {
			total += Math.max(0, weights.getOrDefault(shape, 0));
		}
		if (total <= 0) {
			return weightedShape(random, GeogenesisDimensionsConfig.defaultWeights());
		}

		int roll = random.nextInt(total);
		for (TerrainShape shape : TerrainShape.values()) {
			roll -= Math.max(0, weights.getOrDefault(shape, 0));
			if (roll < 0) return shape;
		}
		return TerrainShape.SURFACE;
	}

	private static void addShapeDefaults(TerrainShape shape, EnumSet<TerrainTrait> traits, Random random) {
		switch (shape) {
			case SURFACE -> traits.add(random.nextFloat() < 0.62f ? TerrainTrait.CONTINENTAL : TerrainTrait.ARCHIPELAGIC);
			case FLOATING_ISLANDS -> traits.addAll(Set.of(TerrainTrait.ARCHIPELAGIC, TerrainTrait.SPARSE));
			case FRAGMENTED, VOID -> traits.addAll(Set.of(TerrainTrait.SPARSE, TerrainTrait.ISOLATED));
			case CAVERNOUS -> traits.addAll(Set.of(TerrainTrait.DENSE, TerrainTrait.PERFORATED));
			case POCKETED -> traits.addAll(Set.of(TerrainTrait.ISOLATED, TerrainTrait.PERFORATED));
			case TUBULAR -> traits.addAll(Set.of(TerrainTrait.LABYRINTHINE, TerrainTrait.DENSE));
			case COLUMNAR -> traits.addAll(Set.of(TerrainTrait.SPIRED, TerrainTrait.SPARSE));
			case CELLULAR -> traits.addAll(Set.of(TerrainTrait.PERFORATED, TerrainTrait.ISOLATED));
			case ISOLATED_LAYERS -> traits.add(TerrainTrait.ISOLATED);
			case INTERIOR -> traits.add(random.nextBoolean() ? TerrainTrait.DENSE : TerrainTrait.PERFORATED);
			case SINKHOLE -> traits.addAll(Set.of(TerrainTrait.CONTINENTAL, TerrainTrait.KARSTIC));
			case PLANETOIDS -> traits.addAll(Set.of(TerrainTrait.SPARSE, TerrainTrait.ISOLATED));
			case CLOUD_SEA -> traits.add(TerrainTrait.CONTINENTAL);
			case DRAINED_OCEAN -> traits.add(TerrainTrait.ERODED);
			case GLACIAL -> traits.add(random.nextBoolean() ? TerrainTrait.CONTINENTAL : TerrainTrait.ARCHIPELAGIC);
			case MEGAFLORA -> traits.addAll(Set.of(TerrainTrait.CONTINENTAL, TerrainTrait.DENSE));
			case SUBMERGED -> traits.add(TerrainTrait.ARCHIPELAGIC);
			case LUNAR -> traits.addAll(Set.of(TerrainTrait.CRATERED, TerrainTrait.SPARSE));
			case RINGWORLD -> traits.add(TerrainTrait.CONTINENTAL);
			default -> { }
		}
	}

	private static void addRelief(TerrainShape shape, EnumSet<TerrainTrait> traits, Random random) {
		if (shape == TerrainShape.CAVERNOUS
				|| shape == TerrainShape.POCKETED
				|| shape == TerrainShape.TUBULAR
				|| shape == TerrainShape.CELLULAR
				|| shape == TerrainShape.VOID
				// Shapes whose terrain does not come from a relief heightfield
				|| shape == TerrainShape.PLANETOIDS
				|| shape == TerrainShape.MIRROR
				|| shape == TerrainShape.MEGASTRUCTURE) {
			return;
		}
		if (shape == TerrainShape.LUNAR) {
			// Moons are wide maria and battered highlands, not mountain ranges
			traits.add(random.nextFloat() < 0.6f ? TerrainTrait.ROLLING : TerrainTrait.HILLY);
			return;
		}
		if (shape == TerrainShape.MEGAFLORA || shape == TerrainShape.RINGWORLD) {
			// The giant stalks and rim walls are the drama; keep the ground walkable under them
			traits.add(random.nextFloat() < 0.5f ? TerrainTrait.ROLLING : TerrainTrait.HILLY);
			return;
		}

		int roll = random.nextInt(100);
		TerrainTrait relief;
		if (shape == TerrainShape.SURFACE) {
			// Strongly favor dramatic elevation contrast so surface worlds feel epic, never dull
			if (roll < 4) relief = TerrainTrait.FLAT;
			else if (roll < 16) relief = TerrainTrait.ROLLING;
			else if (roll < 38) relief = TerrainTrait.HILLY;
			else if (roll < 68) relief = TerrainTrait.HIGHLAND;
			else relief = TerrainTrait.MOUNTAINOUS;
		} else {
			if (roll < 5) relief = TerrainTrait.FLAT;
			else if (roll < 18) relief = TerrainTrait.ROLLING;
			else if (roll < 42) relief = TerrainTrait.HILLY;
			else if (roll < 72) relief = TerrainTrait.HIGHLAND;
			else relief = TerrainTrait.MOUNTAINOUS;
		}
		traits.add(relief);
	}

	private static void addFormationTraits(TerrainShape shape, EnumSet<TerrainTrait> traits, Random random) {
		if (ignoresTraits(shape)) return;
		int count = formationTraitCount(shape, random);
		for (int i = 0; i < count; i++) {
			TerrainTrait candidate = pickFormationCandidate(shape, random);
			if (isFormationCompatible(candidate, traits)) {
				traits.add(candidate);
			}
		}
	}

	private static TerrainTrait pickFormationCandidate(TerrainShape shape, Random random) {
		return switch (shape) {
			case CAVERNOUS, POCKETED, TUBULAR, CELLULAR, INTERIOR -> pick(random,
					TerrainTrait.RIFTED, TerrainTrait.STRATIFIED, TerrainTrait.KARSTIC,
					TerrainTrait.PERFORATED, TerrainTrait.BASINED, TerrainTrait.CRATERED,
					TerrainTrait.OVERHANGING, TerrainTrait.TERRACED);
			case FLOATING_ISLANDS, FRAGMENTED, CEILING, COLUMNAR, VOID -> pick(random,
					TerrainTrait.SPIRED, TerrainTrait.OVERHANGING, TerrainTrait.STRATIFIED,
					TerrainTrait.CRATERED, TerrainTrait.TERRACED, TerrainTrait.PLATEAUED,
					TerrainTrait.CLIFFED, TerrainTrait.PERFORATED);
			case LAYERED, ISOLATED_LAYERS, DUAL_SURFACE -> pick(random,
					TerrainTrait.PLATEAUED, TerrainTrait.TERRACED, TerrainTrait.STRATIFIED,
					TerrainTrait.RIFTED, TerrainTrait.CLIFFED, TerrainTrait.BASINED,
					TerrainTrait.OVERHANGING, TerrainTrait.KARSTIC);
			case PLANETOIDS -> pick(random, TerrainTrait.CRATERED, TerrainTrait.SPIRED, TerrainTrait.PERFORATED);
			case LUNAR -> pick(random, TerrainTrait.RIFTED, TerrainTrait.BASINED, TerrainTrait.PLATEAUED, TerrainTrait.CLIFFED);
			case GLACIAL -> pick(random, TerrainTrait.CLIFFED, TerrainTrait.PLATEAUED, TerrainTrait.SPIRED, TerrainTrait.RIFTED);
			case DRAINED_OCEAN -> pick(random, TerrainTrait.CANYONED, TerrainTrait.RIFTED, TerrainTrait.BASINED, TerrainTrait.STRATIFIED);
			default -> pick(random,
					TerrainTrait.PLATEAUED, TerrainTrait.TERRACED, TerrainTrait.BASINED,
					TerrainTrait.CANYONED, TerrainTrait.RIFTED, TerrainTrait.SPIRED,
					TerrainTrait.CRATERED, TerrainTrait.DUNED, TerrainTrait.STRATIFIED,
					TerrainTrait.CLIFFED, TerrainTrait.OVERHANGING, TerrainTrait.PERFORATED,
					TerrainTrait.KARSTIC);
		};
	}

	private static boolean isFormationCompatible(TerrainTrait candidate, Set<TerrainTrait> existing) {
		if (existing.contains(candidate)) return false;
		if (candidate == TerrainTrait.DUNED
				&& (existing.contains(TerrainTrait.MOUNTAINOUS)
				|| existing.contains(TerrainTrait.SPIRED)
				|| existing.contains(TerrainTrait.KARSTIC))) {
			return false;
		}
		if ((candidate == TerrainTrait.SPIRED || candidate == TerrainTrait.CLIFFED)
				&& existing.contains(TerrainTrait.DUNED)) {
			return false;
		}
		if (candidate == TerrainTrait.CLIFFED
				&& existing.contains(TerrainTrait.FLAT)
				&& !existing.contains(TerrainTrait.PLATEAUED)) {
			return false;
		}
		return true;
	}

	private static void addDistributionTraits(TerrainShape shape, EnumSet<TerrainTrait> traits, Random random) {
		if (ignoresTraits(shape)) return;
		float oceanicChance = shape == TerrainShape.SURFACE ? 0.14f : 0.18f;
		if (random.nextFloat() < oceanicChance
				&& shape != TerrainShape.VOID
				&& shape != TerrainShape.FLOATING_ISLANDS
				&& shape != TerrainShape.FRAGMENTED
				&& shape != TerrainShape.COLUMNAR
				&& shape != TerrainShape.CEILING
				// These place their own water, or have none to place
				&& !managesOwnWater(shape)) {
			traits.remove(TerrainTrait.CONTINENTAL);
			traits.remove(TerrainTrait.ARCHIPELAGIC);
			traits.add(TerrainTrait.OCEANIC);
		}

		float sparseOrDenseChance = shape == TerrainShape.SURFACE ? 0.22f : 0.32f;
		if (!traits.contains(TerrainTrait.SPARSE)
				&& !traits.contains(TerrainTrait.DENSE)
				&& random.nextFloat() < sparseOrDenseChance) {
			traits.add(random.nextBoolean() ? TerrainTrait.SPARSE : TerrainTrait.DENSE);
		}
	}

	private static void addConnectivityTraits(TerrainShape shape, EnumSet<TerrainTrait> traits, Random random) {
		if (ignoresTraits(shape)) return;
		float chance = switch (shape) {
			case FLOATING_ISLANDS, FRAGMENTED, COLUMNAR, LAYERED, CAVERNOUS, TUBULAR, CELLULAR -> 0.68f;
			default -> 0.42f;
		};
		if (random.nextFloat() >= chance) return;

		TerrainTrait trait = switch (shape) {
			case FLOATING_ISLANDS, FRAGMENTED, COLUMNAR, LAYERED ->
					random.nextFloat() < 0.78f ? TerrainTrait.BRIDGED : TerrainTrait.ISOLATED;
			case CAVERNOUS, TUBULAR, CELLULAR, POCKETED, INTERIOR ->
					random.nextFloat() < 0.72f ? TerrainTrait.LABYRINTHINE : TerrainTrait.ISOLATED;
			default -> pick(random, TerrainTrait.BRIDGED, TerrainTrait.BRIDGED, TerrainTrait.LABYRINTHINE, TerrainTrait.ISOLATED);
		};
		traits.add(trait);
	}

	/** Shapes whose terrain is fixed by design (the Overworld copy, the built world): traits do nothing there. */
	private static boolean ignoresTraits(TerrainShape shape) {
		return shape == TerrainShape.MIRROR || shape == TerrainShape.MEGASTRUCTURE;
	}

	private static boolean managesOwnWater(TerrainShape shape) {
		return switch (shape) {
			case SINKHOLE, PLANETOIDS, CLOUD_SEA, DRAINED_OCEAN, SUBMERGED, LUNAR, RINGWORLD, MEGASTRUCTURE, MIRROR -> true;
			default -> false;
		};
	}

	private static void addCharacterTrait(TerrainShape shape, EnumSet<TerrainTrait> traits, Random random) {
		if (ignoresTraits(shape)) return;
		float characterChance = shape == TerrainShape.SURFACE ? 0.55f : 0.72f;
		if (random.nextFloat() >= characterChance) return;

		// Keep most SURFACE worlds genuinely Overworld-like (only ~18% get WARPED into surreal alien worlds)
		TerrainTrait trait = shape == TerrainShape.SURFACE
				? pick(random,
						TerrainTrait.SMOOTH,
						TerrainTrait.ERODED,
						TerrainTrait.ERODED,
						TerrainTrait.JAGGED,
						TerrainTrait.JAGGED,
						TerrainTrait.WARPED)
				: pick(random,
						TerrainTrait.JAGGED,
						TerrainTrait.ERODED,
						TerrainTrait.WARPED,
						TerrainTrait.WARPED,
						TerrainTrait.SMOOTH);
		traits.add(trait);
	}

	private static int formationTraitCount(TerrainShape shape, Random random) {
		float roll = random.nextFloat();
		if (shape == TerrainShape.SURFACE) {
			// Clean 0-2 signature traits on SURFACE so Overworld-like dimensions stay cohesive & recognizable
			if (roll < 0.25f) return 0;
			if (roll < 0.80f) return 1;
			return 2;
		}
		if (roll < 0.15f) return 1;
		return 2;
	}

	@SafeVarargs
	private static <T> T pick(Random random, T... values) {
		return values[random.nextInt(values.length)];
	}
}
