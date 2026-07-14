package net.vampirestudios.geogenesis_dimensions;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.Identifier;
import net.minecraft.server.packs.PackType;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.vampirestudios.geogenesis_dimensions.block.ParametricMaterialBlocks;
import net.vampirestudios.geogenesis_dimensions.material.MaterialAssignment;
import net.vampirestudios.packwright.api.RuntimeResourcePack;

import java.util.ArrayList;
import java.util.List;

/**
 * A small custom-authored structure per DIMENSION (not per theme/profile, unlike
 * {@link CustomRuinStructures}) - a tapering cairn built entirely from that
 * dimension's own {@code material_stone} at its assigned {@code mat} index, giving it
 * a genuinely material-driven identity distinct from the vanilla-block ruins. Same
 * hand-built-NBT authoring approach as {@link CustomRuinStructures}
 * ({@link StructureNbtWriter}), registered as a second, independent structure/
 * structure_set alongside the existing ruin so the two don't collide.
 */
final class MaterialCairnStructure {

	private static final String MOD_ID = "geogenesis_dimensions";

	private MaterialCairnStructure() {}

	/** Registers this dimension's cairn NBT + template_pool/structure/structure_set. Returns the structure location for logging/debugging if needed. */
	static void registerForDimension(RuntimeResourcePack rrp, String dimensionPath, java.util.Collection<Identifier> biomeIds,
			java.util.Random random, MaterialAssignment materials) {
		BlockState stone = ParametricMaterialBlocks.STONE.defaultBlockState().setValue(ParametricMaterialBlocks.MAT, materials.primaryStone());

		byte[] nbt = buildCairnNbt(stone);
		Identifier structureNbtId = Identifier.fromNamespaceAndPath(MOD_ID, "structure/cairns/" + dimensionPath + ".nbt");
		rrp.addResource(PackType.SERVER_DATA, structureNbtId, nbt);
		String structureLocation = MOD_ID + ":cairns/" + dimensionPath;

		String poolPath = dimensionPath + "_cairn_pool";
		String templatePoolJson = """
				{
				  "fallback": "minecraft:empty",
				  "elements": [
				    {
				      "element": {
				        "element_type": "minecraft:single_pool_element",
				        "location": "%s",
				        "processors": "minecraft:empty",
				        "projection": "rigid"
				      },
				      "weight": 1
				    }
				  ]
				}
				""".formatted(structureLocation);
		addJson(rrp, "worldgen/template_pool/" + poolPath, templatePoolJson);

		String biomesJson = biomeIds.stream().map(id -> "\"" + id + "\"").collect(java.util.stream.Collectors.joining(",\n    "));

		String structurePath = dimensionPath + "_cairn";
		String structureJson = """
				{
				  "type": "minecraft:jigsaw",
				  "biomes": [
				    %s
				  ],
				  "step": "surface_structures",
				  "spawn_overrides": {},
				  "start_pool": "%s:%s",
				  "size": 1,
				  "start_height": {"absolute": 0},
				  "use_expansion_hack": false,
				  "max_distance_from_center": 10
				}
				""".formatted(biomesJson, MOD_ID, poolPath);
		addJson(rrp, "worldgen/structure/" + structurePath, structureJson);

		String structureSetPath = dimensionPath + "_cairn_set";
		int salt = random.nextInt(1_000_000);
		String structureSetJson = """
				{
				  "placement": {
				    "type": "minecraft:random_spread",
				    "salt": %d,
				    "separation": 8,
				    "spacing": 18
				  },
				  "structures": [
				    {
				      "structure": "%s:%s",
				      "weight": 1
				    }
				  ]
				}
				""".formatted(salt, MOD_ID, structurePath);
		addJson(rrp, "worldgen/structure_set/" + structureSetPath, structureSetJson);
	}

	private static void addJson(RuntimeResourcePack rrp, String path, String json) {
		Identifier id = Identifier.fromNamespaceAndPath(MOD_ID, path + ".json");
		rrp.addResource(PackType.SERVER_DATA, id, json.getBytes(java.nio.charset.StandardCharsets.UTF_8));
	}

	/** A 3x5x3 tapering cairn: 3x3 base narrowing to a 1x1 capstone, with a buried loot chest at its base. */
	private static byte[] buildCairnNbt(BlockState stone) {
		List<StructureNbtWriter.PlacedBlock> blocks = new ArrayList<>();

		for (int x = 0; x < 3; x++) {
			for (int z = 0; z < 3; z++) {
				if (x == 1 && z == 1) continue; // center reserved for the loot chest
				blocks.add(new StructureNbtWriter.PlacedBlock(x, 0, z, stone, null));
			}
		}
		for (int x = 0; x < 3; x++) {
			for (int z = 0; z < 3; z++) {
				boolean corner = (x == 0 || x == 2) && (z == 0 || z == 2);
				if (corner) continue;
				blocks.add(new StructureNbtWriter.PlacedBlock(x, 1, z, stone, null));
			}
		}
		blocks.add(new StructureNbtWriter.PlacedBlock(1, 2, 1, stone, null));
		blocks.add(new StructureNbtWriter.PlacedBlock(1, 3, 1, stone, null));

		CompoundTag chestNbt = new CompoundTag();
		chestNbt.putString("id", "minecraft:chest");
		chestNbt.putString("LootTable", "minecraft:chests/simple_dungeon");
		blocks.add(new StructureNbtWriter.PlacedBlock(1, 0, 1, Blocks.CHEST.defaultBlockState(), chestNbt));

		return StructureNbtWriter.write(blocks, 3, 4, 3);
	}
}
