package net.hellheim.spongetools.mixin.world.item;

import net.hellheim.spongetools.bridge.FakeableNetworkValueBridge;
import net.hellheim.spongetools.bridge.ItemBridge;
import net.hellheim.spongetools.bridge.ItemPropertiesBridge;
import net.hellheim.spongetools.common.util.ItemTypeUtil;
import net.hellheim.spongetools.custom.behaviour.Behaviour;
import net.hellheim.spongetools.custom.behaviour.BehaviourArgs;
import net.hellheim.spongetools.custom.behaviour.BehaviourCallback;
import net.hellheim.spongetools.custom.behaviour.BehaviourCallbackHolder;
import net.hellheim.spongetools.custom.behaviour.BehaviourCallbackHolderLogic;
import net.hellheim.spongetools.custom.behaviour.BehaviourCallbackHolderProxy;
import net.hellheim.spongetools.custom.behaviour.BehaviourLayer;
import net.hellheim.spongetools.custom.behaviour.BehaviourType;
import net.hellheim.spongetools.custom.type.item.ItemTypeExtension;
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

    @Unique private static final BehaviourCallbackHolderLogic<ItemTypeExtension> SPONGETOOLS$EMPTY_HOLDER = BehaviourCallbackHolderLogic.immutable();

    @Shadow @Final @org.spongepowered.asm.mixin.Mutable protected String descriptionId;

    private @Unique ItemTypeUtil.@Nullable AdditionalData spongetools$data;
    private @Unique @MonotonicNonNull ResourceKey<Item> spongetools$id;
    private @Unique @MonotonicNonNull BehaviourCallbackHolderLogic<ItemTypeExtension> spongetools$callbacks;

    @Override
    public ItemType owner() {
    	return (ItemType) this;
    }
    
    @Override
    public BehaviourCallbackHolder<ItemTypeExtension> getAsBehaviourCallbackHolder() {
        return this.spongetools$callbacks == null ? SPONGETOOLS$EMPTY_HOLDER : this.spongetools$callbacks;
    }
    
    @Override
    public ItemTypeUtil.@Nullable AdditionalData spongetools$bridge$getData() {
        return this.spongetools$data;
    }

    @Override
    public @Nullable Object spongetools$bridge$asNetworkValue() {
        return this.spongetools$data == null ? null : this.spongetools$data.networkType();
    }

    @Override
    public ResourceKey<Item> spongetools$bridge$id() {
        return this.spongetools$id;
    }

    @Override
    public void spongetools$bridge$set(final BehaviourCallbackHolderLogic<ItemTypeExtension> callbacks) {
        this.spongetools$callbacks = Objects.requireNonNull(callbacks, "callbacks").asImmutable();
    }

    @Inject(
            method = "<init>",
            at = @At(
                    value = "CTOR_HEAD",
                    unsafe = true
            )
    )
    private void spongetools$applyData(
            final Item.Properties properties, final CallbackInfo ci
    ) {
        this.spongetools$data = ((ItemPropertiesBridge) properties).spongetools$bridge$getData();
        if (this.spongetools$data == null) {
            this.spongetools$id = ((Item_PropertiesAccessor) properties).invoker$itemIdOrThrow();
        } else {
            properties.setId(((ItemBridge) this.spongetools$data.networkType()).spongetools$bridge$id());
            this.spongetools$id = this.spongetools$data.id();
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
    private void spongetools$useCorrectIdForRegisteringComponentInitializer(
            final Item.Properties properties, final CallbackInfo ci
    ) {
        if (this.spongetools$data != null) {
            properties.setId(this.spongetools$id);
            this.descriptionId = ((Item_PropertiesAccessor) properties).invoker$effectiveDescriptionId();
        }
    }

    // Behaviour modifying

    @Unique
    protected <R, A extends BehaviourArgs> @Nullable BehaviourCallback<ItemTypeExtension, R, A> spongetools$impl$callback(
            final BehaviourType<? extends Behaviour<R, A>> type
    ) {
        return this.spongetools$callbacks == null ? null : this.spongetools$callbacks.callbackOrNull(BehaviourLayer.TOP, type);
    }
}
