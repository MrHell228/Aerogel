package net.hellheim.aerogel.mixin.world.item;

import org.checkerframework.checker.nullness.qual.Nullable;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;

import net.hellheim.aerogel.bridge.ItemPropertiesBridge;
import net.hellheim.aerogel.common.util.ItemTypeUtil;
import net.minecraft.world.item.Item;

@Mixin(Item.Properties.class)
public abstract class Item_PropertiesMixin implements ItemPropertiesBridge {

    private @Unique ItemTypeUtil.@Nullable AdditionalData aerogel$data;

    @Override
    public void aerogel$bridge$applyData(final ItemTypeUtil.AdditionalData data) {
        this.aerogel$data = data;
    }

    @Override
    public ItemTypeUtil.@Nullable AdditionalData aerogel$bridge$getData() {
        return this.aerogel$data;
    }
}
