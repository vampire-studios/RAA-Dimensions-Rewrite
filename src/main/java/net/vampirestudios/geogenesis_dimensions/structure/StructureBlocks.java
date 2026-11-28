package net.vampirestudios.geogenesis_dimensions.structure;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.Tag;

/**
 * Raw structure-palette entries ({@code id} + optional {@code properties}) for vanilla blocks,
 * shared by every code-authored structure template. Raw NBT instead of live block states keeps
 * templates bakeable before the per-material blocks are registered.
 */
public final class StructureBlocks {

	public static final CompoundTag AIR = vanillaBlock("air");

	private StructureBlocks() {}

	public static CompoundTag vanillaBlock(String path, String... properties) {
		CompoundTag tag = new CompoundTag();
		tag.putString("id", path.indexOf(':') >= 0 ? path : "minecraft:" + path);
		if (properties.length > 0) {
			if ((properties.length & 1) != 0) {
				throw new IllegalArgumentException("Block properties must be key/value pairs");
			}
			CompoundTag propertyTag = new CompoundTag();
			for (int i = 0; i < properties.length; i += 2) propertyTag.putString(properties[i], properties[i + 1]);
			tag.put("properties", propertyTag);
		}
		return tag;
	}

	/** Copy of {@code base} with extra block-state properties (key/value pairs) merged in. */
	public static CompoundTag withProperties(CompoundTag base, String... properties) {
		if ((properties.length & 1) != 0) {
			throw new IllegalArgumentException("Block properties must be key/value pairs");
		}
		CompoundTag tag = base.copy();
		CompoundTag propertyTag = tag.getCompound("properties").map(CompoundTag::copy).orElseGet(CompoundTag::new);
		for (int i = 0; i < properties.length; i += 2) propertyTag.putString(properties[i], properties[i + 1]);
		tag.put("properties", propertyTag);
		return tag;
	}

	/** The block-state string form ({@code id[key=value,...]}) used by jigsaw final states and processors. */
	public static String stateString(CompoundTag tag) {
		String id = tag.getStringOr("id", "minecraft:air");
		CompoundTag properties = tag.getCompound("properties").orElse(null);
		if (properties == null || properties.isEmpty()) return id;
		StringBuilder builder = new StringBuilder(id).append('[');
		boolean first = true;
		for (String key : properties.keySet()) {
			Tag value = properties.get(key);
			if (!first) builder.append(',');
			builder.append(key).append('=').append(value == null ? "" : value.asString().orElse(""));
			first = false;
		}
		return builder.append(']').toString();
	}

	public static String blockId(CompoundTag tag) {
		return tag.getStringOr("id", "minecraft:air");
	}

	public static CompoundTag woolSlab(String color, String type) {
		return vanillaBlock(color + "_wool_slab", "type", type, "waterlogged", "false");
	}

	public static CompoundTag woolStairs(String color, String facing, String half) {
		return vanillaBlock(color + "_wool_stairs",
				"facing", facing, "half", half, "shape", "straight", "waterlogged", "false");
	}

	public static CompoundTag poplarPlanks() {
		return vanillaBlock("poplar_planks");
	}

	public static CompoundTag poplarLog() {
		return vanillaBlock("poplar_log", "axis", "y");
	}

	public static CompoundTag poplarSlab(String type) {
		return vanillaBlock("poplar_slab", "type", type, "waterlogged", "false");
	}

	public static CompoundTag poplarStairs(String facing, String half) {
		return vanillaBlock("poplar_stairs",
				"facing", facing, "half", half, "shape", "straight", "waterlogged", "false");
	}

	public static CompoundTag strawBed(String part, String facing) {
		return vanillaBlock("straw_bed", "facing", facing, "part", part, "occupied", "false");
	}

	public static CompoundTag lantern(boolean hanging) {
		return vanillaBlock("lantern", "hanging", Boolean.toString(hanging), "waterlogged", "false");
	}

	public static CompoundTag soulLantern(boolean hanging) {
		return vanillaBlock("soul_lantern", "hanging", Boolean.toString(hanging), "waterlogged", "false");
	}

	public static CompoundTag candles(int count, boolean lit) {
		return vanillaBlock("candle", "candles", Integer.toString(Math.max(1, Math.min(4, count))),
				"lit", Boolean.toString(lit), "waterlogged", "false");
	}

	public static CompoundTag ladder(String facing) {
		return vanillaBlock("ladder", "facing", facing, "waterlogged", "false");
	}

	public static CompoundTag skull(int rotation) {
		return vanillaBlock("skeleton_skull", "rotation", Integer.toString(Math.floorMod(rotation, 16)), "powered", "false");
	}

	public static CompoundTag facing(String path, String facing) {
		return vanillaBlock(path, "facing", facing);
	}

	public static CompoundTag campfire(boolean lit) {
		return vanillaBlock("campfire", "lit", Boolean.toString(lit), "facing", "north", "signal_fire", "false", "waterlogged", "false");
	}

	public static CompoundTag soulCampfire(boolean lit) {
		return vanillaBlock("soul_campfire", "lit", Boolean.toString(lit), "facing", "north", "signal_fire", "false", "waterlogged", "false");
	}

	public static CompoundTag water() {
		return vanillaBlock("water", "level", "0");
	}

	public static CompoundTag lava() {
		return vanillaBlock("lava", "level", "0");
	}

	public static CompoundTag ironBars() {
		return vanillaBlock("iron_bars");
	}

	public static CompoundTag bell(String attachment, String facing) {
		return vanillaBlock("bell", "attachment", attachment, "facing", facing, "powered", "false");
	}

	public static CompoundTag rail(String shape) {
		return vanillaBlock("rail", "shape", shape, "waterlogged", "false");
	}

	public static CompoundTag seaPickle(int count) {
		return vanillaBlock("sea_pickle", "pickles", Integer.toString(Math.max(1, Math.min(4, count))), "waterlogged", "true");
	}

	public static CompoundTag chest(String lootTable) {
		CompoundTag tag = new CompoundTag();
		tag.putString("id", "minecraft:chest");
		tag.putString("LootTable", lootTable);
		return tag;
	}

	public static CompoundTag barrel(String lootTable) {
		CompoundTag tag = new CompoundTag();
		tag.putString("id", "minecraft:barrel");
		tag.putString("LootTable", lootTable);
		return tag;
	}

	/** Mob spawner block-entity data for one entity type. */
	public static CompoundTag spawner(String entityId) {
		CompoundTag entity = new CompoundTag();
		entity.putString("id", entityId);
		CompoundTag spawnData = new CompoundTag();
		spawnData.put("entity", entity);
		CompoundTag tag = new CompoundTag();
		tag.putString("id", "minecraft:mob_spawner");
		tag.put("SpawnData", spawnData);
		return tag;
	}
}
