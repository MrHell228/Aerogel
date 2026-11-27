package net.hellheim.aerogel.common.factory;

import java.util.Map;

import org.spongepowered.api.effect.potion.PotionEffectType;
import org.spongepowered.api.entity.attribute.type.AttributeType;

import net.hellheim.aerogel.bridge.MobEffectBridge;
import net.hellheim.aerogel.object.AttributeModifierTemplate;
import net.hellheim.aerogel.util.EffectUtil;

public final class EffectUtilFactory implements EffectUtil.Factory {
	
	@Override
	public Map<AttributeType, AttributeModifierTemplate> modifierTemplates(final PotionEffectType type) {
		return ((MobEffectBridge) type).aerogel$bridge$modifierTemplates();
	}
}
