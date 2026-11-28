package net.vampirestudios.geogenesis_dimensions.structure.landmark;

import net.minecraft.world.level.block.Blocks;
import net.vampirestudios.geogenesis_dimensions.structure.LandmarkDefinition;
import net.vampirestudios.geogenesis_dimensions.structure.LandmarkVariant;
import net.vampirestudios.geogenesis_dimensions.structure.PlacementGroup;
import net.vampirestudios.geogenesis_dimensions.structure.StructurePalette;
import net.vampirestudios.geogenesis_dimensions.structure.TemplateBuilder;
import net.vampirestudios.geogenesis_dimensions.structure.TerrainAdaptation;

import java.util.List;

import static net.vampirestudios.geogenesis_dimensions.structure.LandmarkShapes.*;
import static net.vampirestudios.geogenesis_dimensions.structure.StructureBlocks.*;

/** Courts sunk below the surrounding ground. */
public final class SunkenCourtStructure {

	public static final LandmarkDefinition DEFINITION = LandmarkDefinition.of("sunken_court", "sunken_courts", PlacementGroup.MEDIUM, 2, 24,
			TerrainAdaptation.BEARD_BOX, List.of(
			LandmarkVariant.of("", 1, SunkenCourtStructure::buildSunkenCourtNbt)
	));

	private SunkenCourtStructure() {}

	/** A stepped ritual court whose raised perimeter makes the center appear sunken. */
	private static byte[] buildSunkenCourtNbt(StructurePalette palette) {
		TemplateBuilder template = new TemplateBuilder(15, 7, 15);
		int center = 7;

		for (int x = 0; x < 15; x++) {
			for (int z = 0; z < 15; z++) {
				int ring = Math.max(Math.abs(x - center), Math.abs(z - center));
				if (ring <= 7) {
					template.place(x, 0, z, ring >= 6 ? palette.foundation(x, 0, z) : palette.floor(x, 0, z));
				}
				if (ring >= 5) {
					template.place(x, 1, z, palette.bricks());
				}
				if (ring == 7) {
					template.place(x, 2, z, palette.polished());
				}
			}
		}
		for (int[] stair : new int[][] {
				{7, 0, 3}, {7, 1, 2}, {7, 2, 1},
				{7, 12, 1}, {7, 13, 2}, {7, 14, 3},
				{0, 7, 3}, {1, 7, 2}, {2, 7, 1},
				{12, 7, 1}, {13, 7, 2}, {14, 7, 3}
		}) {
			template.placeIfEmpty(stair[0], stair[2], stair[1], palette.tiles());
		}
		for (int x = 5; x <= 9; x++) {
			for (int z = 5; z <= 9; z++) {
				if (x == 5 || x == 9 || z == 5 || z == 9) {
					template.place(x, 1, z, palette.polished());
				}
			}
		}
		template.place(7, 1, 7, Blocks.WATER.defaultBlockState());
		template.place(7, 2, 7, Blocks.AMETHYST_BLOCK.defaultBlockState());
		return template.build();
	}
}
