package net.hellheim.aerogel.mixin.world.item;

import java.util.function.Predicate;

import org.spongepowered.asm.mixin.Mixin;

import com.llamalad7.mixinextras.injector.wrapmethod.WrapMethod;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;

import net.hellheim.aerogel.common.behavior.CommonArgs;
import net.hellheim.aerogel.custom.type.item.ItemTypeBehaviors;
import net.minecraft.world.item.BowItem;
import net.minecraft.world.item.ItemStack;

@Mixin(BowItem.class)
public abstract class BowItemMixin extends ProjectileWeaponItemMixin {

    @WrapMethod(method = "getAllSupportedProjectiles")
    private Predicate<ItemStack> aerogel$wrap$getAllSupportedProjectiles(
            final Operation<Predicate<ItemStack>> original
    ) {
        final var callback = this.aerogel$impl$callback(ItemTypeBehaviors.SUPPORTED_PROJECTILE_ALL);
        return callback == null
                ? original.call()
                : (Predicate) callback.call(
                this,
                args -> (Predicate) original.call(),
                CommonArgs.empty()
                );
    }
}
