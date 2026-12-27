package net.hellheim.aerogel.bridge;

import net.hellheim.aerogel.common.entity.EntityDisplayImpl;
import net.hellheim.aerogel.custom.type.entity.EntityExtension;

public interface EntityBridge extends EntityExtension {
	
	@Override
	EntityDisplayImpl display();
}
