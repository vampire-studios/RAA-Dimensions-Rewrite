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

/** Lone standing stones, split stones and stone altars. */
public final class StandingStoneStructure {

	public static final LandmarkDefinition DEFINITION = LandmarkDefinition.of("standing_stone", "standing_stones", PlacementGroup.MINOR, 5, 14,
			TerrainAdaptation.BEARD_THIN, List.of(
			LandmarkVariant.of("", 4, StandingStoneStructure::buildStandingStoneNbt),
			LandmarkVariant.of("split", 2, StandingStoneStructure::buildSplitStandingStoneNbt),
			LandmarkVariant.of("altar", 1, StandingStoneStructure::buildAltarStandingStoneNbt)
	));

	private StandingStoneStructure() {}

	/** A broad menhir with satellite stones and a ritual compass carved into the ground. */
	private static byte[] buildStandingStoneNbt(StructurePalette palette) {
		TemplateBuilder template = new TemplateBuilder(7, 9, 7);

		for (int x = 0; x < 7; x++) {
			for (int z = 0; z < 7; z++) {
				int dx = x - 3;
				int dz = z - 3;
				int distanceSquared = dx * dx + dz * dz;
				boolean ring = distanceSquared >= 8 && distanceSquared <= 13;
				boolean compass = x == 3 || z == 3;
				if (ring || compass) {
					template.place(x, 0, z, ring ? palette.foundation(x, 0, z) : palette.tiles());
				}
			}
		}

		for (int y = 1; y <= 7; y++) {
			template.place(3, y, 3, y == 4 ? palette.chiseled() : palette.polished());
			if (y <= 5) {
				template.place(3, y, 2, palette.weathered(3, y, 2));
			}
			if (y <= 3) {
				template.place(3, y, 4, palette.weathered(3, y, 4));
			}
		}

		for (int[] satellite : new int[][] {{1, 1}, {1, 5}, {5, 1}, {5, 5}}) {
			template.pillar(satellite[0], satellite[1], 1, 2, palette.stone());
			template.place(satellite[0], 3, satellite[1], palette.chiseled());
		}

		template.place(3, 8, 3, Blocks.AMETHYST_BLOCK.defaultBlockState());
		return template.build();
	}

	/** Two fractured monoliths leaning away from a shared ritual base. */
	private static byte[] buildSplitStandingStoneNbt(StructurePalette palette) {
		TemplateBuilder template = new TemplateBuilder(9, 10, 7);

		for (int x = 1; x <= 7; x++) {
			for (int z = 1; z <= 5; z++) {
				if (Math.abs(x - 4) + Math.abs(z - 3) <= 4) {
					template.place(x, 0, z, palette.floor(x, 0, z));
				}
			}
		}

		int[][] left = {{3, 3}, {3, 3}, {3, 3}, {2, 3}, {2, 3}, {2, 3}, {1, 3}};
		int[][] right = {{5, 3}, {5, 3}, {5, 3}, {6, 3}, {6, 3}, {6, 3}, {7, 3}, {7, 3}};
		for (int y = 1; y <= left.length; y++) {
			int[] position = left[y - 1];
			template.place(position[0], y, position[1], y == left.length ? palette.chiseled() : palette.weathered(position[0], y, position[1]));
		}
		for (int y = 1; y <= right.length; y++) {
			int[] position = right[y - 1];
			template.place(position[0], y, position[1], y == right.length ? palette.chiseled() : palette.weathered(position[0], y, position[1]));
		}

		for (int x = 3; x <= 5; x++) {
			template.place(x, 1, 1, palette.polished());
		}
		template.place(4, 2, 1, Blocks.AMETHYST_BLOCK.defaultBlockState());
		return template.build();
	}

	/** A broad monolith standing behind a low outdoor offering altar. */
	private static byte[] buildAltarStandingStoneNbt(StructurePalette palette) {
		TemplateBuilder template = new TemplateBuilder(9, 8, 9);

		for (int x = 1; x <= 7; x++) {
			for (int z = 1; z <= 7; z++) {
				if (Math.abs(x - 4) + Math.abs(z - 4) <= 5) {
					template.place(x, 0, z, palette.floor(x, 0, z));
				}
			}
		}

		for (int y = 1; y <= 6; y++) {
			for (int x = 3; x <= 5; x++) {
				template.place(x, y, 6, y == 3 ? palette.chiseled() : palette.weathered(x, y, 6));
			}
		}
		template.place(4, 7, 6, Blocks.AMETHYST_BLOCK.defaultBlockState());

		for (int x = 3; x <= 5; x++) {
			for (int z = 2; z <= 4; z++) {
				template.place(x, 1, z, palette.polished());
			}
		}
		template.place(4, 2, 3, palette.chiseled());
		template.place(4, 3, 3, Blocks.GLOWSTONE.defaultBlockState());
		return template.build();
	}
}
