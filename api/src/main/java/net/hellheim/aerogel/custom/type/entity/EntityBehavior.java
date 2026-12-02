package net.hellheim.aerogel.custom.type.entity;

import org.spongepowered.api.entity.living.Living;
import org.spongepowered.api.entity.living.player.server.ServerPlayer;

import net.hellheim.aerogel.custom.behavior.Behavior;
import net.hellheim.aerogel.custom.behavior.BehaviorArgs;

@FunctionalInterface
public interface EntityBehavior<R, A extends BehaviorArgs> extends Behavior<R, A> {
	
	interface JumpStart extends EntityBehavior<Void, JumpStart.Args> {
		
		@Override
		default Void call(final Args args) {
			this.call(args.power());
			return null;
		}
		
		void call(int power);
		
		interface Args extends BehaviorArgs {
			
			int power();
			
			Args withPower(int power);
		}
	}
	
	interface OpenInventory extends EntityBehavior<Void, OpenInventory.Args> {
		
		@Override
		default Void call(final Args args) {
			this.call(args.player());
			return null;
		}
		
		void call(ServerPlayer player);
		
		interface Args extends BehaviorArgs {
			
			ServerPlayer player();
			
			Args withPlayer(ServerPlayer player);
		}
	}
	
	interface PerformRangedAttack extends EntityBehavior<Void, PerformRangedAttack.Args> {
		
		@Override
		default Void call(final Args args) {
			this.call(args.target(), args.velocity());
			return null;
		}
		
		void call(Living target, double velocity);
		
		interface Args extends BehaviorArgs {
			
			Living target();
			
			double velocity();
			
			Args withTarget(Living target);
			
			Args withVelocity(double velocity);
		}
	}
}
