package net.hellheim.aerogel.custom.type.entity.model.type;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.function.Function;

import org.checkerframework.checker.nullness.qual.Nullable;
import org.spongepowered.api.data.Keys;
import org.spongepowered.api.entity.Entity;
import org.spongepowered.api.entity.EntityArchetype;
import org.spongepowered.api.entity.display.DisplayEntity;
import org.spongepowered.api.util.Ticks;
import org.spongepowered.api.world.server.ServerLocation;
import org.spongepowered.math.matrix.Matrix4d;

import com.mojang.serialization.Codec;

import net.hellheim.aerogel.custom.type.entity.model.EntityDisplay;

public final class DisplayEntityModel implements EntityModel {
	
	private final DisplayEntity entity;
	private final Matrix4d additionalTransform;
	
	private boolean forced;
	private @Nullable Matrix4d pendingMatrix;
	private int pendingDuration;
	
	private DisplayEntityModel(final DisplayEntity entity, final Matrix4d additionalTransform) {
		this.entity = entity;
		this.additionalTransform = additionalTransform;
		this.forced = false;
		
		this.entity.offer(Keys.TELEPORT_DURATION, Ticks.single());
		this.offer(Matrix4d.IDENTITY, 0);
	}
	
	public static Config.Builder builder() {
		return new Config.Builder();
	}
	
	@Override
	public void tick(final EntityDisplay.ModelController display) {
		final Entity owner = display.owner();
		final var position = owner.position();
		if (!this.entity.position().equals(position)) {
			this.entity.setPosition(position);
		}
		final var rotation = owner.rotation();
		if (!this.entity.rotation().equals(rotation)) {
			this.entity.setRotation(rotation);
		}
		
		if (this.forced) {
			this.forced = false;
			if (this.pendingMatrix != null) {
				this.offer(this.pendingMatrix, this.pendingDuration);
				this.pendingMatrix = null;
			}
		}
	}
	
	@Override
	public void apply(final Matrix4d transform, final int duration) {
		if (duration == 0) {
			this.forced = true;
			this.pendingMatrix = null;
			this.offer(transform, duration);
		} else if (this.forced) {
			this.pendingMatrix = transform;
			this.pendingDuration = duration - 1;
		} else {
			this.offer(transform, duration);
		}
	}
	
	private void offer(final Matrix4d matrix, final int duration) {
		this.entity.offer(Keys.MATRIX, matrix.mul(this.additionalTransform));
		this.entity.offer(Keys.INTERPOLATION_DURATION, Ticks.of(duration));
		this.entity.offer(Keys.INTERPOLATION_DELAY, Ticks.zero());
		//this.entity.offer(Keys.TELEPORT_DURATION, Ticks.of(0));
	}
	
	public record Type() implements EntityModel.Type<DisplayEntityModel, Config> {
		
		@Override
		public DisplayEntityModel load(final EntityDisplay.ModelController controller, final Config config) {
			final var entity = (DisplayEntity) config.entity.apply(controller.owner().serverLocation());
			final var model = new DisplayEntityModel(entity, config.initialTransform);
			controller.add(model, entity);
			config.names.forEach(name -> controller.add(model, name));
			return model;
		}
		
		@Override
		public Config save(final EntityDisplay.ModelController controller, final DisplayEntityModel model) {
			final EntityArchetype archetype = model.entity.createArchetype();
			return new Config(
					loc -> archetype.apply(loc).orElseThrow(),
					model.additionalTransform,
					controller.names(model)
			);
		}
		
		@Override
		public Codec<Config> configCodec() {
			return null;
		}
	}
	
	public record Config(Function<ServerLocation, ? extends Entity> entity, Matrix4d initialTransform, List<String> names) implements  EntityModel.Config {
		
		public Config(final Function<ServerLocation, ? extends Entity> entity, final Matrix4d initialTransform, final List<String> names) {
			this.entity = Objects.requireNonNull(entity, "entity");
			this.initialTransform = Objects.requireNonNull(initialTransform, "initialTransform");
			this.names = List.copyOf(names);
		}
		
		public static final class Builder implements org.spongepowered.api.util.Builder<Config, Builder> {
			
			private @Nullable Function<ServerLocation, ? extends Entity> entity;
			private Matrix4d initialTransform;
			private final List<String> names = new ArrayList<>();
			
			public Builder() {
				this.reset();
			}
			
			public Builder entity(final Function<ServerLocation, ? extends Entity> entity) {
				this.entity = Objects.requireNonNull(entity, "entity");
				return this;
			}
			
			public Builder transform(final Matrix4d matrix) {
				this.initialTransform = Objects.requireNonNull(matrix, "matrix");
				return this;
			}
			
			public Builder name(final String name) {
				this.names.add(Objects.requireNonNull(name, "name"));
				return this;
			}
			
			@Override
			public Builder reset() {
				this.entity = null;
				this.initialTransform = Matrix4d.IDENTITY;
				this.names.clear();
				return this;
			}
			
			@Override
			public Config build() {
				if (this.entity == null) {
					throw new IllegalStateException("entity must be set");
				}
				return new Config(this.entity, this.initialTransform, this.names);
			}
		}
	}
}
