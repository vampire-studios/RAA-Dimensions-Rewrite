package net.vampirestudios.geogenesis_dimensions;

import java.util.Collections;
import java.util.LinkedHashSet;
import java.util.Random;
import java.util.Set;

/**
 * Dimension-level biome theme. A theme is broader than a {@link BiomeKind}: it decides
 * which biome kinds a dimension can draw from and how their visual colors are pulled
 * toward a shared palette. That keeps one generated dimension coherent without making
 * every biome inside it a clone.
 */
record BiomeTheme(
		String id,
		String displayName,
		BiomeKind[] coreBiomes,
		BiomeKind[] accentBiomes,
		Palette palette,
		float accentChance,
		float visualStrength
) {
	record Palette(String sky, String fog, String water, String grass, String foliage) {}

	record Visuals(String sky, String fog, String water, String grass, String foliage) {}

	BiomeKind pickBiome(Random random, int index) {
		if (accentBiomes.length > 0 && index > 0 && random.nextFloat() < accentChance) {
			return accentBiomes[random.nextInt(accentBiomes.length)];
		}
		return coreBiomes[random.nextInt(coreBiomes.length)];
	}

	BiomeKind[] allBiomes() {
		Set<BiomeKind> out = new LinkedHashSet<>();
		Collections.addAll(out, coreBiomes);
		Collections.addAll(out, accentBiomes);
		return out.toArray(BiomeKind[]::new);
	}

	Visuals applyVisuals(BiomeKind kind, String sky, String fog, String water, String grass, String foliage, Random random) {
		float skyStrength = scaleFor(kind, visualStrength * 0.78f);
		float fogStrength = scaleFor(kind, visualStrength * 0.68f);
		float waterStrength = scaleFor(kind, visualStrength * (isWaterBiome(kind) ? 0.82f : 0.58f));
		float plantStrength = scaleFor(kind, visualStrength * (isBarrenBiome(kind) ? 0.35f : 0.78f));
		String waterVisual = normalizeWater(kind, blend(water, palette.water(), vary(waterStrength, random)));

		return new Visuals(
				blend(sky, palette.sky(), vary(skyStrength, random)),
				blend(fog, palette.fog(), vary(fogStrength, random)),
				waterVisual,
				blend(grass, palette.grass(), vary(plantStrength, random)),
				blend(foliage, palette.foliage(), vary(plantStrength, random))
		);
	}

	private static float scaleFor(BiomeKind kind, float strength) {
		if (kind == BiomeKind.INFERNAL_WASTES || kind == BiomeKind.INFERNAL_BASALT || kind == BiomeKind.INFERNAL_BRIMSTONE) {
			return Math.min(0.9f, strength + 0.18f);
		}
		if (kind == BiomeKind.DEEP_DARK || kind == BiomeKind.VOID_MEADOW || kind == BiomeKind.END_ISLANDS) {
			return Math.min(0.95f, strength + 0.12f);
		}
		return strength;
	}

	private static boolean isWaterBiome(BiomeKind kind) {
		return kind == BiomeKind.OCEAN_TEMPERATE || kind == BiomeKind.OCEAN_TROPICAL || kind == BiomeKind.OCEAN_FROZEN
				|| kind == BiomeKind.RIVER || kind == BiomeKind.LAKE || kind == BiomeKind.COAST_BEACH
				|| kind == BiomeKind.COAST_CLIFF || kind == BiomeKind.COAST_DUNES;
	}

	private static boolean isBarrenBiome(BiomeKind kind) {
		return kind == BiomeKind.DESERT_SANDY || kind == BiomeKind.DESERT_ROCKY || kind == BiomeKind.SALT_FLATS
				|| kind == BiomeKind.SKY_ISLANDS_BARREN || kind == BiomeKind.VOID_MEADOW
				|| kind == BiomeKind.END_ISLANDS || kind == BiomeKind.INFERNAL_WASTES
				|| kind == BiomeKind.INFERNAL_BASALT || kind == BiomeKind.INFERNAL_BRIMSTONE;
	}

	private static float vary(float strength, Random random) {
		return clamp01(strength + (random.nextFloat() - 0.5f) * 0.05f);
	}

	private static String normalizeWater(BiomeKind kind, String color) {
		if (!valid(color) || allowsVeryDarkWater(kind)) return color;
		int value = Integer.parseInt(color.substring(1), 16);
		int r = (value >> 16) & 0xFF;
		int g = (value >> 8) & 0xFF;
		int b = value & 0xFF;
		int luminance = Math.round(r * 0.2126f + g * 0.7152f + b * 0.0722f);
		if (luminance >= 58) return color;
		return blend(color, "#3f76e4", 0.38f);
	}

	private static boolean allowsVeryDarkWater(BiomeKind kind) {
		return kind == BiomeKind.DEEP_DARK
				|| kind == BiomeKind.VOID_MEADOW
				|| kind == BiomeKind.END_ISLANDS
				|| kind == BiomeKind.INFERNAL_WASTES
				|| kind == BiomeKind.INFERNAL_BASALT
				|| kind == BiomeKind.INFERNAL_BRIMSTONE;
	}

	private static String blend(String from, String to, float amount) {
		if (!valid(from) || !valid(to)) return from;
		int a = Integer.parseInt(from.substring(1), 16);
		int b = Integer.parseInt(to.substring(1), 16);
		int r = lerp((a >> 16) & 0xFF, (b >> 16) & 0xFF, amount);
		int g = lerp((a >> 8) & 0xFF, (b >> 8) & 0xFF, amount);
		int bl = lerp(a & 0xFF, b & 0xFF, amount);
		return String.format("#%02x%02x%02x", r, g, bl);
	}

	private static boolean valid(String color) {
		return color != null && color.startsWith("#") && color.length() == 7;
	}

	private static int lerp(int a, int b, float t) {
		return Math.round(a + (b - a) * clamp01(t));
	}

	private static float clamp01(float value) {
		return Math.max(0.0f, Math.min(1.0f, value));
	}
}
