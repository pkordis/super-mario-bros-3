<!-- Note block (SMB3-82) -->
## 4. Implementation map

| Concern | Where |
|---|---|
| Hits, landing, passability, animator choice | `game/object/level/block/Block` (`isNoteBlock()` branches, `strikeFromTheSide`, `getAnimator()` switch) |
| Bounce runner, ride, launch | `game/object/level/block/motion/NoteBlockBounceMotionManager` |
| Bounce timeline | `BlockBounceAnimation.tick()`, `isBackInPlace()`; `getDirection()` (`DOWN` while sinking) flips the curve |
| Bounce sprite | `game/object/level/block/animation/NoteBlockBounceAnimation`, `WarpNoteBlockBounceAnimation`, both on `animation/base/BaseNoteBlockBounceAnimation` |
| Reward note block (§8) | `Block.dispenseTheRewardOnce`, `RewardDispenseSide`, `SuperMushroom`/`SuperLeaf.dropOutOfTheBlockBelow` |
| Idle frames, P-Switch freeze | `game/object/level/block/animator/BaseNoteBlockAnimator`, `NoteBlockAnimator`, `WarpNoteBlockAnimator` |
| Pass-through for players | `LevelObject.isPassableForPlayers()` (default `false`, so Mockito mocks of `LevelObject` stay solid) |
| Push off a bounced block | `LevelScenePlayerMoveCapable.bounceOffBumpedBlock()`, `GameConstants.PLAYER_BLOCK_BUMP_Y_VELOCITY` |
| Kicked-object strike | `StaticEnvironmentCollisionGrid.resolveKickedObjectStrike`, `LevelObject.onKickedObjectStrike` |
| Boost press, heavy rise | `LevelScenePlayerMoveCapable.handleVerticalMovement`; flags on `PlayerRuntimeState` |

Tests: `NoteBlockTest`, `NoteBlockBounceMotionManagerTest`, `NoteBlockAnimatorTest`, `WarpNoteBlockAnimatorTest`, `NoteBlockRideMovementTest`,
`BlockBumpPushTest`, `BlockBounceAnimationTest`, `CollisionGridPassableTileTest`, `CollisionGridTailAttackTest`, and for §8\n`NoteBlockRewardTest`, `SuperMushroomDropTest`, `SuperLeafDropTest`.
