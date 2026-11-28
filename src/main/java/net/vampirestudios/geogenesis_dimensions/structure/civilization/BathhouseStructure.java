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

/** A public bathhouse with pools. */
public final class BathhouseStructure {

	public static final LandmarkDefinition DEFINITION = LandmarkDefinition.of("bathhouse", "civilizations/bathhouses", PlacementGroup.CIVILIZATION_CENTER, 3, 30,
			TerrainAdaptation.BEARD_BOX, List.of(
			LandmarkVariant.of("", 1, BathhouseStructure::buildBathhouseNbt)
	));

	private BathhouseStructure() {}

	/** A civic bathhouse with mineral mosaics, warm pools, benches, and changing rooms. */
	private static byte[] buildBathhouseNbt(StructurePalette palette) {
		TemplateBuilder template = new TemplateBuilder(17, 10, 15);
		String color = palette.textileColor();
		for (int x = 0; x < 17; x++) {
			for (int z = 0; z < 15; z++) {
				boolean mosaic = (x + z) % 7 == 0;
				template.place(x, 0, z, mosaic
						? vanillaBlock((x & 1) == 0 ? "polished_cinnabar" : "polished_sulfur")
						: palette.floor(x, 0, z));
			}
		}
		for (int y = 1; y <= 6; y++) {
			for (int x = 0; x < 17; x++) {
				boolean entry = zDoorway(x, y, 7, 9, 3);
				if (!entry) template.place(x, y, 0, palette.wall(x, y, 0));
				template.place(x, y, 14, palette.wall(x, y, 14));
			}
			for (int z = 1; z < 14; z++) {
				template.place(0, y, z, palette.wall(0, y, z));
				template.place(16, y, z, palette.wall(16, y, z));
			}
		}
		for (int x = 3; x <= 7; x++) {
			for (int z = 4; z <= 10; z++) template.place(x, 1, z, Blocks.WATER.defaultBlockState());
		}
		for (int x = 10; x <= 13; x++) {
			for (int z = 5; z <= 9; z++) template.place(x, 1, z, Blocks.WATER.defaultBlockState());
		}
		for (int z = 3; z <= 11; z += 2) {
			template.place(1, 1, z, woolSlab(color, "bottom"));
			template.place(15, 1, z, woolSlab(color, "bottom"));
		}
		for (int x = 1; x <= 15; x++) template.placeIfEmpty(x, 7, 7, palette.bricks());
		template.place(8, 5, 7, Blocks.LANTERN.defaultBlockState());
		return template.build();
	}
}
