package net.vampirestudios.geogenesis_dimensions.structure.jigsaw;

import net.minecraft.nbt.CompoundTag;
import net.vampirestudios.geogenesis_dimensions.structure.StructureJson;
import net.vampirestudios.geogenesis_dimensions.structure.StructurePalette;
import net.vampirestudios.geogenesis_dimensions.structure.TemplateBuilder;
import net.vampirestudios.geogenesis_dimensions.structure.TerrainAdaptation;

import java.util.List;

import static net.vampirestudios.geogenesis_dimensions.structure.StructureBlocks.*;
import static net.vampirestudios.geogenesis_dimensions.structure.jigsaw.JigsawFamily.build;

/**
 * Catacombs: a surface mausoleum whose ladder shaft drops into a buried crypt network of
 * corridors, stairs, junctions and burial rooms, capped with collapsed or walled dead ends.
 *
 * <p>Pieces are solid masonry blocks with their passages carved out as explicit air, so they
 * read as tunnels wherever they cut through rock. Every passage end is the same symmetric
 * {@code door} connector: 3 wide, in the floor at the centre of a 7-wide corridor face.</p>
 */
final class CatacombsStructure {

	/** How far the mausoleum's solid plinth (and its ladder shaft) reaches below the surface. */
	private static final int PLINTH_DEPTH = 10;

	private CatacombsStructure() {}

	static void register(JigsawStructures.Context context) {
		JigsawFamily f = new JigsawFamily(context, "catacombs");
		f.writeProcessors(JigsawStructures.weatheringRules(context, List.of(
				StructureJson.randomReplaceRule("minecraft:air", 0.012, "minecraft:cobweb"))));

		f.newPool("start").add("mausoleum", 1, mausoleum(f)).write();
		f.newPool("hubs").add("hub", 1, hub(f)).write();
		f.newPool("passages")
				.add("corridor", 26, corridor(f, 9, false))
				.add("corridor_long", 10, corridor(f, 15, true))
				.add("corridor_niches", 18, niches(f))
				.add("corridor_collapsed", 6, collapsed(f))
				.add("turn", 14, turn(f))
				.add("junction", 10, junction(f))
				.add("crossing", 6, crossing(f))
				.add("stairs", 9, stairs(f))
				.add("burial_hall", 6, burialHall(f))
				.add("ossuary", 6, ossuary(f))
				.add("library", 3, library(f))
				.add("chapel", 3, chapel(f))
				.add("flooded_crypt", 3, floodedCrypt(f))
				.add("spawner_vault", 4, spawnerVault(f))
				.add("treasure_tomb", 3, treasureTomb(f))
				.fallback("caps")
				.write();
		f.newPool("caps")
				.add("cap_wall", 3, capWall(f))
				.add("cap_rubble", 2, capRubble(f))
				.add("cap_niche", 2, capNiche(f))
				.write();

		JigsawStructures.writeStructure(f, "start", 7, -PLINTH_DEPTH, "WORLD_SURFACE_WG",
				TerrainAdaptation.NONE, "underground_structures", 72, 48, 46, 18);
	}

	// --- Connectors and carving --------------------------------------------------------------

	private static void door(JigsawFamily f, TemplateBuilder t, int x, int y, int z, String facing) {
		JigsawFamily.door(t, x, y, z, facing, f.connector("door"), f.connector("door"), f.pool("passages"),
				f.palette().polished());
	}

	/** Fills the whole template with masonry; passages are carved out of it afterwards. */
	private static void solid(TemplateBuilder t, StructurePalette p) {
		t.fill(0, 0, 0, t.width() - 1, t.height() - 1, t.depth() - 1, p::wall);
	}

	/** A floor at {@code floorY} with {@code height} blocks of air above it over the inclusive x/z box. */
	private static void carve(TemplateBuilder t, StructurePalette p, int x0, int z0, int x1, int z1, int floorY, int height) {
		t.fill(x0, floorY, z0, x1, floorY, z1, p::floor);
		t.clear(x0, floorY + 1, z0, x1, floorY + height, z1);
	}

	// --- Start: mausoleum and shaft ----------------------------------------------------------

	private static byte[] mausoleum(JigsawFamily f) {
		StructurePalette p = f.palette();
		int d = PLINTH_DEPTH;
		return build(9, d + 8, 9, t -> {
			t.fill(0, 0, 0, 8, d - 1, 8, p::foundation);
			t.fill(0, d, 0, 8, d, 8, p::floor);
			t.fill(0, d + 1, 0, 8, d + 5, 8, p::wall);
			t.clear(1, d + 1, 1, 7, d + 5, 7);
			for (int[] corner : new int[][] {{0, 0}, {8, 0}, {0, 8}, {8, 8}}) {
				t.fill(corner[0], d + 1, corner[1], corner[0], d + 5, corner[1], p.accentPolished());
			}
			t.fill(0, d + 6, 0, 8, d + 6, 8, p.bricks());
			t.fill(1, d + 7, 1, 7, d + 7, 7, p.brickSlab("bottom"));
			t.set(4, d + 7, 4, p.accentChiseled());

			// Doorway with a carved lintel.
			t.clear(4, d + 1, 0, 4, d + 3, 0);
			t.fill(3, d + 4, 0, 5, d + 4, 0, p.accentChiseled());
			t.set(3, d + 1, 0, p.chiseled());
			t.set(5, d + 1, 0, p.chiseled());

			// Ladder shaft from the floor down to the connector.
			for (int y = 1; y <= d; y++) t.set(4, y, 4, ladder("south"));
			t.set(4, d + 1, 5, p.polishedWallPost());
			t.set(3, d + 1, 4, p.polishedWallPost());
			t.set(5, d + 1, 4, p.polishedWallPost());

			// Sarcophagi, candles and a guardian skull.
			for (int[] tomb : new int[][] {{1, 2}, {7, 5}}) {
				t.fill(tomb[0], d + 1, tomb[1], tomb[0], d + 1, tomb[1] + 1, p.accentPolished());
				t.fill(tomb[0], d + 2, tomb[1], tomb[0], d + 2, tomb[1] + 1, p.polishedSlab("bottom"));
			}
			for (int[] corner : new int[][] {{1, 1}, {7, 1}, {1, 7}, {7, 7}}) {
				t.set(corner[0], d + 1, corner[1], candles(3, true));
			}
			t.set(4, d + 1, 7, skull(0));
			t.set(4, d + 5, 6, soulLantern(true));

			JigsawFamily.vertical(t, 4, 0, 4, false, f.connector("shaft_down"), f.connector("shaft_up"),
					f.pool("hubs"), ladder("south"), true);
		});
	}

	/** The crypt's central chamber under the shaft, opening four ways. */
	private static byte[] hub(JigsawFamily f) {
		StructurePalette p = f.palette();
		return build(11, 7, 11, t -> {
			solid(t, p);
			carve(t, p, 1, 1, 9, 9, 0, 5);
			carve(t, p, 4, 0, 6, 0, 0, 3);
			carve(t, p, 4, 10, 6, 10, 0, 3);
			carve(t, p, 0, 4, 0, 6, 0, 3);
			carve(t, p, 10, 4, 10, 6, 0, 3);
			for (int[] pillar : new int[][] {{3, 3}, {7, 3}, {3, 7}, {7, 7}}) {
				t.fill(pillar[0], 1, pillar[1], pillar[0], 5, pillar[1], p.accentPolished());
				t.set(pillar[0], 3, pillar[1], p.accentChiseled());
			}
			// Ladder down from the shaft, on its own support pillar.
			t.fill(5, 1, 4, 5, 5, 4, p.bricks());
			for (int y = 1; y <= 5; y++) t.set(5, y, 5, ladder("south"));
			for (int[] corner : new int[][] {{1, 1}, {9, 1}, {1, 9}, {9, 9}}) {
				t.set(corner[0], 1, corner[1], candles(2, true));
			}
			t.set(3, 5, 5, soulLantern(true));
			t.set(7, 5, 5, soulLantern(true));
			t.setChest(8, 1, 8, "north", "minecraft:chests/simple_dungeon");
			t.set(2, 1, 8, skull(6));

			JigsawFamily.vertical(t, 5, 6, 5, true, f.connector("shaft_up"), f.connector("shaft_down"),
					"minecraft:empty", ladder("south"), true);
			door(f, t, 5, 0, 0, "north");
			door(f, t, 5, 0, 10, "south");
			door(f, t, 0, 0, 5, "west");
			door(f, t, 10, 0, 5, "east");
		});
	}

	// --- Passages ----------------------------------------------------------------------------

	private static byte[] corridor(JigsawFamily f, int length, boolean ribbed) {
		StructurePalette p = f.palette();
		return build(7, 5, length, t -> {
			solid(t, p);
			carve(t, p, 2, 0, 4, length - 1, 0, 3);
			for (int z = 2; z < length - 1; z += 4) {
				t.fill(1, 1, z, 1, 3, z, p.accentPolished());
				t.fill(5, 1, z, 5, 3, z, p.accentPolished());
				t.fill(2, 4, z, 4, 4, z, ribbed ? p.accentChiseled() : p.accentBricks());
			}
			t.set(3, 3, length / 2, soulLantern(true));
			door(f, t, 3, 0, 0, "north");
			door(f, t, 3, 0, length - 1, "south");
		});
	}

	/** A corridor lined with burial niches holding bones, skulls and candles. */
	private static byte[] niches(JigsawFamily f) {
		StructurePalette p = f.palette();
		return build(7, 5, 9, t -> {
			solid(t, p);
			carve(t, p, 2, 0, 4, 8, 0, 3);
			for (int z = 2; z <= 6; z += 2) {
				for (int x : new int[] {1, 5}) {
					t.clear(x, 1, z, x, 2, z);
					int kind = StructurePalette.pattern(x, 1, z, 4);
					CompoundTag content = switch (kind) {
						case 0 -> skull(x == 1 ? 12 : 4);
						case 1 -> vanillaBlock("bone_block", "axis", "z");
						case 2 -> candles(2, true);
						default -> null;
					};
					if (content != null) t.set(x, 1, z, content);
				}
			}
			door(f, t, 3, 0, 0, "north");
			door(f, t, 3, 0, 8, "south");
		});
	}

	/** A corridor half-blocked by a ceiling collapse; a crawl-free path stays open down the middle. */
	private static byte[] collapsed(JigsawFamily f) {
		StructurePalette p = f.palette();
		return build(7, 5, 9, t -> {
			solid(t, p);
			carve(t, p, 2, 0, 4, 8, 0, 3);
			for (int z = 3; z <= 6; z++) {
				t.set(2, 1, z, p.stone());
				t.set(4, 1, z, p.weathered(4, 1, z));
				if (z % 2 == 0) t.set(2, 2, z, p.stone());
				if (z == 4) t.set(4, 2, z, p.stone());
			}
			t.set(3, 3, 4, p.stone());
			t.set(3, 3, 5, vanillaBlock("cobweb"));
			t.set(2, 3, 2, vanillaBlock("cobweb"));
			door(f, t, 3, 0, 0, "north");
			door(f, t, 3, 0, 8, "south");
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

	private static byte[] junction(JigsawFamily f) {
		StructurePalette p = f.palette();
		return build(7, 5, 7, t -> {
			solid(t, p);
			carve(t, p, 2, 0, 4, 4, 0, 3);
			carve(t, p, 0, 2, 6, 4, 0, 3);
			t.set(3, 1, 5, skull(8));
			door(f, t, 3, 0, 0, "north");
			door(f, t, 6, 0, 3, "east");
			door(f, t, 0, 0, 3, "west");
		});
	}

	private static byte[] crossing(JigsawFamily f) {
		StructurePalette p = f.palette();
		return build(7, 5, 7, t -> {
			solid(t, p);
			carve(t, p, 2, 0, 4, 6, 0, 3);
			carve(t, p, 0, 2, 6, 4, 0, 3);
			t.set(3, 4, 3, p.accentChiseled());
			t.set(3, 3, 3, soulLantern(true));
			door(f, t, 3, 0, 0, "north");
			door(f, t, 3, 0, 6, "south");
			door(f, t, 6, 0, 3, "east");
			door(f, t, 0, 0, 3, "west");
		});
	}

	/** Steps down four blocks; attached by its lower end it climbs instead. */
	private static byte[] stairs(JigsawFamily f) {
		StructurePalette p = f.palette();
		return build(7, 9, 11, t -> {
			solid(t, p);
			for (int z = 0; z <= 10; z++) {
				boolean step = z >= 2 && z <= 5;
				int floorY = z <= 1 ? 4 : (step ? 6 - z : 0);
				for (int x = 2; x <= 4; x++) {
					t.set(x, floorY, z, step ? p.brickStairs("north", "bottom") : p.floor(x, floorY, z));
				}
				t.clear(2, floorY + 1, z, 4, floorY + 3, z);
			}
			t.set(3, 3, 8, soulLantern(true));
			door(f, t, 3, 4, 0, "north");
			door(f, t, 3, 0, 10, "south");
		});
	}

	// --- Rooms -------------------------------------------------------------------------------

	private static byte[] burialHall(JigsawFamily f) {
		StructurePalette p = f.palette();
		return build(11, 7, 15, t -> {
			solid(t, p);
			carve(t, p, 1, 1, 9, 13, 0, 5);
			carve(t, p, 4, 0, 6, 0, 0, 3);
			carve(t, p, 4, 14, 6, 14, 0, 3);
			carve(t, p, 0, 6, 0, 8, 0, 3);
			carve(t, p, 10, 6, 10, 8, 0, 3);
			for (int z : new int[] {4, 10}) {
				for (int x : new int[] {3, 7}) {
					t.fill(x, 1, z, x, 5, z, p.accentPolished());
					t.set(x, 5, z, p.accentChiseled());
				}
			}
			for (int[] tomb : new int[][] {{1, 2}, {9, 2}, {1, 11}, {9, 11}, {5, 6}}) {
				int x = tomb[0];
				int z = tomb[1];
				int z1 = x == 5 ? z + 2 : z + 1;
				t.fill(x, 1, z, x, 1, z1, p.accentPolished());
				t.fill(x, 2, z, x, 2, z1, p.polishedSlab("bottom"));
			}
			t.set(5, 1, 5, candles(4, true));
			t.set(5, 1, 9, candles(4, true));
			t.set(5, 5, 3, soulLantern(true));
			t.set(5, 5, 11, soulLantern(true));
			t.setChest(9, 1, 13, "west", "minecraft:chests/stronghold_crossing");
			t.set(2, 1, 13, skull(2));
			door(f, t, 5, 0, 0, "north");
			door(f, t, 5, 0, 14, "south");
			door(f, t, 0, 0, 7, "west");
			door(f, t, 10, 0, 7, "east");
		});
	}

	private static byte[] ossuary(JigsawFamily f) {
		StructurePalette p = f.palette();
		return build(9, 6, 9, t -> {
			solid(t, p);
			carve(t, p, 1, 1, 7, 7, 0, 4);
			for (int x = 1; x <= 7; x++) {
				for (int z = 1; z <= 7; z++) {
					boolean edge = x == 1 || x == 7 || z == 1 || z == 7;
					if (!edge) continue;
					t.fill(x, 1, z, x, 3, z, vanillaBlock("bone_block", "axis", "y"));
					if (StructurePalette.pattern(x, 4, z, 3) == 0) t.set(x, 4, z, skull(x * 3 + z));
				}
			}
			carve(t, p, 3, 0, 5, 1, 0, 3);
			carve(t, p, 3, 7, 5, 8, 0, 3);
			t.setChest(4, 1, 4, "north", "minecraft:chests/simple_dungeon");
			t.set(3, 1, 4, candles(3, true));
			t.set(5, 1, 4, candles(3, true));
			door(f, t, 4, 0, 0, "north");
			door(f, t, 4, 0, 8, "south");
		});
	}

	private static byte[] library(JigsawFamily f) {
		StructurePalette p = f.palette();
		return build(11, 6, 11, t -> {
			solid(t, p);
			carve(t, p, 1, 1, 9, 9, 0, 4);
			carve(t, p, 4, 0, 6, 0, 0, 3);
			carve(t, p, 10, 4, 10, 6, 0, 3);
			t.fill(1, 1, 1, 1, 3, 9, vanillaBlock("bookshelf"));
			t.fill(1, 1, 9, 9, 3, 9, vanillaBlock("bookshelf"));
			t.fill(4, 1, 4, 6, 2, 4, vanillaBlock("bookshelf"));
			t.fill(4, 1, 6, 6, 2, 6, vanillaBlock("bookshelf"));
			t.set(5, 3, 4, candles(2, true));
			t.set(8, 1, 7, facing("lectern", "west"));
			t.setChest(2, 1, 2, "east", p.loreLoot());
			t.set(5, 4, 5, lantern(true));
			t.set(8, 1, 2, vanillaBlock("cobweb"));
			door(f, t, 5, 0, 0, "north");
			door(f, t, 10, 0, 5, "east");
		});
	}

	/** A dead-end chapel: pews facing an altar, with an offering chest behind it. */
	private static byte[] chapel(JigsawFamily f) {
		StructurePalette p = f.palette();
		return build(11, 8, 13, t -> {
			solid(t, p);
			carve(t, p, 1, 1, 9, 11, 0, 6);
			carve(t, p, 4, 0, 6, 0, 0, 3);
			for (int z : new int[] {2, 6, 10}) {
				t.fill(1, 1, z, 1, 6, z, p.accentPolished());
				t.fill(9, 1, z, 9, 6, z, p.accentPolished());
			}
			for (int z = 3; z <= 7; z += 2) {
				t.fill(2, 1, z, 3, 1, z, p.woodStairs("north", "bottom"));
				t.fill(7, 1, z, 8, 1, z, p.woodStairs("north", "bottom"));
			}
			t.fill(3, 1, 9, 7, 1, 9, p.polished());
			t.fill(4, 1, 10, 6, 1, 10, p.accentChiseled());
			t.set(4, 2, 10, candles(4, true));
			t.set(6, 2, 10, candles(4, true));
			t.set(5, 2, 10, skull(0));
			t.setChest(5, 1, 11, "north", "minecraft:chests/stronghold_crossing");
			t.set(5, 6, 4, soulLantern(true));
			t.set(5, 6, 8, soulLantern(true));
			door(f, t, 5, 0, 0, "north");
		});
	}

	/** Flooded side pools around a raised walkway; the floor sits one above the connectors' row. */
	private static byte[] floodedCrypt(JigsawFamily f) {
		StructurePalette p = f.palette();
		return build(9, 7, 9, t -> {
			solid(t, p);
			for (int x = 1; x <= 7; x++) {
				for (int z = 1; z <= 7; z++) {
					boolean walkway = x == 4 || z == 4;
					t.set(x, 1, z, walkway ? p.floor(x, 1, z) : vanillaBlock("water", "level", "0"));
					if (!walkway) t.set(x, 0, z, p.stone());
				}
			}
			t.clear(1, 2, 1, 7, 5, 7);
			carve(t, p, 3, 0, 5, 0, 1, 3);
			carve(t, p, 3, 8, 5, 8, 1, 3);
			t.set(2, 1, 2, vanillaBlock("sea_pickle", "pickles", "3", "waterlogged", "true"));
			t.set(6, 1, 6, vanillaBlock("sea_pickle", "pickles", "2", "waterlogged", "true"));
			t.set(6, 2, 2, vanillaBlock("lily_pad"));
			t.setChest(7, 2, 4, "west", "minecraft:chests/underwater_ruin_big");
			door(f, t, 4, 1, 0, "north");
			door(f, t, 4, 1, 8, "south");
		});
	}

	private static byte[] spawnerVault(JigsawFamily f) {
		StructurePalette p = f.palette();
		String mob = f.context().spawnerMob();
		return build(9, 6, 9, t -> {
			solid(t, p);
			carve(t, p, 1, 1, 7, 7, 0, 4);
			carve(t, p, 3, 0, 5, 0, 0, 3);
			t.setSpawner(4, 1, 5, mob);
			t.setChest(2, 1, 6, "east", "minecraft:chests/simple_dungeon");
			t.setChest(6, 1, 6, "west", "minecraft:chests/simple_dungeon");
			for (int[] corner : new int[][] {{1, 1}, {7, 1}, {1, 7}, {7, 7}}) {
				t.set(corner[0], 4, corner[1], vanillaBlock("cobweb"));
			}
			t.set(1, 1, 7, vanillaBlock("cobweb"));
			t.set(4, 1, 7, skull(0));
			door(f, t, 4, 0, 0, "north");
		});
	}

	private static byte[] treasureTomb(JigsawFamily f) {
		StructurePalette p = f.palette();
		return build(7, 6, 9, t -> {
			solid(t, p);
			carve(t, p, 1, 1, 5, 7, 0, 4);
			carve(t, p, 2, 0, 4, 0, 0, 3);
			t.fill(1, 0, 6, 5, 0, 7, p.accentChiseled());
			t.setChest(3, 1, 7, "north", "minecraft:chests/desert_pyramid");
			t.set(1, 1, 7, vanillaBlock("decorated_pot", "facing", "north", "cracked", "false", "waterlogged", "false"));
			t.set(5, 1, 7, vanillaBlock("decorated_pot", "facing", "north", "cracked", "true", "waterlogged", "false"));
			t.set(1, 1, 5, candles(3, true));
			t.set(5, 1, 5, candles(3, true));
			t.set(3, 4, 4, soulLantern(true));
			door(f, t, 3, 0, 0, "north");
		});
	}

	// --- Caps (fallback dead ends) -----------------------------------------------------------

	private static byte[] capWall(JigsawFamily f) {
		StructurePalette p = f.palette();
		return build(7, 5, 1, t -> {
			solid(t, p);
			t.set(3, 2, 0, p.accentChiseled());
			JigsawFamily.door(t, 3, 0, 0, "north", f.connector("door"), f.connector("door"), "minecraft:empty", p.polished());
		});
	}

	private static byte[] capRubble(JigsawFamily f) {
		StructurePalette p = f.palette();
		return build(7, 5, 3, t -> {
			solid(t, p);
			carve(t, p, 2, 0, 4, 2, 0, 3);
			t.fill(2, 1, 2, 4, 3, 2, p::weathered);
			t.set(2, 1, 1, p.stone());
			t.set(4, 1, 1, p.stone());
			t.set(3, 3, 1, vanillaBlock("cobweb"));
			JigsawFamily.door(t, 3, 0, 0, "north", f.connector("door"), f.connector("door"), "minecraft:empty", p.polished());
		});
	}

	private static byte[] capNiche(JigsawFamily f) {
		StructurePalette p = f.palette();
		return build(7, 5, 3, t -> {
			solid(t, p);
			carve(t, p, 2, 0, 4, 1, 0, 3);
			t.clear(3, 1, 2, 3, 2, 2);
			t.set(3, 1, 2, skull(0));
			t.set(2, 1, 1, candles(1, true));
			t.set(4, 1, 1, candles(2, true));
			JigsawFamily.door(t, 3, 0, 0, "north", f.connector("door"), f.connector("door"), "minecraft:empty", p.polished());
		});
	}
}
