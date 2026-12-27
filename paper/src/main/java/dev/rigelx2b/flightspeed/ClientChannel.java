package dev.rigelx2b.flightspeed;

import dev.rigelx2b.stutterfix.Protocol;
import java.util.HashSet;
import java.util.Set;
import java.util.UUID;
import org.bukkit.entity.Player;
import org.bukkit.plugin.Plugin;
import org.bukkit.plugin.messaging.PluginMessageListener;

/** Talks to clients with Elytra Stutter Fix, see PROTOCOL.md. */
final class ClientChannel implements PluginMessageListener {

    private static final String CHANNEL = Protocol.NAMESPACE + ":" + Protocol.PATH;

    private final Plugin plugin;
    private final Set<UUID> modded = new HashSet<>();

    ClientChannel(Plugin plugin) {
        this.plugin = plugin;
        var messenger = plugin.getServer().getMessenger();
        messenger.registerIncomingPluginChannel(plugin, CHANNEL, this);
        messenger.registerOutgoingPluginChannel(plugin, CHANNEL);
    }

    @Override
    public void onPluginMessageReceived(String channel, Player player, byte[] message) {
        if (Protocol.sharesVersion(message) && modded.add(player.getUniqueId())) {
            plugin.getSLF4JLogger().info("{} has Elytra Stutter Fix", player.getName());
        }
    }

    boolean has(Player player) {
        return modded.contains(player.getUniqueId());
    }

    void forget(Player player) {
        modded.remove(player.getUniqueId());
    }

    /** Returns false if the message cannot reach the client. */
    boolean send(Player player, Protocol.Message message) {
        if (!player.getListeningPluginChannels().contains(CHANNEL)) {
            return false;
        }
        player.sendPluginMessage(plugin, CHANNEL, Protocol.write(message));
        return true;
    }
}
