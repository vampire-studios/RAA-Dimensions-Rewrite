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
 * Giant Glowing Mushroom: tall pale stalk topped with a domed fungal cap lit from beneath
 * by shroomlight gills, suited to fungal, luminous, shadow, and wetland biomes.
 */
public record GiantGlowingMushroomFeature(Identifier cap, Identifier gillLight) implements Feature {

	public static final Identifier TYPE_ID = modId("giant_glowing_mushroom");

	public static final MapCodec<GiantGlowingMushroomFeature> CODEC = RecordCodecBuilder.mapCodec(instance -> instance.group(
			Identifier.CODEC.fieldOf("cap").forGetter(GiantGlowingMushroomFeature::cap),
			Identifier.CODEC.fieldOf("gill_light").forGetter(GiantGlowingMushroomFeature::gillLight)
	).apply(instance, GiantGlowingMushroomFeature::new));

	public static void register() {
		Registry.register(BuiltInRegistries.FEATURE_TYPE, TYPE_ID, CODEC);
	}

	@Override
	public MapCodec<GiantGlowingMushroomFeature> codec() {
		return CODEC;
	}

	@Override
	public boolean place(WorldGenLevel level, ChunkGenerator generator, RandomSource random, BlockPos origin) {
		BlockState below = level.getBlockState(origin.below());
		if (below.isAir() || !below.getFluidState().isEmpty()) return false;

		int height = 5 + random.nextInt(5);
		BlockPos.MutableBlockPos pos = new BlockPos.MutableBlockPos();
		for (int y = 0; y <= height + 2; y++) {
			pos.set(origin.getX(), origin.getY() + y, origin.getZ());
			if (!level.getBlockState(pos).isAir()) return false;
		}

		BlockState stem = Blocks.MUSHROOM_STEM.defaultBlockState();
		BlockState capState = BuiltInRegistries.BLOCK.getValue(cap).defaultBlockState();
		BlockState lightState = BuiltInRegistries.BLOCK.getValue(gillLight).defaultBlockState();

		// Slightly curving mushroom stalk.
		int leanX = random.nextInt(3) - 1;
		int leanZ = random.nextInt(3) - 1;
		int topX = origin.getX();
		int topZ = origin.getZ();
		for (int y = 0; y < height; y++) {
			int ox = y >= height / 2 ? leanX : 0;
			int oz = y >= height / 2 ? leanZ : 0;
			topX = origin.getX() + ox;
			topZ = origin.getZ() + oz;
			setBlock(level, pos.set(topX, origin.getY() + y, topZ), stem);
		}

		// Domed umbrella cap with glowing gill underside.
		int capY = origin.getY() + height;
		int radius = 2 + random.nextInt(2);
		for (int dx = -radius; dx <= radius; dx++) {
			for (int dz = -radius; dz <= radius; dz++) {
				double d = Math.hypot(dx, dz);
				if (d > radius + 0.35) continue;
				if (d <= radius - 0.5) {
					setBlock(level, pos.set(topX + dx, capY + 1, topZ + dz), capState);
					if (d <= 1.2 && (dx != 0 || dz != 0)) {
						setBlock(level, pos.set(topX + dx, capY, topZ + dz), lightState);
					}
				} else {
					setBlock(level, pos.set(topX + dx, capY, topZ + dz), capState);
				}
			}
		}
		setBlock(level, pos.set(topX, capY + 2, topZ), capState);
		return true;
	}
}
