package dev.rigelx2b.stutterfix.fabric;

import dev.rigelx2b.stutterfix.client.BoostPayload;
import dev.rigelx2b.stutterfix.client.ClientBoost;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayConnectionEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;

public final class ElytraStutterFixFabric implements ClientModInitializer {

    @Override
    public void onInitializeClient() {
        PayloadTypeRegistry.clientboundPlay().register(BoostPayload.TYPE, BoostPayload.CODEC);
        PayloadTypeRegistry.serverboundPlay().register(BoostPayload.TYPE, BoostPayload.CODEC);
        ClientPlayNetworking.registerGlobalReceiver(BoostPayload.TYPE,
            (payload, context) -> ClientBoost.STATE.receive(payload.bytes()));
        ClientPlayConnectionEvents.JOIN.register((listener, sender, client) -> ClientBoost.forget());
        ClientPlayConnectionEvents.DISCONNECT.register((listener, client) -> client.execute(ClientBoost::forget));
        ClientTickEvents.END_CLIENT_TICK.register(client -> ClientBoost.endTick(client,
            () -> ClientPlayNetworking.canSend(BoostPayload.TYPE), ClientPlayNetworking::send));
    }
}
