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

/** Toppled columns lying in the grass. */
public final class FallenColumnStructure {

	public static final LandmarkDefinition DEFINITION = LandmarkDefinition.of("fallen_column", "fallen_columns", PlacementGroup.MINOR, 3, 16,
			TerrainAdaptation.BEARD_THIN, List.of(
			LandmarkVariant.of("", 1, FallenColumnStructure::buildFallenColumnNbt)
	));

	private FallenColumnStructure() {}

	/** A shattered monumental column lying beside its surviving plinth. */
	private static byte[] buildFallenColumnNbt(StructurePalette palette) {
		TemplateBuilder template = new TemplateBuilder(13, 5, 7);

		for (int x = 0; x < 13; x++) {
			for (int z = 1; z <= 5; z++) {
				if ((x <= 3 || x >= 5) && (x + z) % 3 != 0) {
					template.place(x, 0, z, palette.foundation(x, 0, z));
				}
			}
		}

		for (int x = 3; x <= 10; x++) {
			template.place(x, 1, 3, x == 6 ? palette.chiseled() : palette.polished());
			if (x <= 8) {
				template.place(x, 2, 3, palette.weathered(x, 2, 3));
			}
		}
		for (int y = 1; y <= 3; y++) {
			for (int z = 2; z <= 4; z++) {
				template.placeIfEmpty(1, y, z, y == 2 ? palette.chiseled() : palette.bricks());
			}
		}
		template.place(1, 4, 3, Blocks.AMETHYST_BLOCK.defaultBlockState());
		return template.build();
	}
}
