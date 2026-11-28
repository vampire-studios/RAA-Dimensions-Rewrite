package net.vampirestudios.geogenesis_dimensions;

import net.minecraft.resources.Identifier;
import net.vampirestudios.geogenesis_dimensions.material.MaterialAssignment;
import net.vampirestudios.packwright.api.RuntimeResourcePack;
import net.vampirestudios.packwright.data.worldgen.WorldgenBlockState;
import net.vampirestudios.packwright.data.worldgen.material.MaterialRule;
import net.vampirestudios.packwright.data.worldgen.noise.AquiferSettings;
import net.vampirestudios.packwright.data.worldgen.noise.CubicSpline;
import net.vampirestudios.packwright.data.worldgen.noise.DensityFunction;
import net.vampirestudios.packwright.data.worldgen.noise.DensityFunctions;
import net.vampirestudios.packwright.data.worldgen.noise.NoiseParameters;
import net.vampirestudios.packwright.data.worldgen.noise.NoiseRouter;
import net.vampirestudios.packwright.data.worldgen.noise.NoiseSettings;

import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Random;
import java.util.Set;

import static net.vampirestudios.geogenesis_dimensions.GeogenesisDimensions.modId;
import static net.vampirestudios.geogenesis_dimensions.WorldgenDsl.*;
import static net.vampirestudios.geogenesis_dimensions.WorldgenMath.clamp;
import static net.vampirestudios.geogenesis_dimensions.WorldgenMath.randomBetween;
import static net.vampirestudios.packwright.data.worldgen.noise.DensityFunctions.mul;
import static net.vampirestudios.packwright.util.ResourceHelpers.vanillaId;

/**
 * Builds Minecraft 26.4 noise settings, registered density functions, and layered
 * surface material rules for each generated dimension.
 *
 * <p>Terrain architecture combines:</p>
 * <ul>
 *     <li>Per-dimension shifted 2D climate &amp; macro fields registered as cached
 *     {@code worldgen/density_function} entries (shared cleanly across the router,
 *     aquifers, terrain splines, and F3 debug overlay).</li>
 *     <li>Cubic-spline continentalness, erosion, and folded peaks-and-valleys shaping
 *     paired with 3D sculpting noise and smooth organic 3D noise caves (cheese vaults,
 *     quadratic spaghetti tunnels, and vertical cavern pillars).</li>
 *     <li>Distinct, sculpted implementations for every {@link TerrainShape} and smooth
 *     mathematical modifiers for every {@link TerrainTrait}, leveraging 26.4's
 *     {@code upscale} (cubic Y interpolation where curved undersides shine),
 *     {@code floor}/{@code lerp} terracing, and guarded {@code domain_warp}.</li>
 *     <li>Multi-layer {@link MaterialRule}s with steep cliff rock exposure, underwater
 *     riverbed/seafloor transitions, altitude snowlines, noisy surface block blending,
 *     3D wavy geological strata, gradual vertical-gradient bedrock/deepstone transitions,
 *     and per-dimension ore veins.</li>
 * </ul>
 */
public final class SurfaceRuleGenerator {

	static final int MIN_Y = -64;
	private static final int HEIGHT = 384;
	static final int TOP_Y = MIN_Y + HEIGHT;
	static final int CELL_SIZE_XZ = 4;
	static final int CELL_SIZE_Y = 8;

	private SurfaceRuleGenerator() {}

	static Identifier registerNoiseSettings(
			RuntimeResourcePack rrp,
			String dimensionPath,
			TerrainShape shape,
			Set<TerrainTrait> traits,
			Map<Identifier, String> biomeIdToName,
			Map<Identifier, BiomeKind> biomeIdToKind,
			MaterialAssignment materials,
			Random random
	) {
		return registerNoiseSettings(
				rrp,
				dimensionPath,
				shape,
				traits,
				biomeIdToName,
				biomeIdToKind,
				materials,
				WorldgenBlockState.blockState(vanillaId("air")),
				random
		);
	}

	static Identifier registerNoiseSettings(
			RuntimeResourcePack rrp,
			String dimensionPath,
			TerrainShape shape,
			Set<TerrainTrait> traits,
			Map<Identifier, String> biomeIdToName,
			Map<Identifier, BiomeKind> biomeIdToKind,
			MaterialAssignment materials,
			WorldgenBlockState defaultFluid,
			Random random
	) {
		return registerNoiseSettings(
				rrp, dimensionPath, shape, traits, biomeIdToName, biomeIdToKind,
				materials, defaultFluid, MegastructureLayout.STANDARD, List.of(), random);
	}

	/**
	 * @param rampZones for a {@link TerrainShape#MEGASTRUCTURE} world, the climate boxes of its Parking
	 *                  Level zone biomes; some of their rooms become ramps. Ignored for other shapes.
	 */
	static Identifier registerNoiseSettings(
			RuntimeResourcePack rrp,
			String dimensionPath,
			TerrainShape shape,
			Set<TerrainTrait> traits,
			Map<Identifier, String> biomeIdToName,
			Map<Identifier, BiomeKind> biomeIdToKind,
			MaterialAssignment materials,
			WorldgenBlockState defaultFluid,
			MegastructureLayout megaLayout,
			List<ClimateBox> rampZones,
			Random random
	) {
		Objects.requireNonNull(rrp, "rrp");
		Objects.requireNonNull(dimensionPath, "dimensionPath");
		Objects.requireNonNull(shape, "shape");
		Objects.requireNonNull(traits, "traits");
		Objects.requireNonNull(biomeIdToName, "biomeIdToName");
		Objects.requireNonNull(biomeIdToKind, "biomeIdToKind");
		Objects.requireNonNull(materials, "materials");
		Objects.requireNonNull(defaultFluid, "defaultFluid");
		Objects.requireNonNull(random, "random");
		MegastructureLayout layout = megaLayout != null ? megaLayout : MegastructureLayout.STANDARD;

		Set<TerrainTrait> terrainTraits = Set.copyOf(traits);
		long fieldSeed = random.nextLong();
		long terrainSeed = random.nextLong();
		long materialSeed = random.nextLong();

		TerrainParameters parameters = parametersFor(shape, terrainTraits, new Random(terrainSeed));
		DimensionFields fields = new DimensionFields(rrp, dimensionPath, shape, terrainTraits, parameters, new Random(fieldSeed));
		// Drawn after the three seeds above (and only for this shape), so no other world changes
		MegastructureZones megaZones = shape == TerrainShape.MEGASTRUCTURE
				? megastructureZones(rrp, dimensionPath, fields, layout,
						rampZones == null ? List.of() : rampZones, random.nextFloat() < STOREY_ZONE_CHANCE)
				: null;

		Identifier materialRuleId = modId(dimensionPath + "/main");
		rrp.addMaterialRule(materialRuleId, SurfaceMaterialRules.mainMaterialRule(
				shape,
				terrainTraits,
				parameters,
				fields,
				biomeIdToName,
				biomeIdToKind,
				materials,
				materialSeed,
				SurfaceMaterialRules.oreVeinRule(rrp, dimensionPath, shape, parameters, materials, materialSeed)
		));

		// Build cave-free macro density (vanilla-style sloped_cheese for SURFACE) and carved final density
		DensityFunction macroDensity = buildMacroDensity(shape, terrainTraits, parameters, fields, layout, megaZones);
		Identifier slopedRefId = registerDensityFunction(rrp, dimensionPath, "sloped_cheese", DensityFunctions.cache(macroDensity));
		DensityFunction slopedRef = DensityFunctions.reference(slopedRefId);

		DensityFunction carvedDensity = applySubterraneanCaves(slopedRef, shape, terrainTraits, parameters, fields);
		carvedDensity = add(carvedDensity, constant(parameters.densityBias()));
		carvedDensity = applyWorldVerticalEnvelope(carvedDensity, shape, parameters);

		// Vanilla 26.4 final pipeline: blendDensity -> * 0.64 -> upscale(4, 8, 4) -> squeeze
		DensityFunctions.UpscaleMode yMode = usesCubicY(shape, terrainTraits)
				? DensityFunctions.UpscaleMode.INTERPOLATE_CUBIC
				: DensityFunctions.UpscaleMode.INTERPOLATE_LINEAR;
		int cellY = usesFineY(shape, terrainTraits) ? 4 : CELL_SIZE_Y;

		DensityFunction macroPrepared = mul(DensityFunctions.blendDensity(applyWorldVerticalEnvelope(slopedRef, shape, parameters)), constant(0.64));
		DensityFunction finalPrepared = mul(DensityFunctions.blendDensity(carvedDensity), constant(0.64));

		DensityFunction upscaledMacro = DensityFunctions.squeeze(upscale(macroPrepared, DensityFunctions.UpscaleMode.INTERPOLATE_LINEAR, CELL_SIZE_XZ, cellY));
		DensityFunction upscaledFinal = DensityFunctions.squeeze(upscale(finalPrepared, yMode, CELL_SIZE_XZ, cellY));

		Identifier macroRefId = registerDensityFunction(rrp, dimensionPath, "macro_surface", DensityFunctions.cache(upscaledMacro));
		Identifier finalRefId = registerDensityFunction(rrp, dimensionPath, "final_density", upscaledFinal);

		DensityFunction surfaceLevelSource = isSurfaceLike(shape)
				? DensityFunctions.reference(macroRefId)
				: DensityFunctions.reference(finalRefId);
		DensityFunction surfaceLevel = shape == TerrainShape.MIRROR
				? DensityFunctions.reference(vanillaId("overworld/chunk_surface_level"))
				: surfaceLevel(surfaceLevelSource, parameters);
		Identifier surfaceLevelRefId = registerDensityFunction(rrp, dimensionPath, "surface_level", surfaceLevel);

		// A mirror world uses the Overworld's whole final density (its caves, noodles and beardifier
		// included) so its landscape matches block for block; only the climate and materials differ.
		NoiseRouter router;
		if (shape == TerrainShape.MIRROR) {
			router = noiseRouterWithFinal(fields, DensityFunctions.reference(vanillaId("overworld/final_density")),
					DensityFunctions.reference(surfaceLevelRefId));
		} else if (megaZones != null) {
			// The built world's zones are read from its per-room climate, so each room is one zone
			router = noiseRouterWithClimate(fields, megaZones.temperature(), megaZones.vegetation(),
					add(DensityFunctions.reference(finalRefId), DensityFunctions.beardifier()),
					DensityFunctions.reference(surfaceLevelRefId));
		} else {
			router = noiseRouter(fields, DensityFunctions.reference(finalRefId), DensityFunctions.reference(surfaceLevelRefId));
		}

		Identifier noiseSettingsId = modId(dimensionPath + "_settings");
		NoiseSettings settings = NoiseSettings.settings()
				.seaLevel(parameters.seaLevel())
				.legacyRandomSource(false)
				.defaultFluid(defaultFluid)
				.noiseSimple(MIN_Y, shape == TerrainShape.MEGASTRUCTURE ? megastructureNoiseHeight(layout) : HEIGHT)
				.materialRule(materialRuleId)
				.disableMobGeneration(false)
				.noiseRouter(router)
				.addDebugFunction("Continents", fields.continents)
				.addDebugFunction("Erosion", fields.erosion)
				.addDebugFunction("Peaks & Valleys", fields.peaksValleys)
				.addDebugFunction("Depth", fields.depth)
				.addDebugFunction("Temperature", fields.temperature)
				.addDebugFunction("Vegetation", fields.vegetation);

		// Sinkhole worlds skip aquifers so every cave below the fluid line joins one underground sea.
		if (holdsFluid(shape) && shape != TerrainShape.SINKHOLE) {
			settings.aquifers(aquifers(fields, DensityFunctions.reference(surfaceLevelRefId)));
		}

		rrp.addNoiseSettings(noiseSettingsId, settings);
		return noiseSettingsId;
	}

	/**
	 * Whether a shape has a solid bottom boundary that can hold an ocean/lava sea. Airless moons
	 * and the built world have a floor but no seas.
	 */
	static boolean holdsFluid(TerrainShape shape) {
		return hasBottomBoundary(shape) && shape != TerrainShape.LUNAR && shape != TerrainShape.MEGASTRUCTURE;
	}

	// ---------------------------------------------------------------------
	// Per-dimension registered noise & cached density fields
	// ---------------------------------------------------------------------

	/** Per-dimension registered noise fields; shared with {@link SurfaceMaterialRules}. */
	static final class DimensionFields {
		final DensityFunction shiftX;
		final DensityFunction shiftZ;
		final DensityFunction temperature;
		final DensityFunction vegetation;
		final DensityFunction continents;
		final DensityFunction erosion;
		final DensityFunction ridges;
		final DensityFunction peaksValleys;
		final DensityFunction depth;
		final DensityFunction formation;
		final DensityFunction detail2d;
		final DensityFunction terrain3d;
		final DensityFunction nether3d;
		final DensityFunction jagged;
		final DensityFunction cheeseCave;
		final DensityFunction caveEntrance;
		final DensityFunction spaghettiA;
		final DensityFunction spaghettiB;
		final DensityFunction pillarNoise;
		final Identifier surfacePatchNoise;
		final Identifier strataNoise;
		final DensityFunction warpOffsetX;
		final DensityFunction warpOffsetY;
		final DensityFunction warpOffsetZ;
		/** 2D fault-line field: RIFTED chasms run along its zero lines (independent of rivers on {@code ridges}). */
		final DensityFunction rift;
		/** 2D field whose zero lines guide BRIDGED spans, crossing rivers and valleys instead of following them. */
		final DensityFunction bridgeLines;
		/**
		 * Raw-coordinate 2D noise (xz scale 1, y scale 0) so material rules can test exactly the same
		 * values with {@code noise_threshold}: cloud-sea peaks break through the clouds where it is high.
		 */
		final Identifier peakNoiseId;
		final DensityFunction peakNoise;
		/** Same idea at trunk scale: megaflora stalks stand where it is high, canopies spread around them. */
		final Identifier stalkNoiseId;
		final DensityFunction stalkNoise;
		/** Per-cell jitter for lattice features (sinkholes, craters, planetoids), in blocks. */
		final DensityFunction cellJitterX;
		final DensityFunction cellJitterZ;
		/** Low-frequency 3D field sizing planetoids. */
		final DensityFunction planetSize;
		/**
		 * Fine 3D field the built world samples only at snapped lattice points, so every room and
		 * wall segment of every storey gets one value of its own (see {@code megastructureDensity}).
		 */
		final DensityFunction roomChoice;

		DimensionFields(
				RuntimeResourcePack rrp,
				String dimensionPath,
				TerrainShape shape,
				Set<TerrainTrait> traits,
				TerrainParameters p,
				Random random
		) {
			// Gentle domain shift mirroring vanilla shift_x/shift_z so coastlines & rivers curve naturally
			Identifier shiftXNoise = registerNoise(rrp, dimensionPath, "shift_x", random, -6, 1.0, 0.5);
			Identifier shiftZNoise = registerNoise(rrp, dimensionPath, "shift_z", random, -6, 1.0, 0.5);
			double warpScale = traits.contains(TerrainTrait.WARPED) ? 20.0 : 8.0;
			this.shiftX = registerCachedRef(rrp, dimensionPath, "shift_x",
					scale(DensityFunctions.noise(shiftXNoise, 0.25, 0.0), warpScale));
			this.shiftZ = registerCachedRef(rrp, dimensionPath, "shift_z",
					scale(DensityFunctions.noise(shiftZNoise, 0.25, 0.0), warpScale));

			// Balanced vanilla-inspired wavelengths (brisk enough to discover new landscapes within ~250-500 blocks,
			// smooth enough that continents, beaches, valleys, and mountain ranges read cleanly like the Overworld!)
			double continentScale = traits.contains(TerrainTrait.ARCHIPELAGIC) ? 0.55
					: (traits.contains(TerrainTrait.CONTINENTAL) ? 0.28 : 0.38);
			double ridgeScale = traits.contains(TerrainTrait.DUNED) ? 0.65
					: (traits.contains(TerrainTrait.CANYONED) ? 0.34 : 0.40);

			this.temperature = registerCachedRef(rrp, dimensionPath, "temperature",
					DensityFunctions.clamp(
							scale(shifted2d(rrp, dimensionPath, "temperature", random, -9, 0.45, 1.5, 0.0, 1.0, 0.0, 0.0, 0.0), p.temperatureAmplitude()),
							-1.0, 1.0
					));
			this.vegetation = registerCachedRef(rrp, dimensionPath, "vegetation",
					DensityFunctions.clamp(
							scale(shifted2d(rrp, dimensionPath, "vegetation", random, -8, 0.45, 1.0, 1.0, 0.0, 0.0, 0.0, 0.0), p.vegetationAmplitude()),
							-1.0, 1.0
					));
			// Locals first: a MIRROR world swaps these four for the Overworld's own fields further down.
			DensityFunction continents = registerCachedRef(rrp, dimensionPath, "continents",
					DensityFunctions.clamp(
							scale(shifted2d(rrp, dimensionPath, "continents", random, -9, continentScale, 1.0, 1.0, 2.0, 2.0, 2.0, 1.0, 1.0, 1.0, 1.0), p.continentAmplitude()),
							-1.2, 1.2
					));
			DensityFunction erosion = registerCachedRef(rrp, dimensionPath, "erosion",
					DensityFunctions.clamp(
							scale(shifted2d(rrp, dimensionPath, "erosion", random, -9, 0.40, 1.0, 1.0, 0.0, 1.0, 1.0), p.erosionAmplitude()),
							-1.1, 1.1
					));
			DensityFunction ridges = registerCachedRef(rrp, dimensionPath, "ridges",
					DensityFunctions.clamp(
							scale(shifted2d(rrp, dimensionPath, "ridges", random, -7, ridgeScale, 1.0, 2.0, 1.0, 0.0, 0.0, 0.0), p.ridgeAmplitude()),
							-1.1, 1.1
					));

			// Folded Peaks & Valleys: 1 - |3 * |ridges| - 2| -> -1 in valleys/rivers, +1 on crests
			DensityFunction pv = sub(constant(1.0), abs(sub(mul(constant(3.0), abs(ridges)), constant(2.0))));
			DensityFunction peaksValleys = registerCachedRef(rrp, dimensionPath, "peaks_valleys", pv);

			this.formation = registerCachedRef(rrp, dimensionPath, "formation",
					shifted2d(rrp, dimensionPath, "formation", random, -7, 0.48, 1.0, 1.0, 0.4));
			this.detail2d = registerCachedRef(rrp, dimensionPath, "detail_2d",
					shifted2d(rrp, dimensionPath, "detail_2d", random, -5, 0.55, 1.0, 0.5, 0.25));

			// Exact vanilla Overworld & End 3D blended noise (crisp, natural, zero chaotic blobs!)
			this.terrain3d = DensityFunctions.oldBlendedNoise(0.25, 0.125, 80.0, 160.0, 8.0);
			// Exact vanilla Nether 3D blended noise (broad monumental caverns, sweeping overhangs & ledges!)
			this.nether3d = DensityFunctions.oldBlendedNoise(0.25, 0.375, 80.0, 60.0, 8.0);

			// Vanilla-style high-frequency peak jaggedness (applied ONLY to mountain crests via halfNegative!)
			Identifier jaggedId = registerNoise(rrp, dimensionPath, "jagged", random, -16, 1.0, 1.0, 1.0, 1.0, 1.0, 1.0, 1.0, 1.0, 1.0, 1.0, 1.0, 1.0, 1.0, 1.0, 1.0, 1.0);
			this.jagged = DensityFunctions.noise(jaggedId, 1500.0, 0.0);

			// Clean 3D underground cave fields (gated by vanilla rangeChoice(sloped_cheese, 1.5625)!)
			Identifier cheeseId = registerNoise(rrp, dimensionPath, "cheese_cave", random, -8, 0.5, 1.0, 2.0, 1.0, 2.0, 1.0, 0.0, 2.0, 0.0);
			this.cheeseCave = DensityFunctions.noise(cheeseId, 1.0, 0.6666667);

			Identifier entranceId = registerNoise(rrp, dimensionPath, "cave_entrance", random, -7, 0.4, 0.5, 1.0);
			this.caveEntrance = DensityFunctions.noise(entranceId, 0.75, 0.5);

			Identifier spagAId = registerNoise(rrp, dimensionPath, "spaghetti_a", random, -7, 1.0, 0.7, 0.3);
			Identifier spagBId = registerNoise(rrp, dimensionPath, "spaghetti_b", random, -7, 1.0, 0.7, 0.3);
			double tubeYScale = shape == TerrainShape.TUBULAR ? 0.85 : (0.85 + random.nextDouble() * 0.25);
			this.spaghettiA = DensityFunctions.cache(DensityFunctions.noise(spagAId, 0.85, tubeYScale));
			this.spaghettiB = DensityFunctions.cache(DensityFunctions.noise(spagBId, 0.85, tubeYScale));

			Identifier pillarId = registerNoise(rrp, dimensionPath, "pillars", random, -6, 1.0, 0.6, 0.25);
			this.pillarNoise = DensityFunctions.noise(pillarId, 1.15, 0.12);

			// Material-rule noises for organic surface patches & 3D wavy geological strata
			this.surfacePatchNoise = registerNoise(rrp, dimensionPath, "surface_patch", random, -4, 1.0, 0.6, 0.3);
			this.strataNoise = registerNoise(rrp, dimensionPath, "strata", random, -5, 1.0, 0.5, 0.25);

			// Controlled 3D domain-warp offset fields (used for WARPED alien worlds & FRAGMENTED shards)
			Identifier warpXId = registerNoise(rrp, dimensionPath, "warp_x", random, -6, 1.0, 0.5);
			Identifier warpYId = registerNoise(rrp, dimensionPath, "warp_y", random, -6, 1.0, 0.5);
			Identifier warpZId = registerNoise(rrp, dimensionPath, "warp_z", random, -6, 1.0, 0.5);
			double warpXZ = traits.contains(TerrainTrait.WARPED) ? 18.0 : 12.0;
			double warpY = traits.contains(TerrainTrait.WARPED) ? 12.0 : 8.0;
			this.warpOffsetX = scale(DensityFunctions.noise(warpXId, 0.35, 0.25), warpXZ);
			this.warpOffsetY = scale(DensityFunctions.noise(warpYId, 0.35, 0.25), warpY);
			this.warpOffsetZ = scale(DensityFunctions.noise(warpZId, 0.35, 0.25), warpXZ);

			// Registered last on purpose: registerNoise draws from `random`, so anything added earlier would
			// reshuffle every noise above and change terrain for existing seeds.
			this.rift = registerCachedRef(rrp, dimensionPath, "rift",
					shifted2d(rrp, dimensionPath, "rift", random, -8, 0.35, 1.0, 0.5));
			this.bridgeLines = registerCachedRef(rrp, dimensionPath, "bridge_lines",
					shifted2d(rrp, dimensionPath, "bridge_lines", random, -7, 0.45, 1.0, 0.4));

			// Added after bridge_lines for the same reason: older noises keep their draws.
			this.peakNoiseId = registerNoise(rrp, dimensionPath, "peaks_2d", random, -8, 1.0, 0.5, 0.25);
			this.peakNoise = DensityFunctions.noise(this.peakNoiseId, 1.0, 0.0);
			this.stalkNoiseId = registerNoise(rrp, dimensionPath, "stalks_2d", random, -5, 1.0, 0.3);
			this.stalkNoise = DensityFunctions.noise(this.stalkNoiseId, 1.0, 0.0);
			Identifier jitterXId = registerNoise(rrp, dimensionPath, "cell_jitter_x", random, -6, 1.0);
			Identifier jitterZId = registerNoise(rrp, dimensionPath, "cell_jitter_z", random, -6, 1.0);
			this.cellJitterX = scale(DensityFunctions.noise(jitterXId, 1.0, 0.0), 14.0);
			this.cellJitterZ = scale(DensityFunctions.noise(jitterZId, 1.0, 0.0), 14.0);
			Identifier planetSizeId = registerNoise(rrp, dimensionPath, "planet_size", random, -7, 1.0, 0.5);
			this.planetSize = DensityFunctions.noise(planetSizeId, 1.0, 1.0);
			// Last again, so the noises above keep their draws.
			Identifier roomChoiceId = registerNoise(rrp, dimensionPath, "room_choice", random, -3, 1.0, 0.5);
			this.roomChoice = DensityFunctions.noise(roomChoiceId, 1.0, 1.0);

			if (shape == TerrainShape.MIRROR) {
				// The Overworld's own landscape: its registered climate-free terrain axes, sampled with the
				// world seed, so this world's hills, coasts and oceans sit exactly where the Overworld's do.
				this.continents = DensityFunctions.reference(vanillaId("overworld/continents"));
				this.erosion = DensityFunctions.reference(vanillaId("overworld/erosion"));
				this.ridges = DensityFunctions.reference(vanillaId("overworld/ridges"));
				this.peaksValleys = DensityFunctions.reference(vanillaId("overworld/ridges_folded"));
				this.depth = DensityFunctions.reference(vanillaId("overworld/depth"));
			} else {
				this.continents = continents;
				this.erosion = erosion;
				this.ridges = ridges;
				this.peaksValleys = peaksValleys;
				// Depth axis synced cleanly with surface height: 0 at ground surface, +0.28 at 36 blocks underground, negative in sky!
				this.depth = registerCachedRef(rrp, dimensionPath, "depth", buildDepthFunction(shape, traits, p, this));
			}
		}

		private DensityFunction shifted2d(
				RuntimeResourcePack rrp,
				String dimensionPath,
				String key,
				Random random,
				int baseOctave,
				double xzScale,
				double... amplitudes
		) {
			Identifier id = registerNoise(rrp, dimensionPath, key, random, baseOctave, amplitudes);
			return DensityFunctions.shiftedNoise(this.shiftX, zero(), this.shiftZ, xzScale, 0.0, id);
		}

		static Identifier registerNoise(
				RuntimeResourcePack rrp,
				String dimensionPath,
				String key,
				Random random,
				int baseOctave,
				double... amplitudes
		) {
			int firstOctave = baseOctave + random.nextInt(3) - 1;
			double[] jittered = new double[amplitudes.length];
			for (int i = 0; i < amplitudes.length; i++) {
				jittered[i] = amplitudes[i] == 0.0 ? 0.0 : amplitudes[i] * (0.80 + random.nextDouble() * 0.40);
			}
			Identifier id = modId(dimensionPath + "/" + key);
			rrp.addNoise(id, NoiseParameters.of(firstOctave, jittered));
			return id;
		}
	}

	/**
	 * Writes {@code fn} as its own density function file and returns its id. A bare reference
	 * returns the id it points at instead: a registry file is parsed with the direct codec,
	 * which accepts only a number or an object, so a file holding just a reference string
	 * fails to load ("Not a number" / "Not a JSON object") and leaves its id unbound.
	 */
	private static Identifier registerDensityFunction(
			RuntimeResourcePack rrp,
			String dimensionPath,
			String key,
			DensityFunction fn
	) {
		if (fn instanceof DensityFunction.Reference(Identifier target)) {
			return target;
		}
		Identifier id = modId(dimensionPath + "/df_" + key);
		rrp.addDensityFunction(id, fn);
		return id;
	}

	private static DensityFunction registerCachedRef(
			RuntimeResourcePack rrp,
			String dimensionPath,
			String key,
			DensityFunction fn
	) {
		return DensityFunctions.reference(registerDensityFunction(rrp, dimensionPath, key, DensityFunctions.cache(fn)));
	}

	// ---------------------------------------------------------------------
	// Depth function (positive underground, 0 at surface, negative in sky)
	// ---------------------------------------------------------------------

	private static DensityFunction buildDepthFunction(
			TerrainShape shape,
			Set<TerrainTrait> traits,
			TerrainParameters p,
			DimensionFields f
	) {
		return switch (shape) {
			case SURFACE -> {
				// Exact vanilla Overworld depth: yGradient(-64, 320, 1.5, -1.5) + offset
				// 0.0 right at the ground surface, +0.28 at 36 blocks underground, negative in sky!
				DensityFunction yDepth = yGradient(MIN_Y, TOP_Y, 1.5, -1.5);
				DensityFunction offset = buildSurfaceOffset(traits, p, f);
				yield add(yDepth, offset);
			}
			case CEILING -> yGradient(MIN_Y, TOP_Y, -0.75, 0.95);
			case DUAL_SURFACE -> {
				// Follow the actual floor (same offset dualSurfaceDensity builds it from), shifted so the
				// dual-deck biome split at depth 0.05 sits ~32 blocks above the floor: the floor and its
				// mountains keep floor biomes, the air and hanging ceiling above get ceiling biomes.
				TerrainParameters lowerParams = p.withSeaLevel(Math.max(24, p.seaLevel() - 18));
				DensityFunction floorDepth = add(yGradient(MIN_Y, TOP_Y, 1.5, -1.5), buildSurfaceOffset(traits, lowerParams, f));
				yield add(floorDepth, constant(0.30));
			}
			case LAYERED -> deckDepth(DeckLevels.layered(p));
			case ISOLATED_LAYERS -> deckDepth(DeckLevels.isolated(p));
			case CAVERNOUS, INTERIOR, POCKETED, TUBULAR, CELLULAR, MEGASTRUCTURE -> yGradient(MIN_Y, TOP_Y, 0.95, -0.75);
			case FLOATING_ISLANDS, FRAGMENTED, COLUMNAR, VOID, PLANETOIDS -> yGradient(MIN_Y, TOP_Y, 0.70, -0.70);
			// Land shaped like an ordinary surface around the terrain baseline (the fluid may sit elsewhere)
			case SINKHOLE, CLOUD_SEA, GLACIAL, MEGAFLORA, SUBMERGED, RINGWORLD, MIRROR ->
					add(yGradient(MIN_Y, TOP_Y, 1.5, -1.5), buildSurfaceOffset(traits, p.terrain(), f));
			case DRAINED_OCEAN -> add(yGradient(MIN_Y, TOP_Y, 1.5, -1.5), buildSurfaceOffset(withTrait(traits, TerrainTrait.OCEANIC), p.terrain(), f));
			case LUNAR -> add(add(yGradient(MIN_Y, TOP_Y, 1.5, -1.5), buildSurfaceOffset(traits, p.terrain(), f)), lunarCraterOffset(f));
		};
	}

	private static Set<TerrainTrait> withTrait(Set<TerrainTrait> traits, TerrainTrait trait) {
		java.util.EnumSet<TerrainTrait> copy = traits.isEmpty()
				? java.util.EnumSet.noneOf(TerrainTrait.class)
				: java.util.EnumSet.copyOf(traits);
		copy.add(trait);
		return copy;
	}

	/**
	 * Depth axis for three-deck worlds, bent so the biome deck bands in
	 * {@code SeededWorldgenBuilder.depthForBand} (upper below -0.24, middle -0.24..0.28, lower above
	 * 0.28) switch exactly in the middle of the open gaps between decks, wherever this world's random
	 * deck heights put them. A straight gradient put those switches at fixed Y levels that could cut
	 * through a deck.
	 */
	private static DensityFunction deckDepth(DeckLevels decks) {
		int lowMid = decks.lowMidBoundary();
		int midTop = decks.midTopBoundary();
		float lowerSlope = (1.0F - 0.28F) / (lowMid - MIN_Y);
		float middleSlope = (0.28F + 0.24F) / (midTop - lowMid);
		float upperSlope = (1.0F - 0.24F) / (TOP_Y - midTop);
		return DensityFunctions.spline(CubicSpline.multipoint(
				DensityFunctions.reference(vanillaId("y")),
				List.of(
						CubicSpline.point(MIN_Y, 1.0F, -lowerSlope),
						CubicSpline.point(lowMid, 0.28F, -(lowerSlope + middleSlope) / 2.0F),
						CubicSpline.point(midTop, -0.24F, -(middleSlope + upperSlope) / 2.0F),
						CubicSpline.point(TOP_Y, -1.0F, -upperSlope)
				)
		));
	}

	// ---------------------------------------------------------------------
	// Noise router & aquifers
	// ---------------------------------------------------------------------

	private static NoiseRouter noiseRouter(
			DimensionFields fields,
			DensityFunction finalDensity,
			DensityFunction surfaceLevel
	) {
		return noiseRouterWithFinal(fields, add(finalDensity, DensityFunctions.beardifier()), surfaceLevel);
	}

	/** Router whose final density is used as given (it must already include the beardifier). */
	private static NoiseRouter noiseRouterWithFinal(
			DimensionFields fields,
			DensityFunction finalDensity,
			DensityFunction surfaceLevel
	) {
		return noiseRouterWithClimate(fields, fields.temperature, fields.vegetation, finalDensity, surfaceLevel);
	}

	/** Router with its own temperature and vegetation (the two axes the zone biomes are chosen by). */
	private static NoiseRouter noiseRouterWithClimate(
			DimensionFields fields,
			DensityFunction temperature,
			DensityFunction vegetation,
			DensityFunction finalDensity,
			DensityFunction surfaceLevel
	) {
		return NoiseRouter.router()
				.temperature(temperature)
				.vegetation(vegetation)
				.continents(fields.continents)
				.erosion(fields.erosion)
				.depth(fields.depth)
				.ridges(fields.ridges)
				.chunkSurfaceLevel(surfaceLevel)
				.finalDensity(finalDensity);
	}

	private static DensityFunction surfaceLevel(DensityFunction density, TerrainParameters parameters) {
		return DensityFunctions.findTopSurface(
				density,
				constant(parameters.preliminaryUpperBound()),
				MIN_Y,
				CELL_SIZE_Y
		);
	}

	private static AquiferSettings aquifers(DimensionFields fields, DensityFunction surfaceLevel) {
		return new AquiferSettings(
				DensityFunctions.noise(vanillaId("aquifer_barrier"), 1.0, 0.5),
				DensityFunctions.noise(vanillaId("aquifer_fluid_level_floodedness"), 1.0, 0.67),
				DensityFunctions.noise(vanillaId("aquifer_fluid_level_spread"), 1.0, 5.0 / 7.0),
				DensityFunctions.noise(vanillaId("aquifer_lava"), 1.0, 1.0),
				min(
						sub(constant(-0.225), fields.erosion),
						max(sub(fields.depth, constant(0.9)), zero())
				),
				surfaceLevel
		);
	}

	// ---------------------------------------------------------------------
	// Macro terrain density (Authentic Overworld / Nether / End / Alien math)
	// ---------------------------------------------------------------------

	private static DensityFunction buildMacroDensity(
			TerrainShape shape,
			Set<TerrainTrait> traits,
			TerrainParameters p,
			DimensionFields f,
			MegastructureLayout megaLayout,
			MegastructureZones megaZones
	) {
		DensityFunction density = switch (shape) {
			case SURFACE -> surfaceDensity(traits, p, f);
			case CEILING -> ceilingDensity(traits, p, f);
			case DUAL_SURFACE -> dualSurfaceDensity(traits, p, f);
			case CAVERNOUS -> cavernousDensity(traits, p, f);
			case FLOATING_ISLANDS -> floatingIslandsDensity(traits, p, f);
			case FRAGMENTED -> fragmentedDensity(traits, p, f);
			case LAYERED -> layeredDensity(traits, p, f);
			case ISOLATED_LAYERS -> isolatedLayersDensity(traits, p, f);
			case INTERIOR -> interiorDensity(traits, p, f);
			case POCKETED -> pocketedDensity(traits, p, f);
			case TUBULAR -> tubularDensity(traits, p, f);
			case COLUMNAR -> columnarDensity(traits, p, f);
			case CELLULAR -> cellularDensity(traits, p, f);
			case VOID -> voidDensity(traits, p, f);
			case SINKHOLE -> sinkholeDensity(traits, p, f);
			case PLANETOIDS -> planetoidDensity(traits, p, f);
			case CLOUD_SEA -> cloudSeaDensity(traits, p, f);
			case DRAINED_OCEAN -> surfaceDensity(withTrait(traits, TerrainTrait.OCEANIC), p.terrain(), f);
			case GLACIAL -> glacialDensity(traits, p, f);
			case MEGAFLORA -> megafloraDensity(traits, p, f);
			case SUBMERGED, LUNAR -> surfaceDensity(traits, p.terrain(), f);
			case MIRROR -> DensityFunctions.reference(vanillaId("overworld/sloped_cheese"));
			case MEGASTRUCTURE -> megastructureDensity(f, megaLayout, megaZones);
			case RINGWORLD -> ringworldDensity(traits, p, f);
		};

		// The Overworld's own terrain and the built world are used exactly as they are.
		if (shape == TerrainShape.MIRROR || shape == TerrainShape.MEGASTRUCTURE) {
			return density;
		}

		// Non-SURFACE shapes receive sculptural trait modifiers directly on their density field;
		// SURFACE already applied its geological traits cleanly into offset/factor BEFORE sloped_cheese!
		if (!isSurfaceLike(shape)) {
			density = applyNonSurfaceTraits(density, shape, traits, p, f);
		} else {
			p = p.terrain();
			if (traits.contains(TerrainTrait.PERFORATED)) {
				DensityFunction archSq = add(DensityFunctions.square(f.spaghettiA), DensityFunctions.square(f.spaghettiB));
				DensityFunction archCut = mul(DensityFunctions.clamp(sub(constant(0.065), archSq), 0.0, 0.065), constant(45.0));
				DensityFunction aboveSea = yGradient(p.seaLevel() + 10, p.seaLevel() + 34, 0.0, 1.0);
				// Only bore arches through hills and mountains; on plains the tunnels just punched holes in the ground
				DensityFunction hillMask = DensityFunctions.clamp(mul(sub(f.peaksValleys, constant(0.15)), constant(2.5)), 0.0, 1.0);
				density = sub(density, mul(archCut, mul(aboveSea, hillMask)));
			}
			if (traits.contains(TerrainTrait.BRIDGED)) {
				// Spans follow their own field so they cross rivers and valleys (rivers run along `ridges`,
				// which used to turn bridges into long ribbons hovering over each river), and only appear in
				// rugged, low-erosion country where they have slopes to anchor on.
				DensityFunction bridgeBand = verticalBand(p.seaLevel() + 48, 8);
				DensityFunction bridgeRib = sub(constant(0.11), abs(f.bridgeLines));
				DensityFunction bridge = mul(min(bridgeBand, scale(bridgeRib, 4.0)), constant(2.5));
				DensityFunction ruggedMask = DensityFunctions.clamp(mul(sub(constant(0.1), f.erosion), constant(2.5)), 0.0, 1.0);
				density = max(density, sub(bridge, scale(sub(constant(1.0), ruggedMask), 3.0)));
			}
			if (traits.contains(TerrainTrait.WARPED)) {
				density = DensityFunctions.domainWarp(density, f.warpOffsetX, f.warpOffsetY, f.warpOffsetZ);
			}
		}

		return density;
	}

	/**
	 * Applies vanilla 26.4 smooth vertical lerp envelopes for bedrock floor, bedrock roof,
	 * or open sky taper so tall peaks never clip flat against Y=319.
	 */
	private static DensityFunction applyWorldVerticalEnvelope(
			DensityFunction density,
			TerrainShape shape,
			TerrainParameters p
	) {
		DensityFunction out = density;
		if (hasTopBoundary(shape)) {
			// Smooth Nether-style ceiling roof envelope
			int roofStart = (shape == TerrainShape.CAVERNOUS) ? 196 : (TOP_Y - 28);
			out = DensityFunctions.lerp(
					yGradient(roofStart, TOP_Y, 1.0, 0.0),
					constant(1.25),
					out
			);
		} else if (shape == TerrainShape.FLOATING_ISLANDS || shape == TerrainShape.FRAGMENTED || shape == TerrainShape.VOID
				|| shape == TerrainShape.PLANETOIDS || shape == TerrainShape.RINGWORLD) {
			// Vanilla End-style smooth sky & abyssal void taper
			out = DensityFunctions.lerp(
					yGradient(TOP_Y - 48, TOP_Y - 8, 1.0, 0.0),
					constant(-2.5),
					out
			);
			out = DensityFunctions.lerp(
					yGradient(MIN_Y + 4, MIN_Y + 28, 0.0, 1.0),
					constant(-1.5),
					out
			);
		} else {
			// Vanilla Overworld sky-cap taper
			out = DensityFunctions.lerp(
					yGradient(TOP_Y - 48, TOP_Y - 12, 1.0, 0.0),
					constant(-0.12),
					out
			);
		}

		if (hasBottomBoundary(shape)) {
			double floorFill = (shape == TerrainShape.CAVERNOUS) ? 2.5 : 0.15625;
			out = DensityFunctions.lerp(
					yGradient(MIN_Y, MIN_Y + 24, 0.0, 1.0),
					constant(floorFill),
					out
			);
		}
		return out;
	}

	/**
	 * Builds the Overworld-style heightfield {@code offset} (in vanilla depth units where
	 * {@code 1.0 = 128 blocks}, centered precisely on {@code p.seaLevel()} so oceans sit below
	 * sea level, beaches sit right at sea level, plains sit cleanly at +6..+24 blocks, and
	 * mountains tower dramatically to Y=170-260!).
	 */
	private static DensityFunction buildSurfaceOffset(Set<TerrainTrait> traits, TerrainParameters p, DimensionFields f) {
		double seaOffset = (p.seaLevel() / 128.0) - 1.0;

		// Continentalness offset: deep ocean (-0.36) -> beach (0.0) -> plains (+0.08) -> highlands (+0.38)
		DensityFunction contOffset = DensityFunctions.spline(continentOffsetSpline(f.continents, traits, p));

		// Mountain & hill elevation: folded Peaks & Valleys scaled by erosion, suppressed cleanly in deep ocean
		DensityFunction inlandMask = DensityFunctions.clamp(mul(add(f.continents, constant(0.22)), constant(3.2)), 0.0, 1.0);
		DensityFunction pvHeight = DensityFunctions.spline(peaksValleysOffsetSpline(f.peaksValleys, traits));
		DensityFunction erosionHeight = DensityFunctions.spline(erosionHeightSpline(f.erosion, traits, p));
		DensityFunction reliefOffset = mul(inlandMask, mul(pvHeight, erosionHeight));

		// Clean meandering inland river channels (carved smoothly ~8-11 blocks below sea level)
		DensityFunction riverChannel = valleyMask(f.ridges, 0.062);
		DensityFunction riverInland = DensityFunctions.clamp(mul(add(f.continents, constant(0.12)), constant(4.0)), 0.0, 1.0);
		DensityFunction riverLowland = DensityFunctions.clamp(mul(add(f.erosion, constant(0.45)), constant(1.6)), 0.15, 1.0);
		DensityFunction riverCarve = mul(mul(riverChannel, mul(riverInland, riverLowland)), constant(0.14));

		DensityFunction offset = add(constant(seaOffset), add(contOffset, sub(reliefOffset, riverCarve)));

		// Clean geological formation traits applied directly to the heightfield BEFORE sloped_cheese!
		if (traits.contains(TerrainTrait.CANYONED)) {
			// Crisp 40-65 block deep Grand Canyon gorges along winding ridges
			DensityFunction gorge = valleyMask(f.ridges, 0.12);
			DensityFunction slot = valleyMask(f.ridges, 0.045);
			offset = sub(offset, mul(inlandMask, add(scale(gorge, 0.28), scale(slot, 0.22))));
		}
		if (traits.contains(TerrainTrait.RIFTED)) {
			// Deep sheer tectonic fault chasms with raised fault lips, along the 2D rift field so the walls
			// stay vertical (the old 3D spaghetti field made rifts wander like tunnels and made biome depth 3D)
			DensityFunction rift = valleyMask(f.rift, 0.085);
			DensityFunction lip = DensityFunctions.spline(CubicSpline.multipoint(abs(f.rift), List.of(
					CubicSpline.point(0.0f, 0.0f, 0.0f),
					CubicSpline.point(0.09f, 0.0f, 0.9f),
					CubicSpline.point(0.16f, 0.14f, 0.0f),
					CubicSpline.point(0.30f, 0.0f, -0.3f),
					CubicSpline.point(1.0f, 0.0f, 0.0f)
			)));
			offset = add(sub(offset, scale(rift, 0.52)), mul(inlandMask, lip));
		}
		if (traits.contains(TerrainTrait.CRATERED)) {
			// Crisp circular impact craters with raised rims and small central peaks
			DensityFunction crater = DensityFunctions.spline(CubicSpline.multipoint(abs(f.formation), List.of(
					CubicSpline.point(0.0f, -0.14f, 0.0f),
					CubicSpline.point(0.06f, -0.26f, -0.6f),
					CubicSpline.point(0.16f, -0.18f, 1.2f),
					CubicSpline.point(0.26f, 0.18f, 0.2f),
					CubicSpline.point(0.42f, 0.0f, -0.3f),
					CubicSpline.point(1.0f, 0.0f, 0.0f)
			)));
			offset = add(offset, mul(inlandMask, crater));
		}
		if (traits.contains(TerrainTrait.BASINED)) {
			DensityFunction basin = DensityFunctions.spline(CubicSpline.multipoint(abs(f.formation), List.of(
					CubicSpline.point(0.0f, -0.28f, 0.0f),
					CubicSpline.point(0.24f, -0.18f, 0.7f),
					CubicSpline.point(0.42f, 0.12f, 0.2f),
					CubicSpline.point(0.68f, 0.0f, -0.1f),
					CubicSpline.point(1.0f, 0.0f, 0.0f)
			)));
			offset = add(offset, mul(inlandMask, basin));
		}
		if (traits.contains(TerrainTrait.SPIRED)) {
			// Towering slender stone needles rising cleanly 50-90 blocks above mountain crests
			DensityFunction peakA = DensityFunctions.clamp(sub(f.peaksValleys, constant(0.38)), 0.0, 0.62);
			DensityFunction peakB = DensityFunctions.clamp(sub(f.pillarNoise, constant(0.24)), 0.0, 0.76);
			offset = add(offset, mul(inlandMask, mul(DensityFunctions.square(peakA), mul(peakB, constant(2.4)))));
		}
		if (traits.contains(TerrainTrait.KARSTIC)) {
			// Guilin limestone towers + clean flooded cenote sinkholes
			DensityFunction towers = DensityFunctions.cube(DensityFunctions.clamp(sub(f.pillarNoise, constant(0.24)), 0.0, 0.76));
			DensityFunction cenotes = mul(valleyMask(f.formation, 0.11), constant(0.30));
			offset = add(offset, mul(inlandMask, sub(scale(towers, 1.35), cenotes)));
		}
		if (traits.contains(TerrainTrait.DUNED)) {
			// Silky wind-carved sand/snow dunes
			DensityFunction crest = sub(constant(1.0), abs(f.ridges));
			offset = add(offset, mul(inlandMask, mul(DensityFunctions.square(crest), constant(0.14))));
		}
		if (traits.contains(TerrainTrait.TERRACED)) {
			// Crisp Inca/travertine rock terraces quantized cleanly in height!
			DensityFunction stepped = DensityFunctions.floor(offset, constant(0.0625)); // 8-block vertical shelves!
			offset = DensityFunctions.lerp(constant(0.65), offset, stepped);
		}

		return add(offset, scale(f.detail2d, 0.025));
	}

	/**
	 * Authentic vanilla-grade Overworld {@code sloped_cheese}:
	 * {@code mul(quarterNegative(mul(depth + jaggedTerm, factor)), 4.0) + oldBlendedNoise(0.25, 0.125, 80, 160, 8)}!
	 * Produces crisp walkable plains, smooth beaches, real oceans, winding rivers, AND soaring
	 * jagged alpine peaks with natural overhangs where {@code factor} drops low.
	 */
	private static DensityFunction surfaceDensity(Set<TerrainTrait> traits, TerrainParameters p, DimensionFields f) {
		DensityFunction factor = DensityFunctions.spline(surfaceFactorSpline(f.erosion, traits));

		// Vanilla-style high-frequency peak jaggedness gated strictly onto mountain ridges
		DensityFunction peakGate = mul(
				DensityFunctions.clamp(sub(f.peaksValleys, constant(0.32)), 0.0, 0.68),
				DensityFunctions.clamp(sub(constant(-0.15), f.erosion), 0.0, 0.85)
		);
		double jaggedScale = traits.contains(TerrainTrait.JAGGED) ? 1.15
				: (traits.contains(TerrainTrait.SMOOTH) ? 0.18 : 0.62);
		DensityFunction jaggedTerm = mul(
				mul(peakGate, constant(jaggedScale)),
				DensityFunctions.halfNegative(f.jagged)
		);

		DensityFunction shapedDepth = add(f.depth, jaggedTerm);
		if (traits.contains(TerrainTrait.STRATIFIED)) {
			// Rock ledges as a triangle wave in depth units (1.0 = 128 blocks), applied before `factor`.
			// Its rising half climbs 0.07 over 12 blocks (~0.0058/block), less than depth's own 1/128 per
			// block, so density still falls with height: slopes alternate between near-flat ledges and
			// steeper risers instead of shedding detached slabs into the sky (the old wave, added after
			// `* factor * 4`, outran the sky-side falloff by up to 4x).
			DensityFunction ledgeWave = DensityFunctions.gradient(
					DensityFunctions.Axis.Y, DensityFunctions.TilingMode.MIRRORED_REPEAT,
					MIN_Y, MIN_Y + 12, -0.035, 0.035
			);
			DensityFunction ledgeMask = DensityFunctions.clamp(add(f.detail2d, constant(0.65)), 0.25, 1.0);
			shapedDepth = add(shapedDepth, mul(ledgeWave, ledgeMask));
		}

		DensityFunction sloped = mul(
				DensityFunctions.quarterNegative(mul(shapedDepth, factor)),
				constant(4.0)
		);
		return add(sloped, f.terrain3d);
	}

	/**
	 * Nether-like inverted stalactite canopy hanging cleanly from the ceiling with vaulted arches
	 * and colossal hanging ridges over open sky or a deep sea.
	 */
	private static DensityFunction ceilingDensity(Set<TerrainTrait> traits, TerrainParameters p, DimensionFields f) {
		DensityFunction baseY = yGradient(MIN_Y, TOP_Y, -1.5, 1.5);
		double ceilOffset = 1.0 - (p.ceilingY() / 128.0);
		DensityFunction ridgeHang = mul(
				DensityFunctions.clamp(add(f.peaksValleys, constant(0.25)), 0.0, 1.25),
				constant(0.32 * p.reliefAmplitude())
		);
		DensityFunction depth = add(baseY, add(constant(ceilOffset), add(scale(f.continents, 0.18), ridgeHang)));
		return add(mul(DensityFunctions.quarterNegative(mul(depth, constant(2.4))), constant(4.0)), f.nether3d);
	}

	/**
	 * Nether-cathedral Dual Surface: a crisp Overworld-quality floor (Y=48..96) and a sweeping
	 * vaulted stalactite ceiling (Y=205..265) separated by a 110+ block open sky, bridged by
	 * monumental fluted hourglass stone pillars.
	 */
	private static DensityFunction dualSurfaceDensity(Set<TerrainTrait> traits, TerrainParameters p, DimensionFields f) {
		TerrainParameters lowerParams = p.withSeaLevel(Math.max(24, p.seaLevel() - 18));
		DensityFunction floorDepth = add(yGradient(MIN_Y, TOP_Y, 1.5, -1.5), buildSurfaceOffset(traits, lowerParams, f));
		DensityFunction floor = add(mul(DensityFunctions.quarterNegative(mul(floorDepth, constant(3.8))), constant(4.0)), f.terrain3d);

		DensityFunction ceiling = ceilingDensity(traits, p, f);
		DensityFunction shells = max(floor, ceiling);

		// Sweeping hourglass stone mega-pillars connecting floor & ceiling
		int midY = (lowerParams.seaLevel() + p.ceilingY()) / 2;
		DensityFunction hourglass = DensityFunctions.spline(CubicSpline.multipoint(
				DensityFunctions.reference(vanillaId("y")),
				List.of(
						CubicSpline.point(lowerParams.seaLevel() + 12, 0.32f, -0.004f),
						CubicSpline.point(midY, 0.0f, 0.0f),
						CubicSpline.point(p.ceilingY(), 0.32f, 0.004f)
				)
		));
		DensityFunction pillars = mul(sub(add(f.pillarNoise, hourglass), constant(0.58)), constant(6.5));
		return max(shells, pillars);
	}

	/**
	 * Authentic Nether-like cathedral cavern world built directly on vanilla Nether's proven
	 * {@code oldBlendedNoise(0.25, 0.375, 80, 60, 8)} — massive open caverns, multi-level ledges,
	 * sweeping bridges over lava/water seas, and towering stone columns!
	 */
	private static DensityFunction cavernousDensity(Set<TerrainTrait> traits, TerrainParameters p, DimensionFields f) {
		// Exact vanilla Nether noise modulated gently by continents & vertical galleries
		DensityFunction cavernBody = add(
				f.nether3d,
				add(scale(f.continents, 0.24), constant(0.08 - (p.caveCarve() - 0.72) * 0.35))
		);
		// Occasional monumental support columns rising from the sea floor to the roof
		DensityFunction pillars = mul(sub(f.pillarNoise, constant(0.62)), constant(5.5));
		return max(cavernBody, pillars);
	}

	/**
	 * End/Aether-like soaring floating archipelago: crisp, genuinely walkable island surfaces
	 * (using {@code quarterNegative(profile * factor) * 4.0 + terrain3d}) with sharp conical
	 * undersides, staggered upper sky-citadels, lower mist-shards, and sweeping sky-arches!
	 */
	private static DensityFunction floatingIslandsDensity(Set<TerrainTrait> traits, TerrainParameters p, DimensionFields f) {
		int mainCenter = p.islandCenterY();
		int mainHalf = p.islandHalfHeight() + 6;

		DensityFunction mainProfile = taperedIslandProfile(mainCenter, mainHalf, f.peaksValleys, p.reliefAmplitude());
		DensityFunction mainMask = add(
				scale(f.continents, 1.05),
				add(scale(f.detail2d, 0.20), constant(traits.contains(TerrainTrait.DENSE) ? 0.14 : -0.04))
		);
		DensityFunction mainTier = min(mainProfile, mainMask);

		// Upper sky-citadel islands hovering above the main archipelago
		int upperCenter = Math.min(TOP_Y - 46, mainCenter + mainHalf + 48);
		int upperHalf = Math.max(16, mainHalf * 2 / 3);
		DensityFunction upperProfile = taperedIslandProfile(upperCenter, upperHalf, f.ridges, p.reliefAmplitude() * 0.8);
		DensityFunction upperMask = add(scale(f.formation, 0.95), constant(-0.26));
		DensityFunction upperTier = min(upperProfile, upperMask);

		// Lower craggy mist-isles hovering underneath
		int lowerCenter = Math.max(MIN_Y + 46, mainCenter - mainHalf - 34);
		int lowerHalf = Math.max(14, mainHalf / 2);
		DensityFunction lowerProfile = taperedIslandProfile(lowerCenter, lowerHalf, f.erosion, p.reliefAmplitude() * 0.7);
		DensityFunction lowerMask = add(scale(negate(f.continents), 0.85), add(scale(f.ridges, 0.28), constant(-0.36)));
		DensityFunction lowerTier = min(lowerProfile, lowerMask);

		DensityFunction combined = max(mainTier, max(upperTier, lowerTier));
		// Apply crisp factor*4.0 + vanilla 3D noise so island tops are clean and walkable!
		return add(mul(DensityFunctions.quarterNegative(mul(combined, constant(3.6))), constant(4.0)), f.terrain3d);
	}

	/**
	 * End-like shattered cataclysm: clean floating slabs & tilted rock continents gently warped in 3D.
	 */
	private static DensityFunction fragmentedDensity(Set<TerrainTrait> traits, TerrainParameters p, DimensionFields f) {
		DensityFunction bandLower = taperedIslandProfile(p.islandCenterY() - 48, 22, f.ridges, 0.75);
		DensityFunction bandMid = taperedIslandProfile(p.islandCenterY() + 14, 26, f.peaksValleys, 0.95);
		DensityFunction bandHigh = taperedIslandProfile(Math.min(TOP_Y - 42, p.islandCenterY() + 76), 18, f.detail2d, 0.70);
		DensityFunction envelope = max(bandLower, max(bandMid, bandHigh));

		DensityFunction shardMask = add(scale(f.continents, 0.75), add(scale(f.formation, 0.55), constant(-0.18)));
		DensityFunction shaped = add(
				mul(DensityFunctions.quarterNegative(mul(min(envelope, shardMask), constant(3.2))), constant(4.0)),
				f.terrain3d
		);
		return DensityFunctions.domainWarp(shaped, f.warpOffsetX, f.warpOffsetY, f.warpOffsetZ);
	}

	/**
	 * Alien 3-deck world (Undercroft, Mid-Realm, Sky-Canopy) where EVERY deck has crisp,
	 * Overworld-playable hills & grass, pierced by dramatic circular skylight shafts and linked by pillars!
	 */
	private static DensityFunction layeredDensity(Set<TerrainTrait> traits, TerrainParameters p, DimensionFields f) {
		DeckLevels decks = DeckLevels.layered(p);
		int lowY = decks.lowY();
		int topY = decks.topY();

		DensityFunction deck1 = add(taperedIslandProfile(decks.lowY(), decks.lowHalf(), f.erosion, p.reliefAmplitude() * 0.8), scale(f.continents, 0.25));
		DensityFunction deck2 = add(taperedIslandProfile(decks.midY(), decks.midHalf(), f.peaksValleys, p.reliefAmplitude() * 0.9), scale(f.formation, 0.25));
		DensityFunction deck3 = add(taperedIslandProfile(decks.topY(), decks.topHalf(), f.ridges, p.reliefAmplitude() * 0.8), add(scale(f.continents, -0.20), constant(-0.04)));

		DensityFunction layers = max(deck1, max(deck2, deck3));

		// Clean circular skylight shafts piercing upper decks
		DensityFunction skylights = mul(valleyMask(f.formation, 0.20), yGradient(lowY + 20, lowY + 42, 0.0, 1.05));
		layers = sub(layers, skylights);

		// Soaring fluted connector columns between decks
		DensityFunction connectors = mul(sub(f.pillarNoise, constant(0.56)), mul(insideVerticalRange(lowY, topY, 16), constant(2.2)));
		DensityFunction combined = max(layers, connectors);
		return add(mul(DensityFunctions.quarterNegative(mul(combined, constant(3.6))), constant(4.0)), f.terrain3d);
	}

	/**
	 * Three cleanly separated self-contained horizontal realms with dramatic open chasms between them.
	 */
	private static DensityFunction isolatedLayersDensity(Set<TerrainTrait> traits, TerrainParameters p, DimensionFields f) {
		DeckLevels decks = DeckLevels.isolated(p);

		DensityFunction deck1 = add(taperedIslandProfile(decks.lowY(), decks.lowHalf(), f.continents, p.reliefAmplitude() * 0.75), scale(f.detail2d, 0.12));
		DensityFunction deck2 = add(taperedIslandProfile(decks.midY(), decks.midHalf(), f.peaksValleys, p.reliefAmplitude() * 0.85), scale(f.erosion, 0.14));
		DensityFunction deck3 = add(taperedIslandProfile(decks.topY(), decks.topHalf(), f.ridges, p.reliefAmplitude() * 0.80), scale(f.formation, 0.16));
		DensityFunction combined = max(deck1, max(deck2, deck3));
		return add(mul(DensityFunctions.quarterNegative(mul(combined, constant(3.8))), constant(4.0)), f.terrain3d);
	}

	/**
	 * Centre heights and half-thicknesses of the three decks of a LAYERED or ISOLATED_LAYERS world.
	 * Shared by the terrain density and the biome {@code depth} axis so deck biomes land on their decks.
	 */
	private record DeckLevels(int lowY, int lowHalf, int midY, int midHalf, int topY, int topHalf) {
		static DeckLevels layered(TerrainParameters p) {
			int lowY = Math.max(MIN_Y + 42, p.surfaceY() - p.layerGap());
			int midY = clamp(p.surfaceY() + 34, lowY + 68, TOP_Y - 116);
			int topY = Math.min(TOP_Y - 46, midY + p.layerGap() + 28);
			return new DeckLevels(
					lowY, p.layerHalfHeight() + 8,
					midY, p.layerHalfHeight() + 7,
					topY, p.layerHalfHeight() + 6
			);
		}

		static DeckLevels isolated(TerrainParameters p) {
			int gap = p.layerGap() + 28;
			int lowY = Math.max(MIN_Y + 38, p.surfaceY() - gap + 12);
			int midY = clamp(lowY + gap + 24, MIN_Y + 108, TOP_Y - 108);
			int topY = Math.min(TOP_Y - 44, midY + gap + 24);
			int half = p.layerHalfHeight() + 6;
			return new DeckLevels(lowY, half, midY, half, topY, half);
		}

		/** Y halfway through the open gap between the lower and middle decks. */
		int lowMidBoundary() {
			return ((lowY + lowHalf) + (midY - midHalf)) / 2;
		}

		/** Y halfway through the open gap between the middle and top decks. */
		int midTopBoundary() {
			return ((midY + midHalf) + (topY - topHalf)) / 2;
		}
	}

	/**
	 * Alien Hollow-Earth / Dyson Megageode interior: crisp Overworld-quality vaulted floor,
	 * smooth overhead stone dome, and sweeping geodesic stone ribs curving across the ceiling!
	 */
	private static DensityFunction interiorDensity(Set<TerrainTrait> traits, TerrainParameters p, DimensionFields f) {
		TerrainParameters floorParams = p.withSeaLevel(Math.max(20, p.seaLevel() - 22));
		DensityFunction floorDepth = add(yGradient(MIN_Y, TOP_Y, 1.5, -1.5), buildSurfaceOffset(traits, floorParams, f));
		DensityFunction floor = add(mul(DensityFunctions.quarterNegative(mul(floorDepth, constant(4.2))), constant(4.0)), f.terrain3d);

		DensityFunction ceiling = ceilingDensity(traits, p, f);
		DensityFunction shell = max(floor, ceiling);

		// Sweeping curving geodesic stone ribs overhead
		DensityFunction ribA = sub(constant(0.14), abs(f.spaghettiA));
		DensityFunction ribB = sub(constant(0.12), abs(f.formation));
		DensityFunction ribs = mul(max(ribA, ribB), constant(10.0));
		DensityFunction vaultZone = insideVerticalRange(floorParams.seaLevel() + 26, p.ceilingY() - 10, 22);
		return max(shell, min(ribs, mul(vaultZone, constant(4.0))));
	}

	/**
	 * Giant enclosed spherical crystal/geode chambers embedded in solid stone, joined by arched passages.
	 */
	private static DensityFunction pocketedDensity(Set<TerrainTrait> traits, TerrainParameters p, DimensionFields f) {
		DensityFunction pocketDistA = add(DensityFunctions.square(f.cheeseCave), DensityFunctions.square(f.formation));
		DensityFunction pocketsA = mul(sub(pocketDistA, constant(0.28 + p.caveCarve() * 0.14)), constant(6.5));

		DensityFunction pocketDistB = add(DensityFunctions.square(f.spaghettiA), DensityFunctions.square(f.continents));
		DensityFunction pocketsB = mul(sub(pocketDistB, constant(0.22 + p.caveCarve() * 0.12)), constant(6.0));

		DensityFunction passageDist = add(DensityFunctions.square(f.spaghettiA), DensityFunctions.square(f.spaghettiB));
		DensityFunction passages = mul(sub(passageDist, constant(0.055)), constant(10.0));

		return add(min(min(pocketsA, pocketsB), passages), scale(f.terrain3d, 0.45));
	}

	/**
	 * Colossal 45-70 block wide branching rounded leviathan bio-tubes with smooth walkable floors.
	 */
	private static DensityFunction tubularDensity(Set<TerrainTrait> traits, TerrainParameters p, DimensionFields f) {
		DensityFunction mainTubeSq = add(DensityFunctions.square(f.spaghettiA), DensityFunctions.square(f.spaghettiB));
		DensityFunction mainTubes = mul(sub(mainTubeSq, constant(0.14 + p.caveCarve() * 0.06)), constant(8.5));

		DensityFunction branchTubeSq = add(DensityFunctions.square(f.cheeseCave), DensityFunctions.square(f.ridges));
		DensityFunction branchTubes = mul(sub(branchTubeSq, constant(0.10 + p.caveCarve() * 0.05)), constant(7.5));

		DensityFunction tubeFloor = DensityFunctions.gradient(
				DensityFunctions.Axis.Y, DensityFunctions.TilingMode.MIRRORED_REPEAT,
				MIN_Y, MIN_Y + 56, 0.45, -0.15
		);
		return add(add(min(mainTubes, branchTubes), tubeFloor), scale(f.terrain3d, 0.35));
	}

	/**
	 * Alien Zhangjiajie / Mushroom Sky-Pillars: colossal crisp flat-topped fluted mega-columns
	 * rising cleanly out of mist/water seas with flared mushroom crowns and hollowed wind-arches!
	 */
	private static DensityFunction columnarDensity(Set<TerrainTrait> traits, TerrainParameters p, DimensionFields f) {
		DensityFunction bounds = insideVerticalRange(MIN_Y + 12, TOP_Y - 22, 18);

		DensityFunction colNoise = add(scale(f.pillarNoise, 0.85), scale(f.peaksValleys, 0.40));
		DensityFunction yProfile = DensityFunctions.spline(CubicSpline.multipoint(
				DensityFunctions.reference(vanillaId("y")),
				List.of(
						CubicSpline.point(MIN_Y + 16, -0.18f, 0.004f),
						CubicSpline.point(p.islandCenterY() - 32, -0.04f, 0.0f),
						CubicSpline.point(p.islandCenterY() + 42, 0.24f, 0.005f),
						CubicSpline.point(p.islandCenterY() + 74, 0.32f, -0.014f),
						CubicSpline.point(TOP_Y - 24, -0.65f, -0.020f)
				)
		));
		DensityFunction columns = min(bounds, sub(add(colNoise, yProfile), constant(0.36)));
		DensityFunction crispColumns = add(mul(DensityFunctions.quarterNegative(mul(columns, constant(4.2))), constant(4.0)), f.terrain3d);

		// Horizontal wind-carved arches bored through giant pillars
		DensityFunction archHoles = mul(sub(add(DensityFunctions.square(f.spaghettiA), DensityFunctions.square(f.spaghettiB)), constant(0.050)), constant(12.0));
		return min(crispColumns, archHoles);
	}

	/**
	 * Organic honeycomb cathedral membrane world with clean intersecting walls and grand arched doorways.
	 */
	private static DensityFunction cellularDensity(Set<TerrainTrait> traits, TerrainParameters p, DimensionFields f) {
		DensityFunction wallA = sub(constant(0.17), abs(f.cheeseCave));
		DensityFunction wallB = sub(constant(0.15), abs(f.ridges));
		DensityFunction wallC = sub(constant(0.13), abs(f.formation));
		DensityFunction cellMembranes = mul(max(wallA, max(wallB, wallC)), constant(10.0));

		DensityFunction doorSq = add(DensityFunctions.square(f.spaghettiA), DensityFunctions.square(f.spaghettiB));
		DensityFunction doorways = mul(sub(doorSq, constant(0.080)), constant(11.0));

		return add(min(cellMembranes, doorways), scale(f.terrain3d, 0.35));
	}

	/**
	 * Authentic End-like void archipelago using MC 26.4's built-in {@code end_outer_islands}
	 * paired with sculpted high-altitude sanctuary islands and orbiting astral stone rings!
	 */
	private static DensityFunction voidDensity(Set<TerrainTrait> traits, TerrainParameters p, DimensionFields f) {
		// Exact vanilla End outer islands density + sculpted height envelope
		DensityFunction endBase = add(DensityFunctions.endOuterIslands(), f.terrain3d);
		DensityFunction endBand = insideVerticalRange(p.islandCenterY() - 36, p.islandCenterY() + 48, 22);
		DensityFunction endIsles = min(endBase, mul(endBand, constant(4.0)));

		// Secondary upper drifting sanctuaries
		DensityFunction upperProfile = taperedIslandProfile(Math.min(TOP_Y - 40, p.islandCenterY() + 68), 18, f.ridges, 0.75);
		DensityFunction upperMask = sub(f.formation, constant(0.52));
		DensityFunction sanctuaries = add(
				mul(DensityFunctions.quarterNegative(mul(min(upperProfile, upperMask), constant(3.4))), constant(4.0)),
				f.terrain3d
		);

		return max(endIsles, sanctuaries);
	}

	// ---------------------------------------------------------------------
	// Newer world shapes (sinkholes, planetoids, cloud seas, glaciers,
	// megaflora, moons, built worlds and ringworlds)
	// ---------------------------------------------------------------------

	/** Floor of the built world's lowest storey; everything below it is solid. */
	static final int MEGA_BASE_Y = 0;
	/** Default storey height of the built world: a 2-block floor slab and 6 blocks of room. */
	static final int MEGA_STOREY = 8;
	private static final int MEGA_STOREYS = 10;
	static final int MEGA_TOP_Y = MEGA_BASE_Y + MEGA_STOREY * MEGA_STOREYS;
	/** Default room lattice of the built world: walls on every multiple of these along x and z. */
	static final int MEGA_ROOM_X = 24;
	static final int MEGA_ROOM_Z = 32;

	/**
	 * Per-dimension architectural scale of a {@link TerrainShape#MEGASTRUCTURE} world.
	 * Storey heights are multiples of 4 and room sizes multiples of 8 so every floor slab,
	 * wall plane, and room snap point lands cleanly on 4-block density-function cell corners.
	 */
	public record MegastructureLayout(
			int baseY,
			int storey,
			int storeys,
			int roomX,
			int roomZ,
			int pillarHalfStep
	) {
		public static final MegastructureLayout STANDARD = new MegastructureLayout(
				MEGA_BASE_Y, MEGA_STOREY, MEGA_STOREYS, MEGA_ROOM_X, MEGA_ROOM_Z, 4);

		public int topY() {
			return baseY + storey * storeys;
		}

		/** Exact Y of floor {@code index} (clamped within {@code 0 .. storeys - 1}). */
		public int storeyY(int index) {
			int clamped = Math.max(0, Math.min(storeys - 1, index));
			return baseY + clamped * storey;
		}

		/** Picks a deterministic floor & room scale from the dimension seed and biome theme. */
		public static MegastructureLayout forDimension(long seed, BiomeTheme theme) {
			Random r = new Random(seed ^ 0x4D4547415343414CL);
			String themeId = theme != null ? theme.id() : "";
			int roll = r.nextInt(100);
			if ("forgotten_concourse".equals(themeId)) {
				if (roll < 45) return new MegastructureLayout(0, 16, 7, 48, 56, 8);
				if (roll < 80) return new MegastructureLayout(0, 12, 8, 40, 48, 6);
				return new MegastructureLayout(0, 20, 6, 56, 64, 8);
			}
			if ("grand_hotel".equals(themeId)) {
				if (roll < 50) return new MegastructureLayout(0, 12, 9, 32, 40, 6);
				if (roll < 80) return new MegastructureLayout(0, 8, 11, 24, 32, 4);
				return new MegastructureLayout(0, 16, 7, 40, 48, 8);
			}
			if ("tiled_shallows".equals(themeId)) {
				if (roll < 45) return new MegastructureLayout(0, 12, 8, 32, 40, 6);
				if (roll < 75) return new MegastructureLayout(0, 16, 7, 48, 56, 8);
				return STANDARD;
			}
			if ("infinite_data_core".equals(themeId)) {
				if (roll < 50) return new MegastructureLayout(0, 12, 9, 40, 48, 6);
				if (roll < 80) return new MegastructureLayout(0, 16, 7, 48, 64, 8);
				return STANDARD;
			}
			if (roll < 35) return STANDARD;
			if (roll < 65) return new MegastructureLayout(0, 12, 8, 32, 40, 6);
			if (roll < 88) return new MegastructureLayout(0, 16, 7, 48, 56, 8);
			return new MegastructureLayout(0, 20, 6, 56, 64, 8);
		}
	}
	/** Ringworld rings repeat every this many blocks of radius; each ring is twice the half width across. */
	private static final double RING_PERIOD = 720.0;
	private static final double RING_HALF_WIDTH = 220.0;

	/** Y of the cloud deck in a CLOUD_SEA world. Shared by the density and the cloud material rule. */
	static int cloudY(TerrainParameters p) {
		return clamp(p.terrainBaseline() + 88, 136, 196);
	}

	/** Y of the main canopy in a MEGAFLORA world. Shared by the density and the canopy material rule. */
	static int canopyY(TerrainParameters p) {
		return clamp(p.surfaceY() + 64, 120, 230);
	}

	/** Everything solid above this Y in a GLACIAL world is ice. */
	static int iceLine(TerrainParameters p) {
		return p.terrainBaseline() + 20;
	}

	/** Position inside a repeating cell along one axis, centred: -period/2 .. +period/2. */
	private static DensityFunction cellOffset(DensityFunctions.Axis axis, int period) {
		return DensityFunctions.gradient(axis, DensityFunctions.TilingMode.REPEAT, 0, period, -period / 2.0, period / 2.0);
	}

	/** Distance along one axis to the nearest multiple of {@code 2 * half}. */
	private static DensityFunction lineDistance(DensityFunctions.Axis axis, int half) {
		return DensityFunctions.gradient(axis, DensityFunctions.TilingMode.MIRRORED_REPEAT, 0, half, 0.0, half);
	}

	/**
	 * A thin plane at distance 0 from a lattice line: +0.3 on the line, -1 from 4 blocks away. Sampled
	 * on 4-block cells and interpolated, that gives a crisp slab about 2 blocks thick.
	 */
	private static DensityFunction thinPlane(DensityFunction distance) {
		return DensityFunctions.clamp(sub(constant(0.3), scale(distance, 0.325)), -1.0, 1.0);
	}

	/** Whole-block offset back to the start of the repeating cell along one axis: {@code -(c mod period)}. */
	private static DensityFunction toCellStart(DensityFunctions.Axis axis, int period) {
		return DensityFunctions.gradient(axis, DensityFunctions.TilingMode.REPEAT, 0, period, 0.0, -period);
	}

	/** Whole-block offset to the nearest multiple of {@code period} along one axis (halfway rounds up). */
	private static DensityFunction toNearestLine(DensityFunctions.Axis axis, int period) {
		int half = period / 2;
		return DensityFunctions.gradient(axis, DensityFunctions.TilingMode.REPEAT, -half, half, half, -half);
	}

	/** 1 where {@code value} is above {@code threshold}, 0 below, with a sharp edge between. */
	private static DensityFunction above(DensityFunction value, double threshold) {
		return DensityFunctions.clamp(scale(sub(value, constant(threshold)), 40.0), 0.0, 1.0);
	}

	/** Horizontal distance to the (jittered) centre of the lattice cell this column falls in. */
	private static DensityFunction cellDistance2d(int period, DimensionFields f, double jitter) {
		DensityFunction dx = add(cellOffset(DensityFunctions.Axis.X, period), scale(f.cellJitterX, jitter));
		DensityFunction dz = add(cellOffset(DensityFunctions.Axis.Z, period), scale(f.cellJitterZ, jitter));
		return DensityFunctions.sqrt(add(DensityFunctions.square(dx), DensityFunctions.square(dz)));
	}

	/**
	 * Huge round shafts (one per 192-block cell, missing from some) dropping from an ordinary surface
	 * into a vast cavern layer that the fluid line half floods.
	 */
	private static DensityFunction sinkholeDensity(Set<TerrainTrait> traits, TerrainParameters p, DimensionFields f) {
		DensityFunction ground = surfaceDensity(traits, p.terrain(), f);
		int cavernFloor = Math.max(MIN_Y + 10, p.seaLevel() - 18);
		int cavernRoof = p.seaLevel() + 34;

		DensityFunction distance = cellDistance2d(192, f, 1.0);
		DensityFunction radius = add(constant(21.0), scale(f.formation, 9.0));
		DensityFunction present = DensityFunctions.clamp(scale(add(f.detail2d, constant(0.35)), 4.0), 0.0, 1.0);
		DensityFunction inside = DensityFunctions.clamp(scale(sub(radius, distance), 0.25), 0.0, 1.0);
		DensityFunction shaftZone = yGradient(cavernFloor + 4, cavernFloor + 12, 0.0, 1.0);
		// Subtracted hard: deep underground the surface density is large, so a soft cut would not open
		DensityFunction shafted = sub(ground, scale(mul(mul(inside, present), shaftZone), 40.0));

		DensityFunction band = DensityFunctions.clamp(insideVerticalRange(cavernFloor, cavernRoof, 10), 0.0, 1.0);
		DensityFunction open = DensityFunctions.clamp(scale(add(f.cheeseCave, constant(0.55)), 2.5), 0.0, 1.0);
		DensityFunction carved = sub(shafted, scale(mul(band, open), 40.0));
		DensityFunction pillars = min(scale(sub(f.pillarNoise, constant(0.60)), 6.0), scale(band, 4.0));
		return max(carved, pillars);
	}

	/** Round little worlds on a jittered 3D lattice, sized (or missing) by a slow 3D field. */
	private static DensityFunction planetoidDensity(Set<TerrainTrait> traits, TerrainParameters p, DimensionFields f) {
		DensityFunction dx = add(cellOffset(DensityFunctions.Axis.X, 112), scale(f.cellJitterX, 1.2));
		DensityFunction dy = add(cellOffset(DensityFunctions.Axis.Y, 96), scale(f.cellJitterZ, 0.6));
		DensityFunction dz = add(cellOffset(DensityFunctions.Axis.Z, 112), scale(f.cellJitterX, -0.8));
		DensityFunction distance = DensityFunctions.sqrt(add(
				DensityFunctions.square(dx),
				add(DensityFunctions.square(dy), DensityFunctions.square(dz))
		));
		// 1..29 blocks: the small end are pebble asteroids, low-field regions are empty space
		DensityFunction radius = add(constant(15.0), scale(f.planetSize, 14.0));
		return add(scale(sub(radius, distance), 0.09), scale(f.terrain3d, 0.12));
	}

	/** Lowlands far below, a walkable cloud deck with holes, and peaks breaking through it. */
	private static DensityFunction cloudSeaDensity(Set<TerrainTrait> traits, TerrainParameters p, DimensionFields f) {
		TerrainParameters tp = p.terrain();
		DensityFunction ground = surfaceDensity(traits, tp, f);
		int cy = cloudY(p);

		DensityFunction deck = scale(verticalBand(cy, 4), 2.5);
		DensityFunction holes = DensityFunctions.clamp(scale(sub(constant(-0.42), f.detail2d), 6.0), 0.0, 1.0);
		DensityFunction clouds = sub(add(deck, scale(f.terrain3d, 0.15)), scale(holes, 4.0));

		// Peak tops rise from below the deck (weak peaks) to ~130 blocks above it (the strongest)
		DensityFunction strength = DensityFunctions.clamp(sub(f.peakNoise, constant(0.18)), 0.0, 1.0);
		DensityFunction y = DensityFunctions.reference(vanillaId("y"));
		DensityFunction peaks = add(
				add(scale(strength, 220.0 / 30.0), scale(sub(constant(cy - 40.0), y), 1.0 / 30.0)),
				scale(f.terrain3d, 0.25)
		);
		peaks = min(peaks, sub(scale(strength, 40.0), constant(0.5)));
		return max(ground, max(clouds, peaks));
	}

	/** An ordinary surface buried inland under a rolling ice sheet, split by deep crevasses. */
	private static DensityFunction glacialDensity(Set<TerrainTrait> traits, TerrainParameters p, DimensionFields f) {
		DensityFunction ground = surfaceDensity(traits, p.terrain(), f);
		int ice = iceLine(p);
		int sheetTop = ice + 26;

		DensityFunction sheet = add(yGradient(sheetTop - 10, sheetTop + 10, 1.0, -1.0), scale(f.detail2d, 0.35));
		DensityFunction inland = DensityFunctions.clamp(scale(add(f.continents, constant(0.15)), 3.0), 0.0, 1.0);
		DensityFunction sheetDensity = sub(mul(add(sheet, constant(1.0)), inland), constant(1.0));
		DensityFunction buried = max(ground, sheetDensity);

		DensityFunction crevasses = max(valleyMask(f.rift, 0.03), valleyMask(f.bridgeLines, 0.022));
		DensityFunction aboveIce = yGradient(ice - 6, ice + 4, 0.0, 1.0);
		return sub(buried, scale(mul(crevasses, aboveIce), 40.0));
	}

	/** Colossal stalks rising from the ground into a walkable canopy, the tallest into a second one. */
	private static DensityFunction megafloraDensity(Set<TerrainTrait> traits, TerrainParameters p, DimensionFields f) {
		DensityFunction ground = surfaceDensity(traits, p.terrain(), f);
		int canopy = canopyY(p);
		int upper = canopy + 30;

		DensityFunction stalks = min(
				scale(sub(f.stalkNoise, constant(0.52)), 14.0),
				scale(yGradient(canopy + 1, canopy + 5, 1.0, -1.0), 4.0)
		);
		DensityFunction tallStalks = min(
				scale(sub(f.stalkNoise, constant(0.62)), 14.0),
				scale(yGradient(upper + 1, upper + 5, 1.0, -1.0), 4.0)
		);
		DensityFunction caps = min(scale(sub(f.stalkNoise, constant(0.22)), 6.0), scale(verticalBand(canopy, 3), 3.0));
		DensityFunction upperCaps = min(scale(sub(f.stalkNoise, constant(0.45)), 6.0), scale(verticalBand(upper, 2), 3.0));
		return max(ground, max(max(stalks, tallStalks), max(caps, upperCaps)));
	}

	// ---------------------------------------------------------------------
	// The built world (MEGASTRUCTURE): per-room zones, ramps and the lattice itself
	// ---------------------------------------------------------------------

	/** Temperature x vegetation box one zone biome occupies in a dimension's biome source. */
	record ClimateBox(float minTemperature, float maxTemperature, float minVegetation, float maxVegetation) {}

	/**
	 * The built world's per-room fields: the climate its zone biomes are chosen by, constant across
	 * each room (and each storey when zones change per storey), and which rooms are ramps (1) or not
	 * (0), the same on every storey.
	 */
	record MegastructureZones(DensityFunction temperature, DensityFunction vegetation, DensityFunction rampRooms) {}

	/** Share of built worlds whose zones change from storey to storey rather than running through all of them. */
	private static final float STOREY_ZONE_CHANCE = 0.6f;
	/** How far each storey moves its climate sample, in blocks: more than a zone is wide, so storeys differ. */
	private static final double STOREY_ZONE_SHIFT_X = 1543.0;
	private static final double STOREY_ZONE_SHIFT_Z = 1129.0;
	/** Ramp cores: one ramp room in every this many rooms along each axis, in every zone. */
	private static final int RAMP_CORE_SPACING = 3;
	/** Erosion above this picks the Parking Level rooms that are ramps (about two in five). */
	private static final double PARKING_RAMP_THRESHOLD = 0.15;

	private static MegastructureZones megastructureZones(
			RuntimeResourcePack rrp,
			String dimensionPath,
			DimensionFields f,
			MegastructureLayout layout,
			List<ClimateBox> rampZones,
			boolean zonesPerStorey
	) {
		DensityFunction temperature = DensityFunctions.reference(registerDensityFunction(
				rrp, dimensionPath, "zone_temperature", perRoom(f.temperature, layout, zonesPerStorey)));
		DensityFunction vegetation = DensityFunctions.reference(registerDensityFunction(
				rrp, dimensionPath, "zone_vegetation", perRoom(f.vegetation, layout, zonesPerStorey)));

		DensityFunction rampRooms = rampCores(layout);
		// Parking decks get ramps of their own. Only when zones run through every storey: a ramp room is
		// a ramp on all storeys, so it can only follow a zone that does too.
		if (!zonesPerStorey && !rampZones.isEmpty()) {
			DensityFunction parking = zero();
			for (ClimateBox box : rampZones) {
				parking = max(parking, mul(
						within(temperature, box.minTemperature(), box.maxTemperature()),
						within(vegetation, box.minVegetation(), box.maxVegetation())));
			}
			DensityFunction someRooms = step(perRoom(f.erosion, layout, false), PARKING_RAMP_THRESHOLD);
			rampRooms = max(rampRooms, mul(parking, someRooms));
		}
		rampRooms = DensityFunctions.reference(registerDensityFunction(
				rrp, dimensionPath, "ramp_rooms", DensityFunctions.cache(rampRooms)));
		return new MegastructureZones(temperature, vegetation, rampRooms);
	}

	/**
	 * {@code field} read at the corner of the room each position is in, so the result is constant across
	 * the room. With {@code perStorey}, each storey also reads a different, distant part of the field.
	 * Room sizes and storey heights are multiples of 4, so the room edges fall on biome cell edges.
	 */
	private static DensityFunction perRoom(DensityFunction field, MegastructureLayout layout, boolean perStorey) {
		DensityFunction dx = toCellStart(DensityFunctions.Axis.X, layout.roomX());
		DensityFunction dz = toCellStart(DensityFunctions.Axis.Z, layout.roomZ());
		if (perStorey) {
			DensityFunction storeyFloorY = add(DensityFunctions.reference(vanillaId("y")),
					toCellStart(DensityFunctions.Axis.Y, layout.storey()));
			DensityFunction storeyIndex = scale(storeyFloorY, 1.0 / layout.storey());
			dx = add(dx, scale(storeyIndex, STOREY_ZONE_SHIFT_X));
			dz = add(dz, scale(storeyIndex, STOREY_ZONE_SHIFT_Z));
		}
		return DensityFunctions.domainWarp(field, dx, zero(), dz);
	}

	/**
	 * Ramp cores, a fixed lattice of ramp rooms through every storey and zone, so the whole building
	 * is always connected: the first room of every {@value #RAMP_CORE_SPACING} along x and the second
	 * along z, so no two cores share a wall.
	 */
	private static DensityFunction rampCores(MegastructureLayout layout) {
		int roomX = layout.roomX();
		int roomZ = layout.roomZ();
		int spanX = roomX * RAMP_CORE_SPACING;
		int spanZ = roomZ * RAMP_CORE_SPACING;
		DensityFunction cx = DensityFunctions.gradient(DensityFunctions.Axis.X, DensityFunctions.TilingMode.REPEAT, 0, spanX, 0.0, spanX);
		DensityFunction cz = DensityFunctions.gradient(DensityFunctions.Axis.Z, DensityFunctions.TilingMode.REPEAT, 0, spanZ, 0.0, spanZ);
		DensityFunction firstAlongX = sub(constant(1.0), step(cx, roomX - 2.0));
		DensityFunction secondAlongZ = mul(step(cz, roomZ - 2.0), sub(constant(1.0), step(cz, 2.0 * roomZ - 2.0)));
		return mul(firstAlongX, secondAlongZ);
	}

	/** 1 above {@code threshold}, 0 below: a hard step, for values that are constant across a room. */
	private static DensityFunction step(DensityFunction value, double threshold) {
		return DensityFunctions.clamp(scale(sub(value, constant(threshold)), 10_000.0), 0.0, 1.0);
	}

	/** 1 where {@code value} lies in {@code [min, max)}, 0 elsewhere. */
	private static DensityFunction within(DensityFunction value, double min, double max) {
		return mul(step(value, min), sub(constant(1.0), step(value, max)));
	}

	/**
	 * Terrain height for a built world: from the bottom of the world to a little above its top storey,
	 * rounded up to a multiple of 16. Nothing above that is generated, so the roof (and the bedrock
	 * that seals it, which follows the terrain top) sits there instead of at the world's ceiling.
	 */
	private static int megastructureNoiseHeight(MegastructureLayout layout) {
		int top = layout.topY() + 16;
		int height = ((top - MIN_Y + 15) / 16) * 16;
		return Math.min(HEIGHT, Math.max(16, height));
	}

	/**
	 * A lattice of storeys, rooms and halls: floor slabs every storey, walls on the room lattice,
	 * wall-less halls held up by pillar grids, atria through every storey and ramp rooms linking
	 * floors. Solid below the first storey and above the last.
	 *
	 * <p>Each wall segment and each room of each storey reads {@code roomChoice} at one snapped point
	 * (domain warp by whole blocks back to the segment's lattice line or the room's corner), so the
	 * value is constant across it. Segments are then a wall with a doorway, a wall without one, or no
	 * wall; rooms may be split down their middle by a partition with passages at both ends. The snap
	 * points sit on 4-block cell corners, so the interpolated walls stay crisp.</p>
	 *
	 * <p>Whether a room is an open hall, an atrium or a ramp is decided the same way, per room, so each
	 * is all or nothing and changes exactly at a wall. A lattice point on a wall line belongs to the
	 * room on its positive side, which is the room that decides that wall.</p>
	 */
	private static DensityFunction megastructureDensity(DimensionFields f, MegastructureLayout layout, MegastructureZones zones) {
		int storey = layout.storey();
		int roomX = layout.roomX();
		int roomZ = layout.roomZ();
		int baseY = layout.baseY();
		int topY = layout.topY();
		int pillarHalf = layout.pillarHalfStep();

		DensityFunction gx = lineDistance(DensityFunctions.Axis.X, roomX / 2);
		DensityFunction gz = lineDistance(DensityFunctions.Axis.Z, roomZ / 2);
		DensityFunction gy = lineDistance(DensityFunctions.Axis.Y, storey / 2);

		DensityFunction rampHere = zones.rampRooms();
		DensityFunction rampWest = DensityFunctions.domainWarp(rampHere, constant(-roomX), zero(), zero());
		DensityFunction rampNorth = DensityFunctions.domainWarp(rampHere, zero(), zero(), constant(-roomZ));
		DensityFunction notRamp = sub(constant(1.0), rampHere);
		DensityFunction wallsHere = step(perRoom(f.formation, layout, false), -0.08);
		DensityFunction atrium = mul(step(negate(perRoom(f.continents, layout, false)), 0.45), notRamp);

		// A floor plane is a cell corner shared by the storeys above and below it. Walls there are the
		// union of both storeys' walls; otherwise a wall present on one storey and missing on the next
		// would be blended away over the top half of its room.
		DensityFunction storeyStart = toCellStart(DensityFunctions.Axis.Y, storey);
		DensityFunction storeyStartBelow = DensityFunctions.gradient(
				DensityFunctions.Axis.Y, DensityFunctions.TilingMode.REPEAT, 1, 1 + storey, -1.0, -1.0 - storey);
		DensityFunction walls = sub(
				max(megastructureWalls(gx, gz, f, storeyStart, roomX, roomZ, rampHere, rampWest),
						megastructureWalls(gx, gz, f, storeyStartBelow, roomX, roomZ, rampHere, rampWest)),
				scale(sub(constant(1.0), wallsHere), 2.5));
		// A ramp room keeps solid walls along its sides (even in an open hall), so the slope never opens
		// sideways onto a floor at another height
		walls = max(walls, sub(thinPlane(gz), scale(sub(constant(1.0), max(rampHere, rampNorth)), 2.5)));
		DensityFunction pillars = sub(
				min(thinPlane(lineDistance(DensityFunctions.Axis.X, pillarHalf)),
						thinPlane(lineDistance(DensityFunctions.Axis.Z, pillarHalf))),
				scale(wallsHere, 2.5)
		);

		DensityFunction floor = thinPlane(gy);
		// Ramp rooms: the floor is sampled with y shifted by the position across the room, so every
		// storey's floor slopes down one full storey from the room's west wall to its east wall and meets
		// the flat floors of the neighbouring rooms at both, where the doorways are
		DensityFunction rampShift = DensityFunctions.gradient(DensityFunctions.Axis.X, DensityFunctions.TilingMode.REPEAT, 0, roomX, 0.0, storey);
		DensityFunction ramp = DensityFunctions.domainWarp(floor, zero(), rampShift, zero());
		floor = DensityFunctions.lerp(rampHere, floor, ramp);
		floor = sub(floor, scale(atrium, 2.5));

		DensityFunction structure = max(floor, max(walls, pillars));
		// Centred on the first and last floor planes so the ground meets them with no seam of air
		DensityFunction below = yGradient(baseY - 2, baseY + 2, 1.0, -1.0);
		DensityFunction aboveTop = yGradient(topY - 2, topY + 2, -1.0, 1.0);
		return max(structure, max(below, aboveTop));
	}

	/**
	 * Every wall of one storey, which {@code storeyOffset} picks by moving y back to that storey's
	 * floor: the x and z lattice walls and the partitions that split some rooms. A ramp room always
	 * has a doorway in the walls at both ends of its slope and is never split.
	 */
	private static DensityFunction megastructureWalls(
			DensityFunction gx,
			DensityFunction gz,
			DimensionFields f,
			DensityFunction storeyOffset,
			int roomX,
			int roomZ,
			DensityFunction rampHere,
			DensityFunction rampWest
	) {
		int halfX = roomX / 2;
		int halfZ = roomZ / 2;
		double doorMarginZ = Math.min(8.0, Math.max(5.0, roomZ * 0.16));
		double doorMarginX = Math.min(8.0, Math.max(5.0, roomX * 0.16));
		DensityFunction roomStartX = toCellStart(DensityFunctions.Axis.X, roomX);
		DensityFunction roomStartZ = toCellStart(DensityFunctions.Axis.Z, roomZ);
		// Three different sample points per room, so the two wall families and the room itself don't agree
		DensityFunction edgeX = DensityFunctions.domainWarp(f.roomChoice,
				toNearestLine(DensityFunctions.Axis.X, roomX), storeyOffset, roomStartZ);
		DensityFunction edgeZ = DensityFunctions.domainWarp(f.roomChoice,
				add(roomStartX, constant(11.0)), storeyOffset, toNearestLine(DensityFunctions.Axis.Z, roomZ));
		DensityFunction room = DensityFunctions.domainWarp(f.roomChoice,
				add(roomStartX, constant(5.0)), storeyOffset, add(roomStartZ, constant(19.0)));

		DensityFunction doorX = DensityFunctions.clamp(scale(sub(gz, constant(halfZ - doorMarginZ)), 0.5), 0.0, 1.0);
		DensityFunction doorZ = DensityFunctions.clamp(scale(sub(gx, constant(halfX - doorMarginX)), 0.5), 0.0, 1.0);
		DensityFunction wallX = segmentWall(thinPlane(gx), doorX, edgeX);
		// The walls at either end of a ramp room's slope (x lattice lines) always have their doorway
		wallX = sub(wallX, scale(mul(doorX, max(rampHere, rampWest)), 2.5));
		DensityFunction wallZ = segmentWall(thinPlane(gz), doorZ, edgeZ);

		// Partitions down a room's middle, open for a few blocks at each end; never across a ramp
		DensityFunction splitX = sub(sub(sub(thinPlane(sub(constant(halfX), gx)),
						scale(DensityFunctions.clamp(scale(sub(constant(doorMarginZ), gz), 0.5), 0.0, 1.0), 2.5)),
				scale(sub(constant(1.0), above(room, 0.30)), 2.5)), scale(rampHere, 2.5));
		DensityFunction splitZ = sub(sub(sub(thinPlane(sub(constant(halfZ), gz)),
						scale(DensityFunctions.clamp(scale(sub(constant(doorMarginX), gx), 0.5), 0.0, 1.0), 2.5)),
				scale(sub(constant(1.0), above(negate(room), 0.30)), 2.5)), scale(rampHere, 2.5));
		return max(max(wallX, wallZ), max(splitX, splitZ));
	}

	/**
	 * One family of wall segments from its plane, doorway mask and snapped choice value: a solid wall
	 * where the value is high (about a fifth of segments), no wall where it is low (about a fifth),
	 * and a wall with a doorway in its middle otherwise.
	 */
	private static DensityFunction segmentWall(DensityFunction plane, DensityFunction door, DensityFunction choice) {
		DensityFunction doorway = mul(door, sub(constant(1.0), above(choice, 0.22)));
		return sub(sub(plane, scale(doorway, 2.5)), scale(above(negate(choice), 0.22), 2.5));
	}

	/**
	 * Concentric rings of land around a central disc: ordinary terrain cut to each ring, a flat
	 * underside, tall rim walls along both edges, and straight spokes along the x and z axes.
	 */
	private static DensityFunction ringworldDensity(Set<TerrainTrait> traits, TerrainParameters p, DimensionFields f) {
		TerrainParameters tp = p.terrain();
		DensityFunction ground = surfaceDensity(traits, tp, f);

		DensityFunction radial = DensityFunctions.slice(
				DensityFunctions.Axis.Y, 0,
				DensityFunctions.distanceToPoint(0, 0, 0, DensityFunctions.DistanceMetric.EUCLIDEAN)
		);
		DensityFunction rem = sub(radial, DensityFunctions.floor(radial, constant(RING_PERIOD)));
		DensityFunction toCentre = min(rem, sub(constant(RING_PERIOD), rem));
		DensityFunction edge = sub(constant(RING_HALF_WIDTH), toCentre);

		int bottom = tp.seaLevel() - 56;
		DensityFunction underside = add(yGradient(bottom - 12, bottom + 12, -1.0, 1.0), scale(edge, 0.02));
		DensityFunction body = min(ground, min(DensityFunctions.clamp(scale(edge, 0.08), -1.0, 1.0), underside));

		int wallTop = tp.surfaceY() + 70;
		DensityFunction wallBand = min(sub(toCentre, constant(RING_HALF_WIDTH - 10.0)), edge);
		DensityFunction walls = min(
				DensityFunctions.clamp(scale(wallBand, 0.4), -1.0, 1.0),
				min(yGradient(wallTop - 4, wallTop + 4, 1.0, -1.0), yGradient(bottom - 8, bottom + 8, -1.0, 1.0))
		);

		DensityFunction absX = abs(DensityFunctions.gradient(DensityFunctions.Axis.X, -30_000_000, 30_000_000, -30_000_000.0, 30_000_000.0));
		DensityFunction absZ = abs(DensityFunctions.gradient(DensityFunctions.Axis.Z, -30_000_000, 30_000_000, -30_000_000.0, 30_000_000.0));
		DensityFunction spoke = max(sub(constant(7.0), absX), sub(constant(7.0), absZ));
		DensityFunction spokes = min(DensityFunctions.clamp(scale(spoke, 0.3), -1.0, 1.0), verticalBand(tp.seaLevel() + 6, 3));
		return max(body, max(walls, spokes));
	}

	/** Crater bowls with raised rims, at two scales, as a heightfield offset in depth units. */
	private static DensityFunction lunarCraterOffset(DimensionFields f) {
		DensityFunction large = craterField(cellDistance2d(160, f, 1.0), add(constant(30.0), scale(f.formation, 14.0)), 0.18f);
		DensityFunction small = craterField(cellDistance2d(56, f, 0.4), add(constant(9.0), scale(f.detail2d, 4.0)), 0.07f);
		return add(large, small);
	}

	private static DensityFunction craterField(DensityFunction distance, DensityFunction radius, float depth) {
		DensityFunction t = DensityFunctions.div(distance, radius);
		return DensityFunctions.spline(CubicSpline.multipoint(t, List.of(
				CubicSpline.point(0.0f, -depth, 0.0f),
				CubicSpline.point(0.7f, -depth * 0.6f, depth * 1.5f),
				CubicSpline.point(1.0f, depth * 0.35f, 0.0f),
				CubicSpline.point(1.35f, 0.0f, -depth * 0.3f),
				CubicSpline.point(3.0f, 0.0f, 0.0f)
		)));
	}

	// ---------------------------------------------------------------------
	// Authentic Overworld-calibrated Cubic Splines
	// ---------------------------------------------------------------------

	/** Continentalness -> height offset (in vanilla depth units where 1.0 = 128 blocks, 0.0 = seaLevel). */
	private static CubicSpline continentOffsetSpline(
			DensityFunction continents,
			Set<TerrainTrait> traits,
			TerrainParameters p
	) {
		if (traits.contains(TerrainTrait.OCEANIC)) {
			return CubicSpline.multipoint(continents, List.of(
					CubicSpline.point(-1.0f, -0.44f, 0.05f),
					CubicSpline.point(-0.30f, -0.30f, 0.25f),
					CubicSpline.point(0.15f, -0.10f, 0.55f),
					CubicSpline.point(0.45f, 0.08f, 0.45f),
					CubicSpline.point(0.90f, 0.28f, 0.25f)
			));
		}
		if (traits.contains(TerrainTrait.ARCHIPELAGIC)) {
			return CubicSpline.multipoint(continents, List.of(
					CubicSpline.point(-1.0f, -0.42f, 0.05f),
					CubicSpline.point(-0.38f, -0.22f, 0.40f),
					CubicSpline.point(-0.12f, 0.01f, 0.85f),
					CubicSpline.point(0.22f, 0.14f, 0.30f),
					CubicSpline.point(0.80f, 0.34f, 0.25f)
			));
		}
		return CubicSpline.multipoint(continents, List.of(
				CubicSpline.point(-1.0f, -0.42f, 0.05f),
				CubicSpline.point(-0.45f, -0.24f, 0.40f),
				CubicSpline.point(-0.16f, -0.02f, 0.80f),
				CubicSpline.point(-0.04f, 0.05f, 0.25f),
				CubicSpline.point(0.35f, 0.16f, 0.35f),
				CubicSpline.point(0.90f, 0.42f, 0.35f)
		));
	}

	/** Erosion -> vertical height multiplier for peaks & hills (high in mountain ranges, gentle in plains). */
	private static CubicSpline erosionHeightSpline(
			DensityFunction erosion,
			Set<TerrainTrait> traits,
			TerrainParameters p
	) {
		float scale = (float) clamp(p.reliefAmplitude() * 0.62, 0.20, 1.15);
		if (traits.contains(TerrainTrait.FLAT)) {
			return CubicSpline.multipoint(erosion, List.of(
					CubicSpline.point(-1.0f, scale * 0.45f, -0.05f),
					CubicSpline.point(0.0f, scale * 0.22f, -0.05f),
					CubicSpline.point(1.0f, scale * 0.10f, 0.0f)
			));
		}
		if (traits.contains(TerrainTrait.MOUNTAINOUS) || traits.contains(TerrainTrait.HIGHLAND)) {
			return CubicSpline.multipoint(erosion, List.of(
					CubicSpline.point(-1.0f, scale * 1.35f, -0.25f),
					CubicSpline.point(-0.35f, scale * 0.95f, -0.60f),
					CubicSpline.point(0.15f, scale * 0.32f, -0.35f),
					CubicSpline.point(0.75f, scale * 0.12f, -0.08f)
			));
		}
		return CubicSpline.multipoint(erosion, List.of(
				CubicSpline.point(-1.0f, scale * 1.12f, -0.20f),
				CubicSpline.point(-0.25f, scale * 0.68f, -0.55f),
				CubicSpline.point(0.20f, scale * 0.22f, -0.22f),
				CubicSpline.point(0.80f, scale * 0.09f, -0.05f)
		));
	}

	/** Folded Peaks & Valleys -> height offset (flat walkable valleys, steep mesas or soaring alpine peaks). */
	private static CubicSpline peaksValleysOffsetSpline(DensityFunction pv, Set<TerrainTrait> traits) {
		if (traits.contains(TerrainTrait.PLATEAUED)) {
			return CubicSpline.multipoint(pv, List.of(
					CubicSpline.point(-1.0f, -0.10f, 0.08f),
					CubicSpline.point(-0.20f, -0.02f, 0.15f),
					CubicSpline.point(0.06f, 0.34f, 2.20f),
					CubicSpline.point(0.24f, 0.40f, 0.04f),
					CubicSpline.point(1.0f, 0.44f, 0.02f)
			));
		}
		if (traits.contains(TerrainTrait.CLIFFED)) {
			return CubicSpline.multipoint(pv, List.of(
					CubicSpline.point(-1.0f, -0.12f, 0.08f),
					CubicSpline.point(-0.12f, -0.02f, 0.20f),
					CubicSpline.point(0.10f, 0.34f, 2.00f),
					CubicSpline.point(0.60f, 0.56f, 0.45f),
					CubicSpline.point(1.0f, 0.78f, 0.60f)
			));
		}
		return CubicSpline.multipoint(pv, List.of(
				CubicSpline.point(-1.0f, -0.10f, 0.12f),
				CubicSpline.point(-0.30f, -0.01f, 0.15f),
				CubicSpline.point(0.15f, 0.10f, 0.35f),
				CubicSpline.point(0.60f, 0.40f, 0.75f),
				CubicSpline.point(1.0f, 0.74f, 0.85f)
		));
	}

	/**
	 * Vanilla Overworld's secret sauce: {@code factor} controls how crisply the surface hugs
	 * the heightfield vs how dramatically {@code oldBlendedNoise} carves overhangs & cliffs!
	 * High factor (4.8-6.3) = crisp walkable plains/beaches; low factor (1.0-2.2) = dramatic cliffs!
	 */
	private static CubicSpline surfaceFactorSpline(DensityFunction erosion, Set<TerrainTrait> traits) {
		if (traits.contains(TerrainTrait.OVERHANGING)) {
			return CubicSpline.multipoint(erosion, List.of(
					CubicSpline.point(-1.0f, 0.85f, 0.5f),
					CubicSpline.point(-0.30f, 1.35f, 1.4f),
					CubicSpline.point(0.20f, 3.20f, 2.2f),
					CubicSpline.point(0.85f, 5.20f, 0.8f)
			));
		}
		if (traits.contains(TerrainTrait.SMOOTH) || traits.contains(TerrainTrait.FLAT)) {
			return CubicSpline.multipoint(erosion, List.of(
					CubicSpline.point(-1.0f, 3.20f, 1.0f),
					CubicSpline.point(0.0f, 5.20f, 1.2f),
					CubicSpline.point(1.0f, 6.40f, 0.4f)
			));
		}
		return CubicSpline.multipoint(erosion, List.of(
				CubicSpline.point(-1.0f, 1.25f, 0.8f),
				CubicSpline.point(-0.35f, 2.10f, 1.8f),
				CubicSpline.point(0.10f, 4.10f, 2.4f),
				CubicSpline.point(0.55f, 5.60f, 1.0f),
				CubicSpline.point(1.0f, 6.30f, 0.3f)
		));
	}

	/**
	 * Tapered conical underside + gently rolling walkable upper surface for floating islands & decks.
	 */
	private static DensityFunction taperedIslandProfile(
			int centerY,
			int halfHeight,
			DensityFunction topReliefField,
			double reliefScale
	) {
		int bottomY = Math.max(MIN_Y + 4, centerY - halfHeight);
		int shoulderY = centerY + Math.max(3, halfHeight / 4);
		int topY = Math.min(TOP_Y - 8, centerY + halfHeight);

		DensityFunction yCurve = DensityFunctions.spline(CubicSpline.multipoint(
				DensityFunctions.reference(vanillaId("y")),
				List.of(
						CubicSpline.point(bottomY - 10, -1.35f, 0.01f),
						CubicSpline.point(bottomY, -0.78f, 0.045f),
						CubicSpline.point(centerY - halfHeight / 3, 0.14f, 0.032f),
						CubicSpline.point(shoulderY, 0.62f, 0.004f),
						CubicSpline.point(topY, -0.78f, -0.048f),
						CubicSpline.point(topY + 14, -1.45f, -0.02f)
				)
		));
		DensityFunction topMask = yGradient(centerY - 4, shoulderY + 6, 0.10, 1.0);
		return add(yCurve, mul(mul(topReliefField, topMask), constant(0.30 * reliefScale)));
	}

	// ---------------------------------------------------------------------
	// Sculptural modifiers for non-SURFACE topologies
	// ---------------------------------------------------------------------

	private static DensityFunction applyNonSurfaceTraits(
			DensityFunction density,
			TerrainShape shape,
			Set<TerrainTrait> traits,
			TerrainParameters p,
			DimensionFields f
	) {
		DensityFunction result = density;
		if (traits.contains(TerrainTrait.TERRACED) && supportsDensityTerraces(shape)) {
			// Rising sawtooth that drops back at every 8-block step boundary. Its in-step rise (0.06/block)
			// is gentler than these shapes' sky-side density falloff, so density still never increases
			// with height: upper surfaces flatten into shelves instead of splitting into stacked floating
			// sheets (the old falling sawtooth jumped UP by 1.44 at each boundary and did exactly that).
			DensityFunction y = DensityFunctions.reference(vanillaId("y"));
			DensityFunction rem = sub(y, DensityFunctions.floor(y, constant(8.0)));
			result = add(result, mul(sub(rem, constant(4.0)), constant(0.06)));
		}
		if (traits.contains(TerrainTrait.RIFTED)) {
			// Vertical fault chasms along the 2D rift field
			result = sub(result, scale(valleyMask(f.rift, 0.095), 3.6));
		}
		if (traits.contains(TerrainTrait.BRIDGED)) {
			DensityFunction bridgeBand = verticalBand(p.islandCenterY() + 6, 8);
			DensityFunction bridgeRib = sub(constant(0.13), abs(f.bridgeLines));
			result = max(result, mul(min(bridgeBand, scale(bridgeRib, 4.0)), constant(2.8)));
		}
		if (traits.contains(TerrainTrait.PERFORATED) && !isNaturallyHollow(shape)) {
			DensityFunction archSq = add(DensityFunctions.square(f.spaghettiA), DensityFunctions.square(f.spaghettiB));
			DensityFunction archCut = mul(DensityFunctions.clamp(sub(constant(0.065), archSq), 0.0, 0.065), constant(42.0));
			result = sub(result, archCut);
		}
		if (traits.contains(TerrainTrait.JAGGED)) {
			result = add(result, mul(DensityFunctions.halfNegative(f.jagged), constant(0.55)));
		}
		if (traits.contains(TerrainTrait.WARPED) && shape != TerrainShape.FRAGMENTED) {
			result = DensityFunctions.domainWarp(result, f.warpOffsetX, f.warpOffsetY, f.warpOffsetZ);
		}
		return result;
	}

	/**
	 * Exact vanilla Overworld cave gating via {@code rangeChoice(sloped_cheese, -1e6, 1.5625, ...)}:
	 * above and near the surface, ONLY clean occasional cave entrances can break through (zero
	 * Swiss-cheese surface shredding!); deep underground ({@code sloped_cheese >= 1.5625}), full
	 * spacious cheese chambers, winding spaghetti tunnels, and support pillars open up!
	 */
	private static DensityFunction applySubterraneanCaves(
			DensityFunction slopedCheese,
			TerrainShape shape,
			Set<TerrainTrait> traits,
			TerrainParameters p,
			DimensionFields f
	) {
		if (shape == TerrainShape.MIRROR) {
			// The Overworld's final density already has its own caves; see registerNoiseSettings.
			return slopedCheese;
		}
		if (!isSurfaceLike(shape) && shape != TerrainShape.DUAL_SURFACE) {
			return slopedCheese;
		}
		p = p.terrain();
		// Clean surface cave entrances (rare organic openings into hillsides, never shredding flat plains)
		DensityFunction tunnelSq = add(DensityFunctions.square(f.spaghettiA), DensityFunctions.square(f.spaghettiB));
		DensityFunction entranceSpaghetti = mul(sub(tunnelSq, constant(0.022)), constant(10.0));
		DensityFunction entranceGate = add(
				add(f.caveEntrance, constant(0.42)),
				yGradient(p.seaLevel() + 18, p.seaLevel() + 58, 0.0, 0.65)
		);
		DensityFunction surfaceWithEntrances = min(slopedCheese, mul(constant(5.0), max(entranceGate, entranceSpaghetti)));

		// Deep underground caverns (only evaluated where slopedCheese >= 1.5625!)
		DensityFunction cheese = add(scale(f.cheeseCave, 1.5), constant(0.32 - (p.caveCarve() - 0.72) * 0.25));
		DensityFunction deepSpaghetti = mul(sub(tunnelSq, constant(0.042 + p.caveCarve() * 0.015)), constant(8.5));
		DensityFunction pillars = mul(sub(f.pillarNoise, constant(0.64)), constant(4.5));
		DensityFunction deepCaves = max(min(cheese, deepSpaghetti), pillars);

		return DensityFunctions.rangeChoice(
				slopedCheese,
				-1_000_000.0,
				1.5625,
				surfaceWithEntrances,
				min(slopedCheese, deepCaves)
		);
	}

	/**
	 * Shapes whose solid masses have upward-facing surfaces with a steep density falloff above them,
	 * where a y-sawtooth terrace stays monotonic. Excluded: hollow/cave shapes and VOID (almost no
	 * vertical gradient, so any y-sawtooth turns into horizontal sheets), CEILING (solid is above the
	 * air, so the gradient runs the other way), and DUAL_SURFACE/INTERIOR (their floors already get
	 * TERRACED through {@code buildSurfaceOffset}).
	 */
	private static boolean supportsDensityTerraces(TerrainShape shape) {
		return switch (shape) {
			case FLOATING_ISLANDS, FRAGMENTED, LAYERED, ISOLATED_LAYERS, COLUMNAR -> true;
			default -> false;
		};
	}

	/**
	 * Shapes built from the Overworld-style heightfield ({@link #surfaceDensity}): they take the
	 * SURFACE trait treatment, vanilla-style cave gating and the macro surface as their surface level.
	 */
	static boolean isSurfaceLike(TerrainShape shape) {
		return switch (shape) {
			case SURFACE, SINKHOLE, CLOUD_SEA, DRAINED_OCEAN, GLACIAL, MEGAFLORA, SUBMERGED, LUNAR, RINGWORLD -> true;
			default -> false;
		};
	}

	private static boolean isNaturallyHollow(TerrainShape shape) {
		return switch (shape) {
			case CAVERNOUS, POCKETED, TUBULAR, CELLULAR, INTERIOR -> true;
			default -> false;
		};
	}

	private static boolean usesCubicY(TerrainShape shape, Set<TerrainTrait> traits) {
		// The built world needs crisp floors; cubic interpolation would bow them.
		if (shape == TerrainShape.MEGASTRUCTURE) return false;
		if (traits.contains(TerrainTrait.JAGGED) || traits.contains(TerrainTrait.TERRACED)) {
			return false;
		}
		return switch (shape) {
			case FLOATING_ISLANDS, FRAGMENTED, LAYERED, ISOLATED_LAYERS, VOID, INTERIOR, CEILING, PLANETOIDS -> true;
			default -> traits.contains(TerrainTrait.SMOOTH) || traits.contains(TerrainTrait.OVERHANGING);
		};
	}

	private static boolean usesFineY(TerrainShape shape, Set<TerrainTrait> traits) {
		return traits.contains(TerrainTrait.TERRACED)
				|| traits.contains(TerrainTrait.STRATIFIED)
				|| shape == TerrainShape.LAYERED
				|| shape == TerrainShape.ISOLATED_LAYERS
				// Thin cloud decks, canopies and storey floors need 4-block vertical cells.
				|| shape == TerrainShape.CLOUD_SEA
				|| shape == TerrainShape.MEGAFLORA
				|| shape == TerrainShape.MEGASTRUCTURE;
	}

	// ---------------------------------------------------------------------
	// World boundaries (bedrock floor / roof; also used by SurfaceMaterialRules)
	// ---------------------------------------------------------------------

	static boolean hasBottomBoundary(TerrainShape shape) {
		return switch (shape) {
			case SURFACE, DUAL_SURFACE, CAVERNOUS, LAYERED, ISOLATED_LAYERS,
			     INTERIOR, POCKETED, TUBULAR, CELLULAR, SINKHOLE, CLOUD_SEA, DRAINED_OCEAN,
			     GLACIAL, MEGAFLORA, SUBMERGED, LUNAR, MIRROR, MEGASTRUCTURE -> true;
			case CEILING, FLOATING_ISLANDS, FRAGMENTED, COLUMNAR, VOID, PLANETOIDS, RINGWORLD -> false;
		};
	}

	static boolean hasTopBoundary(TerrainShape shape) {
		return switch (shape) {
			case CEILING, DUAL_SURFACE, CAVERNOUS, INTERIOR, POCKETED,
			     TUBULAR, CELLULAR, MEGASTRUCTURE -> true;
			case SURFACE, FLOATING_ISLANDS, FRAGMENTED, LAYERED,
			     ISOLATED_LAYERS, COLUMNAR, VOID, SINKHOLE, PLANETOIDS, CLOUD_SEA, DRAINED_OCEAN,
			     GLACIAL, MEGAFLORA, SUBMERGED, LUNAR, MIRROR, RINGWORLD -> false;
		};
	}

	// ---------------------------------------------------------------------
	// Smooth geometric helper density functions
	// ---------------------------------------------------------------------

	/** Smooth quadratic valley/canyon/river trough: 1.0 at field == 0, tapering smoothly to 0.0 at |field| >= halfWidth. */
	private static DensityFunction valleyMask(DensityFunction field, double halfWidth) {
		DensityFunction dist = DensityFunctions.clamp(sub(constant(halfWidth), abs(field)), 0.0, halfWidth);
		return mul(DensityFunctions.square(dist), constant(1.0 / (halfWidth * halfWidth)));
	}

	private static DensityFunction surfaceGradient(int surfaceY, int transition) {
		return yGradient(surfaceY - transition, surfaceY + transition, 1.0, -1.0);
	}

	private static DensityFunction ceilingGradient(int ceilingY, int transition) {
		return yGradient(ceilingY - transition, ceilingY + transition, -1.0, 1.0);
	}

	private static DensityFunction verticalBand(int centerY, int halfHeight) {
		int lowerY = centerY - Math.max(2, halfHeight);
		int upperY = centerY + Math.max(2, halfHeight);
		return min(
				yGradient(lowerY, centerY, -1.0, 1.0),
				yGradient(centerY, upperY, 1.0, -1.0)
		);
	}

	private static DensityFunction insideVerticalRange(int minimumY, int maximumY, int transition) {
		return min(
				yGradient(minimumY - transition, minimumY + transition, -1.0, 1.0),
				yGradient(maximumY - transition, maximumY + transition, 1.0, -1.0)
		);
	}

	private static DensityFunction boundedSolidVolume(int minimumY, int maximumY, int transition, double solidity) {
		return add(scale(insideVerticalRange(minimumY, maximumY, transition), solidity), constant(0.28));
	}

	// ---------------------------------------------------------------------
	// Parameter sampling
	// ---------------------------------------------------------------------

	private static TerrainParameters parametersFor(
			TerrainShape shape,
			Set<TerrainTrait> traits,
			Random random
	) {
		int seaLevel = switch (shape) {
			case VOID -> randomBetween(random, 0, 16);
			case FLOATING_ISLANDS, FRAGMENTED, COLUMNAR -> randomBetween(random, 16, 40);
			case CAVERNOUS, INTERIOR, POCKETED, TUBULAR, CELLULAR -> randomBetween(random, 24, 56);
			case CEILING -> randomBetween(random, 16, 48);
			default -> randomBetween(random, 56, 76);
		};
		if (traits.contains(TerrainTrait.OCEANIC)) seaLevel += randomBetween(random, 14, 26);
		if (traits.contains(TerrainTrait.ARCHIPELAGIC)) seaLevel += randomBetween(random, 4, 14);
		if (traits.contains(TerrainTrait.BASINED)) seaLevel += randomBetween(random, 4, 12);
		seaLevel = clamp(seaLevel, 0, 112);

		double relief = 0.86;
		if (traits.contains(TerrainTrait.FLAT)) relief -= 0.42;
		if (traits.contains(TerrainTrait.ROLLING)) relief += 0.04;
		if (traits.contains(TerrainTrait.HILLY)) relief += 0.18;
		if (traits.contains(TerrainTrait.HIGHLAND)) relief += 0.36;
		if (traits.contains(TerrainTrait.MOUNTAINOUS)) relief += 0.58;
		if (traits.contains(TerrainTrait.CLIFFED)) relief += 0.22;
		if (traits.contains(TerrainTrait.SPIRED)) relief += 0.26;
		if (traits.contains(TerrainTrait.SMOOTH)) relief -= 0.12;
		if (traits.contains(TerrainTrait.JAGGED)) relief += 0.18;
		relief = clamp(relief + random.nextDouble() * 0.20 - 0.10, 0.34, 1.72);

		double caveCarve = 0.72;
		if (shape == TerrainShape.CAVERNOUS || shape == TerrainShape.INTERIOR) caveCarve += 0.28;
		if (shape == TerrainShape.POCKETED || shape == TerrainShape.CELLULAR) caveCarve += 0.30;
		if (shape == TerrainShape.TUBULAR) caveCarve += 0.36;
		if (traits.contains(TerrainTrait.PERFORATED) || traits.contains(TerrainTrait.KARSTIC)) caveCarve += 0.20;
		if (traits.contains(TerrainTrait.DENSE)) caveCarve -= 0.08;
		caveCarve = clamp(caveCarve, 0.42, 1.32);

		int surfaceY = clamp(
				seaLevel + randomBetween(random, 8, 28)
						+ (traits.contains(TerrainTrait.HIGHLAND) ? 16 : 0)
						+ (traits.contains(TerrainTrait.MOUNTAINOUS) ? 22 : 0)
						- (traits.contains(TerrainTrait.BASINED) ? 12 : 0),
				48,
				144
		);
		int ceilingY = clamp(TOP_Y - randomBetween(random, 52, 100), 172, 288);
		int islandCenterY = clamp(
				108 + randomBetween(random, -18, 64)
						+ (traits.contains(TerrainTrait.HIGHLAND) ? 20 : 0),
				76,
				212
		);

		int surfaceTransition = randomBetween(random, 22, 38);
		if (traits.contains(TerrainTrait.FLAT) || traits.contains(TerrainTrait.SMOOTH)) surfaceTransition += 6;
		if (traits.contains(TerrainTrait.CLIFFED) || traits.contains(TerrainTrait.JAGGED)) surfaceTransition -= 5;
		surfaceTransition = clamp(surfaceTransition, 14, 46);

		int islandHalfHeight = randomBetween(random, 24, 44);
		if (traits.contains(TerrainTrait.FLAT)) islandHalfHeight -= 6;
		if (traits.contains(TerrainTrait.MOUNTAINOUS)) islandHalfHeight += 10;
		islandHalfHeight = clamp(islandHalfHeight, 16, 58);

		int layerHalfHeight = randomBetween(random, 12, 20);
		int layerGap = randomBetween(random, 46, 68);

		double continentAmplitude = amplitudeForTrait(traits, TerrainTrait.CONTINENTAL, 1.15, TerrainTrait.OCEANIC, 0.80, 0.96, random);
		double erosionAmplitude = amplitudeForTrait(traits, TerrainTrait.ERODED, 1.18, TerrainTrait.SMOOTH, 0.78, 0.96, random);
		double ridgeAmplitude = amplitudeForTrait(traits, TerrainTrait.SPIRED, 1.20, TerrainTrait.FLAT, 0.65, 0.96, random);
		double temperatureAmplitude = traits.contains(TerrainTrait.WARPED) ? 1.18 : 0.88 + random.nextDouble() * 0.24;
		double vegetationAmplitude = traits.contains(TerrainTrait.SPARSE)
				? 0.72
				: (traits.contains(TerrainTrait.DENSE) ? 1.16 : 0.88 + random.nextDouble() * 0.24);

		double densityBias = 0.0;
		if (traits.contains(TerrainTrait.SPARSE)) densityBias -= 0.03;
		if (traits.contains(TerrainTrait.DENSE)) densityBias += 0.03;

		int preliminaryUpperBound = switch (shape) {
			case CEILING, DUAL_SURFACE, CAVERNOUS, INTERIOR, POCKETED, TUBULAR, CELLULAR, MEGASTRUCTURE -> TOP_Y - 6;
			case FLOATING_ISLANDS, FRAGMENTED, COLUMNAR, VOID ->
					clamp(islandCenterY + islandHalfHeight + 96, MIN_Y + 32, TOP_Y - 6);
			case LAYERED, ISOLATED_LAYERS, PLANETOIDS, CLOUD_SEA, MEGAFLORA -> TOP_Y - 12;
			case SURFACE, SINKHOLE, DRAINED_OCEAN, GLACIAL, SUBMERGED, LUNAR, MIRROR, RINGWORLD ->
					clamp(surfaceY + 156, MIN_Y + 48, TOP_Y - 6);
		};

		// Worlds whose water sits away from their land keep `seaLevel` as the terrain baseline and
		// move only the fluid. Drawn last so the draws above stay the same for every older shape.
		int fluidLevel = fluidLevelFor(shape, seaLevel, random);

		return new TerrainParameters(
				fluidLevel, surfaceY, ceilingY, islandCenterY, preliminaryUpperBound,
				surfaceTransition, islandHalfHeight, layerHalfHeight, layerGap,
				relief, caveCarve, continentAmplitude, erosionAmplitude, ridgeAmplitude,
				temperatureAmplitude, vegetationAmplitude, densityBias, seaLevel
		);
	}

	/** Where the fluid sits for shapes that decouple it from the terrain baseline. */
	private static int fluidLevelFor(TerrainShape shape, int baseline, Random random) {
		return switch (shape) {
			// The underground sea the shafts drop into.
			case SINKHOLE -> randomBetween(random, -34, -20);
			// Only the deepest trenches keep a little salty water.
			case DRAINED_OCEAN -> randomBetween(random, -12, 6);
			// Drowned to well above the old coasts; only peaks stay dry.
			case SUBMERGED -> clamp(baseline + randomBetween(random, 70, 110), 120, 220);
			// Lowland lakes far below the clouds.
			case CLOUD_SEA -> baseline - randomBetween(random, 4, 10);
			case MIRROR -> 63;
			default -> baseline;
		};
	}

	private static double amplitudeForTrait(
			Set<TerrainTrait> traits,
			TerrainTrait highTrait,
			double high,
			TerrainTrait lowTrait,
			double low,
			double fallback,
			Random random
	) {
		double value = fallback + random.nextDouble() * 0.16 - 0.08;
		if (traits.contains(highTrait)) value = high + random.nextDouble() * 0.14;
		if (traits.contains(lowTrait)) value = low + random.nextDouble() * 0.12;
		return clamp(value, 0.40, 1.40);
	}

	/** Sampled per-dimension terrain heights and amplitudes; shared with {@link SurfaceMaterialRules}. */
	record TerrainParameters(
			int seaLevel,
			int surfaceY,
			int ceilingY,
			int islandCenterY,
			int preliminaryUpperBound,
			int surfaceTransition,
			int islandHalfHeight,
			int layerHalfHeight,
			int layerGap,
			double reliefAmplitude,
			double caveCarve,
			double continentAmplitude,
			double erosionAmplitude,
			double ridgeAmplitude,
			double temperatureAmplitude,
			double vegetationAmplitude,
			double densityBias,
			int terrainBaseline
	) {
		TerrainParameters withSeaLevel(int newSeaLevel) {
			return new TerrainParameters(
					newSeaLevel, surfaceY, ceilingY, islandCenterY, preliminaryUpperBound,
					surfaceTransition, islandHalfHeight, layerHalfHeight, layerGap,
					reliefAmplitude, caveCarve, continentAmplitude, erosionAmplitude, ridgeAmplitude,
					temperatureAmplitude, vegetationAmplitude, densityBias, terrainBaseline
			);
		}

		/**
		 * The parameters the terrain is shaped with: {@link #seaLevel()} is where the fluid sits,
		 * {@link #terrainBaseline()} the level coasts and plains are built around. They only differ
		 * for worlds that move the water away from the land (drained, drowned, sinkhole worlds).
		 */
		TerrainParameters terrain() {
			return terrainBaseline == seaLevel ? this : withSeaLevel(terrainBaseline);
		}
	}
}
