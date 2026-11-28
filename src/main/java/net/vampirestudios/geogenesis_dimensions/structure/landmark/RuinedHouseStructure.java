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

/** Ruined houses, from bare shells to furnished homes. */
public final class RuinedHouseStructure {

	public static final LandmarkDefinition DEFINITION = LandmarkDefinition.of("ruined_house", "ruined_houses", PlacementGroup.MEDIUM, 5, 20,
			TerrainAdaptation.BEARD_BOX, List.of(
			LandmarkVariant.of("", 3, RuinedHouseStructure::buildRuinedHouseNbt),
			LandmarkVariant.of("courtyard", 1, RuinedHouseStructure::buildCourtyardHouseNbt),
			LandmarkVariant.of("furnished", 2, RuinedHouseStructure::buildFurnishedHouseNbt)
	));

	private RuinedHouseStructure() {}

	/** A compact ruined dwelling with a hearth, partial roof, and cellar cache. */
	private static byte[] buildRuinedHouseNbt(StructurePalette palette) {
		TemplateBuilder template = new TemplateBuilder(13, 9, 11);

		for (int x = 0; x < 13; x++) {
			for (int z = 0; z < 11; z++) {
				template.place(x, 0, z, x == 0 || x == 12 || z == 0 || z == 10
						? palette.foundation(x, 0, z)
						: palette.floor(x, 0, z));
			}
		}
		for (int y = 1; y <= 5; y++) {
			for (int x = 0; x < 13; x++) {
				boolean doorway = zDoorway(x, y, 5, 7, 3);
				boolean window = y == 3 && (x == 2 || x == 10);
				if (!doorway && !window) {
					template.place(x, y, 0, palette.wall(x, y, 0));
				}
				if (!(y >= 4 && x >= 8) && !window) {
					template.place(x, y, 10, palette.wall(x, y, 10));
				}
			}
			for (int z = 1; z < 10; z++) {
				boolean sideWindow = y == 3 && (z == 3 || z == 7);
				if (!sideWindow && !(y >= 5 && z <= 3)) {
					template.place(0, y, z, palette.wall(0, y, z));
				}
				if (!sideWindow && !(y >= 4 && z >= 7)) {
					template.place(12, y, z, palette.wall(12, y, z));
				}
			}
		}
		for (int[] pillar : new int[][] {{1, 1}, {11, 1}, {1, 9}, {11, 9}}) {
			template.pillarIfEmpty(pillar[0], pillar[1], 1, 6, palette.polished());
		}
		for (int x = 1; x <= 7; x++) {
			for (int z = 1; z <= 9; z++) {
				if (x == 1 || x == 7 || z == 1 || z == 9) {
					template.placeIfEmpty(x, 7, z, palette.tiles());
				}
			}
		}
		for (int x = 2; x <= 4; x++) {
			for (int z = 6; z <= 8; z++) {
				template.place(x, 1, z, palette.polished());
			}
		}
		template.place(3, 2, 7, Blocks.GLOWSTONE.defaultBlockState());
		template.placeChest(10, 1, 8, "minecraft:chests/village/village_mason");
		return template.build();
	}

	/** A larger residential ruin arranged around a paved central courtyard. */
	private static byte[] buildCourtyardHouseNbt(StructurePalette palette) {
		TemplateBuilder template = new TemplateBuilder(15, 8, 15);

		for (int x = 0; x < 15; x++) {
			for (int z = 0; z < 15; z++) {
				boolean courtyard = x >= 5 && x <= 9 && z >= 5 && z <= 9;
				boolean border = x == 0 || x == 14 || z == 0 || z == 14;
				template.place(x, 0, z, courtyard
						? palette.tiles()
						: (border ? palette.foundation(x, 0, z) : palette.floor(x, 0, z)));
			}
		}
		for (int y = 1; y <= 5; y++) {
			for (int x = 0; x < 15; x++) {
				boolean entrance = zDoorway(x, y, 6, 8, 3);
				if (!entrance && !(y >= 4 && x <= 3)) {
					template.place(x, y, 0, palette.wall(x, y, 0));
				}
				if (!(y >= 5 && x >= 10)) {
					template.place(x, y, 14, palette.wall(x, y, 14));
				}
			}
			for (int z = 1; z < 14; z++) {
				if (!(y >= 4 && z >= 9)) {
					template.place(0, y, z, palette.wall(0, y, z));
				}
				if (!(y >= 5 && z <= 4)) {
					template.place(14, y, z, palette.wall(14, y, z));
				}
			}
		}
		for (int[] pillar : new int[][] {{4, 4}, {10, 4}, {4, 10}, {10, 10}}) {
			template.pillar(pillar[0], pillar[1], 1, 6, palette.polished());
			template.place(pillar[0], 7, pillar[1], palette.chiseled());
		}
		for (int x = 5; x <= 9; x++) {
			template.place(x, 1, 5, palette.bricks());
			template.place(x, 1, 9, palette.bricks());
		}
		for (int z = 6; z <= 8; z++) {
			template.place(5, 1, z, palette.bricks());
			template.place(9, 1, z, palette.bricks());
		}
		template.place(7, 1, 7, Blocks.WATER.defaultBlockState());
		template.placeChest(12, 1, 12, "minecraft:chests/village/village_temple");
		return template.build();
	}

	/** A mostly intact home furnished with the new textile blocks and cushion entities. */
	private static byte[] buildFurnishedHouseNbt(StructurePalette palette) {
		TemplateBuilder template = new TemplateBuilder(13, 9, 11);
		String color = palette.textileColor();

		for (int x = 0; x < 13; x++) {
			for (int z = 0; z < 11; z++) {
				template.place(x, 0, z, x == 0 || x == 12 || z == 0 || z == 10
						? palette.foundation(x, 0, z)
						: palette.floor(x, 0, z));
			}
		}

		for (int y = 1; y <= 5; y++) {
			for (int x = 0; x < 13; x++) {
				boolean doorway = zDoorway(x, y, 5, 7, 3);
				boolean window = y >= 2 && y <= 3 && (x == 2 || x == 10);
				if (!doorway && !window) template.place(x, y, 0, palette.wall(x, y, 0));
				if (!(y >= 4 && x >= 9)) template.place(x, y, 10, palette.wall(x, y, 10));
			}
			for (int z = 1; z < 10; z++) {
				boolean window = y >= 2 && y <= 3 && (z == 3 || z == 7);
				if (!window) template.place(0, y, z, palette.wall(0, y, z));
				if (!window && !(y == 5 && z >= 7)) template.place(12, y, z, palette.wall(12, y, z));
			}
		}

		for (int x = 0; x < 13; x++) {
			template.placeIfEmpty(x, 6, 0, poplarStairs("south", "bottom"));
			template.placeIfEmpty(x, 6, 10, poplarStairs("north", "bottom"));
		}
		for (int z = 1; z < 10; z++) {
			template.placeIfEmpty(0, 6, z, poplarStairs("east", "bottom"));
			template.placeIfEmpty(12, 6, z, poplarStairs("west", "bottom"));
		}
		for (int x = 1; x < 12; x++) {
			for (int z = 1; z < 10; z++) {
				if ((x + z) % 4 != 0) template.placeIfEmpty(x, 7, z, poplarSlab("bottom"));
			}
		}

		template.placeStrawBed(2, 1, 7, "south");
		template.place(8, 1, 7, woolStairs(color, "west", "bottom"));
		template.place(9, 1, 7, woolStairs(color, "east", "bottom"));
		template.place(8, 1, 5, woolSlab(color, "top"));
		template.place(9, 1, 5, woolSlab(color, "top"));
		template.placeCushion(8, 1, 7, color);
		template.placeCushion(9, 1, 7, color);
		template.place(3, 1, 3, Blocks.CRAFTING_TABLE.defaultBlockState());
		template.place(4, 1, 3, Blocks.BARREL.defaultBlockState());
		template.place(10, 1, 3, Blocks.FURNACE.defaultBlockState());
		template.placeChest(10, 1, 8, "minecraft:chests/village/village_plains_house");
		template.place(6, 5, 5, Blocks.LANTERN.defaultBlockState());
		return template.build();
	}
}
