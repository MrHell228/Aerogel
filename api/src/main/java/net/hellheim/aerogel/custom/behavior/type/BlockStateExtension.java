package net.hellheim.aerogel.custom.behavior.type;

import java.util.Objects;

import org.spongepowered.api.block.BlockState;

import net.hellheim.aerogel.custom.behavior.BehaviorCallbackHolder;
import net.hellheim.aerogel.custom.behavior.BehaviorHolder;
import net.hellheim.aerogel.proxy.solid.block.BlockStateProxy;

/**
 * Can be used to override default {@link BlockState} behavior.
 */
public interface BlockStateExtension extends
		BehaviorHolder.Defaulted,
		BehaviorCallbackHolder<BlockStateExtension>,
		BlockStateProxy {
	
	static BlockStateExtension getFor(final BlockState state) {
		return (BlockStateExtension) Objects.requireNonNull(state, "state");
	}
	
	BlockState state();
	
	BlockState display();
	
	@Override
	default BlockState getAsBlockState() {
		return this.state();
	}
	
	@Override
	default Object getAsActualBehaviorHolder() {
		return this.state();
	}
}
