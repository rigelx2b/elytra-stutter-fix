package dev.rigelx2b.flightspeed;

import dev.rigelx2b.flightspeed.api.FlightSpeed;
import dev.rigelx2b.flightspeed.api.SpeedModifier;
import dev.rigelx2b.flightspeed.api.SpeedProperty;
import java.util.List;
import org.bukkit.Bukkit;
import org.bukkit.NamespacedKey;
import org.bukkit.entity.Player;
import org.bukkit.plugin.Plugin;

/** Checks what other plugins pass in; {@link Flights} does the work. */
final class FlightSpeedService implements FlightSpeed {

    private final Flights flights;
    private final ClientChannel channel;

    FlightSpeedService(Flights flights, ClientChannel channel) {
        this.flights = flights;
        this.channel = channel;
    }

    @Override
    public void setModifier(Plugin owner, Player player, SpeedModifier modifier) {
        checkThread();
        if (!modifier.key().getNamespace().equals(owner.namespace())) {
            throw new IllegalArgumentException(modifier.key() + " does not belong to " + owner.getName());
        }
        if (!owner.isEnabled()) {
            throw new IllegalArgumentException(owner.getName() + " is disabled");
        }
        if (!player.isOnline()) {
            throw new IllegalArgumentException(player.getName() + " is offline");
        }
        flights.flyer(player).modifiers.set(owner, modifier);
    }

    @Override
    public boolean removeModifier(Player player, NamespacedKey key) {
        checkThread();
        return flights.removeModifier(player, key);
    }

    @Override
    public List<SpeedModifier> modifiers(Player player) {
        checkThread();
        return flights.modifiers(player);
    }

    @Override
    public double value(Player player, SpeedProperty property) {
        checkThread();
        return flights.value(player, property);
    }

    @Override
    public boolean hasClientMod(Player player) {
        checkThread();
        return channel.has(player);
    }

    @Override
    public double measuredSpeed(Player player) {
        checkThread();
        return flights.measuredSpeed(player);
    }

    private static void checkThread() {
        if (!Bukkit.isPrimaryThread()) {
            throw new IllegalStateException("FlightSpeed is for the server's main thread");
        }
    }
}
