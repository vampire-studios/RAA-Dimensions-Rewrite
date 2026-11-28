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

/** A walled keep with corner towers and a treasure hall. */
public final class RuinedKeepStructure {

	public static final LandmarkDefinition DEFINITION = LandmarkDefinition.of("ruined_keep", "ruined_keeps", PlacementGroup.MAJOR, 2, 36,
			TerrainAdaptation.BEARD_BOX, List.of(
			LandmarkVariant.of("", 1, RuinedKeepStructure::buildRuinedKeepNbt)
	));

	private RuinedKeepStructure() {}

	/** A broad ruined keep with corner towers, courtyard, hall, and guarded treasury. */
	private static byte[] buildRuinedKeepNbt(StructurePalette palette) {
		TemplateBuilder template = new TemplateBuilder(21, 15, 21);

		for (int x = 0; x < 21; x++) {
			for (int z = 0; z < 21; z++) {
				boolean outer = x == 0 || x == 20 || z == 0 || z == 20;
				boolean tower = (x <= 4 || x >= 16) && (z <= 4 || z >= 16);
				boolean hall = x >= 6 && x <= 14 && z >= 11 && z <= 18;
				if (outer || tower || hall) {
					template.place(x, 0, z, outer || tower
							? palette.foundation(x, 0, z)
							: palette.floor(x, 0, z));
				}
			}
		}
		for (int y = 1; y <= 8; y++) {
			for (int x = 0; x < 21; x++) {
				boolean gate = zDoorway(x, y, 8, 12, 5);
				boolean brokenNorth = y >= 7 && x <= 5;
				if (!gate && !brokenNorth) {
					template.place(x, y, 0, palette.wall(x, y, 0));
				}
				if (!(y >= 6 && x >= 15)) {
					template.place(x, y, 20, palette.wall(x, y, 20));
				}
			}
			for (int z = 1; z < 20; z++) {
				if (!(y >= 7 && z >= 14)) {
					template.place(0, y, z, palette.wall(0, y, z));
				}
				if (!(y >= 6 && z <= 6)) {
					template.place(20, y, z, palette.wall(20, y, z));
				}
			}
		}
		for (int[] tower : new int[][] {{2, 2}, {18, 2}, {2, 18}, {18, 18}}) {
			for (int y = 1; y <= 11; y++) {
				for (int x = tower[0] - 2; x <= tower[0] + 2; x++) {
					for (int z = tower[1] - 2; z <= tower[1] + 2; z++) {
						boolean wall = x == tower[0] - 2 || x == tower[0] + 2
								|| z == tower[1] - 2 || z == tower[1] + 2;
						boolean broken = tower[0] == 18 && tower[1] == 18 && y >= 9 && x >= 18;
						if (wall && !broken) {
							template.placeIfEmpty(x, y, z, y == 6 ? palette.chiseled() : palette.wall(x, y, z));
						}
					}
				}
			}
		}
		for (int y = 1; y <= 6; y++) {
			for (int x = 6; x <= 14; x++) {
				boolean entrance = zDoorway(x, y, 9, 11, 3);
				if (!entrance) {
					template.place(x, y, 11, palette.wall(x, y, 11));
				}
				if (!(y >= 5 && x <= 8)) {
					template.place(x, y, 18, palette.wall(x, y, 18));
				}
			}
			for (int z = 12; z < 18; z++) {
				template.place(6, y, z, palette.wall(6, y, z));
				if (!(y >= 5 && z >= 16)) {
					template.place(14, y, z, palette.wall(14, y, z));
				}
			}
		}
		for (int x = 7; x <= 13; x++) {
			for (int z = 12; z <= 17; z++) {
				template.placeIfEmpty(x, 7, z, palette.tiles());
			}
		}
		for (int x = 8; x <= 12; x++) {
			for (int z = 15; z <= 17; z++) {
				if (x != 10 || z != 15) {
					template.place(x, 1, z, palette.polished());
				}
			}
		}
		template.place(10, 2, 16, Blocks.AMETHYST_BLOCK.defaultBlockState());
		template.place(10, 3, 16, Blocks.GLOWSTONE.defaultBlockState());
		template.placeChest(10, 1, 15, "minecraft:chests/end_city_treasure");
		return template.build();
	}
}
