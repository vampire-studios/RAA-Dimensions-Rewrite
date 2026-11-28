package net.vampirestudios.geogenesis_dimensions.structure.niche;

import net.vampirestudios.geogenesis_dimensions.structure.LandmarkDefinition;
import net.vampirestudios.geogenesis_dimensions.structure.LandmarkVariant;
import net.vampirestudios.geogenesis_dimensions.structure.PlacementGroup;
import net.vampirestudios.geogenesis_dimensions.structure.StructurePalette;
import net.vampirestudios.geogenesis_dimensions.structure.TemplateBuilder;
import net.vampirestudios.geogenesis_dimensions.structure.TerrainAdaptation;

import java.util.List;

import static net.vampirestudios.geogenesis_dimensions.structure.StructureBlocks.*;

/** Caravanserai / Oasis Cistern: walled arid courtyard around a shaded central water basin and merchant alcoves. */
public final class CaravanseraiStructure {

	public static final LandmarkDefinition DEFINITION = LandmarkDefinition.of(
			"caravanserai", "niche/caravanserais", PlacementGroup.CLIMATE, 5, 28,
			TerrainAdaptation.BEARD_BOX,
			List.of(
					LandmarkVariant.of("", 1, CaravanseraiStructure::buildCaravanseraiNbt)
			)
	);

	private CaravanseraiStructure() {}

	private static byte[] buildCaravanseraiNbt(StructurePalette p) {
		TemplateBuilder t = new TemplateBuilder(17, 9, 17);
		// Paved courtyard floor.
		t.fill(0, 0, 0, 16, 0, 16, p::floor);

		// Walled perimeter with arched main gate on the north face.
		for (int x = 0; x < 17; x++) {
			for (int z = 0; z < 17; z++) {
				boolean edge = x == 0 || x == 16 || z == 0 || z == 16;
				if (!edge) continue;
				t.fill(x, 1, z, x, 5, z, p::wall);
				if ((x + z) % 2 == 0) t.set(x, 6, z, p.polishedSlab("bottom"));
			}
		}
		for (int[] corner : new int[][] {{0, 0}, {16, 0}, {0, 16}, {16, 16}}) {
			t.fill(corner[0], 1, corner[1], corner[0], 7, corner[1], p.accentPolished());
			t.set(corner[0], 8, corner[1], lantern(false));
		}
		// Wide arched caravan gateway on north wall.
		t.clear(7, 1, 0, 9, 4, 0);
		t.fill(6, 5, 0, 10, 6, 0, p.accentChiseled());

		// Shaded merchant colonnade alcoves along east, west, and south walls.
		t.fill(1, 4, 3, 3, 4, 15, woolSlab(p.textileColor(), "bottom"));
		t.fill(13, 4, 3, 15, 4, 15, woolSlab(p.accentTextileColor(), "bottom"));
		t.fill(3, 4, 13, 13, 4, 15, woolSlab(p.textileColor(), "bottom"));
		for (int z : new int[] {3, 7, 11, 13}) {
			t.fill(3, 1, z, 3, 3, z, p.accentPolished());
			t.fill(13, 1, z, 13, 3, z, p.accentPolished());
		}

		// Central sunken oasis cistern with shaded pergola.
		t.fill(6, 0, 6, 10, 0, 10, p.accentBricks());
		t.fill(7, 0, 7, 9, 0, 9, water());
		t.set(8, 0, 8, vanillaBlock("sea_lantern"));
		for (int[] post : new int[][] {{6, 6}, {10, 6}, {6, 10}, {10, 10}}) {
			t.fill(post[0], 1, post[1], post[0], 4, post[1], p.log("y"));
		}
		t.fill(6, 5, 6, 10, 5, 10, p.woodSlab("bottom"));
		t.set(8, 4, 8, lantern(true));

		// Merchant goods, carpets, hay bales, and desert trade chests.
		t.set(2, 1, 5, vanillaBlock("hay_block", "axis", "y"));
		t.set(2, 1, 6, vanillaBlock("hay_block", "axis", "y"));
		t.setBarrel(2, 1, 9, "minecraft:chests/village/village_desert_house");
		t.setChest(2, 1, 11, "east", "minecraft:chests/desert_pyramid");
		t.setBed(14, 1, 6, "south", p.textileColor());
		t.setBed(14, 1, 10, "south", p.accentTextileColor());
		t.setChest(8, 1, 14, "north", "minecraft:chests/village/village_desert_house");
		t.set(6, 1, 14, vanillaBlock("decorated_pot", "facing", "north", "cracked", "false", "waterlogged", "false"));
		t.set(10, 1, 14, vanillaBlock("decorated_pot", "facing", "north", "cracked", "false", "waterlogged", "false"));
		return t.build();
	}
}
