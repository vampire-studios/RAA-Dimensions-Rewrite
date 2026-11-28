package net.vampirestudios.geogenesis_dimensions.mixin;

import net.minecraft.core.component.DataComponentInitializers;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

import java.util.List;

/**
 * Exposes the initializer list so {@code StartupRegistrySnapshot} can put back the entries
 * RRE's cleanup cuts off. The element type is the private {@code InitializerEntry} record,
 * so it is only handled as opaque objects.
 */
@Mixin(DataComponentInitializers.class)
public interface DataComponentInitializersAccessor {
	@Accessor("initializers")
	List<Object> geogenesis_dimensions$getInitializers();
}
