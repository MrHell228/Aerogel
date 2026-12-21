package net.hellheim.aerogel.custom.type.entity.model.animation;

import org.spongepowered.api.util.Nameable;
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

import net.hellheim.aerogel.custom.type.entity.model.ModelMath;
import net.hellheim.aerogel.custom.type.entity.model.ModelTreeNode;

public record RawAnimation(String name, int duration, Map<ModelTreeNode, Track> tracks) implements Nameable {
	
	public BakedAnimation bake(final AnimationDetailing detailing, final Matrix4d baseTransform) {
		final Set<ModelTreeNode> rootNodes = new HashSet<>(this.tracks.keySet());
		this.tracks.keySet().forEach(node -> RawAnimation.iterate(node, rootNodes::remove));
		
		final BakedAnimation.Frame baseFrame = BakedAnimation.Frame.of(baseTransform);
		final BakedAnimation.Track baseTrack = BakedAnimation.Track.generate(this.duration, _ -> baseFrame);
		
		final Map<ModelTreeNode, BakedAnimation.Track> tracks = new HashMap<>();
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
			action.accept(node);
			RawAnimation.iterate(child, action);
		});
	}
	
	private void bakeRecursive(
			final AnimationDetailing detailing, final BakedAnimation.Track parent,
			final TreeNode node, final Map<ModelTreeNode, BakedAnimation.Track> result
	) {
		final BakedAnimation.Track track = node.track
				.map(t -> t.bake(this.duration, detailing, parent))
				.orElse(parent);
		result.put(node.node, track);
		node.children.forEach(child -> this.bakeRecursive(detailing, track, child, result));
	}
	
	private record TreeNode(ModelTreeNode node, Optional<Track> track, List<TreeNode> children) {
	}
	
	public record Track(
			TrackChannel translation, TrackChannel rotation, TrackChannel scale,
			boolean globalRotation, Optional<AnimationDetailing> defaultDetailing
	) {
		
		public BakedAnimation.Track bake(
				final int duration, final AnimationDetailing detailing, final BakedAnimation.Track parent
		) {
			return BakedAnimation.Track.generate(duration, tick -> {
				// TODO make step & linear changes skippable
				final Vector3d translation = this.translation.evaluate(tick, duration, detailing::evaluate, Function.identity());
				final Vector3d rotation = this.rotation.evaluate(tick, duration, detailing::evaluate, Function.identity());
				final Vector3d scale = this.scale.evaluate(tick, duration, detailing::evaluate, Function.identity());
				final Matrix4d selfTransform = ModelMath.transform(translation, rotation, scale);
				final Matrix4d totalTransform = parent.frames().get(tick).self().mul(selfTransform);
				return BakedAnimation.Frame.of(totalTransform);
			});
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
