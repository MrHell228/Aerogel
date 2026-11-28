package net.hellheim.aerogel.custom.behavior;

import java.util.Objects;
import java.util.function.BiConsumer;
import java.util.function.Consumer;
import java.util.function.Function;
import java.util.function.Supplier;

/**
 * Callbacks are used to add additional behavior on top of the default one.
 * 
 * @param <H> Behavior holder
 * @param <R> Return type
 * @param <A> Behavior arguments
 */
@FunctionalInterface
public interface BehaviorCallback<H, R, A extends BehaviorArgs> {
	
	R call(H holder, Behavior<R, A> origin, A args);
	
	static <H, R, A extends BehaviorArgs> BehaviorCallback<H, R, A> of(final Function<A, R> behavior) {
		Objects.requireNonNull(behavior, "behavior");
		return (holder, origin, args) -> behavior.apply(args);
	}
	
	static <H, R, A extends BehaviorArgs> BehaviorCallback<H, R, A> result(final Supplier<R> result) {
		Objects.requireNonNull(result, "result");
		return (holder, origin, args) -> result.get();
	}
	
	static <H, R, A extends BehaviorArgs> BehaviorCallback<H, R, A> result(final R result) {
		Objects.requireNonNull(result, "result");
		return (holder, origin, args) -> result;
	}
	
	static <H, A extends BehaviorArgs> BehaviorCallback<H, Void, A> action(final BiConsumer<H, A> action) {
		Objects.requireNonNull(action, "action");
		return (holder, origin, args) -> {
			action.accept(holder, args);
			return null;
		};
	}
	
	static <H, A extends BehaviorArgs> BehaviorCallback<H, Void, A> action(final Consumer<A> action) {
		Objects.requireNonNull(action, "action");
		return (holder, origin, args) -> {
			action.accept(args);
			return null;
		};
	}
	
	static <H, A extends BehaviorArgs> BehaviorCallback<H, Void, A> action(final Runnable action) {
		Objects.requireNonNull(action, "action");
		return (holder, origin, args) -> {
			action.run();
			return null;
		};
	}
}
