package net.hellheim.aerogel.mixin.world.item.context;

import org.spongepowered.api.util.Direction;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;

import net.hellheim.aerogel.common.util.Converter;
import net.hellheim.aerogel.custom.behavior.util.UseContext;
import net.minecraft.world.item.context.DirectionalPlaceContext;

@Mixin(DirectionalPlaceContext.class)
public abstract class DirectionalPlaceContextMixin implements UseContext.DirectionaBlockPlace {

    @Shadow @Final private net.minecraft.core.Direction direction;

    @Override
    public Direction baseDirection() {
        return Converter.asSponge(this.direction);
    }
}
