package net.hellheim.aerogel.custom.type.entity.complex;

import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.function.ToDoubleFunction;

import org.spongepowered.math.GenericMath;
import org.spongepowered.math.imaginary.Quaterniond;
import org.spongepowered.math.matrix.Matrix4d;
import org.spongepowered.math.vector.Vector3d;

import net.hellheim.aerogel.custom.type.entity.complex.BlockBenchModel.Animation;
import net.hellheim.aerogel.custom.type.entity.complex.BlockBenchModel.Animation.Animator;
import net.hellheim.aerogel.custom.type.entity.complex.BlockBenchModel.Animation.Animator.Keyframe;
import net.hellheim.aerogel.custom.type.entity.complex.BlockBenchModel.Animation.Animator.Keyframe.Channel;
import net.hellheim.aerogel.custom.type.entity.complex.BlockBenchModel.Animation.Animator.Keyframe.DataPoint.XYZ;
import net.hellheim.aerogel.custom.type.entity.complex.BlockBenchModel.Animation.Animator.Keyframe.Interpolation;

/**
 * Sorted bone tracks shared by all instances of a model. Times are in seconds.
 */
public final class BlockBenchAnimation {

	private final Animation animation;
	private final Map<UUID, Bone> bones = new HashMap<>();
	private final double length;

	public BlockBenchAnimation(final Animation animation) {
		this.animation = animation;
		animation.animators().forEach((id, animator) -> this.bones.put(id, new Bone(animator)));
		this.length = Math.max(animation.length(), animation.animators().values().stream()
				.flatMap(animator -> animator.keyframes().stream()).mapToDouble(Keyframe::time).max().orElse(0));
	}

	public Animation animation() {
		return this.animation;
	}

	public double length() {
		return this.length;
	}

	public boolean finished(final double elapsed) {
		return this.animation.loop() == Animation.Loop.ONCE && elapsed > this.length;
	}

	public double time(final double elapsed) {
		if (this.length == 0) {
			return 0;
		}
		if (this.animation.loop() != Animation.Loop.LOOP) {
			return Math.min(elapsed, this.length);
		}
		final double time = elapsed % this.length;
		return this.length - time <= Math.ulp(elapsed) ? 0 : time;
	}

	Pose pose(final BlockBenchModel.Group group, final double time, final Pose parent) {
		return this.bones.getOrDefault(group.uuid(), Bone.DEFAULT).pose(group.rotation(), time, parent);
	}

	record Pose(Matrix4d matrix, Quaterniond rotation) {

		static final Pose ROOT = new Pose(Matrix4d.IDENTITY, Quaterniond.IDENTITY);
	}

	record Bone(Track position, Track rotation, Track scale, boolean global, boolean quaternion) {

		static final Bone DEFAULT = new Bone(Track.EMPTY, Track.EMPTY, Track.EMPTY, false, false);

		Bone(final Animator animator) {
			this(new Track(animator, Channel.POSITION), new Track(animator, Channel.ROTATION),
					new Track(animator, Channel.SCALE), animator.globalRotation(), animator.quaternionInterpolation());
		}

		Pose pose(final BlockBenchModel.Rotation rest, final double time, final Pose parent) {
			final Vector3d origin = rest.origin().div(16);
			final Vector3d offset = this.position.sample(time, Vector3d.ZERO).div(16);
			final Vector3d scale = this.scale.sample(time, Vector3d.ONE);
			final Quaterniond rotation = this.quaternion
					? this.rotation.slerp(time, rest.rotation())
					: BB2MC.rotation(rest.rotation().add(this.rotation.sample(time, Vector3d.ZERO)));
			final Quaterniond local = this.global ? parent.rotation().invert().mul(rotation) : rotation;

			// Blockbench stores pivots in model space, including those of nested groups.
			final Matrix4d matrix = parent.matrix()
					.mul(Matrix4d.createTranslation(origin.add(offset)))
					.mul(Matrix4d.createRotation(local))
					.mul(Matrix4d.createScaling(scale.x(), scale.y(), scale.z(), 1))
					.mul(Matrix4d.createTranslation(origin.negate()));
			return new Pose(matrix, parent.rotation().mul(local));
		}
	}

	private record Track(List<Keyframe<?>> frames) {

		static final Track EMPTY = new Track(List.of());

		Track(final Animator animator, final Channel<XYZ> channel) {
			this(animator.keyframes().stream().filter(frame -> frame.channel() == channel)
					.sorted(Comparator.comparingDouble(Keyframe::time)).toList());
		}

		private static Vector3d point(final Keyframe<?> frame, final boolean outgoing) {
			final XYZ xyz = (XYZ) (outgoing ? frame.dataPoints().getLast() : frame.dataPoints().getFirst());
			return new Vector3d(xyz.x(), xyz.y(), xyz.z());
		}

		// First frame strictly after time. A split key uses its outgoing value at the key.
		private int next(final double time) {
			int low = 0, high = this.frames.size();
			while (low < high) {
				final int mid = (low + high) >>> 1;
				if (this.frames.get(mid).time() <= time) {
					low = mid + 1;
				} else {
					high = mid;
				}
			}
			return low;
		}

		Quaterniond slerp(final double time, final Vector3d rest) {
			final int i = this.next(time);
			if (i == 0 || i == this.frames.size()) {
				return BB2MC.rotation(rest.add(this.sample(time, Vector3d.ZERO)));
			}
			final Keyframe<?> a = this.frames.get(i - 1), b = this.frames.get(i);
			final Quaterniond start = BB2MC.rotation(rest.add(point(a, true)));
			return a.interpolation() == Interpolation.STEP ? start
					: GenericMath.slerp(start, BB2MC.rotation(rest.add(point(b, false))), (time - a.time()) / (b.time() - a.time()));
		}

		Vector3d sample(final double time, final Vector3d fallback) {
			if (this.frames.isEmpty()) {
				return fallback;
			}
			final int i = this.next(time);
			if (i == 0) {
				return point(this.frames.getFirst(), false);
			}
			final Keyframe<?> a = this.frames.get(i - 1);
			final Vector3d start = point(a, true);
			if (a.time() == time || i == this.frames.size() || a.interpolation() == Interpolation.STEP) {
				return start;
			}
			final Keyframe<?> b = this.frames.get(i);
			final Vector3d end = point(b, false);
			final double t = (time - a.time()) / (b.time() - a.time());
			if (a.interpolation() == Interpolation.CATMULLROM || b.interpolation() == Interpolation.CATMULLROM) {
				final Vector3d prev = i > 1 && a.dataPoints().size() == 1 ? point(this.frames.get(i - 2), true) : start;
				final Vector3d next = i + 1 < this.frames.size() && b.dataPoints().size() == 1 ? point(this.frames.get(i + 1), false) : end;
				final double smooth = t * t * (3 - 2 * t);
				return GenericMath.lerp(start, end, smooth)
						.add(end.sub(prev).mul(0.5 * t * (1 - t) * (1 - t)))
						.add(next.sub(start).mul(0.5 * t * t * (t - 1)));
			}
			if (a.interpolation() == Interpolation.BEZIER || b.interpolation() == Interpolation.BEZIER) {
				return new Vector3d(bezier(a, b, t, Vector3d::x), bezier(a, b, t, Vector3d::y), bezier(a, b, t, Vector3d::z));
			}
			return GenericMath.lerp(start, end, t);
		}

		private static double bezier(final Keyframe<?> a, final Keyframe<?> b, final double t, final ToDoubleFunction<Vector3d> axis) {
			final double span = b.time() - a.time();
			final double start = axis.applyAsDouble(point(a, true)), end = axis.applyAsDouble(point(b, false));
			final boolean left = a.interpolation() == Interpolation.BEZIER, right = b.interpolation() == Interpolation.BEZIER;
			final double x1 = left ? Math.clamp(axis.applyAsDouble(a.handles().rightTime()) / span, 0, 1) : 0;
			final double x2 = right ? Math.clamp(1 + axis.applyAsDouble(b.handles().leftTime()) / span, 0, 1) : 1;
			double lo = 0, hi = 1;
			for (int i = 0; i < 24; i++) {
				final double u = (lo + hi) / 2;
				if (cubic(0, x1, x2, 1, u) < t) {
					lo = u;
				} else {
					hi = u;
				}
			}
			return cubic(start, start + (left ? axis.applyAsDouble(a.handles().rightValue()) : 0),
					end + (right ? axis.applyAsDouble(b.handles().leftValue()) : 0), end, (lo + hi) / 2);
		}

		private static double cubic(final double a, final double b, final double c, final double d, final double t) {
			final double s = 1 - t;
			return a * s * s * s + 3 * b * s * s * t + 3 * c * s * t * t + d * t * t * t;
		}
	}
}
