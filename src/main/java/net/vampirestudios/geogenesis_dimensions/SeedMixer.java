package net.vampirestudios.geogenesis_dimensions;

import java.util.Random;

/**
 * The seed-derivation helpers every generator shares.
 * <p>
 * <strong>Output stability matters:</strong> existing worlds regenerate their dimensions
 * from these functions on every load, so changing any constant or operation here changes
 * what those worlds contain. Add new variants instead of altering existing ones.
 */
public final class SeedMixer {
	/** 2^64 / phi, the SplitMix64 increment. */
	public static final long GOLDEN_GAMMA = 0x9E3779B97F4A7C15L;

	private static final long FNV_OFFSET_BASIS = 0xcbf29ce484222325L;
	private static final long FNV_PRIME = 0x100000001b3L;

	private SeedMixer() {}

	/** SplitMix64 finalizer (Stafford variant 13). */
	public static long mix64(long value) {
		value ^= value >>> 30;
		value *= 0xBF58476D1CE4E5B9L;
		value ^= value >>> 27;
		value *= 0x94D049BB133111EBL;
		return value ^ value >>> 31;
	}

	/** 64-bit FNV-1a over the string's UTF-16 code units (not its UTF-8 bytes). */
	public static long fnv1a64(String text) {
		long hash = FNV_OFFSET_BASIS;
		for (int i = 0; i < text.length(); i++) {
			hash ^= text.charAt(i);
			hash *= FNV_PRIME;
		}
		return hash;
	}

	/**
	 * Independent stream for a named purpose ("terrain_selection", "overworld_portal", ...),
	 * keyed by the channel's {@link String#hashCode()}.
	 */
	public static Random channelRandom(long seed, String channel) {
		return new Random(mix64(seed ^ Integer.toUnsignedLong(channel.hashCode()) * GOLDEN_GAMMA));
	}

	/** Like {@link #channelRandom} but keyed by the full 64-bit {@link #fnv1a64} of {@code key}. */
	public static Random fnvRandom(long seed, String key) {
		return new Random(mix64(seed ^ fnv1a64(key)));
	}

	/** Seed of the {@code dimensionIndex}-th generated dimension of a world. */
	public static long dimensionSeed(long worldSeed, int dimensionIndex) {
		return mix64(worldSeed + GOLDEN_GAMMA * (dimensionIndex + 1L));
	}
}
