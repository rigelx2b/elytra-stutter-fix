package dev.rigelx2b.flightspeed;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.destroystokyo.paper.event.player.PlayerElytraBoostEvent;
import dev.rigelx2b.stutterfix.Protocol;
import io.papermc.paper.event.player.PlayerFailMoveEvent;
import org.bukkit.Location;
import org.bukkit.World;
import org.bukkit.configuration.InvalidConfigurationException;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.event.player.PlayerMoveEvent;
import org.bukkit.event.player.PlayerTeleportEvent;
import org.bukkit.inventory.EquipmentSlot;
import org.junit.jupiter.api.Test;

class FlightsTest {

    private final FakeServer server = new FakeServer();
    private final ClientChannel channel = new ClientChannel(server.plugin);
    private final Flights flights = new Flights(server.plugin, channel, server, settings(1, 0));

    private static Settings settings(double rocketSpeed, double fadeSeconds) {
        YamlConfiguration config = new YamlConfiguration();
        try {
            config.loadFromString("default: {rocket-speed: " + rocketSpeed + ", fade-seconds: " + fadeSeconds + "}");
        } catch (InvalidConfigurationException e) {
            throw new AssertionError(e);
        }
        return Settings.read(config, warning -> { });
    }

    private void joinWithMod() {
        channel.onPluginMessageReceived("", server.player(), Protocol.hello());
    }

    private FakeServer.Rocket fire(int id, int fuse) {
        FakeServer.Rocket rocket = server.rocket(id, fuse);
        flights.onRocket(new PlayerElytraBoostEvent(server.player(), null, rocket.entity, EquipmentSlot.HAND));
        return rocket;
    }

    /** Ticks in which the player moves this far. */
    private void fly(int ticks, double blocks) {
        for (int i = 0; i < ticks; i++) {
            server.tick++;
            Location from = server.location.clone();
            server.location.add(0, 0, blocks);
            flights.onMove(new PlayerMoveEvent(server.player(), from, server.location.clone()));
            flights.run();
        }
    }

    private boolean mayMove(double blocks) {
        PlayerFailMoveEvent event = new PlayerFailMoveEvent(server.player(), PlayerFailMoveEvent.FailReason.MOVED_TOO_QUICKLY,
            false, true, server.location.clone(), server.location.clone().add(0, 0, blocks));
        flights.onFailMove(event);
        return event.isAllowed();
    }

    private void teleport(World world) {
        Location from = server.location.clone();
        server.location = new Location(world, 1000, 300, 0);
        flights.onTeleport(new PlayerTeleportEvent(server.player(), from, server.location.clone()));
    }

    private Protocol.Message lastMessage() {
        return server.messages.getLast();
    }

    @Test
    void theMoveCheckForgetsAFasterRocket() {
        flights.settings(settings(10, 0));
        FakeServer.Rocket fast = fire(1, 20);
        fly(20, 16.8);
        assertTrue(mayMove(20), "10 times");

        fast.dead = true;
        flights.settings(settings(2, 0));
        fire(2, 100);
        fly(10, 3.4);
        assertTrue(mayMove(20), "late packets of the first rocket");
        fly(15, 3.4);
        assertFalse(mayMove(20), "2 times, without landing in between");
        assertTrue(mayMove(9), "what 2 times needs after a lag spike");
        flights.settings(settings(1, 0));
        fly(30, 1.7);
        assertFalse(mayMove(9), "no boost any more");
    }

    @Test
    void theMoveCheckFollowsTheFade() {
        flights.settings(settings(10, 4));
        FakeServer.Rocket rocket = fire(1, 20);
        fly(20, 16.8);
        rocket.dead = true;
        fly(1, 16.8);
        double speed = 16.8;
        for (int i = 0; i < 78; i++) {
            fly(1, speed);
            speed = server.velocities.getLast().length();
            assertTrue(mayMove(speed), "tick " + i + " at " + speed);
        }
        assertFalse(mayMove(25), "the speed is down to " + speed);
    }

    @Test
    void aTeleportInTheFadeStopsTheClientToo() {
        joinWithMod();
        flights.settings(settings(5, 4));
        FakeServer.Rocket rocket = fire(1, 20);
        assertInstanceOf(Protocol.Boost.class, lastMessage());
        fly(20, 8.4);
        rocket.dead = true;
        fly(5, 8.4);
        assertInstanceOf(Protocol.Boost.class, lastMessage(), "the client fades by itself");
        teleport(server.overworld);
        assertInstanceOf(Protocol.Stop.class, lastMessage());
        int sent = server.messages.size();
        teleport(server.overworld);
        assertEquals(sent, server.messages.size(), "nothing left to stop");
    }

    @Test
    void aRocketThatEndsRightAfterATeleportDoesNotFadeOnOneSideOnly() {
        joinWithMod();
        flights.settings(settings(5, 4));
        FakeServer.Rocket rocket = fire(1, 20);
        fly(10, 8.4);
        teleport(server.overworld);
        assertInstanceOf(Protocol.Boost.class, lastMessage(), "the rocket still burns");
        rocket.dead = true;
        server.tick++;
        flights.run();
        assertInstanceOf(Protocol.Stop.class, lastMessage());
    }

    @Test
    void aRocketLeftInAnotherWorldPushesNobody() {
        flights.settings(settings(5, 4));
        fire(1, 40);
        fly(10, 8.4);
        teleport(server.nether);
        int set = server.velocities.size();
        fly(5, 1.0);
        assertEquals(set, server.velocities.size());
    }
}
