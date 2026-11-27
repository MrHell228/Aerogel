package net.hellheim.aerogel.event;

import org.spongepowered.api.event.lifecycle.LifecycleEvent;

import net.hellheim.aerogel.custom.behaviour.BehaviourManager;

public interface RegisterBehaviourDataEvent extends LifecycleEvent {
	
	<H> BehaviourManager.BehaviourRegistration<H> registration(Class<H> behaviourHolder);
}
