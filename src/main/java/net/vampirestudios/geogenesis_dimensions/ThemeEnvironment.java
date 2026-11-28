package net.vampirestudios.geogenesis_dimensions;

import java.util.List;

/** Coarse environmental character of a {@link BiomeTheme}, derived from its biome mix. */
record ThemeEnvironment(
		boolean infernal,
		boolean voidLike,
		boolean abyssal,
		boolean aquatic,
		boolean frozen,
		boolean hot,
		boolean luminous
) {
	static ThemeEnvironment from(BiomeTheme theme) {
		List<BiomeKind> biomes = theme.allBiomes();
		int total = Math.max(1, biomes.size());
		int volcanic = 0;
		int aquatic = 0;
		int frozen = 0;
		int hot = 0;
		boolean voidLike = false;
		boolean abyssal = false;
		boolean luminous = false;

		for (BiomeKind kind : biomes) {
			if (kind.category() == BiomeKind.Category.VOLCANIC) volcanic++;
			if (kind.aquatic()) aquatic++;
			if (kind.temperature() == BiomeKind.Temperature.FROZEN
					|| kind.temperature() == BiomeKind.Temperature.COLD) frozen++;
			if (kind.temperature() == BiomeKind.Temperature.HOT
					|| kind.temperature() == BiomeKind.Temperature.SEARING) hot++;
			voidLike |= kind == BiomeKind.VOID_WASTES
					|| kind == BiomeKind.OBSIDIAN_FIELDS
					|| kind == BiomeKind.CHORUS_WASTES;
			abyssal |= kind == BiomeKind.ABYSSAL_SEA || kind == BiomeKind.BRINE_SEA;
			luminous |= kind == BiomeKind.LUMINOUS_FOREST
					|| kind == BiomeKind.CRYSTAL_GARDEN
					|| kind == BiomeKind.CRYSTAL_CAVES
					|| kind == BiomeKind.GEODE_GARDEN;
		}

		return new ThemeEnvironment(
				volcanic * 2 >= total || biomes.contains(BiomeKind.EMBER_WASTES),
				voidLike,
				abyssal,
				aquatic * 2 >= total,
				frozen * 2 >= total,
				hot * 2 >= total,
				luminous
		);
	}
}
