package net.hellheim.aerogel.mixin.world.item;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyArg;

import net.hellheim.aerogel.bridge.FakeableNetworkValueBridge;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.item.BlockItem;

@Mixin(BlockItem.class)
public abstract class BlockItemMixin {

    @ModifyArg(
            method = "place",
            at = @At(
                    value = "INVOKE",
                    target = "Lnet/minecraft/world/level/Level;playSound(Lnet/minecraft/world/entity/Entity;Lnet/minecraft/core/BlockPos;Lnet/minecraft/sounds/SoundEvent;Lnet/minecraft/sounds/SoundSource;FF)V"
            )
    )
    private Entity aerogel$playPlaceSoundToPlayerForCustomBlocks(final Entity player) {
        return FakeableNetworkValueBridge.isNetworkFaked(this) ? null : player;
    }
}
