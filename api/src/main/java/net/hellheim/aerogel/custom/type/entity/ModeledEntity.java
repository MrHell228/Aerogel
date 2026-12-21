package net.hellheim.aerogel.custom.type.entity;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.function.Supplier;

import org.spongepowered.api.ResourceKey;
import org.spongepowered.api.entity.EntityType;
import org.spongepowered.api.registry.DefaultedRegistryType;

import net.hellheim.aerogel.Aerogel;
import net.hellheim.aerogel.custom.type.ModeledCustomType;
import net.hellheim.aerogel.custom.type.entity.model.type.EntityModel;
import net.hellheim.aerogel.resourcepack.Model;

public record ModeledEntity(
		EntityType<?> type,
		List<EntityModel.Configured<?>> display,
		Map<ResourceKey, Model> models
		) implements ModeledCustomType<EntityType<?>> {
	
	public ModeledEntity(
		final EntityType<?> type,
		final List<EntityModel.Configured<?>> display,
		final Map<ResourceKey, Model> models
	) {
		this.type = Objects.requireNonNull(type, "type");
		this.display = List.copyOf(display);
		this.models = Map.copyOf(models);
	}
	
	public static DefaultedRegistryType<ModeledEntity> registry() {
		return Aerogel.Registries.MODELED_ENTITY;
	}
	
	public static Builder builder(final ResourceKey key) {
		return new Builder(key);
	}
	
	public static final class Builder
			extends ModeledCustomType.Builder<EntityType<?>, EntityTypeBuilder, ModeledEntity, Builder> {
		
		private final List<EntityModel.Configured<?>> display = new ArrayList<>();
		
		public Builder(final ResourceKey key) {
			super(key);
			this.reset();
		}
		
		public Builder display(final EntityModel.Configured<?>... displays) {
			for (final EntityModel.Configured<?> display : Objects.requireNonNull(displays, "displays")) {
				this.display.add(Objects.requireNonNull(display, "display"));
			}
			return this;
		}
		
		public Builder display(final Iterable<? extends EntityModel.Configured<?>> displays) {
			for (final EntityModel.Configured<?> display : Objects.requireNonNull(displays, "displays")) {
				this.display.add(Objects.requireNonNull(display, "display"));
			}
			return this;
		}
		
		public <C extends EntityModel.Config> Builder display(final Supplier<? extends EntityModel.Type<?, C>> type, final C config) {
			this.display.add(new EntityModel.Configured<>(Objects.requireNonNull(type, "type").get(), Objects.requireNonNull(config, "config")));
			return this;
		}
		
		@Override
		public Builder reset() {
			this.display.clear();
			return super.reset();
		}
		
		@Override
		public ModeledEntity build() {
			final EntityType<?> entity = this.buildType(EntityTypeBuilder.create());
			return new ModeledEntity(entity, this.display, this.models);
		}
	}
}
