package net.vampirestudios.geogenesis_dimensions.structure.niche;

import net.vampirestudios.geogenesis_dimensions.structure.LandmarkDefinition;
import net.vampirestudios.geogenesis_dimensions.structure.LandmarkVariant;
import net.vampirestudios.geogenesis_dimensions.structure.PlacementGroup;
import net.vampirestudios.geogenesis_dimensions.structure.StructurePalette;
import net.vampirestudios.geogenesis_dimensions.structure.TemplateBuilder;
import net.vampirestudios.geogenesis_dimensions.structure.TerrainAdaptation;

import java.util.List;

import static net.vampirestudios.geogenesis_dimensions.structure.StructureBlocks.*;

/** Forest Ranger Watchpost: timber lookout cabin on tall log stilts with cartography desk and campfire camp. */
public final class RangerWatchpostStructure {

	public static final LandmarkDefinition DEFINITION = LandmarkDefinition.of(
			"ranger_watchpost", "niche/ranger_watchposts", PlacementGroup.WETLAND_FOREST, 5, 22,
			TerrainAdaptation.BEARD_BOX,
			List.of(
					LandmarkVariant.of("", 1, RangerWatchpostStructure::buildRangerWatchpostNbt)
			)
	);

	private RangerWatchpostStructure() {}

	private static byte[] buildRangerWatchpostNbt(StructurePalette p) {
		TemplateBuilder t = new TemplateBuilder(9, 13, 9);
		t.fill(1, 0, 1, 7, 0, 7, p::foundation);

		// Four sturdy corner timber stilts rising to the lookout platform at y=5.
		for (int[] post : new int[][] {{1, 1}, {7, 1}, {1, 7}, {7, 7}}) {
			t.fill(post[0], 1, post[1], post[0], 10, post[1], p.log("y"));
		}
		// Ground camp under the stilts.
		t.set(4, 1, 4, campfire(true));
		t.set(2, 1, 6, vanillaBlock("hay_block", "axis", "y"));
		t.set(2, 2, 6, vanillaBlock("target"));
		t.setBarrel(6, 1, 6, "minecraft:chests/village/village_fletcher");

		// Climbable ladder to upper lookout deck.
		for (int y = 1; y <= 6; y++) t.set(4, y, 2, ladder("south"));

		// Upper lookout cabin (y=5..10).
		t.fill(1, 5, 1, 7, 5, 7, p.planks());
		t.set(4, 5, 2, ladder("south"));
		for (int i = 1; i <= 7; i++) {
			t.set(i, 6, 1, p.planks());
			t.set(i, 6, 7, p.planks());
			t.set(1, 6, i, p.planks());
			t.set(7, 6, i, p.planks());
			if (i != 1 && i != 7) {
				t.set(i, 7, 1, p.fence(false, true, false, true));
				t.set(i, 7, 7, p.fence(false, true, false, true));
				t.set(1, 7, i, p.fence(true, false, true, false));
				t.set(7, 7, i, p.fence(true, false, true, false));
			}
		}

		// Pitched watchpost roof.
		t.fill(0, 10, 0, 8, 10, 8, p.woodSlab("bottom"));
		t.fill(1, 11, 1, 7, 11, 7, p.planks());
		t.fill(2, 12, 2, 6, 12, 6, p.woodSlab("bottom"));
		t.set(4, 9, 4, lantern(true));

		// Ranger desk, bed, and expedition map chest.
		t.set(2, 6, 5, vanillaBlock("cartography_table"));
		t.setBed(6, 6, 4, "south", p.textileColor());
		t.setChest(2, 6, 6, "east", p.explorerMapLoot());
		return t.build();
	}
}
