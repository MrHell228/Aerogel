package net.hellheim.aerogel.mixin.world.entity;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import net.hellheim.aerogel.bridge.EntityBridge;
import net.hellheim.aerogel.common.entity.EntityDisplayImpl;
import net.hellheim.aerogel.custom.behavior.BehaviorHolder;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.Level;

@Mixin(Entity.class)
public abstract class EntityMixin implements EntityBridge, BehaviorHolder.Defaulted {

    @Shadow private Level level;
    
    @Unique private final EntityDisplayImpl aerogel$display = new EntityDisplayImpl((Entity) (Object) this);

    @Override
    public Object getAsActualBehaviorHolder() {
        return this;
    }

    @Override
    public org.spongepowered.api.entity.Entity owner() {
        return (org.spongepowered.api.entity.Entity) this;
    }

    @Override
    public EntityDisplayImpl display() {
        return this.aerogel$display;
    }

    @Inject(method = "setRemoved", at = @At("RETURN"))
    private void aerogel$removeDisplay(final Entity.RemovalReason reason, final CallbackInfo callback) {
        this.aerogel$display.clear();
    }

    @Override
    public void act(final byte action) {
        if (this.level instanceof final ServerLevel serverLevel) {
            //serverLevel.broadcastEntityEvent((Entity) this, action).getChunkSource().broadcast();
        }
        //this.level.getChunkSource().
        // TODO Auto-generated method stub

    }

    // TODO redirect Block methods in getBlockSpeedFactor & getBlockJumpFactor to BlockStateBaseBridge
}
