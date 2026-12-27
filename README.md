# Elytra Stutter Fix

A client mod for servers that make elytra rockets faster than vanilla. Such servers usually overwrite your velocity every tick, and each late packet feels like a stutter. With this mod the server sends the rocket's speed once, and your game works out the flight itself.

- Without a message from the server, nothing changes: singleplayer and other servers fly like vanilla.
- There is no speed setting. The server decides the speed and still checks your movement.

| Minecraft | Fabric | NeoForge |
|---|---|---|
| 26.4 | Loader 0.20.1 or later and Fabric API 0.169.3 or later | 26.4.0.34-beta or later |

The NeoForge build of 0.1.2 is a beta: it passes its automated tests but has not been flown in the game yet.

Server plugins can support the mod by following [PROTOCOL.md](PROTOCOL.md). On Paper, the plugin below already does.

## Elytra Flight Speed, the Paper plugin

A plugin for Paper 26.4 that sets how fast rockets push, how long they burn, how gently flyers slow down afterwards and how fast they glide without a rocket. The values can differ by permission. They start at vanilla, so installing it changes nothing.

Players do not need a mod. Without it their game hides their own rockets while they fly faster than vanilla, because the client's copy of a rocket would keep pulling them back. With the mod they see their rockets, and rocket flight is smoother.

Settings are in `plugins/ElytraFlightSpeed/config.yml`. `/elytraflightspeed reload` reads them again, and `/elytraflightspeed info <player>` shows what a player has. Both need `elytraflightspeed.admin`.

Other plugins can change the speeds too, see [API.md](API.md).

## Building

`./gradlew build` with JDK 25 or later.

| Module | What it is |
|---|---|
| `common` | The speed and message code, without Minecraft classes. The mod and the plugin both compile it in |
| `shared` | The two mixins and the payload, the same on every loader |
| `fabric`, `neoforge` | The mod |
| `paper-api` | What other plugins compile against |
| `paper` | The plugin |
| `example-plugin` | A small plugin that uses the API |

## Made with AI

The code and texts in this repository were written with generative AI (Claude), and the icons were drawn with generative AI (GPT), all directed by the owner. The earlier icons in `listing/old-icons` were drawn by Claude.

## License

MIT
