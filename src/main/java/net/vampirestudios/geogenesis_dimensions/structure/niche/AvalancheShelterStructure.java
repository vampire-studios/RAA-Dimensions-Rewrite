package net.vampirestudios.geogenesis_dimensions.structure.niche;

import net.vampirestudios.geogenesis_dimensions.structure.LandmarkDefinition;
import net.vampirestudios.geogenesis_dimensions.structure.LandmarkVariant;
import net.vampirestudios.geogenesis_dimensions.structure.PlacementGroup;
import net.vampirestudios.geogenesis_dimensions.structure.StructurePalette;
import net.vampirestudios.geogenesis_dimensions.structure.TemplateBuilder;
import net.vampirestudios.geogenesis_dimensions.structure.TerrainAdaptation;

import java.util.List;

import static net.vampirestudios.geogenesis_dimensions.structure.StructureBlocks.*;

/** Avalanche Shelter: stout sloped-roof highland refuge cabin with hearth, bunks, and emergency supplies. */
public final class AvalancheShelterStructure {

	public static final LandmarkDefinition DEFINITION = LandmarkDefinition.of(
			"avalanche_shelter", "niche/avalanche_shelters", PlacementGroup.ALPINE_VOLCANIC, 5, 22,
			TerrainAdaptation.BEARD_BOX,
			List.of(
					LandmarkVariant.of("", 1, AvalancheShelterStructure::buildShelterNbt)
			)
	);

	private AvalancheShelterStructure() {}

	private static byte[] buildShelterNbt(StructurePalette p) {
		TemplateBuilder t = new TemplateBuilder(11, 9, 11);
		// Heavy snow-shedding stone foundation.
		t.fill(0, 0, 0, 10, 0, 10, p::foundation);
		t.fill(1, 0, 1, 9, 0, 9, p.planks());

		// Thick reinforced stone cabin walls.
		t.fill(1, 1, 1, 9, 4, 9, p::wall);
		t.clear(2, 1, 2, 8, 4, 8);
		// Recessed windbreak entrance facing north.
		t.clear(5, 1, 1, 5, 2, 1);
		t.setDoor(5, 1, 1, half -> p.door("south", half, "left"));
		t.set(4, 2, 0, lantern(false));
		t.set(6, 2, 0, p.polishedWallPost());

		// Steep reinforced A-frame roof designed to deflect slides & snow.
		for (int z = 0; z <= 10; z++) {
			t.set(0, 4, z, p.brickStairs("east", "bottom"));
			t.set(10, 4, z, p.brickStairs("west", "bottom"));
			t.set(1, 5, z, p.brickStairs("east", "bottom"));
			t.set(9, 5, z, p.brickStairs("west", "bottom"));
			t.set(2, 6, z, p.brickStairs("east", "bottom"));
			t.set(8, 6, z, p.brickStairs("west", "bottom"));
			t.set(3, 7, z, p.brickStairs("east", "bottom"));
			t.set(7, 7, z, p.brickStairs("west", "bottom"));
			t.fill(4, 7, z, 6, 7, z, p.bricks());
			t.set(5, 8, z, p.polishedSlab("bottom"));
		}
		// Stone chimney at the south wall.
		t.fill(4, 1, 8, 6, 8, 9, p.accentBricks());
		t.clear(5, 1, 8, 5, 2, 8);
		t.set(5, 1, 8, campfire(true));

		// Emergency bunks, crafting bench, and rations.
		t.setBed(2, 1, 3, "south", p.textileColor());
		t.setBed(8, 1, 3, "south", p.accentTextileColor());
		t.set(2, 1, 7, vanillaBlock("crafting_table"));
		t.set(3, 1, 7, vanillaBlock("furnace", "facing", "north", "lit", "false"));
		t.setBarrel(8, 1, 7, "minecraft:chests/igloo_chest");
		t.setChest(7, 1, 7, "north", p.survivalLoot());
		t.set(5, 4, 5, lantern(true));
		return t.build();
	}
}
