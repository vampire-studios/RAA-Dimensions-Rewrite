package net.vampirestudios.geogenesis_dimensions.structure.topology;

import net.vampirestudios.geogenesis_dimensions.structure.LandmarkDefinition;
import net.vampirestudios.geogenesis_dimensions.structure.LandmarkVariant;
import net.vampirestudios.geogenesis_dimensions.structure.PlacementGroup;
import net.vampirestudios.geogenesis_dimensions.structure.StructurePalette;
import net.vampirestudios.geogenesis_dimensions.structure.TemplateBuilder;
import net.vampirestudios.geogenesis_dimensions.structure.TerrainAdaptation;

import java.util.List;

import static net.vampirestudios.geogenesis_dimensions.structure.StructureBlocks.*;

/**
 * Hanging Lantern Monastery / Bell Cage: chained stone-and-timber sanctuary platforms suspended
 * beneath cavern roofs in {@code CEILING}, {@code DUAL_SURFACE}, {@code CAVERNOUS}, and {@code INTERIOR} worlds.
 */
public final class HangingMonasteryStructure {

	public static final LandmarkDefinition DEFINITION = LandmarkDefinition.of(
			"hanging_monastery", "topology/hanging_monasteries", PlacementGroup.TOPOLOGY, 5, 28,
			TerrainAdaptation.NONE, "underground_structures", null, 108,
			List.of(
					LandmarkVariant.of("", 3, HangingMonasteryStructure::buildHangingMonasteryNbt),
					LandmarkVariant.of("bell_cage", 2, HangingMonasteryStructure::buildBellCageNbt)
			)
	);

	private HangingMonasteryStructure() {}

	private static byte[] buildHangingMonasteryNbt(StructurePalette p) {
		TemplateBuilder t = new TemplateBuilder(13, 18, 13);
		// Upper ceiling anchor collar (y=15..17).
		t.fill(2, 16, 2, 10, 17, 10, p::foundation);
		t.fill(4, 15, 4, 8, 15, 8, p.accentPolished());

		// Four heavy iron-bar chains dropping down to the main sanctuary deck.
		for (int[] chain : new int[][] {{3, 3}, {9, 3}, {3, 9}, {9, 9}}) {
			t.fill(chain[0], 5, chain[1], chain[0], 15, chain[1], ironBars());
		}

		// Upper gallery ring (y=10).
		t.fill(3, 10, 3, 9, 10, 9, p.planks());
		t.clear(5, 10, 5, 7, 10, 7);
		for (int i = 3; i <= 9; i++) {
			t.set(i, 11, 3, p.fence(false, true, false, true));
			t.set(i, 11, 9, p.fence(false, true, false, true));
			t.set(3, 11, i, p.fence(true, false, true, false));
			t.set(9, 11, i, p.fence(true, false, true, false));
		}

		// Main suspended monastery deck (y=4..5).
		t.fill(1, 4, 1, 11, 4, 11, p.accentBricks());
		t.fill(2, 5, 2, 10, 5, 10, p::floor);
		t.clear(2, 6, 2, 10, 9, 10);
		// Corner stone columns + open lantern windows.
		for (int[] corner : new int[][] {{2, 2}, {10, 2}, {2, 10}, {10, 10}}) {
			t.fill(corner[0], 6, corner[1], corner[0], 9, corner[1], p.accentPolished());
			t.set(corner[0], 3, corner[1], soulLantern(true));
		}
		// Central bell shrine & ladder up to upper gallery.
		t.fill(5, 6, 5, 7, 6, 7, p.polishedSlab("bottom"));
		t.set(6, 7, 6, p.accentChiseled());
		t.set(6, 8, 6, bell("ceiling", "north"));
		t.set(6, 9, 6, p.strippedLog("x"));
		for (int y = 6; y <= 10; y++) t.set(4, y, 6, ladder("east"));

		// Monastic furnishings: bookshelves, candles, lectern, offering chest.
		t.fill(3, 6, 9, 5, 7, 9, vanillaBlock("bookshelf"));
		t.set(8, 6, 9, facing("lectern", "north"));
		t.set(3, 6, 3, candles(4, true));
		t.set(9, 6, 3, candles(4, true));
		t.setChest(9, 6, 6, "west", "minecraft:chests/stronghold_library");
		t.set(6, 3, 6, vanillaBlock("glowstone"));
		t.fill(5, 2, 5, 7, 3, 7, ironBars());
		t.set(6, 1, 6, soulLantern(true));
		return t.build();
	}

	private static byte[] buildBellCageNbt(StructurePalette p) {
		TemplateBuilder t = new TemplateBuilder(9, 16, 9);
		t.fill(1, 14, 1, 7, 15, 7, p::foundation);
		for (int[] corner : new int[][] {{2, 2}, {6, 2}, {2, 6}, {6, 6}}) {
			t.fill(corner[0], 4, corner[1], corner[0], 13, corner[1], ironBars());
		}
		t.fill(1, 3, 1, 7, 3, 7, p.accentPolished());
		t.fill(2, 4, 2, 6, 4, 6, p::floor);
		t.clear(2, 5, 2, 6, 9, 6);
		t.fill(1, 10, 1, 7, 10, 7, p.bricks());
		t.set(4, 9, 4, bell("ceiling", "south"));
		t.set(2, 5, 4, soulLantern(false));
		t.set(6, 5, 4, soulLantern(false));
		t.setChest(4, 5, 6, "north", "minecraft:chests/simple_dungeon");
		t.set(4, 2, 4, soulLantern(true));
		return t.build();
	}
}
