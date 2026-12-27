package net.hellheim.aerogel.common.entity;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

import org.spongepowered.api.entity.Entity;

import com.google.common.collect.HashMultimap;
import com.google.common.collect.Multimap;

import net.hellheim.aerogel.common.util.Converter;
import net.hellheim.aerogel.custom.type.entity.model.animation.AnimationInstance;
import net.hellheim.aerogel.custom.type.entity.model.EntityDisplay;
import net.hellheim.aerogel.custom.type.entity.model.animation.AnimationDetailing;
import net.hellheim.aerogel.custom.type.entity.model.animation.RawAnimation;
import net.hellheim.aerogel.custom.type.entity.model.type.EntityModel;

public final class EntityDisplayImpl implements EntityDisplay {
	
	private final Entity owner;
	private final Map<EntityModel.Type<?, ?>, EntityModelInstance<?, ?>> modelByType = new HashMap<>();
	protected final Multimap<String, EntityModel> modelByName = HashMultimap.create();
	protected final Map<RawAnimation, AnimationInstanceImpl> animations = new HashMap<>();
	
	public EntityDisplayImpl(final net.minecraft.world.entity.Entity owner) {
		this.owner = Converter.asSponge(owner);
	}
	
	@Override
	public Entity owner() {
		return this.owner;
	}
	
	@Override
	public <C extends EntityModel.Config> void add(final EntityModel.Type<?, C> type, final C config) {
		if (this.modelByType.containsKey(type)) {
			this.remove(type);
		}
		
		final EntityModelInstance<?, ?> instance = new EntityModelInstance<>(type, config);
		this.modelByType.put(type, instance);
		this.modelByName.putAll(instance.controller.modelByName);
		this.animations.values().forEach(AnimationInstanceImpl::refresh);
	}
	
	@Override
	public void remove(final EntityModel.Type<?, ?> model) {
		final var instance = this.modelByType.remove(model);
		if (instance != null) {
			instance.controller.modelByName.forEach(this.modelByName::remove);
			instance.controller.removeEntities();
		}
	}

	public void clear() {
		this.animations.clear();
		if (!this.modelByType.isEmpty()) {
			List.copyOf(this.modelByType.keySet()).forEach(this::remove);
		}
	}
	
	@Override
	public Optional<AnimationInstance> get(final RawAnimation animation) {
		return Optional.ofNullable(this.animations.get(animation));
	}
	
	@Override
	public AnimationInstance getOrCreate(final RawAnimation animation, final AnimationDetailing detailing) {
		return this.animations.computeIfAbsent(animation, _ ->
				new AnimationInstanceImpl(this, animation.bakeCached(detailing)));
	}
	
	public void tick() {
		this.modelByType.values().forEach(EntityModelInstance::tick);
		
		final var animations = this.animations.values().iterator();
		while (animations.hasNext()) {
			final var animation = animations.next();
			animation.tick();
			if (animation.finished()) {
				animations.remove();
			}
		}
	}
	
	public final class EntityModelInstance<M extends EntityModel, C extends EntityModel.Config> {
		
		private final EntityModel.Type<M, C> type;
		private final ModelControllerImpl controller;
		private final M model;
		
		private EntityModelInstance(final EntityModel.Type<M, C> type, final C config) {
			this.type = type;
			this.controller = new ModelControllerImpl();
			try {
				this.model = this.type.load(this.controller, config);
			} catch (final RuntimeException e) {
				this.controller.removeEntities();
				throw e;
			}
		}
		
		private C save() {
			return this.type.save(this.controller, this.model);
		}
		
		private void tick() {
			this.model.tick(this.controller);
		}
	}
	
	public final class ModelControllerImpl implements ModelController {
		
		private final Multimap<String, EntityModel> modelByName = HashMultimap.create();
		private final Multimap<EntityModel, String> nameByModel = HashMultimap.create();
		private final Multimap<EntityModel, Entity> entityByModel = HashMultimap.create();
		
		private ModelControllerImpl() {
		}
		
		@Override
		public Entity owner() {
			return EntityDisplayImpl.this.owner;
		}
		
		@Override
		public List<String> names(final EntityModel model) {
			return List.copyOf(this.nameByModel.get(model));
		}
		
		@Override
		public Iterable<EntityModel> models(final String name) {
			return this.modelByName.get(name);
		}
		
		@Override
		public void add(final EntityModel model, final Entity entity) {
			this.entityByModel.put(model, entity);
		}
		
		@Override
		public void add(final EntityModel model, final String nameForAnimation) {
			this.modelByName.put(nameForAnimation, model);
			this.nameByModel.put(model, nameForAnimation);
		}
		
		@Override
		public void remove(final Entity entity) {
			if (this.entityByModel.values().remove(entity) && !entity.isRemoved()) {
				entity.remove();
			}
		}

		private void removeEntities() {
			final var entities = List.copyOf(this.entityByModel.values());
			this.entityByModel.clear();
			entities.forEach(entity -> {
				if (!entity.isRemoved()) {
					entity.remove();
				}
			});
		}
	}
}
