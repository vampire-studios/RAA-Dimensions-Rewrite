package net.vampirestudios.geogenesis_dimensions.structure;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.DoubleTag;
import net.minecraft.nbt.IntTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.NbtAccounter;
import net.minecraft.nbt.NbtIo;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;

import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.util.ArrayList;
import java.util.Collection;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Objects;

import static net.vampirestudios.geogenesis_dimensions.structure.StructureBlocks.AIR;
import static net.vampirestudios.geogenesis_dimensions.structure.StructureBlocks.chest;
import static net.vampirestudios.geogenesis_dimensions.structure.StructureBlocks.strawBed;
import static net.vampirestudios.geogenesis_dimensions.structure.StructureBlocks.vanillaBlock;

/**
 * Checked builder for structure-template block lists.
 *
 * <p>{@link #place(int, int, int, BlockState)} rejects accidental duplicates, while
 * {@link #placeIfEmpty(int, int, int, BlockState)} is used deliberately where layered
 * architectural helpers may meet. {@link #set} overwrites, which the jigsaw pieces use to
 * carve rooms out of solid blocks before decorating them.</p>
 */
public final class TemplateBuilder {

	/** Picks a block for a position, e.g. {@code palette::wall}. */
	@FunctionalInterface
	public interface BlockAt {
		CompoundTag at(int x, int y, int z);
	}

	private final int width;
	private final int height;
	private final int depth;
	private final Map<Position, StructureNbtWriter.PlacedBlock> blocks = new LinkedHashMap<>();
	private final Map<Position, TemplateEntity> entities = new LinkedHashMap<>();

	public TemplateBuilder(int width, int height, int depth) {
		if (width < 1 || height < 1 || depth < 1) {
			throw new IllegalArgumentException("Template dimensions must be positive");
		}

		this.width = width;
		this.height = height;
		this.depth = depth;
	}

	public int width() {
		return width;
	}

	public int height() {
		return height;
	}

	public int depth() {
		return depth;
	}

	public boolean contains(int x, int y, int z) {
		return x >= 0 && x < width && y >= 0 && y < height && z >= 0 && z < depth;
	}

	public boolean isEmpty(int x, int y, int z) {
		return !blocks.containsKey(new Position(x, y, z));
	}

	/** The block id currently at a position, or {@code null} when nothing is placed there. */
	public String blockIdAt(int x, int y, int z) {
		StructureNbtWriter.PlacedBlock block = blocks.get(new Position(x, y, z));
		return block == null ? null : StructureBlocks.blockId(block.stateTag());
	}

	public void place(int x, int y, int z, CompoundTag stateTag) {
		place(x, y, z, stateTag, null);
	}

	public void place(int x, int y, int z, BlockState state) {
		place(x, y, z, StructureNbtWriter.stateTag(state), null);
	}

	public void placeIfEmpty(int x, int y, int z, CompoundTag stateTag) {
		Objects.requireNonNull(stateTag, "stateTag");
		checkBounds(x, y, z);
		Position position = new Position(x, y, z);
		blocks.putIfAbsent(position, new StructureNbtWriter.PlacedBlock(x, y, z, stateTag, null));
	}

	public void placeIfEmpty(int x, int y, int z, BlockState state) {
		placeIfEmpty(x, y, z, StructureNbtWriter.stateTag(state));
	}

	/** Places or replaces a block. */
	public void set(int x, int y, int z, CompoundTag stateTag) {
		set(x, y, z, stateTag, null);
	}

	/** Places or replaces a block with block-entity data. */
	public void set(int x, int y, int z, CompoundTag stateTag, CompoundTag blockEntityData) {
		Objects.requireNonNull(stateTag, "stateTag");
		checkBounds(x, y, z);
		blocks.put(new Position(x, y, z), new StructureNbtWriter.PlacedBlock(x, y, z, stateTag, blockEntityData));
	}

	/** Places or replaces a block, silently skipping positions outside the template. */
	public void setClipped(int x, int y, int z, CompoundTag stateTag) {
		if (contains(x, y, z)) set(x, y, z, stateTag);
	}

	public void remove(int x, int y, int z) {
		blocks.remove(new Position(x, y, z));
	}

	/** Places or replaces every block in the inclusive box. */
	public void fill(int x0, int y0, int z0, int x1, int y1, int z1, CompoundTag stateTag) {
		fill(x0, y0, z0, x1, y1, z1, (x, y, z) -> stateTag);
	}

	public void fill(int x0, int y0, int z0, int x1, int y1, int z1, BlockAt blockAt) {
		for (int x = Math.min(x0, x1); x <= Math.max(x0, x1); x++) {
			for (int y = Math.min(y0, y1); y <= Math.max(y0, y1); y++) {
				for (int z = Math.min(z0, z1); z <= Math.max(z0, z1); z++) {
					set(x, y, z, blockAt.at(x, y, z));
				}
			}
		}
	}

	/** Fills only the still-empty positions of the inclusive box. */
	public void fillIfEmpty(int x0, int y0, int z0, int x1, int y1, int z1, CompoundTag stateTag) {
		for (int x = Math.min(x0, x1); x <= Math.max(x0, x1); x++) {
			for (int y = Math.min(y0, y1); y <= Math.max(y0, y1); y++) {
				for (int z = Math.min(z0, z1); z <= Math.max(z0, z1); z++) {
					placeIfEmpty(x, y, z, stateTag);
				}
			}
		}
	}

	/** Explicit air for the inclusive box, so placing the template clears terrain there. */
	public void clear(int x0, int y0, int z0, int x1, int y1, int z1) {
		fill(x0, y0, z0, x1, y1, z1, AIR);
	}

	/** Explicit air in every still-empty position of the inclusive box. */
	public void clearRemaining(int x0, int y0, int z0, int x1, int y1, int z1) {
		fillIfEmpty(x0, y0, z0, x1, y1, z1, AIR);
	}

	public void pillar(int x, int z, int minY, int maxY, CompoundTag stateTag) {
		if (maxY < minY) {
			throw new IllegalArgumentException("maxY cannot be smaller than minY");
		}
		for (int y = minY; y <= maxY; y++) {
			place(x, y, z, stateTag);
		}
	}

	public void pillarIfEmpty(int x, int z, int minY, int maxY, CompoundTag stateTag) {
		if (maxY < minY) {
			throw new IllegalArgumentException("maxY cannot be smaller than minY");
		}
		for (int y = minY; y <= maxY; y++) {
			placeIfEmpty(x, y, z, stateTag);
		}
	}

	public void placeChest(int x, int y, int z, String lootTable) {
		place(x, y, z, Blocks.CHEST.defaultBlockState(), chest(lootTable));
	}

	/** Places or replaces a loot chest facing the given way. */
	public void setChest(int x, int y, int z, String facing, String lootTable) {
		set(x, y, z, vanillaBlock("chest", "facing", facing, "type", "single", "waterlogged", "false"), chest(lootTable));
	}

	public void setBarrel(int x, int y, int z, String lootTable) {
		set(x, y, z, vanillaBlock("barrel", "facing", "up", "open", "false"), StructureBlocks.barrel(lootTable));
	}

	public void setSpawner(int x, int y, int z, String entityId) {
		set(x, y, z, vanillaBlock("spawner"), StructureBlocks.spawner(entityId));
	}

	/**
	 * Places a jigsaw connector. {@code orientation} is the vanilla front_top name (e.g.
	 * {@code north_up}, {@code up_north}); horizontal connectors use the aligned joint and
	 * vertical ones the given joint.
	 */
	public void jigsaw(int x, int y, int z, String orientation, String name, String target, String pool,
			String finalState, boolean rollable) {
		CompoundTag nbt = new CompoundTag();
		nbt.putString("id", "minecraft:jigsaw");
		nbt.putString("name", name);
		nbt.putString("target", target);
		nbt.putString("pool", pool);
		nbt.putString("final_state", finalState);
		nbt.putString("joint", rollable ? "rollable" : "aligned");
		nbt.putInt("placement_priority", 0);
		nbt.putInt("selection_priority", 0);
		set(x, y, z, vanillaBlock("jigsaw", "orientation", orientation), nbt);
	}

	public void placeStrawBed(int footX, int y, int footZ, String facing) {
		int headX = footX;
		int headZ = footZ;
		switch (facing) {
			case "north" -> headZ--;
			case "south" -> headZ++;
			case "west" -> headX--;
			case "east" -> headX++;
			default -> throw new IllegalArgumentException("Unsupported bed facing: " + facing);
		}
		place(footX, y, footZ, strawBed("foot", facing));
		place(headX, y, headZ, strawBed("head", facing));
	}

	/** Places or replaces both halves of a bed of the given colour (or {@code straw}). */
	public void setBed(int footX, int y, int footZ, String facing, String color) {
		int headX = footX;
		int headZ = footZ;
		switch (facing) {
			case "north" -> headZ--;
			case "south" -> headZ++;
			case "west" -> headX--;
			case "east" -> headX++;
			default -> throw new IllegalArgumentException("Unsupported bed facing: " + facing);
		}
		String id = color + "_bed";
		set(footX, y, footZ, vanillaBlock(id, "facing", facing, "part", "foot", "occupied", "false"));
		set(headX, y, headZ, vanillaBlock(id, "facing", facing, "part", "head", "occupied", "false"));
	}

	/** Places or replaces both halves of a door; {@code door} maps a half name to its state. */
	public void setDoor(int x, int y, int z, java.util.function.Function<String, CompoundTag> door) {
		set(x, y, z, door.apply("lower"));
		set(x, y + 1, z, door.apply("upper"));
	}

	public void placeCushion(int x, int supportY, int z, String color) {
		int entityY = supportY + 1;
		checkBounds(x, supportY, z);
		if (entityY >= height) {
			throw new IndexOutOfBoundsException("Cushion above template height at [" + x + ", " + entityY + ", " + z + "]");
		}
		Position anchor = new Position(x, entityY, z);
		if (entities.containsKey(anchor)) {
			throw new IllegalStateException("Duplicate entity at [" + x + ", " + entityY + ", " + z + "]");
		}
		CompoundTag nbt = new CompoundTag();
		nbt.putString("id", "minecraft:cushion");
		nbt.putString("color", color);
		entities.put(anchor, new TemplateEntity(
				x + 0.5D, entityY, z + 0.5D, x, entityY, z, nbt
		));
	}

	/** Places a persistent mob (e.g. {@code minecraft:villager}, {@code minecraft:iron_golem}) inside the template. */
	public void placeMob(int x, int y, int z, String entityId) {
		checkBounds(x, y, z);
		Position anchor = new Position(x, y, z);
		CompoundTag nbt = new CompoundTag();
		nbt.putString("id", entityId);
		nbt.putBoolean("PersistenceRequired", true);
		entities.put(anchor, new TemplateEntity(
				x + 0.5D, y, z + 0.5D, x, y, z, nbt
		));
	}

	public void place(int x, int y, int z, BlockState state, CompoundTag blockEntityData) {
		place(x, y, z, StructureNbtWriter.stateTag(state), blockEntityData);
	}

	public void place(int x, int y, int z, CompoundTag stateTag, CompoundTag blockEntityData) {
		Objects.requireNonNull(stateTag, "stateTag");
		checkBounds(x, y, z);

		Position position = new Position(x, y, z);
		if (blocks.containsKey(position)) {
			throw new IllegalStateException("Duplicate block at [" + x + ", " + y + ", " + z + "]");
		}

		blocks.put(
				position,
				new StructureNbtWriter.PlacedBlock(x, y, z, stateTag, blockEntityData)
		);
	}

	private void checkBounds(int x, int y, int z) {
		if (!contains(x, y, z)) {
			throw new IndexOutOfBoundsException(
					"Block [" + x + ", " + y + ", " + z + "] lies outside "
							+ width + "x" + height + "x" + depth + " template"
			);
		}
	}

	public byte[] build() {
		byte[] template = StructureNbtWriter.write(new ArrayList<>(blocks.values()), width, height, depth);
		return entities.isEmpty() ? template : injectEntities(template, entities.values());
	}

	private static byte[] injectEntities(byte[] compressedTemplate, Collection<TemplateEntity> entities) {
		try {
			CompoundTag root = NbtIo.readCompressed(
					new ByteArrayInputStream(compressedTemplate),
					NbtAccounter.unlimitedHeap()
			);
			ListTag entityList = new ListTag();
			for (TemplateEntity entity : entities) {
				CompoundTag entry = new CompoundTag();
				ListTag position = new ListTag();
				position.add(DoubleTag.valueOf(entity.x()));
				position.add(DoubleTag.valueOf(entity.y()));
				position.add(DoubleTag.valueOf(entity.z()));
				entry.put("pos", position);

				ListTag blockPosition = new ListTag();
				blockPosition.add(IntTag.valueOf(entity.blockX()));
				blockPosition.add(IntTag.valueOf(entity.blockY()));
				blockPosition.add(IntTag.valueOf(entity.blockZ()));
				entry.put("blockPos", blockPosition);
				entry.put("nbt", entity.nbt().copy());
				entityList.add(entry);
			}
			root.put("entities", entityList);

			ByteArrayOutputStream output = new ByteArrayOutputStream(compressedTemplate.length + 256);
			NbtIo.writeCompressed(root, output);
			return output.toByteArray();
		} catch (IOException exception) {
			throw new IllegalStateException("Unable to add entities to generated structure template", exception);
		}
	}

	private record TemplateEntity(
			double x, double y, double z,
			int blockX, int blockY, int blockZ,
			CompoundTag nbt
	) {
		private TemplateEntity {
			Objects.requireNonNull(nbt, "nbt");
		}
	}

	private record Position(int x, int y, int z) {}
}
