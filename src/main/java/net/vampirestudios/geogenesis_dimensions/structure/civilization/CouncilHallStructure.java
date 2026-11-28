package net.vampirestudios.geogenesis_dimensions.structure.civilization;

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

/** A council hall at a settlement's heart. */
public final class CouncilHallStructure {

	public static final LandmarkDefinition DEFINITION = LandmarkDefinition.of("council_hall", "civilizations/council_halls", PlacementGroup.CIVILIZATION_CENTER, 3, 32,
			TerrainAdaptation.BEARD_BOX, List.of(
			LandmarkVariant.of("", 1, CouncilHallStructure::buildCouncilHallNbt)
	));

	private CouncilHallStructure() {}

	/** A formal council hall with tiered wool seating and individual cushion entities. */
	private static byte[] buildCouncilHallNbt(StructurePalette palette) {
		TemplateBuilder template = new TemplateBuilder(17, 12, 15);
		String color = palette.textileColor();
		for (int x = 0; x < 17; x++) {
			for (int z = 0; z < 15; z++) template.place(x, 0, z, palette.floor(x, 0, z));
		}
		for (int y = 1; y <= 8; y++) {
			for (int x = 0; x < 17; x++) {
				boolean door = zDoorway(x, y, 7, 9, 4);
				if (!door) template.place(x, y, 0, palette.wall(x, y, 0));
				template.place(x, y, 14, palette.wall(x, y, 14));
			}
			for (int z = 1; z < 14; z++) {
				template.place(0, y, z, palette.wall(0, y, z));
				template.place(16, y, z, palette.wall(16, y, z));
			}
		}
		for (int x = 2; x <= 14; x += 2) {
			for (int z : new int[] {4, 7, 10}) {
				template.place(x, 1, z, woolStairs(color, "south", "bottom"));
				template.placeCushion(x, 1, z, color);
			}
		}
		for (int x = 5; x <= 11; x++) template.place(x, 1, 12, poplarSlab("top"));
		template.place(8, 2, 12, palette.chiseled());
		template.place(8, 3, 12, Blocks.AMETHYST_BLOCK.defaultBlockState());
		for (int x = 1; x <= 15; x++) {
			for (int z = 1; z <= 13; z++) {
				if ((x + z) % 4 != 0) template.placeIfEmpty(x, 9, z, poplarSlab("bottom"));
			}
		}
		return template.build();
	}
}
