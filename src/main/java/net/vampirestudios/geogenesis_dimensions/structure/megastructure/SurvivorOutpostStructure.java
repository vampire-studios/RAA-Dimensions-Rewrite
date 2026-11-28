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
 * Liminal Survivor Outpost: an explorer basecamp carved into an office room of a
 * {@code MEGASTRUCTURE} world, complete with barricaded doorways, bunks, crafting & brewing gear,
 * flickering lanterns, explorer maps, lore logs, and ration caches.
 */
public final class SurvivorOutpostStructure {

	private SurvivorOutpostStructure() {}

	public static LandmarkDefinition atHeight(int startY) {
		return LandmarkDefinition.of(
				"mega_survivor_outpost", "megastructure/survivor_outposts", PlacementGroup.MEGASTRUCTURE, 6, 26,
				TerrainAdaptation.NONE, "underground_structures", null, startY,
				List.of(LandmarkVariant.of("", 1, SurvivorOutpostStructure::buildOutpostNbt))
		);
	}

	private static byte[] buildOutpostNbt(StructurePalette p) {
		TemplateBuilder t = new TemplateBuilder(13, 8, 13);

		// Office shell with worn carpet floor and fluorescent ceiling panels.
		t.fill(0, 0, 0, 12, 0, 12, p::floor);
		t.fill(0, 1, 0, 12, 7, 12, p::wall);
		t.clear(1, 1, 1, 11, 6, 11);
		t.fill(1, 0, 1, 11, 0, 11, vanillaBlock("yellow_terracotta"));
		for (int x : new int[] {3, 9}) {
			for (int z : new int[] {3, 9}) {
				t.set(x, 7, z, vanillaBlock("ochre_froglight"));
			}
		}

		// Barricaded north entrance (narrow walkable gap through timber & sandbag barricade).
		t.clear(5, 1, 0, 7, 3, 0);
		t.set(5, 1, 1, p.planks());
		t.set(7, 1, 1, p.planks());
		t.set(5, 2, 1, p.woodSlab("bottom"));
		t.set(7, 2, 1, p.woodSlab("bottom"));
		t.set(5, 3, 0, p.woodSlab("top"));
		t.set(7, 3, 0, p.woodSlab("top"));

		// Secondary side doorway on east wall.
		t.clear(12, 1, 5, 12, 3, 7);

		// Twin survivor cots along the west wall.
		t.set(1, 1, 3, vanillaBlock("cyan_bed", "facing", "east", "part", "foot", "occupied", "false"));
		t.set(2, 1, 3, vanillaBlock("cyan_bed", "facing", "east", "part", "head", "occupied", "false"));
		t.set(1, 1, 6, vanillaBlock("gray_bed", "facing", "east", "part", "foot", "occupied", "false"));
		t.set(2, 1, 6, vanillaBlock("gray_bed", "facing", "east", "part", "head", "occupied", "false"));
		t.set(1, 1, 4, p.planks());
		t.set(1, 2, 4, lantern(false));

		// Command map table & intel archive in the center/south-west.
		t.fill(5, 1, 5, 7, 1, 7, p.planks());
		t.set(6, 2, 6, lantern(false));
		t.set(5, 2, 5, vanillaBlock("cartography_table"));
		t.set(7, 2, 7, facing("lectern", "north"));
		t.fill(1, 1, 10, 4, 3, 11, vanillaBlock("bookshelf"));

		// Field kitchen, furnace, brewing stand, water cauldron & supply crates along the south/east.
		t.set(6, 1, 11, vanillaBlock("crafting_table"));
		t.set(7, 1, 11, vanillaBlock("furnace", "facing", "north", "lit", "true"));
		t.set(8, 1, 11, vanillaBlock("brewing_stand"));
		t.set(9, 1, 11, vanillaBlock("water_cauldron", "level", "3"));

		t.setBarrel(11, 1, 2, p.survivalLoot());
		t.setBarrel(11, 1, 3, p.survivalLoot());
		t.setChest(11, 1, 9, "west", p.explorerMapLoot());
		t.setChest(11, 1, 10, "west", p.loreLoot());
		t.setChest(11, 1, 11, "west", p.survivalLoot());
		return t.build();
	}
}
