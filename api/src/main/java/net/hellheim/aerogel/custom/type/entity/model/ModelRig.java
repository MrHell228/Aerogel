package net.hellheim.aerogel.custom.type.entity.model;

import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;

import org.spongepowered.math.imaginary.Quaterniond;
import org.spongepowered.math.matrix.Matrix4d;
import org.spongepowered.math.vector.Vector3d;

/**
 * Parent-first skeleton. Joint zero is the implicit model root.
 * Pivots are in model space, offsets in parent space, both in blocks.
 */
public final class ModelRig {

	private final List<Joint> joints;
	private final Matrix4d[] localRest;
	private final Frame rest;

	public ModelRig(final List<Joint> joints) {
		this.joints = List.copyOf(joints);
		this.localRest = new Matrix4d[this.joints.size()];
		final var ids = new HashSet<String>();
		for (int i = 0; i < this.joints.size(); i++) {
			final Joint joint = this.joints.get(i);
			if (joint.parent() < 0 || joint.parent() > i || !ids.add(joint.id())) {
				throw new IllegalArgumentException("Invalid parent or duplicate joint: " + joint.id());
			}
			this.localRest[i] = localMatrix(joint.pivot(), Vector3d.ZERO, joint.rotation(), Vector3d.ONE);
		}
		this.rest = this.evaluate(new Motion[this.joints.size()], 0);
	}

	public List<Joint> joints() {
		return this.joints;
	}

	public Frame rest() {
		return this.rest;
	}

	public record Joint(String id, int parent, Vector3d pivot, Quaterniond rotation) {

		public Joint {
			Objects.requireNonNull(id, "id");
			Objects.requireNonNull(pivot, "pivot");
			Objects.requireNonNull(rotation, "rotation");
		}
	}

	/** Rotation replaces the rest rotation. Global rotation is relative to the model root. */
	public record Transform(Vector3d offset, Quaterniond rotation, Vector3d scale, boolean global) {
	}

	/** A deterministic function of clip time. Repeated samples at the same time may be shared. */
	@FunctionalInterface
	public interface Motion {
		Transform sample(double seconds);
	}

	public enum Loop {
		ONCE, HOLD, LOOP
	}

	/** A read-only pose that can be shared by multiple displays and owners. */
	public final class Frame {

		private final Matrix4d[] matrices;

		private Frame(final Matrix4d[] matrices) {
			this.matrices = matrices;
		}

		public ModelRig rig() {
			return ModelRig.this;
		}

		public Matrix4d matrix(final int joint) {
			return this.matrices[joint];
		}
	}

	public Clip bind(final double length, final Loop loop, final Map<String, Motion> tracks) {
		if (!Double.isFinite(length) || length < 0) {
			throw new IllegalArgumentException("Invalid animation length: " + length);
		}
		final Motion[] motions = new Motion[this.joints.size()];
		int bound = 0;
		for (int i = 0; i < motions.length; i++) {
			motions[i] = tracks.get(this.joints.get(i).id());
			if (motions[i] != null) {
				bound++;
			}
		}
		if (bound != tracks.size()) {
			throw new IllegalArgumentException("Animation contains an unknown joint or missing motion");
		}
		return new Clip(length, Objects.requireNonNull(loop, "loop"), motions);
	}

	/** Server-thread playback. Retain only the most recent sample, independent of clip length. */
	public final class Clip {

		private final double length;
		private final Loop loop;
		private final Motion[] motions;
		private double lastTime = Double.NaN;
		private Frame lastFrame = ModelRig.this.rest;

		private Clip(final double length, final Loop loop, final Motion[] motions) {
			this.length = length;
			this.loop = loop;
			this.motions = motions;
		}

		public ModelRig rig() {
			return ModelRig.this;
		}

		public double length() {
			return this.length;
		}

		public boolean finished(final double elapsed) {
			return this.loop == Loop.ONCE && elapsed > this.length;
		}

		public Frame sample(final double elapsed) {
			if (!Double.isFinite(elapsed) || elapsed < 0) {
				throw new IllegalArgumentException("Invalid elapsed time: " + elapsed);
			}
			if (this.finished(elapsed)) {
				return rest;
			}
			double time = Math.min(elapsed, this.length);
			if (this.loop == Loop.LOOP && this.length > 0) {
				time = elapsed % this.length;
				if (Math.min(time, this.length - time) <= Math.ulp(elapsed)) {
					time = 0;
				}
			}
			if (time != this.lastTime) {
				this.lastFrame = evaluate(this.motions, time);
				this.lastTime = time;
			}
			return this.lastFrame;
		}
	}

	private Frame evaluate(final Motion[] motions, final double time) {
		final Matrix4d[] matrices = new Matrix4d[motions.length + 1];
		final Quaterniond[] rotations = new Quaterniond[matrices.length];
		matrices[0] = Matrix4d.IDENTITY;
		rotations[0] = Quaterniond.IDENTITY;
		for (int i = 0; i < motions.length; i++) {
			final Joint joint = this.joints.get(i);
			final int parent = joint.parent();
			final Matrix4d matrix;
			if (motions[i] == null) {
				matrix = this.localRest[i];
				rotations[i + 1] = parent == 0 ? joint.rotation() : rotations[parent].mul(joint.rotation());
			} else {
				final Transform transform = motions[i].sample(time);
				final Quaterniond local = transform.global()
						? rotations[parent].invert().mul(transform.rotation()) : transform.rotation();
				rotations[i + 1] = transform.global() || parent == 0 ? transform.rotation() : rotations[parent].mul(local);
				matrix = localMatrix(joint.pivot(), transform.offset(), local, transform.scale());
			}
			matrices[i + 1] = parent == 0 ? matrix : matrices[parent].mul(matrix);
		}
		return new Frame(matrices);
	}

	// T(pivot + offset) R S T(-pivot). Keep the full parent matrix, including shear.
	static Matrix4d localMatrix(final Vector3d pivot, final Vector3d offset, final Quaterniond rotation, final Vector3d scale) {
		final Matrix4d r = Matrix4d.createRotation(rotation);
		final Vector3d t = pivot.add(offset).sub(rotation.rotate(pivot.mul(scale)));
		return Matrix4d.from(
				r.get(0, 0) * scale.x(), r.get(0, 1) * scale.y(), r.get(0, 2) * scale.z(), t.x(),
				r.get(1, 0) * scale.x(), r.get(1, 1) * scale.y(), r.get(1, 2) * scale.z(), t.y(),
				r.get(2, 0) * scale.x(), r.get(2, 1) * scale.y(), r.get(2, 2) * scale.z(), t.z(),
				0, 0, 0, 1);
	}
}
