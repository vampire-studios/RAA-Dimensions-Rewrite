package net.vampirestudios.geogenesis_dimensions.api;

import net.minecraft.resources.ResourceKey;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.dimension.LevelStem;

@FunctionalInterface
public interface DimensionRegistrationListener {
    void onDimensionRegistered(ResourceKey<Level> dimension, LevelStem stem, DimensionRegistrationSource source);
}