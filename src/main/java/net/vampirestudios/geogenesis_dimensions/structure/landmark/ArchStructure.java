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

/** Free-standing arches, whole, collapsed or paired. */
public final class ArchStructure {

	public static final LandmarkDefinition DEFINITION = LandmarkDefinition.of("arch", "arches", PlacementGroup.MEDIUM, 5, 20,
			TerrainAdaptation.BEARD_THIN, List.of(
			LandmarkVariant.of("", 4, ArchStructure::buildArchNbt),
			LandmarkVariant.of("collapsed", 2, ArchStructure::buildCollapsedArchNbt),
			LandmarkVariant.of("twin", 1, ArchStructure::buildTwinArchNbt)
	));

	private ArchStructure() {}

	/** A thick ceremonial arch with stepped voussoirs and side buttresses. */
	private static byte[] buildArchNbt(StructurePalette palette) {
		TemplateBuilder template = new TemplateBuilder(9, 8, 5);

		for (int x = 0; x < 9; x++) {
			for (int z = 0; z < 5; z++) {
				boolean path = z == 2;
				boolean plinth = (x <= 2 || x >= 6) && z >= 1 && z <= 3;
				if (path || plinth) {
					template.place(x, 0, z, plinth ? palette.foundation(x, 0, z) : palette.tiles());
				}
			}
		}

		for (int y = 1; y <= 5; y++) {
			for (int z = 1; z <= 3; z++) {
				template.place(2, y, z, y == 3 ? palette.chiseled() : palette.weathered(2, y, z));
				template.place(6, y, z, y == 4 ? palette.chiseled() : palette.weathered(6, y, z));
			}
		}

		for (int z = 1; z <= 3; z++) {
			template.place(3, 6, z, palette.bricks());
			template.place(4, 7, z, z == 2 ? palette.chiseled() : palette.polished());
			template.place(5, 6, z, palette.bricks());
		}

		for (int[] buttress : new int[][] {{1, 1}, {1, 3}, {7, 1}, {7, 3}}) {
			template.pillar(buttress[0], buttress[1], 1, 3, palette.polished());
			template.place(buttress[0], 4, buttress[1], palette.chiseled());
		}

		return template.build();
	}

	/** A heavily damaged arch whose surviving half frames a rubble-strewn path. */
	private static byte[] buildCollapsedArchNbt(StructurePalette palette) {
		TemplateBuilder template = new TemplateBuilder(11, 7, 7);

		for (int x = 0; x < 11; x++) {
			for (int z = 1; z <= 5; z++) {
				if (z == 3 || x <= 3 || x >= 7) {
					template.place(x, 0, z, z == 3 ? palette.tiles() : palette.foundation(x, 0, z));
				}
			}
		}

		for (int y = 1; y <= 5; y++) {
			for (int z = 2; z <= 4; z++) {
				template.place(2, y, z, palette.wall(2, y, z));
				if (y <= 3) {
					template.place(8, y, z, palette.weathered(8, y, z));
				}
			}
		}
		for (int z = 2; z <= 4; z++) {
			template.place(3, 6, z, palette.bricks());
			template.place(4, 6, z, z == 3 ? palette.chiseled() : palette.bricks());
		}
		for (int[] rubble : new int[][] {{6, 1}, {7, 2}, {8, 5}, {9, 4}, {5, 5}}) {
			template.place(rubble[0], 1, rubble[1], palette.weathered(rubble[0], 1, rubble[1]));
		}
		return template.build();
	}

	/** A long ceremonial gateway composed of two adjacent arches. */
	private static byte[] buildTwinArchNbt(StructurePalette palette) {
		TemplateBuilder template = new TemplateBuilder(15, 9, 5);

		for (int x = 0; x < 15; x++) {
			for (int z = 0; z < 5; z++) {
				if (z == 2 || x <= 2 || (x >= 6 && x <= 8) || x >= 12) {
					template.place(x, 0, z, z == 2 ? palette.tiles() : palette.foundation(x, 0, z));
				}
			}
		}

		for (int x : new int[] {2, 7, 12}) {
			for (int z = 1; z <= 3; z++) {
				for (int y = 1; y <= 6; y++) {
					template.place(x, y, z, y == 4 ? palette.chiseled() : palette.wall(x, y, z));
				}
			}
		}
		for (int spanStart : new int[] {2, 7}) {
			for (int z = 1; z <= 3; z++) {
				template.place(spanStart + 1, 7, z, palette.bricks());
				template.place(spanStart + 4, 7, z, palette.bricks());
				template.place(spanStart + 2, 8, z, palette.polished());
				template.place(spanStart + 3, 8, z, palette.polished());
			}
		}
		return template.build();
	}
}
