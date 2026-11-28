package net.hellheim.aerogel.custom.behavior;

import java.util.NoSuchElementException;
import java.util.Optional;
import java.util.function.Function;

import org.checkerframework.checker.nullness.qual.Nullable;
import org.spongepowered.api.Sponge;

public interface BehaviorManager {
	
	static BehaviorManager get() {
		return Sponge.game().factoryProvider().provide(BehaviorManager.class);
	}
	
	<H> boolean supports(H holder, BehaviorType<?> type);
	
	<H, B extends Behavior<?, ?>> Optional<B> get(H holder, BehaviorType<B> type);
	
	default <H, B extends Behavior<?, ?>> B require(final H holder, final BehaviorType<B> type) {
		return this.get(holder, type)
				.orElseThrow(() -> new NoSuchElementException(String.format(
						"No behavior of type %s is present for holder %s",
						type, holder
						)));
	}
	
	<H> BehaviorRegistration<H> registration(Class<H> behaviorHolder);
	
	interface BehaviorRegistration<H> {
		
		/**
		 * Registers behavior provider
		 */
		<B extends Behavior<?, ?>> BehaviorRegistration<H> register(
				BehaviorType<B> type, Function<H, @Nullable B> behaviorProvider
		);
	}
}
