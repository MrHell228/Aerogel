package net.hellheim.aerogel.mixin.core;

import java.util.Map;
import java.util.function.Function;

import org.checkerframework.checker.nullness.qual.MonotonicNonNull;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;

import net.hellheim.aerogel.bridge.FakeableNetworkValueBridge;
import net.hellheim.aerogel.bridge.RegistryBridge;
import net.hellheim.aerogel.common.util.NetworkUtil;
import net.minecraft.core.Holder;
import net.minecraft.core.IdMap;
import net.minecraft.core.MappedRegistry;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceKey;

@Mixin(MappedRegistry.class)
public abstract class MappedRegistryMixin<T> implements RegistryBridge<T> {
    
    @Shadow @Final private ResourceKey<? extends Registry<T>> key;
    @Shadow @Final private Map<T, Holder.Reference<T>> byValue;
    
    private @Unique boolean aerogel$initNetworkValueIdMap = true;
    private @Unique boolean aerogel$initNetworkHolderIdMap = true;
    // Builtin registries are registered and filled only once so it should be fine to cache these.
    private @Unique @MonotonicNonNull IdMap<T> aerogel$networkValueIdMap = null;
    private @Unique @MonotonicNonNull IdMap<Holder<T>> aerogel$networkHolderIdMap = null;
    
    @Override
    public IdMap<T> aerogel$bridge$asNetworkValueIdMap(final Function<Registry<T>, IdMap<T>> original) {
        if (this.aerogel$initNetworkValueIdMap) {
            if (this.aerogel$impl$isBuiltinRegistry()) {
                this.aerogel$networkValueIdMap = NetworkUtil.idMap(
                        RegistryBridge.super.aerogel$bridge$asNetworkValueIdMap(original),
						FakeableNetworkValueBridge::asNetworkValue
                );
            }
            this.aerogel$initNetworkValueIdMap = false;
        }
        
        return this.aerogel$networkValueIdMap == null
                ? RegistryBridge.super.aerogel$bridge$asNetworkValueIdMap(original)
                : this.aerogel$networkValueIdMap;
    }
    
    @Override
    public IdMap<Holder<T>> aerogel$bridge$asNetworkHolderIdMap(final Function<Registry<T>, IdMap<Holder<T>>> original) {
        if (this.aerogel$initNetworkHolderIdMap) {
            if (this.aerogel$impl$isBuiltinRegistry()) {
                this.aerogel$networkHolderIdMap = NetworkUtil.idMap(
                        RegistryBridge.super.aerogel$bridge$asNetworkHolderIdMap(original),
                        (value) -> FakeableNetworkValueBridge.asNetworkHolder(value, this.byValue::get)
                );
            }
            this.aerogel$initNetworkHolderIdMap = false;
        }
        
        return this.aerogel$networkHolderIdMap == null
                ? RegistryBridge.super.aerogel$bridge$asNetworkHolderIdMap(original)
                : this.aerogel$networkHolderIdMap;
    }
    
    @Unique
    private boolean aerogel$impl$isBuiltinRegistry() {
        return BuiltInRegistries.REGISTRY.containsKey(this.key.identifier());
    }
}
