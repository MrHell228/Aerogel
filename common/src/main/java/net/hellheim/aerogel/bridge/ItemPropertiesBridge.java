package net.hellheim.aerogel.bridge;

import org.checkerframework.checker.nullness.qual.Nullable;

import net.hellheim.aerogel.common.util.ItemTypeUtil;

public interface ItemPropertiesBridge {

    void aerogel$bridge$applyData(ItemTypeUtil.AdditionalData data);

    ItemTypeUtil.@Nullable AdditionalData aerogel$bridge$getData();
}
