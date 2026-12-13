# StaticEnvironmentCollisionGrid: implementation notes

The reasoning behind `StaticEnvironmentCollisionGrid.java`, moved out of its Javadoc and comments so the class stays
short. Each section is named after the member it explains.

## Horizontal collision

`boolean hitWall = false;`

Horizontal collision — eject the player from a wall, or slide them
off a corner.

The player's X is nudged by ±1 pixel every frame whenever the
in-front probe detects a solid tile and the facing edge has not yet
reached a tile boundary — regardless of the player's horizontal
velocity. This ±1-per-frame slide (not a single full-overlap snap)
is what lets the player skid off the corner of a solid object they
jump into at its very edge: while rising with DX == 0 they drift
toward the free side, clear the corner, and fall back down instead
of catching on top of the object. Gating the position nudge behind a
"moving into the wall" (non-zero DX) test breaks this corner-slide,
because a straight-up jump has DX == 0.

Velocity is a separate concern: the horizontal velocity is halted
only when the player is actually pushing into the wall, so a corner
slide preserves horizontal motion while a head-on wall hit stops it.

Probe direction (playerIsLeftHalf):
- Left half (mod16 < 8): in-front probes check RIGHT (X+14), so
  the wall is to the right. Push left (dir = -1) and align the right
  edge (rightEdgeOffset).
- Right half (mod16 >= 8): in-front probes check LEFT (X+1), so
  the wall is to the left. Push right (dir = +1) and align the left
  edge (leftEdgeOffset).

## Halting the velocity at a wall

`final boolean movingIntoWall = (dir == 1 && position.getDX() < 0)`

Halt horizontal velocity whenever the player is pushing into the
wall (its sign opposes the ejection direction).
This runs EVERY frame the wall is detected, independent of the
positional-nudge gate below. If it were only applied on frames
that nudge (floor(localX) != 0), then on the "flush" frames
(facing edge already within [0,1) of the boundary, no nudge) the
input-driven DX would keep re-accumulating and push the player a
fraction of a pixel back into the wall each frame; once that
creeps past 1px the next frame nudges it back out — a 1px
drift/snap oscillation that shows up as the camera shaking left
and right while the player is held against a body. Corner-slide
is unaffected: a straight-up jump has DX == 0, which is not
"moving into the wall", so its velocity is preserved.

## The nudge gate

`if (floor(localX) != 0)`

Nudge only while the facing edge has not yet reached a tile
boundary. Once aligned the player has cleared the wall/corner,
so no further correction is applied. This alignment gate is also
what lets a flush, stationary player (e.g. the frame after an
emexit ends against the bounding tile) rest against the wall
without being repeatedly re-snapped — the previous
full-snap-plus-setDX(0) approach froze the camera in exactly
that situation.

## handleStandingOnObjects

`private void handleStandingOnObjects(`

Dispatches {@link LevelObject#onCollisionFromAbove} to the tile(s) the player is resting on.

<p>Unlike the upward case, the downward {@link ProbeLocation} holds two <em>distinct</em> points
— the left and right foot ({@code (4, 32)} and {@code (11, 32)} for both sizes, see
{@code CollisionOffsets}) — where the upward probe repeats a single point. Both are dispatched so a
tile is stomped whichever foot is over it, since the press test sits inside the tile detection
that runs for each probe. When both feet resolve to the same cell it is dispatched once.

@param levelScenePlayer the player standing on the terrain
@param tVert            this frame's vertical probe pair (the feet, while descending/grounded)

## resolveTailAttack

`public void resolveTailAttack(`

Dispatches {@link LevelObject#onTailAttack} to the <b>single</b> tile containing the tail's probe
point: one tile lookup, whose result is bumped like a block hit from below.

<p>This used to sweep every cell overlapped by the tail's <em>object</em> hitbox
({@link LevelScenePlayer#getTailAttackBounds()}). That box is 15px tall, so it straddled two tile
rows whenever the player was not tile-aligned, and the tail would break a brick a whole row above
the real strike point. The object box remains correct for {@code ActiveObjectGrid}, where the
tail genuinely does a box overlap; only the terrain test is a point.

@param levelScenePlayer the striking player
@param probeX           the probe point's X, in sprite-pixel space
@param probeY           the probe point's Y, in sprite-pixel space

## resolvePlayerOverlaps

`public void resolvePlayerOverlaps(`

Dispatches {@link LevelObject#onPlayerOverlap} to every tile the player's body overlaps, solid or
not — the counterpart to the directional probes, and the path by which pass-through tiles act on
contact (a P-Switch-substituted brick collected as a coin).

<p>A box sweep is used instead of four discrete tile probes (two at the feet, two at the head): for a
player one or two tiles tall those probes cover the same cells this box sweep does, and a box is
cheaper to keep correct than a second probe table.

@param levelScenePlayer the player to test
@param bounds           the player's hitbox in sprite-pixel space

## removeLevelObjectAt

`public void removeLevelObjectAt(final Coordinates offset)`

Retires the object at {@code offset}, exposing whatever tile sat directly beneath it.

<p>The fallback slot is emptied as it is promoted, so retiring the same cell twice clears it rather
than handing back the same stand-in forever — which is what let a brick stacked over another brick
be broken indefinitely. The layer provenance moves in step with the object so a second break still
erases from the layer that actually paints the newly exposed tile.

## collidesAtOffset

`public boolean collidesAtOffset(`

Checks whether the object at the given {@link Coordinates} from the player
position is solid (i.e. {@link LevelObject#isCollidable()} returns {@code true}). A ramp is solid only at or
below its surface.

<p>Unlike the object-facing {@link #isWallOrCeilingSolidTile(Coordinates)}, the level's left and
right edges are solid here: the player is held inside the level, the same job a screen-edge clamp
does while scrolling. In the end-level run-off the right edge is open, so the player walks out of
the level instead of stopping against it.

<p>Below the level is open. The player's probe finds no tile at all once it reaches the level's
bottom, so a pit has no floor and the player falls through it.

## isGroundSolidTile

`public boolean isGroundSolidTile(final Coordinates cell)`

Queries the scene's static terrain for a probe that is <b>falling onto</b> a tile: is the tile at
{@code (column, row)} something an object can come to rest on? This is the first solidity tier,
solid at the ground (a player can stand on it), so it includes the jump-through platforms, which
is the whole point of them.

<p>Off the left or right edge is open: the level's sides are not a wall to an object, which walks
on and is deleted once it is past the screen's delete edge. An object's tile probe reads an empty,
non-solid tile for any X outside the level. Above and below the level are open too: the same holds
for a Y at or past the level's bottom, so an object walks off into a pit and falls out of the
level. The player's probes are {@link #collidesAtOffset(Player, Coordinates)}, which keeps both
sides solid.

@see #isWallOrCeilingSolidTile(Coordinates) for the head-and-walls tier

## isWallOrCeilingSolidTile

`public boolean isWallOrCeilingSolidTile(final Coordinates cell)`

Queries the scene's static terrain for a probe that is <b>rising into</b> a tile or <b>walking
into</b> it: is the tile at {@code (column, row)} solid to a head or a side? This is the second
solidity tier, solid at the head and walls, which the jump-through platforms are deliberately
below.

<p>The two tiers are not a player concession. The shared object tile detection uses exactly this
split: the wall test and the ceiling test both check the head-and-walls tier, while the floor
test, taken when the object's vertical velocity is zero or downward, checks the ground tier. So a
panel top stops a falling Goomba and is thin air to a hopping Para-Goomba's head and to anything
walking into its side — the same thing the player sees.

<p>Bounds behave as in {@link #isGroundSolidTile(Coordinates)}: everything outside the level is open,
so an object walking into one of its sides keeps going instead of turning around at it.

## findClosestPlayerTo

`public Optional<LevelScenePlayer> findClosestPlayerTo(`

Finds the live {@link LevelScenePlayer} whose position is nearest to the given point, by
squared Euclidean distance in sprite-pixel space. Active objects that must react to "the
player" — e.g. a Super Mushroom choosing which way to roll away — use this instead of
assuming a single player, so they behave correctly in multiplayer.

@param x the reference point's X in sprite-pixel space
@param y the reference point's Y in sprite-pixel space
@return the closest level-scene player, or empty if there are none
