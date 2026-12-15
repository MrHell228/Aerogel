package net.hellheim.aerogel.custom.type.entity.model;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;
import java.util.Map;

import org.junit.jupiter.api.Test;
import org.spongepowered.math.imaginary.Quaterniond;
import org.spongepowered.math.vector.Vector3d;
import org.spongepowered.math.vector.Vector4d;

import net.hellheim.aerogel.custom.type.entity.model.BlockBenchAnimation.Key;
import net.hellheim.aerogel.custom.type.entity.model.BlockBenchAnimation.Track;
import net.hellheim.aerogel.custom.type.entity.model.BlockBenchModel.Animation.Animator.Keyframe.Handles;
import net.hellheim.aerogel.custom.type.entity.model.BlockBenchModel.Animation.Animator.Keyframe.Interpolation;
import net.hellheim.aerogel.custom.type.entity.model.ModelRig.Joint;
import net.hellheim.aerogel.custom.type.entity.model.ModelRig.Loop;
import net.hellheim.aerogel.custom.type.entity.model.ModelRig.Transform;

class BlockBenchAnimationTest {

	private static final double EPSILON = 1E-6;
	private static final Vector3d ZERO = Vector3d.ZERO;
	private static final Vector3d ONE = Vector3d.ONE;
	private static final Quaterniond IDENTITY = Quaterniond.IDENTITY;
	private static final Joint ARM = new Joint("arm", 0, ZERO, IDENTITY);
	private static final Joint HAND = new Joint("hand", 1, Vector3d.UNIT_X, IDENTITY);

	@Test
	void nestedPivotAndScale() {
		final ModelRig rig = new ModelRig(List.of(ARM, HAND));
		final var clip = rig.bind(1, Loop.LOOP, Map.of(
				"arm", time -> new Transform(ZERO, Quaterniond.fromAngleDegAxis(180 * time, Vector3d.UNIT_Z), ONE, false),
				"hand", _ -> new Transform(Vector3d.UNIT_X, IDENTITY, new Vector3d(2, 1, 1), false)));
		final Vector4d point = clip.sample(2.5).matrix(2).transform(new Vector4d(1.25, 0, 0, 1));
		assertEquals(0, point.x(), EPSILON);
		assertEquals(2.5, point.y(), EPSILON);
		assertSame(clip.sample(2.5), clip.sample(0.5));
	}

	@Test
	void nonUniformParentPreservesShear() {
		final var rig = new ModelRig(List.of(ARM, HAND));
		final var clip = rig.bind(1, Loop.HOLD, Map.of(
				"arm", _ -> new Transform(ZERO, IDENTITY, new Vector3d(2, 3, 1), false),
				"hand", _ -> new Transform(ZERO, Quaterniond.fromAngleDegAxis(45, Vector3d.UNIT_Z), ONE, false)));
		final var matrix = clip.sample(0).matrix(2);
		final var point = matrix.transform(new Vector4d(2, 0, 0, 1));
		assertEquals(2 + Math.sqrt(2), point.x(), EPSILON);
		assertEquals(3 / Math.sqrt(2), point.y(), EPSILON);
		assertEquals(-Math.sqrt(2), matrix.get(0, 1), EPSILON);
	}

	@Test
	void rotationAndGlobalChild() {
		final Track track = new Track(List.of(key(0, 0, Interpolation.LINEAR), key(1, 270, Interpolation.LINEAR)));
		final var rig = new ModelRig(List.of(ARM, HAND));
		final var clip = rig.bind(1, Loop.HOLD, Map.of(
				"arm", t -> new Transform(ZERO, track.slerp(t, ZERO), ONE, false),
				"hand", _ -> new Transform(ZERO, IDENTITY, ONE, true)));
		assertEquals(-Math.sqrt(0.5), clip.sample(0.5).matrix(1).get(1, 0), EPSILON);
		assertEquals(0, clip.sample(0.5).matrix(2).get(1, 0), EPSILON);
	}

	@Test
	void unanimatedChildFollowsItsParent() {
		final ModelRig rig = new ModelRig(List.of(ARM, HAND));
		final var clip = rig.bind(1, Loop.HOLD, Map.of(
				"arm", time -> new Transform(Vector3d.UNIT_Y.mul(time), IDENTITY, ONE, false)));
		assertEquals(rig.rest().matrix(2), clip.sample(0).matrix(2));
		assertEquals(0.5, clip.sample(0.5).matrix(2).get(1, 3), EPSILON);
		assertEquals(0, rig.rest().matrix(2).get(1, 3), EPSILON);
	}

	@Test
	void playbackBoundaries() {
		final ModelRig rig = new ModelRig(List.of(ARM));
		final var once = rig.bind(1, Loop.ONCE, Map.of());
		assertFalse(once.finished(1));
		assertTrue(once.finished(1.05));
		assertSame(rig.rest(), once.sample(1.05));
		final var hold = rig.bind(1, Loop.HOLD, Map.of());
		assertSame(hold.sample(1), hold.sample(2));
		final var loop = rig.bind(0.1, Loop.LOOP, Map.of());
		assertSame(loop.sample(0), loop.sample(0.3));
		final var still = rig.bind(0, Loop.LOOP, Map.of());
		assertSame(still.sample(0), still.sample(42));
		assertThrows(IllegalArgumentException.class, () -> new ModelRig(List.of(HAND)));
		assertThrows(IllegalArgumentException.class, () -> new ModelRig(List.of(ARM, ARM)));
	}

	private static Key key(final double time, final double z, final Interpolation interpolation) {
		final Vector3d value = Vector3d.UNIT_Z.mul(z);
		return new Key(time, value, value, interpolation, Handles.DEFAULT);
	}

	@Test
	void splitKeysStepAndCurves() {
		final Key split = new Key(1, ZERO, ONE, Interpolation.STEP, Handles.DEFAULT);
		final Track step = new Track(List.of(key(0, 0, Interpolation.LINEAR), split, key(2, 2, Interpolation.LINEAR)));
		assertEquals(ZERO, step.sample(0.99, ZERO));
		assertEquals(ONE, step.sample(1, ZERO));
		assertEquals(ONE, step.sample(1.5, ZERO));
		final Track curve = new Track(List.of(key(0, 0, Interpolation.LINEAR), key(1, 1, Interpolation.CATMULLROM)));
		assertEquals(0.203125, curve.sample(0.25, ZERO).z(), EPSILON);
		final Track bezier = new Track(List.of(
				new Key(0, ZERO, ZERO, Interpolation.BEZIER, new Handles(ZERO, ZERO, ONE.mul(0.25), ONE)),
				new Key(1, ONE, ONE, Interpolation.BEZIER, new Handles(ONE.mul(-0.25), ZERO, ZERO, ZERO))));
		assertEquals(0.875, bezier.sample(0.5, ZERO).z(), EPSILON);
	}

	@Test
	void stepKeyDoesNotSlipOneTickAfterLooping() {
		final Track track = new Track(List.of(key(0, 0, Interpolation.STEP), key(0.05, 1, Interpolation.STEP)));
		final ModelRig rig = new ModelRig(List.of(ARM));
		final var clip = rig.bind(0.3, Loop.LOOP, Map.of(
				"arm", time -> new Transform(track.sample(time, ZERO), IDENTITY, ONE, false)));
		assertEquals(0, clip.sample(0.3).matrix(1).get(2, 3));
		assertEquals(1, clip.sample(0.35).matrix(1).get(2, 3));
		assertEquals(1, clip.sample(3000.05).matrix(1).get(2, 3));
	}

	@Test
	void displayOrigin() {
		final Vector4d center = BB2MC.displayTransform(0.5).transform(new Vector4d(0.5, -0.5, 0.5, 1));
		assertEquals(0, center.x(), EPSILON);
		assertEquals(0, center.y(), EPSILON);
		assertEquals(0, center.z(), EPSILON);
	}
}
