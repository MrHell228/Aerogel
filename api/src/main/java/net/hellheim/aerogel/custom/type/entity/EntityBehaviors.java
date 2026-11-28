package net.hellheim.aerogel.custom.type.entity;

import net.hellheim.aerogel.Aerogel;
import net.hellheim.aerogel.custom.behavior.Behavior;
import net.hellheim.aerogel.custom.behavior.BehaviorType;

public final class EntityBehaviors {
	
	public static final BehaviorType<Behavior.SimpleBoolean> JUMP_READY = BehaviorType.of(Aerogel.key("jump_ready"));
	
	public static final BehaviorType<EntityBehavior.JumpStart> JUMP_START = BehaviorType.of(Aerogel.key("jump_start"));
	
	public static final BehaviorType<EntityBehavior.OpenInventory> OPEN_INVENTORY = BehaviorType.of(Aerogel.key("open_inventory"));
	
	public static final BehaviorType<EntityBehavior.PerformRangedAttack> PERFORM_RANGED_ATTACK = BehaviorType.of(Aerogel.key("perform_ranged_attack"));
	
	public static final BehaviorType<Behavior.SimpleAction> REGISTER_GOALS = BehaviorType.of(Aerogel.key("register_goals"));
	
	private EntityBehaviors() {
	}
}
