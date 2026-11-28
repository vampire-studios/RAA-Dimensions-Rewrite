package net.vampirestudios.geogenesis_dimensions.structure;

import net.minecraft.nbt.CompoundTag;
import net.vampirestudios.geogenesis_dimensions.block.MaterialShape;
import net.vampirestudios.geogenesis_dimensions.material.MaterialAllocator;
import net.vampirestudios.geogenesis_dimensions.material.MaterialAssignment;

import java.util.List;

import static net.vampirestudios.geogenesis_dimensions.structure.StructureBlocks.vanillaBlock;
import static net.vampirestudios.geogenesis_dimensions.structure.StructureBlocks.withProperties;

/**
 * The dimension's own building materials for code-authored structures: its primary stone in
 * every stone shape, a deeper accent stone, and its primary wood. Entries are raw palette NBT
 * because the per-material blocks only exist once the world loads.
 */
public record StructurePalette(
		CompoundTag stone,
		CompoundTag bricks,
		CompoundTag polished,
		CompoundTag chiseled,
		CompoundTag tiles,
		String textileColor,
		int stoneMaterial,
		int accentMaterial,
		int woodMaterial,
		DimensionLootTables.TableSet lootTables,
		boolean inhabited
) {
	private static final List<String> TEXTILE_COLORS = List.of(
			"white", "orange", "magenta", "light_blue",
			"yellow", "lime", "pink", "gray",
			"light_gray", "cyan", "purple", "blue",
			"brown", "green", "red", "black"
	);

	public static StructurePalette create(MaterialAssignment materials) {
		return create(materials, DimensionLootTables.TableSet.VANILLA_DEFAULT, false);
	}

	public static StructurePalette create(MaterialAssignment materials, DimensionLootTables.TableSet lootTables) {
		return create(materials, lootTables, false);
	}

	public static StructurePalette create(MaterialAssignment materials, DimensionLootTables.TableSet lootTables, boolean inhabited) {
		int material = materials.primaryStone();
		int accent = materials.deepStone();
		int wood = materials.woodIndices().length > 0 ? materials.primaryWood() : -1;
		return new StructurePalette(
				materialBlock(MaterialShape.STONE, material),
				materialBlock(MaterialShape.STONE_BRICKS, material),
				materialBlock(MaterialShape.POLISHED_STONE, material),
				materialBlock(MaterialShape.CHISELED_STONE, material),
				materialBlock(MaterialShape.STONE_TILES, material),
				TEXTILE_COLORS.get(Math.floorMod(material, TEXTILE_COLORS.size())),
				material,
				accent,
				wood,
				lootTables == null ? DimensionLootTables.TableSet.VANILLA_DEFAULT : lootTables,
				inhabited
		);
	}

	public String loreLoot() {
		return lootTables.loreArchive();
	}

	public String explorerMapLoot() {
		return lootTables.explorerMap();
	}

	public String survivalLoot() {
		return lootTables.survivalCache();
	}

	public String relayLoot() {
		return lootTables.relayGate();
	}

	/** A second textile colour that differs from {@link #textileColor()}, for trims and awnings. */
	public String accentTextileColor() {
		return TEXTILE_COLORS.get(Math.floorMod(stoneMaterial * 7 + 5, TEXTILE_COLORS.size()));
	}

	// --- Patterned stone -------------------------------------------------------------------

	public CompoundTag foundation(int x, int y, int z) {
		int value = pattern(x, y, z, 11);
		return value == 0 ? bricks : (value <= 2 ? polished : stone);
	}

	public CompoundTag floor(int x, int y, int z) {
		int value = pattern(x, y, z, 13);
		return value == 0 ? chiseled : (value <= 3 ? polished : tiles);
	}

	public CompoundTag wall(int x, int y, int z) {
		int value = pattern(x, y, z, 17);
		return value == 0 ? chiseled : (value <= 3 ? stone : bricks);
	}

	public CompoundTag weathered(int x, int y, int z) {
		int value = pattern(x, y, z, 9);
		return value == 0 ? chiseled : (value <= 2 ? stone : bricks);
	}

	/** Darker accent masonry from the dimension's deep stone, for trims, crypts and plinths. */
	public CompoundTag accentBricks() {
		return materialBlock(MaterialShape.STONE_BRICKS, accentMaterial);
	}

	public CompoundTag accentPolished() {
		return materialBlock(MaterialShape.POLISHED_STONE, accentMaterial);
	}

	public CompoundTag accentChiseled() {
		return materialBlock(MaterialShape.CHISELED_STONE, accentMaterial);
	}

	// --- Shaped stone ----------------------------------------------------------------------

	public CompoundTag brickStairs(String facing, String half) {
		return stairs(materialBlock(MaterialShape.STONE_STAIRS, stoneMaterial), facing, half);
	}

	public CompoundTag polishedStairs(String facing, String half) {
		return stairs(materialBlock(MaterialShape.POLISHED_STONE_STAIRS, stoneMaterial), facing, half);
	}

	public CompoundTag brickSlab(String type) {
		return slab(materialBlock(MaterialShape.STONE_SLAB, stoneMaterial), type);
	}

	public CompoundTag polishedSlab(String type) {
		return slab(materialBlock(MaterialShape.POLISHED_STONE_SLAB, stoneMaterial), type);
	}

	/** A free-standing wall post (no side connections; templates are placed with known shapes). */
	public CompoundTag brickWallPost() {
		return wallPost(materialBlock(MaterialShape.STONE_BRICK_WALL, stoneMaterial));
	}

	public CompoundTag polishedWallPost() {
		return wallPost(materialBlock(MaterialShape.POLISHED_STONE_WALL, stoneMaterial));
	}

	// --- Wood ------------------------------------------------------------------------------

	public CompoundTag planks() {
		return wood(MaterialShape.PLANKS, "planks");
	}

	public CompoundTag log(String axis) {
		return withProperties(wood(MaterialShape.LOG, "log"), "axis", axis);
	}

	public CompoundTag strippedLog(String axis) {
		return withProperties(wood(MaterialShape.STRIPPED_LOG, "stripped_oak_log"), "axis", axis);
	}

	public CompoundTag woodStairs(String facing, String half) {
		return stairs(wood(MaterialShape.STAIRS, "stairs"), facing, half);
	}

	public CompoundTag woodSlab(String type) {
		return slab(wood(MaterialShape.SLAB, "slab"), type);
	}

	/** A fence with explicit connections (templates are placed with known shapes, so nothing reconnects). */
	public CompoundTag fence(boolean north, boolean east, boolean south, boolean west) {
		return withProperties(wood(MaterialShape.FENCE, "fence"),
				"north", Boolean.toString(north), "east", Boolean.toString(east),
				"south", Boolean.toString(south), "west", Boolean.toString(west), "waterlogged", "false");
	}

	public CompoundTag door(String facing, String half, String hinge) {
		return withProperties(wood(MaterialShape.DOOR, "door"),
				"facing", facing, "half", half, "hinge", hinge, "open", "false", "powered", "false");
	}

	public CompoundTag trapdoor(String facing, String half, boolean open) {
		return withProperties(wood(MaterialShape.TRAPDOOR, "trapdoor"),
				"facing", facing, "half", half, "open", Boolean.toString(open), "powered", "false", "waterlogged", "false");
	}

	public CompoundTag pressurePlate() {
		return wood(MaterialShape.PRESSURE_PLATE, "pressure_plate");
	}

	// --- Helpers ---------------------------------------------------------------------------

	public static int pattern(int x, int y, int z, int modulus) {
		int hash = x * 73_856_093 ^ y * 19_349_663 ^ z * 83_492_791;
		hash ^= hash >>> 16;
		return Math.floorMod(hash, modulus);
	}

	private CompoundTag wood(MaterialShape shape, String oakFallback) {
		if (woodMaterial < 0) {
			return vanillaBlock(oakFallback.startsWith("stripped_") ? oakFallback : "oak_" + oakFallback);
		}
		return materialBlock(shape, woodMaterial);
	}

	private static CompoundTag stairs(CompoundTag base, String facing, String half) {
		return withProperties(base, "facing", facing, "half", half, "shape", "straight", "waterlogged", "false");
	}

	private static CompoundTag slab(CompoundTag base, String type) {
		return withProperties(base, "type", type, "waterlogged", "false");
	}

	private static CompoundTag wallPost(CompoundTag base) {
		return withProperties(base, "up", "true", "north", "none", "east", "none", "south", "none", "west", "none",
				"waterlogged", "false");
	}

	/**
	 * Raw palette NBT ({@code id} only) instead of a live BlockState - the per-material blocks
	 * aren't registered yet when templates are baked (they get registered at world load by the
	 * RRE loader).
	 */
	private static CompoundTag materialBlock(MaterialShape shape, int material) {
		CompoundTag tag = new CompoundTag();
		tag.putString("id", MaterialAllocator.shapeBlockId(shape, material).toString());
		return tag;
	}
}
