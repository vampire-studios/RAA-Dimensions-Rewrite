package net.vampirestudios.geogenesis_dimensions.mixin;

import com.mojang.serialization.MapCodec;
import net.minecraft.world.level.levelgen.feature.treedecorators.TreeDecorator;
import net.minecraft.world.level.levelgen.feature.treedecorators.TreeDecoratorType;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Invoker;

/** Exposes the private {@link TreeDecoratorType} constructor so the mod can register its own tree decorators. */
@Mixin(TreeDecoratorType.class)
public interface TreeDecoratorTypeAccessor {
	@Invoker("<init>")
	static <P extends TreeDecorator> TreeDecoratorType<P> geogenesis_dimensions$create(MapCodec<P> codec) {
		throw new AssertionError("Mixin invoker was not applied");
	}
}
