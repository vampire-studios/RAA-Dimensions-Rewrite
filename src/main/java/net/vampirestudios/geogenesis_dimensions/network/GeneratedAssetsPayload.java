package net.vampirestudios.geogenesis_dimensions.network;

import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.vampirestudios.geogenesis_dimensions.GeogenesisDimensions;

/**
 * Server-to-client copy of the per-world generated asset pack (material block models,
 * blockstates, dimension and biome names, ...). {@code files} is the gzip-compressed
 * encoding produced by {@link GeneratedAssetSync#encode}.
 */
public record GeneratedAssetsPayload(long seed, byte[] files) implements CustomPacketPayload {
	public static final Type<GeneratedAssetsPayload> TYPE = new Type<>(GeogenesisDimensions.modId("generated_assets"));
	public static final StreamCodec<FriendlyByteBuf, GeneratedAssetsPayload> CODEC =
			CustomPacketPayload.codec(GeneratedAssetsPayload::write, GeneratedAssetsPayload::read);

	private static GeneratedAssetsPayload read(FriendlyByteBuf buffer) {
		return new GeneratedAssetsPayload(buffer.readLong(), buffer.readByteArray());
	}

	private void write(FriendlyByteBuf buffer) {
		buffer.writeLong(seed);
		buffer.writeByteArray(files);
	}

	@Override
	public Type<GeneratedAssetsPayload> type() {
		return TYPE;
	}
}
