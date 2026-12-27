package net.hellheim.aerogel.custom.type.entity.model;

import org.spongepowered.api.util.Identifiable;
import org.spongepowered.math.vector.Vector3d;

import java.util.List;

public interface ModelTreeNode extends Identifiable {
	
	String nameForAnimation();
	
	List<? extends ModelTreeNode> children();

	/** Pivot in model space, in blocks. */
	default Vector3d animationPivot() {
		return Vector3d.ZERO;
	}
	
	default String uniqueIdAsName() {
		return this.uniqueId().toString();
	}
}
