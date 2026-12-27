package net.hellheim.aerogel.custom.type.entity.model.type;

import org.spongepowered.api.Sponge;
import org.spongepowered.api.registry.DefaultedRegistryReference;
import org.spongepowered.api.registry.Registry;
import org.spongepowered.api.registry.RegistryKey;

import net.hellheim.aerogel.Aerogel;

public final class EntityModels {
	
	public static DefaultedRegistryReference<CompositeEntityModel.Type> COMPOSITE = EntityModels.key("composite");
	
	public static DefaultedRegistryReference<DisplayEntityModel.Type> DISPLAY = EntityModels.key("display");
	
	public static DefaultedRegistryReference<SimpleEntityModel.Type> SIMPLE = EntityModels.key("simple");
	
	private EntityModels() {
	}
	
	public static Registry<EntityModel.Type<?, ?>> registry() {
		return EntityModel.registry().get();
	}
	
	private static <M extends EntityModel.Type<?, ?>> DefaultedRegistryReference<M> key(final String key) {
		return RegistryKey.of(EntityModel.registry(), Aerogel.key(key)).asDefaultedReference(Sponge::game);
	}
}
