# Elytra Stutter Fix: listing text

Draft, not published.

| Field | Value |
|---|---|
| Name | Elytra Stutter Fix |
| Summary | Smooth rocket flight on servers that make elytra faster and support this mod. |
| Class | Mods |
| Category | Utility & QoL, if the form offers it; otherwise Miscellaneous |
| License | MIT |
| Minecraft | 26.4 |
| Loaders | Fabric (requires Fabric API 0.169.3 or later), NeoForge 26.4.0.34-beta or later |
| Side | Client only |
| Release type | Beta |

## Description

**This mod does nothing by itself.** It works only on servers that support it, for example with the Paper plugin Elytra Flight Speed. If the server does not support it, nothing changes and flying stays vanilla. The same goes for singleplayer.

Some servers make firework rockets faster than vanilla. To do that they overwrite your velocity every tick, and each late packet feels like a stutter.

With this mod, the server tells your game the rocket's speed once. Your game then works out the flight itself, the way it does for a normal rocket, and the server does not have to send velocity packets while the rocket burns.

### Is this a cheat?

The server decides the speed, and nothing changes until it sends one. The mod has no speed setting, and the server still checks your movement.

### Versions

- Minecraft 26.4
- Fabric: Fabric Loader 0.20.1 or later and Fabric API 0.169.3 or later
- NeoForge: 26.4.0.34-beta or later. This version has only been tested automatically on NeoForge, not in flight

### For server owners

The message format is open. PROTOCOL.md in the source repository describes it, so any server plugin can support the mod.

### Made with AI

The code and this text were written with generative AI (Claude), and the icon was drawn with generative AI (GPT), all directed by the author.
