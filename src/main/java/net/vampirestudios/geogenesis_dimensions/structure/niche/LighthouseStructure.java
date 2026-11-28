package net.vampirestudios.geogenesis_dimensions.structure.niche;

import net.vampirestudios.geogenesis_dimensions.structure.LandmarkDefinition;
import net.vampirestudios.geogenesis_dimensions.structure.LandmarkVariant;
import net.vampirestudios.geogenesis_dimensions.structure.PlacementGroup;
import net.vampirestudios.geogenesis_dimensions.structure.StructurePalette;
import net.vampirestudios.geogenesis_dimensions.structure.TemplateBuilder;
import net.vampirestudios.geogenesis_dimensions.structure.TerrainAdaptation;

import java.util.List;

import static net.vampirestudios.geogenesis_dimensions.structure.StructureBlocks.*;

/** Coastal Lighthouse: tall banded masonry beacon tower with glass lantern cupola. */
public final class LighthouseStructure {

	public static final LandmarkDefinition DEFINITION = LandmarkDefinition.of(
			"lighthouse", "niche/lighthouses", PlacementGroup.COASTAL_RIVER, 4, 24,
			TerrainAdaptation.BEARD_BOX,
			List.of(
					LandmarkVariant.of("", 3, LighthouseStructure::buildLighthouseNbt),
					LandmarkVariant.of("ruined", 2, LighthouseStructure::buildRuinedLighthouseNbt)
			)
	);

	private LighthouseStructure() {}

	private static byte[] buildLighthouseNbt(StructurePalette p) {
		TemplateBuilder t = new TemplateBuilder(9, 21, 9);
		int cx = 4;
		int cz = 4;

		// Octagonal foundation plinth.
		for (int x = 0; x < 9; x++) {
			for (int z = 0; z < 9; z++) {
				if (Math.hypot(x - cx, z - cz) <= 4.3) {
					t.set(x, 0, z, p.foundation(x, 0, z));
				}
			}
		}

		// Banded tapered cylindrical tower shaft (y=1..14).
		for (int y = 1; y <= 14; y++) {
			double outer = y <= 5 ? 3.5 : (y <= 10 ? 3.1 : 2.7);
			double inner = outer - 1.1;
			boolean accentBand = (y % 4 == 0);
			for (int x = 0; x < 9; x++) {
				for (int z = 0; z < 9; z++) {
					double d = Math.hypot(x - cx, z - cz);
					if (d <= outer && d >= inner) {
						t.set(x, y, z, accentBand ? p.accentBricks() : p.wall(x, y, z));
					} else if (d < inner) {
						t.set(x, y, z, AIR);
					}
				}
			}
		}
		// Ground doorway & interior floors + ladder.
		t.clear(4, 1, 1, 4, 3, 2);
		t.setDoor(4, 1, 1, half -> p.door("south", half, "left"));
		for (int y = 1; y <= 14; y++) t.set(4, y, 5, ladder("north"));
		t.fill(3, 5, 3, 5, 5, 5, p.planks());
		t.set(4, 5, 5, ladder("north"));
		t.fill(3, 10, 3, 5, 10, 5, p.planks());
		t.set(4, 10, 5, ladder("north"));

		// Observation balcony at y=15.
		for (int x = 1; x <= 7; x++) {
			for (int z = 1; z <= 7; z++) {
				double d = Math.hypot(x - cx, z - cz);
				if (d <= 3.6) t.set(x, 15, z, p.polished());
				if (d >= 2.8 && d <= 3.6) t.set(x, 16, z, p.fence(false, false, false, false));
			}
		}
		t.set(4, 15, 5, ladder("north"));

		// Glass lantern room (y=16..18) with glowing beacon core.
		for (int y = 16; y <= 18; y++) {
			for (int x = 3; x <= 5; x++) {
				for (int z = 3; z <= 5; z++) {
					boolean edge = x == 3 || x == 5 || z == 3 || z == 5;
					if (edge) {
						t.set(x, y, z, (x == 3 || x == 5) && (z == 3 || z == 5) ? p.accentPolished() : vanillaBlock("glass"));
					} else {
						t.set(x, y, z, y == 17 ? vanillaBlock("sea_lantern") : vanillaBlock("glowstone"));
					}
				}
			}
		}
		// Conical cupola cap.
		t.fill(2, 19, 2, 6, 19, 6, p.accentBricks());
		t.fill(3, 20, 3, 5, 20, 5, p.accentPolished());
		t.set(4, 20, 4, p.accentChiseled());

		t.setChest(3, 1, 4, "east", p.explorerMapLoot());
		t.setBarrel(5, 1, 4, "minecraft:chests/shipwreck_supply");
		t.setBed(3, 6, 3, "east", p.textileColor());
		return t.build();
	}

	private static byte[] buildRuinedLighthouseNbt(StructurePalette p) {
		TemplateBuilder t = new TemplateBuilder(9, 13, 9);
		int cx = 4;
		int cz = 4;
		for (int x = 0; x < 9; x++) {
			for (int z = 0; z < 9; z++) {
				if (Math.hypot(x - cx, z - cz) <= 4.2) t.set(x, 0, z, p.foundation(x, 0, z));
			}
		}
		for (int y = 1; y <= 11; y++) {
			for (int x = 1; x <= 7; x++) {
				for (int z = 1; z <= 7; z++) {
					double d = Math.hypot(x - cx, z - cz);
					if (d <= 3.4 && d >= 2.2) {
						if (y >= 8 && (x > 4 || z > 5)) continue;
						t.set(x, y, z, y % 4 == 0 ? p.accentBricks() : p.weathered(x, y, z));
					}
				}
			}
		}
		t.clear(4, 1, 1, 4, 3, 2);
		for (int y = 1; y <= 7; y++) t.set(4, y, 5, ladder("north"));
		t.setChest(3, 1, 4, "east", p.explorerMapLoot());
		t.set(2, 1, 6, p.stone());
		t.set(6, 1, 7, p.weathered(6, 1, 7));
		return t.build();
	}
}
