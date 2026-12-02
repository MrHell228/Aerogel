package net.hellheim.aerogel.mixin.world.item;

import java.util.function.Predicate;

import org.spongepowered.asm.mixin.Mixin;

import com.llamalad7.mixinextras.injector.wrapmethod.WrapMethod;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;

import net.hellheim.aerogel.common.behavior.CommonArgs;
import net.hellheim.aerogel.custom.type.item.ItemTypeBehaviors;
import net.minecraft.world.item.CrossbowItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.ProjectileWeaponItem;

@Mixin(ProjectileWeaponItem.class)
public abstract class ProjectileWeaponItemMixin extends ItemMixin {

    @WrapMethod(method = "getSupportedHeldProjectiles")
    private Predicate<ItemStack> aerogel$wrap$getSupportedHeldProjectiles(
            final Operation<Predicate<ItemStack>> original
    ) {
        if ((Object) this instanceof CrossbowItem) {
            return original.call();
        }

        final var callback = this.aerogel$impl$callback(ItemTypeBehaviors.SUPPORTED_PROJECTILE_HELD);
        return callback == null
                ? original.call()
                : (Predicate) callback.call(
                this,
                args -> (Predicate) original.call(),
                CommonArgs.empty()
                );
    }
}
