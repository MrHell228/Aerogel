package net.hellheim.aerogel.custom.type.entity.model.animation;

import org.spongepowered.api.registry.DefaultedRegistryType;
import org.spongepowered.math.imaginary.Quaterniond;
import org.spongepowered.math.matrix.Matrix4d;
import org.spongepowered.math.vector.Vector3d;

import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.function.Function;

import com.mojang.serialization.Codec;

import net.hellheim.aerogel.Aerogel;
import net.hellheim.aerogel.codec.list.RegistryCodecs;
import net.hellheim.aerogel.custom.type.entity.model.ModelMath;
import net.hellheim.aerogel.custom.type.entity.model.ModelTreeNode;

public record RawAnimation(int duration, Map<ModelTreeNode, Track> tracks) {

	public RawAnimation {
		if (duration <= 0) {
			throw new IllegalArgumentException("Animation duration must be positive");
		}
		tracks = Map.copyOf(tracks);
	}
	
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
		final Set<ModelTreeNode> visited = new HashSet<>();
		this.tracks.keySet().forEach(node -> removeDescendants(node, rootNodes, visited));
		
		final BakedAnimation.Frame baseFrame = new BakedAnimation.Frame(baseTransform, 0, this.duration, true);
		final BakedAnimation.Track baseTrack = BakedAnimation.Track.generate(this.duration, _ -> baseFrame);
		
		final Map<String, BakedAnimation.Track> tracks = new HashMap<>();
		rootNodes.forEach(rootNode ->
				this.bakeRecursive(detailing, baseTrack, rootNode, tracks));
		return new BakedAnimation(this, tracks);
	}
	
	private static void removeDescendants(final ModelTreeNode node, final Set<ModelTreeNode> roots, final Set<ModelTreeNode> visited) {
		if (visited.add(node)) {
			for (final ModelTreeNode child : node.children()) {
				roots.remove(child);
				removeDescendants(child, roots, visited);
			}
		}
	}
	
	private void bakeRecursive(
			final AnimationDetailing detailing, final BakedAnimation.Track parent,
			final ModelTreeNode node, final Map<String, BakedAnimation.Track> result
	) {
		final Track local = this.tracks.get(node);
		final BakedAnimation.Track track = local == null
				? parent : local.bake(this.duration, detailing, parent, node.animationPivot());
		result.put(node.nameForAnimation(), track);
		node.children().forEach(child -> this.bakeRecursive(detailing, track, child, result));
	}
	
	public record Track(
			TrackChannel translation, TrackChannel rotation, TrackChannel scale,
			boolean globalRotation, Optional<AnimationDetailing> defaultDetailing
	) {
		
		public BakedAnimation.Track bake(
				final int duration, final AnimationDetailing detailing, final BakedAnimation.Track parent
		) {
			return this.bake(duration, detailing, parent, Vector3d.ZERO);
		}

		private BakedAnimation.Track bake(
				final int duration, final AnimationDetailing detailing, final BakedAnimation.Track parent, final Vector3d pivot
		) {
			final Matrix4d fromPivot = Matrix4d.createTranslation(pivot.negate());
			return BakedAnimation.Track.generate(duration, tick -> {
				final BakedAnimation.Frame parentFrame = parent.frames().get(tick);
				
				final PreparedFrame preparedTranslation = this.translation.prepare(tick, duration);
				final PreparedFrame preparedRotation = this.rotation.prepare(tick, duration);
				final PreparedFrame preparedScale = this.scale.prepare(tick, duration, Vector3d.ONE);
				
				final Vector3d translation = preparedTranslation.evaluate(detailing::evaluate, Function.identity());
				final Quaterniond rotation = preparedRotation.evaluate(detailing::evaluate, ModelMath::rot2quat);
				final Vector3d scale = preparedScale.evaluate(detailing::evaluate, Function.identity());
				final Matrix4d selfTransform = ModelMath.transform(translation.add(pivot), rotation, scale).mul(fromPivot);
				final Matrix4d totalTransform = parentFrame.self().mul(selfTransform);
				
				final int nearestLeft = Math.max(Math.max(parentFrame.nearestLeft(), preparedTranslation.left()),
						Math.max(preparedRotation.left(), preparedScale.left()));
				
				final int nearestRight = Math.min(Math.min(parentFrame.nearestRight(), preparedTranslation.right()),
						Math.min(preparedRotation.right(), preparedScale.right()));
				
				final boolean skippable = parentFrame.skippable()
						&& preparedTranslation.isSkippable(detailing)
						&& preparedRotation.isSkippable(detailing)
						&& preparedScale.isSkippable(detailing);
				
				return new BakedAnimation.Frame(totalTransform, nearestLeft, nearestRight, skippable);
			});
		}
	}
	
	public record TrackChannel(List<Keyframe> keyframes) {
		
		public TrackChannel(final List<Keyframe> keyframes) {
			this.keyframes = keyframes.stream()
					.sorted(Comparator.comparingInt(Keyframe::tick))
					.toList();
		}
		
		public PreparedFrame prepare(final int tick, final int maxTick) {
			return this.prepare(tick, maxTick, Vector3d.ZERO);
		}

		private PreparedFrame prepare(final int tick, final int maxTick, final Vector3d fallback) {
			if (this.keyframes.size() <= 1) {
				final Vector3d value = this.keyframes.isEmpty() ? fallback : this.keyframes.getFirst().post();
				final Keyframe constant = new Keyframe(0, AnimationInterpolation.Step.INSTANCE, value, value);
				return new PreparedFrame(constant, constant, 0, maxTick);
			}
			final Keyframe a;
			final Keyframe b;
			if (tick < this.first()) {
				a = this.keyframes.getLast().at(this.last() - maxTick);
				b = this.keyframes.getFirst();
			} else if (tick >= this.last()) {
				a = this.keyframes.getLast();
				b = this.keyframes.getFirst().at(this.first() + maxTick);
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
			final double t = tick == a.tick() ? 0 : (double) (tick - a.tick()) / (b.tick() - a.tick());
			return new PreparedFrame(a, b, t, maxTick);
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

		private Keyframe at(final int tick) {
			return new Keyframe(tick, this.interpolation, this.pre, this.post);
		}
	}
	
	public record PreparedFrame(Keyframe a, Keyframe b, double t, int duration) {
		
		public boolean isEndpoint() {
			return this.t == 0.0D || this.t == 1.0D;
		}
		
		public boolean isStepOrLinear(final AnimationDetailing detailing) {
			final AnimationInterpolationKind kind = detailing.kind(this.a.interpolation, this.a.post, this.b.pre);
			return kind == AnimationInterpolationKind.STEP || kind == AnimationInterpolationKind.LINEAR;
		}
		
		public boolean isSkippable(final AnimationDetailing detailing) {
			if (this.a == this.b) {
				return true;
			}
			// Client interpolation cannot reproduce jumps or split keyframes.
			if (this.isEndpoint() || !this.b.pre.equals(this.b.post)) {
				return false;
			}
			return switch (detailing.kind(this.a.interpolation, this.a.post, this.b.pre)) {
				case STEP -> this.a.post.equals(this.b.pre);
				case LINEAR -> true;
				case OTHER -> false;
			};
		}
		
		public int left() {
			return this.a.tick;
		}
		
		public int right() {
			return this.a == this.b ? this.duration : this.b.tick;
		}
		
		public <T> T evaluate(final Interpolator<T> interpolator, final Function<Vector3d, T> vectorMapper) {
			if (this.t == 0.0D) {
				return vectorMapper.apply(this.a.post);
			} else if (this.t == 1.0D) {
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
