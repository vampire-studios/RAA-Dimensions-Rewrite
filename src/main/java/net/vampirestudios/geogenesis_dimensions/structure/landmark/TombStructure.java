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

/** Sealed tombs with burial goods. */
public final class TombStructure {

	public static final LandmarkDefinition DEFINITION = LandmarkDefinition.of("tomb", "tombs", PlacementGroup.MEDIUM, 3, 20,
			TerrainAdaptation.BEARD_BOX, List.of(
			LandmarkVariant.of("", 3, TombStructure::buildTombNbt),
			LandmarkVariant.of("pillared", 1, TombStructure::buildPillaredTombNbt)
	));

	private TombStructure() {}

	/** A compact surface crypt with a sealed chamber and central stone sarcophagus. */
	private static byte[] buildTombNbt(StructurePalette palette) {
		TemplateBuilder template = new TemplateBuilder(11, 8, 11);

		for (int x = 0; x < 11; x++) {
			for (int z = 0; z < 11; z++) {
				boolean roundedCorner = (x <= 1 || x >= 9) && (z <= 1 || z >= 9);
				if (!roundedCorner) {
					template.place(x, 0, z, palette.foundation(x, 0, z));
				}
			}
		}

		for (int y = 1; y <= 5; y++) {
			for (int x = 1; x <= 9; x++) {
				for (int z = 1; z <= 9; z++) {
					boolean wall = x == 1 || x == 9 || z == 1 || z == 9;
					boolean doorway = z == 1 && x >= 4 && x <= 6 && y <= 3;
					boolean window = y == 3 && ((x == 1 || x == 9) && (z == 4 || z == 7));
					boolean upperDamage = y == 5 && ((x <= 2 && z >= 7) || (x >= 8 && z <= 3));
					if (wall && !doorway && !window && !upperDamage) {
						template.place(x, y, z, palette.wall(x, y, z));
					}
				}
			}
		}

		for (int layer = 0; layer < 2; layer++) {
			int min = 1 + layer;
			int max = 9 - layer;
			int y = 6 + layer;
			for (int x = min; x <= max; x++) {
				for (int z = min; z <= max; z++) {
					boolean rim = x == min || x == max || z == min || z == max;
					if (rim) {
						template.placeIfEmpty(x, y, z, layer == 0 ? palette.bricks() : palette.tiles());
					}
				}
			}
		}

		for (int x = 4; x <= 6; x++) {
			for (int z = 5; z <= 7; z++) {
				if (x != 5 || z != 5) {
					template.place(x, 1, z, palette.polished());
				}
			}
		}
		template.place(5, 2, 6, palette.chiseled());
		template.placeChest(5, 1, 5, "minecraft:chests/desert_pyramid");
		template.place(5, 4, 8, Blocks.GLOWSTONE.defaultBlockState());

		return template.build();
	}

	/** A pillared mausoleum with a raised roofline and central sarcophagus. */
	private static byte[] buildPillaredTombNbt(StructurePalette palette) {
		TemplateBuilder template = new TemplateBuilder(13, 9, 13);

		for (int x = 0; x < 13; x++) {
			for (int z = 0; z < 13; z++) {
				boolean clippedCorner = (x <= 1 || x >= 11) && (z <= 1 || z >= 11);
				if (!clippedCorner) {
					template.place(x, 0, z, palette.foundation(x, 0, z));
				}
			}
		}

		for (int y = 1; y <= 5; y++) {
			for (int x = 2; x <= 10; x++) {
				for (int z = 2; z <= 10; z++) {
					boolean wall = x == 2 || x == 10 || z == 2 || z == 10;
					boolean doorway = z == 2 && x >= 5 && x <= 7 && y <= 3;
					boolean window = y == 3 && ((x == 2 || x == 10) && z == 6);
					if (wall && !doorway && !window) {
						template.place(x, y, z, palette.wall(x, y, z));
					}
				}
			}
		}
		for (int[] pillar : new int[][] {{1, 3}, {1, 9}, {11, 3}, {11, 9}}) {
			template.pillar(pillar[0], pillar[1], 1, 6, palette.polished());
			template.place(pillar[0], 7, pillar[1], palette.chiseled());
		}
		for (int x = 2; x <= 10; x++) {
			for (int z = 2; z <= 10; z++) {
				if (x == 2 || x == 10 || z == 2 || z == 10) {
					template.placeIfEmpty(x, 6, z, palette.bricks());
				}
			}
		}
		for (int x = 4; x <= 8; x++) {
			for (int z = 5; z <= 8; z++) {
				if (x != 6 || z != 6) {
					template.place(x, 1, z, palette.polished());
				}
			}
		}
		template.place(6, 2, 7, palette.chiseled());
		template.placeChest(6, 1, 6, "minecraft:chests/desert_pyramid");
		template.place(6, 8, 6, Blocks.AMETHYST_BLOCK.defaultBlockState());
		return template.build();
	}
}
