package net.hellheim.aerogel.bridge;

import net.minecraft.core.Holder;
import net.minecraft.core.IdMap;
import net.minecraft.core.Registry;

import java.util.function.Function;

@SuppressWarnings("unchecked")
public interface RegistryBridge<T> {
	
	default IdMap<T> aerogel$bridge$asNetworkValueIdMap(final Function<Registry<T>, IdMap<T>> original) {
		return original.apply((Registry<T>) this);
	}
	
	default IdMap<Holder<T>> aerogel$bridge$asNetworkHolderIdMap(final Function<Registry<T>, IdMap<Holder<T>>> original) {
		return original.apply((Registry<T>) this);
	}
}
