package net.vampirestudios.geogenesis_dimensions.registry;

import com.nerjal.registry_shenanigans.ExtendableRegistryInitializer;
import com.nerjal.registry_shenanigans.ExtendableRegistrySetupReceiver;
import net.minecraft.core.registries.Registries;

/** Marks the registries this mod extends at world-load time via RRE (see {@link GeogenesisDimensionsLoader}). */
public class GeogenesisDimensionsRegistryInit implements ExtendableRegistryInitializer {
	@Override
	public void extensionSetup(ExtendableRegistrySetupReceiver receiver) {
		receiver.setForExtension(Registries.BLOCK);
		receiver.setForExtension(Registries.ITEM);
	}
}
