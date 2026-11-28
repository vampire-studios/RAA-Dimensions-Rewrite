package net.vampirestudios.geogenesis_dimensions;

import net.vampirestudios.geogenesis_dimensions.material.MaterialNames;
import org.junit.jupiter.api.Test;

import java.util.Locale;
import java.util.Map;
import java.util.Random;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.*;

class NamingQualityTest {

	@Test
	void biomeNamesHaveNoEmptyOrDuplicateAdjacentWords() {
		Random rng = new Random(12345L);
		for (BiomeKind kind : BiomeKind.values()) {
			for (int i = 0; i < 20; i++) {
				float temp = rng.nextFloat() * 2.0f - 0.5f;
				float hum = rng.nextFloat();
				String name = SeedNameGenerator.biomeName(rng, kind, temp, hum, true);
				assertFalse(name.isBlank(), "Blank biome name for " + kind);
				assertFalse(name.contains("  "), "Double space in biome name: " + name);
				assertNoDuplicateAdjacentWords(name);

				if (kind.builtZone()) {
					assertFalse(name.endsWith("Hills") || name.endsWith("Plateau") || name.endsWith("Valley"),
							"Built zone got landscape suffix: " + name);
				}
			}
		}
	}

	@Test
	void dimensionNamesCoverEveryShapeCleanly() {
		Random rng = new Random(999L);
		for (TerrainShape shape : TerrainShape.values()) {
			BiomeTheme theme = BiomeThemeCatalog.themeFor(shape, Set.of(), new Random(shape.ordinal() + 1L));
			for (int i = 0; i < 20; i++) {
				String name = SeedNameGenerator.dimensionName(rng, shape, Set.of(), theme, 0.7f);
				assertFalse(name.isBlank(), "Blank dimension name for " + shape);
				assertFalse(name.contains("  "), "Double space in dimension name: " + name);
				assertFalse(name.contains("Between Beyond") || name.contains("Nowhere Beyond"),
						"Ungrammatical void name: " + name);
				assertNoDuplicateAdjacentWords(name);
			}
		}
	}

	@Test
	void megastructureDimensionsUseArchitecturalNaming() {
		BiomeTheme theme = BiomeThemeCatalog.themeFor(TerrainShape.MEGASTRUCTURE, Set.of(), new Random(7L));
		Random rng = new Random(77L);
		for (int i = 0; i < 30; i++) {
			String name = SeedNameGenerator.dimensionName(rng, TerrainShape.MEGASTRUCTURE, Set.of(), theme, 0.5f);
			String lower = name.toLowerCase(Locale.ROOT);
			assertFalse(lower.contains("underdark") || lower.contains("cavern") || lower.contains("root-tangled"),
					"Megastructure got cave name: " + name);
		}
	}

	@Test
	void civilizationLinkedDimensionNamesReferenceHomeCiv() {
		BiomeTheme theme = BiomeThemeCatalog.themeFor(TerrainShape.SURFACE, Set.of(), new Random(1L));
		TerrainSelection selection = new TerrainSelection(TerrainShape.SURFACE, Set.of(TerrainTrait.CONTINENTAL));
		CivilizationSystem.History history = new CivilizationSystem.History(
				1L, selection, CivilizationSystem.DEAD, 0.7f, 1.0f, 0.0, 0.0,
				"Vaeldor", 4, Map.of()
		);
		Random rng = new Random(42L);
		boolean sawCiv = false;
		for (int i = 0; i < 80; i++) {
			String name = SeedNameGenerator.dimensionName(rng, TerrainShape.SURFACE, Set.of(), theme, 0.7f, history);
			if (name.contains("Vaeldor")) {
				sawCiv = true;
				break;
			}
		}
		assertTrue(sawCiv, "Expected civilization-linked dimension names to occasionally reference homeCivilization");
	}

	@Test
	void colorAwareMaterialNamesMatchRgbFamilyAndAvoidVanillaClashes() {
		MaterialNames.reset();
		Random rng = new Random(31415L);
		int pureGreen = 0x22AA44;
		int pureBlue = 0x2255DD;
		int pureRed = 0xCC2222;

		for (int i = 0; i < 30; i++) {
			String greenStone = MaterialNames.claimModelName(rng, MaterialNames.Family.STONE, pureGreen);
			assertFalse(greenStone.contains("crimson") || greenStone.contains("cobalt") || greenStone.contains("violet"),
					"Green stone got clashing color name: " + greenStone);
			assertNotEquals("stone", greenStone);
			assertNotEquals("granite", greenStone);
		}
		MaterialNames.reset();
		for (int i = 0; i < 30; i++) {
			String blueStone = MaterialNames.claimModelName(rng, MaterialNames.Family.STONE, pureBlue);
			assertFalse(blueStone.contains("crimson") || blueStone.contains("jade") || blueStone.contains("amber"),
					"Blue stone got clashing color name: " + blueStone);
		}
		MaterialNames.reset();
		for (int i = 0; i < 30; i++) {
			String redWood = MaterialNames.claimModelName(rng, MaterialNames.Family.WOOD, pureRed);
			assertFalse(redWood.equals("oak") || redWood.equals("acacia") || redWood.equals("spruce"),
					"Wood collided with bare vanilla name: " + redWood);
		}
	}

	@Test
	void woodNamesNeverContainStoneWords() {
		MaterialNames.reset();
		Random rng = new Random(27182L);
		int[] tints = {0x8B5A2B, 0xCC2222, 0x22AA44, 0x2255DD, 0xDDDDDD, 0x222222};
		for (int i = 0; i < 300; i++) {
			String wood = i % 2 == 0
					? MaterialNames.claimModelName(rng, MaterialNames.Family.WOOD)
					: MaterialNames.claimModelName(rng, MaterialNames.Family.WOOD, tints[i % tints.length]);
			for (String stoneWord : new String[] {"stone", "rock", "crag", "flint", "slate", "granite", "marble"}) {
				assertFalse(wood.contains(stoneWord), "Wood name contains a stone word: " + wood);
			}
		}
	}

	private static void assertNoDuplicateAdjacentWords(String name) {
		String[] words = name.toLowerCase(Locale.ROOT).split(" ");
		for (int i = 1; i < words.length; i++) {
			assertNotEquals(words[i - 1], words[i], "Duplicate adjacent word in: " + name);
		}
	}
}
