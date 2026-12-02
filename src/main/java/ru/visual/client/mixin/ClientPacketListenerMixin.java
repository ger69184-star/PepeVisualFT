package ru.visual.client.mixin;

import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientPacketListener;
import net.minecraft.network.protocol.game.ClientboundLevelParticlesPacket;
import net.minecraft.network.protocol.game.ClientboundSetTimePacket;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import ru.visual.client.module.impl.ParticleBudget;
import ru.visual.client.module.impl.ServerInfo;

@Mixin(ClientPacketListener.class)
public class ClientPacketListenerMixin {
    @Inject(method = "handleSetTime", at = @At("TAIL"), require = 0)
    private void pepevisual$tps(ClientboundSetTimePacket packet, CallbackInfo ci) {
        ServerInfo.onTimePacket();
    }

    // Only on the client packet-processing thread. Never touch movement, combat, inventory or keep-alives.
    @Inject(method = "handleParticleEvent", at = @At("HEAD"), cancellable = true, require = 0)
    private void pepevisual$particleBudget(ClientboundLevelParticlesPacket packet, CallbackInfo ci) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.packetProcessor().isSameThread() && ParticleBudget.handle(mc, packet)) ci.cancel();
    }
}
