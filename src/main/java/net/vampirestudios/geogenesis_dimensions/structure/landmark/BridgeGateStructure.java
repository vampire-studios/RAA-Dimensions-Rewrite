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

/** Gatehouses with a bridge span. */
public final class BridgeGateStructure {

	public static final LandmarkDefinition DEFINITION = LandmarkDefinition.of("bridge_gate", "bridge_gates", PlacementGroup.MAJOR, 4, 32,
			TerrainAdaptation.BEARD_THIN, List.of(
			LandmarkVariant.of("", 1, BridgeGateStructure::buildBridgeGateNbt)
	));

	private BridgeGateStructure() {}

	/** A raised bridge segment with parapets, support piers, and a monumental central gate. */
	private static byte[] buildBridgeGateNbt(StructurePalette palette) {
		TemplateBuilder template = new TemplateBuilder(21, 10, 7);

		for (int x : new int[] {1, 5, 10, 15, 19}) {
			for (int z = 0; z < 7; z++) {
				for (int y = 0; y <= 1; y++) {
					template.place(x, y, z, palette.foundation(x, y, z));
				}
			}
		}

		for (int x = 0; x < 21; x++) {
			for (int z = 0; z < 7; z++) {
				template.placeIfEmpty(x, 2, z, z == 0 || z == 6 ? palette.bricks() : palette.tiles());
			}
		}

		for (int x = 0; x < 21; x++) {
			template.placeIfEmpty(x, 3, 0, palette.wall(x, 3, 0));
			template.placeIfEmpty(x, 3, 6, palette.wall(x, 3, 6));
		}
		for (int x = 1; x < 20; x += 3) {
			template.placeIfEmpty(x, 4, 0, palette.chiseled());
			template.placeIfEmpty(x, 4, 6, palette.chiseled());
		}

		for (int y = 3; y <= 7; y++) {
			for (int z = 0; z < 7; z++) {
				boolean opening = z >= 2 && z <= 4 && y <= 6;
				if (!opening) {
					template.placeIfEmpty(10, y, z, y == 5 ? palette.chiseled() : palette.wall(10, y, z));
				}
			}
		}
		for (int z = 1; z <= 5; z++) {
			template.placeIfEmpty(9, 7, z, palette.bricks());
			template.placeIfEmpty(11, 7, z, palette.bricks());
		}
		template.place(10, 8, 2, palette.bricks());
		template.place(10, 8, 3, palette.chiseled());
		template.place(10, 8, 4, palette.bricks());
		template.place(10, 9, 3, Blocks.AMETHYST_BLOCK.defaultBlockState());

		for (int[] tower : new int[][] {{8, 0}, {8, 6}, {12, 0}, {12, 6}}) {
			template.pillarIfEmpty(tower[0], tower[1], 3, 6, palette.polished());
			template.placeIfEmpty(tower[0], 7, tower[1], palette.chiseled());
		}

		template.placeChest(17, 3, 3, "minecraft:chests/ruined_portal");
		return template.build();
	}
}
