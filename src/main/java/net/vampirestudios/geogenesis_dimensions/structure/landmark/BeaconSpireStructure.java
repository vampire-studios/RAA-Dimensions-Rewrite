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

/** Tall beacon spires visible from afar. */
public final class BeaconSpireStructure {

	public static final LandmarkDefinition DEFINITION = LandmarkDefinition.of("beacon_spire", "beacon_spires", PlacementGroup.MAJOR, 2, 32,
			TerrainAdaptation.BEARD_BOX, List.of(
			LandmarkVariant.of("", 3, BeaconSpireStructure::buildBeaconSpireNbt),
			LandmarkVariant.of("split_crown", 1, BeaconSpireStructure::buildSplitCrownSpireNbt)
	));

	private BeaconSpireStructure() {}

	/** A tall stepped spire that acts as a rare long-distance landmark. */
	private static byte[] buildBeaconSpireNbt(StructurePalette palette) {
		TemplateBuilder template = new TemplateBuilder(11, 18, 11);
		int center = 5;

		for (int x = 0; x < 11; x++) {
			for (int z = 0; z < 11; z++) {
				int distance = Math.abs(x - center) + Math.abs(z - center);
				if (distance <= 8) {
					template.place(x, 0, z, palette.foundation(x, 0, z));
				}
				if (distance <= 6) {
					template.placeIfEmpty(x, 1, z, palette.floor(x, 1, z));
				}
				if (distance <= 4) {
					template.placeIfEmpty(x, 2, z, palette.polished());
				}
			}
		}

		for (int y = 3; y <= 14; y++) {
			int radius = y <= 6 ? 2 : (y <= 10 ? 1 : 0);
			for (int x = center - radius; x <= center + radius; x++) {
				for (int z = center - radius; z <= center + radius; z++) {
					boolean edge = x == center - radius || x == center + radius
							|| z == center - radius || z == center + radius;
					if (radius == 0 || edge) {
						template.placeIfEmpty(x, y, z, y % 4 == 0
								? palette.chiseled()
								: palette.wall(x, y, z));
					}
				}
			}
		}

		for (int[] buttress : new int[][] {{2, 5}, {8, 5}, {5, 2}, {5, 8}}) {
			for (int y = 3; y <= 7; y++) {
				int inwardX = Integer.compare(center, buttress[0]);
				int inwardZ = Integer.compare(center, buttress[1]);
				int x = buttress[0] + inwardX * Math.max(0, y - 5);
				int z = buttress[1] + inwardZ * Math.max(0, y - 5);
				template.placeIfEmpty(x, y, z, y == 7 ? palette.chiseled() : palette.polished());
			}
		}

		for (int x = 3; x <= 7; x++) {
			for (int z = 3; z <= 7; z++) {
				boolean rim = x == 3 || x == 7 || z == 3 || z == 7;
				if (rim) {
					template.placeIfEmpty(x, 15, z, palette.tiles());
				}
			}
		}
		template.place(5, 15, 5, Blocks.GLOWSTONE.defaultBlockState());
		template.place(5, 16, 5, palette.chiseled());
		template.place(5, 17, 5, Blocks.AMETHYST_BLOCK.defaultBlockState());
		template.placeChest(5, 3, 5, "minecraft:chests/end_city_treasure");

		return template.build();
	}

	/** A beacon spire whose summit splits into four illuminated prongs. */
	private static byte[] buildSplitCrownSpireNbt(StructurePalette palette) {
		TemplateBuilder template = new TemplateBuilder(13, 19, 13);
		int center = 6;

		for (int x = 0; x < 13; x++) {
			for (int z = 0; z < 13; z++) {
				int distance = Math.abs(x - center) + Math.abs(z - center);
				if (distance <= 9) {
					template.place(x, 0, z, palette.foundation(x, 0, z));
				}
				if (distance <= 6) {
					template.placeIfEmpty(x, 1, z, palette.floor(x, 1, z));
				}
			}
		}
		for (int y = 2; y <= 13; y++) {
			int radius = y <= 5 ? 2 : (y <= 9 ? 1 : 0);
			for (int x = center - radius; x <= center + radius; x++) {
				for (int z = center - radius; z <= center + radius; z++) {
					boolean edge = radius == 0 || x == center - radius || x == center + radius
							|| z == center - radius || z == center + radius;
					if (edge) {
						template.place(x, y, z, y % 4 == 1 ? palette.chiseled() : palette.wall(x, y, z));
					}
				}
			}
		}
		for (int[] offset : new int[][] {{-2, 0}, {2, 0}, {0, -2}, {0, 2}}) {
			int x = center + offset[0];
			int z = center + offset[1];
			for (int y = 13; y <= 17; y++) {
				template.place(x, y, z, y == 15 ? palette.chiseled() : palette.polished());
			}
			template.place(x, 18, z, Blocks.AMETHYST_BLOCK.defaultBlockState());
		}
		template.place(center, 14, center, Blocks.GLOWSTONE.defaultBlockState());
		template.placeChest(center, 2, center, "minecraft:chests/end_city_treasure");
		return template.build();
	}
}
