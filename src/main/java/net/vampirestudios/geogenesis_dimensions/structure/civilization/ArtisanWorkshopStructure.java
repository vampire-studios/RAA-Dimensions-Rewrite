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

/** Craft and mineral workshops. */
public final class ArtisanWorkshopStructure {

	public static final LandmarkDefinition DEFINITION = LandmarkDefinition.of("artisan_workshop", "civilizations/artisan_workshops", PlacementGroup.CIVILIZATION_OUTPOST, 4, 24,
			TerrainAdaptation.BEARD_BOX, List.of(
			LandmarkVariant.of("", 3, ArtisanWorkshopStructure::buildArtisanWorkshopNbt),
			LandmarkVariant.of("mineral", 1, ArtisanWorkshopStructure::buildMineralWorkshopNbt)
	));

	private ArtisanWorkshopStructure() {}

	/** A working artisan's building with cloth seating and several crafting stations. */
	private static byte[] buildArtisanWorkshopNbt(StructurePalette palette) {
		TemplateBuilder template = buildWorkshopShell(palette);
		String color = palette.textileColor();
		template.place(2, 1, 7, Blocks.CRAFTING_TABLE.defaultBlockState());
		template.place(3, 1, 7, Blocks.STONECUTTER.defaultBlockState());
		template.place(4, 1, 7, Blocks.SMITHING_TABLE.defaultBlockState());
		template.place(9, 1, 7, Blocks.FURNACE.defaultBlockState());
		template.place(10, 1, 7, Blocks.BLAST_FURNACE.defaultBlockState());
		template.place(5, 1, 4, woolStairs(color, "south", "bottom"));
		template.placeCushion(5, 1, 4, color);
		template.place(7, 1, 4, woolSlab(color, "top"));
		template.placeChest(10, 1, 3, "minecraft:chests/village/village_toolsmith");
		return template.build();
	}

	/** A mineral workshop showcasing the new sulfur and cinnabar masonry families. */
	private static byte[] buildMineralWorkshopNbt(StructurePalette palette) {
		TemplateBuilder template = buildWorkshopShell(palette);
		String color = palette.textileColor();
		for (int y = 1; y <= 3; y++) {
			template.place(2, y, 7, vanillaBlock(y == 2 ? "chiseled_cinnabar" : "cinnabar_bricks"));
			template.place(10, y, 7, vanillaBlock(y == 2 ? "chiseled_sulfur" : "sulfur_bricks"));
		}
		template.place(3, 1, 7, vanillaBlock("polished_cinnabar"));
		template.place(9, 1, 7, vanillaBlock("polished_sulfur"));
		template.place(5, 1, 4, Blocks.STONECUTTER.defaultBlockState());
		template.place(7, 1, 4, Blocks.BLAST_FURNACE.defaultBlockState());
		template.place(6, 1, 6, woolSlab(color, "bottom"));
		template.placeCushion(6, 1, 6, color);
		template.placeChest(6, 1, 2, "minecraft:chests/village/village_mason");
		return template.build();
	}
}
