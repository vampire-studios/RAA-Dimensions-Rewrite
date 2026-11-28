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
 * Multi-storey vertical elevator shaft aligned cleanly to the dimension's {@code MEGASTRUCTURE}
 * storey height: opens landing vestibules on every linked floor with glowing call indicators,
 * a suspended iron-bar lift cage, emergency shaft ladder, and a maintenance supply cache.
 */
public final class ElevatorShaftStructure {

	private ElevatorShaftStructure() {}

	public static LandmarkDefinition forStorey(int storey, int startY) {
		int floors = storey <= 12 ? 3 : 2;
		int totalHeight = Math.min(44, floors * storey);
		return LandmarkDefinition.of(
				"mega_elevator_shaft", "megastructure/elevator_shafts", PlacementGroup.MEGASTRUCTURE, 7, 22,
				TerrainAdaptation.NONE, "underground_structures", null, startY,
				List.of(LandmarkVariant.of("", 1, p -> buildElevatorNbt(p, storey, floors, totalHeight)))
		);
	}

	private static byte[] buildElevatorNbt(StructurePalette p, int storey, int floors, int totalHeight) {
		TemplateBuilder t = new TemplateBuilder(9, totalHeight, 9);

		// Outer concrete/polished shaft enclosure with clear interior hoistway.
		t.fill(0, 0, 0, 8, totalHeight - 1, 8, p::wall);
		t.clear(1, 1, 1, 7, totalHeight - 2, 7);
		t.fill(1, 0, 1, 7, 0, 7, p::floor);
		t.fill(1, totalHeight - 1, 1, 7, totalHeight - 1, 7, p.accentPolished());

		// Inner 3x3 hoistway shaft frame (x=3..5, z=3..5) framed with polished pillars.
		for (int[] corner : new int[][] {{2, 2}, {6, 2}, {2, 6}, {6, 6}}) {
			t.fill(corner[0], 1, corner[1], corner[0], totalHeight - 2, corner[1], p.accentPolished());
		}

		// Emergency maintenance ladder up the back shaft wall (x=4, z=7).
		for (int y = 1; y < totalHeight - 1; y++) {
			t.set(4, y, 7, ladder("north"));
		}

		// Cable rails down the center of the hoistway.
		for (int y = 1; y < totalHeight - 1; y++) {
			t.set(3, y, 4, ironBars());
			t.set(5, y, 4, ironBars());
		}

		// Landing vestibules aligned flush to every storey floor (y = f * storey).
		for (int f = 0; f < floors; f++) {
			int fy = f * storey;
			if (fy + 4 >= totalHeight) break;
			// Floor slab outside the central hoistway pit.
			t.fill(1, fy, 1, 7, fy, 7, p::floor);
			t.clear(3, fy, 3, 5, fy, 5);
			if (fy == 0) {
				t.fill(3, 0, 3, 5, 0, 5, p.accentPolished());
			}
			// Open front landing doorway on the north face (z=0) and side exit on east (x=8).
			t.clear(3, fy + 1, 0, 5, fy + 3, 0);
			t.clear(8, fy + 1, 3, 8, fy + 3, 5);
			// Floor-indicator glowing copper bulbs flanking the elevator doors.
			t.set(2, fy + 3, 1, vanillaBlock("waxed_copper_bulb", "lit", "true"));
			t.set(6, fy + 3, 1, vanillaBlock("waxed_copper_bulb", "lit", "true"));
			t.set(4, fy + 4, 1, vanillaBlock("sea_lantern"));
			// Guardrail iron bars on the back side of the hoistway at each landing.
			t.set(3, fy + 1, 6, ironBars());
			t.set(5, fy + 1, 6, ironBars());
		}

		// Lift car resting at the middle floor (floor 1), with open front doorway and glowing ceiling.
		int carY = Math.min(storey, totalHeight - 6);
		t.fill(3, carY, 3, 5, carY, 5, vanillaBlock("smooth_quartz"));
		t.fill(3, carY + 4, 3, 5, carY + 4, 5, vanillaBlock("polished_andesite"));
		t.set(4, carY + 4, 4, vanillaBlock("sea_lantern"));
		for (int y = carY + 1; y <= carY + 3; y++) {
			t.set(3, y, 5, ironBars());
			t.set(4, y, 5, p.accentPolished());
			t.set(5, y, 5, ironBars());
			t.set(3, y, 3, ironBars());
			t.set(5, y, 3, ironBars());
		}

		// Maintenance stash tucked in the ground-floor corner.
		t.setBarrel(1, 1, 7, p.survivalLoot());
		t.setChest(7, 1, 7, "west", p.loreLoot());
		return t.build();
	}
}
