package net.vampirestudios.geogenesis_dimensions.mixin;

import net.minecraft.core.WritableRegistry;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.RegistryLoadTask;
import net.minecraft.resources.RegistryOps;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.level.dimension.LevelStem;
import net.vampirestudios.geogenesis_dimensions.api.DimensionRegistryEvents;
import net.vampirestudios.geogenesis_dimensions.api.RegistryLoadTaskExtension;
import net.vampirestudios.geogenesis_dimensions.impl.DimensionRegistryLoadContextImpl;
import org.jspecify.annotations.Nullable;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import java.util.Map;

@Mixin(RegistryLoadTask.class)
public abstract class RegistryLoadTaskMixin<T> implements RegistryLoadTaskExtension {

	@Shadow
	@Final
	private WritableRegistry<T> registry;

	@Unique
	private RegistryOps.@Nullable RegistryInfoLookup geogenDimensions$registryInfoLookup;

	@Unique
	private boolean geogenDimensions$modifyEventInvoked;

	@Override
	public void geogenDimensions$setRegistryInfoLookup(RegistryOps.RegistryInfoLookup registryInfoLookup) {
		this.geogenDimensions$registryInfoLookup = registryInfoLookup;
	}

	@Inject(
			method = "freezeRegistry",
			at = @At("HEAD"),
			cancellable = true
	)
	private void geogenDimensions$beforeRegistryFreeze(
			Map<ResourceKey<?>, Exception> loadingErrors,
			CallbackInfoReturnable<Boolean> callback
	) {
		if (!this.registry.key().equals(Registries.LEVEL_STEM)) {
			return;
		}

		if (this.geogenDimensions$modifyEventInvoked) {
			return;
		}

		this.geogenDimensions$modifyEventInvoked = true;

		RegistryOps.RegistryInfoLookup registryInfoLookup = this.geogenDimensions$registryInfoLookup;

		if (registryInfoLookup == null) {
			loadingErrors.put(
					this.registry.key(),
					new IllegalStateException("Geogenesis: Dimensions did not capture the registry lookup before loading the dimension registry")
			);

			callback.setReturnValue(false);
			return;
		}

		WritableRegistry<LevelStem> stemRegistry = this.geogenDimensions$castStemRegistry();

		DimensionRegistryLoadContextImpl context = new DimensionRegistryLoadContextImpl(registryInfoLookup, stemRegistry);

		try {
			DimensionRegistryEvents.MODIFY.invoker().modifyDimensions(context);
		} catch (Exception exception) {
			loadingErrors.put(this.registry.key(), new IllegalStateException("An error occurred while registering runtime dimensions", exception));
			callback.setReturnValue(false);
		} finally {
			context.close();
		}
	}

	@Unique
	@SuppressWarnings("unchecked")
	private WritableRegistry<LevelStem> geogenDimensions$castStemRegistry() {
		return (WritableRegistry<LevelStem>) this.registry;
	}
}