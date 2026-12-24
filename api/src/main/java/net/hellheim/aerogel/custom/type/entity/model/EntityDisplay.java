package net.hellheim.aerogel.custom.type.entity.model;

import net.hellheim.aerogel.custom.type.entity.model.animation.AnimationDetailing;
import org.spongepowered.api.entity.Entity;
import org.spongepowered.api.world.server.ServerWorld;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

import com.google.common.collect.HashMultimap;
import com.google.common.collect.Multimap;

import net.hellheim.aerogel.custom.type.entity.model.animation.RawAnimation;
import net.hellheim.aerogel.custom.type.entity.model.type.EntityModel;

public final class EntityDisplay {
	
	private final Entity owner;
	private final Map<EntityModel.Type<?, ?>, EntityModelInstance<?, ?>> modelByType = new HashMap<>();
	private final Multimap<EntityModel, Entity> entityByModel = HashMultimap.create();
	protected final Multimap<String, EntityModel> modelByName = HashMultimap.create();
	protected final Map<RawAnimation, AnimationInstance> animations = new HashMap<>();
	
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
		this.modelByName.putAll(controller.modelByName);
		this.entityByModel.putAll(controller.entityByModel);
		
		// TODO maybe it should be done off-thread
		this.owner.world().spawnEntities(controller.entityByModel.values());
	}
	
	public void remove(final EntityModel.Type<?, ?> model) {
		// TODO
	}
	
	public ServerWorld world() {
		return (ServerWorld) this.owner.world();
	}
	
	public Optional<AnimationInstance> get(final RawAnimation animation) {
		return Optional.ofNullable(this.animations.get(animation));
	}
	
	public AnimationInstance getOrCreate(final RawAnimation animation, final AnimationDetailing detailing) {
		return this.animations.computeIfAbsent(animation, _ ->
				new AnimationInstance(this, animation.bakeCached(detailing)));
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
		
		private final Multimap<String, EntityModel> modelByName = HashMultimap.create();
		private final Multimap<EntityModel, String> nameByModel = HashMultimap.create();
		private final Multimap<EntityModel, Entity> entityByModel = HashMultimap.create();
		
		private ModelController() {
		}
		
		public Entity owner() {
			return EntityDisplay.this.owner;
		}
		
		public List<String> names(final EntityModel model) {
			return List.copyOf(this.nameByModel.get(model));
		}
		
		public Iterable<EntityModel> models(final String name) {
			return this.modelByName.get(name);
		}
		
		public void add(final EntityModel model, final Entity entity) {
			this.entityByModel.put(model, entity);
		}
		
		public void add(final EntityModel model, final String nameForAnimation) {
			this.modelByName.put(nameForAnimation, model);
			this.nameByModel.put(model, nameForAnimation);
		}
		
		// TODO is this needed?
		public void remove(final Entity entity) {
		
		}
	}
}
