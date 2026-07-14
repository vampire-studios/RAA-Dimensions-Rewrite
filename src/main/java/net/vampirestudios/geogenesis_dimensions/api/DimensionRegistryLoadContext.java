package net.vampirestudios.geogenesis_dimensions.api;

import com.google.gson.JsonElement;
import com.mojang.serialization.DataResult;
import net.minecraft.core.Registry;
import net.minecraft.resources.RegistryOps;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.dimension.LevelStem;

import java.util.Optional;
import java.util.Set;
import java.util.function.Supplier;
import java.util.stream.Stream;

/**
 * Context supplied while the world's {@link LevelStem} registry is being loaded.
 *
 * <p>The registry is still mutable while this context is active. It becomes
 * invalid as soon as the event finishes.</p>
 */
public interface DimensionRegistryLoadContext {

    RegistryOps.RegistryInfoLookup registryInfoLookup();

    Registry<LevelStem> stemRegistry();

    Set<ResourceKey<Level>> dimensions();

    Stream<DimensionEntry> stream();

    boolean contains(ResourceKey<Level> dimension);

    Optional<LevelStem> get(ResourceKey<Level> dimension);

    LevelStem getOrThrow(ResourceKey<Level> dimension);

    DimensionRegistrationResult register(
            ResourceKey<Level> dimension,
            LevelStem stem
    );

    DimensionRegistrationResult registerIfAbsent(
            ResourceKey<Level> dimension,
            Supplier<LevelStem> stem
    );

    DataResult<DimensionRegistrationResult> registerJson(
            ResourceKey<Level> dimension,
            JsonElement json
    );
}