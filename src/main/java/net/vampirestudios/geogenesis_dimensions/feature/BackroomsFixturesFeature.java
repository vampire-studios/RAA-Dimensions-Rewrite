package net.vampirestudios.geogenesis_dimensions.feature;

import com.mojang.serialization.Codec;
import com.mojang.serialization.DataResult;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.Holder;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.Identifier;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.chunk.ChunkGenerator;
import net.minecraft.world.level.levelgen.feature.Feature;
import net.vampirestudios.geogenesis_dimensions.SeedMixer;

import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

import static net.vampirestudios.geogenesis_dimensions.GeogenesisDimensions.modId;
import static net.vampirestudios.geogenesis_dimensions.SeedMixer.mix64;

/**
 * The fittings of the built world (the MEGASTRUCTURE terrain shape): ceiling lights on a grid with
 * some panels missing, and per zone, shallow tiled pools, pipes under the ceiling, painted parking
 * bays, server racks, planters, book stacks and the odd chair or barrel.
 *
 * <p>One instance covers every zone biome of a dimension and every one of those biomes lists the same
 * placed feature, so vanilla runs it once per chunk however many zones meet there. It scans each
 * column of its chunk once, finds ceilings (a solid block over air) and floors (a solid block under
 * air), and fits out each face for the zone whose biome its air side is in. Every choice comes from a
 * hash of block or room coordinates, never from the chunk's random source, so neighbouring chunks
 * agree about rooms and light panels that cross between them.</p>
 *
 * <p>Pool water is only placed where it cannot flow: on a solid floor, with every side held by a block,
 * by other pool water or by a rim block. Anything else at a pool's edge becomes rim instead.</p>
 */
public record BackroomsFixturesFeature(
		List<ZoneEntry> zones,
		int minY,
		int maxY,
		int storey,
		int roomX,
		int roomZ
) implements Feature {

	public static final Identifier TYPE_ID = modId("backrooms_fixtures");

	public static final MapCodec<BackroomsFixturesFeature> CODEC = RecordCodecBuilder.mapCodec(instance -> instance.group(
			ZoneEntry.CODEC.listOf().fieldOf("zones").forGetter(BackroomsFixturesFeature::zones),
			Codec.INT.fieldOf("min_y").forGetter(BackroomsFixturesFeature::minY),
			Codec.INT.fieldOf("max_y").forGetter(BackroomsFixturesFeature::maxY),
			Codec.INT.optionalFieldOf("storey", 8).forGetter(BackroomsFixturesFeature::storey),
			Codec.INT.optionalFieldOf("room_x", 24).forGetter(BackroomsFixturesFeature::roomX),
			Codec.INT.optionalFieldOf("room_z", 32).forGetter(BackroomsFixturesFeature::roomZ)
	).apply(instance, BackroomsFixturesFeature::new));

	private static final long LIGHT_SALT = 0x51A7E6C0FFEE1234L;
	private static final long POOL_SALT = 0x7D3B9F21A4C85E06L;
	private static final long PROP_SALT = 0x2E8C4A61D9F3B705L;

	/** One zone biome of the dimension: which fittings it gets and the block its ceiling panels use. */
	public record ZoneEntry(Identifier biome, Zone zone, Identifier light) {
		public static final Codec<ZoneEntry> CODEC = RecordCodecBuilder.create(instance -> instance.group(
				Identifier.CODEC.fieldOf("biome").forGetter(ZoneEntry::biome),
				Zone.CODEC.fieldOf("zone").forGetter(ZoneEntry::zone),
				Identifier.CODEC.fieldOf("light").forGetter(ZoneEntry::light)
		).apply(instance, ZoneEntry::new));
	}

	/** Registers the feature type. Call once from mod init. */
	public static void register() {
		Registry.register(BuiltInRegistries.FEATURE_TYPE, TYPE_ID, CODEC);
	}

	@Override
	public MapCodec<BackroomsFixturesFeature> codec() {
		return CODEC;
	}

	@Override
	public boolean place(WorldGenLevel level, ChunkGenerator generator, RandomSource random, BlockPos origin) {
		if (zones.isEmpty()) return false;
		int startX = origin.getX() & ~15;
		int startZ = origin.getZ() & ~15;
		// One block past the first floor and the last ceiling, so both are seen as faces
		int lo = Math.max(minY - 1, level.getMinY());
		int hi = Math.min(maxY + 1, level.getMaxY());
		if (hi - lo < 2) return false;

		boolean hasPools = false;
		for (ZoneEntry entry : zones) {
			hasPools |= entry.zone() == Zone.POOLROOMS;
		}

		Fixtures fixtures = new Fixtures();
		BlockState[] column = new BlockState[hi - lo + 1];
		boolean placed = false;
		for (int dx = 0; dx < 16; dx++) {
			for (int dz = 0; dz < 16; dz++) {
				int x = startX + dx;
				int z = startZ + dz;
				// Faces are found on the column as generated, before anything here changes it
				for (int y = lo; y <= hi; y++) {
					column[y - lo] = level.getBlockState(fixtures.pos.set(x, y, z));
				}
				for (int y = lo + 1; y < hi; y++) {
					if (!solid(column[y - lo])) continue;
					if (column[y - lo - 1].isAir()) {
						ZoneEntry below = zoneAt(level, x, y - 1, z);
						if (below != null) {
							placed |= ceiling(level, fixtures, below, x, y, z, solid(column[y - lo + 1]));
						}
					}
					if (column[y - lo + 1].isAir()) {
						ZoneEntry above = zoneAt(level, x, y + 1, z);
						if (above != null) {
							placed |= floor(level, fixtures, above, x, y, z);
						}
					}
				}
				if (hasPools) {
					placed |= pools(level, fixtures, x, z);
				}
			}
		}
		return placed;
	}

	// ---------------------------------------------------------------------
	// Ceilings: light panels, and pipes in the pipe works
	// ---------------------------------------------------------------------

	/**
	 * {@code thick} says whether the slab above this ceiling is more than one block thick. A one-block
	 * slab is also the floor of the storey above, so its lights hang one block down instead of sitting
	 * flush, where they would glow out of the floor upstairs.
	 */
	private boolean ceiling(WorldGenLevel level, Fixtures fixtures, ZoneEntry entry, int x, int y, int z, boolean thick) {
		Zone zone = entry.zone();
		boolean placed = false;
		if (zone.lightAt(x, z)
				&& hash(Math.floorDiv(x, zone.lightSpacingX), y, Math.floorDiv(z, zone.lightSpacingZ), LIGHT_SALT) >= zone.missingLights) {
			setBlock(level, fixtures.pos.set(x, thick ? y : y - 1, z), fixtures.light(entry.light()));
			placed = true;
		}
		if (zone == Zone.PIPE_WORKS && Math.floorMod(z, 8) == 2) {
			// Runs along x just under the ceiling, ending where it meets a wall
			setBlock(level, fixtures.pos.set(x, y - 1, z), fixtures.pipe);
			placed = true;
		} else if (zone == Zone.SERVER_VAULTS && Math.floorMod(x, 8) == 2 && !zone.lightAt(x, z)) {
			// Overhead cable conduit trays running along z under the server-vault ceiling
			setBlock(level, fixtures.pos.set(x, y - 1, z), fixtures.conduit);
			placed = true;
		}
		return placed;
	}

	// ---------------------------------------------------------------------
	// Floors: parking bays, server racks, mall planters, library stacks and props
	// ---------------------------------------------------------------------

	private boolean floor(WorldGenLevel level, Fixtures fixtures, ZoneEntry entry, int x, int y, int z) {
		return switch (entry.zone()) {
			case PARKING -> {
				// Rows of painted bay lines either side of a driving lane, laid as carpet so the
				// ceiling of the storey below keeps its concrete, plus concrete bollards at bay ends.
				int mx = Math.floorMod(x, 4);
				int mz = Math.floorMod(z, 16);
				if (mx == 0 && mz < 6) {
					setBlock(level, fixtures.pos.set(x, y + 1, z), fixtures.bayLine);
					yield true;
				}
				if (Math.floorMod(x, 8) == 0 && mz == 6) {
					setBlock(level, fixtures.pos.set(x, y + 1, z), fixtures.bollard);
					yield true;
				}
				yield false;
			}
			case SERVER_VAULTS -> serverRack(level, fixtures, x, y, z);
			case ATRIUM_MALL -> atriumFixture(level, fixtures, x, y, z);
			case ARCHIVE_STACKS -> archiveStack(level, fixtures, x, y, z);
			case LIMINAL_HOTEL -> hotelFixture(level, fixtures, x, y, z);
			case HALLS, LIGHTS_OUT, PIPE_WORKS -> prop(level, fixtures, entry.zone(), x, y, z);
			case POOLROOMS -> false;
		};
	}

	/** Ornate hotel hallway runners, corner planters/lamps, lounge armchairs, and luggage trunks. */
	private boolean hotelFixture(WorldGenLevel level, Fixtures fixtures, int x, int y, int z) {
		int lx = Math.floorMod(x, roomX);
		int lz = Math.floorMod(z, roomZ);
		int midX = roomX / 2;
		int midZ = roomZ / 2;

		// Gold carpet trim strips running down the centre corridors of each hotel floor.
		if ((lx == midX && lz > 2 && lz < roomZ - 2) || (lz == midZ && lx > 2 && lx < roomX - 2)) {
			setBlock(level, fixtures.pos.set(x, y + 1, z), fixtures.bayLine);
			return true;
		}

		// Corner mahogany pedestals with warm lanterns or potted plants.
		boolean corner = (lx == 3 || lx == roomX - 4) && (lz == 3 || lz == roomZ - 4);
		if (corner) {
			if (!level.getBlockState(fixtures.probe.set(x, y + 2, z)).isAir()) return false;
			setBlock(level, fixtures.pos.set(x, y + 1, z), fixtures.hotelPedestal);
			setBlock(level, fixtures.pos.set(x, y + 2, z),
					hash(x, y, z, LIGHT_SALT) < 0.55 ? fixtures.lantern : fixtures.flowerPot);
			return true;
		}

		// Occasional dark-oak lounge armchairs or luggage barrels flanking the main corridor.
		boolean seating = (lx == midX - 4 || lx == midX + 4) && (lz == 6 || lz == roomZ - 7);
		if (!seating) return false;
		int roomI = Math.floorDiv(x, roomX);
		int roomJ = Math.floorDiv(z, roomZ);
		double roll = hash(roomI, Math.floorDiv(y, storey), roomJ, PROP_SALT);
		if (roll >= 0.70) return false;
		if (hash(x, y, z, POOL_SALT) < 0.72) {
			Direction facing = lx < midX ? Direction.EAST : Direction.WEST;
			setBlock(level, fixtures.pos.set(x, y + 1, z),
					fixtures.hotelChair.trySetValue(BlockStateProperties.HORIZONTAL_FACING, facing));
		} else {
			setBlock(level, fixtures.pos.set(x, y + 1, z), Blocks.BARREL.defaultBlockState());
		}
		return true;
	}

	/** Rows of glowing dark server-rack monoliths aligned to the room lattice with clear aisles. */
	private boolean serverRack(WorldGenLevel level, Fixtures fixtures, int x, int y, int z) {
		int lx = Math.floorMod(x, roomX);
		int lz = Math.floorMod(z, roomZ);
		if (lx < 3 || lx > roomX - 4 || lz < 4 || lz > roomZ - 5) return false;
		if (lz == roomZ / 2 || lz == roomZ / 2 - 1) return false;
		if (Math.floorMod(lx, 5) != 3) return false;

		int roomI = Math.floorDiv(x, roomX);
		int roomJ = Math.floorDiv(z, roomZ);
		int storeyIdx = Math.floorDiv(y, storey);
		if (hash(roomI, storeyIdx, roomJ, PROP_SALT) >= 0.72) return false;

		// Ensure vertical headroom before placing a 3-block tall rack column.
		for (int dy = 1; dy <= 4; dy++) {
			if (!level.getBlockState(fixtures.probe.set(x, y + dy, z)).isAir()) return false;
		}
		double ledRoll = hash(x, y, z, LIGHT_SALT);
		setBlock(level, fixtures.pos.set(x, y + 1, z), fixtures.serverBase);
		setBlock(level, fixtures.pos.set(x, y + 2, z), ledRoll < 0.22 ? fixtures.serverLed : fixtures.serverBase);
		setBlock(level, fixtures.pos.set(x, y + 3, z), fixtures.serverBase);
		setBlock(level, fixtures.pos.set(x, y + 4, z), fixtures.ironBars);
		return true;
	}

	/** Indoor dead-mall quartz planters with azaleas and oak concourse benches. */
	private boolean atriumFixture(WorldGenLevel level, Fixtures fixtures, int x, int y, int z) {
		int lx = Math.floorMod(x, roomX);
		int lz = Math.floorMod(z, roomZ);
		boolean planterSpot = (lx == 6 || lx == roomX - 7) && (lz == 8 || lz == roomZ - 9);
		boolean benchSpot = (lx == roomX / 2 - 1 || lx == roomX / 2) && (lz == 8 || lz == roomZ - 9);
		if (!planterSpot && !benchSpot) return false;

		int roomI = Math.floorDiv(x, roomX);
		int roomJ = Math.floorDiv(z, roomZ);
		int storeyIdx = Math.floorDiv(y, storey);
		double roll = hash(roomI, storeyIdx, roomJ, PROP_SALT);
		if (roll >= 0.80) return false;

		if (planterSpot) {
			if (!level.getBlockState(fixtures.probe.set(x, y + 2, z)).isAir()) return false;
			setBlock(level, fixtures.pos.set(x, y + 1, z), fixtures.moss);
			setBlock(level, fixtures.pos.set(x, y + 2, z),
					hash(x, y, z, POOL_SALT) < 0.45 ? fixtures.floweringAzalea : fixtures.azalea);
			return true;
		}
		Direction facing = lz < roomZ / 2 ? Direction.SOUTH : Direction.NORTH;
		setBlock(level, fixtures.pos.set(x, y + 1, z),
				fixtures.bench.trySetValue(BlockStateProperties.HORIZONTAL_FACING, facing));
		return true;
	}

	/** Tall three-block bookshelf stacks and aisle-end lecterns in the Archive Stacks zone. */
	private boolean archiveStack(WorldGenLevel level, Fixtures fixtures, int x, int y, int z) {
		int lx = Math.floorMod(x, roomX);
		int lz = Math.floorMod(z, roomZ);
		int roomI = Math.floorDiv(x, roomX);
		int roomJ = Math.floorDiv(z, roomZ);
		int storeyIdx = Math.floorDiv(y, storey);
		if (hash(roomI, storeyIdx, roomJ, PROP_SALT) >= 0.78) return false;

		// Occasional reading lecterns along the main cross-aisle.
		if ((lx == 4 || lx == roomX - 5) && (lz == roomZ / 2 - 1 || lz == roomZ / 2)) {
			if (hash(x, y, z, LIGHT_SALT) < 0.35) {
				Direction facing = lx < roomX / 2 ? Direction.EAST : Direction.WEST;
				setBlock(level, fixtures.pos.set(x, y + 1, z),
						fixtures.lectern.trySetValue(BlockStateProperties.HORIZONTAL_FACING, facing));
				return true;
			}
			return false;
		}

		if (lx < 3 || lx > roomX - 4 || lz < 4 || lz > roomZ - 5) return false;
		if (lz == roomZ / 2 || lz == roomZ / 2 - 1) return false;
		if (Math.floorMod(lx, 5) != 2) return false;

		for (int dy = 1; dy <= 3; dy++) {
			if (!level.getBlockState(fixtures.probe.set(x, y + dy, z)).isAir()) return false;
		}
		setBlock(level, fixtures.pos.set(x, y + 1, z), fixtures.bookshelf);
		setBlock(level, fixtures.pos.set(x, y + 2, z), fixtures.bookshelf);
		setBlock(level, fixtures.pos.set(x, y + 3, z), fixtures.bookshelf);
		return true;
	}

	/** At most two props per room and storey, at fixed spots clear of walls, doorways and pillars. */
	private boolean prop(WorldGenLevel level, Fixtures fixtures, Zone zone, int x, int y, int z) {
		int lx = Math.floorMod(x, roomX);
		int lz = Math.floorMod(z, roomZ);
		int spot;
		if (lx == 4 && lz == 5) {
			spot = 0;
		} else if (lx == roomX - 5 && lz == roomZ - 6) {
			spot = 1;
		} else {
			return false;
		}
		int roomI = Math.floorDiv(x, roomX);
		int roomJ = Math.floorDiv(z, roomZ);
		double roll = hash(roomI, Math.floorDiv(y, storey) * 2 + spot, roomJ, PROP_SALT);
		if (roll >= zone.propChance) return false;

		// The rest of the roll (rescaled to 0..1) picks the prop and its facing
		double pick = roll / zone.propChance;
		BlockState prop;
		if (zone == Zone.PIPE_WORKS) {
			if (pick < 0.55) {
				prop = Blocks.BARREL.defaultBlockState();
			} else if (pick < 0.80) {
				prop = Blocks.CAULDRON.defaultBlockState();
			} else {
				prop = fixtures.riserPipe;
			}
		} else if (pick < 0.45) {
			Direction facing = Direction.from2DDataValue((int) (pick * 400) & 3);
			prop = Blocks.SPRUCE_STAIRS.defaultBlockState().trySetValue(BlockStateProperties.HORIZONTAL_FACING, facing);
		} else if (pick < 0.78) {
			// Small liminal office desk: plank block with an empty flower pot if air above
			setBlock(level, fixtures.pos.set(x, y + 1, z), fixtures.desk);
			if (level.getBlockState(fixtures.probe.set(x, y + 2, z)).isAir()) {
				setBlock(level, fixtures.pos.set(x, y + 2, z), fixtures.flowerPot);
			}
			return true;
		} else {
			prop = Blocks.CAULDRON.defaultBlockState();
		}
		setBlock(level, fixtures.pos.set(x, y + 1, z), prop);
		return true;
	}

	// ---------------------------------------------------------------------
	// Poolrooms: shallow tiled basins on the storey floors
	// ---------------------------------------------------------------------

	/**
	 * Most rooms hold a basin: water one block deep on the floor, inside a rim two blocks in from the
	 * room's lattice walls. Basins follow the storey lattice, so ramps and atria just leave holes,
	 * which the rim closes off.
	 */
	private boolean pools(WorldGenLevel level, Fixtures fixtures, int x, int z) {
		int lx = Math.floorMod(x, roomX);
		int lz = Math.floorMod(z, roomZ);
		if (lx < 2 || lx > roomX - 2 || lz < 2 || lz > roomZ - 2) return false;
		boolean border = lx == 2 || lx == roomX - 2 || lz == 2 || lz == roomZ - 2;
		int roomI = Math.floorDiv(x, roomX);
		int roomJ = Math.floorDiv(z, roomZ);

		boolean placed = false;
		for (int floorY = minY; floorY + 1 < maxY; floorY += storey) {
			if (hash(roomI, Math.floorDiv(floorY, storey), roomJ, POOL_SALT) >= 0.7) continue;
			// Slabs are one to three blocks thick depending on the dimension; the water sits on top
			int top = floorY;
			while (top < floorY + 2 && solid(level.getBlockState(fixtures.pos.set(x, top + 1, z)))) {
				top++;
			}
			int waterY = top + 1;
			if (!level.getBlockState(fixtures.pos.set(x, waterY, z)).isAir()) continue;
			if (!inPoolZone(level, x, waterY, z)) continue;
			if (!solid(level.getBlockState(fixtures.pos.set(x, top, z)))) continue;

			boolean water = !border
					&& held(level, fixtures, x + 1, waterY, z)
					&& held(level, fixtures, x - 1, waterY, z)
					&& held(level, fixtures, x, waterY, z + 1)
					&& held(level, fixtures, x, waterY, z - 1);
			setBlock(level, fixtures.pos.set(x, waterY, z), water ? fixtures.water : fixtures.rim);
			placed = true;
		}
		return placed;
	}

	/**
	 * Whether pool water at a neighbouring spot would stay put: the neighbour is already a block (rim
	 * and water included), or it is open floor of a pool zone, which this feature turns into rim or
	 * water in whichever chunk owns it.
	 */
	private boolean held(WorldGenLevel level, Fixtures fixtures, int x, int y, int z) {
		if (!level.getBlockState(fixtures.probe.set(x, y, z)).isAir()) return true;
		return inPoolZone(level, x, y, z) && solid(level.getBlockState(fixtures.probe.set(x, y - 1, z)));
	}

	// ---------------------------------------------------------------------
	// Helpers
	// ---------------------------------------------------------------------

	/** The zone whose biome holds this position, or null outside every zone of this feature. */
	private ZoneEntry zoneAt(WorldGenLevel level, int x, int y, int z) {
		Holder<Biome> biome = level.getBiome(x, y, z);
		for (ZoneEntry entry : zones) {
			if (biome.is(entry.biome())) return entry;
		}
		return null;
	}

	private boolean inPoolZone(WorldGenLevel level, int x, int y, int z) {
		ZoneEntry entry = zoneAt(level, x, y, z);
		return entry != null && entry.zone() == Zone.POOLROOMS;
	}

	private static boolean solid(BlockState state) {
		return !state.isAir() && state.getFluidState().isEmpty();
	}

	/** Uniform 0..1 from three coordinates and a salt. */
	private static double hash(int a, int b, int c, long salt) {
		long h = mix64(salt ^ (a * SeedMixer.GOLDEN_GAMMA));
		h = mix64(h ^ (b * 0xC2B2AE3D27D4EB4FL));
		h = mix64(h ^ (c * 0x165667B19E3779F9L));
		return (h >>> 11) * 0x1.0p-53;
	}

	/** Block states and scratch positions for one placement. */
	private static final class Fixtures {
		final BlockPos.MutableBlockPos pos = new BlockPos.MutableBlockPos();
		final BlockPos.MutableBlockPos probe = new BlockPos.MutableBlockPos();
		final BlockState water = Blocks.WATER.defaultBlockState();
		final BlockState rim = vanilla("smooth_quartz");
		final BlockState bayLine = vanilla("yellow_carpet");
		final BlockState bollard = vanilla("polished_andesite");
		final BlockState pipe = vanilla("waxed_lightning_rod").trySetValue(BlockStateProperties.FACING, Direction.EAST);
		final BlockState riserPipe = vanilla("waxed_lightning_rod").trySetValue(BlockStateProperties.FACING, Direction.UP);
		final BlockState conduit = vanilla("waxed_lightning_rod").trySetValue(BlockStateProperties.FACING, Direction.SOUTH);
		final BlockState serverBase = vanilla("deepslate_tiles");
		final BlockState serverLed = vanilla("waxed_copper_bulb").trySetValue(BlockStateProperties.LIT, true);
		final BlockState ironBars = vanilla("iron_bars");
		final BlockState moss = vanilla("moss_block");
		final BlockState azalea = vanilla("azalea");
		final BlockState floweringAzalea = vanilla("flowering_azalea");
		final BlockState bench = vanilla("oak_stairs");
		final BlockState bookshelf = vanilla("bookshelf");
		final BlockState lectern = vanilla("lectern");
		final BlockState desk = vanilla("stripped_spruce_log");
		final BlockState flowerPot = vanilla("flower_pot");
		final BlockState hotelPedestal = vanilla("dark_oak_planks");
		final BlockState hotelChair = vanilla("dark_oak_stairs");
		final BlockState lantern = vanilla("lantern");
		private final Map<Identifier, BlockState> lights = new HashMap<>();

		BlockState light(Identifier id) {
			// Copper bulbs and the like would generate switched off
			return lights.computeIfAbsent(id, key ->
					BuiltInRegistries.BLOCK.getValue(key).defaultBlockState().trySetValue(BlockStateProperties.LIT, true));
		}

		private static BlockState vanilla(String path) {
			return BuiltInRegistries.BLOCK.getValue(Identifier.fromNamespaceAndPath("minecraft", path)).defaultBlockState();
		}
	}

	/**
	 * The zones, with their ceiling light grids: one panel every {@code lightSpacingX} by
	 * {@code lightSpacingZ} blocks, {@code panelLength} blocks long in z, a share of them missing.
	 */
	public enum Zone {
		HALLS(6, 8, 3, 3, 2, 0.08, 0.22),
		POOLROOMS(4, 4, 2, 2, 1, 0.0, 0.0),
		LIGHTS_OUT(6, 8, 3, 3, 2, 0.88, 0.14),
		PARKING(8, 8, 4, 4, 1, 0.25, 0.0),
		PIPE_WORKS(10, 10, 5, 5, 1, 0.35, 0.38),
		SERVER_VAULTS(6, 6, 3, 2, 2, 0.12, 0.45),
		ATRIUM_MALL(6, 6, 3, 3, 2, 0.04, 0.35),
		ARCHIVE_STACKS(8, 8, 4, 4, 1, 0.15, 0.40),
		LIMINAL_HOTEL(6, 8, 3, 4, 1, 0.06, 0.45);

		public static final Codec<Zone> CODEC = Codec.STRING.comapFlatMap(Zone::byName, Zone::serializedName);

		final int lightSpacingX;
		final int lightSpacingZ;
		final int lightOffsetX;
		final int lightOffsetZ;
		final int panelLength;
		final double missingLights;
		final double propChance;

		Zone(int lightSpacingX, int lightSpacingZ, int lightOffsetX, int lightOffsetZ, int panelLength,
			 double missingLights, double propChance) {
			this.lightSpacingX = lightSpacingX;
			this.lightSpacingZ = lightSpacingZ;
			this.lightOffsetX = lightOffsetX;
			this.lightOffsetZ = lightOffsetZ;
			this.panelLength = panelLength;
			this.missingLights = missingLights;
			this.propChance = propChance;
		}

		public String serializedName() {
			return name().toLowerCase(Locale.ROOT);
		}

		private static DataResult<Zone> byName(String name) {
			for (Zone zone : values()) {
				if (zone.serializedName().equals(name)) return DataResult.success(zone);
			}
			return DataResult.error(() -> "Unknown built-world zone: " + name);
		}

		boolean lightAt(int x, int z) {
			if (Math.floorMod(x, lightSpacingX) != lightOffsetX) return false;
			int along = Math.floorMod(z, lightSpacingZ) - lightOffsetZ;
			return along >= 0 && along < panelLength;
		}
	}
}
