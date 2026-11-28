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

/** A raised grain store. */
public final class GranaryStructure {

	public static final LandmarkDefinition DEFINITION = LandmarkDefinition.of("granary", "civilizations/granaries", PlacementGroup.CIVILIZATION_OUTPOST, 3, 22,
			TerrainAdaptation.BEARD_BOX, List.of(
			LandmarkVariant.of("", 1, GranaryStructure::buildGranaryNbt)
	));

	private GranaryStructure() {}

	/** A raised timber granary with hay storage and a tiny caretaker's sleeping space. */
	private static byte[] buildGranaryNbt(StructurePalette palette) {
		TemplateBuilder template = new TemplateBuilder(11, 10, 11);
		for (int x = 0; x < 11; x++) {
			for (int z = 0; z < 11; z++) template.place(x, 0, z, palette.foundation(x, 0, z));
		}
		for (int[] post : new int[][] {{1, 1}, {1, 9}, {9, 1}, {9, 9}}) {
			template.pillar(post[0], post[1], 1, 3, poplarLog());
		}
		for (int x = 1; x <= 9; x++) {
			for (int z = 1; z <= 9; z++) template.placeIfEmpty(x, 3, z, poplarPlanks());
		}
		for (int y = 4; y <= 7; y++) {
			for (int x = 1; x <= 9; x++) {
				boolean door = zDoorway(x, y - 3, 4, 6, 3);
				if (!door) template.place(x, y, 1, poplarPlanks());
				template.place(x, y, 9, poplarPlanks());
			}
			for (int z = 2; z < 9; z++) {
				template.place(1, y, z, poplarPlanks());
				template.place(9, y, z, poplarPlanks());
			}
		}
		for (int x = 0; x <= 10; x++) {
			template.placeIfEmpty(x, 8, 1, poplarStairs("south", "bottom"));
			template.placeIfEmpty(x, 8, 9, poplarStairs("north", "bottom"));
		}
		for (int x = 1; x <= 9; x++) {
			for (int z = 2; z <= 8; z++) template.placeIfEmpty(x, 9, z, poplarSlab("bottom"));
		}
		for (int x = 2; x <= 8; x += 2) {
			for (int z = 3; z <= 7; z += 2) template.place(x, 4, z, Blocks.HAY_BLOCK.defaultBlockState());
		}
		template.placeStrawBed(3, 4, 2, "south");
		template.placeChest(8, 4, 8, "minecraft:chests/village/village_plains_house");
		return template.build();
	}
}
