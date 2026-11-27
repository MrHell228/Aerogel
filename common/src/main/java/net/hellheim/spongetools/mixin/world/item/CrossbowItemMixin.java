package net.hellheim.spongetools.mixin.world.item;

import com.llamalad7.mixinextras.injector.wrapmethod.WrapMethod;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import net.hellheim.spongetools.common.behaviour.CommonArgs;
import net.hellheim.spongetools.custom.type.item.ItemTypeBehaviours;
import net.minecraft.world.item.CrossbowItem;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;

import java.util.function.Predicate;

@Mixin(CrossbowItem.class)
public abstract class CrossbowItemMixin extends ProjectileWeaponItemMixin {

    @WrapMethod(method = "getSupportedHeldProjectiles")
    private Predicate<ItemStack> spongetools$wrap$getSupportedHeldProjectiles(
            final Operation<Predicate<ItemStack>> original
    ) {
        final var callback = this.spongetools$impl$callback(ItemTypeBehaviours.SUPPORTED_PROJECTILE_HELD);
        return callback == null
                ? original.call()
                : (Predicate) callback.call(
                this,
                args -> (Predicate) original.call(),
                CommonArgs.empty()
                );
    }

    @WrapMethod(method = "getAllSupportedProjectiles")
    private Predicate<ItemStack> spongetools$wrap$getAllSupportedProjectiles(
            final Operation<Predicate<ItemStack>> original
    ) {
        final var callback = this.spongetools$impl$callback(ItemTypeBehaviours.SUPPORTED_PROJECTILE_ALL);
        return callback == null
                ? original.call()
                : (Predicate) callback.call(
                this,
                args -> (Predicate) original.call(),
                CommonArgs.empty()
                );
    }
}
