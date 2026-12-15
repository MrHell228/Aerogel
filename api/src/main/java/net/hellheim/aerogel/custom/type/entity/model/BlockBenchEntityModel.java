package net.hellheim.aerogel.custom.type.entity.model;

import java.util.HashMap;
import java.util.Map;
import java.util.Optional;

import org.spongepowered.api.ResourceKey;
import org.spongepowered.api.entity.Entity;

import net.hellheim.aerogel.custom.type.entity.model.BlockBenchModel.Animation;

/** Convenience view of a compiled model with access to the original animation metadata. */
public final class BlockBenchEntityModel extends AnimatedEntityModel {

	private final Map<ModelRig.Clip, Animation> animations = new HashMap<>();

	public BlockBenchEntityModel(final ResourceKey key) {
		this(key, AnimatedEntityModel.registry().get().value(key));
	}

	private BlockBenchEntityModel(final ResourceKey key, final AnimatedEntityModel model) {
		super(model);
		BlockBenchModel.registry().get().value(key).namedAnimations().forEach((name, animation) ->
				this.animations.put(model.clips().get(name), animation));
	}

	@Override
	public Instance spawn(final Entity owner) {
		return new Instance(owner);
	}

	public final class Instance extends AnimatedEntityModel.Instance {

		private Instance(final Entity owner) {
			super(owner);
		}

		public Optional<Animation> animation() {
			return this.clip().map(animations::get);
		}
	}
}
