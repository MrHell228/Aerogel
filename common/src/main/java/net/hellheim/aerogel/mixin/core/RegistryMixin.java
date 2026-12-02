package net.hellheim.aerogel.mixin.core;

import org.spongepowered.asm.mixin.Mixin;

import net.hellheim.aerogel.bridge.RegistryBridge;
import net.minecraft.core.Registry;

@Mixin(Registry.class)
public interface RegistryMixin<T> extends RegistryBridge<T> {
}
