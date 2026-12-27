# Elytra Flight Speed: listing text

Draft, not published.

| Field | Value |
|---|---|
| Name | Elytra Flight Speed |
| Summary | Set rocket speed, burn time and glide speed per player, with an API for other plugins. |
| Class | Bukkit Plugins |
| Category | Mechanics; also Developer Tools |
| License | MIT |
| Minecraft | 26.4 |
| Platform | Paper. Spigot, CraftBukkit and Folia are not supported |
| Side | Server only |
| Release type | Beta |

## Description

Change how elytra fly on your Paper server. All values start at vanilla, so nothing changes until you edit them.

- Rocket speed, from 1 to 10 times vanilla
- Rocket burn time, from 0.1 to 10 times vanilla and at most 20 seconds
- A gentle slow-down after a rocket, up to 10 seconds
- Glide speed without a rocket, from 0.1 to 4 times vanilla. You also sink faster by the same factor
- Different values for players with a permission

Edit `plugins/ElytraFlightSpeed/config.yml`, then run `/elytraflightspeed reload`.

### Requirements

Paper for Minecraft 26.4. Spigot, CraftBukkit and Folia are not supported.

### Do players need a mod?

No. On an unmodified client, players flying faster than vanilla do not see their own rockets, because the client's copy of a rocket would keep pulling them back. With the optional client mod Elytra Stutter Fix they see their rockets, and rocket flight is smoother. The mod does nothing on servers that do not support it. Glide speed needs no mod.

### For developers

Other plugins can add named speed modifiers with a priority and an end time, and listen for rockets starting and ending. The result does not depend on which plugin came first, and a disabled plugin's modifiers go away by themselves. API.md in the source repository explains how to use it.

### Made with AI

The code and this text were written with generative AI (Claude), and the icon was drawn with generative AI (GPT), all directed by the author.
