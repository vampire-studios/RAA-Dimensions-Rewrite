package net.vampirestudios.geogenesis_dimensions.mixin;

import net.minecraft.client.gui.screens.worldselection.CreateWorldScreen;
import net.minecraft.client.gui.screens.worldselection.WorldCreationUiState;
import net.vampirestudios.geogenesis_dimensions.GeogenesisDimensions;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(CreateWorldScreen.class)
public abstract class CreateWorldScreenMixin {

	@Shadow
	@Final
	private WorldCreationUiState uiState;

	@Inject(method = "onCreate", at = @At("HEAD"))
	private void geogenesis_dimensions$generateBeforeRegistryBake(CallbackInfo ci) {
		GeogenesisDimensions.generateForWorldSeed(this.uiState.getSettings().options().seed());
	}
}
