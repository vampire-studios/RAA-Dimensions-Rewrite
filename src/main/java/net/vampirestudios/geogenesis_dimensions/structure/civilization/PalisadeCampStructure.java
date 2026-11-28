package net.vampirestudios.geogenesis_dimensions.structure.civilization;

import net.vampirestudios.geogenesis_dimensions.structure.LandmarkDefinition;
import net.vampirestudios.geogenesis_dimensions.structure.LandmarkVariant;
import net.vampirestudios.geogenesis_dimensions.structure.PlacementGroup;
import net.vampirestudios.geogenesis_dimensions.structure.StructurePalette;
import net.vampirestudios.geogenesis_dimensions.structure.TemplateBuilder;
import net.vampirestudios.geogenesis_dimensions.structure.TerrainAdaptation;

import java.util.List;

import static net.vampirestudios.geogenesis_dimensions.structure.LandmarkShapes.*;
import static net.vampirestudios.geogenesis_dimensions.structure.StructureBlocks.*;

/** Palisade Camp (Tech 1-2): timber-walled frontier stockade with watch platform, tent, and garrison chest. */
public final class PalisadeCampStructure {

	public static final LandmarkDefinition DEFINITION = LandmarkDefinition.of(
			"palisade_camp", "civilizations/palisade_camps", PlacementGroup.CIVILIZATION_FRONTIER, 4, 28,
			TerrainAdaptation.BEARD_BOX,
			List.of(
					LandmarkVariant.of("", 1, PalisadeCampStructure::buildPalisadeCampNbt)
			)
	);

	private PalisadeCampStructure() {}

	private static byte[] buildPalisadeCampNbt(StructurePalette p) {
		TemplateBuilder t = new TemplateBuilder(15, 9, 15);
		t.fill(0, 0, 0, 14, 0, 14, p::foundation);
		t.fill(1, 0, 1, 13, 0, 13, p::floor);

		// Sharpened log palisade wall around perimeter with a north gateway.
		for (int x = 0; x < 15; x++) {
			for (int z = 0; z < 15; z++) {
				boolean edge = x == 0 || x == 14 || z == 0 || z == 14;
				if (!edge) continue;
				if (z == 0 && x >= 6 && x <= 8) continue;
				int h = ((x + z) % 2 == 0) ? 4 : 3;
				t.fill(x, 1, z, x, h, z, p.log("y"));
				if (h == 4) t.set(x, 5, z, p.fence(false, false, false, false));
			}
		}
		// Timber gatehouse arch on the north wall.
		t.fill(5, 1, 0, 5, 6, 0, p.log("y"));
		t.fill(9, 1, 0, 9, 6, 0, p.log("y"));
		t.fill(5, 5, 0, 9, 5, 0, p.strippedLog("x"));
		t.set(7, 4, 0, lantern(true));

		// Corner watchtower platform in the south-east corner.
		t.fill(10, 4, 10, 13, 4, 13, p.planks());
		for (int[] post : new int[][] {{10, 10}, {13, 10}, {10, 13}, {13, 13}}) {
			t.fill(post[0], 1, post[1], post[0], 7, post[1], p.log("y"));
		}
		t.fill(10, 8, 10, 13, 8, 13, p.woodSlab("bottom"));
		for (int y = 1; y <= 4; y++) t.set(10, y, 11, ladder("west"));

		// Interior tent, campfire, hay target, and armory cache.
		buildTent(t, p, 2, 8, p.textileColor(), "east");
		t.placeStrawBed(3, 1, 9, "south");
		t.set(7, 1, 7, campfire(true));
		t.set(3, 1, 3, vanillaBlock("hay_block", "axis", "y"));
		t.set(3, 2, 3, vanillaBlock("target"));
		t.setBarrel(11, 1, 3, "minecraft:chests/village/village_fletcher");
		t.setChest(12, 1, 3, "south", "minecraft:chests/pillager_outpost");
		t.set(12, 5, 12, lantern(false));
		return t.build();
	}
}
