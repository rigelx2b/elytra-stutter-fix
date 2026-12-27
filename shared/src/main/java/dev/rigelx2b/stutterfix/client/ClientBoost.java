package dev.rigelx2b.stutterfix.client;

import dev.rigelx2b.stutterfix.BoostState;
import dev.rigelx2b.stutterfix.Protocol;
import java.util.function.BooleanSupplier;
import java.util.function.Consumer;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.world.entity.projectile.FireworkRocketEntity;

/** What every loader's entry point calls. Client thread only. */
public final class ClientBoost {

    /** The local player's boost. */
    public static final BoostState STATE = new BoostState();

    private static boolean helloSent;
    private static LocalPlayer lastPlayer;

    private ClientBoost() {}

    /** Joined or left a server. */
    public static void forget() {
        helloSent = false;
        STATE.reset();
    }

    /**
     * Runs after each client tick.
     *
     * @param serverListens whether the server has announced our channel; that may come after joining
     * @param send          sends a payload to the server
     */
    public static void endTick(Minecraft client, BooleanSupplier serverListens, Consumer<BoostPayload> send) {
        LocalPlayer player = client.player;
        if (player != lastPlayer) { // respawn or another world
            lastPlayer = player;
            STATE.reset();
        }
        if (player == null || client.level == null) {
            return;
        }
        if (!helloSent && serverListens.getAsBoolean()) {
            helloSent = true;
            send.accept(new BoostPayload(Protocol.hello()));
        }
        int rocket = STATE.rocketId();
        STATE.endTick(player.isAlive() && player.isFallFlying() && !player.isInWater(),
            rocket != -1 && client.level.getEntity(rocket) instanceof FireworkRocketEntity);
    }
}
