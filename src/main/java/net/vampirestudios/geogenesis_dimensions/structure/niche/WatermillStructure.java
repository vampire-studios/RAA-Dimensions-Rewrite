package net.vampirestudios.geogenesis_dimensions.structure.niche;

import net.vampirestudios.geogenesis_dimensions.structure.LandmarkDefinition;
import net.vampirestudios.geogenesis_dimensions.structure.LandmarkVariant;
import net.vampirestudios.geogenesis_dimensions.structure.PlacementGroup;
import net.vampirestudios.geogenesis_dimensions.structure.StructurePalette;
import net.vampirestudios.geogenesis_dimensions.structure.TemplateBuilder;
import net.vampirestudios.geogenesis_dimensions.structure.TerrainAdaptation;

import java.util.List;

import static net.vampirestudios.geogenesis_dimensions.structure.StructureBlocks.*;

/** Riverside Watermill: stone-and-timber millhouse with a side wooden paddlewheel and grain loft. */
public final class WatermillStructure {

	public static final LandmarkDefinition DEFINITION = LandmarkDefinition.of(
			"watermill", "niche/watermills", PlacementGroup.COASTAL_RIVER, 4, 24,
			TerrainAdaptation.BEARD_BOX,
			List.of(
					LandmarkVariant.of("", 1, WatermillStructure::buildWatermillNbt)
			)
	);

	private WatermillStructure() {}

	private static byte[] buildWatermillNbt(StructurePalette p) {
		TemplateBuilder t = new TemplateBuilder(13, 12, 11);
		// Millhouse stone base (x=3..11, z=1..9) + millrace water channel on west side (x=0..2).
		t.fill(0, 0, 0, 12, 0, 10, p::foundation);
		t.fill(1, 0, 0, 2, 0, 10, p.accentBricks());
		t.fill(1, 1, 0, 2, 1, 10, water());

		// Stone ground storey (y=1..4) and timber upper loft (y=5..7).
		t.fill(3, 1, 1, 11, 1, 9, p::floor);
		t.fill(3, 2, 1, 11, 4, 9, p::wall);
		t.clear(4, 2, 2, 10, 4, 8);
		t.fill(3, 5, 1, 11, 7, 9, p.planks());
		t.clear(4, 5, 2, 10, 7, 8);
		for (int[] corner : new int[][] {{3, 1}, {11, 1}, {3, 9}, {11, 9}}) {
			t.fill(corner[0], 2, corner[1], corner[0], 7, corner[1], p.log("y"));
		}
		// Doorway & windows.
		t.clear(7, 2, 1, 7, 3, 1);
		t.setDoor(7, 2, 1, half -> p.door("south", half, "left"));
		t.set(11, 3, 5, vanillaBlock("glass"));
		t.set(7, 6, 1, vanillaBlock("glass"));
		t.set(7, 6, 9, vanillaBlock("glass"));

		// Loft floor + ladder.
		t.fill(4, 5, 2, 10, 5, 8, p.planks());
		t.clear(9, 5, 7, 9, 5, 7);
		for (int y = 2; y <= 6; y++) t.set(9, y, 7, ladder("north"));

		// Pitched gable roof (y=8..11).
		for (int x = 2; x <= 12; x++) {
			t.set(x, 8, 0, p.woodStairs("south", "bottom"));
			t.set(x, 8, 10, p.woodStairs("north", "bottom"));
			t.set(x, 8, 1, p.planks());
			t.set(x, 8, 9, p.planks());
			t.set(x, 9, 2, p.woodStairs("south", "bottom"));
			t.set(x, 9, 8, p.woodStairs("north", "bottom"));
			t.fill(x, 9, 3, x, 9, 7, p.planks());
			t.set(x, 10, 3, p.woodStairs("south", "bottom"));
			t.set(x, 10, 7, p.woodStairs("north", "bottom"));
			t.fill(x, 10, 4, x, 10, 6, p.planks());
			t.set(x, 11, 5, p.woodSlab("bottom"));
		}

		// External wooden waterwheel on the west wall (x=2, centered at y=4, z=5).
		t.set(2, 4, 5, p.strippedLog("x"));
		t.set(3, 4, 5, p.strippedLog("x"));
		for (int dy = -2; dy <= 2; dy++) {
			for (int dz = -2; dz <= 2; dz++) {
				int distSq = dy * dy + dz * dz;
				if (distSq >= 3 && distSq <= 6) {
					t.set(2, 4 + dy, 5 + dz, (dy == 0 || dz == 0) ? p.planks() : p.fence(false, false, false, false));
				}
			}
		}

		// Millstones, hay bales, barrels, and grain loot.
		t.fill(5, 2, 5, 6, 2, 6, p.polishedSlab("bottom"));
		t.set(5, 3, 5, vanillaBlock("grindstone", "face", "floor", "facing", "east"));
		t.set(4, 2, 8, vanillaBlock("hay_block", "axis", "y"));
		t.set(5, 2, 8, vanillaBlock("hay_block", "axis", "y"));
		t.set(4, 3, 8, vanillaBlock("hay_block", "axis", "y"));
		t.setBarrel(10, 2, 3, "minecraft:chests/village/village_plains_house");
		t.setChest(10, 2, 4, "west", "minecraft:chests/village/village_plains_house");
		t.set(5, 6, 5, vanillaBlock("hay_block", "axis", "y"));
		t.set(7, 4, 5, lantern(true));
		return t.build();
	}
}
