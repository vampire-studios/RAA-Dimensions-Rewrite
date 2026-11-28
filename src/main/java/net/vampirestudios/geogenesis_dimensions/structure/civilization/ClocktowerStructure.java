package net.vampirestudios.geogenesis_dimensions.structure.civilization;

import net.vampirestudios.geogenesis_dimensions.structure.LandmarkDefinition;
import net.vampirestudios.geogenesis_dimensions.structure.LandmarkVariant;
import net.vampirestudios.geogenesis_dimensions.structure.PlacementGroup;
import net.vampirestudios.geogenesis_dimensions.structure.StructurePalette;
import net.vampirestudios.geogenesis_dimensions.structure.TemplateBuilder;
import net.vampirestudios.geogenesis_dimensions.structure.TerrainAdaptation;

import java.util.List;

import static net.vampirestudios.geogenesis_dimensions.structure.StructureBlocks.*;

/** Civic Clocktower (Tech 3): tall square stone belfry with four framed dial faces and an upper bell spire. */
public final class ClocktowerStructure {

	public static final LandmarkDefinition DEFINITION = LandmarkDefinition.of(
			"clocktower", "civilizations/clocktowers", PlacementGroup.CIVILIZATION_CENTER, 3, 24,
			TerrainAdaptation.BEARD_BOX,
			List.of(
					LandmarkVariant.of("", 1, ClocktowerStructure::buildClocktowerNbt)
			)
	);

	private ClocktowerStructure() {}

	private static byte[] buildClocktowerNbt(StructurePalette p) {
		TemplateBuilder t = new TemplateBuilder(9, 23, 9);
		// Broad stepped base plinth (y=0..1).
		t.fill(0, 0, 0, 8, 0, 8, p::foundation);
		t.fill(1, 1, 1, 7, 1, 7, p::floor);

		// Main square masonry tower shaft (x=1..7, z=1..7, y=2..16).
		t.fill(1, 2, 1, 7, 16, 7, p::wall);
		t.clear(2, 2, 2, 6, 15, 6);
		for (int[] corner : new int[][] {{1, 1}, {7, 1}, {1, 7}, {7, 7}}) {
			t.fill(corner[0], 2, corner[1], corner[0], 17, corner[1], p.accentPolished());
		}

		// Ground arch doorway & interior floors + vertical ladder.
		t.clear(4, 2, 1, 4, 4, 1);
		t.setDoor(4, 2, 1, half -> p.door("south", half, "left"));
		for (int floorY : new int[] {6, 11, 16}) {
			t.fill(2, floorY, 2, 6, floorY, 6, p.planks());
		}
		for (int y = 2; y <= 17; y++) t.set(6, y, 4, ladder("west"));

		// Four-sided glowing framed clock faces at y=12..14!
		for (int dy = 12; dy <= 14; dy++) {
			for (int d = 3; d <= 5; d++) {
				boolean center = (dy == 13 && d == 4);
				boolean hand = (dy == 14 && d == 4) || (dy == 13 && d == 5);
				var faceBlock = center ? vanillaBlock("gold_block")
						: (hand ? p.accentPolished() : vanillaBlock("glowstone"));
				t.set(d, dy, 1, faceBlock);
				t.set(d, dy, 7, faceBlock);
				t.set(1, dy, d, faceBlock);
				t.set(7, dy, d, faceBlock);
			}
		}

		// Open belfry chamber (y=17..19) & pyramidal spire roof (y=20..22).
		t.clear(2, 17, 2, 6, 19, 6);
		for (int[] corner : new int[][] {{2, 2}, {6, 2}, {2, 6}, {6, 6}}) {
			t.fill(corner[0], 17, corner[1], corner[0], 19, corner[1], p.accentPolished());
		}
		t.set(4, 19, 4, bell("ceiling", "north"));
		t.fill(1, 20, 1, 7, 20, 7, p.accentBricks());
		t.fill(2, 21, 2, 6, 21, 6, p.bricks());
		t.fill(3, 22, 3, 5, 22, 5, p.accentPolished());
		t.set(4, 22, 4, lantern(false));

		// Clockmaker supplies at ground & mechanism levels.
		t.set(2, 2, 5, vanillaBlock("crafting_table"));
		t.setChest(2, 2, 6, "north", "minecraft:chests/village/village_cartographer");
		t.set(4, 7, 4, vanillaBlock("copper_block"));
		t.set(4, 12, 4, vanillaBlock("copper_block"));
		t.set(4, 5, 4, lantern(true));
		return t.build();
	}
}
