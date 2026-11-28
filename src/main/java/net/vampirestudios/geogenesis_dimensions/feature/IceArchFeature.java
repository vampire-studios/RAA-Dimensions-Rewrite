package net.vampirestudios.geogenesis_dimensions.feature;

import com.mojang.serialization.MapCodec;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.Identifier;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.ChunkGenerator;
import net.minecraft.world.level.levelgen.feature.Feature;

import static net.vampirestudios.geogenesis_dimensions.GeogenesisDimensions.modId;

/**
 * Sculpted Glacial Ice Arch: a wind-carved packed-ice and blue-ice bridge with hanging
 * icicle tips spanning across glaciers, tundra plains, and frozen ocean floes.
 */
public final class IceArchFeature implements Feature {

	public static final Identifier TYPE_ID = modId("ice_arch");
	// Each registry entry needs its own instance: a shared singleton is rejected by
	// MappedRegistry as a duplicate value once more than one ice-arch feature is loaded.
	public static final MapCodec<IceArchFeature> CODEC = MapCodec.unit(IceArchFeature::new);

	private IceArchFeature() {}

	public static void register() {
		Registry.register(BuiltInRegistries.FEATURE_TYPE, TYPE_ID, CODEC);
	}

	@Override
	public MapCodec<IceArchFeature> codec() {
		return CODEC;
	}

	@Override
	public boolean place(WorldGenLevel level, ChunkGenerator generator, RandomSource random, BlockPos origin) {
		BlockState below = level.getBlockState(origin.below());
		if (below.isAir()) return false;

		BlockState packedIce = Blocks.PACKED_ICE.defaultBlockState();
		BlockState blueIce = Blocks.BLUE_ICE.defaultBlockState();
		BlockState snow = Blocks.SNOW_BLOCK.defaultBlockState();

		boolean alongX = random.nextBoolean();
		int halfSpan = 4 + random.nextInt(4);
		int archHeight = 5 + random.nextInt(4);
		BlockPos.MutableBlockPos pos = new BlockPos.MutableBlockPos();

		// Anchor ice piers into ground/floe
		for (int side : new int[] {-halfSpan, halfSpan}) {
			for (int dy = -3; dy <= 1; dy++) {
				for (int u = -1; u <= 1; u++) {
					for (int v = -1; v <= 1; v++) {
						if (Math.abs(u) + Math.abs(v) > 1 && dy >= 0) continue;
						int x = origin.getX() + (alongX ? side + u : v);
						int z = origin.getZ() + (alongX ? v : side + u);
						pos.set(x, origin.getY() + dy, z);
						setBlock(level, pos, random.nextInt(4) == 0 ? blueIce : packedIce);
					}
				}
			}
		}

		// Sweeping glacial arch with snow-dusted crest and hanging blue-ice icicles
		for (int s = -halfSpan; s <= halfSpan; s++) {
			double norm = (double) s / halfSpan;
			int centerY = (int) Math.round(archHeight * (1.0 - norm * norm));
			int thickness = Math.abs(s) <= 1 ? 1 : 2;
			for (int dy = 0; dy < thickness; dy++) {
				for (int w = -1; w <= 1; w++) {
					if (Math.abs(w) == 1 && (dy == thickness - 1 || random.nextInt(3) == 0)) continue;
					int x = origin.getX() + (alongX ? s : w);
					int z = origin.getZ() + (alongX ? w : s);
					pos.set(x, origin.getY() + centerY + dy, z);
					BlockState state = (dy == thickness - 1 && w == 0 && random.nextInt(3) == 0)
							? snow
							: (random.nextInt(4) == 0 ? blueIce : packedIce);
					setBlock(level, pos, state);
				}
			}
			// Hanging icicle beneath the arch crown
			if (centerY >= 3 && random.nextInt(3) == 0) {
				int icicleLen = 1 + random.nextInt(2);
				for (int drop = 1; drop <= icicleLen; drop++) {
					int x = origin.getX() + (alongX ? s : 0);
					int z = origin.getZ() + (alongX ? 0 : s);
					pos.set(x, origin.getY() + centerY - drop, z);
					if (level.getBlockState(pos).isAir()) {
						setBlock(level, pos, blueIce);
					}
				}
			}
		}
		return true;
	}
}
