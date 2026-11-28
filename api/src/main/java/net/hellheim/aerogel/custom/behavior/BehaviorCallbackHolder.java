package net.hellheim.aerogel.custom.behavior;

import java.util.Objects;
import java.util.Optional;
import java.util.Set;
import java.util.function.BinaryOperator;
import java.util.function.Consumer;
import java.util.function.Function;

import org.checkerframework.checker.nullness.qual.Nullable;

public interface BehaviorCallbackHolder<H> {
	
	Set<TypedBehaviorCallback<H, ?, ?>> callbacks();
	
	/**
	 * Returns the current behavior callback for the given type, if present.
	 * 
	 * @param <R> Behavior return type
	 * @param <A> Behavior arguments
	 * @param type The behavior type
	 * @return The current behavior callback for the given type, if present
	 */
	<R, A extends BehaviorArgs> Optional<BehaviorCallback<H, R, A>> callback(
			BehaviorLayer layer, BehaviorType<? extends Behavior<R, A>> type);
	
	@SuppressWarnings("unchecked")
	interface Mutable<H, M extends Mutable<H, M>> extends BehaviorCallbackHolder<H> {
		
		private M cast() {
			return (M) this;
		}
		
		/**
		 * Sets the given behavior callback for the given type. <br>
		 * Overrides any previously registered callbacks.
		 * 
		 * @param <R> Behavior return type
		 * @param <A> Behavior arguments
		 * @param type The behavior type
		 * @param callback The behavior callback
		 * @return This modifiable behavior, for chaining
		 */
		<R, A extends BehaviorArgs> M offer(
				BehaviorLayer layer, BehaviorType<? extends Behavior<R, A>> type, BehaviorCallback<H, R, A> callback
		);
		
		
		default <R, A extends BehaviorArgs> M offer(
				final BehaviorType<? extends Behavior<R, A>> type, final BehaviorCallback<H, R, A> callback
		) {
			return this.offer(BehaviorLayer.TOP, type, callback);
		}
		
		default <R, A extends BehaviorArgs> M offer(final TypedBehaviorCallback<H, R, A> callback) {
			Objects.requireNonNull(callback, "callback");
			return this.offer(callback.layer(), callback.type(), callback.callback());
		}
		
		default M offerAll(final Iterable<TypedBehaviorCallback<H, ?, ?>> callbacks) {
			Objects.requireNonNull(callbacks, "callbacks").forEach(this::offer);
			return this.cast();
		}
		
		default M offerFrom(final BehaviorCallbackHolder<H> holder) {
			return this.offerAll(Objects.requireNonNull(holder, "holder").callbacks());
		}
		
		default <R, A extends BehaviorArgs> M transform(
			final BehaviorLayer layer,
			final BehaviorType<? extends Behavior<R, A>> type,
			final Function<@Nullable BehaviorCallback<H, R, A>, BehaviorCallback<H, R, A>> function
		) {
			Objects.requireNonNull(function, "function");
			return this.offer(type, function.apply(this.callback(layer, type).orElse(null)));
		}
		
		/**
		 * Wraps the given callback around the current callback. <br>
		 * Means that the current callback becomes the "original" for the given one. <br>
		 * If current callback is not present, simply sets the given callback.
		 * 
		 * @param <R> Behavior return type
		 * @param <A> Behavior arguments
		 * @param type The behavior type
		 * @param callback The behavior callback
		 * @return This modifiable behavior, for chaining
		 */
		default <R, A extends BehaviorArgs> M append(
			final BehaviorLayer layer,
			final BehaviorType<? extends Behavior<R, A>> type,
			final BehaviorCallback<H, R, A> callback
		) {
			Objects.requireNonNull(callback, "callback");
			return this.transform(layer, type, old -> old == null
					? callback
					: (holder, origin, args) ->
							callback.call(holder, (newArgs) -> old.call(holder, origin, newArgs), args));
		}
		
		
		
		default <R, A extends BehaviorArgs> M appendAfter(
			final BehaviorLayer layer,
			final BehaviorType<? extends Behavior<R, A>> type,
			final Consumer<A> action
		) {
			Objects.requireNonNull(action, "action");
			return this.append(layer, type, (holder, origin, args) -> {
				final R result = origin.call(args);
				action.accept(args);
				return result;
			});
		}
		
		default <R, A extends BehaviorArgs> M appendAfter(
			final BehaviorLayer layer,
			final BehaviorType<? extends Behavior<R, A>> type,
			final Function<A, R> behavior,
			final BinaryOperator<R> resultMerger
		) {
			Objects.requireNonNull(behavior, "behavior");
			Objects.requireNonNull(resultMerger, "resultMerger");
			return this.append(layer, type, (holder, origin, args) -> {
				final R oldResult = origin.call(args);
				final R newResult = behavior.apply(args);
				return resultMerger.apply(oldResult, newResult);
			});
		}
		
		default <R, A extends BehaviorArgs> M appendBefore(
			final BehaviorLayer layer,
			final BehaviorType<? extends Behavior<R, A>> type,
			final Consumer<A> action
		) {
			Objects.requireNonNull(action, "action");
			return this.append(layer, type, (holder, origin, args) -> {
				action.accept(args);
				final R result = origin.call(args);
				return result;
			});
		}
		
		default <R, A extends BehaviorArgs> M appendBefore(
			final BehaviorLayer layer,
			final BehaviorType<? extends Behavior<R, A>> type,
			final Function<A, R> behavior,
			final BinaryOperator<R> resultMerger
		) {
			Objects.requireNonNull(behavior, "behavior");
			Objects.requireNonNull(resultMerger, "resultMerger");
			return this.append(layer, type, (holder, origin, args) -> {
				final R newResult = behavior.apply(args);
				final R oldResult = origin.call(args);
				return resultMerger.apply(oldResult, newResult);
			});
		}
	}
}
