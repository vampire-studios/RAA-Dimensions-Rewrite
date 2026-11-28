package net.vampirestudios.geogenesis_dimensions.mixin;

import com.google.common.collect.ImmutableList;
import com.llamalad7.mixinextras.injector.wrapmethod.WrapMethod;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import net.minecraft.core.Holder;
import net.minecraft.core.HolderSet;
import net.minecraft.util.Util;
import net.minecraft.world.level.biome.FeatureSorter;
import net.minecraft.world.level.levelgen.placement.PlacedFeature;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;

import java.util.ArrayList;
import java.util.Collections;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Set;
import java.util.function.Function;

/**
 * Safety net for feature-order cycles between our procedurally generated biomes:
 * with enough independently authored biome feature lists sharing common vanilla
 * features (ore veins, patches, etc.), a cycle in the cross-biome ordering graph is
 * possible even after {@code SeededWorldgenBuilder} keeps per-feature step/order
 * globally consistent.
 * <p>
 * Vanilla's own sorter still runs. When it is called in its diagnostic mode (the
 * {@code debug} flag the chunk generator passes) it bisects the sources down to a
 * minimal set that reproduces the cycle and then throws; this wrapper logs that
 * set and falls back to a naive per-step ordering instead of crashing chunk gen.
 * The non-diagnostic calls are left alone: vanilla's bisection relies on them
 * throwing.
 */
@Mixin(FeatureSorter.class)
public class FeatureSorterMixin {
	@Unique
	private static final Logger GEOGENESIS_LOGGER = LoggerFactory.getLogger("GeogenesisDimensions/FeatureSorter");

	@WrapMethod(method = "buildFeaturesPerStep")
	private static List<FeatureSorter.StepFeatureData> geogenesis_dimensions$fallBackOnCycle(
			List<Object> sources,
			Function<Object, List<HolderSet<PlacedFeature>>> featuresBySource,
			boolean debug,
			Operation<List<FeatureSorter.StepFeatureData>> original
	) {
		if (!debug) {
			return original.call(sources, featuresBySource, debug);
		}
		try {
			return original.call(sources, featuresBySource, debug);
		} catch (IllegalStateException exception) {
			String message = String.valueOf(exception.getMessage());
			if (!message.startsWith("Feature order cycle found")) {
				throw exception;
			}
			GEOGENESIS_LOGGER.warn(
					"{} - falling back to unsorted feature order for {} biome sources. "
							+ "Decoration order may differ from what the biomes declare.",
					message, sources.size()
			);
			return geogenesis_dimensions$buildNaiveFeaturesPerStep(sources, featuresBySource);
		}
	}

	/**
	 * Collects each step's features in the order the sources list them, keeping only the
	 * first occurrence of each feature, without building a cross-biome ordering.
	 */
	@Unique
	private static List<FeatureSorter.StepFeatureData> geogenesis_dimensions$buildNaiveFeaturesPerStep(
			List<Object> sources,
			Function<Object, List<HolderSet<PlacedFeature>>> featuresBySource
	) {
		List<List<PlacedFeature>> perStep = new ArrayList<>();
		List<Set<PlacedFeature>> seenPerStep = new ArrayList<>();

		for (Object source : sources) {
			List<HolderSet<PlacedFeature>> stepSets = featuresBySource.apply(source);
			for (int step = 0; step < stepSets.size(); step++) {
				while (perStep.size() <= step) {
					perStep.add(new ArrayList<>());
					seenPerStep.add(Collections.newSetFromMap(new IdentityHashMap<>()));
				}
				for (Holder<PlacedFeature> holder : stepSets.get(step)) {
					PlacedFeature feature = holder.value();
					if (seenPerStep.get(step).add(feature)) {
						perStep.get(step).add(feature);
					}
				}
			}
		}

		ImmutableList.Builder<FeatureSorter.StepFeatureData> builder = ImmutableList.builder();
		for (List<PlacedFeature> features : perStep) {
			builder.add(new FeatureSorter.StepFeatureData(features, Util.createIndexIdentityLookup(features)));
		}
		return builder.build();
	}
}
