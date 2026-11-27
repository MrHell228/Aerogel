package net.hellheim.aerogel.mixin.world;

import net.hellheim.aerogel.custom.behaviour.util.SwingType;
import net.minecraft.world.InteractionResult;
import org.spongepowered.asm.mixin.Mixin;

@Mixin(InteractionResult.SwingSource.class)
public abstract class InteractionResult_SwingSourceMixin implements SwingType {
}
