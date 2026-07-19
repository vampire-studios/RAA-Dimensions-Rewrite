package net.vampirestudios.geogenesis_dimensions.mixin;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.NbtAccounter;
import net.minecraft.nbt.NbtIo;
import net.minecraft.server.packs.repository.PackRepository;
import net.minecraft.server.packs.repository.ServerPacksSource;
import net.minecraft.world.level.storage.LevelResource;
import net.minecraft.world.level.storage.LevelStorageSource;
import net.minecraft.world.level.validation.DirectoryValidator;
import net.vampirestudios.geogenesis_dimensions.GeogenesisDimensions;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;

/**
 * {@code ServerPacksSource.createPackRepository(LevelStorageAccess)} is the shared choke
 * point (both client singleplayer and dedicated server) where the game builds the pack
 * list right before consuming it for registry loading - this fires long before any
 * "normal" Fabric lifecycle event exposes the world. For an EXISTING world, the seed is
 * already on disk at this point (in {@code data/minecraft/world_gen_settings.dat}, a
 * plain "seed" long tag flattened directly under "data" - confirmed by inspecting a real
 * generated save, see WorldOptions.CODEC/WorldGenSettings.CODEC), so we read it here and
 * hand it to the pack generator before the game reads our resources.
 * <p>
 * This deliberately does NOT decode the file via WorldGenSettings.CODEC, since that codec
 * needs a fully-loaded RegistryAccess for its dimensions half - a circular dependency we
 * don't have at this point. We only need the seed, which is a bare NBT long with no
 * registry dependency, so we read it directly.
 */
@Mixin(ServerPacksSource.class)
public abstract class ServerPacksSourceMixin {

	@Inject(method = "createPackRepository(Lnet/minecraft/world/level/storage/LevelStorageSource$LevelStorageAccess;)Lnet/minecraft/server/packs/repository/PackRepository;", at = @At("HEAD"))
	private static void geogenesis_dimensions$generateForExistingWorld(LevelStorageSource.LevelStorageAccess access, CallbackInfoReturnable<PackRepository> cir) {
		Long seed = geogenesis_dimensions$readPersistedSeed(access);
		if (seed != null) {
			GeogenesisDimensions.generateForWorldSeed(seed);
		}
	}

	@Inject(method = "createPackRepository(Ljava/nio/file/Path;Lnet/minecraft/world/level/validation/DirectoryValidator;)Lnet/minecraft/server/packs/repository/PackRepository;", at = @At("HEAD"))
	private static void geogenesis_dimensions$generateForWorldDatapackPath(Path datapackDir, DirectoryValidator validator, CallbackInfoReturnable<PackRepository> cir) {
		Long seed = geogenesis_dimensions$readPersistedSeed(datapackDir);
		if (seed != null) {
			GeogenesisDimensions.generateForWorldSeed(seed);
		}
	}

	private static Long geogenesis_dimensions$readPersistedSeed(LevelStorageSource.LevelStorageAccess access) {
		if (!access.hasWorldData()) return null;
		return geogenesis_dimensions$readWorldGenSettingsSeed(access.getLevelPath(LevelResource.DATA).resolve("minecraft").resolve("world_gen_settings.dat"));
	}

	private static Long geogenesis_dimensions$readPersistedSeed(Path datapackDir) {
		Path worldDir = datapackDir.getParent();
		if (worldDir == null) {
			return null;
		}
		return geogenesis_dimensions$readWorldGenSettingsSeed(worldDir.resolve("data").resolve("minecraft").resolve("world_gen_settings.dat"));
	}

	private static Long geogenesis_dimensions$readWorldGenSettingsSeed(Path file) {
		try {
			if (!Files.exists(file)) return null;
			CompoundTag root = NbtIo.readCompressed(file, NbtAccounter.unlimitedHeap());
			CompoundTag data = root.getCompoundOrEmpty("data");
			if (!data.contains("seed")) return null;
			return data.getLongOr("seed", 0L);
		} catch (IOException e) {
			return null;
		}
	}
}
