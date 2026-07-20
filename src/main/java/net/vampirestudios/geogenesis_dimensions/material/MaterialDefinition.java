package net.vampirestudios.geogenesis_dimensions.material;

import net.minecraft.network.FriendlyByteBuf;

/**
 * One generated material, as claimed by {@link MaterialAllocator} during
 * {@code generateForWorldSeed}. This is the unit the RRE loader registers real
 * per-material blocks/items from (mirroring RAA-Materials' {@code MaterialDef}),
 * and the unit synced to remote clients during the configuration phase.
 *
 * @param family        which block-shape family this material belongs to
 * @param index         the family-local material index (same index space the worldgen
 *                      and color tables already use)
 * @param name          the snake_case material name used in block/model ids
 * @param displayName   the human-readable material name used in lang entries
 * @param primaryColor  stone/wood-grain/leaves tint color
 * @param secondaryColor bark tint for WOOD; 0 otherwise
 * @param linkedIndex   for WOOD: the primary LEAVES index grown by its sapling;
 *                      for LEAVES: the owning WOOD index; -1 otherwise
 */
public record MaterialDefinition(
		Family family,
		int index,
		String name,
		String displayName,
		int primaryColor,
		int secondaryColor,
		int linkedIndex
) {

	public enum Family {
		STONE,
		WOOD,
		LEAVES;

		public static Family byOrdinal(int ordinal) {
			return values()[ordinal];
		}
	}

	public void write(FriendlyByteBuf buffer) {
		buffer.writeVarInt(family.ordinal());
		buffer.writeVarInt(index);
		buffer.writeUtf(name);
		buffer.writeUtf(displayName);
		buffer.writeInt(primaryColor);
		buffer.writeInt(secondaryColor);
		buffer.writeVarInt(linkedIndex);
	}

	public static MaterialDefinition read(FriendlyByteBuf buffer) {
		return new MaterialDefinition(
				Family.byOrdinal(buffer.readVarInt()),
				buffer.readVarInt(),
				buffer.readUtf(),
				buffer.readUtf(),
				buffer.readInt(),
				buffer.readInt(),
				buffer.readVarInt()
		);
	}
}
