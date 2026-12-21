package net.hellheim.aerogel.custom.type.entity.model.type;

import java.util.stream.Stream;

import org.spongepowered.api.data.Keys;
import org.spongepowered.api.entity.Entity;
import org.spongepowered.api.entity.EntityArchetype;
import org.spongepowered.api.entity.display.DisplayEntity;
import org.spongepowered.api.util.Ticks;
import org.spongepowered.math.matrix.Matrix4d;

import com.mojang.serialization.Codec;

import net.hellheim.aerogel.custom.type.entity.model.EntityDisplay;

public class DisplayEntityModel implements EntityModel {
	
	private final DisplayEntity entity;
	
	private DisplayEntityModel(final DisplayEntity entity) {
		this.entity = entity;
	}
	
	@Override
	public Stream<Entity> entities() {
		return Stream.empty();
	}
	
	@Override
	public void tick(final EntityDisplay display) {
	
	}
	
	@Override
	public void apply(final Matrix4d transform, final int duration) {
		this.entity.offer(Keys.MATRIX, transform);
		this.entity.offer(Keys.INTERPOLATION_DURATION, Ticks.of(duration));
	}
	
	public record Type() implements EntityModel.Type<DisplayEntityModel, Config> {
		
		@Override
		public DisplayEntityModel load(final EntityDisplay display, final Config config) {
			return null;
		}
		
		@Override
		public Config save(final EntityDisplay display, final DisplayEntityModel model) {
			return null;
		}
		
		@Override
		public Codec<Config> configCodec() {
			return null;
		}
	}
	
	public record Config(EntityArchetype entity, Matrix4d initialTransform) implements  EntityModel.Config {
	
	}
}
