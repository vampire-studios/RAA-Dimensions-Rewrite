package net.vampirestudios.geogenesis_dimensions.feature;

import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.Identifier;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.LeavesBlock;
import net.minecraft.world.level.block.RotatedPillarBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.ChunkGenerator;
import net.minecraft.world.level.levelgen.feature.Feature;

import static net.vampirestudios.geogenesis_dimensions.GeogenesisDimensions.modId;

/**
 * Desert Oasis Pool: carves a shallow spring ringed with grass, sugar cane, and 1-2 slender
 * curved palm trees built from the dimension's own wood and foliage blocks.
 */
public record OasisPoolFeature(Identifier log, Identifier leaves) implements Feature {

	public static final Identifier TYPE_ID = modId("oasis_pool");

	public static final MapCodec<OasisPoolFeature> CODEC = RecordCodecBuilder.mapCodec(instance -> instance.group(
			Identifier.CODEC.fieldOf("log").forGetter(OasisPoolFeature::log),
			Identifier.CODEC.fieldOf("leaves").forGetter(OasisPoolFeature::leaves)
	).apply(instance, OasisPoolFeature::new));

	public static void register() {
		Registry.register(BuiltInRegistries.FEATURE_TYPE, TYPE_ID, CODEC);
	}

	@Override
	public MapCodec<OasisPoolFeature> codec() {
		return CODEC;
	}

	@Override
	public boolean place(WorldGenLevel level, ChunkGenerator generator, RandomSource random, BlockPos origin) {
		BlockState below = level.getBlockState(origin.below());
		if (below.isAir() || !below.getFluidState().isEmpty()) return false;
		if (!level.getBlockState(origin).isAir()) return false;

		int radius = 3 + random.nextInt(2);
		for (int dx = -radius; dx <= radius; dx += radius) {
			for (int dz = -radius; dz <= radius; dz += radius) {
				if (level.getBlockState(origin.offset(dx, -2, dz)).isAir()) return false;
			}
		}

		BlockState logState = BuiltInRegistries.BLOCK.getValue(log).defaultBlockState()
				.trySetValue(RotatedPillarBlock.AXIS, Direction.Axis.Y);
		BlockState leafState = BuiltInRegistries.BLOCK.getValue(leaves).defaultBlockState()
				.trySetValue(LeavesBlock.PERSISTENT, true);
		BlockState grass = Blocks.GRASS_BLOCK.defaultBlockState();
		BlockState moss = Blocks.MOSS_BLOCK.defaultBlockState();
		BlockState sand = Blocks.SAND.defaultBlockState();
		BlockState water = Blocks.WATER.defaultBlockState();
		BlockState air = Blocks.AIR.defaultBlockState();

		BlockPos.MutableBlockPos pos = new BlockPos.MutableBlockPos();
		double rWater = radius - 0.5;
		double rBank = radius + 2.0;

		for (int dx = -radius - 2; dx <= radius + 2; dx++) {
			for (int dz = -radius - 2; dz <= radius + 2; dz++) {
				double dist = Math.hypot(dx, dz) + (random.nextDouble() - 0.5) * 0.6;
				if (dist > rBank) continue;

				if (dist <= rWater) {
					for (int dy = 0; dy <= 2; dy++) {
						pos.set(origin.getX() + dx, origin.getY() + dy, origin.getZ() + dz);
						setBlock(level, pos, air);
					}
					int depth = dist <= rWater * 0.5 ? 2 : 1;
					for (int dy = -1; dy >= -depth; dy--) {
						pos.set(origin.getX() + dx, origin.getY() + dy, origin.getZ() + dz);
						setBlock(level, pos, water);
					}
					pos.set(origin.getX() + dx, origin.getY() - depth - 1, origin.getZ() + dz);
					setBlock(level, pos, sand);
				} else {
					pos.set(origin.getX() + dx, origin.getY() - 1, origin.getZ() + dz);
					if (!level.getBlockState(pos).isAir()) {
						setBlock(level, pos, random.nextInt(4) == 0 ? moss : grass);
						pos.set(origin.getX() + dx, origin.getY(), origin.getZ() + dz);
						if (level.getBlockState(pos).isAir()) {
							if (dist <= rWater + 1.1 && random.nextInt(4) == 0) {
								int caneHeight = 1 + random.nextInt(3);
								for (int h = 0; h < caneHeight; h++) {
									pos.set(origin.getX() + dx, origin.getY() + h, origin.getZ() + dz);
									if (level.getBlockState(pos).isAir()) {
										setBlock(level, pos, Blocks.SUGAR_CANE.defaultBlockState());
									}
								}
							} else if (random.nextInt(3) == 0) {
								setBlock(level, pos, Blocks.SHORT_GRASS.defaultBlockState());
							}
						}
					}
				}
			}
		}

		// Place 1-2 slender leaning palm-like oasis trees on the bank
		int palmCount = 1 + random.nextInt(2);
		for (int i = 0; i < palmCount; i++) {
			double angle = random.nextDouble() * Math.PI * 2.0;
			int px = origin.getX() + (int) Math.round(Math.cos(angle) * (radius + 0.8));
			int pz = origin.getZ() + (int) Math.round(Math.sin(angle) * (radius + 0.8));
			placePalm(level, random, new BlockPos(px, origin.getY(), pz), logState, leafState);
		}
		return true;
	}

	private void placePalm(WorldGenLevel level, RandomSource random, BlockPos base, BlockState logState, BlockState leafState) {
		if (level.getBlockState(base.below()).isAir()) return;
		int leanX = random.nextBoolean() ? (random.nextBoolean() ? 1 : -1) : 0;
		int leanZ = leanX == 0 ? (random.nextBoolean() ? 1 : -1) : 0;
		int height = 5 + random.nextInt(3);

		int cx = base.getX();
		int cz = base.getZ();
		BlockPos.MutableBlockPos pos = new BlockPos.MutableBlockPos();
		for (int y = 0; y < height; y++) {
			if (y == 2 || y == height - 1) {
				cx += leanX;
				cz += leanZ;
			}
			pos.set(cx, base.getY() + y, cz);
			setBlock(level, pos, logState);
		}

		// Radiating palm fronds
		BlockPos crown = new BlockPos(cx, base.getY() + height, cz);
		setBlock(level, crown, leafState);
		int[][] dirs = {{1, 0}, {-1, 0}, {0, 1}, {0, -1}, {1, 1}, {1, -1}, {-1, 1}, {-1, -1}};
		for (int[] d : dirs) {
			boolean cardinal = d[0] == 0 || d[1] == 0;
			int len = cardinal ? 3 : 2;
			for (int step = 1; step <= len; step++) {
				int dy = step == len ? -1 : 0;
				pos.set(crown.getX() + d[0] * step, crown.getY() + dy, crown.getZ() + d[1] * step);
				if (level.getBlockState(pos).isAir()) {
					setBlock(level, pos, leafState);
				}
			}
		}
	}
}
