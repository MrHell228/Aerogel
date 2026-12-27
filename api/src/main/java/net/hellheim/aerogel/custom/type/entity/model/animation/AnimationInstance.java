package net.hellheim.aerogel.custom.type.entity.model.animation;

public interface AnimationInstance {
	
	AnimationInstance speed(double speed);
	
	AnimationInstance loop(boolean loop);
	
	AnimationInstance pause(boolean pause);
	
	void start();
	
	void tick();
	
	void proceed(int ticks);
	
	void stop();
}
