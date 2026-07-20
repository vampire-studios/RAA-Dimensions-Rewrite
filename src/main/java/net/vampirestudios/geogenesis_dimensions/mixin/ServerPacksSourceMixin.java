package net.vampirestudios.geogenesis_dimensions.mixin;

import net.minecraft.server.packs.repository.PackRepository;
import net.minecraft.server.packs.repository.ServerPacksSource;
import net.minecraft.world.level.storage.LevelStorageSource;
import net.minecraft.world.level.validation.DirectoryValidator;
import net.vampirestudios.geogenesis_dimensions.registry.MaterialSeed;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import java.nio.file.Path;

/**
 * Every real world open (client singleplayer and dedicated) builds its pack repository
 * from the world's storage right before {@code WorldLoader.load} runs - the last moment
 * the generation seed can be read back from the save before registration happens inside
 * the load (see {@code GeogenesisDimensionsLoader}).
 */
@Mixin(ServerPacksSource.class)
public abstract class ServerPacksSourceMixin {

	@Inject(method = "createPackRepository(Lnet/minecraft/world/level/storage/LevelStorageSource$LevelStorageAccess;)Lnet/minecraft/server/packs/repository/PackRepository;", at = @At("HEAD"))
	private static void geogenesis_dimensions$captureSeedFromSave(LevelStorageSource.LevelStorageAccess access, CallbackInfoReturnable<PackRepository> cir) {
		MaterialSeed.captureFromSave(access);
	}

	@Inject(method = "createPackRepository(Ljava/nio/file/Path;Lnet/minecraft/world/level/validation/DirectoryValidator;)Lnet/minecraft/server/packs/repository/PackRepository;", at = @At("HEAD"))
	private static void geogenesis_dimensions$captureSeedFromDatapackDir(Path datapackDir, DirectoryValidator validator, CallbackInfoReturnable<PackRepository> cir) {
		MaterialSeed.captureFromDatapackDir(datapackDir);
	}
}
