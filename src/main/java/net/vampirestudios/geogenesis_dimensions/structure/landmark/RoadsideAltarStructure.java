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

/** Small roadside altars. */
public final class RoadsideAltarStructure {

	public static final LandmarkDefinition DEFINITION = LandmarkDefinition.of("roadside_altar", "roadside_altars", PlacementGroup.MINOR, 3, 14,
			TerrainAdaptation.BEARD_THIN, List.of(
			LandmarkVariant.of("", 1, RoadsideAltarStructure::buildRoadsideAltarNbt)
	));

	private RoadsideAltarStructure() {}

	/** A small roadside altar with a processional path and luminous offering niche. */
	private static byte[] buildRoadsideAltarNbt(StructurePalette palette) {
		TemplateBuilder template = new TemplateBuilder(9, 7, 7);

		for (int x = 0; x < 9; x++) {
			for (int z = 0; z < 7; z++) {
				boolean path = z == 3;
				boolean court = x >= 4 && x <= 8 && z >= 1 && z <= 5;
				if (path || court) {
					template.place(x, 0, z, path ? palette.tiles() : palette.floor(x, 0, z));
				}
			}
		}

		for (int y = 1; y <= 5; y++) {
			for (int z = 1; z <= 5; z++) {
				boolean niche = z >= 2 && z <= 4 && y <= 3;
				if (!niche) {
					template.place(8, y, z, palette.wall(8, y, z));
				}
			}
		}
		for (int z = 2; z <= 4; z++) {
			template.place(6, 1, z, palette.polished());
		}
		template.place(7, 2, 3, palette.chiseled());
		template.place(8, 3, 3, Blocks.GLOWSTONE.defaultBlockState());
		template.place(8, 6, 3, Blocks.AMETHYST_BLOCK.defaultBlockState());
		return template.build();
	}
}
