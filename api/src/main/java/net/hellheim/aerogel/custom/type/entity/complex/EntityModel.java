package net.hellheim.aerogel.custom.type.entity.complex;

import java.util.stream.Stream;

import org.spongepowered.api.entity.Entity;

public interface EntityModel {
	
	Stream<Entity> create(Entity owner);
}
