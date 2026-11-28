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

/** Stepped burial cairns, the most common minor landmark. */
public final class CairnStructure {

	public static final LandmarkDefinition DEFINITION = LandmarkDefinition.of("cairn", "cairns", PlacementGroup.MINOR, 6, 12,
			TerrainAdaptation.BEARD_THIN, List.of(
			LandmarkVariant.of("", 5, CairnStructure::buildCairnNbt),
			LandmarkVariant.of("tall", 2, CairnStructure::buildTallCairnNbt),
			LandmarkVariant.of("ringed", 2, CairnStructure::buildRingedCairnNbt)
	));

	private CairnStructure() {}

	/** A stepped burial cairn with a concealed central cache. */
	private static byte[] buildCairnNbt(StructurePalette palette) {
		TemplateBuilder template = new TemplateBuilder(5, 5, 5);

		for (int x = 0; x < 5; x++) {
			for (int z = 0; z < 5; z++) {
				boolean corner = (x == 0 || x == 4) && (z == 0 || z == 4);
				if (!corner && (x != 2 || z != 2)) {
					template.place(x, 0, z, palette.foundation(x, 0, z));
				}
			}
		}

		for (int x = 1; x <= 3; x++) {
			for (int z = 1; z <= 3; z++) {
				if ((x + z) % 2 == 0) {
					template.place(x, 1, z, palette.weathered(x, 1, z));
				}
			}
		}

		for (int[] position : new int[][] {{2, 2}, {1, 2}, {3, 2}, {2, 1}, {2, 3}}) {
			template.placeIfEmpty(position[0], 2, position[1], palette.weathered(position[0], 2, position[1]));
		}
		template.place(2, 3, 2, palette.polished());
		template.place(2, 4, 2, palette.chiseled());
		template.placeChest(2, 0, 2, "minecraft:chests/simple_dungeon");

		return template.build();
	}

	/** A taller cairn variant with a narrow memorial stack and buried cache. */
	private static byte[] buildTallCairnNbt(StructurePalette palette) {
		TemplateBuilder template = new TemplateBuilder(7, 8, 7);
		int center = 3;

		for (int x = 0; x < 7; x++) {
			for (int z = 0; z < 7; z++) {
				int distance = Math.abs(x - center) + Math.abs(z - center);
				if (distance <= 4 && (x != center || z != center)) {
					template.place(x, 0, z, palette.foundation(x, 0, z));
				}
				if (distance <= 3 && distance > 0 && (x + z) % 2 == 0) {
					template.placeIfEmpty(x, 1, z, palette.weathered(x, 1, z));
				}
			}
		}

		template.placeChest(center, 0, center, "minecraft:chests/simple_dungeon");
		for (int y = 2; y <= 5; y++) {
			template.place(center, y, center, y == 4 ? palette.chiseled() : palette.polished());
			if (y <= 3) {
				template.place(center - 1, y, center, palette.weathered(center - 1, y, center));
				template.place(center + 1, y, center, palette.weathered(center + 1, y, center));
			}
		}
		template.place(center, 6, center, palette.chiseled());
		template.place(center, 7, center, Blocks.AMETHYST_BLOCK.defaultBlockState());
		return template.build();
	}

	/** A low cairn enclosed by a ceremonial ring of marker stones. */
	private static byte[] buildRingedCairnNbt(StructurePalette palette) {
		TemplateBuilder template = new TemplateBuilder(9, 6, 9);
		int center = 4;

		for (int x = 0; x < 9; x++) {
			for (int z = 0; z < 9; z++) {
				int dx = x - center;
				int dz = z - center;
				int distanceSquared = dx * dx + dz * dz;
				if (distanceSquared >= 10 && distanceSquared <= 18) {
					template.place(x, 0, z, palette.foundation(x, 0, z));
				}
				if (Math.abs(dx) + Math.abs(dz) <= 3 && (x != center || z != center)) {
					template.placeIfEmpty(x, 0, z, palette.floor(x, 0, z));
				}
			}
		}

		template.placeChest(center, 0, center, "minecraft:chests/simple_dungeon");
		for (int x = center - 2; x <= center + 2; x++) {
			for (int z = center - 2; z <= center + 2; z++) {
				if (Math.abs(x - center) + Math.abs(z - center) <= 2 && (x + z) % 2 == 0) {
					template.place(x, 1, z, palette.weathered(x, 1, z));
				}
			}
		}
		for (int[] position : new int[][] {{4, 2}, {3, 3}, {5, 3}, {3, 5}, {5, 5}, {4, 6}}) {
			template.place(position[0], 2, position[1], palette.bricks());
		}
		template.place(center, 3, center, palette.polished());
		template.place(center, 4, center, palette.chiseled());

		for (int[] marker : new int[][] {{4, 0}, {8, 4}, {4, 8}, {0, 4}}) {
			template.placeIfEmpty(marker[0], 1, marker[1], palette.polished());
			template.place(marker[0], 2, marker[1], palette.chiseled());
		}
		return template.build();
	}
}
