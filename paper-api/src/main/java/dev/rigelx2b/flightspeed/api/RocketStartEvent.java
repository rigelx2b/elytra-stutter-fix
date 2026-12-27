package dev.rigelx2b.flightspeed.api;

import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import org.bukkit.entity.Firework;
import org.bukkit.entity.Player;
import org.bukkit.event.Cancellable;
import org.bukkit.event.HandlerList;
import org.bukkit.event.player.PlayerEvent;
import org.bukkit.plugin.Plugin;
import org.jetbrains.annotations.ApiStatus;

/**
 * A gliding player fires a rocket that will push them. The rocket has not spawned yet.
 *
 * <p>Cancelling leaves this rocket to vanilla: normal speed and burn time, whatever the modifiers
 * say. To stop the rocket itself, cancel Paper's {@code PlayerElytraBoostEvent}.
 */
public final class RocketStartEvent extends PlayerEvent implements Cancellable {

    private static final HandlerList HANDLERS = new HandlerList();

    private final Firework rocket;
    private final Map<Plugin, List<SpeedModifier>> modifiers = new LinkedHashMap<>();
    private boolean cancelled;

    @ApiStatus.Internal
    public RocketStartEvent(Player player, Firework rocket) {
        super(player);
        this.rocket = rocket;
    }

    /** The rocket. Its flight duration is {@code getRocket().getFireworkMeta().getPower()}. */
    public Firework getRocket() {
        return rocket;
    }

    /**
     * Adds a modifier for this rocket only. It stands in for the player's own modifier with the
     * same key, if there is one, until the rocket ends or the next one starts.
     *
     * @throws IllegalArgumentException if the key's namespace is not {@code owner}'s, or for
     *                                  {@link SpeedProperty#GLIDE_SPEED}, which rockets do not use
     */
    public void addModifier(Plugin owner, SpeedModifier modifier) {
        if (!modifier.key().getNamespace().equals(owner.namespace())) {
            throw new IllegalArgumentException(modifier.key() + " does not belong to " + owner.getName());
        }
        if (modifier.property() == SpeedProperty.GLIDE_SPEED) {
            throw new IllegalArgumentException("a rocket has no GLIDE_SPEED; use FlightSpeed.setModifier");
        }
        modifiers.computeIfAbsent(Objects.requireNonNull(owner, "owner"), key -> new ArrayList<>()).add(modifier);
    }

    /** What {@link #addModifier} collected. */
    @ApiStatus.Internal
    public Map<Plugin, List<SpeedModifier>> addedModifiers() {
        return Collections.unmodifiableMap(modifiers);
    }

    @Override
    public boolean isCancelled() {
        return cancelled;
    }

    @Override
    public void setCancelled(boolean cancel) {
        cancelled = cancel;
    }

    @Override
    public HandlerList getHandlers() {
        return HANDLERS;
    }

    public static HandlerList getHandlerList() {
        return HANDLERS;
    }
}
