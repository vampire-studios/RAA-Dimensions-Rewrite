package net.vampirestudios.geogenesis_dimensions.structure.niche;

import net.vampirestudios.geogenesis_dimensions.structure.LandmarkDefinition;
import net.vampirestudios.geogenesis_dimensions.structure.LandmarkVariant;
import net.vampirestudios.geogenesis_dimensions.structure.PlacementGroup;
import net.vampirestudios.geogenesis_dimensions.structure.StructurePalette;
import net.vampirestudios.geogenesis_dimensions.structure.TemplateBuilder;
import net.vampirestudios.geogenesis_dimensions.structure.TerrainAdaptation;

import java.util.List;

import static net.vampirestudios.geogenesis_dimensions.structure.StructureBlocks.*;

/** Drowned Dome / Glass Bathysphere: pressurized underwater observatory dome resting on the ocean floor. */
public final class DrownedDomeStructure {

	public static final LandmarkDefinition DEFINITION = LandmarkDefinition.of(
			"drowned_dome", "niche/drowned_domes", PlacementGroup.OCEANIC, 5, 24,
			TerrainAdaptation.BEARD_THIN,
			List.of(
					LandmarkVariant.of("", 3, DrownedDomeStructure::buildBathysphereNbt),
					LandmarkVariant.of("breached", 2, DrownedDomeStructure::buildBreachedDomeNbt)
			)
	);

	private DrownedDomeStructure() {}

	private static byte[] buildBathysphereNbt(StructurePalette p) {
		TemplateBuilder t = new TemplateBuilder(13, 10, 13);
		int cx = 6;
		int cz = 6;

		// Circular weighted masonry base (y=0..1).
		for (int x = 0; x < 13; x++) {
			for (int z = 0; z < 13; z++) {
				double d = Math.hypot(x - cx, z - cz);
				if (d <= 6.2) {
					t.set(x, 0, z, p.foundation(x, 0, z));
					t.set(x, 1, z, d >= 5.0 ? p.accentPolished() : p.floor(x, 1, z));
				}
			}
		}

		// Hemispherical glass-and-rib dome with dry air inside!
		for (int y = 2; y <= 8; y++) {
			for (int x = 0; x < 13; x++) {
				for (int z = 0; z < 13; z++) {
					double dist = Math.sqrt((x - cx) * (x - cx) + (y - 1.5) * (y - 1.5) + (z - cz) * (z - cz));
					if (dist < 4.7) {
						t.set(x, y, z, AIR);
					} else if (dist <= 5.7) {
						boolean rib = (x == cx || z == cz || y == 2);
						t.set(x, y, z, rib ? p.accentBricks() : vanillaBlock("glass"));
					}
				}
			}
		}
		// Crown sea lantern & airlock door on the north face.
		t.set(cx, 7, cz, vanillaBlock("sea_lantern"));
		t.set(cx, 8, cz, p.accentChiseled());
		t.fill(cx - 1, 2, 0, cx + 1, 4, 1, p.accentPolished());
		t.clear(cx, 2, 1, cx, 3, 2);
		t.setDoor(cx, 2, 1, half -> p.door("south", half, "left"));

		// Interior research gear: map table, lectern, sea-lantern floor inlay, treasure chest.
		t.set(cx, 1, cz, vanillaBlock("sea_lantern"));
		t.set(4, 2, 6, vanillaBlock("cartography_table"));
		t.set(8, 2, 6, facing("lectern", "west"));
		t.set(4, 2, 8, vanillaBlock("bookshelf"));
		t.set(8, 2, 8, vanillaBlock("brewing_stand"));
		t.setChest(6, 2, 9, "north", "minecraft:chests/buried_treasure");
		t.setBarrel(6, 2, 3, "minecraft:chests/shipwreck_map");
		return t.build();
	}

	private static byte[] buildBreachedDomeNbt(StructurePalette p) {
		TemplateBuilder t = new TemplateBuilder(13, 9, 13);
		int cx = 6;
		int cz = 6;
		for (int x = 0; x < 13; x++) {
			for (int z = 0; z < 13; z++) {
				double d = Math.hypot(x - cx, z - cz);
				if (d <= 6.0) {
					t.set(x, 0, z, p.foundation(x, 0, z));
					t.set(x, 1, z, d >= 4.8 ? p.accentPolished() : p.floor(x, 1, z));
				}
			}
		}
		for (int y = 2; y <= 7; y++) {
			for (int x = 0; x < 13; x++) {
				for (int z = 0; z < 13; z++) {
					double dist = Math.sqrt((x - cx) * (x - cx) + (y - 1.5) * (y - 1.5) + (z - cz) * (z - cz));
					if (dist >= 4.7 && dist <= 5.7) {
						if (y >= 5 && x >= cx) continue;
						boolean rib = (x == cx || z == cz || y == 2);
						t.set(x, y, z, rib ? p.accentBricks() : vanillaBlock("glass"));
					} else if (dist < 4.7) {
						t.set(x, y, z, water());
					}
				}
			}
		}
		t.set(4, 2, 7, seaPickle(4));
		t.set(8, 2, 5, seaPickle(3));
		t.setChest(6, 2, 8, "north", "minecraft:chests/underwater_ruin_big");
		return t.build();
	}
}
