package dev.rigelx2b.flightspeed;

import com.mojang.brigadier.Command;
import com.mojang.brigadier.context.CommandContext;
import com.mojang.brigadier.exceptions.CommandSyntaxException;
import com.mojang.brigadier.tree.LiteralCommandNode;
import dev.rigelx2b.flightspeed.api.FlightSpeed;
import dev.rigelx2b.flightspeed.api.SpeedProperty;
import io.papermc.paper.command.brigadier.CommandSourceStack;
import io.papermc.paper.command.brigadier.Commands;
import io.papermc.paper.command.brigadier.argument.ArgumentTypes;
import io.papermc.paper.command.brigadier.argument.resolvers.selector.PlayerSelectorArgumentResolver;
import io.papermc.paper.plugin.lifecycle.event.types.LifecycleEvents;
import java.util.List;
import java.util.Locale;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;
import org.bukkit.permissions.Permission;
import org.bukkit.permissions.PermissionDefault;
import org.bukkit.plugin.ServicePriority;
import org.bukkit.plugin.java.JavaPlugin;
import org.jspecify.annotations.Nullable;

public final class FlightSpeedPlugin extends JavaPlugin {

    private static final String ADMIN = "elytraflightspeed.admin";

    private Flights flights;
    private FlightSpeedService service;

    @Override
    public void onEnable() {
        saveDefaultConfig();
        ClientChannel channel = new ClientChannel(this);
        flights = new Flights(this, channel, motionPackets(), readSettings());
        service = new FlightSpeedService(flights, channel);
        getServer().getPluginManager().registerEvents(flights, this);
        getServer().getScheduler().runTaskTimer(this, flights, 1L, 1L);
        getServer().getServicesManager().register(FlightSpeed.class, service, this, ServicePriority.Normal);
        getLifecycleManager().registerEventHandler(LifecycleEvents.COMMANDS, event ->
            event.registrar().register(command(), "Show or reload elytra speeds", List.of("efs")));
    }

    private @Nullable MotionPackets motionPackets() {
        try {
            return new MotionPackets();
        } catch (ReflectiveOperationException e) {
            getSLF4JLogger().error("This version of Paper is not supported yet: rockets stay at vanilla speed. "
                + "Burn time and glide speed still work", e);
            return null;
        }
    }

    private Settings readSettings() {
        Settings settings = Settings.read(getConfig(), warning -> getSLF4JLogger().warn("config.yml: {}", warning));
        // Without this, operators would be in every group.
        for (Settings.Group group : settings.groups()) {
            if (getServer().getPluginManager().getPermission(group.permission()) == null) {
                getServer().getPluginManager().addPermission(new Permission(group.permission(), PermissionDefault.FALSE));
            }
        }
        return settings;
    }

    private LiteralCommandNode<CommandSourceStack> command() {
        return Commands.literal("elytraflightspeed")
            .requires(source -> source.getSender().hasPermission(ADMIN))
            .then(Commands.literal("reload").executes(context -> {
                reloadConfig();
                flights.settings(readSettings());
                context.getSource().getSender().sendPlainMessage("Reloaded the elytra speeds.");
                return Command.SINGLE_SUCCESS;
            }))
            .then(Commands.literal("info").then(Commands.argument("player", ArgumentTypes.player()).executes(this::info)))
            .build();
    }

    private int info(CommandContext<CommandSourceStack> context) throws CommandSyntaxException {
        CommandSender sender = context.getSource().getSender();
        Player player = context.getArgument("player", PlayerSelectorArgumentResolver.class)
            .resolve(context.getSource()).getFirst();
        sender.sendPlainMessage(player.getName() + (service.hasClientMod(player) ? " has" : " does not have")
            + " Elytra Stutter Fix");
        for (SpeedProperty property : SpeedProperty.values()) {
            sender.sendPlainMessage("  " + property.name().toLowerCase(Locale.ROOT) + ": " + service.value(player, property));
        }
        service.modifiers(player).forEach(modifier -> sender.sendPlainMessage("  " + modifier));
        return Command.SINGLE_SUCCESS;
    }
}
