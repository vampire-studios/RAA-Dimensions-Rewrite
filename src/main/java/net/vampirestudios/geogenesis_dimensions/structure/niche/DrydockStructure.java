package net.vampirestudios.geogenesis_dimensions.structure.niche;

import net.vampirestudios.geogenesis_dimensions.structure.LandmarkDefinition;
import net.vampirestudios.geogenesis_dimensions.structure.LandmarkVariant;
import net.vampirestudios.geogenesis_dimensions.structure.PlacementGroup;
import net.vampirestudios.geogenesis_dimensions.structure.StructurePalette;
import net.vampirestudios.geogenesis_dimensions.structure.TemplateBuilder;
import net.vampirestudios.geogenesis_dimensions.structure.TerrainAdaptation;

import java.util.List;

import static net.vampirestudios.geogenesis_dimensions.structure.StructureBlocks.*;

/** Shipwreck / Drydock: ribbed timber vessel resting in a coastal cradle or broken on the shore. */
public final class DrydockStructure {

	public static final LandmarkDefinition DEFINITION = LandmarkDefinition.of(
			"drydock", "niche/drydocks", PlacementGroup.COASTAL_RIVER, 4, 26,
			TerrainAdaptation.BEARD_THIN,
			List.of(
					LandmarkVariant.of("", 3, DrydockStructure::buildDrydockNbt),
					LandmarkVariant.of("beached_wreck", 2, DrydockStructure::buildBeachedWreckNbt)
			)
	);

	private DrydockStructure() {}

	private static byte[] buildDrydockNbt(StructurePalette p) {
		TemplateBuilder t = new TemplateBuilder(11, 12, 17);
		// Stone slipway floor & timber keel blocks.
		t.fill(0, 0, 0, 10, 0, 16, p::foundation);
		for (int z : new int[] {3, 6, 9, 12}) {
			t.fill(3, 1, z, 7, 1, z, p.strippedLog("x"));
		}

		// Wooden hull resting in the cradle (z=2..14).
		for (int z = 2; z <= 14; z++) {
			int halfWidth = (z == 2 || z == 14) ? 1 : (z == 3 || z == 13 ? 2 : 3);
			for (int x = 5 - halfWidth; x <= 5 + halfWidth; x++) {
				boolean rim = x == 5 - halfWidth || x == 5 + halfWidth || z == 2 || z == 14;
				t.set(x, 2, z, p.planks());
				if (rim) {
					t.set(x, 3, z, p.planks());
					t.set(x, 4, z, z % 3 == 0 ? p.log("y") : p.planks());
				}
			}
		}
		// Forecastle & quarterdeck planks.
		t.fill(3, 4, 11, 7, 4, 13, p.woodSlab("bottom"));
		t.set(5, 5, 1, p.strippedLog("z"));
		// Mast + furled sail yard.
		t.fill(5, 3, 7, 5, 11, 7, p.log("y"));
		t.fill(2, 9, 7, 8, 9, 7, p.strippedLog("x"));
		t.fill(3, 8, 7, 7, 8, 7, vanillaBlock(p.textileColor() + "_wool"));

		// Side scaffolding along the hull.
		for (int z : new int[] {4, 8, 12}) {
			t.fill(1, 1, z, 1, 4, z, p.fence(false, false, false, false));
			t.fill(9, 1, z, 9, 4, z, p.fence(false, false, false, false));
		}
		t.fill(1, 3, 4, 1, 3, 12, p.woodSlab("top"));
		t.fill(9, 3, 4, 9, 3, 12, p.woodSlab("top"));

		t.setChest(5, 3, 12, "north", "minecraft:chests/shipwreck_map");
		t.setBarrel(4, 3, 10, "minecraft:chests/shipwreck_supply");
		t.set(1, 1, 2, vanillaBlock("crafting_table"));
		t.set(9, 4, 4, lantern(false));
		return t.build();
	}

	private static byte[] buildBeachedWreckNbt(StructurePalette p) {
		TemplateBuilder t = new TemplateBuilder(11, 9, 15);
		// Broken half-buried ribbed hull.
		for (int z = 1; z <= 13; z++) {
			int halfWidth = (z <= 2 || z >= 12) ? 1 : (z <= 3 || z >= 11 ? 2 : 3);
			for (int x = 5 - halfWidth; x <= 5 + halfWidth; x++) {
				if ((x + z) % 7 == 0) continue;
				t.set(x, 0, z, p.planks());
				if (x == 5 - halfWidth || x == 5 + halfWidth) {
					int h = (z % 2 == 0) ? 3 : 2;
					for (int y = 1; y <= h; y++) t.set(x, y, z, z % 3 == 0 ? p.log("y") : p.planks());
				}
			}
		}
		// Snapped mast lying partly across the deck.
		t.fill(5, 1, 6, 5, 6, 6, p.log("y"));
		t.fill(6, 2, 7, 9, 2, 7, p.strippedLog("x"));
		t.setChest(5, 1, 10, "north", "minecraft:chests/shipwreck_treasure");
		t.setBarrel(4, 1, 4, "minecraft:chests/shipwreck_supply");
		return t.build();
	}
}
