<!-- Level Completion -->
## The card spins away (SMB3-64)

- **ROM:**
  - **The touch** (`ObjHit_EndLevelCard`, prg002.asm:6233-6259): `YVel = -$28`, state 4, and the frame becomes
    `EndLevelCard_Frame[face]`: 3, 4 or 5 for the Mushroom, the Flower and the Star (prg002.asm:6144). State 0
    then draws the new frame in place on the touch frame.
  - **Each frame after** (`EndLevelCard_WaitFlyAway`, prg002.asm:5630-5649): `Object_ApplyYVel`, which moves it 3,
    2, 3, 2 px up. There is no X movement, gravity, hit test or delete. When `Objects_SprVVis` says its bottom is
    above the screen's top, it goes to state 5, which never draws it again.
  - **The spin** (`EndLevelCard_AnimateSpinAway`, prg002.asm:5544-5563): sprite bank 5 becomes chr007. When
    `Counter_1 & 3 == 0`, the frame goes down by 3, and from below 3 it wraps by adding 12. Mushroom 3, 12, 9, 6;
    Flower 4, 13, 10, 7; Star 5, 14, 11, 8.
  - **The pictures** (`ObjP41`, prg002.asm:454-455): frames 3-5 are face-on (`$F7`, `$F9`, `$FB`), 6-8 and 12-14
    narrow (`$E3`, `$E5`, `$F5`), 9-11 edge-on (`$FD` for all three). The card turns face-on, narrow, edge-on,
    narrow, one picture every 4 frames. `EndLevelCard_Draw` (prg002.asm:6294-6327) draws two 8 x 16 sprites, the
    right half mirrored, with palette 1. Every one of the seven tiles uses colour index 2 alone.
  - **Halted:** halt action 11 is `EndLevelCard_Draw` (prg000.asm:4462): drawn, not moved or turned.
- **Assets:** `sprites/object/card/spin_away/<face>/frame_0.png` to `frame_2.png`, one folder per face. The
  manager loads them as `spin_away/<mushroom,flower,star>/frame_{0,2}.png`, so frames 0-8 come three per face in
  `LevelCompletionCardType` order (`AnimationImageResourceConverter` expands the `<...>` list, then the range).
  Each is the 8 x 16 tile from `CHR/chr007.pcx` (local tiles `P & $3E` and `+ 1`) with its mirror on the right.
  Index 2 is drawn (252, 252, 252), the palette-1 index-2 colour of the in-level Mushroom card
  (`level_completion/mushroom.png`, matched pixel by pixel against chr004's `$51`). Everything else is clear. Each
  face's `frame_2` is the same edge-on line.
- **Port:**
  - `LevelCompletionCardMotionManager.postCollision` detaches a collected card and calls
    `LevelCompletionCardSpinAwayMotionManager.spawn(card)`, found among the engine's motion managers. The
    spin-away starts at the card's cell with its face-on picture, so it shows on the touch tick in the card's place.
  - `LevelCompletionCardSpinAwayAnimation` follows the ROM frame by frame. On each tick that is not halted it tests
    whether its bottom is above `CameraState.getActiveObjectRegion(0).top()` before it moves. It then moves along a
    `CardFlight`, the same arithmetic `LevelCompletion` times state 4 with, so the two end on the same tick. Then it
    spins on `LevelFrameCounter & 3 == 0`. X stays at the card's column. The tick the test says it is off the top,
    it is expired and the manager detaches it.
  - `CardFlight` is now public, for the animation in the card package.
  - The manager is an `AnimationOnlyMotionManager`. `updateWhileHalted` is the default no-op, so it freezes on
    screen. `reset()` detaches it, so R, a death or the run-off restart clear it. It is never inserted into the
    active-object grid.
  - Tests: `LevelCompletionCardSpinAwayTest` (the touch, the start, the 3, 2, 3, 2 rise with a scrolling screen, the
    spin order on `Counter_1`, the removal tick, the halt, the reset and the grid) and
    `LevelCompletionCardSpinAwayPicturesTest` (white or clear, mirrored, the shared edge-on picture).
- **Not checked:** no capture of a card being collected exists in `captures/`, so the pictures and their white are
  checked against chr007 and the in-level card's palette, not against the original running.
