package net.hellheim.aerogel.mixin.world.item.alchemy;

import java.util.List;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.item.alchemy.Potion;

@Mixin(Potion.class)
public interface PotionAccessor {

    @Accessor("effects") List<MobEffectInstance> accessor$effects();

    @Accessor("effects") void accessor$effects(List<MobEffectInstance> effects);
}
