package net.hellheim.aerogel.mixin.world.level.block;

import java.util.function.IntSupplier;

import org.checkerframework.checker.nullness.qual.Nullable;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Constant;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.ModifyConstant;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.common.util.DataUtil;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;

import net.bytebuddy.jar.asm.Opcodes;
import net.hellheim.aerogel.bridge.BlockPropertiesBridge;
import net.hellheim.aerogel.bridge.ScaffoldingBlockBridge;
import net.hellheim.aerogel.common.util.BlockTypeUtil;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.ScaffoldingBlock;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.IntegerProperty;

@Mixin(ScaffoldingBlock.class)
public abstract class ScaffoldingBlockMixin implements ScaffoldingBlockBridge {

    @Unique private @Nullable IntegerProperty aerogel$distanceProperty;
    @Unique private int aerogel$maxDistance = -1;

    @Inject(
            method = "<init>",
            at = @At(
                    value = "INVOKE",
                    target = "Lnet/minecraft/world/level/block/state/StateDefinition;any()Lnet/minecraft/world/level/block/state/StateHolder;",
                    unsafe = true
            )
    )
    private void aerogel$setDistanceData(final BlockBehaviour.Properties properties, final CallbackInfo ci) {
        final var data = ((BlockPropertiesBridge) properties).aerogel$bridge$getData();
        if (data != null) {
            this.aerogel$distanceProperty = (IntegerProperty) (Object) data.properties().stream()
                    .filter(BlockTypeUtil.SCAFFOLDING_DISTANCE_PROPERTY_FILTER)
                    .findAny()
                    .orElseThrow();
            this.aerogel$maxDistance = DataUtil.maxi(this.aerogel$distanceProperty);
        }
    }

    @ModifyConstant(
            method = {
                    "<init>",
                    "tick",
                    "canSurvive"
            },
            constant = @Constant(intValue = ScaffoldingBlock.STABILITY_MAX_DISTANCE)
    )
    private int aerogel$useCustomMaxDistance(final int constant) {
        return this.aerogel$maxDistance == -1 ? constant : this.aerogel$maxDistance;
    }

    @WrapOperation(
            method = {
                    "<init>",
                    "createBlockStateDefinition",
                    "getStateForPlacement",
                    "tick",
                    "getCollisionShape"
            },
            at = @At(
                    value = "FIELD",
                    target = "Lnet/minecraft/world/level/block/ScaffoldingBlock;DISTANCE:Lnet/minecraft/world/level/block/state/properties/IntegerProperty;",
                    opcode = Opcodes.GETSTATIC
            )
    )
    private IntegerProperty aerogel$useCustomDistanceProperty(final Operation<IntegerProperty> original) {
        return this.aerogel$distanceProperty == null ? original.call() : this.aerogel$distanceProperty;
    }

    @WrapOperation(
            method = {
                    "getStateForPlacement",
                    "tick",
                    "canSurvive"
            },
            at = @At(
                    value = "INVOKE",
                    target = "Lnet/minecraft/world/level/block/ScaffoldingBlock;getDistance(Lnet/minecraft/world/level/BlockGetter;Lnet/minecraft/core/BlockPos;)I"
            )
    )
    private int aerogel$useCustomDistanceCalculator(
            final BlockGetter getter, final BlockPos pos, final Operation<Integer> original
    ) {
        return this.aerogel$bridge$getDistance(getter, pos, () -> original.call(getter, pos));
    }

    @Override
    public int aerogel$bridge$getMaxDistance() {
        return this.aerogel$maxDistance;
    }

    // Copied from ScaffoldingBlock#getDistance
    @Override
    public int aerogel$bridge$getDistance(
            final BlockGetter getter, final BlockPos pos, final IntSupplier original
    ) {
        if (this.aerogel$distanceProperty == null) {
            return original.getAsInt();
        }

        BlockPos.MutableBlockPos blockpos$mutableblockpos = pos.mutable().move(Direction.DOWN);
        BlockState blockstate = getter.getBlockState(blockpos$mutableblockpos);
        int i = this.aerogel$maxDistance;
        if (blockstate.is((Block) (Object) this)) {
            i = blockstate.getValue(this.aerogel$distanceProperty);
        } else if (blockstate.isFaceSturdy(getter, blockpos$mutableblockpos, Direction.UP)) {
            return 0;
        }

        for (Direction direction : Direction.Plane.HORIZONTAL) {
            BlockState blockstate1 = getter.getBlockState(blockpos$mutableblockpos.setWithOffset(pos, direction));
            if (blockstate1.is((Block) (Object) this)) {
                i = Math.min(i, blockstate1.getValue(this.aerogel$distanceProperty) + 1);
                if (i == 1) {
                    break;
                }
            }
        }

        return i;
    }
}
