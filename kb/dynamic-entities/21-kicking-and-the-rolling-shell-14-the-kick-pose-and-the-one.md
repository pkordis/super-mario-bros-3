<!-- Strategy: dynamic / self-driven entities (items, enemies, projectiles) / Kicking, and the rolling shell (SMB3-10, 2026-10) -->
### The kick pose, and the one frame whose slack is on the wrong side

`Player_Kick = $0C` → 12 ticks of a single frame, spent by the frame-selection block at
`PRG008_AF52`. Three things ride on that one block, which is why they are implemented together:

1. it is the **last** frame write in `prg008`, so the kick beats the carry pose, the camera-facing turn
   and the tail swing alike — hence `renderKickPose` goes first in every animator
2. it opens by zeroing `Player_TailAttack` (`prg008.asm:3239-3240`), so the kick cancels a swing in
   progress. It has to land immediately rather than next tick: the object pass resolves body contact and
   *then* the tail, so a contact kick decided in the first half would otherwise still be swinging in the
   second
3. a **stomp** zeroes `Player_Kick` the instant the kick returns (`prg000.asm:3930-3932`), so this block
   never runs for it — which costs a stomp the kick frame *and* the tail cancel. Expressed here as
   simply not arming the pose, which has both consequences without undoing anything. Funnelling every
   entry point through one pose-arming helper is the mistake to avoid.

`kicking.png` is the only art in the project whose body is not flush to the canvas's left edge: the
kicking foot extends in the direction of travel, so the overhang falls on the **leading** side (3
transparent columns for `normal`, 2 for `raccoon`, and none on the right). `rightPadding` models trailing
slack only, so there is nothing for it to consume and the *unmirrored* draw is the one that has to move —
by `canvasWidth - bodyWidth`, which is the kick's body box inset. Hence
`LevelScenePlayerAnimatorSpecifications.kickLeadingOffset`, the mirror of `rightPadding`, applied for
this pose alone.

Measure that offset from the **body box**, not from the leftmost opaque pixel. The torso does not fill
its own box edge to edge (it starts 2 px in for `normal`, 1 for `raccoon`) and the foot reaches outside
it, so neither silhouette edge is the alignment reference. The right edge having *no* slack is what fixes
the box: it can only be the rightmost 16 columns.
