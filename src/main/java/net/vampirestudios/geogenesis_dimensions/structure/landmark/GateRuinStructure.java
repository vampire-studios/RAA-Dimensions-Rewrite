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

/** Lone gateways left from vanished walls. */
public final class GateRuinStructure {

	public static final LandmarkDefinition DEFINITION = LandmarkDefinition.of("gate_ruin", "gate_ruins", PlacementGroup.MEDIUM, 3, 22,
			TerrainAdaptation.BEARD_THIN, List.of(
			LandmarkVariant.of("", 1, GateRuinStructure::buildGateRuinNbt)
	));

	private GateRuinStructure() {}

	/** A freestanding ruined gatehouse wall with side towers and broken crenellations. */
	private static byte[] buildGateRuinNbt(StructurePalette palette) {
		TemplateBuilder template = new TemplateBuilder(15, 10, 7);

		for (int x = 0; x < 15; x++) {
			for (int z = 0; z < 7; z++) {
				if (z == 3 || x <= 3 || x >= 11) {
					template.place(x, 0, z, z == 3 ? palette.tiles() : palette.foundation(x, 0, z));
				}
			}
		}
		for (int y = 1; y <= 7; y++) {
			for (int z = 1; z <= 5; z++) {
				boolean opening = z >= 2 && z <= 4 && y <= 5;
				if (!opening) {
					template.place(7, y, z, palette.wall(7, y, z));
				}
			}
		}
		for (int x : new int[] {2, 12}) {
			for (int z = 1; z <= 5; z++) {
				for (int y = 1; y <= (x == 2 ? 8 : 6); y++) {
					template.place(x, y, z, y == 4 ? palette.chiseled() : palette.wall(x, y, z));
				}
			}
		}
		for (int z = 1; z <= 5; z++) {
			template.place(6, 7, z, palette.bricks());
			template.place(8, 7, z, palette.bricks());
		}
		template.place(7, 8, 2, palette.bricks());
		template.place(7, 8, 3, palette.chiseled());
		template.place(7, 8, 4, palette.bricks());
		template.place(7, 9, 3, Blocks.AMETHYST_BLOCK.defaultBlockState());
		return template.build();
	}
}
