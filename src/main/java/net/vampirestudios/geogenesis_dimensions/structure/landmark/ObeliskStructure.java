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

/** Tall carved obelisks. */
public final class ObeliskStructure {

	public static final LandmarkDefinition DEFINITION = LandmarkDefinition.of("obelisk", "obelisks", PlacementGroup.MINOR, 4, 14,
			TerrainAdaptation.BEARD_THIN, List.of(
			LandmarkVariant.of("", 1, ObeliskStructure::buildObeliskNbt)
	));

	private ObeliskStructure() {}

	/** A compact stepped obelisk used as a directional or territorial marker. */
	private static byte[] buildObeliskNbt(StructurePalette palette) {
		TemplateBuilder template = new TemplateBuilder(7, 12, 7);
		int center = 3;

		for (int x = 0; x < 7; x++) {
			for (int z = 0; z < 7; z++) {
				int distance = Math.abs(x - center) + Math.abs(z - center);
				if (distance <= 4) {
					template.place(x, 0, z, palette.foundation(x, 0, z));
				}
				if (distance <= 2) {
					template.place(x, 1, z, palette.polished());
				}
			}
		}

		for (int y = 2; y <= 9; y++) {
			int radius = y <= 3 ? 1 : 0;
			for (int x = center - radius; x <= center + radius; x++) {
				for (int z = center - radius; z <= center + radius; z++) {
					if (radius == 0 || x == center - radius || x == center + radius
							|| z == center - radius || z == center + radius) {
						template.place(x, y, z, y == 5 ? palette.chiseled() : palette.wall(x, y, z));
					}
				}
			}
		}
		template.place(center, 10, center, palette.chiseled());
		template.place(center, 11, center, Blocks.AMETHYST_BLOCK.defaultBlockState());
		return template.build();
	}
}
