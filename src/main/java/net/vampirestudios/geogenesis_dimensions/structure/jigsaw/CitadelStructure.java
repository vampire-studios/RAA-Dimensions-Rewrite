package net.vampirestudios.geogenesis_dimensions.structure.jigsaw;

import net.vampirestudios.geogenesis_dimensions.structure.StructurePalette;
import net.vampirestudios.geogenesis_dimensions.structure.TemplateBuilder;
import net.vampirestudios.geogenesis_dimensions.structure.TerrainAdaptation;

import java.util.List;

import static net.vampirestudios.geogenesis_dimensions.structure.StructureBlocks.*;
import static net.vampirestudios.geogenesis_dimensions.structure.jigsaw.JigsawFamily.build;

/**
 * Citadels: a walled courtyard around a central keep, with four gates that each lead to a wing
 * (barracks, storehouse, chapel, garden court or a walled causeway), and wings that lead on to
 * outworks - corner towers and watch posts. Three tiers deep, rare, and built to be seen.
 *
 * <p>Gates are 3 wide; the connector sits in the floor at the gate's centre. Courtyard gates
 * name {@code gate} and target {@code wing}; wing exits name {@code outer} and target
 * {@code outwork}. Unfilled gates are walled up by the fallback plugs.</p>
 */
final class CitadelStructure {

	private CitadelStructure() {}

	static void register(JigsawStructures.Context context) {
		JigsawFamily f = new JigsawFamily(context, "citadel");
		f.writeProcessors(JigsawStructures.weatheringRules(context, List.of()));

		f.newPool("keep").add("courtyard", 1, courtyard(f)).write();
		f.newPool("wings")
				.add("barracks", 4, barracks(f))
				.add("storehouse", 3, storehouse(f))
				.add("chapel", 2, chapel(f))
				.add("garden_court", 3, gardenCourt(f))
				.add("causeway", 3, causeway(f))
				.fallback("wing_plugs")
				.write();
		f.newPool("wing_plugs").add("gate_plug", 1, plug(f, "wing", "gate")).write();
		f.newPool("outworks")
				.add("corner_tower", 3, cornerTower(f))
				.add("watch_post", 3, watchPost(f))
				.fallback("outwork_plugs")
				.write();
		f.newPool("outwork_plugs").add("outer_plug", 1, plug(f, "outwork", "outer")).write();

		JigsawStructures.writeStructure(f, "keep", 3, 0, "WORLD_SURFACE_WG",
				TerrainAdaptation.BEARD_BOX, "surface_structures", 56, 0, 64, 28,
				List.of(net.vampirestudios.geogenesis_dimensions.structure.StructureJson.SpawnOverride.pieceMonsters(
						new net.vampirestudios.geogenesis_dimensions.structure.StructureJson.MobSpawn("minecraft:pillager", 6, 1, 2),
						new net.vampirestudios.geogenesis_dimensions.structure.StructureJson.MobSpawn("minecraft:vindicator", 2, 1, 1)
				)));
	}

	// --- Connectors --------------------------------------------------------------------------

	private static void gate(JigsawFamily f, TemplateBuilder t, int x, int z, String facing) {
		JigsawFamily.door(t, x, 0, z, facing, f.connector("gate"), f.connector("wing"), f.pool("wings"), f.palette().polished());
	}

	/** A piece's entry connector, on its north face. */
	private static void entry(JigsawFamily f, TemplateBuilder t, int x, String name) {
		JigsawFamily.door(t, x, 0, 0, "north", f.connector(name), "minecraft:empty", "minecraft:empty", f.palette().polished());
	}

	/** A wing's exit to the outworks, on its south face. */
	private static void exit(JigsawFamily f, TemplateBuilder t, int x, int z) {
		JigsawFamily.door(t, x, 0, z, "south", f.connector("outer"), f.connector("outwork"), f.pool("outworks"),
				f.palette().polished());
	}

	// --- Shared shapes -----------------------------------------------------------------------

	/**
	 * A walled, flat-roofed stone building over the whole template footprint: floor at y=0,
	 * walls 1..{@code height}, roof slab at height+1 and crenellations above. The 3-wide
	 * entrance is centred in the north wall, and {@code southDoor} adds one in the south wall.
	 */
	private static void hall(StructurePalette p, TemplateBuilder t, int height, boolean southDoor) {
		int w = t.width();
		int d = t.depth();
		int cx = w / 2;
		t.fill(0, 0, 0, w - 1, 0, d - 1, p::floor);
		t.fill(0, 1, 0, w - 1, height, d - 1, p::wall);
		t.clear(1, 1, 1, w - 2, height, d - 2);
		for (int[] corner : new int[][] {{0, 0}, {w - 1, 0}, {0, d - 1}, {w - 1, d - 1}}) {
			t.fill(corner[0], 1, corner[1], corner[0], height, corner[1], p.accentPolished());
		}
		t.fill(0, height + 1, 0, w - 1, height + 1, d - 1, p.bricks());
		for (int x = 0; x < w; x++) {
			for (int z = 0; z < d; z++) {
				boolean edge = x == 0 || x == w - 1 || z == 0 || z == d - 1;
				if (edge && (x + z) % 2 == 0) t.set(x, height + 2, z, p.wall(x, height + 2, z));
			}
		}
		t.clear(cx - 1, 1, 0, cx + 1, 3, 0);
		t.set(cx, 4, 0, p.accentChiseled());
		if (southDoor) {
			t.clear(cx - 1, 1, d - 1, cx + 1, 3, d - 1);
			t.set(cx, 4, d - 1, p.accentChiseled());
		}
		for (int y = 1; y <= height + 1; y++) t.set(w - 2, y, d - 2, ladder("west"));
		for (int z = 3; z < d - 2; z += 3) {
			t.set(0, 3, z, vanillaBlock("iron_bars"));
			t.set(w - 1, 3, z, vanillaBlock("iron_bars"));
		}
	}

	// --- Start: courtyard and keep -----------------------------------------------------------

	private static byte[] courtyard(JigsawFamily f) {
		StructurePalette p = f.palette();
		return build(15, 14, 15, t -> {
			t.fill(0, 0, 0, 14, 0, 14, p::floor);
			// Curtain wall with crenellations and four gates.
			for (int x = 0; x < 15; x++) {
				for (int z = 0; z < 15; z++) {
					boolean edge = x == 0 || x == 14 || z == 0 || z == 14;
					if (!edge) continue;
					t.fill(x, 1, z, x, 6, z, p::wall);
					if ((x + z) % 2 == 0) t.set(x, 7, z, p.wall(x, 7, z));
				}
			}
			for (int[] corner : new int[][] {{0, 0}, {14, 0}, {0, 14}, {14, 14}}) {
				t.fill(corner[0], 1, corner[1], corner[0], 8, corner[1], p.accentPolished());
			}
			t.clear(6, 1, 0, 8, 4, 0);
			t.clear(6, 1, 14, 8, 4, 14);
			t.clear(0, 1, 6, 0, 4, 8);
			t.clear(14, 1, 6, 14, 4, 8);
			for (int[] lintel : new int[][] {{7, 0}, {7, 14}, {0, 7}, {14, 7}}) {
				t.set(lintel[0], 5, lintel[1], p.accentChiseled());
			}

			// Central keep tower.
			t.fill(5, 1, 5, 9, 11, 9, p::wall);
			t.clear(6, 1, 6, 8, 10, 8);
			t.fill(6, 6, 6, 8, 6, 8, p.planks());
			t.fill(6, 11, 6, 8, 11, 8, p.polished());
			for (int y = 1; y <= 11; y++) t.set(8, y, 6, ladder("west"));
			t.clear(7, 1, 9, 7, 2, 9);
			t.setDoor(7, 1, 9, half -> p.door("north", half, "left"));
			for (int x = 5; x <= 9; x++) {
				for (int z = 5; z <= 9; z++) {
					boolean edge = x == 5 || x == 9 || z == 5 || z == 9;
					if (edge && (x + z) % 2 == 0) t.set(x, 12, z, p.wall(x, 12, z));
				}
			}
			t.set(5, 8, 7, vanillaBlock("iron_bars"));
			t.set(9, 8, 7, vanillaBlock("iron_bars"));
			t.set(7, 8, 5, vanillaBlock("iron_bars"));
			t.setChest(6, 1, 6, "south", "minecraft:chests/stronghold_crossing");
			t.setBed(6, 7, 7, "south", p.textileColor());
			t.setChest(7, 7, 6, "south", "minecraft:chests/pillager_outpost");
			t.set(7, 12, 7, vanillaBlock("campfire", "lit", "true", "facing", "north", "signal_fire", "false", "waterlogged", "false"));

			// Courtyard: well, banners of colour, training dummies.
			t.fill(2, 1, 2, 3, 1, 3, p.bricks());
			t.set(2, 1, 11, vanillaBlock("hay_block", "axis", "y"));
			t.set(2, 2, 11, vanillaBlock("carved_pumpkin", "facing", "east"));
			t.set(12, 1, 2, vanillaBlock("water_cauldron", "level", "3"));
			t.setBarrel(12, 1, 12, "minecraft:chests/village/village_weaponsmith");
			t.set(11, 1, 12, vanillaBlock(p.textileColor() + "_wool"));
			t.set(3, 1, 7, lantern(false));
			t.set(11, 1, 7, lantern(false));
			t.clearRemaining(1, 1, 1, 13, 9, 13);

			gate(f, t, 7, 0, "north");
			gate(f, t, 7, 14, "south");
			gate(f, t, 0, 7, "west");
			gate(f, t, 14, 7, "east");
		});
	}

	// --- Wings -------------------------------------------------------------------------------

	private static byte[] barracks(JigsawFamily f) {
		StructurePalette p = f.palette();
		return build(11, 8, 13, t -> {
			hall(p, t, 5, true);
			for (int z = 3; z <= 9; z += 3) {
				t.setBed(1, 1, z, "east", p.textileColor());
				t.setBed(8, 1, z, "west", p.accentTextileColor());
			}
			t.setChest(1, 1, 10, "east", "minecraft:chests/pillager_outpost");
			t.setBarrel(9, 1, 2, "minecraft:chests/village/village_armorer");
			t.set(5, 5, 6, lantern(true));
			t.set(5, 5, 6, p.polished());
			entry(f, t, 5, "wing");
			exit(f, t, 5, 12);
		});
	}

	private static byte[] storehouse(JigsawFamily f) {
		StructurePalette p = f.palette();
		return build(9, 7, 11, t -> {
			hall(p, t, 4, true);
			for (int z = 2; z <= 8; z++) {
				if (z == 5) continue;
				t.setBarrel(1, 1, z, z % 2 == 0 ? "minecraft:chests/village/village_plains_house" : "minecraft:chests/abandoned_mineshaft");
				if (z % 3 == 0) t.setBarrel(1, 2, z, "minecraft:chests/village/village_butcher");
			}
			t.set(6, 1, 3, vanillaBlock("hay_block", "axis", "x"));
			t.set(6, 1, 4, vanillaBlock("hay_block", "axis", "x"));
			t.set(6, 2, 3, vanillaBlock("hay_block", "axis", "z"));
			t.setChest(6, 1, 7, "west", "minecraft:chests/abandoned_mineshaft");
			entry(f, t, 4, "wing");
			exit(f, t, 4, 10);
		});
	}

	/** A dead-end chapel wing. */
	private static byte[] chapel(JigsawFamily f) {
		StructurePalette p = f.palette();
		return build(9, 9, 13, t -> {
			hall(p, t, 6, false);
			for (int z = 3; z <= 8; z += 2) {
				t.fill(1, 1, z, 3, 1, z, p.woodStairs("north", "bottom"));
				t.fill(5, 1, z, 6, 1, z, p.woodStairs("north", "bottom"));
			}
			t.fill(2, 1, 10, 6, 1, 10, p.accentChiseled());
			t.set(3, 2, 10, candles(4, true));
			t.set(5, 2, 10, candles(4, true));
			t.setChest(4, 1, 11, "north", "minecraft:chests/village/village_temple");
			for (int z : new int[] {4, 8}) {
				t.fill(0, 2, z, 0, 4, z, vanillaBlock(p.textileColor() + "_stained_glass"));
				t.fill(8, 2, z, 8, 4, z, vanillaBlock(p.textileColor() + "_stained_glass"));
			}
			t.set(4, 6, 6, lantern(true));
			entry(f, t, 4, "wing");
		});
	}

	/** A walled garden court with flower beds and a fountain. */
	private static byte[] gardenCourt(JigsawFamily f) {
		StructurePalette p = f.palette();
		return build(11, 5, 11, t -> {
			t.fill(0, 0, 0, 10, 0, 10, p::floor);
			for (int x = 0; x < 11; x++) {
				for (int z = 0; z < 11; z++) {
					boolean edge = x == 0 || x == 10 || z == 0 || z == 10;
					if (edge) t.fill(x, 1, z, x, 2, z, p::wall);
				}
			}
			t.clear(4, 1, 0, 6, 2, 0);
			t.clear(4, 1, 10, 6, 2, 10);
			for (int[] bed : new int[][] {{2, 2}, {7, 2}, {2, 7}, {7, 7}}) {
				for (int x = bed[0]; x <= bed[0] + 1; x++) {
					for (int z = bed[1]; z <= bed[1] + 1; z++) {
						t.set(x, 0, z, vanillaBlock("grass_block", "snowy", "false"));
						t.set(x, 1, z, vanillaBlock(StructurePalette.pattern(x, 1, z, 2) == 0 ? "poppy" : "cornflower"));
					}
				}
			}
			t.fill(4, 0, 4, 6, 0, 6, p.bricks());
			t.set(5, 0, 5, vanillaBlock("water", "level", "0"));
			t.set(5, 1, 4, p.polishedSlab("bottom"));
			t.set(5, 1, 6, p.polishedSlab("bottom"));
			t.set(4, 1, 5, p.polishedSlab("bottom"));
			t.set(6, 1, 5, p.polishedSlab("bottom"));
			t.set(1, 1, 5, p.woodStairs("east", "bottom"));
			t.set(9, 1, 5, p.woodStairs("west", "bottom"));
			t.clearRemaining(1, 1, 1, 9, 4, 9);
			entry(f, t, 5, "wing");
			exit(f, t, 5, 10);
		});
	}

	/** A long walled causeway, for crossing ravines and valleys to the outworks. */
	private static byte[] causeway(JigsawFamily f) {
		StructurePalette p = f.palette();
		return build(5, 6, 17, t -> {
			t.fill(0, 0, 0, 4, 0, 16, p::floor);
			for (int z = 0; z < 17; z++) {
				t.set(0, 1, z, p.wall(0, 1, z));
				t.set(4, 1, z, p.wall(4, 1, z));
				if (z % 2 == 0) {
					t.set(0, 2, z, p.brickWallPost());
					t.set(4, 2, z, p.brickWallPost());
				}
			}
			for (int z = 4; z < 17; z += 8) {
				t.fill(0, 2, z, 0, 4, z, p.accentPolished());
				t.fill(4, 2, z, 4, 4, z, p.accentPolished());
				t.set(0, 5, z, lantern(false));
				t.set(4, 5, z, lantern(false));
			}
			t.clearRemaining(1, 1, 0, 3, 4, 16);
			entry(f, t, 2, "wing");
			exit(f, t, 2, 16);
		});
	}

	// --- Outworks ----------------------------------------------------------------------------

	/** A tall round corner tower entered from the north, ladder to a crenellated top. */
	private static byte[] cornerTower(JigsawFamily f) {
		StructurePalette p = f.palette();
		int top = 13;
		return build(9, top + 3, 9, t -> {
			for (int x = 0; x < 9; x++) {
				for (int z = 0; z < 9; z++) {
					int dx = x - 4;
					int dz = z - 4;
					double distance = Math.sqrt(dx * dx + dz * dz);
					if (distance >= 4.6) continue;
					t.set(x, 0, z, p.foundation(x, 0, z));
					if (distance >= 3.4) {
						t.fill(x, 1, z, x, top, z, p::wall);
						if ((x + z) % 2 == 0) t.set(x, top + 1, z, p.wall(x, top + 1, z));
					} else {
						t.set(x, 0, z, p.floor(x, 0, z));
						t.clear(x, 1, z, x, top + 2, z);
						t.set(x, top, z, p.polished());
						if (distance < 2.5) t.set(x, 7, z, p.planks());
					}
				}
			}
			t.clear(3, 1, 0, 5, 3, 0);
			t.clear(3, 1, 1, 5, 3, 1);
			for (int y = 1; y <= top; y++) t.set(4, y, 7, ladder("north"));
			t.set(4, 7, 6, p.planks());
			t.set(0, 4, 4, vanillaBlock("iron_bars"));
			t.set(8, 4, 4, vanillaBlock("iron_bars"));
			t.set(0, 10, 4, vanillaBlock("iron_bars"));
			t.set(8, 10, 4, vanillaBlock("iron_bars"));
			t.setChest(2, 8, 4, "east", "minecraft:chests/pillager_outpost");
			t.setBarrel(6, 1, 4, "minecraft:chests/village/village_fletcher");
			t.set(4, top + 1, 4, vanillaBlock("campfire", "lit", "true", "facing", "north", "signal_fire", "false", "waterlogged", "false"));
			entry(f, t, 4, "outwork");
		});
	}

	private static byte[] watchPost(JigsawFamily f) {
		StructurePalette p = f.palette();
		return build(7, 9, 7, t -> {
			t.fill(0, 0, 0, 6, 0, 6, p::foundation);
			for (int[] post : new int[][] {{0, 0}, {6, 0}, {0, 6}, {6, 6}}) {
				t.fill(post[0], 1, post[1], post[0], 5, post[1], p.accentPolished());
			}
			t.fill(0, 6, 0, 6, 6, 6, p.planks());
			for (int x = 0; x < 7; x++) {
				for (int z = 0; z < 7; z++) {
					boolean edge = x == 0 || x == 6 || z == 0 || z == 6;
					if (edge) t.set(x, 7, z, p.fence(fenceEdge(x, z - 1), fenceEdge(x + 1, z), fenceEdge(x, z + 1), fenceEdge(x - 1, z)));
				}
			}
			for (int y = 1; y <= 6; y++) t.set(3, y, 5, ladder("north"));
			t.fill(3, 1, 6, 3, 6, 6, p.bricks());
			t.set(3, 8, 3, lantern(false));
			t.set(3, 7, 3, p.fence(false, false, false, false));
			t.setChest(1, 7, 3, "east", "minecraft:chests/pillager_outpost");
			t.clearRemaining(1, 1, 0, 5, 5, 5);
			entry(f, t, 3, "outwork");
		});
	}

	private static boolean fenceEdge(int x, int z) {
		if (x < 0 || x > 6 || z < 0 || z > 6) return false;
		return x == 0 || x == 6 || z == 0 || z == 6;
	}

	/** Walls up an unused gate or exit; {@code name} is what it answers to. */
	private static byte[] plug(JigsawFamily f, String name, String target) {
		StructurePalette p = f.palette();
		return build(5, 5, 1, t -> {
			t.fill(0, 0, 0, 4, 4, 0, p::wall);
			t.set(2, 2, 0, p.accentChiseled());
			JigsawFamily.door(t, 2, 0, 0, "north", f.connector(name), f.connector(target), "minecraft:empty", p.polished());
		});
	}
}
