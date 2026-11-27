package net.hellheim.aerogel.mixin.world.item;

import com.llamalad7.mixinextras.injector.wrapmethod.WrapMethod;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import net.hellheim.aerogel.common.behaviour.CommonArgs;
import net.hellheim.aerogel.custom.type.item.ItemTypeBehaviours;
import net.minecraft.world.item.CrossbowItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.ProjectileWeaponItem;
import org.spongepowered.asm.mixin.Mixin;

import java.util.function.Predicate;

@Mixin(ProjectileWeaponItem.class)
public abstract class ProjectileWeaponItemMixin extends ItemMixin {

    @WrapMethod(method = "getSupportedHeldProjectiles")
    private Predicate<ItemStack> aerogel$wrap$getSupportedHeldProjectiles(
            final Operation<Predicate<ItemStack>> original
    ) {
        if ((Object) this instanceof CrossbowItem) {
            return original.call();
        }

        final var callback = this.aerogel$impl$callback(ItemTypeBehaviours.SUPPORTED_PROJECTILE_HELD);
        return callback == null
                ? original.call()
                : (Predicate) callback.call(
                this,
                args -> (Predicate) original.call(),
                CommonArgs.empty()
                );
    }
}
