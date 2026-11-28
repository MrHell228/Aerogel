package net.hellheim.aerogel.custom.behavior;

import java.util.Optional;
import java.util.Set;

public interface BehaviorCallbackHolderProxy<H> extends BehaviorCallbackHolder<H> {
	
	BehaviorCallbackHolder<H> getAsBehaviorCallbackHolder();
	
	@Override
	default Set<TypedBehaviorCallback<H, ?, ?>> callbacks() {
		return this.getAsBehaviorCallbackHolder().callbacks();
	}
	
	@Override
	default <R, A extends BehaviorArgs> Optional<BehaviorCallback<H, R, A>> callback(
			final BehaviorLayer layer, final BehaviorType<? extends Behavior<R, A>> type
	) {
		return this.getAsBehaviorCallbackHolder().callback(layer, type);
	}
	
	interface Mutable<H, M extends BehaviorCallbackHolder.Mutable<H, M>> extends
			BehaviorCallbackHolderProxy<H>,
			BehaviorCallbackHolder.Mutable<H, M> {
		
		@Override
		BehaviorCallbackHolder.Mutable<H, ?> getAsBehaviorCallbackHolder();
		
		@Override
		default <R, A extends BehaviorArgs> M offer(
			final BehaviorLayer layer,
			final BehaviorType<? extends Behavior<R, A>> type,
			final BehaviorCallback<H, R, A> callback
		) {
			this.getAsBehaviorCallbackHolder().offer(layer, type, callback);
			@SuppressWarnings("unchecked")
			final M $this = (M) this;
			return $this;
		}
	}
}
