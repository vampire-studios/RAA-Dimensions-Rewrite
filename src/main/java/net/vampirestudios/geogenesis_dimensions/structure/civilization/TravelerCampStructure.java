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

/** Tent camps of travellers and merchants. */
public final class TravelerCampStructure {

	public static final LandmarkDefinition DEFINITION = LandmarkDefinition.of("traveler_camp", "civilizations/traveler_camps", PlacementGroup.CIVILIZATION_OUTPOST, 5, 24,
			TerrainAdaptation.BEARD_THIN, List.of(
			LandmarkVariant.of("", 3, TravelerCampStructure::buildTravelerCampNbt),
			LandmarkVariant.of("merchant", 2, TravelerCampStructure::buildMerchantCampNbt)
	));

	private TravelerCampStructure() {}

	/** A small roadside camp with two tents, bedrolls, and cushions around a fire. */
	private static byte[] buildTravelerCampNbt(StructurePalette palette) {
		TemplateBuilder template = new TemplateBuilder(13, 6, 13);
		String color = palette.textileColor();

		for (int x = 1; x <= 11; x++) {
			for (int z = 1; z <= 11; z++) {
				if (Math.abs(x - 6) + Math.abs(z - 6) <= 8 && (x + z) % 3 != 0) {
					template.place(x, 0, z, palette.foundation(x, 0, z));
				}
			}
		}
		template.placeIfEmpty(6, 0, 6, Blocks.CAMPFIRE.defaultBlockState());

		buildTent(template, palette, 1, 2, color, "east");
		buildTent(template, palette, 8, 7, color, "west");
		template.placeStrawBed(3, 1, 4, "south");
		template.placeStrawBed(9, 1, 8, "north");

		for (int[] seat : new int[][] {{4, 6}, {8, 6}, {6, 4}, {6, 8}}) {
			template.placeIfEmpty(seat[0], 0, seat[1], woolSlab(color, "bottom"));
			template.placeCushion(seat[0], 0, seat[1], color);
		}
		template.place(10, 1, 4, Blocks.BARREL.defaultBlockState());
		template.place(2, 1, 9, Blocks.HAY_BLOCK.defaultBlockState());
		template.placeIfEmpty(1, 1, 6, vanillaBlock("red_shrub"));
		template.placeIfEmpty(11, 1, 6, vanillaBlock("red_shrub"));
		return template.build();
	}

	/** A denser merchant camp with a cloth awning, goods, and a guarded cache. */
	private static byte[] buildMerchantCampNbt(StructurePalette palette) {
		TemplateBuilder template = new TemplateBuilder(15, 7, 13);
		String color = palette.textileColor();

		for (int x = 1; x <= 13; x++) {
			for (int z = 1; z <= 11; z++) {
				if ((x + z) % 4 != 0) template.place(x, 0, z, palette.foundation(x, 0, z));
			}
		}
		template.place(7, 1, 6, Blocks.CAMPFIRE.defaultBlockState());
		buildTent(template, palette, 1, 7, color, "east");
		template.placeStrawBed(3, 1, 9, "south");

		for (int[] post : new int[][] {{8, 2}, {13, 2}, {8, 7}, {13, 7}}) {
			template.pillar(post[0], post[1], 1, 4, poplarLog());
		}
		for (int x = 8; x <= 13; x++) {
			for (int z = 2; z <= 7; z++) {
				template.placeIfEmpty(x, 5, z, woolSlab(color, "bottom"));
			}
		}
		for (int x = 9; x <= 12; x++) {
			template.place(x, 1, 4, poplarSlab("top"));
		}
		template.place(9, 1, 6, Blocks.BARREL.defaultBlockState());
		template.place(10, 1, 6, Blocks.HAY_BLOCK.defaultBlockState());
		template.place(11, 1, 6, vanillaBlock("cinnabar"));
		template.place(12, 1, 6, vanillaBlock("sulfur"));
		template.placeChest(13, 1, 9, "minecraft:chests/village/village_weaponsmith");
		template.place(6, 1, 4, woolSlab(color, "bottom"));
		template.placeCushion(6, 1, 4, color);
		return template.build();
	}
}
