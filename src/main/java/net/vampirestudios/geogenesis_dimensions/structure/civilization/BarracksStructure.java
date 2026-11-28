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

/** Barracks for a settlement's guard. */
public final class BarracksStructure {

	public static final LandmarkDefinition DEFINITION = LandmarkDefinition.of("barracks", "civilizations/barracks", PlacementGroup.CIVILIZATION_CENTER, 3, 30,
			TerrainAdaptation.BEARD_BOX, List.of(
			LandmarkVariant.of("", 1, BarracksStructure::buildBarracksNbt)
	));

	private BarracksStructure() {}

	/** A civilization barracks with repeated straw beds, lockers, and textile benches. */
	private static byte[] buildBarracksNbt(StructurePalette palette) {
		TemplateBuilder template = new TemplateBuilder(17, 10, 13);
		String color = palette.textileColor();
		for (int x = 0; x < 17; x++) {
			for (int z = 0; z < 13; z++) template.place(x, 0, z, palette.floor(x, 0, z));
		}
		for (int y = 1; y <= 6; y++) {
			for (int x = 0; x < 17; x++) {
				boolean door = zDoorway(x, y, 7, 9, 3);
				if (!door) template.place(x, y, 0, palette.wall(x, y, 0));
				template.place(x, y, 12, palette.wall(x, y, 12));
			}
			for (int z = 1; z < 12; z++) {
				template.place(0, y, z, palette.wall(0, y, z));
				template.place(16, y, z, palette.wall(16, y, z));
			}
		}
		for (int x : new int[] {2, 5, 11, 14}) {
			template.placeStrawBed(x, 1, 3, "south");
			template.placeStrawBed(x, 1, 9, "north");
			template.place(x, 1, 6, Blocks.BARREL.defaultBlockState());
		}
		for (int x = 6; x <= 10; x++) template.place(x, 1, 6, woolSlab(color, "bottom"));
		template.placeCushion(7, 1, 6, color);
		template.placeCushion(9, 1, 6, color);
		for (int x = 1; x <= 15; x++) {
			for (int z = 1; z <= 11; z++) template.placeIfEmpty(x, 7, z, poplarSlab("bottom"));
		}
		template.placeChest(8, 1, 10, "minecraft:chests/pillager_outpost");
		return template.build();
	}
}
