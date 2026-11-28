package net.hellheim.aerogel.custom.type.item;

import org.spongepowered.api.item.ItemType;

import net.hellheim.aerogel.custom.behavior.BehaviorCallbackHolder;

/**
 * Can be used to override default {@link ItemType} behavior.
 */
public interface ItemTypeExtension extends
		BehaviorCallbackHolder<ItemTypeExtension> {
	
	static ItemTypeExtension getFor(final ItemType type) {
		return (ItemTypeExtension) type;
	}
	
	ItemType owner();
}
