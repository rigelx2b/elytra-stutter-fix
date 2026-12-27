# Using the Elytra Flight Speed API

Elytra Flight Speed is a Paper plugin that sets elytra and rocket speed. Its API lets your plugin change those speeds per player without fighting other plugins over the player's velocity.

## Set up

The API is not in a public Maven repository yet. Build it with `./gradlew :paper-api:build` and compile against `paper-api/build/libs/elytra-flight-speed-api-<version>.jar`. Do not put its classes in your own jar; the server gets them from the plugin.

In `plugin.yml`:

```yaml
depend: [ElytraFlightSpeed]   # or softdepend
```

In `paper-plugin.yml`:

```yaml
dependencies:
  server:
    ElytraFlightSpeed:
      load: BEFORE
      required: true
```

Then, in `onEnable`:

```java
FlightSpeed speeds = getServer().getServicesManager().load(FlightSpeed.class);
```

With `softdepend` the result is null when the plugin is missing. Keep your code that uses the API in a class you load only when it is there.

## Change a speed

```java
NamespacedKey key = new NamespacedKey(this, "tailwind");
speeds.setModifier(this, player, SpeedModifier
    .multiply(key, SpeedProperty.ROCKET_SPEED, 2.0)
    .until(Instant.now().plusSeconds(30)));

speeds.removeModifier(player, key);
```

| Property | Vanilla | Range | Meaning |
|---|---|---|---|
| `ROCKET_SPEED` | 1 | 1 to 10 | Times vanilla's rocket speed, which is about 33 m/s |
| `ROCKET_TIME` | 1 | 0.1 to 10 | Times vanilla's burn time, at most 400 ticks; read when the rocket is fired |
| `FADE_TICKS` | 0 | 0 to 200 | How long part of the extra speed is kept after the rocket |
| `GLIDE_SPEED` | 1 | 0.1 to 4 | Times vanilla's speed without a rocket, sinking included |

A value starts at the server's configuration. Modifiers are applied from the lowest priority to the highest, and by key within one priority. `multiply` scales the value and `set` replaces it. The result is clamped at the end. When each plugin added its modifier makes no difference.

If your plugin sets a base speed, give that `set` a low priority such as -100. Other plugins' `multiply` then still counts on top of it.

The key's namespace must be your plugin's, so plugins cannot replace each other's modifiers. A modifier goes away when it expires, when you remove it, when the player leaves, and when your plugin is disabled. Add it again when the player joins if it should last.

## React to rockets

`RocketStartEvent` fires before a rocket spawns. `addModifier` changes that rocket only. Cancelling leaves the rocket to vanilla.

```java
@EventHandler
public void onRocketStart(RocketStartEvent event) {
    if (event.getRocket().getFireworkMeta().getPower() == 3) {
        event.addModifier(this, SpeedModifier.multiply(key, SpeedProperty.ROCKET_SPEED, 1.5));
    }
}
```

`RocketEndEvent` follows every start exactly once, with a reason. `cancelFade()` leaves the slow-down after the rocket to vanilla.

Neither event has a setter for the speed. Two listeners that set it would depend on which one ran last.

## Read

- `speeds.value(player, property)` is the value a player has now.
- `speeds.modifiers(player)` lists every plugin's modifiers in the order they are applied. `/elytraflightspeed info <player>` shows the same.
- `speeds.hasClientMod(player)` tells whether the client has [Elytra Stutter Fix](README.md). It is still false in `PlayerJoinEvent`.
- `speeds.measuredSpeed(player)` is how fast a glider really moves. It is experimental and may change.

## Threads

Call everything from the server's main thread. Other threads get an `IllegalStateException`. Both events are fired on the main thread. Folia is not supported.

## What may change

Types and methods without `@ApiStatus.Experimental` keep working within version 1. Before 1.0 they may still change. `SpeedProperty` and `RocketEndEvent.Reason` may get new constants, so give a `switch` over them a `default`.

[example-plugin](example-plugin) is a complete plugin of about 60 lines.
