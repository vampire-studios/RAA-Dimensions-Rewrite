package net.vampirestudios.geogenesis_dimensions.structure.civilization;

import net.vampirestudios.geogenesis_dimensions.structure.LandmarkDefinition;
import net.vampirestudios.geogenesis_dimensions.structure.LandmarkVariant;
import net.vampirestudios.geogenesis_dimensions.structure.PlacementGroup;
import net.vampirestudios.geogenesis_dimensions.structure.StructurePalette;
import net.vampirestudios.geogenesis_dimensions.structure.TemplateBuilder;
import net.vampirestudios.geogenesis_dimensions.structure.TerrainAdaptation;

import java.util.List;

import static net.vampirestudios.geogenesis_dimensions.structure.StructureBlocks.*;

/**
 * Astral Orrery / Planar Observatory (Tech 4-5 / LUCID / SPACE_LIKE):
 * domed circular observatory housing concentric copper, gold, and amethyst planetary rings.
 */
public final class AstralOrreryStructure {

	public static final LandmarkDefinition DEFINITION = LandmarkDefinition.of(
			"astral_orrery", "civilizations/astral_orreries", PlacementGroup.CIVILIZATION_ARCANE, 4, 30,
			TerrainAdaptation.BEARD_BOX,
			List.of(
					LandmarkVariant.of("", 1, AstralOrreryStructure::buildAstralOrreryNbt)
			)
	);

	private AstralOrreryStructure() {}

	private static byte[] buildAstralOrreryNbt(StructurePalette p) {
		TemplateBuilder t = new TemplateBuilder(15, 14, 15);
		int cx = 7;
		int cz = 7;

		// Circular inlaid stone star-chart floor (y=0..1).
		for (int x = 0; x < 15; x++) {
			for (int z = 0; z < 15; z++) {
				double d = Math.hypot(x - cx, z - cz);
				if (d <= 7.2) {
					t.set(x, 0, z, p.foundation(x, 0, z));
					boolean ringInlay = Math.abs(d - 3.5) < 0.55 || Math.abs(d - 6.0) < 0.55;
					t.set(x, 1, z, ringInlay ? p.accentChiseled() : p.floor(x, 1, z));
				}
			}
		}

		// Columned drum (y=2..6) and hemispherical glass celestial dome (y=7..13).
		for (int y = 2; y <= 13; y++) {
			for (int x = 0; x < 15; x++) {
				for (int z = 0; z < 15; z++) {
					if (y <= 6) {
						double d = Math.hypot(x - cx, z - cz);
						if (d >= 5.6 && d <= 6.7) {
							boolean pillar = Math.abs(x - cx) <= 1 || Math.abs(z - cz) <= 1 || Math.abs(Math.abs(x - cx) - Math.abs(z - cz)) <= 1;
							t.set(x, y, z, pillar ? p.accentPolished() : vanillaBlock("glass"));
						} else if (d < 5.6) {
							t.set(x, y, z, AIR);
						}
					} else {
						double dist = Math.sqrt((x - cx) * (x - cx) + (y - 6.0) * (y - 6.0) + (z - cz) * (z - cz));
						if (dist < 5.4) {
							t.set(x, y, z, AIR);
						} else if (dist <= 6.5) {
							boolean rib = (x == cx || z == cz);
							t.set(x, y, z, rib ? p.accentPolished() : vanillaBlock("glass"));
						}
					}
				}
			}
		}
		// Four grand cardinal arched doorways.
		t.clear(6, 2, 0, 8, 4, 2);
		t.clear(6, 2, 12, 8, 4, 14);
		t.clear(0, 2, 6, 2, 4, 8);
		t.clear(12, 2, 6, 14, 4, 8);

		// Suspended concentric planetary orrery rings around a glowing star core!
		t.set(cx, 2, cz, p.accentChiseled());
		t.set(cx, 6, cz, vanillaBlock("sea_lantern"));
		t.set(cx, 7, cz, vanillaBlock("gold_block"));
		t.set(cx, 8, cz, vanillaBlock("sea_lantern"));
		for (int x = 4; x <= 10; x++) {
			for (int z = 4; z <= 10; z++) {
				double d = Math.hypot(x - cx, z - cz);
				if (d >= 2.5 && d <= 3.3) {
					t.set(x, 7, z, ((x + z) % 2 == 0) ? vanillaBlock("copper_block") : vanillaBlock("amethyst_block"));
				}
			}
		}
		// Tilted vertical meridian arc.
		t.set(cx, 10, cz - 2, vanillaBlock("gold_block"));
		t.set(cx, 10, cz + 2, vanillaBlock("gold_block"));
		t.set(cx - 2, 4, cz, vanillaBlock("amethyst_block"));
		t.set(cx + 2, 10, cz, vanillaBlock("amethyst_block"));
		t.set(cx, 13, cz, vanillaBlock("amethyst_block"));

		// Cartography & astronomical study stations around the rim.
		t.set(4, 2, 4, vanillaBlock("cartography_table"));
		t.set(10, 2, 4, facing("lectern", "south"));
		t.set(4, 2, 10, vanillaBlock("bookshelf"));
		t.set(4, 3, 10, candles(3, true));
		t.setChest(10, 2, 10, "north", "minecraft:chests/end_city_treasure");
		t.setChest(5, 2, 11, "north", p.explorerMapLoot());
		return t.build();
	}
}
