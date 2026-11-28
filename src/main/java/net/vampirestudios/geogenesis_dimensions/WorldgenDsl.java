package net.vampirestudios.geogenesis_dimensions;

import net.minecraft.resources.Identifier;
import net.vampirestudios.geogenesis_dimensions.material.MaterialAllocator;
import net.vampirestudios.packwright.data.worldgen.WorldgenBlockState;
import net.vampirestudios.packwright.data.worldgen.material.MaterialCondition;
import net.vampirestudios.packwright.data.worldgen.material.MaterialRule;
import net.vampirestudios.packwright.data.worldgen.noise.DensityFunction;
import net.vampirestudios.packwright.data.worldgen.noise.DensityFunctions;

import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.Random;

import static net.vampirestudios.packwright.data.worldgen.noise.DensityFunctions.mul;
import static net.vampirestudios.packwright.util.ResourceHelpers.vanillaId;

/**
 * Short Packwright helpers for building density functions and material rules, shared by
 * {@link SurfaceRuleGenerator} (terrain density) and {@link SurfaceMaterialRules}
 * (surface and underground materials). Meant to be static-imported.
 */
final class WorldgenDsl {
	private WorldgenDsl() {}

	// ---------------------------------------------------------------------
	// Density functions
	// ---------------------------------------------------------------------

	static DensityFunction upscale(
			DensityFunction input,
			DensityFunctions.UpscaleMode yMode,
			int cellXz,
			int cellY
	) {
		return DensityFunctions.upscale(
				input,
				DensityFunctions.upscaleAxis(DensityFunctions.UpscaleMode.INTERPOLATE_LINEAR, cellXz),
				DensityFunctions.upscaleAxis(yMode, cellY),
				DensityFunctions.upscaleAxis(DensityFunctions.UpscaleMode.INTERPOLATE_LINEAR, cellXz)
		);
	}

	static DensityFunction zero() {
		return DensityFunctions.zero();
	}

	static DensityFunction constant(double value) {
		return DensityFunctions.constant(value);
	}

	static DensityFunction yGradient(int fromY, int toY, double fromValue, double toValue) {
		return DensityFunctions.gradient(DensityFunctions.Axis.Y, fromY, toY, fromValue, toValue);
	}

	static DensityFunction abs(DensityFunction function) {
		return DensityFunctions.abs(function);
	}

	static DensityFunction negate(DensityFunction function) {
		return DensityFunctions.negate(function);
	}

	static DensityFunction scale(DensityFunction function, double factor) {
		return mul(constant(factor), function);
	}

	static DensityFunction add(DensityFunction left, DensityFunction right) {
		return DensityFunctions.add(left, right);
	}

	static DensityFunction sub(DensityFunction left, DensityFunction right) {
		return DensityFunctions.sub(left, right);
	}

	static DensityFunction min(DensityFunction left, DensityFunction right) {
		return DensityFunctions.min(left, right);
	}

	static DensityFunction max(DensityFunction left, DensityFunction right) {
		return DensityFunctions.max(left, right);
	}

	// ---------------------------------------------------------------------
	// Material rules
	// ---------------------------------------------------------------------

	static MaterialRule sequence(List<MaterialRule> rules) {
		return MaterialRule.sequence(rules.toArray(MaterialRule[]::new));
	}

	static MaterialRule condition(MaterialCondition condition, MaterialRule thenRun) {
		return MaterialRule.condition(condition, thenRun);
	}

	static MaterialCondition biome(Identifier biomeId) {
		return MaterialCondition.biome(biomeId);
	}

	static MaterialCondition abovePreliminarySurface() {
		return MaterialCondition.abovePreliminarySurface();
	}

	static MaterialCondition stoneDepth(int offset, boolean addSurfaceDepth, int secondaryDepthRange, SurfaceFace face) {
		return MaterialCondition.stoneDepth(offset, addSurfaceDepth, secondaryDepthRange, face.serializedName);
	}

	static MaterialRule block(Identifier block) {
		return MaterialRule.block(block);
	}

	static MaterialRule block(WorldgenBlockState state) {
		return new net.vampirestudios.packwright.data.worldgen.material.BlockMaterialRule(state);
	}

	static WorldgenBlockState stone(int materialIndex) {
		return WorldgenBlockState.blockState(MaterialAllocator.stoneBlockId(materialIndex));
	}

	static WorldgenBlockState state(String vanillaPath) {
		return WorldgenBlockState.blockState(vanillaId(vanillaPath));
	}

	// ---------------------------------------------------------------------
	// Misc
	// ---------------------------------------------------------------------

	static List<Map.Entry<Identifier, String>> sortedBiomeEntries(Map<Identifier, String> biomeIdToName) {
		return biomeIdToName.entrySet().stream()
				.sorted(Comparator.comparing(entry -> entry.getKey().toString()))
				.toList();
	}

	static int stableIndex(Identifier id) {
		return Math.floorMod(id.toString().hashCode(), 1_000_000);
	}

	@SafeVarargs
	static <T> T choice(Random random, T... values) {
		return values[random.nextInt(values.length)];
	}

	static boolean containsAny(String text, String... needles) {
		for (String needle : needles) {
			if (text.contains(needle)) return true;
		}
		return false;
	}

	enum SurfaceFace {
		FLOOR("floor"),
		CEILING("ceiling");

		private final String serializedName;

		SurfaceFace(String serializedName) {
			this.serializedName = serializedName;
		}
	}
}
