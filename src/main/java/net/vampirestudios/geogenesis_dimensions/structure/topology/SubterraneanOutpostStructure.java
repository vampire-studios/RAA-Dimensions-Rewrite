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
 * Subterranean Outpost / Crystal Rig: an underground surveyor camp and crystal extraction rig
 * placed in cave biomes and enclosed/cavernous dimensions.
 */
public final class SubterraneanOutpostStructure {

	public static final LandmarkDefinition DEFINITION = LandmarkDefinition.of(
			"subterranean_outpost", "topology/subterranean_outposts", PlacementGroup.TOPOLOGY, 5, 26,
			TerrainAdaptation.ENCAPSULATE, "underground_structures", null, 28,
			List.of(
					LandmarkVariant.of("", 3, SubterraneanOutpostStructure::buildCrystalRigNbt),
					LandmarkVariant.of("camp", 2, SubterraneanOutpostStructure::buildSurveyorCampNbt)
			)
	);

	private SubterraneanOutpostStructure() {}

	private static byte[] buildCrystalRigNbt(StructurePalette p) {
		TemplateBuilder t = new TemplateBuilder(13, 9, 13);
		// Carved cavern bay with paved timber-and-stone floor.
		t.fill(0, 0, 0, 12, 0, 12, p::foundation);
		t.fill(1, 0, 1, 11, 0, 11, p::floor);
		t.clear(1, 1, 1, 11, 7, 11);
		// Timber gantry frame over a crystal extraction cluster.
		for (int[] post : new int[][] {{2, 2}, {10, 2}, {2, 10}, {10, 10}}) {
			t.fill(post[0], 1, post[1], post[0], 6, post[1], p.log("y"));
		}
		for (int x = 2; x <= 10; x++) {
			t.set(x, 6, 2, p.strippedLog("x"));
			t.set(x, 6, 10, p.strippedLog("x"));
		}
		for (int z = 2; z <= 10; z++) {
			t.set(2, 6, z, p.strippedLog("z"));
			t.set(10, 6, z, p.strippedLog("z"));
		}
		t.fill(2, 7, 2, 10, 7, 10, p.woodSlab("bottom"));
		t.clear(5, 7, 5, 7, 7, 7);

		// Central amethyst crystal vein & iron-bar extraction cage.
		t.fill(5, 1, 5, 7, 1, 7, vanillaBlock("amethyst_block"));
		t.set(6, 2, 6, vanillaBlock("amethyst_block"));
		t.set(6, 3, 6, vanillaBlock("amethyst_cluster", "facing", "up", "waterlogged", "false"));
		t.set(5, 2, 6, vanillaBlock("amethyst_cluster", "facing", "up", "waterlogged", "false"));
		t.set(7, 2, 6, vanillaBlock("amethyst_cluster", "facing", "up", "waterlogged", "false"));
		t.fill(6, 4, 6, 6, 6, 6, ironBars());

		// Research benches, brewing stand, lanterns, supply chests.
		t.set(3, 1, 3, vanillaBlock("cartography_table"));
		t.set(4, 1, 3, vanillaBlock("brewing_stand"));
		t.set(9, 1, 3, vanillaBlock("blast_furnace", "facing", "south", "lit", "false"));
		t.set(8, 1, 3, vanillaBlock("crafting_table"));
		t.setChest(3, 1, 9, "north", "minecraft:chests/abandoned_mineshaft");
		t.setBarrel(4, 1, 9, "minecraft:chests/village/village_cartographer");
		t.setChest(9, 1, 9, "north", "minecraft:chests/stronghold_corridor");
		t.set(3, 5, 3, lantern(true));
		t.set(9, 5, 3, lantern(true));
		t.set(3, 5, 9, lantern(true));
		t.set(9, 5, 9, lantern(true));
		return t.build();
	}

	private static byte[] buildSurveyorCampNbt(StructurePalette p) {
		TemplateBuilder t = new TemplateBuilder(11, 7, 11);
		t.fill(0, 0, 0, 10, 0, 10, p::foundation);
		t.fill(1, 0, 1, 9, 0, 9, p::floor);
		t.clear(1, 1, 1, 9, 5, 9);
		for (int[] post : new int[][] {{1, 1}, {9, 1}, {1, 9}, {9, 9}}) {
			t.fill(post[0], 1, post[1], post[0], 4, post[1], p.log("y"));
		}
		t.fill(1, 5, 1, 9, 5, 9, p.woodSlab("bottom"));
		t.set(5, 1, 5, campfire(true));
		t.setBed(2, 1, 3, "south", p.textileColor());
		t.setBed(8, 1, 3, "south", p.accentTextileColor());
		t.set(3, 1, 8, vanillaBlock("cartography_table"));
		t.set(4, 1, 8, facing("lectern", "north"));
		t.setBarrel(7, 1, 8, "minecraft:chests/abandoned_mineshaft");
		t.setChest(8, 1, 8, "north", "minecraft:chests/simple_dungeon");
		t.set(2, 4, 2, lantern(true));
		t.set(8, 4, 8, lantern(true));
		return t.build();
	}
}
