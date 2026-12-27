package dev.rigelx2b.stutterfix.neoforge;

import dev.rigelx2b.stutterfix.Protocol;
import dev.rigelx2b.stutterfix.client.BoostPayload;
import dev.rigelx2b.stutterfix.client.ClientBoost;
import net.minecraft.client.Minecraft;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.common.Mod;
import net.neoforged.neoforge.client.event.ClientPlayerNetworkEvent;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.client.network.ClientPacketDistributor;
import net.neoforged.neoforge.client.network.event.RegisterClientPayloadHandlersEvent;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.network.event.RegisterPayloadHandlersEvent;

@Mod(value = Protocol.NAMESPACE, dist = Dist.CLIENT)
public final class ElytraStutterFixNeoForge {

    public ElytraStutterFixNeoForge(IEventBus modBus) {
        // Optional, or NeoForge refuses to join servers without the channel.
        modBus.addListener(RegisterPayloadHandlersEvent.class, event -> event.registrar("1").optional()
            .playBidirectional(BoostPayload.TYPE, BoostPayload.CODEC, (payload, context) -> { }));
        modBus.addListener(RegisterClientPayloadHandlersEvent.class, event -> event.register(BoostPayload.TYPE,
            (payload, context) -> ClientBoost.STATE.receive(payload.bytes())));
        NeoForge.EVENT_BUS.addListener(ClientPlayerNetworkEvent.LoggingIn.class, event -> ClientBoost.forget());
        NeoForge.EVENT_BUS.addListener(ClientPlayerNetworkEvent.LoggingOut.class, event -> ClientBoost.forget());
        NeoForge.EVENT_BUS.addListener(ClientTickEvent.Post.class, event -> {
            Minecraft client = Minecraft.getInstance();
            ClientBoost.endTick(client, () -> client.player.connection.hasChannel(BoostPayload.TYPE),
                ClientPacketDistributor::sendToServer);
        });
    }
}
