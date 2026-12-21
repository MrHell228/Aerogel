package net.hellheim.aerogel.custom.type.entity.model;

import org.spongepowered.api.entity.Entity;
import org.spongepowered.api.world.server.ServerWorld;

import java.util.HashMap;
import java.util.Map;
import java.util.Optional;

import net.hellheim.aerogel.custom.type.entity.model.animation.BakedAnimation;
import net.hellheim.aerogel.custom.type.entity.model.animation.RawAnimation;
import net.hellheim.aerogel.custom.type.entity.model.type.EntityModel;

public final class EntityDisplay {
	
	private final Entity owner;
	private final Map<EntityModel.Type<?, ?>, EntityModelInstance<?, ?>> entities = new HashMap<>();
	private final Map<RawAnimation, AnimationInstance> animations = new HashMap<>();
	
	public EntityDisplay(final Entity owner) {
		this.owner = owner;
	}
	
	public Entity owner() {
		return this.owner;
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
	
	public void add(final Entity entity) {
		// TODO
	}
	
	public void remove(final Entity entity) {
		// TODO
	}
	
	public void tick() {
		this.animations.forEach((_, animation) -> animation.tick());
	}
	
	public final class EntityModelInstance<M extends EntityModel, C extends EntityModel.Config> {
		
		private final EntityModel.Type<M, C> type;
		private final M model;
		
		private EntityModelInstance(final EntityModel.Type<M, C> type, final C config) {
			this.type = type;
			this.model = this.type.load(EntityDisplay.this, config);
		}
		
		public C save() {
			return this.type.save(EntityDisplay.this, this.model);
		}
		
		public void tick() {
			this.model.tick(EntityDisplay.this);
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
