package net.hellheim.aerogel.custom.type.entity.model.type;

import java.util.ArrayList;
import java.util.List;
import java.util.stream.Stream;

import org.spongepowered.api.entity.Entity;
import org.spongepowered.math.matrix.Matrix4d;

import com.mojang.datafixers.util.Pair;
import com.mojang.serialization.Codec;

import net.hellheim.aerogel.custom.type.entity.model.EntityDisplay;

public final class CompositeEntityModel implements EntityModel {
	
	private final List<Pair<EntityModel.Type<?, ?>, EntityModel>> entries = new ArrayList<>();
	
	private CompositeEntityModel() {
	}
	
	@Override
	public Stream<Entity> entities() {
		Stream<Entity> entities = Stream.empty();
		for (final var entry : this.entries) {
			entities = Stream.concat(entities, entry.getSecond().entities());
		}
		return entities;
	}
	
	@Override
	public void tick(final EntityDisplay display) {
		this.entries.forEach(pair -> pair.getSecond().tick(display));
	}
	
	@Override
	public void apply(final Matrix4d transform, final int duration) {
		this.entries.forEach(pair -> pair.getSecond().apply(transform, duration));
	}
	
	public record Type() implements EntityModel.Type<CompositeEntityModel, CompositeEntityModel.Config> {
		
		@Override
		public CompositeEntityModel load(final EntityDisplay display, final Config config) {
			final CompositeEntityModel model = new CompositeEntityModel();
			config.entries.forEach(configured -> {
				model.entries.add(Pair.of(configured.type(), configured.load(display)));
			});
			return model;
		}
		
		@Override
		public Config save(final EntityDisplay display, final CompositeEntityModel model) {
			final List<EntityModel.Configured<?>> configs = new ArrayList<>();
			model.entries.forEach(pair ->
					configs.add(Type.configured(display, pair.getFirst(), pair.getSecond())));
			return new Config(configs);
		}
		
		@Override
		public Codec<Config> configCodec() {
			return Config.CODEC;
		}
		
		private static <M extends EntityModel, C extends EntityModel.Config> EntityModel.Configured<?> configured(
				final EntityDisplay display, final EntityModel.Type<M, C> type, final EntityModel model
		) {
			return new Configured<>(type, type.save(display, (M) model));
		}
	}
	
	public record Config(List<EntityModel.Configured<?>> entries) implements EntityModel.Config {
		
		public static final Codec<Config> CODEC = Configured.CODEC.listOf().xmap(Config::new, Config::entries);
		
		public Config(final List<EntityModel.Configured<?>> entries) {
			this.entries = List.copyOf(entries);
		}
	}
}
