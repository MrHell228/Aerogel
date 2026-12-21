package net.hellheim.aerogel.event;

import java.util.List;
import java.util.Objects;
import java.util.function.Supplier;

import org.spongepowered.api.entity.EntityType;
import org.spongepowered.api.event.lifecycle.LifecycleEvent;

import net.hellheim.aerogel.custom.type.entity.model.type.EntityModel;

public interface RegisterEntityDisplayEvent extends LifecycleEvent {
	
	EntityDisplayRegistration type(EntityType<?> type);
	
	default EntityDisplayRegistration type(final Supplier<? extends EntityType<?>> type) {
		return this.type(Objects.requireNonNull(type, "type").get());
	}
	
	interface EntityDisplayRegistration {
		
		EntityType<?> type();
		
		List<EntityModel.Configured<?>> get();
		
		EntityDisplayRegistration set(EntityModel.Configured<?>... types);
		
		EntityDisplayRegistration set(Iterable<? extends EntityModel.Configured<?>> types);
		
		EntityDisplayRegistration add(EntityModel.Configured<?>... types);
		
		EntityDisplayRegistration add(Iterable<? extends EntityModel.Configured<?>> types);
	}
}
