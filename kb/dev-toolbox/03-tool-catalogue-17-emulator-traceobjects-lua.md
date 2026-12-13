<!-- Dev-Toolbox — Knowledge Base / Tool catalogue -->
### emulator/trace_objects.lua

A Mesen (1 or 2) Lua script that traces every object slot holding one object id, frame by frame, from the
original game's RAM. Written in SMB3-95 to get the hopping red Para-Goomba's real behaviour in World 1-2 to compare
with the port.

- Open it in Mesen's script window (Debug > Script Window) and run it while playing. `OBJECT_ID` at the top picks
  the object (`$73` hopping Para-Goomba, `$74` mini-goomba dispenser).
- The script window log shows each spawn, deletion, facing change and grounded 64-tick re-face beat, with the
  player's X and the scroll.
- With "Allow access to I/O and OS functions" on in the script settings, it also writes one CSV row per frame per
  traced slot to `%USERPROFILE%/smb3-object-trace.csv`: the player's position, velocity and in-air flag, the scroll,
  and the object's state, spawn index, position, velocity, facing, `Var4`, `Var5`, timer, detection bits and the X
  and Y fraction accumulators.
- The RAM addresses are taken from `smb3dasm/smb3.asm` (the in-level context of `$75`-`$F3`).
