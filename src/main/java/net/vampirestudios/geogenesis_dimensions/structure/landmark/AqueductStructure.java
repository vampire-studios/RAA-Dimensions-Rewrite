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

/** Stretches of aqueduct, whole or broken. */
public final class AqueductStructure {

	public static final LandmarkDefinition DEFINITION = LandmarkDefinition.of("aqueduct", "aqueducts", PlacementGroup.MEDIUM, 2, 28,
			TerrainAdaptation.BEARD_THIN, List.of(
			LandmarkVariant.of("", 3, AqueductStructure::buildAqueductNbt),
			LandmarkVariant.of("broken", 2, AqueductStructure::buildBrokenAqueductNbt)
	));

	private AqueductStructure() {}

	/** A raised aqueduct fragment with three passable arches and an open water channel. */
	private static byte[] buildAqueductNbt(StructurePalette palette) {
		TemplateBuilder template = new TemplateBuilder(19, 11, 5);

		for (int x = 0; x < 19; x++) {
			for (int z = 0; z < 5; z++) {
				boolean foundation = x % 6 == 0 || x == 18;
				if (foundation) {
					template.place(x, 0, z, palette.foundation(x, 0, z));
				}
			}
		}

		for (int x : new int[] {0, 6, 12, 18}) {
			for (int z = 0; z < 5; z++) {
				for (int y = 1; y <= 7; y++) {
					template.place(x, y, z, y == 4 ? palette.chiseled() : palette.wall(x, y, z));
				}
			}
		}

		for (int spanStart : new int[] {0, 6, 12}) {
			for (int z = 0; z < 5; z++) {
				template.place(spanStart + 1, 7, z, palette.bricks());
				template.place(spanStart + 5, 7, z, palette.bricks());
				template.place(spanStart + 2, 8, z, palette.bricks());
				template.place(spanStart + 4, 8, z, palette.bricks());
				template.place(spanStart + 3, 8, z, palette.chiseled());
			}
		}

		for (int x = 0; x < 19; x++) {
			for (int z = 0; z < 5; z++) {
				template.placeIfEmpty(x, 9, z, z == 0 || z == 4 ? palette.bricks() : palette.tiles());
			}
		}
		for (int x = 0; x < 19; x++) {
			template.place(x, 10, 0, palette.polished());
			template.place(x, 10, 4, palette.polished());
			for (int z = 1; z <= 3; z++) {
				template.place(x, 10, z, Blocks.WATER.defaultBlockState());
			}
		}

		return template.build();
	}

	/** A fractured aqueduct with a dry channel and one collapsed span. */
	private static byte[] buildBrokenAqueductNbt(StructurePalette palette) {
		TemplateBuilder template = new TemplateBuilder(19, 10, 5);

		for (int x : new int[] {0, 6, 12, 18}) {
			for (int z = 0; z < 5; z++) {
				for (int y = 0; y <= (x == 12 ? 4 : 7); y++) {
					template.place(x, y, z, y == 4 ? palette.chiseled() : palette.wall(x, y, z));
				}
			}
		}
		for (int spanStart : new int[] {0, 6}) {
			for (int z = 0; z < 5; z++) {
				template.place(spanStart + 1, 7, z, palette.bricks());
				template.place(spanStart + 5, 7, z, palette.bricks());
				template.place(spanStart + 2, 8, z, palette.bricks());
				template.place(spanStart + 4, 8, z, palette.bricks());
				template.place(spanStart + 3, 8, z, palette.chiseled());
			}
		}
		for (int x = 0; x <= 11; x++) {
			for (int z = 0; z < 5; z++) {
				template.placeIfEmpty(x, 9, z, z == 0 || z == 4 ? palette.bricks() : palette.tiles());
			}
		}
		for (int[] rubble : new int[][] {{13, 1}, {14, 2}, {15, 3}, {16, 1}, {17, 4}}) {
			template.place(rubble[0], 0, rubble[1], palette.foundation(rubble[0], 0, rubble[1]));
			template.place(rubble[0], 1, rubble[1], palette.weathered(rubble[0], 1, rubble[1]));
		}
		return template.build();
	}
}
