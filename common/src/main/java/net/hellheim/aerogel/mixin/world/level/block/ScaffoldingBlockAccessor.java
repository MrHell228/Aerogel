package net.hellheim.aerogel.mixin.world.level.block;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Invoker;

import net.minecraft.world.level.block.ScaffoldingBlock;
import net.minecraft.world.level.block.state.BlockBehaviour;

@Mixin(ScaffoldingBlock.class)
public interface ScaffoldingBlockAccessor {

    @Invoker("<init>") static ScaffoldingBlock invoker$init(final BlockBehaviour.Properties properties) {
        throw new IllegalStateException();
    }
}
