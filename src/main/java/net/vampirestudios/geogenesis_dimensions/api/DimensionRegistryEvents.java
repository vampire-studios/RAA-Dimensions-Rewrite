package net.vampirestudios.geogenesis_dimensions.api;

import net.fabricmc.fabric.api.event.Event;
import net.fabricmc.fabric.api.event.EventFactory;
import net.minecraft.resources.Identifier;

/**
 * Events related to loading the world's dimension registry.
 */
public final class DimensionRegistryEvents {

    public static final Identifier EARLY = Identifier.fromNamespaceAndPath(
            "geogenesis_dimensions",
            "early"
    );

    public static final Identifier LATE = Identifier.fromNamespaceAndPath(
            "geogenesis_dimensions",
            "late"
    );

    public static final Event<Modify> MODIFY = EventFactory.createWithPhases(
            Modify.class,
            callbacks -> context -> {
                for (Modify callback : callbacks) {
                    callback.modifyDimensions(context);
                }
            },
            EARLY,
            Event.DEFAULT_PHASE,
            LATE
    );


    private DimensionRegistryEvents() {
    }

    @FunctionalInterface
    public interface Modify {

        /**
         * Adds or inspects dimensions before the registry is frozen.
         *
         * @param context the current dimension loading context
         */
        void modifyDimensions(DimensionRegistryLoadContext context);
    }
}