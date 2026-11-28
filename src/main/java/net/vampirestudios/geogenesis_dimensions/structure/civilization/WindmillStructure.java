package net.vampirestudios.geogenesis_dimensions.structure.civilization;

import net.vampirestudios.geogenesis_dimensions.structure.LandmarkDefinition;
import net.vampirestudios.geogenesis_dimensions.structure.LandmarkVariant;
import net.vampirestudios.geogenesis_dimensions.structure.PlacementGroup;
import net.vampirestudios.geogenesis_dimensions.structure.StructurePalette;
import net.vampirestudios.geogenesis_dimensions.structure.TemplateBuilder;
import net.vampirestudios.geogenesis_dimensions.structure.TerrainAdaptation;

import java.util.List;

import static net.vampirestudios.geogenesis_dimensions.structure.StructureBlocks.*;

/** Windmill (Tech 3): tapered masonry-and-timber grain tower with crossed textile sails. */
public final class WindmillStructure {

	public static final LandmarkDefinition DEFINITION = LandmarkDefinition.of(
			"windmill", "civilizations/windmills", PlacementGroup.CIVILIZATION_OUTPOST, 4, 28,
			TerrainAdaptation.BEARD_BOX,
			List.of(
					LandmarkVariant.of("", 1, WindmillStructure::buildWindmillNbt)
			)
	);

	private WindmillStructure() {}

	private static byte[] buildWindmillNbt(StructurePalette p) {
		TemplateBuilder t = new TemplateBuilder(13, 20, 11);
		int cx = 6;
		int cz = 6;

		// Circular stone ground plinth & lower tower (y=0..6).
		for (int x = 2; x <= 10; x++) {
			for (int z = 2; z <= 10; z++) {
				double d = Math.hypot(x - cx, z - cz);
				if (d <= 4.3) {
					t.set(x, 0, z, p.foundation(x, 0, z));
				}
			}
		}
		for (int y = 1; y <= 13; y++) {
			double outer = y <= 5 ? 3.8 : (y <= 10 ? 3.2 : 2.8);
			double inner = outer - 1.1;
			for (int x = 2; x <= 10; x++) {
				for (int z = 2; z <= 10; z++) {
					double d = Math.hypot(x - cx, z - cz);
					if (d <= outer && d >= inner) {
						t.set(x, y, z, y <= 6 ? p.wall(x, y, z) : p.planks());
					} else if (d < inner) {
						t.set(x, y, z, AIR);
					}
				}
			}
		}
		// Ground doorway & interior floors + ladder.
		t.clear(6, 1, 9, 6, 3, 10);
		t.setDoor(6, 1, 9, half -> p.door("north", half, "left"));
		t.fill(5, 5, 5, 7, 5, 7, p.planks());
		t.fill(5, 10, 5, 7, 10, 7, p.planks());
		for (int y = 1; y <= 13; y++) t.set(7, y, 6, ladder("west"));

		// Conical wooden cap (y=14..17).
		t.fill(3, 14, 3, 9, 14, 9, p.accentBricks());
		t.fill(4, 15, 4, 8, 15, 8, p.planks());
		t.fill(5, 16, 5, 7, 16, 7, p.woodSlab("bottom"));
		t.set(cx, 17, cz, p.accentChiseled());

		// Hub axle projecting north (z=2) & four large crossed textile sails!
		int hubY = 12;
		t.fill(cx, hubY, 2, cx, hubY, 4, p.strippedLog("z"));
		t.set(cx, hubY, 1, p.accentChiseled());
		String sailWool = p.textileColor() + "_wool";
		String trimWool = p.accentTextileColor() + "_wool";
		// Vertical arms (up & down).
		for (int dy = 1; dy <= 6; dy++) {
			t.set(cx, hubY + dy, 2, p.fence(false, false, false, false));
			t.set(cx + 1, hubY + dy, 2, vanillaBlock(dy == 6 ? trimWool : sailWool));
			t.set(cx, hubY - dy, 2, p.fence(false, false, false, false));
			t.set(cx - 1, hubY - dy, 2, vanillaBlock(dy == 6 ? trimWool : sailWool));
		}
		// Horizontal arms (east & west).
		for (int dx = 1; dx <= 5; dx++) {
			t.set(cx + dx, hubY, 2, p.fence(false, false, false, false));
			t.set(cx + dx, hubY - 1, 2, vanillaBlock(dx == 5 ? trimWool : sailWool));
			t.set(cx - dx, hubY, 2, p.fence(false, false, false, false));
			t.set(cx - dx, hubY + 1, 2, vanillaBlock(dx == 5 ? trimWool : sailWool));
		}

		// Grain sacks, hay bales, barrels, and farmer chest.
		t.set(4, 1, 5, vanillaBlock("hay_block", "axis", "y"));
		t.set(4, 2, 5, vanillaBlock("hay_block", "axis", "y"));
		t.setBarrel(5, 1, 4, "minecraft:chests/village/village_plains_house");
		t.setChest(8, 1, 5, "west", "minecraft:chests/village/village_plains_house");
		t.set(6, 4, 6, lantern(true));
		return t.build();
	}
}
