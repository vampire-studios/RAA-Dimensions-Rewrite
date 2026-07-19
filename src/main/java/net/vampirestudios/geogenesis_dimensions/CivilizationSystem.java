package net.vampirestudios.geogenesis_dimensions;

import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Random;
import java.util.Set;

/**
 * Lightweight port of the old RAA Dimensions civilization simulation.
 * <p>
 * The old system generated proto-dimensions, placed a handful of civilizations
 * into them, simulated survival/tech level, then spread influence to nearby
 * dimensions. This version keeps that idea but makes it deterministic from the
 * world seed and independent from the old RAA Core name-generation APIs.
 */
public final class CivilizationSystem {
	static final int CORRUPTED = 0b1;
	static final int DEAD = 0b10;
	static final int ABANDONED = 0b100;
	static final int LUSH = 0b1000;
	static final int CIVILIZED = 0b10000;
	static final int MOLTEN = 0b100000;
	static final int DRY = 0b1000000;
	static final int TECTONIC = 0b10000000;
	static final int FROZEN = 0b100000000;
	static final int LUCID = 0b1000000000;
	static final int SPACE_LIKE = 0b10000000000;

	private static final String[] CIV_PREFIXES = {
			"ast", "arc", "av", "aan", "arx", "asc", "brad", "cul", "can", "cor", "cas", "dr", "dor", "gar", "eil",
			"fin", "for", "inver", "frost", "hard", "drom", "dom", "dun", "orm", "fal", "rang", "lang", "magna",
			"kal", "kald", "jald", "myndyn", "pen", "nor", "ael", "aer", "alba", "am", "an", "bar", "bel",
			"bryn", "caer", "dal", "eber", "el", "fen", "hal", "har", "il", "isk", "jor", "kaer", "kel",
			"lin", "marn", "mer", "nal", "or", "os", "quin", "ral", "ren", "sarn", "sel", "tor", "ul",
			"val", "wyn", "yth", "zan"
	};

	private static final String[] CIV_SUFFIXES = {
			"landia", "umbria", "land", "bury", "bex", "bal", "carden", "caster", "combe", "cul", "dale", "din",
			"dol", "field", "gard", "fell", "ham", "em", "howe", "lyng", "edra", "nor", "stead", "strath", "rigg",
			"tun", "ton", "weald", "wold", "wick", "worth", "warth", "werth", "egar", "ster", "pol", "erro",
			"ruan", "ance", "em", "which", "bourne", "bern", "barne", "ardine", "keth", "eld", "way",
			"acre", "ara", "avar", "bridge", "brook", "burg", "cliff", "crown", "dell", "dor", "drim",
			"fall", "fold", "gate", "garth", "grove", "haven", "hold", "holm", "hurst", "keep", "mere",
			"moor", "reach", "ryn", "shade", "shire", "spire", "thal", "thar", "vale", "vard", "watch"
	};

	private CivilizationSystem() {}

	public record DimensionPlan(long seed, TerrainProfile profile) {}

	public record History(
			long seed,
			TerrainProfile profile,
			int flags,
			float temperature,
			float scale,
			double x,
			double y,
			String homeCivilization,
			int homeCivilizationTechLevel,
			Map<String, Double> influences
	) {
		public boolean hasFlag(int flag) {
			return (flags & flag) == flag;
		}

		public boolean isDead() {
			return hasFlag(DEAD);
		}

		public boolean isAbandoned() {
			return hasFlag(ABANDONED);
		}

		public boolean isCivilized() {
			return hasFlag(CIVILIZED);
		}

		public boolean hasCivilizationInfluence() {
			return !influences.isEmpty();
		}
	}

	private static final class ProtoDimension {
		private final long seed;
		private final TerrainProfile profile;
		private final float temperature;
		private final float scale;
		private final double x;
		private final double y;
		private final Map<String, Double> influences = new LinkedHashMap<>();
		private int flags;
		private String homeCivilization = "";
		private int homeCivilizationTechLevel;

		private ProtoDimension(DimensionPlan plan, Random random) {
			this.seed = plan.seed();
			this.profile = plan.profile();
			this.temperature = baseTemperature(plan.profile()) + randomFloat(random, -0.15f, 0.15f);
			this.scale = randomFloat(random, 0.0f, 2.0f);
			this.x = random.nextDouble();
			this.y = random.nextDouble();
			this.flags = flagsFor(plan.profile(), random);
		}

		private History toHistory() {
			int cleanedFlags = hasFlag(DEAD) ? flags & ~LUSH : flags;
			return new History(
					seed,
					profile,
					cleanedFlags,
					temperature,
					scale,
					x,
					y,
					homeCivilization,
					homeCivilizationTechLevel,
					Collections.unmodifiableMap(new LinkedHashMap<>(influences))
			);
		}

		private boolean hasFlag(int flag) {
			return (flags & flag) == flag;
		}

		private void setDead() {
			flags |= DEAD;
			flags &= ~LUSH;
		}

		private void setAbandoned() {
			flags |= ABANDONED;
		}

		private void setCivilized() {
			flags |= CIVILIZED;
		}

		private void addInfluence(String name, double percent) {
			influences.put(name, percent);
		}
	}

	private static final class Civilization {
		private final String name;
		private final ProtoDimension home;
		private double influenceRadius;
		private int techLevel;

		private Civilization(String name, ProtoDimension home) {
			this.name = name;
			this.home = home;
			this.home.homeCivilization = name;
		}

		private void simulate(Random random) {
			if (home.hasFlag(DEAD) || home.hasFlag(MOLTEN) || home.hasFlag(DRY)) {
				boolean survived = false;
				for (int i = 0; i < randomInt(random, 3, 5); i++) {
					survived = chance(random, 6);
					if (survived) break;
				}
				if (!survived) return;
				influenceRadius += randomFloat(random, 0.05f, 0.1f);
			}

			if (home.temperature < 0.5f || home.temperature > 1.5f) {
				boolean survived = false;
				int rolls = 2;
				if (home.temperature < 0.5f) rolls += Math.round(home.temperature * 8.0f);
				if (home.temperature > 1.5f) rolls += Math.round(Math.abs(2.0f - home.temperature) * 8.0f);
				for (int i = 0; i < rolls; i++) {
					survived = chance(random, 6);
					if (survived) break;
				}
				if (!survived) return;
				influenceRadius += randomFloat(random, rolls / 80.0f, (rolls / 80.0f) * 2.0f);
			}

			techLevel++;
			influenceRadius += randomFloat(random, 0.025f, 0.05f);
			influenceRadius += Math.abs(1.0f - home.temperature) / 4.0f;

			if (home.hasFlag(LUSH)) {
				influenceRadius += randomFloat(random, 0.1f, 0.15f);
				techLevel++;
			}

			if (home.scale < 0.75f) {
				influenceRadius += home.scale / 4.0f;
				techLevel++;
			}

			if (chance(random, 6)) {
				influenceRadius += randomFloat(random, 0.025f, 0.05f);
				techLevel++;
			}
			if (chance(random, 6)) {
				influenceRadius += randomFloat(random, 0.025f, 0.05f);
				techLevel++;
			}

			finalizeInfluence();
			home.homeCivilizationTechLevel = techLevel;

			if (techLevel >= 2) home.setAbandoned();
			if (techLevel >= 3) home.setCivilized();
			if (techLevel == 3 && chance(random, 6)) home.setDead();
			if (techLevel >= 4 && chance(random, 4)) home.setDead();
		}

		private void finalizeInfluence() {
			if (techLevel == 1 && influenceRadius > 0.15) influenceRadius = 0.15;
			if (techLevel == 2 && influenceRadius > 0.35) influenceRadius = 0.35;
			if (techLevel == 3 && influenceRadius > 0.55) influenceRadius = 0.55;
		}
	}

	public static Map<Long, History> generate(long worldSeed, List<DimensionPlan> plans) {
		Random random = new Random(worldSeed ^ 0x5DEECE66DL);
		List<ProtoDimension> dimensions = new ArrayList<>();
		for (DimensionPlan plan : plans) {
			dimensions.add(new ProtoDimension(plan, random));
		}

		List<Civilization> civilizations = generateCivilizations(random, dimensions);
		for (Civilization civilization : civilizations) {
			civilization.simulate(random);
		}
		spreadInfluence(random, dimensions, civilizations);

		Map<Long, History> histories = new LinkedHashMap<>();
		for (ProtoDimension dimension : dimensions) {
			histories.put(dimension.seed, dimension.toHistory());
		}
		return histories;
	}

	private static List<Civilization> generateCivilizations(Random random, List<ProtoDimension> dimensions) {
		List<Civilization> civilizations = new ArrayList<>();
		Set<ProtoDimension> usedHomes = new HashSet<>();
		Set<String> usedNames = new HashSet<>();
		int attempts = Math.clamp(dimensions.size(), 1, 15);

		for (int i = 0; i < attempts; i++) {
			ProtoDimension home = dimensions.get(random.nextInt(dimensions.size()));
			if (!usedHomes.add(home)) continue;

			String name = uniqueCivilizationName(random, usedNames);
			civilizations.add(new Civilization(name, home));
		}

		return civilizations;
	}

	private static void spreadInfluence(Random random, List<ProtoDimension> dimensions, List<Civilization> civilizations) {
		for (Civilization civilization : civilizations) {
			if (civilization.techLevel == 0) continue;

			for (ProtoDimension dimension : dimensions) {
				if (dimension == civilization.home) {
					dimension.addInfluence(civilization.name, 1.0);
					continue;
				}

				double distance = distance(dimension.x, dimension.y, civilization.home.x, civilization.home.y);
				if (distance > civilization.influenceRadius) continue;

				double percent = (civilization.influenceRadius - distance) / civilization.influenceRadius;
				dimension.addInfluence(civilization.name, percent);

				if (percent > 0.40 && civilization.techLevel >= 2 && chance(random, 5)) {
					dimension.setAbandoned();
				}
				if (percent > 0.60) {
					if (civilization.techLevel >= 2 && chance(random, 4)) dimension.setAbandoned();
					if (civilization.techLevel >= 3 && chance(random, 5)) dimension.setDead();
				}
				if (percent > 0.80) {
					if (civilization.techLevel >= 2 && chance(random, 3)) dimension.setAbandoned();
					if (civilization.techLevel >= 3 && chance(random, 4)) dimension.setDead();
				}
				if (percent > 0.70 && civilization.techLevel >= 3) {
					dimension.setCivilized();
				}
			}
		}
	}

	private static int flagsFor(TerrainProfile profile, Random random) {
		int flags = 0;
		switch (profile) {
			case NORMAL, PLAINS, ARCHIPELAGO, OCEANIC, MARSHLAND, BASINS -> flags |= LUSH;
			case INFERNAL -> flags |= MOLTEN | DRY | TECTONIC;
			case ABYSSAL, STRATA -> flags |= DEAD | TECTONIC;
			case VOID, CRATERED, SKYLANDS -> flags |= SPACE_LIKE;
			case CAVERNS, RIFTS, MOUNTAINS, HIGHLANDS, SPIRES, CANYONS, PLATEAUS -> flags |= TECTONIC;
			case DUNES -> flags |= DRY;
			case CHAOTIC -> {
				if (chance(random, 2)) flags |= LUSH;
				if (chance(random, 3)) flags |= DRY;
				if (chance(random, 4)) flags |= SPACE_LIKE;
				if (chance(random, 4)) flags |= TECTONIC;
			}
			default -> {
			}
		}
		if (isUnderground(profile) && chance(random, 3)) flags |= TECTONIC;
		if (chance(random, 20)) flags |= LUCID;
		return flags;
	}

	private static float baseTemperature(TerrainProfile profile) {
		return switch (profile) {
			case INFERNAL -> 1.75f;
			case ABYSSAL, VOID, CRATERED -> 0.35f;
			case SKYLANDS, MOUNTAINS -> 0.55f;
			case CAVERNS, STRATA -> 0.65f;
			case DUNES, CANYONS -> 1.35f;
			default -> 0.8f;
		};
	}

	private static boolean isUnderground(TerrainProfile profile) {
		return switch (profile) {
			case CAVERNS, ABYSSAL, STRATA -> true;
			default -> false;
		};
	}

	private static String uniqueCivilizationName(Random random, Set<String> usedNames) {
		for (int i = 0; i < 100; i++) {
			String name = civilizationName(random);
			if (usedNames.add(name)) return name;
		}
		String fallback = civilizationName(random) + " " + (usedNames.size() + 1);
		usedNames.add(fallback);
		return fallback;
	}

	private static String civilizationName(Random random) {
		String prefix = CIV_PREFIXES[random.nextInt(CIV_PREFIXES.length)];
		String suffix = CIV_SUFFIXES[random.nextInt(CIV_SUFFIXES.length)];
		return titleCase(combine(prefix, suffix));
	}

	private static String combine(String a, String b) {
		if (a.isEmpty() || b.isEmpty()) return a + b;

		char bStart = b.charAt(0);
		char aEnd = a.charAt(a.length() - 1);
		if (bStart == aEnd) b = b.substring(1);
		if (isConsonant(aEnd) && isConsonant(bStart)) {
			return a + (aEnd == 'd' ? 'o' : 'u') + b;
		}

		return a + b;
	}

	private static boolean isConsonant(char ch) {
		return switch (ch) {
			case 'a', 'e', 'i', 'o', 'u', 'y' -> false;
			default -> true;
		};
	}

	private static String titleCase(String text) {
		if (text.isEmpty()) return text;
		return Character.toUpperCase(text.charAt(0)) + text.substring(1);
	}

	private static boolean chance(Random random, int bound) {
		return random.nextInt(bound) == 0;
	}

	private static int randomInt(Random random, int minInclusive, int maxExclusive) {
		return minInclusive + random.nextInt(maxExclusive - minInclusive);
	}

	private static float randomFloat(Random random, float min, float max) {
		return min + random.nextFloat() * (max - min);
	}

	private static double distance(double x1, double y1, double x2, double y2) {
		double x = x2 - x1;
		double y = y2 - y1;
		return Math.sqrt(x * x + y * y);
	}
}
