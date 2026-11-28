package net.vampirestudios.geogenesis_dimensions.structure.niche;

import net.vampirestudios.geogenesis_dimensions.structure.LandmarkDefinition;
import net.vampirestudios.geogenesis_dimensions.structure.LandmarkVariant;
import net.vampirestudios.geogenesis_dimensions.structure.PlacementGroup;
import net.vampirestudios.geogenesis_dimensions.structure.StructurePalette;
import net.vampirestudios.geogenesis_dimensions.structure.TemplateBuilder;
import net.vampirestudios.geogenesis_dimensions.structure.TerrainAdaptation;

import java.util.List;

import static net.vampirestudios.geogenesis_dimensions.structure.StructureBlocks.*;

/** Glacier Observatory: frosted polar dome with blue-ice ribs, heated hearth, and star-charting instruments. */
public final class GlacierObservatoryStructure {

	public static final LandmarkDefinition DEFINITION = LandmarkDefinition.of(
			"glacier_observatory", "niche/glacier_observatories", PlacementGroup.CLIMATE, 4, 26,
			TerrainAdaptation.BEARD_BOX,
			List.of(
					LandmarkVariant.of("", 1, GlacierObservatoryStructure::buildGlacierObservatoryNbt)
			)
	);

	private GlacierObservatoryStructure() {}

	private static byte[] buildGlacierObservatoryNbt(StructurePalette p) {
		TemplateBuilder t = new TemplateBuilder(13, 12, 13);
		int cx = 6;
		int cz = 6;

		// Elevated insulated stone platform.
		for (int x = 0; x < 13; x++) {
			for (int z = 0; z < 13; z++) {
				if (Math.hypot(x - cx, z - cz) <= 6.2) {
					t.set(x, 0, z, p.foundation(x, 0, z));
					t.set(x, 1, z, p.floor(x, 1, z));
				}
			}
		}

		// Lower stone drum (y=2..4) and frosted glass-and-blue-ice observatory dome (y=5..10).
		for (int y = 2; y <= 10; y++) {
			for (int x = 0; x < 13; x++) {
				for (int z = 0; z < 13; z++) {
					if (y <= 4) {
						double d = Math.hypot(x - cx, z - cz);
						if (d >= 4.5 && d <= 5.6) {
							t.set(x, y, z, (x == cx || z == cz) ? vanillaBlock("packed_ice") : p.wall(x, y, z));
						} else if (d < 4.5) {
							t.set(x, y, z, AIR);
						}
					} else {
						double dist = Math.sqrt((x - cx) * (x - cx) + (y - 4.5) * (y - 4.5) + (z - cz) * (z - cz));
						if (dist < 4.5) {
							t.set(x, y, z, AIR);
						} else if (dist <= 5.5) {
							boolean rib = (x == cx || z == cz);
							t.set(x, y, z, rib ? vanillaBlock("blue_ice") : vanillaBlock("glass"));
						}
					}
				}
			}
		}
		t.set(cx, 10, cz, p.accentChiseled());
		t.set(cx, 11, cz, vanillaBlock("amethyst_block"));

		// Sheltered north vestibule entrance.
		t.clear(6, 2, 1, 6, 3, 2);
		t.setDoor(6, 2, 1, half -> p.door("south", half, "left"));

		// Interior heated brazier, telescope assembly, star charts, and cold-weather chest.
		t.set(cx, 2, cz, p.accentPolished());
		t.set(cx, 3, cz, vanillaBlock("copper_block"));
		t.set(cx + 1, 4, cz, vanillaBlock("copper_block"));
		t.set(cx + 2, 5, cz, vanillaBlock("amethyst_block"));
		t.set(3, 2, 6, campfire(true));
		t.set(9, 2, 6, vanillaBlock("cartography_table"));
		t.set(8, 2, 8, facing("lectern", "north"));
		t.fill(4, 2, 9, 6, 3, 9, vanillaBlock("bookshelf"));
		t.setChest(7, 2, 9, "north", p.explorerMapLoot());
		t.setBarrel(4, 2, 3, p.survivalLoot());
		t.set(cx, 8, cz, lantern(true));
		return t.build();
	}
}
