package net.hellheim.spongetools.custom.type.item;

import java.util.function.Predicate;

import org.spongepowered.api.item.inventory.ItemStack;

import net.hellheim.spongetools.SpongeTools;
import net.hellheim.spongetools.custom.behaviour.Behaviour;
import net.hellheim.spongetools.custom.behaviour.BehaviourType;

public final class ItemTypeBehaviours {
	
	public static final BehaviourType<Behaviour.SimpleObject<Predicate<ItemStack>>> SUPPORTED_PROJECTILE_ALL = BehaviourType.of(SpongeTools.key("supported_projectile_all"));
	
	public static final BehaviourType<Behaviour.SimpleObject<Predicate<ItemStack>>> SUPPORTED_PROJECTILE_HELD = BehaviourType.of(SpongeTools.key("supported_projectile_held"));
	
	private ItemTypeBehaviours() {
	}
}
