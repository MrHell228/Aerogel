package net.hellheim.aerogel.custom.behavior;

import java.util.Objects;

public record TypedBehaviorCallback<H, R, A extends BehaviorArgs>(
		BehaviorLayer layer,
		BehaviorType<? extends Behavior<R, A>> type,
		BehaviorCallback<H, R, A> callback
		) {
	
	public TypedBehaviorCallback(
		final BehaviorLayer layer,
		final BehaviorType<? extends Behavior<R, A>> type,
		final BehaviorCallback<H, R, A> callback
	) {
		this.layer = Objects.requireNonNull(layer, "layer");
		this.type = Objects.requireNonNull(type, "type");
		this.callback = Objects.requireNonNull(callback, "callback");
	}
	
	public static <H, R, A extends BehaviorArgs> TypedBehaviorCallback<H, R, A> of(
		final BehaviorLayer layer,
		final BehaviorType<? extends Behavior<R, A>> type,
		final BehaviorCallback<H, R, A> callback
	) {
		return new TypedBehaviorCallback<>(layer, type, callback);
	}
	
	public static <H, R, A extends BehaviorArgs> TypedBehaviorCallback<H, R, A> of(
		final BehaviorType<? extends Behavior<R, A>> type,
		final BehaviorCallback<H, R, A> callback
	) {
		return TypedBehaviorCallback.of(BehaviorLayer.TOP, type, callback);
	}
	
	@Override
	public final int hashCode() {
		return Objects.hash(this.layer, this.type);
	}
	
	@Override
	public final boolean equals(final Object obj) {
		if (this == obj) {
			return true;
		} else if (obj.getClass() != this.getClass()) {
			return false;
		}
		
		final TypedBehaviorCallback<?, ?, ?> that = (TypedBehaviorCallback<?, ?, ?>) obj;
		return this.layer.equals(that.layer) && this.type.equals(that.type);
	}
}
