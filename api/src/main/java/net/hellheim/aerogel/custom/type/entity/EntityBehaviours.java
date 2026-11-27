package net.hellheim.aerogel.custom.type.entity;

import net.hellheim.aerogel.Aerogel;
import net.hellheim.aerogel.custom.behaviour.Behaviour;
import net.hellheim.aerogel.custom.behaviour.BehaviourType;

public final class EntityBehaviours {
	
	public static final BehaviourType<Behaviour.SimpleBoolean> JUMP_READY = BehaviourType.of(Aerogel.key("jump_ready"));
	
	public static final BehaviourType<EntityBehaviour.JumpStart> JUMP_START = BehaviourType.of(Aerogel.key("jump_start"));
	
	public static final BehaviourType<EntityBehaviour.OpenInventory> OPEN_INVENTORY = BehaviourType.of(Aerogel.key("open_inventory"));
	
	public static final BehaviourType<EntityBehaviour.PerformRangedAttack> PERFORM_RANGED_ATTACK = BehaviourType.of(Aerogel.key("perform_ranged_attack"));
	
	public static final BehaviourType<Behaviour.SimpleAction> REGISTER_GOALS = BehaviourType.of(Aerogel.key("register_goals"));
	
	private EntityBehaviours() {
	}
}
