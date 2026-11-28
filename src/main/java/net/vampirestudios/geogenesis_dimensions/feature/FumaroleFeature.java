package net.vampirestudios.geogenesis_dimensions.feature;

import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.Identifier;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.CampfireBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.ChunkGenerator;
import net.minecraft.world.level.levelgen.feature.Feature;

import static net.vampirestudios.geogenesis_dimensions.GeogenesisDimensions.modId;

/**
 * Volcanic fumarole / geothermal geyser: a rough basalt-and-stone vent chimney containing
 * a magma core and lit campfire that sends rising smoke plumes across volcanic biomes.
 */
public record FumaroleFeature(Identifier stone) implements Feature {

	public static final Identifier TYPE_ID = modId("fumarole");

	public static final MapCodec<FumaroleFeature> CODEC = RecordCodecBuilder.mapCodec(instance -> instance.group(
			Identifier.CODEC.fieldOf("stone").forGetter(FumaroleFeature::stone)
	).apply(instance, FumaroleFeature::new));

	public static void register() {
		Registry.register(BuiltInRegistries.FEATURE_TYPE, TYPE_ID, CODEC);
	}

	@Override
	public MapCodec<FumaroleFeature> codec() {
		return CODEC;
	}

	@Override
	public boolean place(WorldGenLevel level, ChunkGenerator generator, RandomSource random, BlockPos origin) {
		BlockState below = level.getBlockState(origin.below());
		if (below.isAir() || !below.getFluidState().isEmpty()) return false;
		if (!level.getBlockState(origin).isAir()) return false;

		BlockState rock = BuiltInRegistries.BLOCK.getValue(stone).defaultBlockState();
		BlockState basalt = Blocks.BASALT.defaultBlockState();
		BlockState magma = Blocks.MAGMA_BLOCK.defaultBlockState();
		BlockState ventFire = Blocks.CAMPFIRE.defaultBlockState()
				.trySetValue(CampfireBlock.LIT, true)
				.trySetValue(CampfireBlock.SIGNAL_FIRE, true);

		int height = 2 + random.nextInt(3);
		BlockPos.MutableBlockPos pos = new BlockPos.MutableBlockPos();

		// Broad rocky vent collar around the chimney.
		for (int dx = -2; dx <= 2; dx++) {
			for (int dz = -2; dz <= 2; dz++) {
				int distSq = dx * dx + dz * dz;
				if (distSq > 5) continue;
				int maxH = distSq <= 2 ? height : (distSq <= 4 ? Math.max(1, height - 1) : 0);
				for (int dy = -1; dy <= maxH; dy++) {
					pos.set(origin.getX() + dx, origin.getY() + dy, origin.getZ() + dz);
					if (dx == 0 && dz == 0) {
						if (dy == -1) setBlock(level, pos, magma);
						else if (dy == 0) setBlock(level, pos, ventFire);
						else setBlock(level, pos, Blocks.AIR.defaultBlockState());
					} else if (dy <= 0 || random.nextInt(4) != 0) {
						setBlock(level, pos, (distSq <= 2 && dy >= 1) ? basalt : (random.nextBoolean() ? rock : basalt));
					}
				}
			}
		}
		// Scattered magma cracks at the rim.
		pos.set(origin.getX() + (random.nextBoolean() ? 1 : -1), origin.getY(), origin.getZ());
		setBlock(level, pos, magma);
		return true;
	}
}
