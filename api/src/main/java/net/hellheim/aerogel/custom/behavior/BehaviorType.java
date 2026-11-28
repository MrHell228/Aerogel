package net.hellheim.aerogel.custom.behavior;

import java.util.Objects;

import org.spongepowered.api.ResourceKey;
import org.spongepowered.api.ResourceKeyed;

public record BehaviorType<B extends Behavior<?, ?>>(ResourceKey key) implements ResourceKeyed {
	
	public BehaviorType(final ResourceKey key) {
		this.key = Objects.requireNonNull(key, "key");
	}
	
	public static <B extends Behavior<?, ?>> BehaviorType<B> of(final ResourceKey key) {
		return new BehaviorType<>(key);
	}
}
