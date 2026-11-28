package net.hellheim.aerogel.custom.behavior;

import java.util.function.BooleanSupplier;
import java.util.function.DoubleSupplier;
import java.util.function.Function;
import java.util.function.IntSupplier;
import java.util.function.LongSupplier;
import java.util.function.Supplier;

/**
 * Represents some action a {@link BehaviorHolder} can do.
 * 
 * @param <R> Return type
 * @param <A> Behavior arguments
 */
@FunctionalInterface
public interface Behavior<R, A extends BehaviorArgs> extends Function<A, R> {
	
	R call(A args);
	
	@Override
	default R apply(final A args) {
		return this.call(args);
	}
	
	@FunctionalInterface
	interface SimpleAction extends Behavior<Void, BehaviorArgs>, Runnable {
		
		@Override
		default Void call(final BehaviorArgs args) {
			this.call();
			return null;
		}
		
		@Override
		default void run() {
			this.call();
		}
		
		void call();
	}
	
	@FunctionalInterface
	interface SimpleBoolean extends Behavior<Boolean, BehaviorArgs>, BooleanSupplier {
		
		@Override
		default Boolean call(final BehaviorArgs args) {
			return this.call();
		}
		
		@Override
		default boolean getAsBoolean() {
			return this.call();
		}
		
		boolean call();
	}
	
	@FunctionalInterface
	interface SimpleInteger extends Behavior<Integer, BehaviorArgs>, IntSupplier {
		
		@Override
		default Integer call(final BehaviorArgs args) {
			return this.call();
		}
		
		@Override
		default int getAsInt() {
			return this.call();
		};
		
		int call();
	}
	
	@FunctionalInterface
	interface SimpleLong extends Behavior<Long, BehaviorArgs>, LongSupplier {
		
		@Override
		default Long call(final BehaviorArgs args) {
			return this.call();
		}
		
		@Override
		default long getAsLong() {
			return this.call();
		};
		
		long call();
	}
	
	@FunctionalInterface
	interface SimpleDouble extends Behavior<Double, BehaviorArgs>, DoubleSupplier {
		
		@Override
		default Double call(final BehaviorArgs args) {
			return this.call();
		}
		
		@Override
		default double getAsDouble() {
			return this.call();
		}
		
		double call();
	}
	
	@FunctionalInterface
	interface SimpleObject<V> extends Behavior<V, BehaviorArgs>, Supplier<V> {
		
		@Override
		default V call(final BehaviorArgs args) {
			return this.call();
		}
		
		@Override
		default V get() {
			return this.call();
		}
		
		V call();
	}
}
