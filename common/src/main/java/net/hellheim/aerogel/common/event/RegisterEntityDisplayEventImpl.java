package net.hellheim.aerogel.common.event;

import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.stream.Collectors;

import org.spongepowered.api.Game;
import org.spongepowered.api.entity.EntityType;
import org.spongepowered.api.event.Cause;
import org.spongepowered.common.event.lifecycle.AbstractLifecycleEvent;

import net.hellheim.aerogel.custom.type.entity.model.type.EntityModel;
import net.hellheim.aerogel.event.RegisterEntityDisplayEvent;

public final class RegisterEntityDisplayEventImpl extends AbstractLifecycleEvent implements RegisterEntityDisplayEvent {
	
	private final Map<EntityType<?>, EntityDisplayRegistrationImpl> registrations = new HashMap<>();
	
	public RegisterEntityDisplayEventImpl(final Cause cause, final Game game) {
		super(cause, game);
	}
	
	@Override
	public EntityDisplayRegistration type(EntityType<?> type) {
		Objects.requireNonNull(type, "type");
		return this.registrations.computeIfAbsent(type, EntityDisplayRegistrationImpl::new);
	}
	
	public Map<EntityType<?>, List<EntityModel.Configured<?>>> display() {
		return this.registrations.values().stream()
				.collect(Collectors.toMap(EntityDisplayRegistrationImpl::type, EntityDisplayRegistrationImpl::get));
	}
	
	private static final class EntityDisplayRegistrationImpl implements EntityDisplayRegistration {
		
		private final EntityType<?> type;
		private final List<EntityModel.Configured<?>> display = new ArrayList<>();
		private final List<EntityModel.Configured<?>> displayView = Collections.unmodifiableList(this.display);
		
		public EntityDisplayRegistrationImpl(final EntityType<?> type) {
			this.type = type;
		}
		
		@Override
		public EntityType<?> type() {
			return this.type;
		}
		
		@Override
		public List<EntityModel.Configured<?>> get() {
			return this.displayView;
		}
		
		@Override
		public EntityDisplayRegistration set(final EntityModel.Configured<?>... types) {
			this.display.clear();
			return this.add(types);
		}
		
		@Override
		public EntityDisplayRegistration set(final Iterable<? extends EntityModel.Configured<?>> types) {
			this.display.clear();
			return this.add(types);
		}
		
		@Override
		public EntityDisplayRegistration add(final EntityModel.Configured<?>... types) {
			for (final EntityModel.Configured<?> type : Objects.requireNonNull(types, "types")) {
				this.display.add(Objects.requireNonNull(type, "type"));
			}
			return this;
		}
		
		@Override
		public EntityDisplayRegistration add(final Iterable<? extends EntityModel.Configured<?>> types) {
			for (final EntityModel.Configured<?> type : Objects.requireNonNull(types, "types")) {
				this.display.add(Objects.requireNonNull(type, "type"));
			}
			return this;
		}
	}
}
