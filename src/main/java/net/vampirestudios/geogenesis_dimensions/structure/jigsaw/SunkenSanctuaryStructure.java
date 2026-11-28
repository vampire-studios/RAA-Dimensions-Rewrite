package net.vampirestudios.geogenesis_dimensions.structure.jigsaw;

import net.minecraft.resources.Identifier;
import net.vampirestudios.geogenesis_dimensions.structure.StructureJson;
import net.vampirestudios.geogenesis_dimensions.structure.StructurePalette;
import net.vampirestudios.geogenesis_dimensions.structure.TemplateBuilder;
import net.vampirestudios.geogenesis_dimensions.structure.TerrainAdaptation;

import java.util.List;

import static net.vampirestudios.geogenesis_dimensions.structure.StructureBlocks.*;
import static net.vampirestudios.geogenesis_dimensions.structure.jigsaw.JigsawFamily.build;

/**
 * Sunken Sanctuary / Flooded Vault: a multi-piece underwater jigsaw complex resting on
 * the seabed of oceanic worlds and ocean biomes. Flooded colonnades, drowned courtyards,
 * abyssal shrines, and rare air-sealed glass reliquaries branch outward from a grand nave.
 */
final class SunkenSanctuaryStructure {

	private SunkenSanctuaryStructure() {}

	static void register(JigsawStructures.Context context, List<Identifier> oceanBiomes) {
		if (oceanBiomes.isEmpty()) return;
		JigsawStructures.Context oceanContext = new JigsawStructures.Context(
				context.rrp(),
				context.dimensionPath(),
				context.palette(),
				oceanBiomes,
				context.decay(),
				context.dimensionSalt(),
				context.spawnerMob(),
				context.civilized()
		);

		JigsawFamily f = new JigsawFamily(oceanContext, "sunken_sanctuary");
		f.writeProcessors(JigsawStructures.weatheringRules(oceanContext, List.of()));

		f.newPool("start").add("nave", 1, nave(f)).write();
		f.newPool("halls")
				.add("colonnade", 22, colonnade(f))
				.add("cloister_turn", 12, cloisterTurn(f))
				.add("cloister_tee", 10, cloisterTee(f))
				.add("drowned_courtyard", 8, drownedCourtyard(f))
				.add("sealed_reliquary", 5, sealedReliquary(f))
				.add("flooded_vault", 6, floodedVault(f))
				.add("abyssal_shrine", 5, abyssalShrine(f))
				.add("spawner_chamber", 4, spawnerChamber(f))
				.fallback("caps")
				.write();
		f.newPool("caps")
				.add("cap_broken_arch", 3, capBrokenArch(f))
				.add("cap_sealed_wall", 2, capSealedWall(f))
				.add("cap_statue_niche", 2, capStatueNiche(f))
				.write();

		JigsawStructures.writeStructure(f, "start", 6, -1, "OCEAN_FLOOR_WG",
				TerrainAdaptation.BEARD_THIN, "surface_structures", 64, 32, 42, 18,
				List.of(StructureJson.SpawnOverride.monsters(
						new StructureJson.MobSpawn("minecraft:drowned", 8, 1, 3),
						new StructureJson.MobSpawn("minecraft:guardian", 3, 1, 2)
				)));
	}

	// --- Connectors and flooding helpers -----------------------------------------------------

	private static void gate(JigsawFamily f, TemplateBuilder t, int x, int z, String facing) {
		JigsawFamily.door(t, x, 0, z, facing, f.connector("hall"), f.connector("hall"), f.pool("halls"),
				f.palette().polished());
	}

	private static void flood(TemplateBuilder t, int x0, int y0, int z0, int x1, int y1, int z1) {
		t.fill(x0, y0, z0, x1, y1, z1, water());
	}

	// --- Start: Grand sunken nave ------------------------------------------------------------

	private static byte[] nave(JigsawFamily f) {
		StructurePalette p = f.palette();
		return build(13, 10, 13, t -> {
			t.fill(0, 0, 0, 12, 0, 12, p::floor);
			flood(t, 1, 1, 1, 11, 8, 11);

			// Outer walls with grand four-way archways.
			for (int x = 0; x < 13; x++) {
				for (int z = 0; z < 13; z++) {
					boolean edge = x == 0 || x == 12 || z == 0 || z == 12;
					if (!edge) continue;
					t.fill(x, 1, z, x, 7, z, p::wall);
				}
			}
			for (int[] corner : new int[][] {{0, 0}, {12, 0}, {0, 12}, {12, 12}}) {
				t.fill(corner[0], 1, corner[1], corner[0], 9, corner[1], p.accentPolished());
				t.set(corner[0], 9, corner[1], vanillaBlock("sea_lantern"));
			}
			// Arch openings on all four sides (3 wide x 4 tall).
			flood(t, 5, 1, 0, 7, 4, 0);
			flood(t, 5, 1, 12, 7, 4, 12);
			flood(t, 0, 1, 5, 0, 4, 7);
			flood(t, 12, 1, 5, 12, 4, 7);
			for (int[] keystone : new int[][] {{6, 0}, {6, 12}, {0, 6}, {12, 6}}) {
				t.set(keystone[0], 5, keystone[1], vanillaBlock("prismarine_bricks"));
			}

			// Stepped prismarine-trimmed roof leaving a central oculus.
			t.fill(1, 8, 1, 11, 8, 11, p.bricks());
			flood(t, 4, 8, 4, 8, 8, 8);
			for (int x = 3; x <= 9; x++) {
				t.set(x, 9, 3, p.polishedSlab("bottom"));
				t.set(x, 9, 9, p.polishedSlab("bottom"));
			}
			for (int z = 4; z <= 8; z++) {
				t.set(3, 9, z, p.polishedSlab("bottom"));
				t.set(9, 9, z, p.polishedSlab("bottom"));
			}

			// Interior fluted pillars & central altar.
			for (int[] pillar : new int[][] {{3, 3}, {9, 3}, {3, 9}, {9, 9}}) {
				t.fill(pillar[0], 1, pillar[1], pillar[0], 7, pillar[1], p.accentPolished());
				t.set(pillar[0], 4, pillar[1], vanillaBlock("sea_lantern"));
			}
			t.fill(5, 1, 5, 7, 1, 7, vanillaBlock("dark_prismarine"));
			t.set(6, 2, 6, vanillaBlock("sea_lantern"));
			t.set(6, 3, 6, p.accentChiseled());
			t.set(2, 1, 2, seaPickle(4));
			t.set(10, 1, 10, seaPickle(3));
			t.setChest(6, 1, 9, "north", "minecraft:chests/underwater_ruin_big");

			gate(f, t, 6, 0, "north");
			gate(f, t, 6, 12, "south");
			gate(f, t, 0, 6, "west");
			gate(f, t, 12, 6, "east");
		});
	}

	// --- Flooded halls & vaults --------------------------------------------------------------

	private static byte[] colonnade(JigsawFamily f) {
		StructurePalette p = f.palette();
		return build(9, 7, 11, t -> {
			t.fill(0, 0, 0, 8, 0, 10, p::floor);
			flood(t, 0, 1, 0, 8, 6, 10);
			t.fill(1, 5, 0, 7, 5, 10, p.bricks());
			for (int z = 0; z <= 10; z += 3) {
				t.fill(1, 1, z, 1, 4, z, p.accentPolished());
				t.fill(7, 1, z, 7, 4, z, p.accentPolished());
				t.fill(2, 5, z, 6, 5, z, vanillaBlock("prismarine_bricks"));
			}
			t.set(4, 0, 3, vanillaBlock("sea_lantern"));
			t.set(4, 0, 7, vanillaBlock("sea_lantern"));
			t.set(2, 1, 5, seaPickle(3));
			t.set(6, 1, 5, seaPickle(2));
			gate(f, t, 4, 0, "north");
			gate(f, t, 4, 10, "south");
		});
	}

	private static byte[] cloisterTurn(JigsawFamily f) {
		StructurePalette p = f.palette();
		return build(9, 7, 9, t -> {
			t.fill(0, 0, 0, 8, 0, 8, p::floor);
			flood(t, 0, 1, 0, 8, 6, 8);
			t.fill(0, 1, 0, 8, 5, 8, p::wall);
			flood(t, 2, 1, 0, 6, 4, 6);
			flood(t, 2, 1, 2, 8, 4, 6);
			t.set(4, 0, 4, vanillaBlock("sea_lantern"));
			t.set(2, 1, 6, seaPickle(4));
			gate(f, t, 4, 0, "north");
			gate(f, t, 8, 4, "east");
		});
	}

	private static byte[] cloisterTee(JigsawFamily f) {
		StructurePalette p = f.palette();
		return build(9, 7, 9, t -> {
			t.fill(0, 0, 0, 8, 0, 8, p::floor);
			flood(t, 0, 1, 0, 8, 6, 8);
			t.fill(0, 1, 0, 8, 5, 8, p::wall);
			flood(t, 2, 1, 0, 6, 4, 6);
			flood(t, 0, 1, 2, 8, 4, 6);
			t.set(4, 1, 6, p.accentChiseled());
			t.set(4, 2, 6, vanillaBlock("sea_lantern"));
			gate(f, t, 4, 0, "north");
			gate(f, t, 8, 4, "east");
			gate(f, t, 0, 4, "west");
		});
	}

	private static byte[] drownedCourtyard(JigsawFamily f) {
		StructurePalette p = f.palette();
		return build(13, 7, 13, t -> {
			t.fill(0, 0, 0, 12, 0, 12, p::floor);
			flood(t, 0, 1, 0, 12, 6, 12);
			for (int x = 0; x < 13; x++) {
				for (int z = 0; z < 13; z++) {
					boolean edge = x == 0 || x == 12 || z == 0 || z == 12;
					if (!edge) continue;
					t.fill(x, 1, z, x, 3, z, p::wall);
				}
			}
			flood(t, 5, 1, 0, 7, 3, 0);
			flood(t, 5, 1, 12, 7, 3, 12);
			flood(t, 0, 1, 5, 0, 3, 7);
			flood(t, 12, 1, 5, 12, 3, 7);
			for (int[] pillar : new int[][] {{2, 2}, {10, 2}, {2, 10}, {10, 10}}) {
				t.fill(pillar[0], 1, pillar[1], pillar[0], 5, pillar[1], p.accentPolished());
				t.set(pillar[0], 6, pillar[1], vanillaBlock("sea_lantern"));
			}
			t.fill(5, 1, 5, 7, 1, 7, vanillaBlock("prismarine"));
			t.set(6, 2, 6, vanillaBlock("sea_lantern"));
			t.set(4, 1, 6, seaPickle(3));
			t.set(8, 1, 6, seaPickle(3));
			gate(f, t, 6, 0, "north");
			gate(f, t, 6, 12, "south");
			gate(f, t, 0, 6, "west");
			gate(f, t, 12, 6, "east");
		});
	}

	/** Watertight glass-and-stone air-pocket reliquary with dry interior and high-tier loot. */
	private static byte[] sealedReliquary(JigsawFamily f) {
		StructurePalette p = f.palette();
		return build(11, 7, 11, t -> {
			t.fill(0, 0, 0, 10, 6, 10, p::wall);
			// Outer flooded vestibule leading to airlock door.
			flood(t, 4, 1, 0, 6, 3, 1);
			t.fill(4, 1, 2, 6, 3, 2, p.accentPolished());
			t.clear(5, 1, 2, 5, 2, 2);
			t.setDoor(5, 1, 2, half -> p.door("south", half, "left"));

			// Dry sealed chamber inside!
			t.fill(1, 0, 3, 9, 0, 9, p::floor);
			t.clear(1, 1, 3, 9, 5, 9);
			// Glass observation windows along east/west walls.
			t.fill(0, 2, 4, 0, 4, 8, vanillaBlock("glass"));
			t.fill(10, 2, 4, 10, 4, 8, vanillaBlock("glass"));
			t.fill(3, 6, 5, 7, 6, 7, vanillaBlock("glass"));
			t.set(5, 6, 6, vanillaBlock("sea_lantern"));

			// Dry relic displays.
			t.fill(1, 1, 8, 3, 2, 9, vanillaBlock("bookshelf"));
			t.fill(7, 1, 8, 9, 2, 9, vanillaBlock("bookshelf"));
			t.set(5, 1, 6, p.accentChiseled());
			t.set(5, 2, 6, vanillaBlock("amethyst_block"));
			t.set(5, 3, 6, vanillaBlock("amethyst_cluster", "facing", "up", "waterlogged", "false"));
			t.setChest(5, 1, 8, "north", "minecraft:chests/buried_treasure");
			t.set(2, 1, 4, candles(3, true));
			t.set(8, 1, 4, candles(3, true));

			gate(f, t, 5, 0, "north");
		});
	}

	private static byte[] floodedVault(JigsawFamily f) {
		StructurePalette p = f.palette();
		return build(11, 8, 13, t -> {
			t.fill(0, 0, 0, 10, 0, 12, p::floor);
			t.fill(0, 1, 0, 10, 7, 12, p::wall);
			flood(t, 1, 1, 1, 9, 6, 11);
			flood(t, 4, 1, 0, 6, 4, 0);
			for (int z : new int[] {3, 7, 10}) {
				t.fill(2, 1, z, 2, 6, z, vanillaBlock("prismarine_bricks"));
				t.fill(8, 1, z, 8, 6, z, vanillaBlock("prismarine_bricks"));
				t.fill(2, 6, z, 8, 6, z, vanillaBlock("dark_prismarine"));
			}
			t.fill(4, 1, 9, 6, 1, 10, vanillaBlock("dark_prismarine"));
			t.set(5, 2, 10, vanillaBlock("gold_block"));
			t.set(3, 1, 10, vanillaBlock("sea_lantern"));
			t.set(7, 1, 10, vanillaBlock("sea_lantern"));
			t.setChest(4, 2, 9, "north", "minecraft:chests/underwater_ruin_big");
			t.setChest(6, 2, 9, "north", "minecraft:chests/shipwreck_treasure");
			t.set(2, 1, 5, seaPickle(4));
			t.set(8, 1, 5, seaPickle(4));
			gate(f, t, 5, 0, "north");
		});
	}

	private static byte[] abyssalShrine(JigsawFamily f) {
		StructurePalette p = f.palette();
		return build(9, 8, 11, t -> {
			t.fill(0, 0, 0, 8, 0, 10, p::floor);
			t.fill(0, 1, 0, 8, 7, 10, p::wall);
			flood(t, 1, 1, 1, 7, 6, 9);
			flood(t, 3, 1, 0, 5, 4, 0);
			// Magma bubble-vent channel down the nave.
			for (int z = 2; z <= 7; z++) {
				t.set(4, 0, z, vanillaBlock("magma_block"));
			}
			t.fill(3, 1, 8, 5, 1, 8, p.accentPolished());
			t.set(4, 2, 8, vanillaBlock("sea_lantern"));
			t.set(2, 1, 8, vanillaBlock("decorated_pot", "facing", "north", "cracked", "false", "waterlogged", "true"));
			t.set(6, 1, 8, vanillaBlock("decorated_pot", "facing", "north", "cracked", "true", "waterlogged", "true"));
			t.setChest(4, 1, 9, "north", "minecraft:chests/shipwreck_treasure");
			gate(f, t, 4, 0, "north");
		});
	}

	private static byte[] spawnerChamber(JigsawFamily f) {
		StructurePalette p = f.palette();
		return build(9, 7, 11, t -> {
			t.fill(0, 0, 0, 8, 0, 10, p::floor);
			t.fill(0, 1, 0, 8, 6, 10, p::wall);
			flood(t, 1, 1, 1, 7, 5, 9);
			flood(t, 3, 1, 0, 5, 4, 0);
			for (int[] pillar : new int[][] {{2, 3}, {6, 3}, {2, 7}, {6, 7}}) {
				t.fill(pillar[0], 1, pillar[1], pillar[0], 5, pillar[1], vanillaBlock("prismarine"));
			}
			t.setSpawner(4, 1, 5, "minecraft:drowned");
			t.setChest(2, 1, 8, "north", "minecraft:chests/underwater_ruin_small");
			t.setChest(6, 1, 8, "north", "minecraft:chests/underwater_ruin_small");
			t.set(4, 5, 5, vanillaBlock("sea_lantern"));
			gate(f, t, 4, 0, "north");
		});
	}

	// --- Caps --------------------------------------------------------------------------------

	private static byte[] capBrokenArch(JigsawFamily f) {
		StructurePalette p = f.palette();
		return build(9, 6, 3, t -> {
			t.fill(0, 0, 0, 8, 0, 2, p::floor);
			flood(t, 0, 1, 0, 8, 5, 2);
			t.fill(1, 1, 0, 1, 4, 0, p.accentPolished());
			t.fill(7, 1, 0, 7, 3, 0, p.accentPolished());
			t.set(2, 4, 0, p.bricks());
			t.set(3, 1, 2, p.weathered(3, 1, 2));
			t.set(5, 1, 1, p.stone());
			t.set(6, 1, 2, seaPickle(3));
			JigsawFamily.door(t, 4, 0, 0, "north", f.connector("hall"), f.connector("hall"), "minecraft:empty", p.polished());
		});
	}

	private static byte[] capSealedWall(JigsawFamily f) {
		StructurePalette p = f.palette();
		return build(9, 6, 2, t -> {
			t.fill(0, 0, 0, 8, 5, 1, p::wall);
			t.set(4, 2, 0, p.accentChiseled());
			t.set(4, 3, 0, vanillaBlock("sea_lantern"));
			JigsawFamily.door(t, 4, 0, 0, "north", f.connector("hall"), f.connector("hall"), "minecraft:empty", p.polished());
		});
	}

	private static byte[] capStatueNiche(JigsawFamily f) {
		StructurePalette p = f.palette();
		return build(9, 6, 3, t -> {
			t.fill(0, 0, 0, 8, 5, 2, p::wall);
			flood(t, 2, 1, 0, 6, 4, 1);
			t.set(4, 1, 1, p.accentPolished());
			t.set(4, 2, 1, p.accentChiseled());
			t.set(4, 3, 1, vanillaBlock("sea_lantern"));
			t.set(2, 1, 1, seaPickle(2));
			t.set(6, 1, 1, vanillaBlock("decorated_pot", "facing", "north", "cracked", "false", "waterlogged", "true"));
			JigsawFamily.door(t, 4, 0, 0, "north", f.connector("hall"), f.connector("hall"), "minecraft:empty", p.polished());
		});
	}
}
