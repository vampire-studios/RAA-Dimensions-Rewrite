package net.vampirestudios.geogenesis_dimensions.mixin;

import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.worldselection.WorldOpenFlows;
import net.minecraft.core.HolderLookup;
import net.minecraft.world.level.LevelSettings;
import net.minecraft.world.level.levelgen.WorldDimensions;
import net.minecraft.world.level.levelgen.WorldOptions;
import net.vampirestudios.geogenesis_dimensions.registry.MaterialSeed;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import java.util.function.Function;

@Mixin(WorldOpenFlows.class)
public abstract class WorldOpenFlowsMixin {
	/**
	 * Fresh client worlds created with already-final options (demo / quick-play style
	 * flows) run a full {@code WorldLoader.load} - capture the chosen seed before it fires.
	 */
	@Inject(method = "createFreshLevel", at = @At("HEAD"))
	private void geogenesis_dimensions$captureFreshSeed(String levelId, LevelSettings levelSettings, WorldOptions options,
			Function<HolderLookup.Provider, WorldDimensions> dimensionsProvider, Screen parentScreen, CallbackInfo ci) {
		MaterialSeed.setFresh(options.seed());
	}
}
