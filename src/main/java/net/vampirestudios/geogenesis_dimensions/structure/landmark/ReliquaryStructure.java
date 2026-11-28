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

/** Reliquaries guarding a treasure. */
public final class ReliquaryStructure {

	public static final LandmarkDefinition DEFINITION = LandmarkDefinition.of("reliquary", "reliquaries", PlacementGroup.MAJOR, 4, 30,
			TerrainAdaptation.BEARD_BOX, List.of(
			LandmarkVariant.of("", 1, ReliquaryStructure::buildReliquaryNbt)
	));

	private ReliquaryStructure() {}

	/** A ruined ceremonial hall with side aisles, an altar, partial vaulting, and two caches. */
	private static byte[] buildReliquaryNbt(StructurePalette palette) {
		TemplateBuilder template = new TemplateBuilder(15, 11, 13);

		for (int x = 0; x < 15; x++) {
			for (int z = 0; z < 13; z++) {
				boolean border = x == 0 || x == 14 || z == 0 || z == 12;
				boolean aisle = x == 7 || z == 6;
				template.place(x, 0, z, border
						? palette.foundation(x, 0, z)
						: (aisle ? palette.polished() : palette.floor(x, 0, z)));
			}
		}

		for (int y = 1; y <= 6; y++) {
			for (int x = 0; x < 15; x++) {
				boolean frontDoor = zDoorway(x, y, 6, 8, 4);
				boolean backOpening = x == 7 && y <= 3;
				boolean window = y == 3 && (x == 2 || x == 5 || x == 9 || x == 12);
				if (!frontDoor && !window) {
					template.place(x, y, 0, palette.wall(x, y, 0));
				}
				if (!backOpening && !window && !(y >= 5 && x <= 2)) {
					template.place(x, y, 12, palette.wall(x, y, 12));
				}
			}
			for (int z = 1; z < 12; z++) {
				boolean window = y == 3 && (z == 3 || z == 6 || z == 9);
				if (!window && !(y >= 5 && z >= 9)) {
					template.place(0, y, z, palette.wall(0, y, z));
				}
				if (!window && !(y >= 6 && z <= 3)) {
					template.place(14, y, z, palette.wall(14, y, z));
				}
			}
		}

		for (int[] pillar : new int[][] {
				{2, 2}, {2, 10}, {12, 2}, {12, 10},
				{4, 4}, {4, 8}, {10, 4}, {10, 8}, {7, 6}
		}) {
			for (int y = 1; y <= 8; y++) {
				template.placeIfEmpty(
						pillar[0],
						y,
						pillar[1],
						y == 4 || y == 8 ? palette.chiseled() : palette.polished()
				);
			}
		}

		for (int x = 2; x <= 12; x++) {
			template.placeIfEmpty(x, 8, 2, palette.bricks());
			template.placeIfEmpty(x, 8, 10, palette.bricks());
		}
		for (int z = 3; z <= 9; z++) {
			template.placeIfEmpty(4, 9, z, palette.tiles());
			template.placeIfEmpty(10, 9, z, palette.tiles());
		}
		for (int x = 5; x <= 9; x++) {
			template.placeIfEmpty(x, 10, 6, x == 7 ? palette.chiseled() : palette.bricks());
		}

		for (int x = 5; x <= 9; x++) {
			for (int z = 8; z <= 10; z++) {
				template.placeIfEmpty(x, 1, z, palette.polished());
			}
		}
		template.place(7, 2, 9, Blocks.AMETHYST_BLOCK.defaultBlockState());
		template.place(7, 3, 9, Blocks.GLOWSTONE.defaultBlockState());
		template.placeChest(3, 1, 6, "minecraft:chests/ancient_city");
		template.placeChest(11, 1, 6, "minecraft:chests/stronghold_corridor");

		return template.build();
	}
}
