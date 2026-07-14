package net.vampirestudios.geogenesis_dimensions.material;

/**
 * OKLab/OKLCh color math, ported near-verbatim from RAA-Materials'
 * {@code net.vampirestudios.geogenMaterials.palette.OKLCh} - self-contained, no
 * Minecraft dependency, so it copies over unchanged. Used instead of
 * {@code Color.HSBtoRGB} because OKLCh gives perceptually uniform lightness/chroma,
 * so randomly rolled material colors don't skew muddy or oversaturated the way naive
 * HSB rolls tend to.
 */
final class OKLCh {

	private OKLCh() {}

	private static int safeSRGB(float r, float g, float b) {
		r = Math.max(0f, Math.min(1f, r));
		g = Math.max(0f, Math.min(1f, g));
		b = Math.max(0f, Math.min(1f, b));
		int red = Math.round((float) Math.pow(r, 1 / 2.2) * 255f);
		int green = Math.round((float) Math.pow(g, 1 / 2.2) * 255f);
		int blue = Math.round((float) Math.pow(b, 1 / 2.2) * 255f);
		return (0xFF << 24) | (red << 16) | (green << 8) | blue;
	}

	/** Converts OKLab coordinates (L, a, b) to a packed ARGB int, compressing chroma near shadows/highlights. */
	static int oklabToSRGB(float L, float A, float B) {
		float C = (float) Math.sqrt(A * A + B * B);
		float h = (float) Math.atan2(B, A);
		float fade = L < 0.2f ? L / 0.2f : (L > 0.8f ? (1f - L) / 0.2f : 1f);
		C *= Math.clamp(fade, 0f, 1f);
		A = (float) (Math.cos(h) * C);
		B = (float) (Math.sin(h) * C);

		float l_ = L + 0.3963377774f * A + 0.2158037573f * B;
		float m_ = L - 0.1055613458f * A - 0.0638541728f * B;
		float s_ = L - 0.0894841775f * A - 1.2914855480f * B;

		float l = l_ * l_ * l_;
		float m = m_ * m_ * m_;
		float s = s_ * s_ * s_;

		return safeSRGB(
				+4.0767416621f * l - 3.3077115913f * m + 0.2309699292f * s,
				-1.2684380046f * l + 2.6097574011f * m - 0.3413193965f * s,
				-0.0041960863f * l - 0.7034186147f * m + 1.7076147010f * s
		);
	}

	/** Converts polar OKLCh (L, C, h in radians) to a packed ARGB int. */
	static int oklch(float L, float C, float h) {
		float A = (float) (Math.cos(h) * C);
		float B = (float) (Math.sin(h) * C);
		return oklabToSRGB(L, A, B);
	}
}
