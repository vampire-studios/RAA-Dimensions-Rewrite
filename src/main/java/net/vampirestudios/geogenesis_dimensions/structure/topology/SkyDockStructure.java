package net.vampirestudios.geogenesis_dimensions.structure.topology;

import net.vampirestudios.geogenesis_dimensions.structure.LandmarkDefinition;
import net.vampirestudios.geogenesis_dimensions.structure.LandmarkVariant;
import net.vampirestudios.geogenesis_dimensions.structure.PlacementGroup;
import net.vampirestudios.geogenesis_dimensions.structure.StructurePalette;
import net.vampirestudios.geogenesis_dimensions.structure.TemplateBuilder;
import net.vampirestudios.geogenesis_dimensions.structure.TerrainAdaptation;

import java.util.List;

import static net.vampirestudios.geogenesis_dimensions.structure.StructureBlocks.*;

/** Sky-Dock / Airship Mooring: cantilevered timber-and-stone pier for floating-island and columnar worlds. */
public final class SkyDockStructure {

	public static final LandmarkDefinition DEFINITION = LandmarkDefinition.of(
			"sky_dock", "topology/sky_docks", PlacementGroup.TOPOLOGY, 5, 26,
			TerrainAdaptation.BEARD_THIN,
			List.of(
					LandmarkVariant.of("", 3, SkyDockStructure::buildSkyDockNbt),
					LandmarkVariant.of("weathered", 2, SkyDockStructure::buildWeatheredSkyDockNbt)
			)
	);

	private SkyDockStructure() {}

	private static byte[] buildSkyDockNbt(StructurePalette p) {
		TemplateBuilder t = new TemplateBuilder(11, 13, 17);
		// Heavy stone anchor quay at z=0..5.
		t.fill(0, 0, 0, 10, 1, 5, p::foundation);
		t.fill(1, 2, 1, 9, 2, 5, p::floor);
		// Stone mooring bollards on quay corners.
		for (int[] post : new int[][] {{1, 1}, {9, 1}, {1, 5}, {9, 5}}) {
			t.fill(post[0], 3, post[1], post[0], 4, post[1], p.accentPolished());
			t.set(post[0], 5, post[1], lantern(false));
		}

		// Cantilevered timber airship pier extending to z=16.
		t.fill(3, 2, 6, 7, 2, 15, p.planks());
		t.fill(4, 1, 6, 6, 1, 12, p.strippedLog("z"));
		// Diagonal support braces underneath.
		t.set(4, 0, 6, p.log("y"));
		t.set(6, 0, 6, p.log("y"));
		t.set(4, 1, 13, p.woodSlab("top"));
		t.set(6, 1, 13, p.woodSlab("top"));
		// Side railings & mooring cleats.
		for (int z = 6; z <= 15; z++) {
			t.set(3, 3, z, z % 3 == 0 ? p.log("y") : p.fence(true, false, true, false));
			t.set(7, 3, z, z % 3 == 0 ? p.log("y") : p.fence(true, false, true, false));
		}
		// Tall mooring mast at the pier tip.
		t.fill(5, 3, 15, 5, 11, 15, p.log("y"));
		t.fill(3, 9, 15, 7, 9, 15, p.strippedLog("x"));
		t.set(3, 8, 15, lantern(true));
		t.set(7, 8, 15, lantern(true));
		t.set(5, 12, 15, vanillaBlock("amethyst_block"));
		// Pennant sail in dimension textile colors.
		t.fill(4, 10, 15, 6, 10, 15, vanillaBlock(p.textileColor() + "_wool"));
		t.set(5, 11, 14, vanillaBlock(p.accentTextileColor() + "_wool"));

		// Covered cargo shelter on the quay.
		for (int[] post : new int[][] {{2, 1}, {2, 4}, {8, 1}, {8, 4}}) {
			t.fill(post[0], 3, post[1], post[0], 5, post[1], p.log("y"));
		}
		t.fill(2, 6, 1, 8, 6, 4, woolSlab(p.textileColor(), "bottom"));
		t.setBarrel(3, 3, 2, "minecraft:chests/village/village_cartographer");
		t.setBarrel(4, 3, 2, "minecraft:chests/shipwreck_supply");
		t.set(7, 3, 2, vanillaBlock("cartography_table"));
		t.setChest(6, 3, 2, "south", "minecraft:chests/end_city_treasure");
		t.set(5, 3, 4, bell("floor", "south"));
		return t.build();
	}

	private static byte[] buildWeatheredSkyDockNbt(StructurePalette p) {
		TemplateBuilder t = new TemplateBuilder(11, 11, 15);
		t.fill(0, 0, 0, 10, 1, 5, p::foundation);
		t.fill(1, 2, 1, 9, 2, 5, p::floor);
		for (int z = 6; z <= 13; z++) {
			for (int x = 3; x <= 7; x++) {
				if ((x + z) % 5 != 0 && !(z >= 12 && x == 7)) {
					t.set(x, 2, z, p.planks());
				}
			}
		}
		t.fill(3, 3, 6, 3, 4, 6, p.log("y"));
		t.fill(7, 3, 9, 7, 4, 9, p.log("y"));
		t.fill(5, 3, 13, 5, 8, 13, p.log("y"));
		t.set(5, 9, 13, lantern(false));
		t.setBarrel(2, 3, 3, "minecraft:chests/shipwreck_supply");
		t.setChest(8, 3, 3, "west", "minecraft:chests/simple_dungeon");
		t.set(4, 3, 1, p.accentPolished());
		t.set(6, 3, 1, p.accentPolished());
		return t.build();
	}
}
