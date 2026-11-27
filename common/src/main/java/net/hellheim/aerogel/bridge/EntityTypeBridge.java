package net.hellheim.aerogel.bridge;

import net.hellheim.aerogel.common.util.EntityTypeUtil;
import net.hellheim.aerogel.custom.behaviour.BehaviourCallbackHolderLogic;
import net.hellheim.aerogel.custom.type.entity.EntityDisplayType;

import java.util.List;

import org.checkerframework.checker.nullness.qual.Nullable;
import org.spongepowered.api.entity.Entity;

public interface EntityTypeBridge {

    EntityTypeUtil.@Nullable AdditionalData aerogel$bridge$getData();

    void aerogel$bridge$setData(EntityTypeUtil.AdditionalData data);

    void aerogel$bridge$setDisplay(List<EntityDisplayType> display);

    void aerogel$bridge$setCallbacks(BehaviourCallbackHolderLogic<Entity> callbacks);
}
