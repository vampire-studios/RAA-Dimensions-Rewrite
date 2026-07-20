package net.vampirestudios.geogenesis_dimensions;

/**
 * Describes a large-scale characteristic applied to a dimension's terrain.
 *
 * <p>Terrain traits modify or characterize a {@link TerrainShape} without
 * replacing its fundamental topology. A dimension may have multiple compatible
 * traits, although some categories normally select only one primary value.</p>
 */
public enum TerrainTrait {

	// ---------------------------------------------------------------------
	// Relief
	// ---------------------------------------------------------------------

	/**
	 * Very little elevation variation across large areas.
	 */
	FLAT(Category.RELIEF),

	/**
	 * Smooth, gradual elevation changes with broad low hills.
	 */
	ROLLING(Category.RELIEF),

	/**
	 * Frequent moderate hills without dominant mountain ranges.
	 */
	HILLY(Category.RELIEF),

	/**
	 * Broad elevated regions with valleys and lower surrounding terrain.
	 */
	HIGHLAND(Category.RELIEF),

	/**
	 * Strong vertical relief dominated by tall peaks and deep valleys.
	 */
	MOUNTAINOUS(Category.RELIEF),

	// ---------------------------------------------------------------------
	// Major formations
	// ---------------------------------------------------------------------

	/**
	 * Broad elevated surfaces separated by steep slopes or escarpments.
	 */
	PLATEAUED(Category.FORMATION),

	/**
	 * Terrain arranged into repeated natural steps or elevation shelves.
	 */
	TERRACED(Category.FORMATION),

	/**
	 * Large depressed regions surrounded by higher terrain.
	 */
	BASINED(Category.FORMATION),

	/**
	 * Long, narrow, deeply cut valleys and ravines.
	 */
	CANYONED(Category.FORMATION),

	/**
	 * Large fractures, cracks, and chasms dividing the terrain.
	 */
	RIFTED(Category.FORMATION),

	/**
	 * Tall, narrow terrain formations rising from or hanging beneath the
	 * surrounding terrain.
	 */
	SPIRED(Category.FORMATION),

	/**
	 * Circular or elliptical depressions with impact-like rims.
	 */
	CRATERED(Category.FORMATION),

	/**
	 * Large wind-shaped ridges, dunes, and troughs.
	 */
	DUNED(Category.FORMATION),

	/**
	 * Clearly visible horizontal, tilted, folded, or broken geological layers.
	 */
	STRATIFIED(Category.FORMATION),

	/**
	 * Frequent steep cliffs and abrupt elevation boundaries.
	 */
	CLIFFED(Category.FORMATION),

	/**
	 * Large sections of terrain extending horizontally over open space.
	 */
	OVERHANGING(Category.FORMATION),

	/**
	 * Terrain containing large holes, arches, windows, and perforated masses.
	 */
	PERFORATED(Category.FORMATION),

	/**
	 * Sinkholes, stone towers, natural bridges, and terrain heavily shaped by
	 * underground erosion.
	 */
	KARSTIC(Category.FORMATION),

	// ---------------------------------------------------------------------
	// Land and fluid distribution
	// ---------------------------------------------------------------------

	/**
	 * Terrain concentrated into a small number of large continuous landmasses.
	 */
	CONTINENTAL(Category.DISTRIBUTION),

	/**
	 * Terrain divided into many small or medium landmasses.
	 */
	ARCHIPELAGIC(Category.DISTRIBUTION),

	/**
	 * Most terrain lies beneath the dimension's primary fluid level.
	 */
	OCEANIC(Category.DISTRIBUTION),

	/**
	 * Large expanses contain little terrain, with formations distributed far
	 * apart.
	 */
	SPARSE(Category.DISTRIBUTION),

	/**
	 * Terrain occupies most available space within the shape's permitted
	 * generation region.
	 */
	DENSE(Category.DISTRIBUTION),

	// ---------------------------------------------------------------------
	// Connectivity
	// ---------------------------------------------------------------------

	/**
	 * Landmasses or terrain regions are frequently connected by natural
	 * bridges, narrow ridges, or suspended paths.
	 */
	BRIDGED(Category.CONNECTIVITY),

	/**
	 * Terrain contains complex branching passages and difficult-to-navigate
	 * interconnected regions.
	 */
	LABYRINTHINE(Category.CONNECTIVITY),

	/**
	 * Major terrain regions are deliberately separated, with relatively few
	 * natural connections.
	 */
	ISOLATED(Category.CONNECTIVITY),

	// ---------------------------------------------------------------------
	// Terrain character
	// ---------------------------------------------------------------------

	/**
	 * Terrain surfaces and transitions are broad and rounded.
	 */
	SMOOTH(Category.CHARACTER),

	/**
	 * Terrain has sharp peaks, abrupt edges, and irregular silhouettes.
	 */
	JAGGED(Category.CHARACTER),

	/**
	 * Terrain appears heavily weathered, cut away, and naturally worn down.
	 */
	ERODED(Category.CHARACTER),

	/**
	 * Terrain is distorted through unusual bends, asymmetry, stretching, or
	 * other unnatural transformations.
	 */
	WARPED(Category.CHARACTER);

	private final Category category;

	TerrainTrait(Category category) {
		this.category = category;
	}

	/**
	 * Returns the broad role this trait plays in terrain generation.
	 */
	public Category category() {
		return category;
	}

	/**
	 * Categories used to organize terrain traits and control how they may be
	 * selected or combined.
	 */
	public enum Category {

		/**
		 * The general amount and scale of elevation variation.
		 *
		 * <p>A dimension would normally select one primary relief trait.</p>
		 */
		RELIEF,

		/**
		 * Recognizable large-scale geometric formations layered onto the base
		 * terrain shape.
		 */
		FORMATION,

		/**
		 * The distribution of terrain relative to open space and fluid.
		 */
		DISTRIBUTION,

		/**
		 * How separate terrain regions connect to one another.
		 */
		CONNECTIVITY,

		/**
		 * The overall smoothness, roughness, erosion, or distortion of the
		 * terrain.
		 */
		CHARACTER
	}
}