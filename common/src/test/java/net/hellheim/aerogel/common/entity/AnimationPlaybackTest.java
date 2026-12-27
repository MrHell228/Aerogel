package net.hellheim.aerogel.common.entity;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;

import org.junit.jupiter.api.Test;
import org.spongepowered.math.matrix.Matrix4d;
import org.spongepowered.math.vector.Vector3d;

import com.mojang.serialization.Codec;

import net.hellheim.aerogel.custom.type.entity.model.EntityDisplay;
import net.hellheim.aerogel.custom.type.entity.model.ModelTreeNode;
import net.hellheim.aerogel.custom.type.entity.model.animation.AnimationDetailing;
import net.hellheim.aerogel.custom.type.entity.model.animation.AnimationInterpolation;
import net.hellheim.aerogel.custom.type.entity.model.animation.RawAnimation;
import net.hellheim.aerogel.custom.type.entity.model.animation.RawAnimation.Keyframe;
import net.hellheim.aerogel.custom.type.entity.model.animation.RawAnimation.Track;
import net.hellheim.aerogel.custom.type.entity.model.animation.RawAnimation.TrackChannel;
import net.hellheim.aerogel.custom.type.entity.model.type.EntityModel;

class AnimationPlaybackTest {
	private static final AnimationDetailing DETAIL = AnimationDetailing.Regular.INSTANCE;
	private static final TrackChannel EMPTY = new TrackChannel(List.of());
	private static final Node HAND = new Node("hand", List.of());
	private static final Node ARM = new Node("arm", List.of(HAND));

	private record Node(String nameForAnimation, List<Node> children, Vector3d animationPivot) implements ModelTreeNode {
		Node(final String name, final List<Node> children) {
			this(name, children, Vector3d.ZERO);
		}

		@Override
		public UUID uniqueId() {
			return UUID.nameUUIDFromBytes(this.nameForAnimation.getBytes(java.nio.charset.StandardCharsets.UTF_8));
		}
	}

	private static Keyframe key(final int tick, final double x) {
		final Vector3d value = new Vector3d(x, 0, 0);
		return new Keyframe(tick, AnimationInterpolation.Linear.INSTANCE, value, value);
	}

	private static Track position(final Keyframe... keys) {
		return new Track(new TrackChannel(List.of(keys)), EMPTY, EMPTY, false, Optional.empty());
	}

	@Test
	void nestedTracksComposeOnceThroughUnanimatedGroups() {
		final Node root = new Node("root", List.of(ARM));
		final var animation = new RawAnimation(4, Map.of(
				root, position(key(0, 0), key(4, 4)),
				HAND, position(key(0, 1))));
		final var tracks = animation.bake(DETAIL, Matrix4d.IDENTITY).tracks();
		assertEquals(3, tracks.size());
		for (int tick = 0; tick <= 4; tick++) {
			assertEquals(tick, tracks.get("arm").frames().get(tick).self().get(0, 3));
			assertEquals(tick + 1, tracks.get("hand").frames().get(tick).self().get(0, 3));
		}
	}

	@Test
	void rotationOnlyPreservesUnitScaleAndIncludesLastSample() {
		final Node pivot = new Node("elbow", List.of(HAND), Vector3d.UNIT_Y);
		final var rotation = new TrackChannel(List.of(key(0, 0), key(4, 90)));
		final var track = new Track(EMPTY, rotation, EMPTY, false, Optional.empty());
		final var animation = new RawAnimation(4, Map.of(pivot, track));
		final var frames = animation.bake(DETAIL, Matrix4d.IDENTITY).tracks().get("hand").frames();
		assertEquals(Matrix4d.IDENTITY, frames.get(0).self());
		assertEquals(1, frames.get(4).self().get(2, 1), 1e-6);
		assertEquals(0, frames.get(4).self().get(1, 1), 1e-6);
		assertEquals(1, frames.get(4).self().get(1, 3), 1e-6);
		assertEquals(-1, frames.get(4).self().get(2, 3), 1e-6);
	}

	@Test
	void wrapsSparseChannelsAndHandlesCoincidentKeys() {
		final var track = position(key(1, 1), key(1, 2), key(3, 4));
		final var frames = new RawAnimation(4, Map.of(ARM, track)).bake(DETAIL, Matrix4d.IDENTITY)
				.tracks().get("arm").frames();
		assertEquals(2, frames.get(1).self().get(0, 3));
		assertEquals(3, frames.get(2).self().get(0, 3));
		assertEquals(4, frames.get(3).self().get(0, 3));
		assertEquals(frames.get(0).self(), frames.get(4).self());
		assertEquals(1, frames.get(0).nearestRight());
		assertEquals(4, frames.get(3).nearestRight());
	}

	@Test
	void displayReceivesDistinctEndTargetAndResetsAfterLastTick() {
		final var animation = new RawAnimation(4, Map.of(ARM, position(key(0, 0), key(4, 4))));
		final var display = new EntityDisplayImpl(null);
		final var model = new RecordingModel();
		display.add(PART, new Part("hand", model));
		display.getOrCreate(animation, DETAIL).start();
		assertEquals(List.of(new Update(0, 0), new Update(4, 4)), model.updates);
		for (int i = 0; i < 4; i++) {
			display.tick();
		}
		assertEquals(new Update(4, 0), model.updates.getLast());
		assertTrue(display.get(animation).isPresent());
		display.tick();
		assertEquals(new Update(0, 0), model.updates.getLast());
		assertFalse(display.get(animation).isPresent());
	}

	@Test
	void implicitStartAndLoopApplyTheFirstPoseEvenWhenItIsConstant() {
		final var animation = new RawAnimation(2, Map.of(ARM, position(key(0, 7))));
		final var display = new EntityDisplayImpl(null);
		final var model = new RecordingModel();
		display.add(PART, new Part("arm", model));
		display.getOrCreate(animation, DETAIL).loop(true);
		display.tick();
		assertEquals(new Update(7, 0), model.updates.getFirst());
		model.updates.clear();
		display.tick();
		display.tick();
		assertEquals(new Update(7, 0), model.updates.getFirst());
		assertTrue(display.get(animation).isPresent());
	}

	@Test
	void stepDoesNotInterpolateEarlyAndPauseStopsAdvancement() {
		final var start = new Keyframe(0, AnimationInterpolation.Step.INSTANCE, Vector3d.ZERO, Vector3d.ZERO);
		final var animation = new RawAnimation(4, Map.of(ARM, position(start, key(4, 4))));
		final var display = new EntityDisplayImpl(null);
		final var model = new RecordingModel();
		display.add(PART, new Part("arm", model));
		final var instance = display.getOrCreate(animation, DETAIL);
		instance.start();
		assertEquals(List.of(new Update(0, 0)), model.updates);
		instance.speed(2).pause(true);
		display.tick();
		instance.pause(false);
		display.tick();
		assertEquals(new Update(0, 0), model.updates.getLast());
		display.tick();
		assertEquals(new Update(4, 0), model.updates.getLast());
	}

	@Test
	void replacementPicksUpActivePoseAndDetachesOldModel() {
		final var animation = new RawAnimation(5, Map.of(ARM, position(key(0, 0), key(5, 5))));
		final var display = new EntityDisplayImpl(null);
		final var first = new RecordingModel();
		final var replacement = new RecordingModel();
		display.getOrCreate(animation, DETAIL).speed(3).start();
		display.add(PART, new Part("arm", first));
		display.tick();
		display.add(PART, new Part("arm", replacement));
		assertEquals(new Update(3, 0), replacement.updates.getFirst());
		display.tick();
		assertEquals(new Update(3, 0), first.updates.getLast());
		assertEquals(new Update(5, 0), replacement.updates.getLast());
		display.clear();
		assertFalse(display.get(animation).isPresent());
	}

	private record Part(String name, RecordingModel model) implements EntityModel.Config {}

	private static final EntityModel.Type<RecordingModel, Part> PART = new EntityModel.Type<>() {
		@Override
		public RecordingModel load(final EntityDisplay.ModelController controller, final Part part) {
			controller.add(part.model(), part.name());
			return part.model();
		}

		@Override
		public Part save(final EntityDisplay.ModelController controller, final RecordingModel model) {
			throw new UnsupportedOperationException();
		}

		@Override
		public Codec<Part> configCodec() {
			throw new UnsupportedOperationException();
		}
	};

	private record Update(double x, int duration) {}

	private static final class RecordingModel implements EntityModel {
		final List<Update> updates = new ArrayList<>();

		@Override
		public void tick(final EntityDisplay.ModelController controller) {}

		@Override
		public void apply(final Matrix4d transform, final int duration) {
			this.updates.add(new Update(transform.get(0, 3), duration));
		}
	}
}
