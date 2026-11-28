package net.vampirestudios.geogenesis_dimensions.material;

/**
 * OKLab/OKLCh color math, ported near-verbatim from RAA-Materials'
 * {@code net.vampirestudios.geogenMaterials.palette.OKLCh} - self-contained, no
 * Minecraft dependency. Used for perceptually uniform material and biome color
 * generation so colors stay vivid and harmonious instead of skewing muddy or neon.
 */
public final class OKLCh {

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
	public static int oklabToSRGB(float L, float A, float B) {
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
	public static int oklch(float L, float C, float h) {
		float A = (float) (Math.cos(h) * C);
		float B = (float) (Math.sin(h) * C);
		return oklabToSRGB(L, A, B);
	}

	/**
	 * Shifts a {@code #RRGGBB} hex color perceptually in OKLCh space (lightness, chroma,
	 * and hue in radians) while keeping it within safe, pleasing sRGB bounds.
	 */
	public static String shiftHex(String hex, float deltaL, float deltaC, float deltaHueRad) {
		if (hex == null || !hex.matches("#[0-9a-fA-F]{6}")) return hex;
		int rgb = Integer.parseInt(hex.substring(1), 16);
		float r = (float) Math.pow(((rgb >> 16) & 0xFF) / 255.0, 2.2);
		float g = (float) Math.pow(((rgb >> 8) & 0xFF) / 255.0, 2.2);
		float b = (float) Math.pow((rgb & 0xFF) / 255.0, 2.2);

		float l = (float) Math.cbrt(0.4122214708f * r + 0.5363325363f * g + 0.0514459929f * b);
		float m = (float) Math.cbrt(0.2119034982f * r + 0.6806995451f * g + 0.1073969566f * b);
		float s = (float) Math.cbrt(0.0883024619f * r + 0.2817188376f * g + 0.6299787005f * b);

		float L = 0.2104542553f * l + 0.7936177850f * m - 0.0040720468f * s;
		float A = 1.9779984951f * l - 2.4285922050f * m + 0.4505937099f * s;
		float B = 0.0259040371f * l + 0.7827717662f * m - 0.8086757660f * s;

		float C = (float) Math.sqrt(A * A + B * B);
		float h = (float) Math.atan2(B, A);

		float nextL = Math.clamp(L + deltaL, 0.08f, 0.94f);
		float nextC = Math.clamp(C + deltaC, 0.0f, 0.26f);
		float nextH = h + deltaHueRad;
		int out = oklch(nextL, nextC, nextH) & 0xFFFFFF;
		return String.format("#%06x", out);
	}
}
