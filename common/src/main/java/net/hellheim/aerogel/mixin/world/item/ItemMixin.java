package net.hellheim.aerogel.mixin.world.item;

import net.hellheim.aerogel.bridge.FakeableNetworkValueBridge;
import net.hellheim.aerogel.bridge.ItemBridge;
import net.hellheim.aerogel.bridge.ItemPropertiesBridge;
import net.hellheim.aerogel.common.util.ItemTypeUtil;
import net.hellheim.aerogel.custom.behaviour.Behaviour;
import net.hellheim.aerogel.custom.behaviour.BehaviourArgs;
import net.hellheim.aerogel.custom.behaviour.BehaviourCallback;
import net.hellheim.aerogel.custom.behaviour.BehaviourCallbackHolder;
import net.hellheim.aerogel.custom.behaviour.BehaviourCallbackHolderLogic;
import net.hellheim.aerogel.custom.behaviour.BehaviourCallbackHolderProxy;
import net.hellheim.aerogel.custom.behaviour.BehaviourLayer;
import net.hellheim.aerogel.custom.behaviour.BehaviourType;
import net.hellheim.aerogel.custom.type.item.ItemTypeExtension;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.item.Item;
import org.checkerframework.checker.nullness.qual.MonotonicNonNull;
import org.checkerframework.checker.nullness.qual.Nullable;
import org.spongepowered.api.item.ItemType;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import java.util.Objects;

@Mixin(Item.class)
public abstract class ItemMixin implements
		ItemBridge,
		FakeableNetworkValueBridge,
		ItemTypeExtension,
		BehaviourCallbackHolderProxy<ItemTypeExtension> {

    @Unique private static final BehaviourCallbackHolderLogic<ItemTypeExtension> AEROGEL$EMPTY_HOLDER = BehaviourCallbackHolderLogic.immutable();

    @Shadow @Final @org.spongepowered.asm.mixin.Mutable protected String descriptionId;

    private @Unique ItemTypeUtil.@Nullable AdditionalData aerogel$data;
    private @Unique @MonotonicNonNull ResourceKey<Item> aerogel$id;
    private @Unique @MonotonicNonNull BehaviourCallbackHolderLogic<ItemTypeExtension> aerogel$callbacks;

    @Override
    public ItemType owner() {
    	return (ItemType) this;
    }
    
    @Override
    public BehaviourCallbackHolder<ItemTypeExtension> getAsBehaviourCallbackHolder() {
        return this.aerogel$callbacks == null ? AEROGEL$EMPTY_HOLDER : this.aerogel$callbacks;
    }
    
    @Override
    public ItemTypeUtil.@Nullable AdditionalData aerogel$bridge$getData() {
        return this.aerogel$data;
    }

    @Override
    public @Nullable Object aerogel$bridge$asNetworkValue() {
        return this.aerogel$data == null ? null : this.aerogel$data.networkType();
    }

    @Override
    public ResourceKey<Item> aerogel$bridge$id() {
        return this.aerogel$id;
    }

    @Override
    public void aerogel$bridge$set(final BehaviourCallbackHolderLogic<ItemTypeExtension> callbacks) {
        this.aerogel$callbacks = Objects.requireNonNull(callbacks, "callbacks").asImmutable();
    }

    @Inject(
            method = "<init>",
            at = @At(
                    value = "CTOR_HEAD",
                    unsafe = true
            )
    )
    private void aerogel$applyData(
            final Item.Properties properties, final CallbackInfo ci
    ) {
        this.aerogel$data = ((ItemPropertiesBridge) properties).aerogel$bridge$getData();
        if (this.aerogel$data == null) {
            this.aerogel$id = ((Item_PropertiesAccessor) properties).invoker$itemIdOrThrow();
        } else {
            properties.setId(((ItemBridge) this.aerogel$data.networkType()).aerogel$bridge$id());
            this.aerogel$id = this.aerogel$data.id();
        }
    }

    @Inject(
            method = "<init>",
            at = @At(
                    value = "INVOKE",
                    target = "Lnet/minecraft/world/item/Item$Properties;itemIdOrThrow()Lnet/minecraft/resources/ResourceKey;",
                    unsafe = true
            )
    )
    private void aerogel$useCorrectIdForRegisteringComponentInitializer(
            final Item.Properties properties, final CallbackInfo ci
    ) {
        if (this.aerogel$data != null) {
            properties.setId(this.aerogel$id);
            this.descriptionId = ((Item_PropertiesAccessor) properties).invoker$effectiveDescriptionId();
        }
    }

    // Behaviour modifying

    @Unique
    protected <R, A extends BehaviourArgs> @Nullable BehaviourCallback<ItemTypeExtension, R, A> aerogel$impl$callback(
            final BehaviourType<? extends Behaviour<R, A>> type
    ) {
        return this.aerogel$callbacks == null ? null : this.aerogel$callbacks.callbackOrNull(BehaviourLayer.TOP, type);
    }
}
