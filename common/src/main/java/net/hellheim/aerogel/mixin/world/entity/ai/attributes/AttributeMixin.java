package net.hellheim.aerogel.mixin.world.entity.ai.attributes;

import java.util.function.DoubleUnaryOperator;

import org.checkerframework.checker.nullness.qual.Nullable;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Mutable;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;

import net.hellheim.aerogel.bridge.AttributeBridge;
import net.hellheim.aerogel.bridge.FakeableNetworkValueBridge;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.ai.attributes.Attributes;

@Mixin(Attribute.class)
public abstract class AttributeMixin implements AttributeBridge, FakeableNetworkValueBridge {

    @Shadow @Final @Mutable private double defaultValue;

    @Unique private boolean aerogel$custom = false;

    @Override
    public void aerogel$bridge$modifyBase(final DoubleUnaryOperator modifier) {
        this.defaultValue = modifier.applyAsDouble(this.defaultValue);
    }

    @Override
    public void aerogel$bridge$setCustom() {
        this.aerogel$custom = true;
    }

    @Override
    public @Nullable Object aerogel$bridge$asNetworkValue() {
        return this.aerogel$custom ? Attributes.LUCK.value() : null;
    }
}
