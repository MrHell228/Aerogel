package net.hellheim.aerogel.common.entity;

import org.spongepowered.math.matrix.Matrix4d;

import net.hellheim.aerogel.custom.type.entity.model.animation.AnimationInstance;
import net.hellheim.aerogel.custom.type.entity.model.animation.BakedAnimation;

public final class AnimationInstanceImpl implements AnimationInstance{
	
	private final EntityDisplayImpl display;
	private final BakedAnimation animation;
	private double speed;
	private double tick;
	private boolean loop;
	private boolean pause;
	private boolean finished;
	
	AnimationInstanceImpl(final EntityDisplayImpl display, final BakedAnimation animation) {
		this.display = display;
		this.animation = animation;
		this.speed = 1.0D;
		this.tick = 0;
		this.loop = false;
		this.pause = false;
		this.finished = false;
	}
	
	@Override
	public AnimationInstance speed(final double speed) {
		if (speed <= 0 || speed > this.animation.raw().duration()) {
			throw new IllegalArgumentException("Speed must be in range (1; duration]");
		}
		this.speed = speed;
		return this;
	}
	
	@Override
	public AnimationInstance loop(final boolean loop) {
		this.loop = loop;
		return this;
	}
	
	@Override
	public AnimationInstance pause(final boolean pause) {
		this.pause = pause;
		return this;
	}
	
	@Override
	public void start() {
		if (!this.finished) {
			this.apply(true);
		}
	}
	
	@Override
	public void tick() {
		if (!this.pause && !this.finished) {
			this.tick += 1;
			this.update(false);
		}
	}
	
	@Override
	public void proceed(final int ticks) {
		if (ticks < 0) {
			throw new IllegalArgumentException("ticks must not be negative");
		} else if (!this.finished) {
			this.tick += ticks;
			this.update(true);
		}
	}
	
	@Override
	public void stop() {
		if (this.finished) {
			return;
		}
		
		this.finished = true;
		this.animation.tracks().forEach((name, _) ->
				this.display.modelByName.get(name).forEach(model ->
						model.apply(Matrix4d.IDENTITY, 0)));
	}
	
	public boolean finished() {
		return this.finished;
	}
	
	private void update(final boolean force) {
		if (this.tick >= this.duration() && !this.loop) {
			this.stop();
		} else {
			this.tick %= this.duration();
			this.apply(force);
		}
	}
	
	private void apply(final boolean force) {
		this.animation.tracks().forEach((name, track) -> {
			final BakedAnimation.Frame frame = track.frames().get((int) this.tick);
			if (force || !frame.skippable()) {
				final int tickRight = frame.nearestRight();
				final BakedAnimation.Frame frameRight = track.frames().get(tickRight % this.duration());
				final int time = (int) ((tickRight-this.tick) / this.speed);
				this.display.modelByName.get(name).forEach(model -> {
					model.apply(frame.self(), 0);
					model.apply(frameRight.self(), time);
				});
			}
		});
	}
	
	private int duration() {
		return this.animation.raw().duration();
	}
}
