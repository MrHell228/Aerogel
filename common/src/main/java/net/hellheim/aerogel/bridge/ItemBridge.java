package net.hellheim.aerogel.bridge;

import net.hellheim.aerogel.common.util.ItemTypeUtil;
import net.hellheim.aerogel.custom.behaviour.BehaviourCallbackHolderLogic;
import net.hellheim.aerogel.custom.type.item.ItemTypeExtension;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.item.Item;
import org.checkerframework.checker.nullness.qual.Nullable;

public interface ItemBridge {

    ItemTypeUtil.@Nullable AdditionalData aerogel$bridge$getData();

    ResourceKey<Item> aerogel$bridge$id();
    
    void aerogel$bridge$set(BehaviourCallbackHolderLogic<ItemTypeExtension> callbacks);
}
