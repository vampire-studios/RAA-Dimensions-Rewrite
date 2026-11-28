package net.vampirestudios.geogenesis_dimensions.mixin;

import net.minecraft.resources.Identifier;
import net.minecraft.server.packs.PackResources;
import net.minecraft.server.packs.PackType;
import net.vampirestudios.packwright.impl.RuntimeResourcePackImpl;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import java.io.ByteArrayInputStream;
import java.util.Map;
import java.util.concurrent.locks.Lock;
import java.util.function.Supplier;

/**
 * {@code RuntimeResourcePackImpl#listResources} filters entries with a bare
 * {@code path.startsWith(prefix)}, with no folder-boundary check. That means a scan for
 * the "dimension" registry folder also matches anything under "dimension_type/" (since
 * "dimension_type" textually starts with "dimension"), handing the game's registry loader
 * a dimension_type file mislabeled as a "dimension" entry - which then fails to decode
 * against the wrong codec. Confirmed by bisection via `gradle runServer`: even a
 * byte-for-byte copy of vanilla's own dimension_type/overworld.json, registered under our
 * namespace, produced the exact same crash. This patches the filter to require an exact
 * match or a "/" boundary, matching how every other {@code PackResources} implementation
 * (including the real datapack folder scanner) behaves.
 */
@Mixin(value = RuntimeResourcePackImpl.class, remap = false)
public abstract class RuntimeResourcePackListResourcesMixin {

	@Shadow
	private Map<Identifier, Supplier<byte[]>> getSys(PackType side) {
		throw new AssertionError();
	}

	@Final
	@Shadow
	private Lock waiting;

	@Shadow
	private void lock() {
		throw new AssertionError();
	}

	@Inject(method = "listResources", at = @At("HEAD"), cancellable = true)
	private void geogenesis_dimensions$fixFolderBoundary(PackType type, String namespace, String prefix,
			PackResources.ResourceOutput consumer, CallbackInfo ci) {
		this.lock();
		try {
			String normalizedPrefix = prefix == null ? "" : prefix;
			while (normalizedPrefix.endsWith("/")) {
				normalizedPrefix = normalizedPrefix.substring(0, normalizedPrefix.length() - 1);
			}
			String folderPrefix = normalizedPrefix.isEmpty() ? "" : normalizedPrefix + "/";

			for (Map.Entry<Identifier, Supplier<byte[]>> entry : this.getSys(type).entrySet()) {
				Identifier identifier = entry.getKey();
				Supplier<byte[]> supplier = entry.getValue();
				if (supplier == null) continue;
				if (!identifier.getNamespace().equals(namespace)) continue;
				String path = identifier.getPath();
				if (normalizedPrefix.isEmpty() || path.equals(normalizedPrefix) || path.startsWith(folderPrefix)) {
					consumer.accept(identifier, () -> new ByteArrayInputStream(supplier.get()));
				}
			}
		} finally {
			this.waiting.unlock();
		}
		ci.cancel();
	}
}
