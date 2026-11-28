package net.vampirestudios.geogenesis_dimensions.structure.niche;

import net.vampirestudios.geogenesis_dimensions.structure.LandmarkDefinition;
import net.vampirestudios.geogenesis_dimensions.structure.LandmarkVariant;
import net.vampirestudios.geogenesis_dimensions.structure.PlacementGroup;
import net.vampirestudios.geogenesis_dimensions.structure.StructurePalette;
import net.vampirestudios.geogenesis_dimensions.structure.TemplateBuilder;
import net.vampirestudios.geogenesis_dimensions.structure.TerrainAdaptation;

import java.util.List;

import static net.vampirestudios.geogenesis_dimensions.structure.StructureBlocks.*;

/** Sunken Boardwalk Shrine: stilted wooden wetland causeway converging on a lantern-lit marsh altar. */
public final class BoardwalkShrineStructure {

	public static final LandmarkDefinition DEFINITION = LandmarkDefinition.of(
			"boardwalk_shrine", "niche/boardwalk_shrines", PlacementGroup.WETLAND_FOREST, 5, 22,
			TerrainAdaptation.BEARD_THIN,
			List.of(
					LandmarkVariant.of("", 1, BoardwalkShrineStructure::buildBoardwalkShrineNbt)
			)
	);

	private BoardwalkShrineStructure() {}

	private static byte[] buildBoardwalkShrineNbt(StructurePalette p) {
		TemplateBuilder t = new TemplateBuilder(11, 8, 13);
		// Wooden pilings & boardwalk causeway leading from z=0 to central shrine deck (z=4..10).
		for (int z : new int[] {0, 3, 5, 9}) {
			t.fill(4, 0, z, 4, 2, z, p.log("y"));
			t.fill(6, 0, z, 6, 2, z, p.log("y"));
		}
		t.fill(4, 2, 0, 6, 2, 4, p.planks());
		t.fill(2, 2, 4, 8, 2, 10, p.planks());
		for (int[] corner : new int[][] {{2, 4}, {8, 4}, {2, 10}, {8, 10}}) {
			t.fill(corner[0], 0, corner[1], corner[0], 6, corner[1], p.log("y"));
		}

		// Open wooden shrine pavilion roof over the marsh altar.
		t.fill(2, 6, 4, 8, 6, 10, p.woodSlab("bottom"));
		t.fill(3, 7, 5, 7, 7, 9, p.woodSlab("bottom"));
		t.set(5, 6, 7, lantern(true));

		// Mossy chiseled stone marsh altar + offerings.
		t.fill(4, 3, 6, 6, 3, 8, p.accentPolished());
		t.set(5, 4, 7, p.accentChiseled());
		t.set(4, 4, 7, candles(3, true));
		t.set(6, 4, 7, candles(3, true));
		t.setChest(5, 3, 9, "north", p.survivalLoot());
		t.set(2, 3, 6, vanillaBlock("moss_block"));
		t.set(8, 3, 8, vanillaBlock("moss_block"));
		t.set(4, 3, 1, soulLantern(false));
		return t.build();
	}
}
