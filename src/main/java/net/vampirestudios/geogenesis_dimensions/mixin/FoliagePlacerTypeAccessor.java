package net.vampirestudios.geogenesis_dimensions.mixin;

import com.mojang.serialization.MapCodec;
import net.minecraft.world.level.levelgen.feature.foliageplacers.FoliagePlacer;
import net.minecraft.world.level.levelgen.feature.foliageplacers.FoliagePlacerType;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Invoker;

/** Exposes the private {@link FoliagePlacerType} constructor so the mod can register its own foliage placers. */
@Mixin(FoliagePlacerType.class)
public interface FoliagePlacerTypeAccessor {
	@Invoker("<init>")
	static <P extends FoliagePlacer> FoliagePlacerType<P> geogenesis_dimensions$create(MapCodec<P> codec) {
		throw new AssertionError("Mixin invoker was not applied");
	}
}
