package net.hellheim.aerogel.common.entity;

import org.spongepowered.math.matrix.Matrix4d;

import net.hellheim.aerogel.custom.type.entity.model.animation.AnimationInstance;
import net.hellheim.aerogel.custom.type.entity.model.animation.BakedAnimation;

public final class AnimationInstanceImpl implements AnimationInstance {
	
	private final EntityDisplayImpl display;
	private final BakedAnimation animation;
	private double speed;
	private double tick;
	private boolean loop;
	private boolean pause;
	private boolean started;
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
		if (!Double.isFinite(speed) || speed <= 0 || speed > this.duration()) {
			throw new IllegalArgumentException("Speed must be in range (0, duration]");
		}
		this.speed = speed;
		this.refresh();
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
		this.refresh();
		return this;
	}
	
	@Override
	public void start() {
		if (!this.finished) {
			this.started = true;
			this.apply(true);
		}
	}
	
	@Override
	public void tick() {
		if (!this.pause && !this.finished) {
			if (!this.started) {
				this.start();
				return;
			}
			if (!this.loop && this.tick >= this.duration()) {
				this.stop();
				return;
			}
			this.tick = this.loop ? this.tick + this.speed : Math.min(this.duration(), this.tick + this.speed);
			this.update(this.speed != 1);
		}
	}
	
	@Override
	public void proceed(final int ticks) {
		if (ticks < 0) {
			throw new IllegalArgumentException("ticks must not be negative");
		} else if (!this.finished) {
			this.started = true;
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

	void refresh() {
		if (this.started && !this.finished) {
			this.apply(true);
		}
	}
	
	private void update(final boolean force) {
		if (this.loop && this.tick >= this.duration()) {
			this.tick %= this.duration();
			this.apply(true);
		} else if (this.tick > this.duration()) {
			this.stop();
		} else {
			this.apply(force || this.tick == this.duration());
		}
	}
	
	private void apply(final boolean force) {
		final int current = (int) this.tick;
		this.animation.tracks().forEach((name, track) -> {
			if (!this.display.modelByName.containsKey(name)) {
				return;
			}
			final BakedAnimation.Frame frame = track.frames().get(current);
			if (!force && frame.skippable()) {
				return;
			}
			// The final sample at duration is distinct from the first sample at zero.
			final int right = frame.nearestRight();
			final boolean interpolate = !this.pause && this.speed == 1 && right > current + 1
					&& track.frames().get(current + 1).skippable();
			this.display.modelByName.get(name).forEach(model -> {
				model.apply(frame.self(), 0);
				if (interpolate) {
					model.apply(track.frames().get(right).self(), right - current);
				}
			});
		});
	}
	
	private int duration() {
		return this.animation.raw().duration();
	}
}
