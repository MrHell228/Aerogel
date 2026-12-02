package net.hellheim.aerogel.mixin.core;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

import net.minecraft.core.MappedRegistry;

@Mixin(MappedRegistry.class)
public interface MappedRegistryAccessor {

    @Accessor("frozen") boolean accessor$frozen();
}
