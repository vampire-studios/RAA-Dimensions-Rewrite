package net.vampirestudios.geogenesis_dimensions.impl;

import com.google.gson.JsonElement;
import com.mojang.serialization.DataResult;
import com.mojang.serialization.JsonOps;
import net.minecraft.core.Holder;
import net.minecraft.core.HolderGetter;
import net.minecraft.core.RegistrationInfo;
import net.minecraft.core.Registry;
import net.minecraft.core.RegistryAccess;
import net.minecraft.core.WritableRegistry;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.RegistryOps;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.dimension.LevelStem;
import net.vampirestudios.geogenesis_dimensions.api.DimensionEntry;
import net.vampirestudios.geogenesis_dimensions.api.DimensionRegistrationResult;
import net.vampirestudios.geogenesis_dimensions.api.DimensionRegistryLoadContext;

import java.util.LinkedHashSet;
import java.util.List;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;
import java.util.function.Supplier;
import java.util.stream.Stream;

/**
 * Default implementation of {@link DimensionRegistryLoadContext}.
 *
 * <p>The context is only valid while the dimension registry loading event is
 * executing. It must be closed before the level-stem registry is frozen.</p>
 */
public final class DimensionRegistryLoadContextImpl
        implements DimensionRegistryLoadContext {

    private final HolderGetter.Provider registryInfoLookup;
    private final WritableRegistry<LevelStem> stemRegistry;

    private boolean open = true;

    public DimensionRegistryLoadContextImpl(
            HolderGetter.Provider registryInfoLookup,
            WritableRegistry<LevelStem> stemRegistry
    ) {
        this.registryInfoLookup = Objects.requireNonNull(
                registryInfoLookup,
                "registryInfoLookup"
        );

        this.stemRegistry = Objects.requireNonNull(
                stemRegistry,
                "stemRegistry"
        );

        if (!stemRegistry.key().equals(Registries.LEVEL_STEM)) {
            throw new IllegalArgumentException(
                    "Expected the level-stem registry, but received "
                            + stemRegistry.key()
            );
        }
    }

    @Override
    public HolderGetter.Provider registryInfoLookup() {
        this.checkOpen();
        return this.registryInfoLookup;
    }

    @Override
    public Registry<LevelStem> stemRegistry() {
        this.checkOpen();
        return this.stemRegistry;
    }

    @Override
    public Set<ResourceKey<Level>> dimensions() {
        this.checkOpen();

        Set<ResourceKey<Level>> dimensions = new LinkedHashSet<>();

        for (ResourceKey<LevelStem> stemKey
                : this.stemRegistry.registryKeySet()) {
            dimensions.add(toDimensionKey(stemKey));
        }

        return Set.copyOf(dimensions);
    }

    @Override
    public Stream<DimensionEntry> stream() {
        this.checkOpen();

        /*
         * Create a snapshot rather than returning a stream directly backed by
         * the mutable registry. This prevents listeners registered later in
         * the event from modifying a stream while it is being consumed.
         */
        List<DimensionEntry> entries = this.stemRegistry.entrySet()
                .stream()
                .map(entry -> {
                    ResourceKey<LevelStem> stemKey = entry.getKey();

                    RegistrationInfo registrationInfo =
                            this.stemRegistry.registrationInfo(stemKey)
                                    .orElseThrow(() ->
                                            new IllegalStateException(
                                                    "Missing registration info for dimension "
                                                            + stemKey.identifier()
                                            )
                                    );

                    return new DimensionEntry(
                            toDimensionKey(stemKey),
                            stemKey,
                            entry.getValue(),
                            registrationInfo
                    );
                })
                .toList();

        return entries.stream();
    }

    @Override
    public boolean contains(ResourceKey<Level> dimension) {
        this.checkOpen();
        validateDimensionKey(dimension);

        return this.stemRegistry.containsKey(toStemKey(dimension));
    }

    @Override
    public Optional<LevelStem> get(ResourceKey<Level> dimension) {
        this.checkOpen();
        validateDimensionKey(dimension);

        return this.stemRegistry.getOptional(toStemKey(dimension));
    }

    @Override
    public LevelStem getOrThrow(ResourceKey<Level> dimension) {
        this.checkOpen();
        validateDimensionKey(dimension);

        return this.stemRegistry.getOptional(toStemKey(dimension))
                .orElseThrow(() -> new IllegalArgumentException(
                        "No dimension with id '"
                                + dimension.identifier()
                                + "' is registered"
                ));
    }

    @Override
    public DimensionRegistrationResult register(
            ResourceKey<Level> dimension,
            LevelStem stem
    ) {
        this.checkOpen();
        validateDimensionKey(dimension);
        Objects.requireNonNull(stem, "stem");

        ResourceKey<LevelStem> stemKey = toStemKey(dimension);

        if (this.stemRegistry.containsKey(stemKey)) {
            throw new IllegalArgumentException(
                    "A dimension with id '"
                            + dimension.identifier()
                            + "' is already registered"
            );
        }

        Holder.Reference<LevelStem> holder =
                this.stemRegistry.register(
                        stemKey,
                        stem,
                        RegistrationInfo.BUILT_IN
                );

        return new DimensionRegistrationResult(
                dimension,
                holder,
                DimensionRegistrationResult.Status.REGISTERED
        );
    }

    @Override
    public DimensionRegistrationResult registerIfAbsent(
            ResourceKey<Level> dimension,
            Supplier<LevelStem> stem
    ) {
        this.checkOpen();
        validateDimensionKey(dimension);
        Objects.requireNonNull(stem, "stem");

        ResourceKey<LevelStem> stemKey = toStemKey(dimension);

        Optional<Holder.Reference<LevelStem>> existing =
                this.stemRegistry.get(stemKey);

        if (existing.isPresent()) {
            return new DimensionRegistrationResult(
                    dimension,
                    existing.get(),
                    DimensionRegistrationResult.Status.ALREADY_PRESENT
            );
        }

        LevelStem createdStem = Objects.requireNonNull(
                stem.get(),
                "The dimension stem supplier returned null for "
                        + dimension.identifier()
        );

        Holder.Reference<LevelStem> holder =
                this.stemRegistry.register(
                        stemKey,
                        createdStem,
                        RegistrationInfo.BUILT_IN
                );

        return new DimensionRegistrationResult(
                dimension,
                holder,
                DimensionRegistrationResult.Status.REGISTERED
        );
    }

    @Override
    public DataResult<DimensionRegistrationResult> registerJson(
            ResourceKey<Level> dimension,
            JsonElement json
    ) {
        this.checkOpen();

        try {
            validateDimensionKey(dimension);
            Objects.requireNonNull(json, "json");
        } catch (RuntimeException exception) {
            return DataResult.error(() -> errorMessage(
                    "Invalid dimension registration request",
                    dimension,
                    exception
            ));
        }

        RegistryOps<JsonElement> ops = RegistryOps.create(
                JsonOps.INSTANCE,
                this.registryInfoLookup
        );

        return LevelStem.CODEC.parse(ops, json)
                .flatMap(stem -> {
                    try {
                        return DataResult.success(
                                this.register(dimension, stem)
                        );
                    } catch (RuntimeException exception) {
                        return DataResult.error(() -> errorMessage(
                                "Failed to register decoded dimension",
                                dimension,
                                exception
                        ));
                    }
                });
    }

    /**
     * Invalidates this context after all registration callbacks have run.
     */
    public void close() {
        this.open = false;
    }

    public boolean isOpen() {
        return this.open;
    }

    private void checkOpen() {
        if (!this.open) {
            throw new IllegalStateException(
                    "The dimension registry loading context is no longer valid"
            );
        }
    }

    private static void validateDimensionKey(
            ResourceKey<Level> dimension
    ) {
        Objects.requireNonNull(dimension, "dimension");

        if (!dimension.isFor(Registries.DIMENSION)) {
            throw new IllegalArgumentException(
                    "Dimension key belongs to the wrong registry: "
                            + dimension
            );
        }
    }

    private static ResourceKey<LevelStem> toStemKey(
            ResourceKey<Level> dimension
    ) {
        return ResourceKey.create(
                Registries.LEVEL_STEM,
                dimension.identifier()
        );
    }

    private static ResourceKey<Level> toDimensionKey(
            ResourceKey<LevelStem> stem
    ) {
        return ResourceKey.create(
                Registries.DIMENSION,
                stem.identifier()
        );
    }

    private static String errorMessage(
            String message,
            ResourceKey<Level> dimension,
            RuntimeException exception
    ) {
        String dimensionName = dimension == null
                ? "<unknown>"
                : dimension.identifier().toString();

        String exceptionMessage = exception.getMessage();

        return message
                + " '"
                + dimensionName
                + "'"
                + (exceptionMessage == null
                ? ""
                : ": " + exceptionMessage);
    }
}