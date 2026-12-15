package net.hellheim.aerogel.test;

import java.io.IOException;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.UUID;

import org.spongepowered.api.ResourceKey;
import org.spongepowered.api.Server;
import org.spongepowered.api.Sponge;
import org.spongepowered.api.command.exception.CommandException;
import org.spongepowered.api.data.Keys;
import org.spongepowered.api.entity.EntityTypes;
import org.spongepowered.api.event.Listener;
import org.spongepowered.api.event.lifecycle.RegisterRegistryValueEvent;
import org.spongepowered.api.event.lifecycle.StartedEngineEvent;
import org.spongepowered.api.scheduler.Task;
import org.spongepowered.api.util.Ticks;
import org.spongepowered.math.vector.Vector3d;
import org.spongepowered.math.vector.Vector4d;
import org.spongepowered.plugin.builtin.jvm.Plugin;

import com.google.gson.JsonParser;

import net.hellheim.aerogel.custom.type.entity.model.AnimatedEntityModel;
import net.hellheim.aerogel.custom.type.entity.model.BB2MC;
import net.hellheim.aerogel.custom.type.entity.model.BlockBenchModel;
import net.hellheim.aerogel.custom.type.entity.model.EntityModel;
import net.hellheim.aerogel.custom.type.entity.model.ModelMath;
import net.hellheim.aerogel.resourcepack.Model;
import net.hellheim.aerogel.resourcepack.item.ItemDefinition;
import net.hellheim.aerogel.resourcepack.item.ItemModel;
import net.hellheim.aerogel.util.TaskUtil;

@Plugin("aerogel_test")
public final class BlockBenchServerTest {

	@Listener
	public void register(final RegisterRegistryValueEvent.GameScoped event) throws IOException {
		try (final var reader = new InputStreamReader(Objects.requireNonNull(
				getClass().getResourceAsStream("/wave.bbmodel")), StandardCharsets.UTF_8)) {
			final var model = BlockBenchModel.parse(JsonParser.parseReader(reader)).getOrThrow();
			final var still = new BlockBenchModel(model.elements(), model.groups(), model.outliner(), model.textures(), List.of());
			final var wave = model.animations().getFirst();
			final var duplicate = new BlockBenchModel.Animation(UUID.randomUUID(), wave.name(), wave.length(),
					wave.animators(), wave.effects(), wave.loop());
			final var partial = new BlockBenchModel(model.elements(), model.groups(), model.outliner().getFirst().children(),
					model.textures(), List.of(wave, duplicate));
			event.registry(ItemDefinition.registry(), step ->
					step.register(ResourceKey.of("aerogel_test", "still"), ItemModel.empty().asDefinition()));
			event.registry(BlockBenchModel.registry(), step -> {
				step.register(ResourceKey.of("aerogel_test", "wave"), model);
				step.register(ResourceKey.of("aerogel_test", "still"), still);
				step.register(ResourceKey.of("aerogel_test", "partial"), partial);
				step.register(ResourceKey.of("aerogel_test", "empty"),
						new BlockBenchModel(Map.of(), Map.of(), List.of(), List.of(), List.of()));
			});
		}
	}

	@Listener
	public void verify(final StartedEngineEvent<Server> event) {
		verifyTransforms();
		verifyRegistration();
		verifyPlayback(event.engine());
	}

	private static void verifyTransforms() {
		final var rotation = ModelMath.mat2rot(ModelMath.rot2mat(new Vector3d(4, 0, 0), new Vector3d(0, 90, 0)));
		check(Math.abs(rotation.rotation().y() - 90) < 1E-6 && Math.abs(rotation.origin().x() - 4) < 1E-6, "Quarter turn");

		final var turn = ModelMath.rot2mat(Vector3d.ZERO, new Vector3d(0, 0, 90));
		final var reverse = ModelMath.rot2mat(Vector3d.UNIT_X, new Vector3d(0, 0, -90));
		final var cube = new BlockBenchModel.Element.Cube(UUID.randomUUID(), "cube", Vector3d.ZERO, Vector3d.ONE,
				new BlockBenchModel.Rotation(Vector3d.ZERO, Vector3d.ZERO), 0, Map.of());
		final var part = BB2MC.convertCube(cube, turn.mul(reverse), 1, _ -> { throw new AssertionError(); });
		check(part.from().distance(new Vector3d(-1, 1, 0)) < 1E-6, "Translation after cancelling rotations");
	}

	private static void verifyRegistration() {
		Model.registry().get().value(BB2MC.flattenedKey(ResourceKey.of("aerogel_test", "empty")));
		final var partial = AnimatedEntityModel.registry().get().value(ResourceKey.of("aerogel_test", "partial"));
		check(partial.clips().size() == 2 && partial.clips().containsKey("wave"), "Duplicate clips");
		check(partial.rig().joints().size() == 1, "Animation must ignore groups outside the hierarchy");
		final var key = ResourceKey.of("aerogel_test", "still");
		check(ItemDefinition.registry().get().value(key).model() == ItemModel.empty(), "Explicit item was replaced");
		final var still = AnimatedEntityModel.registry().get().value(key);
		check(still.clips().isEmpty() && still.parts().size() == 1, "Static model with shared source groups");
	}

	private static void verifyPlayback(final Server server) {
		final var key = ResourceKey.of("aerogel_test", "wave");
		final AnimatedEntityModel model = AnimatedEntityModel.registry().get().value(key);
		final var frame = model.clips().get("wave").sample(0.5);
		final var point = frame.matrix(2).transform(new Vector4d(1.25, 0, 0, 1));
		check(Math.abs(point.x()) < 1E-6 && Math.abs(point.y() - 2.5) < 1E-6, "Nested pose");
		check(model.parts().size() == 1, "Empty parent must not spawn a display");
		ItemDefinition.registry().get().value(key);
		Model.registry().get().value(BB2MC.flattenedKey(key));

		final var world = server.worldManager().world(ResourceKey.minecraft("overworld")).orElseThrow();
		world.loadChunk(0, 0, 0, true).orElseThrow();
		final var owner = world.createEntity(EntityTypes.MARKER.get(), new Vector3d(0, 64, 0));
		// Keep the test chunk active on an empty server until the delayed assertions finish.
		forceload(server, "add");
		final Runnable cleanup = () -> {
			owner.remove();
			forceload(server, "remove");
		};
		try {
			check(world.spawnEntity(owner), "Owner spawn");
			try (final var manual = model.instance()) {
				final EntityModel callbacks = manual;
				final var part = callbacks.create(owner).findFirst().orElseThrow();
				final var initial = part.require(Keys.MATRIX);
				callbacks.onYawChange(0, 90);
				final var turned = part.require(Keys.MATRIX);
				check(!initial.equals(turned), "Yaw callback");
				callbacks.onPitchChange(0, 45);
				check(!turned.equals(part.require(Keys.MATRIX)), "Pitch callback");
				manual.play("wave");
				final var first = part.require(Keys.MATRIX);
				callbacks.tick();
				check(!first.equals(part.require(Keys.MATRIX)), "Manual tick");
			}
			final var instance = model.spawn(owner);
			final var display = instance.displays().getFirst();
			final var item = display.require(Keys.ITEM_STACK_SNAPSHOT).require(Keys.MODEL);
			ItemDefinition.registry().get().value(item);
			Model.registry().get().value(item);
			final var rest = display.require(Keys.MATRIX);
			instance.play("wave");
			final var start = display.require(Keys.MATRIX);
			TaskUtil.server(Sponge.pluginManager().plugin("aerogel_test").orElseThrow(),
					Task.builder().delay(Ticks.of(3)).execute(() -> {
						try (instance) {
							check(owner.isLoaded() && display.isLoaded(), "Test chunk was unloaded");
							check(!start.equals(display.require(Keys.MATRIX)), "Playback did not advance");
							instance.show(frame);
							check(!rest.equals(display.require(Keys.MATRIX)), "Missing pose update");
							instance.stop();
							check(rest.equals(display.require(Keys.MATRIX)), "Rest pose not restored");
						} finally {
							cleanup.run();
						}
						System.out.println("Aerogel Blockbench server test passed");
					}));
		} catch (final RuntimeException | Error failure) {
			cleanup.run();
			throw failure;
		}
	}

	private static void forceload(final Server server, final String action) {
		try {
			final String command = "minecraft:forceload " + action + " 0 0";
			check(server.commandManager().process(Sponge.systemSubject(), command).result() == 1, command);
		} catch (final CommandException e) {
			throw new AssertionError(e);
		}
	}

	private static void check(final boolean condition, final String message) {
		if (!condition) {
			throw new AssertionError(message);
		}
	}
}
