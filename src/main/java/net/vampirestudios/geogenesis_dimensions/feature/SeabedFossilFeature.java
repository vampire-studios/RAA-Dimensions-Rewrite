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
import net.minecraft.world.level.block.RotatedPillarBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.ChunkGenerator;
import net.minecraft.world.level.levelgen.feature.Feature;

import static net.vampirestudios.geogenesis_dimensions.GeogenesisDimensions.modId;

/**
 * Giant Seabed Leviathan Fossil: a curved spine and arching ribcage of bone blocks
 * half-buried in dry seabeds, salt flats, ash barrens, and abyssal ocean floors.
 */
public record SeabedFossilFeature(Identifier stone) implements Feature {

	public static final Identifier TYPE_ID = modId("seabed_fossil");

	public static final MapCodec<SeabedFossilFeature> CODEC = RecordCodecBuilder.mapCodec(instance -> instance.group(
			Identifier.CODEC.fieldOf("stone").forGetter(SeabedFossilFeature::stone)
	).apply(instance, SeabedFossilFeature::new));

	public static void register() {
		Registry.register(BuiltInRegistries.FEATURE_TYPE, TYPE_ID, CODEC);
	}

	@Override
	public MapCodec<SeabedFossilFeature> codec() {
		return CODEC;
	}

	@Override
	public boolean place(WorldGenLevel level, ChunkGenerator generator, RandomSource random, BlockPos origin) {
		BlockState below = level.getBlockState(origin.below());
		if (below.isAir()) return false;

		boolean alongX = random.nextBoolean();
		Direction.Axis spineAxis = alongX ? Direction.Axis.X : Direction.Axis.Z;
		Direction.Axis ribAxis = alongX ? Direction.Axis.Z : Direction.Axis.X;

		BlockState spineBone = Blocks.BONE_BLOCK.defaultBlockState().setValue(RotatedPillarBlock.AXIS, spineAxis);
		BlockState verticalBone = Blocks.BONE_BLOCK.defaultBlockState().setValue(RotatedPillarBlock.AXIS, Direction.Axis.Y);
		BlockState ribTopBone = Blocks.BONE_BLOCK.defaultBlockState().setValue(RotatedPillarBlock.AXIS, ribAxis);
		BlockState fossilStone = BuiltInRegistries.BLOCK.getValue(stone).defaultBlockState();

		int halfLen = 4 + random.nextInt(3);
		BlockPos.MutableBlockPos pos = new BlockPos.MutableBlockPos();

		for (int s = -halfLen; s <= halfLen; s++) {
			int spineX = origin.getX() + (alongX ? s : 0);
			int spineZ = origin.getZ() + (alongX ? 0 : s);
			// Spine embedded along the seabed floor
			pos.set(spineX, origin.getY() - 1, spineZ);
			setBlock(level, pos, random.nextInt(6) == 0 ? fossilStone : spineBone);

			// Arching rib pairs every 2 blocks
			if (Math.abs(s) % 2 == 0) {
				double taper = 1.0 - (double) Math.abs(s) / (halfLen + 1);
				int ribWidth = Math.max(2, (int) Math.round(2 + taper * 2.5));
				int ribHeight = Math.max(2, (int) Math.round(2 + taper * 3.0));

				for (int side : new int[] {-1, 1}) {
					// Occasional broken rib for ancient weathered silhouette
					if (random.nextInt(7) == 0) continue;
					for (int step = 0; step <= ribHeight; step++) {
						double t = (double) step / ribHeight;
						int lateral = side * (int) Math.round(Math.sin(t * Math.PI * 0.72) * ribWidth);
						int rx = spineX + (alongX ? 0 : lateral);
						int rz = spineZ + (alongX ? lateral : 0);
						pos.set(rx, origin.getY() + step, rz);
						BlockState bone = step == ribHeight ? ribTopBone : verticalBone;
						setBlock(level, pos, bone);
					}
				}
			}
		}
		return true;
	}
}
