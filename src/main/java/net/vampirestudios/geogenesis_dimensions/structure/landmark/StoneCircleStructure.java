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

/** Rings of standing stones. */
public final class StoneCircleStructure {

	public static final LandmarkDefinition DEFINITION = LandmarkDefinition.of("stone_circle", "stone_circles", PlacementGroup.MINOR, 3, 18,
			TerrainAdaptation.BEARD_THIN, List.of(
			LandmarkVariant.of("", 3, StoneCircleStructure::buildStoneCircleNbt),
			LandmarkVariant.of("broken", 2, StoneCircleStructure::buildBrokenStoneCircleNbt)
	));

	private StoneCircleStructure() {}

	/** A ring of uneven monoliths around a low central offering table. */
	private static byte[] buildStoneCircleNbt(StructurePalette palette) {
		TemplateBuilder template = new TemplateBuilder(13, 7, 13);
		int center = 6;

		for (int x = 1; x <= 11; x++) {
			for (int z = 1; z <= 11; z++) {
				int dx = x - center;
				int dz = z - center;
				int distanceSquared = dx * dx + dz * dz;
				if (distanceSquared >= 22 && distanceSquared <= 32) {
					template.place(x, 0, z, palette.foundation(x, 0, z));
				}
			}
		}

		int[][] monoliths = {
				{6, 1, 5}, {9, 2, 4}, {11, 6, 6}, {9, 10, 5},
				{6, 11, 4}, {3, 10, 6}, {1, 6, 5}, {3, 2, 4}
		};
		for (int[] monolith : monoliths) {
			int x = monolith[0];
			int z = monolith[1];
			int height = monolith[2];
			for (int y = 1; y <= height; y++) {
				template.place(x, y, z, y == height ? palette.chiseled() : palette.weathered(x, y, z));
			}
		}

		for (int x = 4; x <= 8; x++) {
			for (int z = 4; z <= 8; z++) {
				if (Math.abs(x - center) + Math.abs(z - center) <= 2) {
					template.place(x, 0, z, palette.tiles());
				}
			}
		}
		for (int x = 5; x <= 7; x++) {
			for (int z = 5; z <= 7; z++) {
				template.place(x, 1, z, palette.polished());
			}
		}
		template.place(6, 2, 6, Blocks.AMETHYST_BLOCK.defaultBlockState());
		return template.build();
	}

	/** A damaged stone circle with missing uprights and a fractured central dais. */
	private static byte[] buildBrokenStoneCircleNbt(StructurePalette palette) {
		TemplateBuilder template = new TemplateBuilder(13, 7, 13);
		int center = 6;

		for (int x = 1; x <= 11; x++) {
			for (int z = 1; z <= 11; z++) {
				int dx = x - center;
				int dz = z - center;
				int distanceSquared = dx * dx + dz * dz;
				if (distanceSquared >= 22 && distanceSquared <= 32 && (x + z) % 3 != 0) {
					template.place(x, 0, z, palette.foundation(x, 0, z));
				}
			}
		}

		int[][] monoliths = {
				{6, 1, 4}, {10, 3, 5}, {11, 7, 3}, {8, 11, 5}, {2, 9, 4}, {1, 5, 2}
		};
		for (int[] monolith : monoliths) {
			for (int y = 1; y <= monolith[2]; y++) {
				template.place(monolith[0], y, monolith[1], y == monolith[2]
						? palette.chiseled()
						: palette.weathered(monolith[0], y, monolith[1]));
			}
		}

		for (int x = 4; x <= 8; x++) {
			for (int z = 4; z <= 8; z++) {
				if (Math.abs(x - center) + Math.abs(z - center) <= 3 && (x + z) % 4 != 0) {
					template.place(x, 0, z, palette.tiles());
				}
			}
		}
		template.place(6, 1, 6, palette.chiseled());
		template.place(7, 1, 6, Blocks.AMETHYST_BLOCK.defaultBlockState());
		return template.build();
	}
}
