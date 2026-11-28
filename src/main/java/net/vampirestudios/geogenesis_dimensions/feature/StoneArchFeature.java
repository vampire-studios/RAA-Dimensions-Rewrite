package net.vampirestudios.geogenesis_dimensions.feature;

import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.Identifier;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.ChunkGenerator;
import net.minecraft.world.level.levelgen.feature.Feature;

import static net.vampirestudios.geogenesis_dimensions.GeogenesisDimensions.modId;

/**
 * Natural Stone Arch: a weathered, sweeping geological rock span sculpted from the dimension's
 * own stone blocks, anchoring smoothly into rocky, highland, canyon, or arid landscapes.
 */
public record StoneArchFeature(Identifier stone, Identifier accentStone) implements Feature {

	public static final Identifier TYPE_ID = modId("stone_arch");

	public static final MapCodec<StoneArchFeature> CODEC = RecordCodecBuilder.mapCodec(instance -> instance.group(
			Identifier.CODEC.fieldOf("stone").forGetter(StoneArchFeature::stone),
			Identifier.CODEC.fieldOf("accent_stone").forGetter(StoneArchFeature::accentStone)
	).apply(instance, StoneArchFeature::new));

	public static void register() {
		Registry.register(BuiltInRegistries.FEATURE_TYPE, TYPE_ID, CODEC);
	}

	@Override
	public MapCodec<StoneArchFeature> codec() {
		return CODEC;
	}

	@Override
	public boolean place(WorldGenLevel level, ChunkGenerator generator, RandomSource random, BlockPos origin) {
		BlockState below = level.getBlockState(origin.below());
		if (below.isAir() || !below.getFluidState().isEmpty()) return false;

		BlockState primary = BuiltInRegistries.BLOCK.getValue(stone).defaultBlockState();
		BlockState accent = BuiltInRegistries.BLOCK.getValue(accentStone).defaultBlockState();

		boolean alongX = random.nextBoolean();
		int halfSpan = 4 + random.nextInt(3);
		int archHeight = 5 + random.nextInt(4);
		BlockPos.MutableBlockPos pos = new BlockPos.MutableBlockPos();

		// Anchor piers on both ends down into ground so the arch never floats.
		for (int side : new int[] {-halfSpan, halfSpan}) {
			for (int dy = -4; dy <= 1; dy++) {
				for (int u = -1; u <= 1; u++) {
					for (int v = -1; v <= 1; v++) {
						if (Math.abs(u) + Math.abs(v) > 1 && dy >= 0) continue;
						int x = origin.getX() + (alongX ? side + u : v);
						int z = origin.getZ() + (alongX ? v : side + u);
						pos.set(x, origin.getY() + dy, z);
						setBlock(level, pos, random.nextInt(4) == 0 ? accent : primary);
					}
				}
			}
		}

		// Parabolic stone arch rib spanning from -halfSpan to +halfSpan.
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
					setBlock(level, pos, random.nextInt(5) == 0 ? accent : primary);
				}
			}
		}
		return true;
	}
}
