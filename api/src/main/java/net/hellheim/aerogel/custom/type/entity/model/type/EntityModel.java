package net.hellheim.aerogel.custom.type.entity.model.type;

import java.util.Optional;

import org.spongepowered.api.registry.DefaultedRegistryType;
import org.spongepowered.math.matrix.Matrix4d;

import com.mojang.datafixers.util.Pair;
import com.mojang.serialization.Codec;
import com.mojang.serialization.DataResult;
import com.mojang.serialization.DynamicOps;

import net.hellheim.aerogel.Aerogel;
import net.hellheim.aerogel.codec.list.RegistryCodecs;
import net.hellheim.aerogel.custom.type.entity.model.EntityDisplay;

public interface EntityModel {
	
	static DefaultedRegistryType<EntityModel.Type<?, ?>> registry() {
		return Aerogel.Registries.ENTITY_MODEL;
	}
	
	static Codec<EntityModel.Type<?, ?>> registryCodec() {
		return RegistryCodecs.ENTITY_MODEL;
	}
	
	void tick(EntityDisplay.ModelController controller);
	
	void apply(Matrix4d transform, int duration);
	
	interface Type<M extends EntityModel, C extends EntityModel.Config> {
		
		M load(EntityDisplay.ModelController controller, C config);
		
		C save(EntityDisplay.ModelController controller, M model);
		
		Codec<C> configCodec();
		
		default Configured<C> configure(final C config) {
			return new Configured<>(this, config);
		}
	}
	
	/**
	 * Data of a model in a format suitable for serialization.
	 */
	interface Config {
	}
	
	record Configured<C extends EntityModel.Config>(EntityModel.Type<?, C> type, C config, Optional<String> nameForAnimations) {
		
		public Configured(final EntityModel.Type<?, C> type, final C config) {
			this(type, config, Optional.empty());
		}
		
		// TODO
		public static final Codec<Configured<?>> CODEC = new Codec<Configured<?>>() {
			@Override
			public <T> DataResult<Pair<Configured<?>, T>> decode(DynamicOps<T> ops, T input) {
				return null;
			}
			
			@Override
			public <T> DataResult<T> encode(Configured<?> input, DynamicOps<T> ops, T prefix) {
				return null;
			}
		};
		
		public EntityModel load(final EntityDisplay.ModelController controller) {
			return this.type.load(controller, this.config);
		}
	}
}
