package dev.rigelx2b.flightspeed;

import java.lang.invoke.MethodHandle;
import java.lang.invoke.MethodHandles;
import java.lang.reflect.Field;
import org.bukkit.Bukkit;
import org.bukkit.entity.Player;
import org.bukkit.util.Vector;

/**
 * Sets a flyer's velocity and decides whether their client hears of it.
 *
 * <p>{@link Player#setVelocity} only marks the player for the game's entity sync. The sync comes
 * after the server's rocket has pushed the player again, and it skips a player alone in a chunk
 * that is not ticking, which is common when flying fast into new terrain. So this class clears the
 * mark and sends the packet itself. It uses the server's own classes by reflection.
 */
final class MotionPackets {

    private final MethodHandle getHandle;
    private final Field syncVelocity;
    private final Field connection;
    private final MethodHandle newVec3;
    private final MethodHandle newMotion;
    private final MethodHandle send;

    /** @throws ReflectiveOperationException if this server's classes are not the ones we know */
    MotionPackets() throws ReflectiveOperationException {
        ClassLoader loader = Bukkit.getServer().getClass().getClassLoader();
        MethodHandles.Lookup lookup = MethodHandles.publicLookup();
        Class<?> entity = Class.forName("net.minecraft.world.entity.Entity", false, loader);
        Class<?> vec3 = Class.forName("net.minecraft.world.phys.Vec3", false, loader);
        Class<?> packet = Class.forName("net.minecraft.network.protocol.Packet", false, loader);
        Class<?> motion = Class.forName("net.minecraft.network.protocol.game.ClientboundSetEntityMotionPacket", false, loader);
        Class<?> listener = Class.forName("net.minecraft.server.network.ServerCommonPacketListenerImpl", false, loader);
        getHandle = lookup.unreflect(Class.forName("org.bukkit.craftbukkit.entity.CraftEntity", false, loader).getMethod("getHandle"));
        syncVelocity = entity.getField("syncVelocity");
        connection = Class.forName("net.minecraft.server.level.ServerPlayer", false, loader).getField("connection");
        newVec3 = lookup.unreflectConstructor(vec3.getConstructor(double.class, double.class, double.class));
        newMotion = lookup.unreflectConstructor(motion.getConstructor(int.class, vec3));
        send = lookup.unreflect(listener.getMethod("send", packet));
    }

    /** Sets the velocity here and on the player's client. */
    void send(Player player, Vector velocity) {
        setQuietly(player, velocity);
        try {
            Object packet = newMotion.invoke(player.getEntityId(),
                newVec3.invoke(velocity.getX(), velocity.getY(), velocity.getZ()));
            send.invoke(connection.get(getHandle.invoke(player)), packet);
        } catch (Throwable t) {
            throw new IllegalStateException("Could not send a velocity packet", t);
        }
    }

    /** Sets the velocity here only, for a client that works it out itself. */
    void setQuietly(Player player, Vector velocity) {
        player.setVelocity(velocity);
        try {
            syncVelocity.setBoolean(getHandle.invoke(player), false);
        } catch (Throwable t) {
            throw new IllegalStateException("Could not keep a velocity from the game's sync", t);
        }
    }
}
