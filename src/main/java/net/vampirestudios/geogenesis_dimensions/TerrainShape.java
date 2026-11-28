package net.vampirestudios.geogenesis_dimensions;

/**
 * Defines the fundamental spatial topology of a generated dimension.
 *
 * <p>A terrain shape determines where solid terrain, open air, and void can
 * exist at the largest scale. It does not define climate, biome identity,
 * surface materials, terrain relief, or individual formations.</p>
 *
 * <p>Each shape should represent a meaningfully different base density layout.
 * Additional variation is provided by {@link TerrainTrait terrain traits}.</p>
 */
public enum TerrainShape {

	/**
	 * Conventional terrain with open sky above a primary surface and
	 * underground terrain beneath it.
	 */
	SURFACE,

	/**
	 * Terrain attached primarily to the top of the dimension, with the
	 * playable surface facing downward into open space.
	 */
	CEILING,

	/**
	 * A floor and ceiling separated by a large open middle region.
	 *
	 * <p>Unlike {@link #CAVERNOUS}, the central space is the dominant playable
	 * region rather than a network of carved caves.</p>
	 */
	DUAL_SURFACE,

	/**
	 * A mostly solid dimension carved into interconnected caves, chambers,
	 * tunnels, and underground regions.
	 */
	CAVERNOUS,

	/**
	 * Coherent, disconnected landmasses suspended in open space.
	 *
	 * <p>Floating islands generally have recognizable upper surfaces,
	 * undersides, and concentrated altitude ranges.</p>
	 */
	FLOATING_ISLANDS,

	/**
	 * Shattered pieces of terrain distributed irregularly throughout the
	 * dimension, without a consistent floor, ceiling, or altitude range.
	 */
	FRAGMENTED,

	/**
	 * Multiple horizontal terrain bands separated by open space.
	 *
	 * <p>The layers occupy the same world volume and may connect through
	 * columns, slopes, caves, waterfalls, or other formations.</p>
	 */
	LAYERED,

	/**
	 * Multiple largely self-contained world layers separated by significant
	 * stretches of void, open air, or solid terrain.
	 *
	 * <p>Each layer may have its own surface, underground region, fluid level,
	 * terrain traits, and biome distribution.</p>
	 */
	ISOLATED_LAYERS,

	/**
	 * A habitable region generated along the inside of a surrounding terrain
	 * shell.
	 *
	 * <p>The shell may be spherical, cylindrical, irregular, or another
	 * enclosed geometry. Playable surfaces face inward.</p>
	 */
	INTERIOR,

	/**
	 * Large enclosed pockets or chambers embedded inside otherwise solid
	 * terrain.
	 *
	 * <p>Pockets may be isolated, loosely connected, or joined through narrow
	 * passages.</p>
	 */
	POCKETED,

	/**
	 * A mostly solid dimension traversed by enormous branching tubes.
	 *
	 * <p>Unlike ordinary cavern terrain, open regions remain predominantly
	 * elongated, rounded, and tunnel-like.</p>
	 */
	TUBULAR,

	/**
	 * Terrain concentrated into large vertical columns separated by open
	 * space.
	 *
	 * <p>Columns may extend through much of the dimension's vertical range
	 * and may contain internal caves or biome bands.</p>
	 */
	COLUMNAR,

	/**
	 * Terrain divided into large repeating or irregular cells separated by
	 * walls, membranes, solid barriers, or void gaps.
	 *
	 * <p>This can produce honeycomb worlds, geode-like chambers, artificial
	 * grids, or organic cellular dimensions.</p>
	 */
	CELLULAR,

	/**
	 * Primarily empty space with little or no naturally generated terrain.
	 *
	 * <p>Any terrain is limited to sparse islands, formations, structures,
	 * or other explicitly generated content.</p>
	 */
	VOID,

	/**
	 * A conventional surface pierced by huge round shafts that drop into a
	 * vast flooded cavern layer far below.
	 */
	SINKHOLE,

	/**
	 * Small round worlds scattered through open space, each with its own
	 * curved surface and underside.
	 */
	PLANETOIDS,

	/**
	 * A walkable sea of solid cloud at mid height, with peaks breaking
	 * through it and a dim lowland far below.
	 */
	CLOUD_SEA,

	/**
	 * A dried-out ocean floor: deep basins, trenches and old shorelines with
	 * only salty pools left at the very bottom.
	 */
	DRAINED_OCEAN,

	/**
	 * Land buried under thick ice sheets split by deep crevasses, with
	 * meltwater valleys below the ice line.
	 */
	GLACIAL,

	/**
	 * Terrain dominated by colossal stalks or trunks whose canopies form a
	 * second, walkable surface high above the ground.
	 */
	MEGAFLORA,

	/**
	 * A world drowned almost to the top: the sea covers everything but the
	 * highest peaks.
	 */
	SUBMERGED,

	/**
	 * An airless, waterless cratered surface with low gravity.
	 */
	LUNAR,

	/**
	 * The Overworld's own landscape, rebuilt in this dimension's materials
	 * and biomes.
	 */
	MIRROR,

	/**
	 * A built world: an endless grid of rooms, halls and stairwells stacked
	 * floor upon floor, lit by panels in the ceilings.
	 */
	MEGASTRUCTURE,

	/**
	 * Concentric rings of land around a central disc, separated by void and
	 * walled at their edges, joined by long straight spokes.
	 */
	RINGWORLD
}