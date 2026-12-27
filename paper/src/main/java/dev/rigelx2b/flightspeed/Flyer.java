package dev.rigelx2b.flightspeed;

import dev.rigelx2b.stutterfix.Fade;
import java.util.ArrayList;
import java.util.List;
import org.bukkit.entity.Firework;
import org.bukkit.util.Vector;
import org.jspecify.annotations.Nullable;

/** What {@link Flights} remembers about one player. */
final class Flyer {

    /** The rocket that pushes the player now. An older one that still burns is only in {@link #rockets}. */
    static final class Rocket {
        final Firework entity;
        /** The last tick it can burn, by its own fuse. */
        final int lastTick;
        /** A plugin cancelled the start event. */
        final boolean vanilla;
        double multiplier = 1.0;
        int fadeTicks;
        /** The client was sent the boost and flies it without velocity packets. */
        boolean byClient;
        int toldTick;
        int slowTicks;

        Rocket(Firework entity, int lastTick, boolean vanilla) {
            this.entity = entity;
            this.lastTick = lastTick;
            this.vanilla = vanilla;
        }

        /**
         * Whether it is there and may still burn. {@code Entity.isValid} will not do: it is also
         * false for a moment while a fast flyer's rocket is in a chunk that is not loaded yet.
         */
        boolean burns(int tick) {
            return tick <= lastTick && !entity.isDead() && entity.isInWorld();
        }
    }

    final Modifiers modifiers = new Modifiers();

    /** Every rocket fired in flight that may still burn. They are hidden and shown together. */
    final List<Rocket> rockets = new ArrayList<>();
    boolean hidden;
    @Nullable Rocket rocket;

    @Nullable Fade fade;
    boolean fadeByClient;

    /** The last two moves, in blocks per move packet, and how many came since the last tick. */
    @Nullable Vector lastMove;
    @Nullable Vector moveBefore;
    int lastMoveTick;
    int packets;

    /** The highest multiplier of this flight, which bounds how far one move can go. */
    double topMultiplier = 1.0;
    /** The last tick this plugin set the player's speed, or -1. */
    int lastBoostTick = -1;

    void forgetMotion() {
        lastMove = null;
        moveBefore = null;
        packets = 0;
        fade = null;
        lastBoostTick = -1;
    }

    /** Whether the heading changed by more than about 6 degrees between the last two moves. */
    boolean turning() {
        return lastMove == null || moveBefore == null
            || lastMove.clone().normalize().dot(moveBefore.clone().normalize()) < 0.995;
    }
}
