package net.vampirestudios.geogenesis_dimensions.structure.niche;

import net.vampirestudios.geogenesis_dimensions.structure.LandmarkDefinition;
import net.vampirestudios.geogenesis_dimensions.structure.LandmarkVariant;
import net.vampirestudios.geogenesis_dimensions.structure.PlacementGroup;
import net.vampirestudios.geogenesis_dimensions.structure.StructureJson;
import net.vampirestudios.geogenesis_dimensions.structure.StructurePalette;
import net.vampirestudios.geogenesis_dimensions.structure.TemplateBuilder;
import net.vampirestudios.geogenesis_dimensions.structure.TerrainAdaptation;

import java.util.List;

import static net.vampirestudios.geogenesis_dimensions.structure.StructureBlocks.*;

/** Stilted Bog Hut / Witch Apothecary: elevated timber-and-stone wetland cabin over marsh water. */
public final class BogHutStructure {

	public static final LandmarkDefinition DEFINITION = LandmarkDefinition.of(
			"bog_hut", "niche/bog_huts", PlacementGroup.WETLAND_FOREST, 5, 22,
			TerrainAdaptation.BEARD_THIN,
			List.of(
					LandmarkVariant.of("", 1, BogHutStructure::buildBogHutNbt)
			)
	).withSpawnOverrides(StructureJson.SpawnOverride.pieceMonsters(
			new StructureJson.MobSpawn("minecraft:witch", 4, 1, 1)
	));

	private BogHutStructure() {}

	private static byte[] buildBogHutNbt(StructurePalette p) {
		TemplateBuilder t = new TemplateBuilder(9, 10, 11);
		// Tall corner stilts anchoring into wetland mud/water.
		for (int[] stilt : new int[][] {{1, 1}, {7, 1}, {1, 7}, {7, 7}, {1, 9}, {7, 9}}) {
			t.fill(stilt[0], 0, stilt[1], stilt[0], 3, stilt[1], p.log("y"));
		}
		// Elevated plank deck (y=3) & porch (z=7..9).
		t.fill(1, 3, 1, 7, 3, 9, p.planks());
		t.set(4, 2, 10, p.woodStairs("north", "bottom"));
		t.set(4, 1, 10, p.log("y"));

		// Cabin walls (z=1..7, y=4..6).
		t.fill(1, 4, 1, 7, 6, 7, p.planks());
		t.clear(2, 4, 2, 6, 6, 6);
		for (int[] corner : new int[][] {{1, 1}, {7, 1}, {1, 7}, {7, 7}}) {
			t.fill(corner[0], 4, corner[1], corner[0], 6, corner[1], p.log("y"));
		}
		t.clear(4, 4, 7, 4, 5, 7);
		t.setDoor(4, 4, 7, half -> p.door("north", half, "left"));
		t.set(1, 5, 4, p.fence(true, false, true, false));
		t.set(7, 5, 4, p.fence(true, false, true, false));

		// Overhanging witch-hat pitched roof.
		for (int z = 0; z <= 8; z++) {
			t.set(0, 7, z, p.woodStairs("east", "bottom"));
			t.set(8, 7, z, p.woodStairs("west", "bottom"));
			t.set(1, 7, z, p.planks());
			t.set(7, 7, z, p.planks());
			t.set(2, 8, z, p.woodStairs("east", "bottom"));
			t.set(6, 8, z, p.woodStairs("west", "bottom"));
			t.fill(3, 8, z, 5, 8, z, p.planks());
			t.set(4, 9, z, p.woodSlab("bottom"));
		}

		// Apothecary interior: cauldron, brewing stand, mushrooms, survival/potion chest.
		t.set(2, 4, 2, vanillaBlock("water_cauldron", "level", "3"));
		t.set(3, 4, 2, vanillaBlock("brewing_stand"));
		t.set(6, 4, 2, vanillaBlock("crafting_table"));
		t.set(2, 4, 5, vanillaBlock("potted_red_mushroom"));
		t.setChest(6, 4, 5, "west", p.survivalLoot());
		t.set(2, 4, 9, soulLantern(false));
		t.set(6, 4, 9, vanillaBlock("potted_fern"));
		return t.build();
	}
}
