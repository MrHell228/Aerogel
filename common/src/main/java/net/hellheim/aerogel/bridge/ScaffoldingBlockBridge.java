package net.hellheim.aerogel.bridge;

import net.minecraft.core.BlockPos;
import net.minecraft.world.level.BlockGetter;

import java.util.function.IntSupplier;

public interface ScaffoldingBlockBridge {

    int aerogel$bridge$getMaxDistance();

    int aerogel$bridge$getDistance(BlockGetter getter, BlockPos pos, IntSupplier original);
}
