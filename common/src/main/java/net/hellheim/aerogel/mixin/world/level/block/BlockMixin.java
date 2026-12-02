package net.hellheim.aerogel.mixin.world.level.block;

import org.checkerframework.checker.nullness.qual.Nullable;
import org.spongepowered.api.state.StateProperty;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.ModifyVariable;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;

import net.bytebuddy.jar.asm.Opcodes;
import net.hellheim.aerogel.bridge.BlockPropertiesBridge;
import net.hellheim.aerogel.bridge.BlockStateBaseBridge;
import net.hellheim.aerogel.bridge.FakeableNetworkValueBridge;
import net.hellheim.aerogel.common.util.BlockTypeUtil;
import net.hellheim.aerogel.common.util.Converter;
import net.hellheim.aerogel.common.util.NetworkUtil;
import net.hellheim.aerogel.mixin.core.MappedRegistryAccessor;
import net.hellheim.aerogel.resourcepack.block.StatePropertyValue;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.Property;

@Mixin(Block.class)
public abstract class BlockMixin implements FakeableNetworkValueBridge {

    @Shadow @Final protected StateDefinition<Block, BlockState> stateDefinition;
    @Shadow @Nullable private Item item;

    @Unique private BlockTypeUtil.@Nullable AdditionalData aerogel$data;
    @Unique private boolean aerogel$blockItemVerified = false;

    @Override
    public @Nullable Object aerogel$bridge$asNetworkValue() {
        return this.aerogel$data == null ? null : this.aerogel$data.networkType();
    }

    @ModifyVariable(
            method = "getId",
            at = @At("HEAD"),
            argsOnly = true
    )
    private static BlockState aerogel$useNetworkBlockState(final BlockState value) {
        return FakeableNetworkValueBridge.asNetworkValue(value);
    }

    @Inject(
            method = "<init>",
            at = @At(
                    value = "INVOKE",
                    target = "Lnet/minecraft/world/level/block/Block;createBlockStateDefinition(Lnet/minecraft/world/level/block/state/StateDefinition$Builder;)V",
                    unsafe = true
            )
    )
    private void aerogel$setData(final BlockBehaviour.Properties properties, final CallbackInfo ci) {
        this.aerogel$data = ((BlockPropertiesBridge) properties).aerogel$bridge$getData();
    }

    @WrapOperation(
            method = "<init>",
            at = @At(
                    value = "INVOKE",
                    target = "Lnet/minecraft/world/level/block/Block;createBlockStateDefinition(Lnet/minecraft/world/level/block/state/StateDefinition$Builder;)V"
            )
    )
    private void aerogel$useCustomStateDefinition(
            final Block instance, final StateDefinition.Builder<Block, BlockState> builder,
            final Operation<Void> original
    ) {
        if (this.aerogel$data == null) {
            original.call(instance, builder);
        } else {
            for (final StateProperty<?> property : this.aerogel$data.properties()) {
                builder.add(Converter.asVanilla(property));
            }
        }
    }

    @Inject(
            method = "<init>",
            at = @At(
                    value = "FIELD",
                    target = "Lnet/minecraft/world/level/block/Block;stateDefinition:Lnet/minecraft/world/level/block/state/StateDefinition;",
                    opcode = Opcodes.PUTFIELD,
                    shift = At.Shift.AFTER,
                    unsafe = true
            )
    )
    private void aerogel$setBaseNetworkStates(final BlockBehaviour.Properties properties, final CallbackInfo ci) {
        if (this.aerogel$data != null) {
            this.stateDefinition.getPossibleStates().forEach(state ->
                    ((BlockStateBaseBridge) state).aerogel$bridge$setNetworkState(
                            Converter.asVanilla(BlockTypeUtil.DEFAULT_STATE.get())));
        }
    }

    @WrapOperation(
            method = "registerDefaultState",
            at = @At(
                    value = "FIELD",
                    target = "Lnet/minecraft/world/level/block/Block;defaultBlockState:Lnet/minecraft/world/level/block/state/BlockState;",
                    opcode = Opcodes.PUTFIELD
            )
    )
    private void aerogel$useCustomDefaultState(
            final Block instance, final BlockState value,
            final Operation<Void> original
    ) {
        if (this.aerogel$data == null || this.aerogel$data.defaultProperties().isEmpty()) {
            original.call(instance, value);
        } else {
            BlockState result = this.stateDefinition.any();
            for (final StatePropertyValue<?> property : this.aerogel$data.defaultProperties()) {
                result = BlockMixin.aerogel$impl$setProperty(result, Converter.asVanilla(property));
            }
            original.call(instance, result);
        }
    }

    @Inject(method = "asItem", at = @At("RETURN"))
    private void aerogel$doubleCheckBlockItem(final CallbackInfoReturnable<Item> cir) {
        if (this.aerogel$blockItemVerified) {
            return;
        }

        if (this.item == Items.AIR) {
            if (((MappedRegistryAccessor) BuiltInRegistries.ITEM).accessor$frozen()) {
                this.item = Item.byBlock((Block) (Object) this);
                this.aerogel$blockItemVerified = true;
            }
        } else {
            this.aerogel$blockItemVerified = true;
        }
    }

    @WrapOperation(
            method = "spawnDestroyParticles",
            at = @At(
                    value = "INVOKE",
                    target = "Lnet/minecraft/world/level/block/Block;getId(Lnet/minecraft/world/level/block/state/BlockState;)I"
            )
    )
    private int aerogel$handleDestroyEffects(final BlockState state, final Operation<Integer> original) {
        // special handling for ServerLevelMixin
        return NetworkUtil.getBlockStateId(state);
    }

    private static <T extends Comparable<T>> BlockState aerogel$impl$setProperty(
            final BlockState state, final Property.Value<T> property
    ) {
        return state.setValue(property.property(), property.value());
    }
}
