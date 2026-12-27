package net.hellheim.aerogel.bridge;

import java.util.List;

import org.checkerframework.checker.nullness.qual.Nullable;
import org.spongepowered.api.entity.Entity;

import net.hellheim.aerogel.common.util.EntityTypeUtil;
import net.hellheim.aerogel.custom.behavior.BehaviorCallbackHolderLogic;
import net.hellheim.aerogel.custom.type.entity.EntityTypeExtension;
import net.hellheim.aerogel.custom.type.entity.model.type.EntityModel;

public interface EntityTypeBridge extends EntityTypeExtension {

    EntityTypeUtil.@Nullable AdditionalData aerogel$bridge$getData();

    void aerogel$bridge$setData(EntityTypeUtil.AdditionalData data);

    void aerogel$bridge$setDisplay(List<EntityModel.Configured<?>> display);

    void aerogel$bridge$setCallbacks(BehaviorCallbackHolderLogic<Entity> callbacks);
}
