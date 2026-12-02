package net.hellheim.aerogel.mixin.network.protocol.game;

import java.util.List;

import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import net.hellheim.aerogel.common.AerogelPlugin;
import net.hellheim.aerogel.common.util.NetworkUtil;
import net.minecraft.network.protocol.game.ClientboundUpdateAttributesPacket;

@Mixin(ClientboundUpdateAttributesPacket.class)
public abstract class ClientboundUpdateAttributesPacketMixin {

    @Shadow @Final private List<ClientboundUpdateAttributesPacket.AttributeSnapshot> attributes;

    @Inject(method = "<init>(ILjava/util/Collection;)V", at = @At("RETURN"))
    private void aerogel$addBreakSpeedAttribute(final CallbackInfo ci) {
        if (AerogelPlugin.customMiningEnabled()) {
            this.attributes.add(NetworkUtil.miningSpeedAttribute());
        }
    }
}
