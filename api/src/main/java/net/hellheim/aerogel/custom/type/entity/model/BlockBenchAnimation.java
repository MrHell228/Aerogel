package net.hellheim.aerogel.custom.type.entity.model;

import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.function.ToDoubleFunction;

import org.spongepowered.math.imaginary.Quaterniond;
import org.spongepowered.math.vector.Vector3d;

import net.hellheim.aerogel.custom.type.entity.model.BlockBenchModel.Animation;
import net.hellheim.aerogel.custom.type.entity.model.BlockBenchModel.Animation.Animator;
import net.hellheim.aerogel.custom.type.entity.model.BlockBenchModel.Animation.Animator.Keyframe;
import net.hellheim.aerogel.custom.type.entity.model.BlockBenchModel.Animation.Animator.Keyframe.Channel;
import net.hellheim.aerogel.custom.type.entity.model.BlockBenchModel.Animation.Animator.Keyframe.DataPoint.XYZ;
import net.hellheim.aerogel.custom.type.entity.model.BlockBenchModel.Animation.Animator.Keyframe.Handles;
import net.hellheim.aerogel.custom.type.entity.model.BlockBenchModel.Animation.Animator.Keyframe.Interpolation;

/** Converts editor channels into runtime motions once, when the model is registered. */
final class BlockBenchAnimation {

	private static final AnimationInterpolation.Linear LINEAR = AnimationInterpolation.Linear.INSTANCE;

	private BlockBenchAnimation() {
	}

	static ModelRig.Clip compile(final ModelRig rig, final Map<UUID, BlockBenchModel.Group> groups, final Animation animation) {
		final Map<String, ModelRig.Motion> motions = new HashMap<>();
		double length = animation.length();
		for (final var entry : animation.animators().entrySet()) {
			final BlockBenchModel.Group group = groups.get(entry.getKey());
			if (group == null || entry.getValue().keyframes().isEmpty()) {
				continue;
			}
			final Animator animator = entry.getValue();
			final Vector3d rest = group.rotation().rotation();
			final Track position = new Track(animator, Channel.POSITION);
			final Track rotation = new Track(animator, Channel.ROTATION);
			final Track scale = new Track(animator, Channel.SCALE);
			final boolean global = animator.globalRotation();
			final boolean quaternion = animator.quaternionInterpolation();
			final Quaterniond fixed = ModelMath.rot2quat(rest);
			motions.put(group.uniqueIdAsName(), time -> new ModelRig.Transform(
					position.sample(time, Vector3d.ZERO),
					rotation.frames().isEmpty() ? fixed : quaternion ? rotation.slerp(time, rest)
							: ModelMath.rot2quat(rest.add(rotation.sample(time, Vector3d.ZERO))),
					scale.sample(time, Vector3d.ONE), global));
			for (final Keyframe<?> frame : animator.keyframes()) {
				length = Math.max(length, frame.time());
			}
		}
		return rig.bind(length, animation.loop(), motions);
	}

	record Key(double time, Vector3d in, Vector3d out, Interpolation interpolation, Handles handles) {

		private static Key of(final Keyframe<?> frame) {
			final double factor = frame.channel() == Channel.POSITION ? 1.0 / 16 : 1;
			final Vector3d in = vector((XYZ) frame.dataPoints().getFirst(), factor);
			final Vector3d out = frame.dataPoints().size() == 1 ? in : vector((XYZ) frame.dataPoints().getLast(), factor);
			Handles handles = frame.handles();
			if (factor != 1 && frame.interpolation() == Interpolation.BEZIER) {
				handles = new Handles(handles.leftTime(), handles.leftValue().mul(factor),
						handles.rightTime(), handles.rightValue().mul(factor));
			}
			return new Key(frame.time(), in, out, frame.interpolation(), handles);
		}

		private static Vector3d vector(final XYZ point, final double factor) {
			return new Vector3d(point.x() * factor, point.y() * factor, point.z() * factor);
		}
	}

	record Track(List<Key> frames) {

		Track(final Animator animator, final Channel<XYZ> channel) {
			this(animator.keyframes().stream().filter(frame -> frame.channel() == channel)
					.map(Key::of).sorted(Comparator.comparingDouble(Key::time)).toList());
		}

		// First frame strictly after time. A split key uses its outgoing value at the key.
		private int next(final double time) {
			// Modulo can leave a looped sample just below a step key (0.35 % 0.3 < 0.05).
			final double boundary = time + 1E-9;
			int low = 0, high = this.frames.size();
			while (low < high) {
				final int mid = (low + high) >>> 1;
				if (this.frames.get(mid).time() <= boundary) {
					low = mid + 1;
				} else {
					high = mid;
				}
			}
			return low;
		}

		Quaterniond slerp(final double time, final Vector3d rest) {
			final int i = this.next(time);
			if (i == 0) {
				return ModelMath.rot2quat(rest.add(this.frames.getFirst().in()));
			}
			final Key a = this.frames.get(i - 1);
			final Quaterniond start = ModelMath.rot2quat(rest.add(a.out()));
			if (i == this.frames.size() || a.interpolation() == Interpolation.STEP || time <= a.time()) {
				return start;
			}
			final Key b = this.frames.get(i);
			return LINEAR.evaluateSmooth(start, ModelMath.rot2quat(rest.add(b.in())), (time - a.time()) / (b.time() - a.time()));
		}

		Vector3d sample(final double time, final Vector3d fallback) {
			if (this.frames.isEmpty()) {
				return fallback;
			}
			final int i = this.next(time);
			if (i == 0) {
				return this.frames.getFirst().in();
			}
			final Key a = this.frames.get(i - 1);
			final Vector3d start = a.out();
			if (time <= a.time() || i == this.frames.size() || a.interpolation() == Interpolation.STEP) {
				return start;
			}
			final Key b = this.frames.get(i);
			final Vector3d end = b.in();
			final double t = (time - a.time()) / (b.time() - a.time());
			if (a.interpolation() == Interpolation.CATMULLROM || b.interpolation() == Interpolation.CATMULLROM) {
				final Vector3d prev = i > 1 && a.in().equals(a.out()) ? this.frames.get(i - 2).out() : start;
				final Vector3d next = i + 1 < this.frames.size() && b.in().equals(b.out()) ? this.frames.get(i + 1).in() : end;
				final double smooth = t * t * (3 - 2 * t);
				return LINEAR.evaluate(start, end, smooth)
						.add(end.sub(prev).mul(0.5 * t * (1 - t) * (1 - t)))
						.add(next.sub(start).mul(0.5 * t * t * (t - 1)));
			}
			if (a.interpolation() == Interpolation.BEZIER || b.interpolation() == Interpolation.BEZIER) {
				return new Vector3d(bezier(a, b, t, Vector3d::x), bezier(a, b, t, Vector3d::y), bezier(a, b, t, Vector3d::z));
			}
			return LINEAR.evaluate(start, end, t);
		}

		private static double bezier(final Key a, final Key b, final double t, final ToDoubleFunction<Vector3d> axis) {
			final double span = b.time() - a.time();
			final double start = axis.applyAsDouble(a.out()), end = axis.applyAsDouble(b.in());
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
