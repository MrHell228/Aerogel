package net.hellheim.aerogel.resourcepack.util;

import org.spongepowered.api.data.type.StringRepresentable;

import com.mojang.serialization.Codec;

import net.hellheim.aerogel.codec.StringRepresentableCodec;

// TODO Maybe expose as registry?
public enum ChargeType implements StringRepresentable {
    
    NONE,
    ARROW,
    ROCKET;
    
    public static final Codec<ChargeType> CODEC = StringRepresentableCodec.fromValues(ChargeType::values);
    
    @Override
    public String serializationString() {
        return this.name().toLowerCase();
    }
}
