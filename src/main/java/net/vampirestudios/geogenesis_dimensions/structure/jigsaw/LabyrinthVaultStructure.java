package net.vampirestudios.geogenesis_dimensions.structure.jigsaw;

import net.vampirestudios.geogenesis_dimensions.structure.StructureJson;
import net.vampirestudios.geogenesis_dimensions.structure.StructurePalette;
import net.vampirestudios.geogenesis_dimensions.structure.TemplateBuilder;
import net.vampirestudios.geogenesis_dimensions.structure.TerrainAdaptation;

import java.util.List;

import static net.vampirestudios.geogenesis_dimensions.structure.StructureBlocks.*;
import static net.vampirestudios.geogenesis_dimensions.structure.jigsaw.JigsawFamily.build;

/**
 * Labyrinth / Trap Vault: a surface obelisk entrance dropping into a subterranean gauntlet of
 * pressure-plate dart halls, lava-pit crossings, spawner combat arenas, puzzle alcoves, and
 * heavily guarded reward vaults built from the dimension's own masonry.
 */
final class LabyrinthVaultStructure {

	private static final int PLINTH_DEPTH = 14;

	private LabyrinthVaultStructure() {}

	static void register(JigsawStructures.Context context) {
		JigsawFamily f = new JigsawFamily(context, "labyrinth_vault");
		f.writeProcessors(JigsawStructures.weatheringRules(context, List.of(
				StructureJson.randomReplaceRule("minecraft:air", 0.008, "minecraft:cobweb"))));

		f.newPool("start").add("obelisk_entry", 1, obeliskEntry(f)).write();
		f.newPool("hubs").add("rotunda", 1, rotunda(f)).write();
		f.newPool("chambers")
				.add("maze_hall", 22, mazeHall(f))
				.add("trap_gauntlet", 16, trapGauntlet(f))
				.add("lava_bridge", 12, lavaBridge(f))
				.add("turn", 14, turn(f))
				.add("fork", 10, fork(f))
				.add("spawner_arena", 8, spawnerArena(f))
				.add("archive_room", 5, archiveRoom(f))
				.add("grand_vault", 4, grandVault(f))
				.fallback("caps")
				.write();
		f.newPool("caps")
				.add("cap_sealed", 3, capSealed(f))
				.add("cap_alcove", 2, capAlcove(f))
				.write();

		JigsawStructures.writeStructure(f, "start", 7, -PLINTH_DEPTH, "WORLD_SURFACE_WG",
				TerrainAdaptation.NONE, "underground_structures", 72, 52, 54, 22,
				List.of(StructureJson.SpawnOverride.pieceMonsters(
						new StructureJson.MobSpawn("minecraft:skeleton", 6, 1, 2),
						new StructureJson.MobSpawn("minecraft:husk", 4, 1, 2)
				)));
	}

	private static void door(JigsawFamily f, TemplateBuilder t, int x, int y, int z, String facing) {
		JigsawFamily.door(t, x, y, z, facing, f.connector("door"), f.connector("door"), f.pool("chambers"),
				f.palette().accentPolished());
	}

	private static void solid(TemplateBuilder t, StructurePalette p) {
		t.fill(0, 0, 0, t.width() - 1, t.height() - 1, t.depth() - 1, p::wall);
	}

	private static void carve(TemplateBuilder t, StructurePalette p, int x0, int z0, int x1, int z1, int floorY, int height) {
		t.fill(x0, floorY, z0, x1, floorY, z1, p::floor);
		t.clear(x0, floorY + 1, z0, x1, floorY + height, z1);
	}

	// --- Start: surface obelisk & drop shaft -------------------------------------------------

	private static byte[] obeliskEntry(JigsawFamily f) {
		StructurePalette p = f.palette();
		int d = PLINTH_DEPTH;
		return build(9, d + 10, 9, t -> {
			t.fill(0, 0, 0, 8, d - 1, 8, p::foundation);
			t.fill(0, d, 0, 8, d, 8, p::floor);
			// Towering open-framed obelisk gatehouse above the entrance hatch.
			for (int[] corner : new int[][] {{1, 1}, {7, 1}, {1, 7}, {7, 7}}) {
				t.fill(corner[0], d + 1, corner[1], corner[0], d + 8, corner[1], p.accentPolished());
				t.set(corner[0], d + 9, corner[1], soulLantern(false));
			}
			t.fill(1, d + 7, 1, 7, d + 8, 7, p.accentBricks());
			t.clear(2, d + 7, 2, 6, d + 8, 6);
			t.set(4, d + 9, 4, vanillaBlock("amethyst_block"));

			// Vertical ladder descent down to the labyrinth rotunda.
			t.clear(3, 1, 3, 5, d + 1, 5);
			for (int y = 1; y <= d; y++) t.set(4, y, 3, ladder("south"));
			t.set(4, d + 1, 6, p.accentChiseled());
			t.setChest(2, d + 1, 6, "east", p.survivalLoot());

			JigsawFamily.vertical(t, 4, 0, 4, false, f.connector("shaft_down"), f.connector("shaft_up"),
					f.pool("hubs"), ladder("south"), true);
		});
	}

	private static byte[] rotunda(JigsawFamily f) {
		StructurePalette p = f.palette();
		return build(11, 7, 11, t -> {
			solid(t, p);
			carve(t, p, 1, 1, 9, 9, 0, 5);
			carve(t, p, 4, 0, 6, 0, 0, 3);
			carve(t, p, 4, 10, 6, 10, 0, 3);
			carve(t, p, 0, 4, 0, 6, 0, 3);
			carve(t, p, 10, 4, 10, 6, 0, 3);
			t.fill(5, 1, 4, 5, 5, 4, p.accentPolished());
			for (int y = 1; y <= 5; y++) t.set(5, y, 5, ladder("south"));
			t.set(3, 5, 5, soulLantern(true));
			t.set(7, 5, 5, soulLantern(true));
			t.set(5, 1, 7, p.accentChiseled());
			t.set(5, 2, 7, vanillaBlock("sea_lantern"));

			JigsawFamily.vertical(t, 5, 6, 5, true, f.connector("shaft_up"), f.connector("shaft_down"),
					"minecraft:empty", ladder("south"), true);
			door(f, t, 5, 0, 0, "north");
			door(f, t, 5, 0, 10, "south");
			door(f, t, 0, 0, 5, "west");
			door(f, t, 10, 0, 5, "east");
		});
	}

	// --- Labyrinth passages & traps ----------------------------------------------------------

	private static byte[] mazeHall(JigsawFamily f) {
		StructurePalette p = f.palette();
		return build(7, 5, 9, t -> {
			solid(t, p);
			carve(t, p, 2, 0, 4, 8, 0, 3);
			t.set(1, 2, 4, p.accentChiseled());
			t.set(5, 2, 4, p.accentChiseled());
			t.set(3, 3, 4, soulLantern(true));
			door(f, t, 3, 0, 0, "north");
			door(f, t, 3, 0, 8, "south");
		});
	}

	/** Pressure-plate corridor flanked by recessed wall dispensers and iron-bar alcoves. */
	private static byte[] trapGauntlet(JigsawFamily f) {
		StructurePalette p = f.palette();
		return build(7, 5, 11, t -> {
			solid(t, p);
			carve(t, p, 2, 0, 4, 10, 0, 3);
			for (int z : new int[] {3, 5, 7}) {
				t.set(1, 2, z, vanillaBlock("dispenser", "facing", "east", "triggered", "false"));
				t.set(5, 2, z, vanillaBlock("dispenser", "facing", "west", "triggered", "false"));
				t.set(2, 1, z, vanillaBlock("stone_pressure_plate", "powered", "false"));
				t.set(4, 1, z, vanillaBlock("stone_pressure_plate", "powered", "false"));
			}
			t.set(3, 3, 5, soulLantern(true));
			door(f, t, 3, 0, 0, "north");
			door(f, t, 3, 0, 10, "south");
		});
	}

	/** Narrow raised stone catwalk spanning a recessed lava pit trench. */
	private static byte[] lavaBridge(JigsawFamily f) {
		StructurePalette p = f.palette();
		return build(9, 7, 11, t -> {
			solid(t, p);
			carve(t, p, 1, 1, 7, 9, 0, 5);
			t.fill(1, 1, 2, 7, 1, 8, lava());
			// Narrow 1-wide raised stepping bridge at y=2 along x=4!
			for (int z = 0; z <= 10; z++) {
				t.set(4, 2, z, z % 2 == 0 ? p.accentPolished() : p.polished());
			}
			t.fill(3, 2, 0, 5, 2, 1, p::floor);
			t.fill(3, 2, 9, 5, 2, 10, p::floor);
			t.clear(3, 3, 0, 5, 5, 0);
			t.clear(3, 3, 10, 5, 5, 10);
			t.set(2, 4, 5, ironBars());
			t.set(6, 4, 5, ironBars());
			door(f, t, 4, 2, 0, "north");
			door(f, t, 4, 2, 10, "south");
		});
	}

	private static byte[] turn(JigsawFamily f) {
		StructurePalette p = f.palette();
		return build(7, 5, 7, t -> {
			solid(t, p);
			carve(t, p, 2, 0, 4, 4, 0, 3);
			carve(t, p, 2, 2, 6, 4, 0, 3);
			t.set(3, 3, 3, soulLantern(true));
			door(f, t, 3, 0, 0, "north");
			door(f, t, 6, 0, 3, "east");
		});
	}

	private static byte[] fork(JigsawFamily f) {
		StructurePalette p = f.palette();
		return build(7, 5, 7, t -> {
			solid(t, p);
			carve(t, p, 2, 0, 4, 4, 0, 3);
			carve(t, p, 0, 2, 6, 4, 0, 3);
			t.set(3, 2, 5, p.accentChiseled());
			t.set(3, 3, 3, soulLantern(true));
			door(f, t, 3, 0, 0, "north");
			door(f, t, 6, 0, 3, "east");
			door(f, t, 0, 0, 3, "west");
		});
	}

	private static byte[] spawnerArena(JigsawFamily f) {
		StructurePalette p = f.palette();
		return build(13, 8, 13, t -> {
			solid(t, p);
			carve(t, p, 1, 1, 11, 11, 0, 6);
			carve(t, p, 5, 0, 7, 0, 0, 3);
			carve(t, p, 5, 12, 7, 12, 0, 3);
			for (int[] col : new int[][] {{3, 3}, {9, 3}, {3, 9}, {9, 9}}) {
				t.fill(col[0], 1, col[1], col[0], 6, col[1], p.accentPolished());
			}
			t.fill(5, 1, 5, 7, 1, 7, p.accentBricks());
			t.setSpawner(6, 2, 6, f.context().spawnerMob());
			t.setChest(2, 1, 6, "east", p.survivalLoot());
			t.setChest(10, 1, 6, "west", "minecraft:chests/stronghold_crossing");
			t.set(6, 6, 6, soulLantern(true));
			door(f, t, 6, 0, 0, "north");
			door(f, t, 6, 0, 12, "south");
		});
	}

	private static byte[] archiveRoom(JigsawFamily f) {
		StructurePalette p = f.palette();
		return build(9, 6, 9, t -> {
			solid(t, p);
			carve(t, p, 1, 1, 7, 7, 0, 4);
			carve(t, p, 3, 0, 5, 0, 0, 3);
			t.fill(1, 1, 7, 7, 3, 7, vanillaBlock("bookshelf"));
			t.set(4, 1, 5, facing("lectern", "north"));
			t.setChest(2, 1, 6, "north", p.loreLoot());
			t.setChest(6, 1, 6, "north", p.explorerMapLoot());
			t.set(4, 4, 4, lantern(true));
			door(f, t, 4, 0, 0, "north");
		});
	}

	private static byte[] grandVault(JigsawFamily f) {
		StructurePalette p = f.palette();
		return build(11, 7, 13, t -> {
			solid(t, p);
			carve(t, p, 1, 1, 9, 11, 0, 5);
			carve(t, p, 4, 0, 6, 0, 0, 3);
			// Iron-bar vault portcullis with narrow entry gap.
			for (int x : new int[] {1, 2, 3, 7, 8, 9}) {
				t.fill(x, 1, 4, x, 4, 4, ironBars());
			}
			// Tiered gold/amethyst vault dais with high-tier chests!
			t.fill(3, 1, 8, 7, 1, 10, p.accentPolished());
			t.set(5, 2, 9, vanillaBlock("gold_block"));
			t.set(5, 3, 9, vanillaBlock("amethyst_block"));
			t.setChest(3, 2, 9, "north", "minecraft:chests/end_city_treasure");
			t.setChest(7, 2, 9, "north", p.loreLoot());
			t.setChest(5, 2, 10, "north", p.relayLoot());
			t.set(3, 5, 7, vanillaBlock("sea_lantern"));
			t.set(7, 5, 7, vanillaBlock("sea_lantern"));
			door(f, t, 5, 0, 0, "north");
		});
	}

	// --- Caps --------------------------------------------------------------------------------

	private static byte[] capSealed(JigsawFamily f) {
		StructurePalette p = f.palette();
		return build(7, 5, 2, t -> {
			solid(t, p);
			t.set(3, 2, 0, p.accentChiseled());
			JigsawFamily.door(t, 3, 0, 0, "north", f.connector("door"), f.connector("door"), "minecraft:empty",
					p.accentPolished());
		});
	}

	private static byte[] capAlcove(JigsawFamily f) {
		StructurePalette p = f.palette();
		return build(7, 5, 3, t -> {
			solid(t, p);
			carve(t, p, 2, 0, 4, 1, 0, 3);
			t.set(3, 1, 1, vanillaBlock("decorated_pot", "facing", "north", "cracked", "false", "waterlogged", "false"));
			t.set(2, 1, 1, candles(2, true));
			t.set(4, 1, 1, candles(2, true));
			JigsawFamily.door(t, 3, 0, 0, "north", f.connector("door"), f.connector("door"), "minecraft:empty",
					p.accentPolished());
		});
	}
}
