package net.vampirestudios.geogenesis_dimensions.structure.civilization;

import net.vampirestudios.geogenesis_dimensions.structure.LandmarkDefinition;
import net.vampirestudios.geogenesis_dimensions.structure.LandmarkVariant;
import net.vampirestudios.geogenesis_dimensions.structure.PlacementGroup;
import net.vampirestudios.geogenesis_dimensions.structure.StructurePalette;
import net.vampirestudios.geogenesis_dimensions.structure.TemplateBuilder;
import net.vampirestudios.geogenesis_dimensions.structure.TerrainAdaptation;

import java.util.List;

import static net.vampirestudios.geogenesis_dimensions.structure.StructureBlocks.*;

/** Hunter's Rock Shelter (Tech 1-2): rough stone overhang camp with drying frame, hearth, and frontier cache. */
public final class HunterShelterStructure {

	public static final LandmarkDefinition DEFINITION = LandmarkDefinition.of(
			"hunter_shelter", "civilizations/hunter_shelters", PlacementGroup.CIVILIZATION_FRONTIER, 6, 20,
			TerrainAdaptation.BEARD_THIN,
			List.of(
					LandmarkVariant.of("", 1, HunterShelterStructure::buildHunterShelterNbt)
			)
	);

	private HunterShelterStructure() {}

	private static byte[] buildHunterShelterNbt(StructurePalette p) {
		TemplateBuilder t = new TemplateBuilder(11, 7, 9);
		t.fill(1, 0, 1, 9, 0, 7, p::foundation);
		// Curved rough stone cliff-back wall & overhang along the south and west edges.
		for (int x = 1; x <= 9; x++) {
			t.fill(x, 1, 7, x, 4, 7, p::weathered);
			t.fill(x, 4, 5, x, 5, 7, p::foundation);
			if (x >= 2 && x <= 8) t.set(x, 5, 4, p.brickSlab("bottom"));
		}
		for (int z = 3; z <= 7; z++) {
			t.fill(1, 1, z, 1, 4, z, p::weathered);
		}
		// Timber props supporting the stone overhang.
		t.fill(2, 1, 4, 2, 4, 4, p.log("y"));
		t.fill(8, 1, 4, 8, 4, 4, p.log("y"));

		// Drying rack frame on the open forecourt.
		t.fill(3, 1, 1, 3, 3, 1, p.fence(false, false, false, false));
		t.fill(6, 1, 1, 6, 3, 1, p.fence(false, false, false, false));
		t.fill(3, 3, 1, 6, 3, 1, p.strippedLog("x"));

		// Campfire, straw bedroll, smoker, and hunter's cache.
		t.set(5, 1, 3, campfire(true));
		t.placeStrawBed(3, 1, 5, "east");
		t.set(7, 1, 6, vanillaBlock("smoker", "facing", "north", "lit", "false"));
		t.setBarrel(8, 1, 6, "minecraft:chests/village/village_butcher");
		t.setChest(2, 1, 6, "north", "minecraft:chests/village/village_fletcher");
		t.set(2, 4, 3, lantern(true));
		return t.build();
	}
}
