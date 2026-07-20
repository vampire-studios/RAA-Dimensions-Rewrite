package net.vampirestudios.geogenesis_dimensions;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.Identifier;
import net.minecraft.server.packs.PackType;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.vampirestudios.geogenesis_dimensions.block.GeogenesisBlocks;
import net.vampirestudios.packwright.api.RuntimeResourcePack;
import net.vampirestudios.packwright.data.tags.Tag;

import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;
import java.util.Random;

import static net.vampirestudios.geogenesis_dimensions.GeogenesisDimensions.MOD_ID;
import static net.vampirestudios.geogenesis_dimensions.GeogenesisDimensions.modId;

public final class OverworldPortalStructure {

	public static final Identifier PORTAL_SHRINES_TAG = modId("portal_shrines");

	private OverworldPortalStructure() {}

	static void register(RuntimeResourcePack rrp, Random random) {
		rrp.addResource(PackType.SERVER_DATA,
				modId("structure/portals/overworld_portal_shrine.nbt"),
				buildShrineNbt()
		);

		addJson(rrp, "worldgen/template_pool/overworld_portal_shrine_pool", """
				{
				  "fallback": "minecraft:empty",
				  "elements": [
				    {
				      "element": {
				        "element_type": "minecraft:single_pool_element",
				        "location": "%s:portals/overworld_portal_shrine",
				        "processors": "minecraft:empty",
				        "projection": "rigid"
				      },
				      "weight": 1
				    }
				  ]
				}
				""".formatted(MOD_ID));

		addJson(rrp, "worldgen/structure/overworld_portal_shrine", """
				{
				  "type": "minecraft:jigsaw",
				  "biomes": "#minecraft:is_overworld",
				  "step": "surface_structures",
				  "spawn_overrides": {},
				  "start_pool": "%s:overworld_portal_shrine_pool",
				  "size": 1,
				  "start_height": {"absolute": 0},
				  "project_start_to_heightmap": "WORLD_SURFACE_WG",
				  "use_expansion_hack": false,
				  "max_distance_from_center": 14
				}
				""".formatted(MOD_ID));

		int salt = random.nextInt(1_000_000);
		addJson(rrp, "worldgen/structure_set/overworld_portal_shrine_set", """
				{
				  "placement": {
				    "type": "minecraft:random_spread",
				    "salt": %d,
				    "separation": 18,
				    "spacing": 46
				  },
				  "structures": [
				    {
				      "structure": "%s:overworld_portal_shrine",
				      "weight": 1
				    }
				  ]
				}
				""".formatted(salt, MOD_ID));

		rrp.addTag(modId("worldgen/structure/portal_shrines"),
				Tag.of(modId("overworld_portal_shrine")));
	}

	private static void addJson(RuntimeResourcePack rrp, String path, String json) {
		Identifier id = modId(path + ".json");
		rrp.addResource(PackType.SERVER_DATA, id, json.getBytes(StandardCharsets.UTF_8));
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

		CompoundTag chestNbt = new CompoundTag();
		chestNbt.putString("id", "minecraft:chest");
		chestNbt.putString("LootTable", "minecraft:chests/ruined_portal");
		blocks.add(new StructureNbtWriter.PlacedBlock(3, 1, 5, Blocks.CHEST.defaultBlockState(), chestNbt));

		return StructureNbtWriter.write(blocks, 7, 5, 7);
	}
}
