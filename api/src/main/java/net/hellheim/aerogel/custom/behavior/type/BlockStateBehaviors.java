package net.hellheim.aerogel.custom.behavior.type;

import java.util.Optional;

import org.spongepowered.api.block.BlockState;
import org.spongepowered.api.block.BlockType;
import org.spongepowered.api.block.BlockTypes;
import org.spongepowered.api.data.type.InstrumentType;
import org.spongepowered.api.data.type.PushReaction;
import org.spongepowered.api.effect.sound.SoundType;
import org.spongepowered.api.entity.Entity;
import org.spongepowered.api.entity.EntityType;
import org.spongepowered.api.entity.living.Living;
import org.spongepowered.api.entity.living.player.Player;
import org.spongepowered.api.fluid.FluidState;
import org.spongepowered.api.item.inventory.ItemStack;
import org.spongepowered.api.map.color.MapColorType;
import org.spongepowered.api.util.AABB;
import org.spongepowered.api.world.World;
import org.spongepowered.api.world.WorldLike;
import org.spongepowered.api.world.volume.game.PrimitiveGameVolume;
import org.spongepowered.api.world.volume.game.Region;
import org.spongepowered.api.world.volume.game.UpdatableVolume;

import net.hellheim.aerogel.Aerogel;
import net.hellheim.aerogel.custom.behavior.Behavior.SimpleBoolean;
import net.hellheim.aerogel.custom.behavior.Behavior.SimpleObject;
import net.hellheim.aerogel.custom.behavior.BehaviorType;
import net.hellheim.aerogel.custom.behavior.type.BlockStateBehavior.CloneItem;
import net.hellheim.aerogel.custom.behavior.type.BlockStateBehavior.ExplosionHit;
import net.hellheim.aerogel.custom.behavior.type.BlockStateBehavior.Locatable;
import net.hellheim.aerogel.custom.behavior.type.BlockStateBehavior.LocatableEntity;
import net.hellheim.aerogel.custom.behavior.type.BlockStateBehavior.Place;
import net.hellheim.aerogel.custom.behavior.type.BlockStateBehavior.Remove;
import net.hellheim.aerogel.custom.behavior.type.BlockStateBehavior.ReplaceableByBlock;
import net.hellheim.aerogel.custom.behavior.type.BlockStateBehavior.ReplaceableByFluid;
import net.hellheim.aerogel.custom.behavior.type.BlockStateBehavior.ShapeUpdate;
import net.hellheim.aerogel.custom.behavior.type.BlockStateBehavior.SignalPower;
import net.hellheim.aerogel.custom.behavior.type.BlockStateBehavior.SignalUpdate;
import net.hellheim.aerogel.custom.behavior.type.BlockStateBehavior.Tick;
import net.hellheim.aerogel.custom.behavior.type.BlockStateBehavior.UseWithItem;
import net.hellheim.aerogel.custom.behavior.type.BlockStateBehavior.UseWithoutItem;

public final class BlockStateBehaviors {
	
	public static final BehaviorType<LocatableEntity<Boolean, PrimitiveGameVolume, EntityType<?>>> SPAWN_VALIDATOR = BehaviorType.of(Aerogel.key("spawn_validator"));
	
	public static final BehaviorType<Locatable<MapColorType, PrimitiveGameVolume>> MAP_COLOR = BehaviorType.of(Aerogel.key("map_color"));
	
	public static final BehaviorType<Locatable<Boolean, PrimitiveGameVolume>> SIGNAL_CONDUCTOR = BehaviorType.of(Aerogel.key("signal_conductor"));
	
	/**
	 * Signal that will power neighbour blocks.
	 */
	public static final BehaviorType<SignalPower<PrimitiveGameVolume>> DIRECT_SIGNAL = BehaviorType.of(Aerogel.key("direct_signal"));
	
	/**
	 * Signal that will go through neighbour blocks. <br>
	 * 
	 * In vanilla this behavior usually filters result of
	 * {@link BlockStateExtension#get(BehaviorType)}
	 * for {@link #DIRECT_SIGNAL} behavior by side. <br>
	 * 
	 * Used by {@link BlockTypes#REPEATER} (horizontally) and other redstone-related blocks (upwards).
	 */
	public static final BehaviorType<SignalPower<PrimitiveGameVolume>> INDIRECT_SIGNAL = BehaviorType.of(Aerogel.key("indirect_signal"));
	
	/**
	 * Result of this behavior is usually used by {@link BlockTypes#COMPARATOR}.
	 */
	public static final BehaviorType<SignalPower<World<?, ?>>> ANALOG_SIGNAL = BehaviorType.of(Aerogel.key("analog_signal"));
	
	/**
	 * The strength of the block for destruction. <br>
	 * The bigger this value, the longer it will take for block to be destroyed. <br>
	 * Special value of -1 makes block unbreakable and not movable by piston.
	 */
	public static final BehaviorType<Locatable<Double, PrimitiveGameVolume>> DESTRUCTION_RESISTANCE = BehaviorType.of(Aerogel.key("destruction_resistance"));
	
	/**
	 * The increment of the destruction progress per tick. <br>
	 * Value greater than or equal to 1 makes block break instantly.
	 */
	public static final BehaviorType<LocatableEntity<Double, PrimitiveGameVolume, Player>> DESTRUCTION_INCREMENT = BehaviorType.of(Aerogel.key("destruction_increment"));
	
	/**
	 * Adding this behavior doesn't make block ticking "naturally". <br>
	 * Ticks must be scheduled through {@link UpdatableVolume#scheduledBlockUpdates()}. <br>
	 * For example, ticks could be scheduled in {@link #PLACE}, {@link #SHAPE_UPDATE} or in {@link #BASE_TICK} itself.
	 */
	public static final BehaviorType<Tick> BASE_TICK = BehaviorType.of(Aerogel.key("base_tick"));
	
	/**
	 * Adding this behavior doesn't make block randomly ticking "naturally". <br>
	 * 
	 * @see #HAS_RANDOM_TICK
	 */
	public static final BehaviorType<Tick> RANDOM_TICK = BehaviorType.of(Aerogel.key("random_tick"));
	
	/**
	 * Used to decide whether block should receive natural random ticks.
	 * 
	 * @see #RANDOM_TICK
	 */
	public static final BehaviorType<SimpleBoolean> HAS_RANDOM_TICK = BehaviorType.of(Aerogel.key("has_random_tick"));
	
	/**
	 * Called when {@link Entity}'s {@link AABB} collides with the {@link BlockState}.
	 */
	public static final BehaviorType<LocatableEntity<Void, World<?, ?>, Entity>> ENTITY_INSIDE = BehaviorType.of(Aerogel.key("entity_inside"));
	
	/**
	 * Called when {@link BlockState} enters the world.
	 */
	public static final BehaviorType<Place> PLACE = BehaviorType.of(Aerogel.key("place"));
	
	/**
	 * Called when {@link BlockState} leaves the world.
	 */
	public static final BehaviorType<Remove> REMOVE = BehaviorType.of(Aerogel.key("remove"));
	
	/**
	 * Called when {@link BlockState} is interacted with by the explosion.
	 */
	public static final BehaviorType<ExplosionHit> EXPLOSION = BehaviorType.of(Aerogel.key("explosion"));
	
	/**
	 * Called when neighbour {@link BlockState}s are changed. <br>
	 * 
	 * This is usually used to update properties that could be
	 * considered as "shape" depending on neighbour blocks and
	 * by waterlogged blocks to schedule liquid ticks.
	 */
	public static final BehaviorType<ShapeUpdate> SHAPE_UPDATE = BehaviorType.of(Aerogel.key("shape_update"));
	
	/**
	 * Called when {@link BlockState} is updated through
	 * {@link WorldExtension#updateAt(int, int, int, BlockType)} (mostly by signal-related blocks). <br>
	 * This is usually used to update properties that rely on redstone signal.
	 */
	public static final BehaviorType<SignalUpdate> SIGNAL_UPDATE = BehaviorType.of(Aerogel.key("signal_update"));
	
	public static final BehaviorType<UseWithItem> USE_WITH_ITEM = BehaviorType.of(Aerogel.key("use_with_item"));
	
	public static final BehaviorType<UseWithoutItem> USE_WITHOUT_ITEM = BehaviorType.of(Aerogel.key("use_without_item"));
	
	public static final BehaviorType<LocatableEntity<Void, World<?, ?>, Player>> ATTACK = BehaviorType.of(Aerogel.key("attack"));
	
	/**
	 * Used by {@link BlockTypes#PISTON} and {@link BlockTypes#STICKY_PISTON}.
	 */
	public static final BehaviorType<SimpleObject<PushReaction>> PUSH_REACTION = BehaviorType.of(Aerogel.key("push_reaction"));
	
	/**
	 * Used by {@link BlockTypes#NOTE_BLOCK}.
	 */
	public static final BehaviorType<SimpleObject<InstrumentType>> INSTRUMENT = BehaviorType.of(Aerogel.key("instrument"));
	
	public static final BehaviorType<SimpleObject<FluidState>> FLUID = BehaviorType.of(Aerogel.key("fluid"));
	
	public static final BehaviorType<SimpleBoolean> REQUIRE_TOOL = BehaviorType.of(Aerogel.key("require_tool"));
	
	public static final BehaviorType<SimpleBoolean> REPLACEABLE = BehaviorType.of(Aerogel.key("replaceable"));
	
	public static final BehaviorType<ReplaceableByFluid> REPLACEABLE_BY_FLUID = BehaviorType.of(Aerogel.key("replaceable_by_fluid"));
	
	public static final BehaviorType<ReplaceableByBlock> REPLACEABLE_BY_BLOCK = BehaviorType.of(Aerogel.key("replaceable_by_block"));
	
	/**
	 * Used to decide whether entities will suffocate in the block.
	 */
	public static final BehaviorType<Locatable<Boolean, PrimitiveGameVolume>> SUFFOCATION = BehaviorType.of(Aerogel.key("suffocation"));
	
	/**
	 * If this behavior returns true, {@link #SHAPE_UPDATE} would be called
	 * for this block with each neighbour around it when generated in the world.
	 */
	public static final BehaviorType<Locatable<Boolean, PrimitiveGameVolume>> POST_PROCESSING = BehaviorType.of(Aerogel.key("post_processing"));
	
	public static final BehaviorType<Locatable<Boolean, Region<?>>> CAN_SURVIVE = BehaviorType.of(Aerogel.key("can_survive"));
	
	/**
	 * The item representation of the block. <br>
	 * Usually it's asked when player uses the middle mouse button. <br>
	 * If block doesn't have an item representation, this behavior would return {@link ItemStack#empty()}.
	 */
	public static final BehaviorType<CloneItem> CLONE_ITEM = BehaviorType.of(Aerogel.key("clone_item"));
	
	/**
	 * TODO Can do something and return item filled "bucket".
	 */
	public static final BehaviorType<LocatableEntity<ItemStack, WorldLike<?>, Optional<Living>>> BUCKET_PICKUP_ITEM = BehaviorType.of(Aerogel.key("bucket_pickup_item"));
	
	public static final BehaviorType<SimpleObject<Optional<SoundType>>> BUCKET_PICKUP_SOUND = BehaviorType.of(Aerogel.key("bucket_pickup_sound"));
	
	private BlockStateBehaviors() {
	}
}
