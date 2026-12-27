package dev.rigelx2b.flightspeed;

import org.bukkit.entity.Player;
import org.bukkit.util.Vector;

/** Sets a flyer's velocity. Both throw IllegalStateException when the server's classes do not play along. */
interface Motion {

    /** Sets the velocity here and on the player's client. */
    void send(Player player, Vector velocity);

    /** Sets the velocity here only, for a client that works it out itself. */
    void setQuietly(Player player, Vector velocity);
}
