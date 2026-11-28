package net.vampirestudios.geogenesis_dimensions.structure.civilization;

import net.vampirestudios.geogenesis_dimensions.structure.LandmarkDefinition;
import net.vampirestudios.geogenesis_dimensions.structure.LandmarkVariant;
import net.vampirestudios.geogenesis_dimensions.structure.PlacementGroup;
import net.vampirestudios.geogenesis_dimensions.structure.StructurePalette;
import net.vampirestudios.geogenesis_dimensions.structure.TemplateBuilder;
import net.vampirestudios.geogenesis_dimensions.structure.TerrainAdaptation;

import java.util.List;

import static net.vampirestudios.geogenesis_dimensions.structure.StructureBlocks.*;

/** Signal Bonfire Mound (Tech 1-2): stepped stone earthwork crowned by a blazing frontier signal pyre. */
public final class SignalBonfireStructure {

	public static final LandmarkDefinition DEFINITION = LandmarkDefinition.of(
			"signal_bonfire", "civilizations/signal_bonfires", PlacementGroup.CIVILIZATION_FRONTIER, 5, 20,
			TerrainAdaptation.BEARD_THIN,
			List.of(
					LandmarkVariant.of("", 1, SignalBonfireStructure::buildBonfireMoundNbt)
			)
	);

	private SignalBonfireStructure() {}

	private static byte[] buildBonfireMoundNbt(StructurePalette p) {
		TemplateBuilder t = new TemplateBuilder(11, 10, 11);
		int cx = 5;
		int cz = 5;

		// Three stepped stone-and-earth mound tiers (y=0..3).
		for (int y = 0; y <= 3; y++) {
			double radius = 5.2 - y * 1.05;
			for (int x = 0; x < 11; x++) {
				for (int z = 0; z < 11; z++) {
					if (Math.hypot(x - cx, z - cz) <= radius) {
						t.set(x, y, z, y == 3 ? p.floor(x, y, z) : p.foundation(x, y, z));
					}
				}
			}
		}
		// Stone steps up the north side.
		t.fill(4, 1, 1, 6, 1, 1, p.brickStairs("south", "bottom"));
		t.fill(4, 2, 2, 6, 2, 2, p.brickStairs("south", "bottom"));
		t.fill(4, 3, 3, 6, 3, 3, p.brickStairs("south", "bottom"));

		// Four timber beacon posts around a stacked hay-and-log signal pyre.
		for (int[] corner : new int[][] {{3, 3}, {7, 3}, {3, 7}, {7, 7}}) {
			t.fill(corner[0], 4, corner[1], corner[0], 7, corner[1], p.log("y"));
			t.set(corner[0], 8, corner[1], lantern(false));
		}
		t.fill(4, 4, 4, 6, 4, 6, vanillaBlock("hay_block", "axis", "y"));
		t.set(cx, 5, cz, p.log("y"));
		t.set(cx, 6, cz, vanillaBlock("campfire", "lit", "true", "facing", "north", "signal_fire", "true", "waterlogged", "false"));
		t.set(4, 5, 5, campfire(true));
		t.set(6, 5, 5, campfire(true));

		// Guard cache at the base.
		t.setBarrel(2, 1, 8, "minecraft:chests/village/village_fletcher");
		t.setChest(8, 1, 8, "north", "minecraft:chests/pillager_outpost");
		return t.build();
	}
}
