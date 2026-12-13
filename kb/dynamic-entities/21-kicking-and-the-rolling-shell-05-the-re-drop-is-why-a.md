<!-- Strategy: dynamic / self-driven entities (items, enemies, projectiles) / Kicking, and the rolling shell (SMB3-10, 2026-10) -->
### The re-drop is why a rolling shell is not a glider

Every single time a kicked object touches the ground it is aligned to the floor and immediately pushed
back off it at `YVel = $0C` (`prg000.asm:2504-2507`). Two details matter:

- the write lands **after** `Object_Move` has already applied gravity, so it *replaces* that tick's
  gravity rather than stacking on it — hence `tickKicked()`'s odd-looking "move, gravity, then re-drop"
  order
- the `XVel == 0` guard around the re-launch is defensive here. No path in this port yet produces a
  kicked object with zero horizontal speed (every kick writes `±$30`, and the about-face negates it), so
  `rollLaunchXVelocity()` is tested directly rather than through a tick. The ROM's guard is for the Ice
  Block and the Bob-omb, both out of scope.
