package net.vampirestudios.geogenesis_dimensions.structure.topology;

import net.vampirestudios.geogenesis_dimensions.structure.LandmarkDefinition;
import net.vampirestudios.geogenesis_dimensions.structure.LandmarkVariant;
import net.vampirestudios.geogenesis_dimensions.structure.PlacementGroup;
import net.vampirestudios.geogenesis_dimensions.structure.StructurePalette;
import net.vampirestudios.geogenesis_dimensions.structure.TemplateBuilder;
import net.vampirestudios.geogenesis_dimensions.structure.TerrainAdaptation;

import java.util.List;

import static net.vampirestudios.geogenesis_dimensions.structure.StructureBlocks.*;

/**
 * Void Anchor / Tether Pylon: a self-contained floating sanctuary island anchored in open space
 * at an absolute altitude, so even pure {@code VOID} and shattered dimensions hold landmarks.
 */
public final class VoidAnchorStructure {

	public static final LandmarkDefinition DEFINITION = LandmarkDefinition.of(
			"void_anchor", "topology/void_anchors", PlacementGroup.TOPOLOGY, 5, 28,
			TerrainAdaptation.NONE, "surface_structures", null, 96,
			List.of(
					LandmarkVariant.of("", 3, VoidAnchorStructure::buildTetherPylonNbt),
					LandmarkVariant.of("ring", 2, VoidAnchorStructure::buildRingSanctuaryNbt)
			)
	).withSpawnOverrides(net.vampirestudios.geogenesis_dimensions.structure.StructureJson.SpawnOverride.pieceMonsters(
			new net.vampirestudios.geogenesis_dimensions.structure.StructureJson.MobSpawn("minecraft:enderman", 5, 1, 2),
			new net.vampirestudios.geogenesis_dimensions.structure.StructureJson.MobSpawn("minecraft:breeze", 2, 1, 1)
	));

	private VoidAnchorStructure() {}

	private static byte[] buildTetherPylonNbt(StructurePalette p) {
		TemplateBuilder t = new TemplateBuilder(13, 19, 13);
		int cx = 6;
		int cz = 6;

		// Tapered underside rock cone suspended in air (y=0..6).
		for (int y = 0; y <= 6; y++) {
			double radius = 0.8 + y * 0.85;
			for (int x = 0; x < 13; x++) {
				for (int z = 0; z < 13; z++) {
					double dist = Math.hypot(x - cx, z - cz);
					if (dist <= radius) {
						t.set(x, y, z, y == 6 ? p.floor(x, y, z) : p.foundation(x, y, z));
					}
				}
			}
		}
		// Hanging tether crystal tip below the island.
		t.set(cx, 0, cz, vanillaBlock("amethyst_block"));
		t.set(cx, 1, cz, vanillaBlock("crying_obsidian"));

		// Outer carved parapet ring at y=7.
		for (int x = 1; x <= 11; x++) {
			for (int z = 1; z <= 11; z++) {
				double dist = Math.hypot(x - cx, z - cz);
				if (dist >= 4.4 && dist <= 5.6 && (x + z) % 2 == 0) {
					t.set(x, 7, z, p.polishedWallPost());
				}
			}
		}

		// Four angled anchor pylons reaching skyward around a levitating core.
		for (int[] corner : new int[][] {{3, 3}, {9, 3}, {3, 9}, {9, 9}}) {
			t.fill(corner[0], 7, corner[1], corner[0], 13, corner[1], p.accentPolished());
			t.set(corner[0], 10, corner[1], p.accentChiseled());
			t.set(corner[0], 14, corner[1], vanillaBlock("amethyst_block"));
			t.set(corner[0], 15, corner[1], soulLantern(false));
		}

		// Central tether spire & levitating focus core.
		t.fill(cx - 1, 7, cz - 1, cx + 1, 7, cz + 1, p.accentBricks());
		t.set(cx, 8, cz, p.accentChiseled());
		t.set(cx, 11, cz, vanillaBlock("crying_obsidian"));
		t.set(cx, 12, cz, vanillaBlock("sea_lantern"));
		t.set(cx, 13, cz, vanillaBlock("amethyst_block"));
		t.set(cx, 14, cz, vanillaBlock("amethyst_cluster", "facing", "up", "waterlogged", "false"));
		// Iron-bar tether lines linking pylons to core.
		for (int i : new int[] {4, 5, 7, 8}) {
			t.set(i, 12, cz, ironBars());
			t.set(cx, 12, i, ironBars());
		}
		t.set(cx, 16, cz, p.accentChiseled());
		t.set(cx, 17, cz, vanillaBlock("glowstone"));

		t.setChest(cx, 7, 2, "south", "minecraft:chests/end_city_treasure");
		t.setBarrel(2, 7, cz, "minecraft:chests/stronghold_corridor");
		return t.build();
	}

	private static byte[] buildRingSanctuaryNbt(StructurePalette p) {
		TemplateBuilder t = new TemplateBuilder(13, 17, 13);
		int cx = 6;
		int cz = 6;

		// Floating stone dais.
		for (int y = 2; y <= 5; y++) {
			double radius = 1.5 + (y - 2) * 1.3;
			for (int x = 0; x < 13; x++) {
				for (int z = 0; z < 13; z++) {
					if (Math.hypot(x - cx, z - cz) <= radius) {
						t.set(x, y, z, y == 5 ? p.floor(x, y, z) : p.foundation(x, y, z));
					}
				}
			}
		}
		// Vertical halo ring framing the platform.
		for (int x = 1; x <= 11; x++) {
			for (int y = 6; y <= 15; y++) {
				double dist = Math.hypot(x - cx, y - 10.5);
				if (dist >= 4.0 && dist <= 5.2) {
					t.set(x, y, cz, ((x + y) % 3 == 0) ? vanillaBlock("crying_obsidian") : p.accentPolished());
				}
			}
		}
		t.set(cx, 10, cz, vanillaBlock("sea_lantern"));
		t.set(cx, 6, cz, p.accentChiseled());
		t.setChest(cx, 6, 3, "south", "minecraft:chests/end_city_treasure");
		t.set(3, 6, cz, soulLantern(false));
		t.set(9, 6, cz, soulLantern(false));
		return t.build();
	}
}
