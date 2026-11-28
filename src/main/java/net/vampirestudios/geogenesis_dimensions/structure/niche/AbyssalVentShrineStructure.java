package net.vampirestudios.geogenesis_dimensions.structure.niche;

import net.vampirestudios.geogenesis_dimensions.structure.LandmarkDefinition;
import net.vampirestudios.geogenesis_dimensions.structure.LandmarkVariant;
import net.vampirestudios.geogenesis_dimensions.structure.PlacementGroup;
import net.vampirestudios.geogenesis_dimensions.structure.StructurePalette;
import net.vampirestudios.geogenesis_dimensions.structure.TemplateBuilder;
import net.vampirestudios.geogenesis_dimensions.structure.TerrainAdaptation;

import java.util.List;

import static net.vampirestudios.geogenesis_dimensions.structure.StructureBlocks.*;

/** Abyssal Vent Shrine: magma-block hydrothermal chimney ringed by dark masonry obelisks on the ocean floor. */
public final class AbyssalVentShrineStructure {

	public static final LandmarkDefinition DEFINITION = LandmarkDefinition.of(
			"abyssal_vent_shrine", "niche/abyssal_vent_shrines", PlacementGroup.OCEANIC, 5, 22,
			TerrainAdaptation.BEARD_THIN,
			List.of(
					LandmarkVariant.of("", 1, AbyssalVentShrineStructure::buildVentShrineNbt)
			)
	);

	private AbyssalVentShrineStructure() {}

	private static byte[] buildVentShrineNbt(StructurePalette p) {
		TemplateBuilder t = new TemplateBuilder(11, 10, 11);
		int cx = 5;
		int cz = 5;

		// Basalt & accent stone ring floor around a sunken magma caldera.
		for (int x = 0; x < 11; x++) {
			for (int z = 0; z < 11; z++) {
				double d = Math.hypot(x - cx, z - cz);
				if (d <= 5.2) {
					t.set(x, 0, z, d <= 1.8 ? vanillaBlock("magma_block") : p.accentBricks());
					if (d >= 3.0 && d <= 4.8) {
						t.set(x, 1, z, p.floor(x, 1, z));
					}
				}
			}
		}

		// Central hydrothermal chimney stack with magma throat.
		for (int[] wall : new int[][] {{4, 5}, {6, 5}, {5, 4}, {5, 6}}) {
			t.fill(wall[0], 1, wall[1], wall[0], 4, wall[1], vanillaBlock("polished_basalt", "axis", "y"));
			t.set(wall[0], 5, wall[1], p.accentPolished());
		}
		t.set(cx, 1, cz, vanillaBlock("magma_block"));
		t.set(cx, 2, cz, water());
		t.set(cx, 3, cz, water());

		// Four tall abyssal pillars around the vent topped with sea lanterns.
		for (int[] pillar : new int[][] {{2, 2}, {8, 2}, {2, 8}, {8, 8}}) {
			t.fill(pillar[0], 2, pillar[1], pillar[0], 7, pillar[1], p.accentPolished());
			t.set(pillar[0], 5, pillar[1], p.accentChiseled());
			t.set(pillar[0], 8, pillar[1], vanillaBlock("sea_lantern"));
			t.set(pillar[0], 9, pillar[1], vanillaBlock("dark_prismarine"));
		}

		t.set(3, 2, 5, seaPickle(4));
		t.set(7, 2, 5, seaPickle(4));
		t.setChest(5, 2, 9, "north", "minecraft:chests/shipwreck_treasure");
		t.set(5, 2, 1, vanillaBlock("decorated_pot", "facing", "south", "cracked", "false", "waterlogged", "true"));
		return t.build();
	}
}
