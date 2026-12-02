package net.hellheim.aerogel.mixin.network.codec;

import java.util.function.Function;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyVariable;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.mojang.serialization.Codec;

import net.hellheim.aerogel.bridge.FakeableNetworkValueBridge;
import net.hellheim.aerogel.bridge.RegistryBridge;
import net.hellheim.aerogel.common.util.NetworkComponentSanitizer;
import net.hellheim.aerogel.common.util.NetworkUtil;
import net.minecraft.core.Holder;
import net.minecraft.core.IdMap;
import net.minecraft.core.Registry;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.ComponentSerialization;
import net.minecraft.network.chat.Style;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.resources.ResourceKey;

@SuppressWarnings("unchecked")
@Mixin(ByteBufCodecs.class)
public interface ByteBufCodecsMixin {

    @ModifyVariable(
            method = {
                    "fromCodec(Lcom/mojang/serialization/Codec;Ljava/util/function/Supplier;)Lnet/minecraft/network/codec/StreamCodec;",
                    "fromCodecWithRegistries(Lcom/mojang/serialization/Codec;Ljava/util/function/Supplier;)Lnet/minecraft/network/codec/StreamCodec;"
            },
            at = @At("HEAD"),
            argsOnly = true
    )
    private static <T> Codec<T> aerogel$adjustCodecBasedStreamCodecs(final Codec<T> codec) {
        return Codec.lazyInitialized(() -> {
            if (codec == Style.Serializer.CODEC) {
                return (Codec<T>) ((Codec<Style>) codec).xmap(
                        Function.identity(),
                        NetworkComponentSanitizer::style);
            } else if (codec == ComponentSerialization.CODEC) {
                return (Codec<T>) ((Codec<Component>) codec).xmap(
                        Function.identity(),
                        NetworkComponentSanitizer::component);
            } else {
                return codec;
            }
        });
    }

    @ModifyVariable(
            method = "idMapper(Lnet/minecraft/core/IdMap;)Lnet/minecraft/network/codec/StreamCodec;",
            at = @At("HEAD"),
            argsOnly = true
    )
    private static <T> IdMap<T> aerogel$adjustBlockStateIdMap(final IdMap<T> map) {
        return NetworkUtil.isBlockStateRegistry(map)
                ? NetworkUtil.idMap(map, FakeableNetworkValueBridge::asNetworkValue)
                : map;
    }

    @WrapOperation(
            method = "registry(Lnet/minecraft/resources/ResourceKey;)Lnet/minecraft/network/codec/StreamCodec;",
            at = @At(
                    value = "INVOKE",
                    target = "Lnet/minecraft/network/codec/ByteBufCodecs;registry(Lnet/minecraft/resources/ResourceKey;Ljava/util/function/Function;)Lnet/minecraft/network/codec/StreamCodec;"
            )
    )
    private static <T> StreamCodec<RegistryFriendlyByteBuf, T> aerogel$adjustRegistryValueIdMap(
            final ResourceKey<? extends Registry<T>> registryKey,
            final Function<Registry<T>, IdMap<T>> idGetter,
            final Operation<StreamCodec<RegistryFriendlyByteBuf, T>> original
    ) {
        return original.call(registryKey, (Function<Registry<T>, IdMap<T>>) registry ->
                ((RegistryBridge<T>) registry).aerogel$bridge$asNetworkValueIdMap(idGetter));
    }

    @WrapOperation(
            method = "holderRegistry",
            at = @At(
                    value = "INVOKE",
                    target = "Lnet/minecraft/network/codec/ByteBufCodecs;registry(Lnet/minecraft/resources/ResourceKey;Ljava/util/function/Function;)Lnet/minecraft/network/codec/StreamCodec;"
            )
    )
    private static <T> StreamCodec<RegistryFriendlyByteBuf, Holder<T>> aerogel$adjustRegistryHolderIdMap(
            final ResourceKey<? extends Registry<T>> registryKey,
            final Function<Registry<T>, IdMap<Holder<T>>> idGetter,
            final Operation<StreamCodec<RegistryFriendlyByteBuf, Holder<T>>> original
    ) {
        return original.call(registryKey, (Function<Registry<T>, IdMap<Holder<T>>>) registry ->
                ((RegistryBridge<T>) registry).aerogel$bridge$asNetworkHolderIdMap(idGetter));
    }
}
