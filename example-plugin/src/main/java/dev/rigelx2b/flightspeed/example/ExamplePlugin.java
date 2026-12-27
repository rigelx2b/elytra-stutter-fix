package dev.rigelx2b.flightspeed.example;

import dev.rigelx2b.flightspeed.api.FlightSpeed;
import dev.rigelx2b.flightspeed.api.RocketEndEvent;
import dev.rigelx2b.flightspeed.api.RocketStartEvent;
import dev.rigelx2b.flightspeed.api.SpeedModifier;
import dev.rigelx2b.flightspeed.api.SpeedProperty;
import java.time.Instant;
import org.bukkit.NamespacedKey;
import org.bukkit.command.Command;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.plugin.java.JavaPlugin;

/**
 * /tailwind doubles your rocket and glide speed for 30 seconds. Rockets of flight duration 3 are
 * another 1.5 times faster and slow down gently.
 */
public final class ExamplePlugin extends JavaPlugin implements Listener {

    private final NamespacedKey tailwindRocket = new NamespacedKey(this, "tailwind_rocket");
    private final NamespacedKey tailwindGlide = new NamespacedKey(this, "tailwind_glide");
    private final NamespacedKey longRocket = new NamespacedKey(this, "long_rocket");
    private final NamespacedKey longRocketFade = new NamespacedKey(this, "long_rocket_fade");

    private FlightSpeed speeds;

    @Override
    public void onEnable() {
        // plugin.yml has "depend: [ElytraFlightSpeed]", so the service is there.
        speeds = getServer().getServicesManager().load(FlightSpeed.class);
        getServer().getPluginManager().registerEvents(this, this);
    }

    @Override
    public boolean onCommand(CommandSender sender, Command command, String label, String[] args) {
        if (!(sender instanceof Player player)) {
            sender.sendPlainMessage("Only for players.");
            return true;
        }
        Instant end = Instant.now().plusSeconds(30);
        speeds.setModifier(this, player, SpeedModifier.multiply(tailwindRocket, SpeedProperty.ROCKET_SPEED, 2.0).until(end));
        speeds.setModifier(this, player, SpeedModifier.multiply(tailwindGlide, SpeedProperty.GLIDE_SPEED, 2.0).until(end));
        player.sendPlainMessage("Tailwind for 30 seconds!");
        return true;
    }

    @EventHandler
    public void onRocketStart(RocketStartEvent event) {
        if (event.getRocket().getFireworkMeta().getPower() == 3) {
            event.addModifier(this, SpeedModifier.multiply(longRocket, SpeedProperty.ROCKET_SPEED, 1.5));
            event.addModifier(this, SpeedModifier.set(longRocketFade, SpeedProperty.FADE_TICKS, 80));
        }
    }

    @EventHandler
    public void onRocketEnd(RocketEndEvent event) {
        if (event.getReason() == RocketEndEvent.Reason.BURNED_OUT) {
            event.getPlayer().sendActionBar(net.kyori.adventure.text.Component.text("Rocket out"));
        }
    }
}
