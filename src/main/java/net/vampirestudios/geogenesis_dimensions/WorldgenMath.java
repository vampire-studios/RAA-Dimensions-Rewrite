package net.vampirestudios.geogenesis_dimensions;

import java.util.Random;

/**
 * Small numeric helpers shared by the generators.
 * <p>
 * These deliberately keep the exact semantics the generators were written against
 * (for example {@link #clamp} returns {@code min} when {@code min > max}, unlike
 * {@code Mth.clamp}), because generation output must stay identical for existing worlds.
 */
public final class WorldgenMath {
	private WorldgenMath() {}

	public static int clamp(int value, int min, int max) {
		return Math.max(min, Math.min(max, value));
	}

	public static float clamp(float value, float min, float max) {
		return Math.max(min, Math.min(max, value));
	}

	public static double clamp(double value, double min, double max) {
		return Math.max(min, Math.min(max, value));
	}

	/** True with probability {@code 1 / bound}; consumes one {@code nextInt}. */
	public static boolean chance(Random random, int bound) {
		return random.nextInt(bound) == 0;
	}

	/** Uniform in {@code [min, max)}; consumes one {@code nextFloat}. */
	public static float randomFloat(Random random, float min, float max) {
		return min + random.nextFloat() * (max - min);
	}

	/**
	 * Uniform in {@code [minInclusive, maxInclusive]}; returns {@code minInclusive} without
	 * consuming randomness when the range is empty or a single value.
	 */
	public static int randomBetween(Random random, int minInclusive, int maxInclusive) {
		return minInclusive >= maxInclusive ? minInclusive : minInclusive + random.nextInt(maxInclusive - minInclusive + 1);
	}
}
