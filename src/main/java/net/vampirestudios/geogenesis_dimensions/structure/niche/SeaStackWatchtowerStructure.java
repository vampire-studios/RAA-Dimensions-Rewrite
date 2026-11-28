package net.vampirestudios.geogenesis_dimensions.structure.niche;

import net.vampirestudios.geogenesis_dimensions.structure.LandmarkDefinition;
import net.vampirestudios.geogenesis_dimensions.structure.LandmarkVariant;
import net.vampirestudios.geogenesis_dimensions.structure.PlacementGroup;
import net.vampirestudios.geogenesis_dimensions.structure.StructurePalette;
import net.vampirestudios.geogenesis_dimensions.structure.TemplateBuilder;
import net.vampirestudios.geogenesis_dimensions.structure.TerrainAdaptation;

import java.util.List;

import static net.vampirestudios.geogenesis_dimensions.structure.StructureBlocks.*;

/** Sea-Stack Watchtower: a tall ocean pillar rising from the seabed topped by a fortified stone beacon tower. */
public final class SeaStackWatchtowerStructure {

	public static final LandmarkDefinition DEFINITION = LandmarkDefinition.of(
			"sea_stack_watchtower", "niche/sea_stack_watchtowers", PlacementGroup.OCEANIC, 4, 24,
			TerrainAdaptation.BEARD_THIN,
			List.of(
					LandmarkVariant.of("", 1, SeaStackWatchtowerStructure::buildSeaStackTowerNbt)
			)
	);

	private SeaStackWatchtowerStructure() {}

	private static byte[] buildSeaStackTowerNbt(StructurePalette p) {
		TemplateBuilder t = new TemplateBuilder(11, 26, 11);
		int cx = 5;
		int cz = 5;

		// Natural-looking tapered stone sea-stack rising y=0..14 from the ocean floor.
		for (int y = 0; y <= 14; y++) {
			double radius = y <= 4 ? 4.8 : (y <= 10 ? 4.0 : 4.4);
			for (int x = 0; x < 11; x++) {
				for (int z = 0; z < 11; z++) {
					double jitter = (StructurePalette.pattern(x, y, z, 5) - 2) * 0.25;
					if (Math.hypot(x - cx, z - cz) <= radius + jitter) {
						t.set(x, y, z, y == 14 ? p.floor(x, y, z) : p.foundation(x, y, z));
					}
				}
			}
		}

		// Watchtower perched atop the stack (y=15..24).
		t.fill(2, 15, 2, 8, 22, 8, p::wall);
		t.clear(3, 15, 3, 7, 21, 7);
		for (int[] corner : new int[][] {{2, 2}, {8, 2}, {2, 8}, {8, 8}}) {
			t.fill(corner[0], 15, corner[1], corner[0], 23, corner[1], p.accentPolished());
		}
		// Doorway + wooden climbable dock ladder down the side.
		t.clear(5, 15, 2, 5, 17, 2);
		t.setDoor(5, 15, 2, half -> p.door("south", half, "left"));
		for (int y = 1; y <= 14; y++) {
			t.set(5, y, 1, p.bricks());
			t.set(5, y, 0, ladder("north"));
		}
		// Interior intermediate floor + ladder to roof.
		t.fill(3, 18, 3, 7, 18, 7, p.planks());
		t.clear(7, 18, 5, 7, 18, 5);
		for (int y = 15; y <= 22; y++) t.set(7, y, 5, ladder("west"));

		// Windows, battlement roof, and signal beacon brazier.
		t.set(2, 20, 5, ironBars());
		t.set(8, 20, 5, ironBars());
		t.set(5, 20, 8, ironBars());
		t.fill(2, 22, 2, 8, 22, 8, p.polished());
		for (int i = 2; i <= 8; i += 2) {
			t.set(i, 23, 2, p.bricks());
			t.set(i, 23, 8, p.bricks());
			t.set(2, 23, i, p.bricks());
			t.set(8, 23, i, p.bricks());
		}
		t.set(5, 23, 5, p.accentChiseled());
		t.set(5, 24, 5, campfire(true));
		t.set(5, 25, 5, lantern(false));

		t.setChest(4, 15, 7, "north", "minecraft:chests/pillager_outpost");
		t.setBarrel(6, 15, 7, "minecraft:chests/shipwreck_supply");
		t.setBed(3, 19, 3, "east", p.textileColor());
		return t.build();
	}
}
