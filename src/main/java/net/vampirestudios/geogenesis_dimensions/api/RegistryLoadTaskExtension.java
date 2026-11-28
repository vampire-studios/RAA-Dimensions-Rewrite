package net.vampirestudios.geogenesis_dimensions.api;

import net.minecraft.core.HolderGetter;

public interface RegistryLoadTaskExtension {
    void geogenDimensions$setRegistryInfoLookup(
            HolderGetter.Provider registryInfoLookup
    );
}