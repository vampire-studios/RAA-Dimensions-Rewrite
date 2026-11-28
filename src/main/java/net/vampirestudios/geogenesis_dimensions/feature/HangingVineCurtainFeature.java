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
import net.minecraft.world.level.block.CaveVines;
import net.minecraft.world.level.block.LeavesBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.ChunkGenerator;
import net.minecraft.world.level.levelgen.feature.Feature;

import static net.vampirestudios.geogenesis_dimensions.GeogenesisDimensions.modId;

/**
 * Hanging Vine &amp; Foliage Curtain: drapes curtains of glowing cave vines, hanging roots,
 * and dimension leaves down from solid ceilings and floating-island undersides.
 */
public record HangingVineCurtainFeature(Identifier leaves) implements Feature {

	public static final Identifier TYPE_ID = modId("hanging_vine_curtain");

	public static final MapCodec<HangingVineCurtainFeature> CODEC = RecordCodecBuilder.mapCodec(instance -> instance.group(
			Identifier.CODEC.fieldOf("leaves").forGetter(HangingVineCurtainFeature::leaves)
	).apply(instance, HangingVineCurtainFeature::new));

	public static void register() {
		Registry.register(BuiltInRegistries.FEATURE_TYPE, TYPE_ID, CODEC);
	}

	@Override
	public MapCodec<HangingVineCurtainFeature> codec() {
		return CODEC;
	}

	@Override
	public boolean place(WorldGenLevel level, ChunkGenerator generator, RandomSource random, BlockPos origin) {
		// Scan upward from origin to locate an overhang or cavern ceiling within 16 blocks.
		BlockPos.MutableBlockPos anchor = origin.mutable();
		boolean foundCeiling = false;
		for (int dy = 0; dy <= 16; dy++) {
			anchor.set(origin.getX(), origin.getY() + dy, origin.getZ());
			if (level.getBlockState(anchor).isAir()
					&& level.getBlockState(anchor.above()).isFaceSturdy(level, anchor.above(), Direction.DOWN)) {
				foundCeiling = true;
				break;
			}
		}
		if (!foundCeiling) return false;

		BlockState leafState = BuiltInRegistries.BLOCK.getValue(leaves).defaultBlockState()
				.trySetValue(LeavesBlock.PERSISTENT, true);
		BlockState vinePlant = Blocks.CAVE_VINES_PLANT.defaultBlockState();
		BlockState vineHead = Blocks.CAVE_VINES.defaultBlockState();
		BlockState roots = Blocks.HANGING_ROOTS.defaultBlockState();

		int placedStrands = 0;
		BlockPos.MutableBlockPos pos = new BlockPos.MutableBlockPos();
		for (int dx = -2; dx <= 2; dx++) {
			for (int dz = -2; dz <= 2; dz++) {
				if (dx * dx + dz * dz > 5 || random.nextInt(3) == 0) continue;
				pos.set(anchor.getX() + dx, anchor.getY(), anchor.getZ() + dz);
				if (!level.getBlockState(pos).isAir()) continue;
				if (!level.getBlockState(pos.above()).isFaceSturdy(level, pos.above(), Direction.DOWN)) continue;

				if (random.nextInt(4) == 0) {
					setBlock(level, pos, roots);
					placedStrands++;
					continue;
				}

				int length = 3 + random.nextInt(8);
				int actualLen = 0;
				for (int i = 0; i < length; i++) {
					pos.set(anchor.getX() + dx, anchor.getY() - i, anchor.getZ() + dz);
					if (!level.getBlockState(pos).isAir()) break;
					actualLen++;
				}
				if (actualLen == 0) continue;

				// Optional leaf cluster at the ceiling root of the vine curtain
				int startIndex = 0;
				if (actualLen >= 3 && random.nextInt(3) == 0) {
					pos.set(anchor.getX() + dx, anchor.getY(), anchor.getZ() + dz);
					setBlock(level, pos, leafState);
					startIndex = 1;
				}
				for (int i = startIndex; i < actualLen; i++) {
					pos.set(anchor.getX() + dx, anchor.getY() - i, anchor.getZ() + dz);
					boolean isTip = (i == actualLen - 1);
					BlockState strand = isTip ? vineHead : vinePlant;
					if (random.nextInt(5) == 0) {
						strand = strand.trySetValue(CaveVines.BERRIES, true);
					}
					setBlock(level, pos, strand);
				}
				placedStrands++;
			}
		}
		return placedStrands > 0;
	}
}
