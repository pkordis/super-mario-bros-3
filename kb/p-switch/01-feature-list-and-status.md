<!-- P-Switch (switch block) — Knowledge Base -->
## 1. Feature list and status

| # | Feature | Status |
|---|---------|--------|
| 1 | Switch block spawner | **done**, committed |
| 2 | `SwitchBlock` object + 4-frame animation | **done**, committed |
| 3 | Press behaviour (collision box gone, static pressed art) | **done** as scoped, committed |
| 4 | Screen shake | **done** |
| 5 | Brick↔coin substitution for the duration | **done** as scoped |
| 6 | Music swap and restore on expiry | **done** (SMB3-68, `LevelMusic`; see `kb/sound.md`) |
| 7 | Spawn poof cloud | **done** |

The stomp's "Wham!" plays `SoundEffect.CANNONBALL` from `SwitchBlock.onCollisionFromAbove` (SMB3-68). The music
swap is not triggered by the switch itself: `LevelMusic` follows `PowerSwitchActivatedEvent` / `PowerSwitchExpiredEvent`, and
reads `PowerSwitchTimeWindow.isActive()` when a level is built.

---
