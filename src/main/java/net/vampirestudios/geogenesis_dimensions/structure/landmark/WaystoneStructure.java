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

/** Roadside waystones marking old routes. */
public final class WaystoneStructure {

	public static final LandmarkDefinition DEFINITION = LandmarkDefinition.of("waystone", "waystones", PlacementGroup.MINOR, 5, 14,
			TerrainAdaptation.BEARD_THIN, List.of(
			LandmarkVariant.of("", 4, WaystoneStructure::buildWaystoneNbt),
			LandmarkVariant.of("twin", 2, WaystoneStructure::buildTwinWaystoneNbt)
	));

	private WaystoneStructure() {}

	/** A compact roadside marker with four readable faces and a luminous crown. */
	private static byte[] buildWaystoneNbt(StructurePalette palette) {
		TemplateBuilder template = new TemplateBuilder(7, 7, 7);

		for (int x = 1; x <= 5; x++) {
			for (int z = 1; z <= 5; z++) {
				boolean diamond = Math.abs(x - 3) + Math.abs(z - 3) <= 3;
				if (diamond) {
					template.place(x, 0, z, palette.floor(x, 0, z));
				}
			}
		}

		for (int y = 1; y <= 4; y++) {
			template.place(3, y, 3, y == 2 ? palette.chiseled() : palette.polished());
		}

		for (int[] face : new int[][] {{3, 2}, {3, 4}, {2, 3}, {4, 3}}) {
			template.place(face[0], 2, face[1], palette.chiseled());
			template.place(face[0], 3, face[1], palette.bricks());
		}

		for (int[] corner : new int[][] {{1, 3}, {5, 3}, {3, 1}, {3, 5}}) {
			template.place(corner[0], 1, corner[1], palette.polished());
			template.place(corner[0], 2, corner[1], palette.chiseled());
		}

		template.place(3, 5, 3, Blocks.GLOWSTONE.defaultBlockState());
		template.place(3, 6, 3, Blocks.AMETHYST_BLOCK.defaultBlockState());
		return template.build();
	}

	/** A paired waystone with a luminous lintel between its marker pillars. */
	private static byte[] buildTwinWaystoneNbt(StructurePalette palette) {
		TemplateBuilder template = new TemplateBuilder(9, 8, 7);

		for (int x = 1; x <= 7; x++) {
			for (int z = 1; z <= 5; z++) {
				if (Math.abs(x - 4) + Math.abs(z - 3) <= 5) {
					template.place(x, 0, z, palette.floor(x, 0, z));
				}
			}
		}

		for (int x : new int[] {3, 5}) {
			for (int y = 1; y <= 5; y++) {
				template.place(x, y, 3, y == 3 ? palette.chiseled() : palette.polished());
			}
			for (int z : new int[] {2, 4}) {
				template.place(x, 2, z, palette.bricks());
				template.place(x, 3, z, palette.chiseled());
			}
		}
		for (int x = 3; x <= 5; x++) {
			if (x == 4) {
				template.place(x, 6, 3, Blocks.GLOWSTONE.defaultBlockState());
			} else {
				template.place(x, 6, 3, palette.bricks());
			}
		}
		template.place(4, 7, 3, Blocks.AMETHYST_BLOCK.defaultBlockState());
		return template.build();
	}
}
