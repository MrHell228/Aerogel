package net.hellheim.aerogel.custom.type.entity.model.type;

import java.util.ArrayList;
import java.util.List;

import org.spongepowered.math.matrix.Matrix4d;

import com.mojang.datafixers.util.Pair;
import com.mojang.serialization.Codec;

import net.hellheim.aerogel.custom.type.entity.model.EntityDisplay;

public final class CompositeEntityModel implements EntityModel {
	
	private final List<Pair<EntityModel.Type<?, ?>, EntityModel>> entries = new ArrayList<>();
	
	private CompositeEntityModel() {
	}
	
	@Override
	public void tick(final EntityDisplay.ModelController controller) {
		this.entries.forEach(pair -> pair.getSecond().tick(controller));
	}
	
	@Override
	public void apply(final Matrix4d transform, final int duration) {
		this.entries.forEach(pair -> pair.getSecond().apply(transform, duration));
	}
	
	public record Type() implements EntityModel.Type<CompositeEntityModel, CompositeEntityModel.Config> {
		
		@Override
		public CompositeEntityModel load(final EntityDisplay.ModelController controller, final Config config) {
			final CompositeEntityModel model = new CompositeEntityModel();
			config.entries.forEach(configured -> {
				model.entries.add(Pair.of(configured.type(), configured.load(controller)));
			});
			return model;
		}
		
		@Override
		public Config save(final EntityDisplay.ModelController controller, final CompositeEntityModel model) {
			final List<EntityModel.Configured<?>> configs = new ArrayList<>();
			model.entries.forEach(pair ->
					configs.add(Type.configured(controller, pair.getFirst(), pair.getSecond())));
			return new Config(configs);
		}
		
		@Override
		public Codec<Config> configCodec() {
			return Config.CODEC;
		}
		
		private static <M extends EntityModel, C extends EntityModel.Config> EntityModel.Configured<?> configured(
				final EntityDisplay.ModelController controller, final EntityModel.Type<M, C> type, final EntityModel model
		) {
			return new Configured<>(type, type.save(controller, (M) model));
		}
	}
	
	public record Config(List<EntityModel.Configured<?>> entries) implements EntityModel.Config {
		
		public static final Codec<Config> CODEC = Configured.CODEC.listOf().xmap(Config::new, Config::entries);
		
		public Config(final List<EntityModel.Configured<?>> entries) {
			this.entries = List.copyOf(entries);
		}
	}
}
