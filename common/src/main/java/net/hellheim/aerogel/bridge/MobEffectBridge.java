package net.hellheim.aerogel.bridge;

import java.util.Map;
import java.util.Optional;
import java.util.function.IntToDoubleFunction;

import net.hellheim.aerogel.object.AttributeModifierTemplate;
import org.spongepowered.api.ResourceKey;
import org.spongepowered.api.effect.sound.SoundType;
import org.spongepowered.api.entity.attribute.AttributeOperation;
import org.spongepowered.api.entity.attribute.type.AttributeType;

public interface MobEffectBridge {
	
	Map<AttributeType, AttributeModifierTemplate> aerogel$bridge$modifierTemplates();

    void aerogel$bridge$setModifierTemplates(Map<AttributeType, AttributeModifierTemplate> attributes);

    Optional<SoundType> aerogel$bridge$sound();

    void aerogel$bridge$setSound(Optional<SoundType> sound);

    AttributeModifierTemplate aerogel$bridge$assembleTemplate(ResourceKey key, AttributeOperation operation, IntToDoubleFunction curve);
}
