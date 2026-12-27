package dev.rigelx2b.stutterfix.fabric;

import dev.rigelx2b.stutterfix.BoostState;
import dev.rigelx2b.stutterfix.Protocol;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayConnectionEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.world.entity.projectile.FireworkRocketEntity;

public final class ElytraStutterFixFabric implements ClientModInitializer {

    /** The local player's boost; client thread only. */
    public static final BoostState STATE = new BoostState();

    private boolean helloSent;
    private LocalPlayer lastPlayer;

    @Override
    public void onInitializeClient() {
        PayloadTypeRegistry.clientboundPlay().register(BoostPayload.TYPE, BoostPayload.CODEC);
        PayloadTypeRegistry.serverboundPlay().register(BoostPayload.TYPE, BoostPayload.CODEC);
        ClientPlayNetworking.registerGlobalReceiver(BoostPayload.TYPE,
            (payload, context) -> STATE.receive(payload.bytes()));
        ClientPlayConnectionEvents.JOIN.register((listener, sender, client) -> forget());
        ClientPlayConnectionEvents.DISCONNECT.register((listener, client) -> client.execute(this::forget));
        ClientTickEvents.END_CLIENT_TICK.register(this::endTick);
    }

    private void forget() {
        helloSent = false;
        STATE.reset();
    }

    private void endTick(Minecraft client) {
        LocalPlayer player = client.player;
        if (player != lastPlayer) { // respawn or another world
            lastPlayer = player;
            STATE.reset();
        }
        if (player == null || client.level == null) {
            return;
        }
        // The server may announce the channel only after the join event.
        if (!helloSent && ClientPlayNetworking.canSend(BoostPayload.TYPE)) {
            helloSent = true;
            ClientPlayNetworking.send(new BoostPayload(Protocol.hello()));
        }
        int rocket = STATE.rocketId();
        STATE.endTick(player.isAlive() && player.isFallFlying() && !player.isInWater(),
            rocket != -1 && client.level.getEntity(rocket) instanceof FireworkRocketEntity);
    }
}
