package net.vampirestudios.geogenesis_dimensions;

import net.vampirestudios.geogenesis_dimensions.structure.StructureNbtWriter;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.Identifier;
import net.minecraft.server.packs.PackType;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.vampirestudios.packwright.api.RuntimeResourcePack;

import java.util.ArrayList;
import java.util.List;

import static net.vampirestudios.geogenesis_dimensions.GeogenesisDimensions.MOD_ID;
import static net.vampirestudios.geogenesis_dimensions.GeogenesisDimensions.modId;

/**
 * Authors this mod's own small ruin structures in code (no vanilla structure files
 * referenced), one per {@link StructureGenerator} ruin theme family. A single shared
 * shape - a broken 5x3x5 walled ruin with a doorway gap and a loot chest - reused
 * across families with a different wall/accent block palette each time, matching the
 * per-family theming already used elsewhere in this mod.
 */
final class CustomRuinStructures {

	record Theme(String name, BlockState wall, BlockState accent, BlockState floor) {}

	static final Theme TEMPERATE = new Theme("temperate",
			Blocks.STONE_BRICKS.defaultBlockState(), Blocks.MOSSY_STONE_BRICKS.defaultBlockState(), Blocks.COBBLESTONE.defaultBlockState());
	static final Theme ARID = new Theme("arid",
			Blocks.SANDSTONE.defaultBlockState(), Blocks.CHISELED_SANDSTONE.defaultBlockState(), Blocks.SMOOTH_SANDSTONE.defaultBlockState());
	static final Theme TROPICAL = new Theme("tropical",
			Blocks.MOSSY_COBBLESTONE.defaultBlockState(), Blocks.COBBLESTONE.defaultBlockState(), Blocks.MOSSY_COBBLESTONE.defaultBlockState());
	static final Theme FROZEN = new Theme("frozen",
			Blocks.CRACKED_STONE_BRICKS.defaultBlockState(), Blocks.PACKED_ICE.defaultBlockState(), Blocks.SNOW_BLOCK.defaultBlockState());
	static final Theme SWAMPY = new Theme("swampy",
			Blocks.MOSSY_STONE_BRICKS.defaultBlockState(), Blocks.CRACKED_STONE_BRICKS.defaultBlockState(), Blocks.MUD.defaultBlockState());
	static final Theme SKY_END = new Theme("sky_end",
			Blocks.END_STONE_BRICKS.defaultBlockState(), Blocks.PURPUR_BLOCK.defaultBlockState(), Blocks.END_STONE.defaultBlockState());
	static final Theme INFERNAL = new Theme("infernal",
			Blocks.POLISHED_BLACKSTONE_BRICKS.defaultBlockState(), Blocks.CRACKED_POLISHED_BLACKSTONE_BRICKS.defaultBlockState(), Blocks.BASALT.defaultBlockState());

	private CustomRuinStructures() {}

	/** Registers every theme's ruin structure NBT once. Idempotent - packwright overwrites same-path entries. */
	static void registerAll(RuntimeResourcePack rrp) {
		for (Theme theme : List.of(TEMPERATE, ARID, TROPICAL, FROZEN, SWAMPY, SKY_END, INFERNAL)) {
			rrp.addResource(PackType.SERVER_DATA, structureId(theme), buildRuinNbt(theme));
		}
	}

	static Identifier structureId(Theme theme) {
		return modId("structure/ruins/" + theme.name() + ".nbt");
	}

	/** The identifier to reference from a template_pool's "location" (namespace:path, no extension). */
	static String structureLocation(Theme theme) {
		return MOD_ID + ":ruins/" + theme.name();
	}

	/**
	 * A 5(x) x 3(y) x 5(z) broken-wall ruin: full floor, perimeter walls with a
	 * doorway gap on one side and a few "broken" corner gaps for a ruined look,
	 * open roof, one loot chest in the middle.
	 */
	private static byte[] buildRuinNbt(Theme theme) {
		List<StructureNbtWriter.PlacedBlock> blocks = new ArrayList<>();

		// Floor: 5x5 at y=0
		for (int x = 0; x < 5; x++) {
			for (int z = 0; z < 5; z++) {
				BlockState state = (x == 0 || x == 4 || z == 0 || z == 4) ? theme.accent() : theme.floor();
				blocks.add(new StructureNbtWriter.PlacedBlock(x, 0, z, state, null));
			}
		}

		// Walls: perimeter at y=1,2, with a doorway gap at x=2,z=0 and broken corners
		for (int y = 1; y <= 2; y++) {
			for (int x = 0; x < 5; x++) {
				for (int z = 0; z < 5; z++) {
					boolean perimeter = x == 0 || x == 4 || z == 0 || z == 4;
					if (!perimeter) continue;

					boolean doorway = (x == 2 && z == 0 && y == 1);
					boolean brokenCorner = (x == 0 && z == 0 && y == 2) || (x == 4 && z == 4 && y == 2);
					if (doorway || brokenCorner) continue;

					BlockState state = ((x + z + y) % 4 == 0) ? theme.accent() : theme.wall();
					blocks.add(new StructureNbtWriter.PlacedBlock(x, y, z, state, null));
				}
			}
		}

		// Loot chest in the middle
		CompoundTag chestNbt = new CompoundTag();
		chestNbt.putString("id", "minecraft:chest");
		chestNbt.putString("LootTable", "minecraft:chests/simple_dungeon");
		blocks.add(new StructureNbtWriter.PlacedBlock(2, 1, 2, Blocks.CHEST.defaultBlockState(), chestNbt));

		return StructureNbtWriter.write(blocks, 5, 3, 5);
	}
}
