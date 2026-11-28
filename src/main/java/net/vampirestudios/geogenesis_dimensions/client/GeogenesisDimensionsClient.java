package net.vampirestudios.geogenesis_dimensions.client;

import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.vampirestudios.geogenesis_dimensions.GeogenesisDimensions;
import net.vampirestudios.geogenesis_dimensions.network.GeneratedAssetSync;
import net.vampirestudios.geogenesis_dimensions.network.GeneratedAssetsPayload;

public class GeogenesisDimensionsClient implements ClientModInitializer {
	private static int loadedAssetPackVersion;
	private static volatile boolean reloading;

	@Override
	public void onInitializeClient() {
		MaterialColorProviders.init();

		ClientPlayNetworking.registerGlobalReceiver(GeneratedAssetsPayload.TYPE, (payload, context) -> {
			// With a server in this process (singleplayer, LAN host) the generated pack is
			// already shared directly; only remote clients mount the copy that was sent.
			if (context.client().hasSingleplayerServer()) return;
			GeneratedAssetSync.install(payload);
		});

		ClientTickEvents.END_CLIENT_TICK.register(client -> {
			int version = GeogenesisDimensions.assetPackVersion();
			if (version == 0 || version == loadedAssetPackVersion || reloading || client.level == null) {
				return;
			}

			loadedAssetPackVersion = version;
			reloading = true;
			// reloadResourcePacks() is asynchronous: keep the flag set until it finishes, so a
			// version bump that lands mid-reload triggers one more reload afterwards.
			client.reloadResourcePacks().whenComplete((ignored, error) -> reloading = false);
		});
	}
}
