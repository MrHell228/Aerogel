package net.hellheim.aerogel.common.event;

import java.util.Objects;

import org.spongepowered.api.Game;
import org.spongepowered.api.event.Cause;
import org.spongepowered.common.event.lifecycle.AbstractLifecycleEvent;

import net.hellheim.aerogel.common.behavior.BehaviorManagerImpl;
import net.hellheim.aerogel.custom.behavior.BehaviorManager;
import net.hellheim.aerogel.event.RegisterBehaviorDataEvent;

public final class RegisterBehaviorDataEventImpl
		extends AbstractLifecycleEvent
		implements RegisterBehaviorDataEvent {
	
	private final BehaviorManagerImpl manager;
	
	public RegisterBehaviorDataEventImpl(
		final Cause cause, final Game game, final BehaviorManagerImpl manager
	) {
		super(cause, game);
		this.manager = Objects.requireNonNull(manager, "manager");
	}
	
	@Override
	public <H> BehaviorManager.BehaviorRegistration<H> registration(final Class<H> behaviorHolder) {
		return this.manager.registration(behaviorHolder);
	}
}
