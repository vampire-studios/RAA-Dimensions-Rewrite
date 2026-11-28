package net.vampirestudios.geogenesis_dimensions.mixin;

import com.mojang.serialization.MapCodec;
import net.minecraft.world.level.levelgen.feature.trunkplacers.TrunkPlacer;
import net.minecraft.world.level.levelgen.feature.trunkplacers.TrunkPlacerType;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Invoker;

/** Exposes the private {@link TrunkPlacerType} constructor so the mod can register its own trunk placers. */
@Mixin(TrunkPlacerType.class)
public interface TrunkPlacerTypeAccessor {
	@Invoker("<init>")
	static <P extends TrunkPlacer> TrunkPlacerType<P> geogenesis_dimensions$create(MapCodec<P> codec) {
		throw new AssertionError("Mixin invoker was not applied");
	}
}
