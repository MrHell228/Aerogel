package net.hellheim.aerogel.mixin.world.entity.player;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Slice;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;

import net.bytebuddy.jar.asm.Opcodes;
import net.hellheim.aerogel.common.AerogelPlugin;
import net.minecraft.core.Holder;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;

@Mixin(Player.class)
public abstract class PlayerMixin {

    @WrapOperation(
            method = {
                    // Vanilla
                    "getDestroySpeed(Lnet/minecraft/world/level/block/state/BlockState;)F",
                    // Neoforge
                    "getDestroySpeed(Lnet/minecraft/world/level/block/state/BlockState;Lnet/minecraft/core/BlockPos;)F"
            },
            at = @At(
                    value = "INVOKE",
                    target = "Lnet/minecraft/world/effect/MobEffectUtil;hasDigSpeed(Lnet/minecraft/world/entity/LivingEntity;)Z"
            ),
            require = 1
    )
    private boolean aerogel$disableVanillaEffectDigSpeedIncrease(
            final LivingEntity mob, final Operation<Boolean> original
    ) {
        return !AerogelPlugin.customMiningEnabled() && original.call(mob);
    }

    @WrapOperation(
            method = {
                    // Vanilla
                    "getDestroySpeed(Lnet/minecraft/world/level/block/state/BlockState;)F",
                    // Neoforge
                    "getDestroySpeed(Lnet/minecraft/world/level/block/state/BlockState;Lnet/minecraft/core/BlockPos;)F"
            },
            at = @At(
                    value = "INVOKE",
                    target = "Lnet/minecraft/world/entity/player/Player;hasEffect(Lnet/minecraft/core/Holder;)Z",
                    ordinal = 0
            ),
            slice = @Slice(
                    from = @At(
                            value = "FIELD",
                            target = "Lnet/minecraft/world/effect/MobEffects;MINING_FATIGUE:Lnet/minecraft/core/Holder;",
                            opcode = Opcodes.GETSTATIC
                    )
            ),
            require = 1
    )
    private boolean aerogel$disableVanillaEffectDigSpeedDecrease(
            final Player instance, final Holder<MobEffect> holder, final Operation<Boolean> original
    ) {
        return !AerogelPlugin.customMiningEnabled() && original.call(instance, holder);
    }
}
