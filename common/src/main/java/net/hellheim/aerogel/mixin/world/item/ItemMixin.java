package net.hellheim.aerogel.mixin.world.item;

import java.util.Objects;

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

import net.hellheim.aerogel.bridge.FakeableNetworkValueBridge;
import net.hellheim.aerogel.bridge.ItemBridge;
import net.hellheim.aerogel.bridge.ItemPropertiesBridge;
import net.hellheim.aerogel.common.util.ItemTypeUtil;
import net.hellheim.aerogel.custom.behavior.Behavior;
import net.hellheim.aerogel.custom.behavior.BehaviorArgs;
import net.hellheim.aerogel.custom.behavior.BehaviorCallback;
import net.hellheim.aerogel.custom.behavior.BehaviorCallbackHolder;
import net.hellheim.aerogel.custom.behavior.BehaviorCallbackHolderLogic;
import net.hellheim.aerogel.custom.behavior.BehaviorCallbackHolderProxy;
import net.hellheim.aerogel.custom.behavior.BehaviorLayer;
import net.hellheim.aerogel.custom.behavior.BehaviorType;
import net.hellheim.aerogel.custom.type.item.ItemTypeExtension;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.item.Item;

@Mixin(Item.class)
public abstract class ItemMixin implements
		ItemBridge,
		FakeableNetworkValueBridge,
		ItemTypeExtension,
        BehaviorCallbackHolderProxy<ItemTypeExtension> {
    
    @Unique private static final BehaviorCallbackHolderLogic<ItemTypeExtension> AEROGEL$EMPTY_HOLDER = BehaviorCallbackHolderLogic.immutable();
    
    @Shadow @Final @org.spongepowered.asm.mixin.Mutable protected String descriptionId;
    
    private @Unique ItemTypeUtil.@Nullable AdditionalData aerogel$data;
    private @Unique @MonotonicNonNull ResourceKey<Item> aerogel$id;
    private @Unique @MonotonicNonNull BehaviorCallbackHolderLogic<ItemTypeExtension> aerogel$callbacks;
    
    @Override
    public ItemType owner() {
        return (ItemType) this;
    }
    
    @Override
    public BehaviorCallbackHolder<ItemTypeExtension> getAsBehaviorCallbackHolder() {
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
    public void aerogel$bridge$set(final BehaviorCallbackHolderLogic<ItemTypeExtension> callbacks) {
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
    
    // Behavior modifying
    
    @Unique
    protected <R, A extends BehaviorArgs> @Nullable BehaviorCallback<ItemTypeExtension, R, A> aerogel$impl$callback(
            final BehaviorType<? extends Behavior<R, A>> type
    ) {
        return this.aerogel$callbacks == null ? null : this.aerogel$callbacks.callbackOrNull(BehaviorLayer.TOP, type);
    }
}
