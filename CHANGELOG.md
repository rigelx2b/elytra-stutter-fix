# Changelog

The mod and the plugin have their own version numbers. Versions before the ones below were never published.

## Elytra Stutter Fix 0.1.2

First public version, for Minecraft 26.4.

- Flies boosted rockets on the client when the server sends their speed
- Slows down gently after a rocket when the server asks for it
- Changes nothing on servers without support
- NeoForge: this version has only been tested automatically, not in flight

## Elytra Flight Speed 0.1.1

First public version, for Paper 26.4.

- Rocket speed, rocket burn time, slow-down after a rocket and glide speed, for everyone or by permission
- An API for other plugins: speed modifiers with a priority and an end time, and events when rockets start and end
- Smoother rocket flight for players with Elytra Stutter Fix; nobody needs the mod
