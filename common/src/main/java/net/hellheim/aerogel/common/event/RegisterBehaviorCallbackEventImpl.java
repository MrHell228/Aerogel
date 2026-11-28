package net.hellheim.aerogel.common.event;

import java.util.HashMap;
import java.util.Map;
import java.util.Objects;

import org.spongepowered.api.Game;
import org.spongepowered.api.block.BlockState;
import org.spongepowered.api.event.Cause;
import org.spongepowered.common.event.lifecycle.AbstractLifecycleEvent;

import io.leangen.geantyref.TypeToken;
import net.hellheim.aerogel.custom.behavior.BehaviorCallbackHolder;
import net.hellheim.aerogel.custom.behavior.BehaviorCallbackHolderLogic;
import net.hellheim.aerogel.custom.behavior.BehaviorCallbackHolderProxy;
import net.hellheim.aerogel.custom.behavior.type.BlockStateExtension;
import net.hellheim.aerogel.event.RegisterBehaviorCallbackEvent;

public class RegisterBehaviorCallbackEventImpl<T, H>
		extends AbstractLifecycleEvent
		implements RegisterBehaviorCallbackEvent<T, H> {
	
	private final TypeToken<H> holderType;
	private final TypeToken<T> typeType;
	public final Map<T, BehaviorStepImpl<T, H>> steps = new HashMap<>();
	
	public RegisterBehaviorCallbackEventImpl(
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
	public BehaviorStep<T, H> type(T type) {
		Objects.requireNonNull(type, "type");
		return this.steps.computeIfAbsent(type, BehaviorStepImpl::new);
	}
	
	public static final class BehaviorStepImpl<T, H> implements
			BehaviorStep<T, H>,
			BehaviorCallbackHolderProxy.Mutable<H, BehaviorStep<T, H>>{
		
		private final T type;
		public final BehaviorCallbackHolderLogic.Mutable<H> callbacks;
		
		private BehaviorStepImpl(final T type) {
			this.type = type;
			this.callbacks = BehaviorCallbackHolderLogic.mutable();
		}
		
		@Override
		public T type() {
			return this.type;
		}
		
		@Override
		public BehaviorCallbackHolder.Mutable<H, ?> getAsBehaviorCallbackHolder() {
			return this.callbacks;
		}
	}
	
	public static final class BlockStatesImpl
			extends RegisterBehaviorCallbackEventImpl<BlockState, BlockStateExtension>
			implements RegisterBehaviorCallbackEvent.BlockStates {

		public BlockStatesImpl(final Cause cause, final Game game) {
			super(cause, game, BlockStateExtension.class, BlockState.class);
		}
	}
}
