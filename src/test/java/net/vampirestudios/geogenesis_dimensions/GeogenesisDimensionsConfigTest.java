package net.vampirestudios.geogenesis_dimensions;

import com.google.gson.JsonElement;
import com.mojang.serialization.JsonOps;
import org.junit.jupiter.api.Test;

import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;

class GeogenesisDimensionsConfigTest {

	@Test
	void codecRoundTripsDefaults() {
		GeogenesisDimensionsConfig defaults = GeogenesisDimensionsConfig.defaults();
		JsonElement encoded = GeogenesisDimensionsConfig.CODEC.encodeStart(JsonOps.INSTANCE, defaults).getOrThrow();
		GeogenesisDimensionsConfig decoded = GeogenesisDimensionsConfig.CODEC.parse(JsonOps.INSTANCE, encoded).getOrThrow();

		assertEquals(defaults.dimensionsPerWorld(), decoded.dimensionsPerWorld());
		assertEquals(defaults.biomeCountMin(), decoded.biomeCountMin());
		assertEquals(defaults.biomeCountMax(), decoded.biomeCountMax());
		assertEquals(defaults.materialSettings(), decoded.materialSettings());
		assertEquals(defaults.treeSettings(), decoded.treeSettings());
		assertEquals(defaults.structureSettings(), decoded.structureSettings());
		assertEquals(defaults.visualSettings(), decoded.visualSettings());
		assertEquals(defaults.portalSettings(), decoded.portalSettings());
		assertEquals(defaults.environmentSettings(), decoded.environmentSettings());
		assertEquals(defaults.debugDumpPacks(), decoded.debugDumpPacks());
		assertFalse(decoded.debugDumpPacks());
		assertTrue(decoded.environmentSettings().lowGravityEnabled());
		assertTrue(decoded.environmentSettings().highGravityEnabled());
		assertTrue(decoded.environmentSettings().boonsEnabled());
		assertEquals(0.25f, decoded.environmentSettings().boonChance(), 1e-6f);

		for (TerrainShape shape : TerrainShape.values()) {
			assertTrue(decoded.terrainShapeWeights().containsKey(shape), "Missing weight for " + shape);
		}
	}

	@Test
	void environmentSettingsSupportsLegacyFourArgShape() {
		var legacy = new GeogenesisDimensionsConfig.EnvironmentSettings(true, false, true, 0.4f);
		assertTrue(legacy.boonsEnabled());
		assertEquals(0.25f, legacy.boonChance(), 1e-6f);
	}

	@Test
	void clampsInvertedBiomeBounds() {
		GeogenesisDimensionsConfig cfg = new GeogenesisDimensionsConfig(
				5,
				20,
				8,
				null,
				null,
				null,
				null,
				null,
				Map.of(),
				null,
				false
		);
		assertEquals(20, cfg.biomeCountMin());
		assertEquals(20, cfg.biomeCountMax());
		assertFalse(cfg.terrainShapeWeights().isEmpty());
	}

	@Test
	void clampsMaterialBounds() {
		GeogenesisDimensionsConfig.MaterialSettings settings = new GeogenesisDimensionsConfig.MaterialSettings(10, 3, 0, 99);
		assertEquals(10, settings.stoneTypesMin());
		assertEquals(10, settings.stoneTypesMax());
		assertEquals(1, settings.woodTypesMin());
		assertEquals(GeogenesisDimensionsConfig.MAX_WOOD_TYPES_PER_DIMENSION, settings.woodTypesMax());
	}
}
