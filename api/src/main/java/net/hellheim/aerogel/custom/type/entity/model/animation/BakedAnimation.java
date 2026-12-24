package net.hellheim.aerogel.custom.type.entity.model.animation;

import it.unimi.dsi.fastutil.ints.Int2ObjectLinkedOpenHashMap;
import it.unimi.dsi.fastutil.ints.Int2ObjectSortedMap;
import it.unimi.dsi.fastutil.ints.Int2ObjectSortedMaps;

import org.spongepowered.math.matrix.Matrix4d;

import java.util.HashMap;
import java.util.Map;
import java.util.function.IntFunction;
import java.util.stream.IntStream;

public record BakedAnimation(RawAnimation raw, Map<String, Track> tracks) {
	
	protected static final Map<CacheKey, BakedAnimation> CACHE = new HashMap<>();
	
	public BakedAnimation(final RawAnimation raw, final Map<String, Track> tracks) {
		this.raw = raw;
		this.tracks = Map.copyOf(tracks);
	}
	
	public record Track(Int2ObjectSortedMap<Frame> frames) {
		
		public Track(final Int2ObjectSortedMap<Frame> frames) {
			this.frames = Int2ObjectSortedMaps.unmodifiable(frames);
		}
		
		public static Track generate(final int duration, final IntFunction<Frame> generator) {
			final var keyframes = new Int2ObjectLinkedOpenHashMap<Frame>();
			IntStream.range(0, duration+1).forEach(tick -> keyframes.put(tick, generator.apply(tick)));
			return new BakedAnimation.Track(keyframes);
		}
	}
	
	public record Frame(Matrix4d self, int nearestLeft, int nearestRight, boolean skippable) {
	}
	
	public record CacheKey(RawAnimation raw, AnimationDetailing detailing, Matrix4d baseTransform) {
	}
}
