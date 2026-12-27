package dev.rigelx2b.flightspeed;

import dev.rigelx2b.stutterfix.Protocol;
import io.papermc.paper.registry.RegistryAccess;
import io.papermc.paper.registry.RegistryKey;
import java.lang.reflect.Field;
import java.lang.reflect.Proxy;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.function.Function;
import java.util.logging.Logger;
import org.bukkit.Bukkit;
import org.bukkit.Keyed;
import org.bukkit.Location;
import org.bukkit.Registry;
import org.bukkit.Server;
import org.bukkit.World;
import org.bukkit.attribute.Attribute;
import org.bukkit.entity.Firework;
import org.bukkit.entity.Player;
import org.bukkit.plugin.Plugin;
import org.bukkit.plugin.PluginManager;
import org.bukkit.plugin.messaging.Messenger;
import org.bukkit.util.Vector;
import org.slf4j.LoggerFactory;

/** Just enough of a server to run {@link Flights}: one world tick counter, one player and their rockets. */
final class FakeServer implements Motion {

    static final class Rocket {
        final int id;
        int fuse;
        boolean dead;
        World world;
        Firework entity;

        Rocket(int id, int fuse) {
            this.id = id;
            this.fuse = fuse;
        }
    }

    int tick = 100;
    boolean gliding = true;
    final World overworld = fake(World.class, Map.of("getName", args -> "overworld"));
    final World nether = fake(World.class, Map.of("getName", args -> "nether"));
    Location location = new Location(overworld, 0, 300, 0);
    /** Messages to the client, and the velocities set for or without it. */
    final List<Protocol.Message> messages = new ArrayList<>();
    final List<Vector> velocities = new ArrayList<>();

    final Server server = fake(Server.class, Map.of(
        "getCurrentTick", args -> tick,
        "getOnlinePlayers", args -> List.of(player()),
        "isPrimaryThread", args -> true,
        "getLogger", args -> Logger.getAnonymousLogger(),
        "getMessenger", args -> fake(Messenger.class, Map.of()),
        "getPluginManager", args -> fake(PluginManager.class, Map.of())));
    final Plugin plugin = fake(Plugin.class, Map.of(
        "getName", args -> "ElytraFlightSpeed",
        "namespace", args -> "elytraflightspeed",
        "getServer", args -> server,
        "getSLF4JLogger", args -> LoggerFactory.getLogger("test")));
    private final UUID id = UUID.randomUUID();
    private final Player player = fake(Player.class, Map.ofEntries(
        Map.entry("getUniqueId", args -> id),
        Map.entry("getName", args -> "Flyer"),
        Map.entry("isGliding", args -> gliding),
        Map.entry("getWorld", args -> location.getWorld()),
        Map.entry("getLocation", args -> location.clone()),
        Map.entry("getVelocity", args -> new Vector()),
        Map.entry("getListeningPluginChannels", args -> Set.of(Protocol.NAMESPACE + ":" + Protocol.PATH)),
        Map.entry("sendPluginMessage", args -> messages.add(Protocol.read((byte[]) args[2])))));

    FakeServer() {
        try {
            // Bukkit.setServer takes a server only once.
            Field field = Bukkit.class.getDeclaredField("server");
            field.setAccessible(true);
            field.set(null, server);
        } catch (ReflectiveOperationException e) {
            throw new AssertionError(e);
        }
    }

    Player player() {
        return player;
    }

    Rocket rocket(int id, int fuse) {
        Rocket rocket = new Rocket(id, fuse);
        rocket.world = location.getWorld();
        rocket.entity = fake(Firework.class, Map.of(
            "getEntityId", args -> id,
            "getTicksToDetonate", args -> rocket.fuse,
            "setTicksToDetonate", args -> rocket.fuse = (int) args[0],
            "isDead", args -> rocket.dead,
            "isInWorld", args -> !rocket.dead,
            "getWorld", args -> rocket.world,
            "getAttachedTo", args -> player));
        return rocket;
    }

    @Override
    public void send(Player player, Vector velocity) {
        velocities.add(velocity.clone());
    }

    @Override
    public void setQuietly(Player player, Vector velocity) {
        velocities.add(velocity.clone());
    }

    /** An interface whose other methods return null, zero or false. */
    @SuppressWarnings("unchecked")
    static <T> T fake(Class<T> type, Map<String, Function<Object[], Object>> methods) {
        return (T) Proxy.newProxyInstance(FakeServer.class.getClassLoader(), new Class<?>[] {type}, (self, method, args) -> {
            Function<Object[], Object> answer = methods.get(method.getName());
            if (answer != null) {
                return answer.apply(args);
            }
            Class<?> result = method.getReturnType();
            return switch (method.getName()) {
                case "equals" -> self == args[0];
                case "hashCode" -> System.identityHashCode(self);
                case "toString" -> type.getSimpleName();
                default -> result == boolean.class ? (Object) false : result == int.class ? (Object) 0
                    : result == double.class ? (Object) 0.0 : null;
            };
        });
    }

    /** Lets {@link Attribute} load; found through META-INF/services. */
    public static final class Registries implements RegistryAccess {

        @Override
        @Deprecated
        public <T extends Keyed> Registry<T> getRegistry(Class<T> type) {
            return registry();
        }

        @Override
        public <T extends Keyed> Registry<T> getRegistry(RegistryKey<T> key) {
            return registry();
        }

        @SuppressWarnings("unchecked")
        private static <T extends Keyed> Registry<T> registry() {
            Function<Object[], Object> any = args -> fake(Attribute.class, Map.of());
            return fake(Registry.class, Map.of("get", any, "getOrThrow", any));
        }
    }
}
