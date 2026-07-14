package net.vampirestudios.geogenesis_dimensions.api;

import net.minecraft.resources.RegistryOps;

public interface RegistryLoadTaskExtension {
    void geogenDimensions$setRegistryInfoLookup(
            RegistryOps.RegistryInfoLookup registryInfoLookup
    );
}