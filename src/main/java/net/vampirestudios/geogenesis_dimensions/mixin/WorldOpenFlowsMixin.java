package net.vampirestudios.geogenesis_dimensions.mixin;

import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.worldselection.WorldOpenFlows;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.LayeredRegistryAccess;
import net.minecraft.server.RegistryLayer;
import net.minecraft.server.ReloadableServerResources;
import net.minecraft.world.level.gamerules.GameRules;
import net.minecraft.world.level.LevelSettings;
import net.minecraft.world.level.levelgen.WorldDimensions;
import net.minecraft.world.level.levelgen.WorldOptions;
import net.minecraft.world.level.storage.LevelDataAndDimensions;
import net.minecraft.world.level.storage.LevelStorageSource;
import net.vampirestudios.geogenesis_dimensions.GeogenesisDimensions;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import java.util.Optional;
import java.util.function.Function;

/**
 * Client-only counterpart to {@link ServerPacksSourceMixin}: for a BRAND NEW singleplayer
 * world (no existing save yet, so there's no world_gen_settings.dat to read), the player's
 * chosen seed is already available as a parameter here - {@code WorldOptions options} -
 * before this method calls {@code ServerPacksSource.createPackRepository(...)} internally
 * a few lines later. We intercept here instead of trying to read it off disk.
 */
@Mixin(WorldOpenFlows.class)
public abstract class WorldOpenFlowsMixin {

	@Inject(method = "createFreshLevel", at = @At("HEAD"))
	private void geogenesis_dimensions$generateForFreshWorld(String levelId, LevelSettings levelSettings, WorldOptions options,
			Function<HolderLookup.Provider, WorldDimensions> dimensionsProvider, Screen parentScreen, CallbackInfo ci) {
		GeogenesisDimensions.generateForWorldSeed(options.seed());
	}

	@Inject(method = "createLevelFromExistingSettings", at = @At("HEAD"))
	private void geogenesis_dimensions$generateForCreatedWorld(LevelStorageSource.LevelStorageAccess levelSourceAccess,
			ReloadableServerResources serverResources,
			LayeredRegistryAccess<RegistryLayer> registryAccess,
			LevelDataAndDimensions.WorldDataAndGenSettings worldDataAndGenSettings,
			Optional<GameRules> gameRules,
			CallbackInfo ci) {
		GeogenesisDimensions.generateForWorldSeed(worldDataAndGenSettings.genSettings().options().seed());
	}
}
