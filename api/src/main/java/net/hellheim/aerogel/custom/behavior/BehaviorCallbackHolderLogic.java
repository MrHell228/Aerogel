package net.hellheim.aerogel.custom.behavior;

import java.util.Collection;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;

import org.checkerframework.checker.nullness.qual.Nullable;

public abstract class BehaviorCallbackHolderLogic<H> implements BehaviorCallbackHolder<H> {
	
	protected final Set<TypedBehaviorCallback<H, ?, ?>> callbackSet;
	protected final Map<BehaviorLayer, Map<BehaviorType<?>, TypedBehaviorCallback<H, ?, ?>>> callbackMap;
	
	protected BehaviorCallbackHolderLogic(
		final Set<TypedBehaviorCallback<H, ?, ?>> callbackSet,
		final Map<BehaviorLayer, Map<BehaviorType<?>, TypedBehaviorCallback<H, ?, ?>>> callbackMap
	) {
		this.callbackSet = callbackSet;
		this.callbackMap = callbackMap;
	}
	
	public static <H> Mutable<H> mutable() {
		return new Mutable<H>();
	}
	
	public static <H> Immutable<H> immutable() {
		return new Immutable<H>();
	}
	
	public static <H> Mutable<H> mutableOf(final Collection<? extends TypedBehaviorCallback<H, ?, ?>> callbacks) {
		return new Mutable<>(callbacks);
	}
	
	public static <H> Immutable<H> immutableOf(final Collection<? extends TypedBehaviorCallback<H, ?, ?>> callbacks) {
		return new Immutable<>(callbacks);
	}
	
	private static <H> Map<BehaviorLayer, Map<BehaviorType<?>, TypedBehaviorCallback<H, ?, ?>>> createMap(
		final Collection<? extends TypedBehaviorCallback<H, ?, ?>> callbacks
	) {
		final Map<BehaviorLayer, Map<BehaviorType<?>, TypedBehaviorCallback<H, ?, ?>>> map = new HashMap<>();
		callbacks.forEach(typed -> {
			map.computeIfAbsent(typed.layer(), $ -> new HashMap<>()).put(typed.type(), typed);
		});
		return map;
	}
	
	@Override
	public Set<TypedBehaviorCallback<H, ?, ?>> callbacks() {
		return this.callbackSet;
	}
	
	@Override
	public <R, A extends BehaviorArgs> Optional<BehaviorCallback<H, R, A>> callback(
			final BehaviorLayer layer, final BehaviorType<? extends Behavior<R, A>> type
	) {
		return Optional.ofNullable(this.callbackOrNull(layer, type));
	}
	
	public <R, A extends BehaviorArgs> @Nullable BehaviorCallback<H, R, A> callbackOrNull(
			final BehaviorLayer layer, final BehaviorType<? extends Behavior<R, A>> type
	) {
		Objects.requireNonNull(layer, "layer");
		Objects.requireNonNull(type, "type");
		final var layerCallbacks = this.callbackMap.get(layer);
		if (layerCallbacks == null) {
			return null;
		}
		
		@SuppressWarnings("unchecked")
		final var callback = (TypedBehaviorCallback<H, R, A>) layerCallbacks.get(type);
		return callback == null ? null : callback.callback();
	}
	
	public abstract Mutable<H> asMutable();
	
	public abstract Mutable<H> asMutableCopy();
	
	public abstract Immutable<H> asImmutable();
	
	public static class Mutable<H>
			extends BehaviorCallbackHolderLogic<H>
			implements BehaviorCallbackHolder.Mutable<H, Mutable<H>> {
		
		private Mutable() {
			super(new HashSet<>(), new HashMap<>());
		}
		
		private Mutable(final Collection<? extends TypedBehaviorCallback<H, ?, ?>> callbacks) {
			super(new HashSet<>(callbacks), BehaviorCallbackHolderLogic.createMap(callbacks));
		}
		
		@Override
		public <R, A extends BehaviorArgs> BehaviorCallbackHolderLogic.Mutable<H> offer(
			final BehaviorLayer layer,
			final BehaviorType<? extends Behavior<R, A>> type,
			final BehaviorCallback<H, R, A> callback
		) {
			Objects.requireNonNull(layer, "layer");
			Objects.requireNonNull(type, "type");
			Objects.requireNonNull(callback, "callback");
			final TypedBehaviorCallback<H, R, A> typed = TypedBehaviorCallback.of(type, callback);
			this.callbackMap
					.computeIfAbsent(layer, $ -> new HashMap<>())
					.put(type, typed);
			this.callbackSet.add(typed);
			return this;
		}
		
		@Override
		public BehaviorCallbackHolderLogic.Mutable<H> asMutable() {
			return this;
		}
		
		@Override
		public BehaviorCallbackHolderLogic.Mutable<H> asMutableCopy() {
			return BehaviorCallbackHolderLogic.mutableOf(this.callbackSet);
		}
		
		@Override
		public BehaviorCallbackHolderLogic.Immutable<H> asImmutable() {
			return BehaviorCallbackHolderLogic.immutableOf(this.callbackSet);
		}
		
		public void clear() {
			this.callbackSet.clear();
			this.callbackMap.clear();
		}
	}
	
	public static class Immutable<H>
			extends BehaviorCallbackHolderLogic<H> {
		
		private Immutable() {
			super(Set.of(), Map.of());
		}
		
		private Immutable(final Collection<? extends TypedBehaviorCallback<H, ?, ?>> callbacks) {
			super(Set.copyOf(callbacks), Map.copyOf(BehaviorCallbackHolderLogic.createMap(callbacks)));
		}
		
		@Override
		public BehaviorCallbackHolderLogic.Mutable<H> asMutable() {
			return BehaviorCallbackHolderLogic.mutableOf(this.callbackSet);
		}
		
		@Override
		public BehaviorCallbackHolderLogic.Mutable<H> asMutableCopy() {
			return this.asMutable();
		}
		
		@Override
		public BehaviorCallbackHolderLogic.Immutable<H> asImmutable() {
			return this;
		}
	}
}
