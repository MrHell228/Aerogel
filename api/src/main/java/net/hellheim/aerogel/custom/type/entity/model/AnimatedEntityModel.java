package net.hellheim.aerogel.custom.type.entity.model;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.stream.Stream;

import org.checkerframework.checker.nullness.qual.Nullable;
import org.spongepowered.api.ResourceKey;
import org.spongepowered.api.Sponge;
import org.spongepowered.api.data.Keys;
import org.spongepowered.api.entity.Entity;
import org.spongepowered.api.entity.EntityTypes;
import org.spongepowered.api.item.ItemTypes;
import org.spongepowered.api.item.inventory.ItemStack;
import org.spongepowered.api.registry.DefaultedRegistryType;
import org.spongepowered.api.scheduler.ScheduledTask;
import org.spongepowered.api.scheduler.Task;
import org.spongepowered.api.util.Ticks;
import org.spongepowered.math.matrix.Matrix4d;
import org.spongepowered.math.vector.Vector3d;

import com.google.common.base.Suppliers;

import net.hellheim.aerogel.Aerogel;
import net.hellheim.aerogel.custom.type.entity.EntityDisplayType;
import net.hellheim.aerogel.util.TaskUtil;

/**
 * A reusable skeleton with display attachments. Build once and spawn on the server thread.
 * Clips and parts can be provided by plugins without a Blockbench file.
 */
public class AnimatedEntityModel {

	private final ModelRig rig;
	private final List<Part> parts;
	private final Map<String, ModelRig.Clip> clips;

	public AnimatedEntityModel(final ModelRig rig, final List<Part> parts, final Map<String, ModelRig.Clip> clips) {
		this.rig = Objects.requireNonNull(rig, "rig");
		this.parts = List.copyOf(parts);
		this.clips = Map.copyOf(clips);
		if (parts.isEmpty()) {
			throw new IllegalArgumentException("Expected at least one display");
		}
		for (final Part part : parts) {
			if (part.joint() < 0 || part.joint() > rig.joints().size()) {
				throw new IllegalArgumentException("Unknown joint: " + part.joint());
			}
		}
		for (final ModelRig.Clip clip : clips.values()) {
			if (clip.rig() != rig) {
				throw new IllegalArgumentException("Clip belongs to a different rig");
			}
		}
	}

	protected AnimatedEntityModel(final AnimatedEntityModel model) {
		this.rig = model.rig;
		this.parts = model.parts;
		this.clips = model.clips;
	}

	public static DefaultedRegistryType<AnimatedEntityModel> registry() {
		return Aerogel.Registries.ENTITY_MODEL;
	}

	public ModelRig rig() {
		return this.rig;
	}

	public List<Part> parts() {
		return this.parts;
	}

	public Map<String, ModelRig.Clip> clips() {
		return this.clips;
	}

	/** The factory creates a new display at the owner's position. Its local transform is in blocks. */
	public record Part(int joint, Matrix4d transform, EntityDisplayType display) {

		public Part {
			Objects.requireNonNull(transform, "transform");
			Objects.requireNonNull(display, "display");
		}

		public static Part item(final int joint, final Matrix4d transform, final ResourceKey key) {
			// Items become available after model registration.
			final var item = Suppliers.memoize(() -> {
				final ItemStack stack = ItemStack.of(ItemTypes.PAPER);
				if (!stack.offer(Keys.MODEL, key).isSuccessful()) {
					throw new IllegalStateException("Could not set item model " + key);
				}
				return stack.asImmutable();
			});
			return new Part(joint, transform, owner -> {
				final var world = owner.serverLocation().world();
				final Entity display = world.createEntity(EntityTypes.ITEM_DISPLAY.get(), owner.position());
				if (!display.offer(Keys.ITEM_STACK_SNAPSHOT, item.get()).isSuccessful()) {
					throw new IllegalStateException("Could not set display item");
				}
				return world.spawnEntity(display) ? Optional.of(display) : Optional.empty();
			});
		}
	}

	/** Create an unbound model for a caller that supplies the EntityModel callbacks. */
	public Instance instance() {
		return new Instance();
	}

	public Stream<Entity> create(final Entity owner) {
		return this.spawn(owner).displays().stream();
	}

	/** Bind to one owner and run the callbacks on the server scheduler. */
	public Instance spawn(final Entity owner) {
		return new Instance(owner);
	}

	public class Instance implements EntityModel, AutoCloseable {

		private @Nullable Entity owner;
		private final List<Entity> displays = new ArrayList<>();
		private ModelRig.Frame frame = rig.rest();
		private final Matrix4d[] matrices = new Matrix4d[parts.size()];
		private @Nullable ScheduledTask task;
		private @Nullable ModelRig.Clip clip;
		private long ticks;
		private boolean closed;
		private double lastYaw = Double.NaN;
		private double lastPitch = Double.NaN;
		private @Nullable ModelRig.Frame lastFrame;
		private Matrix4d heading = Matrix4d.IDENTITY;

		protected Instance() {
		}

		protected Instance(final Entity owner) {
			this.bind(owner);
			try {
				this.task = TaskUtil.server(Sponge.pluginManager().plugin(Aerogel.NAMESPACE).orElseThrow(),
						Task.builder().interval(Ticks.single()).execute(this::tick));
			} catch (final RuntimeException e) {
				this.close();
				throw e;
			}
		}

		@Override
		public Stream<Entity> create(final Entity owner) {
			this.bind(owner);
			return this.displays().stream();
		}

		private void bind(final Entity owner) {
			if (this.closed || this.owner != null) {
				throw new IllegalStateException("Model instance already bound or closed");
			}
			this.owner = Objects.requireNonNull(owner, "owner");
			try {
				for (final Part part : parts) {
					final Entity display = part.display().create(owner).orElseThrow(
							() -> new IllegalStateException("Could not spawn model display"));
					this.displays.add(display);
					display.offer(Keys.TRANSIENT, true);
					display.offer(Keys.INTERPOLATION_DURATION, Ticks.single());
					display.offer(Keys.TELEPORT_DURATION, Ticks.single());
				}
				final Vector3d rotation = owner.rotation();
				this.update(rotation.y(), rotation.x());
			} catch (final RuntimeException e) {
				this.close();
				throw e;
			}
		}

		public List<Entity> displays() {
			return List.copyOf(this.displays);
		}

		public Optional<ModelRig.Clip> clip() {
			return Optional.ofNullable(this.clip);
		}

		public void play(final String name) {
			final ModelRig.Clip next = clips.get(name);
			if (next == null) {
				throw new IllegalArgumentException("Unknown animation: " + name);
			}
			this.play(next);
		}

		public void play(final ModelRig.Clip next) {
			this.show(next.sample(0));
			this.clip = next;
			this.ticks = 0;
		}

		/** Set a manually sampled pose until play or stop is called. */
		public void show(final ModelRig.Frame frame) {
			if (this.closed || this.owner == null) {
				throw new IllegalStateException("Model is closed or unbound");
			}
			if (frame.rig() != rig) {
				throw new IllegalArgumentException("Pose belongs to a different rig");
			}
			this.clip = null;
			this.frame = frame;
			this.update(this.lastYaw, this.lastPitch);
		}

		public void stop() {
			if (!this.closed && this.owner != null) {
				this.show(rig.rest());
			}
		}

		@Override
		public void onYawChange(final double oldYaw, final double newYaw) {
			if (!this.closed && this.owner != null) {
				this.update(newYaw, this.lastPitch);
			}
		}

		@Override
		public void onPitchChange(final double oldPitch, final double newPitch) {
			if (!this.closed && this.owner != null) {
				this.update(this.lastYaw, newPitch);
			}
		}

		@Override
		public void tick() {
			if (this.closed || this.owner == null) {
				return;
			}
			if (this.owner.isRemoved() || !this.owner.isLoaded()) {
				this.close();
				return;
			}
			try {
				final Vector3d position = this.owner.position();
				for (final Entity display : this.displays) {
					if (display.isRemoved() || !display.isLoaded() || display.world() != this.owner.world()
							|| (!display.position().equals(position) && !display.setPosition(position))) {
						this.close();
						return;
					}
				}
				if (this.clip != null) {
					final double time = ++this.ticks / 20.0D;
					this.frame = this.clip.sample(time);
					if (this.clip.finished(time)) {
						this.clip = null;
					}
				}
				if (this.task == null) {
					this.update(this.lastYaw, this.lastPitch);
				} else {
					final Vector3d rotation = this.owner.rotation();
					this.update(rotation.y(), rotation.x());
				}
			} catch (final RuntimeException e) {
				this.close();
				throw e;
			}
		}

		private void update(final double yaw, final double pitch) {
			final boolean turned = yaw != this.lastYaw || pitch != this.lastPitch;
			if (!turned && this.frame == this.lastFrame) {
				return;
			}
			if (turned) {
				this.heading = Matrix4d.createRotation(ModelMath.rot2quat(new Vector3d(pitch, -yaw, 0)));
				this.lastYaw = yaw;
				this.lastPitch = pitch;
			}
			for (int i = 0; i < parts.size(); i++) {
				final Part part = parts.get(i);
				final Entity display = this.displays.get(i);
				final Matrix4d pose = this.frame.matrix(part.joint());
				if (!turned && this.lastFrame != null && pose.equals(this.lastFrame.matrix(part.joint()))) {
					continue;
				}
				final Matrix4d matrix = this.heading.mul(pose).mul(part.transform());
				if (matrix.equals(this.matrices[i])) {
					continue;
				}
				if (!display.offer(Keys.MATRIX, matrix).isSuccessful()) {
					throw new IllegalStateException("Could not update model display matrix");
				}
				this.matrices[i] = matrix;
				display.offer(Keys.INTERPOLATION_DELAY, Ticks.zero());
			}
			this.lastFrame = this.frame;
		}

		@Override
		public void close() {
			if (!this.closed) {
				this.closed = true;
				if (this.task != null) {
					this.task.cancel();
				}
				this.displays.forEach(Entity::remove);
				this.clip = null;
			}
		}
	}
}
