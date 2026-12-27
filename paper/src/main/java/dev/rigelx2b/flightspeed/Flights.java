package dev.rigelx2b.flightspeed;

import com.destroystokyo.paper.event.player.PlayerElytraBoostEvent;
import dev.rigelx2b.flightspeed.api.RocketEndEvent;
import dev.rigelx2b.flightspeed.api.RocketEndEvent.Reason;
import dev.rigelx2b.flightspeed.api.RocketStartEvent;
import dev.rigelx2b.flightspeed.api.SpeedModifier;
import dev.rigelx2b.flightspeed.api.SpeedProperty;
import dev.rigelx2b.stutterfix.Fade;
import dev.rigelx2b.stutterfix.Flight;
import dev.rigelx2b.stutterfix.Protocol;
import io.papermc.paper.event.player.PlayerFailMoveEvent;
import java.time.Instant;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.NamespacedKey;
import org.bukkit.attribute.Attribute;
import org.bukkit.attribute.AttributeInstance;
import org.bukkit.attribute.AttributeModifier;
import org.bukkit.entity.Firework;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.player.PlayerChangedWorldEvent;
import org.bukkit.event.player.PlayerMoveEvent;
import org.bukkit.event.player.PlayerQuitEvent;
import org.bukkit.event.player.PlayerTeleportEvent;
import org.bukkit.event.server.PluginDisableEvent;
import org.bukkit.plugin.Plugin;
import org.bukkit.util.Vector;
import org.jspecify.annotations.Nullable;

/**
 * Flies everyone at their speed. Main thread only.
 *
 * <p>A client with Elytra Stutter Fix is told the multiplier once per rocket. Everyone else gets a
 * velocity packet every tick, and their own rockets are hidden from them, because the client's copy
 * of a rocket pulls the flyer back to vanilla speed on every tick without a packet. Glide speed
 * needs neither: every term of the glide formula is proportional to speed or to gravity, so scaling
 * gravity scales the whole flight, and gravity is an attribute the client knows.
 *
 * <p>A player whose values are all vanilla is not touched at all.
 */
final class Flights implements Runnable, Listener {

    /** The protocol's limit, and with it the longest burn. */
    private static final int MAX_BURN_TICKS = Protocol.MAX_BURN_TICKS;
    /** A rocket goes off one tick after its fuse; the rest is slack. */
    private static final int FUSE_GRACE_TICKS = 3;
    /** How long a client gets to come up to speed, on top of its ping. */
    private static final int CLIENT_START_TICKS = 10;
    /** How many slow ticks in a row mean the client does not fly the boost. A turn has one or two. */
    private static final int CLIENT_SLOW_TICKS = 5;
    /** A longer move than this is a teleport for someone at vanilla speed. */
    private static final double MIN_LONGEST_MOVE = 10.0;
    /** A straight dive reaches gravity / 0.02 blocks per tick. */
    private static final double VANILLA_DIVE_SPEED = 4.0;

    private final Plugin plugin;
    private final ClientChannel channel;
    private final NamespacedKey gravityKey;
    private final Map<UUID, Flyer> flyers = new HashMap<>();
    /** Null when this server's classes are unknown; rockets then stay at vanilla speed. */
    private @Nullable Motion motion;
    private Settings settings;
    private Instant now = Instant.now();
    private int nowTick = -1;

    Flights(Plugin plugin, ClientChannel channel, @Nullable Motion motion, Settings settings) {
        this.plugin = plugin;
        this.channel = channel;
        this.motion = motion;
        this.settings = settings;
        this.gravityKey = new NamespacedKey(plugin, "glide_speed");
    }

    void settings(Settings settings) {
        this.settings = settings;
    }

    Flyer flyer(Player player) {
        return flyers.computeIfAbsent(player.getUniqueId(), id -> new Flyer());
    }

    boolean removeModifier(Player player, NamespacedKey key) {
        Flyer flyer = flyers.get(player.getUniqueId());
        return flyer != null && flyer.modifiers.remove(key);
    }

    List<SpeedModifier> modifiers(Player player) {
        Flyer flyer = flyers.get(player.getUniqueId());
        return flyer == null ? List.of() : flyer.modifiers.list(now());
    }

    /** One moment per tick, so a modifier does not expire between two reads. */
    Instant now() {
        int tick = Bukkit.getCurrentTick();
        if (tick != nowTick) {
            nowTick = tick;
            now = Instant.now();
        }
        return now;
    }

    double value(Player player, SpeedProperty property) {
        double configured = settings.value(property, player::hasPermission);
        Flyer flyer = flyers.get(player.getUniqueId());
        return flyer == null ? configured : flyer.modifiers.value(property, configured, now());
    }

    double measuredSpeed(Player player) {
        Flyer flyer = flyers.get(player.getUniqueId());
        return flyer == null || flyer.lastMove == null || !player.isGliding()
            || Bukkit.getCurrentTick() - flyer.lastMoveTick > 20
            ? 0.0 : flyer.lastMove.length() * 20;
    }

    // ---- Every tick ----

    @Override
    public void run() {
        for (Player player : Bukkit.getOnlinePlayers()) {
            if (player.isGliding() || flyers.containsKey(player.getUniqueId())) {
                tick(player, flyer(player));
            }
        }
    }

    private void tick(Player player, Flyer flyer) {
        Vector sample = flyer.packets > 0 && flyer.lastMove != null ? flyer.lastMove.clone() : null;
        flyer.packets = 0;
        pruneRockets(player, flyer);
        boolean gliding = player.isGliding() && !player.isInWater() && !player.isDead();
        Flyer.Rocket rocket = flyer.rocket;
        if (rocket != null) {
            if (gliding && rocket.pushes(player, Bukkit.getCurrentTick())) {
                flyer.fade = null;
                burn(player, flyer, rocket, sample);
                glideSpeed(player, 1.0);
                return;
            }
            end(player, flyer, gliding ? Reason.BURNED_OUT : Reason.FLIGHT_ENDED);
        }
        if (!gliding) {
            hideRockets(player, flyer, false);
            flyer.fade = null;
        }
        fade(player, flyer, sample);
        glideSpeed(player, gliding ? value(player, SpeedProperty.GLIDE_SPEED) : 1.0);
    }

    private void burn(Player player, Flyer flyer, Flyer.Rocket rocket, @Nullable Vector sample) {
        double multiplier = multiplier(player, rocket);
        int fadeTicks = fadeTicks(player, rocket);
        if (multiplier != rocket.multiplier || fadeTicks != rocket.fadeTicks) {
            tellClient(player, rocket, multiplier, fadeTicks);
        }
        hideRockets(player, flyer, hides(player, rocket));
        checkClient(player, rocket, sample);
        if (multiplier <= 1.0) {
            return;
        }
        double target = Flight.VANILLA_ROCKET_SPEED * multiplier;
        // Never from the last velocity sent: that is faster than the player really moves, so a late
        // move packet would give a burst.
        Vector from = sample != null ? sample : flyer.lastMove != null ? flyer.lastMove.clone() : player.getVelocity();
        Vector look = player.getLocation().getDirection();
        cap(from, target);
        move(player, cap(new Vector(
            Flight.push(from.getX(), look.getX(), multiplier),
            Flight.push(from.getY(), look.getY(), multiplier),
            Flight.push(from.getZ(), look.getZ(), multiplier)), target), rocket.byClient);
        flyer.boostSpeed.add(Bukkit.getCurrentTick(), target);
    }

    private void fade(Player player, Flyer flyer, @Nullable Vector sample) {
        if (flyer.fade == null) {
            return;
        }
        double speed = sample == null ? Double.NaN : sample.length();
        if (motion == null || !flyer.fade.advance() || speed <= Flight.VANILLA_ROCKET_SPEED) {
            flyer.fade = null;
            return;
        }
        flyer.boostSpeed.add(Bukkit.getCurrentTick(), flyer.fade.ceiling());
        // A heading measured a little while ago would hold a turning flyer back.
        if (sample == null || speed > flyer.fade.ceiling() || flyer.turning()) {
            return;
        }
        move(player, sample.multiply(flyer.fade.hold(speed) / speed), flyer.fadeByClient);
    }

    private void glideSpeed(Player player, double multiplier) {
        AttributeInstance gravity = player.getAttribute(Attribute.GRAVITY);
        if (gravity == null) {
            return;
        }
        AttributeModifier current = gravity.getModifier(gravityKey);
        double amount = multiplier - 1.0;
        if ((current == null ? 0.0 : current.getAmount()) == amount) {
            return;
        }
        if (current != null) {
            gravity.removeModifier(gravityKey);
        }
        if (amount != 0.0) {
            gravity.addTransientModifier(new AttributeModifier(gravityKey, amount, AttributeModifier.Operation.MULTIPLY_SCALAR_1));
        }
    }

    private static Vector cap(Vector velocity, double max) {
        double length = velocity.length();
        return length > max ? velocity.multiply(max / length) : velocity;
    }

    private void move(Player player, Vector velocity, boolean byClient) {
        if (motion == null) {
            return;
        }
        try {
            if (byClient) {
                motion.setQuietly(player, velocity);
            } else {
                motion.send(player, velocity);
            }
        } catch (IllegalStateException e) {
            motion = null;
            plugin.getSLF4JLogger().error("Rockets are back to vanilla speed", e);
        }
    }

    // ---- Rockets ----

    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public void onRocket(PlayerElytraBoostEvent event) {
        Player player = event.getPlayer();
        Firework entity = event.getFirework();
        Flyer flyer = flyer(player);
        boolean byClient = flyer.fade != null && flyer.fadeByClient;
        if (flyer.rocket != null) {
            byClient = flyer.rocket.byClient;
            end(player, flyer, Reason.REPLACED);
        }
        RocketStartEvent start = new RocketStartEvent(player, entity);
        boolean vanilla = !start.callEvent();
        if (!vanilla) {
            start.addedModifiers().forEach((owner, modifiers) ->
                modifiers.forEach(modifier -> flyer.modifiers.setForRocket(owner, modifier)));
            double time = value(player, SpeedProperty.ROCKET_TIME);
            if (time != 1.0) {
                entity.setTicksToDetonate(Math.clamp(Math.round(entity.getTicksToDetonate() * time), 1, MAX_BURN_TICKS));
            }
        }
        Flyer.Rocket rocket = new Flyer.Rocket(entity,
            Bukkit.getCurrentTick() + entity.getTicksToDetonate() + FUSE_GRACE_TICKS, vanilla);
        rocket.byClient = byClient;
        flyer.rocket = rocket;
        flyer.rockets.add(rocket);
        // Before the rocket spawns, so the client knows the boost first and never sees a hidden one.
        tellClient(player, rocket, multiplier(player, rocket), fadeTicks(player, rocket));
        hideRockets(player, flyer, hides(player, rocket));
    }

    private double multiplier(Player player, Flyer.Rocket rocket) {
        return rocket.vanilla || motion == null ? 1.0 : value(player, SpeedProperty.ROCKET_SPEED);
    }

    private int fadeTicks(Player player, Flyer.Rocket rocket) {
        return rocket.vanilla ? 0 : (int) Math.round(value(player, SpeedProperty.FADE_TICKS));
    }

    /** Sends a client with the mod the boost, or ends the one it has when there is none any more. */
    private void tellClient(Player player, Flyer.Rocket rocket, double multiplier, int fadeTicks) {
        boolean had = rocket.byClient;
        rocket.byClient = multiplier > 1.0 && channel.has(player)
            && channel.send(player, new Protocol.Boost(rocket.entity.getEntityId(), (float) multiplier,
                Math.clamp(rocket.entity.getTicksToDetonate(), 0, MAX_BURN_TICKS), fadeTicks));
        rocket.multiplier = multiplier;
        rocket.fadeTicks = fadeTicks;
        rocket.toldTick = Bukkit.getCurrentTick();
        rocket.slowTicks = 0;
        if (had && !rocket.byClient) {
            channel.send(player, new Protocol.Stop());
        }
    }

    /** Goes back to velocity packets for this rocket when the client does not fly the boost it was sent. */
    private void checkClient(Player player, Flyer.Rocket rocket, @Nullable Vector sample) {
        if (!rocket.byClient || sample == null) {
            return;
        }
        int startTicks = CLIENT_START_TICKS + Math.max(0, player.getPing()) / 50;
        boolean slow = Bukkit.getCurrentTick() - rocket.toldTick > startTicks
            && sample.length() < Flight.VANILLA_ROCKET_SPEED * rocket.multiplier / 2;
        rocket.slowTicks = slow ? rocket.slowTicks + 1 : 0;
        if (rocket.slowTicks >= CLIENT_SLOW_TICKS) {
            rocket.byClient = false;
            channel.send(player, new Protocol.Stop());
        }
    }

    /** Never for a client with the mod, even when it gets velocity packets: its push comes from the rocket. */
    private boolean hides(Player player, Flyer.Rocket rocket) {
        return rocket.multiplier > 1.0 && !channel.has(player);
    }

    /** All burning rockets together: an older vanilla one would pull the flyer back just the same. */
    private void hideRockets(Player player, Flyer flyer, boolean hide) {
        if (hide) {
            flyer.rockets.forEach(rocket -> player.hideEntity(plugin, rocket.entity));
        } else if (flyer.hidden) {
            // A fast flyer can leave a rocket behind in a chunk that no longer ticks. It never goes
            // off, stays attached and has to stay hidden.
            int tick = Bukkit.getCurrentTick();
            flyer.rockets.stream().filter(rocket -> rocket.burns(tick))
                .forEach(rocket -> player.showEntity(plugin, rocket.entity));
        }
        flyer.hidden = hide;
    }

    /** Forgets rockets that are gone. Showing one that never spawned clears its hide entry, which nothing else would. */
    private void pruneRockets(Player player, Flyer flyer) {
        flyer.rockets.removeIf(rocket -> {
            if (!rocket.entity.isDead() && (rocket.entity.isInWorld() || Bukkit.getCurrentTick() <= rocket.lastTick)) {
                return false;
            }
            player.showEntity(plugin, rocket.entity);
            return true;
        });
    }

    private void end(Player player, Flyer flyer, Reason reason) {
        Flyer.Rocket rocket = flyer.rocket;
        flyer.rocket = null;
        flyer.modifiers.endRocket();
        if (reason == Reason.FLIGHT_ENDED) {
            hideRockets(player, flyer, false);
        }
        boolean canFade = reason == Reason.BURNED_OUT && rocket.multiplier > 1.0 && rocket.fadeTicks > 0
            && flyer.lastMove != null;
        RocketEndEvent event = new RocketEndEvent(player, rocket.entity, reason, canFade);
        event.callEvent();
        if (event.isFading()) {
            flyer.fade = new Fade(rocket.fadeTicks, flyer.lastMove.length(), rocket.multiplier);
            flyer.fadeByClient = rocket.byClient;
        } else if (reason == Reason.BURNED_OUT && rocket.byClient) {
            channel.send(player, new Protocol.Stop()); // or the client would fade alone
        }
    }

    // ---- What the player really does ----

    /** One reading per move packet: a tick can see none or two of them, and a reading per tick would jump. */
    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public void onMove(PlayerMoveEvent event) {
        Player player = event.getPlayer();
        Flyer flyer = flyers.get(player.getUniqueId());
        if (flyer == null) {
            return;
        }
        Location from = event.getFrom();
        Location to = event.getTo();
        if (from.getWorld() != to.getWorld()) {
            forgetMotion(player, flyer);
            return;
        }
        Vector move = to.toVector().subtract(from.toVector());
        double length = move.length();
        if (length < 1.0E-4) {
            return; // only turned the head
        }
        if (length > Math.max(longestBoostMove(flyer.boostSpeed.top(Bukkit.getCurrentTick())),
            1.5 * VANILLA_DIVE_SPEED * SpeedProperty.GLIDE_SPEED.max())) {
            flyer.lastMove = null; // a jump no flight makes
            flyer.moveBefore = null;
            return;
        }
        flyer.moveBefore = flyer.lastMove;
        flyer.lastMove = move;
        flyer.lastMoveTick = Bukkit.getCurrentTick();
        flyer.packets++;
    }

    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public void onTeleport(PlayerTeleportEvent event) {
        forgetMotion(event.getPlayer());
    }

    /** A portal does not call the handler above: its event has a handler list of its own. */
    @EventHandler(priority = EventPriority.MONITOR)
    public void onWorldChange(PlayerChangedWorldEvent event) {
        forgetMotion(event.getPlayer());
    }

    private void forgetMotion(Player player) {
        Flyer flyer = flyers.get(player.getUniqueId());
        if (flyer != null) {
            forgetMotion(player, flyer);
        }
    }

    /** Ends a fade on both sides. Some teleports keep the speed, so the client would go on with it. */
    private void forgetMotion(Player player, Flyer flyer) {
        if (flyer.fade != null && flyer.fadeByClient) {
            channel.send(player, new Protocol.Stop());
        }
        flyer.forgetMotion();
    }

    private static double longestBoostMove(double boostSpeed) {
        return Math.max(MIN_LONGEST_MOVE, 1.5 * boostSpeed);
    }

    /**
     * Lets a boosted flight through the "moved too quickly" check, which compares the move with the
     * server's own copy of the velocity. Only while gliding, within a second of the boost, and for
     * a move no longer than the boost can make.
     */
    @EventHandler(priority = EventPriority.HIGH)
    public void onFailMove(PlayerFailMoveEvent event) {
        Player player = event.getPlayer();
        Flyer flyer = flyers.get(player.getUniqueId());
        double boostSpeed = flyer == null ? 0.0 : flyer.boostSpeed.top(Bukkit.getCurrentTick());
        if (event.getFailReason() != PlayerFailMoveEvent.FailReason.MOVED_TOO_QUICKLY || boostSpeed == 0.0
            || !player.isGliding() || event.getFrom().getWorld() != event.getTo().getWorld()) {
            return;
        }
        if (event.getFrom().distance(event.getTo()) <= longestBoostMove(boostSpeed)) {
            event.setAllowed(true);
            event.setLogWarning(false);
        }
    }

    // ---- Leaving ----

    @EventHandler(priority = EventPriority.MONITOR)
    public void onQuit(PlayerQuitEvent event) {
        Player player = event.getPlayer();
        Flyer flyer = flyers.get(player.getUniqueId());
        if (flyer != null) {
            release(player, flyer);
            flyers.remove(player.getUniqueId());
        }
        channel.forget(player);
    }

    /** Another plugin's modifiers go with it. For this plugin, messages can still be sent here but not in onDisable. */
    @EventHandler
    public void onPluginDisable(PluginDisableEvent event) {
        if (event.getPlugin() != plugin) {
            flyers.values().forEach(flyer -> flyer.modifiers.removeOwner(event.getPlugin()));
            return;
        }
        for (Player player : List.copyOf(Bukkit.getOnlinePlayers())) {
            Flyer flyer = flyers.get(player.getUniqueId());
            if (flyer == null) {
                continue;
            }
            if (flyer.rocket != null && flyer.rocket.byClient || flyer.fade != null && flyer.fadeByClient) {
                channel.send(player, new Protocol.Stop());
            }
            release(player, flyer);
        }
        flyers.clear();
    }

    private void release(Player player, Flyer flyer) {
        if (flyer.rocket != null) {
            end(player, flyer, Reason.FLIGHT_ENDED);
        }
        glideSpeed(player, 1.0);
    }
}
