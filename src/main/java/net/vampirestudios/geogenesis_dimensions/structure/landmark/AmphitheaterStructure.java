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

/** Tiered open-air amphitheaters. */
public final class AmphitheaterStructure {

	public static final LandmarkDefinition DEFINITION = LandmarkDefinition.of("amphitheater", "amphitheaters", PlacementGroup.MAJOR, 2, 34,
			TerrainAdaptation.BEARD_BOX, List.of(
			LandmarkVariant.of("", 1, AmphitheaterStructure::buildAmphitheaterNbt)
	));

	private AmphitheaterStructure() {}

	/** A ruined semicircular amphitheater with tiered seating and a ritual stage. */
	private static byte[] buildAmphitheaterNbt(StructurePalette palette) {
		TemplateBuilder template = new TemplateBuilder(21, 9, 21);
		int centerX = 10;
		int centerZ = 15;

		for (int x = 0; x < 21; x++) {
			for (int z = 0; z < 21; z++) {
				int dx = x - centerX;
				int dz = z - centerZ;
				int distanceSquared = dx * dx + dz * dz;
				boolean semicircle = z <= centerZ && distanceSquared <= 196;
				if (semicircle) {
					template.place(x, 0, z, palette.foundation(x, 0, z));
				}
				for (int tier = 0; tier < 4; tier++) {
					int outer = 13 - tier * 2;
					int inner = outer - 1;
					if (z <= centerZ && distanceSquared <= outer * outer && distanceSquared >= inner * inner) {
						template.placeIfEmpty(x, tier + 1, z, tier % 2 == 0 ? palette.tiles() : palette.polished());
					}
				}
			}
		}
		for (int x = 5; x <= 15; x++) {
			for (int z = 14; z <= 18; z++) {
				template.placeIfEmpty(x, 1, z, palette.tiles());
			}
		}
		for (int[] column : new int[][] {{4, 17}, {7, 19}, {13, 19}, {16, 17}}) {
			template.placeIfEmpty(column[0], 0, column[1], palette.foundation(column[0], 0, column[1]));
			template.pillar(column[0], column[1], 1, 6, palette.polished());
			template.place(column[0], 7, column[1], palette.chiseled());
		}
		template.place(10, 2, 17, Blocks.AMETHYST_BLOCK.defaultBlockState());
		template.place(10, 3, 17, Blocks.GLOWSTONE.defaultBlockState());
		template.placeChest(3, 1, 15, "minecraft:chests/ancient_city");
		return template.build();
	}
}
