package net.hellheim.aerogel.custom.type.entity.model;

import org.spongepowered.api.entity.Entity;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

/**
 * Contains information about {@link ModelState} and all the {@link RenderedModel}s.
 */
public final class EntityDisplay {
	
	private final Map<>
	private final Map<BakeableAnimation, AnimationInstance> animations = new HashMap<>();
	
	public Optional<AnimationInstance> get(final BakeableAnimation animation) {
		return Optional.ofNullable(this.animations.get(animation));
	}
	
	public AnimationInstance getOrCreate(final BakeableAnimation animation) {
		return this.animations.computeIfAbsent(animation, AnimationInstance::new);
	}
	
	public void tick() {
		this.animations.forEach((_, animation) -> animation.tick());
	}
	
	public final class RenderedEntity {
		
		private final RenderedModelType type;
		private final List<Entity> entities;
		
		public void tick() {
		
		}
	}
	
	public final class AnimationInstance {
		
		private final BakeableAnimation animation;
		private double speed;
		
		public AnimationInstance(final BakeableAnimation animation) {
			this.animation = animation;
			this.speed = 1.0D;
		}
		
		public AnimationInstance speed(final double speed) {
			if (speed <= 0 || speed > this.animation.duration()) {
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
