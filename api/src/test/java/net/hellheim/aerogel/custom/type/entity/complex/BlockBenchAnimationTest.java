package net.hellheim.aerogel.custom.type.entity.complex;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.junit.jupiter.api.Assertions.assertFalse;

import java.io.IOException;
import java.io.InputStreamReader;
import java.io.UncheckedIOException;
import java.lang.reflect.Field;
import java.lang.reflect.InvocationHandler;
import java.lang.reflect.Proxy;
import java.nio.charset.StandardCharsets;

import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.spongepowered.api.Game;
import org.spongepowered.api.ResourceKey;
import org.spongepowered.api.Sponge;
import org.spongepowered.api.registry.FactoryProvider;
import org.spongepowered.math.vector.Vector3d;
import org.spongepowered.math.vector.Vector4d;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.mojang.serialization.Codec;
import com.mojang.serialization.JsonOps;

import net.hellheim.aerogel.custom.type.entity.complex.BlockBenchAnimation.Pose;
import net.hellheim.aerogel.custom.type.entity.complex.BlockBenchModel.Group;

class BlockBenchAnimationTest {

	private static Field game;
	private static Object previous;

	// Only the JSON side of the codec factories is needed without a running Sponge server.
	@BeforeAll
	static void bootstrap() throws ReflectiveOperationException {
		game = Sponge.class.getDeclaredField("game");
		game.setAccessible(true);
		previous = game.get(null);
		final FactoryProvider factories = proxy(FactoryProvider.class, (_, _, types) ->
				proxy((Class<?>) types[0], (_, method, args) -> switch (method.getName()) {
					case "catchDecoderException", "orCompressed" -> args[0];
					case "of" -> proxy(ResourceKey.class, (_, m, _) -> switch (m.getName()) {
						case "namespace" -> args[0];
						case "value" -> args[1];
						case "hashCode" -> args[1].hashCode();
						default -> throw new UnsupportedOperationException(m.getName());
					});
					default -> Codec.STRING;
				}));
		game.set(null, proxy(Game.class, (_, _, _) -> factories));
		BlockBenchModel.Element.ID_MAPPER.put("cube", BlockBenchModel.Element.Cube.MAP_CODEC);
	}

	@AfterAll
	static void restore() throws ReflectiveOperationException {
		game.set(null, previous);
	}

	private static <T> T proxy(final Class<T> type, final InvocationHandler handler) {
		return type.cast(Proxy.newProxyInstance(type.getClassLoader(), new Class<?>[] { type }, handler));
	}

	private static JsonObject model() {
		try (final var input = BlockBenchAnimationTest.class.getResourceAsStream("/wave.bbmodel")) {
			return JsonParser.parseReader(new InputStreamReader(input, StandardCharsets.UTF_8)).getAsJsonObject();
		} catch (final IOException e) {
			throw new UncheckedIOException(e);
		}
	}

	private static JsonObject animation(final JsonObject model) {
		return model.getAsJsonArray("animations").get(0).getAsJsonObject();
	}

	private static JsonObject arm(final JsonObject model) {
		return animation(model).getAsJsonObject("animators").getAsJsonObject("00000000-0000-0000-0000-000000000001");
	}

	@Test
	void nestedPose() {
		final BlockBenchModel model = BlockBenchModel.parse(model()).getOrThrow();
		final BlockBenchAnimation animation = new BlockBenchAnimation(model.animations().getFirst());
		final Group arm = (Group) model.root().getFirst();
		final Group hand = (Group) arm.members().getFirst();
		assertEquals(1, hand.members().size());
		final double time = animation.time(2.5);
		assertEquals(0.5, time);
		final Pose parent = animation.pose(arm, time, Pose.ROOT);
		final Pose child = animation.pose(hand, time, parent);
		final Vector4d point = child.matrix().transform(new Vector4d(1.25, 0, 0, 1));
		assertEquals(0, point.x(), 0.00001);
		assertEquals(2.5, point.y(), 0.00001);
		assertEquals(0, animation.time(1));
		assertTrue(BlockBenchModel.CODEC.encodeStart(JsonOps.INSTANCE, model).isSuccess());
	}

	@Test
	void holdAndStep() {
		final JsonObject json = model();
		animation(json).addProperty("loop", "hold");
		arm(json).getAsJsonArray("keyframes").forEach(frame -> frame.getAsJsonObject().addProperty("interpolation", "step"));
		final BlockBenchModel model = BlockBenchModel.parse(json).getOrThrow();
		final BlockBenchAnimation animation = new BlockBenchAnimation(model.animations().getFirst());
		final Group arm = (Group) model.root().getFirst();
		assertEquals(1, animation.time(5));
		assertEquals(1, animation.pose(arm, 0.99, Pose.ROOT).matrix().get(0, 0), 0.00001);
		assertEquals(-1, animation.pose(arm, 1, Pose.ROOT).matrix().get(0, 0), 0.00001);
	}

	@Test
	void curvesAndSplitFrames() {
		final JsonObject json = model();
		animation(json).addProperty("loop", "once");
		final var frames = arm(json).getAsJsonArray("keyframes");
		final JsonObject start = frames.get(1).getAsJsonObject();
		final JsonObject end = frames.get(0).getAsJsonObject();
		for (final var frame : frames) {
			frame.getAsJsonObject().addProperty("channel", "position");
			frame.getAsJsonObject().addProperty("interpolation", "bezier");
		}
		final var points = start.getAsJsonArray("data_points");
		points.add(points.get(0).deepCopy());
		points.get(0).getAsJsonObject().addProperty("z", -16);
		end.getAsJsonArray("data_points").get(0).getAsJsonObject().addProperty("z", 16);
		start.add("bezier_right_time", JsonParser.parseString("[0,0,1]"));
		start.add("bezier_right_value", JsonParser.parseString("[0,0,16]"));
		end.add("bezier_left_time", JsonParser.parseString("[0,0,-1]"));
		final BlockBenchModel model = BlockBenchModel.parse(json).getOrThrow();
		final BlockBenchAnimation animation = new BlockBenchAnimation(model.animations().getFirst());
		final Group arm = (Group) model.root().getFirst();
		assertFalse(animation.finished(1));
		assertTrue(animation.finished(1.05));
		assertEquals(0, animation.pose(arm, 0, Pose.ROOT).matrix().get(2, 3));
		assertEquals(0.875, animation.pose(arm, 0.5, Pose.ROOT).matrix().get(2, 3), 0.00001);

		start.addProperty("interpolation", "linear");
		end.addProperty("interpolation", "catmullrom");
		final BlockBenchModel curve = BlockBenchModel.parse(json).getOrThrow();
		final BlockBenchAnimation catmull = new BlockBenchAnimation(curve.animations().getFirst());
		assertEquals(0.203125, catmull.pose(arm, 0.25, Pose.ROOT).matrix().get(2, 3), 0.00001);
	}

	@Test
	void shortestRotationAndGlobalChild() {
		final JsonObject json = model();
		arm(json).addProperty("quaternion_interpolation", true);
		arm(json).getAsJsonArray("keyframes").get(0).getAsJsonObject().getAsJsonArray("data_points")
				.get(0).getAsJsonObject().addProperty("z", 270);
		animation(json).getAsJsonObject("animators").getAsJsonObject("00000000-0000-0000-0000-000000000002")
				.addProperty("rotation_global", true);
		final BlockBenchModel model = BlockBenchModel.parse(json).getOrThrow();
		final BlockBenchAnimation animation = new BlockBenchAnimation(model.animations().getFirst());
		final Group arm = (Group) model.root().getFirst();
		final Group hand = (Group) arm.members().getFirst();
		final Pose parent = animation.pose(arm, 0.5, Pose.ROOT);
		assertEquals(-Math.sqrt(0.5), parent.matrix().get(1, 0), 0.00001);
		assertEquals(0, animation.pose(hand, 0.5, parent).matrix().get(1, 0), 0.00001);
	}

	@Test
	void displayOriginAndQuarterTurn() {
		final Vector4d center = BlockBenchEntityModel.displayTransform(0.5).transform(new Vector4d(0.5, -0.5, 0.5, 1));
		assertEquals(0, center.x(), 0.00001);
		assertEquals(0, center.y(), 0.00001);
		assertEquals(0, center.z(), 0.00001);
		final var matrix = BB2MC.rotationToMatrix(new Vector3d(4, 0, 0), new Vector3d(0, 90, 0));
		final var rotation = BB2MC.rotationFromMatrix(matrix);
		assertEquals(90, rotation.rotation().y(), 0.00001);
		assertEquals(4, rotation.origin().x(), 0.00001);
	}
}
