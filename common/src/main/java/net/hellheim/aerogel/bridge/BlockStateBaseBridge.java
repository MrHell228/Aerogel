package net.hellheim.aerogel.bridge;

import net.hellheim.aerogel.custom.behaviour.BehaviourCallbackHolderLogic;
import net.hellheim.aerogel.custom.behaviour.type.BlockStateExtension;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.block.state.BlockState;
import org.checkerframework.checker.nullness.qual.Nullable;

import net.minecraft.core.BlockPos;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.block.entity.BlockEntity;

import java.util.Optional;

public interface BlockStateBaseBridge {

    void aerogel$bridge$setNetworkState(BlockState state);
	
	void aerogel$bridge$set(BehaviourCallbackHolderLogic<BlockStateExtension> callbacks);
	
	@Nullable BlockEntity aerogel$bridge$newBlockEntity(BlockGetter getter, BlockPos pos);

    ItemStack aerogel$bridge$bucketPickup$item(LevelAccessor accessor, BlockPos pos, @Nullable LivingEntity user);

    Optional<SoundEvent> aerogel$bridge$bucketPickup$sound();
}
