package net.hellheim.aerogel.mixin.world.entity.ai.attributes;

import java.util.function.DoubleUnaryOperator;

import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Mutable;
import org.spongepowered.asm.mixin.Shadow;

import net.hellheim.aerogel.bridge.RangedAttributeBridge;
import net.minecraft.world.entity.ai.attributes.RangedAttribute;

@Mixin(RangedAttribute.class)
public abstract class RangedAttributeMixin extends AttributeMixin implements RangedAttributeBridge {

    @Shadow @Final @Mutable private double minValue;
    @Shadow @Final @Mutable private double maxValue;

    @Override
    public void aerogel$bridge$modifyMin(final DoubleUnaryOperator modifier) {
        this.minValue = modifier.applyAsDouble(this.minValue);
    }

    @Override
    public void aerogel$bridge$modifyMax(final DoubleUnaryOperator modifier) {
        this.maxValue = modifier.applyAsDouble(this.maxValue);
    }
}
