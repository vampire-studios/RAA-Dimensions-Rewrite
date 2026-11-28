package net.vampirestudios.geogenesis_dimensions.structure.megastructure;

import net.vampirestudios.geogenesis_dimensions.structure.LandmarkDefinition;
import net.vampirestudios.geogenesis_dimensions.structure.LandmarkVariant;
import net.vampirestudios.geogenesis_dimensions.structure.PlacementGroup;
import net.vampirestudios.geogenesis_dimensions.structure.StructurePalette;
import net.vampirestudios.geogenesis_dimensions.structure.TemplateBuilder;
import net.vampirestudios.geogenesis_dimensions.structure.TerrainAdaptation;

import java.util.List;

import static net.vampirestudios.geogenesis_dimensions.structure.StructureBlocks.*;

/**
 * Grand Liminal Hotel Lobby: a velvet-carpeted, wainscoted vintage hotel foyer and flanking
 * guest suites with a grand mahogany reception desk, concierge guestbook, hanging golden
 * chandelier, bellhop luggage trunks, and explorer/lore caches.
 */
public final class GrandHotelLobbyStructure {

	private GrandHotelLobbyStructure() {}

	public static LandmarkDefinition forStorey(int storey, int startY) {
		int height = Math.min(12, Math.max(8, storey));
		return LandmarkDefinition.of(
				"mega_grand_hotel_lobby", "megastructure/grand_hotel_lobbies", PlacementGroup.MEGASTRUCTURE, 6, 26,
				TerrainAdaptation.NONE, "underground_structures", null, startY,
				List.of(LandmarkVariant.of("", 1, p -> buildHotelLobbyNbt(p, height)))
		);
	}

	private static byte[] buildHotelLobbyNbt(StructurePalette p, int height) {
		TemplateBuilder t = new TemplateBuilder(15, height, 15);
		int ceilY = height - 1;

		// Wainscoted dark-oak walls, plush crimson carpet floor, pale quartz ceiling.
		t.fill(0, 0, 0, 14, ceilY, 14, vanillaBlock("dark_oak_planks"));
		t.clear(1, 1, 1, 13, ceilY - 1, 13);
		t.fill(1, 0, 1, 13, 0, 13, vanillaBlock("red_wool"));
		t.fill(1, ceilY, 1, 13, ceilY, 13, vanillaBlock("smooth_quartz"));

		// Gold-bordered red runner carpets crossing the lobby floor.
		for (int i = 1; i <= 13; i++) {
			t.set(7, 1, i, vanillaBlock("yellow_carpet"));
			t.set(i, 1, 7, vanillaBlock("yellow_carpet"));
		}

		// Grand foyer entrances on north, east, and west.
		t.clear(6, 1, 0, 8, 4, 0);
		t.clear(0, 1, 6, 0, 4, 8);
		t.clear(14, 1, 6, 14, 4, 8);

		// Mahogany check-in reception desk along the south wall (z=11) with guestbook & bell.
		t.fill(4, 1, 11, 10, 1, 11, vanillaBlock("stripped_dark_oak_log", "axis", "x"));
		t.fill(4, 2, 11, 10, 2, 11, vanillaBlock("dark_oak_slab", "type", "bottom", "waterlogged", "false"));
		t.set(7, 2, 11, facing("lectern", "north"));
		t.set(5, 2, 11, lantern(false));
		t.set(9, 2, 11, lantern(false));
		// Key-rack bookshelves behind the concierge counter.
		t.fill(4, 1, 13, 10, 3, 13, vanillaBlock("bookshelf"));

		// Flanking private guest suite alcoves in the north-west and north-east corners.
		t.fill(1, 1, 4, 4, 4, 4, vanillaBlock("dark_oak_planks"));
		t.clear(2, 1, 4, 2, 2, 4);
		t.set(1, 1, 1, vanillaBlock("red_bed", "facing", "south", "part", "head", "occupied", "false"));
		t.set(1, 1, 2, vanillaBlock("red_bed", "facing", "south", "part", "foot", "occupied", "false"));
		t.setChest(4, 1, 1, "south", p.survivalLoot());

		t.fill(10, 1, 4, 13, 4, 4, vanillaBlock("dark_oak_planks"));
		t.clear(12, 1, 4, 12, 2, 4);
		t.set(13, 1, 1, vanillaBlock("red_bed", "facing", "south", "part", "head", "occupied", "false"));
		t.set(13, 1, 2, vanillaBlock("red_bed", "facing", "south", "part", "foot", "occupied", "false"));
		t.setChest(10, 1, 1, "south", p.loreLoot());

		// Velvet lobby lounge armchairs & bellhop luggage trunks.
		t.set(3, 1, 9, vanillaBlock("dark_oak_stairs", "facing", "east", "half", "bottom"));
		t.set(11, 1, 9, vanillaBlock("dark_oak_stairs", "facing", "west", "half", "bottom"));
		t.setBarrel(2, 1, 12, p.survivalLoot());
		t.setChest(12, 1, 12, "north", p.explorerMapLoot());

		// Ornate hanging golden chandelier suspended from the ceiling center!
		int chandY = Math.max(4, ceilY - 3);
		for (int y = chandY + 1; y < ceilY; y++) {
			t.set(7, y, 7, ironBars());
		}
		t.set(7, chandY, 7, vanillaBlock("gold_block"));
		t.set(6, chandY, 7, vanillaBlock("ochre_froglight"));
		t.set(8, chandY, 7, vanillaBlock("ochre_froglight"));
		t.set(7, chandY, 6, vanillaBlock("ochre_froglight"));
		t.set(7, chandY, 8, vanillaBlock("ochre_froglight"));
		t.set(7, chandY - 1, 7, lantern(true));

		// Warm perimeter ceiling sconces.
		for (int x : new int[] {3, 11}) {
			for (int z : new int[] {3, 11}) {
				t.set(x, ceilY, z, vanillaBlock("ochre_froglight"));
			}
		}
		return t.build();
	}
}
