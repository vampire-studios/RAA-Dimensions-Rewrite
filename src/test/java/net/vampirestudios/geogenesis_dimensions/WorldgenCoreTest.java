package net.vampirestudios.geogenesis_dimensions;

import net.minecraft.core.registries.Registries;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.level.Level;
import net.vampirestudios.geogenesis_dimensions.environment.DimensionEnvironment;
import net.vampirestudios.geogenesis_dimensions.material.OKLCh;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.EnumSet;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Random;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.*;

class WorldgenCoreTest {

	@Test
	void terrainSelectorIsDeterministicAndHandlesZeroWeights() {
		TerrainSelection first = TerrainSelector.select(new Random(42L));
		TerrainSelection second = TerrainSelector.select(new Random(42L));
		assertEquals(first, second);

		TerrainSelection fallback = TerrainSelector.select(new Random(99L), Map.of(TerrainShape.SURFACE, 0));
		assertNotNull(fallback.shape());

		for (int i = 0; i < 100; i++) {
			TerrainSelection sample = TerrainSelector.select(new Random(1000L + i));
			assertNotNull(sample.shape());
			assertNotNull(sample.traits());
		}
	}

	@Test
	void civilizationSystemIsDeterministic() {
		List<CivilizationSystem.DimensionPlan> plans = new ArrayList<>();
		for (int i = 0; i < 8; i++) {
			long dimSeed = SeedMixer.dimensionSeed(123456L, i);
			plans.add(new CivilizationSystem.DimensionPlan(
					dimSeed,
					TerrainSelector.select(SeedMixer.channelRandom(dimSeed, "terrain_selection"))
			));
		}

		Map<Long, CivilizationSystem.History> run1 = CivilizationSystem.generate(123456L, plans);
		Map<Long, CivilizationSystem.History> run2 = CivilizationSystem.generate(123456L, plans);
		assertEquals(run1, run2);
		assertEquals(plans.size(), run1.size());
	}

	@Test
	void seedMixerProducesDistinctChannelStreams() {
		long a = SeedMixer.channelRandom(777L, "alpha").nextLong();
		long b = SeedMixer.channelRandom(777L, "beta").nextLong();
		assertNotEquals(a, b);
		assertEquals(a, SeedMixer.channelRandom(777L, "alpha").nextLong());
	}

	@Test
	void oklchProducesOpaqueRgbAndPreservesHexOnZeroShift() {
		int argb = OKLCh.oklch(0.65f, 0.12f, 1.2f);
		assertEquals(0xFF, (argb >>> 24) & 0xFF);

		String shifted = OKLCh.shiftHex("#66aa44", 0f, 0f, 0f);
		assertTrue(shifted.matches("#[0-9a-f]{6}"), "Expected hex color, got " + shifted);
		int orig = Integer.parseInt("66aa44", 16);
		int back = Integer.parseInt(shifted.substring(1), 16);
		assertTrue(Math.abs(((orig >> 16) & 0xFF) - ((back >> 16) & 0xFF)) <= 3);
		assertTrue(Math.abs(((orig >> 8) & 0xFF) - ((back >> 8) & 0xFF)) <= 3);
		assertTrue(Math.abs((orig & 0xFF) - (back & 0xFF)) <= 3);
	}

	@Test
	void dimensionEnvironmentLabelsCoverAllHazardsAndBoons() {
		DimensionEnvironment.clear();
		Set<String> hazardLabels = new HashSet<>();
		for (DimensionEnvironment.Hazard hazard : DimensionEnvironment.Hazard.values()) {
			if (hazard == DimensionEnvironment.Hazard.NONE) continue;
			ResourceKey<Level> key = ResourceKey.create(Registries.DIMENSION,
					Identifier.fromNamespaceAndPath("geogenesis_dimensions", "test_hazard_" + hazard.id()));
			DimensionEnvironment.register(key, new DimensionEnvironment.Effects(1.0, hazard, DimensionEnvironment.Boon.NONE));
			String suffix = DimensionEnvironment.labelSuffix(key);
			assertFalse(suffix.isBlank(), "Missing label suffix for hazard " + hazard);
			assertTrue(hazardLabels.add(suffix), "Duplicate hazard label suffix: " + suffix);
		}

		Set<String> boonLabels = new HashSet<>();
		for (DimensionEnvironment.Boon boon : DimensionEnvironment.Boon.values()) {
			if (boon == DimensionEnvironment.Boon.NONE) continue;
			ResourceKey<Level> key = ResourceKey.create(Registries.DIMENSION,
					Identifier.fromNamespaceAndPath("geogenesis_dimensions", "test_boon_" + boon.id()));
			DimensionEnvironment.register(key, new DimensionEnvironment.Effects(1.0, DimensionEnvironment.Hazard.NONE, boon));
			String suffix = DimensionEnvironment.labelSuffix(key);
			assertFalse(suffix.isBlank(), "Missing label suffix for boon " + boon);
			assertTrue(boonLabels.add(suffix), "Duplicate boon label suffix: " + suffix);
		}
		DimensionEnvironment.clear();
	}

	@Test
	void oreVeinModifierRespectsAncientDebrisFavouring() {
		Set<DimensionOres.Mineral> nonAncient = EnumSet.of(DimensionOres.Mineral.GOLD, DimensionOres.Mineral.EMERALD);
		Set<DimensionOres.VeinModifier> seenStandard = EnumSet.noneOf(DimensionOres.VeinModifier.class);
		for (int i = 0; i < 400; i++) {
			DimensionOres.VeinModifier mod = DimensionOres.rollVeinModifier(
					nonAncient, SeedMixer.channelRandom(SeedMixer.dimensionSeed(42L, i), "ores"));
			assertNotEquals(DimensionOres.VeinModifier.ANCIENT_STRATA, mod,
					"ANCIENT_STRATA should only appear when ANCIENT_DEBRIS is favoured");
			seenStandard.add(mod);
		}
		assertTrue(seenStandard.contains(DimensionOres.VeinModifier.STANDARD));
		assertTrue(seenStandard.contains(DimensionOres.VeinModifier.GILDED_CRUST));
		assertTrue(seenStandard.contains(DimensionOres.VeinModifier.EMERALD_LODE));

		Set<DimensionOres.Mineral> withAncient = EnumSet.of(DimensionOres.Mineral.ANCIENT_DEBRIS);
		boolean sawAncient = false;
		for (int i = 0; i < 400; i++) {
			if (DimensionOres.rollVeinModifier(withAncient, SeedMixer.channelRandom(SeedMixer.dimensionSeed(99L, i), "ores"))
					== DimensionOres.VeinModifier.ANCIENT_STRATA) {
				sawAncient = true;
				break;
			}
		}
		assertTrue(sawAncient, "Expected ANCIENT_STRATA when ANCIENT_DEBRIS is favoured");
	}
}
