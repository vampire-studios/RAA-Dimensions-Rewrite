package net.vampirestudios.geogenesis_dimensions.structure.niche;

import net.vampirestudios.geogenesis_dimensions.structure.LandmarkDefinition;
import net.vampirestudios.geogenesis_dimensions.structure.LandmarkVariant;
import net.vampirestudios.geogenesis_dimensions.structure.PlacementGroup;
import net.vampirestudios.geogenesis_dimensions.structure.StructurePalette;
import net.vampirestudios.geogenesis_dimensions.structure.TemplateBuilder;
import net.vampirestudios.geogenesis_dimensions.structure.TerrainAdaptation;

import java.util.List;

import static net.vampirestudios.geogenesis_dimensions.structure.StructureBlocks.*;

/** Ferry Landing: a compact stone slipway, covered waiting canopy, signal bell, and mooring posts. */
public final class FerryLandingStructure {

	public static final LandmarkDefinition DEFINITION = LandmarkDefinition.of(
			"ferry_landing", "niche/ferry_landings", PlacementGroup.COASTAL_RIVER, 5, 20,
			TerrainAdaptation.BEARD_THIN,
			List.of(
					LandmarkVariant.of("", 1, FerryLandingStructure::buildFerryLandingNbt)
			)
	);

	private FerryLandingStructure() {}

	private static byte[] buildFerryLandingNbt(StructurePalette p) {
		TemplateBuilder t = new TemplateBuilder(9, 7, 11);
		// Sloped stone landing apron + short wooden boarding dock.
		t.fill(1, 0, 0, 7, 0, 5, p::foundation);
		t.fill(1, 1, 0, 7, 1, 4, p::floor);
		t.fill(2, 1, 5, 6, 1, 9, p.planks());
		t.fill(2, 0, 9, 2, 2, 9, p.log("y"));
		t.fill(6, 0, 9, 6, 2, 9, p.log("y"));

		// Covered passenger waiting shelter on the stone landing.
		for (int[] post : new int[][] {{1, 1}, {7, 1}, {1, 4}, {7, 4}}) {
			t.fill(post[0], 2, post[1], post[0], 4, post[1], p.log("y"));
		}
		t.fill(1, 5, 1, 7, 5, 4, woolSlab(p.textileColor(), "bottom"));
		t.fill(2, 5, 2, 6, 5, 3, woolSlab(p.accentTextileColor(), "bottom"));

		// Passenger bench, ferryman bell, lantern post, and traveler stash.
		t.fill(2, 2, 1, 5, 2, 1, p.woodStairs("south", "bottom"));
		t.set(7, 3, 4, bell("single_wall", "west"));
		t.set(2, 3, 9, lantern(false));
		t.setBarrel(6, 2, 2, "minecraft:chests/village/village_fisher");
		t.setChest(2, 2, 3, "east", "minecraft:chests/village/village_plains_house");
		return t.build();
	}
}
