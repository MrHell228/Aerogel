package net.hellheim.aerogel.custom.type.entity.model;

import org.spongepowered.api.entity.Entity;

import java.util.List;

public class RenderedModel<S extends ModelState> {
	
	private final RenderedModelType type;
	private final S state;
	private final List<Entity> entities;
	
	public void tick() {
	
	}
}
