package net.vampirestudios.geogenesis_dimensions.structure.niche;

import net.vampirestudios.geogenesis_dimensions.structure.LandmarkDefinition;
import net.vampirestudios.geogenesis_dimensions.structure.LandmarkVariant;
import net.vampirestudios.geogenesis_dimensions.structure.PlacementGroup;
import net.vampirestudios.geogenesis_dimensions.structure.StructurePalette;
import net.vampirestudios.geogenesis_dimensions.structure.TemplateBuilder;
import net.vampirestudios.geogenesis_dimensions.structure.TerrainAdaptation;

import java.util.List;

import static net.vampirestudios.geogenesis_dimensions.structure.StructureBlocks.*;

/** Astral Sundial: broad inlaid stone dial with a soaring diagonal copper-and-gold gnomon. */
public final class AstralSundialStructure {

	public static final LandmarkDefinition DEFINITION = LandmarkDefinition.of(
			"astral_sundial", "niche/astral_sundials", PlacementGroup.EXOTIC, 5, 26,
			TerrainAdaptation.BEARD_THIN,
			List.of(
					LandmarkVariant.of("", 1, AstralSundialStructure::buildAstralSundialNbt)
			)
	);

	private AstralSundialStructure() {}

	private static byte[] buildAstralSundialNbt(StructurePalette p) {
		TemplateBuilder t = new TemplateBuilder(15, 12, 15);
		int cx = 7;
		int cz = 7;

		// Circular dial plaza with radial gold/copper hour spokes.
		for (int x = 0; x < 15; x++) {
			for (int z = 0; z < 15; z++) {
				double d = Math.hypot(x - cx, z - cz);
				if (d <= 7.0) {
					boolean rim = d >= 5.8;
					boolean spoke = (x == cx || z == cz || Math.abs(x - cx) == Math.abs(z - cz)) && d >= 2.0 && d <= 5.5;
					t.set(x, 0, z, p.foundation(x, 0, z));
					t.set(x, 1, z, rim ? p.accentPolished()
							: (spoke ? vanillaBlock("copper_block") : p.floor(x, 1, z)));
				}
			}
		}

		// Eight carved zodiac hour pillars around the dial perimeter.
		for (int[] h : new int[][] {{7, 1}, {11, 3}, {13, 7}, {11, 11}, {7, 13}, {3, 11}, {1, 7}, {3, 3}}) {
			t.fill(h[0], 2, h[1], h[0], 3, h[1], p.accentChiseled());
			t.set(h[0], 4, h[1], ((h[0] + h[1]) % 4 == 0) ? vanillaBlock("sea_lantern") : p.polishedSlab("bottom"));
		}

		// Slanted gnomon fin climbing from south-center toward the north sky!
		for (int i = 0; i < 8; i++) {
			int z = 10 - i;
			int y = 2 + i;
			t.set(cx, y, z, (i % 2 == 0) ? vanillaBlock("gold_block") : p.accentPolished());
			if (i >= 1 && i <= 6) {
				t.set(cx, y - 1, z, vanillaBlock("copper_block"));
			}
		}
		t.set(cx, 10, 3, vanillaBlock("amethyst_block"));
		t.set(cx, 11, 3, vanillaBlock("amethyst_cluster", "facing", "up", "waterlogged", "false"));

		t.setChest(cx, 2, 11, "north", p.explorerMapLoot());
		t.set(6, 2, 7, facing("lectern", "west"));
		return t.build();
	}
}
