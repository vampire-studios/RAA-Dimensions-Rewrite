package net.vampirestudios.geogenesis_dimensions.structure.civilization;

import net.vampirestudios.geogenesis_dimensions.structure.LandmarkDefinition;
import net.vampirestudios.geogenesis_dimensions.structure.LandmarkVariant;
import net.vampirestudios.geogenesis_dimensions.structure.PlacementGroup;
import net.vampirestudios.geogenesis_dimensions.structure.StructurePalette;
import net.vampirestudios.geogenesis_dimensions.structure.TemplateBuilder;
import net.vampirestudios.geogenesis_dimensions.structure.TerrainAdaptation;

import java.util.List;

import static net.vampirestudios.geogenesis_dimensions.structure.StructureBlocks.*;

/** Library / Scriptorium (Tech 3): columned civic archive with tall book alcoves, reading desks, and lecterns. */
public final class ScriptoriumStructure {

	public static final LandmarkDefinition DEFINITION = LandmarkDefinition.of(
			"scriptorium", "civilizations/scriptoriums", PlacementGroup.CIVILIZATION_CENTER, 3, 30,
			TerrainAdaptation.BEARD_BOX,
			List.of(
					LandmarkVariant.of("", 1, ScriptoriumStructure::buildScriptoriumNbt)
			)
	);

	private ScriptoriumStructure() {}

	private static byte[] buildScriptoriumNbt(StructurePalette p) {
		TemplateBuilder t = new TemplateBuilder(15, 11, 13);
		// Elevated classical plinth & portico steps.
		t.fill(0, 0, 0, 14, 0, 12, p::foundation);
		t.fill(1, 1, 1, 13, 1, 11, p::floor);
		t.fill(5, 1, 0, 9, 1, 0, p.brickStairs("south", "bottom"));

		// Outer hall walls (z=2..11) + colonnaded front porch at z=1.
		t.fill(1, 2, 2, 13, 7, 11, p::wall);
		t.clear(2, 2, 3, 12, 7, 10);
		for (int x : new int[] {1, 4, 10, 13}) {
			t.fill(x, 2, 1, x, 7, 1, p.accentPolished());
		}
		t.clear(6, 2, 2, 8, 5, 2);
		t.setDoor(7, 2, 2, half -> p.door("south", half, "left"));

		// High clerestory glass windows along side walls.
		for (int z : new int[] {4, 7, 9}) {
			t.fill(1, 4, z, 1, 5, z, vanillaBlock("glass"));
			t.fill(13, 4, z, 13, 5, z, vanillaBlock("glass"));
		}

		// Coffered roof with stepped pediment.
		t.fill(0, 8, 0, 14, 8, 12, p.accentBricks());
		t.fill(2, 9, 2, 12, 9, 10, p.bricks());
		t.fill(4, 10, 4, 10, 10, 8, p.polishedSlab("bottom"));

		// Interior bookshelves, mezzanine stacks, lecterns, candles, and archive chests.
		t.fill(2, 2, 10, 12, 5, 10, vanillaBlock("bookshelf"));
		for (int z : new int[] {5, 8}) {
			t.fill(2, 2, z, 4, 4, z, vanillaBlock("bookshelf"));
			t.fill(10, 2, z, 12, 4, z, vanillaBlock("bookshelf"));
		}
		t.set(6, 2, 6, facing("lectern", "east"));
		t.set(8, 2, 6, facing("lectern", "west"));
		t.set(7, 2, 8, vanillaBlock("cartography_table"));
		t.set(7, 3, 8, candles(3, true));
		t.set(4, 5, 5, candles(2, true));
		t.set(10, 5, 8, candles(2, true));
		t.setChest(3, 2, 9, "east", p.loreLoot());
		t.setChest(11, 2, 9, "west", p.explorerMapLoot());
		t.set(7, 7, 6, lantern(true));
		return t.build();
	}
}
