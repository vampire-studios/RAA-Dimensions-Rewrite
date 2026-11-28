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
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.ChunkGenerator;
import net.minecraft.world.level.levelgen.feature.Feature;

import static net.vampirestudios.geogenesis_dimensions.GeogenesisDimensions.modId;

/**
 * Geothermal Hot Spring: a calcite- and dimension-stone-rimmed mineral pool heated by
 * submerged magma blocks, carving a warm steaming basin into alpine, tundra, or volcanic terrain.
 */
public record HotSpringFeature(Identifier stone, Identifier accentStone) implements Feature {

	public static final Identifier TYPE_ID = modId("hot_spring");

	public static final MapCodec<HotSpringFeature> CODEC = RecordCodecBuilder.mapCodec(instance -> instance.group(
			Identifier.CODEC.fieldOf("stone").forGetter(HotSpringFeature::stone),
			Identifier.CODEC.fieldOf("accent_stone").forGetter(HotSpringFeature::accentStone)
	).apply(instance, HotSpringFeature::new));

	public static void register() {
		Registry.register(BuiltInRegistries.FEATURE_TYPE, TYPE_ID, CODEC);
	}

	@Override
	public MapCodec<HotSpringFeature> codec() {
		return CODEC;
	}

	@Override
	public boolean place(WorldGenLevel level, ChunkGenerator generator, RandomSource random, BlockPos origin) {
		BlockState below = level.getBlockState(origin.below());
		if (below.isAir() || !below.getFluidState().isEmpty()) return false;
		if (!level.getBlockState(origin).isAir()) return false;

		int radius = 3 + random.nextInt(2);
		// Ensure solid ground around the rim so the pool doesn't spill off sheer cliffs.
		for (int dx = -radius; dx <= radius; dx += radius) {
			for (int dz = -radius; dz <= radius; dz += radius) {
				BlockState rimBelow = level.getBlockState(origin.offset(dx, -2, dz));
				if (rimBelow.isAir()) return false;
			}
		}

		BlockState primary = BuiltInRegistries.BLOCK.getValue(stone).defaultBlockState();
		BlockState accent = BuiltInRegistries.BLOCK.getValue(accentStone).defaultBlockState();
		BlockState calcite = Blocks.CALCITE.defaultBlockState();
		BlockState water = Blocks.WATER.defaultBlockState();
		BlockState magma = Blocks.MAGMA_BLOCK.defaultBlockState();
		BlockState air = Blocks.AIR.defaultBlockState();

		BlockPos.MutableBlockPos pos = new BlockPos.MutableBlockPos();
		double rInner = radius - 0.6;
		double rOuter = radius + 1.25;

		for (int dx = -radius - 1; dx <= radius + 1; dx++) {
			for (int dz = -radius - 1; dz <= radius + 1; dz++) {
				double dist = Math.hypot(dx, dz) + (random.nextDouble() - 0.5) * 0.45;
				if (dist > rOuter) continue;

				if (dist <= rInner) {
					// Clear air above the pool
					for (int dy = 0; dy <= 2; dy++) {
						pos.set(origin.getX() + dx, origin.getY() + dy, origin.getZ() + dz);
						setBlock(level, pos, air);
					}
					// Water basin (1-2 deep)
					int depth = dist <= rInner * 0.55 ? 2 : 1;
					for (int dy = -1; dy >= -depth; dy--) {
						pos.set(origin.getX() + dx, origin.getY() + dy, origin.getZ() + dz);
						setBlock(level, pos, water);
					}
					// Mineral-crusted floor with submerged magma vents near the center
					pos.set(origin.getX() + dx, origin.getY() - depth - 1, origin.getZ() + dz);
					if (dist <= 1.3 && random.nextInt(3) == 0) {
						setBlock(level, pos, magma);
					} else {
						setBlock(level, pos, random.nextInt(3) == 0 ? calcite : primary);
					}
				} else {
					// Calcite & dimension-stone mineral rim
					for (int dy = -2; dy <= 0; dy++) {
						pos.set(origin.getX() + dx, origin.getY() + dy, origin.getZ() + dz);
						if (dy == 0 && random.nextInt(3) == 0) continue;
						BlockState rimState = switch (random.nextInt(4)) {
							case 0, 1 -> calcite;
							case 2 -> accent;
							default -> primary;
						};
						setBlock(level, pos, rimState);
					}
				}
			}
		}

		// Guarantee at least one central geothermal magma block for bubble columns
		pos.set(origin.getX(), origin.getY() - 3, origin.getZ());
		setBlock(level, pos, magma);
		return true;
	}
}
