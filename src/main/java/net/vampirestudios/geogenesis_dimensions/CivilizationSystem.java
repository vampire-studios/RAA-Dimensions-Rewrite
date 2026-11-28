package net.vampirestudios.geogenesis_dimensions;

import java.util.ArrayList;
import java.util.Collections;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Random;
import java.util.Set;

import static net.vampirestudios.geogenesis_dimensions.SeedMixer.channelRandom;
import static net.vampirestudios.geogenesis_dimensions.WorldgenMath.chance;
import static net.vampirestudios.geogenesis_dimensions.WorldgenMath.clamp;
import static net.vampirestudios.geogenesis_dimensions.WorldgenMath.randomFloat;

/**
 * Deterministic civilization simulation for the dimensions generated in one world.
 *
 * <p>The simulation operates directly on {@link TerrainSelection}; it no longer
 * translates terrain back into the removed {@code TerrainProfile} abstraction.
 * Physical topology and traits influence climate, habitability, hazards,
 * settlement success, technological development, and interdimensional reach.</p>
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

	private static final long SIMULATION_SALT = 0x5DEECE66DL;
	private static final int MAX_CIVILIZATIONS = 15;

	private static final String[] CIV_PREFIXES = {
			"ast", "arc", "av", "aan", "arx", "asc", "brad", "cul", "can", "cor", "cas", "dr", "dor", "gar", "eil",
			"fin", "for", "inver", "frost", "hard", "drom", "dom", "dun", "orm", "fal", "rang", "lang", "magna",
			"kal", "kald", "jald", "myndyn", "pen", "nor", "ael", "aer", "alba", "am", "an", "bar", "bel",
			"bryn", "caer", "dal", "eber", "el", "fen", "hal", "har", "il", "isk", "jor", "kaer", "kel",
			"lin", "marn", "mer", "nal", "or", "os", "quin", "ral", "ren", "sarn", "sel", "tor", "ul",
			"val", "wyn", "yth", "zan",
			"aldr", "ar", "ash", "bal", "ber", "bran", "brek", "cal", "car", "corm", "dahl", "dar",
			"eld", "er", "farn", "gal", "gorn", "grim", "harn", "hel", "ir", "is", "karn", "kor",
			"lor", "mal", "mor", "nar", "nord", "ol", "orv", "pyr", "rav", "rhon", "sol", "storn",
			"tal", "tarn", "tham", "thor", "tir", "vael", "var", "vel", "vorn", "wyr", "zel"
	};

	private static final String[] CIV_SUFFIXES = {
			"landia", "umbria", "land", "bury", "bex", "bal", "carden", "caster", "combe", "cul", "dale", "din",
			"dol", "field", "gard", "fell", "ham", "em", "howe", "lyng", "edra", "nor", "stead", "strath", "rigg",
			"tun", "ton", "weald", "wold", "wick", "worth", "warth", "werth", "egar", "ster", "pol", "erro",
			"ruan", "ance", "which", "bourne", "bern", "barne", "ardine", "keth", "eld", "way",
			"acre", "ara", "avar", "bridge", "brook", "burg", "cliff", "crown", "dell", "dor", "drim",
			"fall", "fold", "gate", "garth", "grove", "haven", "hold", "holm", "hurst", "keep", "mere",
			"moor", "reach", "ryn", "shade", "shire", "spire", "thal", "thar", "vale", "vard", "watch",
			"alor", "anor", "arch", "ath", "barrow", "beck", "bend", "bluff", "cairn", "crest", "croft",
			"den", "dros", "dun", "eth", "firth", "ford", "glen", "hall", "heath", "heim", "hollow",
			"isle", "kirk", "knoll", "ley", "mark", "march", "mont", "ness", "ora", "port", "ridge",
			"rock", "seth", "shaw", "shore", "side", "sound", "thorn", "tor", "vane", "ward", "well", "wyn"
	};

	private CivilizationSystem() {
	}

	/**
	 * Generation input for one dimension.
	 */
	public record DimensionPlan(long seed, TerrainSelection terrain) {
		public DimensionPlan {
			Objects.requireNonNull(terrain, "terrain");
		}

		public TerrainShape shape() {
			return terrain.shape();
		}

		public Set<TerrainTrait> traits() {
			return terrain.traits();
		}

		public boolean has(TerrainTrait trait) {
			return terrain.has(trait);
		}
	}

	/**
	 * Immutable result of the simulation for one dimension.
	 */
	public record History(
			long seed,
			TerrainSelection terrain,
			int flags,
			float temperature,
			float scale,
			double x,
			double y,
			String homeCivilization,
			int homeCivilizationTechLevel,
			Map<String, Double> influences
	) {
		public History {
			Objects.requireNonNull(terrain, "terrain");
			homeCivilization = homeCivilization == null ? "" : homeCivilization;
			influences = Collections.unmodifiableMap(new LinkedHashMap<>(influences));
		}

		public TerrainShape shape() {
			return terrain.shape();
		}

		public Set<TerrainTrait> traits() {
			return terrain.traits();
		}

		public boolean hasTrait(TerrainTrait trait) {
			return terrain.has(trait);
		}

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

		public boolean isLush() {
			return hasFlag(LUSH);
		}

		public boolean isMolten() {
			return hasFlag(MOLTEN);
		}

		public boolean isDry() {
			return hasFlag(DRY);
		}

		public boolean isFrozen() {
			return hasFlag(FROZEN);
		}

		public boolean isCorrupted() {
			return hasFlag(CORRUPTED);
		}

		public boolean isTectonic() {
			return hasFlag(TECTONIC);
		}

		public boolean isLucid() {
			return hasFlag(LUCID);
		}

		public boolean isSpaceLike() {
			return hasFlag(SPACE_LIKE);
		}

		/**
		 * Effective civilization tech tier (1..5) for structure selection: uses the home
		 * civilization's tech level when present, or derives a deterministic colonial tier
		 * (2..4) from the strongest external influence when this dimension was colonized.
		 */
		public int effectiveTechLevel() {
			if (homeCivilizationTechLevel > 0) {
				return homeCivilizationTechLevel;
			}
			if (influences.isEmpty()) {
				return 0;
			}
			double maxInfluence = influences.values().stream()
					.mapToDouble(Double::doubleValue)
					.max()
					.orElse(0.0);
			if (maxInfluence >= 0.78) return 4;
			if (maxInfluence >= 0.45) return 3;
			return 2;
		}

		public boolean hasCivilizationInfluence() {
			return !influences.isEmpty();
		}

		/**
		 * Temporary source-compatibility helper for callers that only used
		 * {@code history.profile().name()}. New code should use {@link #shape()}.
		 */
		@Deprecated
		public TerrainShape profile() {
			return shape();
		}
	}

	private static final class ProtoDimension {
		private final long seed;
		private final TerrainSelection terrain;
		private final float temperature;
		private final float scale;
		private final double x;
		private final double y;
		private final double habitability;
		private final Map<String, Double> influences = new LinkedHashMap<>();
		private int flags;
		private String homeCivilization = "";
		private int homeCivilizationTechLevel;

		private ProtoDimension(long worldSeed, DimensionPlan plan) {
			this.seed = plan.seed();
			this.terrain = plan.terrain();

			Random environmentRandom = channelRandom(worldSeed ^ seed, "environment");
			Random positionRandom = channelRandom(worldSeed ^ seed, "position");

			float temperatureVariation = randomFloat(environmentRandom, -0.18f, 0.18f);
			if (terrain.has(TerrainTrait.WARPED)) {
				temperatureVariation += randomFloat(environmentRandom, -0.28f, 0.28f);
			}

			this.temperature = clamp(
					baseTemperature(terrain) + temperatureVariation,
					-0.7f,
					2.0f
			);
			this.scale = dimensionScale(terrain, environmentRandom);
			this.x = positionRandom.nextDouble();
			this.y = positionRandom.nextDouble();
			this.flags = flagsFor(terrain, temperature, environmentRandom);
			this.habitability = habitabilityFor(terrain, temperature, scale, flags);
		}

		private History toHistory() {
			int cleanedFlags = hasFlag(DEAD) ? flags & ~LUSH : flags;
			return new History(
					seed,
					terrain,
					cleanedFlags,
					temperature,
					scale,
					x,
					y,
					homeCivilization,
					homeCivilizationTechLevel,
					influences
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
			double normalized = clamp(percent, 0.0, 1.0);
			influences.merge(name, normalized, Math::max);
		}
	}

	private static final class Civilization {
		private final String name;
		private final ProtoDimension home;
		private double influenceRadius;
		private int techLevel;
		private boolean established;

		private Civilization(String name, ProtoDimension home) {
			this.name = name;
			this.home = home;
		}

		private void simulate(Random random) {
			double establishmentChance = 0.18 + home.habitability * 0.76;
			if (home.hasFlag(LUSH)) establishmentChance += 0.08;
			if (home.hasFlag(MOLTEN)) establishmentChance -= 0.22;
			if (home.hasFlag(DEAD)) establishmentChance -= 0.28;
			if (home.hasFlag(CORRUPTED)) establishmentChance -= 0.10;
			if (home.terrain.has(TerrainTrait.ISOLATED)) establishmentChance -= 0.06;

			if (random.nextDouble() >= clamp(establishmentChance, 0.04, 0.96)) {
				return;
			}

			established = true;
			home.homeCivilization = name;
			home.setCivilized();

			techLevel = 1;
			if (home.habitability >= 0.52 && chance(random, 2)) techLevel++;
			if (home.habitability >= 0.72 && chance(random, 2)) techLevel++;
			if (home.hasFlag(LUSH) && chance(random, 2)) techLevel++;
			if (home.scale >= 1.25f && chance(random, 3)) techLevel++;
			if (home.hasFlag(LUCID) && chance(random, 2)) techLevel++;
			techLevel = Math.min(5, techLevel);

			influenceRadius = 0.04
					+ techLevel * 0.085
					+ home.habitability * 0.13
					+ Math.min(home.scale, 1.5f) * 0.035;

			if (home.terrain.has(TerrainTrait.BRIDGED)) influenceRadius += 0.06;
			if (home.terrain.has(TerrainTrait.ARCHIPELAGIC)) influenceRadius += 0.025;
			if (home.terrain.has(TerrainTrait.ISOLATED)) influenceRadius -= 0.055;
			if (home.terrain.has(TerrainTrait.LABYRINTHINE)) influenceRadius -= 0.03;
			if (home.hasFlag(SPACE_LIKE)) influenceRadius -= 0.025;

			influenceRadius = cappedInfluenceRadius(techLevel, influenceRadius);
			home.homeCivilizationTechLevel = techLevel;

			double collapseRisk = collapseRisk(home, techLevel);
			if (random.nextDouble() < collapseRisk) {
				home.setAbandoned();

				double extinctionRisk = collapseRisk * (home.hasFlag(DEAD) ? 0.75 : 0.38);
				if (random.nextDouble() < extinctionRisk) {
					home.setDead();
				}
			}
		}

		private boolean established() {
			return established;
		}
	}

	/**
	 * Simulates civilizations for a world and returns one history per dimension seed.
	 */
	public static Map<Long, History> generate(long worldSeed, List<DimensionPlan> plans) {
		Objects.requireNonNull(plans, "plans");
		if (plans.isEmpty()) {
			return Map.of();
		}

		List<ProtoDimension> dimensions = new ArrayList<>(plans.size());
		Set<Long> usedSeeds = new HashSet<>();

		for (DimensionPlan plan : plans) {
			Objects.requireNonNull(plan, "plans contains null");
			if (!usedSeeds.add(plan.seed())) {
				throw new IllegalArgumentException("Duplicate dimension seed in civilization plans: " + plan.seed());
			}
			dimensions.add(new ProtoDimension(worldSeed, plan));
		}

		Random civilizationRandom = channelRandom(worldSeed ^ SIMULATION_SALT, "civilizations");
		List<Civilization> civilizations = generateCivilizations(civilizationRandom, dimensions);

		for (Civilization civilization : civilizations) {
			civilization.simulate(channelRandom(worldSeed ^ civilization.home.seed, "civilization:" + civilization.name));
		}

		spreadInfluence(worldSeed, dimensions, civilizations);

		Map<Long, History> histories = new LinkedHashMap<>();
		for (ProtoDimension dimension : dimensions) {
			histories.put(dimension.seed, dimension.toHistory());
		}
		return Collections.unmodifiableMap(histories);
	}

	private static List<Civilization> generateCivilizations(
			Random random,
			List<ProtoDimension> dimensions
	) {
		int targetCount = clamp(
				Math.round(dimensions.size() * randomFloat(random, 0.45f, 0.75f)),
				1,
				Math.min(MAX_CIVILIZATIONS, dimensions.size())
		);

		List<Civilization> civilizations = new ArrayList<>(targetCount);
		Set<ProtoDimension> usedHomes = new HashSet<>();
		Set<String> usedNames = new HashSet<>();

		for (int i = 0; i < targetCount; i++) {
			ProtoDimension home = chooseHome(random, dimensions, usedHomes);
			if (home == null) break;

			usedHomes.add(home);
			civilizations.add(new Civilization(uniqueCivilizationName(random, usedNames), home));
		}

		return civilizations;
	}

	private static ProtoDimension chooseHome(
			Random random,
			List<ProtoDimension> dimensions,
			Set<ProtoDimension> usedHomes
	) {
		double totalWeight = 0.0;
		for (ProtoDimension dimension : dimensions) {
			if (!usedHomes.contains(dimension)) {
				totalWeight += settlementWeight(dimension);
			}
		}

		if (totalWeight <= 0.0) return null;

		double target = random.nextDouble() * totalWeight;
		for (ProtoDimension dimension : dimensions) {
			if (usedHomes.contains(dimension)) continue;
			target -= settlementWeight(dimension);
			if (target <= 0.0) return dimension;
		}

		for (ProtoDimension dimension : dimensions) {
			if (!usedHomes.contains(dimension)) return dimension;
		}
		return null;
	}

	private static double settlementWeight(ProtoDimension dimension) {
		double weight = 0.08 + dimension.habitability * dimension.habitability;
		if (dimension.hasFlag(LUSH)) weight += 0.18;
		if (dimension.hasFlag(DEAD)) weight *= 0.35;
		if (dimension.hasFlag(MOLTEN)) weight *= 0.55;
		if (dimension.terrain.shape() == TerrainShape.VOID) weight *= 0.25;
		return Math.max(0.01, weight);
	}

	private static void spreadInfluence(
			long worldSeed,
			List<ProtoDimension> dimensions,
			List<Civilization> civilizations
	) {
		for (Civilization civilization : civilizations) {
			if (!civilization.established() || civilization.techLevel == 0) continue;

			Random random = channelRandom(
					worldSeed ^ civilization.home.seed,
					"influence:" + civilization.name
			);

			for (ProtoDimension dimension : dimensions) {
				if (dimension == civilization.home) {
					dimension.addInfluence(civilization.name, 1.0);
					continue;
				}

				double distance = distance(
						dimension.x,
						dimension.y,
						civilization.home.x,
						civilization.home.y
				);
				if (distance > civilization.influenceRadius) continue;

				double percent = 1.0 - distance / civilization.influenceRadius;
				dimension.addInfluence(civilization.name, percent);

				if (percent >= 0.52 && civilization.techLevel >= 2) {
					dimension.setCivilized();
				}

				double colonizationRisk = colonizationRisk(dimension, civilization.techLevel, percent);
				if (random.nextDouble() < colonizationRisk) {
					dimension.setAbandoned();
					if (percent >= 0.72 && random.nextDouble() < colonizationRisk * 0.35) {
						dimension.setDead();
					}
				}
			}
		}
	}

	private static double colonizationRisk(
			ProtoDimension dimension,
			int techLevel,
			double influence
	) {
		double risk = (1.0 - dimension.habitability) * 0.16;
		if (dimension.hasFlag(MOLTEN)) risk += 0.10;
		if (dimension.hasFlag(DEAD)) risk += 0.08;
		if (dimension.hasFlag(CORRUPTED)) risk += 0.06;
		if (dimension.terrain.has(TerrainTrait.ISOLATED)) risk += 0.035;
		if (dimension.terrain.has(TerrainTrait.LABYRINTHINE)) risk += 0.025;
		risk -= techLevel * 0.018;
		risk *= clamp(influence, 0.25, 1.0);
		return clamp(risk, 0.0, 0.32);
	}

	private static double collapseRisk(ProtoDimension home, int techLevel) {
		double risk = (1.0 - home.habitability) * 0.22;
		if (home.hasFlag(MOLTEN)) risk += 0.14;
		if (home.hasFlag(DEAD)) risk += 0.11;
		if (home.hasFlag(CORRUPTED)) risk += 0.08;
		if (home.hasFlag(DRY)) risk += 0.045;
		if (home.hasFlag(FROZEN)) risk += 0.035;
		if (home.terrain.has(TerrainTrait.WARPED)) risk += 0.05;
		risk -= techLevel * 0.025;
		return clamp(risk, 0.015, 0.52);
	}

	private static double cappedInfluenceRadius(int techLevel, double radius) {
		double maximum = switch (techLevel) {
			case 1 -> 0.16;
			case 2 -> 0.32;
			case 3 -> 0.50;
			case 4 -> 0.68;
			default -> 0.85;
		};
		return clamp(radius, 0.04, maximum);
	}

	private static int flagsFor(
			TerrainSelection terrain,
			float temperature,
			Random random
	) {
		int flags = 0;

		if (isTectonic(terrain)) flags |= TECTONIC;
		if (isSpaceLike(terrain)) flags |= SPACE_LIKE;

		boolean dry = terrain.has(TerrainTrait.DUNED)
				|| terrain.has(TerrainTrait.SPARSE) && !terrain.has(TerrainTrait.OCEANIC)
				|| temperature >= 1.25f && chance(random, 2);
		if (dry) flags |= DRY;

		boolean frozen = temperature <= 0.12f
				|| temperature <= 0.32f && chance(random, 2);
		if (frozen) flags |= FROZEN;

		boolean lushCandidate = !dry
				&& !frozen
				&& terrain.shape() != TerrainShape.VOID
				&& (terrain.has(TerrainTrait.DENSE)
				|| terrain.has(TerrainTrait.ROLLING)
				|| terrain.has(TerrainTrait.BASINED)
				|| terrain.has(TerrainTrait.OCEANIC)
				|| terrain.shape() == TerrainShape.SURFACE);
		if (lushCandidate && chance(random, 2)) flags |= LUSH;

		boolean molten = (flags & TECTONIC) != 0
				&& temperature >= 1.12f
				&& chance(random, 5);
		if (!molten && terrain.has(TerrainTrait.RIFTED) && chance(random, 14)) {
			molten = true;
		}
		if (molten) flags |= MOLTEN | DRY;

		if (terrain.has(TerrainTrait.WARPED) && chance(random, 6)) flags |= CORRUPTED;
		else if (chance(random, 32)) flags |= CORRUPTED;

		if (chance(random, 20)) flags |= LUCID;

		double environmentalDeathChance = 0.015;
		if ((flags & MOLTEN) != 0) environmentalDeathChance += 0.08;
		if ((flags & SPACE_LIKE) != 0) environmentalDeathChance += 0.035;
		if (terrain.shape() == TerrainShape.VOID) environmentalDeathChance += 0.09;
		if (terrain.has(TerrainTrait.ISOLATED)) environmentalDeathChance += 0.025;
		if (terrain.has(TerrainTrait.WARPED)) environmentalDeathChance += 0.035;

		if (random.nextDouble() < environmentalDeathChance) {
			flags |= DEAD;
			flags &= ~LUSH;
		} else if (random.nextDouble() < environmentalDeathChance * 0.75) {
			flags |= ABANDONED;
		}

		return flags;
	}

	private static float baseTemperature(TerrainSelection terrain) {
		float temperature = 0.78f;

		temperature += switch (terrain.shape()) {
			case SURFACE -> 0.04f;
			case DUAL_SURFACE, LAYERED, ISOLATED_LAYERS -> -0.03f;
			case CEILING, CAVERNOUS, INTERIOR, POCKETED, TUBULAR, CELLULAR -> -0.08f;
			case FLOATING_ISLANDS, FRAGMENTED, COLUMNAR -> -0.18f;
			case VOID -> -0.30f;
			case SINKHOLE, MEGAFLORA, MIRROR, RINGWORLD -> 0.02f;
			case SUBMERGED, DRAINED_OCEAN -> 0.08f;
			case CLOUD_SEA -> -0.10f;
			case MEGASTRUCTURE -> 0.0f;
			case GLACIAL -> -0.55f;
			case LUNAR, PLANETOIDS -> -0.35f;
		};

		if (terrain.has(TerrainTrait.DUNED)) temperature += 0.45f;
		if (terrain.has(TerrainTrait.OCEANIC)) temperature -= 0.10f;
		if (terrain.has(TerrainTrait.MOUNTAINOUS)) temperature -= 0.28f;
		else if (terrain.has(TerrainTrait.HIGHLAND)) temperature -= 0.16f;
		else if (terrain.has(TerrainTrait.HILLY)) temperature -= 0.04f;

		if (terrain.has(TerrainTrait.BASINED)) temperature += 0.05f;
		if (terrain.has(TerrainTrait.CRATERED)) temperature -= 0.06f;
		if (terrain.has(TerrainTrait.SPARSE)) temperature += 0.04f;

		return clamp(temperature, -0.45f, 1.65f);
	}

	private static float dimensionScale(TerrainSelection terrain, Random random) {
		float scale = randomFloat(random, 0.65f, 1.35f);

		if (terrain.has(TerrainTrait.CONTINENTAL)) scale += 0.30f;
		if (terrain.has(TerrainTrait.DENSE)) scale += 0.18f;
		if (terrain.has(TerrainTrait.SPARSE)) scale -= 0.16f;
		if (terrain.has(TerrainTrait.ARCHIPELAGIC)) scale -= 0.06f;
		if (terrain.has(TerrainTrait.ISOLATED)) scale -= 0.08f;
		if (terrain.shape() == TerrainShape.VOID) scale -= 0.28f;
		if (terrain.shape() == TerrainShape.INTERIOR) scale += 0.12f;
		if (terrain.shape() == TerrainShape.ISOLATED_LAYERS) scale += 0.10f;

		return clamp(scale, 0.2f, 2.0f);
	}

	private static double habitabilityFor(
			TerrainSelection terrain,
			float temperature,
			float scale,
			int flags
	) {
		double habitability = switch (terrain.shape()) {
			case SURFACE -> 0.72;
			case DUAL_SURFACE, LAYERED, ISOLATED_LAYERS -> 0.62;
			case FLOATING_ISLANDS, CEILING, INTERIOR -> 0.54;
			case CAVERNOUS, POCKETED, TUBULAR, COLUMNAR -> 0.46;
			case FRAGMENTED, CELLULAR -> 0.36;
			case VOID -> 0.10;
			case SINKHOLE, MEGAFLORA, MIRROR -> 0.68;
			case RINGWORLD, CLOUD_SEA -> 0.56;
			case GLACIAL, DRAINED_OCEAN -> 0.40;
			// Something built the halls; whoever lives there now is another matter
			case MEGASTRUCTURE -> 0.48;
			case SUBMERGED -> 0.24;
			case LUNAR, PLANETOIDS -> 0.14;
		};

		if (terrain.has(TerrainTrait.FLAT)) habitability += 0.09;
		if (terrain.has(TerrainTrait.ROLLING)) habitability += 0.08;
		if (terrain.has(TerrainTrait.HILLY)) habitability += 0.03;
		if (terrain.has(TerrainTrait.MOUNTAINOUS)) habitability -= 0.08;
		if (terrain.has(TerrainTrait.OCEANIC)) habitability -= 0.10;
		if (terrain.has(TerrainTrait.ARCHIPELAGIC)) habitability -= 0.03;
		if (terrain.has(TerrainTrait.BRIDGED)) habitability += 0.07;
		if (terrain.has(TerrainTrait.SMOOTH)) habitability += 0.055;
		if (terrain.has(TerrainTrait.DENSE)) habitability += 0.045;
		if (terrain.has(TerrainTrait.SPARSE)) habitability -= 0.10;
		if (terrain.has(TerrainTrait.ISOLATED)) habitability -= 0.12;
		if (terrain.has(TerrainTrait.LABYRINTHINE)) habitability -= 0.055;
		if (terrain.has(TerrainTrait.JAGGED)) habitability -= 0.065;
		if (terrain.has(TerrainTrait.WARPED)) habitability -= 0.13;
		if (terrain.has(TerrainTrait.RIFTED)) habitability -= 0.055;
		if (terrain.has(TerrainTrait.CANYONED)) habitability -= 0.035;

		habitability -= Math.abs(temperature - 0.78f) * 0.18;
		habitability += Math.min(scale, 1.4f) * 0.025;

		if ((flags & LUSH) != 0) habitability += 0.14;
		if ((flags & DRY) != 0) habitability -= 0.10;
		if ((flags & FROZEN) != 0) habitability -= 0.08;
		if ((flags & MOLTEN) != 0) habitability -= 0.22;
		if ((flags & CORRUPTED) != 0) habitability -= 0.09;
		if ((flags & DEAD) != 0) habitability -= 0.18;

		return clamp(habitability, 0.0, 1.0);
	}

	private static boolean isTectonic(TerrainSelection terrain) {
		if (switch (terrain.shape()) {
			case CAVERNOUS, DUAL_SURFACE, INTERIOR, POCKETED, TUBULAR, COLUMNAR, CELLULAR -> true;
			default -> false;
		}) {
			return true;
		}

		return terrain.has(TerrainTrait.MOUNTAINOUS)
				|| terrain.has(TerrainTrait.CANYONED)
				|| terrain.has(TerrainTrait.RIFTED)
				|| terrain.has(TerrainTrait.SPIRED)
				|| terrain.has(TerrainTrait.CRATERED)
				|| terrain.has(TerrainTrait.STRATIFIED)
				|| terrain.has(TerrainTrait.CLIFFED)
				|| terrain.has(TerrainTrait.KARSTIC)
				|| terrain.has(TerrainTrait.JAGGED);
	}

	private static boolean isSpaceLike(TerrainSelection terrain) {
		return switch (terrain.shape()) {
			case VOID, FLOATING_ISLANDS, FRAGMENTED, COLUMNAR, LUNAR, PLANETOIDS, RINGWORLD -> true;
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
		if (a.endsWith(b) || b.startsWith(a)) {
			return a.length() >= b.length() ? a : b;
		}

		for (int overlap = Math.min(2, Math.min(a.length(), b.length()) - 1); overlap > 0; overlap--) {
			if (a.endsWith(b.substring(0, overlap))) {
				b = b.substring(overlap);
				break;
			}
		}
		if (b.isEmpty()) return a;

		char aEnd = a.charAt(a.length() - 1);
		char bStart = b.charAt(0);
		if (isConsonant(aEnd) && isConsonant(bStart)) {
			return a + linkingVowel(aEnd) + b;
		}
		return a + b;
	}

	private static char linkingVowel(char prev) {
		return switch (Character.toLowerCase(prev)) {
			case 'b', 'd', 'p' -> 'o';
			case 'k', 'g', 'q', 'c' -> 'a';
			case 'l', 'r', 'n', 'm' -> 'e';
			case 't', 's', 'x', 'z' -> 'i';
			default -> 'a';
		};
	}

	private static boolean isConsonant(char ch) {
		return switch (Character.toLowerCase(ch)) {
			case 'a', 'e', 'i', 'o', 'u', 'y' -> false;
			default -> true;
		};
	}

	private static String titleCase(String text) {
		if (text.isEmpty()) return text;
		return Character.toUpperCase(text.charAt(0)) + text.substring(1);
	}

	private static double distance(double x1, double y1, double x2, double y2) {
		return Math.hypot(x2 - x1, y2 - y1);
	}
}