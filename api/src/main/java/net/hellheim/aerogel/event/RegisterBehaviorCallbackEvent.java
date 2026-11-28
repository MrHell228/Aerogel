package net.hellheim.aerogel.event;

import java.util.Arrays;
import java.util.function.Supplier;
import java.util.stream.Stream;

import org.spongepowered.api.block.BlockState;
import org.spongepowered.api.block.BlockType;
import org.spongepowered.api.event.BiGenericEvent;
import org.spongepowered.api.event.lifecycle.LifecycleEvent;

import com.google.common.collect.Streams;

import net.hellheim.aerogel.custom.behavior.BehaviorCallbackHolder;
import net.hellheim.aerogel.custom.behavior.type.BlockStateExtension;

public interface RegisterBehaviorCallbackEvent<T, H> extends LifecycleEvent, BiGenericEvent<T, H> {
	
	BehaviorStep<T, H> type(T type);
	
	interface BehaviorStep<T, H> extends BehaviorCallbackHolder.Mutable<H, BehaviorStep<T, H>> {
		
		T type();
	}
	
	/**
	 * Specific {@link RegisterBehaviorCallbackEvent} for {@link BlockState}s that simplifies massive registration.
	 */
	interface BlockStates extends RegisterBehaviorCallbackEvent<BlockState, BlockStateExtension> {
		
		default BehaviorStep<BlockState, BlockStateExtension> state(BlockState state) {
			return this.type(state);
		}
		
		
		default Stream<BehaviorStep<BlockState, BlockStateExtension>> states(final Stream<? extends BlockState> states) {
			return states.map(this::state);
		}
		
		default Stream<BehaviorStep<BlockState, BlockStateExtension>> states(final BlockState... states) {
			return this.states(Arrays.stream(states));
		}
		
		@SuppressWarnings("unchecked")
		default Stream<BehaviorStep<BlockState, BlockStateExtension>> states(final Supplier<? extends BlockState>... states) {
			return this.states(Arrays.stream(states).map(Supplier::get));
		}
		
		default Stream<BehaviorStep<BlockState, BlockStateExtension>> states(final Iterable<? extends BlockState> states) {
			return this.states(Streams.stream(states));
		}
		
		
		default BehaviorStep<BlockState, BlockStateExtension> defaultState(final BlockType type) {
			return this.state(type.defaultState());
		}
		
		default BehaviorStep<BlockState, BlockStateExtension> defaultState(final Supplier<? extends BlockType> type) {
			return this.defaultState(type.get());
		}
		
		
		default Stream<BehaviorStep<BlockState, BlockStateExtension>> defaultStates(final Stream<? extends BlockType> types) {
			return types.map(this::defaultState);
		}
		
		default Stream<BehaviorStep<BlockState, BlockStateExtension>> defaultStates(final BlockType... types) {
			return this.defaultStates(Arrays.stream(types));
		}
		
		@SuppressWarnings("unchecked")
		default Stream<BehaviorStep<BlockState, BlockStateExtension>> defaultStates(final Supplier<? extends BlockType>... types) {
			return this.defaultStates(Arrays.stream(types).map(Supplier::get));
		}
		
		default Stream<BehaviorStep<BlockState, BlockStateExtension>> defaultStates(final Iterable<? extends BlockType> types) {
			return this.defaultStates(Streams.stream(types));
		}
		
		
		default Stream<BehaviorStep<BlockState, BlockStateExtension>> allStates(final Stream<? extends BlockType> types) {
			return types.flatMap(type -> type.validStates().stream()).map(this::state);
		}
		
		default Stream<BehaviorStep<BlockState, BlockStateExtension>> allStates(final BlockType... types) {
			return this.allStates(Arrays.stream(types));
		}
		
		@SuppressWarnings("unchecked")
		default Stream<BehaviorStep<BlockState, BlockStateExtension>> allStates(final Supplier<? extends BlockType>... types) {
			return this.allStates(Arrays.stream(types).map(Supplier::get));
		}
		
		default Stream<BehaviorStep<BlockState, BlockStateExtension>> allStates(final Iterable<? extends BlockType> types) {
			return this.allStates(Streams.stream(types));
		}
	}
}
