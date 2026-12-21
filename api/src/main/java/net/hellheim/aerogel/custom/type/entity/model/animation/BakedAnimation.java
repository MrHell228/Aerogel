package net.hellheim.aerogel.custom.type.entity.model.animation;

import it.unimi.dsi.fastutil.ints.Int2ObjectLinkedOpenHashMap;
import it.unimi.dsi.fastutil.ints.Int2ObjectSortedMap;
import it.unimi.dsi.fastutil.ints.Int2ObjectSortedMaps;
import net.hellheim.aerogel.custom.type.entity.model.ModelTreeNode;

import org.spongepowered.math.matrix.Matrix4d;

import java.util.Map;
import java.util.function.IntFunction;
import java.util.stream.IntStream;

public record BakedAnimation(RawAnimation raw, Map<ModelTreeNode, Track> tracks) {
	
	public BakedAnimation(final RawAnimation raw, final Map<ModelTreeNode, Track> tracks) {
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
	
	public record Frame(Matrix4d self, Matrix4d nearestLeft, Matrix4d nearestRight, boolean skipSelf) {
		
		public static final Frame ZERO = Frame.of(Matrix4d.IDENTITY);
		
		public static Frame of(final Matrix4d self) {
			return new Frame(self, self, self, false);
		}
		
		public static Frame of(final Matrix4d self, final Matrix4d left, final Matrix4d right) {
			return new Frame(self, left, right, true);
		}
	}
}
