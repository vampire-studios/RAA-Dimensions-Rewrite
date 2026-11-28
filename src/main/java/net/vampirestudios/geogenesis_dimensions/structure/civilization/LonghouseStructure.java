package net.vampirestudios.geogenesis_dimensions.structure.civilization;

import net.vampirestudios.geogenesis_dimensions.structure.LandmarkDefinition;
import net.vampirestudios.geogenesis_dimensions.structure.LandmarkVariant;
import net.vampirestudios.geogenesis_dimensions.structure.PlacementGroup;
import net.vampirestudios.geogenesis_dimensions.structure.StructurePalette;
import net.vampirestudios.geogenesis_dimensions.structure.TemplateBuilder;
import net.vampirestudios.geogenesis_dimensions.structure.TerrainAdaptation;

import java.util.List;

import static net.vampirestudios.geogenesis_dimensions.structure.StructureBlocks.*;

/** Frontier Longhouse (Tech 1-2): timber-and-stone communal hall with central fire pit and sleeping benches. */
public final class LonghouseStructure {

	public static final LandmarkDefinition DEFINITION = LandmarkDefinition.of(
			"longhouse", "civilizations/longhouses", PlacementGroup.CIVILIZATION_FRONTIER, 5, 28,
			TerrainAdaptation.BEARD_BOX,
			List.of(
					LandmarkVariant.of("", 1, LonghouseStructure::buildLonghouseNbt)
			)
	);

	private LonghouseStructure() {}

	private static byte[] buildLonghouseNbt(StructurePalette p) {
		TemplateBuilder t = new TemplateBuilder(11, 9, 17);
		// Stone foundation & plank hall floor.
		t.fill(1, 0, 1, 9, 0, 15, p::foundation);
		t.fill(2, 0, 2, 8, 0, 14, p.planks());

		// Low stone plinth + timber upper walls.
		t.fill(1, 1, 1, 9, 1, 15, p::wall);
		t.fill(1, 2, 1, 9, 4, 15, p.planks());
		t.clear(2, 1, 2, 8, 4, 14);
		for (int z : new int[] {1, 5, 11, 15}) {
			t.fill(1, 1, z, 1, 4, z, p.log("y"));
			t.fill(9, 1, z, 9, 4, z, p.log("y"));
		}
		// North and south gabled doorways.
		t.clear(5, 1, 1, 5, 3, 1);
		t.setDoor(5, 1, 1, half -> p.door("south", half, "left"));
		t.clear(5, 1, 15, 5, 3, 15);
		t.setDoor(5, 1, 15, half -> p.door("north", half, "left"));

		// Steep pitched log-and-plank roof with central smoke vent.
		for (int z = 0; z <= 16; z++) {
			t.set(0, 4, z, p.woodStairs("east", "bottom"));
			t.set(10, 4, z, p.woodStairs("west", "bottom"));
			t.set(1, 5, z, p.woodStairs("east", "bottom"));
			t.set(9, 5, z, p.woodStairs("west", "bottom"));
			t.set(2, 6, z, p.woodStairs("east", "bottom"));
			t.set(8, 6, z, p.woodStairs("west", "bottom"));
			t.set(3, 7, z, p.woodStairs("east", "bottom"));
			t.set(7, 7, z, p.woodStairs("west", "bottom"));
			t.fill(4, 7, z, 6, 7, z, p.planks());
			if (z < 7 || z > 9) t.set(5, 8, z, p.woodSlab("bottom"));
		}
		t.clear(5, 7, 8, 5, 8, 8);

		// Central long-hearth firepit.
		t.fill(4, 0, 6, 6, 0, 10, p.accentBricks());
		t.set(5, 1, 7, campfire(true));
		t.set(5, 1, 9, campfire(true));

		// Side sleeping bunks, woven rugs, barrels, and clan chest.
		for (int z : new int[] {4, 8, 12}) {
			t.setBed(2, 1, z, "east", p.textileColor());
			t.setBed(8, 1, z, "west", p.accentTextileColor());
		}
		t.setBarrel(2, 1, 14, "minecraft:chests/village/village_taiga_house");
		t.setBarrel(3, 1, 14, "minecraft:chests/village/village_butcher");
		t.setChest(8, 1, 14, "north", "minecraft:chests/village/village_taiga_house");
		t.set(2, 1, 2, vanillaBlock("crafting_table"));
		t.set(8, 1, 2, vanillaBlock("smoker", "facing", "south", "lit", "false"));
		t.set(5, 6, 4, lantern(true));
		t.set(5, 6, 12, lantern(true));
		return t.build();
	}
}
