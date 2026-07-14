package net.vampirestudios.geogenesis_dimensions.api;

import net.minecraft.resources.Identifier;

public record DimensionRegistrationSource(Identifier owner, Type type) {
    public enum Type {
        VANILLA,
        DATA_PACK,
        MOD,
        GENERATED
    }
}