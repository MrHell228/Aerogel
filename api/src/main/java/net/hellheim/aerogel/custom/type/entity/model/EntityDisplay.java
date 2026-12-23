package net.hellheim.aerogel.custom.type.entity.model;

import org.spongepowered.api.entity.Entity;
import org.spongepowered.api.world.server.ServerWorld;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

import com.google.common.collect.HashMultimap;
import com.google.common.collect.Multimap;

import net.hellheim.aerogel.custom.type.entity.model.animation.BakedAnimation;
import net.hellheim.aerogel.custom.type.entity.model.animation.RawAnimation;
import net.hellheim.aerogel.custom.type.entity.model.type.EntityModel;

public final class EntityDisplay {
	
	private final Entity owner;
	private final Map<EntityModel.Type<?, ?>, EntityModelInstance<?, ?>> modelByType = new HashMap<>();
	private final Multimap<String, EntityModel> modelByNameForAnimation = HashMultimap.create();
	private final Multimap<EntityModel, Entity> entityByModel = HashMultimap.create();
	private final Map<RawAnimation, AnimationInstance> animations = new HashMap<>();
	
	public EntityDisplay(final Entity owner) {
		this.owner = owner;
	}
	
	public Entity owner() {
		return this.owner;
	}
	
	public <C extends EntityModel.Config> void add(final EntityModel.Configured<C> model) {
		this.add(model.type(), model.config());
	}
	
	public <C extends EntityModel.Config> void add(final EntityModel.Type<?, C> type, final C config) {
		if (this.modelByType.containsKey(type)) {
			this.remove(type);
		}
		
		final EntityModelInstance<?, ?> instance = new EntityModelInstance<>(type, config);
		this.modelByType.put(type, instance);
		// TODO
		final ModelController controller = instance.controller;
		this.modelByNameForAnimation.putAll(controller.modelByNameForAnimation);
		this.entityByModel.putAll(controller.entityByModel);
	}
	
	public void remove(final EntityModel.Type<?, ?> model) {
	
	}
	
	public ServerWorld world() {
		return (ServerWorld) this.owner.world();
	}
	
	public Optional<AnimationInstance> get(final RawAnimation animation) {
		return Optional.ofNullable(this.animations.get(animation));
	}
	
	public AnimationInstance getOrCreate(final RawAnimation animation) {
		return this.animations.computeIfAbsent(animation, AnimationInstance::new);
	}
	
	public void tick() {
		this.animations.forEach((_, animation) -> animation.tick());
	}
	
	public final class EntityModelInstance<M extends EntityModel, C extends EntityModel.Config> {
		
		private final EntityModel.Type<M, C> type;
		private final ModelController controller;
		private final M model;
		
		private EntityModelInstance(final EntityModel.Type<M, C> type, final C config) {
			this.type = type;
			this.controller = new ModelController();
			this.model = this.type.load(this.controller, config);
		}
		
		private C save() {
			return this.type.save(this.controller, this.model);
		}
		
		private void tick() {
			this.model.tick(this.controller);
		}
		
		public Entity owner() {
			return EntityDisplay.this.owner;
		}
	}
	
	public final class ModelController {
		
		private final Multimap<String, EntityModel> modelByNameForAnimation = HashMultimap.create();
		private final Multimap<EntityModel, String> nameForAnimationByModel = HashMultimap.create();
		private final Multimap<EntityModel, Entity> entityByModel = HashMultimap.create();
		
		private ModelController() {
		}
		
		public Entity owner() {
			return EntityDisplay.this.owner;
		}
		
		public List<String> namesForAnimation(final EntityModel model) {
			return List.copyOf(this.nameForAnimationByModel.get(model));
		}
		
		public void add(final EntityModel model, final Entity entity) {
			this.entityByModel.put(model, entity);
		}
		
		public void add(final EntityModel model, final String nameForAnimation) {
			this.modelByNameForAnimation.put(nameForAnimation, model);
			this.nameForAnimationByModel.put(model, nameForAnimation);
		}
		
		// TODO is this needed?
		public void remove(final Entity entity) {
		
		}
	}
	
	public final class AnimationInstance {
		
		private final BakedAnimation animation;
		private double speed;
		
		private AnimationInstance(final BakedAnimation animation) {
			this.animation = animation;
			this.speed = 1.0D;
		}
		
		public AnimationInstance speed(final double speed) {
			if (speed <= 0 || speed > this.animation.raw().duration()) {
				throw new IllegalArgumentException("Speed must be in range (1; duration]");
			}
			this.speed = speed;
			return this;
		}
		
		public void start() {
		
		}
		
		public void pause() {
		
		}
		
		public void proceed(final int ticks) {
		
		}
		
		public void stop() {
			this.pause();
			EntityDisplay.this.animations.remove(this.animation);
		}
		
		public void tick() {
		
		}
	}
}
