package net.hellheim.aerogel.bridge;

import net.hellheim.aerogel.common.util.ItemTypeUtil;

import org.checkerframework.checker.nullness.qual.Nullable;

public interface ItemPropertiesBridge {

    void aerogel$bridge$applyData(ItemTypeUtil.AdditionalData data);

    ItemTypeUtil.@Nullable AdditionalData aerogel$bridge$getData();
}
