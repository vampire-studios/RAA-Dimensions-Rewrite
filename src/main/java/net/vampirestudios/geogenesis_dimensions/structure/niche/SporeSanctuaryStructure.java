package net.vampirestudios.geogenesis_dimensions.structure.niche;

import net.vampirestudios.geogenesis_dimensions.structure.LandmarkDefinition;
import net.vampirestudios.geogenesis_dimensions.structure.LandmarkVariant;
import net.vampirestudios.geogenesis_dimensions.structure.PlacementGroup;
import net.vampirestudios.geogenesis_dimensions.structure.StructurePalette;
import net.vampirestudios.geogenesis_dimensions.structure.TemplateBuilder;
import net.vampirestudios.geogenesis_dimensions.structure.TerrainAdaptation;

import java.util.List;

import static net.vampirestudios.geogenesis_dimensions.structure.StructureBlocks.*;

/** Fungal Spore Sanctuary: bioluminescent stone-and-shroomlight grove shrine for fungal & luminous forests. */
public final class SporeSanctuaryStructure {

	public static final LandmarkDefinition DEFINITION = LandmarkDefinition.of(
			"spore_sanctuary", "niche/spore_sanctuaries", PlacementGroup.WETLAND_FOREST, 5, 24,
			TerrainAdaptation.BEARD_THIN,
			List.of(
					LandmarkVariant.of("", 1, SporeSanctuaryStructure::buildSporeSanctuaryNbt)
			)
	);

	private SporeSanctuaryStructure() {}

	private static byte[] buildSporeSanctuaryNbt(StructurePalette p) {
		TemplateBuilder t = new TemplateBuilder(13, 12, 13);
		int cx = 6;
		int cz = 6;

		// Circular moss-and-stone sanctuary ring.
		for (int x = 0; x < 13; x++) {
			for (int z = 0; z < 13; z++) {
				double d = Math.hypot(x - cx, z - cz);
				if (d <= 6.0) {
					t.set(x, 0, z, d <= 3.0 ? p.floor(x, 0, z) : vanillaBlock("moss_block"));
				}
			}
		}

		// Giant glowing sacred mushroom canopy towering over the altar.
		t.fill(cx, 1, cz, cx, 7, cz, vanillaBlock("mushroom_stem"));
		for (int dx = -3; dx <= 3; dx++) {
			for (int dz = -3; dz <= 3; dz++) {
				double d = Math.hypot(dx, dz);
				if (d > 3.5) continue;
				if (d <= 2.3) {
					t.set(cx + dx, 9, cz + dz, vanillaBlock("warped_wart_block"));
					if (d <= 1.5 && (dx != 0 || dz != 0)) {
						t.set(cx + dx, 8, cz + dz, vanillaBlock("shroomlight"));
					}
				} else {
					t.set(cx + dx, 8, cz + dz, vanillaBlock("warped_wart_block"));
				}
			}
		}
		t.fill(cx - 1, 10, cz - 1, cx + 1, 10, cz + 1, vanillaBlock("warped_wart_block"));
		t.set(cx, 11, cz, vanillaBlock("shroomlight"));
		t.set(cx, 7, cz - 2, vanillaBlock("spore_blossom"));
		t.set(cx, 7, cz + 2, vanillaBlock("spore_blossom"));

		// Four surrounding carved sanctuary pillars & offering altar.
		for (int[] pillar : new int[][] {{2, 2}, {10, 2}, {2, 10}, {10, 10}}) {
			t.fill(pillar[0], 1, pillar[1], pillar[0], 4, pillar[1], p.accentPolished());
			t.set(pillar[0], 5, pillar[1], vanillaBlock("shroomlight"));
		}
		t.set(5, 1, 5, vanillaBlock("potted_red_mushroom"));
		t.set(7, 1, 5, vanillaBlock("potted_brown_mushroom"));
		t.setChest(6, 1, 3, "south", p.loreLoot());
		t.setBarrel(6, 1, 9, p.survivalLoot());
		return t.build();
	}
}
