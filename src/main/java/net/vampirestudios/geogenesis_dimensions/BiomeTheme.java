package net.vampirestudios.geogenesis_dimensions;

import java.util.LinkedHashSet;
import java.util.List;
import java.util.Objects;
import java.util.Random;

/**
 * A coherent dimension-level biome collection and visual palette.
 *
 * <p>The theme controls ecological identity and shared coloration. It does not
 * control topology or terrain geometry; those remain the responsibility of
 * {@link TerrainShape} and {@link TerrainTrait}.</p>
 */
public record BiomeTheme(
		String id,
		String displayName,
		List<BiomeKind> coreBiomes,
		List<BiomeKind> accentBiomes,
		Palette palette,
		float accentChance,
		float visualStrength
) {

	public BiomeTheme {
		Objects.requireNonNull(id, "id");
		Objects.requireNonNull(displayName, "displayName");
		Objects.requireNonNull(coreBiomes, "coreBiomes");
		Objects.requireNonNull(accentBiomes, "accentBiomes");
		Objects.requireNonNull(palette, "palette");

		if (id.isBlank()) {
			throw new IllegalArgumentException("Biome theme id cannot be blank");
		}
		if (displayName.isBlank()) {
			throw new IllegalArgumentException("Biome theme display name cannot be blank");
		}
		if (coreBiomes.isEmpty()) {
			throw new IllegalArgumentException("A biome theme requires at least one core biome");
		}
		if (accentChance < 0.0f || accentChance > 1.0f) {
			throw new IllegalArgumentException("accentChance must be between 0 and 1");
		}
		if (visualStrength < 0.0f || visualStrength > 1.0f) {
			throw new IllegalArgumentException("visualStrength must be between 0 and 1");
		}

		coreBiomes = List.copyOf(coreBiomes);
		accentBiomes = List.copyOf(accentBiomes);

		if (coreBiomes.stream().anyMatch(Objects::isNull)
				|| accentBiomes.stream().anyMatch(Objects::isNull)) {
			throw new IllegalArgumentException("Biome lists cannot contain null values");
		}
	}

	/**
	 * Selects a biome kind for a generated biome slot.
	 *
	 * <p>The first slot always uses a core biome so an accent cannot accidentally
	 * become the only biome in a generated dimension.</p>
	 */
	public BiomeKind pickBiome(Random random, int index) {
		Objects.requireNonNull(random, "random");
		if (!accentBiomes.isEmpty() && index > 0 && random.nextFloat() < accentChance) {
			return accentBiomes.get(random.nextInt(accentBiomes.size()));
		}
		return coreBiomes.get(random.nextInt(coreBiomes.size()));
	}

	/**
	 * Returns every biome available to this theme in stable declaration order.
	 */
	public List<BiomeKind> allBiomes() {
		LinkedHashSet<BiomeKind> biomes = new LinkedHashSet<>(coreBiomes);
		biomes.addAll(accentBiomes);
		return List.copyOf(biomes);
	}

	/**
	 * Applies the shared theme palette while respecting the selected biome's own
	 * visual character.
	 */
	public Visuals applyVisuals(
			BiomeKind kind,
			String sky,
			String fog,
			String water,
			String grass,
			String foliage,
			Random random
	) {
		Objects.requireNonNull(kind, "kind");
		Objects.requireNonNull(random, "random");

		BiomeKind.VisualResponse response = kind.visualResponse();
		float atmosphereStrength = visualStrength * response.atmosphereMultiplier();
		float waterStrength = visualStrength * response.waterMultiplier();
		float plantStrength = visualStrength * response.plantMultiplier();

		String waterVisual = normalizeWater(
				kind,
				blend(water, palette.water(), vary(waterStrength, random))
		);

		return new Visuals(
				blend(sky, palette.sky(), vary(atmosphereStrength * 0.78f, random)),
				blend(fog, palette.fog(), vary(atmosphereStrength * 0.68f, random)),
				waterVisual,
				blend(grass, palette.grass(), vary(plantStrength * 0.78f, random)),
				blend(foliage, palette.foliage(), vary(plantStrength * 0.82f, random))
		);
	}

	private static float vary(float strength, Random random) {
		return clamp01(strength + (random.nextFloat() - 0.5f) * 0.05f);
	}

	private static String normalizeWater(BiomeKind kind, String color) {
		if (!valid(color) || kind.allowsVeryDarkWater()) {
			return color;
		}

		int value = Integer.parseInt(color.substring(1), 16);
		int r = (value >> 16) & 0xFF;
		int g = (value >> 8) & 0xFF;
		int b = value & 0xFF;
		int luminance = Math.round(r * 0.2126f + g * 0.7152f + b * 0.0722f);
		return luminance >= 58 ? color : blend(color, "#3f76e4", 0.38f);
	}

	private static String blend(String from, String to, float amount) {
		if (!valid(from) || !valid(to)) {
			return from;
		}

		int a = Integer.parseInt(from.substring(1), 16);
		int b = Integer.parseInt(to.substring(1), 16);
		int r = lerp((a >> 16) & 0xFF, (b >> 16) & 0xFF, amount);
		int g = lerp((a >> 8) & 0xFF, (b >> 8) & 0xFF, amount);
		int bl = lerp(a & 0xFF, b & 0xFF, amount);
		return String.format("#%02x%02x%02x", r, g, bl);
	}

	private static boolean valid(String color) {
		return color != null && color.matches("#[0-9a-fA-F]{6}");
	}

	private static int lerp(int a, int b, float t) {
		return Math.round(a + (b - a) * clamp01(t));
	}

	private static float clamp01(float value) {
		return Math.max(0.0f, Math.min(1.0f, value));
	}

	public record Palette(String sky, String fog, String water, String grass, String foliage) {
		public Palette {
			requireColor("sky", sky);
			requireColor("fog", fog);
			requireColor("water", water);
			requireColor("grass", grass);
			requireColor("foliage", foliage);
		}

		private static void requireColor(String name, String color) {
			if (!valid(color)) {
				throw new IllegalArgumentException(name + " must be a #RRGGBB color: " + color);
			}
		}
	}

	public record Visuals(String sky, String fog, String water, String grass, String foliage) {}
}
