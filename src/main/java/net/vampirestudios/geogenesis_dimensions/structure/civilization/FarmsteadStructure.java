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

/** A farmhouse with fields. */
public final class FarmsteadStructure {

	public static final LandmarkDefinition DEFINITION = LandmarkDefinition.of("farmstead", "civilizations/farmsteads", PlacementGroup.CIVILIZATION_OUTPOST, 5, 24,
			TerrainAdaptation.BEARD_BOX, List.of(
			LandmarkVariant.of("", 1, FarmsteadStructure::buildFarmsteadNbt)
	));

	private FarmsteadStructure() {}

	/** A compact inhabited farmstead using poplar timber, mature crops, and straw bedding. */
	private static byte[] buildFarmsteadNbt(StructurePalette palette) {
		TemplateBuilder template = new TemplateBuilder(17, 9, 15);
		String color = palette.textileColor();

		for (int x = 0; x < 17; x++) {
			for (int z = 0; z < 15; z++) {
				template.place(x, 0, z, palette.foundation(x, 0, z));
			}
		}

		// House shell.
		for (int y = 1; y <= 5; y++) {
			for (int x = 1; x <= 8; x++) {
				boolean door = zDoorway(x, y, 4, 5, 3);
				if (!door) template.place(x, y, 1, y == 1 ? palette.bricks() : poplarPlanks());
				template.place(x, y, 7, poplarPlanks());
			}
			for (int z = 2; z < 7; z++) {
				template.place(1, y, z, poplarPlanks());
				template.place(8, y, z, poplarPlanks());
			}
		}
		for (int x = 0; x <= 9; x++) {
			template.placeIfEmpty(x, 6, 1, poplarStairs("south", "bottom"));
			template.placeIfEmpty(x, 6, 7, poplarStairs("north", "bottom"));
		}
		for (int x = 1; x <= 8; x++) {
			for (int z = 2; z <= 6; z++) template.placeIfEmpty(x, 7, z, poplarSlab("bottom"));
		}
		template.placeStrawBed(2, 1, 5, "south");
		template.place(6, 1, 5, woolStairs(color, "west", "bottom"));
		template.placeCushion(6, 1, 5, color);
		template.place(7, 1, 5, Blocks.BARREL.defaultBlockState());

		// Irrigated crop field.
		for (int x = 10; x <= 15; x++) {
			for (int z = 2; z <= 12; z++) {
				if (x == 12 || x == 15) {
					template.place(x, 1, z, Blocks.WATER.defaultBlockState());
				} else {
					template.place(x, 1, z, Blocks.FARMLAND.defaultBlockState());
					template.place(x, 2, z, vanillaBlock("wheat", "age", "7"));
				}
			}
		}
		for (int y = 1; y <= 3; y++) {
			template.place(9, y, 11, Blocks.HAY_BLOCK.defaultBlockState());
			template.place(9, y, 12, Blocks.HAY_BLOCK.defaultBlockState());
		}
		return template.build();
	}
}
