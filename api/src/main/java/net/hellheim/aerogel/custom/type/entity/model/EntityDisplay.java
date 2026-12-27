package net.hellheim.aerogel.custom.type.entity.model;

import net.hellheim.aerogel.custom.type.entity.model.animation.AnimationDetailing;
import org.spongepowered.api.entity.Entity;
import org.spongepowered.api.world.server.ServerWorld;

import java.util.List;
import java.util.Optional;

import net.hellheim.aerogel.custom.type.entity.model.animation.AnimationInstance;
import net.hellheim.aerogel.custom.type.entity.model.animation.RawAnimation;
import net.hellheim.aerogel.custom.type.entity.model.type.EntityModel;

public interface EntityDisplay {
	
	Entity owner();
	
	default <C extends EntityModel.Config> void add(final EntityModel.Configured<C> model) {
		this.add(model.type(), model.config());
	}
	
	<C extends EntityModel.Config> void add(EntityModel.Type<?, C> type, C config);
	
	void remove(EntityModel.Type<?, ?> model);
	
	default ServerWorld world() {
		return (ServerWorld) this.owner().world();
	}
	
	Optional<AnimationInstance> get(RawAnimation animation);
	
	AnimationInstance getOrCreate(RawAnimation animation, AnimationDetailing detailing);
	
	interface ModelController {
		
		Entity owner();
		
		List<String> names(EntityModel model);
		
		Iterable<EntityModel> models(String name);
		
		void add(EntityModel model, Entity entity);
		
		void add(EntityModel model, String nameForAnimation);
		
		// TODO is this needed?
		void remove(Entity entity);
	}
}
