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
 * Brutalist concrete-and-iron fire-escape stairwell connecting two storeys of a
 * {@code MEGASTRUCTURE} world regardless of whether the dimension uses 8-, 12-, 16-, or 20-block
 * storeys.
 */
public final class EmergencyStairwellStructure {

	/** 24-step clockwise ring around the central 3x3 pier inside an 11x11 shaft. */
	private static final int[][] RING = {
			{2, 2}, {3, 2}, {4, 2}, {5, 2}, {6, 2}, {7, 2}, {8, 2},
			{8, 3}, {8, 4}, {8, 5}, {8, 6}, {8, 7}, {8, 8},
			{7, 8}, {6, 8}, {5, 8}, {4, 8}, {3, 8}, {2, 8},
			{2, 7}, {2, 6}, {2, 5}, {2, 4}, {2, 3}
	};

	private EmergencyStairwellStructure() {}

	public static LandmarkDefinition forStorey(int storey, int startY) {
		int totalHeight = Math.min(44, storey * 2);
		return LandmarkDefinition.of(
				"mega_emergency_stairwell", "megastructure/emergency_stairwells", PlacementGroup.MEGASTRUCTURE, 7, 22,
				TerrainAdaptation.NONE, "underground_structures", null, startY,
				List.of(LandmarkVariant.of("", 1, p -> buildStairwellNbt(p, storey, totalHeight)))
		);
	}

	private static byte[] buildStairwellNbt(StructurePalette p, int storey, int totalHeight) {
		TemplateBuilder t = new TemplateBuilder(11, totalHeight, 11);

		// Enclosed concrete box with hollow core.
		t.fill(0, 0, 0, 10, totalHeight - 1, 10, vanillaBlock("light_gray_concrete"));
		t.clear(1, 1, 1, 9, totalHeight - 2, 9);
		t.fill(1, 0, 1, 9, 0, 9, vanillaBlock("gray_concrete"));
		t.fill(1, totalHeight - 1, 1, 9, totalHeight - 1, 9, vanillaBlock("smooth_stone"));

		// Central reinforced pier (x=4..6, z=4..6) rising through both storeys.
		t.fill(4, 1, 4, 6, totalHeight - 2, 6, vanillaBlock("polished_andesite"));

		// Continuous wide spiral stair climbing 1 block per ring step from y=1 up to y=storey!
		int steps = Math.min(storey, RING.length - 1);
		for (int i = 0; i < steps; i++) {
			int rx = RING[i][0];
			int rz = RING[i][1];
			int sy = i + 1;
			// Widen each step outward to touch the outer wall for a generous 2-block-wide stair.
			int ox = rx == 2 ? 1 : (rx == 8 ? 9 : rx);
			int oz = rz == 2 ? 1 : (rz == 8 ? 9 : rz);
			t.set(rx, sy, rz, vanillaBlock("smooth_stone_slab", "type", "double", "waterlogged", "false"));
			t.set(ox, sy, oz, vanillaBlock("smooth_stone_slab", "type", "double", "waterlogged", "false"));
			// Keep 3 blocks of headroom above each tread.
			for (int h = 1; h <= 3 && sy + h < totalHeight - 1; h++) {
				t.set(rx, sy + h, rz, AIR);
				t.set(ox, sy + h, oz, AIR);
			}
		}

		// Upper storey landing deck around the exit doorway.
		if (storey < totalHeight - 3) {
			t.fill(1, storey, 1, 9, storey, 3, vanillaBlock("gray_concrete"));
			t.fill(1, storey, 7, 9, storey, 9, vanillaBlock("gray_concrete"));
			t.clear(4, storey + 1, 0, 6, storey + 3, 0);
			t.clear(4, storey + 1, 10, 6, storey + 3, 10);
			t.set(5, storey + 4, 2, vanillaBlock("sea_lantern"));
			t.set(5, storey + 4, 8, vanillaBlock("sea_lantern"));
		}

		// Ground-floor entry doors on north and south walls.
		t.clear(4, 1, 0, 6, 3, 0);
		t.clear(4, 1, 10, 6, 3, 10);

		// Emergency lighting & supply barrels tucked under the lower stairs.
		t.set(5, 5, 2, vanillaBlock("sea_lantern"));
		t.set(5, 5, 8, vanillaBlock("sea_lantern"));
		t.setBarrel(1, 1, 9, p.survivalLoot());
		t.setBarrel(9, 1, 9, p.survivalLoot());
		return t.build();
	}
}
