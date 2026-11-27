package net.hellheim.aerogel.common.event.listener;

import org.spongepowered.api.Game;
import org.spongepowered.api.Sponge;
import org.spongepowered.api.event.Cause;
import org.spongepowered.api.event.Listener;

import net.hellheim.aerogel.bridge.EntityTypeBridge;
import net.hellheim.aerogel.bridge.MobEffectBridge;
import net.hellheim.aerogel.common.event.ModifyRegistryValueEventImpl;
import net.hellheim.aerogel.common.event.RegisterEntityDisplayEventImpl;
import net.hellheim.aerogel.common.util.Converter;
import net.hellheim.aerogel.custom.type.entity.ModeledEntity;
import net.hellheim.aerogel.event.RegisterEntityDisplayEvent;
import net.hellheim.aerogel.mixin.world.item.alchemy.PotionAccessor;

public final class EntityEventListener {
	
	public static void fireEvents(final Game game, final Cause cause) {
		final RegisterEntityDisplayEventImpl displayEvent = new RegisterEntityDisplayEventImpl(cause, game);
		Sponge.eventManager().post(displayEvent);
		displayEvent.display().forEach((type, display) ->
			((EntityTypeBridge) type).aerogel$bridge$setDisplay(display));
		
		final var effectEvent = new ModifyRegistryValueEventImpl.ModifyPotionEffectImpl(cause, game);
		Sponge.eventManager().post(effectEvent);
		effectEvent.steps.forEach((type, step) -> {
			((MobEffectBridge) type).aerogel$bridge$setModifierTemplates(step.attributes);
			((MobEffectBridge) type).aerogel$bridge$setSound(step.sound);
		});
		
		final var potionEvent = new ModifyRegistryValueEventImpl.ModifyPotionImpl(cause, game);
		Sponge.eventManager().post(potionEvent);
		potionEvent.steps.forEach((type, step) -> {
			((PotionAccessor) type).accessor$effects(step.effects.stream()
					.map(Converter::asVanilla)
					.toList());
		});
	}
	
	@Listener
	public void registerDisplay(final RegisterEntityDisplayEvent event) {
		ModeledEntity.registry().get().stream().forEach(model -> event.type(model.get()).add(model.display()));
	}
}
