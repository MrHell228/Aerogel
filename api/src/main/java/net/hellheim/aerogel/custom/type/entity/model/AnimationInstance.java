package net.hellheim.aerogel.custom.type.entity.model;

import net.hellheim.aerogel.custom.type.entity.model.animation.BakedAnimation;
import org.spongepowered.math.matrix.Matrix4d;

public final class AnimationInstance {
	
	private final EntityDisplay display;
	private final BakedAnimation animation;
	private double speed;
	private double tick;
	private boolean loop;
	private boolean pause;
	
	protected AnimationInstance(final EntityDisplay display, final BakedAnimation animation) {
		this.display = display;
		this.animation = animation;
		this.speed = 1.0D;
		this.tick = 0;
		this.loop = false;
		this.pause = false;
	}
	
	public AnimationInstance speed(final double speed) {
		if (speed <= 0 || speed > this.animation.raw().duration()) {
			throw new IllegalArgumentException("Speed must be in range (1; duration]");
		}
		this.speed = speed;
		return this;
	}
	
	public void loop(final boolean loop) {
		this.loop = loop;
	}
	
	public void pause(boolean pause) {
		this.pause = pause;
	}
	
	public void start() {
		this.apply(true, true);
	}
	
	public void tick() {
		if (!this.pause) {
			this.tick += 1;
			this.update(false, false);
		}
	}
	
	public void proceed(final int ticks) {
		if (ticks < 0) {
			throw new IllegalArgumentException("ticks must not be negative");
		}
		this.tick += ticks;
		this.update(true, true);
	}
	
	public void stop() {
		this.animation.tracks().forEach((name, _) ->
				this.display.modelByName.get(name).forEach(model ->
						model.apply(Matrix4d.IDENTITY, 0)));
		this.display.animations.remove(this.animation.raw());
	}
	
	private void update(final boolean force, final boolean instant) {
		if (this.tick >= this.animation.raw().duration() && !this.loop) {
			this.stop();
		} else {
			this.tick %= this.animation.raw().duration();
			this.apply(force, instant);
		}
	}
	
	private void apply(final boolean force, final boolean instant) {
		this.animation.tracks().forEach((name, track) -> {
			final BakedAnimation.Frame frame = track.frames().get((int) this.tick);
			if (force || !frame.skippable()) {
				final int time = instant ? 0 : (int) ((frame.nearestRight()-this.tick) / this.speed);
				this.display.modelByName.get(name).forEach(model ->
						model.apply(frame.self(), time));
			}
		});
	}
}
