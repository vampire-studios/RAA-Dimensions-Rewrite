package net.vampirestudios.geogenesis_dimensions.structure.niche;

import net.vampirestudios.geogenesis_dimensions.structure.LandmarkDefinition;
import net.vampirestudios.geogenesis_dimensions.structure.LandmarkVariant;
import net.vampirestudios.geogenesis_dimensions.structure.PlacementGroup;
import net.vampirestudios.geogenesis_dimensions.structure.StructurePalette;
import net.vampirestudios.geogenesis_dimensions.structure.TemplateBuilder;
import net.vampirestudios.geogenesis_dimensions.structure.TerrainAdaptation;

import java.util.List;

import static net.vampirestudios.geogenesis_dimensions.structure.StructureBlocks.*;

/**
 * Maintenance / Boiler Room: industrial liminal utility chamber with copper boiler tanks,
 * overhead piping, fluorescent sea-lantern panels, and maintenance caches for {@code MEGASTRUCTURE},
 * {@code CELLULAR}, and {@code INTERIOR} dimensions.
 */
public final class BackroomsBoilerRoomStructure {

	public static final LandmarkDefinition DEFINITION = LandmarkDefinition.of(
			"backrooms_boiler_room", "niche/boiler_rooms", PlacementGroup.EXOTIC, 5, 26,
			TerrainAdaptation.ENCAPSULATE, "underground_structures", null, 40,
			List.of(
					LandmarkVariant.of("", 1, BackroomsBoilerRoomStructure::buildBoilerRoomNbt)
			)
	);

	public static LandmarkDefinition atHeight(int startY) {
		return LandmarkDefinition.of(
				"backrooms_boiler_room", "megastructure/boiler_rooms", PlacementGroup.MEGASTRUCTURE, 5, 26,
				TerrainAdaptation.NONE, "underground_structures", null, startY,
				List.of(
						LandmarkVariant.of("", 1, BackroomsBoilerRoomStructure::buildBoilerRoomNbt)
				)
		);
	}

	private BackroomsBoilerRoomStructure() {}

	private static byte[] buildBoilerRoomNbt(StructurePalette p) {
		TemplateBuilder t = new TemplateBuilder(13, 8, 13);
		// Enclosed concrete/stone utility room box.
		t.fill(0, 0, 0, 12, 0, 12, p::floor);
		t.fill(0, 1, 0, 12, 7, 12, p::wall);
		t.clear(1, 1, 1, 11, 6, 11);

		// Open maintenance doorways on north and south walls.
		t.clear(5, 1, 0, 7, 3, 0);
		t.clear(5, 1, 12, 7, 3, 12);

		// Fluorescent ceiling light panels.
		for (int x : new int[] {3, 9}) {
			for (int z : new int[] {3, 9}) {
				t.set(x, 7, z, vanillaBlock("sea_lantern"));
			}
		}

		// Twin copper boiler pressure tanks with iron-bar catwalk & glowing blast furnaces.
		for (int z : new int[] {3, 8}) {
			t.fill(2, 1, z, 4, 4, z + 2, vanillaBlock("copper_block"));
			t.set(4, 2, z + 1, vanillaBlock("blast_furnace", "facing", "east", "lit", "true"));
			t.set(3, 5, z + 1, ironBars());
			t.set(3, 6, z + 1, ironBars());
		}
		// Overhead copper pipe runs along y=5.
		t.fill(3, 5, 1, 3, 5, 11, vanillaBlock("cut_copper"));
		t.fill(9, 5, 1, 9, 5, 11, vanillaBlock("cut_copper"));
		t.fill(3, 5, 6, 9, 5, 6, vanillaBlock("cut_copper"));

		// Maintenance workbenches, cauldrons, survival/supply chests.
		t.set(10, 1, 2, vanillaBlock("crafting_table"));
		t.set(10, 1, 3, vanillaBlock("anvil", "facing", "west"));
		t.set(10, 1, 5, vanillaBlock("water_cauldron", "level", "2"));
		t.setBarrel(10, 1, 8, p.survivalLoot());
		t.setChest(10, 1, 9, "west", p.loreLoot());
		t.setChest(10, 1, 10, "west", p.survivalLoot());
		return t.build();
	}
}
