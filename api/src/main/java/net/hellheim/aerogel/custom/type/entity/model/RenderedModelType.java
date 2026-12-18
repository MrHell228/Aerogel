package net.hellheim.aerogel.custom.type.entity.model;

import java.util.List;
import java.util.stream.Stream;

import org.spongepowered.api.entity.Entity;

public interface RenderedModelType {
	
	Stream<Entity> create(Entity owner);
	
	void tick(List<Entity> rendered);
	
	//void onYawChange(double oldYaw, double newYaw);
	
	//void onPitchChange(double oldPitch, double newPitch);
	
	record Composite(List<RenderedModelType> entries) implements RenderedModelType {
		
		@Override
		public Stream<Entity> create(final Entity owner) {
			Stream<Entity> result = Stream.empty();
			for (final RenderedModelType entry : this.entries) {
				result = Stream.concat(result, entry.create(owner));
			};
			return result;
		}
		
		@Override
		public void tick(final List<Entity> rendered) {
			this.entries.forEach(entry -> entry.tick(rendered));
		}
	}
	
	record
}
