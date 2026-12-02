package net.hellheim.aerogel.mixin.world;

import org.spongepowered.asm.mixin.Mixin;

import net.hellheim.aerogel.custom.behavior.util.SwingType;
import net.minecraft.world.InteractionResult;

@Mixin(InteractionResult.SwingSource.class)
public abstract class InteractionResult_SwingSourceMixin implements SwingType {
}
