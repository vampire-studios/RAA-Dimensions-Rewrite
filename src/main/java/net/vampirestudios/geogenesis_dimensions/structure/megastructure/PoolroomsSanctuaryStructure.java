package net.vampirestudios.geogenesis_dimensions.structure.megastructure;

import net.vampirestudios.geogenesis_dimensions.structure.LandmarkDefinition;
import net.vampirestudios.geogenesis_dimensions.structure.LandmarkVariant;
import net.vampirestudios.geogenesis_dimensions.structure.PlacementGroup;
import net.vampirestudios.geogenesis_dimensions.structure.StructurePalette;
import net.vampirestudios.geogenesis_dimensions.structure.TemplateBuilder;
import net.vampirestudios.geogenesis_dimensions.structure.TerrainAdaptation;

import java.util.List;

import static net.vampirestudios.geogenesis_dimensions.structure.StructureBlocks.*;

/**
 * Poolrooms Aquatic Sanctuary: a serene white-tiled quartz rotunda with a sunken turquoise
 * basin, glowing underwater sea lanterns, arched colonnade pillars, stepping ledges, and
 * hidden cache chests.
 */
public final class PoolroomsSanctuaryStructure {

	private PoolroomsSanctuaryStructure() {}

	public static LandmarkDefinition atHeight(int startY) {
		return LandmarkDefinition.of(
				"mega_poolrooms_sanctuary", "megastructure/poolrooms_sanctuaries", PlacementGroup.MEGASTRUCTURE, 6, 26,
				TerrainAdaptation.NONE, "underground_structures", null, startY,
				List.of(LandmarkVariant.of("", 1, PoolroomsSanctuaryStructure::buildSanctuaryNbt))
		);
	}

	private static byte[] buildSanctuaryNbt(StructurePalette p) {
		TemplateBuilder t = new TemplateBuilder(15, 10, 15);
		// Base basin bed at y=0..2, walkway deck at y=2 (so startY - 2 aligns walkway flush to floor!).
		t.fill(0, 0, 0, 14, 9, 14, vanillaBlock("quartz_bricks"));
		t.clear(1, 3, 1, 13, 8, 13);
		t.fill(1, 2, 1, 13, 2, 13, vanillaBlock("smooth_quartz"));
		t.fill(1, 9, 1, 13, 9, 13, vanillaBlock("smooth_quartz"));

		// Sunken 9x9 turquoise bath basin (x=3..11, z=3..11, y=1..2 water, y=0 tiled floor).
		t.fill(3, 0, 3, 11, 0, 11, vanillaBlock("prismarine_bricks"));
		t.fill(3, 1, 3, 11, 2, 11, water());
		// Glowing sea-lantern tiles recessed in the pool floor.
		for (int x : new int[] {4, 7, 10}) {
			for (int z : new int[] {4, 7, 10}) {
				t.set(x, 0, z, vanillaBlock("sea_lantern"));
			}
		}

		// Central white-tiled island dais with cascading spout pillar.
		t.fill(6, 1, 6, 8, 2, 8, vanillaBlock("quartz_bricks"));
		t.fill(7, 3, 7, 7, 8, 7, vanillaBlock("quartz_pillar", "axis", "y"));
		t.set(7, 5, 7, vanillaBlock("sea_lantern"));

		// Four classical quartz colonnade pillars around the pool corners.
		for (int[] c : new int[][] {{3, 3}, {11, 3}, {3, 11}, {11, 11}}) {
			t.fill(c[0], 1, c[1], c[0], 8, c[1], vanillaBlock("quartz_pillar", "axis", "y"));
		}

		// Four arched entries (north, south, east, west) opening flush at y=3..6.
		t.clear(6, 3, 0, 8, 6, 0);
		t.clear(6, 3, 14, 8, 6, 14);
		t.clear(0, 3, 6, 0, 6, 8);
		t.clear(14, 3, 6, 14, 6, 8);

		// Ceiling light grid.
		for (int x : new int[] {3, 7, 11}) {
			for (int z : new int[] {3, 7, 11}) {
				t.set(x, 9, z, vanillaBlock("pearlescent_froglight"));
			}
		}

		// Reward caches on the center dais and corner alcoves.
		t.setChest(6, 3, 7, "west", p.survivalLoot());
		t.setChest(8, 3, 7, "east", "minecraft:chests/buried_treasure");
		t.setBarrel(1, 3, 1, p.loreLoot());
		return t.build();
	}
}
