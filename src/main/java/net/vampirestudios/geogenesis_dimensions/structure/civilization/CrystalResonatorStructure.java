package net.vampirestudios.geogenesis_dimensions.structure.civilization;

import net.vampirestudios.geogenesis_dimensions.structure.LandmarkDefinition;
import net.vampirestudios.geogenesis_dimensions.structure.LandmarkVariant;
import net.vampirestudios.geogenesis_dimensions.structure.PlacementGroup;
import net.vampirestudios.geogenesis_dimensions.structure.StructurePalette;
import net.vampirestudios.geogenesis_dimensions.structure.TemplateBuilder;
import net.vampirestudios.geogenesis_dimensions.structure.TerrainAdaptation;

import java.util.List;

import static net.vampirestudios.geogenesis_dimensions.structure.StructureBlocks.*;

/**
 * Crystal Resonator Array (Tech 4-5 / LUCID / SPACE_LIKE):
 * symmetrical ring of tall accent-stone & amethyst focusing pylons converging on a central pedestal.
 */
public final class CrystalResonatorStructure {

	public static final LandmarkDefinition DEFINITION = LandmarkDefinition.of(
			"crystal_resonator", "civilizations/crystal_resonators", PlacementGroup.CIVILIZATION_ARCANE, 4, 28,
			TerrainAdaptation.BEARD_THIN,
			List.of(
					LandmarkVariant.of("", 1, CrystalResonatorStructure::buildResonatorArrayNbt)
			)
	);

	private CrystalResonatorStructure() {}

	private static byte[] buildResonatorArrayNbt(StructurePalette p) {
		TemplateBuilder t = new TemplateBuilder(15, 13, 15);
		int cx = 7;
		int cz = 7;

		// Octagonal geometric circuit platform.
		for (int x = 0; x < 15; x++) {
			for (int z = 0; z < 15; z++) {
				double d = Math.hypot(x - cx, z - cz);
				if (d <= 7.0) {
					boolean conduit = (x == cx || z == cz) && d <= 5.5;
					t.set(x, 0, z, conduit ? vanillaBlock("copper_block") : p.foundation(x, 0, z));
					if (d <= 6.2) {
						t.set(x, 1, z, conduit ? vanillaBlock("amethyst_block") : p.floor(x, 1, z));
					}
				}
			}
		}

		// Central stepped resonator pedestal & floating focus crystal.
		t.fill(5, 2, 5, 9, 2, 9, p.accentPolished());
		t.fill(6, 3, 6, 8, 3, 8, p.accentChiseled());
		t.set(cx, 4, cz, vanillaBlock("crying_obsidian"));
		t.set(cx, 6, cz, vanillaBlock("amethyst_block"));
		t.set(cx, 7, cz, vanillaBlock("sea_lantern"));
		t.set(cx, 8, cz, vanillaBlock("amethyst_block"));
		t.set(cx, 9, cz, vanillaBlock("amethyst_cluster", "facing", "up", "waterlogged", "false"));

		// Four cardinal focusing pylons curving inward toward the core.
		int[][] pylons = {{7, 1, 0, 1}, {7, 13, 0, -1}, {1, 7, 1, 0}, {13, 7, -1, 0}};
		for (int[] py : pylons) {
			int px = py[0];
			int pz = py[1];
			int ix = py[2];
			int iz = py[3];
			t.fill(px, 2, pz, px, 7, pz, p.accentPolished());
			t.set(px, 5, pz, vanillaBlock("copper_block"));
			t.set(px + ix, 8, pz + iz, p.accentChiseled());
			t.set(px + ix, 9, pz + iz, vanillaBlock("amethyst_block"));
			t.set(px + ix * 2, 9, pz + iz * 2, vanillaBlock("sea_lantern"));
			t.set(px + ix, 10, pz + iz, vanillaBlock("amethyst_cluster", "facing", "up", "waterlogged", "false"));
		}

		// Corner harmonic obelisks.
		for (int[] corner : new int[][] {{3, 3}, {11, 3}, {3, 11}, {11, 11}}) {
			t.fill(corner[0], 2, corner[1], corner[0], 5, corner[1], p.polished());
			t.set(corner[0], 6, corner[1], soulLantern(false));
		}

		t.setChest(7, 2, 3, "south", "minecraft:chests/end_city_treasure");
		t.setChest(7, 2, 11, "north", "minecraft:chests/stronghold_corridor");
		return t.build();
	}
}
