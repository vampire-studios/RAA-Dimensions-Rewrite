package net.vampirestudios.geogenesis_dimensions.structure.jigsaw;

import net.vampirestudios.geogenesis_dimensions.structure.StructurePalette;
import net.vampirestudios.geogenesis_dimensions.structure.TemplateBuilder;
import net.vampirestudios.geogenesis_dimensions.structure.TerrainAdaptation;

import java.util.List;

import static net.vampirestudios.geogenesis_dimensions.structure.StructureBlocks.*;
import static net.vampirestudios.geogenesis_dimensions.structure.jigsaw.JigsawFamily.build;

/**
 * Spires: octagonal towers stacked floor by floor with vertical jigsaws. A base storey takes a
 * random run of themed floors (library, quarters, armory, alchemy, gallery, broken) and ends
 * in a roof - a cone, a battlement, a glass observatory or a ruined crown. The floor pool also
 * holds the roofs, so towers range from two to seven storeys.
 *
 * <p>Floors are 9x7x9 with the room centred on the connectors; the vertical joints are aligned,
 * so every storey keeps the base's rotation and the ladder in the east wall lines up.</p>
 */
final class SpireStructure {

	private static final int FLOOR_HEIGHT = 7;

	private SpireStructure() {}

	static void register(JigsawStructures.Context context) {
		JigsawFamily f = new JigsawFamily(context, "spire");
		f.writeProcessors(JigsawStructures.weatheringRules(context, List.of()));
		boolean ruined = context.decay() == JigsawStructures.Decay.RUINED;

		f.newPool("base").add("base", 1, base(f)).write();
		f.newPool("floors")
				.add("library", 4, library(f))
				.add("quarters", 4, quarters(f))
				.add("armory", 3, armory(f))
				.add("alchemy", 3, alchemy(f))
				.add("gallery", 2, gallery(f))
				.add("broken", ruined ? 5 : 1, broken(f))
				.add("roof_cone", 2, roofCone(f))
				.add("roof_battlement", 2, roofBattlement(f))
				.add("roof_observatory", 1, roofObservatory(f))
				.fallback("roofs")
				.write();
		JigsawFamily.Pool roofs = f.newPool("roofs")
				.add("roof_cone", 3, roofCone(f))
				.add("roof_battlement", 3, roofBattlement(f))
				.add("roof_observatory", 1, roofObservatory(f));
		if (context.decay() != JigsawStructures.Decay.INTACT) roofs.add("roof_ruined", ruined ? 4 : 1, roofRuined(f));
		roofs.write();

		JigsawStructures.writeStructure(f, "base", 6, -1, "WORLD_SURFACE_WG",
				TerrainAdaptation.BEARD_BOX, "surface_structures", 24, 80, 40, 16);
	}

	// --- Geometry ----------------------------------------------------------------------------

	/** Octagonal distance: 3.5 and under is the room, up to 4.5 the wall ring. */
	private static double oct(int dx, int dz) {
		int ax = Math.abs(dx);
		int az = Math.abs(dz);
		return Math.max(Math.max(ax, az), (ax + az) * 0.7);
	}

	private static boolean room(int dx, int dz) {
		return oct(dx, dz) < 3.5;
	}

	private static boolean ring(int dx, int dz) {
		double o = oct(dx, dz);
		return o >= 3.5 && o < 4.5;
	}

	/** A room cell touching the wall ring, where furniture goes. */
	private static boolean rim(int dx, int dz) {
		return room(dx, dz) && (!room(dx + 1, dz) || !room(dx - 1, dz) || !room(dx, dz + 1) || !room(dx, dz - 1));
	}

	/** Keeps the ladder (east wall) and the cells beside it free. */
	private static boolean nearLadder(int dx, int dz) {
		return dx >= 2 && Math.abs(dz) <= 1;
	}

	/** Floor, wall ring, explicit room air, ladder, windows and both connectors of a standard storey. */
	private static void storey(JigsawFamily f, TemplateBuilder t, boolean windows, boolean topConnector) {
		StructurePalette p = f.palette();
		for (int x = 0; x < 9; x++) {
			for (int z = 0; z < 9; z++) {
				int dx = x - 4;
				int dz = z - 4;
				if (ring(dx, dz)) {
					t.fill(x, 0, z, x, FLOOR_HEIGHT - 1, z, p::wall);
				} else if (room(dx, dz)) {
					t.set(x, 0, z, p.floor(x, 0, z));
					t.clear(x, 1, z, x, FLOOR_HEIGHT - 1, z);
				}
			}
		}
		for (int y = 0; y < FLOOR_HEIGHT; y++) t.set(7, y, 4, ladder("west"));
		if (windows) {
			t.fill(4, 3, 0, 4, 4, 0, vanillaBlock("glass"));
			t.fill(0, 3, 4, 0, 4, 4, vanillaBlock("glass"));
			t.fill(4, 3, 8, 4, 4, 8, vanillaBlock("glass"));
		}
		bottomConnector(f, t);
		if (topConnector) topConnector(f, t, 4, FLOOR_HEIGHT - 1, 4);
	}

	private static void bottomConnector(JigsawFamily f, TemplateBuilder t) {
		JigsawFamily.vertical(t, 4, 0, 4, false, f.connector("down"), f.connector("up"), "minecraft:empty",
				f.palette().tiles(), false);
	}

	private static void topConnector(JigsawFamily f, TemplateBuilder t, int x, int y, int z) {
		JigsawFamily.vertical(t, x, y, z, true, f.connector("up"), f.connector("down"), f.pool("floors"), AIR, false);
	}

	// --- Base --------------------------------------------------------------------------------

	private static byte[] base(JigsawFamily f) {
		StructurePalette p = f.palette();
		return build(11, 8, 11, t -> {
			for (int x = 0; x < 11; x++) {
				for (int z = 0; z < 11; z++) {
					int dx = x - 5;
					int dz = z - 5;
					if (oct(dx, dz) < 5.5) t.set(x, 0, z, p.foundation(x, 0, z));
					if (ring(dx, dz)) {
						t.fill(x, 1, z, x, 7, z, p::wall);
					} else if (room(dx, dz)) {
						t.set(x, 1, z, p.floor(x, 1, z));
						t.clear(x, 2, z, x, 7, z);
					}
				}
			}
			// South doorway with a step and lintel.
			t.set(5, 1, 9, p.polished());
			t.clear(5, 2, 9, 5, 4, 9);
			t.set(5, 5, 9, p.accentChiseled());
			t.set(5, 1, 10, p.brickStairs("north", "bottom"));
			t.fill(5, 3, 1, 5, 4, 1, vanillaBlock("glass"));
			t.fill(1, 3, 5, 1, 4, 5, vanillaBlock("glass"));
			for (int y = 2; y <= 7; y++) t.set(8, y, 5, ladder("west"));

			t.setBarrel(3, 2, 3, "minecraft:chests/village/village_plains_house");
			t.set(3, 3, 3, lantern(false));
			t.setBarrel(7, 2, 3, "minecraft:chests/simple_dungeon");
			t.setChest(3, 2, 7, "east", "minecraft:chests/simple_dungeon");
			t.set(7, 2, 7, vanillaBlock("crafting_table"));

			topConnector(f, t, 5, 7, 5);
		});
	}

	// --- Floors ------------------------------------------------------------------------------

	private static byte[] library(JigsawFamily f) {
		return build(9, FLOOR_HEIGHT, 9, t -> {
			storey(f, t, true, true);
			for (int x = 0; x < 9; x++) {
				for (int z = 0; z < 9; z++) {
					int dx = x - 4;
					int dz = z - 4;
					if (!rim(dx, dz) || nearLadder(dx, dz)) continue;
					t.fill(x, 1, z, x, 3, z, vanillaBlock("bookshelf"));
					if (StructurePalette.pattern(x, 4, z, 4) == 0) t.set(x, 4, z, candles(2, true));
				}
			}
			t.set(4, 1, 3, facing("lectern", "south"));
			t.setChest(1, 1, 4, "east", "minecraft:chests/stronghold_library");
			t.clear(1, 2, 4, 1, 3, 4);
		});
	}

	private static byte[] quarters(JigsawFamily f) {
		StructurePalette p = f.palette();
		return build(9, FLOOR_HEIGHT, 9, t -> {
			storey(f, t, true, true);
			t.setBed(3, 1, 2, "north", p.textileColor());
			t.setBed(5, 1, 2, "north", p.accentTextileColor());
			t.setBarrel(1, 1, 3, "minecraft:chests/village/village_plains_house");
			t.set(1, 2, 3, lantern(false));
			t.setChest(1, 1, 5, "east", "minecraft:chests/village/village_cartographer");
			t.set(4, 1, 6, vanillaBlock(p.textileColor() + "_carpet"));
			t.set(3, 1, 6, vanillaBlock(p.textileColor() + "_carpet"));
			t.set(5, 1, 6, vanillaBlock(p.textileColor() + "_carpet"));
		});
	}

	private static byte[] armory(JigsawFamily f) {
		return build(9, FLOOR_HEIGHT, 9, t -> {
			storey(f, t, true, true);
			t.set(1, 1, 4, facing("anvil", "north"));
			t.set(3, 1, 6, vanillaBlock("smithing_table"));
			t.set(5, 1, 6, vanillaBlock("grindstone", "face", "floor", "facing", "north"));
			t.setChest(4, 1, 1, "south", "minecraft:chests/pillager_outpost");
			t.setBarrel(3, 1, 2, "minecraft:chests/village/village_weaponsmith");
			t.setBarrel(5, 1, 2, "minecraft:chests/village/village_armorer");
			t.set(1, 1, 3, vanillaBlock("blast_furnace", "facing", "east", "lit", "false"));
		});
	}

	private static byte[] alchemy(JigsawFamily f) {
		return build(9, FLOOR_HEIGHT, 9, t -> {
			storey(f, t, true, true);
			t.set(4, 1, 2, vanillaBlock("brewing_stand"));
			t.set(1, 1, 4, vanillaBlock("water_cauldron", "level", "3"));
			t.set(3, 1, 6, vanillaBlock("potted_red_mushroom"));
			t.set(5, 1, 6, vanillaBlock("potted_fern"));
			t.fill(3, 1, 1, 3, 2, 1, vanillaBlock("bookshelf"));
			t.fill(5, 1, 1, 5, 2, 1, vanillaBlock("bookshelf"));
			t.set(4, 1, 1, vanillaBlock("amethyst_block"));
			t.set(4, 2, 1, vanillaBlock("amethyst_cluster", "facing", "up", "waterlogged", "false"));
			t.setChest(2, 1, 6, "east", "minecraft:chests/stronghold_corridor");
		});
	}

	/** An open arcade storey: pillars, a parapet and a lintel ring instead of solid walls. */
	private static byte[] gallery(JigsawFamily f) {
		StructurePalette p = f.palette();
		return build(9, FLOOR_HEIGHT, 9, t -> {
			storey(f, t, false, true);
			for (int x = 0; x < 9; x++) {
				for (int z = 0; z < 9; z++) {
					int dx = x - 4;
					int dz = z - 4;
					if (!ring(dx, dz) || (dx == 4 && dz == 0)) continue;
					boolean pillar = Math.abs(dx) == Math.abs(dz) || dx == 0 || dz == 0;
					if (pillar) continue;
					t.set(x, 1, z, p.polishedWallPost());
					t.clear(x, 2, z, x, 4, z);
				}
			}
			t.set(2, 1, 3, vanillaBlock("potted_red_tulip"));
			t.set(6, 1, 6, vanillaBlock("potted_fern"));
		});
	}

	/** A storey with broken walls, a partly fallen floor and cobwebs. */
	private static byte[] broken(JigsawFamily f) {
		StructurePalette p = f.palette();
		return build(9, FLOOR_HEIGHT, 9, t -> {
			storey(f, t, false, true);
			for (int x = 0; x < 9; x++) {
				for (int z = 0; z < 9; z++) {
					int dx = x - 4;
					int dz = z - 4;
					if (nearLadder(dx, dz) || (dx == 4 && dz == 0)) continue;
					if (ring(dx, dz) && StructurePalette.pattern(x, 0, z, 3) == 0) t.clear(x, 3, z, x, 6, z);
					if (room(dx, dz) && !(dx == 0 && dz == 0) && StructurePalette.pattern(x, 1, z, 6) == 0) {
						t.remove(x, 0, z);
					}
				}
			}
			t.set(2, 5, 4, vanillaBlock("cobweb"));
			t.set(4, 6, 2, vanillaBlock("cobweb"));
			t.set(3, 1, 6, p.stone());
			t.setChest(2, 1, 3, "east", "minecraft:chests/simple_dungeon");
		});
	}

	// --- Roofs -------------------------------------------------------------------------------

	/** Attic floor with a short ladder, wall ring {@code wallHeight} high, and the bottom connector. */
	private static void attic(JigsawFamily f, TemplateBuilder t, int wallHeight) {
		StructurePalette p = f.palette();
		for (int x = 0; x < 9; x++) {
			for (int z = 0; z < 9; z++) {
				int dx = x - 4;
				int dz = z - 4;
				if (ring(dx, dz)) {
					t.fill(x, 0, z, x, wallHeight, z, p::wall);
				} else if (room(dx, dz)) {
					t.set(x, 0, z, p.floor(x, 0, z));
				}
			}
		}
		t.set(7, 0, 4, ladder("west"));
		bottomConnector(f, t);
	}

	private static byte[] roofCone(JigsawFamily f) {
		StructurePalette p = f.palette();
		double[] outer = {4.0, 3.3, 2.6, 1.9, 1.2};
		return build(9, 10, 9, t -> {
			attic(f, t, 2);
			for (int x = 0; x < 9; x++) {
				for (int z = 0; z < 9; z++) {
					int dx = x - 4;
					int dz = z - 4;
					if (room(dx, dz)) t.clear(x, 1, z, x, 2, z);
					for (int level = 0; level < outer.length; level++) {
						double o = oct(dx, dz);
						int y = 3 + level;
						if (o < outer[level] - 1.2) t.set(x, y, z, AIR);
						else if (o < outer[level]) t.set(x, y, z, level % 2 == 0 ? p.accentBricks() : p.bricks());
					}
				}
			}
			t.set(7, 1, 4, ladder("west"));
			t.set(7, 2, 4, ladder("west"));
			t.set(4, 8, 4, p.accentChiseled());
			t.set(4, 9, 4, lantern(false));
			t.setChest(2, 1, 4, "east", "minecraft:chests/simple_dungeon");
		});
	}

	private static byte[] roofBattlement(JigsawFamily f) {
		StructurePalette p = f.palette();
		return build(9, 4, 9, t -> {
			attic(f, t, 1);
			for (int x = 0; x < 9; x++) {
				for (int z = 0; z < 9; z++) {
					int dx = x - 4;
					int dz = z - 4;
					if (ring(dx, dz) && (x + z) % 2 == 0) t.set(x, 2, z, p.wall(x, 2, z));
					if (room(dx, dz)) t.clear(x, 1, z, x, 3, z);
				}
			}
			t.set(4, 1, 4, vanillaBlock("campfire", "lit", "true", "facing", "north", "signal_fire", "false", "waterlogged", "false"));
			t.setChest(2, 1, 4, "east", "minecraft:chests/pillager_outpost");
			t.set(4, 1, 6, p.polishedSlab("bottom"));
		});
	}

	/** A glass dome over a map room. */
	private static byte[] roofObservatory(JigsawFamily f) {
		StructurePalette p = f.palette();
		return build(9, 7, 9, t -> {
			attic(f, t, 1);
			for (int x = 0; x < 9; x++) {
				for (int z = 0; z < 9; z++) {
					for (int y = 1; y < 7; y++) {
						int dx = x - 4;
						int dz = z - 4;
						double distance = Math.sqrt(dx * dx + (y - 1) * (y - 1) + dz * dz);
						if (y >= 2 && distance >= 3.4 && distance < 4.4) t.set(x, y, z, vanillaBlock("glass"));
						else if (distance < 3.4 && room(dx, dz)) t.set(x, y, z, AIR);
					}
				}
			}
			t.set(4, 5, 4, p.accentChiseled());
			t.set(4, 4, 4, lantern(true));
			t.set(6, 1, 3, vanillaBlock("cartography_table"));
			t.set(4, 1, 2, facing("lectern", "south"));
			t.setChest(2, 1, 4, "east", "minecraft:chests/shipwreck_map");
		});
	}

	/** A crown of broken wall stubs open to the sky. */
	private static byte[] roofRuined(JigsawFamily f) {
		StructurePalette p = f.palette();
		return build(9, 5, 9, t -> {
			attic(f, t, 0);
			for (int x = 0; x < 9; x++) {
				for (int z = 0; z < 9; z++) {
					int dx = x - 4;
					int dz = z - 4;
					if (ring(dx, dz)) {
						int top = StructurePalette.pattern(x, 0, z, 5);
						if (top > 0) t.fill(x, 1, z, x, top, z, p::weathered);
					} else if (room(dx, dz)) {
						if (StructurePalette.pattern(x, 0, z, 5) == 0 && !(dx == 0 && dz == 0) && !nearLadder(dx, dz)) {
							t.set(x, 0, z, p.stone());
							t.set(x, 1, z, p.stone());
						}
					}
				}
			}
			t.set(3, 1, 3, vanillaBlock("cobweb"));
			t.setChest(2, 1, 4, "east", "minecraft:chests/simple_dungeon");
		});
	}
}
