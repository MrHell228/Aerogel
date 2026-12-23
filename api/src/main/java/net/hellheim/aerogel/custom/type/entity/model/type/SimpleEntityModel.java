package net.hellheim.aerogel.custom.type.entity.model.type;

import java.util.List;
import java.util.Objects;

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
		
		this.entity.setRotation(this.rotation);
	}
	
	@Override
	public void tick(EntityDisplay.ModelController controller) {
	
	}
	
	@Override
	public void apply(Matrix4d transform, int duration) {
	
	}
	
	public static Config of(final EntityArchetype entity) {
		return new Config(entity, Vector3d.ZERO, Vector3d.ZERO, List.of());
	}
	
	public record Type() implements EntityModel.Type<SimpleEntityModel, SimpleEntityModel.Config> {
		
		public static final Type INSTANCE = new Type();
		
		@Override
		public SimpleEntityModel load(final EntityDisplay.ModelController controller, final Config config) {
			final Entity entity = config.entity.apply(controller.owner().serverLocation().add(config.translation)).orElseThrow();
			final var model = new SimpleEntityModel(entity, config.translation, config.rotation);
			controller.add(model, entity);
			config.namesForAnimation.forEach(name -> controller.add(model, name));
			return model;
		}
		
		@Override
		public Config save(final EntityDisplay.ModelController controller, final SimpleEntityModel model) {
			return new Config(
					model.entity.createArchetype(),
					model.entity.position().sub(controller.owner().position()),
					model.entity.rotation(),
					controller.namesForAnimation(model)
			);
		}
		
		@Override
		public Codec<Config> configCodec() {
			return null;
		}
	}
	
	public record Config(EntityArchetype entity, Vector3d translation, Vector3d rotation, List<String> namesForAnimation) implements  EntityModel.Config {
		
		public Config(final EntityArchetype entity, final Vector3d translation, final Vector3d rotation, final List<String> namesForAnimation) {
			this.entity = Objects.requireNonNull(entity, "entity");
			this.translation = Objects.requireNonNull(translation, "translation");
			this.rotation = Objects.requireNonNull(rotation, "rotation");
			this.namesForAnimation = List.copyOf(namesForAnimation);
		}
	}
}
