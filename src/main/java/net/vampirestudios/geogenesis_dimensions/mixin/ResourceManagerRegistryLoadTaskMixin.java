package net.vampirestudios.geogenesis_dimensions.mixin;

import net.minecraft.resources.RegistryOps;
import net.minecraft.resources.ResourceManagerRegistryLoadTask;
import net.vampirestudios.geogenesis_dimensions.api.RegistryLoadTaskExtension;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import java.util.concurrent.CompletableFuture;
import java.util.concurrent.Executor;

@Mixin(ResourceManagerRegistryLoadTask.class)
public abstract class ResourceManagerRegistryLoadTaskMixin {

    @Inject(method = "load", at = @At("HEAD"))
    private void packform$captureRegistryInfoLookup(
            RegistryOps.RegistryInfoLookup context,
            Executor executor,
            CallbackInfoReturnable<CompletableFuture<?>> callback
    ) {
        RegistryLoadTaskExtension extension = (RegistryLoadTaskExtension) this;
        extension.geogenDimensions$setRegistryInfoLookup(context);
    }
}