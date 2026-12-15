package net.hellheim.aerogel.custom.type.entity.model;

import it.unimi.dsi.fastutil.ints.Int2ObjectLinkedOpenHashMap;
import org.spongepowered.api.util.Nameable;
import org.spongepowered.math.vector.Vector3d;

import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.function.Function;

public record BakeableAnimation(String name, int duration, TreeNode tracks) implements Nameable {
	
	
	
	public BakedAnimation bake(final AnimationDetailing detailing) {
		throw new UnsupportedOperationException("Animation baking is not implemented yet");
	}
	
	public record TreeNode(ModelTreeNode node, Map<TreeNode, Track> tracks) {
	
	
	}
	
	public record Track(
			TrackChannel translation, TrackChannel rotation, TrackChannel scale,
			boolean globalRotation, Optional<AnimationDetailing> defaultDetailing
	) {
		
		public BakedAnimation.Track bake(final int duration, final AnimationDetailing detailing, final BakedAnimation.Track parent) {
			var keyframes = new Int2ObjectLinkedOpenHashMap<BakedAnimation.Keyframe>();
			for (int tick = 0; tick <= duration; ++tick) {
				
				
				final Vector3d translation = this.translation.evaluate(tick, duration, detailing::evaluate, Function.identity());
				final Vector3d rotation = this.translation.evaluate(tick, duration, detailing::evaluate, Function.identity());
				final Vector3d scale = this.translation.evaluate(tick, duration, detailing::evaluate, Function.identity());
				
				
			}
			return new BakedAnimation.Track(keyframes);
		}
	}
	
	public record TrackChannel(List<Keyframe> keyframes) {
		
		public TrackChannel(final List<Keyframe> keyframes) {
			this.keyframes = keyframes.stream()
					.sorted(Comparator.comparingInt(Keyframe::tick))
					.toList();
		}
		
		public <T> T evaluate(
				final int tick, final int maxTick,
				final Interpolator<T> interpolator,
				final Function<Vector3d, T> vectorMapper
		) {
			final Keyframe a;
			final Keyframe b;
			final double t;
			if (tick < this.first() || tick > this.last()) {
				a = this.keyframes.getLast();
				b = this.keyframes.getFirst();
				t = (double) ((tick < this.first() ? maxTick : 0) + tick - this.last()) / (maxTick - this.last() + this.first());
			} else {
				int left = 0;
				int right = this.keyframes.size() - 1;
				while (left <= right) {
					int mid = left + (right - left) / 2;
					if (this.keyframes.get(mid).tick() <= tick) {
						left = mid + 1;
					} else {
						right = mid - 1;
					}
				}
				
				a = this.keyframes.get(left - 1);
				b = this.keyframes.get(left);
				t = (double) (tick - a.tick()) / (b.tick() - a.tick());
			}
			
			return interpolator.evaluate(
					a.interpolation(),
					vectorMapper.apply(a.post()),
					vectorMapper.apply(b.pre()),
					t);
		}
		
		public int first() {
			return this.keyframes.getFirst().tick();
		}
		
		public int last() {
			return this.keyframes.getLast().tick();
		}
	}
	
	/**
	 * @param tick The tick this keyframe is located at
	 * @param interpolation The interpolation
	 * @param pre The value to apply interpolation with the previous keyframe's post
	 * @param post The value to apply interpolation with the next keyframe's pre
	 */
	public record Keyframe(int tick, AnimationInterpolation interpolation, Vector3d pre, Vector3d post) {
	
	}
	
	@FunctionalInterface
	public interface Interpolator<T> {
		
		T evaluate(AnimationInterpolation interpolation, T a, T b, double t);
	}
}
