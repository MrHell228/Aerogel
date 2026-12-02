package net.hellheim.aerogel.bridge;

import org.checkerframework.checker.nullness.qual.Nullable;

import net.hellheim.aerogel.common.util.ItemTypeUtil;
import net.hellheim.aerogel.custom.behavior.BehaviorCallbackHolderLogic;
import net.hellheim.aerogel.custom.type.item.ItemTypeExtension;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.item.Item;

public interface ItemBridge {

    ItemTypeUtil.@Nullable AdditionalData aerogel$bridge$getData();

    ResourceKey<Item> aerogel$bridge$id();
    
    void aerogel$bridge$set(BehaviorCallbackHolderLogic<ItemTypeExtension> callbacks);
}
