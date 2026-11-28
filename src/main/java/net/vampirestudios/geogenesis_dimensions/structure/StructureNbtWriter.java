package net.vampirestudios.geogenesis_dimensions.structure;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.IntTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.NbtIo;
import net.minecraft.nbt.NbtUtils;
import net.minecraft.world.level.block.state.BlockState;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.UncheckedIOException;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Hand-builds a {@code .nbt} structure file's bytes directly from a list of placed
 * blocks, instead of going through {@link net.minecraft.world.level.levelgen.structure.templatesystem.StructureTemplate}'s
 * object model - that class has no public constructor or "add these blocks" entry
 * point that doesn't require a live {@code Level} to copy from (its {@code Palette}
 * constructor is private). The raw schema needs no RegistryAccess to write, so this
 * uses the same real vanilla helpers ({@link NbtUtils#writeBlockState}, {@link
 * NbtUtils#addCurrentDataVersion}) that {@code StructureTemplate.save} itself calls,
 * just without going through the rest of that class.
 */
public final class StructureNbtWriter {

	/**
	 * {@code stateTag} is the palette entry ({@code id} + optional {@code properties})
	 * written directly - kept as raw NBT instead of a live {@link BlockState} because
	 * per-material blocks are registered later (at world load, via RRE) than these
	 * templates are baked. Use {@link #stateTag(BlockState)} for vanilla blocks.
	 */
	public record PlacedBlock(int x, int y, int z, CompoundTag stateTag, CompoundTag blockEntityNbt) {
		/** Convenience for statically-registered (vanilla or mod-init) blocks. */
		public PlacedBlock(int x, int y, int z, BlockState state, CompoundTag blockEntityNbt) {
			this(x, y, z, StructureNbtWriter.stateTag(state), blockEntityNbt);
		}
	}

	private StructureNbtWriter() {}

	public static CompoundTag stateTag(BlockState state) {
		return NbtUtils.writeBlockState(state);
	}

	/** Builds gzip-compressed structure NBT bytes, matching the schema StructureTemplate.save() writes. */
	public static byte[] write(List<PlacedBlock> blocks, int sizeX, int sizeY, int sizeZ) {
		Map<CompoundTag, Integer> paletteIndices = new LinkedHashMap<>();
		ListTag blockList = new ListTag();

		for (PlacedBlock block : blocks) {
			int paletteIndex = paletteIndices.computeIfAbsent(block.stateTag(), s -> paletteIndices.size());

			CompoundTag blockTag = new CompoundTag();
			ListTag pos = new ListTag();
			pos.add(IntTag.valueOf(block.x()));
			pos.add(IntTag.valueOf(block.y()));
			pos.add(IntTag.valueOf(block.z()));
			blockTag.put("pos", pos);
			blockTag.putInt("state", paletteIndex);
			if (block.blockEntityNbt() != null) {
				blockTag.put("nbt", block.blockEntityNbt());
			}
			blockList.add(blockTag);
		}

		ListTag paletteList = new ListTag();
		for (CompoundTag stateTag : paletteIndices.keySet()) {
			paletteList.add(stateTag);
		}

		ListTag sizeList = new ListTag();
		sizeList.add(IntTag.valueOf(sizeX));
		sizeList.add(IntTag.valueOf(sizeY));
		sizeList.add(IntTag.valueOf(sizeZ));

		CompoundTag root = new CompoundTag();
		root.put("size", sizeList);
		root.put("palette", paletteList);
		root.put("blocks", blockList);
		root.put("entities", new ListTag());
		NbtUtils.addCurrentDataVersion(root);

		try {
			ByteArrayOutputStream out = new ByteArrayOutputStream();
			NbtIo.writeCompressed(root, out);
			return out.toByteArray();
		} catch (IOException e) {
			throw new UncheckedIOException(e);
		}
	}
}
