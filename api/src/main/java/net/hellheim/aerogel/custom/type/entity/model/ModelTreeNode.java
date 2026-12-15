package net.hellheim.aerogel.custom.type.entity.model;

import org.spongepowered.api.util.Identifiable;
import org.spongepowered.api.util.Nameable;

import java.util.List;

public interface ModelTreeNode extends Nameable, Identifiable {
	
	default String uniqueIdAsName() {
		return this.uniqueId().toString();
	}
	
	interface Group extends ModelTreeNode {
		
		List<? extends ModelTreeNode> children();
	}
}
