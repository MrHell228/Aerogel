package net.hellheim.aerogel.custom.type.item;

import org.spongepowered.api.item.ItemType;

import net.hellheim.aerogel.custom.behaviour.BehaviourCallbackHolder;

/**
 * Can be used to override default {@link ItemType} behaviour.
 */
public interface ItemTypeExtension extends
		BehaviourCallbackHolder<ItemTypeExtension> {
	
	static ItemTypeExtension getFor(final ItemType type) {
		return (ItemTypeExtension) type;
	}
	
	ItemType owner();
}
