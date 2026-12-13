<!-- Strategy: dynamic / self-driven entities (items, enemies, projectiles) / Kicking, and the rolling shell (SMB3-10, 2026-10) -->
### `Object_BumpOffBlocks` strikes like the tail, and `Player_BounceObj` is its own dispatch

`prg008.asm:5483`'s own header says it works "like the Player tail-attacked whatever block got hit", and
the port uses the same single-tile terrain probe: `StaticEnvironmentCollisionGrid.resolveKickedObjectStrike(player,
x, y)`, the tail's `resolveTailAttack` lookup with its own dispatch, `LevelObject.onKickedObjectStrike` (which
defaults to `onTailAttack`). Bricks break and `?` blocks pop whatever the player's size, which is correct —
a rolling shell is not size-gated.

**`Player_BounceObj` is the separate dispatch.** It exists in the ROM because a bumped block spawns a bounce
*object* whose init pushes `Player_YVel` down to +2.0 and marks the player airborne, and the flag suppresses that
when an object rather than the player caused the bump (`ObjInit_BounceDU`, `prg001.asm:975-986`). Until SMB3-82 the
port had no push at all (it was taken to come from the ceiling collision, which gives only 1/16). Now
`Block` pushes the player (`LevelScenePlayer.bounceOffBumpedBlock()`) for a head or tail strike that bounces it and
not for `onKickedObjectStrike`. See `kb/note-block.md` §1. Pinned by `BlockBumpPushTest` and `KoopaTroopaKickTest`.
