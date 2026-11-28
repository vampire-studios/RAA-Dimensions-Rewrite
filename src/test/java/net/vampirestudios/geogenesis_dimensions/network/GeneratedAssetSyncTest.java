package net.vampirestudios.geogenesis_dimensions.network;

import net.minecraft.resources.Identifier;
import org.junit.jupiter.api.Test;

import java.io.ByteArrayOutputStream;
import java.io.DataOutputStream;
import java.io.EOFException;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.util.Map;
import java.util.zip.GZIPOutputStream;

import static org.junit.jupiter.api.Assertions.*;

class GeneratedAssetSyncTest {

	@Test
	void decodeReadsValidEntries() throws IOException {
		ByteArrayOutputStream bytes = new ByteArrayOutputStream();
		try (DataOutputStream out = new DataOutputStream(new GZIPOutputStream(bytes))) {
			out.writeInt(1);
			out.writeUTF("geogenesis_dimensions:lang/en_us.json");
			byte[] body = "{\"k\":\"v\"}".getBytes(StandardCharsets.UTF_8);
			out.writeInt(body.length);
			out.write(body);
		}

		Map<Identifier, byte[]> decoded = GeneratedAssetSync.decode(bytes.toByteArray());
		assertEquals(1, decoded.size());
		Identifier key = Identifier.fromNamespaceAndPath("geogenesis_dimensions", "lang/en_us.json");
		assertArrayEquals("{\"k\":\"v\"}".getBytes(StandardCharsets.UTF_8), decoded.get(key));
	}

	@Test
	void decodeRejectsTruncatedStream() throws IOException {
		ByteArrayOutputStream bytes = new ByteArrayOutputStream();
		try (DataOutputStream out = new DataOutputStream(new GZIPOutputStream(bytes))) {
			out.writeInt(1);
			out.writeUTF("geogenesis_dimensions:models/block/test.json");
			out.writeInt(100);
			out.write(new byte[]{1, 2, 3});
		}

		assertThrows(EOFException.class, () -> GeneratedAssetSync.decode(bytes.toByteArray()));
	}

	@Test
	void decodeRejectsNegativeFileCount() throws IOException {
		ByteArrayOutputStream bytes = new ByteArrayOutputStream();
		try (DataOutputStream out = new DataOutputStream(new GZIPOutputStream(bytes))) {
			out.writeInt(-5);
		}

		assertThrows(IOException.class, () -> GeneratedAssetSync.decode(bytes.toByteArray()));
	}
}
