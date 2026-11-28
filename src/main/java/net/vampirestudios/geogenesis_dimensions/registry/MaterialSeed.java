package net.vampirestudios.geogenesis_dimensions.registry;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.NbtAccounter;
import net.minecraft.nbt.NbtIo;
import net.minecraft.server.MinecraftServer;
import net.minecraft.world.level.storage.LevelResource;
import net.minecraft.world.level.storage.LevelStorageSource;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.AtomicMoveNotSupportedException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.OptionalLong;
import java.util.zip.CRC32;

import static net.vampirestudios.geogenesis_dimensions.GeogenesisDimensions.MOD_ID;

/**
 * Tracks the seed the dimensions/materials are generated from (ported from
 * RAA-Materials' {@code MaterialSeed}).
 * <p>
 * Generation happens inside {@code WorldLoader.load} (see
 * {@link GeogenesisDimensionsLoader}), before the server exists and before level data is
 * deserialized - so the seed has to be captured from the code paths that open a world,
 * where it is still in scope:
 * <ul>
 *   <li>{@code ServerPacksSource.createPackRepository} (both overloads) - runs right
 *       before every real world load (client and dedicated). For existing worlds the seed
 *       is read back from the mod's seed-data file, falling back to the
 *       world seed in {@code data/minecraft/world_gen_settings.dat} for worlds that
 *       predate that file.</li>
 *   <li>{@code WorldOpenFlows.createFreshLevel} - fresh client worlds created with known
 *       options (demo/quick-play style flows).</li>
 *   <li>{@code Main.loadOrCreateConfig} - fresh dedicated-server worlds, seed from
 *       {@code server.properties}.</li>
 * </ul>
 * New singleplayer worlds made through the world-creation screen never re-run
 * {@code WorldLoader.load} after the final seed is chosen, so no capture is possible
 * there; the loader falls back to a save-path seed (or randomness), which
 * {@link #persist} then pins to the world at server start so every later load rebuilds
 * the same set.
 */
public final class MaterialSeed {
	private static final Logger LOGGER = LoggerFactory.getLogger(MOD_ID);
	private static final String FILE_NAME = MOD_ID + "_seed.dat";
	private static final String LEVEL_DAT = "level.dat";

	private static volatile OptionalLong savedSeed = OptionalLong.empty();
	private static volatile OptionalLong freshSeed = OptionalLong.empty();
	private static volatile OptionalLong savePathSeed = OptionalLong.empty();
	private static volatile OptionalLong activeSeed = OptionalLong.empty();

	private MaterialSeed() {}

	/** New-world path: the seed the world is about to be created with. */
	public static void setFresh(long seed) {
		freshSeed = OptionalLong.of(seed);
	}

	/** Existing-world path (client singleplayer and dedicated): read the seed back from the save. */
	public static void captureFromSave(LevelStorageSource.LevelStorageAccess access) {
		if (!access.hasWorldData()) return;
		captureFromDataDir(access.getLevelPath(LevelResource.DATA));
	}

	/**
	 * Existing-world path via the world's datapack dir ({@code <world>/datapacks}).
	 * <p>
	 * The create-world screen also builds pack repositories from this overload, but for a
	 * temporary {@code mcworld-*} directory (Data Packs / Experiments screens, Re-Create).
	 * Its parent is the system temp folder, not a world - treating it as one gave every
	 * such world the same path-derived seed - so only real world folders count.
	 */
	public static void captureFromDatapackDir(Path datapackDir) {
		Path worldDir = datapackDir.getParent();
		if (worldDir == null || !Files.isRegularFile(worldDir.resolve(LEVEL_DAT))) return;
		captureFromDataDir(worldDir.resolve("data"));
	}

	private static void captureFromDataDir(Path dataDir) {
		savePathSeed = OptionalLong.of(stablePathSeed(dataDir));
		Path seedFile = dataDir.resolve(FILE_NAME);
		OptionalLong seed = readSeedTag(seedFile, false);
		if (seed.isEmpty()) {
			seed = readSeedTag(backupOf(seedFile), false);
			if (seed.isPresent()) {
				LOGGER.warn("[Geogenesis Dimensions] {} was missing or unreadable, restored the generation seed from its backup", seedFile);
			}
		}
		if (seed.isEmpty()) {
			seed = readSeedTag(dataDir.resolve("minecraft").resolve("world_gen_settings.dat"), true);
		}
		savedSeed = seed;
	}

	/**
	 * Takes and clears the pending seed; a seed read from the save wins over a pending
	 * fresh-world seed. If neither path gives us the real seed, fall back to a stable
	 * hash of the save path instead of session randomness so rejoining cannot reshuffle.
	 */
	public static OptionalLong consumePending() {
		OptionalLong result = savedSeed.isPresent()
				? savedSeed
				: (freshSeed.isPresent()
				   ? freshSeed
				   : savePathSeed
				);
		savedSeed = OptionalLong.empty();
		freshSeed = OptionalLong.empty();
		savePathSeed = OptionalLong.empty();
		return result;
	}

	/** Called by the loader with the seed that was actually used for generation. */
	public static void setActive(long seed) {
		activeSeed = OptionalLong.of(seed);
	}

	public static OptionalLong active() {
		return activeSeed;
	}

	/**
	 * Writes the active generation seed into the world folder so later loads of this
	 * world regenerate the exact same dimensions and materials. Safe to call every
	 * server start.
	 */
	public static void persist(MinecraftServer server) {
		OptionalLong seed = activeSeed;
		if (seed.isEmpty()) return;
		try {
			Path dataDir = server.getWorldPath(LevelResource.ROOT).resolve("data");
			Path seedFile = dataDir.resolve(FILE_NAME);
			Path backupFile = backupOf(seedFile);
			boolean mainCurrent = readSeedTag(seedFile, false).equals(seed);
			if (mainCurrent && readSeedTag(backupFile, false).equals(seed)) {
				return;
			}

			Files.createDirectories(dataDir);
			CompoundTag tag = new CompoundTag();
			tag.putLong("seed", seed.getAsLong());
			// Write the backup first, then replace the main file atomically, so a crash
			// mid-write can never leave the world without a readable copy of its seed.
			writeAtomically(tag, backupFile);
			if (!mainCurrent) {
				writeAtomically(tag, seedFile);
			}
		} catch (Exception e) {
			LOGGER.error("[Geogenesis Dimensions] Failed to persist generation seed - this world may generate different content next launch", e);
		}
	}

	private static void writeAtomically(CompoundTag tag, Path target) throws IOException {
		Path temp = target.resolveSibling(target.getFileName() + ".tmp");
		NbtIo.writeCompressed(tag, temp);
		try {
			Files.move(temp, target, StandardCopyOption.REPLACE_EXISTING, StandardCopyOption.ATOMIC_MOVE);
		} catch (AtomicMoveNotSupportedException e) {
			Files.move(temp, target, StandardCopyOption.REPLACE_EXISTING);
		}
	}

	private static Path backupOf(Path seedFile) {
		return seedFile.resolveSibling(seedFile.getFileName() + "_old");
	}

	/**
	 * Reads a long {@code seed} from a compressed NBT file. Our own file stores it at the
	 * root; vanilla's {@code world_gen_settings.dat} saved data nests it under {@code data}.
	 */
	private static OptionalLong readSeedTag(Path file, boolean nestedInData) {
		if (!Files.isRegularFile(file)) return OptionalLong.empty();
		try {
			CompoundTag root = NbtIo.readCompressed(file, NbtAccounter.unlimitedHeap());
			CompoundTag holder = nestedInData ? root.getCompoundOrEmpty("data") : root;
			if (!holder.contains("seed")) return OptionalLong.empty();
			return OptionalLong.of(holder.getLongOr("seed", 0L));
		} catch (Exception e) {
			LOGGER.error("[Geogenesis Dimensions] Failed to read seed from {}", file, e);
			return OptionalLong.empty();
		}
	}

	private static long stablePathSeed(Path savePath) {
		CRC32 crc = new CRC32();
		byte[] bytes = savePath.toAbsolutePath()
				.normalize()
				.toString()
				.getBytes(StandardCharsets.UTF_8);
		crc.update(bytes, 0, bytes.length);
		return crc.getValue();
	}
}
