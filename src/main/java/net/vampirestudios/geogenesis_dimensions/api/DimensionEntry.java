package net.vampirestudios.geogenesis_dimensions.api;

import net.minecraft.core.RegistrationInfo;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.dimension.LevelStem;

public record DimensionEntry(ResourceKey<Level> dimension, ResourceKey<LevelStem> stemKey, LevelStem stem, RegistrationInfo registrationInfo) { }