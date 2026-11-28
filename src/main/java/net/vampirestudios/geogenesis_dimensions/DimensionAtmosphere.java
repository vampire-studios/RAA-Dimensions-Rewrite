package net.vampirestudios.geogenesis_dimensions;

import net.minecraft.resources.Identifier;
import net.minecraft.tags.BlockTags;
import net.minecraft.util.EasingType;
import net.minecraft.world.attribute.modifier.AttributeModifier;
import net.vampirestudios.geogenesis_dimensions.material.OKLCh;
import net.vampirestudios.packwright.api.RuntimeResourcePack;
import net.vampirestudios.packwright.assets.timeline.Timeline;
import net.vampirestudios.packwright.data.worldgen.BedRule;
import net.vampirestudios.packwright.data.worldgen.EnvironmentAttributes;
import net.vampirestudios.packwright.data.worldgen.dimension.DimensionType;

import java.util.Random;

import static net.vampirestudios.geogenesis_dimensions.GeogenesisDimensions.modId;
import static net.vampirestudios.geogenesis_dimensions.SeedMixer.channelRandom;
import static net.vampirestudios.geogenesis_dimensions.SeededWorldgenBuilder.isEnclosed;
import static net.vampirestudios.geogenesis_dimensions.SeededWorldgenBuilder.isSkyborne;
import static net.vampirestudios.packwright.util.ResourceHelpers.vanillaId;

/**
 * Sky, light and colour of a generated dimension: its day/night {@link Timeline}, its
 * {@link DimensionType}, and the per-biome fog distances and base colours. Split out of
 * {@link SeededWorldgenBuilder}.
 */
final class DimensionAtmosphere {
	private DimensionAtmosphere() {}

	// ---------------------------------------------------------------------
	// Custom Per-Dimension Sky / Orbital Timelines (26.4 Timeline API)
	// ---------------------------------------------------------------------

	/**
	 * Registers a bespoke sky/day-night {@link Timeline} for the dimension using
	 * {@code MULTIPLY} modifiers on sky/fog/light so every biome's individual sky &amp; fog
	 * color stays vivid during the day and shifts atmospherically through sunset &amp; night.
	 */
	static Identifier registerDimensionTimeline(
			RuntimeResourcePack dataPack,
			String dimensionPath,
			TerrainSelection terrain,
			BiomeTheme theme,
			ThemeEnvironment env,
			Random random
	) {
		// Enclosed cave dimensions & pure void worlds use vanilla's compact tags
		if (isEnclosed(terrain.shape()) || env.infernal() && random.nextFloat() < 0.35f) {
			return null;
		}

		// Varied orbital periods: brisk alien orbits (16k), classic (24k), grand slow (36k), twilight (32k)
		int[] periods = {16000, 20000, 24000, 28000, 36000};
		int period = periods[random.nextInt(periods.length)];

		boolean perpetualTwilight = (env.voidLike() || terrain.has(TerrainTrait.WARPED)) && random.nextFloat() < 0.35f;
		String nightSkyMult = env.voidLike() ? "#241d3c"
				: (env.luminous() ? "#1b2c44" : (env.infernal() ? "#3d1812" : "#0b0f1f"));
		String nightFogMult = env.voidLike() ? "#2e2448"
				: (env.luminous() ? "#22384c" : (env.infernal() ? "#4a2218" : "#151926"));
		String nightLightColor = env.luminous() ? "#8ce8ff"
				: (env.infernal() ? "#ff8855" : (env.voidLike() ? "#b48cff" : "#7a8aff"));
		String sunsetArgb = sunsetColorFor(theme, env);

		int dawnEnd = Math.round(period * 0.04f);
		int duskStart = Math.round(period * 0.48f);
		int duskMid = Math.round(period * 0.53f);
		int nightStart = Math.round(period * 0.58f);
		int nightEnd = Math.round(period * 0.93f);

		// Do not redefine minecraft:day/noon/night/midnight time_markers on the shared minecraft:overworld
		// clock — vanilla's minecraft:day timeline already owns them and Timeline.validateRegistry rejects duplicates.
		Timeline timeline = new Timeline()
				.setPeriodTicks(period);

		if (perpetualTwilight) {
			timeline
					.addTrack(EnvironmentAttributes.SUN_ANGLE, t -> t
							.ease(EasingType.LINEAR)
							.addKeyframe(0, 82.0F)
							.addKeyframe(period / 2, 98.0F)
					)
					.addTrack(EnvironmentAttributes.MOON_ANGLE, t -> t
							.ease(EasingType.LINEAR)
							.addKeyframe(0, 262.0F)
							.addKeyframe(period / 2, 278.0F)
					)
					.addTrack(EnvironmentAttributes.STAR_ANGLE, t -> t
							.ease(EasingType.LINEAR)
							.addKeyframe(0, 0.0F)
							.addKeyframe(period - 1, 360.0F)
					)
					.addModifierTrack(EnvironmentAttributes.STAR_BRIGHTNESS, AttributeModifier.OperationId.MAXIMUM, t -> t
							.addKeyframe(0, 0.42F)
							.addKeyframe(period / 2, 0.60F)
					)
					.addModifierTrack(EnvironmentAttributes.SKY_COLOR, AttributeModifier.OperationId.MULTIPLY, t -> t
							.addKeyframe(0, "#b8a8d8")
							.addKeyframe(period / 2, "#8c7eb8")
					)
					.addModifierTrack(EnvironmentAttributes.FOG_COLOR, AttributeModifier.OperationId.MULTIPLY, t -> t
							.addKeyframe(0, "#c8b8d8")
							.addKeyframe(period / 2, "#9a8ab8")
					)
					.addModifierTrack(EnvironmentAttributes.SKY_LIGHT_FACTOR, AttributeModifier.OperationId.MULTIPLY, t -> t
							.addKeyframe(0, 0.62F)
							.addKeyframe(period / 2, 0.46F)
					)
					.addModifierTrack(EnvironmentAttributes.SKY_LIGHT_LEVEL, AttributeModifier.OperationId.MULTIPLY, t -> t
							.addKeyframe(0, 0.68F)
							.addKeyframe(period / 2, 0.52F)
					)
					.addTrack(EnvironmentAttributes.SUNRISE_SUNSET_COLOR, t -> t
							.addKeyframe(0, sunsetArgb)
							.addKeyframe(period / 2, sunsetArgb)
					);
		} else {
			float peakStars = (env.voidLike() || isSkyborne(terrain.shape())) ? 0.72F : 0.52F;
			timeline
					.addTrack(EnvironmentAttributes.SUN_ANGLE, t -> t
							.ease(EasingType.LINEAR)
							.addKeyframe(0, 0.0F)
							.addKeyframe(period - 1, 360.0F)
					)
					.addTrack(EnvironmentAttributes.MOON_ANGLE, t -> t
							.ease(EasingType.LINEAR)
							.addKeyframe(0, 180.0F)
							.addKeyframe(period - 1, 540.0F)
					)
					.addTrack(EnvironmentAttributes.STAR_ANGLE, t -> t
							.ease(EasingType.LINEAR)
							.addKeyframe(0, 0.0F)
							.addKeyframe(period - 1, 360.0F)
					)
					.addModifierTrack(EnvironmentAttributes.STAR_BRIGHTNESS, AttributeModifier.OperationId.MAXIMUM, t -> t
							.addKeyframe(dawnEnd, 0.0F)
							.addKeyframe(duskStart, 0.0F)
							.addKeyframe(nightStart, peakStars)
							.addKeyframe(nightEnd, peakStars)
					)
					.addModifierTrack(EnvironmentAttributes.SKY_COLOR, AttributeModifier.OperationId.MULTIPLY, t -> t
							.addKeyframe(dawnEnd, "#ffffff")
							.addKeyframe(duskStart, "#ffffff")
							.addKeyframe(nightStart, nightSkyMult)
							.addKeyframe(nightEnd, nightSkyMult)
					)
					.addModifierTrack(EnvironmentAttributes.FOG_COLOR, AttributeModifier.OperationId.MULTIPLY, t -> t
							.addKeyframe(dawnEnd, "#ffffff")
							.addKeyframe(duskStart, "#ffffff")
							.addKeyframe(nightStart, nightFogMult)
							.addKeyframe(nightEnd, nightFogMult)
					)
					.addModifierTrack(EnvironmentAttributes.SKY_LIGHT_COLOR, AttributeModifier.OperationId.MULTIPLY, t -> t
							.addKeyframe(dawnEnd, "#ffffff")
							.addKeyframe(duskStart, "#ffffff")
							.addKeyframe(nightStart, nightLightColor)
							.addKeyframe(nightEnd, nightLightColor)
					)
					.addModifierTrack(EnvironmentAttributes.SKY_LIGHT_FACTOR, AttributeModifier.OperationId.MULTIPLY, t -> t
							.addKeyframe(dawnEnd, 1.0F)
							.addKeyframe(duskStart, 1.0F)
							.addKeyframe(nightStart, 0.28F)
							.addKeyframe(nightEnd, 0.28F)
					)
					.addModifierTrack(EnvironmentAttributes.SKY_LIGHT_LEVEL, AttributeModifier.OperationId.MULTIPLY, t -> t
							.addKeyframe(dawnEnd, 1.0F)
							.addKeyframe(duskStart, 1.0F)
							.addKeyframe(nightStart, 0.30F)
							.addKeyframe(nightEnd, 0.30F)
					)
					.addModifierTrack(EnvironmentAttributes.MONSTERS_BURN, AttributeModifier.OperationId.OR, t -> t
							.addKeyframe(duskMid, false)
							.addKeyframe(nightEnd, !env.voidLike() && !env.infernal())
					)
					.addTrack(EnvironmentAttributes.SUNRISE_SUNSET_COLOR, t -> t
							.addKeyframe(0, sunsetArgb)
							.addKeyframe(dawnEnd, "#00ffffff")
							.addKeyframe(duskStart, "#00ffffff")
							.addKeyframe(duskMid, sunsetArgb)
							.addKeyframe(nightStart, "#00ffffff")
							.addKeyframe(nightEnd, "#00ffffff")
					);
		}

		Identifier timelineId = modId(dimensionPath + "_sky_cycle");
		dataPack.addTimeline(timelineId, timeline);
		return timelineId;
	}

	private static String sunsetColorFor(BiomeTheme theme, ThemeEnvironment env) {
		if (env.infernal()) return "#e8ff5522";
		if (env.voidLike()) return "#d8b066ff";
		if (env.frozen()) return "#d8ff99cc";
		if (env.luminous()) return "#d866ffd8";
		String base = theme.palette().fog();
		if (base != null && base.matches("#[0-9a-fA-F]{6}")) {
			String warm = OKLCh.shiftHex(base, 0.06f, 0.12f, -0.35f);
			return "#e0" + warm.substring(1);
		}
		return "#e0f69850";
	}

	// ---------------------------------------------------------------------
	// DimensionType
	// ---------------------------------------------------------------------

	static DimensionType generateDimensionTypeJson(
			TerrainSelection terrain,
			BiomeTheme theme,
			ThemeEnvironment environment,
			float averageTemperature,
			Identifier customTimelineId,
			long seed
	) {
		Random random = channelRandom(seed, "dimension_type");
		TerrainShape shape = terrain.shape();
		boolean enclosed = isEnclosed(shape);
		boolean skyborne = isSkyborne(shape);
		boolean voidLike = shape == TerrainShape.VOID || environment.voidLike();
		boolean infernal = environment.infernal();
		boolean hot = infernal || environment.hot() || averageTemperature >= 1.25f;
		boolean cold = environment.frozen() || averageTemperature <= 0.15f;

		boolean hasCeiling = switch (shape) {
			case CEILING, DUAL_SURFACE, CAVERNOUS, INTERIOR, POCKETED, TUBULAR, CELLULAR, MEGASTRUCTURE -> true;
			default -> false;
		};
		boolean hasSkylight = !enclosed && !(infernal && random.nextFloat() < 0.55f)
				&& !(voidLike && random.nextFloat() < 0.25f);
		float ambientLight = ambientLightFor(terrain, environment, random);

		DimensionType type = DimensionType.dimensionType()
				.hasFixedTime(false)
				.hasSkylight(hasSkylight)
				.hasCeiling(hasCeiling)
				.coordinateScale(coordinateScaleFor(terrain, environment, random))
				.minY(-64)
				.height(384)
				.logicalHeight(384)
				.infiniburn(infernal ? BlockTags.INFINIBURN_NETHER : BlockTags.INFINIBURN_OVERWORLD)
				.ambientLight(ambientLight)
				.monsterSpawnLightUniform(0, enclosed || voidLike ? 11 : 7)
				.monsterSpawnBlockLightLimit(enclosed || voidLike ? random.nextInt(3) : random.nextInt(2))
				.skybox(dimensionSkybox(terrain, theme, environment, random))
				.cardinalLight(infernal || enclosed && random.nextBoolean()
						? DimensionType.CardinalLightType.NETHER
						: DimensionType.CardinalLightType.DEFAULT)
				.skyColor(theme.palette().sky())
				.fogColor(theme.palette().fog())
				.waterFogColor(theme.palette().water())
				.cloudColor(cloudColorFor(theme.palette().fog()))
				.cloudHeight(cloudHeightFor(terrain, skyborne, enclosed, random))
				.skyLightFactor(hasSkylight ? 1.0f : Math.max(0.18f, ambientLight + 0.16f))
				.skyLightLevel(hasSkylight ? 1.0f : ambientLight)
				.waterEvaporates(hot && random.nextFloat() < 0.72f)
				.fastLava(infernal || random.nextFloat() < 0.08f)
				.piglinsZombify(!infernal || random.nextFloat() < 0.25f)
				.snowGolemMelts(hot || (!cold && random.nextFloat() < 0.18f))
				.creakingActive(voidLike || enclosed && random.nextFloat() < 0.45f)
				.respawnAnchorWorks(infernal || voidLike && random.nextFloat() < 0.45f)
				.netherPortalSpawnsPiglins(infernal && random.nextFloat() < 0.75f);

		if (customTimelineId != null) {
			type.timeline(customTimelineId);
		} else {
			type.timelinesTag(timelineTagFor(hasSkylight, infernal, voidLike));
		}

		if (infernal && random.nextFloat() < 0.45f) {
			type.bedRule(BedRule.DESTROY_ON_USE);
		} else if (voidLike && random.nextFloat() < 0.25f) {
			type.bedRule(BedRule.DESTROY_ON_LEAVE);
		} else {
			type.bedRule(BedRule.CAN_SLEEP_WHEN_DARK);
		}
		return type;
	}

	private static double coordinateScaleFor(TerrainSelection terrain, ThemeEnvironment environment, Random random) {
		if (environment.infernal()) return random.nextFloat() < 0.70f ? 8.0 : pick(random, 4.0, 6.0, 10.0);
		if (terrain.shape() == TerrainShape.VOID) return pick(random, 0.5, 0.75, 1.0, 1.5);
		if (isSkyborne(terrain.shape()) || terrain.has(TerrainTrait.ARCHIPELAGIC) || terrain.has(TerrainTrait.OCEANIC)) {
			return pick(random, 0.75, 1.0, 1.25, 1.5);
		}
		if (isEnclosed(terrain.shape()) || terrain.has(TerrainTrait.RIFTED)) {
			return pick(random, 1.0, 1.25, 1.5, 2.0);
		}
		if (terrain.has(TerrainTrait.WARPED)) return pick(random, 0.5, 1.0, 2.0, 4.0);
		return pick(random, 0.75, 1.0, 1.0, 1.25);
	}

	private static Identifier timelineTagFor(boolean hasSkylight, boolean infernal, boolean voidLike) {
		if (voidLike) return vanillaId("in_end");
		if (infernal || !hasSkylight) return vanillaId("in_nether");
		return vanillaId("in_overworld");
	}

	private static float ambientLightFor(TerrainSelection terrain, ThemeEnvironment environment, Random random) {
		float base = switch (terrain.shape()) {
			case CAVERNOUS, TUBULAR, POCKETED, CELLULAR -> 0.10f;
			case INTERIOR, DUAL_SURFACE, CEILING -> 0.06f;
			case VOID, FRAGMENTED, PLANETOIDS -> 0.04f;
			// The built world's ceiling panels do most of the lighting; a faint glow fills the rest
			case MEGASTRUCTURE -> 0.12f;
			default -> 0.0f;
		};
		if (environment.infernal()) base += 0.12f + random.nextFloat() * 0.08f;
		if (environment.voidLike()) base += random.nextFloat() * 0.05f;
		if (environment.luminous()) base += 0.08f + random.nextFloat() * 0.08f;
		return Math.min(base, 0.35f);
	}

	private static DimensionType.Skybox dimensionSkybox(TerrainSelection terrain, BiomeTheme theme, ThemeEnvironment environment, Random random) {
		WorldArchetype archetype = WorldArchetype.classify(terrain.shape(), terrain.traits(), theme);
		if (archetype == WorldArchetype.DEEP_DARK) {
			return DimensionType.Skybox.NONE;
		}
		if (archetype == WorldArchetype.MOON) {
			// A sun and stars over a black sky (the moon themes' sky colour is near black)
			return DimensionType.Skybox.OVERWORLD;
		}
		if (archetype == WorldArchetype.NETHER_LIKE || isEnclosed(terrain.shape())) {
			return random.nextFloat() < 0.85f ? DimensionType.Skybox.NONE : DimensionType.Skybox.OVERWORLD;
		}
		if (archetype == WorldArchetype.END_LIKE || environment.voidLike()) {
			return random.nextFloat() < 0.72f ? DimensionType.Skybox.END : DimensionType.Skybox.OVERWORLD;
		}
		if (environment.infernal() && random.nextFloat() < 0.50f) {
			return DimensionType.Skybox.NONE;
		}
		return DimensionType.Skybox.OVERWORLD;
	}

	private static float cloudHeightFor(TerrainSelection terrain, boolean skyborne, boolean enclosed, Random random) {
		if (enclosed) return 32.0f + random.nextFloat() * 48.0f;
		if (skyborne) return 224.0f + random.nextFloat() * 96.0f;
		if (terrain.has(TerrainTrait.MOUNTAINOUS) || terrain.has(TerrainTrait.HIGHLAND) || terrain.has(TerrainTrait.SPIRED)) {
			return 224.0f + random.nextFloat() * 64.0f;
		}
		if (terrain.has(TerrainTrait.OCEANIC) || terrain.has(TerrainTrait.ARCHIPELAGIC) || terrain.has(TerrainTrait.BASINED)) {
			return 128.0f + random.nextFloat() * 64.0f;
		}
		return 160.0f + random.nextFloat() * 96.0f;
	}

	private static String cloudColorFor(String fogColor) {
		if (fogColor == null || !fogColor.matches("#[0-9a-fA-F]{6}")) return "#ccffffff";
		return "#cc" + fogColor.substring(1);
	}

	private static double pick(Random random, double... values) {
		return values[random.nextInt(values.length)];
	}

	// ---------------------------------------------------------------------
	// Biome visuals, fog distances, & color utilities
	// ---------------------------------------------------------------------

	static float fogDistanceFor(BiomeKind kind, TerrainShape shape) {
		switch (kind) {
			case LIGHTS_OUT -> { return 40.0F; }
			case PIPE_WORKS -> { return 64.0F; }
			case SERVER_VAULTS -> { return 80.0F; }
			case ARCHIVE_STACKS -> { return 88.0F; }
			case PARKING_LEVEL -> { return 96.0F; }
			case LIMINAL_HOTEL -> { return 104.0F; }
			case POOLROOMS -> { return 128.0F; }
			case ATRIUM_MALL -> { return 144.0F; }
			default -> { }
		}
		if (isEnclosed(shape)) return 160.0F;
		return switch (kind.category()) {
			case WETLAND -> 144.0F;
			case CAVE -> 128.0F;
			case VOLCANIC -> 136.0F;
			case ARID -> 240.0F;
			case OCEAN -> 288.0F;
			case EXOTIC -> kind == BiomeKind.VOID_WASTES ? 192.0F : 240.0F;
			default -> isSkyborne(shape) ? 304.0F : 256.0F;
		};
	}

	static float waterFogDistanceFor(BiomeKind kind) {
		return switch (kind) {
			case REEF, TROPICAL_OCEAN -> 112.0F;
			case SWAMP, BOG, MARSH, FEN -> 48.0F;
			case ABYSSAL_SEA, BRINE_SEA, SHADOW_CAVES -> 40.0F;
			default -> 88.0F;
		};
	}

	static BiomeVisual visualFor(BiomeKind kind, float temperature, float humidity) {
		String fogColor = "#c0d8ff";
		String skyColor = skyForTemperature(temperature);
		String waterColor = kind.allowsVeryDarkWater() ? "#1d2638" : "#3f76e4";
		String grassColor = "#7fb238";
		String foliageColor = "#6fa83f";
		String dryFoliageColor = "#8a8c2c";
		boolean hasPrecipitation = humidity > 0.18F && kind.temperature() != BiomeKind.Temperature.SEARING;

		switch (kind.category()) {
			case FOREST -> {
				fogColor = kind == BiomeKind.SHADOW_FOREST ? "#5b6478"
						: (kind == BiomeKind.LUMINOUS_FOREST ? "#b8f0d4" : "#c0d8ff");
				grassColor = switch (kind) {
					case AUTUMN_FOREST -> "#c48436";
					case BLOSSOM_FOREST -> "#8ecf7c";
					case RAINFOREST -> "#36b84e";
					case BOREAL_FOREST -> "#5a8c62";
					case SHADOW_FOREST -> "#4b6248";
					case LUMINOUS_FOREST -> "#4cc48a";
					case FUNGAL_FOREST -> "#7a8660";
					default -> "#6fa83f";
				};
				foliageColor = switch (kind) {
					case AUTUMN_FOREST -> "#d46a2c";
					case BLOSSOM_FOREST -> "#df90b8";
					case RAINFOREST -> "#28a846";
					case BOREAL_FOREST -> "#4a7a58";
					case SHADOW_FOREST -> "#3d4e3e";
					case LUMINOUS_FOREST -> "#5cd8a4";
					case FUNGAL_FOREST -> "#a07aa8";
					default -> "#5fa038";
				};
				dryFoliageColor = kind == BiomeKind.AUTUMN_FOREST ? "#b85c24" : "#7b8a36";
			}
			case GRASSLAND -> {
				grassColor = switch (kind) {
					case SAVANNA, STEPPE -> "#b7a14a";
					case TUNDRA -> "#829c8a";
					case MEADOW, ALPINE_MEADOW -> "#7bc45a";
					case HEATH -> "#6d9852";
					default -> "#87b94a";
				};
				foliageColor = grassColor;
				dryFoliageColor = kind == BiomeKind.TUNDRA ? "#8f9272" : "#9a8c38";
			}
			case WETLAND -> {
				fogColor = kind == BiomeKind.BOG ? "#6e7a72" : "#9fb8aa";
				waterColor = kind == BiomeKind.BOG ? "#2f473c" : "#4d7055";
				grassColor = "#5a8948";
				foliageColor = "#4e7a3e";
				dryFoliageColor = "#65713f";
			}
			case ARID -> {
				fogColor = kind == BiomeKind.ASH_BARRENS ? "#706662" : "#e2d1a2";
				waterColor = "#4f86a8";
				grassColor = "#bfa95b";
				foliageColor = "#ad9448";
				dryFoliageColor = "#b08438";
				hasPrecipitation = false;
			}
			case ROCKY -> {
				fogColor = kind == BiomeKind.VOLCANIC_HIGHLANDS ? "#785a52" : "#b8c4d0";
				grassColor = "#7c9052";
				foliageColor = "#6c8248";
				dryFoliageColor = "#7a744a";
			}
			case COAST, FRESHWATER, OCEAN -> {
				fogColor = kind == BiomeKind.ABYSSAL_SEA ? "#202c44" : "#b4d8ea";
				waterColor = (kind == BiomeKind.TROPICAL_OCEAN || kind == BiomeKind.REEF) ? "#28b8c4"
						: (kind == BiomeKind.FROZEN_OCEAN ? "#3962a8" : "#3f76e4");
				grassColor = "#7fa35c";
				foliageColor = "#6d9652";
			}
			case CAVE -> {
				fogColor = kind == BiomeKind.SHADOW_CAVES ? "#151a28"
						: (kind == BiomeKind.CRYSTAL_CAVES || kind == BiomeKind.GEODE_GARDEN ? "#7c729e" : "#5e747c");
				skyColor = "#283244";
				waterColor = kind == BiomeKind.SHADOW_CAVES ? "#161b28" : "#36687a";
				grassColor = (kind == BiomeKind.LUSH_CAVES || kind == BiomeKind.ROOT_CAVES) ? "#58b84e" : "#6f746e";
				foliageColor = (kind == BiomeKind.LUSH_CAVES || kind == BiomeKind.ROOT_CAVES) ? "#4ca846" : "#666b65";
				dryFoliageColor = "#59644b";
				hasPrecipitation = false;
			}
			case VOLCANIC -> {
				fogColor = "#421810";
				skyColor = "#522218";
				waterColor = "#483024";
				grassColor = "#5a4234";
				foliageColor = "#7c3c28";
				dryFoliageColor = "#5a3a2c";
				hasPrecipitation = false;
			}
			case EXOTIC -> {
				fogColor = kind == BiomeKind.VOID_WASTES ? "#161724" : "#9084c4";
				skyColor = kind == BiomeKind.VOID_WASTES ? "#0f1018" : "#5e62c0";
				waterColor = kind.allowsVeryDarkWater() ? "#18192c" : "#4858b0";
				grassColor = kind == BiomeKind.ASTRAL_MEADOW ? "#62c896" : "#7e6ec4";
				foliageColor = kind == BiomeKind.CRYSTAL_GARDEN ? "#b084e8" : "#8670cc";
				dryFoliageColor = "#7060a0";
				hasPrecipitation = kind == BiomeKind.ASTRAL_MEADOW;
			}
		}

		return new BiomeVisual(fogColor, skyColor, waterColor, grassColor, foliageColor, dryFoliageColor, hasPrecipitation);
	}

	private static String skyForTemperature(float temperature) {
		if (temperature <= 0.0F) return "#9bb8d8";
		if (temperature >= 1.45F) return "#e0a060";
		if (temperature >= 1.0F) return "#8db8ff";
		return "#78a7ff";
	}

	static float signed(Random random) {
		return random.nextFloat() * 2.0f - 1.0f;
	}

	static String blendHex(String from, String to, float t) {
		if (from == null || to == null || !from.matches("#[0-9a-fA-F]{6}") || !to.matches("#[0-9a-fA-F]{6}")) {
			return from;
		}
		int a = Integer.parseInt(from.substring(1), 16);
		int b = Integer.parseInt(to.substring(1), 16);
		int r = Math.round(((a >> 16) & 0xFF) * (1 - t) + ((b >> 16) & 0xFF) * t);
		int g = Math.round(((a >> 8) & 0xFF) * (1 - t) + ((b >> 8) & 0xFF) * t);
		int bl = Math.round((a & 0xFF) * (1 - t) + (b & 0xFF) * t);
		return String.format("#%02x%02x%02x", r, g, bl);
	}

	static int hex(String hex) {
		if (hex == null) return 0;
		hex = hex.replace("#", "");
		if (hex.length() != 6) {
			throw new IllegalArgumentException("Invalid hex color: " + hex);
		}
		return Integer.parseInt(hex, 16);
	}

	record BiomeVisual(
			String fogColor,
			String skyColor,
			String waterColor,
			String grassColor,
			String foliageColor,
			String dryFoliageColor,
			boolean hasPrecipitation
	) {}
}
