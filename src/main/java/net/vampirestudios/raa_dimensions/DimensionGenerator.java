package net.vampirestudios.raa_dimensions;

import java.util.Random;

public class DimensionGenerator {

	// 1. Hierarchy: Dimension Type determines the high-level shape
	public enum DimensionType {
		OVERWORLD,          // Earth-like, varied
		CAVES,              // Underground, enclosed
		NETHER_LIKE,        // Hot, enclosed, lava
		FLOATING_ISLANDS    // Sky, void, ethereal
	}

	// 2. Themes control names & palettes
	public enum Theme {
		HELLISH,
		ETHEREAL,
		ALIEN,
		NATURAL,
		FUNGAL
	}

	// 3. Extra world-level properties

	public enum Gravity {
		LOW, NORMAL, HIGH
	}

	public enum HazardLevel {
		SAFE, RISKY, DEADLY
	}

	public enum SkyStyle {
		NORMAL,
		ENCLOSED,
		ETERNAL_NIGHT,
		ETERNAL_DAY,
		NEBULA
	}

	public enum LiquidKind {
		WATER,
		LAVA,
		EXOTIC,
		NONE
	}

	public enum BiomeCategory {
		LAND,
		OCEAN,
		CAVE,
		FLOATING
	}

	private static final Random random = new Random();

	// Container for a generated dimension config
	public static class DimensionConfig {
		public final int id;
		public final DimensionType type;
		public final Theme theme;
		public final Gravity gravity;
		public final HazardLevel hazard;
		public final SkyStyle skyStyle;
		public final boolean breathableAir;
		public final float baseTemperature; // -1.0 (very cold) to 2.0 (very hot-ish)
		public final LiquidKind liquidKind;
		public final String liquidName;
		public final boolean hasWaterLikeLiquid;
		public final String name;

		public DimensionConfig(
				int id,
				DimensionType type,
				Theme theme,
				Gravity gravity,
				HazardLevel hazard,
				SkyStyle skyStyle,
				boolean breathableAir,
				float baseTemperature,
				LiquidKind liquidKind,
				String liquidName,
				boolean hasWaterLikeLiquid,
				String name
		) {
			this.id = id;
			this.type = type;
			this.theme = theme;
			this.gravity = gravity;
			this.hazard = hazard;
			this.skyStyle = skyStyle;
			this.breathableAir = breathableAir;
			this.baseTemperature = baseTemperature;
			this.liquidKind = liquidKind;
			this.liquidName = liquidName;
			this.hasWaterLikeLiquid = hasWaterLikeLiquid;
			this.name = name;
		}
	}

	// Biome result holder
	public static class BiomeProfile {
		public final String name;
		public final BiomeCategory category;
		public final float temperature;
		public final HazardLevel hazard;
		public final String skyColor;
		public final String grassColor;
		public final String waterColor;
		public final String waterFogColor;

		public BiomeProfile(
				String name,
				BiomeCategory category,
				float temperature,
				HazardLevel hazard,
				String skyColor,
				String grassColor,
				String waterColor,
				String waterFogColor
		) {
			this.name = name;
			this.category = category;
			this.temperature = temperature;
			this.hazard = hazard;
			this.skyColor = skyColor;
			this.grassColor = grassColor;
			this.waterColor = waterColor;
			this.waterFogColor = waterFogColor;
		}
	}

	public static void main(String[] args) {
		// Optional CLI seed
		long seed = (args.length > 0) ? parseSeed(args[0]) : System.currentTimeMillis();
		random.setSeed(seed);

		System.out.println("=== PROCEDURAL DIMENSION REPORT ===");
		System.out.println("Seed: " + seed);
		System.out.println();

		// Generate 5 dimensions
		for (int i = 1; i <= 5; i++) {
			DimensionConfig config = generateFullDimension(i);
			System.out.println("\n--------------------------------------------------\n");
		}
	}

	private static long parseSeed(String arg) {
		try {
			return Long.parseLong(arg);
		} catch (NumberFormatException e) {
			return arg.hashCode();
		}
	}

	// High-level orchestration
	public static DimensionConfig generateFullDimension(int id) {
		// Step 1: Select Dimension Type
		DimensionType type = DimensionType.values()[random.nextInt(DimensionType.values().length)];

		// Step 2: derive Theme from Type
		Theme theme = pickThemeForType(type);

		// Step 3: Build world-level config (liquid, gravity, hazard, etc.)
		DimensionConfig config = buildDimensionConfig(id, type, theme);

		// Print header
		printDimensionHeader(config);

		// Step 4: Generate Biomes
		System.out.println(">> Generating Biomes (Target: 20–30)...");
		System.out.println(String.format(
				"%-25s | %-8s | %-4s | %-6s | %-9s | %-9s | %-9s",
				"BIOME NAME", "CATEGORY", "TEMP", "HAZ", "SKY", "GRASS", "WATER"
		));
		System.out.println("------------------------------------------------------------------------------------------");

		int numBiomes = random.nextInt(11) + 20; // 20–30 inclusive
		for (int j = 0; j < numBiomes; j++) {
			BiomeProfile biome = generateBiomeProfile(config);
			printBiomeRow(biome);
		}

		return config;
	}

	private static Theme pickThemeForType(DimensionType type) {
		switch (type) {
			case NETHER_LIKE:
				return Theme.HELLISH;
			case FLOATING_ISLANDS:
				return random.nextBoolean() ? Theme.ETHEREAL : Theme.ALIEN;
			case CAVES:
				return random.nextBoolean() ? Theme.FUNGAL : Theme.HELLISH;
			case OVERWORLD:
			default:
				return random.nextInt(10) > 7 ? Theme.ALIEN : Theme.NATURAL;
		}
	}

	private static DimensionConfig buildDimensionConfig(int id, DimensionType type, Theme theme) {
		// Gravity
		Gravity gravity;
		switch (type) {
			case FLOATING_ISLANDS -> gravity = random.nextBoolean() ? Gravity.LOW : Gravity.NORMAL;
			case CAVES -> gravity = Gravity.NORMAL;
			case NETHER_LIKE -> gravity = random.nextInt(10) < 3 ? Gravity.HIGH : Gravity.NORMAL;
			default -> gravity = Gravity.NORMAL;
		}

		// Hazard level
		HazardLevel hazard;
		switch (theme) {
			case HELLISH -> hazard = HazardLevel.DEADLY;
			case ALIEN -> hazard = random.nextBoolean() ? HazardLevel.RISKY : HazardLevel.DEADLY;
			case FUNGAL -> hazard = HazardLevel.RISKY;
			case ETHEREAL -> hazard = random.nextInt(10) < 2 ? HazardLevel.RISKY : HazardLevel.SAFE;
			default -> hazard = HazardLevel.SAFE;
		}

		// Sky style
		SkyStyle skyStyle;
		switch (type) {
			case CAVES -> skyStyle = SkyStyle.ENCLOSED;
			case NETHER_LIKE -> skyStyle = random.nextBoolean() ? SkyStyle.ENCLOSED : SkyStyle.ETERNAL_NIGHT;
			case FLOATING_ISLANDS -> skyStyle = random.nextBoolean() ? SkyStyle.NEBULA : SkyStyle.NORMAL;
			default -> {
				int r = random.nextInt(10);
				if (r < 2) skyStyle = SkyStyle.ETERNAL_DAY;
				else if (r < 4) skyStyle = SkyStyle.ETERNAL_NIGHT;
				else skyStyle = SkyStyle.NORMAL;
			}
		}

		// Breathable air
		boolean breathableAir;
		switch (theme) {
			case ALIEN -> breathableAir = random.nextInt(10) < 3 ? false : true;
			case HELLISH -> breathableAir = random.nextInt(10) < 4 ? false : true;
			default -> breathableAir = true;
		}

		// Base temperature
		float baseTemp;
		switch (theme) {
			case HELLISH -> baseTemp = 1.5f + random.nextFloat() * 0.5f;      // 1.5–2.0
			case FUNGAL -> baseTemp = 0.4f + random.nextFloat() * 0.4f;       // 0.4–0.8
			case ETHEREAL -> baseTemp = 0.0f + random.nextFloat() * 1.0f;     // 0–1
			case ALIEN -> baseTemp = -0.5f + random.nextFloat() * 2.5f;       // -0.5–2.0
			case NATURAL -> baseTemp = -0.2f + random.nextFloat() * 1.4f;     // -0.2–1.2
			default -> baseTemp = 0.7f;
		}

		// Liquid type
		LiquidKind liquidKind = LiquidKind.WATER;
		String liquidName = "Water";
		boolean hasWaterLikeLiquid = true;

		if (type == DimensionType.NETHER_LIKE) {
			if (random.nextInt(10) < 7) {
				liquidKind = LiquidKind.LAVA;
				liquidName = "Lava";
				hasWaterLikeLiquid = false;
			} else {
				liquidKind = LiquidKind.EXOTIC;
				liquidName = "Scalding Red Water";
				hasWaterLikeLiquid = true;
			}
		} else if (theme == Theme.ALIEN) {
			liquidKind = LiquidKind.EXOTIC;
			if (random.nextBoolean()) {
				liquidName = "Toxic Sludge";
			} else {
				liquidName = "Iridescent Plasma";
			}
			hasWaterLikeLiquid = true; // still “water slot” but exotic
		} else if (type == DimensionType.CAVES && random.nextInt(10) < 3) {
			// Dry cave worlds
			liquidKind = LiquidKind.NONE;
			liquidName = "None (Dry Caverns)";
			hasWaterLikeLiquid = false;
		}

		// Dimension name
		String dimName = "The " + generateSyllabicName(theme);

		return new DimensionConfig(
				id,
				type,
				theme,
				gravity,
				hazard,
				skyStyle,
				breathableAir,
				baseTemp,
				liquidKind,
				liquidName,
				hasWaterLikeLiquid,
				dimName
		);
	}

	private static void printDimensionHeader(DimensionConfig config) {
		System.out.println("DIMENSION #" + config.id + ": " + config.name.toUpperCase());
		System.out.println("Type:        " + config.type);
		System.out.println("Theme:       " + config.theme);
		System.out.println("Gravity:     " + config.gravity);
		System.out.println("Hazard:      " + config.hazard);
		System.out.println("Sky:         " + config.skyStyle);
		System.out.println("Breathable:  " + (config.breathableAir ? "Yes" : "No"));
		System.out.println("Base Temp:   " + String.format("%.2f", config.baseTemperature));
		System.out.println("Liquid:      " + config.liquidName + " (" + config.liquidKind + ")");
		System.out.println();
	}

	private static BiomeProfile generateBiomeProfile(DimensionConfig config) {
		Theme theme = config.theme;
		DimensionType type = config.type;
		boolean hasWater = config.hasWaterLikeLiquid;

		// Category based on dimension type, with some randomness
		BiomeCategory category;
		switch (type) {
			case CAVES -> category = BiomeCategory.CAVE;
			case FLOATING_ISLANDS -> category = BiomeCategory.FLOATING;
			case NETHER_LIKE -> {
				int r = random.nextInt(10);
				if (r < 2) category = BiomeCategory.OCEAN; // lava seas
				else category = BiomeCategory.LAND;
			}
			case OVERWORLD:
				default -> {
					int r = random.nextInt(10);
					if (r < 3) category = BiomeCategory.OCEAN;
					else category = BiomeCategory.LAND;
				}
		}

		// Name
		String biomeName = generateDescriptiveName(theme);

		// Temperature: base + small variation depending on category
		float tempOffset = switch (category) {
			case OCEAN -> -0.1f + random.nextFloat() * 0.2f;
			case FLOATING -> -0.3f + random.nextFloat() * 0.4f;
			case CAVE -> -0.2f + random.nextFloat() * 0.3f;
			case LAND -> -0.15f + random.nextFloat() * 0.3f;
		};
		float temperature = clamp(config.baseTemperature + tempOffset, -1.0f, 2.5f);

		// Biome-level hazard: tweak around dimension hazard
		HazardLevel biomeHazard = mutateHazard(config.hazard);

		// Colors
		String skyColor;
		if (config.skyStyle == SkyStyle.ENCLOSED) {
			skyColor = "Enclosed";
		} else {
			skyColor = generateColor(theme, "sky");
		}

		String grassColor = generateColor(theme, "grass");

		String waterColor;
		String waterFogColor;
		if (hasWater && config.liquidKind != LiquidKind.NONE) {
			// “Water slot” uses exotic colors but still generated per theme
			waterColor = generateColor(theme, "water");
			waterFogColor = generateColor(theme, "water_fog");
		} else if (config.liquidKind == LiquidKind.LAVA) {
			waterColor = "#ff4a00";
			waterFogColor = "#7f2400";
		} else {
			waterColor = "-";
			waterFogColor = "-";
		}

		return new BiomeProfile(
				biomeName,
				category,
				temperature,
				biomeHazard,
				skyColor,
				grassColor,
				waterColor,
				waterFogColor
		);
	}

	private static void printBiomeRow(BiomeProfile biome) {
		System.out.println(String.format(
				"%-25s | %-8s | %-4s | %-6s | %-9s | %-9s | %-9s",
				biome.name,
				biome.category,
				String.format("%.2f", biome.temperature),
				biome.hazard,
				biome.skyColor,
				biome.grassColor,
				biome.waterColor
		));
	}

	private static HazardLevel mutateHazard(HazardLevel base) {
		int roll = random.nextInt(10);
		return switch (base) {
			case SAFE -> (roll < 2) ? HazardLevel.RISKY : HazardLevel.SAFE;
			case RISKY -> {
				if (roll < 3) yield HazardLevel.SAFE;
				else if (roll > 7) yield HazardLevel.DEADLY;
				else yield HazardLevel.RISKY;
			}
			case DEADLY -> (roll < 2) ? HazardLevel.RISKY : HazardLevel.DEADLY;
		};
	}

	private static float clamp(float v, float min, float max) {
		if (v < min) return min;
		if (v > max) return max;
		return v;
	}

	// --- COLOR GENERATOR (your original idea, tweaked a bit) ---

	private static String generateColor(Theme theme, String objType) {
		int r = 0, g = 0, b = 0;

		switch (theme) {
			case HELLISH:
				if (objType.contains("water")) {
					// Blood water or dark murky red
					r = random.nextInt(100) + 100;
					g = 0;
					b = 0;
					if (objType.equals("water_fog")) {
						r = Math.max(0, r - 40);
					}
				} else {
					// Environment (Fog/Sky/Grass) - Reds/Oranges/Greys
					r = random.nextInt(155) + 100;
					g = random.nextInt(80);
					b = random.nextInt(50);
				}
				break;
			case ETHEREAL:
				if (objType.contains("water")) {
					// Crystal clear cyan/purple water
					r = random.nextInt(100);
					g = random.nextInt(100) + 100;
					b = 255;
				} else {
					// Environment - Purples/Pinks
					r = random.nextInt(100) + 100;
					g = random.nextInt(100);
					b = random.nextInt(155) + 100;
				}
				break;
			case ALIEN:
				if (objType.contains("water")) {
					// Neon slime (Green) or Purple ooze
					if (random.nextBoolean()) {
						r = 0;
						g = 255;
						b = 50;
					} else {
						r = 180;
						g = 0;
						b = 255;
					}
				} else {
					// Environment - High Saturation
					r = random.nextInt(255);
					g = random.nextInt(255);
					b = random.nextInt(255);
					if (random.nextBoolean()) g = 255;
					else b = 255;
				}
				break;
			case FUNGAL:
				if (objType.contains("water")) {
					// Murky brown/green water
					r = 50;
					g = random.nextInt(50) + 50;
					b = 30;
				} else {
					// Environment - Dark Greens/Browns
					r = random.nextInt(100) + 50;
					g = random.nextInt(50);
					b = random.nextInt(100) + 50;
				}
				break;
			case NATURAL:
				if (objType.equals("grass")) {
					r = 30;
					g = 100 + random.nextInt(100);
					b = 30;
				} else if (objType.equals("sky")) {
					r = 100;
					g = 150 + random.nextInt(50);
					b = 255;
				} else if (objType.equals("water")) {
					r = 0;
					g = random.nextInt(100);
					b = 200 + random.nextInt(55); // Deep Blue
				} else if (objType.equals("water_fog")) {
					r = 0;
					g = 0;
					b = 100; // Dark Navy
				} else { // fog / misc
					r = 200;
					g = 200;
					b = 200;
				}
				break;
		}

		// Return standard Hex format
		return String.format("#%02x%02x%02x", r, g, b);
	}

	// --- NAME GENERATORS (your originals, kept & reused) ---

	private static String generateSyllabicName(Theme theme) {
		String[] prefixes, cores, suffixes;
		switch (theme) {
			case HELLISH -> {
				prefixes = new String[]{"Kraz", "Vold", "Gorg", "Ign"};
				cores = new String[]{"rak", "dur", "goth"};
				suffixes = new String[]{"gor", "ath", "oz"};
			}
			case ETHEREAL -> {
				prefixes = new String[]{"Lume", "El", "Aea", "Oryn"};
				cores = new String[]{"ith", "llon", "ae"};
				suffixes = new String[]{"ia", "on", "us"};
			}
			case ALIEN -> {
				prefixes = new String[]{"Xeno", "Zyl", "Qwa", "Vex"};
				cores = new String[]{"or", "ix", "az"};
				suffixes = new String[]{"us", "ix", "nar"};
			}
			case FUNGAL -> {
				prefixes = new String[]{"Myco", "Spor", "Fung"};
				cores = new String[]{"us", "oid", "an"};
				suffixes = new String[]{"ia", "ea", "ys"};
			}
			default -> {
				prefixes = new String[]{"Terra", "Gaea", "Hyl"};
				cores = new String[]{"or", "an", "is"};
				suffixes = new String[]{"ia", "on", "a"};
			}
		}
		return prefixes[random.nextInt(prefixes.length)]
				+ cores[random.nextInt(cores.length)]
				+ suffixes[random.nextInt(suffixes.length)];
	}

	private static String generateDescriptiveName(Theme theme) {
		String[] adjectives, nouns;
		switch (theme) {
			case HELLISH -> {
				adjectives = new String[]{"Burning", "Scorched", "Ashen", "Molten"};
				nouns = new String[]{"Wastes", "Peaks", "Abyss", "Caverns"};
			}
			case ETHEREAL -> {
				adjectives = new String[]{"Singing", "Floating", "Misty", "Starlight"};
				nouns = new String[]{"Isles", "Void", "Sanctuary", "Expanse"};
			}
			case ALIEN -> {
				adjectives = new String[]{"Toxic", "Crystal", "Neon", "Warped"};
				nouns = new String[]{"Marshes", "Hives", "Spikes", "Nexus"};
			}
			case FUNGAL -> {
				adjectives = new String[]{"Rotting", "Spotted", "Glowing", "Damp"};
				nouns = new String[]{"Forest", "Groves", "Depths", "Mycelium"};
			}
			default -> {
				adjectives = new String[]{"Dense", "Snowy", "Verdant", "Ancient"};
				nouns = new String[]{"Plains", "Forest", "Tundra", "Valley"};
			}
		}
		return adjectives[random.nextInt(adjectives.length)] + " " + nouns[random.nextInt(nouns.length)];
	}
}
