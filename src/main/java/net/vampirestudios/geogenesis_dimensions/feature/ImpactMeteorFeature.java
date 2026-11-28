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
 * Impact Meteor: carves a small scorched impact crater and embeds a jagged meteorite of
 * obsidian, crying obsidian, basalt, and a rich metallic/amethyst core.
 */
public record ImpactMeteorFeature(Identifier rimStone) implements Feature {

	public static final Identifier TYPE_ID = modId("impact_meteor");

	public static final MapCodec<ImpactMeteorFeature> CODEC = RecordCodecBuilder.mapCodec(instance -> instance.group(
			Identifier.CODEC.fieldOf("rim_stone").forGetter(ImpactMeteorFeature::rimStone)
	).apply(instance, ImpactMeteorFeature::new));

	public static void register() {
		Registry.register(BuiltInRegistries.FEATURE_TYPE, TYPE_ID, CODEC);
	}

	@Override
	public MapCodec<ImpactMeteorFeature> codec() {
		return CODEC;
	}

	@Override
	public boolean place(WorldGenLevel level, ChunkGenerator generator, RandomSource random, BlockPos origin) {
		BlockState below = level.getBlockState(origin.below());
		if (below.isAir() || !below.getFluidState().isEmpty()) return false;

		BlockState rim = BuiltInRegistries.BLOCK.getValue(rimStone).defaultBlockState();
		BlockState obsidian = Blocks.OBSIDIAN.defaultBlockState();
		BlockState crying = Blocks.CRYING_OBSIDIAN.defaultBlockState();
		BlockState basalt = Blocks.BASALT.defaultBlockState();
		BlockState magma = Blocks.MAGMA_BLOCK.defaultBlockState();
		BlockState[] coreBlocks = {
				Blocks.RAW_IRON_BLOCK.defaultBlockState(),
				Blocks.RAW_GOLD_BLOCK.defaultBlockState(),
				Blocks.AMETHYST_BLOCK.defaultBlockState(),
				Blocks.IRON_ORE.defaultBlockState()
		};

		BlockPos.MutableBlockPos pos = new BlockPos.MutableBlockPos();
		// Scorched impact bowl (radius 4).
		for (int dx = -4; dx <= 4; dx++) {
			for (int dz = -4; dz <= 4; dz++) {
				double d = Math.hypot(dx, dz);
				if (d > 4.4) continue;
				if (d <= 2.7) {
					for (int dy = 0; dy <= 3; dy++) {
						pos.set(origin.getX() + dx, origin.getY() + dy, origin.getZ() + dz);
						setBlock(level, pos, Blocks.AIR.defaultBlockState());
					}
					pos.set(origin.getX() + dx, origin.getY() - 1, origin.getZ() + dz);
					setBlock(level, pos, random.nextInt(4) == 0 ? magma : basalt);
				} else if (d >= 3.3 && random.nextInt(3) != 0) {
					pos.set(origin.getX() + dx, origin.getY(), origin.getZ() + dz);
					if (level.getBlockState(pos).isAir()) {
						setBlock(level, pos, random.nextBoolean() ? rim : basalt);
					}
				}
			}
		}

		// Embedded irregular meteorite boulder centered slightly inside the bowl.
		for (int dx = -2; dx <= 2; dx++) {
			for (int dy = -1; dy <= 2; dy++) {
				for (int dz = -2; dz <= 2; dz++) {
					double dist = Math.sqrt(dx * dx + dy * dy + dz * dz);
					if (dist > 2.0 + random.nextDouble() * 0.45) continue;
					pos.set(origin.getX() + dx, origin.getY() + dy, origin.getZ() + dz);
					if (dist <= 1.05) {
						setBlock(level, pos, coreBlocks[random.nextInt(coreBlocks.length)]);
					} else {
						int roll = random.nextInt(6);
						setBlock(level, pos, roll == 0 ? crying : (roll <= 3 ? obsidian : basalt));
					}
				}
			}
		}
		return true;
	}
}
