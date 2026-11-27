package net.hellheim.aerogel.menu.handler;

import org.spongepowered.api.item.inventory.menu.handler.InventoryCallbackHandler;

import net.hellheim.aerogel.menu.Menu;

public interface MenuInventoryCallbackHandler<M extends Menu<M>> {
	
	InventoryCallbackHandler asDefaultHandler(M menu);
}
