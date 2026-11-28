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

/** Open and covered market squares. */
public final class MarketSquareStructure {

	public static final LandmarkDefinition DEFINITION = LandmarkDefinition.of("market_square", "civilizations/market_squares", PlacementGroup.CIVILIZATION_CENTER, 5, 32,
			TerrainAdaptation.BEARD_THIN, List.of(
			LandmarkVariant.of("", 3, MarketSquareStructure::buildMarketSquareNbt),
			LandmarkVariant.of("covered", 1, MarketSquareStructure::buildCoveredMarketNbt)
	));

	private MarketSquareStructure() {}

	/** An open civic market with textile awnings and low seating around a central marker. */
	private static byte[] buildMarketSquareNbt(StructurePalette palette) {
		TemplateBuilder template = new TemplateBuilder(19, 8, 19);
		String color = palette.textileColor();
		for (int x = 0; x < 19; x++) {
			for (int z = 0; z < 19; z++) template.place(x, 0, z, palette.floor(x, 0, z));
		}
		for (int[] origin : new int[][] {{1, 1}, {12, 1}, {1, 12}, {12, 12}}) {
			buildMarketStall(template, origin[0], origin[1], color);
		}
		for (int y = 1; y <= 5; y++) template.place(9, y, 9, y == 3 ? palette.chiseled() : palette.polished());
		template.place(9, 6, 9, Blocks.AMETHYST_BLOCK.defaultBlockState());
		for (int[] seat : new int[][] {{7, 9}, {11, 9}, {9, 7}, {9, 11}}) {
			template.place(seat[0], 1, seat[1], woolSlab(color, "bottom"));
			template.placeCushion(seat[0], 1, seat[1], color);
		}
		template.placeChest(8, 1, 2, "minecraft:chests/village/village_plains_house");
		if (palette.inhabited()) {
			template.placeMob(6, 1, 6, "minecraft:villager");
			template.placeMob(12, 1, 12, "minecraft:villager");
			template.placeMob(6, 1, 12, "minecraft:iron_golem");
		}
		return template.build();
	}

	/** A roofed market hall using broad wool-slab canopies. */
	private static byte[] buildCoveredMarketNbt(StructurePalette palette) {
		TemplateBuilder template = new TemplateBuilder(21, 10, 17);
		String color = palette.textileColor();
		for (int x = 0; x < 21; x++) {
			for (int z = 0; z < 17; z++) template.place(x, 0, z, palette.floor(x, 0, z));
		}
		for (int x : new int[] {1, 5, 10, 15, 19}) {
			for (int z : new int[] {1, 8, 15}) template.pillar(x, z, 1, 6, poplarLog());
		}
		for (int x = 1; x <= 19; x++) {
			for (int z = 1; z <= 15; z++) {
				if ((x + z) % 5 != 0) template.placeIfEmpty(x, 7, z, woolSlab(color, "bottom"));
			}
		}
		for (int z : new int[] {3, 6, 10, 13}) {
			for (int x = 3; x <= 17; x += 2) template.place(x, 1, z, poplarSlab("top"));
		}
		for (int[] goods : new int[][] {{3, 2}, {7, 14}, {13, 2}, {17, 14}}) {
			template.place(goods[0], 1, goods[1], Blocks.BARREL.defaultBlockState());
		}
		template.place(9, 1, 8, woolStairs(color, "south", "bottom"));
		template.placeCushion(9, 1, 8, color);
		template.placeChest(18, 1, 8, "minecraft:chests/village/village_weaponsmith");
		return template.build();
	}
}
