package net.vampirestudios.geogenesis_dimensions.structure.jigsaw;

import net.vampirestudios.geogenesis_dimensions.SurfaceRuleGenerator;
import net.vampirestudios.geogenesis_dimensions.structure.StructureJson;
import net.vampirestudios.geogenesis_dimensions.structure.StructurePalette;
import net.vampirestudios.geogenesis_dimensions.structure.TemplateBuilder;
import net.vampirestudios.geogenesis_dimensions.structure.TerrainAdaptation;

import java.util.List;

import static net.vampirestudios.geogenesis_dimensions.structure.StructureBlocks.*;
import static net.vampirestudios.geogenesis_dimensions.structure.jigsaw.JigsawFamily.build;

/**
 * Liminal Facility: a sprawling multi-piece jigsaw complex built specifically for
 * {@code MEGASTRUCTURE} dimensions. Every piece is exactly one storey tall and aligned flush to an
 * exact storey floor from {@link SurfaceRuleGenerator.MegastructureLayout}, linking a fluorescent
 * reception hub to office corridors, cubicle bullpens, velvet hotel wings, server annexes,
 * observation labs, flooded poolroom halls, break rooms, archive stacks, and a guarded
 * containment vault.
 */
final class BackroomsFacilityStructure {

	private BackroomsFacilityStructure() {}

	static void register(JigsawStructures.Context context, SurfaceRuleGenerator.MegastructureLayout layout) {
		// Pieces fill one whole storey: floor on the storey's floor plane, ceiling right under the next
		int h = layout.storey();
		JigsawFamily f = new JigsawFamily(context, "backrooms_facility");
		f.writeProcessors(JigsawStructures.weatheringRules(context, List.of(
				StructureJson.randomReplaceRule("minecraft:air", 0.004, "minecraft:cobweb"))));

		f.newPool("start")
				.add("reception_hub", 1, receptionHub(f, h))
				.write();

		f.newPool("sectors")
				.add("office_corridor", 20, officeCorridor(f, h))
				.add("cubicle_bullpen", 14, cubicleBullpen(f, h))
				.add("hotel_wing", 12, hotelWing(f, h))
				.add("server_annex", 10, serverAnnex(f, h))
				.add("observation_lab", 10, observationLab(f, h))
				.add("flooded_hall", 9, floodedHall(f, h))
				.add("turn", 14, turn(f, h))
				.add("junction", 12, junction(f, h))
				.add("break_room", 8, breakRoom(f, h))
				.add("archive_annex", 7, archiveAnnex(f, h))
				.add("containment_vault", 5, containmentVault(f, h))
				.fallback("caps")
				.write();

		f.newPool("caps")
				.add("cap_locked_door", 3, capLockedDoor(f, h))
				.add("cap_janitor_closet", 2, capJanitorCloset(f, h))
				.write();

		int targetStorey = Math.max(1, Math.min(3, layout.storeys() / 2));
		int startY = layout.storeyY(targetStorey);

		JigsawStructures.writeStructure(f, "start", 7, startY, null,
				TerrainAdaptation.NONE, "underground_structures", 84, 24, 48, 20,
				List.of(StructureJson.SpawnOverride.pieceMonsters(
						new StructureJson.MobSpawn("minecraft:enderman", 4, 1, 2),
						new StructureJson.MobSpawn("minecraft:skeleton", 4, 1, 2),
						new StructureJson.MobSpawn("minecraft:silverfish", 3, 1, 3)
				)));
	}

	private static void door(JigsawFamily f, TemplateBuilder t, int x, int z, String facing) {
		JigsawFamily.door(t, x, 0, z, facing, f.connector("door"), f.connector("door"), f.pool("sectors"),
				vanillaBlock("polished_andesite"));
	}

	private static void shell(TemplateBuilder t, net.minecraft.nbt.CompoundTag floor,
			net.minecraft.nbt.CompoundTag wall, net.minecraft.nbt.CompoundTag ceiling) {
		t.fill(0, 0, 0, t.width() - 1, t.height() - 1, t.depth() - 1, wall);
		t.clear(1, 1, 1, t.width() - 2, t.height() - 2, t.depth() - 2);
		t.fill(1, 0, 1, t.width() - 2, 0, t.depth() - 2, floor);
		t.fill(1, t.height() - 1, 1, t.width() - 2, t.height() - 1, t.depth() - 2, ceiling);
	}

	private static void openDoor(TemplateBuilder t, int x0, int z0, int x1, int z1) {
		t.fill(x0, 0, z0, x1, 0, z1, vanillaBlock("polished_andesite"));
		t.clear(x0, 1, z0, x1, 4, z1);
	}

	// --- Start: Reception Hub ----------------------------------------------------------------

	private static byte[] receptionHub(JigsawFamily f, int h) {
		StructurePalette p = f.palette();
		return build(13, h, 13, t -> {
			shell(t, vanillaBlock("smooth_quartz"), vanillaBlock("terracotta"), vanillaBlock("polished_andesite"));
			openDoor(t, 5, 0, 7, 0);
			openDoor(t, 5, 12, 7, 12);
			openDoor(t, 0, 5, 0, 7);
			openDoor(t, 12, 5, 12, 7);

			// Fluorescent light grid.
			for (int x : new int[] {3, 6, 9}) {
				for (int z : new int[] {3, 9}) {
					t.set(x, h - 1, z, vanillaBlock("pearlescent_froglight"));
				}
			}

			// Central security reception booth with glass partition and explorer map stash.
			t.fill(4, 1, 5, 8, 1, 7, vanillaBlock("polished_deepslate"));
			t.clear(5, 1, 6, 7, 1, 6);
			t.fill(4, 2, 5, 8, 2, 5, vanillaBlock("glass_pane"));
			t.set(6, 2, 5, facing("lectern", "north"));
			t.setChest(5, 1, 6, "north", p.explorerMapLoot());
			t.setChest(7, 1, 6, "north", p.loreLoot());

			// Waiting benches & corner planters.
			t.set(2, 1, 2, vanillaBlock("moss_block"));
			t.set(2, 2, 2, vanillaBlock("azalea"));
			t.set(10, 1, 2, vanillaBlock("moss_block"));
			t.set(10, 2, 2, vanillaBlock("flowering_azalea"));
			t.set(2, 1, 10, vanillaBlock("oak_stairs", "facing", "north", "half", "bottom"));
			t.set(3, 1, 10, vanillaBlock("oak_stairs", "facing", "north", "half", "bottom"));
			t.set(9, 1, 10, vanillaBlock("oak_stairs", "facing", "north", "half", "bottom"));
			t.set(10, 1, 10, vanillaBlock("oak_stairs", "facing", "north", "half", "bottom"));

			door(f, t, 6, 0, "north");
			door(f, t, 6, 12, "south");
			door(f, t, 0, 6, "west");
			door(f, t, 12, 6, "east");
		});
	}

	// --- Passages & Sectors ------------------------------------------------------------------

	private static byte[] officeCorridor(JigsawFamily f, int h) {
		return build(7, h, 11, t -> {
			shell(t, vanillaBlock("yellow_terracotta"), vanillaBlock("smooth_sandstone"), vanillaBlock("polished_andesite"));
			openDoor(t, 2, 0, 4, 0);
			openDoor(t, 2, 10, 4, 10);
			for (int z : new int[] {3, 7}) {
				t.set(3, h - 1, z, vanillaBlock("ochre_froglight"));
				t.set(1, 1, z, vanillaBlock("stripped_spruce_log", "axis", "y"));
				t.set(5, 1, z, vanillaBlock("stripped_spruce_log", "axis", "y"));
			}
			door(f, t, 3, 0, "north");
			door(f, t, 3, 10, "south");
		});
	}

	private static byte[] cubicleBullpen(JigsawFamily f, int h) {
		StructurePalette p = f.palette();
		return build(13, h, 13, t -> {
			shell(t, vanillaBlock("yellow_terracotta"), vanillaBlock("smooth_sandstone"), vanillaBlock("polished_andesite"));
			openDoor(t, 5, 0, 7, 0);
			openDoor(t, 5, 12, 7, 12);
			openDoor(t, 0, 5, 0, 7);
			openDoor(t, 12, 5, 12, 7);

			for (int x : new int[] {3, 9}) {
				for (int z : new int[] {3, 9}) {
					t.set(x, h - 1, z, vanillaBlock("ochre_froglight"));
				}
			}

			// Four divided office cubicles in the corners with desks, chairs, and potted plants.
			for (int[] c : new int[][] {{2, 2}, {9, 2}, {2, 9}, {9, 9}}) {
				t.fill(c[0], 1, c[1], c[0] + 1, 1, c[1], vanillaBlock("spruce_planks"));
				t.set(c[0], 2, c[1], vanillaBlock("flower_pot"));
				t.set(c[0] + 1, 1, c[1] + 1, vanillaBlock("spruce_stairs", "facing", "north", "half", "bottom"));
			}
			t.setBarrel(1, 1, 1, p.survivalLoot());
			t.setBarrel(11, 1, 11, p.loreLoot());

			door(f, t, 6, 0, "north");
			door(f, t, 6, 12, "south");
			door(f, t, 0, 6, "west");
			door(f, t, 12, 6, "east");
		});
	}

	/** Crimson-carpeted vintage hotel wing with flanking guest-room alcoves and warm sconces. */
	private static byte[] hotelWing(JigsawFamily f, int h) {
		StructurePalette p = f.palette();
		return build(11, h, 13, t -> {
			shell(t, vanillaBlock("red_wool"), vanillaBlock("dark_oak_planks"), vanillaBlock("smooth_quartz"));
			openDoor(t, 4, 0, 6, 0);
			openDoor(t, 4, 12, 6, 12);

			// Gold runner carpet down the hotel corridor.
			for (int z = 1; z <= 11; z++) {
				t.set(5, 1, z, vanillaBlock("yellow_carpet"));
			}
			for (int z : new int[] {3, 6, 9}) {
				t.set(5, h - 1, z, vanillaBlock("ochre_froglight"));
			}

			// Partition walls separating two compact guest suites on west (x=1..3) and east (x=7..9).
			t.fill(3, 1, 2, 3, 5, 10, vanillaBlock("dark_oak_planks"));
			t.fill(7, 1, 2, 7, 5, 10, vanillaBlock("dark_oak_planks"));
			t.clear(3, 1, 6, 3, 3, 6);
			t.clear(7, 1, 6, 7, 3, 6);

			t.set(1, 1, 4, vanillaBlock("red_bed", "facing", "south", "part", "head", "occupied", "false"));
			t.set(1, 1, 5, vanillaBlock("red_bed", "facing", "south", "part", "foot", "occupied", "false"));
			t.setChest(1, 1, 9, "east", p.loreLoot());

			t.set(9, 1, 4, vanillaBlock("red_bed", "facing", "south", "part", "head", "occupied", "false"));
			t.set(9, 1, 5, vanillaBlock("red_bed", "facing", "south", "part", "foot", "occupied", "false"));
			t.setBarrel(9, 1, 9, p.survivalLoot());

			t.set(4, 3, 6, lantern(true));
			t.set(6, 3, 6, lantern(true));

			door(f, t, 5, 0, "north");
			door(f, t, 5, 12, "south");
		});
	}

	private static byte[] serverAnnex(JigsawFamily f, int h) {
		StructurePalette p = f.palette();
		return build(11, h, 11, t -> {
			shell(t, vanillaBlock("deepslate_tiles"), vanillaBlock("deepslate_bricks"), vanillaBlock("polished_blackstone"));
			openDoor(t, 4, 0, 6, 0);
			openDoor(t, 4, 10, 6, 10);

			for (int x : new int[] {2, 8}) {
				for (int z : new int[] {2, 4, 6, 8}) {
					t.set(x, 1, z, vanillaBlock("deepslate_tiles"));
					t.set(x, 2, z, vanillaBlock("waxed_copper_bulb", "lit", "true"));
					t.set(x, 3, z, vanillaBlock("deepslate_tiles"));
					t.set(x, 4, z, ironBars());
				}
			}
			t.set(5, h - 1, 3, vanillaBlock("sea_lantern"));
			t.set(5, h - 1, 7, vanillaBlock("sea_lantern"));
			t.setChest(1, 1, 5, "east", p.loreLoot());
			t.setBarrel(9, 1, 5, p.survivalLoot());

			door(f, t, 5, 0, "north");
			door(f, t, 5, 10, "south");
		});
	}

	private static byte[] observationLab(JigsawFamily f, int h) {
		StructurePalette p = f.palette();
		return build(11, h, 11, t -> {
			shell(t, vanillaBlock("smooth_quartz"), vanillaBlock("quartz_bricks"), vanillaBlock("smooth_quartz"));
			openDoor(t, 4, 0, 6, 0);
			openDoor(t, 4, 10, 6, 10);

			// Glass-walled anomaly specimen chamber on the east half (x=6..9, z=3..7).
			for (int z = 3; z <= 7; z++) {
				t.fill(6, 1, z, 6, 5, z, vanillaBlock("cyan_stained_glass"));
			}
			t.set(8, 1, 5, vanillaBlock("polished_deepslate"));
			t.set(8, 2, 5, vanillaBlock("amethyst_block"));
			t.set(8, 3, 5, vanillaBlock("sea_lantern"));
			t.set(8, 4, 5, vanillaBlock("amethyst_block"));

			// Scientist desk & research logbook facing the specimen glass.
			t.fill(2, 1, 4, 2, 1, 6, vanillaBlock("polished_andesite"));
			t.set(2, 2, 5, facing("lectern", "east"));
			t.set(2, 2, 4, vanillaBlock("brewing_stand"));
			t.setChest(2, 1, 8, "east", p.survivalLoot());
			t.set(5, h - 1, 5, vanillaBlock("sea_lantern"));

			door(f, t, 5, 0, "north");
			door(f, t, 5, 10, "south");
		});
	}

	private static byte[] floodedHall(JigsawFamily f, int h) {
		return build(9, h, 11, t -> {
			shell(t, vanillaBlock("quartz_bricks"), vanillaBlock("quartz_bricks"), vanillaBlock("smooth_quartz"));
			openDoor(t, 3, 0, 5, 0);
			openDoor(t, 3, 10, 5, 10);

			// Recessed ankle-deep water channel running between tiled walkways.
			t.fill(2, 1, 2, 6, 1, 8, water());
			t.set(4, 0, 3, vanillaBlock("sea_lantern"));
			t.set(4, 0, 7, vanillaBlock("sea_lantern"));
			t.set(1, 1, 2, vanillaBlock("smooth_quartz"));
			t.fill(1, 1, 1, 1, 1, 9, vanillaBlock("smooth_quartz"));
			t.fill(7, 1, 1, 7, 1, 9, vanillaBlock("smooth_quartz"));
			t.set(4, h - 1, 5, vanillaBlock("pearlescent_froglight"));

			door(f, t, 4, 0, "north");
			door(f, t, 4, 10, "south");
		});
	}

	private static byte[] turn(JigsawFamily f, int h) {
		return build(7, h, 7, t -> {
			shell(t, vanillaBlock("yellow_terracotta"), vanillaBlock("smooth_sandstone"), vanillaBlock("polished_andesite"));
			openDoor(t, 2, 0, 4, 0);
			openDoor(t, 6, 2, 6, 4);
			t.set(3, h - 1, 3, vanillaBlock("ochre_froglight"));
			door(f, t, 3, 0, "north");
			door(f, t, 6, 3, "east");
		});
	}

	private static byte[] junction(JigsawFamily f, int h) {
		return build(9, h, 9, t -> {
			shell(t, vanillaBlock("smooth_quartz"), vanillaBlock("terracotta"), vanillaBlock("polished_andesite"));
			openDoor(t, 3, 0, 5, 0);
			openDoor(t, 8, 3, 8, 5);
			openDoor(t, 0, 3, 0, 5);
			t.fill(4, 1, 6, 4, h - 2, 6, vanillaBlock("polished_andesite"));
			t.set(4, 3, 5, lantern(false));
			t.set(4, h - 1, 4, vanillaBlock("pearlescent_froglight"));
			door(f, t, 4, 0, "north");
			door(f, t, 8, 4, "east");
			door(f, t, 0, 4, "west");
		});
	}

	// --- Branch Rooms ------------------------------------------------------------------------

	private static byte[] breakRoom(JigsawFamily f, int h) {
		StructurePalette p = f.palette();
		return build(11, h, 11, t -> {
			shell(t, vanillaBlock("polished_diorite"), vanillaBlock("terracotta"), vanillaBlock("calcite"));
			openDoor(t, 4, 0, 6, 0);

			t.fill(2, 1, 9, 8, 1, 9, vanillaBlock("smooth_quartz"));
			t.set(3, 1, 9, vanillaBlock("furnace", "facing", "north", "lit", "true"));
			t.set(5, 1, 9, vanillaBlock("water_cauldron", "level", "3"));
			t.set(7, 1, 9, vanillaBlock("crafting_table"));
			t.set(4, 1, 5, vanillaBlock("oak_planks"));
			t.set(6, 1, 5, vanillaBlock("oak_planks"));
			t.set(3, 1, 5, vanillaBlock("oak_stairs", "facing", "east", "half", "bottom"));
			t.set(7, 1, 5, vanillaBlock("oak_stairs", "facing", "west", "half", "bottom"));
			t.setBarrel(1, 1, 9, p.survivalLoot());
			t.setBarrel(9, 1, 9, p.survivalLoot());
			t.set(5, h - 1, 5, vanillaBlock("pearlescent_froglight"));

			door(f, t, 5, 0, "north");
		});
	}

	private static byte[] archiveAnnex(JigsawFamily f, int h) {
		StructurePalette p = f.palette();
		return build(11, h, 11, t -> {
			shell(t, vanillaBlock("oak_planks"), vanillaBlock("stone_bricks"), vanillaBlock("polished_andesite"));
			openDoor(t, 4, 0, 6, 0);

			for (int x : new int[] {2, 8}) {
				t.fill(x, 1, 2, x, 4, 8, vanillaBlock("bookshelf"));
			}
			t.fill(3, 1, 9, 7, 4, 9, vanillaBlock("bookshelf"));
			t.set(5, 1, 6, facing("lectern", "north"));
			t.setChest(4, 1, 8, "north", p.loreLoot());
			t.setChest(6, 1, 8, "north", p.explorerMapLoot());
			t.set(5, h - 1, 5, vanillaBlock("ochre_froglight"));

			door(f, t, 5, 0, "north");
		});
	}

	private static byte[] containmentVault(JigsawFamily f, int h) {
		StructurePalette p = f.palette();
		return build(13, h, 13, t -> {
			shell(t, vanillaBlock("polished_deepslate"), vanillaBlock("deepslate_bricks"), vanillaBlock("polished_blackstone"));
			openDoor(t, 5, 0, 7, 0);

			// Iron-bar blast bulkhead with narrow central security breach.
			for (int x : new int[] {1, 2, 3, 4, 8, 9, 10, 11}) {
				t.fill(x, 1, 4, x, 5, 4, ironBars());
			}
			// Central glowing containment core & spawner encounter.
			t.fill(5, 1, 7, 7, 1, 9, vanillaBlock("polished_blackstone"));
			t.setSpawner(6, 2, 8, f.context().spawnerMob());
			t.set(6, 4, 8, vanillaBlock("amethyst_block"));
			t.set(6, 5, 8, vanillaBlock("sea_lantern"));

			// Triple vault reward chests along the rear wall.
			t.setChest(4, 1, 11, "north", "minecraft:chests/end_city_treasure");
			t.setChest(6, 1, 11, "north", p.relayLoot());
			t.setChest(8, 1, 11, "north", p.loreLoot());

			for (int x : new int[] {3, 9}) {
				t.set(x, h - 1, 3, vanillaBlock("waxed_copper_bulb", "lit", "true"));
				t.set(x, h - 1, 9, vanillaBlock("sea_lantern"));
			}

			door(f, t, 6, 0, "north");
		});
	}

	// --- Caps --------------------------------------------------------------------------------

	private static byte[] capLockedDoor(JigsawFamily f, int h) {
		return build(7, h, 2, t -> {
			t.fill(0, 0, 0, 6, h - 1, 1, vanillaBlock("polished_andesite"));
			t.fill(2, 1, 0, 4, 3, 0, vanillaBlock("iron_block"));
			t.set(3, 4, 0, vanillaBlock("waxed_copper_bulb", "lit", "true"));
			JigsawFamily.door(t, 3, 0, 0, "north", f.connector("door"), f.connector("door"),
					"minecraft:empty", vanillaBlock("polished_andesite"));
		});
	}

	private static byte[] capJanitorCloset(JigsawFamily f, int h) {
		StructurePalette p = f.palette();
		return build(7, h, 4, t -> {
			shell(t, vanillaBlock("polished_andesite"), vanillaBlock("smooth_stone"), vanillaBlock("polished_andesite"));
			openDoor(t, 2, 0, 4, 0);
			t.set(2, 1, 2, vanillaBlock("water_cauldron", "level", "2"));
			t.setBarrel(4, 1, 2, p.survivalLoot());
			t.set(3, 5, 2, lantern(true));
			JigsawFamily.door(t, 3, 0, 0, "north", f.connector("door"), f.connector("door"),
					"minecraft:empty", vanillaBlock("polished_andesite"));
		});
	}
}
