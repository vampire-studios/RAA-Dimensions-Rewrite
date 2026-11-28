package net.vampirestudios.geogenesis_dimensions.material;

import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Runtime color table for the shared parametric material blocks.
 * <p>
 * This mirrors the Geogenesis: Materials approach more closely than baked per-index
 * textures: models stay neutral and tinted block rendering resolves color from the
 * live {@code mat} index.
 * <p>
 * Written from the registry load / network configuration threads and read from the
 * render thread (block and item tinting), so the tables are concurrent maps.
 */
public final class MaterialColorTable {
	private static final int DEFAULT_COLOR = 0xFFFFFF;
	private static final Entry FALLBACK = new Entry(DEFAULT_COLOR, DEFAULT_COLOR, DEFAULT_COLOR);
	private static final Map<Integer, Integer> STONE_COLORS = new ConcurrentHashMap<>();
	private static final Map<Integer, Entry> WOOD_COLORS = new ConcurrentHashMap<>();
	private static final Map<Integer, Integer> LEAVES_COLORS = new ConcurrentHashMap<>();

	private MaterialColorTable() {}

	public record Entry(int primaryColor, int barkColor, int leavesColor) {}

	public static void clear() {
		STONE_COLORS.clear();
		WOOD_COLORS.clear();
		LEAVES_COLORS.clear();
	}

	public static void putStone(int index, int color) {
		STONE_COLORS.put(index, color);
	}

	public static void putWood(int index, int woodColor, int barkColor) {
		WOOD_COLORS.put(index, new Entry(woodColor, barkColor, woodColor));
	}

	public static void putWoodLeaves(int index, int leavesColor) {
		WOOD_COLORS.compute(index, (key, entry) -> {
			Entry base = entry == null ? FALLBACK : entry;
			return new Entry(base.primaryColor(), base.barkColor(), leavesColor);
		});
	}

	public static void putLeaves(int index, int color) {
		LEAVES_COLORS.put(index, color);
	}

	public static int stoneColor(int index) {
		return STONE_COLORS.getOrDefault(index, DEFAULT_COLOR);
	}

	public static int woodColor(int index) {
		return WOOD_COLORS.getOrDefault(index, FALLBACK).primaryColor();
	}

	public static int barkColor(int index) {
		return WOOD_COLORS.getOrDefault(index, FALLBACK).barkColor();
	}

	public static int woodLeavesColor(int index) {
		return WOOD_COLORS.getOrDefault(index, FALLBACK).leavesColor();
	}

	public static int leavesColor(int index) {
		return LEAVES_COLORS.getOrDefault(index, DEFAULT_COLOR);
	}
}
