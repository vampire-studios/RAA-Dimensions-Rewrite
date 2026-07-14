package net.vampirestudios.geogenesis_dimensions.mixin;

import com.google.common.collect.ImmutableList;
import com.google.common.collect.ImmutableList.Builder;
import com.google.common.collect.Lists;
import it.unimi.dsi.fastutil.objects.Object2IntFunction;
import it.unimi.dsi.fastutil.objects.Object2IntMap;
import it.unimi.dsi.fastutil.objects.Object2IntOpenHashMap;
import net.minecraft.core.Holder;
import net.minecraft.core.HolderSet;
import net.minecraft.util.Graph;
import net.minecraft.util.Util;
import net.minecraft.world.level.biome.FeatureSorter;
import net.minecraft.world.level.levelgen.placement.PlacedFeature;
import net.vampirestudios.geogenesis_dimensions.FeatureData;
import org.apache.commons.lang3.mutable.MutableInt;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Overwrite;
import org.spongepowered.asm.mixin.Unique;

import java.util.*;
import java.util.function.Function;
import java.util.stream.Collectors;

/**
 * Safety net for feature-order cycles between our procedurally generated biomes:
 * with enough independently authored biome feature lists sharing common vanilla
 * features (ore veins, patches, etc.), a cycle in the cross-biome ordering graph is
 * possible even after {@code SeededWorldgenBuilder} keeps per-feature step/order
 * globally consistent. Vanilla's {@code buildFeaturesPerStep} already retries by
 * dropping sources to find a minimal reproducing set, but still throws once it has
 * one. This overwrite instead falls back to a naive, unsorted per-step ordering on
 * a cycle, trading a bit of decoration-order fidelity for never crashing chunk gen.
 */
@Mixin(FeatureSorter.class)
public class FeatureSorterMixin {

	/**
	 * @author a
	 * @reason a
	 */
	@Overwrite
	public static <T> List<FeatureSorter.StepFeatureData> buildFeaturesPerStep(List<T> list, Function<T, List<HolderSet<PlacedFeature>>> function, boolean bl) {
		Object2IntMap<PlacedFeature> object2IntMap = new Object2IntOpenHashMap<>();
		MutableInt mutableInt = new MutableInt(0);

		Comparator<FeatureData> comparator = Comparator.comparingInt(FeatureData::step).thenComparingInt(FeatureData::featureIndex);
		Map<FeatureData, Set<FeatureData>> map = new TreeMap<>(comparator);
		int i = 0;

		for (T object : list) {
			List<FeatureData> list2 = Lists.newArrayList();
			List<HolderSet<PlacedFeature>> list3 = function.apply(object);
			i = Math.max(i, list3.size());

			for (int j = 0; j < list3.size(); j++) {
				for (Holder<PlacedFeature> holder : list3.get(j)) {
					PlacedFeature placedFeature = holder.value();
					list2.add(
							new FeatureData(
									object2IntMap.computeIfAbsent(placedFeature, (Object2IntFunction<? super PlacedFeature>)(objectx -> mutableInt.getAndIncrement())), j, placedFeature
							)
					);
				}
			}

			for (int j = 0; j < list2.size(); j++) {
				Set<FeatureData> set = map.computeIfAbsent(list2.get(j), arg -> new TreeSet<>(comparator));
				if (j < list2.size() - 1) {
					set.add(list2.get(j + 1));
				}
			}
		}

		Set<FeatureData> set2 = new TreeSet<>(comparator);
		Set<FeatureData> set3 = new TreeSet<>(comparator);
		List<FeatureData> list2 = Lists.newArrayList();

		for (FeatureData lv : map.keySet()) {
			if (!set3.isEmpty()) {
				throw new IllegalStateException("You somehow broke the universe; DFS bork (iteration finished with non-empty in-progress vertex set");
			}

			// Graph.depthFirstSearch returns true if a cycle is found
			if (!set2.contains(lv) && Graph.depthFirstSearch(map, set2, set3, list2::add, lv)) {
				// *** SAFETY NET ***
				// Instead of crashing on a feature order cycle, log and fall back
				// to a naive, unsorted feature ordering. Worldgen might look weird,
				// but at least the game will not crash.
				System.err.println("[FeatureSorter] Feature order cycle found; "
						+ "falling back to naive feature ordering (safety net). "
						+ "Sources: " + list);
				return buildNaiveFeaturesPerStep(list, function);
			}
		}

		Collections.reverse(list2);
		Builder<FeatureSorter.StepFeatureData> builder = ImmutableList.builder();

		for (int jx = 0; jx < i; jx++) {
			int l = jx;
			List<PlacedFeature> list5 = list2.stream()
					.filter(arg -> arg.step() == l)
					.map(FeatureData::feature)
					.collect(Collectors.toList());
			builder.add(new FeatureSorter.StepFeatureData(list5, Util.createIndexIdentityLookup(list5)));
		}

		return builder.build();
	}

	/**
	 * Naive fallback used when a cycle is detected.
	 * It simply collects features per step in the order they appear from the sources,
	 * without trying to build a DAG / topological order.
	 */
	@Unique
	private static <T> List<FeatureSorter.StepFeatureData> buildNaiveFeaturesPerStep(List<T> list, Function<T, List<HolderSet<PlacedFeature>>> function) {
		List<List<PlacedFeature>> perStep = new ArrayList<>();
		int maxSteps = 0;

		for (T object : list) {
			List<HolderSet<PlacedFeature>> stepSets = function.apply(object);
			maxSteps = Math.max(maxSteps, stepSets.size());

			for (int step = 0; step < stepSets.size(); step++) {
				while (perStep.size() <= step) {
					perStep.add(new ArrayList<>());
				}

				HolderSet<PlacedFeature> holders = stepSets.get(step);
				for (Holder<PlacedFeature> holder : holders) {
					PlacedFeature feature = holder.value();
					perStep.get(step).add(feature);
				}
			}
		}

		ImmutableList.Builder<FeatureSorter.StepFeatureData> builder = ImmutableList.builder();
		for (List<PlacedFeature> placedFeatures : perStep) {
			builder.add(new FeatureSorter.StepFeatureData(placedFeatures, Util.createIndexIdentityLookup(placedFeatures)));
		}

		return builder.build();
	}
}
