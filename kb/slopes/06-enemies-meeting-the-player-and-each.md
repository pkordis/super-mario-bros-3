<!-- Slopes (ramps) and sliding - Knowledge Base -->
## 6. Enemies meeting the player and each other on a slope

SMB3-89. Apart from the walking speed, the walk-animation rate and slide kills, the flat-ground contact rules hold on
a ramp. Two of them needed a change, because a ramp puts two bodies that touch at different heights.

### The player on the ground cannot stomp

The stomp test (kb/dynamic-entities.md, "The stomp test") only asks whether the player's Y is 19 px above the enemy's
stomp reference. A ramp lifts the uphill one by up to the full horizontal distance between them, so a player walking
down into a Goomba walking up qualified and stomped it.

`ActiveObjectGrid.dispatchDirectionalPlayerCollision` now sends the contact to `onPlayerOverlap` (the body hit: hurt,
or kick for a still shell) when the player is on the ground (`LevelScenePlayer.isOnTheGround`, not jumping, falling or
flying) and the enemy is not in the air falling slowly: it is grounded (`ActiveLevelObject.isGrounded`), rising, or
falling at 10 sixteenths a tick or more (`SLOW_FALL_SPEED_LIMIT`). A player in the air stomps as before, on a ramp
too. A sliding player never reaches this test: the slide runs first (section 3, "Sliding into enemies").

dasm: `Player_HitEnemy` (prg000:3670-3770). For an object with `OA2_GNDPLAYERMOD` and a player not in the air
(`PRG000_D205`), an object Y velocity `>= $0A` (an unsigned compare, so a rising object counts too) or an object that
hit the ground (`Objects_DetStat & 4`) goes straight to `Object_HoldKickOrHurtPlayer`, skipping the stomp test. The
flag is set on the Goomba, both Koopa Troopas, Buzzy Beetle, Spiny, the giant Goomba and Troopas and the flying green
Paratroopa (prg004:194-220). The Para-Goomba (`$73`) and the hopping green Paratroopa (`$6E`) lack it, so in dasm a
walking player can still stomp those on a slope. Here the rule applies to every enemy, as the ticket asks: on the
ground only a slide kills.

### Walkers bump on a slope

`ActiveObjectGrid.resolveObjectToObjectBumps` turned two walkers only when they met side-on (`isSideContact`, the
shallower overlap is horizontal), so a walker falling onto another's head does not turn. A Goomba's box is 13x8: on a
steep ramp the height between two walkers equals the distance across, so the vertical overlap was always the smaller
and they walked through each other. On a gentle ramp they still bumped, a few pixels later than on the flat.

Now two objects that are both on the ground are judged as if they stood level (`ActiveObjectGrid.meetSideOn`): they
meet side-on while the horizontal overlap is less than the smaller box height. On the flat that is the old rule. On a
slope the height between them, which the ground alone causes, no longer counts. A walker that falls through another
and lands inside it overlaps it by more than the height and still does not turn (`GoombaBumpTest`).

dasm's `Object_BumpOffOthers` (prg000:2423-2475) turns on any bounding-box intersection between two
`OAT_BOUNCEOFFOTHERS` objects in their normal state, facing away by sprite X; it has no side-on test. With the same
13x8 box, two walkers on a steep ramp touch only when less than 8 px apart across, in dasm as here.

### Testing

`EnemySlopeContactTest` runs a real player and real Goombas over the steep and gentle hills through the object grid:
walking up and down into a Goomba hurts, falling onto one stomps it, sliding into one kills it, and two Goombas turn
away from each other on both slopes. `ActiveObjectGridTest` covers the rules with stubs, and `PlayerSlopeTest` the
wall hold-off ("Sliding into a wall beside a ramp with Down held, the player stays still against it").
