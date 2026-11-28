package net.vampirestudios.geogenesis_dimensions.structure;

import net.minecraft.world.level.block.Blocks;

import static net.vampirestudios.geogenesis_dimensions.structure.StructureBlocks.*;

/** Building blocks shared by several landmark and civilization templates. */
public final class LandmarkShapes {

	private LandmarkShapes() {}

	public static TemplateBuilder buildWorkshopShell(StructurePalette palette) {
		TemplateBuilder template = new TemplateBuilder(13, 9, 11);
		for (int x = 0; x < 13; x++) {
			for (int z = 0; z < 11; z++) template.place(x, 0, z, palette.floor(x, 0, z));
		}
		for (int y = 1; y <= 5; y++) {
			for (int x = 0; x < 13; x++) {
				boolean door = zDoorway(x, y, 5, 7, 3);
				if (!door) template.place(x, y, 0, palette.wall(x, y, 0));
				template.place(x, y, 10, palette.wall(x, y, 10));
			}
			for (int z = 1; z < 10; z++) {
				template.place(0, y, z, palette.wall(0, y, z));
				template.place(12, y, z, palette.wall(12, y, z));
			}
		}
		for (int x = 0; x < 13; x++) {
			template.placeIfEmpty(x, 6, 0, poplarStairs("south", "bottom"));
			template.placeIfEmpty(x, 6, 10, poplarStairs("north", "bottom"));
		}
		for (int x = 1; x < 12; x++) {
			for (int z = 1; z < 10; z++) template.placeIfEmpty(x, 7, z, poplarSlab("bottom"));
		}
		return template;
	}

	public static void buildTent(
			TemplateBuilder template,
			StructurePalette palette,
			int startX,
			int startZ,
			String color,
			String openingDirection
	) {
		for (int x = startX; x < startX + 4; x++) {
			for (int z = startZ; z < startZ + 4; z++) template.placeIfEmpty(x, 0, z, palette.floor(x, 0, z));
		}
		for (int[] post : new int[][] {{startX, startZ}, {startX + 3, startZ}, {startX, startZ + 3}, {startX + 3, startZ + 3}}) {
			template.pillarIfEmpty(post[0], post[1], 1, 3, poplarLog());
		}
		for (int x = startX; x < startX + 4; x++) {
			for (int z = startZ; z < startZ + 4; z++) template.placeIfEmpty(x, 4, z, woolSlab(color, "bottom"));
		}
		int facingX = openingDirection.equals("east") ? startX + 3 : startX;
		template.placeIfEmpty(facingX, 2, startZ + 1, woolStairs(color, openingDirection, "bottom"));
		template.placeIfEmpty(facingX, 2, startZ + 2, woolStairs(color, openingDirection, "bottom"));
	}

	public static void buildMarketStall(TemplateBuilder template, int startX, int startZ, String color) {
		for (int[] post : new int[][] {{startX, startZ}, {startX + 5, startZ}, {startX, startZ + 5}, {startX + 5, startZ + 5}}) {
			template.pillar(post[0], post[1], 1, 4, poplarLog());
		}
		for (int x = startX; x <= startX + 5; x++) {
			for (int z = startZ; z <= startZ + 5; z++) template.placeIfEmpty(x, 5, z, woolSlab(color, "bottom"));
		}
		for (int x = startX + 1; x < startX + 5; x++) template.place(x, 1, startZ + 3, poplarSlab("top"));
		template.place(startX + 1, 1, startZ + 4, Blocks.BARREL.defaultBlockState());
	}

	public static boolean zDoorway(int x, int y, int minX, int maxX, int maxY) {
		return x >= minX && x <= maxX && y <= maxY;
	}
}
