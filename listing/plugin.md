# Elytra Flight Speed: listing text

Draft, not published. The text, the icon and the code were made with generative AI. The name is a proposal.

**Name:** Elytra Flight Speed

**Summary:** Set rocket speed, burn time and glide speed per player, with an API for other plugins.

**License:** MIT. **Side:** server. **Platform:** Paper 26.4. Folia is not supported.

## Description

Change how elytra fly on your Paper server. All values start at vanilla, so nothing changes until you edit them.

- Rocket speed, from 1 to 10 times vanilla
- Rocket burn time
- A gentle slow-down after a rocket, up to 10 seconds
- Glide speed without a rocket, from 0.1 to 4 times vanilla
- Different values for players with a permission

### Do players need a mod?

No. On an unmodified client, players flying faster than vanilla do not see their own rockets; everyone else does. With the optional client mod Elytra Stutter Fix they see their rockets, and rocket flight is smoother. Glide speed needs no mod.

### For developers

Other plugins can add named speed modifiers with a priority and an end time, and listen for rockets starting and ending. The result does not depend on which plugin came first, and a disabled plugin's modifiers go away by themselves. See API.md.

*Made with the help of generative AI: the code, this text and the icon.*
