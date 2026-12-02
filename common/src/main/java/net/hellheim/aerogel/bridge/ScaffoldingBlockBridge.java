package net.hellheim.aerogel.bridge;

import java.util.function.IntSupplier;

import net.minecraft.core.BlockPos;
import net.minecraft.world.level.BlockGetter;

public interface ScaffoldingBlockBridge {

    int aerogel$bridge$getMaxDistance();

    int aerogel$bridge$getDistance(BlockGetter getter, BlockPos pos, IntSupplier original);
}
