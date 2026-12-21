package net.hellheim.aerogel.custom.type.entity;

import java.util.List;

import org.spongepowered.api.entity.Entity;
import org.spongepowered.api.entity.EntityType;

import net.hellheim.aerogel.custom.behavior.BehaviorCallbackHolder;
import net.hellheim.aerogel.custom.type.entity.model.type.EntityModel;

public interface EntityTypeExtension extends BehaviorCallbackHolder<Entity> {
	
	static EntityTypeExtension getFor(final EntityType<?> type) {
		return (EntityTypeExtension) type;
	}
	
	EntityType<?> owner();
	
	List<EntityModel.Configured<?>> display();
}
