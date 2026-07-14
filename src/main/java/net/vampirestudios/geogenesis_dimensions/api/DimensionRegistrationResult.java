package net.vampirestudios.geogenesis_dimensions.api;

import net.minecraft.core.Holder;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.dimension.LevelStem;

public record DimensionRegistrationResult(
        ResourceKey<Level> dimension,
        Holder.Reference<LevelStem> holder,
        Status status
) {

    public enum Status {
        REGISTERED,
        ALREADY_PRESENT
    }
}