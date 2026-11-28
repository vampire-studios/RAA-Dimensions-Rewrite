package net.vampirestudios.geogenesis_dimensions.structure.jigsaw;

import net.vampirestudios.geogenesis_dimensions.structure.StructureJson;
import net.vampirestudios.geogenesis_dimensions.structure.StructurePalette;
import net.vampirestudios.geogenesis_dimensions.structure.TemplateBuilder;
import net.vampirestudios.geogenesis_dimensions.structure.TerrainAdaptation;

import java.util.List;

import static net.vampirestudios.geogenesis_dimensions.structure.StructureBlocks.*;
import static net.vampirestudios.geogenesis_dimensions.structure.jigsaw.JigsawFamily.build;

/**
 * Deep Mine / Quarry Shaft: a surface timber headframe whose braced vertical shaft drops
 * into a subterranean network of railed drifts, ore seams, assay rooms, excavation pits,
 * and sealed bulkheads built from the dimension's own stone and wood.
 */
final class DeepMineStructure {

	private static final int PLINTH_DEPTH = 12;

	private DeepMineStructure() {}

	static void register(JigsawStructures.Context context) {
		JigsawFamily f = new JigsawFamily(context, "deep_mine");
		f.writeProcessors(JigsawStructures.weatheringRules(context, List.of(
				StructureJson.randomReplaceRule("minecraft:air", 0.008, "minecraft:cobweb"))));

		f.newPool("start").add("headframe", 1, headframe(f)).write();
		f.newPool("hubs").add("shaft_landing", 1, shaftLanding(f)).write();
		f.newPool("drifts")
				.add("drift_timbered", 24, drift(f, 9, false))
				.add("drift_long", 10, drift(f, 15, true))
				.add("drift_ore_seam", 14, oreSeam(f))
				.add("drift_collapsed", 7, collapsed(f))
				.add("turn", 12, turn(f))
				.add("junction", 10, junction(f))
				.add("crossing", 6, crossing(f))
				.add("ramp", 9, ramp(f))
				.add("assay_office", 4, assayOffice(f))
				.add("ore_vault", 4, oreVault(f))
				.add("quarry_pit", 5, quarryPit(f))
				.add("spawner_excavation", 4, spawnerExcavation(f))
				.fallback("caps")
				.write();
		f.newPool("caps")
				.add("cap_face", 3, capFace(f))
				.add("cap_cave_in", 3, capCaveIn(f))
				.add("cap_bulkhead", 2, capBulkhead(f))
				.write();

		JigsawStructures.writeStructure(f, "start", 7, -PLINTH_DEPTH, "WORLD_SURFACE_WG",
				TerrainAdaptation.NONE, "underground_structures", 72, 52, 48, 20);
	}

	// --- Connectors and helpers --------------------------------------------------------------

	private static void door(JigsawFamily f, TemplateBuilder t, int x, int y, int z, String facing) {
		JigsawFamily.door(t, x, y, z, facing, f.connector("drift"), f.connector("drift"), f.pool("drifts"),
				f.palette().stone());
	}

	private static void solid(TemplateBuilder t, StructurePalette p) {
		t.fill(0, 0, 0, t.width() - 1, t.height() - 1, t.depth() - 1, p::foundation);
	}

	private static void carve(TemplateBuilder t, StructurePalette p, int x0, int z0, int x1, int z1, int floorY, int height) {
		t.fill(x0, floorY, z0, x1, floorY, z1, p.stone());
		t.clear(x0, floorY + 1, z0, x1, floorY + height, z1);
	}

	private static void timberFrameZ(TemplateBuilder t, StructurePalette p, int z) {
		t.fill(2, 1, z, 2, 3, z, p.fence(false, false, false, false));
		t.fill(4, 1, z, 4, 3, z, p.fence(false, false, false, false));
		t.fill(2, 3, z, 4, 3, z, p.planks());
	}

	// --- Start: surface headframe & shaft ----------------------------------------------------

	private static byte[] headframe(JigsawFamily f) {
		StructurePalette p = f.palette();
		int d = PLINTH_DEPTH;
		return build(11, d + 10, 11, t -> {
			// Solid subterranean plinth encasing a 3x3 braced shaft.
			t.fill(0, 0, 0, 10, d - 1, 10, p::foundation);
			t.clear(4, 1, 4, 6, d, 6);
			for (int y = 1; y <= d; y++) {
				t.set(4, y, 4, p.log("y"));
				t.set(6, y, 4, p.log("y"));
				t.set(4, y, 6, p.log("y"));
				t.set(6, y, 6, p.log("y"));
				t.set(5, y, 4, ladder("south"));
				if (y % 4 == 0) t.set(5, y, 6, lantern(true));
			}

			// Surface quarry yard platform.
			t.fill(0, d, 0, 10, d, 10, p::floor);
			t.clear(4, d, 4, 6, d, 6);
			t.set(5, d, 4, ladder("south"));

			// Protective stone curb around shaft.
			for (int x = 3; x <= 7; x++) {
				t.set(x, d + 1, 3, p.polishedSlab("bottom"));
				t.set(x, d + 1, 7, p.polishedSlab("bottom"));
			}
			t.set(3, d + 1, 4, p.polishedSlab("bottom"));
			t.set(3, d + 1, 6, p.polishedSlab("bottom"));
			t.set(7, d + 1, 4, p.polishedSlab("bottom"));
			t.set(7, d + 1, 6, p.polishedSlab("bottom"));

			// Timber A-frame derrick hoist above the shaft.
			for (int[] post : new int[][] {{3, 3}, {7, 3}, {3, 7}, {7, 7}}) {
				t.fill(post[0], d + 1, post[1], post[0], d + 7, post[1], p.log("y"));
			}
			for (int x = 3; x <= 7; x++) {
				t.set(x, d + 7, 3, p.planks());
				t.set(x, d + 7, 7, p.planks());
			}
			for (int z = 3; z <= 7; z++) {
				t.set(3, d + 7, z, p.planks());
				t.set(7, d + 7, z, p.planks());
			}
			t.fill(2, d + 8, 2, 8, d + 8, 8, p.woodSlab("bottom"));
			t.fill(4, d + 8, 4, 6, d + 8, 6, p.planks());
			t.set(5, d + 9, 5, p.accentChiseled());
			// Hoist beam + hanging iron bars rope.
			t.fill(4, d + 6, 5, 6, d + 6, 5, p.strippedLog("x"));
			t.fill(5, d + 3, 5, 5, d + 5, 5, ironBars());
			t.set(3, d + 5, 5, lantern(false));
			t.set(7, d + 5, 5, lantern(false));

			// Ore sorting yard clutter: barrels, furnaces, raw ore pile, tool chest.
			t.set(1, d + 1, 1, vanillaBlock("iron_ore"));
			t.set(2, d + 1, 1, vanillaBlock("coal_ore"));
			t.set(1, d + 1, 2, vanillaBlock("copper_ore"));
			t.set(1, d + 2, 1, vanillaBlock("raw_iron_block"));
			t.set(9, d + 1, 1, vanillaBlock("blast_furnace", "facing", "south", "lit", "false"));
			t.set(8, d + 1, 1, vanillaBlock("crafting_table"));
			t.set(9, d + 1, 2, vanillaBlock("stonecutter", "facing", "west"));
			t.setBarrel(1, d + 1, 9, "minecraft:chests/abandoned_mineshaft");
			t.setBarrel(2, d + 1, 9, "minecraft:chests/village/village_toolsmith");
			t.setChest(9, d + 1, 9, "north", "minecraft:chests/abandoned_mineshaft");
			t.set(5, d + 1, 9, rail("north_south"));
			t.set(5, d + 1, 8, rail("north_south"));

			JigsawFamily.vertical(t, 5, 0, 5, false, f.connector("shaft_down"), f.connector("shaft_up"),
					f.pool("hubs"), ladder("south"), true);
		});
	}

	/** Central subterranean mine landing branching into four horizontal drifts. */
	private static byte[] shaftLanding(JigsawFamily f) {
		StructurePalette p = f.palette();
		return build(11, 7, 11, t -> {
			solid(t, p);
			carve(t, p, 1, 1, 9, 9, 0, 5);
			carve(t, p, 4, 0, 6, 0, 0, 3);
			carve(t, p, 4, 10, 6, 10, 0, 3);
			carve(t, p, 0, 4, 0, 6, 0, 3);
			carve(t, p, 10, 4, 10, 6, 0, 3);

			// Timber support posts around central hoist landing.
			for (int[] pillar : new int[][] {{3, 3}, {7, 3}, {3, 7}, {7, 7}}) {
				t.fill(pillar[0], 1, pillar[1], pillar[0], 5, pillar[1], p.log("y"));
			}
			// Ladder column up to surface shaft.
			t.fill(5, 1, 4, 5, 5, 4, p.bricks());
			for (int y = 1; y <= 5; y++) t.set(5, y, 5, ladder("south"));

			// Radiating minecart tracks.
			for (int z = 0; z <= 3; z++) t.set(5, 1, z, rail("north_south"));
			for (int z = 7; z <= 10; z++) t.set(5, 1, z, rail("north_south"));
			for (int x = 0; x <= 3; x++) t.set(x, 1, 5, rail("east_west"));
			for (int x = 7; x <= 10; x++) t.set(x, 1, 5, rail("east_west"));

			t.set(3, 5, 5, lantern(true));
			t.set(7, 5, 5, lantern(true));
			t.setBarrel(1, 1, 1, "minecraft:chests/abandoned_mineshaft");
			t.set(9, 1, 1, vanillaBlock("crafting_table"));
			t.set(9, 1, 9, vanillaBlock("blast_furnace", "facing", "north", "lit", "false"));
			t.setChest(1, 1, 9, "east", "minecraft:chests/abandoned_mineshaft");

			JigsawFamily.vertical(t, 5, 6, 5, true, f.connector("shaft_up"), f.connector("shaft_down"),
					"minecraft:empty", ladder("south"), true);
			door(f, t, 5, 0, 0, "north");
			door(f, t, 5, 0, 10, "south");
			door(f, t, 0, 0, 5, "west");
			door(f, t, 10, 0, 5, "east");
		});
	}

	// --- Drifts & passages -------------------------------------------------------------------

	private static byte[] drift(JigsawFamily f, int length, boolean withOreSides) {
		StructurePalette p = f.palette();
		return build(7, 5, length, t -> {
			solid(t, p);
			carve(t, p, 2, 0, 4, length - 1, 0, 3);
			for (int z = 0; z < length; z++) {
				t.set(3, 1, z, rail("north_south"));
			}
			for (int z = 2; z < length - 1; z += 4) {
				timberFrameZ(t, p, z);
			}
			if (withOreSides) {
				t.set(1, 2, 4, vanillaBlock("iron_ore"));
				t.set(5, 2, 10, vanillaBlock("copper_ore"));
				t.set(1, 1, 11, vanillaBlock("coal_ore"));
			}
			t.set(3, 3, length / 2, lantern(true));
			door(f, t, 3, 0, 0, "north");
			door(f, t, 3, 0, length - 1, "south");
		});
	}

	private static byte[] oreSeam(JigsawFamily f) {
		StructurePalette p = f.palette();
		return build(9, 5, 9, t -> {
			solid(t, p);
			carve(t, p, 3, 0, 5, 8, 0, 3);
			carve(t, p, 1, 2, 7, 6, 0, 3);
			for (int z = 0; z <= 8; z++) t.set(4, 1, z, rail("north_south"));
			// Rich mineral veins on both alcove walls.
			t.set(0, 1, 3, vanillaBlock("iron_ore"));
			t.set(0, 2, 4, vanillaBlock("gold_ore"));
			t.set(0, 1, 5, vanillaBlock("raw_iron_block"));
			t.set(8, 1, 3, vanillaBlock("copper_ore"));
			t.set(8, 2, 4, vanillaBlock("lapis_ore"));
			t.set(8, 1, 5, vanillaBlock("coal_ore"));
			t.set(1, 1, 2, p.log("y"));
			t.set(1, 2, 2, p.log("y"));
			t.set(7, 1, 6, p.log("y"));
			t.set(7, 2, 6, p.log("y"));
			t.setChest(2, 1, 4, "east", "minecraft:chests/abandoned_mineshaft");
			t.setBarrel(6, 1, 4, "minecraft:chests/village/village_toolsmith");
			t.set(4, 3, 4, lantern(true));
			door(f, t, 4, 0, 0, "north");
			door(f, t, 4, 0, 8, "south");
		});
	}

	private static byte[] collapsed(JigsawFamily f) {
		StructurePalette p = f.palette();
		return build(7, 5, 9, t -> {
			solid(t, p);
			carve(t, p, 2, 0, 4, 8, 0, 3);
			t.set(3, 1, 0, rail("north_south"));
			t.set(3, 1, 1, rail("north_south"));
			t.set(3, 1, 7, rail("north_south"));
			t.set(3, 1, 8, rail("north_south"));
			for (int z = 3; z <= 6; z++) {
				t.set(2, 1, z, p.stone());
				if (z % 2 == 0) t.set(2, 2, z, p.stone());
				if (z == 4 || z == 5) t.set(4, 1, z, p.weathered(4, 1, z));
			}
			t.set(3, 3, 4, p.planks());
			t.set(3, 3, 5, vanillaBlock("cobweb"));
			t.set(4, 3, 3, vanillaBlock("cobweb"));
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
			t.set(3, 1, 0, rail("north_south"));
			t.set(3, 1, 1, rail("north_south"));
			t.set(3, 1, 2, rail("north_south"));
			t.set(3, 1, 3, rail("north_east"));
			t.set(4, 1, 3, rail("east_west"));
			t.set(5, 1, 3, rail("east_west"));
			t.set(6, 1, 3, rail("east_west"));
			t.set(3, 3, 3, lantern(true));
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
			for (int x = 0; x <= 6; x++) t.set(x, 1, 3, rail("east_west"));
			t.set(3, 1, 0, rail("north_south"));
			t.set(3, 1, 1, rail("north_south"));
			t.set(3, 1, 2, rail("north_south"));
			t.setBarrel(3, 1, 4, "minecraft:chests/abandoned_mineshaft");
			t.set(3, 3, 3, lantern(true));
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
			for (int z = 0; z <= 6; z++) t.set(3, 1, z, rail("north_south"));
			for (int x : new int[] {0, 1, 2, 4, 5, 6}) t.set(x, 1, 3, rail("east_west"));
			for (int[] post : new int[][] {{2, 2}, {4, 2}, {2, 4}, {4, 4}}) {
				t.fill(post[0], 1, post[1], post[0], 3, post[1], p.fence(false, false, false, false));
			}
			t.set(3, 3, 3, lantern(true));
			door(f, t, 3, 0, 0, "north");
			door(f, t, 3, 0, 6, "south");
			door(f, t, 6, 0, 3, "east");
			door(f, t, 0, 0, 3, "west");
		});
	}

	private static byte[] ramp(JigsawFamily f) {
		StructurePalette p = f.palette();
		return build(7, 9, 11, t -> {
			solid(t, p);
			for (int z = 0; z <= 10; z++) {
				boolean step = z >= 2 && z <= 5;
				int floorY = z <= 1 ? 4 : (step ? 6 - z : 0);
				for (int x = 2; x <= 4; x++) {
					t.set(x, floorY, z, step ? p.woodStairs("north", "bottom") : p.stone());
				}
				t.clear(2, floorY + 1, z, 4, floorY + 3, z);
			}
			t.set(3, 3, 8, lantern(true));
			door(f, t, 3, 4, 0, "north");
			door(f, t, 3, 0, 10, "south");
		});
	}

	// --- Specialized mine rooms --------------------------------------------------------------

	private static byte[] assayOffice(JigsawFamily f) {
		StructurePalette p = f.palette();
		return build(11, 6, 11, t -> {
			solid(t, p);
			carve(t, p, 1, 1, 9, 9, 0, 4);
			carve(t, p, 4, 0, 6, 0, 0, 3);
			carve(t, p, 10, 4, 10, 6, 0, 3);
			t.fill(1, 0, 1, 9, 0, 9, p.planks());
			t.set(1, 1, 2, vanillaBlock("blast_furnace", "facing", "east", "lit", "false"));
			t.set(1, 1, 3, vanillaBlock("blast_furnace", "facing", "east", "lit", "false"));
			t.set(1, 1, 5, vanillaBlock("smithing_table"));
			t.set(1, 1, 6, facing("anvil", "north"));
			t.fill(1, 1, 9, 5, 2, 9, vanillaBlock("bookshelf"));
			t.set(7, 1, 8, facing("lectern", "north"));
			t.set(8, 1, 8, vanillaBlock("cartography_table"));
			t.set(5, 1, 5, p.planks());
			t.set(5, 2, 5, lantern(false));
			t.setChest(2, 1, 8, "east", "minecraft:chests/village/village_toolsmith");
			t.setBarrel(8, 1, 2, "minecraft:chests/abandoned_mineshaft");
			door(f, t, 5, 0, 0, "north");
			door(f, t, 10, 0, 5, "east");
		});
	}

	private static byte[] oreVault(JigsawFamily f) {
		StructurePalette p = f.palette();
		return build(9, 6, 11, t -> {
			solid(t, p);
			carve(t, p, 1, 1, 7, 9, 0, 4);
			carve(t, p, 3, 0, 5, 0, 0, 3);
			t.fill(1, 0, 1, 7, 0, 9, p::floor);
			// Iron-bar security screen with center gap.
			for (int x : new int[] {1, 2, 6, 7}) {
				t.fill(x, 1, 4, x, 3, 4, ironBars());
			}
			t.fill(3, 3, 4, 5, 3, 4, p.accentBricks());
			// Stacked ore ingots/blocks and treasure chests.
			t.set(1, 1, 8, vanillaBlock("raw_iron_block"));
			t.set(2, 1, 8, vanillaBlock("raw_copper_block"));
			t.set(1, 2, 8, vanillaBlock("raw_gold_block"));
			t.set(6, 1, 8, vanillaBlock("coal_block"));
			t.set(7, 1, 8, vanillaBlock("lapis_block"));
			t.setChest(4, 1, 8, "north", "minecraft:chests/stronghold_crossing");
			t.setBarrel(2, 1, 6, "minecraft:chests/abandoned_mineshaft");
			t.setBarrel(6, 1, 6, "minecraft:chests/abandoned_mineshaft");
			t.set(4, 4, 7, lantern(true));
			door(f, t, 4, 0, 0, "north");
		});
	}

	private static byte[] quarryPit(JigsawFamily f) {
		StructurePalette p = f.palette();
		return build(11, 9, 11, t -> {
			solid(t, p);
			carve(t, p, 1, 1, 9, 9, 2, 5);
			carve(t, p, 3, 3, 7, 7, 0, 7);
			carve(t, p, 4, 0, 6, 0, 2, 3);
			carve(t, p, 4, 10, 6, 10, 2, 3);
			// Timber crane platform overhanging the pit.
			t.fill(1, 3, 1, 3, 3, 9, p.planks());
			for (int z : new int[] {2, 5, 8}) {
				t.fill(3, 1, z, 3, 6, z, p.log("y"));
			}
			t.set(5, 1, 5, vanillaBlock("iron_ore"));
			t.set(6, 1, 5, vanillaBlock("gold_ore"));
			t.set(5, 1, 6, vanillaBlock("redstone_ore"));
			t.setChest(8, 3, 5, "west", "minecraft:chests/abandoned_mineshaft");
			t.set(5, 7, 5, lantern(true));
			door(f, t, 5, 2, 0, "north");
			door(f, t, 5, 2, 10, "south");
		});
	}

	private static byte[] spawnerExcavation(JigsawFamily f) {
		StructurePalette p = f.palette();
		return build(9, 6, 9, t -> {
			solid(t, p);
			carve(t, p, 1, 1, 7, 7, 0, 4);
			carve(t, p, 3, 0, 5, 0, 0, 3);
			t.setSpawner(4, 1, 5, f.context().spawnerMob());
			t.setChest(2, 1, 6, "east", "minecraft:chests/abandoned_mineshaft");
			t.setChest(6, 1, 6, "west", "minecraft:chests/simple_dungeon");
			for (int[] corner : new int[][] {{1, 1}, {7, 1}, {1, 7}, {7, 7}}) {
				t.set(corner[0], 4, corner[1], vanillaBlock("cobweb"));
			}
			t.set(4, 2, 5, vanillaBlock("cobweb"));
			door(f, t, 4, 0, 0, "north");
		});
	}

	// --- Caps --------------------------------------------------------------------------------

	private static byte[] capFace(JigsawFamily f) {
		StructurePalette p = f.palette();
		return build(7, 5, 3, t -> {
			solid(t, p);
			carve(t, p, 2, 0, 4, 1, 0, 3);
			t.set(2, 2, 2, vanillaBlock("iron_ore"));
			t.set(3, 1, 2, vanillaBlock("coal_ore"));
			t.set(4, 2, 2, vanillaBlock("copper_ore"));
			t.set(3, 3, 1, lantern(true));
			JigsawFamily.door(t, 3, 0, 0, "north", f.connector("drift"), f.connector("drift"), "minecraft:empty", p.stone());
		});
	}

	private static byte[] capCaveIn(JigsawFamily f) {
		StructurePalette p = f.palette();
		return build(7, 5, 3, t -> {
			solid(t, p);
			carve(t, p, 2, 0, 4, 1, 0, 3);
			t.fill(2, 1, 2, 4, 3, 2, p::weathered);
			t.set(2, 1, 1, p.stone());
			t.set(4, 1, 1, p.stone());
			t.set(3, 3, 1, vanillaBlock("cobweb"));
			JigsawFamily.door(t, 3, 0, 0, "north", f.connector("drift"), f.connector("drift"), "minecraft:empty", p.stone());
		});
	}

	private static byte[] capBulkhead(JigsawFamily f) {
		StructurePalette p = f.palette();
		return build(7, 5, 3, t -> {
			solid(t, p);
			carve(t, p, 2, 0, 4, 1, 0, 3);
			t.fill(2, 1, 2, 4, 3, 2, p.planks());
			t.fill(2, 1, 2, 2, 3, 2, p.log("y"));
			t.fill(4, 1, 2, 4, 3, 2, p.log("y"));
			t.setBarrel(2, 1, 1, "minecraft:chests/abandoned_mineshaft");
			t.set(3, 3, 1, lantern(true));
			JigsawFamily.door(t, 3, 0, 0, "north", f.connector("drift"), f.connector("drift"), "minecraft:empty", p.stone());
		});
	}
}
