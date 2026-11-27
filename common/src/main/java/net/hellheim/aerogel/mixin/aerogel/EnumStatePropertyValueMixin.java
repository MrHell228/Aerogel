package net.hellheim.aerogel.mixin.aerogel;

import net.hellheim.aerogel.custom.type.block.EnumStatePropertyValue;
import net.minecraft.util.StringRepresentable;
import org.spongepowered.asm.mixin.Mixin;

@Mixin(EnumStatePropertyValue.class)
public interface EnumStatePropertyValueMixin extends StringRepresentable {

    @Override
    default String getSerializedName() {
        return ((EnumStatePropertyValue) this).serializationString();
    }
}
