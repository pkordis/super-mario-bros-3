<!-- Strategy: dynamic / self-driven entities (items, enemies, projectiles) / The first enemy landed: `Goomba` — a *placed* entity, not a dispensed one (added 2026-09) -->
### The Goomba's two frames are a MIRROR PAIR
`goomba_left.png` / `goomba_right.png`, 16×16 each (single tile). The ROM's two normal frames are
mirrored art, which is why `GoombaAnimator` cycles frames and applies **no** quad flip for facing: the
`SPR_HFLIP` facing and the `Objects_Frame` toggle mirror the same tiles, so they are visually
interchangeable. `GoombaAnimatorAssetsTest` pins it above the bottom row (and pins the descriptor's filenames, loaded
through the real loader with a recording sprite loader — no asset manager needed). If a future mode's
art breaks the mirror, facing becomes a real flip (leaf-style `setLocalScale(-1,1,1)` + `+quadWidth`)
and it belongs in the animator. The only other Goomba frame in the ROM is the squashed one
(`Objects_Frame = 3`, V-flipped by `ObjState_Squashed` `PRG000_D07E`) — stomp response, no asset yet.
The bottom row, where the feet meet the ground, is drawn for each frame on its own and need not mirror: since SMB3-84
the normal Goomba's two frames both leave pixels 7-10 of that row clear, while the red Goomba's mirror them.
