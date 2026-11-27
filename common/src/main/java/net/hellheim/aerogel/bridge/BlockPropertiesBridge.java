package net.hellheim.aerogel.bridge;

import org.checkerframework.checker.nullness.qual.Nullable;

import net.hellheim.aerogel.common.util.BlockTypeUtil;

public interface BlockPropertiesBridge {

    void aerogel$bridge$applyData(BlockTypeUtil.AdditionalData data);

    BlockTypeUtil.@Nullable AdditionalData aerogel$bridge$getData();
}
