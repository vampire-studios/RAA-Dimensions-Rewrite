package net.vampirestudios.geogenesis_dimensions.structure.niche;

import net.vampirestudios.geogenesis_dimensions.structure.LandmarkDefinition;
import net.vampirestudios.geogenesis_dimensions.structure.LandmarkVariant;
import net.vampirestudios.geogenesis_dimensions.structure.PlacementGroup;
import net.vampirestudios.geogenesis_dimensions.structure.StructurePalette;
import net.vampirestudios.geogenesis_dimensions.structure.TemplateBuilder;
import net.vampirestudios.geogenesis_dimensions.structure.TerrainAdaptation;

import java.util.List;

import static net.vampirestudios.geogenesis_dimensions.structure.StructureBlocks.*;

/** Obsidian Rift Scar: jagged crying-obsidian fissure ringed by scorched pillars and crystal shards. */
public final class ObsidianRiftScarStructure {

	public static final LandmarkDefinition DEFINITION = LandmarkDefinition.of(
			"obsidian_rift_scar", "niche/obsidian_rift_scars", PlacementGroup.ALPINE_VOLCANIC, 4, 24,
			TerrainAdaptation.BEARD_THIN,
			List.of(
					LandmarkVariant.of("", 1, ObsidianRiftScarStructure::buildRiftScarNbt)
			)
	);

	private ObsidianRiftScarStructure() {}

	private static byte[] buildRiftScarNbt(StructurePalette p) {
		TemplateBuilder t = new TemplateBuilder(13, 12, 13);
		// Scorched obsidian crater rim around a glowing rift crack.
		for (int x = 0; x < 13; x++) {
			for (int z = 0; z < 13; z++) {
				double d = Math.hypot(x - 6, z - 6);
				if (d <= 5.8) {
					boolean crack = Math.abs((x - 6) - (z - 6) * 0.4) < 1.1 && d <= 4.5;
					if (crack) {
						t.set(x, 0, z, vanillaBlock("magma_block"));
						t.set(x, 1, z, vanillaBlock("crying_obsidian"));
					} else {
						t.set(x, 0, z, d <= 3.0 ? vanillaBlock("obsidian") : p.accentBricks());
					}
				}
			}
		}

		// Jagged tilted-looking obsidian & crying-obsidian monolith shards framing the scar.
		int[][] spikes = {{2, 4, 7}, {10, 8, 8}, {4, 10, 6}, {9, 2, 6}, {6, 6, 10}};
		for (int[] spike : spikes) {
			int sx = spike[0];
			int sz = spike[1];
			int sh = spike[2];
			for (int y = 1; y <= sh; y++) {
				boolean crying = (y == sh || (sx + sz + y) % 3 == 0);
				t.set(sx, y, sz, crying ? vanillaBlock("crying_obsidian") : vanillaBlock("obsidian"));
			}
		}
		// Central glowing rift crystal cluster.
		t.set(6, 11, 6, vanillaBlock("amethyst_cluster", "facing", "up", "waterlogged", "false"));
		t.set(5, 4, 6, vanillaBlock("amethyst_block"));
		t.set(7, 5, 6, vanillaBlock("amethyst_block"));
		t.set(6, 2, 5, soulCampfire(true));
		t.set(6, 2, 7, soulLantern(false));
		t.setChest(3, 1, 6, "east", "minecraft:chests/ruined_portal");
		return t.build();
	}
}
