package net.hellheim.aerogel.mixin.world;

import org.spongepowered.asm.mixin.Mixin;

import net.hellheim.aerogel.custom.behavior.util.InteractionResult;

@Mixin(net.minecraft.world.InteractionResult.class)
public interface InteractionResultMixin extends InteractionResult {
}
