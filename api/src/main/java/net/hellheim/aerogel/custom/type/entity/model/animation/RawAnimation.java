package net.hellheim.aerogel.custom.type.entity.model.animation;

import org.spongepowered.api.registry.DefaultedRegistryType;
import org.spongepowered.math.imaginary.Quaterniond;
import org.spongepowered.math.matrix.Matrix4d;
import org.spongepowered.math.vector.Vector3d;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.function.Consumer;
import java.util.function.Function;

import com.mojang.serialization.Codec;

import net.hellheim.aerogel.Aerogel;
import net.hellheim.aerogel.codec.list.RegistryCodecs;
import net.hellheim.aerogel.custom.type.entity.model.ModelMath;
import net.hellheim.aerogel.custom.type.entity.model.ModelTreeNode;

public record RawAnimation(int duration, Map<ModelTreeNode, Track> tracks) {
	
	public static DefaultedRegistryType<RawAnimation> registry() {
		return Aerogel.Registries.ANIMATION;
	}
	
	public static Codec<RawAnimation> registryCodec() {
		return RegistryCodecs.ANIMATION;
	}
	
	public BakedAnimation bakeCached(final AnimationDetailing detailing) {
		return this.bakeCached(detailing, Matrix4d.IDENTITY);
	}
	
	public BakedAnimation bakeCached(final AnimationDetailing detailing, final Matrix4d baseTransform) {
		final var key = new BakedAnimation.CacheKey(this, detailing, baseTransform);
		return BakedAnimation.CACHE.computeIfAbsent(key, _ -> this.bake(detailing, baseTransform));
	}
	
	public BakedAnimation bake(final AnimationDetailing detailing, final Matrix4d baseTransform) {
		final Set<ModelTreeNode> rootNodes = new HashSet<>(this.tracks.keySet());
		this.tracks.keySet().forEach(node -> RawAnimation.iterate(node, rootNodes::remove));
		
		final BakedAnimation.Frame baseFrame = new BakedAnimation.Frame(baseTransform, Integer.MIN_VALUE, Integer.MAX_VALUE, true);
		final BakedAnimation.Track baseTrack = BakedAnimation.Track.generate(this.duration, _ -> baseFrame);
		
		final Map<String, BakedAnimation.Track> tracks = new HashMap<>();
		rootNodes.forEach(rootNode ->
				this.bakeRecursive(detailing, baseTrack, this.resolve(rootNode), tracks));
		return new BakedAnimation(this, tracks);
	}
	
	private TreeNode resolve(final ModelTreeNode node) {
		final List<TreeNode> children = new ArrayList<>();
		RawAnimation.iterate(node, child -> children.add(this.resolve(child)));
		return new TreeNode(node, Optional.ofNullable(this.tracks.get(node)), children);
	}
	
	private static void iterate(final ModelTreeNode node, final Consumer<ModelTreeNode> action) {
		node.children().forEach(child -> {
			action.accept(child);
			RawAnimation.iterate(child, action);
		});
	}
	
	private void bakeRecursive(
			final AnimationDetailing detailing, final BakedAnimation.Track parent,
			final TreeNode node, final Map<String, BakedAnimation.Track> result
	) {
		final BakedAnimation.Track track = node.track
				.map(t -> t.bake(this.duration, detailing, parent, node.node.animationOrigin()))
				.orElse(parent);
		result.put(node.node.nameForAnimation(), track);
		node.children.forEach(child -> this.bakeRecursive(detailing, track, child, result));
	}
	
	private record TreeNode(ModelTreeNode node, Optional<Track> track, List<TreeNode> children) {
	}
	
	public record Track(
			TrackChannel translation, TrackChannel rotation, TrackChannel scale,
			boolean globalRotation, Optional<AnimationDetailing> defaultDetailing
	) {
		
		public BakedAnimation.Track bake(
				final int duration, final AnimationDetailing detailing, final BakedAnimation.Track parent, final Vector3d rotationOrigin
		) {
			return BakedAnimation.Track.generate(duration, tick -> {
				final BakedAnimation.Frame parentFrame = parent.frames().get(tick);
				
				final PreparedFrame preparedTranslation = this.translation.prepare(tick, duration, Vector3d.ZERO);
				final PreparedFrame preparedRotation = this.rotation.prepare(tick, duration, Vector3d.ZERO);
				final PreparedFrame preparedScale = this.scale.prepare(tick, duration, Vector3d.ONE);
				
				final Vector3d translation = preparedTranslation.evaluate(detailing::evaluate, Function.identity());
				final Quaterniond rotation = preparedRotation.evaluate(detailing::evaluate, ModelMath::rot2quat);
				final Vector3d scale = preparedScale.evaluate(detailing::evaluate, Function.identity());
				final Matrix4d selfTransform = ModelMath.transform(translation, rotation, scale, rotationOrigin);
				final Matrix4d totalTransform = parentFrame.self().mul(selfTransform);
				
				final int nearestLeft = this.calculate(Math::max, duration,
						parentFrame.nearestLeft(),
						preparedTranslation.left(),
						preparedRotation.left(),
						preparedScale.left());
				
				final int nearestRight = this.calculate(Math::min, duration,
						parentFrame.nearestRight(),
						preparedTranslation.right(),
						preparedRotation.right(),
						preparedScale.right());
				
				final boolean skippable = parentFrame.skippable()
						&& preparedTranslation.isSkippable(detailing)
						&& preparedRotation.isSkippable(detailing)
						&& preparedScale.isSkippable(detailing);
				
				return new BakedAnimation.Frame(totalTransform, nearestLeft, nearestRight, skippable);
			});
		}
		
		private int calculate(final Operation operation, final int duration, final int... values) {
			int result = values[0];
			for (int i = 1; i < values.length; ++i) {
				result = operation.apply(result, values[i]);
			}
			
			if (result == Integer.MIN_VALUE) {
				return 0;
			} else if (result == Integer.MAX_VALUE) {
				return duration;
			} else {
				return result;
			}
		}
		
		@FunctionalInterface
		private interface Operation {
			
			int apply(int a, int b);
		}
	}
	
	public record TrackChannel(List<Keyframe> keyframes) {
		
		public TrackChannel(final List<Keyframe> keyframes) {
			this.keyframes = keyframes.stream()
					.sorted(Comparator.comparingInt(Keyframe::tick))
					.toList();
		}
		
		public PreparedFrame prepare(final int tick, final int maxTick, final Vector3d fallback) {
			if (this.isEmpty()) {
				return PreparedFrame.empty(maxTick, fallback);
			}
			
			final Keyframe a;
			final Keyframe b;
			if (tick < this.first()) {
				a = this.keyframes.getLast().shift(-maxTick);
				b = this.keyframes.getFirst();
			} else if (tick >= this.last()) {
				a = this.keyframes.getLast();
				b = this.keyframes.getFirst().shift(maxTick);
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
			}
			
			final double t = (double) (tick - a.tick()) / (b.tick() - a.tick());
			return new PreparedFrame(a, b, t, maxTick);
		}
		
		public boolean isEmpty() {
			return this.keyframes.isEmpty();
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
		
		private static Keyframe empty(final int tick, final Vector3d fallback) {
			return new Keyframe(tick, AnimationInterpolation.step(), fallback, fallback);
		}
		
		private Keyframe shift(final int tickShift) {
			return new Keyframe(this.tick + tickShift, this.interpolation, this.pre, this.post);
		}
	}
	
	public record PreparedFrame(Keyframe a, Keyframe b, double t, int duration) {
		
		private static PreparedFrame empty(final int duration, final Vector3d fallback) {
			return new PreparedFrame(
					Keyframe.empty(Integer.MIN_VALUE, fallback),
					Keyframe.empty(Integer.MAX_VALUE, fallback),
					1.0D,
					duration
			);
		}
		
		public boolean isEndpoint() {
			return this.t == 0.0D || this.t == 1.0D;
		}
		
		public boolean isStepOrLinear(final AnimationDetailing detailing) {
			final AnimationInterpolationKind kind = detailing.kind(this.a.interpolation, this.a.post, this.b.pre);
			return kind == AnimationInterpolationKind.STEP || kind == AnimationInterpolationKind.LINEAR;
		}
		
		public boolean isSkippable(final AnimationDetailing detailing) {
			return !this.isEndpoint() && this.isStepOrLinear(detailing);
		}
		
		public int left() {
			return this.a.tick > this.b.tick ? this.a.tick - this.duration : this.a.tick;
		}
		
		public int right() {
			return this.a.tick > this.b.tick ? this.b.tick + this.duration : this.b.tick;
		}
		
		public <T> T evaluate(final Interpolator<T> interpolator, final Function<Vector3d, T> vectorMapper) {
			if (this.t == 1.0D) {
				return vectorMapper.apply(this.b.post);
			}
			
			return interpolator.evaluate(
					this.a.interpolation(),
					vectorMapper.apply(this.a.post()),
					vectorMapper.apply(this.b.pre()),
					this.t
			);
		}
	}
	
	@FunctionalInterface
	public interface Interpolator<T> {
		
		T evaluate(AnimationInterpolation interpolation, T a, T b, double t);
	}
}
