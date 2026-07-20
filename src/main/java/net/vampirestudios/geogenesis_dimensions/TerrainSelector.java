package net.vampirestudios.geogenesis_dimensions;

import java.util.EnumSet;
import java.util.Map;
import java.util.Random;
import java.util.Set;

/**
 * Generates compatible terrain shapes and traits without using the old
 * TerrainProfile compatibility layer.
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
			case SURFACE -> traits.add(random.nextFloat() < 0.72f ? TerrainTrait.CONTINENTAL : TerrainTrait.ARCHIPELAGIC);
			case FLOATING_ISLANDS -> traits.addAll(Set.of(TerrainTrait.ARCHIPELAGIC, TerrainTrait.SPARSE));
			case FRAGMENTED, VOID -> traits.addAll(Set.of(TerrainTrait.SPARSE, TerrainTrait.ISOLATED));
			case CAVERNOUS -> traits.addAll(Set.of(TerrainTrait.DENSE, TerrainTrait.PERFORATED));
			case POCKETED -> traits.addAll(Set.of(TerrainTrait.ISOLATED, TerrainTrait.PERFORATED));
			case TUBULAR -> traits.addAll(Set.of(TerrainTrait.LABYRINTHINE, TerrainTrait.DENSE));
			case COLUMNAR -> traits.addAll(Set.of(TerrainTrait.SPIRED, TerrainTrait.SPARSE));
			case CELLULAR -> traits.addAll(Set.of(TerrainTrait.PERFORATED, TerrainTrait.ISOLATED));
			case ISOLATED_LAYERS -> traits.add(TerrainTrait.ISOLATED);
			case INTERIOR -> traits.add(random.nextBoolean() ? TerrainTrait.DENSE : TerrainTrait.PERFORATED);
			default -> { }
		}
	}

	private static void addRelief(TerrainShape shape, EnumSet<TerrainTrait> traits, Random random) {
		if (shape == TerrainShape.CAVERNOUS
				|| shape == TerrainShape.POCKETED
				|| shape == TerrainShape.TUBULAR
				|| shape == TerrainShape.CELLULAR
				|| shape == TerrainShape.VOID) {
			return;
		}

		int roll = random.nextInt(100);
		TerrainTrait relief;
		if (shape == TerrainShape.SURFACE) {
			if (roll < 18) relief = TerrainTrait.FLAT;
			else if (roll < 50) relief = TerrainTrait.ROLLING;
			else if (roll < 78) relief = TerrainTrait.HILLY;
			else if (roll < 92) relief = TerrainTrait.HIGHLAND;
			else relief = TerrainTrait.MOUNTAINOUS;
		} else {
			if (roll < 12) relief = TerrainTrait.FLAT;
			else if (roll < 37) relief = TerrainTrait.ROLLING;
			else if (roll < 62) relief = TerrainTrait.HILLY;
			else if (roll < 82) relief = TerrainTrait.HIGHLAND;
			else relief = TerrainTrait.MOUNTAINOUS;
		}
		traits.add(relief);
	}

	private static void addFormationTraits(TerrainShape shape, EnumSet<TerrainTrait> traits, Random random) {
		int count = formationTraitCount(shape, random);
		for (int i = 0; i < count; i++) {
			TerrainTrait trait = switch (shape) {
				case CAVERNOUS, POCKETED, TUBULAR, CELLULAR, INTERIOR -> pick(random,
						TerrainTrait.RIFTED, TerrainTrait.STRATIFIED, TerrainTrait.KARSTIC,
						TerrainTrait.PERFORATED, TerrainTrait.BASINED, TerrainTrait.CRATERED);
				case FLOATING_ISLANDS, FRAGMENTED, CEILING, COLUMNAR, VOID -> pick(random,
						TerrainTrait.SPIRED, TerrainTrait.OVERHANGING, TerrainTrait.STRATIFIED,
						TerrainTrait.CRATERED, TerrainTrait.TERRACED, TerrainTrait.BRIDGED);
				case LAYERED, ISOLATED_LAYERS, DUAL_SURFACE -> pick(random,
						TerrainTrait.PLATEAUED, TerrainTrait.TERRACED, TerrainTrait.STRATIFIED,
						TerrainTrait.RIFTED, TerrainTrait.CLIFFED, TerrainTrait.BASINED);
				default -> pick(random,
						TerrainTrait.PLATEAUED, TerrainTrait.TERRACED, TerrainTrait.BASINED,
						TerrainTrait.CANYONED, TerrainTrait.RIFTED, TerrainTrait.SPIRED,
						TerrainTrait.CRATERED, TerrainTrait.DUNED, TerrainTrait.STRATIFIED,
						TerrainTrait.CLIFFED, TerrainTrait.KARSTIC);
			};
			traits.add(trait);
		}
	}

	private static void addDistributionTraits(TerrainShape shape, EnumSet<TerrainTrait> traits, Random random) {
		float oceanicChance = shape == TerrainShape.SURFACE ? 0.10f : 0.16f;
		if (random.nextFloat() < oceanicChance && shape != TerrainShape.VOID) {
			traits.remove(TerrainTrait.CONTINENTAL);
			traits.remove(TerrainTrait.ARCHIPELAGIC);
			traits.add(TerrainTrait.OCEANIC);
		}

		float sparseOrDenseChance = shape == TerrainShape.SURFACE ? 0.18f : 0.28f;
		if (!traits.contains(TerrainTrait.SPARSE)
				&& !traits.contains(TerrainTrait.DENSE)
				&& random.nextFloat() < sparseOrDenseChance) {
			traits.add(random.nextBoolean() ? TerrainTrait.SPARSE : TerrainTrait.DENSE);
		}
	}

	private static void addConnectivityTraits(TerrainShape shape, EnumSet<TerrainTrait> traits, Random random) {
		if (random.nextFloat() >= 0.28f) return;

		TerrainTrait trait = switch (shape) {
			case FLOATING_ISLANDS, FRAGMENTED, COLUMNAR, LAYERED ->
					random.nextBoolean() ? TerrainTrait.BRIDGED : TerrainTrait.ISOLATED;
			case CAVERNOUS, TUBULAR, CELLULAR, POCKETED, INTERIOR ->
					random.nextBoolean() ? TerrainTrait.LABYRINTHINE : TerrainTrait.ISOLATED;
			default -> pick(random, TerrainTrait.BRIDGED, TerrainTrait.LABYRINTHINE, TerrainTrait.ISOLATED);
		};
		traits.add(trait);
	}

	private static void addCharacterTrait(TerrainShape shape, EnumSet<TerrainTrait> traits, Random random) {
		float characterChance = shape == TerrainShape.SURFACE ? 0.34f : 0.52f;
		if (random.nextFloat() >= characterChance) return;

		TerrainTrait trait = shape == TerrainShape.SURFACE
				? pick(random,
						TerrainTrait.SMOOTH,
						TerrainTrait.SMOOTH,
						TerrainTrait.ERODED,
						TerrainTrait.JAGGED,
						TerrainTrait.WARPED)
				: pick(random,
						TerrainTrait.SMOOTH,
						TerrainTrait.JAGGED,
						TerrainTrait.ERODED,
						TerrainTrait.WARPED);
		traits.add(trait);
	}

	private static int formationTraitCount(TerrainShape shape, Random random) {
		float firstChance = shape == TerrainShape.SURFACE ? 0.34f : 0.54f;
		float secondChance = shape == TerrainShape.SURFACE ? 0.08f : 0.20f;
		if (random.nextFloat() < firstChance) return 1;
		return random.nextFloat() < secondChance ? 2 : 0;
	}

	@SafeVarargs
	private static <T> T pick(Random random, T... values) {
		return values[random.nextInt(values.length)];
	}
}
