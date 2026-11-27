package net.hellheim.spongetools.common.event;

import java.util.HashMap;
import java.util.Map;
import java.util.Objects;

import org.spongepowered.api.Game;
import org.spongepowered.api.block.BlockState;
import org.spongepowered.api.event.Cause;
import org.spongepowered.common.event.lifecycle.AbstractLifecycleEvent;

import io.leangen.geantyref.TypeToken;
import net.hellheim.spongetools.custom.behaviour.BehaviourCallbackHolder;
import net.hellheim.spongetools.custom.behaviour.BehaviourCallbackHolderLogic;
import net.hellheim.spongetools.custom.behaviour.BehaviourCallbackHolderProxy;
import net.hellheim.spongetools.custom.behaviour.type.BlockStateExtension;
import net.hellheim.spongetools.event.RegisterBehaviourCallbackEvent;

public class RegisterBehaviourCallbackEventImpl<T, H>
		extends AbstractLifecycleEvent
		implements RegisterBehaviourCallbackEvent<T, H> {
	
	private final TypeToken<H> holderType;
	private final TypeToken<T> typeType;
	public final Map<T, BehaviourStepImpl<T, H>> steps = new HashMap<>();
	
	public RegisterBehaviourCallbackEventImpl(
		final Cause cause, final Game game, final Class<H> holderClass, final Class<T> typeClass
	) {
		super(cause, game);
		this.holderType = TypeToken.get(holderClass);
		this.typeType = TypeToken.get(typeClass);
	}
	
	@Override
	public TypeToken<H> secondaryParamType() {
		return this.holderType;
	}
	
	@Override
	public TypeToken<T> paramType() {
		return this.typeType;
	}
	
	@Override
	public BehaviourStep<T, H> type(T type) {
		Objects.requireNonNull(type, "type");
		return this.steps.computeIfAbsent(type, BehaviourStepImpl::new);
	}
	
	public static final class BehaviourStepImpl<T, H> implements
			RegisterBehaviourCallbackEvent.BehaviourStep<T, H>,
			BehaviourCallbackHolderProxy.Mutable<H, BehaviourStep<T, H>>{
		
		private final T type;
		public final BehaviourCallbackHolderLogic.Mutable<H> callbacks;
		
		private BehaviourStepImpl(final T type) {
			this.type = type;
			this.callbacks = BehaviourCallbackHolderLogic.mutable();
		}
		
		@Override
		public T type() {
			return this.type;
		}
		
		@Override
		public BehaviourCallbackHolder.Mutable<H, ?> getAsBehaviourCallbackHolder() {
			return this.callbacks;
		}
	}
	
	public static final class BlockStatesImpl
			extends RegisterBehaviourCallbackEventImpl<BlockState, BlockStateExtension>
			implements RegisterBehaviourCallbackEvent.BlockStates {

		public BlockStatesImpl(final Cause cause, final Game game) {
			super(cause, game, BlockStateExtension.class, BlockState.class);
		}
	}
}
