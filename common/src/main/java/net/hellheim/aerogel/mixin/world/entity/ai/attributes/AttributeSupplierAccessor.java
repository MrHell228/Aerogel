package net.hellheim.aerogel.mixin.world.entity.ai.attributes;

import java.util.Map;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

import net.minecraft.core.Holder;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;

@Mixin(AttributeSupplier.class)
public interface AttributeSupplierAccessor {

    @Accessor("instances") Map<Holder<Attribute>, AttributeInstance> accessor$instances();
}
