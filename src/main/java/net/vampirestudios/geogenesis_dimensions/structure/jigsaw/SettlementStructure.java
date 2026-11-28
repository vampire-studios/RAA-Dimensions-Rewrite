package net.vampirestudios.geogenesis_dimensions.structure.jigsaw;

import net.minecraft.nbt.CompoundTag;
import net.vampirestudios.geogenesis_dimensions.structure.StructureBlocks;
import net.vampirestudios.geogenesis_dimensions.structure.StructureJson;
import net.vampirestudios.geogenesis_dimensions.structure.StructurePalette;
import net.vampirestudios.geogenesis_dimensions.structure.TemplateBuilder;
import net.vampirestudios.geogenesis_dimensions.structure.TerrainAdaptation;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Consumer;

import static net.vampirestudios.geogenesis_dimensions.structure.StructureBlocks.*;
import static net.vampirestudios.geogenesis_dimensions.structure.jigsaw.JigsawFamily.build;

/**
 * Settlements: a paved plaza from which terrain-following streets branch out, lined with lots
 * that take houses, workshops, gardens, stalls and shrines - a village of the dimension's own
 * stone and wood. Only dimensions touched by a civilization get one; how worn it looks follows
 * the civilization's fate.
 *
 * <p>Streets are 5 wide and terrain matching; their ends are symmetric {@code street}
 * connectors and their sides {@code lot} connectors. Buildings are rigid and face north with
 * their {@code door} connector one block above the floor of their porch row, so the floor
 * lands level with the street.</p>
 */
final class SettlementStructure {

	private SettlementStructure() {}

	static void register(JigsawStructures.Context context) {
		JigsawFamily f = new JigsawFamily(context, "settlement");
		StructurePalette p = f.palette();
		List<String> rules = new ArrayList<>();
		// Streets crossing water become plank bridges, like vanilla village paths.
		for (CompoundTag road : List.of(p.tiles(), p.polished(), p.stone(), p.chiseled())) {
			rules.add(StructureJson.locationReplaceRule(StructureBlocks.blockId(road), "minecraft:water",
					StructureBlocks.blockId(p.planks())));
		}
		rules.addAll(JigsawStructures.weatheringRules(context, List.of()));
		f.writeProcessors(rules);
		boolean ruined = context.decay() == JigsawStructures.Decay.RUINED;

		f.newPool("plazas")
				.add("plaza_well", 3, plaza(f, "well"))
				.add("plaza_market", 2, plaza(f, "market"))
				.add("plaza_monument", 2, plaza(f, "monument"))
				.write();
		f.newPool("streets")
				.add("street_straight", 8, straight(f), StructureJson.Projection.TERRAIN_MATCHING)
				.add("street_short", 5, shortStreet(f), StructureJson.Projection.TERRAIN_MATCHING)
				.add("crossroad", 3, junction(f, true, true, true), StructureJson.Projection.TERRAIN_MATCHING)
				.add("tee", 3, junction(f, false, true, true), StructureJson.Projection.TERRAIN_MATCHING)
				.add("bend", 3, junction(f, false, true, false), StructureJson.Projection.TERRAIN_MATCHING)
				.fallback("street_ends")
				.write();
		f.newPool("street_ends")
				.add("street_end", 1, streetEnd(f), StructureJson.Projection.TERRAIN_MATCHING)
				.write();
		f.newPool("lots")
				.add("cottage", ruined ? 3 : 8, cottage(f))
				.add("ruined_cottage", ruined ? 8 : 2, ruinedCottage(f))
				.add("longhouse", 4, longhouse(f))
				.add("workshop", 4, workshop(f))
				.add("smithy", 3, smithy(f))
				.add("weaver", 3, weaver(f))
				.add("library", 2, library(f))
				.add("tower_house", 2, towerHouse(f))
				.add("shrine", 2, shrine(f))
				.add("garden", 5, garden(f))
				.add("market_stall", 4, marketStall(f))
				.add("well_yard", 2, wellYard(f))
				.write();

		int spacing = context.civilized() ? 34 : 44;
		JigsawStructures.writeStructure(f, "plazas", 6, 0, "WORLD_SURFACE_WG",
				TerrainAdaptation.BEARD_THIN, "surface_structures", 80, 0, spacing, spacing * 2 / 5);
	}

	// --- Connectors --------------------------------------------------------------------------

	private static void street(JigsawFamily f, TemplateBuilder t, int x, int y, int z, String facing, CompoundTag finalState) {
		JigsawFamily.door(t, x, y, z, facing, f.connector("street"), f.connector("street"), f.pool("streets"), finalState);
	}

	private static void lot(JigsawFamily f, TemplateBuilder t, int x, int z, String facing) {
		JigsawFamily.door(t, x, 0, z, facing, f.connector("lot"), f.connector("door"), f.pool("lots"),
				f.palette().polished());
	}

	/** The building's connector: front (north) porch row, one above the floor layer. */
	private static void frontDoor(JigsawFamily f, TemplateBuilder t, int x) {
		JigsawFamily.door(t, x, 1, 0, "north", f.connector("door"), f.connector("lot"), "minecraft:empty", AIR);
	}

	// --- Plaza (start) -----------------------------------------------------------------------

	private static byte[] plaza(JigsawFamily f, String kind) {
		StructurePalette p = f.palette();
		return build(15, 7, 15, t -> {
			for (int x = 0; x < 15; x++) {
				for (int z = 0; z < 15; z++) {
					boolean border = x == 0 || x == 14 || z == 0 || z == 14;
					t.set(x, 0, z, border ? p.polished() : p.floor(x, 0, z));
				}
			}
			for (int[] post : new int[][] {{2, 2}, {12, 2}, {2, 12}, {12, 12}}) {
				t.set(post[0], 1, post[1], p.polishedWallPost());
				t.set(post[0], 2, post[1], p.fence(false, false, false, false));
				t.set(post[0], 3, post[1], lantern(false));
			}
			switch (kind) {
				case "well" -> {
					for (int x = 5; x <= 9; x++) {
						for (int z = 5; z <= 9; z++) {
							boolean edge = x == 5 || x == 9 || z == 5 || z == 9;
							t.set(x, 0, z, edge ? p.bricks() : vanillaBlock("water", "level", "0"));
							if (edge) t.set(x, 1, z, p.polishedSlab("bottom"));
						}
					}
					for (int[] corner : new int[][] {{5, 5}, {9, 5}, {5, 9}, {9, 9}}) {
						t.set(corner[0], 1, corner[1], p.log("y"));
						t.set(corner[0], 2, corner[1], p.log("y"));
						t.set(corner[0], 3, corner[1], p.log("y"));
					}
					t.fill(5, 4, 5, 9, 4, 9, p.woodSlab("bottom"));
					t.fill(6, 4, 6, 8, 4, 8, p.planks());
					t.set(7, 3, 7, lantern(true));
				}
				case "market" -> {
					stall(f, t, 3, 3, p.textileColor());
					stall(f, t, 8, 3, p.accentTextileColor());
					stall(f, t, 3, 8, p.accentTextileColor());
					stall(f, t, 8, 8, p.textileColor());
				}
				default -> {
					t.fill(6, 1, 6, 8, 1, 8, p.accentPolished());
					t.fill(7, 2, 7, 7, 5, 7, p.polished());
					t.set(7, 3, 7, p.accentChiseled());
					t.set(7, 6, 7, vanillaBlock("campfire", "lit", "true", "facing", "north", "signal_fire", "false", "waterlogged", "false"));
					for (int[] bench : new int[][] {{4, 7, 0}, {10, 7, 1}, {7, 4, 2}, {7, 10, 3}}) {
						String facing = switch (bench[2]) {
							case 0 -> "west";
							case 1 -> "east";
							case 2 -> "north";
							default -> "south";
						};
						t.set(bench[0], 1, bench[1], p.woodStairs(facing, "bottom"));
					}
				}
			}
			t.clearRemaining(1, 1, 1, 13, 6, 13);
			// Inhabited (INTACT) settlements hold living villagers and a town iron golem; abandoned/ruined ones stay empty.
			if (f.context().decay() == JigsawStructures.Decay.INTACT) {
				t.placeMob(4, 1, 4, "minecraft:villager");
				t.placeMob(10, 1, 10, "minecraft:villager");
				t.placeMob(4, 1, 10, "minecraft:iron_golem");
			}
			street(f, t, 7, 0, 0, "north", p.polished());
			street(f, t, 7, 0, 14, "south", p.polished());
			street(f, t, 0, 0, 7, "west", p.polished());
			street(f, t, 14, 0, 7, "east", p.polished());
		});
	}

	/** A 4x4 market stall with a wool awning and a counter; occupies x..x+3, z..z+3. */
	private static void stall(JigsawFamily f, TemplateBuilder t, int x, int z, String color) {
		StructurePalette p = f.palette();
		for (int[] post : new int[][] {{x, z}, {x + 3, z}, {x, z + 3}, {x + 3, z + 3}}) {
			t.fill(post[0], 1, post[1], post[0], 3, post[1], p.fence(false, false, false, false));
		}
		t.fill(x, 4, z, x + 3, 4, z + 3, woolSlab(color, "bottom"));
		t.fill(x + 1, 1, z + 1, x + 2, 1, z + 1, p.woodSlab("top"));
		t.setBarrel(x + 1, 1, z + 2, "minecraft:chests/village/village_butcher");
	}

	// --- Streets (terrain matching) ----------------------------------------------------------

	private static CompoundTag road(StructurePalette p, int x, int z, int width) {
		if (x == 0 || x == width - 1) return p.polished();
		int value = StructurePalette.pattern(x, 0, z, 9);
		return value == 0 ? p.stone() : (value == 1 ? p.chiseled() : p.tiles());
	}

	private static void paveRoad(TemplateBuilder t, StructurePalette p, int length) {
		for (int x = 0; x < 5; x++) {
			for (int z = 0; z < length; z++) t.set(x, 0, z, road(p, x, z, 5));
		}
	}

	private static byte[] straight(JigsawFamily f) {
		StructurePalette p = f.palette();
		return build(5, 1, 15, t -> {
			paveRoad(t, p, 15);
			street(f, t, 2, 0, 0, "north", p.tiles());
			street(f, t, 2, 0, 14, "south", p.tiles());
			lot(f, t, 0, 4, "west");
			lot(f, t, 0, 10, "west");
			lot(f, t, 4, 4, "east");
			lot(f, t, 4, 10, "east");
		});
	}

	private static byte[] shortStreet(JigsawFamily f) {
		StructurePalette p = f.palette();
		return build(5, 1, 9, t -> {
			paveRoad(t, p, 9);
			street(f, t, 2, 0, 0, "north", p.tiles());
			street(f, t, 2, 0, 8, "south", p.tiles());
			lot(f, t, 0, 4, "west");
			lot(f, t, 4, 4, "east");
		});
	}

	/** A 5x5 square entered from the north, with optional south, east and west exits. */
	private static byte[] junction(JigsawFamily f, boolean south, boolean east, boolean west) {
		StructurePalette p = f.palette();
		return build(5, 1, 5, t -> {
			for (int x = 0; x < 5; x++) {
				for (int z = 0; z < 5; z++) {
					boolean corner = (x == 0 || x == 4) && (z == 0 || z == 4);
					t.set(x, 0, z, corner ? p.polished() : p.floor(x, 0, z));
				}
			}
			street(f, t, 2, 0, 0, "north", p.tiles());
			if (south) street(f, t, 2, 0, 4, "south", p.tiles());
			if (east) street(f, t, 4, 0, 2, "east", p.tiles());
			if (west) street(f, t, 0, 0, 2, "west", p.tiles());
		});
	}

	/** Where a street runs out: a short stub with a lamp post. */
	private static byte[] streetEnd(JigsawFamily f) {
		StructurePalette p = f.palette();
		return build(5, 4, 3, t -> {
			for (int x = 0; x < 5; x++) {
				for (int z = 0; z < 3; z++) t.set(x, 0, z, road(p, x, z, 5));
			}
			t.set(2, 1, 2, p.polishedWallPost());
			t.set(2, 2, 2, p.fence(false, false, false, false));
			t.set(2, 3, 2, lantern(false));
			JigsawFamily.door(t, 2, 0, 0, "north", f.connector("street"), f.connector("street"), "minecraft:empty", p.tiles());
		});
	}

	// --- Buildings ---------------------------------------------------------------------------

	/**
	 * A timber-framed gable house of width {@code w} (odd) and depth {@code d}: porch row at
	 * z=0, walls from z=1, door centred in the north wall, glazed side windows, stair roof
	 * running along z. {@code interior} furnishes the room (x 1..w-2, z 2..d-2, from y 1).
	 */
	private static byte[] gableHouse(JigsawFamily f, int w, int d, int wallHeight, boolean roofed,
			Consumer<TemplateBuilder> interior) {
		StructurePalette p = f.palette();
		int roofLevels = (w - 1) / 2;
		int height = wallHeight + roofLevels + 2;
		int cx = w / 2;
		return build(w, height, d, t -> {
			t.fill(0, 0, 1, w - 1, 0, d - 1, p::foundation);
			t.fill(1, 0, 2, w - 2, 0, d - 2, p.planks());
			t.fill(cx - 1, 0, 0, cx + 1, 0, 0, p.polished());
			for (int y = 1; y <= wallHeight; y++) {
				for (int x = 0; x < w; x++) {
					for (int z = 1; z < d; z++) {
						boolean edgeX = x == 0 || x == w - 1;
						boolean edgeZ = z == 1 || z == d - 1;
						if (!edgeX && !edgeZ) continue;
						boolean corner = edgeX && edgeZ;
						t.set(x, y, z, corner ? p.log("y") : (y == wallHeight ? p.strippedLog(edgeX ? "z" : "x") : p.planks()));
					}
				}
			}
			for (int z = 3; z < d - 2; z += 2) {
				t.set(0, 2, z, vanillaBlock("glass"));
				t.set(w - 1, 2, z, vanillaBlock("glass"));
			}
			if (w >= 9) {
				t.set(cx - 2, 2, d - 1, vanillaBlock("glass"));
				t.set(cx + 2, 2, d - 1, vanillaBlock("glass"));
			}
			t.setDoor(cx, 1, 1, half -> p.door("south", half, "left"));
			if (roofed) {
				for (int i = 0; i < roofLevels; i++) {
					int y = wallHeight + 1 + i;
					for (int z = 0; z < d; z++) {
						t.set(i, y, z, p.woodStairs("east", "bottom"));
						t.set(w - 1 - i, y, z, p.woodStairs("west", "bottom"));
					}
					for (int x = i + 1; x <= w - 2 - i; x++) {
						t.set(x, y, 1, p.planks());
						t.set(x, y, d - 1, p.planks());
					}
				}
				t.fill(cx, wallHeight + 1 + roofLevels, 0, cx, wallHeight + 1 + roofLevels, d - 1, p.woodSlab("bottom"));
				t.set(cx, wallHeight + roofLevels, (d + 1) / 2, lantern(true));
			}
			interior.accept(t);
			t.clearRemaining(1, 1, 2, w - 2, height - 1, d - 2);
			t.clearRemaining(cx - 1, 1, 0, cx + 1, 3, 0);
			if (roofed && f.context().decay() == JigsawStructures.Decay.INTACT) {
				t.placeMob(cx, 1, d / 2, "minecraft:villager");
			}
			frontDoor(f, t, cx);
		});
	}

	private static byte[] cottage(JigsawFamily f) {
		StructurePalette p = f.palette();
		return gableHouse(f, 7, 8, 4, true, t -> {
			t.setBed(1, 1, 5, "south", p.textileColor());
			t.setChest(5, 1, 6, "west", "minecraft:chests/village/village_plains_house");
			t.set(5, 1, 3, vanillaBlock("crafting_table"));
			t.set(1, 1, 3, vanillaBlock("furnace", "facing", "east", "lit", "false"));
			t.set(3, 1, 6, vanillaBlock(p.textileColor() + "_carpet"));
		});
	}

	/** A cottage whose roof has fallen in; rubble and a forgotten chest remain. */
	private static byte[] ruinedCottage(JigsawFamily f) {
		StructurePalette p = f.palette();
		return gableHouse(f, 7, 8, 3, false, t -> {
			t.remove(0, 3, 4);
			t.remove(6, 3, 3);
			t.remove(6, 2, 3);
			t.set(2, 1, 5, p.planks());
			t.set(4, 1, 3, p.woodSlab("bottom"));
			t.set(1, 1, 6, vanillaBlock("cobweb"));
			t.setChest(5, 1, 6, "west", "minecraft:chests/simple_dungeon");
		});
	}

	private static byte[] longhouse(JigsawFamily f) {
		StructurePalette p = f.palette();
		return gableHouse(f, 11, 10, 4, true, t -> {
			// A hall with two tables, beds at the back and a hearth.
			for (int[] table : new int[][] {{3, 4}, {7, 4}}) {
				t.set(table[0], 1, table[1], p.fence(false, false, false, false));
				t.set(table[0], 2, table[1], p.pressurePlate());
				t.set(table[0] - 1, 1, table[1], p.woodStairs("east", "bottom"));
				t.set(table[0] + 1, 1, table[1], p.woodStairs("west", "bottom"));
			}
			t.setBed(2, 1, 7, "south", p.textileColor());
			t.setBed(8, 1, 7, "south", p.accentTextileColor());
			t.set(5, 1, 8, vanillaBlock("smoker", "facing", "north", "lit", "false"));
			t.setBarrel(1, 1, 3, "minecraft:chests/village/village_plains_house");
			t.setChest(9, 1, 3, "west", "minecraft:chests/village/village_butcher");
		});
	}

	private static byte[] workshop(JigsawFamily f) {
		return gableHouse(f, 9, 8, 4, true, t -> {
			t.set(1, 1, 3, vanillaBlock("crafting_table"));
			t.set(1, 1, 4, vanillaBlock("stonecutter", "facing", "east"));
			t.set(7, 1, 3, vanillaBlock("fletching_table"));
			t.set(7, 1, 4, vanillaBlock("cartography_table"));
			t.setChest(4, 1, 6, "north", "minecraft:chests/village/village_toolsmith");
			t.setBarrel(1, 1, 6, "minecraft:chests/village/village_mason");
			t.setBarrel(7, 1, 6, "minecraft:chests/village/village_fletcher");
		});
	}

	private static byte[] smithy(JigsawFamily f) {
		return gableHouse(f, 9, 9, 4, true, t -> {
			t.set(1, 1, 3, facing("anvil", "north"));
			t.set(1, 1, 5, vanillaBlock("blast_furnace", "facing", "east", "lit", "false"));
			t.set(1, 1, 6, vanillaBlock("blast_furnace", "facing", "east", "lit", "false"));
			t.set(7, 1, 3, vanillaBlock("smithing_table"));
			t.set(7, 1, 5, vanillaBlock("grindstone", "face", "floor", "facing", "west"));
			t.set(4, 1, 6, vanillaBlock("water_cauldron", "level", "3"));
			t.setChest(7, 1, 6, "west", "minecraft:chests/village/village_weaponsmith");
		});
	}

	private static byte[] weaver(JigsawFamily f) {
		StructurePalette p = f.palette();
		return gableHouse(f, 7, 8, 4, true, t -> {
			t.set(1, 1, 3, facing("loom", "east"));
			t.set(1, 1, 4, facing("loom", "east"));
			t.set(5, 1, 3, vanillaBlock(p.textileColor() + "_wool"));
			t.set(5, 2, 3, vanillaBlock(p.accentTextileColor() + "_wool"));
			t.set(5, 1, 4, vanillaBlock(p.accentTextileColor() + "_wool"));
			t.setChest(5, 1, 6, "west", "minecraft:chests/village/village_shepherd");
			t.setBed(1, 1, 5, "south", p.accentTextileColor());
		});
	}

	private static byte[] library(JigsawFamily f) {
		return gableHouse(f, 9, 9, 5, true, t -> {
			t.fill(1, 1, 3, 1, 3, 6, vanillaBlock("bookshelf"));
			t.fill(7, 1, 3, 7, 3, 6, vanillaBlock("bookshelf"));
			t.fill(2, 1, 7, 6, 3, 7, vanillaBlock("bookshelf"));
			t.set(4, 1, 5, facing("lectern", "north"));
			t.set(3, 1, 3, candles(3, true));
			t.setChest(6, 1, 3, "west", "minecraft:chests/village/village_cartographer");
		});
	}

	/** A two-storey stone tower home: kitchen below, bedroom above, lookout on the roof. */
	private static byte[] towerHouse(JigsawFamily f) {
		StructurePalette p = f.palette();
		return build(7, 14, 8, t -> {
			t.fill(0, 0, 1, 6, 0, 7, p::foundation);
			t.fill(2, 0, 0, 4, 0, 0, p.polished());
			t.fill(0, 1, 1, 6, 10, 7, p::wall);
			t.clear(1, 1, 2, 5, 9, 6);
			t.fill(1, 5, 2, 5, 5, 6, p.planks());
			for (int y = 1; y <= 10; y++) t.set(5, y, 6, ladder("west"));
			t.setDoor(3, 1, 1, half -> p.door("south", half, "left"));
			t.set(0, 3, 4, vanillaBlock("glass"));
			t.set(6, 7, 4, vanillaBlock("glass"));
			t.set(3, 7, 7, vanillaBlock("glass"));
			t.set(1, 1, 5, vanillaBlock("smoker", "facing", "east", "lit", "false"));
			t.setBarrel(1, 1, 6, "minecraft:chests/village/village_plains_house");
			t.setBed(1, 6, 3, "south", p.textileColor());
			t.setChest(3, 6, 6, "north", "minecraft:chests/village/village_cartographer");
			t.fill(1, 10, 2, 5, 10, 6, p.polished());
			t.set(5, 10, 6, ladder("west"));
			for (int x = 0; x < 7; x++) {
				for (int z = 1; z < 8; z++) {
					boolean edge = x == 0 || x == 6 || z == 1 || z == 7;
					if (edge && (x + z) % 2 == 0) t.set(x, 11, z, p.wall(x, 11, z));
				}
			}
			t.set(3, 11, 4, lantern(false));
			t.clearRemaining(1, 11, 2, 5, 13, 6);
			t.clearRemaining(2, 1, 0, 4, 3, 0);
			frontDoor(f, t, 3);
		});
	}

	/** A stone temple with an altar, candles and an offering chest. */
	private static byte[] shrine(JigsawFamily f) {
		StructurePalette p = f.palette();
		return build(9, 10, 11, t -> {
			t.fill(0, 0, 1, 8, 0, 10, p::foundation);
			t.fill(1, 0, 2, 7, 0, 9, p::floor);
			t.fill(3, 0, 0, 5, 0, 0, p.polishedStairs("south", "bottom"));
			t.fill(0, 1, 1, 8, 5, 10, p::wall);
			t.clear(1, 1, 2, 7, 5, 9);
			for (int z : new int[] {1, 10}) {
				t.fill(0, 1, z, 0, 5, z, p.accentPolished());
				t.fill(8, 1, z, 8, 5, z, p.accentPolished());
			}
			t.clear(4, 1, 1, 4, 3, 1);
			t.set(4, 4, 1, p.accentChiseled());
			for (int z : new int[] {4, 7}) {
				t.fill(0, 2, z, 0, 3, z, vanillaBlock(p.textileColor() + "_stained_glass"));
				t.fill(8, 2, z, 8, 3, z, vanillaBlock(p.textileColor() + "_stained_glass"));
			}
			for (int i = 0; i < 4; i++) {
				int y = 6 + i;
				for (int z = 0; z <= 10; z++) {
					t.set(i, y, z, p.brickStairs("east", "bottom"));
					t.set(8 - i, y, z, p.brickStairs("west", "bottom"));
				}
				for (int x = i + 1; x <= 7 - i; x++) {
					t.set(x, y, 1, p.bricks());
					t.set(x, y, 10, p.bricks());
				}
			}
			t.fill(4, 9, 0, 4, 9, 10, p.brickSlab("bottom"));
			t.fill(3, 1, 8, 5, 1, 8, p.accentChiseled());
			t.set(3, 2, 8, candles(4, true));
			t.set(5, 2, 8, candles(4, true));
			t.set(4, 2, 8, vanillaBlock("amethyst_cluster", "facing", "up", "waterlogged", "false"));
			t.setChest(4, 1, 9, "north", "minecraft:chests/village/village_temple");
			for (int z = 3; z <= 6; z += 3) {
				t.set(2, 1, z, p.woodStairs("north", "bottom"));
				t.set(6, 1, z, p.woodStairs("north", "bottom"));
			}
			t.set(4, 8, 5, lantern(true));
			t.clearRemaining(1, 6, 2, 7, 8, 9);
			t.clearRemaining(3, 1, 0, 5, 3, 0);
			frontDoor(f, t, 4);
		});
	}

	/** A fenced vegetable plot with an irrigation channel. */
	private static byte[] garden(JigsawFamily f) {
		StructurePalette p = f.palette();
		String[] crops = {"wheat", "carrots", "potatoes", "beetroots"};
		return build(9, 3, 9, t -> {
			t.fill(3, 0, 0, 5, 0, 0, p.polished());
			for (int x = 0; x < 9; x++) {
				for (int z = 1; z < 9; z++) {
					boolean edge = x == 0 || x == 8 || z == 1 || z == 8;
					if (edge) {
						t.set(x, 0, z, p.foundation(x, 0, z));
						if (x == 4 && z == 1) continue;
						t.set(x, 1, z, p.fence(fenceAt(x, z - 1), fenceAt(x + 1, z), fenceAt(x, z + 1), fenceAt(x - 1, z)));
					} else if (x == 4) {
						t.set(x, 0, z, vanillaBlock("water", "level", "0"));
					} else {
						t.set(x, 0, z, vanillaBlock("farmland", "moisture", "7"));
						String crop = crops[(z - 2) / 2 % crops.length];
						int maxAge = crop.equals("beetroots") ? 3 : 7;
						int age = StructurePalette.pattern(x, 1, z, maxAge + 1);
						t.set(x, 1, z, vanillaBlock(crop, "age", Integer.toString(age)));
					}
				}
			}
			t.set(4, 0, 1, p.polished());
			t.set(0, 1, 0, vanillaBlock("composter", "level", "3"));
			t.set(8, 1, 0, vanillaBlock("hay_block", "axis", "y"));
			t.set(8, 2, 0, vanillaBlock("carved_pumpkin", "facing", "north"));
			t.clearRemaining(3, 1, 0, 5, 2, 0);
			frontDoor(f, t, 4);
		});
	}

	/** Fence ring of the garden plot (x 0..8, z 1..8) minus its gate at (4, 1). */
	private static boolean fenceAt(int x, int z) {
		if (x < 0 || x > 8 || z < 1 || z > 8) return false;
		if (x == 4 && z == 1) return false;
		return x == 0 || x == 8 || z == 1 || z == 8;
	}

	private static byte[] marketStall(JigsawFamily f) {
		StructurePalette p = f.palette();
		return build(7, 6, 7, t -> {
			t.fill(0, 0, 0, 6, 0, 6, p::floor);
			for (int[] post : new int[][] {{0, 1}, {6, 1}, {0, 6}, {6, 6}}) {
				t.fill(post[0], 1, post[1], post[0], 3, post[1], p.log("y"));
			}
			for (int x = 0; x < 7; x++) {
				for (int z = 1; z < 7; z++) {
					String color = (x + z) % 2 == 0 ? p.textileColor() : p.accentTextileColor();
					t.set(x, 4, z, woolSlab(color, "bottom"));
				}
			}
			t.fill(1, 1, 2, 5, 1, 2, p.woodSlab("top"));
			t.setBarrel(1, 1, 5, "minecraft:chests/village/village_butcher");
			t.setBarrel(5, 1, 5, "minecraft:chests/village/village_fisher");
			t.set(3, 1, 5, vanillaBlock("hay_block", "axis", "y"));
			t.set(2, 2, 2, vanillaBlock("potted_red_tulip"));
			t.clearRemaining(1, 1, 1, 5, 3, 6);
			t.clearRemaining(2, 1, 0, 4, 3, 0);
			frontDoor(f, t, 3);
		});
	}

	private static byte[] wellYard(JigsawFamily f) {
		StructurePalette p = f.palette();
		return build(7, 6, 7, t -> {
			t.fill(0, 0, 0, 6, 0, 6, p::floor);
			t.fill(2, 0, 2, 4, 0, 4, p.bricks());
			t.set(3, 0, 3, vanillaBlock("water", "level", "0"));
			for (int x = 2; x <= 4; x++) {
				for (int z = 2; z <= 4; z++) {
					if (x != 3 || z != 3) t.set(x, 1, z, p.bricks());
				}
			}
			for (int[] post : new int[][] {{2, 2}, {4, 2}, {2, 4}, {4, 4}}) {
				t.fill(post[0], 2, post[1], post[0], 3, post[1], p.fence(false, false, false, false));
			}
			t.fill(2, 4, 2, 4, 4, 4, p.woodSlab("bottom"));
			t.set(3, 3, 3, lantern(true));
			t.set(1, 1, 5, p.woodStairs("north", "bottom"));
			t.set(5, 1, 5, p.woodStairs("north", "bottom"));
			t.clearRemaining(0, 1, 0, 6, 3, 6);
			frontDoor(f, t, 3);
		});
	}
}
