package net.hellheim.aerogel.event;

import org.spongepowered.api.event.lifecycle.LifecycleEvent;

import net.hellheim.aerogel.custom.behavior.BehaviorManager;

public interface RegisterBehaviorDataEvent extends LifecycleEvent {
	
	<H> BehaviorManager.BehaviorRegistration<H> registration(Class<H> behaviorHolder);
}
