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

/** Wells, some long dry. */
public final class WellStructure {

	public static final LandmarkDefinition DEFINITION = LandmarkDefinition.of("well", "wells", PlacementGroup.MINOR, 4, 14,
			TerrainAdaptation.BEARD_THIN, List.of(
			LandmarkVariant.of("", 4, WellStructure::buildWellNbt),
			LandmarkVariant.of("dry", 1, WellStructure::buildDryWellNbt)
	));

	private WellStructure() {}

	/** A roofed ritual well with a stable rim, central water basin, and corner supports. */
	private static byte[] buildWellNbt(StructurePalette palette) {
		TemplateBuilder template = new TemplateBuilder(7, 7, 7);

		for (int x = 0; x < 7; x++) {
			for (int z = 0; z < 7; z++) {
				boolean outerRing = x == 0 || x == 6 || z == 0 || z == 6;
				boolean basin = x >= 2 && x <= 4 && z >= 2 && z <= 4;
				if (outerRing) {
					template.place(x, 0, z, palette.foundation(x, 0, z));
				} else if (basin) {
					template.place(x, 0, z, Blocks.WATER.defaultBlockState());
				} else {
					template.place(x, 0, z, palette.floor(x, 0, z));
				}
			}
		}

		for (int x = 1; x <= 5; x++) {
			for (int z = 1; z <= 5; z++) {
				boolean rim = x == 1 || x == 5 || z == 1 || z == 5;
				if (rim) {
					template.place(x, 1, z, palette.weathered(x, 1, z));
				}
			}
		}

		for (int[] corner : new int[][] {{1, 1}, {1, 5}, {5, 1}, {5, 5}}) {
			template.pillar(corner[0], corner[1], 2, 4, palette.polished());
			template.place(corner[0], 5, corner[1], palette.chiseled());
		}

		for (int x = 1; x <= 5; x++) {
			template.placeIfEmpty(x, 5, 1, palette.bricks());
			template.placeIfEmpty(x, 5, 5, palette.bricks());
		}
		for (int z = 2; z <= 4; z++) {
			template.place(3, 5, z, palette.tiles());
		}

		template.place(3, 6, 3, Blocks.GLOWSTONE.defaultBlockState());
		return template.build();
	}

	/** A dry, partially collapsed well whose basin conceals a small cache. */
	private static byte[] buildDryWellNbt(StructurePalette palette) {
		TemplateBuilder template = new TemplateBuilder(7, 6, 7);

		for (int x = 0; x < 7; x++) {
			for (int z = 0; z < 7; z++) {
				boolean border = x == 0 || x == 6 || z == 0 || z == 6;
				boolean center = x == 3 && z == 3;
				if (!center) {
					template.place(x, 0, z, border ? palette.foundation(x, 0, z) : palette.floor(x, 0, z));
				}
			}
		}
		template.placeChest(3, 0, 3, "minecraft:chests/abandoned_mineshaft");

		for (int x = 1; x <= 5; x++) {
			for (int z = 1; z <= 5; z++) {
				boolean rim = x == 1 || x == 5 || z == 1 || z == 5;
				boolean collapsed = (x >= 4 && z == 1) || (x == 5 && z <= 3);
				if (rim && !collapsed) {
					template.place(x, 1, z, palette.weathered(x, 1, z));
				}
			}
		}
		for (int[] support : new int[][] {{1, 1}, {1, 5}, {5, 5}}) {
			template.pillarIfEmpty(support[0], support[1], 2, 4, palette.polished());
			template.placeIfEmpty(support[0], 5, support[1], palette.chiseled());
		}
		for (int x = 1; x <= 4; x++) {
			template.placeIfEmpty(x, 5, 5, palette.bricks());
		}
		return template.build();
	}
}
