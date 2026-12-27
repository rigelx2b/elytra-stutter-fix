# Elytra Stutter Fix

A client mod for servers that make elytra rockets faster than vanilla. Such servers usually overwrite your velocity every tick, and each late packet feels like a stutter. With this mod the server sends the rocket's speed once, and your game works out the flight itself.

- Without a message from the server, nothing changes: singleplayer and other servers fly like vanilla.
- There is no speed setting. The server decides the speed and still checks your movement.

| Minecraft | Fabric |
|---|---|
| 26.4 | yes, needs Fabric API |

Server plugins can support the mod by following [PROTOCOL.md](PROTOCOL.md).

## Building

`./gradlew build` with JDK 25 or later. The jar is in `fabric/build/libs`.

The speed and message code is in `common` and uses no Minecraft or loader classes. `fabric` holds the two hooks and the networking.

## License

MIT
