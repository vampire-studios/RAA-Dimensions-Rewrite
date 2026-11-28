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

/** Ruined shrines, roofed or open to the sky. */
public final class RuinedShrineStructure {

	public static final LandmarkDefinition DEFINITION = LandmarkDefinition.of("ruined_shrine", "ruined_shrines", PlacementGroup.MEDIUM, 4, 20,
			TerrainAdaptation.BEARD_BOX, List.of(
			LandmarkVariant.of("", 3, RuinedShrineStructure::buildRuinedShrineNbt),
			LandmarkVariant.of("open_air", 2, RuinedShrineStructure::buildOpenAirShrineNbt)
	));

	private RuinedShrineStructure() {}

	/** An open-front shrine with a broken roof, raised altar, and a single guarded cache. */
	private static byte[] buildRuinedShrineNbt(StructurePalette palette) {
		TemplateBuilder template = new TemplateBuilder(11, 9, 9);

		for (int x = 0; x < 11; x++) {
			for (int z = 0; z < 9; z++) {
				boolean border = x == 0 || x == 10 || z == 0 || z == 8;
				boolean interior = x >= 1 && x <= 9 && z >= 1 && z <= 7;
				if (border || interior) {
					template.place(x, 0, z, border ? palette.foundation(x, 0, z) : palette.floor(x, 0, z));
				}
			}
		}

		for (int y = 1; y <= 5; y++) {
			for (int x = 0; x < 11; x++) {
				boolean doorway = zDoorway(x, y, 4, 6, 3);
				boolean broken = y >= 4 && (x == 1 || x == 9);
				if (!doorway && !broken) {
					template.place(x, y, 8, palette.wall(x, y, 8));
				}
			}
			for (int z = 1; z < 8; z++) {
				boolean sideWindow = y == 3 && (z == 3 || z == 6);
				if (!sideWindow && !(y >= 5 && z <= 2)) {
					template.place(0, y, z, palette.wall(0, y, z));
				}
				if (!sideWindow && !(y >= 4 && z >= 6)) {
					template.place(10, y, z, palette.wall(10, y, z));
				}
			}
		}

		for (int[] pillar : new int[][] {{2, 2}, {8, 2}, {2, 6}, {8, 6}}) {
			template.pillar(pillar[0], pillar[1], 1, 6, palette.polished());
			template.place(pillar[0], 7, pillar[1], palette.chiseled());
		}

		for (int x = 2; x <= 8; x++) {
			template.placeIfEmpty(x, 7, 6, palette.bricks());
		}
		for (int z = 2; z <= 6; z++) {
			template.placeIfEmpty(2, 7, z, palette.bricks());
		}

		for (int x = 4; x <= 6; x++) {
			for (int z = 5; z <= 7; z++) {
				template.place(x, 1, z, palette.polished());
			}
		}
		template.place(5, 2, 6, Blocks.AMETHYST_BLOCK.defaultBlockState());
		template.place(5, 3, 6, Blocks.GLOWSTONE.defaultBlockState());
		template.placeChest(8, 1, 4, "minecraft:chests/stronghold_corridor");

		return template.build();
	}

	/** An open-air shrine enclosed by partial columns rather than solid walls. */
	private static byte[] buildOpenAirShrineNbt(StructurePalette palette) {
		TemplateBuilder template = new TemplateBuilder(13, 8, 11);

		for (int x = 0; x < 13; x++) {
			for (int z = 0; z < 11; z++) {
				boolean border = x == 0 || x == 12 || z == 0 || z == 10;
				template.place(x, 0, z, border ? palette.foundation(x, 0, z) : palette.floor(x, 0, z));
			}
		}

		for (int[] pillar : new int[][] {
				{1, 1}, {4, 1}, {8, 1}, {11, 1},
				{1, 9}, {4, 9}, {8, 9}, {11, 9},
				{1, 4}, {1, 6}, {11, 4}, {11, 6}
		}) {
			int height = (pillar[0] + pillar[1]) % 3 == 0 ? 5 : 6;
			template.pillar(pillar[0], pillar[1], 1, height, palette.polished());
			template.place(pillar[0], height + 1, pillar[1], palette.chiseled());
		}
		for (int x = 3; x <= 9; x++) {
			for (int z = 6; z <= 8; z++) {
				template.place(x, 1, z, palette.polished());
			}
		}
		template.place(6, 2, 7, Blocks.AMETHYST_BLOCK.defaultBlockState());
		template.place(6, 3, 7, Blocks.GLOWSTONE.defaultBlockState());
		template.placeChest(10, 1, 5, "minecraft:chests/stronghold_corridor");
		return template.build();
	}
}
