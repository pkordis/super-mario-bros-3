<!-- Strategy: dynamic / self-driven entities (items, enemies, projectiles) / Carrying (SMB3-9) -->
### The wake-up clock keeps running while held

`Object_ShellDoWakeUp` is called from `ObjState_Held` exactly as it is from `ObjState_Shelled`
(`prg000.asm:3507-3555`), so **hold a shell long enough and it breaks free in your hands**. At zero:

- clear of the world → `OBJSTATE_NORMAL`, facing the player, and the player is now standing inside a
  live troopa;
- touching anything → 100 points, `OBJSTATE_KILLED`, `YVel = -$40`, `XVel = 0`.

The probe is `Object_WorldDetectN1`, and the `N1` matters: `A = $FF` is the "no floor-depth limit"
variant (see the `Object_WorldDetect4` section above for what the limit is and why it exists), so this
asks only whether the shell is *touching* a surface, not whether it is landing on one. Pressing a shell
into a wall as it wakes is the case it exists for. `KoopaTroopa.isPressedIntoTheWorld()` is deliberately
its own probe rather than a reuse of `isGroundBelow`, which has the limit.

Note the carry's own geometry keeps the shell clear of the floor a grounded player is standing on: the
player's feet are at `Player_Y + 32` either size, and the 16px shell hangs from `+13` (`+15` when
small), so its bottom edge is a few pixels *above* the feet. Without that it would read as crushed on
every wake-up.
