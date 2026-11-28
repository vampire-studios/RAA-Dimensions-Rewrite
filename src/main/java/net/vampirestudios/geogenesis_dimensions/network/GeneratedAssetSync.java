package net.vampirestudios.geogenesis_dimensions.network;

import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
import net.fabricmc.fabric.api.networking.v1.ServerPlayConnectionEvents;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.resources.Identifier;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.packs.PackType;
import net.minecraft.server.packs.resources.IoSupplier;
import net.vampirestudios.geogenesis_dimensions.GeogenesisDimensions;
import net.vampirestudios.geogenesis_dimensions.registry.MaterialSeed;
import net.vampirestudios.packwright.api.RuntimeResourcePack;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.DataInputStream;
import java.io.DataOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.OptionalLong;
import java.util.concurrent.atomic.AtomicReference;
import java.util.zip.GZIPInputStream;
import java.util.zip.GZIPOutputStream;

/**
 * Ships the generated asset pack to players on remote clients.
 * <p>
 * The asset pack is built alongside the world data during the registry load, which only
 * runs where the server runs. A client in the same process (singleplayer, or the host of
 * a LAN world) shares it directly; a client of a dedicated server - or a LAN guest - only
 * receives the material definitions through RRE and would otherwise be left without the
 * block models, blockstates and dimension/biome names. Those clients get the pack's
 * contents in one payload on join and mount them as their own runtime asset pack.
 */
public final class GeneratedAssetSync {
	private static final Logger LOGGER = LoggerFactory.getLogger("GeogenesisDimensions/AssetSync");
	private static final int MAX_PAYLOAD_BYTES = 64 * 1024 * 1024;
	private static final int MAX_FILES = 1_000_000;

	/** Encoded payload for the current world, built on the first join and reused. */
	private static final AtomicReference<GeneratedAssetsPayload> CACHED = new AtomicReference<>();

	private GeneratedAssetSync() {}

	/** Common init: registers the payload type and the server-side join hook. */
	public static void init() {
		PayloadTypeRegistry.clientboundPlay().registerLarge(
				GeneratedAssetsPayload.TYPE, GeneratedAssetsPayload.CODEC, MAX_PAYLOAD_BYTES
		);
		ServerPlayConnectionEvents.JOIN.register((handler, sender, server) -> sendTo(handler.getPlayer(), server));
	}

	/** Drops the cached payload; called whenever the generated world state is reset or rebuilt. */
	public static void invalidate() {
		CACHED.set(null);
	}

	private static void sendTo(ServerPlayer player, MinecraftServer server) {
		// The in-process client already has the pack itself.
		if (server.isSingleplayerOwner(player.nameAndId())) return;
		if (!ServerPlayNetworking.canSend(player, GeneratedAssetsPayload.TYPE)) return;

		GeneratedAssetsPayload payload = payloadFor(GeogenesisDimensions.generatedAssetPack());
		if (payload != null) {
			ServerPlayNetworking.send(player, payload);
		}
	}

	private static GeneratedAssetsPayload payloadFor(RuntimeResourcePack pack) {
		if (pack == null) return null;
		GeneratedAssetsPayload cached = CACHED.get();
		if (cached != null) return cached;

		try {
			byte[] files = encode(pack);
			OptionalLong seed = MaterialSeed.active();
			GeneratedAssetsPayload payload = new GeneratedAssetsPayload(seed.orElse(0L), files);
			LOGGER.info("Prepared generated asset pack for remote clients ({} KiB compressed)", files.length / 1024);
			CACHED.compareAndSet(null, payload);
			return payload;
		} catch (IOException | RuntimeException e) {
			LOGGER.error("Failed to encode the generated asset pack; remote clients will miss generated models and names", e);
			return null;
		}
	}

	/** Every client resource in {@code pack}, sorted by id, as a gzip-compressed blob. */
	static byte[] encode(RuntimeResourcePack pack) throws IOException {
		// Collect suppliers first and read them after listing: the pack holds its lock
		// while listing, and lazily generated resources may need it to produce their bytes.
		List<Map.Entry<Identifier, IoSupplier<InputStream>>> listed = new ArrayList<>();
		for (String namespace : pack.getNamespaces(PackType.CLIENT_RESOURCES)) {
			pack.listResources(PackType.CLIENT_RESOURCES, namespace, "",
					(id, supplier) -> listed.add(Map.entry(id, supplier)));
		}
		listed.sort(Comparator.comparing(entry -> entry.getKey().toString()));

		ByteArrayOutputStream bytes = new ByteArrayOutputStream();
		try (DataOutputStream out = new DataOutputStream(new GZIPOutputStream(bytes))) {
			out.writeInt(listed.size());
			for (Map.Entry<Identifier, IoSupplier<InputStream>> entry : listed) {
				byte[] data;
				try (InputStream in = entry.getValue().get()) {
					data = in.readAllBytes();
				}
				out.writeUTF(entry.getKey().toString());
				out.writeInt(data.length);
				out.write(data);
			}
		}
		return bytes.toByteArray();
	}

	static Map<Identifier, byte[]> decode(byte[] encoded) throws IOException {
		try (DataInputStream in = new DataInputStream(new GZIPInputStream(new ByteArrayInputStream(encoded)))) {
			int count = in.readInt();
			if (count < 0 || count > MAX_FILES) {
				throw new IOException("Invalid generated asset count " + count);
			}
			Map<Identifier, byte[]> files = new LinkedHashMap<>(count);
			long totalBytes = 0L;
			for (int i = 0; i < count; i++) {
				String rawId = in.readUTF();
				Identifier id = Identifier.tryParse(rawId);
				int length = in.readInt();
				if (id == null || length < 0 || length > MAX_PAYLOAD_BYTES) {
					throw new IOException("Invalid generated asset entry '" + rawId + "' (" + length + " bytes)");
				}
				totalBytes += length;
				if (totalBytes > MAX_PAYLOAD_BYTES) {
					throw new IOException("Generated asset pack exceeds maximum decompressed size (" + totalBytes + " bytes)");
				}
				byte[] data = new byte[length];
				in.readFully(data);
				files.put(id, data);
			}
			return files;
		}
	}

	/**
	 * Client side: rebuilds the received files as a runtime asset pack and hands it to the
	 * existing reload watcher. Must not be used by a client that shares the server's pack.
	 */
	public static void install(GeneratedAssetsPayload payload) {
		Map<Identifier, byte[]> files;
		try {
			files = decode(payload.files());
		} catch (IOException e) {
			LOGGER.error("Failed to decode the generated asset pack sent by the server", e);
			return;
		}

		RuntimeResourcePack pack = RuntimeResourcePack.create(
				GeogenesisDimensions.MOD_ID + ":remote_assets_" + Long.toUnsignedString(payload.seed(), 36)
		);
		pack.addResourcePackMcmeta("Geogenesis Dimensions generated assets (from server)");
		files.forEach((id, data) -> pack.addResource(PackType.CLIENT_RESOURCES, id, data));
		GeogenesisDimensions.installAssetPack(pack);
		LOGGER.info("Installed {} generated asset files from the server", files.size());
	}
}
