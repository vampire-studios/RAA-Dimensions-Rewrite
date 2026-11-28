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

/** Rows of standing columns. */
public final class ColonnadeStructure {

	public static final LandmarkDefinition DEFINITION = LandmarkDefinition.of("colonnade", "colonnades", PlacementGroup.MEDIUM, 3, 22,
			TerrainAdaptation.BEARD_THIN, List.of(
			LandmarkVariant.of("", 1, ColonnadeStructure::buildColonnadeNbt)
	));

	private ColonnadeStructure() {}

	/** A long civic colonnade with a raised central processional walk. */
	private static byte[] buildColonnadeNbt(StructurePalette palette) {
		TemplateBuilder template = new TemplateBuilder(17, 9, 9);

		for (int x = 0; x < 17; x++) {
			for (int z = 0; z < 9; z++) {
				boolean walkway = z >= 3 && z <= 5;
				if (walkway || x % 4 == 0) {
					template.place(x, 0, z, walkway ? palette.tiles() : palette.foundation(x, 0, z));
				}
			}
		}
		for (int x : new int[] {0, 4, 8, 12, 16}) {
			for (int z : new int[] {1, 7}) {
				template.pillar(x, z, 1, 6, palette.polished());
				template.place(x, 7, z, palette.chiseled());
			}
		}
		for (int x = 0; x < 17; x++) {
			template.placeIfEmpty(x, 8, 1, x % 4 == 0 ? palette.chiseled() : palette.bricks());
			template.placeIfEmpty(x, 8, 7, x % 4 == 0 ? palette.chiseled() : palette.bricks());
		}
		template.place(8, 1, 4, Blocks.AMETHYST_BLOCK.defaultBlockState());
		return template.build();
	}
}
