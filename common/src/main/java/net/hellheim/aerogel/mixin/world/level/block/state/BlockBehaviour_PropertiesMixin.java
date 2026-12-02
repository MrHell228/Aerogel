package net.hellheim.aerogel.mixin.world.level.block.state;

import org.checkerframework.checker.nullness.qual.Nullable;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;

import net.hellheim.aerogel.bridge.BlockPropertiesBridge;
import net.hellheim.aerogel.common.util.BlockTypeUtil;
import net.minecraft.world.level.block.state.BlockBehaviour;

@Mixin(BlockBehaviour.Properties.class)
public class BlockBehaviour_PropertiesMixin implements BlockPropertiesBridge {

    private @Unique BlockTypeUtil.@Nullable AdditionalData aerogel$data;

    @Override
    public void aerogel$bridge$applyData(final BlockTypeUtil.AdditionalData data) {
        this.aerogel$data = data;
    }

    @Override
    public BlockTypeUtil.@Nullable AdditionalData aerogel$bridge$getData() {
        return this.aerogel$data;
    }
}
