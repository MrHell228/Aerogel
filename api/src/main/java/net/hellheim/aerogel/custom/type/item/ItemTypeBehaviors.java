package net.hellheim.aerogel.custom.type.item;

import java.util.function.Predicate;

import org.spongepowered.api.item.inventory.ItemStack;

import net.hellheim.aerogel.Aerogel;
import net.hellheim.aerogel.custom.behavior.Behavior;
import net.hellheim.aerogel.custom.behavior.BehaviorType;

public final class ItemTypeBehaviors {
	
	public static final BehaviorType<Behavior.SimpleObject<Predicate<ItemStack>>> SUPPORTED_PROJECTILE_ALL = BehaviorType.of(Aerogel.key("supported_projectile_all"));
	
	public static final BehaviorType<Behavior.SimpleObject<Predicate<ItemStack>>> SUPPORTED_PROJECTILE_HELD = BehaviorType.of(Aerogel.key("supported_projectile_held"));
	
	private ItemTypeBehaviors() {
	}
}
