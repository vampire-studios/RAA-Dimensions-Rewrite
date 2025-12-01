package net.vampirestudios.raa_dimensions;

import net.devtech.arrp.api.RRPCallback;
import net.devtech.arrp.api.RuntimeResourcePack;
import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.minecraft.server.MinecraftServer;

import java.security.SecureRandom;

public class RAADimensions implements ModInitializer {
	public static MinecraftServer SERVER;
	@Override
	public void onInitialize() {
		ServerLifecycleEvents.SERVER_STARTING.register(server -> SERVER = server);
		ServerLifecycleEvents.SERVER_STOPPED.register(server -> SERVER = null);

		long seed = new SecureRandom().nextLong();

		RuntimeResourcePack PACK = RuntimeResourcePack.create("raa_dimensions:" + seed);

		SeededWorldgenBuilder.buildForSeed(PACK, seed);
		PACK.dump();

		RRPCallback.AFTER_VANILLA.register(packs -> packs.add(PACK));
	}
}
