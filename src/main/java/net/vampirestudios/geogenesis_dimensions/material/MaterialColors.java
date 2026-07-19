package net.vampirestudios.geogenesis_dimensions.material;

import java.util.Random;

/**
 * Per-material color rolls, ported from RAA-Materials' {@code MaterialGenerator}
 * (stone/bark/wood/leaves pickers, {@code MaterialGenerator.java:661-748}) with the
 * per-{@code DimFlavor} NETHER/END hue branching dropped. Each generated dimension
 * rolls one coherent palette first, then individual materials vary narrowly within it
 * so one dimension does not randomly mix bright red stone, blue stone, and clashing
 * foliage unless the whole palette was already strange.
 */
public final class MaterialColors {

	private MaterialColors() {}

	public record DimensionPalette(float stoneHue, float woodHue, float leavesHue,
								   float stoneLightness, float woodLightness, float leavesLightness) {}

	public static DimensionPalette dimensionPalette(Random rng) {
		float anchor = rng.nextFloat() * 6.2831855f;
		return new DimensionPalette(
				wrapHue(anchor + jitter(rng, 0.35f)),
				wrapHue(anchor + 0.45f + jitter(rng, 0.28f)),
				wrapHue(anchor + 1.15f + jitter(rng, 0.55f)),
				lerp(0.42f, 0.62f, rng.nextFloat()),
				lerp(0.38f, 0.58f, rng.nextFloat()),
				lerp(0.42f, 0.66f, rng.nextFloat())
		);
	}

	private static float lerp(float a, float b, float t) {
		return a + (b - a) * t;
	}

	private static float jitter(Random rng, float amount) {
		return (rng.nextFloat() * 2.0f - 1.0f) * amount;
	}

	private static float ordinalOffset(int ordinal, int count, float spread) {
		if (count <= 1) return 0.0f;
		return ((float) ordinal / (float) (count - 1) - 0.5f) * spread;
	}

	private static float wrapHue(float hue) {
		float tau = 6.2831855f;
		hue %= tau;
		return hue < 0.0f ? hue + tau : hue;
	}

	private static float clamp(float value, float min, float max) {
		return Math.max(min, Math.min(max, value));
	}

	/** Stone: fairly desaturated, mid-to-low lightness, broad hue range. */
	public static int stoneColor(Random rng) {
		float h = 0.60f + rng.nextFloat() * 0.80f;
		return OKLCh.oklch(lerp(0.35f, 0.75f, rng.nextFloat()), lerp(0.02f, 0.08f, rng.nextFloat()), h) & 0xFFFFFF;
	}

	public static int stoneColor(Random rng, DimensionPalette palette, int ordinal, int count) {
		float h = wrapHue(palette.stoneHue() + ordinalOffset(ordinal, count, 0.36f) + jitter(rng, 0.045f));
		float lightness = clamp(palette.stoneLightness() + ordinalOffset(ordinal, count, 0.16f) + jitter(rng, 0.035f), 0.30f, 0.74f);
		float chroma = lerp(0.025f, 0.085f, rng.nextFloat());
		return OKLCh.oklch(lightness, chroma, h) & 0xFFFFFF;
	}

	/** Wood (planks/log color): warm-ish hue band, moderate lightness/chroma. */
	public static int woodColor(Random rng) {
		float h = 0.70f + rng.nextFloat() * 0.40f;
		return OKLCh.oklch(lerp(0.35f, 0.65f, rng.nextFloat()), lerp(0.05f, 0.12f, rng.nextFloat()), h) & 0xFFFFFF;
	}

	public static int woodColor(Random rng, DimensionPalette palette, int ordinal, int count) {
		float h = wrapHue(palette.woodHue() + ordinalOffset(ordinal, count, 0.28f) + jitter(rng, 0.04f));
		float lightness = clamp(palette.woodLightness() + ordinalOffset(ordinal, count, 0.13f) + jitter(rng, 0.03f), 0.30f, 0.68f);
		float chroma = lerp(0.055f, 0.13f, rng.nextFloat());
		return OKLCh.oklch(lightness, chroma, h) & 0xFFFFFF;
	}

	/** Bark (log side accent, darker/less saturated than the wood color). */
	public static int barkColor(Random rng) {
		float h = 0.70f + rng.nextFloat() * 0.40f;
		return OKLCh.oklch(lerp(0.25f, 0.42f, rng.nextFloat()), lerp(0.07f, 0.15f, rng.nextFloat()), h) & 0xFFFFFF;
	}

	public static int barkColor(Random rng, DimensionPalette palette, int ordinal, int count) {
		float h = wrapHue(palette.woodHue() + ordinalOffset(ordinal, count, 0.22f) + jitter(rng, 0.035f));
		float lightness = clamp(palette.woodLightness() - 0.15f + ordinalOffset(ordinal, count, 0.07f) + jitter(rng, 0.025f), 0.20f, 0.48f);
		float chroma = lerp(0.06f, 0.14f, rng.nextFloat());
		return OKLCh.oklch(lightness, chroma, h) & 0xFFFFFF;
	}

	/** Leaves: biome-fantasy palette instead of only green variants. */
	public static int leavesColor(Random rng) {
		int palette = rng.nextInt(8);
		float h = switch (palette) {
			case 0 -> 1.75f + rng.nextFloat() * 0.55f; // yellow-green / spring
			case 1 -> 2.15f + rng.nextFloat() * 0.55f; // deep green
			case 2 -> 2.65f + rng.nextFloat() * 0.55f; // teal / cyan foliage
			case 3 -> 0.95f + rng.nextFloat() * 0.50f; // ochre / dry brush
			case 4 -> 0.35f + rng.nextFloat() * 0.45f; // red / autumn
			case 5 -> 5.35f + rng.nextFloat() * 0.55f; // violet / magical
			case 6 -> 3.55f + rng.nextFloat() * 0.55f; // blue-tinted
			default -> rng.nextFloat() * 6.28f;         // rare wild card
		};
		float lightness = switch (palette) {
			case 3, 4 -> lerp(0.42f, 0.72f, rng.nextFloat());
			case 5, 6 -> lerp(0.36f, 0.64f, rng.nextFloat());
			default -> lerp(0.38f, 0.68f, rng.nextFloat());
		};
		float chroma = switch (palette) {
			case 7 -> lerp(0.08f, 0.26f, rng.nextFloat());
			default -> lerp(0.12f, 0.28f, rng.nextFloat());
		};
		return OKLCh.oklch(lightness, chroma, h) & 0xFFFFFF;
	}

	public static int leavesColor(Random rng, DimensionPalette palette, int ordinal, int count) {
		if (count > 1) {
			float position = leafVariantPosition(ordinal, count);
			float h = wrapHue(palette.leavesHue() + position * 0.58f + jitter(rng, 0.045f));
			float lightness = clamp(palette.leavesLightness() + position * 0.22f + jitter(rng, 0.025f), 0.32f, 0.76f);
			float chroma = lerp(0.13f, 0.27f, rng.nextFloat());
			return OKLCh.oklch(lightness, chroma, h) & 0xFFFFFF;
		}
		float h = wrapHue(palette.leavesHue() + ordinalOffset(ordinal, count, 0.42f) + jitter(rng, 0.06f));
		float lightness = clamp(palette.leavesLightness() + ordinalOffset(ordinal, count, 0.16f) + jitter(rng, 0.035f), 0.34f, 0.72f);
		float chroma = lerp(0.10f, 0.24f, rng.nextFloat());
		return OKLCh.oklch(lightness, chroma, h) & 0xFFFFFF;
	}

	private static float leafVariantPosition(int ordinal, int count) {
		if (count == 2) {
			return ordinal == 0 ? 0.0f : 0.5f;
		}
		if (count == 3) {
			return switch (ordinal) {
				case 0 -> -0.5f;
				case 1 -> 0.0f;
				default -> 0.5f;
			};
		}
		if (count == 4) {
			return switch (ordinal) {
				case 0 -> -0.55f;
				case 1 -> -0.25f;
				case 2 -> 0.25f;
				default -> 0.55f;
			};
		}
		if (count == 5) {
			return switch (ordinal) {
				case 0 -> -0.6f;
				case 1 -> -0.3f;
				case 2 -> 0.0f;
				case 3 -> 0.3f;
				default -> 0.6f;
			};
		}
		if (count == 6) {
			return switch (ordinal) {
				case 0 -> -0.7f;
				case 1 -> -0.45f;
				case 2 -> -0.2f;
				case 3 -> 0.2f;
				case 4 -> 0.45f;
				default -> 0.7f;
			};
		}
		if (count == 7) {
			return switch (ordinal) {
				case 0 -> -0.75f;
				case 1 -> -0.5f;
				case 2 -> -0.25f;
				case 3 -> 0.0f;
				case 4 -> 0.25f;
				case 5 -> 0.5f;
				default -> 0.75f;
			};
		}
		return ordinalOffset(ordinal, count, 1.5f);
	}
}
