package net.hellheim.aerogel.common.behavior;

import java.util.HashMap;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.function.Function;

import org.checkerframework.checker.nullness.qual.Nullable;

import net.hellheim.aerogel.custom.behavior.Behavior;
import net.hellheim.aerogel.custom.behavior.BehaviorManager;
import net.hellheim.aerogel.custom.behavior.BehaviorType;

@SuppressWarnings("unchecked")
public final class BehaviorManagerImpl implements BehaviorManager {
	
	private final Map<Class<?>, BehaviorRegistrationImpl<?>> registrations = new HashMap<>();
	
	@Override
	public <H> boolean supports(final H holder, final BehaviorType<?> type) {
		Objects.requireNonNull(holder, "holder");
		Objects.requireNonNull(type, "type");
		for (final var entry : this.registrations.entrySet()) {
			if (entry.getKey().isInstance(holder)
					&& entry.getValue().behaviorProviders.containsKey(type)) {
				return true;
			}
		}
		
		return false;
	}
	
	@Override
	public <H, B extends Behavior<?, ?>> Optional<B> get(final H holder, final BehaviorType<B> type) {
		Objects.requireNonNull(holder, "holder");
		Objects.requireNonNull(type, "type");
		for (final var entry : this.registrations.entrySet()) {
			if (!entry.getKey().isInstance(holder)) {
				continue;
			}
			
			final BehaviorRegistrationImpl<H> registration = (BehaviorRegistrationImpl<H>) entry.getValue();
			final var provider = registration.behaviorProviders.get(type);
			if (provider != null) {
				return Optional.ofNullable((B) provider.apply(holder));
			}
		}
		
		return Optional.empty();
	}
	
	@Override
	public <H> BehaviorRegistration<H> registration(final Class<H> behaviorHolder) {
		Objects.requireNonNull(behaviorHolder, "behaviorHolder");
		return (BehaviorRegistration<H>) this.registrations.computeIfAbsent(behaviorHolder, BehaviorRegistrationImpl::new);
	}
	
	private static final class BehaviorRegistrationImpl<H> implements BehaviorRegistration<H> {
		
		private final Class<H> behaviorHolder;
		private final Map<BehaviorType<?>, Function<H, @Nullable Behavior<?, ?>>> behaviorProviders;
		
		private BehaviorRegistrationImpl(final Class<H> behaviorHolder) {
			this.behaviorHolder = behaviorHolder;
			this.behaviorProviders = new HashMap<>();
		}
		
		@Override
		public <B extends Behavior<?, ?>> BehaviorRegistration<H> register(
			final BehaviorType<B> type,
			final Function<H, @Nullable B> behaviorProvider
		) {
			Objects.requireNonNull(type, "type");
			Objects.requireNonNull(behaviorProvider, "behaviorProvider");
			if (this.behaviorProviders.containsKey(type)) {
				throw new IllegalArgumentException(String.format(
						"Behavior provider is already registered for type %s for behavior holder %s",
						type.key(), this.behaviorHolder
						));
			}
			
			this.behaviorProviders.put(type, (Function<H, @Nullable Behavior<?, ?>>) behaviorProvider);
			return this;
		}
	}
}
