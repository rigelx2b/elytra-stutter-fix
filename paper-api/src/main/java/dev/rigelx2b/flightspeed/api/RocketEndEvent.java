package dev.rigelx2b.flightspeed.api;

import org.bukkit.entity.Firework;
import org.bukkit.entity.Player;
import org.bukkit.event.HandlerList;
import org.bukkit.event.player.PlayerEvent;
import org.jetbrains.annotations.ApiStatus;

/** A rocket stopped pushing a player. Every {@link RocketStartEvent} is followed by exactly one of these. */
public final class RocketEndEvent extends PlayerEvent {

    /** Why it ended. More may be added. */
    public enum Reason {
        /** The rocket burned out or is gone. */
        BURNED_OUT,
        /** The player fired another one, whose {@link RocketStartEvent} comes next. */
        REPLACED,
        /** The player landed, entered water, died or left, or this plugin was disabled. */
        FLIGHT_ENDED
    }

    private static final HandlerList HANDLERS = new HandlerList();

    private final Firework rocket;
    private final Reason reason;
    private boolean fading;

    @ApiStatus.Internal
    public RocketEndEvent(Player player, Firework rocket, Reason reason, boolean fading) {
        super(player);
        this.rocket = rocket;
        this.reason = reason;
        this.fading = fading;
    }

    public Firework getRocket() {
        return rocket;
    }

    public Reason getReason() {
        return reason;
    }

    /** Whether the player keeps part of the extra speed for a while, see {@link SpeedProperty#FADE_TICKS}. */
    public boolean isFading() {
        return fading;
    }

    /** Leaves the slow-down to vanilla. A fade cannot be started here; set {@link SpeedProperty#FADE_TICKS} for that. */
    public void cancelFade() {
        fading = false;
    }

    @Override
    public HandlerList getHandlers() {
        return HANDLERS;
    }

    public static HandlerList getHandlerList() {
        return HANDLERS;
    }
}
