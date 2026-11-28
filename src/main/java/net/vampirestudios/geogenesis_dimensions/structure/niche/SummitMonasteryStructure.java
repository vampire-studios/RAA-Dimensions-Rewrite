package net.vampirestudios.geogenesis_dimensions.structure.niche;

import net.vampirestudios.geogenesis_dimensions.structure.LandmarkDefinition;
import net.vampirestudios.geogenesis_dimensions.structure.LandmarkVariant;
import net.vampirestudios.geogenesis_dimensions.structure.PlacementGroup;
import net.vampirestudios.geogenesis_dimensions.structure.StructurePalette;
import net.vampirestudios.geogenesis_dimensions.structure.TemplateBuilder;
import net.vampirestudios.geogenesis_dimensions.structure.TerrainAdaptation;

import java.util.List;

import static net.vampirestudios.geogenesis_dimensions.structure.StructureBlocks.*;

/** Summit Monastery / Cliffside Hermitage: tiered stone highland sanctuary with bell arch and prayer hall. */
public final class SummitMonasteryStructure {

	public static final LandmarkDefinition DEFINITION = LandmarkDefinition.of(
			"summit_monastery", "niche/summit_monasteries", PlacementGroup.ALPINE_VOLCANIC, 4, 28,
			TerrainAdaptation.BEARD_BOX,
			List.of(
					LandmarkVariant.of("", 3, SummitMonasteryStructure::buildMonasteryNbt),
					LandmarkVariant.of("hermitage", 2, SummitMonasteryStructure::buildHermitageNbt)
			)
	);

	private SummitMonasteryStructure() {}

	private static byte[] buildMonasteryNbt(StructurePalette p) {
		TemplateBuilder t = new TemplateBuilder(15, 13, 15);
		// Lower terrace & grand entrance stairs (z=0..4).
		t.fill(1, 0, 0, 13, 1, 14, p::foundation);
		t.fill(2, 2, 4, 12, 2, 13, p::floor);
		for (int x = 5; x <= 9; x++) {
			t.set(x, 1, 2, p.brickStairs("south", "bottom"));
			t.set(x, 2, 3, p.brickStairs("south", "bottom"));
		}

		// Bell-arch gateway at z=4.
		t.fill(4, 3, 4, 4, 7, 4, p.accentPolished());
		t.fill(10, 3, 4, 10, 7, 4, p.accentPolished());
		t.fill(4, 8, 4, 10, 8, 4, p.accentBricks());
		t.set(7, 9, 4, p.accentChiseled());
		t.set(7, 7, 4, bell("ceiling", "north"));
		t.set(4, 3, 3, lantern(false));
		t.set(10, 3, 3, lantern(false));

		// Main upper sanctuary hall (z=7..13).
		t.fill(2, 3, 7, 12, 8, 13, p::wall);
		t.clear(3, 3, 8, 11, 7, 12);
		t.clear(6, 3, 7, 8, 5, 7);
		t.setDoor(7, 3, 7, half -> p.door("south", half, "left"));
		// Tiered pagoda-style overhanging roof.
		t.fill(1, 9, 6, 13, 9, 14, p.woodSlab("bottom"));
		t.fill(2, 9, 7, 12, 9, 13, p.planks());
		t.fill(3, 10, 8, 11, 10, 12, p.accentBricks());
		t.fill(4, 11, 9, 10, 11, 11, p.woodSlab("bottom"));
		t.set(7, 12, 10, p.accentChiseled());

		// Sanctuary interior: library nook, lectern, prayer candles, relic chest.
		t.fill(3, 3, 12, 5, 5, 12, vanillaBlock("bookshelf"));
		t.fill(9, 3, 12, 11, 5, 12, vanillaBlock("bookshelf"));
		t.set(7, 3, 11, facing("lectern", "north"));
		t.set(6, 3, 12, candles(4, true));
		t.set(8, 3, 12, candles(4, true));
		t.setChest(7, 3, 12, "north", "minecraft:chests/stronghold_library");
		t.set(7, 7, 10, lantern(true));
		t.set(3, 3, 5, campfire(true));
		t.set(11, 3, 5, vanillaBlock("water_cauldron", "level", "3"));
		return t.build();
	}

	private static byte[] buildHermitageNbt(StructurePalette p) {
		TemplateBuilder t = new TemplateBuilder(9, 9, 9);
		t.fill(0, 0, 0, 8, 1, 8, p::foundation);
		t.fill(1, 2, 1, 7, 2, 7, p::floor);
		t.fill(1, 3, 1, 7, 6, 7, p::wall);
		t.clear(2, 3, 2, 6, 5, 6);
		t.clear(4, 3, 1, 4, 4, 1);
		t.setDoor(4, 3, 1, half -> p.door("south", half, "left"));
		t.fill(0, 7, 0, 8, 7, 8, p.woodSlab("bottom"));
		t.fill(2, 8, 2, 6, 8, 6, p.accentBricks());
		t.setBed(2, 3, 5, "south", p.textileColor());
		t.set(6, 3, 5, vanillaBlock("bookshelf"));
		t.set(6, 4, 5, candles(2, true));
		t.setChest(5, 3, 6, "north", "minecraft:chests/village/village_cartographer");
		t.set(4, 5, 4, lantern(true));
		return t.build();
	}
}
