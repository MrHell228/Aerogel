package net.hellheim.aerogel.custom.type.entity.model.type;

import java.util.List;

import org.spongepowered.api.data.Keys;
import org.spongepowered.api.entity.EntityArchetype;
import org.spongepowered.api.entity.display.DisplayEntity;
import org.spongepowered.api.util.Ticks;
import org.spongepowered.math.matrix.Matrix4d;

import com.mojang.serialization.Codec;

import net.hellheim.aerogel.custom.type.entity.model.EntityDisplay;

public final class DisplayEntityModel implements EntityModel {
	
	private final DisplayEntity entity;
	private final Matrix4d additionalTransform;
	
	private DisplayEntityModel(final DisplayEntity entity, final Matrix4d additionalTransform) {
		this.entity = entity;
		this.additionalTransform = additionalTransform;
		this.offer(this.additionalTransform);
	}
	
	@Override
	public void tick(final EntityDisplay.ModelController display) {
	
	}
	
	@Override
	public void apply(final Matrix4d transform, final int duration) {
		this.entity.offer(Keys.MATRIX, this.additionalTransform.mul(transform));
		this.entity.offer(Keys.INTERPOLATION_DURATION, Ticks.of(duration));
	}
	
	private void offer(final Matrix4d matrix) {
		this.entity.offer(Keys.MATRIX, matrix);
	}
	
	public record Type() implements EntityModel.Type<DisplayEntityModel, Config> {
		
		@Override
		public DisplayEntityModel load(final EntityDisplay.ModelController controller, final Config config) {
			final var entity = (DisplayEntity) config.entity.apply(controller.owner().serverLocation()).orElseThrow();
			final var model = new DisplayEntityModel(entity, config.initialTransform);
			controller.add(model, entity);
			config.namesForAnimation.forEach(name -> controller.add(model, name));
			return model;
		}
		
		@Override
		public Config save(final EntityDisplay.ModelController controller, final DisplayEntityModel model) {
			return new Config(
					model.entity.createArchetype(),
					model.additionalTransform,
					controller.namesForAnimation(model)
			);
		}
		
		@Override
		public Codec<Config> configCodec() {
			return null;
		}
	}
	
	public record Config(EntityArchetype entity, Matrix4d initialTransform, List<String> namesForAnimation) implements  EntityModel.Config {
	
	}
}
