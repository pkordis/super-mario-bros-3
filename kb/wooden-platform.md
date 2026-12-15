# Wooden platform (SMB3-118)

A wooden platform is a solid plank three tiles wide (48 x 16 px) the player stands on, which can move by itself. It is
the first multi-tiled level object that is not an enemy. How it is built and placed in the editor is in
`kb/editor.md`, section 11. Every platform looks the same; how it moves is a behaviour given to each placed platform.

Values are px/tick unless they say sixteenths; positive Y is down.

---

## 1. What the original does

- **World 1-4's platforms** are all `OBJ_WOODENPLATFORM` ($36), 13 of them in `PRG/levels/HighUp/1-4.asm`.
  `ObjInit_WoodenPlatform` (`prg002.asm` :2148) gives it X velocity -$08: half a pixel left a tick.
- **`ObjNorm_WoodenPlatform`** (`prg002.asm` :2432), each tick: delete if off screen and draw 48 x 16
  (`DeleteIfOffAndDrawWide`), apply Y then X velocity, then `PlayerPlatform_Collide`. If the Y velocity is not 0 it
  goes up by 1. If it is 0 and the player collided (stood on it), the X velocity becomes 0 and the Y velocity goes up
  by 1. So the platform still drifts on the tick it is landed on, stops at once after, and falls ever faster from the
  next tick, whether the player stays or not. There is no delay timer: the slow start (1/16, 2/16, 3/16 px...) is
  what reads as "shortly after".
- **Terminal speed.** `Object_ApplyYVel` (`prg000.asm` :6335) caps the Y velocity at `OBJECT_MAXFALL` ($40, 4 px)
  before applying it.
- **`PlayerPlatform_Collide`** (`prg002.asm` :5229), on an `Object_HitTest` overlap:
  - player sprite Y + 24 above the platform's top, and not rising: `Player_StandOnPlatform`, player Y = platform Y -
    31, not in the air, and the platform's X step (`Object_VelCarry`) added to the player's X;
  - else player sprite Y - 8 (+8 when small or ducking) at or below the platform's top: a rising player's Y velocity
    becomes $10 (1 px down);
  - else the side: a moving platform sets the player's X velocity to its own when the player is ahead of it, to 0
    otherwise; a still one sets it to 0, or to +/-$04 when the player presses away from it.
- **Others, not ported:** `OBJ_WOODENPLATFORMFALL` ($3C, `ObjNorm_PathFollowPlat`, 1-6 and 3-2) follows path tiles
  and falls at the end; `OBJ_WOODENPLATFORMFLOAT` ($3E) floats on water; `OBJ_WOODENPLATUNSTABLE` ($44).

## 2. The port

- **`WoodenPlatformBehaviour`** (game enum): `DRIFT_LEFT_FALL_ONCE_STOOD_ON` with `horizontalVelocity` -8
  (sixteenths) and `fallsOnceStoodOn` true. A platform with no behaviour stays where it was placed and is solid.
- **`WoodenPlatform`** (`game.object.level.platform`, `MovingSolidLevelObject`): built like an enemy from
  `LevelObjectTypeMultiTiled.WOODEN_PLATFORM.instanceType` with the game engine and its top-left cell, then `dress`ed
  with its stamp's tiles and its placement's behaviour. Its sprite is the three parts' pixels in one 48 x 16 texture;
  the quad's bottom-left sits on the platform's bottom edge, without the one-pixel drop enemies are drawn with, so
  the player's feet meet its top as they meet a tile's. Depth `Z_DEPTH_PLATFORM`, behind the items and enemies.
- **`motionUpdate`**: cap the Y velocity at 64 sixteenths, step, then the fall rule of section 1, then carry and push
  the players (below).
- **`WoodenPlatformMotionManager`**: the first tick only brings a platform into the scene; one that has fallen below
  the level or gone past the deletion edges (`isPastTheDeletionEdge`) is removed and its placement released.
- **`ObjectSpawner`** (`GameEngine.setupLevel`, then every tick next to the enemies' spawn): streams the NPC layer's
  object placements by column exactly as `EnemySpawner` does, the column being the platform's left cell. A released
  placement spawns again when the look-ahead reaches it. Placements of other neutral types do nothing in the game.

## 3. Standing on a moving solid

Player collision with active objects is overlap only, and the terrain is static, so the platform brings its own:

- **Landing and standing.** In `StaticEnvironmentCollisionGrid.handleCollision`, when the player is not rising and no
  terrain is under the feet, `standsOnAMovingSolid` asks every `MovingSolidMotionManager` for a solid whose top the
  feet come down on or rest on (`MovingSolidLevelObject.supportsFeetOf`): a foot (X + 4 to X + 11) over its top, the
  feet (Y + 32) not below the top at the start of the tick (`prevY`) and not above it now. The player's feet are put on
  the top, the player stops (as on ground) with DY 0, and is handed to the solid (`carry`). Doing this in the terrain
  pass, not after the objects move, means the player is on the ground when the animation picks its frame and when the
  next tick's jump is read, so there is no falling frame on a platform.
- **Carrying.** The player moves first each tick, then the platform (`WoodenPlatform.motionUpdate`), which moves each
  rider by its own X step and puts their feet back on its top (`moveThePlayers`). The next tick's snapshot is the
  carried position, so the rider's feet rest exactly on the top again and the landing test holds. A rider rides a
  falling platform down, into a pit with it. The players handed over this tick are what "stood on" means for the fall
  rule.
- **Not standing (`pushBack`)**, for each other player whose object box overlaps the platform and whose Y is not more
  than 24 px above its top: a rising player whose Y is at least 8 px below the top (small or ducking: at most 8 px
  above it) gets DY 1.0; otherwise the player is pushed out sideways to the nearer edge, and their DX is kept from
  pointing into the platform, or set to the platform's speed when it moves into them. This is positional where the
  original only set the X velocity, so the player never sinks into a platform's side.
- **The original's 1 px.** It stands the player at platform Y - 31, a pixel into the platform; the port uses Y - 32,
  as for a tile, since its sprites have no NES Y offset.

## 4. Tests

`WoodenPlatformTest` (drift, stop and fall, terminal speed, carrying, head bump, side push, landing through
`handleCollision`, no landing from below or beside), `LevelSceneEditorTabWoodenPlatformTest`, `ObjectStampTest`,
`ObjectPlacementStorageTest`.
