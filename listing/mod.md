# Elytra Stutter Fix: listing text

Draft, not published. The text, the icon and the code were made with generative AI.

**Name:** Elytra Stutter Fix

**Summary:** Smooth rocket flight on servers that make elytra faster and support this mod.

**License:** MIT. **Side:** client. **Loaders:** Fabric (needs Fabric API 0.169.3 or later), NeoForge. **Minecraft:** 26.4

## Description

**This mod does nothing by itself.** It works only on servers that support it, for example with the Paper plugin Elytra Flight Speed. In singleplayer and on every other server, flying stays vanilla.

Some servers make firework rockets faster than vanilla. To do that they overwrite your velocity every tick, and each late packet feels like a stutter.

With this mod, the server tells your game the rocket's speed once. Your game then works out the flight itself, the way it does for a normal rocket, and the server sends no velocity packets while the rocket burns.

### Is this a cheat?

No. The server decides the speed, and nothing changes until it sends one. The mod has no speed setting. The server's movement checks stay in charge.

### For server owners

The message format is open and documented in PROTOCOL.md, so any server plugin can support the mod.

*Made with the help of generative AI: the code, this text and the icon.*
