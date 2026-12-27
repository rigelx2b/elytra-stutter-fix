package dev.rigelx2b.flightspeed.api;

import java.util.List;
import org.bukkit.NamespacedKey;
import org.bukkit.entity.Player;
import org.bukkit.plugin.Plugin;
import org.jetbrains.annotations.ApiStatus;

/**
 * The service. Get it once your plugin is enabled:
 *
 * <pre>{@code FlightSpeed speeds = getServer().getServicesManager().load(FlightSpeed.class);}</pre>
 *
 * <p>Main thread only. Other plugins must not implement this.
 */
@ApiStatus.NonExtendable
public interface FlightSpeed {

    /**
     * Adds a modifier to an online player, or replaces the one with the same key. It works at once,
     * also in flight. It goes away when it expires, when the player leaves, or when {@code owner}
     * is disabled.
     *
     * @throws IllegalArgumentException if the key's namespace is not {@code owner}'s, {@code owner}
     *                                  is disabled, or the player is offline
     */
    void setModifier(Plugin owner, Player player, SpeedModifier modifier);

    /** Removes a modifier, also one that {@link RocketStartEvent#addModifier} added. Returns whether there was one. */
    boolean removeModifier(Player player, NamespacedKey key);

    /** The player's modifiers of every plugin, in the order they are applied. */
    List<SpeedModifier> modifiers(Player player);

    /** The value the player has now: configuration, permission groups and modifiers together. */
    double value(Player player, SpeedProperty property);

    /**
     * Whether the player's client has the mod Elytra Stutter Fix. The client says so shortly after
     * joining, so this is still false in {@code PlayerJoinEvent}.
     */
    boolean hasClientMod(Player player);

    /**
     * How fast a gliding player really moves, in blocks per second, from their last move packet. 0
     * if they do not glide or no packet came in the last second.
     */
    @ApiStatus.Experimental
    double measuredSpeed(Player player);
}
