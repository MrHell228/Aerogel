package net.hellheim.aerogel.custom.type.entity.model;

import java.util.stream.Stream;

import org.spongepowered.api.entity.Entity;

public interface EntityModel {
	
	Stream<Entity> create(Entity owner);
	
	void onYawChange(double oldYaw, double newYaw);
	
	void onPitchChange(double oldPitch, double newPitch);
	
	void tick();
}
