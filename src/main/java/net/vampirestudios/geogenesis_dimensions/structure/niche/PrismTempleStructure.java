package net.vampirestudios.geogenesis_dimensions.structure.niche;

import net.vampirestudios.geogenesis_dimensions.structure.LandmarkDefinition;
import net.vampirestudios.geogenesis_dimensions.structure.LandmarkVariant;
import net.vampirestudios.geogenesis_dimensions.structure.PlacementGroup;
import net.vampirestudios.geogenesis_dimensions.structure.StructurePalette;
import net.vampirestudios.geogenesis_dimensions.structure.TemplateBuilder;
import net.vampirestudios.geogenesis_dimensions.structure.TerrainAdaptation;

import java.util.List;

import static net.vampirestudios.geogenesis_dimensions.structure.StructureBlocks.*;

/** Crystal Prism Temple: faceted amethyst-and-glass sanctuary built for crystal gardens and exotic realms. */
public final class PrismTempleStructure {

	public static final LandmarkDefinition DEFINITION = LandmarkDefinition.of(
			"prism_temple", "niche/prism_temples", PlacementGroup.EXOTIC, 5, 26,
			TerrainAdaptation.BEARD_BOX,
			List.of(
					LandmarkVariant.of("", 1, PrismTempleStructure::buildPrismTempleNbt)
			)
	);

	private PrismTempleStructure() {}

	private static byte[] buildPrismTempleNbt(StructurePalette p) {
		TemplateBuilder t = new TemplateBuilder(13, 14, 13);
		int cx = 6;
		int cz = 6;

		// Diamond-shaped stepped stone-and-amethyst dais.
		for (int x = 0; x < 13; x++) {
			for (int z = 0; z < 13; z++) {
				int manhattan = Math.abs(x - cx) + Math.abs(z - cz);
				if (manhattan <= 6) {
					t.set(x, 0, z, p.foundation(x, 0, z));
					if (manhattan <= 5) {
						t.set(x, 1, z, manhattan == 5 ? p.accentPolished() : p.floor(x, 1, z));
					}
				}
			}
		}

		// Four soaring crystal-ribbed prism fins converging at the apex (y=13).
		for (int y = 2; y <= 11; y++) {
			int reach = Math.max(1, 5 - (y - 2) / 2);
			for (int[] dir : new int[][] {{1, 0}, {-1, 0}, {0, 1}, {0, -1}}) {
				int px = cx + dir[0] * reach;
				int pz = cz + dir[1] * reach;
				t.set(px, y, pz, y % 2 == 0 ? vanillaBlock("amethyst_block") : p.accentPolished());
				if (reach >= 2) {
					t.set(cx + dir[0] * (reach - 1), y, cz + dir[1] * (reach - 1), vanillaBlock("tinted_glass"));
				}
			}
		}
		// Crown crystal prism spire.
		t.set(cx, 12, cz, vanillaBlock("sea_lantern"));
		t.set(cx, 13, cz, vanillaBlock("amethyst_cluster", "facing", "up", "waterlogged", "false"));

		// Central crystal focus pedestal & treasure chests.
		t.fill(cx - 1, 2, cz - 1, cx + 1, 2, cz + 1, p.accentChiseled());
		t.set(cx, 3, cz, vanillaBlock("amethyst_block"));
		t.set(cx, 4, cz, vanillaBlock("sea_lantern"));
		t.set(cx, 5, cz, vanillaBlock("amethyst_cluster", "facing", "up", "waterlogged", "false"));
		t.setChest(cx, 2, 3, "south", p.loreLoot());
		t.setChest(cx, 2, 9, "north", "minecraft:chests/end_city_treasure");
		return t.build();
	}
}
