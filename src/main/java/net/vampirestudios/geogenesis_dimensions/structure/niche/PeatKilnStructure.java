package net.vampirestudios.geogenesis_dimensions.structure.niche;

import net.vampirestudios.geogenesis_dimensions.structure.LandmarkDefinition;
import net.vampirestudios.geogenesis_dimensions.structure.LandmarkVariant;
import net.vampirestudios.geogenesis_dimensions.structure.PlacementGroup;
import net.vampirestudios.geogenesis_dimensions.structure.StructurePalette;
import net.vampirestudios.geogenesis_dimensions.structure.TemplateBuilder;
import net.vampirestudios.geogenesis_dimensions.structure.TerrainAdaptation;

import java.util.List;

import static net.vampirestudios.geogenesis_dimensions.structure.StructureBlocks.*;

/** Peat Kiln: domed stone wetland charcoal & peat-drying oven with stacked fuel logs and shelter awning. */
public final class PeatKilnStructure {

	public static final LandmarkDefinition DEFINITION = LandmarkDefinition.of(
			"peat_kiln", "niche/peat_kilns", PlacementGroup.WETLAND_FOREST, 5, 20,
			TerrainAdaptation.BEARD_BOX,
			List.of(
					LandmarkVariant.of("", 1, PeatKilnStructure::buildPeatKilnNbt)
			)
	);

	private PeatKilnStructure() {}

	private static byte[] buildPeatKilnNbt(StructurePalette p) {
		TemplateBuilder t = new TemplateBuilder(11, 8, 9);
		t.fill(0, 0, 0, 10, 0, 8, p::foundation);
		t.fill(1, 0, 1, 9, 0, 7, p::floor);

		// Beehive stone kiln dome on the west half (x=1..5, z=2..6).
		t.fill(1, 1, 2, 5, 3, 6, p::wall);
		t.clear(2, 1, 3, 4, 3, 5);
		t.fill(2, 4, 3, 4, 4, 5, p.accentBricks());
		t.fill(2, 5, 3, 4, 6, 5, p.accentPolished());
		t.clear(3, 4, 4, 3, 6, 4);
		t.clear(5, 1, 4, 5, 2, 4);
		t.set(3, 1, 4, campfire(true));
		t.set(5, 2, 4, ironBars());

		// Covered drying rack & fuel woodpile on the east half (x=6..9).
		for (int[] post : new int[][] {{6, 1}, {9, 1}, {6, 7}, {9, 7}}) {
			t.fill(post[0], 1, post[1], post[0], 4, post[1], p.log("y"));
		}
		t.fill(6, 5, 1, 9, 5, 7, p.woodSlab("bottom"));
		t.fill(7, 1, 2, 8, 2, 3, p.strippedLog("x"));
		t.set(7, 1, 6, vanillaBlock("smoker", "facing", "west", "lit", "true"));
		t.set(8, 1, 6, vanillaBlock("coal_block"));
		t.setBarrel(8, 1, 5, "minecraft:chests/village/village_tannery");
		t.setChest(7, 1, 5, "west", p.survivalLoot());
		t.set(6, 4, 4, lantern(true));
		return t.build();
	}
}
