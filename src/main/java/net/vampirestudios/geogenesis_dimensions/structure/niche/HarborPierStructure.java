package net.vampirestudios.geogenesis_dimensions.structure.niche;

import net.vampirestudios.geogenesis_dimensions.structure.LandmarkDefinition;
import net.vampirestudios.geogenesis_dimensions.structure.LandmarkVariant;
import net.vampirestudios.geogenesis_dimensions.structure.PlacementGroup;
import net.vampirestudios.geogenesis_dimensions.structure.StructurePalette;
import net.vampirestudios.geogenesis_dimensions.structure.TemplateBuilder;
import net.vampirestudios.geogenesis_dimensions.structure.TerrainAdaptation;

import java.util.List;

import static net.vampirestudios.geogenesis_dimensions.structure.StructureBlocks.*;

/** Harbor Pier / Boathouse: timber pier on pilings with a covered coastal boathouse and cargo crates. */
public final class HarborPierStructure {

	public static final LandmarkDefinition DEFINITION = LandmarkDefinition.of(
			"harbor_pier", "niche/harbor_piers", PlacementGroup.COASTAL_RIVER, 5, 26,
			TerrainAdaptation.BEARD_THIN,
			List.of(
					LandmarkVariant.of("", 3, HarborPierStructure::buildHarborPierNbt),
					LandmarkVariant.of("boathouse", 2, HarborPierStructure::buildBoathouseNbt)
			)
	);

	private HarborPierStructure() {}

	private static byte[] buildHarborPierNbt(StructurePalette p) {
		TemplateBuilder t = new TemplateBuilder(11, 9, 17);
		// Pilings reaching down to y=0 under the elevated deck at y=3.
		for (int z : new int[] {1, 5, 9, 13, 15}) {
			t.fill(2, 0, z, 2, 3, z, p.log("y"));
			t.fill(8, 0, z, 8, 3, z, p.log("y"));
		}
		// Stone quay approach at z=0..4, plank jetty at z=5..16.
		t.fill(1, 0, 0, 9, 2, 4, p::foundation);
		t.fill(1, 3, 0, 9, 3, 4, p::floor);
		t.fill(2, 3, 5, 8, 3, 16, p.planks());

		// Bollards & lanterns along pier edge.
		for (int z : new int[] {5, 10, 15}) {
			t.set(2, 4, z, p.log("y"));
			t.set(8, 4, z, p.log("y"));
			if (z == 15) {
				t.set(2, 5, z, lantern(false));
				t.set(8, 5, z, lantern(false));
			}
		}

		// Harbor crane arm & cargo stacks.
		t.fill(7, 4, 11, 7, 8, 11, p.log("y"));
		t.fill(5, 8, 11, 7, 8, 11, p.strippedLog("x"));
		t.fill(5, 6, 11, 5, 7, 11, ironBars());
		t.setBarrel(5, 4, 11, "minecraft:chests/village/village_fisher");
		t.setBarrel(3, 4, 7, "minecraft:chests/shipwreck_supply");
		t.setBarrel(3, 4, 8, "minecraft:chests/village/village_fisher");
		t.set(3, 5, 7, p.woodSlab("bottom"));
		t.setChest(7, 4, 2, "west", "minecraft:chests/shipwreck_supply");
		t.set(2, 4, 2, campfire(true));
		return t.build();
	}

	private static byte[] buildBoathouseNbt(StructurePalette p) {
		TemplateBuilder t = new TemplateBuilder(11, 9, 13);
		// Corner pilings + side walkways over central slip.
		for (int z : new int[] {1, 6, 11}) {
			t.fill(1, 0, z, 1, 5, z, p.log("y"));
			t.fill(9, 0, z, 9, 5, z, p.log("y"));
		}
		t.fill(1, 2, 1, 3, 2, 11, p.planks());
		t.fill(7, 2, 1, 9, 2, 11, p.planks());
		t.fill(1, 2, 1, 9, 2, 3, p.planks());
		// Walls on east, west, north; south remains open for boats.
		t.fill(1, 3, 1, 1, 5, 11, p.planks());
		t.fill(9, 3, 1, 9, 5, 11, p.planks());
		t.fill(1, 3, 1, 9, 5, 1, p.planks());
		t.clear(4, 3, 1, 6, 4, 1);
		// Pitched roof.
		for (int z = 0; z <= 12; z++) {
			t.set(0, 6, z, p.woodStairs("east", "bottom"));
			t.set(10, 6, z, p.woodStairs("west", "bottom"));
			t.set(1, 6, z, p.planks());
			t.set(9, 6, z, p.planks());
			t.set(2, 7, z, p.woodStairs("east", "bottom"));
			t.set(8, 7, z, p.woodStairs("west", "bottom"));
			t.fill(3, 7, z, 7, 7, z, p.planks());
			t.fill(4, 8, z, 6, 8, z, p.woodSlab("bottom"));
		}
		t.set(5, 6, 11, lantern(true));
		t.set(2, 3, 5, vanillaBlock("crafting_table"));
		t.setBarrel(2, 3, 7, "minecraft:chests/village/village_fisher");
		t.setChest(8, 3, 6, "west", "minecraft:chests/shipwreck_treasure");
		return t.build();
	}
}
