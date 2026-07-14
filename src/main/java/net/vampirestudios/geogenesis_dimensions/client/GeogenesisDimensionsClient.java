package net.vampirestudios.geogenesis_dimensions.client;

import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.vampirestudios.geogenesis_dimensions.GeogenesisDimensions;

public class GeogenesisDimensionsClient implements ClientModInitializer {
	private static int loadedAssetPackVersion;
	private static boolean reloading;

	@Override
	public void onInitializeClient() {
		MaterialColorProviders.init();
		ClientTickEvents.END_CLIENT_TICK.register(client -> {
			int version = GeogenesisDimensions.assetPackVersion();
			if (version == 0 || version == loadedAssetPackVersion || reloading || client.level == null) {
				return;
			}

			loadedAssetPackVersion = version;
			reloading = true;
			client.execute(() -> {
				client.reloadResourcePacks();
				reloading = false;
			});
		});
	}
}
