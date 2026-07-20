package net.vampirestudios.geogenesis_dimensions.mixin;

import com.mojang.serialization.Dynamic;
import net.minecraft.server.Main;
import net.minecraft.server.WorldLoader;
import net.minecraft.server.dedicated.DedicatedServerProperties;
import net.minecraft.server.packs.repository.PackRepository;
import net.vampirestudios.geogenesis_dimensions.registry.MaterialSeed;
import org.jspecify.annotations.Nullable;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(Main.class)
public abstract class MainMixin {
	/**
	 * A dedicated server creating a brand-new world has no level data yet - the seed comes
	 * from {@code server.properties}. This runs right before {@code WorldLoader.load}.
	 * (Existing worlds are covered by the {@code ServerPacksSource} capture instead.)
	 */
	@Inject(method = "loadOrCreateConfig", at = @At("HEAD"))
	private static void geogenesis_dimensions$captureDedicatedSeed(
			DedicatedServerProperties properties,
			@Nullable Dynamic<?> levelDataTag,
			boolean safeModeEnabled,
			PackRepository packRepository,
			CallbackInfoReturnable<WorldLoader.InitConfig> cir
	) {
		if (levelDataTag == null) {
			MaterialSeed.setFresh(properties.worldOptions.seed());
		}
	}
}
