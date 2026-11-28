package net.vampirestudios.geogenesis_dimensions.structure.civilization;

import net.vampirestudios.geogenesis_dimensions.structure.LandmarkDefinition;
import net.vampirestudios.geogenesis_dimensions.structure.LandmarkVariant;
import net.vampirestudios.geogenesis_dimensions.structure.PlacementGroup;
import net.vampirestudios.geogenesis_dimensions.structure.StructurePalette;
import net.vampirestudios.geogenesis_dimensions.structure.TemplateBuilder;
import net.vampirestudios.geogenesis_dimensions.structure.TerrainAdaptation;

import java.util.List;

import static net.vampirestudios.geogenesis_dimensions.structure.StructureBlocks.*;

/** Totem Circle (Tech 1-2): sacred ring of carved stone-and-timber totems surrounding a central ritual fire. */
public final class TotemCircleStructure {

	public static final LandmarkDefinition DEFINITION = LandmarkDefinition.of(
			"totem_circle", "civilizations/totem_circles", PlacementGroup.CIVILIZATION_FRONTIER, 5, 22,
			TerrainAdaptation.BEARD_THIN,
			List.of(
					LandmarkVariant.of("", 1, TotemCircleStructure::buildTotemCircleNbt)
			)
	);

	private TotemCircleStructure() {}

	private static byte[] buildTotemCircleNbt(StructurePalette p) {
		TemplateBuilder t = new TemplateBuilder(13, 9, 13);
		int cx = 6;
		int cz = 6;

		// Ringed ceremonial clearing.
		for (int x = 0; x < 13; x++) {
			for (int z = 0; z < 13; z++) {
				double d = Math.hypot(x - cx, z - cz);
				if (d <= 5.8 && (d <= 2.4 || (x + z) % 2 == 0)) {
					t.set(x, 0, z, d <= 2.4 ? p.floor(x, 0, z) : p.foundation(x, 0, z));
				}
			}
		}

		// Central ritual fire altar.
		t.fill(5, 1, 5, 7, 1, 7, p.accentPolished());
		t.set(cx, 2, cz, campfire(true));
		t.set(cx, 1, 4, candles(3, true));
		t.set(cx, 1, 8, candles(3, true));

		// Six tall carved totems arranged around the circle.
		int[][] totems = {{6, 1}, {10, 3}, {10, 9}, {6, 11}, {2, 9}, {2, 3}};
		for (int i = 0; i < totems.length; i++) {
			int tx = totems[i][0];
			int tz = totems[i][1];
			t.set(tx, 1, tz, p.accentPolished());
			t.set(tx, 2, tz, p.log("y"));
			t.set(tx, 3, tz, p.accentChiseled());
			t.set(tx, 4, tz, p.strippedLog("y"));
			t.set(tx, 5, tz, (i % 2 == 0) ? vanillaBlock("carved_pumpkin", "facing", "south") : p.chiseled());
			t.set(tx, 6, tz, p.woodSlab("bottom"));
			if (i % 2 == 0) t.set(tx, 7, tz, lantern(false));
		}

		// Offering chest & bone accents.
		t.setChest(6, 1, 9, "north", "minecraft:chests/simple_dungeon");
		t.set(4, 1, 6, vanillaBlock("bone_block", "axis", "y"));
		t.set(8, 1, 6, vanillaBlock("bone_block", "axis", "y"));
		return t.build();
	}
}
