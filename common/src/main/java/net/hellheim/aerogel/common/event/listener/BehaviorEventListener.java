package net.hellheim.aerogel.common.event.listener;

import net.hellheim.aerogel.custom.behavior.type.BlockStateBehaviors;
import org.spongepowered.api.Server;
import org.spongepowered.api.Sponge;
import org.spongepowered.api.event.Listener;
import org.spongepowered.api.event.lifecycle.StartingEngineEvent;
import org.spongepowered.api.item.ItemType;

import net.hellheim.aerogel.bridge.BlockStateBaseBridge;
import net.hellheim.aerogel.bridge.ItemBridge;
import net.hellheim.aerogel.common.behavior.BehaviorManagerImpl;
import net.hellheim.aerogel.common.event.RegisterBehaviorCallbackEventImpl;
import net.hellheim.aerogel.common.event.RegisterBehaviorDataEventImpl;
import net.hellheim.aerogel.common.util.BucketUtil;
import net.hellheim.aerogel.common.util.Converter;
import net.hellheim.aerogel.custom.behavior.BehaviorManager;
import net.hellheim.aerogel.custom.type.item.ItemTypeExtension;
import net.hellheim.aerogel.event.RegisterBehaviorDataEvent;
import net.hellheim.aerogel.mixin.world.level.block.state.BlockBehaviourAccessor;
import net.hellheim.aerogel.mixin.world.level.block.state.BlockBehaviour_PropertiesAccessor;
import net.minecraft.world.entity.InsideBlockEffectApplier;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;

public final class BehaviorEventListener {
	
	@Listener
	public void fireBehaviorEvents(final StartingEngineEvent<Server> e) {
		final var manager = (BehaviorManagerImpl) BehaviorManager.get();
		Sponge.eventManager().post(new RegisterBehaviorDataEventImpl(e.cause(), e.game(), manager));
		
		final var blockStateEvent = new RegisterBehaviorCallbackEventImpl.BlockStatesImpl(e.cause(), e.game());
		Sponge.eventManager().post(blockStateEvent);
		blockStateEvent.steps.forEach((state, step) -> {
			if (!step.callbacks.callbacks().isEmpty()) {
				((BlockStateBaseBridge) state).aerogel$bridge$set(step.callbacks);
			}
		});
		
		final var itemTypeEvent = new RegisterBehaviorCallbackEventImpl<>(e.cause(), e.game(), ItemTypeExtension.class, ItemType.class);
		Sponge.eventManager().post(itemTypeEvent);
		itemTypeEvent.steps.forEach((itemType, step) -> {
			if (!step.callbacks.callbacks().isEmpty()) {
				((ItemBridge) itemType).aerogel$bridge$set(step.callbacks);
			}
		});
		
		// TODO entity behavior
	}
	
	@Listener
	public void registerBehaviorData(final RegisterBehaviorDataEvent event) {
		this.blockStateData(event);
		this.blockTypeData(event);
	}
	
	private void blockStateData(final RegisterBehaviorDataEvent event) {
		event.registration(BlockState.class)
				.register(BlockStateBehaviors.SPAWN_VALIDATOR,
						(state) -> (volume, position, entity) -> state.isValidSpawn(
								Converter.asVanilla(volume),
								Converter.asVanilla(position),
								Converter.asVanilla(entity)
								))
				.register(BlockStateBehaviors.MAP_COLOR,
						(state) -> (volume, position) -> Converter.asSponge(state.getMapColor(
								Converter.asVanilla(volume),
								Converter.asVanilla(position)
								)))
				.register(BlockStateBehaviors.SIGNAL_CONDUCTOR,
						(state) -> (volume, position) -> state.isRedstoneConductor(
								Converter.asVanilla(volume),
								Converter.asVanilla(position)
								))
				.register(BlockStateBehaviors.DIRECT_SIGNAL,
						(state) -> (volume, position, direction) -> state.getSignal(
								Converter.asVanilla(volume),
								Converter.asVanilla(position),
								Converter.asVanilla(direction).getOpposite()
								))
				.register(BlockStateBehaviors.INDIRECT_SIGNAL,
						(state) -> (volume, position, direction) -> state.getDirectSignal(
								Converter.asVanilla(volume),
								Converter.asVanilla(position),
								Converter.asVanilla(direction).getOpposite()
								))
				.register(BlockStateBehaviors.ANALOG_SIGNAL,
						(state) -> (volume, position, direction) -> state.getAnalogOutputSignal(
								Converter.asVanilla(volume),
								Converter.asVanilla(position),
								Converter.asVanilla(direction).getOpposite()
								))
				.register(BlockStateBehaviors.DESTRUCTION_RESISTANCE,
						(state) -> (volume, position) -> (double) state.getDestroySpeed(
								Converter.asVanilla(volume),
								Converter.asVanilla(position)
								))
				.register(BlockStateBehaviors.DESTRUCTION_INCREMENT,
						(state) -> (volume, position, entity) -> (double) state.getDestroyProgress(
								Converter.asVanilla(entity),
								Converter.asVanilla(volume),
								Converter.asVanilla(position)
								))
				.register(BlockStateBehaviors.BASE_TICK,
						(state) -> (volume, position, random) -> state.tick(
								Converter.asVanilla(volume),
								Converter.asVanilla(position),
								Converter.asVanilla(random)
								))
				.register(BlockStateBehaviors.RANDOM_TICK,
						(state) -> (volume, position, random) -> state.randomTick(
								Converter.asVanilla(volume),
								Converter.asVanilla(position),
								Converter.asVanilla(random)
								))
				.register(BlockStateBehaviors.HAS_RANDOM_TICK,
						(state) -> () -> state.isRandomlyTicking())
				.register(BlockStateBehaviors.ENTITY_INSIDE,
						(state) -> (volume, position, entity) -> {
							state.entityInside(
									Converter.asVanilla(volume),
									Converter.asVanilla(position),
									Converter.asVanilla(entity),
									// TODO expose
									InsideBlockEffectApplier.NOOP,
									true
									);
							return null;
						})
				.register(BlockStateBehaviors.PLACE,
						(state) -> (volume, position, otherState, movedByPiston) -> state.onPlace(
								Converter.asVanilla(volume),
								Converter.asVanilla(position),
								Converter.asVanilla(otherState),
								movedByPiston
								))
				.register(BlockStateBehaviors.REMOVE,
						(state) -> (volume, position, movedByPiston) -> state.affectNeighborsAfterRemoval(
								Converter.asVanilla(volume),
								Converter.asVanilla(position),
								movedByPiston
								))
				.register(BlockStateBehaviors.EXPLOSION,
						(state) -> (volume, position, explosion, drop) -> state.onExplosionHit(
								Converter.asVanilla(volume),
								Converter.asVanilla(position),
								Converter.asVanilla(explosion),
								(item, pos) -> drop.accept(Converter.asSponge(item), Converter.asSponge(pos))
								))
				.register(BlockStateBehaviors.SHAPE_UPDATE,
						(state) -> (region, volume, position, direction, nPos, nState, random) -> Converter.asSponge(state.updateShape(
								Converter.asVanilla(region),
								Converter.asVanilla(volume),
								Converter.asVanilla(position),
								Converter.asVanilla(direction).getOpposite(),
								Converter.asVanilla(nPos),
								Converter.asVanilla(nState),
								Converter.asVanilla(random)
								)))
				.register(BlockStateBehaviors.SIGNAL_UPDATE,
						(state) -> (volume, pos, notifier, orientation, movedByPiston) -> state.handleNeighborChanged(
								Converter.asVanilla(volume),
								Converter.asVanilla(pos),
								Converter.asVanilla(notifier),
								Converter.asVanilla(orientation.orElse(null)),
								movedByPiston
								))
				.register(BlockStateBehaviors.USE_WITH_ITEM,
						(state) -> (volume, entity, hit, hand, item) -> Converter.asSponge(state.useItemOn(
								Converter.asVanilla(item.asMutable()),
								Converter.asVanilla(volume),
								Converter.asVanilla(entity),
								Converter.asVanilla(hand),
								Converter.asVanilla(hit)
								)))
				.register(BlockStateBehaviors.USE_WITHOUT_ITEM,
						(state) -> (volume, entity, hit) -> Converter.asSponge(state.useWithoutItem(
								Converter.asVanilla(volume),
								Converter.asVanilla(entity),
								Converter.asVanilla(hit)
								)))
				.register(BlockStateBehaviors.ATTACK,
						(state) -> (volume, position, entity) -> {
							state.attack(
									Converter.asVanilla(volume),
									Converter.asVanilla(position),
									Converter.asVanilla(entity)
									);
							return null;
						})
				.register(BlockStateBehaviors.PUSH_REACTION,
						(state) -> () -> Converter.asSponge(state.getPistonPushReaction()))
				.register(BlockStateBehaviors.INSTRUMENT,
						(state) -> () -> Converter.asSponge(state.instrument()))
				.register(BlockStateBehaviors.FLUID,
						(state) -> () -> Converter.asSponge(state.getFluidState()))
				.register(BlockStateBehaviors.REQUIRE_TOOL,
						(state) -> () -> state.requiresCorrectToolForDrops())
				.register(BlockStateBehaviors.REPLACEABLE,
						(state) -> () -> state.canBeReplaced())
				.register(BlockStateBehaviors.REPLACEABLE_BY_FLUID,
						(state) -> (fluid) -> state.canBeReplaced(
								Converter.asVanilla(fluid)
								))
				.register(BlockStateBehaviors.REPLACEABLE_BY_BLOCK,
						(state) -> (context) -> state.canBeReplaced(
								Converter.asVanilla(context)
								))
				.register(BlockStateBehaviors.SUFFOCATION,
						(state) -> (volume, position) -> state.isSuffocating(
								Converter.asVanilla(volume),
								Converter.asVanilla(position)
								))
				.register(BlockStateBehaviors.CAN_SURVIVE,
						(state) -> (volume, position) -> state.canSurvive(
								Converter.asVanilla(volume),
								Converter.asVanilla(position)
								))
				.register(BlockStateBehaviors.CLONE_ITEM,
						(state) -> (volume, position, data) -> Converter.asSponge(state.getCloneItemStack(
								Converter.asVanilla(volume),
								Converter.asVanilla(position),
								data
								)))
				.register(BlockStateBehaviors.BUCKET_PICKUP_ITEM,
						(state) -> (volume, position, entity) -> Converter.asSponge(BucketUtil.bucketPickup(state.getBlock()).pickupBlock(
										Converter.asVanilla(entity.orElse(null)),
										Converter.asVanilla(volume),
										Converter.asVanilla(position),
										state
										)))
				.register(BlockStateBehaviors.BUCKET_PICKUP_SOUND,
						(state) -> () -> BucketUtil.bucketPickup(state.getBlock()).getPickupSound().map(Converter::asSponge))
								;
	}
	
	private void blockTypeData(final RegisterBehaviorDataEvent event) {/*
		event.registration(Block.class).callbacks(BlockState.class)
				.register(BlockStateBehaviors.SPAWN_VALIDATOR,
						(block) -> (state, origin, args) -> properties(block).accessor$isValidSpawn().test(
								state,
								Converter.asVanilla(args.volume()),
								Converter.asVanilla(args.position()),
								Converter.asVanilla(args.entity())
								))
				// Neo adds extension
				.register(BlockStateBehaviors.MAP_COLOR,
						(block) -> (state, origin, args) -> Converter.asSponge(properties(block).accessor$mapColor().apply(
								state
								)))
				.register(BlockStateBehaviors.SIGNAL_CONDUCTOR,
						(block) -> (state, origin, args) -> properties(block).accessor$isRedstoneConductor().test(
								state,
								Converter.asVanilla(args.volume()),
								Converter.asVanilla(args.position())
								))
				.register(BlockStateBehaviors.DIRECT_SIGNAL,
						(block) -> (state, origin, args) -> group(block).invoker$getSignal(
								state,
								Converter.asVanilla(args.volume()),
								Converter.asVanilla(args.position()),
								Converter.asVanilla(args.direction().opposite())
								))
				.register(BlockStateBehaviors.INDIRECT_SIGNAL,
						(block) -> (state, origin, args) -> group(block).invoker$getDirectSignal(
								state,
								Converter.asVanilla(args.volume()),
								Converter.asVanilla(args.position()),
								Converter.asVanilla(args.direction().opposite())
								))
				.register(BlockStateBehaviors.ANALOG_SIGNAL,
						(block) -> (state, origin, args) -> group(block).invoker$getAnalogOutputSignal(
								state,
								Converter.asVanilla(args.volume()),
								Converter.asVanilla(args.position())
								))
				.registerResult(BlockStateBehaviors.DESTRUCTION_RESISTANCE,
						(block) -> (double) block.defaultDestroyTime())
				.register(BlockStateBehaviors.DESTRUCTION_INCREMENT,
						(block) -> (state, origin, args) -> (double) group(block).invoker$getDestroyProgress(
								state,
								Converter.asVanilla(args.entity()),
								Converter.asVanilla(args.volume()),
								Converter.asVanilla(args.position())
								))
				.registerAction(BlockStateBehaviors.BASE_TICK,
						(block) -> (state, origin, args) -> group(block).invoker$tick(
								state,
								Converter.asVanilla(args.volume()),
								Converter.asVanilla(args.position()),
								Converter.asVanilla(args.random())
								))
				.registerAction(BlockStateBehaviors.RANDOM_TICK,
						(block) -> (state, origin, args) -> group(block).invoker$randomTick(
								state,
								Converter.asVanilla(args.volume()),
								Converter.asVanilla(args.position()),
								Converter.asVanilla(args.random())
								))
				.register(BlockStateBehaviors.HAS_RANDOM_TICK,
						(block) -> (state, origin, args) -> group(block).invoker$isRandomlyTicking(state))
				.registerAction(BlockStateBehaviors.ENTITY_INSIDE,
						(block) -> (state, origin, args) -> group(block).invoker$entityInside(
								state,
								Converter.asVanilla(args.volume()),
								Converter.asVanilla(args.position()),
								Converter.asVanilla(args.entity())
								))
				.registerAction(BlockStateBehaviors.PLACE,
						(block) -> (state, origin, args) -> group(block).invoker$onPlace(
								state,
								Converter.asVanilla(args.volume()),
								Converter.asVanilla(args.position()),
								Converter.asVanilla(args.otherState()),
								args.movedByPiston()
								))
				.registerAction(BlockStateBehaviors.REMOVE,
						(block) -> (state, origin, args) -> group(block).invoker$onRemove(
								state,
								Converter.asVanilla(args.volume()),
								Converter.asVanilla(args.position()),
								Converter.asVanilla(args.otherState()),
								args.movedByPiston()
								))
				.registerAction(BlockStateBehaviors.EXPLOSION,
						(block) -> (state, origin, args) -> group(block).invoker$onExplosionHit(
								state,
								Converter.asVanilla(args.volume()),
								Converter.asVanilla(args.position()),
								Converter.asVanilla(args.explosion()),
								(item, pos) -> args.drop().accept(Converter.asSponge(item), Converter.asSponge(pos))
								))
				.register(BlockStateBehaviors.SHAPE_UPDATE,
						(block) -> (state, origin, args) -> Converter.asSponge(group(block).invoker$updateShape(
								state,
								Converter.asVanilla(args.volume()),
								Converter.asVanilla(args.updates()),
								Converter.asVanilla(args.position()),
								Converter.asVanilla(args.direction().opposite()),
								Converter.asVanilla(args.neighbourPosition()),
								Converter.asVanilla(args.neighbourState()),
								Converter.asVanilla(args.random())
								)))
				.registerAction(BlockStateBehaviors.SIGNAL_UPDATE,
						(block) -> (state, origin, args) -> group(block).invoker$neighborChanged(
								state,
								Converter.asVanilla(args.volume()),
								Converter.asVanilla(args.position()),
								Converter.asVanilla(args.notifier()),
								Converter.asVanilla(args.orientation().orElse(null)),
								args.movedByPiston()
								))
				.register(BlockStateBehaviors.USE_WITH_ITEM,
						(block) -> (state, origin, args) -> Converter.asSponge(group(block).invoker$useItemOn(
								Converter.asVanilla(args.item()),
								state,
								Converter.asVanilla(args.volume()),
								Converter.asVanilla(args.hit()).getBlockPos(),
								Converter.asVanilla(args.entity()),
								Converter.asVanilla(args.hand()),
								Converter.asVanilla(args.hit())
								)))
				.register(BlockStateBehaviors.USE_WITHOUT_ITEM,
						(block) -> (state, origin, args) -> Converter.asSponge(group(block).invoker$useWithoutItem(
								state,
								Converter.asVanilla(args.volume()),
								Converter.asVanilla(args.hit()).getBlockPos(),
								Converter.asVanilla(args.entity()),
								Converter.asVanilla(args.hit())
								)))
				.registerAction(BlockStateBehaviors.ATTACK,
						(block) -> (state, origin, args) -> group(block).invoker$attack(
								state,
								Converter.asVanilla(args.volume()),
								Converter.asVanilla(args.position()),
								Converter.asVanilla(args.entity())
								))
				// Neo adds extension
				.registerResult(BlockStateBehaviors.PUSH_REACTION,
						(block) -> Converter.asSponge(properties(block).accessor$pushReaction()))
				.registerResult(BlockStateBehaviors.INSTRUMENT,
						(block) -> Converter.asSponge(properties(block).accessor$instrument()))
				.register(BlockStateBehaviors.FLUID,
						(block) -> (state, origin, args) -> Converter.asSponge(group(block).invoker$getFluidState(
								state
								)))
				.registerResult(BlockStateBehaviors.REQUIRE_TOOL,
						(block) -> properties(block).accessor$requiresCorrectToolForDrops())
				.registerResult(BlockStateBehaviors.REPLACEABLE,
						(block) -> properties(block).accessor$replaceable())
				.register(BlockStateBehaviors.REPLACEABLE_BY_FLUID,
						(block) -> (state, origin, args) -> group(block).invoker$canBeReplaced(
								state,
								Converter.asVanilla(args.fluid())
								))
				.register(BlockStateBehaviors.REPLACEABLE_BY_BLOCK,
						(block) -> (state, origin, args) -> group(block).invoker$canBeReplaced(
								state,
								Converter.asVanilla(args.context())
								))
				.register(BlockStateBehaviors.SUFFOCATION,
						(block) -> (state, origin, args) -> properties(block).accessor$isSuffocating().test(
								state,
								Converter.asVanilla(args.volume()),
								Converter.asVanilla(args.position())
								))
				.register(BlockStateBehaviors.CAN_SURVIVE,
						(block) -> (state, origin, args) -> group(block).invoker$canSurvive(
								state,
								Converter.asVanilla(args.volume()),
								Converter.asVanilla(args.position())
								))
				// Neo adds extension
				.register(BlockStateBehaviors.CLONE_ITEM,
						(block) -> (state, origin, args) -> Converter.asSponge(group(block).invoker$getCloneItemStack(
								Converter.asVanilla(args.volume()),
								Converter.asVanilla(args.position()),
								state,
								args.data()
								)))
				.register(BlockStateBehaviors.BUCKET_PICKUP_ITEM,
						(block) -> (state, origin, args) -> Converter.asSponge(BucketUtil.bucketPickup(block).pickupBlock(
										Converter.asVanilla(args.entity().orElse(null)),
										Converter.asVanilla(args.volume()),
										Converter.asVanilla(args.position()),
										state
										)))

				.register(BlockStateBehaviors.BUCKET_PICKUP_SOUND,
						(block) -> (state, origin, args) -> BucketUtil.bucketPickup(block).getPickupSound().map(Converter::asSponge))
						;*/
	}
	
	private static BlockBehaviourAccessor behavior(final Block block) {
		return (BlockBehaviourAccessor) block;
	}
	
	private static BlockBehaviour_PropertiesAccessor properties(final Block block) {
		return ((BlockBehaviour_PropertiesAccessor) block.properties());
	}
}
