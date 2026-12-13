# LevelScenePlayer: implementation notes

The reasoning behind `LevelScenePlayer.java`, moved out of its Javadoc and comments so the class stays
short. Each section is named after the member it explains.

## The class

`public final class LevelScenePlayer implements LevelScenePlayerCapabilities`

Player physics and rendering controller implementing SMB3 movement mechanics.

<p>It runs the SMB3 player physics in a jMonkeyEngine + dyn4j environment, following the injection
pattern from PixelLinePlatformer's Player class.

<p>The player's appearance is initially a colored box (cyan). Collision is resolved against tiles
whose {@link TileType} category is {@link TileType.Category#COLLIDING}.

## getObjectCollisionBounds

`public AxisAlignedBoundingBox getObjectCollisionBounds()`

The player's hitbox for collision against dynamic {@code ActiveLevelObject}s, in sprite-pixel
space, selected by size: the small box for small or ducking, the large box otherwise. Each box is
{@code (left, width, top, height)} applied to the sprite's top-left, so:

<ul>
  <li><b>Large standing</b> {@code (3, 10, 5, 25)} → X {@code [+3, +13]}, Y {@code [+5, +30]}.</li>
  <li><b>Small / ducking</b> {@code (4, 8, 17, 13)} → X {@code [+4, +12]}, Y {@code [+17, +30]}.</li>
</ul>

<p>Note the bottom is {@code +30} for both, not the sprite-flush {@code +32}: the box stops two
pixels above the feet. The size switch keys off {@link #isLarge()} AND {@code !isDucking()}
together — a ducking large player uses the small box.

<p>This is the "hoist" point for object collision — compute it <b>once per tick</b> and reuse
it across every object test, rather than recomputing the player's state inside each object's
overlap check.

@return the player's object-collision box for the current tick

## isCarryButtonHeld

`public boolean isCarryButtonHeld()`

Whether the carry button (B) is held down this tick, which both the pickup and the release read.

<p>Deliberately the <em>held</em> state and not {@code consumePress}: the press edge belongs to
the tail swing, and a carry that consumed it would silently cancel the swing. It is also what
makes "B is no longer held" a usable release test, since the input handler exposes no release
edge of its own.

@return {@code true} while B is down

## isTailAttackStriking

`public boolean isTailAttackStriking()`

Whether the tail swing is on one of its two "kick" frames this tick — the only frames on which
it registers a hit (countdown {@code == 12} or {@code == 9}). Guarded by {@link #hasTail()} so a
countdown left over after losing the suit cannot strike.

@return {@code true} if the tail hitbox should be tested against objects this tick

## getTailAttackSwingFacing

`public PlayerOrientationHorizontal getTailAttackSwingFacing()`

The facing the tail swing is drawn <em>and struck</em> with this tick — during a wag this is not the
facing the player set out with.

<p>The tail animation mirrors the sprite mid-swing: it flips it horizontally on the frame the
countdown reads {@code 11} and flips it back on {@code 3}, so Mario spins through the wag. The facing
cannot be steered while it runs, either — the pad's facing update is skipped outright for the whole
countdown, which is what lets the flip survive a held direction.

<p>It matters because every tail geometry is keyed off the drawn facing rather than off the
player's intent, and the two strike frames straddle the flip: {@code 12} lands before it and
{@code 9} after. With the hitbox always sitting <b>behind</b> the drawn facing (see
{@link #getTailAttackBounds()}), the swing therefore covers <b>both sides</b> of the player — the
early frame strikes behind them, the late frame in front — which is the tail arcing around.

@return the drawn facing: the player's own outside the flip window, mirrored inside it

## getTailAttackBounds

`public AxisAlignedBoundingBox getTailAttackBounds()`

The tail attack's hitbox for this tick, in sprite-pixel space. It is 10 wide and 15 tall, covers
the lower body ({@code +16} below the sprite top), and sits on the side
<b>opposite</b> {@link #getTailAttackSwingFacing()} — just past the right edge ({@code +17}) while
the sprite is drawn facing left, or just left of it ({@code -10}) while drawn facing right.

<p>Behind the drawn facing is where the tail <em>is</em>: the offset follows the drawn facing, and
for left-facing art it is {@code +17}. Taking the player's facing instead would put the box where the
tail is not drawn, and would miss the swing's back half entirely — an enemy walking into the player
from behind is legitimately tail-struck.

<p>Only meaningful while {@link #isTailAttackStriking()}.

@return the tail hitbox for the current tick

## isTailAttackStrikingBlocks

`public boolean isTailAttackStrikingBlocks()`

Whether the tail swing is on the single frame that strikes <em>blocks</em> (countdown {@code == 9}).
Deliberately narrower than {@link #isTailAttackStriking()}, which also fires on {@code 12} for
objects — blocks are never struck on that frame.

@return {@code true} if the tail should be tested against static blocks this tick

## getTailAttackBlockProbeX

`public double getTailAttackBlockProbeX()`

X of the tail's block-probe point, in sprite-pixel space. See
{@link #getTailAttackBlockProbeY()} for why this is a point rather than a box.

<p>Keyed off {@link #getTailAttackSwingFacing()} exactly as the object box is, and for the same
reason — the probe offsets follow the drawn facing. The probe fires on {@code 9} alone, which falls
inside the flip window, so for a player who swung facing right it resolves to {@code +21}: the tile
in front of them.

@return the probe X, {@code +21} while drawn facing left, {@code -6} while drawn facing right

## getTailAttackBlockProbeY

`public double getTailAttackBlockProbeY()`

Y of the tail's block-probe point, in sprite-pixel space: {@code +28} below the sprite top, i.e.
down at the feet.

<p>Blocks are tested with a <b>single point</b>, not with {@link #getTailAttackBounds()}: the probe
offsets go into the tile probe, which resolves exactly one tile. Reusing the 15-tall object box here
would span two tile rows whenever the player is not tile-aligned — notably while their head is
pressed against a ceiling, where the 6px head padding shifts the sprite top up and drags the box's
top edge into the row above — and would break bricks level with the player's chest, which a tail
swing must never do.

@return the probe Y

## resolveTailAttackAgainstBlocks

`private void resolveTailAttackAgainstBlocks()`

Resolves this tick's tail strike against <b>static blocks</b>: a single probe point resolving to one
tile, tested on countdown frame {@code 9} only.

<p>Called from {@link #updateFrame()} once the swing counter has advanced and collision has
settled this tick's position, which the probe is derived from — blocks are resolved inside the
player update, and the terrain grid is tile-aligned and rebuilt only when the level mutates, so it
is valid at any point in the tick.

<p>The object half is deliberately not resolved here: it belongs to the object pass, so it
is driven from {@code ActiveObjectGrid.resolveActiveObjectCollisions} once every object has moved
this tick, consulting {@link #isTailAttackStriking()} and {@link #getTailAttackBounds()}.

## Low clearance: presses

`if (lowClearance)`

In low clearance, new button presses (jump) are discarded but NOT held-direction
input. Horizontal movement (acceleration, facing)
still runs normally — the velocity just gets zeroed at the start
of each low-clearance frame so only the +1 slide moves position.
We consume the jump press to discard it without disabling the
directional input that handleHorizontalMovement reads.

## Low clearance: velocity

`if (lowClearance)`

During low clearance, zero ALL velocity after movement runs.
handleHorizontalMovement updates facing and animation state
(reading held directions), but no velocity must carry over —
only the +1 per-frame slide moves position. Preserving any DX
causes jerky movement when the lowClearance check flickers at
tile boundaries (the preserved DX gets applied on frames where
lowClearance is momentarily false).

## placeCarriedObject

`placeCarriedObject(interpolated);`

Anything in the player's hands moves in the same breath, off the same interpolated position.
This is the only place a carried object's sprite is placed, and it has to be here: the node
above is re-placed every rendered frame while the simulation advances at a fixed 60 Hz, so a
carried object positioned from the simulation position would lag its holder by up to a tick
and visibly shake. Collision still reads the object's own logical position, which its state
routine assigns once per tick.
