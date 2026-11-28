package net.vampirestudios.geogenesis_dimensions.structure.megastructure;

import net.vampirestudios.geogenesis_dimensions.structure.LandmarkDefinition;
import net.vampirestudios.geogenesis_dimensions.structure.LandmarkVariant;
import net.vampirestudios.geogenesis_dimensions.structure.PlacementGroup;
import net.vampirestudios.geogenesis_dimensions.structure.StructurePalette;
import net.vampirestudios.geogenesis_dimensions.structure.TemplateBuilder;
import net.vampirestudios.geogenesis_dimensions.structure.TerrainAdaptation;

import java.util.List;

import static net.vampirestudios.geogenesis_dimensions.structure.StructureBlocks.*;

/**
 * Fluorescent Dead-Mall Atrium: a bright, two-storey indoor concourse courtyard featuring a
 * central terraced fountain, corner azalea planters, grand staircase ascending to a glass-railed
 * mezzanine balcony, silent kiosk stalls, and hidden caches.
 */
public final class FluorescentAtriumStructure {

	private FluorescentAtriumStructure() {}

	public static LandmarkDefinition forStorey(int storey, int startY) {
		int totalHeight = storey >= 16 ? 16 : Math.min(24, Math.max(16, storey * 2));
		int mezzY = Math.min(8, totalHeight - 7);
		return LandmarkDefinition.of(
				"mega_fluorescent_atrium", "megastructure/fluorescent_atria", PlacementGroup.MEGASTRUCTURE, 5, 28,
				TerrainAdaptation.NONE, "underground_structures", null, startY,
				List.of(LandmarkVariant.of("", 1, p -> buildAtriumNbt(p, totalHeight, mezzY)))
		);
	}

	private static byte[] buildAtriumNbt(StructurePalette p, int totalHeight, int mezzY) {
		TemplateBuilder t = new TemplateBuilder(17, totalHeight, 17);

		// Bright dead-mall concourse shell: polished diorite floors, terracotta storefronts, calcite ceiling.
		t.fill(0, 0, 0, 16, totalHeight - 1, 16, vanillaBlock("terracotta"));
		t.clear(1, 1, 1, 15, totalHeight - 2, 15);
		t.fill(1, 0, 1, 15, 0, 15, vanillaBlock("polished_diorite"));
		t.fill(1, totalHeight - 1, 1, 15, totalHeight - 1, 15, vanillaBlock("calcite"));

		// Skylight-style bright fluorescent ceiling panel grid.
		for (int x : new int[] {4, 8, 12}) {
			for (int z : new int[] {4, 8, 12}) {
				t.set(x, totalHeight - 1, z, vanillaBlock("pearlescent_froglight"));
			}
		}

		// Ground-floor wide mall concourse entries on all 4 sides.
		t.clear(7, 1, 0, 9, 4, 0);
		t.clear(7, 1, 16, 9, 4, 16);
		t.clear(0, 1, 7, 0, 4, 9);
		t.clear(16, 1, 7, 16, 4, 9);

		// Central terraced fountain basin (x=6..10, z=6..10).
		t.fill(6, 1, 6, 10, 1, 10, vanillaBlock("smooth_quartz"));
		t.fill(7, 1, 7, 9, 1, 9, water());
		t.set(8, 1, 8, vanillaBlock("quartz_pillar", "axis", "y"));
		t.set(8, 2, 8, vanillaBlock("quartz_pillar", "axis", "y"));
		t.set(8, 3, 8, vanillaBlock("sea_lantern"));

		// Four corner moss & azalea mall planters with oak benches.
		for (int[] c : new int[][] {{2, 2}, {14, 2}, {2, 14}, {14, 14}}) {
			t.set(c[0], 1, c[1], vanillaBlock("moss_block"));
			t.set(c[0], 2, c[1], vanillaBlock("flowering_azalea"));
		}

		// Wrap-around upper mezzanine balcony at mezzY with glass railing!
		t.fill(1, mezzY, 1, 15, mezzY, 3, vanillaBlock("smooth_quartz"));
		t.fill(1, mezzY, 13, 15, mezzY, 15, vanillaBlock("smooth_quartz"));
		t.fill(1, mezzY, 4, 3, mezzY, 12, vanillaBlock("smooth_quartz"));
		t.fill(13, mezzY, 4, 15, mezzY, 12, vanillaBlock("smooth_quartz"));

		// Mezzanine perimeter glass-pane railings.
		for (int x = 3; x <= 13; x++) {
			t.set(x, mezzY + 1, 3, vanillaBlock("glass_pane"));
			t.set(x, mezzY + 1, 13, vanillaBlock("glass_pane"));
		}
		for (int z = 4; z <= 12; z++) {
			t.set(3, mezzY + 1, z, vanillaBlock("glass_pane"));
			t.set(13, mezzY + 1, z, vanillaBlock("glass_pane"));
		}

		// Upper mezzanine doorways on north/south/east/west (aligned to upper floor when storey == mezzY).
		t.clear(7, mezzY + 1, 0, 9, mezzY + 3, 0);
		t.clear(7, mezzY + 1, 16, 9, mezzY + 3, 16);
		t.clear(0, mezzY + 1, 7, 0, mezzY + 3, 9);
		t.clear(16, mezzY + 1, 7, 16, mezzY + 3, 9);

		// Grand escalator-style staircase climbing the south-east side from y=1 up to mezzY.
		for (int step = 1; step <= mezzY; step++) {
			int sz = 12 - step;
			if (sz < 4) break;
			t.fill(14, step, sz, 15, step, sz, vanillaBlock("quartz_stairs", "facing", "north", "half", "bottom"));
			t.clear(14, step + 1, sz, 15, Math.min(totalHeight - 2, step + 4), sz);
		}
		// Clear railing entry at top of stair.
		t.clear(13, mezzY + 1, 3, 15, mezzY + 3, 4);

		// Silent mall kiosk stalls on the mezzanine with loot chests.
		t.fill(1, mezzY + 1, 1, 2, mezzY + 1, 2, vanillaBlock("stripped_birch_log", "axis", "y"));
		t.setChest(2, mezzY + 1, 14, "north", p.survivalLoot());
		t.setChest(14, mezzY + 1, 14, "north", p.loreLoot());
		t.setBarrel(2, 1, 4, p.survivalLoot());
		return t.build();
	}
}
