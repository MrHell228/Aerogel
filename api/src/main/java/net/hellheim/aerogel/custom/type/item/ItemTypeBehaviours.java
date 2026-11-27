package net.hellheim.aerogel.custom.type.item;

import java.util.function.Predicate;

import net.hellheim.aerogel.Aerogel;
import org.spongepowered.api.item.inventory.ItemStack;
import net.hellheim.aerogel.custom.behaviour.Behaviour;
import net.hellheim.aerogel.custom.behaviour.BehaviourType;

public final class ItemTypeBehaviours {
	
	public static final BehaviourType<Behaviour.SimpleObject<Predicate<ItemStack>>> SUPPORTED_PROJECTILE_ALL = BehaviourType.of(Aerogel.key("supported_projectile_all"));
	
	public static final BehaviourType<Behaviour.SimpleObject<Predicate<ItemStack>>> SUPPORTED_PROJECTILE_HELD = BehaviourType.of(Aerogel.key("supported_projectile_held"));
	
	private ItemTypeBehaviours() {
	}
}
