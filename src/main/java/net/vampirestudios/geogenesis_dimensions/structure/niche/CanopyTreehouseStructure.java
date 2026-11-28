package net.vampirestudios.geogenesis_dimensions.structure.niche;

import net.vampirestudios.geogenesis_dimensions.structure.LandmarkDefinition;
import net.vampirestudios.geogenesis_dimensions.structure.LandmarkVariant;
import net.vampirestudios.geogenesis_dimensions.structure.PlacementGroup;
import net.vampirestudios.geogenesis_dimensions.structure.StructurePalette;
import net.vampirestudios.geogenesis_dimensions.structure.TemplateBuilder;
import net.vampirestudios.geogenesis_dimensions.structure.TerrainAdaptation;

import java.util.List;

import static net.vampirestudios.geogenesis_dimensions.structure.StructureBlocks.*;

/** Canopy Treehouse: tall timber lookout platform built around a massive dimension-wood trunk. */
public final class CanopyTreehouseStructure {

	public static final LandmarkDefinition DEFINITION = LandmarkDefinition.of(
			"canopy_treehouse", "niche/canopy_treehouses", PlacementGroup.WETLAND_FOREST, 4, 24,
			TerrainAdaptation.BEARD_THIN,
			List.of(
					LandmarkVariant.of("", 1, CanopyTreehouseStructure::buildCanopyTreehouseNbt)
			)
	);

	private CanopyTreehouseStructure() {}

	private static byte[] buildCanopyTreehouseNbt(StructurePalette p) {
		TemplateBuilder t = new TemplateBuilder(11, 17, 11);
		// Massive 3x3 central trunk rooted at y=0..15.
		t.fill(4, 0, 4, 6, 15, 6, p.log("y"));
		// Spreading buttress roots at ground level.
		for (int[] root : new int[][] {{3, 5}, {7, 5}, {5, 3}, {5, 7}}) {
			t.fill(root[0], 0, root[1], root[0], 2, root[1], p.log("y"));
		}
		// Climbable ladder running up the north trunk face.
		for (int y = 0; y <= 9; y++) t.set(5, y, 3, ladder("north"));

		// Suspended timber treehouse deck wrapping the trunk at y=8.
		t.fill(1, 8, 1, 9, 8, 9, p.planks());
		t.fill(4, 8, 4, 6, 8, 6, p.log("y"));
		t.set(5, 8, 3, ladder("north"));
		// Perimeter guard fences + corner roof posts.
		for (int i = 1; i <= 9; i++) {
			t.set(i, 9, 1, p.fence(false, true, false, true));
			t.set(i, 9, 9, p.fence(false, true, false, true));
			t.set(1, 9, i, p.fence(true, false, true, false));
			t.set(9, 9, i, p.fence(true, false, true, false));
		}
		for (int[] post : new int[][] {{1, 1}, {9, 1}, {1, 9}, {9, 9}}) {
			t.fill(post[0], 9, post[1], post[0], 12, post[1], p.log("y"));
			t.set(post[0], 10, post[1], p.log("y"));
		}

		// Sheltered living cabin on the south half of the platform (z=6..9).
		t.fill(2, 9, 7, 8, 12, 9, p.planks());
		t.clear(3, 9, 7, 7, 11, 8);
		t.fill(1, 13, 1, 9, 13, 9, p.woodSlab("bottom"));
		t.fill(2, 14, 2, 8, 14, 8, woolSlab(p.textileColor(), "bottom"));
		t.fill(3, 15, 3, 7, 16, 7, vanillaBlock("moss_block"));

		// Treehouse furnishings & explorer chest.
		t.setBed(2, 9, 3, "south", p.textileColor());
		t.set(8, 9, 3, vanillaBlock("cartography_table"));
		t.set(8, 9, 4, vanillaBlock("crafting_table"));
		t.setBarrel(2, 9, 8, "minecraft:chests/village/village_fletcher");
		t.setChest(7, 9, 8, "north", p.explorerMapLoot());
		t.set(2, 12, 2, lantern(true));
		t.set(8, 12, 2, lantern(true));
		return t.build();
	}
}
