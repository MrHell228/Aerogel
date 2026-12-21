package net.hellheim.aerogel.custom.type.entity.model.type;

import java.util.Objects;
import java.util.stream.Stream;

import org.spongepowered.api.entity.Entity;
import org.spongepowered.api.entity.EntityArchetype;
import org.spongepowered.math.matrix.Matrix4d;
import org.spongepowered.math.vector.Vector3d;

import com.mojang.serialization.Codec;

import net.hellheim.aerogel.custom.type.entity.model.EntityDisplay;

public final class SimpleEntityModel implements EntityModel {
	
	private final Entity entity;
	private final Vector3d translation;
	private final Vector3d rotation;
	
	private SimpleEntityModel(final Entity entity, final Vector3d translation, final Vector3d rotation) {
		this.entity = entity;
		this.translation = translation;
		this.rotation = rotation;
	}
	
	@Override
	public Stream<Entity> entities() {
		return Stream.of(this.entity);
	}
	
	@Override
	public void tick(EntityDisplay display) {
	
	}
	
	@Override
	public void apply(Matrix4d transform, int duration) {
	
	}
	
	public static Config of(final EntityArchetype entity) {
		return new Config(entity, Vector3d.ZERO, Vector3d.ZERO);
	}
	
	public record Type() implements EntityModel.Type<SimpleEntityModel, SimpleEntityModel.Config> {
		
		public static final Type INSTANCE = new Type();
		
		@Override
		public SimpleEntityModel load(final EntityDisplay display, final Config config) {
			final Entity entity = config.entity.apply(display.owner().serverLocation().add(config.translation)).orElseThrow();
			entity.setRotation(config.rotation);
			display.add(entity);
			return new SimpleEntityModel(entity, config.translation, config.rotation);
		}
		
		@Override
		public Config save(EntityDisplay display, SimpleEntityModel model) {
			return new Config(
					model.entity.createArchetype(),
					model.entity.position().sub(display.owner().position()),
					model.entity.rotation()
			);
		}
		
		@Override
		public Codec<Config> configCodec() {
			return null;
		}
	}
	
	public record Config(EntityArchetype entity, Vector3d translation, Vector3d rotation) implements  EntityModel.Config {
		
		public Config(final EntityArchetype entity, final Vector3d translation, final Vector3d rotation) {
			this.entity = Objects.requireNonNull(entity, "entity");
			this.translation = Objects.requireNonNull(translation, "translation");
			this.rotation = Objects.requireNonNull(rotation, "rotation");
		}
	}
}
