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
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.chunk.ChunkGenerator;
import net.minecraft.world.level.levelgen.feature.Feature;

import static net.vampirestudios.geogenesis_dimensions.GeogenesisDimensions.modId;

/**
 * Fallen hollow log built from a dimension's own wood log block, topped with moss carpets
 * and wild mushrooms for forest and wetland floor detail.
 */
public record FallenLogFeature(Identifier log) implements Feature {

	public static final Identifier TYPE_ID = modId("fallen_log");

	public static final MapCodec<FallenLogFeature> CODEC = RecordCodecBuilder.mapCodec(instance -> instance.group(
			Identifier.CODEC.fieldOf("log").forGetter(FallenLogFeature::log)
	).apply(instance, FallenLogFeature::new));

	public static void register() {
		Registry.register(BuiltInRegistries.FEATURE_TYPE, TYPE_ID, CODEC);
	}

	@Override
	public MapCodec<FallenLogFeature> codec() {
		return CODEC;
	}

	@Override
	public boolean place(WorldGenLevel level, ChunkGenerator generator, RandomSource random, BlockPos origin) {
		BlockState below = level.getBlockState(origin.below());
		if (below.isAir() || !below.getFluidState().isEmpty()) return false;

		Direction.Axis axis = random.nextBoolean() ? Direction.Axis.X : Direction.Axis.Z;
		int dx = axis == Direction.Axis.X ? 1 : 0;
		int dz = axis == Direction.Axis.Z ? 1 : 0;
		int length = 4 + random.nextInt(4);

		// Verify ground support and air clearance along the log span.
		BlockPos.MutableBlockPos probe = new BlockPos.MutableBlockPos();
		int supported = 0;
		for (int i = 0; i < length; i++) {
			probe.set(origin.getX() + dx * i, origin.getY(), origin.getZ() + dz * i);
			if (!level.getBlockState(probe).isAir()) return false;
			BlockState ground = level.getBlockState(probe.below());
			if (!ground.isAir() && ground.getFluidState().isEmpty()) supported++;
		}
		if (supported < length - 1) return false;

		BlockState logState = BuiltInRegistries.BLOCK.getValue(log).defaultBlockState()
				.trySetValue(BlockStateProperties.AXIS, axis);
		BlockState moss = Blocks.MOSS_CARPET.defaultBlockState();
		BlockState redMushroom = Blocks.RED_MUSHROOM.defaultBlockState();
		BlockState brownMushroom = Blocks.BROWN_MUSHROOM.defaultBlockState();

		for (int i = 0; i < length; i++) {
			// Leave a 1-block moss-covered gap near one end on longer logs for a rotted break.
			if (length >= 6 && i == 1 && random.nextInt(3) == 0) continue;
			probe.set(origin.getX() + dx * i, origin.getY(), origin.getZ() + dz * i);
			setBlock(level, probe, logState);
			BlockPos above = probe.above();
			if (level.getBlockState(above).isAir()) {
				int deco = random.nextInt(5);
				if (deco == 0) setBlock(level, above, moss);
				else if (deco == 1) setBlock(level, above, random.nextBoolean() ? redMushroom : brownMushroom);
			}
		}
		return true;
	}
}
