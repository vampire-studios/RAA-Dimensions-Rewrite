package net.vampirestudios.geogenesis_dimensions.structure.jigsaw;

import net.vampirestudios.geogenesis_dimensions.structure.StructureJson;
import net.vampirestudios.geogenesis_dimensions.structure.StructurePalette;
import net.vampirestudios.geogenesis_dimensions.structure.TemplateBuilder;
import net.vampirestudios.geogenesis_dimensions.structure.TerrainAdaptation;

import java.util.List;

import static net.vampirestudios.geogenesis_dimensions.structure.StructureBlocks.*;
import static net.vampirestudios.geogenesis_dimensions.structure.jigsaw.JigsawFamily.build;

/**
 * Sky-Fortress / Floating Island Monastery: a multi-piece aerial jigsaw complex built for
 * skyborne topologies ({@code FLOATING_ISLANDS}, {@code FRAGMENTED}, {@code PLANETOIDS},
 * {@code CLOUD_SEA}, {@code COLUMNAR}). A central floating cloister island sends stone-and-timber
 * sky-bridges outward to belfry towers, scriptorium islands, terraced gardens, airship piers,
 * and treasure sanctuaries suspended in mid-air.
 */
final class SkyFortressStructure {

	private SkyFortressStructure() {}

	static void register(JigsawStructures.Context context) {
		JigsawFamily f = new JigsawFamily(context, "sky_fortress");
		f.writeProcessors(JigsawStructures.weatheringRules(context, List.of()));

		f.newPool("start").add("cloister_hub", 1, cloisterHub(f)).write();
		f.newPool("bridges")
				.add("sky_bridge", 14, skyBridge(f))
				.add("bridge_arch", 10, bridgeArch(f))
				.fallback("bridge_caps")
				.write();
		f.newPool("islands")
				.add("bell_tower_island", 6, bellTowerIsland(f))
				.add("library_island", 5, libraryIsland(f))
				.add("garden_island", 6, gardenIsland(f))
				.add("airship_pad", 5, airshipPad(f))
				.add("sanctuary_vault", 4, sanctuaryVault(f))
				.fallback("island_caps")
				.write();
		f.newPool("bridge_caps")
				.add("cap_overlook", 1, capOverlook(f))
				.write();
		f.newPool("island_caps")
				.add("cap_broken_bridge", 1, capBrokenBridge(f))
				.write();

		JigsawStructures.writeStructure(f, "start", 5, 112, null,
				TerrainAdaptation.NONE, "surface_structures", 72, 40, 56, 24,
				List.of(StructureJson.SpawnOverride.pieceMonsters(
						new StructureJson.MobSpawn("minecraft:breeze", 3, 1, 1),
						new StructureJson.MobSpawn("minecraft:phantom", 2, 1, 1)
				)));
	}

	// --- Connectors & floating island base helper --------------------------------------------

	private static void toBridge(JigsawFamily f, TemplateBuilder t, int x, int y, int z, String facing) {
		JigsawFamily.door(t, x, y, z, facing, f.connector("island_out"), f.connector("bridge_in"), f.pool("bridges"),
				f.palette().polished());
	}

	private static void toIsland(JigsawFamily f, TemplateBuilder t, int x, int y, int z, String facing) {
		JigsawFamily.door(t, x, y, z, facing, f.connector("bridge_out"), f.connector("island_in"), f.pool("islands"),
				f.palette().polished());
	}

	private static void islandEntry(JigsawFamily f, TemplateBuilder t, int x, int y) {
		JigsawFamily.door(t, x, y, 0, "north", f.connector("island_in"), f.connector("bridge_out"), "minecraft:empty",
				f.palette().polished());
	}

	/** Builds a tapered floating rock underside (y=0..4) topped with a flat paved deck at y=5. */
	private static void floatingBase(TemplateBuilder t, StructurePalette p, int cx, int cz, double topRadius) {
		for (int y = 0; y <= 5; y++) {
			double r = topRadius * (0.28 + 0.72 * (y / 5.0));
			for (int x = 0; x < t.width(); x++) {
				for (int z = 0; z < t.depth(); z++) {
					if (Math.hypot(x - cx, z - cz) <= r) {
						t.set(x, y, z, y == 5 ? p.floor(x, y, z) : p.foundation(x, y, z));
					}
				}
			}
		}
		t.set(cx, 0, cz, vanillaBlock("amethyst_block"));
	}

	// --- Start: Central floating cloister hub ------------------------------------------------

	private static byte[] cloisterHub(JigsawFamily f) {
		StructurePalette p = f.palette();
		return build(15, 16, 15, t -> {
			floatingBase(t, p, 7, 7, 7.2);
			// Outer parapet & four cardinal bridge portals at deck level (y=5).
			for (int x = 1; x <= 13; x++) {
				for (int z = 1; z <= 13; z++) {
					double d = Math.hypot(x - 7, z - 7);
					if (d >= 5.6 && d <= 6.8 && (x + z) % 2 == 0) {
						t.set(x, 6, z, p.polishedWallPost());
					}
				}
			}
			// Central open-air bell pavilion.
			for (int[] col : new int[][] {{5, 5}, {9, 5}, {5, 9}, {9, 9}}) {
				t.fill(col[0], 6, col[1], col[0], 11, col[1], p.accentPolished());
			}
			t.fill(4, 12, 4, 10, 12, 10, p.accentBricks());
			t.fill(5, 13, 5, 9, 13, 9, p.bricks());
			t.fill(6, 14, 6, 8, 14, 8, p.polishedSlab("bottom"));
			t.set(7, 15, 7, vanillaBlock("amethyst_block"));
			t.set(7, 11, 7, bell("ceiling", "north"));
			t.set(7, 6, 7, p.accentChiseled());
			t.set(7, 7, 7, lantern(false));

			// Cardinal stone causeway stubs reaching the bounding box edges.
			t.fill(6, 5, 0, 8, 5, 2, p::floor);
			t.fill(6, 5, 12, 8, 5, 14, p::floor);
			t.fill(0, 5, 6, 2, 5, 8, p::floor);
			t.fill(12, 5, 6, 14, 5, 8, p::floor);
			t.setChest(6, 6, 6, "south", p.explorerMapLoot());

			toBridge(f, t, 7, 5, 0, "north");
			toBridge(f, t, 7, 5, 14, "south");
			toBridge(f, t, 0, 5, 7, "west");
			toBridge(f, t, 14, 5, 7, "east");
		});
	}

	// --- Bridges -----------------------------------------------------------------------------

	private static byte[] skyBridge(JigsawFamily f) {
		StructurePalette p = f.palette();
		return build(5, 6, 11, t -> {
			t.fill(1, 1, 0, 3, 1, 10, p::floor);
			t.fill(1, 0, 0, 3, 0, 10, p.accentBricks());
			for (int z = 0; z <= 10; z++) {
				t.set(0, 2, z, z % 3 == 0 ? p.accentPolished() : p.polishedWallPost());
				t.set(4, 2, z, z % 3 == 0 ? p.accentPolished() : p.polishedWallPost());
				if (z == 5) {
					t.set(0, 3, z, lantern(false));
					t.set(4, 3, z, lantern(false));
				}
			}
			JigsawFamily.door(t, 2, 1, 0, "north", f.connector("bridge_in"), f.connector("island_out"),
					"minecraft:empty", p.polished());
			toIsland(f, t, 2, 1, 10, "south");
		});
	}

	private static byte[] bridgeArch(JigsawFamily f) {
		StructurePalette p = f.palette();
		return build(5, 8, 11, t -> {
			t.fill(1, 1, 0, 3, 1, 10, p.planks());
			t.fill(0, 1, 0, 0, 2, 10, p.accentBricks());
			t.fill(4, 1, 0, 4, 2, 10, p.accentBricks());
			t.fill(0, 2, 5, 0, 6, 5, p.accentPolished());
			t.fill(4, 2, 5, 4, 6, 5, p.accentPolished());
			t.fill(0, 6, 5, 4, 6, 5, p.accentBricks());
			t.set(2, 7, 5, p.accentChiseled());
			t.set(2, 5, 5, lantern(true));
			JigsawFamily.door(t, 2, 1, 0, "north", f.connector("bridge_in"), f.connector("island_out"),
					"minecraft:empty", p.polished());
			toIsland(f, t, 2, 1, 10, "south");
		});
	}

	// --- Satellite floating islands ----------------------------------------------------------

	private static byte[] bellTowerIsland(JigsawFamily f) {
		StructurePalette p = f.palette();
		return build(11, 18, 11, t -> {
			floatingBase(t, p, 5, 5, 5.2);
			t.fill(4, 5, 0, 6, 5, 2, p::floor);
			t.fill(3, 6, 3, 7, 14, 7, p::wall);
			t.clear(4, 6, 4, 6, 13, 6);
			t.clear(5, 6, 3, 5, 8, 3);
			for (int y = 6; y <= 14; y++) t.set(6, y, 5, ladder("west"));
			t.fill(2, 15, 2, 8, 15, 8, p.accentBricks());
			t.fill(3, 16, 3, 7, 16, 7, p.bricks());
			t.set(5, 17, 5, vanillaBlock("sea_lantern"));
			t.set(5, 13, 5, bell("ceiling", "north"));
			t.setChest(4, 6, 6, "north", p.survivalLoot());
			islandEntry(f, t, 5, 5);
			toBridge(f, t, 5, 5, 10, "south");
		});
	}

	private static byte[] libraryIsland(JigsawFamily f) {
		StructurePalette p = f.palette();
		return build(11, 13, 11, t -> {
			floatingBase(t, p, 5, 5, 5.2);
			t.fill(4, 5, 0, 6, 5, 2, p::floor);
			t.fill(2, 6, 2, 8, 10, 8, p::wall);
			t.clear(3, 6, 3, 7, 9, 7);
			t.clear(5, 6, 2, 5, 8, 2);
			t.fill(2, 11, 2, 8, 11, 8, p.accentBricks());
			t.fill(3, 12, 3, 7, 12, 7, vanillaBlock("glass"));
			t.fill(3, 6, 7, 7, 8, 7, vanillaBlock("bookshelf"));
			t.set(5, 6, 5, facing("lectern", "north"));
			t.setChest(3, 6, 6, "east", p.loreLoot());
			t.set(5, 9, 5, lantern(true));
			islandEntry(f, t, 5, 5);
		});
	}

	private static byte[] gardenIsland(JigsawFamily f) {
		StructurePalette p = f.palette();
		return build(11, 12, 11, t -> {
			floatingBase(t, p, 5, 5, 5.2);
			t.fill(4, 5, 0, 6, 5, 2, p::floor);
			t.fill(4, 5, 8, 6, 5, 10, p::floor);
			t.fill(2, 5, 2, 8, 5, 8, vanillaBlock("moss_block"));
			t.fill(4, 5, 4, 6, 5, 6, water());
			t.set(5, 5, 5, vanillaBlock("sea_lantern"));
			t.set(3, 6, 3, vanillaBlock("flowering_azalea"));
			t.set(7, 6, 3, vanillaBlock("azalea"));
			t.set(3, 6, 7, vanillaBlock("azalea"));
			t.set(7, 6, 7, vanillaBlock("flowering_azalea"));
			t.set(2, 6, 5, lantern(false));
			t.set(8, 6, 5, lantern(false));
			islandEntry(f, t, 5, 5);
			toBridge(f, t, 5, 5, 10, "south");
		});
	}

	private static byte[] airshipPad(JigsawFamily f) {
		StructurePalette p = f.palette();
		return build(11, 12, 13, t -> {
			floatingBase(t, p, 5, 5, 5.0);
			t.fill(3, 5, 0, 7, 5, 12, p.planks());
			for (int z = 5; z <= 12; z++) {
				t.set(3, 6, z, p.fence(true, false, true, false));
				t.set(7, 6, z, p.fence(true, false, true, false));
			}
			t.fill(5, 6, 12, 5, 11, 12, p.log("y"));
			t.set(5, 11, 11, vanillaBlock(p.textileColor() + "_wool"));
			t.set(3, 7, 12, lantern(false));
			t.set(7, 7, 12, lantern(false));
			t.setBarrel(4, 6, 6, p.survivalLoot());
			t.setChest(6, 6, 6, "west", p.explorerMapLoot());
			islandEntry(f, t, 5, 5);
		});
	}

	private static byte[] sanctuaryVault(JigsawFamily f) {
		StructurePalette p = f.palette();
		return build(11, 14, 11, t -> {
			floatingBase(t, p, 5, 5, 5.2);
			t.fill(4, 5, 0, 6, 5, 2, p::floor);
			for (int[] pillar : new int[][] {{3, 3}, {7, 3}, {3, 7}, {7, 7}}) {
				t.fill(pillar[0], 6, pillar[1], pillar[0], 11, pillar[1], p.accentPolished());
				t.set(pillar[0], 12, pillar[1], vanillaBlock("amethyst_block"));
			}
			t.fill(4, 6, 4, 6, 6, 6, p.accentChiseled());
			t.set(5, 7, 5, vanillaBlock("sea_lantern"));
			t.setChest(5, 7, 7, "north", "minecraft:chests/end_city_treasure");
			t.setChest(5, 7, 3, "south", p.relayLoot());
			islandEntry(f, t, 5, 5);
		});
	}

	// --- Caps --------------------------------------------------------------------------------

	private static byte[] capOverlook(JigsawFamily f) {
		StructurePalette p = f.palette();
		return build(5, 5, 4, t -> {
			t.fill(0, 1, 0, 4, 1, 3, p::floor);
			t.fill(0, 0, 0, 4, 0, 3, p.accentBricks());
			for (int x = 0; x <= 4; x++) t.set(x, 2, 3, p.polishedWallPost());
			t.set(2, 2, 2, lantern(false));
			JigsawFamily.door(t, 2, 1, 0, "north", f.connector("bridge_in"), f.connector("island_out"),
					"minecraft:empty", p.polished());
		});
	}

	private static byte[] capBrokenBridge(JigsawFamily f) {
		StructurePalette p = f.palette();
		return build(5, 4, 4, t -> {
			t.fill(1, 1, 0, 3, 1, 2, p::floor);
			t.set(2, 1, 3, p.brickSlab("top"));
			t.set(0, 2, 1, p.polishedWallPost());
			t.set(4, 2, 0, p.polishedWallPost());
			JigsawFamily.door(t, 2, 1, 0, "north", f.connector("island_in"), f.connector("bridge_out"),
					"minecraft:empty", p.polished());
		});
	}
}
