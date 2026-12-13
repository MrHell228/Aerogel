package net.hellheim.aerogel.custom.type.entity.complex;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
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
import org.spongepowered.api.item.inventory.ItemStackSnapshot;
import org.spongepowered.api.scheduler.ScheduledTask;
import org.spongepowered.api.scheduler.Task;
import org.spongepowered.api.util.Ticks;
import org.spongepowered.math.imaginary.Quaterniond;
import org.spongepowered.math.matrix.Matrix4d;
import org.spongepowered.math.vector.Vector3d;

import net.hellheim.aerogel.Aerogel;
import net.hellheim.aerogel.custom.type.entity.complex.BlockBenchAnimation.Pose;
import net.hellheim.aerogel.custom.type.entity.complex.BlockBenchModel.Animation;
import net.hellheim.aerogel.custom.type.entity.complex.BlockBenchModel.Element.Cube;
import net.hellheim.aerogel.custom.type.entity.complex.BlockBenchModel.Group;
import net.hellheim.aerogel.custom.type.entity.complex.BlockBenchModel.TreeMember;
import net.hellheim.aerogel.util.ModelUtil;
import net.hellheim.aerogel.util.TaskUtil;

/**
 * Reusable display model for a registered animated .bbmodel. Create and control instances on the server thread.
 */
public final class BlockBenchEntityModel implements EntityModel {

	private final List<Joint> joints = new ArrayList<>();
	private final List<Part> parts = new ArrayList<>();
	private final Map<String, BlockBenchAnimation> animations = new HashMap<>();

	public BlockBenchEntityModel(final ResourceKey key) {
		final BlockBenchModel model = BlockBenchModel.registry().get().value(key);
		for (final Animation animation : model.animations()) {
			if (this.animations.putIfAbsent(animation.name(), new BlockBenchAnimation(animation)) != null) {
				throw new IllegalArgumentException("Duplicate animation " + animation.name() + " in " + key);
			}
		}
		if (this.animations.isEmpty()) {
			throw new IllegalArgumentException("No animations in " + key);
		}
		this.collect(key, "root", 0, model.root());
		if (this.parts.isEmpty()) {
			throw new IllegalArgumentException("No cubes in " + key);
		}
	}

	private void collect(final ResourceKey key, final String name, final int parent, final List<TreeMember> members) {
		final List<Cube> cubes = new ArrayList<>();
		for (final TreeMember member : members) {
			if (member instanceof final Group group) {
				this.joints.add(new Joint(parent, group));
				this.collect(key, group.uuidAsName(), this.joints.size(), group.members());
			} else if (member instanceof final Cube cube) {
				cubes.add(cube);
			}
		}
		if (!cubes.isEmpty()) {
			final ResourceKey item = ModelUtil.suffix(key, "/" + name);
			final ItemStack stack = ItemStack.of(ItemTypes.PAPER);
			if (!stack.offer(Keys.MODEL, item).isSuccessful()) {
				throw new IllegalStateException("Could not set item model " + item);
			}
			this.parts.add(new Part(parent, stack.asImmutable(), displayTransform(BB2MC.calculatePositionScale(cubes))));
		}
	}

	static Matrix4d displayTransform(final double scale) {
		// Undo the item renderer's half-block centering and the exporter's coordinate scaling.
		final double inverse = 1 / scale;
		return Matrix4d.createScaling(inverse, inverse, inverse, 1)
				.mul(Matrix4d.createTranslation(0.5, 0.5, 0.5))
				.mul(Matrix4d.createRotation(Quaterniond.fromAngleDegAxis(180, Vector3d.UNIT_Y)));
	}

	private record Joint(int parent, Group group) {
	}

	private record Part(int joint, ItemStackSnapshot item, Matrix4d transform) {
	}

	@Override
	public Stream<Entity> create(final Entity owner) {
		return this.spawn(owner).displays().stream();
	}

	public Instance spawn(final Entity owner) {
		return new Instance(owner);
	}

	public final class Instance implements AutoCloseable {

		private final Entity owner;
		private final List<Entity> displays = new ArrayList<>();
		private final Pose[] poses = new Pose[joints.size() + 1];
		private final Matrix4d[] matrices = new Matrix4d[parts.size()];
		private @Nullable ScheduledTask task;
		private @Nullable BlockBenchAnimation animation;
		private long ticks;
		private boolean closed;
		private double lastYaw = Double.NaN;
		private double lastTime;
		private @Nullable BlockBenchAnimation lastAnimation;

		private Instance(final Entity owner) {
			this.owner = owner;
			try {
				final var world = owner.serverLocation().world();
				for (final Part part : parts) {
					final Entity display = world.createEntity(EntityTypes.ITEM_DISPLAY.get(), owner.position());
					// Sponge does not retain ITEM_STACK_SNAPSHOT on the display archetype.
					if (!display.offer(Keys.ITEM_STACK_SNAPSHOT, part.item()).isSuccessful()) {
						throw new IllegalStateException("Could not set display item");
					}
					display.offer(Keys.TRANSIENT, true);
					display.offer(Keys.INTERPOLATION_DURATION, Ticks.single());
					display.offer(Keys.TELEPORT_DURATION, Ticks.single());
					if (!world.spawnEntity(display)) {
						throw new IllegalStateException("Could not spawn model display");
					}
					this.displays.add(display);
				}
				this.update();
				this.task = TaskUtil.server(Sponge.pluginManager().plugin(Aerogel.NAMESPACE).orElseThrow(),
						Task.builder().interval(Ticks.single()).execute(this::tick));
			} catch (final RuntimeException e) {
				this.close();
				throw e;
			}
		}

		public List<Entity> displays() {
			return List.copyOf(this.displays);
		}

		public Optional<Animation> animation() {
			return Optional.ofNullable(this.animation).map(BlockBenchAnimation::animation);
		}

		public void play(final String name) {
			if (this.closed) {
				throw new IllegalStateException("Model is closed");
			}
			final BlockBenchAnimation next = animations.get(name);
			if (next == null) {
				throw new IllegalArgumentException("Unknown animation: " + name);
			}
			this.animation = next;
			this.ticks = 0;
			this.update();
		}

		public void stop() {
			this.animation = null;
			if (!this.closed) {
				this.update();
			}
		}

		private void tick() {
			if (this.closed || this.owner.isRemoved() || !this.owner.isLoaded()) {
				this.close();
				return;
			}
			try {
				for (final Entity display : this.displays) {
					if (display.isRemoved() || !display.isLoaded() || display.world() != this.owner.world()
							|| (!display.position().equals(this.owner.position()) && !display.setPosition(this.owner.position()))) {
						this.close();
						return;
					}
				}
				if (this.animation != null) {
					this.ticks++;
					if (this.animation.finished(this.ticks / 20.0D)) {
						this.animation = null;
					}
				}
				this.update();
			} catch (final RuntimeException e) {
				this.close();
				throw e;
			}
		}

		private void update() {
			final double time = this.animation == null ? 0 : this.animation.time(this.ticks / 20.0D);
			final double angle = this.owner.rotation().y();
			if (angle == this.lastYaw && time == this.lastTime && this.animation == this.lastAnimation) {
				return;
			}
			this.lastYaw = angle;
			this.lastTime = time;
			this.lastAnimation = this.animation;
			final Quaterniond yaw = Quaterniond.fromAngleDegAxis(-angle, Vector3d.UNIT_Y);
			final Matrix4d heading = Matrix4d.createRotation(yaw);
			this.poses[0] = Pose.ROOT;
			for (int i = 0; i < joints.size(); i++) {
				final Joint joint = joints.get(i);
				final Pose parent = this.poses[joint.parent()];
				this.poses[i + 1] = this.animation == null
						? BlockBenchAnimation.Bone.DEFAULT.pose(joint.group().rotation(), 0, parent)
						: this.animation.pose(joint.group(), time, parent);
			}
			for (int i = 0; i < parts.size(); i++) {
				final Part part = parts.get(i);
				final Entity display = this.displays.get(i);
				final Matrix4d matrix = heading.mul(this.poses[part.joint()].matrix()).mul(part.transform());
				if (matrix.equals(this.matrices[i])) {
					continue;
				}
				if (!display.offer(Keys.MATRIX, matrix).isSuccessful()) {
					throw new IllegalStateException("Could not update model display matrix");
				}
				this.matrices[i] = matrix;
				display.offer(Keys.INTERPOLATION_DELAY, Ticks.zero());
			}
		}

		@Override
		public void close() {
			if (!this.closed) {
				this.closed = true;
				if (this.task != null) {
					this.task.cancel();
				}
				this.displays.forEach(Entity::remove);
				this.animation = null;
			}
		}
	}
}
