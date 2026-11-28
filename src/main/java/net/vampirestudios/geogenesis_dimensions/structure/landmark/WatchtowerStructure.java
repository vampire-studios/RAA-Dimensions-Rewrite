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

/** Watchtowers, standing or collapsed. */
public final class WatchtowerStructure {

	public static final LandmarkDefinition DEFINITION = LandmarkDefinition.of("watchtower", "watchtowers", PlacementGroup.MAJOR, 5, 26,
			TerrainAdaptation.BEARD_BOX, List.of(
			LandmarkVariant.of("", 4, WatchtowerStructure::buildWatchtowerNbt),
			LandmarkVariant.of("collapsed", 2, WatchtowerStructure::buildCollapsedWatchtowerNbt)
	));

	private WatchtowerStructure() {}

	/** A multi-level ruined watchtower with interior stairs, windows, and battlements. */
	private static byte[] buildWatchtowerNbt(StructurePalette palette) {
		TemplateBuilder template = new TemplateBuilder(11, 16, 11);

		for (int x = 0; x < 11; x++) {
			for (int z = 0; z < 11; z++) {
				boolean outerBorder = x == 0 || x == 10 || z == 0 || z == 10;
				boolean towerFloor = x >= 2 && x <= 8 && z >= 2 && z <= 8;
				if (outerBorder || towerFloor) {
					template.place(x, 0, z, outerBorder ? palette.foundation(x, 0, z) : palette.floor(x, 0, z));
				}
			}
		}

		for (int y = 1; y <= 11; y++) {
			for (int x = 2; x <= 8; x++) {
				for (int z = 2; z <= 8; z++) {
					boolean wall = x == 2 || x == 8 || z == 2 || z == 8;
					boolean doorway = z == 2 && x >= 4 && x <= 6 && y <= 3;
					boolean window = (y == 5 || y == 9)
							&& ((x == 5 && (z == 2 || z == 8)) || (z == 5 && (x == 2 || x == 8)));
					boolean brokenTop = y >= 10 && ((x == 2 && z >= 6) || (z == 8 && x <= 4));
					if (wall && !doorway && !window && !brokenTop) {
						template.place(x, y, z, palette.wall(x, y, z));
					}
				}
			}
		}

		for (int floorY : new int[] {4, 8}) {
			for (int x = 3; x <= 7; x++) {
				for (int z = 3; z <= 7; z++) {
					if (!(x == 5 && z == 5)) {
						template.placeIfEmpty(x, floorY, z, palette.tiles());
					}
				}
			}
		}

		int[][] stairPath = {
				{3, 3}, {4, 3}, {5, 3}, {6, 3}, {7, 3},
				{7, 4}, {7, 5}, {7, 6}, {7, 7},
				{6, 7}, {5, 7}, {4, 7}, {3, 7},
				{3, 6}, {3, 5}, {3, 4}
		};
		for (int y = 1; y <= 11; y++) {
			int[] step = stairPath[(y - 1) % stairPath.length];
			template.placeIfEmpty(step[0], y, step[1], palette.polished());
		}

		for (int x = 1; x <= 9; x++) {
			for (int z = 1; z <= 9; z++) {
				boolean rim = x == 1 || x == 9 || z == 1 || z == 9;
				boolean platform = x >= 3 && x <= 7 && z >= 3 && z <= 7;
				if (rim || platform) {
					template.placeIfEmpty(x, 12, z, rim ? palette.polished() : palette.tiles());
				}
			}
		}

		for (int x = 1; x <= 9; x += 2) {
			template.placeIfEmpty(x, 13, 1, palette.chiseled());
			template.placeIfEmpty(x, 13, 9, palette.chiseled());
		}
		for (int z = 3; z <= 7; z += 2) {
			template.placeIfEmpty(1, 13, z, palette.chiseled());
			template.placeIfEmpty(9, 13, z, palette.chiseled());
		}

		for (int[] corner : new int[][] {{1, 1}, {1, 9}, {9, 1}, {9, 9}}) {
			template.placeIfEmpty(corner[0], 14, corner[1], palette.polished());
			template.place(corner[0], 15, corner[1], Blocks.AMETHYST_BLOCK.defaultBlockState());
		}

		template.placeChest(5, 1, 7, "minecraft:chests/abandoned_mineshaft");
		template.place(5, 13, 5, Blocks.GLOWSTONE.defaultBlockState());
		return template.build();
	}

	/** A shortened, partially collapsed watchtower with an exposed upper chamber. */
	private static byte[] buildCollapsedWatchtowerNbt(StructurePalette palette) {
		TemplateBuilder template = new TemplateBuilder(13, 11, 13);

		for (int x = 0; x < 13; x++) {
			for (int z = 0; z < 13; z++) {
				boolean border = x == 0 || x == 12 || z == 0 || z == 12;
				boolean floor = x >= 3 && x <= 9 && z >= 3 && z <= 9;
				if (border || floor) {
					template.place(x, 0, z, border ? palette.foundation(x, 0, z) : palette.floor(x, 0, z));
				}
			}
		}
		for (int y = 1; y <= 8; y++) {
			for (int x = 3; x <= 9; x++) {
				for (int z = 3; z <= 9; z++) {
					boolean wall = x == 3 || x == 9 || z == 3 || z == 9;
					boolean doorway = z == 3 && x >= 5 && x <= 7 && y <= 3;
					boolean broken = (y >= 6 && x == 9 && z >= 6) || (y >= 7 && z == 9 && x <= 5);
					if (wall && !doorway && !broken) {
						template.place(x, y, z, palette.wall(x, y, z));
					}
				}
			}
		}
		for (int x = 4; x <= 8; x++) {
			for (int z = 4; z <= 8; z++) {
				template.placeIfEmpty(x, 5, z, palette.tiles());
			}
		}
		for (int[] rubble : new int[][] {{9, 10}, {10, 9}, {8, 11}, {11, 8}, {10, 6}}) {
			template.place(rubble[0], 1, rubble[1], palette.weathered(rubble[0], 1, rubble[1]));
		}
		template.placeChest(6, 1, 8, "minecraft:chests/abandoned_mineshaft");
		template.place(4, 9, 4, Blocks.AMETHYST_BLOCK.defaultBlockState());
		return template.build();
	}
}
