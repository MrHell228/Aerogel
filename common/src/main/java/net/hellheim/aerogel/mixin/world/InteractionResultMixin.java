package net.hellheim.aerogel.mixin.world;

import net.hellheim.aerogel.custom.behavior.util.InteractionResult;
import org.spongepowered.asm.mixin.Mixin;

@Mixin(net.minecraft.world.InteractionResult.class)
public interface InteractionResultMixin extends InteractionResult {
}
