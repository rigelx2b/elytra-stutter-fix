# Elytra Stutter Fix protocol, version 1

A server that makes elytra rockets faster can tell the flyer's client how fast, once per rocket. A client with this mod then works the speed out itself, so the server does not have to overwrite the client's velocity every tick.

Both sides use one custom payload channel, `elytra_stutter_fix:main`. The first byte is the message type. Integers are Minecraft VarInts; `float` is a big-endian IEEE 754 single. Receivers ignore bytes after the last field they know.

| Type | Name | Direction | Fields |
|---|---|---|---|
| 0 | HELLO | client to server | VarInt lowest version, VarInt highest version |
| 1 | BOOST | server to client | VarInt version, VarInt rocket entity ID, float multiplier, VarInt burn ticks, VarInt fade ticks |
| 2 | STOP | server to client | none |

## Client

- Sends HELLO once after joining, and only if the server has announced the channel with `minecraft:register`. If the server withdraws the channel and announces it again, the client sends HELLO once more.
- Changes nothing until a BOOST arrives. There is no setting that sets a speed.
- Drops a BOOST with an unknown version or a value out of range: multiplier 1 to 10, burn ticks 0 to 400, fade ticks 0 to 200.
- Applies a BOOST from the moment the rocket with that entity ID pushes the local player. Until that rocket is gone, every rocket attached to the player gets the multiplier. A new BOOST replaces the old one.
- Forgets the BOOST on STOP, death, a world change, a disconnect, when the player stops gliding or enters water, and when the rocket outlives its burn ticks by more than 20.

While the rocket burns, vanilla's push `v + look * 0.1 + (look * 1.5 - v) * 0.5` gets `look * 0.85 * (multiplier - 1)` added. That equals scaling 0.1 and 1.5 by the multiplier. The steady speed is about 33 m/s times the multiplier.

When the rocket is gone, fade tick `t` (from 1) scales the velocity after the glide drag by `1 + (1 / 0.99 - 1) * w`, where `w = (1 + cos(pi * t / fade ticks)) / 2`. A ceiling starts at the last speed, falls by the drag that is left each tick, and caps the result, so the fade never adds speed. It ends at 34 m/s (1.7 blocks per tick) or after the fade ticks.

## Server

- Uses the highest version both sides know. No HELLO, or no shared version, means the player gets whatever the server does for players without the mod.
- Sends BOOST before the rocket entity spawns if it can.
- Sends no velocity packets to that player while the BOOST or its fade lasts, and keeps the rocket visible to them. A hidden rocket cannot push.
- Sends STOP when the boost ends for a reason the client cannot see, such as the player taking the boosting item off.
- Keeps its own movement checks. The mod reports nothing and proves nothing.

## Examples

| Message | Bytes |
|---|---|
| HELLO, versions 1 to 1 | `00 01 01` |
| BOOST, version 1, entity 300, multiplier 2.5, burn 45, fade 80 | `01 01 AC 02 40 20 00 00 2D 50` |
| STOP | `02` |
