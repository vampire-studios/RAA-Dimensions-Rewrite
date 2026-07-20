package net.vampirestudios.geogenesis_dimensions.material;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/**
 * The full list of materials generated for the pending/active world, in registration
 * order (all of one dimension's stones, then its woods, then its leaves, then the next
 * dimension's, ...). Populated server-side by {@link MaterialAllocator#allocate} during
 * {@code generateForWorldSeed}, and client-side by the RRE loader's
 * {@code collectValues} when joining a remote server.
 */
public final class MaterialRoster {
	private static final List<MaterialDefinition> DEFINITIONS = new ArrayList<>();

	private MaterialRoster() {}

	public static synchronized void add(MaterialDefinition definition) {
		DEFINITIONS.add(definition);
	}

	public static synchronized List<MaterialDefinition> all() {
		return Collections.unmodifiableList(new ArrayList<>(DEFINITIONS));
	}

	public static synchronized void clear() {
		DEFINITIONS.clear();
	}

	public static synchronized boolean isEmpty() {
		return DEFINITIONS.isEmpty();
	}
}
