package net.hellheim.aerogel.custom.behavior;

import java.util.NoSuchElementException;
import java.util.Optional;

/**
 * Represents something that can have {@link Behavior}s.
 */
public interface BehaviorHolder {
	
	/**
	 * Returns whether the given behavior type is registered for this {@link BehaviorHolder}.
	 * 
	 * @param type The behavior type
	 * @return True if this holder supports the given type
	 */
	boolean supports(BehaviorType<?> type);
	
	/**
	 * Returns the actual behavior this {@link BehaviorHolder} has, if present.
	 * If no behavior callbacks are registered, this would be the "vanilla" behavior.
	 * 
	 * @param type The behavior type
	 * @return The behavior, if present
	 */
	<B extends Behavior<?, ?>> Optional<B> get(BehaviorType<B> type);
	
	/**
	 * Returns the actual behavior this {@link BehaviorHolder} has.
	 * If no custom behavior is registered, this would be the "vanilla" behavior.
	 * 
	 * @param type The behavior type
	 * @return The behavior
	 * @throws NoSuchElementException if the behavior is not present for this {@link BehaviorHolder}
	 */
	<B extends Behavior<?, ?>> B require(BehaviorType<B> type);
	
	interface Defaulted extends BehaviorHolder {
		
		Object getAsActualBehaviorHolder();
		
		@Override
		default boolean supports(final BehaviorType<?> type) {
			return BehaviorManager.get().supports(this.getAsActualBehaviorHolder(), type);
		}
		
		@Override
		default <B extends Behavior<?, ?>> Optional<B> get(final BehaviorType<B> type) {
			return BehaviorManager.get().get(this.getAsActualBehaviorHolder(), type);
		}
		
		@Override
		default <B extends Behavior<?, ?>> B require(final BehaviorType<B> type) {
			return BehaviorManager.get().require(this.getAsActualBehaviorHolder(), type);
		}
	}
	
	interface Proxy extends BehaviorHolder {
		
		BehaviorHolder getAsBehaviorHolder();
		
		@Override
		default boolean supports(final BehaviorType<?> type) {
			return this.getAsBehaviorHolder().supports(type);
		}
		
		@Override
		default <B extends Behavior<?, ?>> Optional<B> get(final BehaviorType<B> type) {
			return this.getAsBehaviorHolder().get(type);
		}
		
		@Override
		default <B extends Behavior<?, ?>> B require(final BehaviorType<B> type) {
			return this.getAsBehaviorHolder().require(type);
		}
	}
}
