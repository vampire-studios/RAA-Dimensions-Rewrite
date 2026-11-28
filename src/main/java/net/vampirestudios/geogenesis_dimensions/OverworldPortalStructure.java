package net.vampirestudios.geogenesis_dimensions;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.Identifier;
import net.minecraft.server.packs.PackType;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.vampirestudios.geogenesis_dimensions.block.GeogenesisBlocks;
import net.vampirestudios.geogenesis_dimensions.block.RingPortalBlock;
import net.vampirestudios.geogenesis_dimensions.structure.StructureNbtWriter;
import net.vampirestudios.packwright.api.RuntimeResourcePack;
import net.vampirestudios.packwright.data.tags.Tag;

import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;
import java.util.Random;

import static net.vampirestudios.geogenesis_dimensions.GeogenesisDimensions.MOD_ID;
import static net.vampirestudios.geogenesis_dimensions.GeogenesisDimensions.modId;

/**
 * Registers Overworld portal discovery structures &amp; custom survival key loot:
 * <ul>
 *   <li>{@code overworld_portal_shrine}: Mystical shrine with a Stargate-style {@code shrine_portal}
 *       dialer and a chest stocked with attuned Dimensional Keys, Blank Keys, and portal materials.</li>
 *   <li>{@code overworld_ancient_rift}: A standing 5x6 crying-obsidian &amp; frame gateway arch
 *       with a central {@code shrine_portal} keystone that awakens on right-click.</li>
 *   <li>{@code overworld_ring_sanctum}: Partially filled 3x3 {@code ring_socket} sanctum teaching
 *       the horizontal ring portal mechanism.</li>
 *   <li>{@code overworld_pool_ritual}: Natural flower-, moss-, and amethyst-bordered 2x2 water pool
 *       teaching the fluid-pool ritual mechanism.</li>
 *   <li>{@code overworld_cartographer_outpost}: Ruined surveyor outpost stocked with a guaranteed
 *       {@code portal_locator} and blank {@code portal_key}s.</li>
 * </ul>
 */
public final class OverworldPortalStructure {

	public static final Identifier PORTAL_SHRINES_TAG = modId("portal_shrines");
	private static final Identifier SHRINE_LOOT_TABLE = modId("chests/portal_shrine");
	private static final Identifier CARTOGRAPHER_LOOT_TABLE = modId("chests/portal_cartographer");

	private OverworldPortalStructure() {}

	static void register(RuntimeResourcePack rrp, Random random, int dimensionCount) {
		registerShrineLootTable(rrp, Math.max(1, dimensionCount));
		registerCartographerLootTable(rrp, Math.max(1, dimensionCount));

		registerSurfacePortal(rrp, "overworld_portal_shrine", "portals/overworld_portal_shrine", buildShrineNbt());
		registerSurfacePortal(rrp, "overworld_ancient_rift", "portals/overworld_ancient_rift", buildAncientRiftNbt());
		registerSurfacePortal(rrp, "overworld_ring_sanctum", "portals/overworld_ring_sanctum", buildRingSanctumNbt());
		registerSurfacePortal(rrp, "overworld_pool_ritual", "portals/overworld_pool_ritual", buildPoolRitualNbt());
		registerSurfacePortal(rrp, "overworld_cartographer_outpost", "portals/overworld_cartographer_outpost", buildCartographerOutpostNbt());

		int salt = random.nextInt(1_000_000);
		addJson(rrp, "worldgen/structure_set/overworld_portal_shrine_set", """
				{
				  "placement": {
				    "type": "minecraft:random_spread",
				    "salt": %d,
				    "separation": 14,
				    "spacing": 34
				  },
				  "structures": [
				    { "structure": "%s:overworld_portal_shrine", "weight": 2 },
				    { "structure": "%s:overworld_ancient_rift", "weight": 2 },
				    { "structure": "%s:overworld_ring_sanctum", "weight": 2 },
				    { "structure": "%s:overworld_pool_ritual", "weight": 2 },
				    { "structure": "%s:overworld_cartographer_outpost", "weight": 2 }
				  ]
				}
				""".formatted(salt, MOD_ID, MOD_ID, MOD_ID, MOD_ID, MOD_ID));

		rrp.addTag(modId("worldgen/structure/portal_shrines"), Tag.of(
				modId("overworld_portal_shrine"),
				modId("overworld_ancient_rift"),
				modId("overworld_ring_sanctum"),
				modId("overworld_pool_ritual"),
				modId("overworld_cartographer_outpost")
		));
	}

	private static void registerSurfacePortal(RuntimeResourcePack rrp, String structureName, String templatePath, byte[] nbt) {
		rrp.addResource(PackType.SERVER_DATA, modId("structure/" + templatePath + ".nbt"), nbt);
		String poolName = structureName + "_pool";
		addJson(rrp, "worldgen/template_pool/" + poolName, singlePoolJson(templatePath));
		addJson(rrp, "worldgen/structure/" + structureName, surfaceStructureJson(poolName));
	}

	private static void registerShrineLootTable(RuntimeResourcePack rrp, int dimensionCount) {
		String keyEntries = attunedKeyEntriesJson(dimensionCount);

		String lootJson = """
				{
				  "type": "minecraft:chest",
				  "pools": [
				    {
				      "rolls": { "type": "minecraft:uniform", "min": 1, "max": 2 },
				      "entries": [
				%s
				      ]
				    },
				    {
				      "rolls": { "type": "minecraft:uniform", "min": 1, "max": 3 },
				      "entries": [
				        { "type": "minecraft:item", "name": "%s:portal_key", "weight": 4 },
				        { "type": "minecraft:item", "name": "%s:ring_socket", "weight": 3, "modifier": { "type": "minecraft:set_count", "count": { "type": "minecraft:uniform", "min": 2, "max": 4 } } },
				        { "type": "minecraft:item", "name": "%s:frame_temperate", "weight": 3, "modifier": { "type": "minecraft:set_count", "count": { "type": "minecraft:uniform", "min": 4, "max": 8 } } },
				        { "type": "minecraft:item", "name": "minecraft:amethyst_shard", "weight": 5, "modifier": { "type": "minecraft:set_count", "count": { "type": "minecraft:uniform", "min": 2, "max": 6 } } },
				        { "type": "minecraft:item", "name": "minecraft:ender_pearl", "weight": 3, "modifier": { "type": "minecraft:set_count", "count": { "type": "minecraft:uniform", "min": 1, "max": 3 } } },
				        { "type": "minecraft:item", "name": "minecraft:obsidian", "weight": 4, "modifier": { "type": "minecraft:set_count", "count": { "type": "minecraft:uniform", "min": 3, "max": 7 } } }
				      ]
				    }
				  ]
				}
				""".formatted(keyEntries, MOD_ID, MOD_ID, MOD_ID);

		addJson(rrp, "loot_table/chests/portal_shrine", lootJson);
	}

	private static void registerCartographerLootTable(RuntimeResourcePack rrp, int dimensionCount) {
		String keyEntries = attunedKeyEntriesJson(dimensionCount);

		String lootJson = """
				{
				  "type": "minecraft:chest",
				  "pools": [
				    {
				      "rolls": 1,
				      "entries": [
				        { "type": "minecraft:item", "name": "%s:portal_locator", "weight": 1 }
				      ]
				    },
				    {
				      "rolls": 1,
				      "entries": [
				%s
				      ]
				    },
				    {
				      "rolls": { "type": "minecraft:uniform", "min": 2, "max": 4 },
				      "entries": [
				        { "type": "minecraft:item", "name": "%s:portal_key", "weight": 5, "modifier": { "type": "minecraft:set_count", "count": { "type": "minecraft:uniform", "min": 1, "max": 3 } } },
				        { "type": "minecraft:item", "name": "%s:frame_temperate", "weight": 3, "modifier": { "type": "minecraft:set_count", "count": { "type": "minecraft:uniform", "min": 4, "max": 8 } } },
				        { "type": "minecraft:item", "name": "minecraft:compass", "weight": 3 },
				        { "type": "minecraft:item", "name": "minecraft:spyglass", "weight": 2 },
				        { "type": "minecraft:item", "name": "minecraft:amethyst_shard", "weight": 4, "modifier": { "type": "minecraft:set_count", "count": { "type": "minecraft:uniform", "min": 2, "max": 5 } } }
				      ]
				    }
				  ]
				}
				""".formatted(MOD_ID, keyEntries, MOD_ID, MOD_ID);

		addJson(rrp, "loot_table/chests/portal_cartographer", lootJson);
	}

	private static String attunedKeyEntriesJson(int dimensionCount) {
		StringBuilder keyEntries = new StringBuilder();
		for (int i = 0; i < dimensionCount; i++) {
			if (i > 0) keyEntries.append(",\n");
			keyEntries.append("""
					        {
					          "type": "minecraft:item",
					          "name": "%s:portal_key",
					          "weight": 1,
					          "modifier": {
					            "type": "minecraft:set_components",
					            "components": {
					              "%s:portal_index": %d
					            }
					          }
					        }""".formatted(MOD_ID, MOD_ID, i));
		}
		return keyEntries.toString();
	}

	private static String singlePoolJson(String structureLocation) {
		return """
				{
				  "fallback": "minecraft:empty",
				  "elements": [
				    {
				      "element": {
				        "element_type": "minecraft:single_pool_element",
				        "location": "%s:%s",
				        "processors": "minecraft:empty",
				        "projection": "rigid"
				      },
				      "weight": 1
				    }
				  ]
				}
				""".formatted(MOD_ID, structureLocation);
	}

	private static String surfaceStructureJson(String poolName) {
		return """
				{
				  "type": "minecraft:jigsaw",
				  "biomes": "#minecraft:is_overworld",
				  "step": "surface_structures",
				  "terrain_adaptation": "beard_thin",
				  "spawn_overrides": {},
				  "start_pool": "%s:%s",
				  "size": 1,
				  "start_height": {"absolute": 0},
				  "project_start_to_heightmap": "WORLD_SURFACE_WG",
				  "use_expansion_hack": false,
				  "max_distance_from_center": 16
				}
				""".formatted(MOD_ID, poolName);
	}

	private static void addJson(RuntimeResourcePack rrp, String path, String json) {
		Identifier id = modId(path + ".json");
		rrp.addResource(PackType.SERVER_DATA, id, json.getBytes(StandardCharsets.UTF_8));
	}

	private static CompoundTag chestTag(Identifier lootTable) {
		CompoundTag chestNbt = new CompoundTag();
		chestNbt.putString("id", "minecraft:chest");
		chestNbt.putString("LootTable", lootTable.toString());
		return chestNbt;
	}

	private static byte[] buildShrineNbt() {
		List<StructureNbtWriter.PlacedBlock> blocks = new ArrayList<>();
		BlockState floor = Blocks.POLISHED_BLACKSTONE.defaultBlockState();
		BlockState accent = Blocks.CRYING_OBSIDIAN.defaultBlockState();
		BlockState frame = GeogenesisBlocks.FRAME_TEMPERATE.defaultBlockState();
		BlockState shrine = GeogenesisBlocks.SHRINE_PORTAL.defaultBlockState();

		for (int x = 0; x < 7; x++) {
			for (int z = 0; z < 7; z++) {
				boolean ring = x == 0 || x == 6 || z == 0 || z == 6;
				boolean cross = x == 3 || z == 3;
				if (ring || cross || (x >= 2 && x <= 4 && z >= 2 && z <= 4)) {
					blocks.add(new StructureNbtWriter.PlacedBlock(x, 0, z, ring ? accent : floor, null));
				}
			}
		}

		for (int[] corner : new int[][] {{1, 1}, {1, 5}, {5, 1}, {5, 5}}) {
			for (int y = 1; y <= 3; y++) {
				blocks.add(new StructureNbtWriter.PlacedBlock(corner[0], y, corner[1], frame, null));
			}
			blocks.add(new StructureNbtWriter.PlacedBlock(corner[0], 4, corner[1], Blocks.AMETHYST_BLOCK.defaultBlockState(), null));
		}

		blocks.add(new StructureNbtWriter.PlacedBlock(3, 1, 3, shrine, null));
		blocks.add(new StructureNbtWriter.PlacedBlock(3, 2, 3, Blocks.LIGHTNING_ROD.weathering().unaffected().defaultBlockState(), null));
		blocks.add(new StructureNbtWriter.PlacedBlock(3, 1, 5, Blocks.CHEST.defaultBlockState(), chestTag(SHRINE_LOOT_TABLE)));

		return StructureNbtWriter.write(blocks, 7, 5, 7);
	}

	private static byte[] buildAncientRiftNbt() {
		List<StructureNbtWriter.PlacedBlock> blocks = new ArrayList<>();
		BlockState floor = Blocks.POLISHED_BLACKSTONE_BRICKS.defaultBlockState();
		BlockState obsidian = Blocks.CRYING_OBSIDIAN.defaultBlockState();
		BlockState frame = GeogenesisBlocks.FRAME_SKY_END.defaultBlockState();
		BlockState amethyst = Blocks.AMETHYST_BLOCK.defaultBlockState();
		BlockState shrine = GeogenesisBlocks.SHRINE_PORTAL.defaultBlockState();

		for (int x = 0; x < 7; x++) {
			for (int z = 0; z < 5; z++) {
				boolean edge = x == 0 || x == 6 || z == 0 || z == 4;
				blocks.add(new StructureNbtWriter.PlacedBlock(x, 0, z, edge ? floor : Blocks.BLACKSTONE.defaultBlockState(), null));
			}
		}

		for (int x = 1; x <= 5; x++) {
			for (int y = 1; y <= 6; y++) {
				boolean border = x == 1 || x == 5 || y == 1 || y == 6;
				if (!border) continue;
				BlockState state;
				if (y == 1 && x == 3) state = shrine;
				else if ((x == 1 || x == 5) && (y == 1 || y == 6)) state = amethyst;
				else state = ((x + y) % 2 == 0) ? obsidian : frame;
				blocks.add(new StructureNbtWriter.PlacedBlock(x, y, 2, state, null));
			}
		}

		blocks.add(new StructureNbtWriter.PlacedBlock(3, 1, 4, Blocks.CHEST.defaultBlockState(), chestTag(SHRINE_LOOT_TABLE)));
		return StructureNbtWriter.write(blocks, 7, 7, 5);
	}

	/**
	 * Partially filled 3x3 horizontal Ring Portal sanctum with weathered stone columns,
	 * naturally teaching the {@code ring_socket} activation mechanism.
	 */
	private static byte[] buildRingSanctumNbt() {
		List<StructureNbtWriter.PlacedBlock> blocks = new ArrayList<>();
		BlockState bricks = Blocks.STONE_BRICKS.defaultBlockState();
		BlockState mossy = Blocks.MOSSY_STONE_BRICKS.defaultBlockState();
		BlockState polished = Blocks.POLISHED_BLACKSTONE.defaultBlockState();
		BlockState unfilled = GeogenesisBlocks.RING_SOCKET.defaultBlockState().setValue(RingPortalBlock.FILLED, false);
		BlockState filled = GeogenesisBlocks.RING_SOCKET.defaultBlockState().setValue(RingPortalBlock.FILLED, true);

		// 9x9 circular-trimmed sanctuary floor
		for (int x = 0; x < 9; x++) {
			for (int z = 0; z < 9; z++) {
				if ((x == 0 || x == 8) && (z == 0 || z == 8)) continue;
				boolean center = x >= 3 && x <= 5 && z >= 3 && z <= 5;
				blocks.add(new StructureNbtWriter.PlacedBlock(x, 0, z,
						center ? polished : ((x + z) % 3 == 0 ? mossy : bricks), null));
			}
		}

		// 12-socket 3x3 portal ring (perimeter of 5x5 centered at x=4, z=4, minus corners)
		int socketIdx = 0;
		for (int x = 2; x <= 6; x++) {
			for (int z = 2; z <= 6; z++) {
				boolean onRing = (x == 2 || x == 6 || z == 2 || z == 6);
				boolean corner = (x == 2 || x == 6) && (z == 2 || z == 6);
				if (!onRing || corner) continue;
				// Pre-fill 3 sockets as a visual clue!
				BlockState socketState = (socketIdx == 0 || socketIdx == 4 || socketIdx == 8) ? filled : unfilled;
				blocks.add(new StructureNbtWriter.PlacedBlock(x, 1, z, socketState, null));
				socketIdx++;
			}
		}

		// Four broken corner columns with amethyst caps
		for (int[] c : new int[][] {{1, 1, 4}, {7, 1, 3}, {1, 7, 3}, {7, 7, 4}}) {
			for (int y = 1; y <= c[2]; y++) {
				blocks.add(new StructureNbtWriter.PlacedBlock(c[0], y, c[1], y == c[2] ? Blocks.AMETHYST_BLOCK.defaultBlockState() : bricks, null));
			}
		}

		blocks.add(new StructureNbtWriter.PlacedBlock(4, 1, 7, Blocks.CHEST.defaultBlockState(), chestTag(SHRINE_LOOT_TABLE)));
		return StructureNbtWriter.write(blocks, 9, 5, 9);
	}

	/**
	 * Natural flower-, moss-, and amethyst-bordered 2x2 water pool clearing teaching
	 * the Twilight-Forest-style fluid pool ritual mechanism.
	 */
	private static byte[] buildPoolRitualNbt() {
		List<StructureNbtWriter.PlacedBlock> blocks = new ArrayList<>();
		BlockState moss = Blocks.MOSS_BLOCK.defaultBlockState();
		BlockState stone = Blocks.MOSSY_COBBLESTONE.defaultBlockState();
		BlockState amethyst = Blocks.AMETHYST_BLOCK.defaultBlockState();
		BlockState water = Blocks.WATER.defaultBlockState();

		for (int x = 0; x < 9; x++) {
			for (int z = 0; z < 9; z++) {
				if (Math.hypot(x - 4, z - 4) > 4.4) continue;
				boolean pool = x >= 3 && x <= 4 && z >= 3 && z <= 4;
				blocks.add(new StructureNbtWriter.PlacedBlock(x, 0, z, pool ? stone : moss, null));
				if (pool) {
					blocks.add(new StructureNbtWriter.PlacedBlock(x, 1, z, water, null));
				} else {
					boolean rim = x >= 2 && x <= 5 && z >= 2 && z <= 5;
					if (rim) {
						boolean corner = (x == 2 || x == 5) && (z == 2 || z == 5);
						blocks.add(new StructureNbtWriter.PlacedBlock(x, 1, z, corner ? amethyst : moss, null));
						if (!corner && (x + z) % 2 == 0) {
							blocks.add(new StructureNbtWriter.PlacedBlock(x, 2, z, Blocks.ALLIUM.defaultBlockState(), null));
						} else if (!corner) {
							blocks.add(new StructureNbtWriter.PlacedBlock(x, 2, z, Blocks.BLUE_ORCHID.defaultBlockState(), null));
						}
					}
				}
			}
		}

		// Two small weathered shrine pillars & offering chest beside the ritual pool.
		for (int y = 1; y <= 3; y++) {
			blocks.add(new StructureNbtWriter.PlacedBlock(1, y, 4, stone, null));
			blocks.add(new StructureNbtWriter.PlacedBlock(7, y, 4, stone, null));
		}
		blocks.add(new StructureNbtWriter.PlacedBlock(1, 4, 4, Blocks.LANTERN.defaultBlockState(), null));
		blocks.add(new StructureNbtWriter.PlacedBlock(7, 4, 4, Blocks.LANTERN.defaultBlockState(), null));
		blocks.add(new StructureNbtWriter.PlacedBlock(4, 1, 7, Blocks.CHEST.defaultBlockState(), chestTag(SHRINE_LOOT_TABLE)));
		return StructureNbtWriter.write(blocks, 9, 5, 9);
	}

	/**
	 * Ruined Cartographer's Outpost stocked with a guaranteed {@code portal_locator},
	 * blank {@code portal_key}s, and frame blocks.
	 */
	private static byte[] buildCartographerOutpostNbt() {
		List<StructureNbtWriter.PlacedBlock> blocks = new ArrayList<>();
		BlockState bricks = Blocks.STONE_BRICKS.defaultBlockState();
		BlockState planks = Blocks.SPRUCE_PLANKS.defaultBlockState();
		BlockState log = Blocks.SPRUCE_LOG.defaultBlockState();

		for (int x = 0; x < 7; x++) {
			for (int z = 0; z < 7; z++) {
				boolean edge = x == 0 || x == 6 || z == 0 || z == 6;
				blocks.add(new StructureNbtWriter.PlacedBlock(x, 0, z, edge ? bricks : planks, null));
			}
		}
		for (int[] post : new int[][] {{0, 0}, {6, 0}, {0, 6}, {6, 6}}) {
			for (int y = 1; y <= 4; y++) {
				blocks.add(new StructureNbtWriter.PlacedBlock(post[0], y, post[1], log, null));
			}
		}
		for (int y = 1; y <= 3; y++) {
			for (int x = 1; x <= 5; x++) {
				blocks.add(new StructureNbtWriter.PlacedBlock(x, y, 6, bricks, null));
			}
			for (int z = 1; z <= 5; z++) {
				if (z == 3 && y == 2) continue;
				blocks.add(new StructureNbtWriter.PlacedBlock(0, y, z, bricks, null));
				blocks.add(new StructureNbtWriter.PlacedBlock(6, y, z, bricks, null));
			}
		}
		for (int x = 0; x < 7; x++) {
			for (int z = 0; z < 7; z++) {
				if ((x + z) % 5 != 0) {
					blocks.add(new StructureNbtWriter.PlacedBlock(x, 4, z, Blocks.SPRUCE_SLAB.defaultBlockState(), null));
				}
			}
		}
		blocks.add(new StructureNbtWriter.PlacedBlock(2, 1, 5, Blocks.CARTOGRAPHY_TABLE.defaultBlockState(), null));
		blocks.add(new StructureNbtWriter.PlacedBlock(4, 1, 5, Blocks.LECTERN.defaultBlockState(), null));
		blocks.add(new StructureNbtWriter.PlacedBlock(5, 1, 2, Blocks.LANTERN.defaultBlockState(), null));
		blocks.add(new StructureNbtWriter.PlacedBlock(1, 1, 4, Blocks.CHEST.defaultBlockState(), chestTag(CARTOGRAPHER_LOOT_TABLE)));
		return StructureNbtWriter.write(blocks, 7, 5, 7);
	}
}
