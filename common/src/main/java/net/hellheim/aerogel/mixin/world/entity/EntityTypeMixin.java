package net.hellheim.aerogel.mixin.world.entity;

import net.hellheim.aerogel.bridge.EntityTypeBridge;
import net.hellheim.aerogel.bridge.FakeableNetworkValueBridge;
import net.hellheim.aerogel.common.util.EntityTypeUtil;
import net.hellheim.aerogel.custom.behaviour.BehaviourCallbackHolder;
import net.hellheim.aerogel.custom.behaviour.BehaviourCallbackHolderLogic;
import net.hellheim.aerogel.custom.behaviour.BehaviourCallbackHolderProxy;
import net.hellheim.aerogel.custom.type.entity.EntityDisplayType;
import net.hellheim.aerogel.custom.type.entity.EntityTypeExtension;
import org.checkerframework.checker.nullness.qual.Nullable;
import org.spongepowered.api.entity.Entity;
import org.spongepowered.api.entity.EntityType;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;

import java.util.List;

@Mixin(net.minecraft.world.entity.EntityType.class)
public abstract class EntityTypeMixin implements
        EntityTypeBridge,
        FakeableNetworkValueBridge,
        EntityTypeExtension,
        BehaviourCallbackHolderProxy<Entity> {

    @Unique private EntityTypeUtil.@Nullable AdditionalData aerogel$data;
    @Unique private List<EntityDisplayType> aerogel$display = List.of();
    @Unique private BehaviourCallbackHolderLogic<Entity> aerogel$callbacks;

    @Override
    public EntityType<?> owner() {
        return (EntityType<?>) this;
    }

    @Override
    public List<EntityDisplayType> display() {
        return this.aerogel$display;
    }

    @Override
    public BehaviourCallbackHolder<Entity> getAsBehaviourCallbackHolder() {
        return this.aerogel$callbacks;
    }

    @Override
    public EntityTypeUtil.@Nullable AdditionalData aerogel$bridge$getData() {
        return this.aerogel$data;
    }

    @Override
    public void aerogel$bridge$setData(final EntityTypeUtil.AdditionalData data) {
        this.aerogel$data = data;
    }

    @Override
    public void aerogel$bridge$setDisplay(final List<EntityDisplayType> display) {
        this.aerogel$display = List.copyOf(display);
    }

    @Override
    public void aerogel$bridge$setCallbacks(final BehaviourCallbackHolderLogic<Entity> callbacks) {
        this.aerogel$callbacks = callbacks.asImmutable();
    }

    @Override
    public @Nullable Object aerogel$bridge$asNetworkValue() {
        return this.aerogel$data == null ? null : this.aerogel$data.networkType();
    }
}
