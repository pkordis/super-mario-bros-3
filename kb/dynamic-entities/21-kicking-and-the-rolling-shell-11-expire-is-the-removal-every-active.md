<!-- Strategy: dynamic / self-driven entities (items, enemies, projectiles) / Kicking, and the rolling shell (SMB3-10, 2026-10) -->
### `expire()` is the removal every active object can perform

The ROM writes `OBJSTATE_KILLED` into both slots and is done, which only reads as "killed" for an object
whose handler understands that state. For an ice block or a P-switch it just means *gone*. So
`CarriableLevelObject.onCarriedInto` ends on `onKilledByCarryContact()`, whose default is
`ActiveLevelObject.expire()` — a no-op on the base interface, routed to `setExpired(true)` by both
`EnemyLevelObject` and `RewardLevelObject`. A Koopa Troopa overrides it with the real death: the state,
the throw, and the award.

That is the only reason `expire()` exists as a method rather than the two sub-interfaces each declaring
`setExpired` and callers reaching for `instanceof`: a generic pass needs one way to get rid of something
it does not recognise. `CarryContactTest` exercises the default against a carriable that is not an enemy,
since none exists yet.
